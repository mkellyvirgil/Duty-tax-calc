package com.example.data

import com.example.data.local.AppDatabase
import com.example.data.local.AppPreferenceEntity
import com.example.data.local.CachedFxRateEntity
import com.example.data.local.SavedDeclarationEntity
import com.example.data.remote.ExchangeRateApi
import com.example.domain.FxRateInfo
import com.example.domain.RateSource
import com.example.domain.SavedDeclarationPayload
import com.example.domain.SupportedCurrency
import com.example.domain.ThemeMode
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

sealed interface FxRefreshResult {
    data class Success(val rates: Map<String, FxRateInfo>, val updatedAtMillis: Long) : FxRefreshResult
    data class Failure(val message: String) : FxRefreshResult
}

class DutyCalcRepository(
    private val db: AppDatabase,
    private val api: ExchangeRateApi = ExchangeRateApi.create()
) {
    private val moshi: Moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val payloadAdapter = moshi.adapter(SavedDeclarationPayload::class.java)

    val savedDeclarations: Flow<List<SavedDeclarationEntity>> = db.declarationDao().observeAll()

    val cachedRates: Flow<Map<String, FxRateInfo>> = db.fxRateDao().observeAll().map { list ->
        val map = mutableMapOf<String, FxRateInfo>()
        SupportedCurrency.entries.forEach { currency ->
            map[currency.code] = FxRateInfo(
                currencyCode = currency.code,
                rateToRwf = currency.fallbackRwfRate,
                source = RateSource.CACHED,
                updatedAtMillis = 0L
            )
        }
        list.forEach { cached ->
            map[cached.currencyCode] = FxRateInfo(
                currencyCode = cached.currencyCode,
                rateToRwf = cached.rateToRwf,
                source = if (cached.updatedAtMillis > 0L) RateSource.LIVE else RateSource.CACHED,
                updatedAtMillis = cached.updatedAtMillis
            )
        }
        map
    }

    val themeMode: Flow<ThemeMode> = db.preferenceDao().observeValue(KEY_THEME_MODE).map { raw ->
        ThemeMode.entries.firstOrNull { it.name == raw } ?: ThemeMode.DARK
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        db.preferenceDao().setValue(AppPreferenceEntity(KEY_THEME_MODE, mode.name))
    }

    suspend fun refreshLiveRates(): FxRefreshResult = withContext(Dispatchers.IO) {
        try {
            val response = api.getLatestRates("RWF")
            if (response.result != "success" || response.rates.isEmpty()) {
                return@withContext FxRefreshResult.Failure("Exchange rate service returned an unexpected response.")
            }

            val updatedAt = (response.timeLastUpdateUnix?.times(1000L))
                ?.takeIf { it > 0L }
                ?: System.currentTimeMillis()

            val entities = mutableListOf<CachedFxRateEntity>()
            val infoMap = mutableMapOf<String, FxRateInfo>()

            SupportedCurrency.entries.forEach { currency ->
                if (currency == SupportedCurrency.RWF) {
                    entities.add(CachedFxRateEntity("RWF", 1.0, updatedAt))
                    infoMap["RWF"] = FxRateInfo("RWF", 1.0, RateSource.LIVE, updatedAt)
                } else {
                    val rwfToForeign = response.rates[currency.code]
                    if (rwfToForeign != null && rwfToForeign > 0.0) {
                        val foreignToRwf = 1.0 / rwfToForeign
                        entities.add(CachedFxRateEntity(currency.code, foreignToRwf, updatedAt))
                        infoMap[currency.code] = FxRateInfo(currency.code, foreignToRwf, RateSource.LIVE, updatedAt)
                    }
                }
            }

            if (entities.isEmpty()) {
                return@withContext FxRefreshResult.Failure("Could not parse supported currency rates.")
            }

            db.fxRateDao().upsertAll(entities)
            FxRefreshResult.Success(infoMap, updatedAt)
        } catch (e: Exception) {
            FxRefreshResult.Failure("Offline — using last saved rates. Check connection to refresh.")
        }
    }

    suspend fun saveDeclaration(
        title: String,
        payload: SavedDeclarationPayload,
        totalCifRwf: Long,
        totalTaxesRwf: Long,
        grandLandedCostRwf: Long,
        existingId: Long = 0L
    ): Long = withContext(Dispatchers.IO) {
        val json = payloadAdapter.toJson(payload)
        db.declarationDao().insert(
            SavedDeclarationEntity(
                id = existingId,
                title = title.ifBlank { "Invoice • ${payload.currencyCode}" },
                currencyCode = payload.currencyCode,
                exchangeRateToRwf = payload.exchangeRateToRwf,
                itemCount = payload.items.size,
                totalCifRwf = totalCifRwf,
                totalTaxesRwf = totalTaxesRwf,
                grandLandedCostRwf = grandLandedCostRwf,
                payloadJson = json,
                updatedAtMillis = System.currentTimeMillis()
            )
        )
    }

    fun decodePayload(json: String): SavedDeclarationPayload? {
        return runCatching { payloadAdapter.fromJson(json) }.getOrNull()
    }

    suspend fun deleteDeclaration(id: Long) = withContext(Dispatchers.IO) {
        db.declarationDao().deleteById(id)
    }

    companion object {
        private const val KEY_THEME_MODE = "theme_mode"
    }
}
