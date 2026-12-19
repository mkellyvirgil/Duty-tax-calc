package com.example

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Analytics
import androidx.compose.material.icons.outlined.Calculate
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Analytics
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.History
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.domain.InvoiceItemInput
import com.example.ui.DutyCalcViewModel
import com.example.ui.components.CurrencyAndFxBottomSheet
import com.example.ui.components.EditItemBottomSheet
import com.example.ui.components.SaveInvoiceDialog
import com.example.ui.screens.BreakdownScreen
import com.example.ui.screens.CalculatorScreen
import com.example.ui.screens.HistoryAndSettingsScreen
import com.example.ui.theme.DutyCalcTheme
import kotlinx.coroutines.launch

enum class AppTab(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    CALCULATE("calculate", "Calculate", Icons.Rounded.Calculate, Icons.Outlined.Calculate),
    BREAKDOWN("breakdown", "Breakdown", Icons.Rounded.Analytics, Icons.Outlined.Analytics),
    HISTORY("history", "History", Icons.Rounded.History, Icons.Outlined.History)
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            DutyCalcApp()
        }
    }
}

@Composable
fun DutyCalcApp(viewModel: DutyCalcViewModel = viewModel()) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val savedDeclarations by viewModel.savedDeclarations.collectAsStateWithLifecycle()
    val allRates by viewModel.allRates.collectAsStateWithLifecycle()
    val themeMode by viewModel.themeMode.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    var currentTab by rememberSaveable { mutableStateOf(AppTab.CALCULATE) }
    var editingItem by remember { mutableStateOf<InvoiceItemInput?>(null) }
    var showItemSheet by remember { mutableStateOf(false) }
    var showCurrencySheet by remember { mutableStateOf(false) }
    var showSaveDialog by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        viewModel.events.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    // Back press on secondary tabs returns smoothly to Calculator workspace
    BackHandler(enabled = currentTab != AppTab.CALCULATE) {
        currentTab = AppTab.CALCULATE
    }

    fun shareReport() {
        val text = viewModel.buildShareReport()
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "RRA DutyCalc Report — ${uiState.declarationTitle}")
            putExtra(Intent.EXTRA_TEXT, text)
        }
        context.startActivity(Intent.createChooser(intent, "Share DutyCalc Report"))
    }

    fun copyReport() {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.setPrimaryClip(ClipData.newPlainText("DutyCalc Report", viewModel.buildShareReport()))
        scope.launch { snackbarHostState.showSnackbar("Copied full landed cost report") }
    }

    DutyCalcTheme(themeMode = themeMode) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useRail = maxWidth >= 640.dp

            Scaffold(
                containerColor = MaterialTheme.colorScheme.background,
                contentWindowInsets = WindowInsets.safeDrawing,
                snackbarHost = { SnackbarHost(snackbarHostState) },
                floatingActionButton = {
                    if (currentTab == AppTab.CALCULATE) {
                        ExtendedFloatingActionButton(
                            onClick = { viewModel.addBlankLine() },
                            icon = { Icon(Icons.Rounded.Add, contentDescription = null) },
                            text = { Text("Add Line") },
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.testTag("fab_add_line")
                        )
                    }
                },
                bottomBar = {
                    if (!useRail) {
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surface
                        ) {
                            AppTab.entries.forEach { tab ->
                                val selected = currentTab == tab
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { currentTab = tab },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = tab.label
                                        )
                                    },
                                    label = { Text(tab.label) },
                                    modifier = Modifier.testTag("nav_${tab.route}")
                                )
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Row(modifier = Modifier.fillMaxSize()) {
                    if (useRail) {
                        NavigationRail(
                            containerColor = MaterialTheme.colorScheme.surface
                        ) {
                            AppTab.entries.forEach { tab ->
                                val selected = currentTab == tab
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { currentTab = tab },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = tab.label
                                        )
                                    },
                                    label = { Text(tab.label) }
                                )
                            }
                        }
                    }

                    when (currentTab) {
                        AppTab.CALCULATE -> CalculatorScreen(
                            uiState = uiState,
                            onOpenCurrencySheet = { showCurrencySheet = true },
                            onRefreshRates = { viewModel.refreshLiveRates(silent = false) },
                            onRateInlineChange = viewModel::updateRateInline,
                            onFreightChange = viewModel::updateFreightFee,
                            onToggleFreightCurrency = viewModel::toggleFreightCurrency,
                            onLocalTransportChange = viewModel::updateLocalTransportFee,
                            onToggleLocalCurrency = viewModel::toggleLocalCurrency,
                            onUpdateTaxRates = viewModel::updateTaxRates,
                            onAddItem = { viewModel.addBlankLine() },
                            onUpdateItemInline = viewModel::updateItemInline,
                            onEditItem = { item ->
                                editingItem = item
                                showItemSheet = true
                            },
                            onDuplicateItem = viewModel::duplicateItem,
                            onDeleteItem = viewModel::removeItem,
                            onToggleExpandItem = viewModel::toggleExpandItem,
                            onLoadRraSample = viewModel::loadRraSample,
                            onClearInvoice = viewModel::clearInvoice,
                            onSaveClick = { showSaveDialog = true },
                            onShareClick = ::shareReport,
                            contentPadding = innerPadding
                        )

                        AppTab.BREAKDOWN -> BreakdownScreen(
                            uiState = uiState,
                            onCopyReport = ::copyReport,
                            onShareReport = ::shareReport,
                            contentPadding = innerPadding
                        )

                        AppTab.HISTORY -> HistoryAndSettingsScreen(
                            uiState = uiState,
                            savedDeclarations = savedDeclarations,
                            allRates = allRates,
                            themeMode = themeMode,
                            onLoadDeclaration = { entity ->
                                viewModel.loadDeclaration(entity)
                                currentTab = AppTab.CALCULATE
                            },
                            onDeleteDeclaration = viewModel::deleteDeclaration,
                            onLoadRraSample = {
                                viewModel.loadRraSample()
                                currentTab = AppTab.CALCULATE
                            },
                            onRefreshRates = { viewModel.refreshLiveRates(silent = false) },
                            onSelectCurrency = { code ->
                                viewModel.selectCurrency(code)
                                scope.launch { snackbarHostState.showSnackbar("Switched invoice currency to $code") }
                            },
                            onSetThemeMode = viewModel::setThemeMode,
                            onUpdateTaxRates = viewModel::updateTaxRates,
                            contentPadding = innerPadding
                        )
                    }
                }
            }

            if (showItemSheet) {
                EditItemBottomSheet(
                    initialItem = editingItem,
                    currencyCode = if (uiState.currencyCode == "CNY") "RMB" else uiState.currencyCode,
                    onDismiss = { showItemSheet = false },
                    onSave = { updated ->
                        viewModel.saveItem(updated)
                        showItemSheet = false
                    }
                )
            }

            if (showCurrencySheet) {
                CurrencyAndFxBottomSheet(
                    currentCurrency = uiState.currencyCode,
                    currentRate = uiState.exchangeRateToRwf,
                    rateSource = uiState.rateSource,
                    isRefreshing = uiState.isRefreshingRates,
                    allRates = allRates,
                    onDismiss = { showCurrencySheet = false },
                    onSelectCurrency = viewModel::selectCurrency,
                    onApplyManualRate = viewModel::applyManualRate,
                    onUseLiveRate = viewModel::useLiveRateForCurrentCurrency,
                    onRefreshLive = { viewModel.refreshLiveRates(silent = false) }
                )
            }

            if (showSaveDialog) {
                SaveInvoiceDialog(
                    initialTitle = uiState.declarationTitle,
                    onDismiss = { showSaveDialog = false },
                    onConfirm = { title ->
                        viewModel.saveCurrentDeclaration(title)
                        showSaveDialog = false
                    }
                )
            }
        }
    }
}
