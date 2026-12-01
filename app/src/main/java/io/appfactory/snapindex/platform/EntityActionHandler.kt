package io.appfactory.snapindex.platform

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.net.wifi.WifiNetworkSuggestion
import android.os.Build
import android.os.PersistableBundle
import android.provider.CalendarContract
import android.provider.Settings
import io.appfactory.snapindex.domain.EntityType
import io.appfactory.snapindex.domain.EventDateParser
import io.appfactory.snapindex.domain.SmartEntity
import io.appfactory.snapindex.domain.WifiCredentials

/** Executes a 1-tap smart-entity action and returns a short confirmation message for the UI. */
interface EntityActionHandler {
    fun perform(entity: SmartEntity): String
}

class AndroidEntityActionHandler(private val context: Context) : EntityActionHandler {
    override fun perform(entity: SmartEntity): String = when (entity.type) {
        EntityType.OTP, EntityType.PROMO, EntityType.TRACKING -> copy(entity)
        EntityType.WIFI -> joinWifi(entity)
        EntityType.URL -> launch(Intent(Intent.ACTION_VIEW, Uri.parse(normalizeUrl(entity.value))), "Opening link")
        EntityType.PHONE ->
            launch(
                Intent(Intent.ACTION_DIAL, Uri.parse("tel:${entity.value.filter { it.isDigit() || it == '+' }}")),
                "Dialer ready",
            )
        EntityType.EMAIL ->
            launch(Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:${entity.value}")), "Composing e-mail")
        EntityType.DATE -> addEvent(entity)
    }

    private fun copy(entity: SmartEntity): String {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        val clip = ClipData.newPlainText(entity.type.label, entity.value)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && entity.type == EntityType.OTP) {
            clip.description.extras =
                PersistableBundle().apply {
                    putBoolean("android.content.extra.IS_SENSITIVE", true)
                }
        }
        return runCatching {
            clipboard.setPrimaryClip(clip)
            "Copied ${entity.type.label} ${entity.value}"
        }.getOrElse {
            "Text is too large for the clipboard"
        }
    }

    private fun joinWifi(entity: SmartEntity): String {
        val creds = WifiCredentials.parse(entity.value) ?: return "Unreadable Wi-Fi code"
        val intent = buildWifiSuggestionIntent(creds)
        return when {
            intent != null -> launch(intent, "Joining ${creds.ssid}")
            creds.password.isNotEmpty() -> {
                copy(SmartEntity(EntityType.PROMO, creds.password))
                "Password for ${creds.ssid} copied — pick it in Wi-Fi settings"
            }
            else -> {
                copy(SmartEntity(EntityType.PROMO, creds.ssid))
                "Network ${creds.ssid} copied"
            }
        }
    }

    private fun buildWifiSuggestionIntent(creds: WifiCredentials): Intent? {
        val ssidBytes = creds.ssid.toByteArray(Charsets.UTF_8).size
        val validSsid = ssidBytes in 1..MAX_SSID_BYTES
        val validPass =
            creds.password.isEmpty() ||
                (creds.password.length in WPA2_PASS_RANGE && creds.password.all { it.code in ASCII_PRINTABLE })
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R || !validSsid || !validPass) return null
        return runCatching {
            val builder = WifiNetworkSuggestion.Builder().setSsid(creds.ssid)
            if (creds.password.isNotEmpty()) builder.setWpa2Passphrase(creds.password)
            Intent(Settings.ACTION_WIFI_ADD_NETWORKS).putParcelableArrayListExtra(
                Settings.EXTRA_WIFI_NETWORK_LIST,
                arrayListOf(builder.build()),
            )
        }.getOrNull()
    }

    private fun addEvent(entity: SmartEntity): String {
        val begin = EventDateParser.parse(entity.value) ?: return "Unreadable date"
        val intent =
            Intent(Intent.ACTION_INSERT)
                .setData(CalendarContract.Events.CONTENT_URI)
                .putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, begin)
                .putExtra(CalendarContract.Events.TITLE, "From screenshot")
        return launch(intent, "Adding to calendar")
    }

    private fun launch(intent: Intent, success: String): String = runCatching {
        context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        success
    }.getOrElse {
        "No app can handle this action"
    }

    private fun normalizeUrl(raw: String): String =
        if (raw.startsWith("http", ignoreCase = true)) raw else "https://$raw"

    private companion object {
        const val MAX_SSID_BYTES = 32
        val WPA2_PASS_RANGE = 8..63
        val ASCII_PRINTABLE = 32..126
    }
}

/** Test / preview handler that records the last entity instead of touching the system. */
class RecordingEntityActionHandler : EntityActionHandler {
    val performed = mutableListOf<SmartEntity>()

    override fun perform(entity: SmartEntity): String {
        performed += entity
        return "Copied ${entity.type.label} ${entity.value}"
    }
}
