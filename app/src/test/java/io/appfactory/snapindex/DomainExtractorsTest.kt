package io.appfactory.snapindex

import io.appfactory.snapindex.domain.BucketClassifier
import io.appfactory.snapindex.domain.DemoDeck
import io.appfactory.snapindex.domain.EntityExtractor
import io.appfactory.snapindex.domain.EntityType
import io.appfactory.snapindex.domain.EventDateParser
import io.appfactory.snapindex.domain.PurgeAction
import io.appfactory.snapindex.domain.PurgeCandidate
import io.appfactory.snapindex.domain.PurgePolicy
import io.appfactory.snapindex.domain.PurgeRule
import io.appfactory.snapindex.domain.ReceiptData
import io.appfactory.snapindex.domain.ReceiptExtractor
import io.appfactory.snapindex.domain.ScreenshotBucket
import io.appfactory.snapindex.domain.SemanticEmbedder
import io.appfactory.snapindex.domain.SmartEntity
import io.appfactory.snapindex.domain.VisualConcepts
import io.appfactory.snapindex.domain.WifiCredentials
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal
import java.time.LocalDate
import java.time.LocalDateTime
import java.util.concurrent.TimeUnit

class EntityAndDateExtractorTest {
    @Test
    fun otpAndPromo_extractsLeadingTrailingAndFiltersStopWords() {
        val text =
            """
            Your verification code is 482913.
            739201 is your backup pin and 654321 is the code.
            Use code SAVE25NOW or Promo code: FLASH50.
            Use code HERE, Promo code: THAT, Code: THIS, Code: YOUR, Code: FROM,
            Code: WITH, Code: NONE, Code: NULL, Code: HTTP, Use code SALE.
            """.trimIndent()

        val entities = EntityExtractor.extract(text)
        val otps = entities.filter { it.type == EntityType.OTP }.map { it.value }
        val promos = entities.filter { it.type == EntityType.PROMO }.map { it.value }

        assertEquals(listOf("482913", "739201", "654321"), otps)
        assertEquals(listOf("SAVE25NOW", "FLASH50"), promos)
    }

    @Test
    fun trackingAndWifi_extractsUpsPostalKeywordAndEscapedCredentials() {
        val text =
            """
            UPS 1Z999AA10123456784
            Postal EA123456789US
            Tracking number 9400111899223197428490
            WIFI:T:WPA;S:Cafe\;Mint\:2;P:p\;ass\:word;;
            """.trimIndent()

        val entities = EntityExtractor.extract(text)
        val tracking = entities.filter { it.type == EntityType.TRACKING }.map { it.value }
        val wifi = entities.first { it.type == EntityType.WIFI }

        assertEquals(listOf("1Z999AA10123456784", "EA123456789US", "9400111899223197428490"), tracking)
        assertEquals(
            WifiCredentials("Cafe;Mint:2", "p;ass:word", "WPA"),
            WifiCredentials.parse(wifi.value),
        )
        assertEquals(WifiCredentials("OpenGuest", "", "NOPASS"), WifiCredentials.parse("WIFI:S:OpenGuest;;"))
        assertNull(WifiCredentials.parse("https://example.org"))
        assertNull(WifiCredentials.parse("WIFI:T:WPA;S: ;;"))
    }

    @Test
    fun urlsPhonesAndEmails_trimsTrailingPunctuationAndFormats() {
        val text =
            """
            Docs: (https://example.org/path?q=1), www.sakuranigiri.example!
            Also see https://a.co/x:.
            Call +1 415 555 0132, +44 20 7946 0958, or (415) 555-0199.
            Contact support@sakura-nigiri.example.
            """.trimIndent()

        val entities = EntityExtractor.extract(text)
        assertEquals(
            listOf("https://example.org/path?q=1", "www.sakuranigiri.example", "https://a.co/x"),
            entities.filter { it.type == EntityType.URL }.map { it.value },
        )
        assertEquals(
            listOf("+1 415 555 0132", "+44 20 7946 0958", "(415) 555-0199"),
            entities.filter { it.type == EntityType.PHONE }.map { it.value },
        )
        assertEquals(
            listOf("support@sakura-nigiri.example"),
            entities.filter { it.type == EntityType.EMAIL }.map { it.value },
        )
    }

    @Test
    fun eventDateParser_parsesFormatsAndRejectsInvalidLeapDay() {
        assertEquals(LocalDateTime.of(2026, 12, 14, 19, 45), EventDateParser.parseLocal("Dec 14, 2026 7:45 PM"))
        assertEquals(LocalDateTime.of(2026, 12, 20, 9, 30), EventDateParser.parseLocal("20 Dec 2026 09:30"))
        assertEquals(LocalDateTime.of(2026, 12, 20, 6, 35), EventDateParser.parseLocal("2026-12-20 06:35"))
        assertEquals(LocalDateTime.of(2026, 12, 25, 9, 0), EventDateParser.parseLocal("25/12/2026"))
        assertEquals(LocalDateTime.of(2026, 12, 25, 0, 15), EventDateParser.parseLocal("12/25/2026 12:15 AM"))
        assertEquals(LocalDateTime.of(2026, 12, 25, 12, 15), EventDateParser.parseLocal("12/25/2026 12:15 PM"))

        assertEquals(LocalDateTime.of(2024, 2, 29, 9, 0), EventDateParser.parseLocal("Feb 29, 2024"))
        assertNull(EventDateParser.parseLocal("Feb 29, 2025"))
        assertNull(EventDateParser.parseLocal("2025-02-29"))
        assertTrue(EventDateParser.findAll("Invalid Feb 29, 2025 valid 2024-02-29").size == 1)
        assertEquals(
            LocalDateTime.of(2026, 12, 14, 19, 45),
            EventDateParser.parseLocal("Invalid Feb 29, 2025 then Dec 14, 2026 7:45 PM"),
        )
    }

    @Test
    fun smartEntity_encodeDecodeHandlesDelimitersColonsNewlinesAndLegacyFormat() {
        val entities =
            listOf(
                SmartEntity(EntityType.PROMO, "A\u001EB\u001FC:D\nE"),
                SmartEntity(EntityType.WIFI, "WIFI:T:WPA;S:My:Net;P:1:2\n3;;"),
                SmartEntity(EntityType.URL, "https://example.org:8443/a\u001Fb"),
            )
        assertEquals(entities, SmartEntity.decode(SmartEntity.encode(entities)))
        assertEquals(emptyList<SmartEntity>(), SmartEntity.decode(""))

        val legacy = "OTP\u001F482913\u001EPROMO\u001FSAVE25:NOW\nVIP"
        assertEquals(
            listOf(
                SmartEntity(EntityType.OTP, "482913"),
                SmartEntity(EntityType.PROMO, "SAVE25:NOW\nVIP"),
            ),
            SmartEntity.decode(legacy),
        )
    }
}

class BucketAndReceiptExtractorTest {
    @Test
    fun bucketClassifier_classifiesAllBucketsAndKeepsReceiptOverUrl() {
        val receiptWithUrl =
            """
            Sakura Nigiri House
            Subtotal $32.50
            Tax $2.60
            Total $35.10
            https://www.sakuranigiri.example
            """.trimIndent()
        assertEquals(
            ScreenshotBucket.RECEIPTS,
            BucketClassifier.classify(receiptWithUrl, EntityExtractor.extract(receiptWithUrl)),
        )
        assertEquals(
            ScreenshotBucket.CODES_TICKETS,
            BucketClassifier.classify("Gate B12 Seat 14A Boarding pass", emptyList()),
        )
        assertEquals(
            ScreenshotBucket.CHATS,
            BucketClassifier.classify("Sam\nonline\n10:42 AM\nYou: on my way\n10:43 AM\ndelivered", emptyList()),
        )
        val linkText = "Great read https://blog.example.org/post"
        assertEquals(ScreenshotBucket.LINKS, BucketClassifier.classify(linkText, EntityExtractor.extract(linkText)))
        assertEquals(ScreenshotBucket.MEMES, BucketClassifier.classify("WHEN YOU SHIP ON FRIDAY\nNOBODY:", emptyList()))
        assertEquals(ScreenshotBucket.OTHER, BucketClassifier.classify("Plain note with no hints", emptyList()))
    }

    @Test
    fun receiptExtractor_parsesCurrenciesAndSkipsGenericMerchantWords() {
        val gbpText =
            """
            Receipt
            Invoice #441
            Thank you
            Camden Coffee Roasters
            2026-10-05
            Subtotal £10.00
            GST £2.00
            Balance due £12.00
            """.trimIndent()
        val gbp = ReceiptExtractor.extract("gbp", gbpText)
        assertNotNull(gbp)
        assertEquals("Camden Coffee Roasters", gbp!!.merchant)
        assertEquals("GBP", gbp.currency)
        assertEquals(BigDecimal("10.00"), gbp.subtotal)
        assertEquals(BigDecimal("2.00"), gbp.tax)
        assertEquals(BigDecimal("12.00"), gbp.total)
        assertEquals(LocalDate.of(2026, 10, 5), gbp.date)

        val inrText = "Chai Point\nSubtotal ₹180.00\nGST ₹9.00\nTotal ₹189.00"
        val inr = ReceiptExtractor.extract("inr", inrText)
        assertNotNull(inr)
        assertEquals("INR", inr!!.currency)
        assertEquals(BigDecimal("189.00"), inr.total)

        val eurText = "Bistro Lumiere\nSubtotal €20.00\nVAT €4.00\nAmount due €24.00"
        assertEquals("EUR", ReceiptExtractor.extract("eur", eurText)!!.currency)

        val usdText = "Corner Deli\nTotal $9.50"
        assertEquals("USD", ReceiptExtractor.extract("usd", usdText)!!.currency)
    }

    @Test
    fun receiptExtractor_exportsCsvAndMarkdownWithEscapingAndSum() {
        val receipts =
            listOf(
                ReceiptData("k1", "Cafe, \"Mint\"", LocalDate.of(2026, 12, 1), null, null, BigDecimal("11.25"), "USD"),
                ReceiptData("k2", "A | B", null, BigDecimal("8.00"), BigDecimal("0.75"), BigDecimal("8.75"), "EUR"),
            )

        val csvLines = ReceiptExtractor.toCsv(receipts).trimEnd().lines()
        assertEquals("merchant,date,subtotal,tax,total,currency", csvLines[0])
        assertEquals("\"Cafe, \"\"Mint\"\"\",2026-12-01,,,11.25,USD", csvLines[1])
        assertEquals("A | B,,8.00,0.75,8.75,EUR", csvLines[2])

        val md = ReceiptExtractor.toMarkdown(receipts)
        assertTrue(md.contains("| Cafe, \"Mint\" | 2026-12-01 |  |  | 11.25 | USD |"))
        assertTrue(md.contains("| A \\| B |  | 8.00 | 0.75 | 8.75 | EUR |"))
        assertTrue(md.contains("**Total spend:** 20.00 across 2 receipt(s) (USD 11.25, EUR 8.75)"))
    }

    @Test
    fun receiptExtractor_toCsvEscapesCarriageReturnAndToMarkdownSplitsMixedCurrency() {
        val receipts =
            listOf(
                ReceiptData("k1", "Line1\rLine2", null, null, null, BigDecimal("10.00"), "USD"),
                ReceiptData("k2", "Bistro", null, null, null, BigDecimal("5.50"), "EUR"),
            )

        val csv = ReceiptExtractor.toCsv(receipts)
        val csvRows = csv.trimEnd('\n').split('\n')
        assertEquals(3, csvRows.size)
        assertEquals("\"Line1\rLine2\",,,,10.00,USD", csvRows[1])

        val md = ReceiptExtractor.toMarkdown(receipts)
        assertTrue(md.contains("**Total spend:** 15.50 across 2 receipt(s) (USD 10.00, EUR 5.50)"))
    }
}

class PurgeSemanticAndVisualTest {
    @Test
    fun purgePolicy_respectsOffPinnedVaultedAndCountActions() {
        val now = TimeUnit.DAYS.toMillis(100)
        val otp = listOf(SmartEntity(EntityType.OTP, "482913"))
        val toArchive =
            PurgeCandidate("archive-me", now - TimeUnit.DAYS.toMillis(8), "code 482913", otp, false, false, false, 0L)
        val toDelete =
            PurgeCandidate(
                "delete-me",
                now - TimeUnit.DAYS.toMillis(20),
                "code 482913",
                otp,
                false,
                false,
                true,
                now - TimeUnit.DAYS.toMillis(8),
            )
        val pinned = toArchive.copy(key = "pinned", pinned = true)
        val vaulted = toArchive.copy(key = "vaulted", vaulted = true)
        val all = listOf(toArchive, toDelete, pinned, vaulted)

        assertEquals(0 to 0, PurgePolicy.countActions(all, PurgeRule.OFF, now))
        assertEquals(PurgeAction.KEEP, PurgePolicy.decide(pinned, PurgeRule.DAYS_7, now))
        assertEquals(PurgeAction.KEEP, PurgePolicy.decide(vaulted, PurgeRule.DAYS_7, now))
        assertEquals(1 to 1, PurgePolicy.countActions(all, PurgeRule.DAYS_7, now))
    }

    @Test
    fun purgePolicy_archivesAndDeletesAtBoundary() {
        val now = TimeUnit.DAYS.toMillis(50)
        val tracking = listOf(SmartEntity(EntityType.TRACKING, "1Z999AA10123456784"))
        val justDue =
            PurgeCandidate("due", now - TimeUnit.DAYS.toMillis(7), "tracking", tracking, false, false, false, 0L)
        val notDue =
            PurgeCandidate("fresh", now - TimeUnit.DAYS.toMillis(6), "tracking", tracking, false, false, false, 0L)

        assertEquals(PurgeAction.ARCHIVE, PurgePolicy.decide(justDue, PurgeRule.DAYS_7, now))
        assertEquals(PurgeAction.KEEP, PurgePolicy.decide(notDue, PurgeRule.DAYS_7, now))
        val archivedDue = justDue.copy(archived = true, archivedAt = now - TimeUnit.DAYS.toMillis(7))
        assertEquals(PurgeAction.DELETE_INDEX_ENTRY, PurgePolicy.decide(archivedDue, PurgeRule.DAYS_7, now))
    }

    @Test
    fun semanticEmbedder_matchesSneakersAndSushiAndExplainsReasons() {
        val vectors = DemoDeck.shots.associate { it.key to SemanticEmbedder.embed(it.text, it.visualTags) }
        val sneakers = DemoDeck.shots.first { it.key == "demo:sneakers" }
        val sushi = DemoDeck.shots.first { it.key == "demo:sushi" }

        val sneakerQuery = SemanticEmbedder.embed("blue sneakers")
        val sushiQuery = SemanticEmbedder.embed("sushi receipt")
        val sneakerTop = vectors.maxBy { (_, vec) -> SemanticEmbedder.cosine(sneakerQuery, vec) }.key
        val sushiTop = vectors.maxBy { (_, vec) -> SemanticEmbedder.cosine(sushiQuery, vec) }.key

        assertEquals("demo:sneakers", sneakerTop)
        assertEquals("demo:sushi", sushiTop)

        val reasons = SemanticEmbedder.explainMatch("blue sneakers", sneakers.text, sneakers.visualTags)
        assertTrue(reasons.contains("Footwear"))
        assertTrue(reasons.contains("Blue hue"))
        val sushiReasons = SemanticEmbedder.explainMatch("sushi receipt", sushi.text, sushi.visualTags)
        assertTrue(sushiReasons.contains("Japanese food"))
        assertTrue(sushiReasons.contains("Receipt"))
    }

    @Test
    fun semanticEmbedder_encodeDecodeRoundTripAndInvalidInput() {
        val vec = SemanticEmbedder.embed("Nike Pegasus Navy Blue", listOf("blue", "footwear"))
        val decoded = SemanticEmbedder.decode(SemanticEmbedder.encode(vec))

        assertNotNull(decoded)
        assertEquals(SemanticEmbedder.DIM, decoded!!.size)
        assertTrue(SemanticEmbedder.cosine(vec, decoded) > 0.999f)
        assertNull(SemanticEmbedder.decode(""))
        assertNull(SemanticEmbedder.decode("1.0,2.0"))
    }

    @Test
    fun visualConcepts_fromPixelsDetectsLuminanceHuesAndPhotoTag() {
        assertTrue(VisualConcepts.fromPixels(intArrayOf()).isEmpty())

        val darkPixels = IntArray(16) { 0xFF101010.toInt() }
        assertEquals(listOf("dark"), VisualConcepts.fromPixels(darkPixels))

        val bluePixels = IntArray(16) { 0xFFA08CFF.toInt() }
        val blueTags = VisualConcepts.fromPixels(bluePixels)
        assertTrue("Expected light in $blueTags", "light" in blueTags)
        assertTrue("Expected blue in $blueTags", "blue" in blueTags)

        val redPixels = IntArray(16) { 0xFFFF8080.toInt() }
        val redTags = VisualConcepts.fromPixels(redPixels)
        assertTrue("Expected light in $redTags", "light" in redTags)
        assertTrue("Expected red in $redTags", "red" in redTags)

        val photoPixels =
            IntArray(512) { i ->
                val r = ((i / 64) % 8) * 32
                val g = ((i / 8) % 8) * 32
                val b = (i % 8) * 32
                (0xFF shl 24) or (r shl 16) or (g shl 8) or b
            }
        assertTrue("photo" in VisualConcepts.fromPixels(photoPixels))
    }
}
