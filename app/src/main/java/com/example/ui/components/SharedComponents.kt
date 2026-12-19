package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.FxRateInfo
import com.example.domain.InvoiceItemInput
import com.example.domain.RateSource
import com.example.domain.RraTaxCalculator
import com.example.domain.SupportedCurrency
import com.example.domain.TaxComponent
import com.example.ui.theme.NumericStyleMedium
import com.example.ui.theme.NumericStyleSmall

@Composable
fun CostCompositionBar(
    goodsRwf: Long,
    taxesRwf: Long,
    freightAndInsRwf: Long,
    localTransportRwf: Long,
    goodsColor: Color,
    taxesColor: Color,
    freightColor: Color,
    localColor: Color,
    modifier: Modifier = Modifier
) {
    val total = (goodsRwf + taxesRwf + freightAndInsRwf + localTransportRwf).coerceAtLeast(1L).toFloat()
    val goodsFrac = goodsRwf / total
    val taxesFrac = taxesRwf / total
    val freightFrac = freightAndInsRwf / total
    val localFrac = localTransportRwf / total

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(12.dp)
            .clip(RoundedCornerShape(6.dp))
    ) {
        val gap = if (goodsRwf + taxesRwf + freightAndInsRwf + localTransportRwf > 0) 3.dp.toPx() else 0f
        val segments = listOf(
            goodsFrac to goodsColor,
            taxesFrac to taxesColor,
            freightFrac to freightColor,
            localFrac to localColor
        ).filter { it.first > 0.002f }

        if (segments.isEmpty()) {
            drawRoundRect(
                color = Color.Gray.copy(alpha = 0.25f),
                cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
            )
            return@Canvas
        }

        val totalGap = gap * (segments.size - 1)
        val usableWidth = (size.width - totalGap).coerceAtLeast(1f)
        var x = 0f
        segments.forEach { (frac, color) ->
            val w = (frac * usableWidth).coerceAtLeast(2f)
            drawRoundRect(
                color = color,
                topLeft = Offset(x, 0f),
                size = Size(w, size.height),
                cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
            )
            x += w + gap
        }
    }
}

@Composable
fun TaxBox47Table(
    lines: List<TaxComponent>,
    totalLabel: String = "Total Taxes",
    totalAmountRwf: Long,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("TYPE", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1.4f))
                Text("TAX BASE", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.End, modifier = Modifier.weight(1.1f))
                Text("RATE", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.End, modifier = Modifier.weight(0.75f))
                Text("AMOUNT", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.End, modifier = Modifier.weight(1.05f))
            }
            Spacer(modifier = Modifier.height(6.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            lines.forEach { line ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1.4f)) {
                        Text(
                            text = line.code,
                            style = NumericStyleSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = line.label,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Text(
                        text = RraTaxCalculator.formatRwf(line.taxBaseRwf, includeSymbol = false),
                        style = NumericStyleSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.End,
                        modifier = Modifier.weight(1.1f)
                    )
                    Text(
                        text = RraTaxCalculator.formatPercent(line.ratePercent, 2),
                        style = NumericStyleSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.End,
                        modifier = Modifier.weight(0.75f)
                    )
                    Text(
                        text = RraTaxCalculator.formatRwf(line.amountRwf, includeSymbol = false),
                        style = NumericStyleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.End,
                        modifier = Modifier.weight(1.05f)
                    )
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
            }

            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = totalLabel,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.secondary
                )
                Text(
                    text = RraTaxCalculator.formatRwf(totalAmountRwf),
                    style = NumericStyleMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.secondary
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditItemBottomSheet(
    initialItem: InvoiceItemInput?,
    currencyCode: String,
    onDismiss: () -> Unit,
    onSave: (InvoiceItemInput) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var description by remember(initialItem) { mutableStateOf(initialItem?.description ?: "") }
    var hsCode by remember(initialItem) { mutableStateOf(initialItem?.hsCode ?: "") }
    var quantity by remember(initialItem) { mutableStateOf(initialItem?.quantity ?: "1") }
    var unit by remember(initialItem) { mutableStateOf(initialItem?.unit ?: "PC") }
    var unitPrice by remember(initialItem) { mutableStateOf(initialItem?.unitPrice ?: "") }
    var netMassKg by remember(initialItem) { mutableStateOf(initialItem?.netMassKg ?: "") }
    var dutyPercent by remember(initialItem) { mutableStateOf(initialItem?.importDutyPercent ?: 10.0) }
    var customDutyText by remember(initialItem) {
        mutableStateOf(
            (initialItem?.importDutyPercent ?: 10.0).let {
                if (it % 1.0 == 0.0) it.toInt().toString() else it.toString()
            }
        )
    }
    var exciseText by remember(initialItem) {
        mutableStateOf(
            (initialItem?.excisePercent ?: 0.0).let {
                if (it == 0.0) "" else if (it % 1.0 == 0.0) it.toInt().toString() else it.toString()
            }
        )
    }

    val unitChoices = listOf("PC", "SET", "BOX", "KG", "PAIR", "PACK", "MTR", "UNIT")
    val dutyBands = listOf(0.0, 10.0, 25.0, 35.0)

    val previewLineTotal = RraTaxCalculator.parsePositiveDouble(quantity) * RraTaxCalculator.parsePositiveDouble(unitPrice)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (initialItem == null) "Add Invoice Line" else "Edit Invoice Line",
                    style = MaterialTheme.typography.titleLarge
                )
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close editor")
                }
            }

            OutlinedTextField(
                value = description,
                onValueChange = { description = it },
                label = { Text("Item description") },
                placeholder = { Text("e.g. Motorcycle Converter 12V") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("item_description_input")
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = hsCode,
                    onValueChange = { hsCode = it.filter { ch -> ch.isDigit() || ch == '.' }.take(12) },
                    label = { Text("HS Code (opt)") },
                    placeholder = { Text("87141000") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = netMassKg,
                    onValueChange = { netMassKg = it },
                    label = { Text("Net mass (kg)") },
                    placeholder = { Text("200") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.weight(1f)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = quantity,
                    onValueChange = { quantity = it },
                    label = { Text("Quantity") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier
                        .weight(0.85f)
                        .testTag("item_quantity_input")
                )
                OutlinedTextField(
                    value = unitPrice,
                    onValueChange = { unitPrice = it },
                    label = { Text("Unit price ($currencyCode)") },
                    placeholder = { Text("0.00") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier
                        .weight(1.15f)
                        .testTag("item_unit_price_input")
                )
            }

            // Unit selector chips
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                unitChoices.forEach { u ->
                    FilterChip(
                        selected = unit == u,
                        onClick = { unit = u },
                        label = { Text(u) }
                    )
                }
            }

            Text(
                text = "Import Duty Rate (C02 — EAC Tariff)",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                dutyBands.forEach { band ->
                    val label = "${band.toInt()}%"
                    FilterChip(
                        selected = dutyPercent == band,
                        onClick = {
                            dutyPercent = band
                            customDutyText = band.toInt().toString()
                        },
                        label = { Text(label) }
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = customDutyText,
                    onValueChange = {
                        customDutyText = it
                        dutyPercent = RraTaxCalculator.parsePositiveDouble(it)
                    },
                    label = { Text("Custom C02 (%)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = exciseText,
                    onValueChange = { exciseText = it },
                    label = { Text("Excise % (opt)") },
                    placeholder = { Text("0") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.weight(1f)
                )
            }

            // Line total preview
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Line Subtotal ($currencyCode)",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "${RraTaxCalculator.formatForeign(previewLineTotal)} $currencyCode",
                        style = NumericStyleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            Button(
                onClick = {
                    val result = (initialItem ?: InvoiceItemInput()).copy(
                        description = description.trim(),
                        hsCode = hsCode.trim(),
                        quantity = quantity.trim().ifBlank { "1" },
                        unit = unit,
                        unitPrice = unitPrice.trim().ifBlank { "0" },
                        netMassKg = netMassKg.trim(),
                        importDutyPercent = dutyPercent,
                        excisePercent = RraTaxCalculator.parsePositiveDouble(exciseText)
                    )
                    onSave(result)
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("save_item_button")
            ) {
                Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(if (initialItem == null) "Add to Invoice" else "Update Line")
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CurrencyAndFxBottomSheet(
    currentCurrency: String,
    currentRate: Double,
    rateSource: RateSource,
    isRefreshing: Boolean,
    allRates: Map<String, FxRateInfo>,
    onDismiss: () -> Unit,
    onSelectCurrency: (String) -> Unit,
    onApplyManualRate: (Double) -> Unit,
    onUseLiveRate: () -> Unit,
    onRefreshLive: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var manualRateInput by remember(currentCurrency, currentRate) {
        mutableStateOf(
            if (currentRate == 0.0) "" else String.format(java.util.Locale.US, "%.2f", currentRate)
        )
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Currency & Exchange Rate", style = MaterialTheme.typography.titleLarge)
                    Text(
                        text = "Live market rates or custom RRA weekly rate",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = onRefreshLive, enabled = !isRefreshing) {
                    if (isRefreshing) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                    } else {
                        Icon(Icons.Rounded.Refresh, contentDescription = "Refresh live rates")
                    }
                }
            }

            LazyVerticalGrid(
                columns = GridCells.Fixed(3),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(216.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(SupportedCurrency.entries) { cur ->
                    val selected = cur.code == currentCurrency
                    val rateVal = allRates[cur.code]?.rateToRwf ?: cur.fallbackRwfRate
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(
                            width = if (selected) 1.5.dp else 1.dp,
                            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                onSelectCurrency(cur.code)
                                manualRateInput = String.format(java.util.Locale.US, "%.2f", rateVal)
                            }
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp)) {
                            Text(
                                text = if (cur.code == "CNY") "CNY / RMB" else cur.code,
                                style = MaterialTheme.typography.titleSmall,
                                color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = if (cur.code == "RWF") "Base" else RraTaxCalculator.formatRate(rateVal),
                                style = NumericStyleSmall,
                                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            if (currentCurrency != "RWF") {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Override Rate (1 $currentCurrency → RWF)",
                        style = MaterialTheme.typography.titleSmall
                    )
                    Surface(
                        shape = CircleShape,
                        color = when (rateSource) {
                            RateSource.LIVE -> MaterialTheme.colorScheme.primaryContainer
                            RateSource.MANUAL -> MaterialTheme.colorScheme.secondaryContainer
                            RateSource.CACHED -> MaterialTheme.colorScheme.surfaceContainerHigh
                        }
                    ) {
                        Text(
                            text = rateSource.label,
                            style = MaterialTheme.typography.labelSmall,
                            color = when (rateSource) {
                                RateSource.LIVE -> MaterialTheme.colorScheme.onPrimaryContainer
                                RateSource.MANUAL -> MaterialTheme.colorScheme.onSecondaryContainer
                                RateSource.CACHED -> MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = manualRateInput,
                        onValueChange = { manualRateInput = it },
                        label = { Text("RWF per 1 $currentCurrency") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("manual_fx_rate_input")
                    )
                    Button(
                        onClick = {
                            val parsed = RraTaxCalculator.parsePositiveDouble(manualRateInput)
                            if (parsed > 0.0) {
                                onApplyManualRate(parsed)
                                onDismiss()
                            }
                        },
                        modifier = Modifier.height(52.dp)
                    ) {
                        Text("Apply")
                    }
                }

                if (rateSource == RateSource.MANUAL) {
                    OutlinedButton(
                        onClick = {
                            onUseLiveRate()
                            onDismiss()
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                    ) {
                        Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Reset to Live Market Rate")
                    }
                }
            }
        }
    }
}

@Composable
fun SaveInvoiceDialog(
    initialTitle: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var title by remember { mutableStateOf(initialTitle) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Save Calculation") },
        text = {
            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("Invoice / Declaration reference") },
                placeholder = { Text("e.g. Kigali Container #42") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("save_invoice_title_input")
            )
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(title) },
                modifier = Modifier.testTag("confirm_save_invoice_button")
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@Composable
fun LegendDot(color: Color, label: String, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(color)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
