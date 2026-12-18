package com.example

import android.app.Application
import com.example.data.local.AppDatabase
import com.example.data.local.PreferencesManager
import com.example.data.repository.NewsRepository
import com.example.worker.AlertNotifier
import com.example.worker.ListingMonitorWorker
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class ListingRadarApplication : Application() {

  private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

  val database: AppDatabase by lazy { AppDatabase.getInstance(this) }
  val preferencesManager: PreferencesManager by lazy { PreferencesManager(this) }
  val repository: NewsRepository by lazy {
    NewsRepository(
      context = applicationContext,
      database = database,
      preferencesManager = preferencesManager,
    )
  }

  override fun onCreate() {
    super.onCreate()
    AlertNotifier.createChannels(this)
    appScope.launch {
      val prefs = preferencesManager.preferencesFlow.first()
      if (prefs.backgroundMonitoringEnabled) {
        ListingMonitorWorker.schedule(applicationContext)
      }
    }
  }
}
