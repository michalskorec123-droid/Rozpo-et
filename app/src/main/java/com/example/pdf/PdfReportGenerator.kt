package com.example.pdf

import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import androidx.core.content.FileProvider
import com.example.data.CategoryVisuals
import com.example.data.FinanceFormatters
import com.example.data.PeriodMode
import com.example.data.PeriodStats
import com.example.data.TransactionEntity
import com.example.data.TransactionType
import java.io.File
import java.io.FileOutputStream
import java.io.OutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object PdfReportGenerator {
    private const val PAGE_WIDTH = 595 // A4 pt
    private const val PAGE_HEIGHT = 842
    private const val MARGIN = 36f
    private const val CONTENT_WIDTH = PAGE_WIDTH - MARGIN * 2

    private val colorPrimary = Color.parseColor("#0F5132")
    private val colorPrimarySoft = Color.parseColor("#E6F4EC")
    private val colorIncome = Color.parseColor("#0F766E")
    private val colorIncomeSoft = Color.parseColor("#E6FBF8")
    private val colorExpense = Color.parseColor("#C84B31")
    private val colorExpenseSoft = Color.parseColor("#FDECE8")
    private val colorInk = Color.parseColor("#14211B")
    private val colorMuted = Color.parseColor("#56665E")
    private val colorBorder = Color.parseColor("#DCE3DE")
    private val colorRowAlt = Color.parseColor("#F7F9F7")

    fun buildFileName(periodMode: PeriodMode, periodTitle: String): String {
        val slug = FinanceFormatters.sanitizeFileSlug(periodTitle)
        val prefix = when (periodMode) {
            PeriodMode.DAY -> "denny"
            PeriodMode.MONTH -> "mesacny"
            PeriodMode.YEAR -> "rocny"
        }
        return "rozpocet_${prefix}_${slug}.pdf"
    }

    fun generateToCacheFile(
        context: Context,
        periodMode: PeriodMode,
        periodTitle: String,
        userEmail: String?,
        stats: PeriodStats,
        transactions: List<TransactionEntity>,
    ): File {
        val reportsDir = File(context.cacheDir, "reports").apply { mkdirs() }
        val file = File(reportsDir, buildFileName(periodMode, periodTitle))
        FileOutputStream(file).use { fos ->
            writePdf(
                outputStream = fos,
                periodMode = periodMode,
                periodTitle = periodTitle,
                userEmail = userEmail,
                stats = stats,
                transactions = transactions,
            )
        }
        return file
    }

    fun generateToUri(
        context: Context,
        uri: Uri,
        periodMode: PeriodMode,
        periodTitle: String,
        userEmail: String?,
        stats: PeriodStats,
        transactions: List<TransactionEntity>,
    ) {
        context.contentResolver.openOutputStream(uri)?.use { os ->
            writePdf(
                outputStream = os,
                periodMode = periodMode,
                periodTitle = periodTitle,
                userEmail = userEmail,
                stats = stats,
                transactions = transactions,
            )
        } ?: throw IllegalStateException("Nepodarilo sa otvoriť cieľový súbor.")
    }

    fun sharePdfFile(context: Context, file: File, periodTitle: String) {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file,
        )
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "Rozpočet – prehľad ($periodTitle)")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(intent, "Zdieľať PDF report")
        context.startActivity(chooser)
    }

    private fun writePdf(
        outputStream: OutputStream,
        periodMode: PeriodMode,
        periodTitle: String,
        userEmail: String?,
        stats: PeriodStats,
        transactions: List<TransactionEntity>,
    ) {
        val document = PdfDocument()
        try {
            var pageNumber = 1
            var pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create()
            var page = document.startPage(pageInfo)
            var canvas = page.canvas

            val paint = Paint(Paint.ANTI_ALIAS_FLAG)
            var y = MARGIN

            fun finishAndStartNewPage() {
                drawFooter(canvas, paint, pageNumber)
                document.finishPage(page)
                pageNumber++
                pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create()
                page = document.startPage(pageInfo)
                canvas = page.canvas
                y = MARGIN
            }

            // Header band
            val headerRect = RectF(MARGIN, y, PAGE_WIDTH - MARGIN, y + 82f)
            paint.color = colorPrimary
            canvas.drawRoundRect(headerRect, 14f, 14f, paint)

            paint.color = Color.WHITE
            paint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            paint.textSize = 20f
            canvas.drawText("Rozpočet · Finančný prehľad", MARGIN + 20f, y + 32f, paint)

            paint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
            paint.textSize = 12f
            paint.color = Color.parseColor("#CFEAD9")
            val modeText = when (periodMode) {
                PeriodMode.DAY -> "Denný report"
                PeriodMode.MONTH -> "Mesačný report"
                PeriodMode.YEAR -> "Ročný report"
            }
            canvas.drawText("$modeText: $periodTitle", MARGIN + 20f, y + 52f, paint)

            val generatedAt = SimpleDateFormat("d.M.yyyy HH:mm", Locale.forLanguageTag("sk-SK")).format(Date())
            val meta = if (!userEmail.isNullOrBlank()) "$userEmail  •  Vygenerované: $generatedAt" else "Vygenerované: $generatedAt"
            paint.textSize = 9.5f
            canvas.drawText(meta, MARGIN + 20f, y + 68f, paint)

            y += 100f

            // KPI Cards (3 across)
            val gap = 10f
            val cardWidth = (CONTENT_WIDTH - gap * 2) / 3f
            drawKpiBox(
                canvas, paint, MARGIN, y, cardWidth, 64f,
                title = "CELKOVÉ PRÍJMY",
                value = FinanceFormatters.formatEuro(stats.totalIncomeCents, includePlus = true),
                bgColor = colorIncomeSoft,
                valueColor = colorIncome,
            )
            drawKpiBox(
                canvas, paint, MARGIN + cardWidth + gap, y, cardWidth, 64f,
                title = "CELKOVÉ VÝDAVKY",
                value = FinanceFormatters.formatEuro(stats.totalExpenseCents),
                bgColor = colorExpenseSoft,
                valueColor = colorExpense,
            )
            drawKpiBox(
                canvas, paint, MARGIN + (cardWidth + gap) * 2, y, cardWidth, 64f,
                title = "ČISTÝ ZOSTATOK",
                value = FinanceFormatters.formatEuro(stats.netBalanceCents, includePlus = stats.netBalanceCents > 0),
                bgColor = colorPrimarySoft,
                valueColor = if (stats.netBalanceCents >= 0) colorPrimary else colorExpense,
            )
            y += 76f

            // Extra summary line
            paint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
            paint.textSize = 9.5f
            paint.color = colorMuted
            val savingsStr = if (stats.totalIncomeCents > 0) "${stats.savingsRatePercent.toInt()} %" else "—"
            val summaryLine = "Počet záznamov: ${stats.transactionCount}   •   " +
                "Miera úspor: $savingsStr   •   " +
                "Priem. denný výdavok: ${FinanceFormatters.formatEuro(stats.avgDailyExpenseCents)}"
            canvas.drawText(summaryLine, MARGIN, y + 8f, paint)
            y += 24f

            // Twice-monthly income breakdown in month view
            if (periodMode == PeriodMode.MONTH && stats.totalIncomeCents > 0) {
                val halfRect = RectF(MARGIN, y, PAGE_WIDTH - MARGIN, y + 32f)
                paint.color = colorRowAlt
                canvas.drawRoundRect(halfRect, 8f, 8f, paint)
                paint.style = Paint.Style.STROKE
                paint.color = colorBorder
                paint.strokeWidth = 0.8f
                canvas.drawRoundRect(halfRect, 8f, 8f, paint)
                paint.style = Paint.Style.FILL

                paint.color = colorInk
                paint.textSize = 9.5f
                paint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                val tracker = stats.incomeHalfTracker
                val text = "Príjmy 2× mesačne:   1. príjem: ${FinanceFormatters.formatEuro(tracker.firstTotalCents)}" +
                    "   |   2. príjem: ${FinanceFormatters.formatEuro(tracker.secondTotalCents)}" +
                    if (tracker.otherTotalCents > 0) "   |   Iné: ${FinanceFormatters.formatEuro(tracker.otherTotalCents)}" else ""
                canvas.drawText(text, MARGIN + 12f, y + 20f, paint)
                y += 44f
            }

            // Category expense breakdown chart
            if (stats.expenseBreakdown.isNotEmpty()) {
                paint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                paint.textSize = 12.5f
                paint.color = colorInk
                canvas.drawText("Výdavky podľa kategórií", MARGIN, y + 12f, paint)
                y += 22f

                val maxAmount = stats.expenseBreakdown.maxOf { it.amountCents }.coerceAtLeast(1L)
                val barStartX = MARGIN + 120f
                val maxBarW = CONTENT_WIDTH - 245f

                for (item in stats.expenseBreakdown.take(10)) {
                    if (y > PAGE_HEIGHT - 80f) {
                        finishAndStartNewPage()
                    }
                    paint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
                    paint.textSize = 10f
                    paint.color = colorInk
                    canvas.drawText(truncateText(item.name, 20), MARGIN, y + 12f, paint)

                    // Track
                    paint.color = Color.parseColor("#ECEFEA")
                    canvas.drawRoundRect(
                        RectF(barStartX, y + 3f, barStartX + maxBarW, y + 13f),
                        5f, 5f, paint,
                    )
                    // Fill
                    val ratio = (item.amountCents.toFloat() / maxAmount.toFloat()).coerceIn(0.03f, 1f)
                    paint.color = CategoryVisuals.intColorFromHex(item.colorHex)
                    canvas.drawRoundRect(
                        RectF(barStartX, y + 3f, barStartX + maxBarW * ratio, y + 13f),
                        5f, 5f, paint,
                    )

                    // Amount + percent
                    paint.color = colorInk
                    paint.textAlign = Paint.Align.RIGHT
                    paint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                    canvas.drawText(
                        "${FinanceFormatters.formatEuro(item.amountCents)} (${item.percentage.toInt()}%)",
                        PAGE_WIDTH - MARGIN,
                        y + 12f,
                        paint,
                    )
                    paint.textAlign = Paint.Align.LEFT
                    y += 21f
                }
                y += 12f
            }

            // Yearly monthly table + mini bar chart
            if (periodMode == PeriodMode.YEAR) {
                if (y > PAGE_HEIGHT - 220f) {
                    finishAndStartNewPage()
                }
                paint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                paint.textSize = 12.5f
                paint.color = colorInk
                canvas.drawText("Mesačný prehľad roka", MARGIN, y + 12f, paint)
                y += 22f

                // Table header
                paint.color = colorPrimarySoft
                canvas.drawRect(MARGIN, y, PAGE_WIDTH - MARGIN, y + 20f, paint)
                paint.color = colorPrimary
                paint.textSize = 9.5f
                canvas.drawText("Mesiac", MARGIN + 8f, y + 13f, paint)
                paint.textAlign = Paint.Align.RIGHT
                canvas.drawText("Príjmy", MARGIN + 230f, y + 13f, paint)
                canvas.drawText("Výdavky", MARGIN + 350f, y + 13f, paint)
                canvas.drawText("Zostatok", PAGE_WIDTH - MARGIN - 8f, y + 13f, paint)
                paint.textAlign = Paint.Align.LEFT
                y += 20f

                stats.monthlySeries.forEachIndexed { idx, month ->
                    if (y > PAGE_HEIGHT - 60f) finishAndStartNewPage()
                    if (idx % 2 == 1) {
                        paint.color = colorRowAlt
                        canvas.drawRect(MARGIN, y, PAGE_WIDTH - MARGIN, y + 17f, paint)
                    }
                    val net = month.incomeCents - month.expenseCents
                    paint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
                    paint.color = colorInk
                    paint.textSize = 9.2f
                    canvas.drawText(FinanceFormatters.monthNamesNominative[idx], MARGIN + 8f, y + 12f, paint)

                    paint.textAlign = Paint.Align.RIGHT
                    paint.color = colorIncome
                    canvas.drawText(FinanceFormatters.formatEuro(month.incomeCents), MARGIN + 230f, y + 12f, paint)
                    paint.color = colorExpense
                    canvas.drawText(FinanceFormatters.formatEuro(month.expenseCents), MARGIN + 350f, y + 12f, paint)
                    paint.color = if (net >= 0) colorPrimary else colorExpense
                    paint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                    canvas.drawText(FinanceFormatters.formatEuro(net, includePlus = net > 0), PAGE_WIDTH - MARGIN - 8f, y + 12f, paint)
                    paint.textAlign = Paint.Align.LEFT
                    y += 17f
                }
                y += 16f
            }

            // Detailed Transactions Table
            if (y > PAGE_HEIGHT - 90f) {
                finishAndStartNewPage()
            }
            paint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            paint.textSize = 12.5f
            paint.color = colorInk
            canvas.drawText("Zoznam záznamov (${transactions.size})", MARGIN, y + 12f, paint)
            y += 22f

            fun drawTransactionTableHeader() {
                paint.color = colorPrimary
                canvas.drawRect(MARGIN, y, PAGE_WIDTH - MARGIN, y + 21f, paint)
                paint.color = Color.WHITE
                paint.textSize = 9.2f
                paint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                canvas.drawText("Dátum", MARGIN + 6f, y + 14f, paint)
                canvas.drawText("Kategória", MARGIN + 72f, y + 14f, paint)
                canvas.drawText("Poznámka", MARGIN + 188f, y + 14f, paint)
                canvas.drawText("Typ", MARGIN + 382f, y + 14f, paint)
                paint.textAlign = Paint.Align.RIGHT
                canvas.drawText("Suma", PAGE_WIDTH - MARGIN - 6f, y + 14f, paint)
                paint.textAlign = Paint.Align.LEFT
                y += 21f
            }

            drawTransactionTableHeader()

            if (transactions.isEmpty()) {
                paint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.ITALIC)
                paint.color = colorMuted
                paint.textSize = 10f
                canvas.drawText("V tomto období nie sú žiadne záznamy.", MARGIN + 8f, y + 18f, paint)
            } else {
                transactions.forEachIndexed { idx, tx ->
                    if (y > PAGE_HEIGHT - 55f) {
                        finishAndStartNewPage()
                        drawTransactionTableHeader()
                    }
                    if (idx % 2 == 1) {
                        paint.color = colorRowAlt
                        canvas.drawRect(MARGIN, y, PAGE_WIDTH - MARGIN, y + 18f, paint)
                    }
                    paint.color = colorBorder
                    paint.strokeWidth = 0.4f
                    canvas.drawLine(MARGIN, y + 18f, PAGE_WIDTH - MARGIN, y + 18f, paint)

                    paint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
                    paint.textSize = 8.8f
                    paint.color = colorInk
                    canvas.drawText(FinanceFormatters.formatDateShort(tx.dateKey), MARGIN + 6f, y + 12f, paint)
                    canvas.drawText(truncateText(tx.categoryName, 19), MARGIN + 72f, y + 12f, paint)

                    val noteDisplay = buildString {
                        if (tx.parsedType == TransactionType.INCOME && tx.parsedSlot != null) {
                            append("[${tx.parsedSlot!!.labelSk}] ")
                        }
                        append(tx.note.orEmpty())
                    }.trim().ifEmpty { "—" }
                    paint.color = colorMuted
                    canvas.drawText(truncateText(noteDisplay, 34), MARGIN + 188f, y + 12f, paint)

                    val isIncome = tx.parsedType == TransactionType.INCOME
                    paint.color = if (isIncome) colorIncome else colorExpense
                    canvas.drawText(tx.parsedType.labelSk, MARGIN + 382f, y + 12f, paint)

                    paint.textAlign = Paint.Align.RIGHT
                    paint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                    val amountText = if (isIncome) {
                        FinanceFormatters.formatEuro(tx.amountCents, includePlus = true)
                    } else {
                        "-${FinanceFormatters.formatEuro(tx.amountCents)}"
                    }
                    canvas.drawText(amountText, PAGE_WIDTH - MARGIN - 6f, y + 12f, paint)
                    paint.textAlign = Paint.Align.LEFT
                    y += 18f
                }
            }

            drawFooter(canvas, paint, pageNumber)
            document.finishPage(page)
            document.writeTo(outputStream)
        } finally {
            document.close()
        }
    }

    private fun drawKpiBox(
        canvas: Canvas,
        paint: Paint,
        x: Float,
        y: Float,
        w: Float,
        h: Float,
        title: String,
        value: String,
        bgColor: Int,
        valueColor: Int,
    ) {
        val rect = RectF(x, y, x + w, y + h)
        paint.color = bgColor
        canvas.drawRoundRect(rect, 10f, 10f, paint)

        paint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        paint.textSize = 8.2f
        paint.color = colorMuted
        canvas.drawText(title, x + 12f, y + 20f, paint)

        paint.textSize = 15.5f
        paint.color = valueColor
        canvas.drawText(value, x + 12f, y + 46f, paint)
    }

    private fun drawFooter(canvas: Canvas, paint: Paint, pageNumber: Int) {
        paint.color = colorBorder
        paint.strokeWidth = 0.7f
        canvas.drawLine(MARGIN, PAGE_HEIGHT - 34f, PAGE_WIDTH - MARGIN, PAGE_HEIGHT - 34f, paint)

        paint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        paint.textSize = 8.5f
        paint.color = colorMuted
        canvas.drawText("Rozpočet – osobná evidencia príjmov a výdavkov", MARGIN, PAGE_HEIGHT - 20f, paint)
        paint.textAlign = Paint.Align.RIGHT
        canvas.drawText("Strana $pageNumber", PAGE_WIDTH - MARGIN, PAGE_HEIGHT - 20f, paint)
        paint.textAlign = Paint.Align.LEFT
    }

    private fun truncateText(text: String, maxChars: Int): String =
        if (text.length <= maxChars) text else text.take(maxChars - 1) + "…"
}
