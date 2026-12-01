package com.example.data.remote

import com.example.model.MarketTicker
import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.GET
import retrofit2.http.Query
import java.util.concurrent.TimeUnit

@JsonClass(generateAdapter = true)
data class BinanceTicker24hDto(
    @Json(name = "symbol") val symbol: String = "",
    @Json(name = "lastPrice") val lastPrice: String = "0",
    @Json(name = "priceChangePercent") val priceChangePercent: String = "0",
    @Json(name = "highPrice") val highPrice: String = "0",
    @Json(name = "lowPrice") val lowPrice: String = "0",
    @Json(name = "quoteVolume") val quoteVolume: String = "0"
)

@JsonClass(generateAdapter = true)
data class BybitTickerResponseDto(
    @Json(name = "retCode") val retCode: Int = -1,
    @Json(name = "result") val result: BybitTickerResultDto? = null
)

@JsonClass(generateAdapter = true)
data class BybitTickerResultDto(
    @Json(name = "list") val list: List<BybitTickerItemDto> = emptyList()
)

@JsonClass(generateAdapter = true)
data class BybitTickerItemDto(
    @Json(name = "symbol") val symbol: String = "",
    @Json(name = "lastPrice") val lastPrice: String = "0",
    @Json(name = "price24hPcnt") val price24hPcnt: String = "0",
    @Json(name = "highPrice24h") val highPrice24h: String = "0",
    @Json(name = "lowPrice24h") val lowPrice24h: String = "0",
    @Json(name = "turnover24h") val turnover24h: String = "0"
)

interface BinanceApiService {
    @GET("api/v3/ticker/24hr")
    suspend fun getTickers24hr(@Query("symbols") symbolsJson: String): List<BinanceTicker24hDto>

    @GET("api/v3/klines")
    suspend fun getKlines(
        @Query("symbol") symbol: String,
        @Query("interval") interval: String = "15m",
        @Query("limit") limit: Int = 24
    ): List<List<Any>>
}

interface BybitApiService {
    @GET("v5/market/tickers")
    suspend fun getTickers(
        @Query("category") category: String = "linear"
    ): BybitTickerResponseDto
}

class MarketDataRepository {
    private val moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val okHttp = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(10, TimeUnit.SECONDS)
        .build()

    private val binanceApi: BinanceApiService = Retrofit.Builder()
        .baseUrl("https://api.binance.com/")
        .client(okHttp)
        .addConverterFactory(MoshiConverterFactory.create(moshi))
        .build()
        .create(BinanceApiService::class.java)

    private val bybitApi: BybitApiService = Retrofit.Builder()
        .baseUrl("https://api.bybit.com/")
        .client(okHttp)
        .addConverterFactory(MoshiConverterFactory.create(moshi))
        .build()
        .create(BybitApiService::class.java)

    val defaultPairs = listOf(
        "BTCUSDT", "ETHUSDT", "SOLUSDT", "BNBUSDT",
        "XRPUSDT", "ADAUSDT", "DOGEUSDT", "AVAXUSDT",
        "LINKUSDT", "TONUSDT", "SUIUSDT", "PEPEUSDT"
    )

    suspend fun fetchLiveTickers(extraPairs: Set<String> = emptySet()): Result<Map<String, MarketTicker>> =
        withContext(Dispatchers.IO) {
            val targetPairs = (defaultPairs + extraPairs)
                .map { it.trim().uppercase() }
                .filter { it.endsWith("USDT") && it.length >= 5 }
                .distinct()

            try {
                val binanceResult = fetchFromBinance(targetPairs)
                if (binanceResult.isNotEmpty()) {
                    return@withContext Result.success(binanceResult)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                // Fall through to Bybit public market API
            }

            try {
                val bybitResult = fetchFromBybit(targetPairs.toSet())
                if (bybitResult.isNotEmpty()) {
                    return@withContext Result.success(bybitResult)
                }
                Result.failure(IllegalStateException("Live market feeds returned no matching pairs."))
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    private suspend fun fetchFromBinance(pairs: List<String>): Map<String, MarketTicker> = coroutineScope {
        val now = System.currentTimeMillis()
        val sanitized = pairs
            .map { it.replace(Regex("[^A-Z0-9]"), "") }
            .filter { it.length in 5..20 }
            .distinct()
            .take(40)
        val symbolsJson = sanitized.joinToString(prefix = "[", postfix = "]") { "\"$it\"" }
        val tickers = try {
            binanceApi.getTickers24hr(symbolsJson)
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            // If an unlisted custom signal pair caused HTTP 400 on Binance batch symbols query,
            // fall back to defaultPairs so core market prices still stream cleanly.
            val fallbackJson = defaultPairs.joinToString(prefix = "[", postfix = "]") { "\"$it\"" }
            binanceApi.getTickers24hr(fallbackJson)
        }

        val topForCharts = tickers.take(8).associate { dto ->
            dto.symbol to async {
                runCatching {
                    binanceApi.getKlines(dto.symbol, "15m", 20).mapNotNull { row ->
                        row.getOrNull(4)?.toString()?.toDoubleOrNull()
                    }
                }.getOrDefault(emptyList())
            }
        }

        tickers.mapNotNull { dto ->
            val price = dto.lastPrice.toDoubleOrNull() ?: return@mapNotNull null
            if (price <= 0.0) return@mapNotNull null
            val sparkline = topForCharts[dto.symbol]?.await().orEmpty()
            dto.symbol to MarketTicker(
                symbol = dto.symbol,
                lastPrice = price,
                change24hPercent = dto.priceChangePercent.toDoubleOrNull() ?: 0.0,
                high24h = dto.highPrice.toDoubleOrNull() ?: price,
                low24h = dto.lowPrice.toDoubleOrNull() ?: price,
                quoteVolume = dto.quoteVolume.toDoubleOrNull() ?: 0.0,
                source = "Binance Spot",
                updatedAtMillis = now,
                sparkline = sparkline
            )
        }.toMap()
    }

    private suspend fun fetchFromBybit(pairs: Set<String>): Map<String, MarketTicker> {
        val now = System.currentTimeMillis()
        val response = bybitApi.getTickers("linear")
        val items = response.result?.list.orEmpty()
        return items.filter { it.symbol in pairs }.mapNotNull { dto ->
            val price = dto.lastPrice.toDoubleOrNull() ?: return@mapNotNull null
            if (price <= 0.0) return@mapNotNull null
            val pct = (dto.price24hPcnt.toDoubleOrNull() ?: 0.0) * 100.0
            dto.symbol to MarketTicker(
                symbol = dto.symbol,
                lastPrice = price,
                change24hPercent = pct,
                high24h = dto.highPrice24h.toDoubleOrNull() ?: price,
                low24h = dto.lowPrice24h.toDoubleOrNull() ?: price,
                quoteVolume = dto.turnover24h.toDoubleOrNull() ?: 0.0,
                source = "Bybit Linear",
                updatedAtMillis = now,
                sparkline = emptyList()
            )
        }.toMap()
    }
}
