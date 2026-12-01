package io.appfactory.snapindex.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

private val LightColors =
    lightColorScheme(
        primary = ElectricIndigo,
        onPrimary = CardWhite,
        primaryContainer = IndigoTintLight,
        onPrimaryContainer = DeepInk,
        secondary = HighlighterMint,
        onSecondary = DeepInk,
        secondaryContainer = MintTintLight,
        onSecondaryContainer = DeepInk,
        tertiary = MintDeep,
        background = Newsprint,
        onBackground = DeepInk,
        surface = Newsprint,
        onSurface = DeepInk,
        surfaceVariant = RuleLine,
        onSurfaceVariant = MutedInk,
        surfaceContainer = CardWhite,
        surfaceContainerHigh = CardWhite,
        outline = MutedInk,
        outlineVariant = RuleLine,
    )

private val DarkColors =
    darkColorScheme(
        primary = IndigoSoft,
        onPrimary = DeepInk,
        primaryContainer = IndigoTintDark,
        onPrimaryContainer = PressInk,
        secondary = HighlighterMint,
        onSecondary = DeepInk,
        secondaryContainer = MintTintDark,
        onSecondaryContainer = PressInk,
        tertiary = HighlighterMint,
        background = PressRoom,
        onBackground = PressInk,
        surface = PressRoom,
        onSurface = PressInk,
        surfaceVariant = PressRule,
        onSurfaceVariant = PressMuted,
        surfaceContainer = PressCard,
        surfaceContainerHigh = PressCard,
        outline = PressMuted,
        outlineVariant = PressRule,
    )

private val SnapShapes =
    Shapes(
        small = RoundedCornerShape(6.dp),
        medium = RoundedCornerShape(10.dp),
        large = RoundedCornerShape(14.dp),
        extraLarge = RoundedCornerShape(24.dp),
    )

@Composable
fun SnapIndexTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    paperTint: Boolean = false,
    content: @Composable () -> Unit,
) {
    val base = if (darkTheme) DarkColors else LightColors
    val scheme =
        if (paperTint && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val dyn =
                if (darkTheme) {
                    dynamicDarkColorScheme(LocalContext.current)
                } else {
                    dynamicLightColorScheme(LocalContext.current)
                }
            base.copy(surface = dyn.surface, background = dyn.background, surfaceContainer = dyn.surfaceContainer)
        } else {
            base
        }
    MaterialTheme(colorScheme = scheme, typography = SnapTypography, shapes = SnapShapes, content = content)
}
