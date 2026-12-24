package com.example.util

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import androidx.core.content.FileProvider
import com.example.data.Customer
import com.example.data.LedgerTransaction
import com.example.data.SavingGoal
import com.example.data.ReminderItem
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream

object ReceiptGenerator {

    fun generateReceiptBitmap(
        customer: Customer,
        transactions: List<LedgerTransaction>,
        currencyCode: String,
        localeKey: String,
        showWatermark: Boolean,
        darkTheme: Boolean
    ): Bitmap {
        val width = 1080
        val shownTx = transactions.take(14)
        val height = 740 + (shownTx.size * 92) + 180
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val c = Canvas(bitmap)

        val bg = if (darkTheme) Color.parseColor("#11131B") else Color.parseColor("#FFFFFF")
        val cardBg = if (darkTheme) Color.parseColor("#1B1E2B") else Color.parseColor("#F5F4FF")
        val textPrimary = if (darkTheme) Color.parseColor("#F5F6FA") else Color.parseColor("#0D0F14")
        val textSecondary = if (darkTheme) Color.parseColor("#9AA1B2") else Color.parseColor("#6B7280")
        val accent = Color.parseColor("#8E84FF")
        val emerald = Color.parseColor("#10B981")
        val rose = Color.parseColor("#EF4444")

        c.drawColor(bg)

        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        // Header banner
        p.color = accent
        c.drawRoundRect(RectF(60f, 60f, width - 60f, 260f), 40f, 40f, p)
        p.color = Color.WHITE
        p.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        p.textSize = 54f
        c.drawText("CLYDE", 110f, 145f, p)
        p.typeface = Typeface.DEFAULT
        p.textSize = 30f
        p.alpha = 210
        val label = if (customer.isCreditCard) "Credit Card Statement" else "Account Ledger Receipt"
        c.drawText(label, 110f, 198f, p)
        p.alpha = 255
        p.textAlign = Paint.Align.RIGHT
        p.textSize = 28f
        c.drawText(todayIsoDate(), width - 110f, 145f, p)
        p.textAlign = Paint.Align.LEFT

        // Customer Card
        p.color = cardBg
        c.drawRoundRect(RectF(60f, 300f, width - 60f, 520f), 36f, 36f, p)
        p.color = textPrimary
        p.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        p.textSize = 44f
        c.drawText(customer.name.take(26), 110f, 375f, p)
        p.color = textSecondary
        p.typeface = Typeface.DEFAULT
        p.textSize = 28f
        c.drawText(customer.phone.ifBlank { "No phone number" }, 110f, 422f, p)
        p.textSize = 26f
        c.drawText("Outstanding Balance", 110f, 478f, p)
        p.color = if (customer.outstandingDue > 0) rose else emerald
        p.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        p.textSize = 50f
        p.textAlign = Paint.Align.RIGHT
        c.drawText(formatMoney(customer.outstandingDue, currencyCode, localeKey), width - 110f, 478f, p)
        p.textAlign = Paint.Align.LEFT

        // Totals Row
        var y = 590f
        p.color = textSecondary
        p.textSize = 26f
        p.typeface = Typeface.DEFAULT
        c.drawText("Total Billed: ${formatMoney(customer.totalBilled, currencyCode, localeKey)}", 80f, y, p)
        p.textAlign = Paint.Align.RIGHT
        c.drawText("Total Paid: ${formatMoney(customer.totalPaid, currencyCode, localeKey)}", width - 80f, y, p)
        p.textAlign = Paint.Align.LEFT
        y += 52f
        p.color = textSecondary
        p.alpha = 80
        c.drawLine(60f, y, width - 60f, y, p)
        p.alpha = 255
        y += 52f

        p.color = textPrimary
        p.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        p.textSize = 30f
        c.drawText("Recent Entries", 80f, y, p)
        y += 42f

        shownTx.forEach { tx ->
            p.color = textPrimary
            p.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            p.textSize = 28f
            c.drawText(tx.tag.take(20), 80f, y + 18f, p)
            p.color = textSecondary
            p.typeface = Typeface.DEFAULT
            p.textSize = 23f
            c.drawText("${tx.date}  ${tx.description.take(28)}", 80f, y + 52f, p)
            p.color = if (tx.isPayment) emerald else rose
            p.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            p.textSize = 30f
            p.textAlign = Paint.Align.RIGHT
            val prefix = if (tx.isPayment) "+" else "-"
            c.drawText("$prefix${formatMoney(tx.amount, currencyCode, localeKey)}", width - 80f, y + 28f, p)
            p.textAlign = Paint.Align.LEFT
            y += 92f
        }

        if (showWatermark) {
            p.color = textSecondary
            p.alpha = 150
            p.typeface = Typeface.DEFAULT
            p.textSize = 24f
            p.textAlign = Paint.Align.CENTER
            c.drawText("Generated with CLYDE Ledger", width / 2f, height - 64f, p)
        }
        return bitmap
    }

    fun shareBitmap(context: Context, bitmap: Bitmap, filename: String) {
        val dir = File(context.cacheDir, "receipts").apply { mkdirs() }
        val file = File(dir, "$filename.png")
        FileOutputStream(file).use { bitmap.compress(Bitmap.CompressFormat.PNG, 95, it) }
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "Share Receipt"))
    }

    fun buildJsonBackup(
        customers: List<Customer>,
        transactions: List<LedgerTransaction>,
        archived: List<LedgerTransaction>,
        goals: List<SavingGoal>,
        reminders: List<ReminderItem>
    ): String {
        val root = JSONObject()
        root.put("app", "CLYDE")
        root.put("exportedAt", todayIsoDate())
        root.put("customers", JSONArray().apply {
            customers.forEach {
                put(JSONObject().apply {
                    put("id", it.id); put("name", it.name); put("phone", it.phone)
                    put("outstandingDue", it.outstandingDue); put("accountType", it.accountType)
                    put("totalBilled", it.totalBilled); put("totalPaid", it.totalPaid)
                })
            }
        })
        root.put("transactions", JSONArray().apply {
            transactions.forEach {
                put(JSONObject().apply {
                    put("id", it.id); put("customerId", it.customerId); put("customerName", it.customerName)
                    put("type", it.type); put("amount", it.amount); put("tag", it.tag)
                    put("description", it.description); put("date", it.date)
                })
            }
        })
        root.put("archivedCount", archived.size)
        root.put("goalsCount", goals.size)
        root.put("remindersCount", reminders.size)
        return root.toString(2)
    }

    fun shareJsonBackup(context: Context, json: String) {
        val dir = File(context.cacheDir, "backups").apply { mkdirs() }
        val file = File(dir, "clyde-backup-${todayIsoDate()}.json")
        file.writeText(json)
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "application/json"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "Save CLYDE Backup"))
    }
}
