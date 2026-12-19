package com.example

import com.example.domain.FeeCurrency
import com.example.domain.InvoiceItemInput
import com.example.domain.RraSamplePresets
import com.example.domain.RraTaxCalculator
import com.example.domain.TransportConfig
import org.junit.Assert.assertEquals
import org.junit.Test

class RraTaxCalculatorTest {

    @Test
    fun matchesAttachedRraSampleDeclarationExactly() {
        val summary = RraTaxCalculator.calculate(
            currencyCode = RraSamplePresets.SAMPLE_CURRENCY,
            exchangeRateToRwf = RraSamplePresets.SAMPLE_FX_RATE,
            items = RraSamplePresets.sampleItems,
            transport = RraSamplePresets.sampleTransport,
            taxRates = RraSamplePresets.sampleTaxRates
        )

        val item = summary.items.single()
        assertEquals(341_806L, item.fobRwf)
        assertEquals(7_580L, item.allocatedFreightRwf)
        assertEquals(349_386L, item.cfrRwf)
        assertEquals(3_494L, item.insuranceRwf)
        assertEquals(352_880L, item.cifRwf)

        assertEquals(35_288L, item.c02ImportDutyRwf)
        assertEquals(390_168L, item.v02BaseRwf)
        assertEquals(70_230L, item.v02VatRwf)
        assertEquals(17_644L, item.w01WhtRwf)
        assertEquals(706L, item.auoLevyRwf)
        assertEquals(699L, item.qifFeeRwf)
        assertEquals(5_293L, item.idlLevyRwf)
        assertEquals(129_860L, item.totalTaxesRwf)
        assertEquals(129_860L, summary.totalTaxesRwf)
    }

    @Test
    fun allocatesFreightAndLocalTransportByValueWithExactSum() {
        val items = listOf(
            InvoiceItemInput(description = "Item A", quantity = "10", unitPrice = "10", importDutyPercent = 10.0), // 100
            InvoiceItemInput(description = "Item B", quantity = "10", unitPrice = "20", importDutyPercent = 25.0), // 200
            InvoiceItemInput(description = "Item C", quantity = "10", unitPrice = "70", importDutyPercent = 0.0)   // 700
        )
        val transport = TransportConfig(
            freightForwarderFee = "10001",
            freightFeeCurrency = FeeCurrency.RWF,
            localTransportFee = "5000",
            localFeeCurrency = FeeCurrency.RWF
        )

        val summary = RraTaxCalculator.calculate(
            currencyCode = "USD",
            exchangeRateToRwf = 1000.0,
            items = items,
            transport = transport,
            taxRates = RraSamplePresets.sampleTaxRates
        )

        assertEquals(10_001L, summary.items.sumOf { it.allocatedFreightRwf })
        assertEquals(5_000L, summary.items.sumOf { it.allocatedLocalTransportRwf })
        assertEquals(10.0, summary.items[0].valueSharePercent, 0.001)
        assertEquals(20.0, summary.items[1].valueSharePercent, 0.001)
        assertEquals(70.0, summary.items[2].valueSharePercent, 0.001)
        assertEquals(500L, summary.items[0].allocatedLocalTransportRwf)
        assertEquals(1_000L, summary.items[1].allocatedLocalTransportRwf)
        assertEquals(3_500L, summary.items[2].allocatedLocalTransportRwf)
    }
}
