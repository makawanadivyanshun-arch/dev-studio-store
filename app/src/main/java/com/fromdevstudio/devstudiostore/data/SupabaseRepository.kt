package com.fromdevstudio.devstudiostore.data

import com.fromdevstudio.devstudiostore.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder
import java.nio.charset.StandardCharsets
import java.util.concurrent.TimeUnit

class SupabaseRepository {
    private val base = BuildConfig.SUPABASE_URL.trim().trimEnd('/')
    private val key = BuildConfig.SUPABASE_ANON_KEY.trim()
    val configured: Boolean get() = base.startsWith("https://", true) && key.isNotBlank()
    private val client = OkHttpClient.Builder().connectTimeout(10, TimeUnit.SECONDS).readTimeout(20, TimeUnit.SECONDS).build()
    private val json = "application/json; charset=utf-8".toMediaType()
    private fun request(path: String): Request.Builder = Request.Builder().url("$base/rest/v1/$path")
        .header("apikey", key).header("Authorization", "Bearer $key").header("Accept", "application/json")

    suspend fun catalog(): List<AppModel> = withContext(Dispatchers.IO) {
        if (!configured) return@withContext emptyList()
        client.newCall(request("apps?select=id,name,package_name,logo_url,description,version,download_url,source_type,views,downloads,rating,category,author&limit=1000").build()).execute().use { response ->
            if (!response.isSuccessful) error("Supabase catalog HTTP ${response.code}")
            val rows = JSONArray(response.body?.string() ?: "[]")
            (0 until rows.length()).mapNotNull { index ->
                val row = rows.optJSONObject(index) ?: return@mapNotNull null
                val url = row.optString("download_url").takeIf { it.startsWith("https://") } ?: return@mapNotNull null
                AppModel(
                    id = row.optString("id"), name = row.optString("name", "Unnamed app"),
                    packageName = row.optString("package_name"), logoUrl = row.optString("logo_url").takeIf { it.startsWith("https://") },
                    notes = row.optString("description"), description = row.optString("description"),
                    version = row.optString("version"), apkUrl = url, source = row.optString("source_type", "Supabase"),
                    views = row.optLong("views"), downloads = row.optLong("downloads"), rating = row.optDouble("rating"),
                    category = row.optString("category", "Tools"), author = row.optString("author", "Supabase"), verified = true
                )
            }
        }
    }

    suspend fun incrementViews(id: String) = withContext(Dispatchers.IO) {
        if (!configured) return@withContext
        val payload = JSONObject().put("p_app_id", id).toString().toRequestBody(json)
        client.newCall(request("rpc/increment_app_views").post(payload).build()).execute().use {
            if (!it.isSuccessful) error("Supabase view counter HTTP ${it.code}")
        }
    }

    suspend fun recordDownload(id: String) = withContext(Dispatchers.IO) {
        if (!configured) return@withContext
        val payload = JSONObject().put("p_app_id", id).toString().toRequestBody(json)
        client.newCall(request("rpc/increment_app_downloads").post(payload).build()).execute().use {
            if (!it.isSuccessful) error("Supabase download counter HTTP ${it.code}")
        }
    }

    suspend fun reviews(appId: String): List<UserReview> = withContext(Dispatchers.IO) {
        if (!configured) return@withContext emptyList()
        val encoded = URLEncoder.encode(appId, StandardCharsets.UTF_8.name())
        client.newCall(request("reviews?app_id=eq.$encoded&select=id,app_id,author,rating,comment,created_at&order=created_at.desc&limit=100").build()).execute().use { response ->
            if (!response.isSuccessful) error("Supabase reviews HTTP ${response.code}")
            val array = JSONArray(response.body?.string() ?: "[]")
            (0 until array.length()).map { i -> val row = array.getJSONObject(i); UserReview(row.optString("id"), row.optString("app_id"), row.optString("author"), row.optInt("rating"), row.optString("comment"), row.optString("created_at")) }
        }
    }

    suspend fun submitReview(appId: String, author: String, rating: Int, comment: String) = withContext(Dispatchers.IO) {
        val cleanAuthor = author.trim(); val cleanComment = comment.trim()
        require(cleanAuthor.length in 2..40) { "Name must be 2–40 characters." }
        require(rating in 1..5) { "Rating must be from 1 to 5." }
        require(cleanComment.length in 5..500) { "Review must be 5–500 characters." }
        require(!Regex("https?://|www\\.", RegexOption.IGNORE_CASE).containsMatchIn(cleanComment)) { "Links are not allowed in reviews." }
        require(!Regex("(.)\\1{7,}").containsMatchIn(cleanComment)) { "Please avoid repeated characters." }
        check(configured) { "Supabase is not configured." }
        val encoded = URLEncoder.encode(appId, StandardCharsets.UTF_8.name())
        val duplicatePath = "reviews?app_id=eq.$encoded&author=eq.${URLEncoder.encode(cleanAuthor, "UTF-8")}&comment=eq.${URLEncoder.encode(cleanComment, "UTF-8")}&select=id&limit=1"
        client.newCall(request(duplicatePath).build()).execute().use { if (!it.isSuccessful) error("Unable to validate duplicate review.") else require(JSONArray(it.body?.string() ?: "[]").length() == 0) { "A matching review already exists." } }
        val payload = JSONObject().put("app_id", appId).put("author", cleanAuthor).put("rating", rating).put("comment", cleanComment).toString().toRequestBody(json)
        client.newCall(request("reviews").post(payload).header("Prefer", "return=minimal").build()).execute().use { if (!it.isSuccessful) error("Review submission failed: HTTP ${it.code}") }
    }
}
