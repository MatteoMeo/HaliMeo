package it.halimeo.app.sync
import android.content.Context
import androidx.work.*
import it.halimeo.app.data.DiaryRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class SyncWorker(c:Context,p:WorkerParameters):CoroutineWorker(c,p) {
    override suspend fun doWork()=withContext(Dispatchers.IO) {
        try { DiaryRepository(applicationContext).syncNow(); Result.success() }
        catch (cancelled: CancellationException) {
            throw cancelled
        }
        catch (error: Exception) {
            android.util.Log.w(
                "HaliMeoSync",
                "Sync failed (attempt ${runAttemptCount + 1}/6): ${error.javaClass.simpleName}: ${error.message}",
                error
            )
            if (runAttemptCount < 5) Result.retry() else Result.failure()
        }
    }
}
object SyncScheduler {
    fun requestImmediate(c: Context) {
        val work = OneTimeWorkRequestBuilder<SyncWorker>()
            .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
            // The server may be temporarily offline even while the device has internet.
            // Back off before retrying instead of waking the app repeatedly.
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 5, java.util.concurrent.TimeUnit.MINUTES)
            .build()
        WorkManager.getInstance(c).enqueueUniqueWork("halimeo-sync-now", ExistingWorkPolicy.KEEP, work)
    }
    fun schedule(c:Context) {
        val work=PeriodicWorkRequestBuilder<SyncWorker>(15,java.util.concurrent.TimeUnit.MINUTES)
            .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build()).build()
        WorkManager.getInstance(c).enqueueUniquePeriodicWork("halimeo-sync",ExistingPeriodicWorkPolicy.UPDATE,work)
    }
}
