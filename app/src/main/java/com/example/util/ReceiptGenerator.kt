package com.example.util

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import com.example.data.Customer
import com.example.data.LedgerTransaction
import com.example.data.ReminderItem
import com.example.data.SavingGoal
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream

object ReceiptGenerator {

    /**
     * Ultra-minimal, airy receipt card showing account summary and the last 5 transactions.
     */
    fun generateReceiptBitmap(
        customer: Customer,
        transactions: List<LedgerTransaction>,
        currencyCode: String,
        localeKey: String,
        darkTheme: Boolean
    ): Bitmap {
        val width = 1080
        val shownTx = transactions.sortedByDescending { it.timestampMs }.take(5)
        val rowHeight = 108
        val height = 650 + (if (shownTx.isEmpty()) 96 else shownTx.size * rowHeight) + 120
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val c = Canvas(bitmap)

        val bg = if (darkTheme) Color.parseColor("#141720") else Color.parseColor("#F8F9FC")
        val cardBg = if (darkTheme) Color.parseColor("#1D212D") else Color.parseColor("#FFFFFF")
        val divider = if (darkTheme) Color.parseColor("#2A2F3F") else Color.parseColor("#EAECEF")
        val textPrimary = if (darkTheme) Color.parseColor("#F4F6FA") else Color.parseColor("#11131A")
        val textSecondary = if (darkTheme) Color.parseColor("#8F96A8") else Color.parseColor("#6B7280")
        val accent = Color.parseColor("#7C73F6")
        val emerald = Color.parseColor("#10B981")
        val rose = Color.parseColor("#EF4444")

        c.drawColor(bg)

        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        val pad = 72f

        // Subtle card frame
        p.color = cardBg
        c.drawRoundRect(RectF(pad, pad, width - pad, height - pad), 44f, 44f, p)

        // Quiet minimalist header
        p.color = textPrimary
        p.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        p.textSize = 36f
        p.letterSpacing = 0.14f
        c.drawText("CLYDE", pad + 64f, pad + 92f, p)
        p.letterSpacing = 0f

        p.color = textSecondary
        p.typeface = Typeface.DEFAULT
        p.textSize = 26f
        p.textAlign = Paint.Align.RIGHT
        c.drawText(todayIsoDate(), width - pad - 64f, pad + 90f, p)
        p.textAlign = Paint.Align.LEFT

        // Thin hairline
        p.color = divider
        p.strokeWidth = 2f
        c.drawLine(pad + 64f, pad + 132f, width - pad - 64f, pad + 132f, p)

        // Account Name & Balance Hero
        p.color = textPrimary
        p.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        p.textSize = 46f
        c.drawText(customer.name.take(24), pad + 64f, pad + 212f, p)

        p.color = textSecondary
        p.typeface = Typeface.DEFAULT
        p.textSize = 26f
        val subLine = if (customer.isCreditCard) "Credit Card · Day ${customer.billingDay}" else customer.phone.ifBlank { "Account Statement" }
        c.drawText(subLine, pad + 64f, pad + 258f, p)

        p.color = textSecondary
        p.textSize = 24f
        c.drawText("BALANCE DUE", pad + 64f, pad + 332f, p)

        p.color = if (customer.outstandingDue > 0.01) rose else emerald
        p.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        p.textSize = 58f
        c.drawText(formatMoney(customer.outstandingDue, currencyCode, localeKey), pad + 64f, pad + 398f, p)

        // Divider before entries
        var y = pad + 448f
        p.color = divider
        c.drawLine(pad + 64f, y, width - pad - 64f, y, p)
        y += 58f

        p.color = textSecondary
        p.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        p.textSize = 22f
        p.letterSpacing = 0.08f
        c.drawText("LAST ${shownTx.size.coerceAtLeast(1)} ENTRIES", pad + 64f, y, p)
        p.letterSpacing = 0f
        y += 38f

        if (shownTx.isEmpty()) {
            p.color = textSecondary
            p.typeface = Typeface.DEFAULT
            p.textSize = 28f
            c.drawText("No transactions recorded yet.", pad + 64f, y + 36f, p)
        } else {
            shownTx.forEachIndexed { idx, tx ->
                val title = tx.tag.ifBlank { if (tx.isPayment) "Payment" else "Due" }
                val meta = if (tx.description.isNotBlank()) "${tx.date} · ${tx.description.take(26)}" else tx.date

                p.color = textPrimary
                p.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                p.textSize = 30f
                c.drawText(title.take(22), pad + 64f, y + 34f, p)

                p.color = textSecondary
                p.typeface = Typeface.DEFAULT
                p.textSize = 23f
                c.drawText(meta, pad + 64f, y + 70f, p)

                p.color = if (tx.isPayment) emerald else textPrimary
                p.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                p.textSize = 30f
                p.textAlign = Paint.Align.RIGHT
                val sign = if (tx.isPayment) "+" else "−"
                c.drawText("$sign${formatMoney(tx.amount, currencyCode, localeKey)}", width - pad - 64f, y + 48f, p)
                p.textAlign = Paint.Align.LEFT

                y += rowHeight
                if (idx < shownTx.lastIndex) {
                    p.color = divider
                    p.alpha = 140
                    c.drawLine(pad + 64f, y - 10f, width - pad - 64f, y - 10f, p)
                    p.alpha = 255
                }
            }
        }

        // Tiny quiet footer dot + tagline
        p.color = accent
        p.alpha = 160
        c.drawCircle(width / 2f - 78f, height - pad - 44f, 5f, p)
        p.alpha = 255
        p.color = textSecondary
        p.typeface = Typeface.DEFAULT
        p.textSize = 22f
        p.textAlign = Paint.Align.CENTER
        c.drawText("CLYDE Receipt", width / 2f + 6f, height - pad - 36f, p)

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

    /**
     * Saves the receipt image to the device Gallery under Pictures/CLYDE using MediaStore
     * (zero storage permission needed on API 29+).
     */
    fun saveReceiptToGallery(context: Context, bitmap: Bitmap, filename: String): Boolean {
        return try {
            val cleanName = "${filename}_${System.currentTimeMillis()}.png"
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val values = ContentValues().apply {
                    put(MediaStore.Images.Media.DISPLAY_NAME, cleanName)
                    put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                    put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/CLYDE")
                    put(MediaStore.Images.Media.IS_PENDING, 1)
                }
                val uri = context.contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                    ?: return false
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    bitmap.compress(Bitmap.CompressFormat.PNG, 95, out)
                } ?: return false
                values.clear()
                values.put(MediaStore.Images.Media.IS_PENDING, 0)
                context.contentResolver.update(uri, values, null, null)
                true
            } else {
                val dir = File(context.getExternalFilesDir(Environment.DIRECTORY_PICTURES), "CLYDE").apply { mkdirs() }
                val file = File(dir, cleanName)
                FileOutputStream(file).use { out ->
                    bitmap.compress(Bitmap.CompressFormat.PNG, 95, out)
                }
                true
            }
        } catch (_: Exception) {
            false
        }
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
