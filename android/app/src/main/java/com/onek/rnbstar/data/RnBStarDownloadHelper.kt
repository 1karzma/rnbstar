package com.onek.rnbstar.data

import android.app.DownloadManager
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Environment

object RnBStarDownloadHelper {
    fun enqueueDownload(
        context: Context,
        url: String,
        artistName: String,
        title: String,
        format: AudioFormat
    ): Result<Long> = runCatching {
        val cleanUrl = url.trim()
        require(cleanUrl.startsWith("http://") || cleanUrl.startsWith("https://")) {
            "Download URL is not available yet"
        }

        val fileName = RnBStarDomain.sanitizeFilename(artistName, title, format.ext)
        val dm = context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
        val request = DownloadManager.Request(Uri.parse(cleanUrl))
            .setTitle(if (artistName.isNotBlank()) "$artistName — $title" else title)
            .setDescription("RnBStar Free ${format.label} Download")
            .setMimeType(format.mimeType)
            .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
            .setAllowedOverMetered(true)
            .setAllowedOverRoaming(true)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            request.setDestinationInExternalPublicDir(
                Environment.DIRECTORY_DOWNLOADS,
                "RnBStar/$fileName"
            )
        } else {
            request.setDestinationInExternalFilesDir(
                context,
                Environment.DIRECTORY_DOWNLOADS,
                fileName
            )
        }

        dm.enqueue(request)
    }
}
