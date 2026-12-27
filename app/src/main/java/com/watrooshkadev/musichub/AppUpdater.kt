package com.watrooshkadev.musichub

import android.app.DownloadManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Environment
import android.provider.Settings
import androidx.core.content.FileProvider
import kotlinx.coroutines.delay
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

internal data class AppUpdateInfo(
    val versionCode: Int,
    val versionName: String,
    val apkUrl: String,
    val changelog: String,
    val mandatory: Boolean
)

internal const val UPDATE_MANIFEST_URL =
    "https://apkhubagent.duckdns.org/updates/music-hub/latest.json"

internal fun fetchAppUpdateInfo(): AppUpdateInfo {
    val connection = (URL(UPDATE_MANIFEST_URL).openConnection() as HttpURLConnection).apply {
        connectTimeout = 10_000
        readTimeout = 10_000
        requestMethod = "GET"
        setRequestProperty("Cache-Control", "no-cache")
    }
    try {
        check(connection.responseCode in 200..299) { "Сервер обновлений ответил: HTTP ${connection.responseCode}" }
        val body = connection.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
        val json = JSONObject(body)
        val apkUrl = json.optString("apkUrl").trim()
        if (apkUrl.isNotEmpty()) {
            require(apkUrl.startsWith("https://")) { "Ссылка на APK должна использовать HTTPS" }
        }
        return AppUpdateInfo(
            versionCode = json.getInt("versionCode"),
            versionName = json.optString("versionName", "—"),
            apkUrl = apkUrl,
            changelog = json.optString("changelog", ""),
            mandatory = json.optBoolean("mandatory", false)
        )
    } finally {
        connection.disconnect()
    }
}

internal suspend fun downloadAndInstallUpdate(context: Context, update: AppUpdateInfo): Boolean {
    require(update.apkUrl.startsWith("https://")) { "Ссылка на APK пока не добавлена на сервере" }
    if (!context.packageManager.canRequestPackageInstalls()) {
        val permissionIntent = Intent(
            Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
            Uri.parse("package:${context.packageName}")
        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(permissionIntent)
        return false
    }

    val fileName = "Music-HUB-${update.versionName}.apk".replace(Regex("[^A-Za-z0-9._-]"), "_")
    val request = DownloadManager.Request(Uri.parse(update.apkUrl))
        .setTitle("Music HUB ${update.versionName}")
        .setDescription("Загрузка обновления")
        .setMimeType("application/vnd.android.package-archive")
        .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
        .setDestinationInExternalFilesDir(context, Environment.DIRECTORY_DOWNLOADS, fileName)

    val manager = context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
    val downloadId = manager.enqueue(request)
    while (true) {
        val cursor = manager.query(DownloadManager.Query().setFilterById(downloadId))
        val status = try {
            if (!cursor.moveToFirst()) error("Загрузка обновления не найдена")
            cursor.getInt(cursor.getColumnIndexOrThrow(DownloadManager.COLUMN_STATUS))
        } finally {
            cursor.close()
        }
        when (status) {
            DownloadManager.STATUS_SUCCESSFUL -> break
            DownloadManager.STATUS_FAILED -> error("Не удалось скачать APK")
            else -> delay(500)
        }
    }

    val file = java.io.File(
        context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS),
        fileName
    )
    check(file.exists() && file.length() > 0L) { "Скачанный APK не найден" }
    val contentUri = FileProvider.getUriForFile(
        context,
        "${context.packageName}.fileprovider",
        file
    )
    val installIntent = Intent(Intent.ACTION_VIEW).apply {
        setDataAndType(contentUri, "application/vnd.android.package-archive")
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    context.startActivity(installIntent)
    return true
}
