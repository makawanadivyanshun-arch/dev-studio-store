package com.fromdevstudio.devstudiostore.data

import com.fromdevstudio.devstudiostore.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.net.URI
import java.util.concurrent.TimeUnit

class GitHubApiService {
 data class ReleaseRef(val owner:String,val repo:String,val tag:String)
 data class ReleaseInfo(val name:String,val version:String,val notes:String,val apkUrl:String,val author:String,val downloads:Long,val size:Long,val htmlUrl:String)
 private val client=OkHttpClient.Builder().callTimeout(35,TimeUnit.SECONDS).build()
 fun parseReleaseUrl(raw:String):ReleaseRef { val u=URI(raw.trim()); require(u.scheme=="https" && u.host.equals("github.com",true)) { "Enter a valid HTTPS GitHub release URL." }; val p=u.path.trim('/').split('/'); require(p.size>=5 && p[0].isNotBlank() && p[1].isNotBlank() && p[2]=="releases" && p[3]=="tag") { "URL must look like https://github.com/owner/repo/releases/tag/tag" }; val tag = p.drop(4).joinToString("/"); require(tag.isNotBlank() && !tag.contains("..")) { "Release tag is invalid." }; return ReleaseRef(p[0],p[1],tag) }
 suspend fun fetch(raw:String):ReleaseInfo=withContext(Dispatchers.IO) { val ref=parseReleaseUrl(raw); val url="https://api.github.com/repos/${ref.owner}/${ref.repo}/releases/tags/${java.net.URLEncoder.encode(ref.tag,"UTF-8").replace("+","%20")}"; val b=Request.Builder().url(url).header("Accept","application/vnd.github+json").header("X-GitHub-Api-Version","2022-11-28"); if(BuildConfig.GITHUB_TOKEN.isNotBlank()) b.header("Authorization","Bearer ${BuildConfig.GITHUB_TOKEN}"); client.newCall(b.build()).execute().use { r-> if(!r.isSuccessful) error(when(r.code){403->"GitHub rate limit or access denied (403). Try again later or configure GITHUB_TOKEN.";404->"Release not found (404). Check owner, repository and tag.";else->"GitHub request failed: HTTP ${r.code}"}); val j=JSONObject(r.body?.string()?:error("Empty GitHub response")); val assets=j.getJSONArray("assets"); val apks=(0 until assets.length()).map{assets.getJSONObject(it)}.filter{it.optString("name").endsWith(".apk",true)}; require(apks.isNotEmpty()){"This release has no APK asset."}; val asset=apks.sortedByDescending{val n=it.optString("name").lowercase(); (if("universal" in n) 3 else 0)+(if("arm64" in n) 2 else 0)}.first(); ReleaseInfo(j.optString("name").ifBlank{ref.repo},j.optString("tag_name",ref.tag),j.optString("body"),asset.getString("browser_download_url"),j.optJSONObject("author")?.optString("login")?:ref.owner,asset.optLong("download_count"),asset.optLong("size"),j.optString("html_url")) } }
}
