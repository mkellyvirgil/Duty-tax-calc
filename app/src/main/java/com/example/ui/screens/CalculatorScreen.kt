package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.CurrencyExchange
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.FeeCurrency
import com.example.domain.InvoiceItemInput
import com.example.domain.ItemCalculationResult
import com.example.domain.RateSource
import com.example.domain.RraTaxCalculator
import com.example.domain.TaxRatesConfig
import com.example.ui.DutyCalcUiState
import com.example.ui.components.CostCompositionBar
import com.example.ui.components.LegendDot
import com.example.ui.components.TaxBox47Table
import com.example.ui.theme.LocalDutyCalcExtras
import com.example.ui.theme.NumericStyleLarge
import com.example.ui.theme.NumericStyleMedium
import com.example.ui.theme.NumericStyleSmall

@Composable
fun CalculatorScreen(
    uiState: DutyCalcUiState,
    onOpenCurrencySheet: () -> Unit,
    onRefreshRates: () -> Unit,
    onRateInlineChange: (String) -> Unit,
    onFreightChange: (String) -> Unit,
    onToggleFreightCurrency: () -> Unit,
    onLocalTransportChange: (String) -> Unit,
    onToggleLocalCurrency: () -> Unit,
    onUpdateTaxRates: ((TaxRatesConfig) -> TaxRatesConfig) -> Unit,
    onAddItem: () -> Unit,
    onUpdateItemInline: (String, (InvoiceItemInput) -> InvoiceItemInput) -> Unit,
    onEditItem: (InvoiceItemInput) -> Unit,
    onDuplicateItem: (InvoiceItemInput) -> Unit,
    onDeleteItem: (String) -> Unit,
    onToggleExpandItem: (String) -> Unit,
    onLoadRraSample: () -> Unit,
    onClearInvoice: () -> Unit,
    onSaveClick: () -> Unit,
    onShareClick: () -> Unit,
    contentPadding: PaddingValues = PaddingValues(0.dp)
) {
    val extras = LocalDutyCalcExtras.current
    var showValuationOptions by remember { mutableStateOf(false) }
    val currencyLabel = if (uiState.currencyCode == "CNY") "RMB" else uiState.currencyCode
    var rateText by remember { mutableStateOf(formatEditableRate(uiState.exchangeRateToRwf)) }
    androidx.compose.runtime.LaunchedEffect(uiState.currencyCode, uiState.exchangeRateToRwf, uiState.rateSource) {
        val currentParsed = RraTaxCalculator.parsePositiveDouble(rateText)
        if (uiState.rateSource != RateSource.MANUAL || kotlin.math.abs(currentParsed - uiState.exchangeRateToRwf) > 0.001) {
            rateText = formatEditableRate(uiState.exchangeRateToRwf)
        }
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
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 104.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Compact top header
            item(key = "header") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "DutyCalc",
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "${uiState.declarationTitle} • ${uiState.items.size} line${if (uiState.items.size == 1) "" else "s"}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = onSaveClick,
                            modifier = Modifier.testTag("save_declaration_button")
                        ) {
                            Icon(
                                Icons.Rounded.Save,
                                contentDescription = "Save invoice calculation",
                                tint = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        IconButton(
                            onClick = onShareClick,
                            modifier = Modifier.testTag("share_report_button")
                        ) {
                            Icon(
                                Icons.Rounded.Share,
                                contentDescription = "Share landed cost report",
                                tint = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }

            // Hero live summary card
            item(key = "hero") {
                val summary = uiState.summary
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = Color.Transparent,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .background(extras.heroGradient)
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Top
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "TOTAL LANDED COST",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Color(0xFF9CD3C1)
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = RraTaxCalculator.formatRwf(summary.grandLandedCostRwf),
                                    style = NumericStyleLarge,
                                    color = Color.White,
                                    maxLines = 1
                                )
                                Text(
                                    text = "CIF ${RraTaxCalculator.formatRwf(summary.totalCifRwf)} • Tax/CIF ${RraTaxCalculator.formatPercent(summary.effectiveTaxRateOnCifPercent, 1)}",
                                    style = NumericStyleSmall,
                                    color = Color(0xFFC5D5E0)
                                )
                            }

                            // Interactive Currency + Live FX Pill
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = Color.White.copy(alpha = 0.12f),
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.18f)),
                                modifier = Modifier
                                    .clickable(onClick = onOpenCurrencySheet)
                                    .testTag("currency_fx_pill")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    if (uiState.isRefreshingRates) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(14.dp),
                                            strokeWidth = 2.dp,
                                            color = Color(0xFF8CF2CB)
                                        )
                                    } else {
                                        Icon(
                                            Icons.Rounded.CurrencyExchange,
                                            contentDescription = "Change currency and exchange rate",
                                            tint = Color(0xFF8CF2CB),
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                    Column(horizontalAlignment = Alignment.End) {
                                        Text(
                                            text = if (uiState.currencyCode == "CNY") "RMB" else uiState.currencyCode,
                                            style = MaterialTheme.typography.labelLarge,
                                            color = Color.White
                                        )
                                        Text(
                                            text = if (uiState.currencyCode == "RWF") "1.00" else RraTaxCalculator.formatRate(uiState.exchangeRateToRwf),
                                            style = NumericStyleSmall,
                                            color = when (uiState.rateSource) {
                                                RateSource.LIVE -> Color(0xFF8CF2CB)
                                                RateSource.MANUAL -> Color(0xFFFFD896)
                                                RateSource.CACHED -> Color(0xFFC5D5E0)
                                            }
                                        )
                                    }
                                }
                            }
                        }

                        // Stacked cost composition bar
                        CostCompositionBar(
                            goodsRwf = summary.totalFobRwf,
                            taxesRwf = summary.totalTaxesRwf,
                            freightAndInsRwf = summary.totalFreightForwarderRwf + summary.totalInsuranceRwf,
                            localTransportRwf = summary.totalLocalTransportRwf,
                            goodsColor = Color(0xFF22C58B),
                            taxesColor = Color(0xFFF5A623),
                            freightColor = Color(0xFF4CC3F7),
                            localColor = Color(0xFFA78BFA)
                        )

                        // Metric tiles
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            HeroStatTile(
                                label = "Goods",
                                value = RraTaxCalculator.formatRwf(summary.totalFobRwf, false),
                                dotColor = Color(0xFF22C58B),
                                modifier = Modifier.weight(1f)
                            )
                            HeroStatTile(
                                label = "RRA Taxes",
                                value = RraTaxCalculator.formatRwf(summary.totalTaxesRwf, false),
                                dotColor = Color(0xFFF5A623),
                                modifier = Modifier.weight(1f)
                            )
                            HeroStatTile(
                                label = "Transport",
                                value = RraTaxCalculator.formatRwf(
                                    summary.totalFreightForwarderRwf + summary.totalLocalTransportRwf + summary.totalInsuranceRwf,
                                    false
                                ),
                                dotColor = Color(0xFF4CC3F7),
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            // Quick utility action chips
            item(key = "quick_actions") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = false,
                        onClick = onLoadRraSample,
                        label = { Text("Load RRA Sample (IM 4)") },
                        leadingIcon = {
                            Icon(Icons.Rounded.Verified, contentDescription = null, modifier = Modifier.size(16.dp))
                        },
                        modifier = Modifier.testTag("load_rra_sample_chip")
                    )
                    FilterChip(
                        selected = false,
                        onClick = onRefreshRates,
                        label = { Text(if (uiState.isRefreshingRates) "Updating FX..." else "Refresh FX Rate") },
                        leadingIcon = {
                            Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                        },
                        modifier = Modifier.testTag("refresh_fx_chip")
                    )
                    FilterChip(
                        selected = false,
                        onClick = onClearInvoice,
                        label = { Text("New Blank") },
                        modifier = Modifier.testTag("new_blank_chip")
                    )
                }
            }

            // Rate, Freight Forwarder & Local Transport Card (shared by value)
            item(key = "transport") {
                val freightCurLabel = if (uiState.transport.freightFeeCurrency == FeeCurrency.RWF) "RWF" else currencyLabel
                val localCurLabel = if (uiState.transport.localFeeCurrency == FeeCurrency.RWF) "RWF" else currencyLabel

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
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(MaterialTheme.colorScheme.tertiaryContainer),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        Icons.Rounded.LocalShipping,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.tertiary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                Column {
                                    Text("Rate & Transport Fees", style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        "Transport is shared across all lines by value",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            IconButton(
                                onClick = { showValuationOptions = !showValuationOptions },
                                modifier = Modifier.testTag("toggle_valuation_options_button")
                            ) {
                                Icon(
                                    Icons.Rounded.Tune,
                                    contentDescription = "Customs valuation options",
                                    tint = if (showValuationOptions) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        // Direct Exchange Rate input row (1 RMB -> RWF)
                        if (uiState.currencyCode != "RWF") {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                OutlinedTextField(
                                    value = rateText,
                                    onValueChange = { next ->
                                        rateText = next
                                        onRateInlineChange(next)
                                    },
                                    label = { Text("Rate (1 $currencyLabel → RWF)") },
                                    placeholder = { Text("195.00") },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    trailingIcon = {
                                        Surface(
                                            shape = CircleShape,
                                            color = when (uiState.rateSource) {
                                                RateSource.LIVE -> MaterialTheme.colorScheme.primaryContainer
                                                RateSource.MANUAL -> MaterialTheme.colorScheme.secondaryContainer
                                                RateSource.CACHED -> MaterialTheme.colorScheme.surfaceContainerHigh
                                            },
                                            modifier = Modifier.padding(end = 8.dp)
                                        ) {
                                            Text(
                                                text = uiState.rateSource.label,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = when (uiState.rateSource) {
                                                    RateSource.LIVE -> MaterialTheme.colorScheme.onPrimaryContainer
                                                    RateSource.MANUAL -> MaterialTheme.colorScheme.onSecondaryContainer
                                                    RateSource.CACHED -> MaterialTheme.colorScheme.onSurfaceVariant
                                                },
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                            )
                                        }
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("inline_exchange_rate_input")
                                )
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                    modifier = Modifier.height(52.dp)
                                ) {
                                    IconButton(
                                        onClick = onRefreshRates,
                                        enabled = !uiState.isRefreshingRates,
                                        modifier = Modifier.testTag("inline_refresh_rate_button")
                                    ) {
                                        if (uiState.isRefreshingRates) {
                                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                                        } else {
                                            Icon(
                                                Icons.Rounded.Refresh,
                                                contentDescription = "Fetch latest live exchange rate",
                                                tint = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedTextField(
                                value = uiState.transport.freightForwarderFee,
                                onValueChange = onFreightChange,
                                label = { Text("Freight Forwarder") },
                                placeholder = { Text("0") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                trailingIcon = {
                                    TextButton(
                                        onClick = onToggleFreightCurrency,
                                        contentPadding = PaddingValues(horizontal = 8.dp),
                                        modifier = Modifier.testTag("toggle_freight_currency_button")
                                    ) {
                                        Text(
                                            text = freightCurLabel,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("freight_forwarder_input")
                            )

                            OutlinedTextField(
                                value = uiState.transport.localTransportFee,
                                onValueChange = onLocalTransportChange,
                                label = { Text("Local Transport") },
                                placeholder = { Text("0") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                trailingIcon = {
                                    TextButton(
                                        onClick = onToggleLocalCurrency,
                                        contentPadding = PaddingValues(horizontal = 8.dp),
                                        modifier = Modifier.testTag("toggle_local_currency_button")
                                    ) {
                                        Text(
                                            text = localCurLabel,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("local_transport_input")
                            )
                        }

                        // Expandable RRA valuation rules
                        AnimatedVisibility(
                            visible = showValuationOptions,
                            enter = expandVertically() + fadeIn(),
                            exit = shrinkVertically() + fadeOut()
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 4.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                ValuationSwitchRow(
                                    title = "Include freight in CIF tax base",
                                    subtitle = "Standard RRA customs valuation (local transport stays post-clearance)",
                                    checked = uiState.taxRates.includeFreightInCif,
                                    onCheckedChange = { checked -> onUpdateTaxRates { it.copy(includeFreightInCif = checked) } }
                                )
                                ValuationSwitchRow(
                                    title = "Add 1% customs insurance",
                                    subtitle = "Matches ASYCUDA Box 44 insurance adjustment & QIF base",
                                    checked = uiState.taxRates.applyInsurance,
                                    onCheckedChange = { checked -> onUpdateTaxRates { it.copy(applyInsurance = checked) } }
                                )
                                ValuationSwitchRow(
                                    title = "Apply W01 Withholding Tax (5%)",
                                    subtitle = "Turn off if importer holds WHT exemption / Quitus Fiscal",
                                    checked = uiState.taxRates.applyWht,
                                    onCheckedChange = { checked -> onUpdateTaxRates { it.copy(applyWht = checked) } }
                                )
                            }
                        }
                    }
                }
            }

            // Section header for Invoice Line Items
            item(key = "items_header") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Invoice Lines (${uiState.items.size})",
                            style = MaterialTheme.typography.titleLarge
                        )
                        Text(
                            text = "Tap any line to inspect full RRA Box 47 tax breakdown",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    OutlinedButton(
                        onClick = onAddItem,
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                        modifier = Modifier.testTag("add_line_inline_button")
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Add Line")
                    }
                }
            }

            if (uiState.items.isEmpty()) {
                item(key = "empty_items") {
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
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                Icons.Rounded.ReceiptLong,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(40.dp)
                            )
                            Text("No invoice lines yet", style = MaterialTheme.typography.titleMedium)
                            Text(
                                "Add unlimited invoice items or load the attached RRA IM 4 sample to see exact tax calculations.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                OutlinedButton(onClick = onLoadRraSample) {
                                    Text("RRA Sample")
                                }
                                OutlinedButton(onClick = onAddItem) {
                                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Add Line")
                                }
                            }
                        }
                    }
                }
            } else {
                itemsIndexed(
                    items = uiState.summary.items,
                    key = { _, res -> res.item.id }
                ) { index, result ->
                    InvoiceLineCard(
                        index = index,
                        result = result,
                        currencyLabel = currencyLabel,
                        isExpanded = uiState.expandedItemId == result.item.id,
                        onToggleExpand = { onToggleExpandItem(result.item.id) },
                        onUpdateInline = { transform -> onUpdateItemInline(result.item.id, transform) },
                        onEdit = { onEditItem(result.item) },
                        onDuplicate = { onDuplicateItem(result.item) },
                        onDelete = { onDeleteItem(result.item.id) },
                        goodsColor = extras.goodsColor,
                        taxesColor = extras.taxesColor,
                        freightColor = extras.freightColor,
                        localColor = extras.localTransportColor
                    )
                }
            }
        }
    }
}

@Composable
private fun HeroStatTile(
    label: String,
    value: String,
    dotColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = Color.White.copy(alpha = 0.08f),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(dotColor)
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = Color(0xFFC5D5E0),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = value,
                style = NumericStyleSmall.copy(fontWeight = FontWeight.Bold),
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun ValuationSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
            Text(subtitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun InvoiceLineCard(
    index: Int,
    result: ItemCalculationResult,
    currencyLabel: String,
    isExpanded: Boolean,
    onToggleExpand: () -> Unit,
    onUpdateInline: ((InvoiceItemInput) -> InvoiceItemInput) -> Unit,
    onEdit: () -> Unit,
    onDuplicate: () -> Unit,
    onDelete: () -> Unit,
    goodsColor: Color,
    taxesColor: Color,
    freightColor: Color,
    localColor: Color
) {
    val item = result.item

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = if (isExpanded) 1.5.dp else 1.dp,
            color = if (isExpanded) MaterialTheme.colorScheme.primary.copy(alpha = 0.6f) else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("invoice_line_card_$index")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Card Header: Line number + Share % + Live Landed Cost / Unit
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(26.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "${index + 1}",
                            style = NumericStyleSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                    Text(
                        text = "Line ${index + 1} • Share ${RraTaxCalculator.formatPercent(result.valueSharePercent, 1)}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = "${RraTaxCalculator.formatRwf(result.landedCostPerUnitRwf, false)} RWF",
                            style = NumericStyleMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "per ${item.unit}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Direct inline Item Name input
            OutlinedTextField(
                value = item.description,
                onValueChange = { next -> onUpdateInline { it.copy(description = next) } },
                label = { Text("Item name") },
                placeholder = { Text("e.g. Motorcycle Converter 12V") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("inline_item_name_$index")
            )

            // Direct inline Qty + Unit Price in RMB inputs
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = item.quantity,
                    onValueChange = { next -> onUpdateInline { it.copy(quantity = next) } },
                    label = { Text("Qty (${item.unit})") },
                    placeholder = { Text("1") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier
                        .weight(0.75f)
                        .testTag("inline_item_qty_$index")
                )
                OutlinedTextField(
                    value = item.unitPrice,
                    onValueChange = { next -> onUpdateInline { it.copy(unitPrice = next) } },
                    label = { Text("Unit price ($currencyLabel)") },
                    placeholder = { Text("0.00") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier
                        .weight(1.25f)
                        .testTag("inline_item_price_$index")
                )
            }

            // Quick C02 Import Duty % bands row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "C02:",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(end = 2.dp)
                )
                listOf(0.0, 10.0, 25.0, 35.0).forEach { band ->
                    FilterChip(
                        selected = item.importDutyPercent == band,
                        onClick = { onUpdateInline { it.copy(importDutyPercent = band) } },
                        label = { Text("${band.toInt()}%") }
                    )
                }
            }

            // Compact split metrics row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                MiniBreakdownChip(
                    label = "FOB",
                    value = RraTaxCalculator.formatRwf(result.fobRwf, false),
                    dotColor = goodsColor,
                    modifier = Modifier.weight(1f)
                )
                MiniBreakdownChip(
                    label = "Freight+Ins",
                    value = RraTaxCalculator.formatRwf(result.allocatedFreightRwf + result.insuranceRwf, false),
                    dotColor = freightColor,
                    modifier = Modifier.weight(1f)
                )
                MiniBreakdownChip(
                    label = "Local",
                    value = RraTaxCalculator.formatRwf(result.allocatedLocalTransportRwf, false),
                    dotColor = localColor,
                    modifier = Modifier.weight(1f)
                )
                MiniBreakdownChip(
                    label = "Taxes",
                    value = RraTaxCalculator.formatRwf(result.totalTaxesRwf, false),
                    dotColor = taxesColor,
                    modifier = Modifier.weight(1f)
                )
            }

            // Line total summary bar (tappable to toggle Box 47 details)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainer)
                    .clickable(onClick = onToggleExpand)
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = if (isExpanded) "Hide Box 47" else "Box 47 Taxes",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Icon(
                        imageVector = if (isExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                        contentDescription = if (isExpanded) "Hide tax breakdown" else "Show tax breakdown",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                }
                Text(
                    text = "${RraTaxCalculator.formatRwf(result.landedCostTotalRwf)} (+${RraTaxCalculator.formatPercent(result.markupPercent, 1)})",
                    style = NumericStyleSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            AnimatedVisibility(
                visible = isExpanded,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            ValuationDetailRow("Invoice value (FOB)", RraTaxCalculator.formatRwf(result.fobRwf))
                            ValuationDetailRow("Shared freight forwarder", RraTaxCalculator.formatRwf(result.allocatedFreightRwf))
                            ValuationDetailRow("CFR (QIF base)", RraTaxCalculator.formatRwf(result.cfrRwf))
                            ValuationDetailRow("Customs insurance", RraTaxCalculator.formatRwf(result.insuranceRwf))
                            ValuationDetailRow("Statistical value (CIF)", RraTaxCalculator.formatRwf(result.cifRwf), bold = true)
                            if (result.handlingBaseRwf > 0L) {
                                ValuationDetailRow("VAT handling base (net kg)", RraTaxCalculator.formatRwf(result.handlingBaseRwf))
                            }
                            ValuationDetailRow("Shared local transport", RraTaxCalculator.formatRwf(result.allocatedLocalTransportRwf))
                        }
                    }

                    TaxBox47Table(
                        lines = result.taxLines,
                        totalLabel = "Item Total Taxes",
                        totalAmountRwf = result.totalTaxesRwf
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = onEdit,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Edit")
                        }
                        OutlinedButton(
                            onClick = onDuplicate,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Copy")
                        }
                        OutlinedButton(
                            onClick = onDelete,
                            colors = ButtonDefaults.outlinedButtonColors(
                                contentColor = MaterialTheme.colorScheme.error
                            ),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.4f)),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Remove")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MiniBreakdownChip(
    label: String,
    value: String,
    dotColor: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        LegendDot(color = dotColor, label = label)
        Text(
            text = value,
            style = NumericStyleSmall.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun ValuationDetailRow(label: String, value: String, bold: Boolean = false) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall.copy(fontWeight = if (bold) FontWeight.SemiBold else FontWeight.Normal),
            color = if (bold) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = NumericStyleSmall.copy(fontWeight = if (bold) FontWeight.Bold else FontWeight.Medium),
            color = if (bold) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
        )
    }
}

private fun formatEditableRate(rate: Double): String {
    return if (rate <= 0.0) "" else String.format(java.util.Locale.US, "%.2f", rate)
}
