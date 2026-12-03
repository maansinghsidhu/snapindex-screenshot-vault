package io.appfactory.snapindex.domain

import androidx.annotation.StringRes
import io.appfactory.snapindex.R

enum class ThemeMode(val label: String) {
    SYSTEM("System"),
    LIGHT("Newsprint"),
    DARK("Press Room"),
    ;

    @get:StringRes
    val labelRes: Int
        get() =
            when (this) {
                SYSTEM -> R.string.theme_system
                LIGHT -> R.string.theme_light
                DARK -> R.string.theme_dark
            }

    companion object {
        fun fromName(name: String?): ThemeMode = entries.firstOrNull { it.name == name } ?: SYSTEM
    }
}

enum class ExportFormat(val label: String, val isMarkdown: Boolean) {
    CSV("CSV", false),
    MARKDOWN("Markdown", true),
    ;

    @get:StringRes
    val labelRes: Int
        get() =
            when (this) {
                CSV -> R.string.export_format_csv
                MARKDOWN -> R.string.export_format_markdown
            }

    companion object {
        fun fromName(name: String?): ExportFormat = entries.firstOrNull { it.name == name } ?: CSV
    }
}

fun cleanScreenshotTitle(rawName: String): String = rawName
    .replace(Regex("""\.(png|jpe?g|webp)$""", RegexOption.IGNORE_CASE), "")
    .ifBlank { rawName }

enum class ScreenshotBucket(val label: String) {
    RECEIPTS("Receipts"),
    CODES_TICKETS("Codes & Tickets"),
    CHATS("Chats"),
    LINKS("Links"),
    MEMES("Memes"),
    OTHER("Other"),
    ;

    @get:StringRes
    val labelRes: Int
        get() =
            when (this) {
                RECEIPTS -> R.string.bucket_receipts
                CODES_TICKETS -> R.string.bucket_codes_tickets
                CHATS -> R.string.bucket_chats
                LINKS -> R.string.bucket_links
                MEMES -> R.string.bucket_memes
                OTHER -> R.string.bucket_other
            }

    companion object {
        fun fromName(name: String?): ScreenshotBucket = entries.firstOrNull { it.name == name } ?: OTHER
    }
}

enum class EntityType(val label: String, val copyStyle: Boolean) {
    OTP("OTP", true),
    PROMO("Promo", true),
    TRACKING("Tracking", true),
    WIFI("Wi-Fi", true),
    URL("Link", false),
    PHONE("Phone", false),
    DATE("Event", false),
    EMAIL("E-mail", false),
    ;

    @get:StringRes
    val labelRes: Int
        get() =
            when (this) {
                OTP -> R.string.entity_type_otp
                PROMO -> R.string.entity_type_promo
                TRACKING -> R.string.entity_type_tracking
                WIFI -> R.string.entity_type_wifi
                URL -> R.string.entity_type_url
                PHONE -> R.string.entity_type_phone
                DATE -> R.string.entity_type_date
                EMAIL -> R.string.entity_type_email
            }
}

data class SmartEntity(val type: EntityType, val value: String) {
    /** Short text shown on the action pill. */
    val display: String
        get() =
            when (type) {
                EntityType.WIFI -> WifiCredentials.parse(value)?.ssid?.let { "Join $it" } ?: "Join Wi-Fi"
                EntityType.URL -> value.removePrefix("https://").removePrefix("http://").take(MAX_DISPLAY)
                else -> value.take(MAX_DISPLAY)
            }

    companion object {
        private const val MAX_DISPLAY = 28
        private const val FIELD_SEP = '\u001F'
        private const val ITEM_SEP = '\u001E'
        private const val LEN_PREFIX = "L1:"

        fun encode(entities: List<SmartEntity>): String =
            entities.joinToString("") { "$LEN_PREFIX${it.type.name}:${it.value.length}:${it.value}" }

        fun decode(raw: String): List<SmartEntity> = when {
            raw.isBlank() -> emptyList()
            !raw.startsWith(LEN_PREFIX) -> decodeLegacy(raw)
            else -> decodeLengthPrefixed(raw)
        }

        private fun decodeLengthPrefixed(raw: String): List<SmartEntity> {
            val out = mutableListOf<SmartEntity>()
            var pos = 0
            while (pos < raw.length) {
                val parsed = parseNextEntry(raw, pos) ?: return out
                parsed.first?.let { out += it }
                pos = parsed.second
            }
            return out
        }

        private fun parseNextEntry(raw: String, pos: Int): Pair<SmartEntity?, Int>? {
            val typeStart = pos + LEN_PREFIX.length
            val colon1 = if (raw.startsWith(LEN_PREFIX, startIndex = pos)) raw.indexOf(':', typeStart) else -1
            val colon2 = if (colon1 > typeStart) raw.indexOf(':', colon1 + 1) else -1
            val len = if (colon2 > colon1 + 1) raw.substring(colon1 + 1, colon2).toIntOrNull() else null
            val valStart = colon2 + 1
            val valEnd = if (len != null && len >= 0) valStart + len else -1
            return if (len != null && valEnd in valStart..raw.length) {
                val type = EntityType.entries.firstOrNull { it.name == raw.substring(typeStart, colon1) }
                type?.let { SmartEntity(it, raw.substring(valStart, valEnd)) } to valEnd
            } else {
                null
            }
        }

        private fun decodeLegacy(raw: String): List<SmartEntity> = raw
            .split(ITEM_SEP)
            .mapNotNull { part ->
                val idx = part.indexOf(FIELD_SEP)
                if (idx <= 0) return@mapNotNull null
                val type = EntityType.entries.firstOrNull { it.name == part.substring(0, idx) }
                type?.let { SmartEntity(it, part.substring(idx + 1)) }
            }
    }
}

data class WifiCredentials(val ssid: String, val password: String, val security: String) {
    companion object {
        /** Parses the standard `WIFI:T:WPA;S:ssid;P:pass;;` QR payload. */
        fun parse(payload: String): WifiCredentials? {
            if (!payload.startsWith("WIFI:", ignoreCase = true)) return null
            val fields = parseFields(payload.substring(5))
            val ssid = fields["S"]?.takeIf { it.isNotBlank() }
            return ssid?.let {
                WifiCredentials(it, fields["P"].orEmpty(), (fields["T"] ?: "nopass").uppercase())
            }
        }

        private fun parseFields(body: String): Map<String, String> {
            val fields = mutableMapOf<String, String>()
            val current = StringBuilder()
            val parts = mutableListOf<String>()
            var escape = false
            for (ch in body) {
                when {
                    escape -> {
                        current.append(ch)
                        escape = false
                    }
                    ch == '\\' -> escape = true
                    ch == ';' -> {
                        parts += current.toString()
                        current.clear()
                    }
                    else -> current.append(ch)
                }
            }
            if (current.isNotEmpty()) parts += current.toString()
            parts.forEach { part ->
                val idx = part.indexOf(':')
                if (idx > 0) fields[part.substring(0, idx).uppercase()] = part.substring(idx + 1)
            }
            return fields
        }
    }
}
