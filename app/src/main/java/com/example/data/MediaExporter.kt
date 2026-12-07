package com.example.data

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.media.MediaScannerConnection
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import com.example.model.ExportConfig
import com.example.model.ExportFormat
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object MediaExporter {

    private fun timestampFileName(format: ExportFormat): String {
        val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        return "Framecraft_$stamp.${format.extension}"
    }

    private fun compressFormat(format: ExportFormat): Bitmap.CompressFormat = when (format) {
        ExportFormat.JPEG -> Bitmap.CompressFormat.JPEG
        ExportFormat.PNG -> Bitmap.CompressFormat.PNG
    }

    fun saveToGallery(context: Context, bitmap: Bitmap, config: ExportConfig): Boolean {
        val fileName = timestampFileName(config.format)
        val quality = if (config.format == ExportFormat.PNG) 100 else config.quality.coerceIn(50, 100)

        return runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val values = ContentValues().apply {
                    put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
                    put(MediaStore.Images.Media.MIME_TYPE, config.format.mimeType)
                    put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/Framecraft")
                    put(MediaStore.Images.Media.IS_PENDING, 1)
                }
                val resolver = context.contentResolver
                val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                    ?: return false

                val ok = resolver.openOutputStream(uri)?.use { out ->
                    bitmap.compress(compressFormat(config.format), quality, out)
                } ?: false

                if (ok) {
                    val done = ContentValues().apply {
                        put(MediaStore.Images.Media.IS_PENDING, 0)
                    }
                    resolver.update(uri, done, null, null)
                } else {
                    resolver.delete(uri, null, null)
                }
                ok
            } else {
                val baseDir = context.getExternalFilesDir(Environment.DIRECTORY_PICTURES)
                    ?: context.filesDir
                val targetDir = File(baseDir, "Framecraft").apply { mkdirs() }
                val outFile = File(targetDir, fileName)
                FileOutputStream(outFile).use { out ->
                    bitmap.compress(compressFormat(config.format), quality, out)
                }
                MediaScannerConnection.scanFile(
                    context,
                    arrayOf(outFile.absolutePath),
                    arrayOf(config.format.mimeType),
                    null
                )
                true
            }
        }.getOrDefault(false)
    }

    fun prepareShareUri(context: Context, bitmap: Bitmap, config: ExportConfig): Uri? {
        val fileName = timestampFileName(config.format)
        val quality = if (config.format == ExportFormat.PNG) 100 else config.quality.coerceIn(50, 100)

        return runCatching {
            val cacheFolder = File(context.cacheDir, "shared_images").apply { mkdirs() }
            cacheFolder.listFiles()?.forEach { old -> old.delete() }
            val outFile = File(cacheFolder, fileName)
            FileOutputStream(outFile).use { out ->
                bitmap.compress(compressFormat(config.format), quality, out)
            }
            FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                outFile
            )
        }.getOrNull()
    }
}
