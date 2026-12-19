package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SettingsBrightness
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.SavedDeclarationEntity
import com.example.domain.FxRateInfo
import com.example.domain.RateSource
import com.example.domain.RraTaxCalculator
import com.example.domain.SupportedCurrency
import com.example.domain.TaxRatesConfig
import com.example.domain.ThemeMode
import com.example.ui.DutyCalcUiState
import com.example.ui.theme.NumericStyleMedium
import com.example.ui.theme.NumericStyleSmall
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun HistoryAndSettingsScreen(
    uiState: DutyCalcUiState,
    savedDeclarations: List<SavedDeclarationEntity>,
    allRates: Map<String, FxRateInfo>,
    themeMode: ThemeMode,
    onLoadDeclaration: (SavedDeclarationEntity) -> Unit,
    onDeleteDeclaration: (Long) -> Unit,
    onLoadRraSample: () -> Unit,
    onRefreshRates: () -> Unit,
    onSelectCurrency: (String) -> Unit,
    onSetThemeMode: (ThemeMode) -> Unit,
    onUpdateTaxRates: ((TaxRatesConfig) -> TaxRatesConfig) -> Unit,
    contentPadding: PaddingValues = PaddingValues(0.dp)
) {
    var selectedTab by remember { mutableIntStateOf(0) }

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
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item(key = "title") {
                Column {
                    Text("History & Rates", style = MaterialTheme.typography.headlineMedium)
                    Text(
                        "Saved calculations, live FX rates, and theme preferences",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            item(key = "segmented") {
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    SegmentedButton(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        shape = SegmentedButtonDefaults.itemShape(0, 2),
                        modifier = Modifier.testTag("tab_saved_invoices")
                    ) {
                        Text("Saved (${savedDeclarations.size})")
                    }
                    SegmentedButton(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        shape = SegmentedButtonDefaults.itemShape(1, 2),
                        modifier = Modifier.testTag("tab_rates_theme")
                    ) {
                        Text("Rates & Theme")
                    }
                }
            }

            if (selectedTab == 0) {
                // Built-in RRA Sample Verification card
                item(key = "rra_verification_card") {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(onClick = onLoadRraSample)
                            .testTag("rra_sample_verification_card")
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(
                                Icons.Rounded.Verified,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(28.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text("RRA Sample • IM 4 C 4683", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    "Motorcycle Converter 12V • 100 PC • CIF 352,880 → Taxes 129,860 RWF",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            TextButton(onClick = onLoadRraSample) {
                                Text("Load")
                            }
                        }
                    }
                }

                if (savedDeclarations.isEmpty()) {
                    item(key = "empty_history") {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(28.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.History,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(36.dp)
                                )
                                Text("No saved invoices yet", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    "Tap the Save icon in the Calculator tab to store snapshots on this device.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                } else {
                    items(savedDeclarations, key = { it.id }) { entity ->
                        SavedDeclarationCard(
                            entity = entity,
                            onLoad = { onLoadDeclaration(entity) },
                            onDelete = { onDeleteDeclaration(entity.id) }
                        )
                    }
                }
            } else {
                // Appearance / Dark Mode selector
                item(key = "theme_card") {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text("Appearance", style = MaterialTheme.typography.titleMedium)
                            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                                ThemeMode.entries.forEachIndexed { idx, mode ->
                                    SegmentedButton(
                                        selected = themeMode == mode,
                                        onClick = { onSetThemeMode(mode) },
                                        shape = SegmentedButtonDefaults.itemShape(idx, ThemeMode.entries.size),
                                        icon = {
                                            val icon = when (mode) {
                                                ThemeMode.DARK -> Icons.Rounded.DarkMode
                                                ThemeMode.LIGHT -> Icons.Rounded.LightMode
                                                ThemeMode.SYSTEM -> Icons.Rounded.SettingsBrightness
                                            }
                                            Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp))
                                        },
                                        modifier = Modifier.testTag("theme_${mode.name.lowercase()}_button")
                                    ) {
                                        Text(mode.label)
                                    }
                                }
                            }
                        }
                    }
                }

                // Live FX Rates board
                item(key = "fx_board") {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text("Live Exchange Rates → RWF", style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        text = if (uiState.lastRateUpdateMillis > 0L) {
                                            "Updated ${formatDateTime(uiState.lastRateUpdateMillis)}"
                                        } else {
                                            "Tap Refresh to fetch latest spot rates"
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Button(
                                    onClick = onRefreshRates,
                                    enabled = !uiState.isRefreshingRates,
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                    modifier = Modifier.height(48.dp)
                                ) {
                                    if (uiState.isRefreshingRates) {
                                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                                    } else {
                                        Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                    }
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Refresh")
                                }
                            }

                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                            SupportedCurrency.entries
                                .filter { it != SupportedCurrency.RWF }
                                .forEach { currency ->
                                    val info = allRates[currency.code]
                                    val rate = info?.rateToRwf ?: currency.fallbackRwfRate
                                    val isCurrent = currency.code == uiState.currencyCode
                                    val source = info?.source ?: RateSource.CACHED

                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { onSelectCurrency(currency.code) }
                                            .padding(vertical = 8.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Surface(
                                                shape = RoundedCornerShape(8.dp),
                                                color = if (isCurrent) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh
                                            ) {
                                                Text(
                                                    text = currency.code,
                                                    style = NumericStyleSmall.copy(fontWeight = FontWeight.Bold),
                                                    color = if (isCurrent) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                                )
                                            }
                                            Column {
                                                Text(currency.displayName, style = MaterialTheme.typography.bodyMedium)
                                                Text(
                                                    text = if (isCurrent) "Active invoice currency" else "Tap to use",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = if (isCurrent) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Text(
                                                text = "${RraTaxCalculator.formatRate(rate)} RWF",
                                                style = NumericStyleMedium.copy(fontWeight = FontWeight.SemiBold)
                                            )
                                            Surface(
                                                shape = CircleShape,
                                                color = if (source == RateSource.LIVE) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh
                                            ) {
                                                Text(
                                                    text = source.label,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = if (source == RateSource.LIVE) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                )
                                            }
                                        }
                                    }
                                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                                }
                        }
                    }
                }

                // RRA Statutory Tax Defaults Summary Card
                item(key = "tax_reference") {
                    val tr = uiState.taxRates
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text("RRA Statutory Rates Applied", style = MaterialTheme.typography.titleMedium)
                            RateInfoRow("C02 • Import Duty", "Per line (0 / 10 / 25 / 35%)")
                            RateInfoRow("V02 • VAT", "${tr.vatPercent}% on CIF + C02 + Handling")
                            RateInfoRow("W01 • Withholding Tax", if (tr.applyWht) "${tr.whtPercent}% on CIF" else "Exempt / Off")
                            RateInfoRow("AUO • African Union Levy", "${tr.auoPercent}% on CIF")
                            RateInfoRow("QIF • Quality Inspection", "${tr.qifPercent}% on CFR (excl. Ins.)")
                            RateInfoRow("IDL • Infrastructure Levy", "${tr.idlPercent}% on CIF")
                            RateInfoRow("Customs Insurance", if (tr.applyInsurance) "${tr.insurancePercent}% of CFR" else "Off")
                            RateInfoRow("Handling (V02 Base)", "${tr.handlingPerKgRwf.toInt()} RWF / kg net mass")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SavedDeclarationCard(
    entity: SavedDeclarationEntity,
    onLoad: () -> Unit,
    onDelete: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onLoad)
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = entity.title,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${entity.itemCount} line${if (entity.itemCount == 1) "" else "s"} • ${entity.currencyCode} @ ${RraTaxCalculator.formatRate(entity.exchangeRateToRwf)} • ${formatDateTime(entity.updatedAtMillis)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(4.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = "Taxes: ${RraTaxCalculator.formatRwf(entity.totalTaxesRwf, false)}",
                        style = NumericStyleSmall,
                        color = MaterialTheme.colorScheme.secondary
                    )
                    Text(
                        text = "Landed: ${RraTaxCalculator.formatRwf(entity.grandLandedCostRwf, false)} RWF",
                        style = NumericStyleSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
            IconButton(onClick = onDelete) {
                Icon(
                    Icons.Rounded.DeleteOutline,
                    contentDescription = "Delete saved invoice",
                    tint = MaterialTheme.colorScheme.error
                )
            }
        }
    }
}

@Composable
private fun RateInfoRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = NumericStyleSmall.copy(fontWeight = FontWeight.SemiBold), color = MaterialTheme.colorScheme.onSurface)
    }
}

private fun formatDateTime(millis: Long): String {
    val sdf = SimpleDateFormat("dd MMM, HH:mm", Locale.getDefault())
    return sdf.format(Date(millis))
}
