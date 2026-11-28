package com.paysaathi.app.data.export

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import androidx.core.content.FileProvider
import com.paysaathi.app.domain.export.InsightsReportExporter
import com.paysaathi.app.domain.insights.TransactionInsights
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

    fun writeTextFileToCache(
        context: Context,
        filename: String,
        content: String,
    ): File {
        val file = File(ensureExportsDir(context), filename)
        file.writeText(content, Charsets.UTF_8)
        return file
    }

    fun writePdfSummaryToCache(
        context: Context,
        filename: String,
        insights: TransactionInsights,
        exportedAtMillis: Long = System.currentTimeMillis(),
    ): File {
        val file = File(ensureExportsDir(context), filename)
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
        val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create() // A4 points
        val page = pdfDocument.startPage(pageInfo)
        val canvas = page.canvas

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

        val leftX = 44f
        val maxWidth = 507f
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
                canvas.drawText(segment, leftX, y, paintToUse)
                y += 18f
            }
        }

        pdfDocument.finishPage(page)
        try {
            pdfDocument.writeTo(outputStream)
        } finally {
            pdfDocument.close()
        }
    }

    fun shareFile(
        context: Context,
        file: File,
        mimeType: String,
        chooserTitle: String,
    ): Boolean = try {
        val authority = "${context.packageName}.fileprovider"
        val uri = FileProvider.getUriForFile(context, authority, file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "PaySathi Demo Export")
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
