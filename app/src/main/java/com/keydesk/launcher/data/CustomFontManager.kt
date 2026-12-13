package com.keydesk.launcher.data

import android.content.Context
import android.graphics.Typeface
import android.net.Uri
import android.provider.OpenableColumns
import java.io.File

enum class FontImportErrorCode {
    TOO_LARGE,
    UNREADABLE,
    TOO_SMALL,
    UNSUPPORTED_FORMAT,
    PARSE_FAILED
}

class FontImportException(val code: FontImportErrorCode) : Exception(code.name)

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
                                throw FontImportException(FontImportErrorCode.TOO_LARGE)
                            }
                            output.write(buffer, 0, read)
                        }
                    }
                } ?: throw FontImportException(FontImportErrorCode.UNREADABLE)

                if (totalBytes < MIN_BYTES) {
                    throw FontImportException(FontImportErrorCode.TOO_SMALL)
                }

                if (!hasValidFontHeader(tempFile)) {
                    throw FontImportException(FontImportErrorCode.UNSUPPORTED_FORMAT)
                }

                val parsed = runCatching { Typeface.createFromFile(tempFile) }.getOrNull()
                    ?: throw FontImportException(FontImportErrorCode.PARSE_FAILED)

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
