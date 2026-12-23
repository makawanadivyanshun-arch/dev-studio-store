package com.fromdevstudio.devstudiostore.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Locale

class CatalogRepository(
    private val fdroid: FDroidRepository,
    private val github: GitHubApiService,
    private val supabase: SupabaseRepository = SupabaseRepository()
) {
    suspend fun load(force: Boolean = false): List<AppModel> = withContext(Dispatchers.IO) {
        val sources = mutableListOf<AppModel>()
        runCatching { sources += fdroid.load(force) }
        if (supabase.configured) runCatching { sources += supabase.catalog() }
        mergeAndRank(sources)
    }

    suspend fun addRelease(url: String): AppModel {
        val ref = github.parseReleaseUrl(url)
        val release = github.fetch(url)
        return AppModel(
            id = "github:${ref.owner}/${ref.repo}/${ref.tag}", name = release.name,
            owner = ref.owner, repo = ref.repo, tag = ref.tag, version = release.version,
            notes = release.notes, description = release.notes, apkUrl = release.apkUrl,
            author = release.author, downloads = release.downloads, source = "GitHub",
            apkSize = release.size, verified = true
        )
    }

    fun mergeAndRank(items: List<AppModel>): List<AppModel> {
        val unique = LinkedHashMap<String, AppModel>()
        items.filter { it.name.isNotBlank() && it.apkUrl.startsWith("https://") && it.apkUrl.endsWith(".apk", true) }
            .forEach { app ->
                val key = app.packageName.trim().lowercase(Locale.ROOT).ifBlank { app.id.trim().lowercase(Locale.ROOT) }
                val current = unique[key]
                if (current == null || score(app) > score(current)) unique[key] = app
            }
        return unique.values.sortedWith(compareByDescending<AppModel> { score(it) }.thenBy { it.name.lowercase(Locale.ROOT) })
    }

    fun filter(apps: List<AppModel>, query: String, category: String): List<AppModel> {
        val q = query.trim().lowercase(Locale.ROOT)
        return apps.asSequence()
            .filter { category.equals("All", true) || it.category.equals(category, true) }
            .filter { q.isBlank() || listOf(it.name, it.author, it.notes, it.description, it.packageName, it.source, it.version).any { value -> value.lowercase(Locale.ROOT).contains(q) } }
            .sortedWith(compareByDescending<AppModel> { score(it) }.thenBy { it.name.lowercase(Locale.ROOT) })
            .toList()
    }

    private fun score(app: AppModel): Double = (app.downloads.coerceAtLeast(0).toDouble().coerceAtMost(1_000_000_000.0) / 1_000_000.0) +
        (app.views.coerceAtLeast(0).toDouble().coerceAtMost(1_000_000_000.0) / 10_000_000.0) +
        app.rating.coerceIn(0.0, 5.0) * 2.0 + if (app.verified) 0.5 else 0.0
}
