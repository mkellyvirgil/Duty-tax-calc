package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.RraTaxCalculator
import com.example.domain.TaxComponent
import com.example.ui.DutyCalcUiState
import com.example.ui.components.CostCompositionBar
import com.example.ui.components.LegendDot
import com.example.ui.components.TaxBox47Table
import com.example.ui.theme.LocalDutyCalcExtras
import com.example.ui.theme.NumericStyleLarge
import com.example.ui.theme.NumericStyleMedium
import com.example.ui.theme.NumericStyleSmall

@Composable
fun BreakdownScreen(
    uiState: DutyCalcUiState,
    onCopyReport: () -> Unit,
    onShareReport: () -> Unit,
    contentPadding: PaddingValues = PaddingValues(0.dp)
) {
    val summary = uiState.summary
    val extras = LocalDutyCalcExtras.current

    val declarationTaxLines = buildList {
        add(TaxComponent("C02", "Import Duty", summary.totalCifRwf, if (summary.totalCifRwf > 0) summary.totalC02Rwf * 100.0 / summary.totalCifRwf else 0.0, summary.totalC02Rwf))
        if (summary.totalExciseRwf > 0L) {
            add(TaxComponent("EXC", "Excise Duty", summary.totalCifRwf + summary.totalC02Rwf, 0.0, summary.totalExciseRwf))
        }
        add(TaxComponent("V02", "VAT", summary.items.sumOf { it.v02BaseRwf }, uiState.taxRates.vatPercent, summary.totalV02Rwf))
        add(TaxComponent("W01", "Withholding Tax", summary.totalCifRwf, if (uiState.taxRates.applyWht) uiState.taxRates.whtPercent else 0.0, summary.totalW01Rwf))
        add(TaxComponent("AUO", "African Union Levy", summary.totalCifRwf, uiState.taxRates.auoPercent, summary.totalAuoRwf))
        add(TaxComponent("QIF", "Quality Inspection", summary.totalCfrRwf, uiState.taxRates.qifPercent, summary.totalQifRwf))
        add(TaxComponent("IDL", "Infrastructure Levy", summary.totalCifRwf, uiState.taxRates.idlPercent, summary.totalIdlRwf))
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(contentPadding),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item(key = "title") {
                Column {
                    Text("Declaration Breakdown", style = MaterialTheme.typography.headlineMedium)
                    Text(
                        text = "${uiState.declarationTitle} • 1 ${summary.currencyCode} = ${RraTaxCalculator.formatRate(summary.exchangeRateToRwf)} RWF",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Composition card
            item(key = "composition") {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Column {
                            Text(
                                text = "GRAND LANDED COST",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = RraTaxCalculator.formatRwf(summary.grandLandedCostRwf),
                                style = NumericStyleLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "Markup over invoice FOB: +${RraTaxCalculator.formatPercent(summary.effectiveMarkupOverFobPercent, 1)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        CostCompositionBar(
                            goodsRwf = summary.totalFobRwf,
                            taxesRwf = summary.totalTaxesRwf,
                            freightAndInsRwf = summary.totalFreightForwarderRwf + summary.totalInsuranceRwf,
                            localTransportRwf = summary.totalLocalTransportRwf,
                            goodsColor = extras.goodsColor,
                            taxesColor = extras.taxesColor,
                            freightColor = extras.freightColor,
                            localColor = extras.localTransportColor
                        )

                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            SummaryShareRow("Goods Value (FOB)", summary.totalFobRwf, summary.grandLandedCostRwf, extras.goodsColor)
                            SummaryShareRow("Total RRA Taxes", summary.totalTaxesRwf, summary.grandLandedCostRwf, extras.taxesColor)
                            SummaryShareRow("Freight Forwarder + Ins.", summary.totalFreightForwarderRwf + summary.totalInsuranceRwf, summary.grandLandedCostRwf, extras.freightColor)
                            SummaryShareRow("Local Transport", summary.totalLocalTransportRwf, summary.grandLandedCostRwf, extras.localTransportColor)
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = onCopyReport,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("copy_report_button")
                            ) {
                                Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Copy")
                            }
                            Button(
                                onClick = onShareReport,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("share_breakdown_button")
                            ) {
                                Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Share Report")
                            }
                        }
                    }
                }
            }

            // Box 47 Declaration Totals Table
            item(key = "box47_totals") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "RRA Box 47 Summary (All Items)",
                        style = MaterialTheme.typography.titleLarge
                    )
                    TaxBox47Table(
                        lines = declarationTaxLines,
                        totalLabel = "Total Declaration Taxes",
                        totalAmountRwf = summary.totalTaxesRwf
                    )
                }
            }

            // Item-by-Item Unit Cost Comparison
            item(key = "per_unit_header") {
                Text(
                    text = "Landed Cost Per Item & Unit",
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }

            itemsIndexed(
                items = summary.items,
                key = { _, item -> "summary-${item.item.id}" }
            ) { index, res ->
                val name = res.item.description.ifBlank { "Item ${index + 1}" }
                val qty = res.quantityValue.coerceAtLeast(1.0)
                val fobPerUnit = (res.fobRwf / qty).toLong()
                val transportPerUnit = ((res.allocatedFreightRwf + res.insuranceRwf + res.allocatedLocalTransportRwf) / qty).toLong()
                val taxPerUnit = (res.totalTaxesRwf / qty).toLong()

                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                Text(
                                    text = "${index + 1}. $name",
                                    style = MaterialTheme.typography.titleMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${res.item.quantity} ${res.item.unit} • Share ${RraTaxCalculator.formatPercent(res.valueSharePercent, 1)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = "${RraTaxCalculator.formatRwf(res.landedCostPerUnitRwf, false)} RWF",
                                    style = NumericStyleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = "per ${res.item.unit}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            UnitColumn("FOB/${res.item.unit}", RraTaxCalculator.formatRwf(fobPerUnit, false), Modifier.weight(1f))
                            UnitColumn("Transp/${res.item.unit}", RraTaxCalculator.formatRwf(transportPerUnit, false), Modifier.weight(1f))
                            UnitColumn("Tax/${res.item.unit}", RraTaxCalculator.formatRwf(taxPerUnit, false), Modifier.weight(1f))
                        }

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(MaterialTheme.colorScheme.surfaceContainer)
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Total Line Cost", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(RraTaxCalculator.formatRwf(res.landedCostTotalRwf), style = NumericStyleSmall.copy(fontWeight = FontWeight.Bold))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SummaryShareRow(
    label: String,
    amountRwf: Long,
    totalRwf: Long,
    dotColor: androidx.compose.ui.graphics.Color
) {
    val pct = if (totalRwf > 0L) amountRwf * 100.0 / totalRwf else 0.0
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        LegendDot(color = dotColor, label = label, modifier = Modifier.weight(1f))
        Text(
            text = RraTaxCalculator.formatPercent(pct, 1),
            style = NumericStyleSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(end = 12.dp)
        )
        Text(
            text = RraTaxCalculator.formatRwf(amountRwf),
            style = NumericStyleSmall.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun UnitColumn(label: String, value: String, modifier: Modifier = Modifier) {
    Column(modifier = modifier) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = NumericStyleSmall.copy(fontWeight = FontWeight.SemiBold))
    }
}
