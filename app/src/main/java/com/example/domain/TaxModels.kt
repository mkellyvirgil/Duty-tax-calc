package com.example.domain

import com.squareup.moshi.JsonClass
import java.util.UUID

enum class ThemeMode(val label: String) {
    DARK("Dark"),
    LIGHT("Light"),
    SYSTEM("System")
}

enum class RateSource(val label: String) {
    LIVE("Live"),
    CACHED("Cached"),
    MANUAL("Custom")
}

enum class FeeCurrency(val label: String) {
    INVOICE("Invoice"),
    RWF("RWF")
}

enum class SupportedCurrency(
    val code: String,
    val displayName: String,
    val symbol: String,
    val fallbackRwfRate: Double
) {
    USD("USD", "US Dollar", "$", 1405.0),
    CNY("CNY", "Chinese Yuan (RMB)", "¥", 195.0),
    EUR("EUR", "Euro", "€", 1525.0),
    GBP("GBP", "British Pound", "£", 1790.0),
    AED("AED", "UAE Dirham", "د.إ", 382.5),
    JPY("JPY", "Japanese Yen", "¥", 9.3),
    INR("INR", "Indian Rupee", "₹", 16.6),
    KES("KES", "Kenyan Shilling", "KSh", 10.9),
    UGX("UGX", "Ugandan Shilling", "USh", 0.38),
    TZS("TZS", "Tanzanian Shilling", "TSh", 0.54),
    ZAR("ZAR", "South African Rand", "R", 77.5),
    RWF("RWF", "Rwandan Franc", "RWF", 1.0);

    companion object {
        fun fromCode(code: String): SupportedCurrency =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: USD
    }
}

@JsonClass(generateAdapter = true)
data class InvoiceItemInput(
    val id: String = UUID.randomUUID().toString(),
    val description: String = "",
    val hsCode: String = "",
    val quantity: String = "1",
    val unit: String = "PC",
    val unitPrice: String = "",
    val netMassKg: String = "",
    val importDutyPercent: Double = 10.0,
    val excisePercent: Double = 0.0
)

@JsonClass(generateAdapter = true)
data class TaxRatesConfig(
    val vatPercent: Double = 18.0,
    val whtPercent: Double = 5.0,
    val auoPercent: Double = 0.20,
    val qifPercent: Double = 0.20,
    val idlPercent: Double = 1.50,
    val insurancePercent: Double = 1.0,
    val handlingPerKgRwf: Double = 10.0,
    val applyInsurance: Boolean = true,
    val applyWht: Boolean = true,
    val includeFreightInCif: Boolean = true
)

@JsonClass(generateAdapter = true)
data class TransportConfig(
    val freightForwarderFee: String = "",
    val freightFeeCurrency: FeeCurrency = FeeCurrency.RWF,
    val localTransportFee: String = "",
    val localFeeCurrency: FeeCurrency = FeeCurrency.RWF
)

data class TaxComponent(
    val code: String,
    val label: String,
    val taxBaseRwf: Long,
    val ratePercent: Double,
    val amountRwf: Long
)

data class ItemCalculationResult(
    val item: InvoiceItemInput,
    val quantityValue: Double,
    val unitPriceForeign: Double,
    val lineTotalForeign: Double,
    val fobRwf: Long,
    val valueSharePercent: Double,
    val allocatedFreightRwf: Long,
    val cfrRwf: Long,
    val insuranceRwf: Long,
    val cifRwf: Long,
    val handlingBaseRwf: Long,
    val allocatedLocalTransportRwf: Long,
    val c02ImportDutyRwf: Long,
    val exciseDutyRwf: Long,
    val v02BaseRwf: Long,
    val v02VatRwf: Long,
    val w01WhtRwf: Long,
    val auoLevyRwf: Long,
    val qifFeeRwf: Long,
    val idlLevyRwf: Long,
    val totalTaxesRwf: Long,
    val landedCostTotalRwf: Long,
    val landedCostPerUnitRwf: Long,
    val markupPercent: Double
) {
    val taxLines: List<TaxComponent>
        get() = buildList {
            add(TaxComponent("C02", "Import Duty", cifRwf, item.importDutyPercent, c02ImportDutyRwf))
            if (exciseDutyRwf > 0L || item.excisePercent > 0.0) {
                add(TaxComponent("EXC", "Excise Duty", cifRwf + c02ImportDutyRwf, item.excisePercent, exciseDutyRwf))
            }
            add(TaxComponent("V02", "VAT", v02BaseRwf, 18.0, v02VatRwf))
            add(TaxComponent("W01", "Withholding Tax", cifRwf, if (w01WhtRwf > 0L) 5.0 else 0.0, w01WhtRwf))
            add(TaxComponent("AUO", "African Union Levy", cifRwf, 0.20, auoLevyRwf))
            add(TaxComponent("QIF", "Quality Inspection", cfrRwf, 0.20, qifFeeRwf))
            add(TaxComponent("IDL", "Infrastructure Levy", cifRwf, 1.50, idlLevyRwf))
        }
}

data class DeclarationSummary(
    val currencyCode: String,
    val exchangeRateToRwf: Double,
    val items: List<ItemCalculationResult>,
    val totalForeignFob: Double,
    val totalFobRwf: Long,
    val totalFreightForwarderRwf: Long,
    val totalLocalTransportRwf: Long,
    val totalInsuranceRwf: Long,
    val totalCfrRwf: Long,
    val totalCifRwf: Long,
    val totalC02Rwf: Long,
    val totalExciseRwf: Long,
    val totalV02Rwf: Long,
    val totalW01Rwf: Long,
    val totalAuoRwf: Long,
    val totalQifRwf: Long,
    val totalIdlRwf: Long,
    val totalTaxesRwf: Long,
    val grandLandedCostRwf: Long,
    val effectiveTaxRateOnCifPercent: Double,
    val effectiveMarkupOverFobPercent: Double
)

data class FxRateInfo(
    val currencyCode: String,
    val rateToRwf: Double,
    val source: RateSource,
    val updatedAtMillis: Long
)

@JsonClass(generateAdapter = true)
data class SavedDeclarationPayload(
    val currencyCode: String,
    val exchangeRateToRwf: Double,
    val isManualRate: Boolean,
    val items: List<InvoiceItemInput>,
    val transport: TransportConfig,
    val taxRates: TaxRatesConfig
)

object RraSamplePresets {
    const val SAMPLE_TITLE = "RRA Sample • IM 4 C 4683"
    const val SAMPLE_CURRENCY = "CNY"
    const val SAMPLE_FX_RATE = 222.52995

    val sampleItems = listOf(
        InvoiceItemInput(
            id = "rra-sample-item-2",
            description = "New Motorcycle Converter (12V)",
            hsCode = "87141000",
            quantity = "100",
            unit = "PC",
            unitPrice = "15.36",
            netMassKg = "200",
            importDutyPercent = 10.0,
            excisePercent = 0.0
        )
    )

    val sampleTransport = TransportConfig(
        freightForwarderFee = "7580",
        freightFeeCurrency = FeeCurrency.RWF,
        localTransportFee = "0",
        localFeeCurrency = FeeCurrency.RWF
    )

    val sampleTaxRates = TaxRatesConfig(
        vatPercent = 18.0,
        whtPercent = 5.0,
        auoPercent = 0.20,
        qifPercent = 0.20,
        idlPercent = 1.50,
        insurancePercent = 1.0,
        handlingPerKgRwf = 10.0,
        applyInsurance = true,
        applyWht = true,
        includeFreightInCif = true
    )

    /**
     * Multi-item starter sample so users immediately see value-based transport sharing in action
     * if they want to explore before typing their own invoice.
     */
    val multiItemDemoItems = listOf(
        InvoiceItemInput(
            id = "demo-1",
            description = "Motorcycle Converter 12V",
            hsCode = "87141000",
            quantity = "100",
            unit = "PC",
            unitPrice = "15.36",
            netMassKg = "200",
            importDutyPercent = 10.0
        ),
        InvoiceItemInput(
            id = "demo-2",
            description = "LED Headlight Assembly",
            hsCode = "85122000",
            quantity = "50",
            unit = "SET",
            unitPrice = "18.00",
            netMassKg = "75",
            importDutyPercent = 25.0
        )
    )
}
