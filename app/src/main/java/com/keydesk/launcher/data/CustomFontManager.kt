package com.keydesk.launcher.data

import android.content.Context
import android.graphics.Typeface
import android.net.Uri
import android.provider.OpenableColumns
import java.io.File

object CustomFontManager {
    private const val DIR_NAME = "custom_fonts"
    private const val FILE_NAME = "user_custom_font.ttf"
    private const val MIN_BYTES = 1024L
    private const val MAX_BYTES = 35L * 1024L * 1024L

    fun getCustomFontFile(context: Context): File? {
        val file = targetFile(context)
        return if (file.exists() && file.length() >= MIN_BYTES) file else null
    }

    fun clearCustomFont(context: Context) {
        val file = targetFile(context)
        if (file.exists()) {
            runCatching { file.delete() }
        }
    }

    fun importFromUri(context: Context, uri: Uri): Result<String> {
        return runCatching {
            val displayName = queryDisplayName(context, uri)
            val tempFile = File(context.cacheDir, "tmp_custom_font_${System.currentTimeMillis()}.ttf")
            try {
                var totalBytes = 0L
                context.contentResolver.openInputStream(uri)?.use { input ->
                    tempFile.outputStream().use { output ->
                        val buffer = ByteArray(16 * 1024)
                        while (true) {
                            val read = input.read(buffer)
                            if (read <= 0) break
                            totalBytes += read
                            if (totalBytes > MAX_BYTES) {
                                error("字体文件过大（上限 35 MB）")
                            }
                            output.write(buffer, 0, read)
                        }
                    }
                } ?: error("无法读取所选字体文件")

                if (totalBytes < MIN_BYTES) {
                    error("所选文件不是有效的字体文件")
                }

                if (!hasValidFontHeader(tempFile)) {
                    error("仅支持 .ttf / .otf / .ttc 字体文件")
                }

                val parsed = Typeface.createFromFile(tempFile)
                checkNotNull(parsed) { "系统无法解析该字体文件" }

                val dest = targetFile(context)
                dest.parentFile?.mkdirs()
                tempFile.copyTo(dest, overwrite = true)
                displayName
            } finally {
                if (tempFile.exists()) {
                    runCatching { tempFile.delete() }
                }
            }
        }
    }

    private fun targetFile(context: Context): File {
        return File(File(context.filesDir, DIR_NAME), FILE_NAME)
    }

    private fun hasValidFontHeader(file: File): Boolean {
        val header = ByteArray(4)
        file.inputStream().use { stream ->
            if (stream.read(header) < 4) return false
        }
        val b0 = header[0].toInt() and 0xFF
        val b1 = header[1].toInt() and 0xFF
        val b2 = header[2].toInt() and 0xFF
        val b3 = header[3].toInt() and 0xFF
        val isTrueType = b0 == 0x00 && b1 == 0x01 && b2 == 0x00 && b3 == 0x00
        val ascii = String(header, Charsets.US_ASCII)
        return isTrueType || ascii == "OTTO" || ascii == "true" || ascii == "ttcf"
    }

    private fun queryDisplayName(context: Context, uri: Uri): String {
        val queried = runCatching {
            context.contentResolver.query(
                uri,
                arrayOf(OpenableColumns.DISPLAY_NAME),
                null,
                null,
                null
            )?.use { cursor ->
                val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (idx >= 0 && cursor.moveToFirst()) cursor.getString(idx) else null
            }
        }.getOrNull()
        return queried?.trim().orEmpty().ifEmpty { "custom_font.ttf" }
    }
}
