package io.appfactory.snapindex.domain

import java.math.BigDecimal
import java.time.LocalDate

data class ReceiptData(
    val sourceKey: String,
    val merchant: String,
    val date: LocalDate?,
    val subtotal: BigDecimal?,
    val tax: BigDecimal?,
    val total: BigDecimal,
    val currency: String,
)

/** Structured receipt extraction (merchant, date, tax, total) from OCR text, plus CSV / Markdown export. */
object ReceiptExtractor {
    private val amountRegex = Regex("""([$€£₹])?\s?(\d{1,3}(?:,\d{3})+|\d+)[.,](\d{2})\b""")
    private val skipMerchantWords =
        listOf(
            "receipt",
            "invoice",
            "order",
            "total",
            "date",
            "tax",
            "thank",
            "table",
            "server",
            "tel",
            "phone",
            "www",
            "http",
        )

    fun extract(sourceKey: String, text: String): ReceiptData? {
        val lines = text.lines().map { it.trim() }.filter { it.isNotEmpty() }
        val amounts = parseAmounts(lines)
        val finalTotal = amounts.total
        return if (lines.isEmpty() || finalTotal == null) {
            null
        } else {
            val merchant = findMerchant(lines)
            val date = EventDateParser.parseLocal(text)?.toLocalDate()
            ReceiptData(
                sourceKey,
                merchant,
                date,
                amounts.subtotal,
                amounts.tax,
                finalTotal,
                currencyCode(amounts.symbol),
            )
        }
    }

    private data class ParsedAmounts(
        val total: BigDecimal?,
        val subtotal: BigDecimal?,
        val tax: BigDecimal?,
        val symbol: String?,
    )

    private fun parseAmounts(lines: List<String>): ParsedAmounts {
        var total: BigDecimal? = null
        var subtotal: BigDecimal? = null
        var tax: BigDecimal? = null
        var symbol: String? = null
        lines.forEach { line ->
            val lower = line.lowercase()
            val match = amountRegex.findAll(line).lastOrNull() ?: return@forEach
            val amount = toAmount(match)
            if (symbol == null) symbol = match.groupValues[1].ifEmpty { null }
            when {
                lower.contains("subtotal") || lower.contains("sub total") -> subtotal = amount
                lower.contains("tax") || lower.contains("vat") || lower.contains("gst") -> tax = amount
                lower.contains("total") || lower.contains("amount due") || lower.contains("balance due") ->
                    total = amount
            }
        }
        return ParsedAmounts(total, subtotal, tax, symbol)
    }

    private fun findMerchant(lines: List<String>): String = lines
        .take(MERCHANT_SCAN_LINES)
        .firstOrNull { line ->
            line.any { it.isLetter() } &&
                !amountRegex.containsMatchIn(line) &&
                skipMerchantWords.none { line.lowercase().contains(it) } &&
                EventDateParser.parseLocal(line) == null
        }?.take(MERCHANT_MAX) ?: "Unknown merchant"

    private fun toAmount(match: MatchResult): BigDecimal {
        val whole = match.groupValues[2].replace(",", "")
        return BigDecimal("$whole.${match.groupValues[3]}")
    }

    private fun currencyCode(symbol: String?): String = when (symbol) {
        "€" -> "EUR"
        "£" -> "GBP"
        "₹" -> "INR"
        else -> "USD"
    }

    fun toCsv(receipts: List<ReceiptData>): String {
        val sb = StringBuilder("merchant,date,subtotal,tax,total,currency\n")
        receipts.forEach { r ->
            sb
                .append(csvEscape(r.merchant)).append(',')
                .append(r.date?.toString().orEmpty()).append(',')
                .append(r.subtotal?.toPlainString().orEmpty()).append(',')
                .append(r.tax?.toPlainString().orEmpty()).append(',')
                .append(r.total.toPlainString()).append(',')
                .append(r.currency).append('\n')
        }
        return sb.toString()
    }

    fun toMarkdown(receipts: List<ReceiptData>): String {
        val sb = StringBuilder("| Merchant | Date | Subtotal | Tax | Total | Currency |\n|---|---|---|---|---|---|\n")
        receipts.forEach { r ->
            sb.append("| ${r.merchant.replace("|", "\\|")} | ${r.date ?: ""} | ${r.subtotal?.toPlainString() ?: ""} | ")
            sb.append("${r.tax?.toPlainString() ?: ""} | ${r.total.toPlainString()} | ${r.currency} |\n")
        }
        val sum = receipts.fold(BigDecimal.ZERO) { acc, r -> acc + r.total }
        val byCurrency =
            receipts
                .groupBy { it.currency }
                .mapValues { (_, list) -> list.fold(BigDecimal.ZERO) { acc, r -> acc + r.total } }
        val breakdown =
            if (byCurrency.size > 1) {
                " (${byCurrency.entries.joinToString(", ") { "${it.key} ${it.value.toPlainString()}" }})"
            } else {
                ""
            }
        sb.append("\n**Total spend:** ${sum.toPlainString()} across ${receipts.size} receipt(s)$breakdown\n")
        return sb.toString()
    }

    private fun csvEscape(value: String): String = if (value.any { it.needsCsvQuotes() }) {
        "\"${value.replace("\"", "\"\"")}\""
    } else {
        value
    }

    private fun Char.needsCsvQuotes(): Boolean = when (this) {
        ',', '"', '\n', '\r' -> true
        else -> false
    }

    private const val MERCHANT_SCAN_LINES = 4
    private const val MERCHANT_MAX = 48
}
