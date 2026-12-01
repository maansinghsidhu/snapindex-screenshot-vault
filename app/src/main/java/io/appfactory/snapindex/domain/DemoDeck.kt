package io.appfactory.snapindex.domain

import java.util.concurrent.TimeUnit

data class DemoShot(
    val key: String,
    val name: String,
    val text: String,
    val visualTags: List<String>,
    val ageDays: Int,
    val accent: Long,
)

/** Interactive Demo Screenshot Deck so both tiers are testable with zero storage permission. */
object DemoDeck {
    const val KEY_PREFIX = "demo:"

    val shots: List<DemoShot> =
        listOf(
            DemoShot(
                "demo:sushi",
                "Sakura Nigiri House.png",
                "Sakura Nigiri House\nOrder #5521  Dec 14, 2026 7:45 PM\n" +
                    "2x Salmon Nigiri  \$14.00\nSpicy Tuna Maki  \$12.50\n" +
                    "Miso Soup  \$6.00\nSubtotal  \$32.50\nTax  \$2.60\nTotal  \$35.10\n" +
                    "Thank you! www.sakuranigiri.example",
                listOf("warm", "food photo"),
                2,
                0xFFE8F5EE,
            ),
            DemoShot(
                "demo:sneakers",
                "Blue Pegasus order.png",
                "Order confirmed\nNike Pegasus 41 running shoes\nColor: Navy Blue  Size 10\nOrder total \$129.00\n" +
                    "Tracking 1Z999AA10123456784",
                listOf("blue", "product photo", "footwear"),
                4,
                0xFFE8EEFB,
            ),
            DemoShot(
                "demo:otp",
                "Acme verification.png",
                "Acme Bank\nYour verification code is 482913. It expires in 10 minutes. Do not share this code.",
                listOf("light"),
                9,
                0xFFFFF4D6,
            ),
            DemoShot(
                "demo:wifi",
                "Cafe Wi-Fi QR.png",
                "Cafe Mint guest network\nScan to join\nWIFI:T:WPA;S:CafeMint;P:latte2026;;",
                listOf("qr code", "dark"),
                1,
                0xFFE8F5EE,
            ),
            DemoShot(
                "demo:flight",
                "Boarding pass.png",
                "BOARDING PASS\nFlight SK 482  Gate B12  Seat 14A\n" +
                    "Departure 2026-12-20 06:35\nBooking ref QX7P2L\nPassenger: A. Rivera",
                listOf("qr code", "travel"),
                5,
                0xFFE9E8FB,
            ),
            DemoShot(
                "demo:promo",
                "Coupon.png",
                "Weekend sale! 25% off sitewide\nUse code SAVE25NOW at checkout\n" +
                    "Valid until Dec 31, 2026 11:59 PM\nhttps://shop.example/sale",
                listOf("coupon", "red"),
                3,
                0xFFFDE8E8,
            ),
            DemoShot(
                "demo:chat",
                "Chat with Sam.png",
                "Sam\nonline\nHey are we still on for tomorrow?\n10:42 AM\n" +
                    "You: Yes! 7pm at the cafe\n10:43 AM  delivered\n" +
                    "Sam: Call me +1 415 555 0132\n10:44 AM",
                listOf("chat bubbles", "dark"),
                6,
                0xFFEFEFEF,
            ),
            DemoShot(
                "demo:link",
                "Article link.png",
                "Why offline-first apps win\nhttps://blog.example.org/offline-first-wins\nShared from Browser",
                listOf("article"),
                8,
                0xFFE8EEFB,
            ),
            DemoShot(
                "demo:meme",
                "Monday meme.png",
                "ME: I'LL START EARLY\nTHE DEADLINE: LOL",
                listOf("funny", "meme"),
                12,
                0xFFFFF4D6,
            ),
            DemoShot(
                "demo:parking",
                "Garage ticket.png",
                "City Garage Level 3\nParking ticket P-88231 entered 08:15\nPay at exit. Valet not available.",
                listOf("parking", "car"),
                35,
                0xFFEFEFEF,
            ),
            DemoShot(
                "demo:tracking",
                "Parcel tracking.png",
                "Your parcel has shipped\nTracking number 9400111899223197428490\n" +
                    "Carrier: USPS  Delivery by Dec 18, 2026",
                listOf("parcel"),
                16,
                0xFFE8F5EE,
            ),
        )

    fun isDemo(key: String): Boolean = key.startsWith(KEY_PREFIX)

    fun takenAt(shot: DemoShot, now: Long): Long = now - TimeUnit.DAYS.toMillis(shot.ageDays.toLong())
}
