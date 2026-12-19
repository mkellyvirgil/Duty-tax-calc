package com.example.domain

import java.math.BigDecimal
import java.math.RoundingMode
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.abs

object RraTaxCalculator {

    private val HUNDRED = BigDecimal("100")

    fun parsePositiveDouble(raw: String): Double {
        val cleaned = raw.trim().replace(",", "").replace(" ", "")
        return cleaned.toDoubleOrNull()?.takeIf { it.isFinite() && it >= 0.0 } ?: 0.0
    }

    fun calculate(
        currencyCode: String,
        exchangeRateToRwf: Double,
        items: List<InvoiceItemInput>,
        transport: TransportConfig,
        taxRates: TaxRatesConfig
    ): DeclarationSummary {
        val effectiveRate = if (currencyCode.equals("RWF", ignoreCase = true)) 1.0
        else exchangeRateToRwf.coerceAtLeast(0.0)

        val freightRaw = parsePositiveDouble(transport.freightForwarderFee)
        val freightTotalRwf = when (transport.freightFeeCurrency) {
            FeeCurrency.RWF -> freightRaw
            FeeCurrency.INVOICE -> freightRaw * effectiveRate
        }.roundToRwfLong()

        val localRaw = parsePositiveDouble(transport.localTransportFee)
        val localTotalRwf = when (transport.localFeeCurrency) {
            FeeCurrency.RWF -> localRaw
            FeeCurrency.INVOICE -> localRaw * effectiveRate
        }.roundToRwfLong()

        val lineTotalsForeign = items.map { item ->
            val qty = parsePositiveDouble(item.quantity)
            val price = parsePositiveDouble(item.unitPrice)
            qty * price
        }

        val fobRwfList = lineTotalsForeign.map { foreignTotal ->
            (foreignTotal * effectiveRate).roundToRwfLong()
        }

        val totalForeignFob = lineTotalsForeign.sum()
        val totalFobRwf = fobRwfList.sum()

        // Share freight forwarder fee and local transport proportionally by FOB value
        val allocatedFreight = allocateByValue(freightTotalRwf, fobRwfList)
        val allocatedLocal = allocateByValue(localTotalRwf, fobRwfList)

        val results = items.mapIndexed { index, item ->
            val qty = parsePositiveDouble(item.quantity)
            val unitPrice = parsePositiveDouble(item.unitPrice)
            val lineForeign = lineTotalsForeign[index]
            val fobRwf = fobRwfList[index]
            val sharePct = when {
                totalFobRwf > 0L -> (fobRwf.toDouble() / totalFobRwf.toDouble()) * 100.0
                items.isNotEmpty() -> 100.0 / items.size.toDouble()
                else -> 0.0
            }

            val freightShare = allocatedFreight[index]
            val localShare = allocatedLocal[index]
            val cfrRwf = if (taxRates.includeFreightInCif) fobRwf + freightShare else fobRwf

            val insuranceRwf = if (taxRates.applyInsurance) {
                percentOf(cfrRwf, taxRates.insurancePercent)
            } else {
                0L
            }

            val cifRwf = cfrRwf + insuranceRwf
            val netMassKg = parsePositiveDouble(item.netMassKg)
            val handlingBaseRwf = (netMassKg * taxRates.handlingPerKgRwf).roundToRwfLong()

            val c02Duty = percentOf(cifRwf, item.importDutyPercent)
            val exciseDuty = if (item.excisePercent > 0.0) {
                percentOf(cifRwf + c02Duty, item.excisePercent)
            } else {
                0L
            }

            val v02Base = cifRwf + c02Duty + exciseDuty + handlingBaseRwf
            val v02Vat = percentOf(v02Base, taxRates.vatPercent)
            val w01Wht = if (taxRates.applyWht) percentOf(cifRwf, taxRates.whtPercent) else 0L
            val auoLevy = percentOf(cifRwf, taxRates.auoPercent)
            // In RRA ASYCUDAWorld, QIF (0.20%) is assessed on CFR (Statistical value excluding 1% insurance)
            val qifFee = percentOf(cfrRwf, taxRates.qifPercent)
            val idlLevy = percentOf(cifRwf, taxRates.idlPercent)

            val totalTaxes = c02Duty + exciseDuty + v02Vat + w01Wht + auoLevy + qifFee + idlLevy

            // If freight is excluded from CIF it is still a real landed cost paid by the importer
            val landedCostTotal = fobRwf + freightShare + insuranceRwf + localShare + totalTaxes
            val landedCostPerUnit = if (qty > 0.0) {
                (landedCostTotal.toDouble() / qty).roundToRwfLong()
            } else {
                0L
            }
            val markupPct = if (fobRwf > 0L) {
                ((landedCostTotal - fobRwf).toDouble() / fobRwf.toDouble()) * 100.0
            } else {
                0.0
            }

            ItemCalculationResult(
                item = item,
                quantityValue = qty,
                unitPriceForeign = unitPrice,
                lineTotalForeign = lineForeign,
                fobRwf = fobRwf,
                valueSharePercent = sharePct,
                allocatedFreightRwf = freightShare,
                cfrRwf = cfrRwf,
                insuranceRwf = insuranceRwf,
                cifRwf = cifRwf,
                handlingBaseRwf = handlingBaseRwf,
                allocatedLocalTransportRwf = localShare,
                c02ImportDutyRwf = c02Duty,
                exciseDutyRwf = exciseDuty,
                v02BaseRwf = v02Base,
                v02VatRwf = v02Vat,
                w01WhtRwf = w01Wht,
                auoLevyRwf = auoLevy,
                qifFeeRwf = qifFee,
                idlLevyRwf = idlLevy,
                totalTaxesRwf = totalTaxes,
                landedCostTotalRwf = landedCostTotal,
                landedCostPerUnitRwf = landedCostPerUnit,
                markupPercent = markupPct
            )
        }

        val totalInsurance = results.sumOf { it.insuranceRwf }
        val totalCfr = results.sumOf { it.cfrRwf }
        val totalCif = results.sumOf { it.cifRwf }
        val totalC02 = results.sumOf { it.c02ImportDutyRwf }
        val totalExcise = results.sumOf { it.exciseDutyRwf }
        val totalV02 = results.sumOf { it.v02VatRwf }
        val totalW01 = results.sumOf { it.w01WhtRwf }
        val totalAuo = results.sumOf { it.auoLevyRwf }
        val totalQif = results.sumOf { it.qifFeeRwf }
        val totalIdl = results.sumOf { it.idlLevyRwf }
        val totalTaxes = results.sumOf { it.totalTaxesRwf }
        val grandLanded = results.sumOf { it.landedCostTotalRwf }

        val effectiveTaxPct = if (totalCif > 0L) (totalTaxes.toDouble() / totalCif.toDouble()) * 100.0 else 0.0
        val effectiveMarkupPct = if (totalFobRwf > 0L) ((grandLanded - totalFobRwf).toDouble() / totalFobRwf.toDouble()) * 100.0 else 0.0

        return DeclarationSummary(
            currencyCode = currencyCode,
            exchangeRateToRwf = effectiveRate,
            items = results,
            totalForeignFob = totalForeignFob,
            totalFobRwf = totalFobRwf,
            totalFreightForwarderRwf = freightTotalRwf,
            totalLocalTransportRwf = localTotalRwf,
            totalInsuranceRwf = totalInsurance,
            totalCfrRwf = totalCfr,
            totalCifRwf = totalCif,
            totalC02Rwf = totalC02,
            totalExciseRwf = totalExcise,
            totalV02Rwf = totalV02,
            totalW01Rwf = totalW01,
            totalAuoRwf = totalAuo,
            totalQifRwf = totalQif,
            totalIdlRwf = totalIdl,
            totalTaxesRwf = totalTaxes,
            grandLandedCostRwf = grandLanded,
            effectiveTaxRateOnCifPercent = effectiveTaxPct,
            effectiveMarkupOverFobPercent = effectiveMarkupPct
        )
    }

    /**
     * Distributes [totalAmount] proportionally across items by their FOB value using the
     * largest-remainder method so allocated integer RWF amounts always sum EXACTLY to [totalAmount].
     */
    internal fun allocateByValue(totalAmount: Long, fobValues: List<Long>): List<Long> {
        if (fobValues.isEmpty()) return emptyList()
        if (totalAmount == 0L) return List(fobValues.size) { 0L }

        val sumFob = fobValues.sum()
        val weights = if (sumFob > 0L) {
            fobValues.map { it.toDouble() / sumFob.toDouble() }
        } else {
            List(fobValues.size) { 1.0 / fobValues.size.toDouble() }
        }

        val exact = weights.map { totalAmount * it }
        val floors = exact.map { kotlin.math.floor(it).toLong() }.toMutableList()
        var remainder = totalAmount - floors.sum()

        if (remainder > 0L) {
            val order = exact.indices.sortedByDescending { idx -> exact[idx] - floors[idx] }
            var i = 0
            while (remainder > 0L) {
                floors[order[i % order.size]] += 1L
                remainder -= 1L
                i++
            }
        } else if (remainder < 0L) {
            val order = exact.indices.sortedBy { idx -> exact[idx] - floors[idx] }
            var i = 0
            while (remainder < 0L) {
                floors[order[i % order.size]] -= 1L
                remainder += 1L
                i++
            }
        }
        return floors
    }

    private fun percentOf(baseRwf: Long, ratePercent: Double): Long {
        if (baseRwf <= 0L || ratePercent <= 0.0) return 0L
        return BigDecimal.valueOf(baseRwf)
            .multiply(BigDecimal.valueOf(ratePercent))
            .divide(HUNDRED, 0, RoundingMode.HALF_UP)
            .toLong()
    }

    private fun Double.roundToRwfLong(): Long {
        if (!isFinite() || abs(this) < 1e-9) return 0L
        return BigDecimal.valueOf(this).setScale(0, RoundingMode.HALF_UP).toLong()
    }

    fun formatRwf(amount: Long, includeSymbol: Boolean = true): String {
        val formatter = NumberFormat.getIntegerInstance(Locale.US)
        val formatted = formatter.format(amount)
        return if (includeSymbol) "$formatted RWF" else formatted
    }

    fun formatForeign(amount: Double, decimals: Int = 2): String {
        val formatter = NumberFormat.getNumberInstance(Locale.US).apply {
            minimumFractionDigits = decimals
            maximumFractionDigits = decimals
        }
        return formatter.format(amount)
    }

    fun formatPercent(value: Double, decimals: Int = 2): String {
        return String.format(Locale.US, "%.${decimals}f%%", value)
    }

    fun formatRate(rate: Double): String {
        val decimals = when {
            rate >= 100 -> 2
            rate >= 1 -> 3
            else -> 4
        }
        val formatter = NumberFormat.getNumberInstance(Locale.US).apply {
            minimumFractionDigits = 2
            maximumFractionDigits = decimals
        }
        return formatter.format(rate)
    }

    fun buildShareReport(title: String, summary: DeclarationSummary): String {
        val sb = StringBuilder()
        sb.appendLine("RRA DutyCalc Report — $title")
        sb.appendLine("Currency: 1 ${summary.currencyCode} = ${formatRate(summary.exchangeRateToRwf)} RWF")
        sb.appendLine("----------------------------------------")
        sb.appendLine("Goods (FOB):          ${formatRwf(summary.totalFobRwf)}")
        sb.appendLine("Freight Forwarder:    ${formatRwf(summary.totalFreightForwarderRwf)}")
        sb.appendLine("Insurance:            ${formatRwf(summary.totalInsuranceRwf)}")
        sb.appendLine("Statistical (CIF):    ${formatRwf(summary.totalCifRwf)}")
        sb.appendLine("Local Transport:      ${formatRwf(summary.totalLocalTransportRwf)}")
        sb.appendLine("----------------------------------------")
        sb.appendLine("RRA TAX BREAKDOWN (ASYCUDA Box 47)")
        sb.appendLine("C02 Import Duty:      ${formatRwf(summary.totalC02Rwf)}")
        if (summary.totalExciseRwf > 0L) {
            sb.appendLine("EXC Excise Duty:      ${formatRwf(summary.totalExciseRwf)}")
        }
        sb.appendLine("V02 VAT (18%):        ${formatRwf(summary.totalV02Rwf)}")
        sb.appendLine("W01 Withholding:      ${formatRwf(summary.totalW01Rwf)}")
        sb.appendLine("AUO African Union:    ${formatRwf(summary.totalAuoRwf)}")
        sb.appendLine("QIF Quality Insp.:    ${formatRwf(summary.totalQifRwf)}")
        sb.appendLine("IDL Infrastructure:   ${formatRwf(summary.totalIdlRwf)}")
        sb.appendLine("Total Taxes:          ${formatRwf(summary.totalTaxesRwf)}")
        sb.appendLine("========================================")
        sb.appendLine("GRAND LANDED COST:    ${formatRwf(summary.grandLandedCostRwf)}")
        sb.appendLine()
        sb.appendLine("LINE ITEMS (${summary.items.size})")
        summary.items.forEachIndexed { idx, res ->
            val name = res.item.description.ifBlank { "Item ${idx + 1}" }
            sb.appendLine("${idx + 1}. $name (${res.item.quantity} ${res.item.unit})")
            sb.appendLine("   Share: ${formatPercent(res.valueSharePercent, 1)} | CIF: ${formatRwf(res.cifRwf)} | Taxes: ${formatRwf(res.totalTaxesRwf)}")
            sb.appendLine("   Freight: ${formatRwf(res.allocatedFreightRwf)} | Local: ${formatRwf(res.allocatedLocalTransportRwf)}")
            sb.appendLine("   Total Landed: ${formatRwf(res.landedCostTotalRwf)} (${formatRwf(res.landedCostPerUnitRwf)}/${res.item.unit})")
        }
        return sb.toString().trim()
    }
}
