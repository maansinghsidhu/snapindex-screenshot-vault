package io.appfactory.snapindex.platform

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.color.ColorProvider
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import io.appfactory.snapindex.MainActivity
import io.appfactory.snapindex.R
import io.appfactory.snapindex.SnapIndexApp
import io.appfactory.snapindex.data.pinned
import io.appfactory.snapindex.domain.EntityType
import io.appfactory.snapindex.domain.WifiCredentials

data class WidgetPin(val title: String, val bucket: String, val detail: String, val key: String)

/** Glance Home-Screen widget: the pinned boarding pass / QR / coupon as an index card + 1-tap search bar. */
class SnapIndexWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val pin =
            runCatching {
                val container = (context.applicationContext as SnapIndexApp).container
                container.repository.pinned()?.let { e ->
                    val firstLine = e.ocrText.lines().firstOrNull { it.isNotBlank() } ?: e.name
                    val chip =
                        e.smartEntities.firstOrNull { it.type != EntityType.URL }
                            ?: e.smartEntities.firstOrNull()
                    val chipDisplay =
                        chip?.let {
                            if (it.type == EntityType.WIFI) {
                                WifiCredentials.parse(it.value)?.ssid?.let { ssid ->
                                    context.getString(R.string.entity_wifi_join_format, ssid)
                                } ?: context.getString(R.string.entity_wifi_join)
                            } else {
                                it.display
                            }
                        }
                    WidgetPin(
                        title = firstLine.take(TITLE_MAX),
                        bucket = context.getString(e.bucketEnum.labelRes).uppercase(),
                        detail =
                        chip?.let {
                            context.getString(
                                R.string.widget_detail_format,
                                context.getString(it.type.labelRes),
                                chipDisplay.orEmpty(),
                            )
                        }.orEmpty(),
                        key = e.key,
                    )
                }
            }.getOrNull()
        val searchIntent =
            Intent(context, MainActivity::class.java).apply {
                action = MainActivity.ACTION_SEARCH
                data = Uri.parse("snapindex://search")
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                putExtra(MainActivity.EXTRA_OPEN_SEARCH, true)
            }
        val openIntent =
            Intent(context, MainActivity::class.java).apply {
                action = MainActivity.ACTION_FOCUS
                data = Uri.parse("snapindex://focus/${Uri.encode(pin?.key ?: "deck")}")
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                if (pin != null) putExtra(MainActivity.EXTRA_FOCUS_KEY, pin.key)
            }
        provideContent {
            GlanceTheme {
                IndexCardWidget(context, pin, searchIntent, openIntent)
            }
        }
    }

    private companion object {
        const val TITLE_MAX = 60
    }
}

private val Paper = Color(0xFFFAF8F4)
private val PaperDark = Color(0xFF1C1C20)
private val RuleLight = Color(0xFFE7E2D8)
private val RuleDark = Color(0xFF2E2E34)
private val Ink = Color(0xFF18181B)
private val InkDark = Color(0xFFF3F1EC)
private val Mint = Color(0xFF10B981)
private val Indigo = Color(0xFF4F46E5)

@androidx.compose.runtime.Composable
private fun IndexCardWidget(context: Context, pin: WidgetPin?, searchIntent: Intent, openIntent: Intent) {
    val ink = ColorProvider(day = Ink, night = InkDark)
    Column(
        modifier =
        GlanceModifier
            .fillMaxSize()
            .background(ColorProvider(day = Paper, night = PaperDark))
            .cornerRadius(20.dp)
            .padding(12.dp),
    ) {
        Column(
            modifier = GlanceModifier.fillMaxWidth().clickable(actionStartActivity(openIntent)),
        ) {
            Row(modifier = GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    if (pin != null) {
                        context.getString(R.string.widget_pinned_header_format, pin.bucket)
                    } else {
                        context.getString(R.string.widget_default_header)
                    },
                    style =
                    TextStyle(
                        color = ColorProvider(day = Indigo, night = Mint),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                    ),
                )
            }
            Spacer(GlanceModifier.height(3.dp))
            Text(
                pin?.title ?: context.getString(R.string.widget_empty_title),
                style = TextStyle(color = ink, fontSize = 15.sp, fontWeight = FontWeight.Medium),
                maxLines = 2,
            )
            if (!pin?.detail.isNullOrBlank()) {
                Spacer(GlanceModifier.height(4.dp))
                Box(
                    modifier =
                    GlanceModifier
                        .background(ColorProvider(day = Mint, night = Mint))
                        .cornerRadius(12.dp)
                        .padding(horizontal = 8.dp, vertical = 3.dp),
                ) {
                    Text(
                        pin!!.detail,
                        style =
                        TextStyle(
                            color = ColorProvider(day = Ink, night = Ink),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                        ),
                        maxLines = 1,
                    )
                }
            }
        }
        Spacer(GlanceModifier.height(8.dp))
        Box(
            modifier =
            GlanceModifier
                .fillMaxWidth()
                .height(48.dp)
                .background(ColorProvider(day = RuleLight, night = RuleDark))
                .cornerRadius(24.dp)
                .padding(horizontal = 12.dp)
                .clickable(actionStartActivity(searchIntent)),
            contentAlignment = Alignment.CenterStart,
        ) {
            Text(
                context.getString(R.string.widget_search_prompt),
                style = TextStyle(color = ink, fontSize = 13.sp),
            )
        }
    }
}

class SnapIndexWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = SnapIndexWidget()
}
