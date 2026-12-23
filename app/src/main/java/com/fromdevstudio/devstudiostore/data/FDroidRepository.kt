package com.fromdevstudio.devstudiostore.data

import android.util.JsonReader
import android.util.JsonToken
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.InputStreamReader
import java.nio.charset.StandardCharsets
import java.util.concurrent.TimeUnit

class FDroidRepository(private val cacheDir: File) {
    private val client = OkHttpClient.Builder().connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(90, TimeUnit.SECONDS).build()
    private val cache = File(cacheDir, "fdroid-index-v2.json")
    private val etagFile = File(cacheDir, "fdroid-index-v2.etag")
    private val modifiedFile = File(cacheDir, "fdroid-index-v2.modified")
    @Volatile var lastSyncedAt: Long = cache.takeIf { it.exists() }?.lastModified() ?: 0L
        private set

    suspend fun load(force: Boolean = false): List<AppModel> = withContext(Dispatchers.IO) {
        val fresh = cache.isFile && System.currentTimeMillis() - cache.lastModified() < CACHE_TTL
        if (!force && fresh) return@withContext parseStreaming(cache)
        val builder = Request.Builder().url(INDEX_URL).header("Accept-Encoding", "gzip")
        etagFile.takeIf { it.isFile }?.readText()?.trim()?.takeIf { it.isNotEmpty() }?.let { builder.header("If-None-Match", it) }
        modifiedFile.takeIf { it.isFile }?.readText()?.trim()?.takeIf { it.isNotEmpty() }?.let { builder.header("If-Modified-Since", it) }
        try {
            client.newCall(builder.build()).execute().use { response ->
                if (response.code == 304 && cache.isFile) {
                    // Cached index is still current; parse it below.
                } else if (!response.isSuccessful) {
                    if (!cache.isFile) error("F-Droid index request failed: HTTP ${response.code}")
                } else {
                    val body = response.body ?: error("F-Droid returned an empty index")
                    val part = File(cache.parentFile, cache.name + ".part")
                    var bytes = 0L
                    body.byteStream().use { input -> part.outputStream().buffered().use { output ->
                        val buffer = ByteArray(64 * 1024)
                        while (true) {
                            val count = input.read(buffer)
                            if (count < 0) break
                            bytes += count
                            require(bytes <= MAX_INDEX_BYTES) { "F-Droid index exceeds the 48 MiB safety limit" }
                            output.write(buffer, 0, count)
                        }
                    } }
                    require(part.length() > 0L) { "F-Droid index is empty" }
                    if (!part.renameTo(cache)) { part.copyTo(cache, overwrite = true); part.delete() }
                    response.header("ETag")?.let { etagFile.writeText(it) }
                    response.header("Last-Modified")?.let { modifiedFile.writeText(it) }
                    lastSyncedAt = System.currentTimeMillis()
                }
            }
            parseStreaming(cache)
        } catch (failure: Exception) {
            if (cache.isFile) parseStreaming(cache) else throw failure
        }
    }

    private fun parseStreaming(file: File): List<AppModel> {
        val result = ArrayList<AppModel>(512)
        JsonReader(InputStreamReader(file.inputStream().buffered(), StandardCharsets.UTF_8)).use { reader ->
            reader.isLenient = false
            reader.beginObject()
            while (reader.hasNext()) {
                when (reader.nextName()) {
                    "packages" -> {
                        reader.beginObject()
                        while (reader.hasNext() && result.size < MAX_APPS) {
                            val packageName = reader.nextName()
                            parsePackage(reader, packageName)?.let(result::add)
                        }
                        while (reader.hasNext()) { reader.nextName(); reader.skipValue() }
                        reader.endObject()
                    }
                    else -> reader.skipValue()
                }
            }
            reader.endObject()
        }
        return result
    }

    private fun parsePackage(reader: JsonReader, packageName: String): AppModel? {
        var name = packageName
        var summary = ""
        var author = "F-Droid"
        var icon: String? = null
        var category = "Tools"
        var newestAdded = Long.MIN_VALUE
        var versionName = ""
        var apkPath = ""
        var apkSize = 0L
        var sha256: String? = null
        reader.beginObject()
        while (reader.hasNext()) {
            when (reader.nextName()) {
                "metadata" -> {
                    reader.beginObject()
                    while (reader.hasNext()) when (reader.nextName()) {
                        "name" -> name = reader.safeString(name)
                        "summary" -> summary = reader.safeString("")
                        "authorName" -> author = reader.safeString("F-Droid")
                        "icon" -> icon = reader.safeString("").takeIf(String::isNotBlank)
                        else -> reader.skipValue()
                    }
                    reader.endObject()
                }
                "categories" -> {
                    if (reader.peek() == JsonToken.BEGIN_ARRAY) {
                        reader.beginArray(); if (reader.hasNext()) category = reader.safeString("Tools")
                        while (reader.hasNext()) reader.skipValue(); reader.endArray()
                    } else reader.skipValue()
                }
                "versions" -> {
                    reader.beginObject()
                    while (reader.hasNext()) {
                        reader.nextName()
                        var added = 0L; var version = ""; var fileName = ""; var size = 0L; var hash: String? = null
                        reader.beginObject()
                        while (reader.hasNext()) when (reader.nextName()) {
                            "added" -> added = reader.safeLong()
                            "versionName" -> version = reader.safeString("")
                            "file" -> {
                                reader.beginObject()
                                while (reader.hasNext()) when (reader.nextName()) {
                                    "name" -> fileName = reader.safeString("")
                                    "size" -> size = reader.safeLong()
                                    "sha256" -> hash = reader.safeString("").takeIf(String::isNotBlank)
                                    else -> reader.skipValue()
                                }
                                reader.endObject()
                            }
                            else -> reader.skipValue()
                        }
                        reader.endObject()
                        if (added >= newestAdded && fileName.endsWith(".apk", true)) {
                            newestAdded = added; versionName = version; apkPath = fileName; apkSize = size; sha256 = hash
                        }
                    }
                    reader.endObject()
                }
                else -> reader.skipValue()
            }
        }
        reader.endObject()
        if (apkPath.isBlank()) return null
        val iconUrl = icon?.let { if (it.startsWith("https://")) it else "https://f-droid.org/repo/$it" }
        return AppModel(
            id = "fdroid:$packageName", name = name, version = versionName,
            notes = summary, apkUrl = "https://f-droid.org/repo/$apkPath", author = author,
            category = category, logoUrl = iconUrl, source = "F-Droid", packageName = packageName,
            description = summary, sha256 = sha256, apkSize = apkSize
        )
    }

    private fun JsonReader.safeString(fallback: String): String = try {
        if (peek() == JsonToken.NULL) { nextNull(); fallback } else nextString()
    } catch (_: Exception) { skipValue(); fallback }
    private fun JsonReader.safeLong(): Long = try {
        if (peek() == JsonToken.NULL) { nextNull(); 0L } else nextLong()
    } catch (_: Exception) { skipValue(); 0L }

    companion object {
        private const val INDEX_URL = "https://f-droid.org/repo/index-v2.json"
        private const val MAX_INDEX_BYTES = 48L * 1024L * 1024L
        private const val MAX_APPS = 5000
        private const val CACHE_TTL = 6L * 60L * 60L * 1000L
    }
}
