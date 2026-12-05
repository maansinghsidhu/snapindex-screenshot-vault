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
import io.appfactory.snapindex.domain.SnapBackupCard
import io.appfactory.snapindex.domain.SnapBackupCodec
import io.appfactory.snapindex.domain.WifiCredentials
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal
import java.time.LocalDate
import java.time.ZoneOffset
import java.util.concurrent.TimeUnit

class DomainLogicTest {
    @Test
    fun entityExtractor_extractsOtpPromoAndTracking() {
        val text =
            """
            Your verification code is 482913.
            739201 is your backup pin.
            Use code SAVE25NOW at checkout (promo 1234 ignored).
            UPS tracking 1Z999AA10123456784 and postal EA123456789US.
            Tracking number 9400111899223197428490
            """.trimIndent()

        val entities = EntityExtractor.extract(text)
        val byType = entities.groupBy { it.type }.mapValues { (_, list) -> list.map { it.value } }

        assertEquals(listOf("482913", "739201"), byType[EntityType.OTP])
        assertEquals(listOf("SAVE25NOW"), byType[EntityType.PROMO])
        assertEquals(
            listOf("1Z999AA10123456784", "EA123456789US", "9400111899223197428490"),
            byType[EntityType.TRACKING],
        )
    }

    @Test
    fun entityExtractor_extractsWifiUrlPhoneEmailAndEventDate() {
        val text =
            """
            WIFI:T:WPA;S:CafeMint;P:latte2026;;
            More info at https://blog.example.org/offline-first-wins.
            Mirror: www.sakuranigiri.example!
            Call +1 415 555 0132 or (415) 555-0199
            Email support@sakura-nigiri.example
            Meeting on Dec 14, 2026 7:45 PM and 2026-12-20 06:35
            """.trimIndent()

        val entities = EntityExtractor.extract(text)
        val byType = entities.groupBy { it.type }.mapValues { (_, list) -> list.map { it.value } }

        assertEquals(listOf("WIFI:T:WPA;S:CafeMint;P:latte2026;;"), byType[EntityType.WIFI])
        val wifiEntity = entities.first { it.type == EntityType.WIFI }
        assertEquals("Join CafeMint", wifiEntity.display)
        assertEquals(
            WifiCredentials("CafeMint", "latte2026", "WPA"),
            WifiCredentials.parse(wifiEntity.value),
        )

        assertEquals(
            listOf("https://blog.example.org/offline-first-wins", "www.sakuranigiri.example"),
            byType[EntityType.URL],
        )
        assertEquals(listOf("+1 415 555 0132", "(415) 555-0199"), byType[EntityType.PHONE])
        assertEquals(listOf("support@sakura-nigiri.example"), byType[EntityType.EMAIL])
        assertEquals(listOf("Dec 14, 2026 7:45 PM", "2026-12-20 06:35"), byType[EntityType.DATE])
    }

    @Test
    fun entityExtractor_handlesBlankDuplicatesAndDateParserEdgeCases() {
        assertTrue(EntityExtractor.extract("   \n\t ").isEmpty())

        val duplicateText = "Use https://example.org and again https://example.org"
        val extracted = EntityExtractor.extract(duplicateText)
        assertEquals(1, extracted.count { it.type == EntityType.URL })

        assertNotNull(EventDateParser.parse("20 Dec 2026 09:30", ZoneOffset.UTC))
        assertNotNull(EventDateParser.parse("25/12/2026", ZoneOffset.UTC))
        assertNull(EventDateParser.parse("not a date"))
    }

    @Test
    fun bucketClassifier_classifiesAllBuckets() {
        val cases =
            listOf(
                "demo:sushi" to ScreenshotBucket.RECEIPTS,
                "demo:otp" to ScreenshotBucket.CODES_TICKETS,
                "demo:wifi" to ScreenshotBucket.CODES_TICKETS,
                "demo:flight" to ScreenshotBucket.CODES_TICKETS,
                "demo:promo" to ScreenshotBucket.CODES_TICKETS,
                "demo:tracking" to ScreenshotBucket.CODES_TICKETS,
                "demo:chat" to ScreenshotBucket.CHATS,
                "demo:link" to ScreenshotBucket.LINKS,
                "demo:meme" to ScreenshotBucket.MEMES,
            )

        cases.forEach { (key, expected) ->
            val shot = DemoDeck.shots.first { it.key == key }
            val entities = EntityExtractor.extract(shot.text)
            assertEquals("Bucket mismatch for $key", expected, BucketClassifier.classify(shot.text, entities))
        }

        assertEquals(ScreenshotBucket.OTHER, BucketClassifier.classify("   ", emptyList()))
        assertEquals(ScreenshotBucket.OTHER, BucketClassifier.classify("Random note without signals", emptyList()))
    }

    @Test
    fun semanticEmbedder_matchesBlueSneakersAndSushiReceipt() {
        val vectors =
            DemoDeck.shots.associate { shot ->
                shot.key to SemanticEmbedder.embed(shot.text, shot.visualTags)
            }

        val sneakersQuery = SemanticEmbedder.embed("blue sneakers")
        val sneakersScore = SemanticEmbedder.cosine(sneakersQuery, vectors.getValue("demo:sneakers"))
        val topSneakersMatch = vectors.maxBy { (_, vec) -> SemanticEmbedder.cosine(sneakersQuery, vec) }.key
        assertTrue(
            "Expected sneakers score >= threshold, was $sneakersScore",
            sneakersScore >= SemanticEmbedder.MATCH_THRESHOLD,
        )
        assertEquals("demo:sneakers", topSneakersMatch)

        val sushiQuery = SemanticEmbedder.embed("sushi receipt")
        val sushiScore = SemanticEmbedder.cosine(sushiQuery, vectors.getValue("demo:sushi"))
        val topSushiMatch = vectors.maxBy { (_, vec) -> SemanticEmbedder.cosine(sushiQuery, vec) }.key
        assertTrue(
            "Expected sushi score >= threshold, was $sushiScore",
            sushiScore >= SemanticEmbedder.MATCH_THRESHOLD,
        )
        assertEquals("demo:sushi", topSushiMatch)
    }

    @Test
    fun semanticEmbedder_encodeDecodeRoundTripAndInvalidInput() {
        val original = SemanticEmbedder.embed("blue sneakers", listOf("footwear"))
        val encoded = SemanticEmbedder.encode(original)
        val decoded = SemanticEmbedder.decode(encoded)

        assertNotNull(decoded)
        assertEquals(SemanticEmbedder.DIM, decoded!!.size)
        assertTrue(SemanticEmbedder.cosine(original, decoded) > 0.999f)
        assertNull(SemanticEmbedder.decode(""))
        assertNull(SemanticEmbedder.decode("0.1,0.2,0.3"))
    }

    @Test
    fun receiptExtractor_extractsFieldsCurrenciesAndHandlesNonReceipts() {
        val sushi = DemoDeck.shots.first { it.key == "demo:sushi" }
        val parsedSushi = ReceiptExtractor.extract(sushi.key, sushi.text)

        assertNotNull(parsedSushi)
        assertEquals("Sakura Nigiri House", parsedSushi!!.merchant)
        assertEquals(LocalDate.of(2026, 12, 14), parsedSushi.date)
        assertEquals(BigDecimal("32.50"), parsedSushi.subtotal)
        assertEquals(BigDecimal("2.60"), parsedSushi.tax)
        assertEquals(BigDecimal("35.10"), parsedSushi.total)
        assertEquals("USD", parsedSushi.currency)

        val euroReceipt =
            """
            Receipt
            Bistro Lumiere
            2026-11-02
            Subtotal €1,200.00
            VAT €240.00
            Amount due €1,440.00
            """.trimIndent()
        val parsedEuro = ReceiptExtractor.extract("euro", euroReceipt)
        assertNotNull(parsedEuro)
        assertEquals("Bistro Lumiere", parsedEuro!!.merchant)
        assertEquals(LocalDate.of(2026, 11, 2), parsedEuro.date)
        assertEquals(BigDecimal("1200.00"), parsedEuro.subtotal)
        assertEquals(BigDecimal("240.00"), parsedEuro.tax)
        assertEquals(BigDecimal("1440.00"), parsedEuro.total)
        assertEquals("EUR", parsedEuro.currency)

        assertNull(ReceiptExtractor.extract("empty", "   "))
        assertNull(ReceiptExtractor.extract("not-receipt", "Just a chat message\n10:42 AM"))
    }

    @Test
    fun receiptExtractor_exportsCsvAndMarkdown() {
        val receipts =
            listOf(
                ReceiptData(
                    sourceKey = "r1",
                    merchant = "Cafe, \"Mint\"",
                    date = LocalDate.of(2026, 12, 1),
                    subtotal = BigDecimal("10.00"),
                    tax = BigDecimal("0.80"),
                    total = BigDecimal("10.80"),
                    currency = "USD",
                ),
                ReceiptData(
                    sourceKey = "r2",
                    merchant = "Sushi | Bar",
                    date = null,
                    subtotal = null,
                    tax = null,
                    total = BigDecimal("24.20"),
                    currency = "GBP",
                ),
            )

        val csv = ReceiptExtractor.toCsv(receipts)
        val csvLines = csv.trimEnd().lines()
        assertEquals("merchant,date,subtotal,tax,total,currency", csvLines[0])
        assertEquals("\"Cafe, \"\"Mint\"\"\",2026-12-01,10.00,0.80,10.80,USD", csvLines[1])
        assertEquals("Sushi | Bar,,,,24.20,GBP", csvLines[2])

        val md = ReceiptExtractor.toMarkdown(receipts)
        assertTrue(md.contains("| Cafe, \"Mint\" | 2026-12-01 | 10.00 | 0.80 | 10.80 | USD |"))
        assertTrue(md.contains("| Sushi \\| Bar |  |  |  | 24.20 | GBP |"))
        assertTrue(md.contains("**Total spend:** 35.00 across 2 receipt(s)"))
    }

    @Test
    fun purgePolicy_archivesAndDeletesTransientItemsWhileProtectingPinnedAndVaulted() {
        val now = TimeUnit.DAYS.toMillis(100)
        val otpEntities = listOf(SmartEntity(EntityType.OTP, "482913"))

        val oldTransient =
            PurgeCandidate(
                key = "otp-old",
                takenAt = now - TimeUnit.DAYS.toMillis(8),
                text = "Your verification code is 482913",
                entities = otpEntities,
                pinned = false,
                vaulted = false,
                archived = false,
                archivedAt = 0L,
            )
        assertEquals(PurgeAction.KEEP, PurgePolicy.decide(oldTransient, PurgeRule.OFF, now))
        assertEquals(PurgeAction.ARCHIVE, PurgePolicy.decide(oldTransient, PurgeRule.DAYS_7, now))
        assertEquals(PurgeAction.KEEP, PurgePolicy.decide(oldTransient, PurgeRule.DAYS_30, now))

        val pinnedTransient = oldTransient.copy(pinned = true)
        val vaultedTransient = oldTransient.copy(vaulted = true)
        assertEquals(PurgeAction.KEEP, PurgePolicy.decide(pinnedTransient, PurgeRule.DAYS_7, now))
        assertEquals(PurgeAction.KEEP, PurgePolicy.decide(vaultedTransient, PurgeRule.DAYS_7, now))

        val archivedOld7 =
            oldTransient.copy(
                archived = true,
                archivedAt = now - TimeUnit.DAYS.toMillis(7),
            )
        assertEquals(PurgeAction.DELETE_INDEX_ENTRY, PurgePolicy.decide(archivedOld7, PurgeRule.DAYS_7, now))
        assertEquals(PurgeAction.KEEP, PurgePolicy.decide(archivedOld7, PurgeRule.DAYS_30, now))

        val archivedOld30 =
            oldTransient.copy(
                archived = true,
                archivedAt = now - TimeUnit.DAYS.toMillis(30),
            )
        assertEquals(PurgeAction.DELETE_INDEX_ENTRY, PurgePolicy.decide(archivedOld30, PurgeRule.DAYS_30, now))

        val nonTransientOld =
            PurgeCandidate(
                key = "receipt",
                takenAt = now - TimeUnit.DAYS.toMillis(60),
                text = "Sakura Nigiri House Total $35.10",
                entities = emptyList(),
                pinned = false,
                vaulted = false,
                archived = false,
                archivedAt = 0L,
            )
        assertFalse(PurgePolicy.isTransient(nonTransientOld.text, nonTransientOld.entities))
        assertEquals(PurgeAction.KEEP, PurgePolicy.decide(nonTransientOld, PurgeRule.DAYS_7, now))
    }

    @Test
    fun backupCodec_encodeBounded_truncatesOversizedOcrTextInsteadOfDroppingAllCards() {
        val hugeOcr = "A".repeat(600_000)
        val cards =
            listOf(
                SnapBackupCard(
                    key = "c1",
                    name = "Huge OCR",
                    takenAt = 100L,
                    indexedAt = 100L,
                    ocrText = hugeOcr,
                    bucket = ScreenshotBucket.CHATS.name,
                ),
                SnapBackupCard(
                    key = "c2",
                    name = "Normal",
                    takenAt = 90L,
                    indexedAt = 90L,
                    ocrText = "Coffee $4.50",
                    bucket = ScreenshotBucket.RECEIPTS.name,
                ),
            )
        val encoded = SnapBackupCodec.encodeBounded(cards, exportedAtMs = 200L, maxBytes = 480_000)
        val decoded = SnapBackupCodec.decode(encoded)
        assertEquals(2, decoded.cards.size)
        assertTrue(decoded.cards.first().ocrText.length <= 8_000)
    }
}
