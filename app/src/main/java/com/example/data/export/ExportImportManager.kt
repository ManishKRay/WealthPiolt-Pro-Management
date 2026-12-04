package com.example.data.export

import android.content.Context
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import com.example.data.local.BankAccountEntity
import com.example.data.local.TransactionEntity
import com.example.domain.FinanceCalculators
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object ExportImportManager {

    private fun csvEscape(value: String): String {
        val cleaned = value.replace("\r", " ").replace("\n", " ")
        return if (cleaned.contains(',') || cleaned.contains('"')) {
            "\"${cleaned.replace("\"", "\"\"")}\""
        } else cleaned
    }

    /**
     * Exports transactions to a clean RFC-4180 CSV file at the SAF destination URI.
     */
    suspend fun exportTransactionsToCsv(
        context: Context,
        uri: Uri,
        transactions: List<TransactionEntity>,
        accountsById: Map<Long, BankAccountEntity>
    ): Int = withContext(Dispatchers.IO) {
        val sb = StringBuilder()
        sb.appendLine("Date,Type,Category,MerchantOrNote,AmountINR,Account,Profile,FamilyMember,Reference")
        transactions.forEach { tx ->
            val dateStr = FinanceCalculators.formatDateDdMmYyyy(tx.dateMillis)
            val accName = accountsById[tx.accountId]?.let { "${it.bankName} (${it.accountLabel})" } ?: "Unassigned"
            sb.appendLine(
                listOf(
                    csvEscape(dateStr),
                    csvEscape(tx.type),
                    csvEscape(tx.category),
                    csvEscape(tx.merchantOrNote),
                    "%.2f".format(Locale.US, tx.amount),
                    csvEscape(accName),
                    csvEscape(tx.profileTag),
                    csvEscape(tx.familyMember),
                    csvEscape(tx.referenceId)
                ).joinToString(",")
            )
        }
        context.contentResolver.openOutputStream(uri)?.use { out ->
            out.write(sb.toString().toByteArray(Charsets.UTF_8))
            out.flush()
        } ?: throw IllegalStateException("Could not open CSV output file.")
        transactions.size
    }

    /**
     * Generates a clean, multi-page A4 PDF financial statement using native Android PdfDocument.
     */
    suspend fun exportTransactionsToPdf(
        context: Context,
        uri: Uri,
        reportTitle: String,
        transactions: List<TransactionEntity>,
        accountsById: Map<Long, BankAccountEntity>
    ): Int = withContext(Dispatchers.IO) {
        val pdf = PdfDocument()
        try {
            val pageWidth = 595 // A4 width in pt
            val pageHeight = 842 // A4 height in pt
            val margin = 34f
            val rowHeight = 20f

            val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#0A2520")
                textSize = 18f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            }
            val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#475569")
                textSize = 10f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
            }
            val headerBgPaint = Paint().apply { color = Color.parseColor("#0F9D76") }
            val headerTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = 9.5f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            }
            val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#0F172A")
                textSize = 9f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
            }
            val creditPaint = Paint(bodyPaint).apply {
                color = Color.parseColor("#15803D")
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            }
            val debitPaint = Paint(bodyPaint).apply {
                color = Color.parseColor("#B91C1C")
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            }
            val stripePaint = Paint().apply { color = Color.parseColor("#F1F5F9") }
            val dividerPaint = Paint().apply {
                color = Color.parseColor("#CBD5E1")
                strokeWidth = 0.8f
            }

            val totalIncome = transactions.filter { it.type == "INCOME" }.sumOf { it.amount }
            val totalExpense = transactions.filter { it.type == "EXPENSE" }.sumOf { it.amount }
            val net = totalIncome - totalExpense
            val generatedAt = SimpleDateFormat("dd-MM-yyyy hh:mm a", Locale.US).format(Date())

            var pageNum = 1
            var pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNum).create()
            var page = pdf.startPage(pageInfo)
            var canvas = page.canvas

            fun drawHeader(isFirstPage: Boolean): Float {
                var y = 44f
                canvas.drawText("WealthPiolt Pro Management — $reportTitle", margin, y, titlePaint)
                y += 16f
                canvas.drawText("Generated: $generatedAt  •  Page $pageNum", margin, y, subPaint)
                y += 16f

                if (isFirstPage) {
                    val summary = "Income: ${FinanceCalculators.formatInr(totalIncome)}   |   " +
                        "Expense: ${FinanceCalculators.formatInr(totalExpense)}   |   " +
                        "Net: ${FinanceCalculators.formatInr(net)}   |   Entries: ${transactions.size}"
                    canvas.drawText(summary, margin, y, bodyPaint)
                    y += 18f
                }

                // Table column header bar
                canvas.drawRect(margin, y, pageWidth - margin, y + 22f, headerBgPaint)
                val textY = y + 14.5f
                canvas.drawText("Date", margin + 6f, textY, headerTextPaint)
                canvas.drawText("Type", margin + 74f, textY, headerTextPaint)
                canvas.drawText("Category", margin + 132f, textY, headerTextPaint)
                canvas.drawText("Merchant / Note", margin + 236f, textY, headerTextPaint)
                canvas.drawText("Account", margin + 392f, textY, headerTextPaint)
                canvas.drawText("Amount", pageWidth - margin - 66f, textY, headerTextPaint)
                return y + 26f
            }

            var cursorY = drawHeader(isFirstPage = true)

            if (transactions.isEmpty()) {
                canvas.drawText("No transactions recorded in this view.", margin + 6f, cursorY + 18f, subPaint)
            } else {
                transactions.forEachIndexed { idx, tx ->
                    if (cursorY + rowHeight > pageHeight - 40f) {
                        pdf.finishPage(page)
                        pageNum++
                        pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNum).create()
                        page = pdf.startPage(pageInfo)
                        canvas = page.canvas
                        cursorY = drawHeader(isFirstPage = false)
                    }

                    if (idx % 2 == 1) {
                        canvas.drawRect(margin, cursorY - 2f, pageWidth - margin, cursorY + rowHeight - 2f, stripePaint)
                    }
                    val textY = cursorY + 12f
                    val accCode = accountsById[tx.accountId]?.bankCode ?: "-"
                    val amtPaint = if (tx.type == "INCOME") creditPaint else if (tx.type == "EXPENSE") debitPaint else bodyPaint
                    val sign = if (tx.type == "INCOME") "+" else if (tx.type == "EXPENSE") "-" else ""

                    canvas.drawText(FinanceCalculators.formatDateDdMmYyyy(tx.dateMillis), margin + 6f, textY, bodyPaint)
                    canvas.drawText(tx.type.take(7), margin + 74f, textY, bodyPaint)
                    canvas.drawText(tx.category.take(16), margin + 132f, textY, bodyPaint)
                    canvas.drawText(tx.merchantOrNote.take(26), margin + 236f, textY, bodyPaint)
                    canvas.drawText(accCode.take(10), margin + 392f, textY, bodyPaint)
                    canvas.drawText("$sign${FinanceCalculators.formatInr(tx.amount)}", pageWidth - margin - 74f, textY, amtPaint)

                    canvas.drawLine(margin, cursorY + rowHeight - 2f, pageWidth - margin, cursorY + rowHeight - 2f, dividerPaint)
                    cursorY += rowHeight
                }
            }

            pdf.finishPage(page)
            context.contentResolver.openOutputStream(uri)?.use { out ->
                pdf.writeTo(out)
                out.flush()
            } ?: throw IllegalStateException("Could not open PDF output file.")
            transactions.size
        } finally {
            pdf.close()
        }
    }
}
