package io.appfactory.snapindex.domain

/** Rule-based auto-bucketing: Receipts, Codes & Tickets, Chats, Links, Memes. */
object BucketClassifier {
    private val receiptWords =
        listOf("receipt", "subtotal", "total", "tax", "invoice", "order #", "paid", "amount", "payment", "change due")
    private val ticketWords =
        listOf(
            "boarding",
            "gate",
            "seat",
            "ticket",
            "booking",
            "barcode",
            "coupon",
            "promo",
            "verification",
            "otp",
            "parking",
            "tracking",
        )
    private val chatWords =
        listOf(
            "delivered",
            "typing",
            "whatsapp",
            "telegram",
            "messenger",
            "imessage",
            "online",
            "seen",
            "reply",
            "you:",
        )
    private val timeStamp = Regex("""\b\d{1,2}:\d{2}\s?(?:[AaPp][Mm])?\b""")
    private val moneyRegex = Regex("""[$€£₹]\s?\d+[.,]\d{2}""")

    fun classify(text: String, entities: List<SmartEntity>): ScreenshotBucket {
        val lower = text.lowercase()
        if (lower.isBlank()) return ScreenshotBucket.OTHER
        val lines = text.lines().filter { it.isNotBlank() }

        var receipts = receiptWords.count { lower.contains(it) } + if (moneyRegex.containsMatchIn(text)) 2 else 0
        var tickets = ticketWords.count { lower.contains(it) }
        tickets +=
            entities.count {
                it.type in setOf(EntityType.OTP, EntityType.PROMO, EntityType.TRACKING, EntityType.WIFI)
            } * 2
        var chats = chatWords.count { lower.contains(it) } + (timeStamp.findAll(text).count() / 2)
        var links = entities.count { it.type == EntityType.URL } * 2
        val letters = text.filter { it.isLetter() }
        val upperRatio = if (letters.isEmpty()) 0f else letters.count { it.isUpperCase() }.toFloat() / letters.length
        var memes = 0
        if (lines.size in 1..4 && upperRatio > MEME_UPPER_RATIO && letters.length > MEME_MIN_LETTERS) memes += 4
        if (listOf("meme", "when you", "me:", "nobody:").any { lower.contains(it) }) memes += 3

        // A bare link screenshot should not outrank a receipt/ticket that merely contains a URL.
        if (receipts >= 3) links -= 1
        if (tickets >= 3) links -= 1
        receipts = receipts.coerceAtLeast(0)
        tickets = tickets.coerceAtLeast(0)
        chats = chats.coerceAtLeast(0)
        links = links.coerceAtLeast(0)

        val scored =
            listOf(
                ScreenshotBucket.RECEIPTS to receipts,
                ScreenshotBucket.CODES_TICKETS to tickets,
                ScreenshotBucket.CHATS to chats,
                ScreenshotBucket.LINKS to links,
                ScreenshotBucket.MEMES to memes,
            )
        val best = scored.maxByOrNull { it.second }
        return if (best == null || best.second < MIN_SCORE) ScreenshotBucket.OTHER else best.first
    }

    private const val MIN_SCORE = 2
    private const val MEME_UPPER_RATIO = 0.7f
    private const val MEME_MIN_LETTERS = 8
}
