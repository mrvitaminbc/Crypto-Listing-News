package com.example

import com.example.domain.JalaliDateFormatter
import com.example.domain.NewsAnalyzer
import com.example.domain.PersianCryptoTranslator
import com.example.model.ExchangeTier
import com.example.model.ListingStage
import com.example.model.PumpImpactLevel
import com.example.model.RawNewsItem
import com.example.model.TimeWindowFilter
import com.example.ui.components.formatPercentCompact
import com.example.ui.components.formatPriceCompact
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class NewsAnalyzerAndJalaliTest {

  @Test
  fun `gregorianToJalali converts known dates accurately`() {
    val (jy, jm, jd) = JalaliDateFormatter.gregorianToJalali(2026, 3, 21)
    assertEquals(1405, jy)
    assertEquals(1, jm)
    assertEquals(1, jd)
  }

  @Test
  fun `pre-listing on Tier 1 exchange scores CRITICAL, translates to Persian, and extracts UTC time`() {
    val now = 1_797_600_000_000L
    val raw =
      RawNewsItem(
        externalId = "bin_1",
        sourceId = "binance_listings",
        sourceName = "Binance",
        sourceNameFa = "بایننس",
        tier = ExchangeTier.TIER_1_MAJOR,
        title = "Binance Will List SuperToken (SUP) on Launchpool at 12:00 UTC",
        summary = "Deposits open ahead of spot trading SUP/USDT.",
        url = "https://www.binance.com/en/support/announcement/123",
        publishedAtMillis = now - 30 * 60_000L,
      )

    val analyzed = NewsAnalyzer.analyze(raw, fetchedAtMillis = now)

    assertEquals(ListingStage.PRE_LISTING, analyzed.stage)
    assertTrue(analyzed.isPreListingAlert)
    assertEquals(PumpImpactLevel.CRITICAL, analyzed.impactLevel)
    assertTrue(analyzed.pumpScore >= 75)
    assertTrue(analyzed.tickers.contains("SUP"))
    assertTrue(PersianCryptoTranslator.isPersianText(analyzed.persianHeadline))
    assertNotNull(analyzed.listingTimeHint)
  }

  @Test
  fun `extracts tickers from parens, cashtags, and trading pairs`() {
    val tickers =
      NewsAnalyzer.extractTickers(
        title = "Upbit adds KRW market support for (ENA) and \$ONDO",
        summary = "Trading opens for SUI/USDT pair soon.",
      )
    assertTrue(tickers.contains("ENA"))
    assertTrue(tickers.contains("ONDO"))
    assertTrue(tickers.contains("SUI"))
  }

  @Test
  fun `shouldKeepItem keeps regional exchange items and filters social spam`() {
    val regional =
      RawNewsItem(
        externalId = "nob_1",
        sourceId = "nobitex_mag",
        sourceName = "Nobitex",
        sourceNameFa = "نوبیتکس",
        tier = ExchangeTier.REGIONAL,
        title = "اطلاعیه اضافه شدن ارز جدید به بازار",
        summary = "",
        url = "https://nobitex.ir/mag/1",
        publishedAtMillis = 1_797_600_000_000L,
      )
    val spamSocial =
      RawNewsItem(
        externalId = "red_1",
        sourceId = "reddit_cryptocurrency",
        sourceName = "Reddit",
        sourceNameFa = "ردیت",
        tier = ExchangeTier.SOCIAL,
        title = "Binance 100x gem giveaway DM me for airdrop!",
        summary = "Use referral code now.",
        url = "https://reddit.com/1",
        publishedAtMillis = 1_797_600_000_000L,
      )

    assertTrue(NewsAnalyzer.shouldKeepItem(regional))
    assertFalse(NewsAnalyzer.shouldKeepItem(spamSocial))
  }

  @Test
  fun `applyCorroborationAndDeduplicate removes duplicates and boosts multi-source tokens`() {
    val now = System.currentTimeMillis()
    val bybitItem =
      NewsAnalyzer.analyze(
        RawNewsItem(
          externalId = "bybit_sui",
          sourceId = "bybit_listings",
          sourceName = "Bybit",
          sourceNameFa = "بای‌بیت",
          tier = ExchangeTier.TIER_1_MAJOR,
          title = "Bybit lists (ZETA) spot market",
          summary = "ZETA/USDT trading live.",
          url = "https://announcements.bybit.com/1",
          publishedAtMillis = now - 20 * 60_000L,
        ),
        fetchedAtMillis = now,
      )
    val duplicateBybit =
      NewsAnalyzer.analyze(
        RawNewsItem(
          externalId = "cc_dup",
          sourceId = "cryptocompare_news",
          sourceName = "CryptoCompare",
          sourceNameFa = "کریپتوکامپر",
          tier = ExchangeTier.CREDIBLE_MEDIA,
          title = "Bybit lists (ZETA) spot market",
          summary = "ZETA/USDT trading live.",
          url = "https://announcements.bybit.com/1?utm=cc",
          publishedAtMillis = now - 15 * 60_000L,
        ),
        fetchedAtMillis = now,
      )
    val coindeskCorroboration =
      NewsAnalyzer.analyze(
        RawNewsItem(
          externalId = "cd_zeta",
          sourceId = "coindesk_rss",
          sourceName = "CoinDesk",
          sourceNameFa = "کوین‌دسک",
          tier = ExchangeTier.CREDIBLE_MEDIA,
          title = "ZETA token surges after major exchange listing",
          summary = "ZETA volume spikes.",
          url = "https://coindesk.com/zeta",
          publishedAtMillis = now - 10 * 60_000L,
        ),
        fetchedAtMillis = now,
      )

    val result =
      NewsAnalyzer.applyCorroborationAndDeduplicate(
        listOf(bybitItem, duplicateBybit, coindeskCorroboration)
      )

    assertEquals(2, result.size)
    val keptBybit = result.first { it.id == "bybit_sui" }
    assertEquals(2, keptBybit.corroborationCount)
    assertTrue(keptBybit.pumpScore > bybitItem.pumpScore)
  }

  @Test
  fun `market quote formatters and time window filters format accurately`() {
    assertEquals("$94250", formatPriceCompact(94250.45))
    assertEquals("$3.42", formatPriceCompact(3.421))
    assertEquals("$0.1234", formatPriceCompact(0.1234))
    assertEquals("$0.000042", formatPriceCompact(0.000042))

    assertEquals("+12.4%", formatPercentCompact(12.44))
    assertEquals("-5.1%", formatPercentCompact(-5.12))

    assertNull(TimeWindowFilter.ALL_TIME.hours)
    assertEquals(1L, TimeWindowFilter.LAST_1H.hours)
    assertEquals(24L, TimeWindowFilter.LAST_24H.hours)
  }

  @Test
  fun `custom source items are preserved by NewsAnalyzer filter`() {
    val customItem =
      RawNewsItem(
        externalId = "custom_1",
        sourceId = "custom_12345",
        sourceName = "My Blog",
        sourceNameFa = "بلاگ سفارشی",
        tier = ExchangeTier.CREDIBLE_MEDIA,
        title = "Weekly ecosystem update and token release schedule",
        summary = "Overview of upcoming milestones.",
        url = "https://example.com/post/1",
        publishedAtMillis = 1_797_600_000_000L,
      )
    assertTrue(NewsAnalyzer.shouldKeepItem(customItem))
  }
}
