package moe.shizuku.plugin.wallyou

import android.content.Context
import android.graphics.Bitmap
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import java.net.URI
import java.security.MessageDigest
import java.util.concurrent.TimeUnit

/**
 * Bounded, duplicate-safe background download queue.
 *
 * WorkManager owns persistence/retries across process death. The queue only accepts
 * HTTPS/HTTP image URLs already accepted by WallpaperManagerHelper; no arbitrary file
 * or content URI is fetched from the network worker.
 */
internal object WallYouDownloadQueue {
    private const val TAG = "wallyou-download"

    fun isValidRequest(url: String, title: String?): Boolean =
        url.length <= 4_096 &&
            isSafeDownloadUrl(url) &&
            (title == null || title.length <= 200)

    private fun isSafeDownloadUrl(url: String): Boolean = runCatching {
        val uri = URI(url)
        uri.scheme in setOf("https", "http") &&
            !uri.host.isNullOrBlank() &&
            uri.rawUserInfo == null
    }.getOrDefault(false)

    fun enqueue(context: Context, url: String, title: String?): Boolean {
        if (!isValidRequest(url, title)) return false
        val key = workName(url)
        val request = OneTimeWorkRequestBuilder<WallYouDownloadWorker>()
            .setInputData(
                workDataOf(
                    WallYouDownloadWorker.KEY_URL to url,
                    WallYouDownloadWorker.KEY_TITLE to title.orEmpty()
                )
            )
            .setConstraints(
                Constraints.Builder()
                    .setRequiredNetworkType(NetworkType.CONNECTED)
                    .build()
            )
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 10, TimeUnit.SECONDS)
            .addTag(TAG)
            .addTag(key)
            .build()
        WorkManager.getInstance(context.applicationContext)
            .enqueueUniqueWork(key, ExistingWorkPolicy.KEEP, request)
        return true
    }

    fun cancel(context: Context, url: String) {
        if (isSafeDownloadUrl(url)) {
            WorkManager.getInstance(context.applicationContext)
                .cancelUniqueWork(workName(url))
        }
    }

    fun workName(url: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
            .digest(url.toByteArray(Charsets.UTF_8))
        return "wallyou-download-" + digest.take(12).joinToString("") { "%02x".format(it) }
    }
}

internal class WallYouDownloadWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val url = inputData.getString(KEY_URL) ?: return Result.failure()
        val title = inputData.getString(KEY_TITLE)?.take(200)
        if (!WallYouDownloadQueue.isValidRequest(url, title)) return Result.failure()

        setProgress(workDataOf("progress" to 5))
        val bitmap = WallpaperManagerHelper.fetchBitmap(applicationContext, url)
            ?: return if (runAttemptCount < MAX_RETRIES) Result.retry() else Result.failure()

        return try {
            setProgress(workDataOf("progress" to 75))
            val result = WallpaperManagerHelper.saveToGallery(applicationContext, bitmap, title)
            if (result.isSuccess) {
                setProgress(workDataOf("progress" to 100))
                Result.success(workDataOf(KEY_OUTPUT_URI to result.getOrNull()?.toString().orEmpty()))
            } else if (runAttemptCount < MAX_RETRIES) {
                Result.retry()
            } else {
                Result.failure(workDataOf(KEY_ERROR to result.exceptionOrNull()?.message.orEmpty()))
            }
        } finally {
            if (!bitmap.isRecycled) bitmap.recycle()
        }
    }

    companion object {
        const val KEY_URL = "wallpaper_url"
        const val KEY_TITLE = "wallpaper_title"
        const val KEY_OUTPUT_URI = "output_uri"
        const val KEY_ERROR = "error"
        private const val MAX_RETRIES = 2
    }
}
