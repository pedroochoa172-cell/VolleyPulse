package com.example.data.export

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import androidx.core.content.FileProvider
import com.example.data.local.MatchEventEntity
import com.example.domain.model.ActionOutcome
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class ReportTable(
  val title: String,
  val headers: List<String>,
  val rows: List<List<String>>,
)

data class ReportDocumentData(
  val title: String,
  val subtitle: String,
  val teamName: String,
  val kpis: List<Pair<String, String>>,
  val tables: List<ReportTable>,
  val notes: String = "",
)

object ExportManager {

  private fun exportsDir(context: Context): File {
    val dir = File(context.cacheDir, "exports")
    if (!dir.exists()) dir.mkdirs()
    return dir
  }

  fun shareFile(context: Context, file: File, mimeType: String, chooserTitle: String) {
    val uri = FileProvider.getUriForFile(
      context,
      "${context.packageName}.fileprovider",
      file,
    )
    val intent = Intent(Intent.ACTION_SEND).apply {
      type = mimeType
      putExtra(Intent.EXTRA_STREAM, uri)
      putExtra(Intent.EXTRA_SUBJECT, file.nameWithoutExtension)
      addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    val chooser = Intent.createChooser(intent, chooserTitle).apply {
      addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    context.startActivity(chooser)
  }

  fun exportPdf(context: Context, fileName: String, docData: ReportDocumentData): File {
    val outFile = File(exportsDir(context), "$fileName.pdf")
    var pdf: PdfDocument? = null
    return try {
      pdf = PdfDocument()
      val pageWidth = 595
      val pageHeight = 842
      val margin = 36f

      var pageNumber = 1
      var page = pdf.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create())
      var canvas = page.canvas

      val bgPaint = Paint().apply { color = Color.parseColor("#0B1220") }
      val headerBandPaint = Paint().apply { color = Color.parseColor("#111827") }
      val accentPaint = Paint().apply { color = Color.parseColor("#10B981") }
      val titlePaint = Paint().apply {
        color = Color.WHITE
        textSize = 20f
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        isAntiAlias = true
      }
      val subtitlePaint = Paint().apply {
        color = Color.parseColor("#94A3B8")
        textSize = 11f
        isAntiAlias = true
      }
      val sectionPaint = Paint().apply {
        color = Color.parseColor("#10B981")
        textSize = 13f
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        isAntiAlias = true
      }
      val bodyPaint = Paint().apply {
        color = Color.parseColor("#E2E8F0")
        textSize = 10f
        isAntiAlias = true
      }
      val headerCellPaint = Paint().apply {
        color = Color.parseColor("#3B82F6")
        textSize = 10f
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        isAntiAlias = true
      }
      val cardPaint = Paint().apply {
        color = Color.parseColor("#1F2937")
        style = Paint.Style.FILL
      }
      val linePaint = Paint().apply {
        color = Color.parseColor("#334155")
        strokeWidth = 1f
      }

      fun startNewPage() {
        pdf.finishPage(page)
        pageNumber++
        page = pdf.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create())
        canvas = page.canvas
        canvas.drawRect(0f, 0f, pageWidth.toFloat(), pageHeight.toFloat(), bgPaint)
      }

      canvas.drawRect(0f, 0f, pageWidth.toFloat(), pageHeight.toFloat(), bgPaint)
      canvas.drawRect(0f, 0f, pageWidth.toFloat(), 94f, headerBandPaint)
      canvas.drawRect(0f, 92f, pageWidth.toFloat(), 95f, accentPaint)

      canvas.drawText("VOLLEYPULSE • ${docData.teamName.uppercase()}", margin, 30f, sectionPaint)
      canvas.drawText(docData.title, margin, 56f, titlePaint)
      val dateStr = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault()).format(Date())
      canvas.drawText("${docData.subtitle}  |  Generado: $dateStr", margin, 76f, subtitlePaint)

      var y = 116f

      // KPI Grid (up to 4 per row)
      if (docData.kpis.isNotEmpty()) {
        val cols = minOf(4, docData.kpis.size)
        val gap = 10f
        val boxWidth = (pageWidth - 2 * margin - (cols - 1) * gap) / cols
        docData.kpis.chunked(cols).forEach { chunk ->
          if (y + 58f > pageHeight - margin) {
            startNewPage()
            y = margin
          }
          chunk.forEachIndexed { idx, (label, value) ->
            val left = margin + idx * (boxWidth + gap)
            val rect = RectF(left, y, left + boxWidth, y + 50f)
            canvas.drawRoundRect(rect, 8f, 8f, cardPaint)
            canvas.drawText(label.take(18), left + 10f, y + 18f, subtitlePaint)
            canvas.drawText(value.take(14), left + 10f, y + 38f, titlePaint.apply { textSize = 15f })
          }
          titlePaint.textSize = 20f
          y += 60f
        }
        y += 6f
      }

      // Tables
      docData.tables.forEach { table ->
        if (y + 60f > pageHeight - margin) {
          startNewPage()
          y = margin
        }
        canvas.drawText(table.title, margin, y, sectionPaint)
        y += 16f

        val colCount = table.headers.size.coerceAtLeast(1)
        val colWidth = (pageWidth - 2 * margin) / colCount

        // Header row
        canvas.drawRoundRect(
          RectF(margin, y - 11f, pageWidth - margin, y + 7f),
          4f,
          4f,
          cardPaint,
        )
        table.headers.forEachIndexed { idx, header ->
          canvas.drawText(header.take(14), margin + idx * colWidth + 4f, y + 2f, headerCellPaint)
        }
        y += 16f

        if (table.rows.isEmpty()) {
          canvas.drawText("Sin registros suficientes", margin + 4f, y, subtitlePaint)
          y += 18f
        } else {
          table.rows.forEach { row ->
            if (y + 18f > pageHeight - margin) {
              startNewPage()
              y = margin
            }
            row.forEachIndexed { idx, cell ->
              canvas.drawText(cell.take(16), margin + idx * colWidth + 4f, y, bodyPaint)
            }
            canvas.drawLine(margin, y + 4f, pageWidth - margin, y + 4f, linePaint)
            y += 16f
          }
        }
        y += 14f
      }

      if (docData.notes.isNotBlank()) {
        if (y + 40f > pageHeight - margin) {
          startNewPage()
          y = margin
        }
        canvas.drawText("Observaciones", margin, y, sectionPaint)
        y += 14f
        docData.notes.chunked(88).forEach { line ->
          if (y + 14f > pageHeight - margin) {
            startNewPage()
            y = margin
          }
          canvas.drawText(line, margin, y, bodyPaint)
          y += 14f
        }
      }

      pdf.finishPage(page)
      FileOutputStream(outFile).use { pdf.writeTo(it) }
      outFile
    } catch (_: IllegalStateException) {
      writePlainPdfFallback(outFile, docData)
    } catch (_: UnsatisfiedLinkError) {
      writePlainPdfFallback(outFile, docData)
    } finally {
      runCatching { pdf?.close() }
    }
  }

  private fun writePlainPdfFallback(outFile: File, docData: ReportDocumentData): File {
    val lines = buildList {
      add("VOLLEYPULSE - ${docData.teamName}")
      add(docData.title)
      add(docData.subtitle)
      add("")
      docData.kpis.forEach { (k, v) -> add("$k: $v") }
      docData.tables.forEach { table ->
        add("")
        add(table.title)
        add(table.headers.joinToString(" | "))
        table.rows.forEach { row -> add(row.joinToString(" | ")) }
      }
      if (docData.notes.isNotBlank()) {
        add("")
        add("Observaciones: ${docData.notes}")
      }
    }
    val streamContent = buildString {
      append("BT\n/F1 11 Tf\n40 800 Td\n14 TL\n")
      lines.take(52).forEachIndexed { idx, raw ->
        val safe = raw
          .replace("\\", "\\\\")
          .replace("(", "\\(")
          .replace(")", "\\)")
        if (idx == 0) append("($safe) Tj\n") else append("T* ($safe) Tj\n")
      }
      append("ET\n")
    }
    val objs = listOf(
      "1 0 obj\n<< /Type /Catalog /Pages 2 0 R >>\nendobj\n",
      "2 0 obj\n<< /Type /Pages /Kids [3 0 R] /Count 1 >>\nendobj\n",
      "3 0 obj\n<< /Type /Page /Parent 2 0 R /MediaBox [0 0 595 842] /Contents 4 0 R /Resources << /Font << /F1 5 0 R >> >> >>\nendobj\n",
      "4 0 obj\n<< /Length ${streamContent.toByteArray(Charsets.ISO_8859_1).size} >>\nstream\n${streamContent}endstream\nendobj\n",
      "5 0 obj\n<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica >>\nendobj\n",
    )
    val sb = StringBuilder("%PDF-1.4\n")
    val offsets = mutableListOf<Int>()
    objs.forEach { obj ->
      offsets.add(sb.length)
      sb.append(obj)
    }
    val xrefStart = sb.length
    sb.append("xref\n0 ${objs.size + 1}\n")
    sb.append("0000000000 65535 f \n")
    offsets.forEach { off ->
      sb.append(String.format(Locale.US, "%010d 00000 n \n", off))
    }
    sb.append("trailer\n<< /Size ${objs.size + 1} /Root 1 0 R >>\nstartxref\n$xrefStart\n%%EOF\n")
    outFile.writeBytes(sb.toString().toByteArray(Charsets.ISO_8859_1))
    return outFile
  }

  fun exportCsv(context: Context, fileName: String, docData: ReportDocumentData): File {
    val sb = StringBuilder()
    sb.appendLine("\"${escapeCsv(docData.title)}\",\"${escapeCsv(docData.teamName)}\",\"${escapeCsv(docData.subtitle)}\"")
    sb.appendLine()
    if (docData.kpis.isNotEmpty()) {
      sb.appendLine("Indicador,Valor")
      docData.kpis.forEach { (k, v) ->
        sb.appendLine("\"${escapeCsv(k)}\",\"${escapeCsv(v)}\"")
      }
      sb.appendLine()
    }
    docData.tables.forEach { table ->
      sb.appendLine("\"${escapeCsv(table.title)}\"")
      sb.appendLine(table.headers.joinToString(",") { "\"${escapeCsv(it)}\"" })
      table.rows.forEach { row ->
        sb.appendLine(row.joinToString(",") { "\"${escapeCsv(it)}\"" })
      }
      sb.appendLine()
    }
    val outFile = File(exportsDir(context), "$fileName.csv")
    outFile.writeText(sb.toString())
    return outFile
  }

  fun exportJson(context: Context, fileName: String, jsonText: String): File {
    val outFile = File(exportsDir(context), "$fileName.json")
    outFile.writeText(jsonText)
    return outFile
  }

  fun exportHeatmapPng(
    context: Context,
    fileName: String,
    title: String,
    events: List<MatchEventEntity>,
  ): File {
    val width = 900
    val height = 1100
    val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bmp)

    canvas.drawColor(Color.parseColor("#0B1220"))
    val courtPaint = Paint().apply { color = Color.parseColor("#16243B") }
    val linePaint = Paint().apply {
      color = Color.parseColor("#E2E8F0")
      style = Paint.Style.STROKE
      strokeWidth = 4f
    }
    val netPaint = Paint().apply {
      color = Color.parseColor("#38BDF8")
      strokeWidth = 8f
    }
    val textPaint = Paint().apply {
      color = Color.WHITE
      textSize = 30f
      typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
      isAntiAlias = true
    }

    canvas.drawText(title, 48f, 64f, textPaint)
    val subPaint = Paint().apply {
      color = Color.parseColor("#94A3B8")
      textSize = 20f
      isAntiAlias = true
    }
    canvas.drawText("Eventos espaciales registrados: ${events.size}", 48f, 98f, subPaint)

    val left = 80f
    val top = 140f
    val right = 820f
    val bottom = 980f
    val courtW = right - left
    val courtH = bottom - top

    canvas.drawRect(left, top, right, bottom, courtPaint)
    canvas.drawRect(left, top, right, bottom, linePaint)
    // Attack line (3m from net at top)
    val attackY = top + courtH * 0.33f
    canvas.drawLine(left, attackY, right, attackY, linePaint)
    // Net at top
    canvas.drawLine(left - 20f, top, right + 20f, top, netPaint)

    // Draw recorded spatial points
    events.forEach { ev ->
      val nx = ev.coordX ?: return@forEach
      val ny = ev.coordY ?: return@forEach
      val cx = left + nx.coerceIn(0f, 1f) * courtW
      val cy = top + ny.coerceIn(0f, 1f) * courtH
      val outcome = runCatching { ActionOutcome.valueOf(ev.actionOutcome) }.getOrNull()
      val pointColor = when {
        outcome?.isOurPoint == true -> Color.argb(170, 16, 185, 129)
        outcome?.isError == true -> Color.argb(170, 239, 68, 68)
        else -> Color.argb(170, 59, 130, 246)
      }
      val glowPaint = Paint().apply {
        color = pointColor
        isAntiAlias = true
      }
      canvas.drawCircle(cx, cy, 26f, glowPaint)
      val corePaint = Paint().apply {
        color = Color.WHITE
        isAntiAlias = true
      }
      canvas.drawCircle(cx, cy, 6f, corePaint)
    }

    val outFile = File(exportsDir(context), "$fileName.png")
    FileOutputStream(outFile).use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
    bmp.recycle()
    return outFile
  }

  fun exportBitmapPng(context: Context, fileName: String, bitmap: Bitmap): File {
    val outFile = File(exportsDir(context), "$fileName.png")
    FileOutputStream(outFile).use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
    return outFile
  }

  private fun escapeCsv(text: String): String = text.replace("\"", "\"\"")
}
