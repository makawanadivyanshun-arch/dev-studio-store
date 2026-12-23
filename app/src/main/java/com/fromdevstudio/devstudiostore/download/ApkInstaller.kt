package com.fromdevstudio.devstudiostore.download

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import java.io.File

class ApkInstaller(private val context: Context) {
    fun canInstallUnknownApps(): Boolean = Build.VERSION.SDK_INT < Build.VERSION_CODES.O || context.packageManager.canRequestPackageInstalls()
    fun openInstallPermissionSettings() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val intent = Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:${context.packageName}"))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            runCatching { context.startActivity(intent) }.getOrElse { throw IllegalStateException("Unable to open install permission settings", it) }
        }
    }
    fun install(file: File, expectedSha256: String? = null, expectedPackageName: String? = null) {
        require(file.isFile && file.length() > 0L && file.extension.equals("apk", true)) { "APK file not found or invalid." }
        if (!expectedSha256.isNullOrBlank()) require(ApkDownloader(context).sha256(file).equals(expectedSha256.trim(), true)) { "APK integrity check failed." }
        if (!expectedPackageName.isNullOrBlank()) {
            @Suppress("DEPRECATION")
            val archiveInfo = context.packageManager.getPackageArchiveInfo(file.absolutePath, 0)
            require(archiveInfo?.packageName == expectedPackageName) { "APK package name does not match the selected app." }
        }
        if (!canInstallUnknownApps()) { openInstallPermissionSettings(); return }
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_VIEW).setDataAndType(uri, "application/vnd.android.package-archive")
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { context.startActivity(intent) }.getOrElse { throw IllegalStateException("Android could not open the APK installer", it) }
    }
}
