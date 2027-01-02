package com.stonejuntao.hoyoget.core

import android.app.DownloadManager
import android.content.Context
import android.net.Uri
import android.os.Environment

/**
 * 用系统下载器直接下载新版 APK（一键下载）。
 * 目标目录为应用专属 Downloads，无需存储权限；下载完成后由 DownloadManager 提供可安装的内容 URI。
 */
object ApkDownloader {

    fun enqueue(context: Context, url: String, versionName: String): Long? {
        if (url.isBlank()) return null
        return try {
            val name = "HoYoGet-${versionName.replace(Regex("[^0-9A-Za-z._-]"), "_")}.apk"
            val request = DownloadManager.Request(Uri.parse(url))
                .setTitle("HoYoGet $versionName")
                .setDescription("正在下载新版本安装包")
                .setMimeType("application/vnd.android.package-archive")
                .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
                .setDestinationInExternalFilesDir(context, Environment.DIRECTORY_DOWNLOADS, name)
                .setAllowedOverMetered(true)
                .setAllowedOverRoaming(true)
            val dm = context.getSystemService(Context.DOWNLOAD_SERVICE) as? DownloadManager ?: return null
            dm.enqueue(request)
        } catch (_: Exception) {
            null
        }
    }

    data class Status(val state: Int, val progress: Float, val downloaded: Long, val total: Long) {
        val running: Boolean get() = state == DownloadManager.STATUS_RUNNING || state == DownloadManager.STATUS_PENDING
        val success: Boolean get() = state == DownloadManager.STATUS_SUCCESSFUL
        val failed: Boolean get() = state == DownloadManager.STATUS_FAILED
    }

    fun query(context: Context, id: Long): Status? {
        return try {
            val dm = context.getSystemService(Context.DOWNLOAD_SERVICE) as? DownloadManager ?: return null
            dm.query(DownloadManager.Query().setFilterById(id))?.use { c ->
                if (!c.moveToFirst()) return null
                val state = c.getInt(c.getColumnIndexOrThrow(DownloadManager.COLUMN_STATUS))
                val total = c.getLong(c.getColumnIndexOrThrow(DownloadManager.COLUMN_TOTAL_SIZE_BYTES))
                val done = c.getLong(c.getColumnIndexOrThrow(DownloadManager.COLUMN_BYTES_DOWNLOADED_SO_FAR))
                val progress = if (total > 0 && done > 0) (done.toFloat() / total).coerceIn(0f, 1f) else 0f
                Status(state, progress, done, total)
            }
        } catch (_: Exception) {
            null
        }
    }

    fun contentUri(context: Context, id: Long): Uri? = try {
        (context.getSystemService(Context.DOWNLOAD_SERVICE) as? DownloadManager)?.getUriForDownloadedFile(id)
    } catch (_: Exception) {
        null
    }
}
