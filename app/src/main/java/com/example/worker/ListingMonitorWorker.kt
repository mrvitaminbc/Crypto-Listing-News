package com.example.worker

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.ListingRadarApplication
import java.util.concurrent.TimeUnit

class ListingMonitorWorker(
  appContext: Context,
  workerParams: WorkerParameters,
) : CoroutineWorker(appContext, workerParams) {

  override suspend fun doWork(): Result {
    val app = applicationContext as? ListingRadarApplication ?: return Result.failure()
    return try {
      app.repository.refreshNews(triggerNotifications = true)
      Result.success()
    } catch (_: Exception) {
      Result.retry()
    }
  }

  companion object {
    private const val WORK_NAME = "listing_radar_periodic_monitor"

    fun schedule(context: Context) {
      val constraints =
        Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build()

      val request =
        PeriodicWorkRequestBuilder<ListingMonitorWorker>(15, TimeUnit.MINUTES)
          .setConstraints(constraints)
          .build()

      WorkManager.getInstance(context)
        .enqueueUniquePeriodicWork(WORK_NAME, ExistingPeriodicWorkPolicy.KEEP, request)
    }

    fun cancel(context: Context) {
      WorkManager.getInstance(context).cancelUniqueWork(WORK_NAME)
    }
  }
}
