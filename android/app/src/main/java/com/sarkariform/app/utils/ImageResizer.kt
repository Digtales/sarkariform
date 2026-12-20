package com.sarkariform.app.utils

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import com.sarkariform.app.data.model.PhotoPreset
import java.io.ByteArrayOutputStream
import kotlin.math.max
import kotlin.math.min

data class PhotoStampOptions(
    val enabled: Boolean = false,
    val candidateName: String = "",
    val photoDateText: String = ""
)

data class ResizedImageResult(
    val bytes: ByteArray,
    val previewBitmap: Bitmap,
    val widthPx: Int,
    val heightPx: Int,
    val sizeKb: Double,
    val qualityUsed: Int,
    val withinTargetRange: Boolean
)

object ImageResizer {
    /**
     * Pure helper testable on JVM: normalizes Name & Date lines for photo stamping.
     */
    fun formatStampLines(candidateName: String, photoDateText: String): List<String> {
        val lines = mutableListOf<String>()
        val cleanName = candidateName.trim().uppercase()
        val cleanDate = photoDateText.trim()
        if (cleanName.isNotEmpty()) lines.add(cleanName)
        if (cleanDate.isNotEmpty()) lines.add("DOP: $cleanDate")
        return lines
    }

    /**
     * Pure binary-search quality selector testable on JVM without Android Bitmap.
     */
    fun findBestJpegBytes(
        minBytes: Int,
        maxBytes: Int,
        encodeAtQuality: (Int) -> ByteArray
    ): Pair<Int, ByteArray> {
        var low = 10
        var high = 100
        var bestQuality = 75
        var bestBytes = encodeAtQuality(bestQuality)

        while (low <= high) {
            val mid = (low + high) / 2
            val candidate = encodeAtQuality(mid)
            val size = candidate.size

            if (size in minBytes..maxBytes) {
                bestQuality = mid
                bestBytes = candidate
                low = mid + 1
            } else if (size > maxBytes) {
                high = mid - 1
                if (bestBytes.size > maxBytes || size < bestBytes.size) {
                    bestQuality = mid
                    bestBytes = candidate
                }
            } else {
                low = mid + 1
                if (bestBytes.size < minBytes && size > bestBytes.size) {
                    bestQuality = mid
                    bestBytes = candidate
                }
            }
        }
        return bestQuality to bestBytes
    }

    private fun applyBottomNameDateStrip(
        source: Bitmap,
        lines: List<String>
    ): Bitmap {
        if (lines.isEmpty()) return source
        val w = source.width
        val h = source.height
        val stripHeight = max(36, (h * 0.22f).toInt())
        val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)

        // Draw photo slightly above strip or full photo with bottom white strip
        canvas.drawBitmap(source, 0f, 0f, null)

        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            style = Paint.Style.FILL
        }
        val stripTop = (h - stripHeight).toFloat()
        canvas.drawRect(0f, stripTop, w.toFloat(), h.toFloat(), bgPaint)

        val borderPaint = Paint().apply {
            color = Color.DKGRAY
            strokeWidth = 1.5f
        }
        canvas.drawLine(0f, stripTop, w.toFloat(), stripTop, borderPaint)

        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }

        val maxWidth = w * 0.92f
        val lineSlot = stripHeight.toFloat() / lines.size
        lines.forEachIndexed { idx, line ->
            var textSize = min(lineSlot * 0.65f, w * 0.11f)
            textPaint.textSize = textSize
            while (textPaint.measureText(line) > maxWidth && textSize > 8f) {
                textSize -= 1f
                textPaint.textSize = textSize
            }
            val baseline = stripTop + (idx + 0.5f) * lineSlot - (textPaint.descent() + textPaint.ascent()) / 2f
            canvas.drawText(line, w / 2f, baseline, textPaint)
        }
        return out
    }

    fun resizeAndCompress(
        context: Context,
        sourceUri: Uri,
        preset: PhotoPreset,
        stampOptions: PhotoStampOptions = PhotoStampOptions()
    ): Result<ResizedImageResult> = runCatching {
        val rawStream = context.contentResolver.openInputStream(sourceUri)
            ?: error("Unable to open selected image.")
        val decoded = rawStream.use { BitmapFactory.decodeStream(it) }
            ?: error("Selected file is not a valid image.")

        val scaled = Bitmap.createScaledBitmap(decoded, preset.widthPx, preset.heightPx, true)
        if (scaled != decoded) {
            decoded.recycle()
        }

        val stampLines = if (stampOptions.enabled && preset.docType == "photo") {
            formatStampLines(stampOptions.candidateName, stampOptions.photoDateText)
        } else {
            emptyList()
        }

        val finalBitmap = if (stampLines.isNotEmpty()) {
            applyBottomNameDateStrip(scaled, stampLines).also {
                if (it != scaled) scaled.recycle()
            }
        } else {
            scaled
        }

        val minBytes = preset.minKb * 1024
        val maxBytes = preset.maxKb * 1024
        val (quality, jpegBytes) = findBestJpegBytes(minBytes, maxBytes) { q ->
            ByteArrayOutputStream().use { out ->
                finalBitmap.compress(Bitmap.CompressFormat.JPEG, q, out)
                out.toByteArray()
            }
        }

        val sizeKb = jpegBytes.size / 1024.0
        ResizedImageResult(
            bytes = jpegBytes,
            previewBitmap = finalBitmap,
            widthPx = preset.widthPx,
            heightPx = preset.heightPx,
            sizeKb = sizeKb,
            qualityUsed = quality,
            withinTargetRange = jpegBytes.size in minBytes..maxBytes
        )
    }

    fun saveJpegToGallery(
        context: Context,
        jpegBytes: ByteArray,
        fileNamePrefix: String
    ): Result<Uri> = runCatching {
        val filename = "${fileNamePrefix}_${System.currentTimeMillis()}.jpg"
        val resolver = context.contentResolver
        val values = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, filename)
            put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                put(
                    MediaStore.Images.Media.RELATIVE_PATH,
                    "${Environment.DIRECTORY_PICTURES}/SarkariForm"
                )
                put(MediaStore.Images.Media.IS_PENDING, 1)
            }
        }
        val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
            ?: error("Could not create MediaStore record.")

        resolver.openOutputStream(uri)?.use { out ->
            out.write(jpegBytes)
        } ?: error("Could not write JPEG bytes.")

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            values.clear()
            values.put(MediaStore.Images.Media.IS_PENDING, 0)
            resolver.update(uri, values, null, null)
        }
        uri
    }
}
