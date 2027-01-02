package com.example.util

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import androidx.core.content.res.ResourcesCompat
import com.example.R
import com.example.data.Customer
import com.example.data.LedgerTransaction
import com.example.data.ReminderItem
import com.example.data.SavingGoal
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream

object ReceiptGenerator {

    private fun drawAmountWithTaka(
        canvas: Canvas,
        text: String,
        x: Float,
        y: Float,
        paint: Paint,
        takaTypeface: Typeface,
        alignRight: Boolean
    ) {
        if (!text.contains('৳')) {
            paint.textAlign = if (alignRight) Paint.Align.RIGHT else Paint.Align.LEFT
            canvas.drawText(text, x, y, paint)
            return
        }
        val origTf = paint.typeface
        val origAlign = paint.textAlign
        paint.textAlign = Paint.Align.LEFT

        val segments = mutableListOf<Pair<String, Boolean>>()
        val buf = StringBuilder()
        for (ch in text) {
            if (ch == '৳') {
                if (buf.isNotEmpty()) { segments += buf.toString() to false; buf.clear() }
                segments += "৳" to true
            } else {
                buf.append(ch)
            }
        }
        if (buf.isNotEmpty()) segments += buf.toString() to false

        var totalWidth = 0f
        segments.forEach { (s, isTaka) ->
            paint.typeface = if (isTaka) takaTypeface else origTf
            totalWidth += paint.measureText(s)
        }
        var curX = if (alignRight) x - totalWidth else x
        segments.forEach { (s, isTaka) ->
            paint.typeface = if (isTaka) takaTypeface else origTf
            canvas.drawText(s, curX, y, paint)
            curX += paint.measureText(s)
        }
        paint.typeface = origTf
        paint.textAlign = origAlign
    }

    /**
     * Ultra-minimal flat receipt image with bundled Outfit/Inter/Hind Siliguri Light fonts.
     * No outer nested card border, no decorative dots, and no duplicate branding.
     */
    fun generateReceiptBitmap(
        context: Context,
        customer: Customer,
        transactions: List<LedgerTransaction>,
        currencyCode: String,
        localeKey: String,
        darkTheme: Boolean
    ): Bitmap {
        val width = 1080
        val shownTx = transactions.sortedByDescending { it.timestampMs }.take(6)
        val rowHeight = 112
        val padX = 88f
        val height = 560 + (if (shownTx.isEmpty()) 110 else shownTx.size * rowHeight) + 96
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val c = Canvas(bitmap)

        val bg = if (darkTheme) Color.parseColor("#13151C") else Color.parseColor("#FFFFFF")
        val divider = if (darkTheme) Color.parseColor("#252936") else Color.parseColor("#EBECEF")
        val textPrimary = if (darkTheme) Color.parseColor("#F3F5FA") else Color.parseColor("#11131A")
        val textSecondary = if (darkTheme) Color.parseColor("#8C93A6") else Color.parseColor("#6E7484")
        val emerald = Color.parseColor("#10B981")
        val rose = Color.parseColor("#EF4444")

        val outfit = ResourcesCompat.getFont(context, R.font.outfit) ?: Typeface.SANS_SERIF
        val inter = ResourcesCompat.getFont(context, R.font.inter) ?: Typeface.SANS_SERIF
        val hindLight = ResourcesCompat.getFont(context, R.font.hind_siliguri_medium) ?: inter

        val boldDisplay = Typeface.create(outfit, Typeface.BOLD)
        val medDisplay = Typeface.create(outfit, Typeface.NORMAL)
        val bodyTf = Typeface.create(inter, Typeface.NORMAL)

        c.drawColor(bg)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)

        // Minimal top row: date on right, single crisp account header
        p.color = textSecondary
        p.typeface = bodyTf
        p.textSize = 26f
        p.textAlign = Paint.Align.RIGHT
        c.drawText(formatCycleDateShort(todayIsoDate()), width - padX, 110f, p)

        p.color = textPrimary
        p.typeface = boldDisplay
        p.textSize = 52f
        p.textAlign = Paint.Align.LEFT
        c.drawText(customer.name.take(22), padX, 122f, p)

        val subLine = customer.phone.ifBlank { "Ledger Summary" }
        p.color = textSecondary
        p.typeface = bodyTf
        p.textSize = 26f
        c.drawText(subLine, padX, 168f, p)

        // Clean hairline
        p.color = divider
        p.strokeWidth = 2f
        c.drawLine(padX, 214f, width - padX, 214f, p)

        // Balance block
        p.color = textSecondary
        p.typeface = bodyTf
        p.textSize = 24f
        p.letterSpacing = 0.08f
        c.drawText(
            if (customer.outstandingDue < -0.01) "ADVANCE" else "BALANCE",
            padX,
            280f,
            p
        )
        p.letterSpacing = 0f

        p.color = when {
            customer.outstandingDue > 0.01 -> rose
            customer.outstandingDue < -0.01 -> emerald
            else -> textPrimary
        }
        p.typeface = boldDisplay
        p.textSize = 72f
        drawAmountWithTaka(
            c,
            formatMoney(kotlin.math.abs(customer.outstandingDue), currencyCode, localeKey),
            padX,
            364f,
            p,
            hindLight,
            false
        )

        var y = 424f
        p.color = divider
        p.strokeWidth = 2f
        c.drawLine(padX, y, width - padX, y, p)
        y += 66f

        p.color = textSecondary
        p.typeface = bodyTf
        p.textSize = 22f
        p.letterSpacing = 0.08f
        c.drawText("RECENT ACTIVITY", padX, y, p)
        p.letterSpacing = 0f
        y += 40f

        if (shownTx.isEmpty()) {
            p.color = textSecondary
            p.typeface = bodyTf
            p.textSize = 28f
            c.drawText("No entries recorded yet.", padX, y + 40f, p)
        } else {
            shownTx.forEachIndexed { idx, tx ->
                val title = tx.tag.ifBlank { if (tx.isPayment) "Payment" else "Due" }
                val meta = if (tx.description.isNotBlank()) {
                    "${formatCycleDateShort(tx.date)} · ${tx.description.take(28)}"
                } else formatCycleDateShort(tx.date)

                p.color = textPrimary
                p.typeface = medDisplay
                p.textSize = 31f
                p.textAlign = Paint.Align.LEFT
                c.drawText(title.take(24), padX, y + 36f, p)

                p.color = textSecondary
                p.typeface = bodyTf
                p.textSize = 24f
                c.drawText(meta, padX, y + 72f, p)

                val sign = if (tx.isPayment) "+" else "−"
                p.color = if (tx.isPayment) emerald else textPrimary
                p.typeface = medDisplay
                p.textSize = 31f
                drawAmountWithTaka(
                    c,
                    "$sign${formatMoney(tx.amount, currencyCode, localeKey)}",
                    width - padX,
                    y + 52f,
                    p,
                    hindLight,
                    true
                )

                y += rowHeight
                if (idx < shownTx.lastIndex) {
                    p.color = divider
                    p.strokeWidth = 1.5f
                    c.drawLine(padX, y - 10f, width - padX, y - 10f, p)
                }
            }
        }

        // Single understated footer line
        p.color = textSecondary
        p.typeface = bodyTf
        p.textSize = 21f
        p.letterSpacing = 0.14f
        p.textAlign = Paint.Align.CENTER
        c.drawText("CLYDE", width / 2f, height - 48f, p)
        p.letterSpacing = 0f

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
