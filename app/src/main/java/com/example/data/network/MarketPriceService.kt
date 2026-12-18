package com.example.data.network

import com.example.model.TokenMarketQuote
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray

class MarketPriceService(
  private val client: OkHttpClient,
) {

  suspend fun fetchMarketQuotes(): Map<String, TokenMarketQuote> = withContext(Dispatchers.IO) {
    val binanceQuotes = runCatching { fetchFromBinance() }.getOrDefault(emptyMap())
    if (binanceQuotes.isNotEmpty()) return@withContext binanceQuotes

    runCatching { fetchFromCoinGecko() }.getOrDefault(emptyMap())
  }

  private fun fetchFromBinance(): Map<String, TokenMarketQuote> {
    val request =
      Request.Builder()
        .url("https://api.binance.com/api/v3/ticker/24hr")
        .header("Accept", "application/json")
        .build()

    val json =
      client.newCall(request).execute().use { resp ->
        if (!resp.isSuccessful) return emptyMap()
        resp.body?.string().orEmpty()
      }
    if (json.isBlank()) return emptyMap()

    val arr = JSONArray(json)
    val map = HashMap<String, TokenMarketQuote>(512)
    for (i in 0 until arr.length()) {
      val obj = arr.optJSONObject(i) ?: continue
      val pair = obj.optString("symbol")
      if (!pair.endsWith("USDT")) continue
      val base = pair.removeSuffix("USDT").uppercase(Locale.US)
      if (base.isBlank()) continue
      val price = obj.optString("lastPrice").toDoubleOrNull() ?: continue
      val change = obj.optString("priceChangePercent").toDoubleOrNull() ?: 0.0
      if (price > 0.0) {
        map[base] = TokenMarketQuote(symbol = base, priceUsd = price, change24hPercent = change)
      }
    }
    return map
  }

  private fun fetchFromCoinGecko(): Map<String, TokenMarketQuote> {
    val request =
      Request.Builder()
        .url(
          "https://api.coingecko.com/api/v3/coins/markets?vs_currency=usd&order=market_cap_desc&per_page=150&page=1&sparkline=false&price_change_percentage=24h"
        )
        .header("Accept", "application/json")
        .build()

    val json =
      client.newCall(request).execute().use { resp ->
        if (!resp.isSuccessful) return emptyMap()
        resp.body?.string().orEmpty()
      }
    if (json.isBlank()) return emptyMap()

    val arr = JSONArray(json)
    val map = HashMap<String, TokenMarketQuote>(150)
    for (i in 0 until arr.length()) {
      val obj = arr.optJSONObject(i) ?: continue
      val symbol = obj.optString("symbol").uppercase(Locale.US)
      val price = obj.optDouble("current_price", 0.0)
      val change = obj.optDouble("price_change_percentage_24h", 0.0)
      if (symbol.isNotBlank() && price > 0.0) {
        map[symbol] = TokenMarketQuote(symbol = symbol, priceUsd = price, change24hPercent = change)
      }
    }
    return map
  }
}
