package com.example.data.network

import com.example.model.ExchangeTier
import com.example.model.NewsSourceConfig
import com.example.model.SourceProtocol

object NewsSourceCatalog {

  val allSources: List<NewsSourceConfig> =
    listOf(
      // --- صرافی‌های بزرگ جهانی (Tier 1 Major) ---
      NewsSourceConfig(
        id = "binance_listings",
        name = "Binance Listings",
        nameFa = "بایننس (لیستینگ رسمی)",
        tier = ExchangeTier.TIER_1_MAJOR,
        protocol = SourceProtocol.BINANCE_CMS,
        url =
          "https://www.binance.com/bapi/composite/v1/public/cms/article/list/query?type=1&catalogId=48&pageNo=1&pageSize=20",
        descriptionFa = "اطلاعیه‌های رسمی بایننس درباره لیست شدن رمزارزهای جدید در بازار اسپات و فیوچرز",
      ),
      NewsSourceConfig(
        id = "binance_activities",
        name = "Binance Launchpool",
        nameFa = "بایننس (لانچ‌پول و ایردراپ)",
        tier = ExchangeTier.TIER_1_MAJOR,
        protocol = SourceProtocol.BINANCE_CMS,
        url =
          "https://www.binance.com/bapi/composite/v1/public/cms/article/list/query?type=1&catalogId=93&pageNo=1&pageSize=15",
        descriptionFa = "رصد زودهنگام لانچ‌پول، مگادراپ و هولدر ایردراپ‌های پیش از لیست شدن بایننس",
      ),
      NewsSourceConfig(
        id = "okx_listings",
        name = "OKX Announcements",
        nameFa = "اوکی‌ایکس (لیستینگ رسمی)",
        tier = ExchangeTier.TIER_1_MAJOR,
        protocol = SourceProtocol.OKX_V5,
        url =
          "https://www.okx.com/api/v5/support/announcements?annType=announcements-new-listings",
        descriptionFa = "اطلاعیه‌های رسمی صرافی OKX برای لیست شدن توکن‌ها و پرپچوال‌های جدید",
      ),
      NewsSourceConfig(
        id = "bybit_listings",
        name = "Bybit Announcements",
        nameFa = "بای‌بیت (اطلاعیه‌های رسمی)",
        tier = ExchangeTier.TIER_1_MAJOR,
        protocol = SourceProtocol.BYBIT_V5,
        url = "https://api.bybit.com/v5/announcements/index?locale=en-US&limit=25",
        descriptionFa = "API رسمی بای‌بیت برای لیست شدن توکن‌های جدید و رویدادهای پیش از عرضه",
      ),
      NewsSourceConfig(
        id = "upbit_notices",
        name = "Upbit Notices",
        nameFa = "آپ‌بیت (محرک قوی پامپ)",
        tier = ExchangeTier.TIER_1_MAJOR,
        protocol = SourceProtocol.UPBIT_API,
        url =
          "https://api-manager.upbit.com/api/v1/announcements?os=web&page=1&per_page=20&category=all",
        descriptionFa = "اطلاعیه‌های لیستینگ صرافی آپ‌بیت کره جنوبی با تاثیر بالا روی حجم معاملات",
      ),
      NewsSourceConfig(
        id = "kraken_blog",
        name = "Kraken Blog",
        nameFa = "کراکن (اخبار رسمی)",
        tier = ExchangeTier.TIER_1_MAJOR,
        protocol = SourceProtocol.RSS_OR_ATOM,
        url = "https://blog.kraken.com/feed/",
        descriptionFa = "اطلاعیه‌های رسمی صرافی کراکن درباره پشتیبانی از دارایی‌های جدید",
      ),

      // --- صرافی‌های متوسط جهانی (Tier 2 Mid) ---
      NewsSourceConfig(
        id = "kucoin_listings",
        name = "KuCoin Listings",
        nameFa = "کوکوین (لیستینگ رسمی)",
        tier = ExchangeTier.TIER_2_MID,
        protocol = SourceProtocol.KUCOIN_CMS,
        url = "https://www.kucoin.com/_api/cms/articles?page=1&pageSize=20&category=listing",
        descriptionFa = "اطلاعیه‌های لیستینگ توکن‌های جدید در صرافی کوکوین",
      ),
      NewsSourceConfig(
        id = "htx_listings",
        name = "HTX Listings",
        nameFa = "اچ‌تی‌ایکس / هوبی",
        tier = ExchangeTier.TIER_2_MID,
        protocol = SourceProtocol.HTX_API,
        url =
          "https://www.htx.com/-/x/support/public/getList/v2?language=en-us&page=1&limit=15&oneLevelId=360000031902&twoLevelId=360000039942",
        descriptionFa = "اخبار لیست شدن رمزارزها و جفت‌ارزهای جدید در صرافی HTX",
      ),
      NewsSourceConfig(
        id = "bitfinex_blog",
        name = "Bitfinex Blog",
        nameFa = "بیت‌فینکس (اطلاعیه‌ها)",
        tier = ExchangeTier.TIER_2_MID,
        protocol = SourceProtocol.RSS_OR_ATOM,
        url = "https://blog.bitfinex.com/feed/",
        descriptionFa = "اخبار رسمی لیست توکن‌ها و به‌روزرسانی‌های بازار صرافی بیت‌فینکس",
      ),

      // --- صرافی‌های منطقه‌ای (Regional Exchanges) ---
      NewsSourceConfig(
        id = "nobitex_mag",
        name = "Nobitex",
        nameFa = "نوبیتکس (منطقه‌ای)",
        tier = ExchangeTier.REGIONAL,
        protocol = SourceProtocol.RSS_OR_ATOM,
        url = "https://nobitex.ir/mag/feed/",
        descriptionFa = "اطلاعیه‌های رسمی و اخبار اضافه شدن ارزهای جدید در صرافی نوبیتکس",
      ),
      NewsSourceConfig(
        id = "wallex_blog",
        name = "Wallex",
        nameFa = "والکس (منطقه‌ای)",
        tier = ExchangeTier.REGIONAL,
        protocol = SourceProtocol.RSS_OR_ATOM,
        url = "https://wallex.ir/blog/feed/",
        descriptionFa = "خبرنامه رسمی و اطلاعیه‌های بازارهای جدید صرافی والکس",
      ),
      NewsSourceConfig(
        id = "bitpin_news",
        name = "Bitpin",
        nameFa = "بیت‌پین (منطقه‌ای)",
        tier = ExchangeTier.REGIONAL,
        protocol = SourceProtocol.RSS_OR_ATOM,
        url = "https://bitpin.ir/academy/feed/",
        descriptionFa = "اخبار و اطلاعیه‌های لیستینگ رمزارزهای جدید در بیت‌پین",
      ),
      NewsSourceConfig(
        id = "ramzinex_blog",
        name = "Ramzinex",
        nameFa = "رمزینکس (منطقه‌ای)",
        tier = ExchangeTier.REGIONAL,
        protocol = SourceProtocol.RSS_OR_ATOM,
        url = "https://ramzinex.com/blog/feed/",
        descriptionFa = "وبلاگ و اطلاعیه‌های بازارهای جدید صرافی رمزینکس",
      ),
      NewsSourceConfig(
        id = "tabdeal_mag",
        name = "Tabdeal",
        nameFa = "تبدیل (منطقه‌ای)",
        tier = ExchangeTier.REGIONAL,
        protocol = SourceProtocol.RSS_OR_ATOM,
        url = "https://tabdeal.org/mag/feed/",
        descriptionFa = "مجله و اطلاعیه‌های افزوده شدن رمزارزهای جدید در صرافی تبدیل",
      ),

      // --- منابع معتبر خبری (Credible Crypto Media) ---
      NewsSourceConfig(
        id = "cryptocompare_news",
        name = "CryptoCompare Wire",
        nameFa = "کریپتوکامپر (تجمیع‌کننده معتبر)",
        tier = ExchangeTier.CREDIBLE_MEDIA,
        protocol = SourceProtocol.CRYPTOCOMPARE_NEWS,
        url =
          "https://min-api.cryptocompare.com/data/v2/news/?lang=EN&categories=Exchange,Altcoin,Blockchain",
        descriptionFa = "خوراک لحظه‌ای اخبار صرافی‌ها و آلت‌کوین‌ها از رسانه‌های معتبر جهانی",
      ),
      NewsSourceConfig(
        id = "cointelegraph_rss",
        name = "Cointelegraph",
        nameFa = "کوین‌تلگراف",
        tier = ExchangeTier.CREDIBLE_MEDIA,
        protocol = SourceProtocol.RSS_OR_ATOM,
        url = "https://cointelegraph.com/rss",
        descriptionFa = "پوشش لحظه‌ای اخبار لیستینگ صرافی‌ها، ETF و تحولات بازار رمزارزها",
      ),
      NewsSourceConfig(
        id = "coindesk_rss",
        name = "CoinDesk",
        nameFa = "کوین‌دسک",
        tier = ExchangeTier.CREDIBLE_MEDIA,
        protocol = SourceProtocol.RSS_OR_ATOM,
        url = "https://www.coindesk.com/arc/outboundfeeds/rss/",
        descriptionFa = "اخبار فوری صرافی‌ها، کوین‌بیس، رابین‌هود و جریان سرمایه‌گذاری نهادی",
      ),
      NewsSourceConfig(
        id = "decrypt_rss",
        name = "Decrypt",
        nameFa = "دیکریپت",
        tier = ExchangeTier.CREDIBLE_MEDIA,
        protocol = SourceProtocol.RSS_OR_ATOM,
        url = "https://decrypt.co/feed",
        descriptionFa = "تحلیل‌ها و اخبار جدیدترین توکن‌ها، ایردراپ‌ها و راه‌اندازی شبکه‌ها",
      ),
      NewsSourceConfig(
        id = "theblock_rss",
        name = "The Block",
        nameFa = "د بلاک (The Block)",
        tier = ExchangeTier.CREDIBLE_MEDIA,
        protocol = SourceProtocol.RSS_OR_ATOM,
        url = "https://www.theblock.co/rss.xml",
        descriptionFa = "اخبار تخصصی صرافی‌های بزرگ، تاییدیه‌های ETF و سرمایه‌گذاری‌های کلان",
      ),
      NewsSourceConfig(
        id = "utoday_rss",
        name = "U.Today",
        nameFa = "یوتودی (U.Today)",
        tier = ExchangeTier.CREDIBLE_MEDIA,
        protocol = SourceProtocol.RSS_OR_ATOM,
        url = "https://u.today/rss",
        descriptionFa = "رصد سریع تحرکات نهنگ‌ها، توکن‌سوزی‌ها و جهش‌های قیمتی آلت‌کوین‌ها",
      ),

      // --- شبکه‌های اجتماعی (Social Networks) ---
      NewsSourceConfig(
        id = "reddit_cryptocurrency",
        name = "Reddit r/CryptoCurrency",
        nameFa = "ردیت CryptoCurrency",
        tier = ExchangeTier.SOCIAL,
        protocol = SourceProtocol.REDDIT_JSON,
        url = "https://www.reddit.com/r/CryptoCurrency/new.json?limit=25",
        descriptionFa = "رصد لحظه‌ای پست‌های جدید جامعه کاربری درباره لیستینگ و اخبار داغ",
      ),
      NewsSourceConfig(
        id = "reddit_cryptomarkets",
        name = "Reddit r/CryptoMarkets",
        nameFa = "ردیت CryptoMarkets",
        tier = ExchangeTier.SOCIAL,
        protocol = SourceProtocol.REDDIT_JSON,
        url = "https://www.reddit.com/r/CryptoMarkets/new.json?limit=20",
        descriptionFa = "سیگنال‌های اجتماعی بازار، اخبار صرافی‌ها و تحرکات قیمتی آلت‌کوین‌ها",
      ),
      NewsSourceConfig(
        id = "reddit_altcoin",
        name = "Reddit r/altcoin",
        nameFa = "ردیت Altcoin",
        tier = ExchangeTier.SOCIAL,
        protocol = SourceProtocol.REDDIT_JSON,
        url = "https://www.reddit.com/r/altcoin/new.json?limit=20",
        descriptionFa = "بحث‌های جامعه آلت‌کوین‌ها درباره پروژه‌های نوظهور و پیش‌عرضه‌ها",
      ),
      NewsSourceConfig(
        id = "reddit_binance",
        name = "Reddit r/binance",
        nameFa = "ردیت Binance",
        tier = ExchangeTier.SOCIAL,
        protocol = SourceProtocol.REDDIT_JSON,
        url = "https://www.reddit.com/r/binance/new.json?limit=15",
        descriptionFa = "واکنش‌های سریع کاربران و اخبار پیرامون لیستینگ‌ها و لانچ‌پول بایننس",
      ),
    )
}
