package com.example.util

import android.content.ContentUris
import android.content.ContentValues
import android.content.Context
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object MediaStoreBackupHelper {

    private const val FOLDER_NAME = "DompetKu-Backup"
    private const val MAX_KEPT_BACKUPS = 5

    /**
     * Saves a CSV backup to Download/DompetKu-Backup via MediaStore (API 29+, zero permission)
     * or app-external backup folder on older APIs, keeping only the last 5 backup files.
     */
    fun saveBackupAndPrune(context: Context, csvContent: String): String {
        val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        val fileName = "dompetku_backup_$stamp.csv"

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val resolver = context.contentResolver
            val relativePath = "${Environment.DIRECTORY_DOWNLOADS}/$FOLDER_NAME"
            val values = ContentValues().apply {
                put(MediaStore.MediaColumns.DISPLAY_NAME, fileName)
                put(MediaStore.MediaColumns.MIME_TYPE, "text/csv")
                put(MediaStore.MediaColumns.RELATIVE_PATH, relativePath)
                put(MediaStore.MediaColumns.IS_PENDING, 1)
            }

            val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                ?: throw IllegalStateException("Gagal membuat file cadangan di Download/$FOLDER_NAME.")

            resolver.openOutputStream(uri)?.use { stream ->
                stream.write(csvContent.toByteArray(Charsets.UTF_8))
            } ?: throw IllegalStateException("Gagal menulis file cadangan.")

            values.clear()
            values.put(MediaStore.MediaColumns.IS_PENDING, 0)
            resolver.update(uri, values, null, null)

            pruneMediaStoreBackups(context, relativePath)
            return "$relativePath/$fileName"
        } else {
            val dir = File(context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS), FOLDER_NAME).apply {
                mkdirs()
            }
            val file = File(dir, fileName)
            file.writeText(csvContent, Charsets.UTF_8)

            val files = dir.listFiles { f -> f.isFile && f.name.endsWith(".csv") }
                ?.sortedByDescending { it.lastModified() }
                .orEmpty()
            if (files.size > MAX_KEPT_BACKUPS) {
                files.drop(MAX_KEPT_BACKUPS).forEach { it.delete() }
            }
            return file.absolutePath
        }
    }

    private fun pruneMediaStoreBackups(context: Context, relativePath: String) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return
        val resolver = context.contentResolver
        val projection = arrayOf(
            MediaStore.MediaColumns._ID,
            MediaStore.MediaColumns.DATE_ADDED
        )
        val selection = "${MediaStore.MediaColumns.RELATIVE_PATH} LIKE ?"
        val selectionArgs = arrayOf("%$FOLDER_NAME%")
        val sortOrder = "${MediaStore.MediaColumns.DATE_ADDED} DESC"

        val idsToDelete = mutableListOf<Long>()
        resolver.query(
            MediaStore.Downloads.EXTERNAL_CONTENT_URI,
            projection,
            selection,
            selectionArgs,
            sortOrder
        )?.use { cursor ->
            val idIdx = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns._ID)
            var count = 0
            while (cursor.moveToNext()) {
                count++
                if (count > MAX_KEPT_BACKUPS) {
                    idsToDelete.add(cursor.getLong(idIdx))
                }
            }
        }

        idsToDelete.forEach { id ->
            val deleteUri = ContentUris.withAppendedId(MediaStore.Downloads.EXTERNAL_CONTENT_URI, id)
            runCatching { resolver.delete(deleteUri, null, null) }
        }
    }
}
