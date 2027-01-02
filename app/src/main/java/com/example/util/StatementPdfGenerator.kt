package com.example.util

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import androidx.core.content.FileProvider
import androidx.core.content.res.ResourcesCompat
import com.example.R
import com.example.data.Customer
import com.example.data.LedgerTransaction
import java.io.File
import java.io.FileOutputStream

/**
 * Generates minimalist, spacious, pure-white PDF credit card statements.
 * Shows the statement month only (never printing "billed" or "unbilled").
 */
object StatementPdfGenerator {

    private fun drawAmountWithTaka(
        canvas: android.graphics.Canvas,
        text: String,
        x: Float,
        y: Float,
        basePaint: Paint,
        takaTypeface: Typeface,
        alignRight: Boolean
    ) {
        val hasTaka = text.contains('৳')
        if (!hasTaka) {
            basePaint.textAlign = if (alignRight) Paint.Align.RIGHT else Paint.Align.LEFT
            canvas.drawText(text, x, y, basePaint)
            return
        }
        val origTf = basePaint.typeface
        val origAlign = basePaint.textAlign
        basePaint.textAlign = Paint.Align.LEFT

        val parts = mutableListOf<Pair<String, Boolean>>()
        val buf = StringBuilder()
        for (ch in text) {
            if (ch == '৳') {
                if (buf.isNotEmpty()) { parts += buf.toString() to false; buf.clear() }
                parts += "৳" to true
            } else {
                buf.append(ch)
            }
        }
        if (buf.isNotEmpty()) parts += buf.toString() to false

        var totalW = 0f
        parts.forEach { (seg, isTaka) ->
            basePaint.typeface = if (isTaka) takaTypeface else origTf
            totalW += basePaint.measureText(seg)
        }
        var curX = if (alignRight) x - totalW else x
        parts.forEach { (seg, isTaka) ->
            basePaint.typeface = if (isTaka) takaTypeface else origTf
            canvas.drawText(seg, curX, y, basePaint)
            curX += basePaint.measureText(seg)
        }
        basePaint.typeface = origTf
        basePaint.textAlign = origAlign
    }

    fun generateAndShareStatement(
        context: Context,
        customer: Customer,
        periodTitle: String, // e.g., "December 2026" or "Dec – Jan 2027"
        periodRange: String, // e.g., "Dec 15 – Jan 14"
        transactions: List<LedgerTransaction>,
        currencyCode: String,
        localeKey: String
    ): File {
        val pageWidth = 595 // A4 points
        val pageHeight = 842
        val margin = 52f
        val contentRight = pageWidth - margin

        val outfit = ResourcesCompat.getFont(context, R.font.outfit) ?: Typeface.SANS_SERIF
        val inter = ResourcesCompat.getFont(context, R.font.inter) ?: Typeface.SANS_SERIF
        val hindLight = ResourcesCompat.getFont(context, R.font.hind_siliguri_medium) ?: inter

        val titleTf = Typeface.create(outfit, Typeface.BOLD)
        val mediumTf = Typeface.create(outfit, Typeface.NORMAL)
        val bodyTf = Typeface.create(inter, Typeface.NORMAL)

        val textPrimary = Color.parseColor("#11131A")
        val textSecondary = Color.parseColor("#6B7280")
        val divider = Color.parseColor("#ECEEF2")
        val emerald = Color.parseColor("#0D9F6E")

        val totalSpent = transactions.filter { it.isDue }.sumOf { it.amount }
        val totalPaid = transactions.filter { it.isPayment }.sumOf { it.amount }
        val netBalance = totalSpent - totalPaid
        val sorted = transactions.sortedByDescending { it.timestampMs }

        val pdf = PdfDocument()
        var pageNum = 1
        var page = pdf.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNum).create())
        var c = page.canvas
        c.drawColor(Color.WHITE)

        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        var y = 66f

        // Header: Account name + Statement month only
        p.color = textPrimary
        p.typeface = titleTf
        p.textSize = 22f
        p.textAlign = Paint.Align.LEFT
        c.drawText(customer.name.take(28), margin, y, p)

        p.color = textSecondary
        p.typeface = mediumTf
        p.textSize = 12f
        p.textAlign = Paint.Align.RIGHT
        c.drawText(periodTitle, contentRight, y - 2f, p)

        y += 18f
        p.color = textSecondary
        p.typeface = bodyTf
        p.textSize = 10f
        p.textAlign = Paint.Align.LEFT
        c.drawText("Credit Card Statement", margin, y, p)

        p.textAlign = Paint.Align.RIGHT
        c.drawText(periodRange, contentRight, y, p)
        p.textAlign = Paint.Align.LEFT

        y += 28f
        p.color = divider
        p.strokeWidth = 0.8f
        c.drawLine(margin, y, contentRight, y, p)
        y += 30f

        // Summary trio (airy whitespace)
        val col1 = margin
        val col2 = margin + 175f
        val col3 = margin + 350f

        p.color = textSecondary
        p.typeface = bodyTf
        p.textSize = 9f
        c.drawText("TOTAL SPENT", col1, y, p)
        c.drawText("TOTAL PAID", col2, y, p)
        c.drawText("NET BALANCE", col3, y, p)

        y += 22f
        p.textSize = 16f
        p.typeface = titleTf
        p.color = textPrimary
        drawAmountWithTaka(c, formatMoney(totalSpent, currencyCode, localeKey), col1, y, p, hindLight, false)
        p.color = emerald
        drawAmountWithTaka(c, formatMoney(totalPaid, currencyCode, localeKey), col2, y, p, hindLight, false)
        p.color = textPrimary
        drawAmountWithTaka(c, formatMoney(netBalance, currencyCode, localeKey), col3, y, p, hindLight, false)

        y += 30f
        p.color = divider
        p.strokeWidth = 0.8f
        c.drawLine(margin, y, contentRight, y, p)
        y += 28f

        // Column headers
        p.color = textSecondary
        p.typeface = bodyTf
        p.textSize = 8.5f
        c.drawText("DATE", margin, y, p)
        c.drawText("DESCRIPTION", margin + 82f, y, p)
        p.textAlign = Paint.Align.RIGHT
        c.drawText("AMOUNT", contentRight, y, p)
        p.textAlign = Paint.Align.LEFT
        y += 18f

        if (sorted.isEmpty()) {
            y += 24f
            p.color = textSecondary
            p.typeface = bodyTf
            p.textSize = 11f
            c.drawText("No entries recorded in this period.", margin, y, p)
        } else {
            sorted.forEachIndexed { idx, tx ->
                if (y > pageHeight - 72f) {
                    pdf.finishPage(page)
                    pageNum++
                    page = pdf.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNum).create())
                    c = page.canvas
                    c.drawColor(Color.WHITE)
                    y = 64f
                }
                val title = tx.description.ifBlank { tx.tag.ifBlank { if (tx.isPayment) "Payment" else "Purchase" } }
                val sub = if (tx.description.isNotBlank() && tx.tag.isNotBlank()) tx.tag else ""

                p.color = textSecondary
                p.typeface = bodyTf
                p.textSize = 10f
                c.drawText(formatCycleDateShort(tx.date), margin, y + 6f, p)

                p.color = textPrimary
                p.typeface = mediumTf
                p.textSize = 11f
                c.drawText(title.take(36), margin + 82f, y + 4f, p)

                if (sub.isNotBlank()) {
                    p.color = textSecondary
                    p.typeface = bodyTf
                    p.textSize = 9f
                    c.drawText(sub.take(28), margin + 82f, y + 18f, p)
                }

                val sign = if (tx.isPayment) "+" else ""
                p.color = if (tx.isPayment) emerald else textPrimary
                p.typeface = mediumTf
                p.textSize = 11f
                drawAmountWithTaka(
                    c,
                    "$sign${formatMoney(tx.amount, currencyCode, localeKey)}",
                    contentRight,
                    y + 6f,
                    p,
                    hindLight,
                    true
                )

                y += if (sub.isNotBlank()) 38f else 30f
                if (idx < sorted.lastIndex) {
                    p.color = divider
                    p.strokeWidth = 0.6f
                    c.drawLine(margin, y - 6f, contentRight, y - 6f, p)
                }
            }
        }

        // Minimal footer
        p.color = textSecondary
        p.typeface = bodyTf
        p.textSize = 8.5f
        p.textAlign = Paint.Align.LEFT
        c.drawText("Issued ${formatCycleDateShort(todayIsoDate())}", margin, pageHeight - 36f, p)
        p.textAlign = Paint.Align.RIGHT
        c.drawText("Page $pageNum", contentRight, pageHeight - 36f, p)

        pdf.finishPage(page)

        val dir = File(context.cacheDir, "receipts").apply { mkdirs() }
        val safeName = customer.name.replace(Regex("[^a-zA-Z0-9]+"), "_").lowercase().take(24)
        val file = File(dir, "statement_${safeName}_${System.currentTimeMillis()}.pdf")
        FileOutputStream(file).use { pdf.writeTo(it) }
        pdf.close()

        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "${customer.name} — $periodTitle")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "Share Statement"))
        return file
    }
}
