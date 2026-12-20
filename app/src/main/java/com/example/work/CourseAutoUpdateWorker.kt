package com.example.work

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.data.AppDatabase
import com.example.data.CatalogListResult
import com.example.data.CourseRepository
import com.example.data.CourseSource
import com.example.data.CourseSubscription
import com.example.data.FetchResult
import com.example.settings.AppSettings
import com.example.settings.AppSettingsStore
import com.example.settings.AutoUpdateNetworkMode
import java.util.concurrent.TimeUnit

class CourseAutoUpdateWorker(
    appContext: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        val dao = AppDatabase.getInstance(applicationContext).courseDao()
        val repository = CourseRepository(dao, applicationContext)
        val settingsStore = AppSettingsStore(applicationContext)

        val installedCourses = dao.getCoursesOnce()
        val installedIds = installedCourses.map { it.id }.toSet()

        var updatedCount = 0
        when (val catalogRes = repository.fetchCatalogEntries(CourseSubscription.CATALOG_URL)) {
            is CatalogListResult.Success -> {
                val matchingCatalogEntries = catalogRes.entries.filter {
                    it.courseIdGuess in installedIds
                }
                if (matchingCatalogEntries.isNotEmpty()) {
                    updatedCount += repository.downloadSelectedCatalogCourses(
                        entries = matchingCatalogEntries,
                        base = CourseSubscription.COURSES_BASE_URL,
                        source = CourseSource.URL
                    )
                }
            }
            is CatalogListResult.Error -> {
                // Continue checking individual URL courses if catalog index is unreachable
            }
        }

        installedCourses
            .filter { it.sourceType == CourseSource.URL.name && !it.sourceUrl.isNullOrBlank() }
            .forEach { entity ->
                val url = entity.sourceUrl ?: return@forEach
                when (val fetched = repository.fetchCoursePreviewFromUrl(url)) {
                    is FetchResult.Success -> {
                        repository.importCourseJson(
                            courseJson = fetched.course,
                            source = CourseSource.URL,
                            sourceUrl = url
                        )
                        updatedCount++
                    }
                    is FetchResult.Error -> Unit
                }
            }

        settingsStore.updateLastAutoUpdateAt(System.currentTimeMillis())
        return if (updatedCount >= 0) Result.success() else Result.retry()
    }
}

object CourseAutoUpdateScheduler {
    private const val UNIQUE_WORK_NAME = "bailian_course_auto_update"

    fun syncSchedule(context: Context, settings: AppSettings) {
        val workManager = runCatching { WorkManager.getInstance(context.applicationContext) }.getOrNull() ?: return
        if (!settings.autoUpdateCoursesEnabled) {
            workManager.cancelUniqueWork(UNIQUE_WORK_NAME)
            return
        }

        val networkType = when (settings.autoUpdateNetworkMode) {
            AutoUpdateNetworkMode.WIFI_ONLY -> NetworkType.UNMETERED
            AutoUpdateNetworkMode.WIFI_AND_CELLULAR -> NetworkType.CONNECTED
        }

        val constraints = Constraints.Builder()
            .setRequiredNetworkType(networkType)
            .build()

        val intervalHours = settings.autoUpdateIntervalHours.coerceIn(6, 168).toLong()
        val request = PeriodicWorkRequestBuilder<CourseAutoUpdateWorker>(intervalHours, TimeUnit.HOURS)
            .setConstraints(constraints)
            .build()

        workManager.enqueueUniquePeriodicWork(
            UNIQUE_WORK_NAME,
            ExistingPeriodicWorkPolicy.UPDATE,
            request
        )
    }
}

object BatteryOptimizationHelper {
    fun isIgnoringBatteryOptimizations(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.M) return true
        return runCatching {
            val pm = context.getSystemService(PowerManager::class.java)
            pm?.isIgnoringBatteryOptimizations(context.packageName) == true
        }.getOrDefault(false)
    }

    fun openUnrestrictedBatterySettings(context: Context): Boolean {
        val batteryListIntent = Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val appDetailsIntent = Intent(
            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
            Uri.fromParts("package", context.packageName, null)
        ).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return runCatching {
            context.startActivity(batteryListIntent)
            true
        }.getOrElse {
            runCatching {
                context.startActivity(appDetailsIntent)
                true
            }.getOrDefault(false)
        }
    }
}
