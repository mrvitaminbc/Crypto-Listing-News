package com.example.worker

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.domain.JalaliDateFormatter
import com.example.model.ListingNewsItem

object AlertNotifier {

  const val CHANNEL_PRE_LISTING = "pre_listing_alerts"
  const val CHANNEL_PUMP_CATALYST = "pump_catalyst_alerts"
  const val CHANNEL_WATCHLIST = "watchlist_alerts"
  const val EXTRA_NEWS_ID = "extra_news_id"

  fun createChannels(context: Context) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      val manager = context.getSystemService(NotificationManager::class.java) ?: return

      val preListingChannel =
        NotificationChannel(
            CHANNEL_PRE_LISTING,
            "هشدار پیش از لیست شدن",
            NotificationManager.IMPORTANCE_HIGH,
          )
          .apply {
            description = "اطلاع‌رسانی فوری پیش از باز شدن معاملات رمزارز جدید در صرافی‌ها"
          }

      val pumpChannel =
        NotificationChannel(
            CHANNEL_PUMP_CATALYST,
            "اخبار محرک پامپ و صعود",
            NotificationManager.IMPORTANCE_HIGH,
          )
          .apply {
            description = "اخبار تاثیرگذار و پرشتاب با احتمال اثرگذاری بر قیمت ارزهای دیجیتال"
          }

      val watchlistChannel =
        NotificationChannel(
            CHANNEL_WATCHLIST,
            "واچ‌لیست رمزارزها",
            NotificationManager.IMPORTANCE_DEFAULT,
          )
          .apply {
            description = "اخبار جدید درباره توکن‌های موجود در واچ‌لیست شما"
          }

      manager.createNotificationChannels(listOf(preListingChannel, pumpChannel, watchlistChannel))
    }
  }

  fun hasNotificationPermission(context: Context): Boolean {
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
      ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
        PackageManager.PERMISSION_GRANTED
    } else {
      NotificationManagerCompat.from(context).areNotificationsEnabled()
    }
  }

  fun notifyNewsItems(
    context: Context,
    items: List<ListingNewsItem>,
    watchlistTokens: Set<String>,
  ) {
    if (items.isEmpty() || !hasNotificationPermission(context)) return
    createChannels(context)

    val manager = NotificationManagerCompat.from(context)
    items.take(3).forEach { item ->
      val matchesWatchlist =
        item.tickers.any { ticker -> watchlistTokens.any { it.equals(ticker, ignoreCase = true) } }

      val channelId =
        when {
          item.isPreListingAlert -> CHANNEL_PRE_LISTING
          matchesWatchlist -> CHANNEL_WATCHLIST
          else -> CHANNEL_PUMP_CATALYST
        }

      val prefix =
        when {
          item.isPreListingAlert -> "🚨 پیش از لیست شدن"
          matchesWatchlist -> "⭐ واچ‌لیست"
          else -> "⚡ محرک پامپ (${JalaliDateFormatter.toPersianDigits(item.pumpScore)})"
        }

      val tickerLabel =
        if (item.tickers.isNotEmpty()) " [${item.tickers.joinToString("، ")}]" else ""

      val intent =
        Intent(context, MainActivity::class.java).apply {
          flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
          putExtra(EXTRA_NEWS_ID, item.id)
        }
      val pendingIntent =
        PendingIntent.getActivity(
          context,
          item.id.hashCode(),
          intent,
          PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

      val notification =
        NotificationCompat.Builder(context, channelId)
          .setSmallIcon(R.drawable.ic_launcher_foreground)
          .setContentTitle("$prefix • ${item.sourceNameFa}$tickerLabel")
          .setContentText(item.title)
          .setStyle(
            NotificationCompat.BigTextStyle()
              .bigText("${item.title}\n${item.signalReasonFa}\n${JalaliDateFormatter.formatJalaliCompact(item.publishedAtMillis)}")
          )
          .setPriority(NotificationCompat.PRIORITY_HIGH)
          .setAutoCancel(true)
          .setContentIntent(pendingIntent)
          .build()

      try {
        manager.notify(item.id.hashCode(), notification)
      } catch (_: SecurityException) {
        // Permission revoked concurrently
      }
    }
  }
}
