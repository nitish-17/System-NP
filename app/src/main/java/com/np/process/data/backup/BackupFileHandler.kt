package com.np.process.data.backup

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

// State: state/settings.md#2-capabilities
object BackupFileHandler {
    private const val MAX_IMPORT_BYTES = 10 * 1024 * 1024 // 10 MB safety limit
    private val TIMESTAMP_FORMATTER: DateTimeFormatter =
        DateTimeFormatter.ofPattern("yyyyMMdd_HHmm", Locale.US)

    private fun buildBackupFilename(now: Instant = Instant.now()): String {
        val stamp = TIMESTAMP_FORMATTER.format(now.atZone(ZoneId.systemDefault()))
        return "next_action_backup_$stamp.json"
    }

    suspend fun saveToDownloads(
        context: Context,
        json: String,
    ): Result<String> =
        withContext(Dispatchers.IO) {
            runCatching {
                val fileName = buildBackupFilename()
                val resolver = context.contentResolver
                val contentValues =
                    ContentValues().apply {
                        put(MediaStore.MediaColumns.DISPLAY_NAME, fileName)
                        put(MediaStore.MediaColumns.MIME_TYPE, "application/json")
                        put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS)
                        put(MediaStore.Downloads.IS_PENDING, 1)
                    }
                val uri =
                    resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, contentValues)
                        ?: error("Failed to create backup file in Downloads.")
                try {
                    resolver.openOutputStream(uri)?.use { stream ->
                        stream.write(json.toByteArray(Charsets.UTF_8))
                    } ?: error("Failed to open Downloads output stream.")
                    contentValues.clear()
                    contentValues.put(MediaStore.Downloads.IS_PENDING, 0)
                    resolver.update(uri, contentValues, null, null)
                } catch (throwable: Throwable) {
                    resolver.delete(uri, null, null)
                    throw throwable
                }
                fileName
            }
        }

    suspend fun prepareShareIntent(
        context: Context,
        json: String,
    ): Result<Intent> =
        withContext(Dispatchers.IO) {
            runCatching {
                val fileName = buildBackupFilename()
                val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
                exportDir.listFiles()?.forEach { stale -> stale.delete() }
                val file = File(exportDir, fileName)
                file.writeText(json, Charsets.UTF_8)

                val uri =
                    FileProvider.getUriForFile(
                        context,
                        "${context.packageName}.fileprovider",
                        file,
                    )
                val sendIntent =
                    Intent(Intent.ACTION_SEND).apply {
                        type = "application/json"
                        putExtra(Intent.EXTRA_STREAM, uri)
                        putExtra(Intent.EXTRA_SUBJECT, fileName)
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    }
                Intent.createChooser(sendIntent, "Share Backup")
            }
        }

    suspend fun readTextFromUri(
        context: Context,
        uri: Uri,
    ): Result<String> =
        withContext(Dispatchers.IO) {
            runCatching {
                context.contentResolver.openInputStream(uri)?.use { input ->
                    val out = ByteArrayOutputStream()
                    val buffer = ByteArray(8 * 1024)
                    var total = 0
                    while (true) {
                        val read = input.read(buffer)
                        if (read <= 0) break
                        total += read
                        if (total > MAX_IMPORT_BYTES) {
                            error("Backup file is too large (>10 MB).")
                        }
                        out.write(buffer, 0, read)
                    }
                    String(out.toByteArray(), Charsets.UTF_8)
                } ?: error("Unable to open selected backup file.")
            }
        }
}
