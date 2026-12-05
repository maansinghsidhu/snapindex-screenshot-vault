package io.appfactory.snapindex.platform

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import io.appfactory.snapindex.SnapIndexApp
import io.appfactory.snapindex.data.runPurge
import io.appfactory.snapindex.domain.PurgeRule
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.first
import java.io.IOException
import java.util.concurrent.TimeUnit

interface PurgeScheduler {
    fun apply(rule: PurgeRule)
}

class WorkManagerPurgeScheduler(private val context: Context) : PurgeScheduler {
    override fun apply(rule: PurgeRule) {
        val wm = WorkManager.getInstance(context)
        if (rule == PurgeRule.OFF) {
            wm.cancelUniqueWork(PurgeWorker.NAME)
            return
        }
        val request = PeriodicWorkRequestBuilder<PurgeWorker>(1, TimeUnit.DAYS).build()
        wm.enqueueUniquePeriodicWork(PurgeWorker.NAME, ExistingPeriodicWorkPolicy.UPDATE, request)
    }
}

class NoOpPurgeScheduler : PurgeScheduler {
    var lastRule: PurgeRule? = null

    override fun apply(rule: PurgeRule) {
        lastRule = rule
    }
}

/** Daily WorkManager job: auto-archives / cleans transient 2FA, tracking and parking screenshots (Pro). */
class PurgeWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    @Suppress("TooGenericExceptionCaught")
    override suspend fun doWork(): Result {
        val container = (applicationContext as? SnapIndexApp)?.container ?: return Result.failure()
        return try {
            container.entitlements.refreshEntitlements()
            if (container.entitlements.tier.value != AppTier.PRO) {
                Result.success()
            } else {
                val rule = container.settings.purgeRule.first()
                container.repository.runPurge(rule)
                container.refreshWidget()
                Result.success()
            }
        } catch (ce: CancellationException) {
            throw ce
        } catch (_: IOException) {
            Result.retry()
        } catch (_: Exception) {
            Result.failure()
        }
    }

    companion object {
        const val NAME = "snapindex_auto_expire"
    }
}
