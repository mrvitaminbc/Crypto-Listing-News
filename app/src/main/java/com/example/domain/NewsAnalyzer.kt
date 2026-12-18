package com.example.domain

import com.example.model.ExchangeTier
import com.example.model.ListingNewsItem
import com.example.model.ListingStage
import com.example.model.PumpImpactLevel
import com.example.model.RawNewsItem
import java.util.Locale

object NewsAnalyzer {

  private val preListingPatterns =
    listOf(
      "will list",
      "to list",
      "upcoming listing",
      "pre-listing",
      "pre-market",
      "premarket",
      "deposits open",
      "deposit opens",
      "trading will open",
      "will open trading",
      "will add",
      "launches on",
      "launchpad",
      "launchpool",
      "hodler airdrop",
      "megadrop",
      "coming soon",
      "roadmap",
      "لیست خواهد شد",
      "به زودی لیست",
      "به‌زودی لیست",
      "به زودی اضافه",
      "به‌زودی اضافه",
      "پیش از لیست",
      "پیش فروش",
      "پیش‌فروش",
      "شروع واریز",
      "آغاز معامله",
    )

  private val liveListingPatterns =
    listOf(
      "now live",
      "is live",
      "new listing",
      "lists ",
      "listed ",
      "spot trading",
      "perpetual",
      "futures",
      "new trading pair",
      "trading pair",
      "supports ",
      "added ",
      "market support",
      "krw market",
      "usdt market",
      "لیست شد",
      "اضافه شد",
      "درج شد",
      "رمزارز جدید",
      "ارز جدید",
      "بازار جدید",
      "جفت ارز",
      "جفت‌ارز",
    )

  private val highPumpCatalystPatterns =
    listOf(
      "binance" to 18,
      "coinbase" to 18,
      "upbit" to 20,
      "okx" to 16,
      "bybit" to 15,
      "krw" to 16,
      "etf" to 16,
      "sec " to 12,
      "approved" to 15,
      "approval" to 15,
      "airdrop" to 12,
      "token burn" to 14,
      "burn" to 10,
      "mainnet" to 12,
      "partnership" to 11,
      "blackrock" to 15,
      "institutional" to 12,
      "surge" to 12,
      "surges" to 12,
      "rally" to 12,
      "rallies" to 12,
      "soar" to 12,
      "soars" to 12,
      "skyrocket" to 14,
      "pump" to 13,
      "breakout" to 11,
      "whale" to 10,
      "zero fee" to 8,
      "پامپ" to 15,
      "رشد شارپ" to 15,
      "جهش" to 14,
      "انفجار" to 14,
      "ایردراپ" to 12,
      "توکن‌سوزی" to 14,
      "همکاری" to 11,
      "شبکه اصلی" to 12,
    )

  private val delistingPenaltyPatterns =
    listOf("delist", "delisting", "cease trading", "suspend", "حذف", "توقف معاملات")

  private val socialSpamPatterns =
    listOf(
      "giveaway",
      "dm me",
      "whatsapp",
      "100x gem",
      "1000x",
      "upvote",
      "referral code",
      "promo code",
      "free money",
    )

  private val tickerStopwords =
    setOf(
      "THE", "AND", "FOR", "WITH", "NEW", "USD", "USDT", "USDC", "KRW", "BTC", "ETH", "BNB",
      "API", "CEO", "CFO", "CTO", "SEC", "ETF", "NFT", "DAO", "DEX", "CEX", "AMM", "APR", "APY",
      "VIP", "UTC", "GMT", "USA", "EUR", "GBP", "TRY", "IRR", "TMN", "IRT", "ALL", "NOW", "LIVE",
      "SOON", "OPEN", "PAIR", "SPOT", "WILL", "LIST", "ADD", "OUT", "HOW", "WHY", "WHAT", "TOP",
      "BEST", "BIG", "LOW", "HIGH", "DAY", "WEEK", "YEAR", "NEWS", "BLOG", "POST", "READ", "MORE",
      "HERE", "YOUR", "FROM", "INTO", "OVER", "NEAR", "JUST", "ONLY", "FREE", "ZERO", "FEE", "FEES",
      "COIN", "TOKEN", "CRYPTO", "TRADE", "MARKET", "PRICE", "PUMP", "GAIN", "DROP", "ALERT",
      "GUIDE", "HTX", "OKX", "MEXC", "GATE", "BYBIT", "UPBIT", "KRAKEN", "KUCOIN", "BINANCE",
      "NOBITEX", "WALLEX", "BITPIN", "RAMZINEX", "TABDEAL", "BITFINEX", "NOTICE", "UPDATE",
      "LAUNCH", "SUPPORT", "TRADING", "DEPOSIT", "WITHDRAWAL", "PERPETUAL", "FUTURES", "MARGIN",
      "STAKING", "EARN", "REWARD", "REWARDS", "EVENT", "AIRDROP", "MAINNET", "NETWORK", "CHAIN",
      "WALLET", "SYSTEM", "MEME", "DEFI", "WEB3", "AI",
    )

  fun shouldKeepItem(raw: RawNewsItem, watchlistTokens: Set<String> = emptySet()): Boolean {
    val combined = "${raw.title} ${raw.summary}".lowercase(Locale.US)

    if (raw.tier == ExchangeTier.SOCIAL && socialSpamPatterns.any { combined.contains(it) }) {
      return false
    }

    if (raw.sourceId.startsWith("custom_")) {
      return !socialSpamPatterns.any { combined.contains(it) }
    }

    val isDedicatedExchangeFeed =
      raw.tier == ExchangeTier.TIER_1_MAJOR ||
        raw.tier == ExchangeTier.TIER_2_MID ||
        raw.tier == ExchangeTier.REGIONAL

    if (isDedicatedExchangeFeed) return true

    val hasPreListing = preListingPatterns.any { combined.contains(it) }
    val hasListing = liveListingPatterns.any { combined.contains(it) }
    val hasCatalyst = highPumpCatalystPatterns.any { combined.contains(it.first) }
    val mentionsWatchlist =
      watchlistTokens.any { token ->
        token.isNotBlank() &&
          Regex("""\b${Regex.escape(token)}\b""", RegexOption.IGNORE_CASE).containsMatchIn(raw.title)
      }

    return hasPreListing || hasListing || hasCatalyst || mentionsWatchlist
  }

  fun analyze(raw: RawNewsItem, fetchedAtMillis: Long = System.currentTimeMillis()): ListingNewsItem {
    val combinedLower = "${raw.title} ${raw.summary}".lowercase(Locale.US)
    val titleLower = raw.title.lowercase(Locale.US)

    val isDelisting = delistingPenaltyPatterns.any { combinedLower.contains(it) }
    val matchedPreListing = preListingPatterns.filter { combinedLower.contains(it) }
    val matchedLiveListing = liveListingPatterns.filter { combinedLower.contains(it) }
    val matchedCatalysts = highPumpCatalystPatterns.filter { combinedLower.contains(it.first) }

    val stage =
      when {
        matchedPreListing.isNotEmpty() && !isDelisting -> ListingStage.PRE_LISTING
        matchedLiveListing.isNotEmpty() && !isDelisting -> ListingStage.NEW_LISTING
        matchedCatalysts.isNotEmpty() && !isDelisting -> ListingStage.MARKET_CATALYST
        else -> ListingStage.GENERAL_MARKET
      }

    val isPreListingAlert = stage == ListingStage.PRE_LISTING

    var score = raw.tier.priorityWeight

    score +=
      when (stage) {
        ListingStage.PRE_LISTING -> 34
        ListingStage.NEW_LISTING -> 24
        ListingStage.MARKET_CATALYST -> 18
        ListingStage.GENERAL_MARKET -> 5
      }

    val catalystBonus = matchedCatalysts.sumOf { it.second }.coerceAtMost(28)
    score += catalystBonus

    if (preListingPatterns.any { titleLower.contains(it) }) {
      score += 8
    }

    val ageHours = ((fetchedAtMillis - raw.publishedAtMillis).coerceAtLeast(0L)) / 3_600_000L
    if (ageHours <= 2) score += 8 else if (ageHours <= 8) score += 4

    if (isDelisting) {
      score = (score - 35).coerceAtLeast(10)
    }

    val finalScore = score.coerceIn(5, 99)
    val impactLevel = scoreToImpactLevel(finalScore)

    val tickers = extractTickers(raw.title, raw.summary)
    val persianHeadline =
      PersianCryptoTranslator.generatePersianHeadline(
        title = raw.title,
        summary = raw.summary,
        sourceNameFa = raw.sourceNameFa,
        stage = stage,
        tickers = tickers,
      )
    val timeHint =
      if (isPreListingAlert) PersianCryptoTranslator.extractListingTimeHint(raw.title, raw.summary)
      else null

    val reasonFa = buildReasonFa(raw, stage, impactLevel, matchedCatalysts.map { it.first }, isDelisting)

    return ListingNewsItem(
      id = raw.externalId,
      sourceId = raw.sourceId,
      sourceName = raw.sourceName,
      sourceNameFa = raw.sourceNameFa,
      tier = raw.tier,
      title = raw.title,
      persianHeadline = persianHeadline,
      summary = raw.summary.ifBlank { raw.title },
      url = raw.url,
      imageUrl = raw.imageUrl,
      publishedAtMillis = raw.publishedAtMillis,
      fetchedAtMillis = fetchedAtMillis,
      stage = stage,
      impactLevel = impactLevel,
      pumpScore = finalScore,
      signalReasonFa = reasonFa,
      listingTimeHint = timeHint,
      corroborationCount = 1,
      tickers = tickers,
      isPreListingAlert = isPreListingAlert,
    )
  }

  /**
   * Deduplicates near-identical titles across aggregators and boosts scores when multiple
   * independent sources corroborate the same ticker within 24 hours.
   */
  fun applyCorroborationAndDeduplicate(items: List<ListingNewsItem>): List<ListingNewsItem> {
    if (items.isEmpty()) return emptyList()

    // 1. Deduplicate exact URL or normalized headline keeping highest-tier / highest-score item
    val sortedPriority =
      items.sortedWith(
        compareByDescending<ListingNewsItem> { it.tier.priorityWeight }
          .thenByDescending { it.pumpScore }
          .thenByDescending { it.publishedAtMillis }
      )

    val seenKeys = HashSet<String>()
    val uniqueItems = mutableListOf<ListingNewsItem>()
    for (item in sortedPriority) {
      val normTitle =
        item.title
          .lowercase(Locale.US)
          .replace(Regex("[^a-z0-9\u0600-\u06FF]+"), " ")
          .trim()
      val canonicalUrl = item.url.substringBefore("?").trim().lowercase(Locale.US)
      if (normTitle.isNotEmpty() && normTitle in seenKeys) continue
      if (canonicalUrl.isNotEmpty() && canonicalUrl in seenKeys) continue
      if (normTitle.isNotEmpty()) seenKeys.add(normTitle)
      if (canonicalUrl.isNotEmpty()) seenKeys.add(canonicalUrl)
      uniqueItems.add(item)
    }

    // 2. Count independent sources per ticker in recent 24h
    val recentThreshold = System.currentTimeMillis() - 24 * 3_600_000L
    val tickerToSources = HashMap<String, MutableSet<String>>()
    for (item in uniqueItems) {
      if (item.publishedAtMillis >= recentThreshold) {
        for (ticker in item.tickers) {
          tickerToSources.getOrPut(ticker) { mutableSetOf() }.add(item.sourceId)
        }
      }
    }

    // 3. Apply corroboration bonus
    return uniqueItems
      .map { item ->
        val maxSources =
          item.tickers.maxOfOrNull { tickerToSources[it]?.size ?: 1 } ?: 1
        if (maxSources >= 2) {
          val boost = ((maxSources - 1) * 5).coerceAtMost(12)
          val boostedScore = (item.pumpScore + boost).coerceIn(5, 99)
          val updatedReason =
            "${item.signalReasonFa} • تایید هم‌زمان در ${JalaliDateFormatter.toPersianDigits(maxSources)} منبع"
          item.copy(
            pumpScore = boostedScore,
            impactLevel = scoreToImpactLevel(boostedScore),
            corroborationCount = maxSources,
            signalReasonFa = updatedReason,
          )
        } else {
          item
        }
      }
      .sortedWith(
        compareByDescending<ListingNewsItem> { it.publishedAtMillis }
          .thenByDescending { it.pumpScore }
      )
  }

  private fun scoreToImpactLevel(score: Int): PumpImpactLevel =
    when {
      score >= PumpImpactLevel.CRITICAL.minScore -> PumpImpactLevel.CRITICAL
      score >= PumpImpactLevel.HIGH.minScore -> PumpImpactLevel.HIGH
      score >= PumpImpactLevel.MEDIUM.minScore -> PumpImpactLevel.MEDIUM
      else -> PumpImpactLevel.LOW
    }

  fun extractTickers(title: String, summary: String): List<String> {
    val found = linkedSetOf<String>()

    val parenRegex = Regex("""\(\$?([A-Z0-9]{2,10})\)""")
    parenRegex.findAll(title).forEach { match ->
      val symbol = match.groupValues[1]
      if (symbol !in tickerStopwords && !symbol.all { it.isDigit() }) {
        found.add(symbol)
      }
    }

    val cashtagRegex = Regex("""\$([A-Z]{2,10})\b""")
    cashtagRegex.findAll("$title $summary").forEach { match ->
      val symbol = match.groupValues[1]
      if (symbol !in tickerStopwords) found.add(symbol)
    }

    val pairRegex = Regex("""\b([A-Z]{2,9})[-/](?:USDT|USD|KRW|BTC|ETH|TMN|IRR|IRT)\b""")
    pairRegex.findAll("$title $summary").forEach { match ->
      val symbol = match.groupValues[1]
      if (symbol !in tickerStopwords) found.add(symbol)
    }

    if (found.isEmpty()) {
      val upperRegex = Regex("""\b([A-Z]{2,7})\b""")
      upperRegex.findAll(title).forEach { match ->
        val symbol = match.groupValues[1]
        if (symbol !in tickerStopwords && !symbol.all { it.isDigit() }) {
          found.add(symbol)
        }
      }
    }

    return found.take(4)
  }

  private fun buildReasonFa(
    raw: RawNewsItem,
    stage: ListingStage,
    impactLevel: PumpImpactLevel,
    catalysts: List<String>,
    isDelisting: Boolean,
  ): String {
    if (isDelisting) {
      return "هشدار ریسک: این اطلاعیه ممکن است مربوط به توقف یا حذف جفت‌ارز در ${raw.sourceNameFa} باشد."
    }

    val stagePart =
      when (stage) {
        ListingStage.PRE_LISTING -> "سیگنال پیش از لیست شدن در ${raw.sourceNameFa} (امکان رصد زودهنگام قبل از باز شدن معاملات)"
        ListingStage.NEW_LISTING -> "اعلان لیست شدن ارز جدید در ${raw.sourceNameFa} (${raw.tier.shortLabelFa})"
        ListingStage.MARKET_CATALYST -> "خبر محرک قیمت شناسایی‌شده از ${raw.sourceNameFa}"
        ListingStage.GENERAL_MARKET -> "اطلاعیه رسمی از ${raw.sourceNameFa}"
      }

    val catalystPart =
      if (catalysts.isNotEmpty()) {
        val keywords = catalysts.distinct().take(3).joinToString("، ")
        " • کلیدواژه‌های اثرگذار: $keywords"
      } else {
        ""
      }

    val impactPart =
      when (impactLevel) {
        PumpImpactLevel.CRITICAL -> " • پتانسیل بالای نوسان و پامپ فوری"
        PumpImpactLevel.HIGH -> " • احتمال تاثیر مثبت قابل‌توجه روی تقاضا"
        PumpImpactLevel.MEDIUM -> " • ارزش پایش در واچ‌لیست"
        PumpImpactLevel.LOW -> ""
      }

    return stagePart + catalystPart + impactPart
  }
}
