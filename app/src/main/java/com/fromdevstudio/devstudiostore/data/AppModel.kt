package com.fromdevstudio.devstudiostore.data

data class AppModel(
    val id: String,
    val name: String,
    val owner: String = "",
    val repo: String = "",
    val tag: String = "",
    val version: String = "",
    val notes: String = "",
    val apkUrl: String,
    val author: String = "Unknown",
    val downloads: Long = 0L,
    val views: Long = 0L,
    val rating: Double = 0.0,
    val category: String = "Tools",
    val logoUrl: String? = null,
    val source: String = "GitHub",
    val packageName: String = "",
    val description: String = notes,
    val verified: Boolean = false,
    val sha256: String? = null,
    val apkSize: Long = 0L
)

data class UserReview(
    val id: String,
    val appId: String,
    val author: String,
    val rating: Int,
    val comment: String,
    val createdAt: String = ""
)
