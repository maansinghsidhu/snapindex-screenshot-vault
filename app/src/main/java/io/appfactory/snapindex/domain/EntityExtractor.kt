package io.appfactory.snapindex.domain

import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

/** Pure-Kotlin extractor that turns OCR text into 1-tap actionable [SmartEntity] chips. */
object EntityExtractor {
    private val wifiRegex = Regex("""WIFI:[^\n]*?;;""", RegexOption.IGNORE_CASE)
    private val otpRegex =
        Regex(
            """(?i:code|otp|pin|passcode|verification|one-time|password)\D{0,30}(\d{4,8})\b""",
        )
    private val otpTrailingRegex = Regex("""\b(\d{4,8})\b\s+(?i:is your|is the)""")
    private val promoRegex =
        Regex(
            """(?i:promo code|coupon code|voucher code|use code|code)[:\s]+([A-Z][A-Z0-9]{3,15})\b""",
        )
    private val promoStopWords = setOf("HERE", "THAT", "THIS", "YOUR", "FROM", "WITH", "NONE", "NULL", "HTTP")
    private val trackingKeywordRegex =
        Regex("""(?i:tracking|track|shipment|parcel|awb|consignment)\D{0,25}([A-Z0-9]{10,26})\b""")
    private val upsRegex = Regex("""\b1Z[0-9A-Z]{16}\b""")
    private val postalRegex = Regex("""\b[A-Z]{2}\d{9}[A-Z]{2}\b""")
    private val urlRegex = Regex("""(?i)\b(?:https?://|www\.)[^\s<>"']+""")
    private val phoneRegex =
        Regex("""(?<![\d])(\+\d[\d\s().-]{7,17}\d|\(?\d{3}\)?[ .-]\d{3}[ .-]\d{4})(?![\d])""")
    private val emailRegex = Regex("""\b[\w.+-]+@[\w-]+\.[\w.-]+[A-Za-z]\b""")

    fun extract(text: String): List<SmartEntity> {
        if (text.isBlank()) return emptyList()
        val found = mutableListOf<Pair<Int, SmartEntity>>()
        extractCodesAndTracking(text, found)
        extractContactsAndDates(text, found)
        return found
            .sortedBy { it.first }
            .map { it.second }
            .distinctBy { it.type to it.value }
    }

    private fun extractCodesAndTracking(text: String, found: MutableList<Pair<Int, SmartEntity>>) {
        wifiRegex.findAll(text).forEach { found += it.range.first to SmartEntity(EntityType.WIFI, it.value) }
        otpRegex.findAll(text).forEach {
            val group = it.groups[1] ?: return@forEach
            found += group.range.first to SmartEntity(EntityType.OTP, group.value)
        }
        otpTrailingRegex.findAll(text).forEach {
            found += it.range.first to SmartEntity(EntityType.OTP, it.groupValues[1])
        }
        promoRegex.findAll(text).forEach {
            val v = it.groupValues[1]
            if (v !in promoStopWords && (v.any { c -> c.isDigit() } || v.length >= MIN_ALPHA_PROMO)) {
                found += it.range.first to SmartEntity(EntityType.PROMO, v)
            }
        }
        upsRegex.findAll(text).forEach { found += it.range.first to SmartEntity(EntityType.TRACKING, it.value) }
        postalRegex.findAll(text).forEach { found += it.range.first to SmartEntity(EntityType.TRACKING, it.value) }
        trackingKeywordRegex.findAll(text).forEach {
            val v = it.groupValues[1]
            if (v.any { c -> c.isDigit() }) found += it.range.first to SmartEntity(EntityType.TRACKING, v)
        }
    }

    private fun extractContactsAndDates(text: String, found: MutableList<Pair<Int, SmartEntity>>) {
        urlRegex.findAll(text).forEach {
            val cleaned = it.value.trimEnd('.', ',', ')', ';', ':', '!', '?')
            found += it.range.first to SmartEntity(EntityType.URL, cleaned)
        }
        phoneRegex.findAll(text).forEach {
            val digits = it.value.count { c -> c.isDigit() }
            if (digits in PHONE_DIGITS) found += it.range.first to SmartEntity(EntityType.PHONE, it.value.trim())
        }
        emailRegex.findAll(text).forEach { found += it.range.first to SmartEntity(EntityType.EMAIL, it.value) }
        EventDateParser.findAll(text).forEach { found += it.first to SmartEntity(EntityType.DATE, it.second) }
    }

    private val PHONE_DIGITS = 9..15
    private const val MIN_ALPHA_PROMO = 5
}

/** Finds and parses calendar-style dates / times in free text. */
object EventDateParser {
    private val months =
        listOf("jan", "feb", "mar", "apr", "may", "jun", "jul", "aug", "sep", "oct", "nov", "dec")
    private const val MONTH =
        """(Jan(?:uary)?|Feb(?:ruary)?|Mar(?:ch)?|Apr(?:il)?|May|Jun(?:e)?|""" +
            """Jul(?:y)?|Aug(?:ust)?|Sep(?:t(?:ember)?)?|Oct(?:ober)?|Nov(?:ember)?|Dec(?:ember)?)"""
    private const val TIME = """(?:(?:,|\s|@|at)*(\d{1,2}):(\d{2})\s*([AaPp][Mm])?)?"""
    private val monthFirst = Regex("""(?i)\b$MONTH\.?\s+(\d{1,2})(?:st|nd|rd|th)?,?\s+(\d{4})$TIME""")
    private val dayFirst = Regex("""(?i)\b(\d{1,2})(?:st|nd|rd|th)?\s+$MONTH\.?,?\s+(\d{4})$TIME""")
    private val iso = Regex("""\b(\d{4})-(\d{2})-(\d{2})(?:[T ](\d{2}):(\d{2}))?""")
    private val slash = Regex("""\b(\d{1,2})/(\d{1,2})/(\d{4})$TIME""")

    /** Returns (startIndex, matchedText) pairs. */
    fun findAll(text: String): List<Pair<Int, String>> {
        val out = mutableListOf<Pair<Int, String>>()
        listOf(monthFirst, dayFirst, iso, slash).forEach { r ->
            r.findAll(text).forEach { m ->
                if (parse(m.value) != null) out += m.range.first to m.value.trim()
            }
        }
        return out
    }

    fun parse(text: String, zone: ZoneId = ZoneId.systemDefault()): Long? =
        parseLocal(text)?.atZone(zone)?.toInstant()?.toEpochMilli()

    fun parseLocal(text: String): LocalDateTime? {
        val candidates =
            listOf(
                monthFirst to { g: List<String> ->
                    val d = LocalDate.of(g[3].toInt(), monthIndex(g[1]), g[2].toInt())
                    build(d, g[4], g[5], g[6])
                },
                dayFirst to { g: List<String> ->
                    val d = LocalDate.of(g[3].toInt(), monthIndex(g[2]), g[1].toInt())
                    build(d, g[4], g[5], g[6])
                },
                iso to { g: List<String> ->
                    val d = LocalDate.of(g[1].toInt(), g[2].toInt(), g[3].toInt())
                    build(d, g[4], g[5], "")
                },
                slash to { g: List<String> ->
                    val a = g[1].toInt()
                    val b = g[2].toInt()
                    val (month, day) = if (a > 12) b to a else a to b
                    build(LocalDate.of(g[3].toInt(), month, day), g[4], g[5], g[6])
                },
            )
        candidates.forEach { (regex, mapper) ->
            regex.findAll(text).forEach { match ->
                runCatching { mapper(match.groupValues) }.getOrNull()?.let { return it }
            }
        }
        return null
    }

    private fun monthIndex(name: String): Int = months.indexOf(name.take(3).lowercase()) + 1

    private fun build(date: LocalDate, hour: String, minute: String, meridiem: String): LocalDateTime {
        var h = hour.toIntOrNull() ?: 9
        val min = minute.toIntOrNull() ?: 0
        if (meridiem.equals("pm", true) && h < 12) h += 12
        if (meridiem.equals("am", true) && h == 12) h = 0
        return date.atTime(h, min)
    }
}
