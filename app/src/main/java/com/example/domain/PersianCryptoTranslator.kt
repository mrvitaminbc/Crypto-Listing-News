package com.example.domain

import com.example.model.ListingStage
import java.util.Locale

object PersianCryptoTranslator {

  private val persianScriptRegex = Regex("""[\u0600-\u06FF]""")

  fun isPersianText(text: String): Boolean = persianScriptRegex.containsMatchIn(text)

  fun generatePersianHeadline(
    title: String,
    summary: String,
    sourceNameFa: String,
    stage: ListingStage,
    tickers: List<String>,
  ): String {
    if (isPersianText(title)) return title

    val lower = "$title $summary".lowercase(Locale.US)
    val cleanSource = sourceNameFa.substringBefore(" (")
    val tickerText =
      if (tickers.isNotEmpty()) tickers.take(2).joinToString(" و ")
      else "رمزارز جدید"

    // 1. Delisting / Suspension warning
    if (
      lower.contains("delist") ||
        lower.contains("cease trading") ||
        lower.contains("suspend")
    ) {
      return "هشدار توقف یا حذف معاملات $tickerText در $cleanSource"
    }

    // 2. Pre-Listing templates
    if (stage == ListingStage.PRE_LISTING) {
      return when {
        lower.contains("launchpool") || lower.contains("launchpad") || lower.contains("megadrop") ->
          "عرضه اولیه $tickerText در لانچ‌پول/لانچ‌پد $cleanSource پیش از لیست شدن"
        lower.contains("roadmap") ->
          "قرار گرفتن $tickerText در نقشه راه لیستینگ $cleanSource (احتمال لیست به‌زودی)"
        lower.contains("deposit") && (lower.contains("open") || lower.contains("will")) ->
          "شروع واریز $tickerText در $cleanSource پیش از باز شدن بازار معاملات"
        lower.contains("hodler airdrop") || lower.contains("airdrop") ->
          "اعلان ایردراپ و لیست شدن زودهنگام $tickerText در $cleanSource"
        lower.contains("pre-market") || lower.contains("premarket") ->
          "باز شدن پیش‌عرضه (Pre-Market) برای $tickerText در $cleanSource"
        else ->
          "هشدار پیش‌عرضه: $cleanSource به‌زودی $tickerText را لیست خواهد کرد"
      }
    }

    // 3. Live / New Listing templates
    if (stage == ListingStage.NEW_LISTING) {
      val marketType =
        when {
          lower.contains("krw") -> "بازار نقدی KRW (محرک قوی تقاضا)"
          lower.contains("perpetual") || lower.contains("futures") -> "بازار فیوچرز / پرپچوال"
          lower.contains("margin") -> "بازار مارجین"
          else -> "بازار اسپات"
        }
      return "لیست شدن $tickerText در $marketType صرافی $cleanSource"
    }

    // 4. Market Catalyst / Pump news
    val topics = mutableListOf<String>()
    if (lower.contains("etf")) topics.add("صندوق ETF")
    if (lower.contains("sec ") || lower.contains("approv")) topics.add("تاییدیه نظارتی")
    if (lower.contains("mainnet")) topics.add("راه‌اندازی شبکه اصلی")
    if (lower.contains("airdrop")) topics.add("ایردراپ")
    if (lower.contains("burn")) topics.add("توکن‌سوزی")
    if (lower.contains("partnership") || lower.contains("collaborat")) topics.add("همکاری استراتژیک")
    if (lower.contains("institutional") || lower.contains("blackrock")) topics.add("ورود سرمایه نهادی")
    if (lower.contains("whale")) topics.add("تحرک نهنگ‌ها")
    if (
      lower.contains("surge") ||
        lower.contains("rally") ||
        lower.contains("soar") ||
        lower.contains("pump") ||
        lower.contains("breakout")
    ) {
      topics.add("جهش و تقاضای صعودی")
    }

    if (topics.isNotEmpty()) {
      val assetPart = if (tickers.isNotEmpty()) "برای $tickerText " else ""
      return "خبر مهم ${assetPart}درباره ${topics.take(2).joinToString(" و ")} در گزارش $cleanSource"
    }

    // 5. Fallback clean Persian contextual summary
    return if (tickers.isNotEmpty()) {
      "اطلاعیه جدید درباره $tickerText منتشرشده در $cleanSource"
    } else {
      "اطلاعیه و گزارش بازار از $cleanSource"
    }
  }

  fun extractListingTimeHint(title: String, summary: String): String? {
    val combined = "$title $summary"
    // Match UTC time like "10:00 UTC" or "12:30 (UTC)"
    val utcMatch = Regex("""\b(\d{1,2}:\d{2})\s*\(?UTC\)?""", RegexOption.IGNORE_CASE).find(combined)
    if (utcMatch != null) {
      return "زمان اعلام‌شده: ${JalaliDateFormatter.toPersianDigits(utcMatch.groupValues[1])} UTC"
    }

    val lower = combined.lowercase(Locale.US)
    return when {
      lower.contains("today") || lower.contains("امروز") -> "احتمال عرضه: امروز"
      lower.contains("tomorrow") || lower.contains("فردا") -> "احتمال عرضه: فردا"
      lower.contains("soon") || lower.contains("به زودی") || lower.contains("به‌زودی") ->
        "وضعیت: به‌زودی (پیش از باز شدن معامله)"
      else -> null
    }
  }
}
