package com.manojpundir.quark.ui.screens.dj

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Environment
import android.util.Log
import java.io.ByteArrayOutputStream
import java.io.File

internal object DjLocalArtworkResolver {
    private const val TAG = "DjLocalArtworkResolver"
    private const val DOWNLOAD_COVERS_DIR = "download_covers"
    private const val ARTWORK_CACHE_DIR = "Artwork"
    private const val JPEG_QUALITY = 90
    private val UNSAFE_ID_CHARS = Regex("[^A-Za-z0-9_-]")

    fun getArtworkUriForFile(
        context: Context,
        file: File,
        videoId: String? = null,
        fallbackRemoteUrl: String? = null,
    ): String {
        if (!videoId.isNullOrBlank()) {
            runCatching {
                val safeId = videoId.replace(UNSAFE_ID_CHARS, "_")
                val savedCover = File(File(context.filesDir, DOWNLOAD_COVERS_DIR), "$safeId.jpg")
                if (savedCover.exists() && savedCover.length() > 0L) {
                    return Uri.fromFile(savedCover).toString()
                }
            }
        }

        if (!file.exists() || file.length() == 0L) {
            return fallbackRemoteUrl.orEmpty()
        }

        val baseName = file.nameWithoutExtension
        val privateArtDir =
            runCatching {
                File(context.getExternalFilesDir(Environment.DIRECTORY_MUSIC), ARTWORK_CACHE_DIR)
            }.getOrNull()

        if (privateArtDir != null) {
            val cachedArt = File(privateArtDir, "$baseName.jpg")
            if (cachedArt.exists() && cachedArt.length() > 0L) {
                return Uri.fromFile(cachedArt).toString()
            }
        }

        runCatching {
            val parent = file.parentFile
            if (parent != null && parent.exists()) {
                val companionNames = listOf("$baseName.jpg", "$baseName.png", "cover.jpg")
                companionNames.forEach { name ->
                    val companion = File(parent, name)
                    if (companion.exists() && companion.length() > 0L) {
                        return Uri.fromFile(companion).toString()
                    }
                }
            }
        }

        val retriever = MediaMetadataRetriever()
        try {
            retriever.setDataSource(file.absolutePath)
            val embedded = retriever.embeddedPicture
            if (embedded != null && embedded.isNotEmpty() && privateArtDir != null) {
                privateArtDir.mkdirs()
                val outFile = File(privateArtDir, "$baseName.jpg")
                val jpegBytes = ensureJpegBytes(embedded)
                if (jpegBytes != null && jpegBytes.isNotEmpty()) {
                    outFile.writeBytes(jpegBytes)
                    return Uri.fromFile(outFile).toString()
                }
            }
        } catch (e: Exception) {
            Log.w(TAG, "Embedded picture extraction failed for ${file.name}: ${e.message}")
        } finally {
            runCatching { retriever.release() }
        }

        return fallbackRemoteUrl.orEmpty()
    }

    private fun ensureJpegBytes(rawBytes: ByteArray): ByteArray? {
        if (rawBytes.size >= 2 && rawBytes[0] == 0xFF.toByte() && rawBytes[1] == 0xD8.toByte()) {
            return rawBytes
        }
        return runCatching {
            val bitmap = BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size) ?: return@runCatching null
            try {
                ByteArrayOutputStream().use { out ->
                    bitmap.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, out)
                    out.toByteArray()
                }
            } finally {
                bitmap.recycle()
            }
        }.getOrNull()
    }
}
