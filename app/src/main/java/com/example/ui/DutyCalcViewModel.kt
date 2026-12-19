package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.DutyCalcRepository
import com.example.data.FxRefreshResult
import com.example.data.local.AppDatabase
import com.example.data.local.SavedDeclarationEntity
import com.example.domain.DeclarationSummary
import com.example.domain.FeeCurrency
import com.example.domain.FxRateInfo
import com.example.domain.InvoiceItemInput
import com.example.domain.RateSource
import com.example.domain.RraSamplePresets
import com.example.domain.RraTaxCalculator
import com.example.domain.SavedDeclarationPayload
import com.example.domain.SupportedCurrency
import com.example.domain.TaxRatesConfig
import com.example.domain.ThemeMode
import com.example.domain.TransportConfig
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

data class DutyCalcUiState(
    val activeDeclarationId: Long = 0L,
    val declarationTitle: String = "RMB Invoice",
    val currencyCode: String = "CNY",
    val exchangeRateToRwf: Double = SupportedCurrency.CNY.fallbackRwfRate,
    val isManualRate: Boolean = false,
    val rateSource: RateSource = RateSource.CACHED,
    val lastRateUpdateMillis: Long = 0L,
    val isRefreshingRates: Boolean = false,
    val items: List<InvoiceItemInput> = RraSamplePresets.multiItemDemoItems,
    val transport: TransportConfig = TransportConfig(
        freightForwarderFee = "45000",
        freightFeeCurrency = FeeCurrency.RWF,
        localTransportFee = "20000",
        localFeeCurrency = FeeCurrency.RWF
    ),
    val taxRates: TaxRatesConfig = TaxRatesConfig(),
    val summary: DeclarationSummary = RraTaxCalculator.calculate(
        currencyCode = "CNY",
        exchangeRateToRwf = SupportedCurrency.CNY.fallbackRwfRate,
        items = RraSamplePresets.multiItemDemoItems,
        transport = TransportConfig(
            freightForwarderFee = "45000",
            freightFeeCurrency = FeeCurrency.RWF,
            localTransportFee = "20000",
            localFeeCurrency = FeeCurrency.RWF
        ),
        taxRates = TaxRatesConfig()
    ),
    val expandedItemId: String? = null
)

class DutyCalcViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = DutyCalcRepository(AppDatabase.getInstance(application))

    private val _uiState = MutableStateFlow(DutyCalcUiState())
    val uiState: StateFlow<DutyCalcUiState> = _uiState.asStateFlow()

    val savedDeclarations: StateFlow<List<SavedDeclarationEntity>> = repository.savedDeclarations
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val allRates: StateFlow<Map<String, FxRateInfo>> = repository.cachedRates
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyMap())

    val themeMode: StateFlow<ThemeMode> = repository.themeMode
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ThemeMode.DARK)

    private val _events = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val events: SharedFlow<String> = _events.asSharedFlow()

    private var cachedRatesSnapshot: Map<String, FxRateInfo> = emptyMap()

    init {
        viewModelScope.launch {
            repository.cachedRates.collect { map ->
                cachedRatesSnapshot = map
                _uiState.update { state ->
                    if (state.isManualRate || state.currencyCode.equals("RWF", ignoreCase = true)) {
                        state
                    } else {
                        val latest = map[state.currencyCode] ?: return@update state
                        recalculate(
                            state.copy(
                                exchangeRateToRwf = latest.rateToRwf,
                                rateSource = latest.source,
                                lastRateUpdateMillis = latest.updatedAtMillis
                            )
                        )
                    }
                }
            }
        }
        // Start with the exact USD demo currency or fetch live rates immediately
        refreshLiveRates(silent = true)
    }

    private fun recalculate(state: DutyCalcUiState): DutyCalcUiState {
        return state.copy(
            summary = RraTaxCalculator.calculate(
                currencyCode = state.currencyCode,
                exchangeRateToRwf = state.exchangeRateToRwf,
                items = state.items,
                transport = state.transport,
                taxRates = state.taxRates
            )
        )
    }

    fun refreshLiveRates(silent: Boolean = false) {
        viewModelScope.launch {
            _uiState.update { it.copy(isRefreshingRates = true) }
            when (val result = repository.refreshLiveRates()) {
                is FxRefreshResult.Success -> {
                    _uiState.update { state ->
                        val updated = if (!state.isManualRate && !state.currencyCode.equals("RWF", ignoreCase = true)) {
                            val match = result.rates[state.currencyCode]
                            if (match != null) {
                                state.copy(
                                    exchangeRateToRwf = match.rateToRwf,
                                    rateSource = RateSource.LIVE,
                                    lastRateUpdateMillis = result.updatedAtMillis,
                                    isRefreshingRates = false
                                )
                            } else {
                                state.copy(isRefreshingRates = false)
                            }
                        } else {
                            state.copy(
                                isRefreshingRates = false,
                                lastRateUpdateMillis = result.updatedAtMillis
                            )
                        }
                        recalculate(updated)
                    }
                    if (!silent) {
                        _events.emit("Exchange rates updated to latest market rates")
                    }
                }
                is FxRefreshResult.Failure -> {
                    _uiState.update { it.copy(isRefreshingRates = false) }
                    if (!silent) {
                        _events.emit(result.message)
                    }
                }
            }
        }
    }

    fun selectCurrency(currencyCode: String) {
        val upper = currencyCode.uppercase()
        _uiState.update { state ->
            if (upper == "RWF") {
                recalculate(
                    state.copy(
                        currencyCode = "RWF",
                        exchangeRateToRwf = 1.0,
                        isManualRate = false,
                        rateSource = RateSource.LIVE
                    )
                )
            } else {
                val fx = cachedRatesSnapshot[upper]
                val rate = fx?.rateToRwf ?: SupportedCurrency.fromCode(upper).fallbackRwfRate
                val source = fx?.source ?: RateSource.CACHED
                recalculate(
                    state.copy(
                        currencyCode = upper,
                        exchangeRateToRwf = rate,
                        isManualRate = false,
                        rateSource = source,
                        lastRateUpdateMillis = fx?.updatedAtMillis ?: state.lastRateUpdateMillis
                    )
                )
            }
        }
    }

    fun applyManualRate(rate: Double) {
        if (!rate.isFinite() || rate <= 0.0) return
        _uiState.update { state ->
            recalculate(
                state.copy(
                    exchangeRateToRwf = rate,
                    isManualRate = true,
                    rateSource = RateSource.MANUAL
                )
            )
        }
        _events.tryEmit("Applied custom rate: 1 ${_uiState.value.currencyCode} = ${RraTaxCalculator.formatRate(rate)} RWF")
    }

    fun useLiveRateForCurrentCurrency() {
        val code = _uiState.value.currencyCode
        val fx = cachedRatesSnapshot[code]
        val rate = fx?.rateToRwf ?: SupportedCurrency.fromCode(code).fallbackRwfRate
        _uiState.update { state ->
            recalculate(
                state.copy(
                    exchangeRateToRwf = rate,
                    isManualRate = false,
                    rateSource = fx?.source ?: RateSource.CACHED
                )
            )
        }
        if (fx == null || fx.source != RateSource.LIVE) {
            refreshLiveRates(silent = false)
        } else {
            _events.tryEmit("Switched back to live rate for $code")
        }
    }

    fun updateFreightFee(raw: String) {
        _uiState.update { state ->
            recalculate(state.copy(transport = state.transport.copy(freightForwarderFee = raw)))
        }
    }

    fun toggleFreightCurrency() {
        _uiState.update { state ->
            val next = if (state.transport.freightFeeCurrency == FeeCurrency.RWF) FeeCurrency.INVOICE else FeeCurrency.RWF
            recalculate(state.copy(transport = state.transport.copy(freightFeeCurrency = next)))
        }
    }

    fun updateLocalTransportFee(raw: String) {
        _uiState.update { state ->
            recalculate(state.copy(transport = state.transport.copy(localTransportFee = raw)))
        }
    }

    fun toggleLocalCurrency() {
        _uiState.update { state ->
            val next = if (state.transport.localFeeCurrency == FeeCurrency.RWF) FeeCurrency.INVOICE else FeeCurrency.RWF
            recalculate(state.copy(transport = state.transport.copy(localFeeCurrency = next)))
        }
    }

    fun updateTaxRates(transform: (TaxRatesConfig) -> TaxRatesConfig) {
        _uiState.update { state ->
            recalculate(state.copy(taxRates = transform(state.taxRates)))
        }
    }

    fun toggleExpandItem(id: String) {
        _uiState.update { state ->
            state.copy(expandedItemId = if (state.expandedItemId == id) null else id)
        }
    }

    fun updateRateInline(raw: String) {
        val parsed = RraTaxCalculator.parsePositiveDouble(raw)
        if (parsed <= 0.0) return
        _uiState.update { state ->
            recalculate(
                state.copy(
                    exchangeRateToRwf = parsed,
                    isManualRate = true,
                    rateSource = RateSource.MANUAL
                )
            )
        }
    }

    fun updateItemInline(id: String, transform: (InvoiceItemInput) -> InvoiceItemInput) {
        _uiState.update { state ->
            val updatedItems = state.items.map { if (it.id == id) transform(it) else it }
            recalculate(state.copy(items = updatedItems))
        }
    }

    fun addBlankLine() {
        val newItem = InvoiceItemInput(
            id = UUID.randomUUID().toString(),
            description = "",
            quantity = "1",
            unit = "PC",
            unitPrice = "",
            importDutyPercent = 10.0
        )
        _uiState.update { state ->
            recalculate(state.copy(items = state.items + newItem))
        }
    }

    fun saveItem(item: InvoiceItemInput) {
        _uiState.update { state ->
            val existingIndex = state.items.indexOfFirst { it.id == item.id }
            val updatedItems = if (existingIndex >= 0) {
                state.items.toMutableList().apply { set(existingIndex, item) }
            } else {
                state.items + item
            }
            recalculate(state.copy(items = updatedItems))
        }
    }

    fun duplicateItem(item: InvoiceItemInput) {
        val copy = item.copy(
            id = UUID.randomUUID().toString(),
            description = if (item.description.isBlank()) "" else "${item.description} (Copy)"
        )
        _uiState.update { state ->
            val idx = state.items.indexOfFirst { it.id == item.id }
            val next = state.items.toMutableList()
            if (idx >= 0) next.add(idx + 1, copy) else next.add(copy)
            recalculate(state.copy(items = next))
        }
        _events.tryEmit("Duplicated invoice line")
    }

    fun removeItem(id: String) {
        _uiState.update { state ->
            val next = state.items.filterNot { it.id == id }
            recalculate(
                state.copy(
                    items = next,
                    expandedItemId = if (state.expandedItemId == id) null else state.expandedItemId
                )
            )
        }
    }

    fun loadRraSample() {
        _uiState.update {
            recalculate(
                it.copy(
                    activeDeclarationId = 0L,
                    declarationTitle = RraSamplePresets.SAMPLE_TITLE,
                    currencyCode = RraSamplePresets.SAMPLE_CURRENCY,
                    exchangeRateToRwf = RraSamplePresets.SAMPLE_FX_RATE,
                    isManualRate = true,
                    rateSource = RateSource.MANUAL,
                    items = RraSamplePresets.sampleItems,
                    transport = RraSamplePresets.sampleTransport,
                    taxRates = RraSamplePresets.sampleTaxRates,
                    expandedItemId = RraSamplePresets.sampleItems.first().id
                )
            )
        }
        _events.tryEmit("Loaded RRA IM 4 C 4683 sample (Taxes: 129,860 RWF)")
    }

    fun clearInvoice() {
        val newId = UUID.randomUUID().toString()
        _uiState.update { state ->
            recalculate(
                state.copy(
                    activeDeclarationId = 0L,
                    declarationTitle = "New Invoice",
                    items = listOf(InvoiceItemInput(id = newId, description = "", quantity = "1", unitPrice = "", importDutyPercent = 10.0)),
                    transport = TransportConfig(
                        freightForwarderFee = "",
                        freightFeeCurrency = state.transport.freightFeeCurrency,
                        localTransportFee = "",
                        localFeeCurrency = FeeCurrency.RWF
                    ),
                    expandedItemId = null
                )
            )
        }
        _events.tryEmit("Started a fresh invoice")
    }

    fun saveCurrentDeclaration(title: String) {
        val state = _uiState.value
        val cleanTitle = title.trim().ifBlank { "Invoice • ${state.currencyCode}" }
        val payload = SavedDeclarationPayload(
            currencyCode = state.currencyCode,
            exchangeRateToRwf = state.exchangeRateToRwf,
            isManualRate = state.isManualRate,
            items = state.items,
            transport = state.transport,
            taxRates = state.taxRates
        )
        viewModelScope.launch {
            val savedId = repository.saveDeclaration(
                title = cleanTitle,
                payload = payload,
                totalCifRwf = state.summary.totalCifRwf,
                totalTaxesRwf = state.summary.totalTaxesRwf,
                grandLandedCostRwf = state.summary.grandLandedCostRwf,
                existingId = state.activeDeclarationId
            )
            _uiState.update { it.copy(activeDeclarationId = savedId, declarationTitle = cleanTitle) }
            _events.emit("Saved \"$cleanTitle\" to device history")
        }
    }

    fun loadDeclaration(entity: SavedDeclarationEntity) {
        val payload = repository.decodePayload(entity.payloadJson) ?: run {
            _events.tryEmit("Could not open this saved invoice")
            return
        }
        _uiState.update {
            recalculate(
                it.copy(
                    activeDeclarationId = entity.id,
                    declarationTitle = entity.title,
                    currencyCode = payload.currencyCode,
                    exchangeRateToRwf = payload.exchangeRateToRwf,
                    isManualRate = payload.isManualRate,
                    rateSource = if (payload.isManualRate) RateSource.MANUAL else RateSource.CACHED,
                    items = payload.items,
                    transport = payload.transport,
                    taxRates = payload.taxRates,
                    expandedItemId = null
                )
            )
        }
        _events.tryEmit("Loaded \"${entity.title}\"")
    }

    fun deleteDeclaration(id: Long) {
        viewModelScope.launch {
            repository.deleteDeclaration(id)
            _uiState.update { if (it.activeDeclarationId == id) it.copy(activeDeclarationId = 0L) else it }
            _events.emit("Deleted saved invoice")
        }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { repository.setThemeMode(mode) }
    }

    fun buildShareReport(): String {
        val state = _uiState.value
        return RraTaxCalculator.buildShareReport(state.declarationTitle, state.summary)
    }
}
