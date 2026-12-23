package com.fromdevstudio.devstudiostore.download

import android.content.Context
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.IOException
import java.security.MessageDigest
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

sealed interface DownloadState {
    data object Idle : DownloadState
    data class Downloading(val percent: Int, val received: Long, val total: Long, val bytesPerSecond: Long, val etaSeconds: Long?) : DownloadState
    data object Paused : DownloadState
    data object Cancelled : DownloadState
    data class Completed(val file: File, val sha256: String) : DownloadState
    data class Failed(val message: String, val retryable: Boolean) : DownloadState
}

class ApkDownloader(private val context: Context) {
    private val client = OkHttpClient.Builder().connectTimeout(20, TimeUnit.SECONDS).readTimeout(60, TimeUnit.SECONDS).build()
    private val notification = DownloadNotificationHelper(context)
    private val mutableState = MutableStateFlow<DownloadState>(DownloadState.Idle)
    val state: StateFlow<DownloadState> = mutableState.asStateFlow()
    @Volatile private var paused = false
    @Volatile private var cancelled = false
    private val pauseMonitor = Object()

    fun pause() { paused = true; mutableState.value = DownloadState.Paused; notification.show(-1, "APK download paused", true) }
    fun resume() { paused = false; synchronized(pauseMonitor) { pauseMonitor.notifyAll() } }
    fun cancel() { cancelled = true; resume(); notification.cancel(); mutableState.value = DownloadState.Cancelled }

    suspend fun download(url: String, fileName: String, expectedSha256: String? = null, maxAttempts: Int = 3): File = withContext(Dispatchers.IO) {
        require(url.startsWith("https://", true)) { "Only HTTPS APK downloads are allowed." }
        require(maxAttempts in 1..5) { "Retry attempts must be between 1 and 5." }
        cancelled = false; paused = false
        val directory = File(context.getExternalFilesDir(android.os.Environment.DIRECTORY_DOWNLOADS) ?: context.filesDir, "downloads")
        check(directory.exists() || directory.mkdirs()) { "Unable to create APK download directory." }
        val safeName = fileName.replace(Regex("[^A-Za-z0-9._-]"), "_").take(100).let { if (it.endsWith(".apk", true)) it else "$it.apk" }
        val target = File(directory, safeName); val part = File(directory, "$safeName.part")
        var lastFailure: Exception? = null
        var completedFile: File? = null
        for (attempt in 0 until maxAttempts) {
            try {
                val request = Request.Builder().url(url).header("User-Agent", "DevStudioStore/1.0").build()
                val call = client.newCall(request)
                val job = currentCoroutineContext()[Job]
                val cancellationHandle = job?.invokeOnCompletion { cause -> if (cause is CancellationException) call.cancel() }
                try {
                    call.execute().use { response ->
                        if (!response.isSuccessful) throw IOException("APK server returned HTTP ${response.code}")
                        val body = response.body ?: throw IOException("APK response was empty")
                        val total = body.contentLength()
                        var received = 0L
                        var lastBytes = 0L
                        var lastTime = System.nanoTime()
                        var speed = 0L
                        body.byteStream().use { input -> part.outputStream().buffered().use { output ->
                            val buffer = ByteArray(64 * 1024)
                            while (true) {
                                currentCoroutineContext().ensureActive()
                                if (cancelled) throw CancellationException("Download cancelled by user")
                                synchronized(pauseMonitor) { while (paused && !cancelled) pauseMonitor.wait(500L) }
                                if (cancelled) throw CancellationException("Download cancelled by user")
                                val count = input.read(buffer)
                                if (count < 0) break
                                output.write(buffer, 0, count)
                                received += count
                                val now = System.nanoTime()
                                val elapsed = (now - lastTime) / 1_000_000_000.0
                                if (elapsed >= 0.5) {
                                    speed = ((received - lastBytes) / elapsed).toLong().coerceAtLeast(0L)
                                    lastBytes = received
                                    lastTime = now
                                }
                                val percent = if (total > 0L) ((received * 100L) / total).toInt().coerceIn(0, 100) else -1
                                val eta = if (speed > 0L && total > received) ((total - received) / speed) else null
                                mutableState.value = DownloadState.Downloading(percent, received, total, speed, eta)
                                notification.show(percent, "Downloading $safeName")
                            }
                        } }
                        check(part.isFile && part.length() > 0L) { "Downloaded APK is empty." }
                        val digest = sha256(part)
                        if (!expectedSha256.isNullOrBlank()) require(digest.equals(expectedSha256.trim(), true)) { "APK SHA-256 verification failed." }
                        if (target.exists() && !target.delete()) error("Unable to replace previous APK file.")
                        if (!part.renameTo(target)) {
                            part.copyTo(target, overwrite = true)
                            check(part.delete()) { "Unable to clean temporary download." }
                        }
                        completedFile = target
                        mutableState.value = DownloadState.Completed(target, digest)
                        notification.finish()
                    }
                } finally {
                    cancellationHandle?.dispose()
                }
                if (completedFile != null) break
            } catch (cancel: CancellationException) {
                part.delete()
                mutableState.value = DownloadState.Cancelled
                notification.cancel()
                throw cancel
            } catch (failure: Exception) {
                lastFailure = failure
                if (attempt < maxAttempts - 1) {
                    part.delete()
                    Thread.sleep(500L * (attempt + 1))
                }
            }
        }
        completedFile ?: run {
            val failure = lastFailure ?: IOException("APK download failed")
            mutableState.value = DownloadState.Failed(failure.message ?: "APK download failed", true)
            notification.cancel()
            throw failure
        }
    }

    fun sha256(file: File): String {
        val digest = MessageDigest.getInstance("SHA-256")
        file.inputStream().buffered().use { input -> val buffer = ByteArray(64 * 1024); while (true) { val count = input.read(buffer); if (count < 0) break; digest.update(buffer, 0, count) } }
        return digest.digest().joinToString("") { "%02x".format(it) }
    }
    fun clearCache(): Boolean = runCatching { context.cacheDir.deleteRecursively() }.getOrDefault(false)
}
