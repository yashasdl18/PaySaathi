package com.paysaathi.app.data.export

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import androidx.core.content.FileProvider
import com.paysaathi.app.domain.export.InsightsReportExporter
import com.paysaathi.app.domain.insights.TransactionInsights
import com.paysaathi.app.domain.qr.QrCodeMatrix
import java.io.File
import java.io.OutputStream

/**
 * Android-native file creation & sharing helper using app cache + FileProvider
 * and Storage Access Framework (SAF) document URIs. Requires zero external storage permissions.
 */
object AndroidExportHelper {

    private const val EXPORTS_DIR = "exports"

    private fun ensureExportsDir(context: Context): File {
        val dir = File(context.cacheDir, EXPORTS_DIR)
        if (!dir.exists()) {
            dir.mkdirs()
        }
        return dir
    }

    private fun sanitizeFilename(rawFilename: String, fallback: String): String {
        val base = File(rawFilename).name.trim()
        return if (base.isEmpty() || base == "." || base == "..") fallback else base
    }

    fun writeTextFileToCache(
        context: Context,
        filename: String,
        content: String,
    ): File {
        val safeName = sanitizeFilename(filename, "paysathi_demo_export.txt")
        val file = File(ensureExportsDir(context), safeName)
        file.writeText(content, Charsets.UTF_8)
        return file
    }

    fun writePdfSummaryToCache(
        context: Context,
        filename: String,
        insights: TransactionInsights,
        exportedAtMillis: Long = System.currentTimeMillis(),
    ): File {
        val safeName = sanitizeFilename(filename, "paysathi_demo_insights_report.pdf")
        val file = File(ensureExportsDir(context), safeName)
        file.outputStream().use { stream ->
            writePdfSummaryToStream(stream, insights, exportedAtMillis)
        }
        return file
    }

    fun writeTextToUri(
        context: Context,
        uri: Uri,
        content: String,
    ): Boolean = try {
        context.contentResolver.openOutputStream(uri)?.use { stream ->
            stream.write(content.toByteArray(Charsets.UTF_8))
            stream.flush()
        } != null
    } catch (_: Exception) {
        false
    }

    fun writePdfToUri(
        context: Context,
        uri: Uri,
        insights: TransactionInsights,
        exportedAtMillis: Long = System.currentTimeMillis(),
    ): Boolean = try {
        context.contentResolver.openOutputStream(uri)?.use { stream ->
            writePdfSummaryToStream(stream, insights, exportedAtMillis)
            stream.flush()
        } != null
    } catch (_: Exception) {
        false
    }

    fun writePdfSummaryToStream(
        outputStream: OutputStream,
        insights: TransactionInsights,
        exportedAtMillis: Long = System.currentTimeMillis(),
    ) {
        val pdfDocument = PdfDocument()
        val pageWidth = 595
        val pageHeight = 842 // A4 points
        val leftX = 44f
        val maxWidth = 507f
        val maxBottomY = 785f

        val headerPaint = Paint().apply {
            color = Color.rgb(11, 37, 69) // NavyPrimary
            textSize = 18f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            isAntiAlias = true
        }
        val bannerPaint = Paint().apply {
            color = Color.rgb(180, 83, 9) // CautionAmber
            textSize = 12f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            isAntiAlias = true
        }
        val sectionPaint = Paint().apply {
            color = Color.rgb(13, 148, 136) // TealAccent
            textSize = 13f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            isAntiAlias = true
        }
        val bodyPaint = Paint().apply {
            color = Color.rgb(15, 23, 42)
            textSize = 11.5f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
            isAntiAlias = true
        }
        val mutedPaint = Paint().apply {
            color = Color.rgb(71, 85, 105)
            textSize = 10f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.ITALIC)
            isAntiAlias = true
        }

        var pageNumber = 1
        var currentPage = pdfDocument.startPage(
            PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create()
        )
        var canvas = currentPage.canvas
        var y = 56f

        canvas.drawText("PaySathi — Transaction Insights Summary", leftX, y, headerPaint)
        y += 24f
        canvas.drawText(InsightsReportExporter.DEMO_REPORT_BANNER, leftX, y, bannerPaint)
        y += 22f

        val lines = InsightsReportExporter.buildReportLines(insights, exportedAtMillis)
            .drop(2) // banner already rendered at top

        for (line in lines) {
            if (line.isBlank()) {
                y += 10f
                continue
            }
            val paintToUse = when {
                line.startsWith("---") -> sectionPaint
                line.startsWith("Disclaimer:") -> mutedPaint
                else -> bodyPaint
            }
            val wrapped = wrapLine(line, paintToUse, maxWidth)
            for (segment in wrapped) {
                if (y > maxBottomY) {
                    canvas.drawText("PaySathi Demo Report · Page $pageNumber", leftX, 816f, mutedPaint)
                    pdfDocument.finishPage(currentPage)
                    pageNumber += 1
                    currentPage = pdfDocument.startPage(
                        PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create()
                    )
                    canvas = currentPage.canvas
                    y = 56f
                }
                canvas.drawText(segment, leftX, y, paintToUse)
                y += 18f
            }
        }

        canvas.drawText("PaySathi Demo Report · Page $pageNumber", leftX, 816f, mutedPaint)
        pdfDocument.finishPage(currentPage)
        try {
            pdfDocument.writeTo(outputStream)
        } finally {
            pdfDocument.close()
        }
    }

    fun renderQrMatrixToBitmap(
        matrix: QrCodeMatrix,
        imageSizePx: Int = 900,
        quietZoneModules: Int = com.paysaathi.app.domain.qr.QrCodeGenerator.DEFAULT_QUIET_ZONE_MODULES,
    ): Bitmap {
        val safeQuiet = quietZoneModules.coerceAtLeast(
            com.paysaathi.app.domain.qr.QrCodeGenerator.DEFAULT_QUIET_ZONE_MODULES
        )
        val totalModules = matrix.size + safeQuiet * 2
        val modulePx = (imageSizePx / totalModules).coerceAtLeast(4)
        val actualSize = totalModules * modulePx
        val bitmap = Bitmap.createBitmap(actualSize, actualSize, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.drawColor(Color.WHITE)

        val darkPaint = Paint().apply {
            color = Color.BLACK
            style = Paint.Style.FILL
            isAntiAlias = false
        }

        for (y in 0 until matrix.size) {
            for (x in 0 until matrix.size) {
                if (matrix[x, y]) {
                    val left = ((x + safeQuiet) * modulePx).toFloat()
                    val top = ((y + safeQuiet) * modulePx).toFloat()
                    canvas.drawRect(
                        left,
                        top,
                        left + modulePx,
                        top + modulePx,
                        darkPaint,
                    )
                }
            }
        }
        return bitmap
    }

    fun buildSuggestedReceiveQrFilename(upiId: String): String {
        val safeHandle = upiId.trim()
            .substringBefore('@')
            .replace(Regex("[^A-Za-z0-9_-]"), "_")
            .trim('_')
            .ifEmpty { "personal" }
            .take(28)
        return "paysathi_receive_qr_${safeHandle}.png"
    }

    fun writeQrPngToCache(
        context: Context,
        filename: String,
        bitmap: Bitmap,
    ): File {
        val safeName = sanitizeFilename(filename, "paysathi_receive_qr.png")
        val file = File(ensureExportsDir(context), safeName)
        file.outputStream().use { stream ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)
            stream.flush()
        }
        return file
    }

    fun writeBitmapPngToUri(
        context: Context,
        uri: Uri,
        bitmap: Bitmap,
    ): Boolean = try {
        context.contentResolver.openOutputStream(uri)?.use { stream ->
            val ok = bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)
            stream.flush()
            ok
        } ?: false
    } catch (_: Exception) {
        false
    }

    fun shareFile(
        context: Context,
        file: File,
        mimeType: String,
        chooserTitle: String,
        shareSubject: String = "PaySathi Demo Export",
        extraText: String? = null,
    ): Boolean = try {
        val authority = "${context.packageName}.fileprovider"
        val uri = FileProvider.getUriForFile(context, authority, file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, shareSubject)
            if (!extraText.isNullOrBlank()) {
                putExtra(Intent.EXTRA_TEXT, extraText)
            }
            clipData = android.content.ClipData.newRawUri("", uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(intent, chooserTitle).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(chooser)
        true
    } catch (_: Exception) {
        false
    }

    private fun wrapLine(text: String, paint: Paint, maxWidth: Float): List<String> {
        if (paint.measureText(text) <= maxWidth) return listOf(text)
        val words = text.split(" ")
        val lines = mutableListOf<String>()
        var current = StringBuilder()
        for (word in words) {
            val candidate = if (current.isEmpty()) word else "$current $word"
            if (paint.measureText(candidate) <= maxWidth) {
                current = StringBuilder(candidate)
            } else {
                if (current.isNotEmpty()) lines.add(current.toString())
                current = StringBuilder(word)
            }
        }
        if (current.isNotEmpty()) lines.add(current.toString())
        return lines
    }
}
