package com.ezsearch.browser.engine.download

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Environment
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.ezsearch.browser.MainActivity
import com.ezsearch.browser.data.local.entity.DownloadEntity
import com.ezsearch.browser.data.repository.DownloadRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.RandomAccessFile
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

data class DownloadProgress(
    val downloadId: Long,
    val url: String,
    val fileName: String,
    val totalBytes: Long = -1,
    val downloadedBytes: Long = 0,
    val isActive: Boolean = true,
    val isCompleted: Boolean = false,
    val isFailed: Boolean = false,
    val filePath: String = ""
)

@Singleton
class MultiThreadDownloader @Inject constructor(
    @ApplicationContext private val context: Context,
    private val downloadRepository: DownloadRepository
) {
    companion object {
        private const val NOTIFICATION_CHANNEL_ID = "ezsearch_downloads"
        private const val NOTIFICATION_ID_BASE = 1000
        private const val THREAD_COUNT = 4
    }

    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    private val _downloads = MutableStateFlow<Map<Long, DownloadProgress>>(emptyMap())
    val downloads: StateFlow<Map<Long, DownloadProgress>> = _downloads.asStateFlow()

    private val activeJobs = ConcurrentHashMap<Long, Job>()
    private var notificationIdCounter = NOTIFICATION_ID_BASE

    init {
        createNotificationChannel()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                NOTIFICATION_CHANNEL_ID,
                "Download Progress",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Shows download progress"
            }
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            nm.createNotificationChannel(channel)
        }
    }

    fun startDownload(
        url: String,
        fileName: String,
        mimeType: String = "",
        fileSize: Long = -1,
        onProgress: ((DownloadProgress) -> Unit)? = null
    ) {
        scope.launch {
            try {
                // Create download record
                val downloadId = downloadRepository.addDownload(fileName, url, mimeType, fileSize)
                val downloadDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
                if (!downloadDir.exists()) downloadDir.mkdirs()
                val file = File(downloadDir, fileName)
                val notificationId = notificationIdCounter++

                val progress = DownloadProgress(
                    downloadId = downloadId,
                    url = url,
                    fileName = fileName,
                    totalBytes = fileSize,
                    filePath = file.absolutePath
                )

                updateProgress(downloadId, progress)
                showNotification(notificationId, fileName, 0)

                // Check if file already partially downloaded
                var downloadedBytes = 0L
                if (file.exists()) {
                    downloadedBytes = file.length()
                }

                // Get file size if not known
                var totalSize = fileSize
                if (totalSize <= 0) {
                    try {
                        val headRequest = Request.Builder().url(url).head().build()
                        val headResponse = httpClient.newCall(headRequest).execute()
                        totalSize = headResponse.header("Content-Length")?.toLongOrNull() ?: -1
                        headResponse.close()
                    } catch (e: Exception) { /* ignore */ }
                }

                if (totalSize > 0 && downloadedBytes >= totalSize) {
                    // Already fully downloaded
                    val p = progress.copy(
                        totalBytes = totalSize,
                        downloadedBytes = totalSize,
                        isCompleted = true,
                        isActive = false
                    )
                    updateProgress(downloadId, p)
                    downloadRepository.updateStatus(downloadId, 1, file.absolutePath)
                    showNotification(notificationId, fileName, 100)
                    return@launch
                }

                // Support resume if server supports Range
                if (downloadedBytes > 0 && totalSize > 0) {
                    val request = Request.Builder()
                        .url(url)
                        .header("Range", "bytes=$downloadedBytes-")
                        .build()
                    val response = httpClient.newCall(request).execute()
                    if (response.code == 206) {
                        // Server supports range, resume download
                        val body = response.body ?: return@launch
                        val raf = RandomAccessFile(file, "rw")
                        raf.seek(downloadedBytes)
                        val buffer = ByteArray(8192)
                        var bytesRead: Int
                        var totalRead = downloadedBytes
                        val inputStream = body.byteStream()
                        while (inputStream.read(buffer).also { bytesRead = it } != -1) {
                            raf.write(buffer, 0, bytesRead)
                            totalRead += bytesRead
                            val p = progress.copy(
                                totalBytes = totalSize,
                                downloadedBytes = totalRead,
                                isCompleted = totalRead >= totalSize
                            )
                            updateProgress(downloadId, p)
                            val pct = if (totalSize > 0) ((totalRead * 100) / totalSize).toInt() else 0
                            showNotification(notificationId, fileName, pct)
                            onProgress?.invoke(p)
                        }
                        raf.close()
                        inputStream.close()
                        response.close()

                        val finalProgress = progress.copy(
                            totalBytes = totalSize,
                            downloadedBytes = totalSize,
                            isCompleted = true,
                            isActive = false
                        )
                        updateProgress(downloadId, finalProgress)
                        downloadRepository.updateStatus(downloadId, 1, file.absolutePath)
                        showNotification(notificationId, fileName, 100)
                        return@launch
                    }
                    response.close()
                }

                // Full download (single-threaded simplified version)
                val request = Request.Builder().url(url).build()
                val response = httpClient.newCall(request).execute()
                val body = response.body ?: return@launch
                if (totalSize <= 0) totalSize = body.contentLength()

                val raf = RandomAccessFile(file, "rw")
                val buffer = ByteArray(8192)
                var bytesRead: Int
                var totalRead = 0L
                val inputStream = body.byteStream()
                while (inputStream.read(buffer).also { bytesRead = it } != -1) {
                    raf.write(buffer, 0, bytesRead)
                    totalRead += bytesRead
                    val p = progress.copy(
                        totalBytes = totalSize,
                        downloadedBytes = totalRead,
                        isCompleted = totalSize > 0 && totalRead >= totalSize
                    )
                    updateProgress(downloadId, p)
                    val pct = if (totalSize > 0) ((totalRead * 100) / totalSize).toInt() else 0
                    showNotification(notificationId, fileName, pct)
                    onProgress?.invoke(p)
                }
                raf.close()
                inputStream.close()
                response.close()

                val finalProgress = progress.copy(
                    totalBytes = totalSize,
                    downloadedBytes = totalRead,
                    isCompleted = true,
                    isActive = false
                )
                updateProgress(downloadId, finalProgress)
                downloadRepository.updateStatus(downloadId, 1, file.absolutePath)
                showNotification(notificationId, fileName, 100)
                showCompleteNotification(notificationId, fileName, file.absolutePath)

            } catch (e: Exception) {
                e.printStackTrace()
                // Mark as failed
                try {
                    val tempDownloadId = downloadRepository.addDownload(fileName, url, mimeType, fileSize)
                    downloadRepository.updateStatus(tempDownloadId, 2)
                } catch (e2: Exception) { /* ignore */ }
            }
        }
    }

    private fun updateProgress(downloadId: Long, progress: DownloadProgress) {
        val current = _downloads.value.toMutableMap()
        current[downloadId] = progress
        _downloads.value = current
    }

    private fun showNotification(notificationId: Int, fileName: String, progress: Int) {
        try {
            val bitmap = if (progress >= 100) {
                android.graphics.Bitmap.createBitmap(1, 1, android.graphics.Bitmap.Config.ARGB_8888)
            } else null

            val notification = NotificationCompat.Builder(context, NOTIFICATION_CHANNEL_ID)
                .setSmallIcon(android.R.drawable.stat_sys_download)
                .setContentTitle("Downloading")
                .setContentText(fileName)
                .setPriority(NotificationCompat.PRIORITY_LOW)
                .setOngoing(progress < 100)
                .setProgress(100, progress, false)
                .setAutoCancel(progress >= 100)
                .build()

            NotificationManagerCompat.from(context).notify(notificationId, notification)
        } catch (e: Exception) { e.printStackTrace() }
    }

    private fun showCompleteNotification(notificationId: Int, fileName: String, filePath: String) {
        try {
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(
                    Uri.fromFile(File(filePath)),
                    "*/*"
                )
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            val pendingIntent = PendingIntent.getActivity(
                context, notificationId, intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val notification = NotificationCompat.Builder(context, NOTIFICATION_CHANNEL_ID)
                .setSmallIcon(android.R.drawable.stat_sys_download_done)
                .setContentTitle("Download Complete")
                .setContentText(fileName)
                .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                .setAutoCancel(true)
                .setContentIntent(pendingIntent)
                .build()

            NotificationManagerCompat.from(context).notify(notificationId, notification)
        } catch (e: Exception) { e.printStackTrace() }
    }

    fun cancelDownload(downloadId: Long) {
        activeJobs[downloadId]?.cancel()
        activeJobs.remove(downloadId)
        val current = _downloads.value.toMutableMap()
        val existing = current[downloadId]
        if (existing != null) {
            current[downloadId] = existing.copy(isActive = false, isFailed = true)
        }
        _downloads.value = current
    }
}
