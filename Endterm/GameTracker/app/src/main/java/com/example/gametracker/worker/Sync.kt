package com.example.gametracker.worker

import android.content.Context
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.ListenableWorker
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.gametracker.GameTrackerApp
import com.example.gametracker.domain.Result as AppResult
import com.example.gametracker.notifications.Notifications
import java.util.concurrent.TimeUnit

class CatalogSyncWorker(appContext: Context, params: WorkerParameters) : CoroutineWorker(appContext, params) {
    override suspend fun doWork(): ListenableWorker.Result {
        val app = applicationContext as GameTrackerApp
        val result = app.catalogRepository.refreshGames("")
        if (result is AppResult.Success<Int>) {
            if (result.data > 0) Notifications.showCatalogUpdate(applicationContext, result.data)
            return ListenableWorker.Result.success()
        }
        return if (runAttemptCount < 3) ListenableWorker.Result.retry() else ListenableWorker.Result.failure()
    }
}

object SyncScheduler {
    private val networkOnly = Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build()

    fun schedule(context: Context) {
        val request = PeriodicWorkRequestBuilder<CatalogSyncWorker>(12, TimeUnit.HOURS)
            .setConstraints(networkOnly)
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 30, TimeUnit.SECONDS)
            .build()
        WorkManager.getInstance(context)
            .enqueueUniquePeriodicWork("catalog-sync", ExistingPeriodicWorkPolicy.KEEP, request)
    }

    fun runNow(context: Context) {
        val request = OneTimeWorkRequestBuilder<CatalogSyncWorker>()
            .setConstraints(networkOnly)
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 30, TimeUnit.SECONDS)
            .build()
        WorkManager.getInstance(context)
            .enqueueUniqueWork("catalog-sync-now", ExistingWorkPolicy.REPLACE, request)
    }
}
