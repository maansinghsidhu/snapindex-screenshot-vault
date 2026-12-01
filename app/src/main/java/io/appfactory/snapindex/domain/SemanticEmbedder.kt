package io.appfactory.snapindex.domain

import kotlin.math.sqrt

/**
 * Lightweight on-device semantic index: a hashed bag of words + char-trigrams + curated
 * "visual-concept" groups projected into a small dense vector and compared with cosine similarity.
 * No network, no multi-GB LLM thermal drain — `blue sneakers` finds a "navy running shoes" card
 * and `sushi receipt` finds a "nigiri ... total" card with transparent match reasons.
 */
object SemanticEmbedder {
    const val DIM = 128
    const val MATCH_THRESHOLD = 0.2f

    private val conceptLabels: Map<String, String> =
        mapOf(
            "footwear" to "Footwear",
            "blue" to "Blue hue",
            "red" to "Red hue",
            "green" to "Green hue",
            "japanese_food" to "Japanese food",
            "coffee" to "Coffee & cafe",
            "restaurant" to "Dining",
            "receipt" to "Receipt",
            "travel" to "Travel & boarding",
            "code" to "Verification code",
            "parcel" to "Parcel tracking",
            "chat" to "Chat message",
            "meme" to "Meme",
            "wifi" to "Wi-Fi",
            "coupon" to "Promo & coupon",
            "parking" to "Parking",
            "article" to "Article & link",
            "dark_ui" to "Dark screen",
        )

    private val concepts: Map<String, List<String>> =
        mapOf(
            "footwear" to
                listOf(
                    "sneaker",
                    "sneakers",
                    "shoe",
                    "shoes",
                    "trainer",
                    "trainers",
                    "boot",
                    "boots",
                    "running",
                    "nike",
                    "adidas",
                    "pegasus",
                    "footwear",
                    "loafer",
                ),
            "blue" to listOf("blue", "navy", "azure", "cyan", "indigo", "cobalt", "teal"),
            "red" to listOf("red", "crimson", "scarlet", "maroon"),
            "green" to listOf("green", "mint", "emerald", "olive"),
            "japanese_food" to
                listOf(
                    "sushi",
                    "sashimi",
                    "nigiri",
                    "maki",
                    "ramen",
                    "tempura",
                    "udon",
                    "japanese",
                    "miso",
                    "wasabi",
                    "sake",
                    "izakaya",
                ),
            "coffee" to listOf("coffee", "espresso", "latte", "cappuccino", "matcha", "bakery", "croissant"),
            "restaurant" to
                listOf(
                    "restaurant",
                    "dinner",
                    "lunch",
                    "menu",
                    "table",
                    "tip",
                    "server",
                    "bistro",
                    "cafe",
                    "diner",
                    "kitchen",
                    "food",
                    "meal",
                ),
            "receipt" to
                listOf(
                    "receipt",
                    "total",
                    "subtotal",
                    "tax",
                    "invoice",
                    "paid",
                    "payment",
                    "amount",
                    "order",
                    "purchase",
                    "bill",
                ),
            "travel" to
                listOf(
                    "flight",
                    "boarding",
                    "gate",
                    "seat",
                    "airline",
                    "airport",
                    "departure",
                    "arrival",
                    "pass",
                    "trip",
                    "hotel",
                    "booking",
                ),
            "code" to listOf("code", "otp", "pin", "verification", "passcode", "2fa", "token", "login", "bank"),
            "parcel" to
                listOf(
                    "tracking",
                    "parcel",
                    "package",
                    "shipment",
                    "delivery",
                    "courier",
                    "shipped",
                    "ups",
                    "fedex",
                    "dhl",
                    "usps",
                ),
            "chat" to listOf("message", "chat", "reply", "typing", "delivered", "whatsapp", "telegram", "text", "dm"),
            "meme" to listOf("meme", "lol", "funny", "joke", "when", "nobody", "deadline"),
            "wifi" to listOf("wifi", "wi-fi", "network", "password", "router", "ssid", "internet"),
            "coupon" to listOf("coupon", "promo", "discount", "voucher", "sale", "offer", "deal", "off"),
            "parking" to listOf("parking", "garage", "valet", "lot", "meter", "car"),
            "article" to listOf("article", "blog", "read", "post", "guide", "browser", "link"),
            "dark_ui" to listOf("dark", "night", "amoled"),
        )

    private val wordToConcepts: Map<String, List<String>> =
        buildMap<String, MutableList<String>> {
            concepts.forEach { (concept, words) -> words.forEach { w -> getOrPut(w) { mutableListOf() }.add(concept) } }
        }

    fun tokenize(text: String): List<String> = text
        .lowercase()
        .split(Regex("""[^a-z0-9]+"""))
        .filter { it.length > 1 }
        .map { stem(it) }

    private fun stem(word: String): String = when {
        word.length > 4 && word.endsWith("ies") -> word.dropLast(3) + "y"
        word.length > 3 && word.endsWith("s") && !word.endsWith("ss") -> word.dropLast(1)
        else -> word
    }

    fun embed(text: String, visualTags: List<String> = emptyList()): FloatArray {
        val v = FloatArray(DIM)
        val combined = "$text ${visualTags.joinToString(" ")}"
        val tokens = tokenize(combined)
        tokens.forEach { t ->
            add(v, "w:$t", 1f)
            wordToConcepts[t]?.forEach { c -> add(v, "c:$c", CONCEPT_WEIGHT) }
            if (t.length >= 4) {
                t.windowed(3).forEach { tri -> add(v, "t:$tri", TRIGRAM_WEIGHT) }
            }
        }
        // Original (un-stemmed) lexicon words should still resolve to concepts.
        combined.lowercase().split(Regex("""[^a-z0-9-]+""")).forEach { raw ->
            wordToConcepts[raw]?.forEach { c -> add(v, "c:$c", CONCEPT_WEIGHT) }
        }
        return normalize(v)
    }

    /** Human-readable reasons why a semantic query matched a card, shown as marginalia. */
    fun explainMatch(query: String, text: String, visualTags: List<String>): List<String> {
        val qTokens =
            tokenize(query).toSet() +
                query.lowercase().split(Regex("""[^a-z0-9-]+""")).filter { it.isNotBlank() }
        val cRaw = "$text ${visualTags.joinToString(" ")}"
        val cTokens =
            tokenize(cRaw).toSet() +
                cRaw.lowercase().split(Regex("""[^a-z0-9-]+""")).filter { it.isNotBlank() }
        val qConcepts = qTokens.flatMap { wordToConcepts[it].orEmpty() }.toSet()
        val cConcepts = cTokens.flatMap { wordToConcepts[it].orEmpty() }.toSet()
        val sharedConcepts = (qConcepts intersect cConcepts).map { conceptLabels[it] ?: it }
        val sharedTags = visualTags.filter { tag -> qTokens.any { qt -> tag.contains(qt, ignoreCase = true) } }
        return (sharedConcepts + sharedTags.map { "Visual: $it" }).distinct().take(MAX_REASONS)
    }

    private fun add(v: FloatArray, feature: String, weight: Float) {
        val h = feature.hashCode()
        val idx = ((h % DIM) + DIM) % DIM
        val sign = if ((h shr 16) and 1 == 0) 1f else -1f
        v[idx] += sign * weight
    }

    private fun normalize(v: FloatArray): FloatArray {
        var n = 0f
        v.forEach { n += it * it }
        val norm = sqrt(n)
        if (norm > 0f) for (i in v.indices) v[i] /= norm
        return v
    }

    fun cosine(a: FloatArray, b: FloatArray): Float {
        if (a.size != b.size) return 0f
        var dot = 0f
        for (i in a.indices) dot += a[i] * b[i]
        return dot
    }

    fun encode(v: FloatArray): String = v.joinToString(",") { "%.4f".format(java.util.Locale.ROOT, it) }

    fun decode(raw: String): FloatArray? {
        val parts = if (raw.isBlank()) emptyList() else raw.split(',')
        return if (parts.size != DIM) null else FloatArray(DIM) { parts[it].toFloatOrNull() ?: 0f }
    }

    private const val CONCEPT_WEIGHT = 2.5f
    private const val TRIGRAM_WEIGHT = 0.25f
    private const val MAX_REASONS = 3
}
