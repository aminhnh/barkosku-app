package com.barkosku.app.data

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.pdf.PdfDocument
import android.net.Uri
import androidx.core.content.FileProvider
import com.barkosku.app.model.SellerAdStats
import com.barkosku.app.model.SellerStatistikSummary
import com.barkosku.app.model.TrendPoint
import java.io.File
import java.io.FileOutputStream
import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlin.math.roundToInt

private const val STATISTICS_PDF_DIR = "statistics"
private val PDF_FILENAME_TIMESTAMP_FORMATTER = DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss")
private const val PAGE_WIDTH = 595
private const val PAGE_HEIGHT = 842
private const val MARGIN = 48f
private const val VALUE_COLUMN_X = MARGIN + 240f
private const val CHART_HEIGHT = 130f
private val CHART_COLOR = Color.rgb(0x0A, 0x5E, 0xCC)
private val GRID_COLOR = Color.rgb(0xE0, 0xE0, 0xE0)

fun generateStatisticsPdf(
    context: Context,
    shopName: String,
    updatedAtLabel: String,
    adStats: SellerAdStats,
    lifetimeSummary: SellerStatistikSummary,
    dailySales: List<TrendPoint>,
    dailyViews: List<TrendPoint>,
    dailyVisitors: List<TrendPoint>,
): Uri {
    val titlePaint = Paint().apply { textSize = 20f; isFakeBoldText = true }
    val subtitlePaint = Paint().apply { textSize = 11f; color = Color.DKGRAY }
    val sectionPaint = Paint().apply { textSize = 14f; isFakeBoldText = true }
    val labelPaint = Paint().apply { textSize = 12f; color = Color.DKGRAY }
    val valuePaint = Paint().apply { textSize = 12f; isFakeBoldText = true }

    val document = PdfDocument()

    val page1 = document.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, 1).create())
    var y = MARGIN
    val canvas1 = page1.canvas
    canvas1.drawText("Statistik $shopName", MARGIN, y, titlePaint)
    y += 20f
    canvas1.drawText("Diperbaharui $updatedAtLabel", MARGIN, y, subtitlePaint)
    y += 36f

    canvas1.drawText("Transaksi Iklanmu", MARGIN, y, sectionPaint)
    y += 26f
    fun statRow(label: String, value: String) {
        canvas1.drawText(label, MARGIN, y, labelPaint)
        canvas1.drawText(value, VALUE_COLUMN_X, y, valuePaint)
        y += 22f
    }
    statRow("Iklan Terjual", "${adStats.soldCount}")
    statRow("Total Pendapatan", formatRupiah(adStats.soldRevenue))
    statRow("Iklan Aktif", "${adStats.activeCount}")
    statRow("Potensi Pendapatan", formatRupiah(adStats.activePotentialRevenue))
    statRow("Iklan Diminati", "${adStats.favoritedItemsCount}")
    statRow("Jumlah Pengunjung", "${adStats.totalViews}")
    document.finishPage(page1)

    val page2 = document.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, 2).create())
    val canvas2 = page2.canvas
    var y2 = MARGIN
    canvas2.drawText("StatistikMu (Sepanjang Waktu)", MARGIN, y2, sectionPaint)
    y2 += 30f

    fun chartSection(label: String, value: String, description: String, trend: List<TrendPoint>) {
        canvas2.drawText(label, MARGIN, y2, sectionPaint)
        y2 += 20f
        canvas2.drawText(value, MARGIN, y2, Paint().apply { textSize = 22f; isFakeBoldText = true })
        y2 += 22f
        canvas2.drawText(description, MARGIN, y2, subtitlePaint)
        y2 += 20f
        y2 = drawDailyTrendChart(
            canvas2,
            MARGIN,
            y2,
            PAGE_WIDTH - MARGIN,
            trend.map { it.value },
            trend.map { it.label },
        )
    }

    chartSection("Total Penjualan", formatRupiah(lifetimeSummary.soldRevenue), "${lifetimeSummary.soldCount} Transaksi berhasil", dailySales)
    chartSection("Produk Dilihat", "${lifetimeSummary.viewCount} kali", "Dilihat sepanjang waktu", dailyViews)
    chartSection("Total Pengunjung", "${lifetimeSummary.uniqueVisitorCount} akun", "Pengunjung sepanjang waktu", dailyVisitors)
    document.finishPage(page2)

    val dir = File(context.cacheDir, STATISTICS_PDF_DIR).apply { mkdirs() }
    val timestamp = OffsetDateTime.now(ZoneId.of("Asia/Jakarta")).format(PDF_FILENAME_TIMESTAMP_FORMATTER)
    val file = File(dir, "BarkosKu_Statistik_$timestamp.pdf")
    FileOutputStream(file).use { document.writeTo(it) }
    document.close()

    return FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
}

private fun drawDailyTrendChart(
    canvas: Canvas,
    left: Float,
    top: Float,
    right: Float,
    dataPoints: List<Float>,
    xLabels: List<String>,
): Float {
    val yAxisLabelPaint = Paint().apply { textSize = 9f; color = Color.DKGRAY; textAlign = Paint.Align.RIGHT }
    val xAxisLabelPaint = Paint().apply { textSize = 9f; color = Color.DKGRAY; textAlign = Paint.Align.CENTER }
    val gridPaint = Paint().apply { color = GRID_COLOR; strokeWidth = 1f }
    val linePaint = Paint().apply {
        color = CHART_COLOR
        strokeWidth = 2f
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        isAntiAlias = true
    }
    val pointOuterPaint = Paint().apply { color = CHART_COLOR; isAntiAlias = true }
    val pointInnerPaint = Paint().apply { color = Color.WHITE; isAntiAlias = true }

    val chartLeft = left + 24f
    val chartBottom = top + CHART_HEIGHT

    val maxValue = maxOf(5f, dataPoints.maxOrNull() ?: 0f)
    for (i in 0..5) {
        val lineY = chartBottom - CHART_HEIGHT * (i / 5f)
        canvas.drawLine(chartLeft, lineY, right, lineY, gridPaint)
        canvas.drawText("${(maxValue * i / 5f).roundToInt()}", chartLeft - 6f, lineY + 3f, yAxisLabelPaint)
    }

    val stepX = if (dataPoints.size > 1) (right - chartLeft) / (dataPoints.size - 1).toFloat() else 0f
    val path = Path()
    dataPoints.forEachIndexed { i, value ->
        val x = chartLeft + i * stepX
        val pointY = chartBottom - CHART_HEIGHT * (value / maxValue)
        if (i == 0) path.moveTo(x, pointY) else path.lineTo(x, pointY)
    }
    canvas.drawPath(path, linePaint)

    dataPoints.forEachIndexed { i, value ->
        if (value > 0f) {
            val x = chartLeft + i * stepX
            val pointY = chartBottom - CHART_HEIGHT * (value / maxValue)
            canvas.drawCircle(x, pointY, 4f, pointOuterPaint)
            canvas.drawCircle(x, pointY, 2f, pointInnerPaint)
        }
    }

    xLabels.forEachIndexed { i, label ->
        val x = chartLeft + i * stepX
        canvas.drawText(label, x, chartBottom + 16f, xAxisLabelPaint)
    }

    return chartBottom + 30f
}
