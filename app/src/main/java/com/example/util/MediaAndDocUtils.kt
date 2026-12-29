package com.example.util

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.provider.OpenableColumns
import android.util.Log
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream

private const val TAG = "MediaAndDocUtils"

data class LoadedDocument(
    val fileName: String,
    val fileType: String,
    val extractedText: String,
    val rawBytes: ByteArray?,
    val mimeType: String
)

suspend fun loadDocumentFromUri(context: Context, uri: Uri): Result<LoadedDocument> = withContext(Dispatchers.IO) {
    try {
        val resolver = context.contentResolver
        val fileName = resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) cursor.getString(0) else null
        } ?: "document"

        val mimeType = resolver.getType(uri) ?: if (fileName.endsWith(".pdf", ignoreCase = true)) {
            "application/pdf"
        } else {
            "text/plain"
        }

        val isPdf = mimeType.contains("pdf", ignoreCase = true) || fileName.endsWith(".pdf", ignoreCase = true)
        val rawBytes = resolver.openInputStream(uri)?.use { input ->
            val buffer = ByteArrayOutputStream()
            val chunk = ByteArray(8192)
            var total = 0
            while (true) {
                val read = input.read(chunk)
                if (read <= 0) break
                total += read
                if (total > 18 * 1024 * 1024) {
                    throw IllegalArgumentException("Document exceeds the 18 MB inline limit.")
                }
                buffer.write(chunk, 0, read)
            }
            buffer.toByteArray()
        } ?: throw IllegalStateException("Unable to read selected document.")

        val extractedText = if (isPdf) {
            extractReadableTextFromPdfBytes(rawBytes, fileName)
        } else {
            rawBytes.toString(Charsets.UTF_8).take(50000)
        }

        Result.success(
            LoadedDocument(
                fileName = fileName.take(200),
                fileType = if (isPdf) "PDF" else "TXT",
                extractedText = extractedText,
                rawBytes = if (isPdf) rawBytes else null,
                mimeType = if (isPdf) "application/pdf" else "text/plain"
            )
        )
    } catch (e: Exception) {
        Log.e(TAG, "Failed to load document", e)
        Result.failure(e)
    }
}

private fun extractReadableTextFromPdfBytes(bytes: ByteArray, fileName: String): String {
    // Lightweight fallback preview for display; full PDF bytes are also sent inline to Gemini for accurate reading.
    val raw = String(bytes, Charsets.ISO_8859_1)
    val textMatches = Regex("\\(([^()]{3,160})\\)").findAll(raw)
        .map { it.groupValues[1].replace(Regex("[^\\x20-\\x7E]"), "").trim() }
        .filter { it.length >= 3 && it.any(Char::isLetter) }
        .take(200)
        .joinToString(" ")
    return if (textMatches.length >= 40) {
        textMatches.take(45000)
    } else {
        "PDF uploaded ($fileName, ${bytes.size / 1024} KB). Tap \"AI Summarize\" or ask a question — FARU AI reads the full PDF directly."
    }
}

suspend fun decodeSampledBitmap(context: Context, uri: Uri, maxDim: Int = 1280): Result<Bitmap> =
    withContext(Dispatchers.IO) {
        try {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, bounds)
            }
            var sampleSize = 1
            while (bounds.outWidth / sampleSize > maxDim || bounds.outHeight / sampleSize > maxDim) {
                sampleSize *= 2
            }
            val options = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            val bitmap = context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, options)
            } ?: throw IllegalStateException("Could not decode image.")
            Result.success(bitmap)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to decode bitmap", e)
            Result.failure(e)
        }
    }

suspend fun saveBitmapToGallery(context: Context, bitmap: Bitmap, title: String = "FARU_AI"): Result<String> =
    withContext(Dispatchers.IO) {
        try {
            val filename = "${title}_${System.currentTimeMillis()}.png"
            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, filename)
                put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/FARU AI")
                    put(MediaStore.Images.Media.IS_PENDING, 1)
                }
            }
            val resolver = context.contentResolver
            val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                ?: throw IllegalStateException("Unable to create gallery entry.")
            resolver.openOutputStream(uri)?.use { out ->
                if (!bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)) {
                    throw IllegalStateException("Failed to encode image.")
                }
            } ?: throw IllegalStateException("Failed to open output stream.")

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                values.clear()
                values.put(MediaStore.Images.Media.IS_PENDING, 0)
                resolver.update(uri, values, null, null)
            }
            Result.success("Saved to Pictures/FARU AI")
        } catch (e: Exception) {
            Log.e(TAG, "Failed to save image", e)
            Result.failure(e)
        }
    }

suspend fun shareBitmap(context: Context, bitmap: Bitmap, promptText: String = "Created with FARU AI"): Result<Unit> =
    withContext(Dispatchers.IO) {
        try {
            val dir = File(context.cacheDir, "images").apply { mkdirs() }
            val file = File(dir, "faru_share_${System.currentTimeMillis()}.png")
            FileOutputStream(file).use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
            }
            val contentUri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file
            )
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "image/png"
                putExtra(Intent.EXTRA_STREAM, contentUri)
                putExtra(Intent.EXTRA_TEXT, promptText)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            withContext(Dispatchers.Main) {
                val chooser = Intent.createChooser(intent, "Share FARU AI Image").apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(chooser)
            }
            Result.success(Unit)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to share image", e)
            Result.failure(e)
        }
    }
