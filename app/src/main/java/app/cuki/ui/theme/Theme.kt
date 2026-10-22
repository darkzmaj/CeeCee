package app.cuki.ui.theme

import android.os.Build
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.snap
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.cuki.R
import app.cuki.data.Appearance
import app.cuki.data.ButtonShape
import app.cuki.data.FontChoice
import app.cuki.data.ThemeMode

@Immutable
data class Look(
    val a: Appearance,
    val dark: Boolean,
    val accent: Color,
    val onAccent: Color,
    val anim: Float,
    val haptics: Boolean,
    val bg: Color,
    val card: Color,
    val divider: Color,
    val muted: Color,
) {
    fun <T> spring(stiff: Float = Spring.StiffnessMediumLow, damp: Float = Spring.DampingRatioNoBouncy): FiniteAnimationSpec<T> =
        if (anim <= 0f) snap() else androidx.compose.animation.core.spring(dampingRatio = damp, stiffness = stiff * anim * anim)
    fun <T> tween(ms: Int): FiniteAnimationSpec<T> = if (anim <= 0f) snap() else androidx.compose.animation.core.tween((ms / anim).toInt())
    fun ms(base: Int) = if (anim <= 0f) 0 else (base / anim).toInt()
    val cardShape get() = RoundedCornerShape(26.dp)
    val button: Shape get() = a.buttonShape.shape()
}

fun ButtonShape.shape(): Shape = when (this) {
    ButtonShape.PILL, ButtonShape.CIRCLE -> CircleShape
    ButtonShape.ROUNDED -> RoundedCornerShape(16.dp)
    ButtonShape.SQUARE -> RoundedCornerShape(4.dp)
}

val LocalLook = staticCompositionLocalOf<Look> { error("no look") }

@OptIn(ExperimentalTextApi::class)
private fun variable(res: Int) = FontFamily(
    listOf(300, 400, 500, 600, 700).map { w ->
        Font(res, FontWeight(w), variationSettings = FontVariation.Settings(FontVariation.weight(w)))
    }
)

fun FontChoice.family(): FontFamily = when (this) {
    FontChoice.OUTFIT -> variable(R.font.outfit)
    FontChoice.INTER -> variable(R.font.inter)
    FontChoice.SPACE_GROTESK -> variable(R.font.space_grotesk)
    FontChoice.SORA -> variable(R.font.sora)
    FontChoice.MANROPE -> variable(R.font.manrope)
    FontChoice.NUNITO -> variable(R.font.nunito)
    FontChoice.COMFORTAA -> variable(R.font.comfortaa)
    FontChoice.LORA -> variable(R.font.lora)
    FontChoice.JETBRAINS_MONO -> variable(R.font.jetbrains_mono)
    FontChoice.SYSTEM -> FontFamily.Default
}

private fun typography(f: FontFamily): Typography {
    val b = Typography()
    fun TextStyle.x(w: FontWeight? = null, ls: Float? = null) = copy(fontFamily = f, fontWeight = w ?: fontWeight, letterSpacing = ls?.sp ?: letterSpacing)
    return Typography(
        displayLarge = b.displayLarge.x(FontWeight.Light, -1f), displayMedium = b.displayMedium.x(FontWeight.Light, -0.5f),
        displaySmall = b.displaySmall.x(FontWeight.Normal), headlineLarge = b.headlineLarge.x(FontWeight.Normal),
        headlineMedium = b.headlineMedium.x(FontWeight.Normal), headlineSmall = b.headlineSmall.x(FontWeight.Medium),
        titleLarge = b.titleLarge.x(FontWeight.Medium), titleMedium = b.titleMedium.x(FontWeight.Medium), titleSmall = b.titleSmall.x(FontWeight.Medium),
        bodyLarge = b.bodyLarge.x(), bodyMedium = b.bodyMedium.x(), bodySmall = b.bodySmall.x(),
        labelLarge = b.labelLarge.x(FontWeight.Medium), labelMedium = b.labelMedium.x(FontWeight.Medium), labelSmall = b.labelSmall.x(FontWeight.Medium),
    )
}

fun Long.color() = Color(this.toInt())
fun Color.argb(): Long = (((alpha * 255).toInt() shl 24) or ((red * 255).toInt() shl 16) or ((green * 255).toInt() shl 8) or (blue * 255).toInt()).toLong() and 0xFFFFFFFFL
fun Color.readableOn(): Color = if (luminance() > 0.55f) Color(0xFF111111) else Color.White

@Composable
fun CukiTheme(a: Appearance, content: @Composable () -> Unit) {
    val sysDark = isSystemInDarkTheme()
    val dark = when (a.mode) { ThemeMode.SYSTEM -> sysDark; ThemeMode.LIGHT -> false; ThemeMode.DARK -> true }
    val ctx = LocalContext.current
    val accent = a.accent.color()

    val scheme: ColorScheme = if (a.dynamicColor && Build.VERSION.SDK_INT >= 31) {
        if (dark) dynamicDarkColorScheme(ctx) else dynamicLightColorScheme(ctx)
    } else if (dark) darkColorScheme(
        primary = accent, onPrimary = accent.readableOn(), primaryContainer = accent.copy(alpha = 0.22f), onPrimaryContainer = Color.White,
        secondary = accent, tertiary = accent,
        background = Color(0xFF000000), onBackground = Color(0xFFF2F2F2), surface = Color(0xFF000000), onSurface = Color(0xFFF2F2F2),
        surfaceVariant = Color(0xFF1C1C1E), onSurfaceVariant = Color(0xFF9A9A9F),
        surfaceContainerLowest = Color(0xFF000000), surfaceContainerLow = Color(0xFF111112), surfaceContainer = Color(0xFF17171A),
        surfaceContainerHigh = Color(0xFF1F1F22), surfaceContainerHighest = Color(0xFF28282C),
        outline = Color(0x33FFFFFF), outlineVariant = Color(0x1AFFFFFF), error = Color(0xFFFF5A5F),
    ) else lightColorScheme(
        primary = accent, onPrimary = accent.readableOn(), primaryContainer = accent.copy(alpha = 0.14f), onPrimaryContainer = Color(0xFF111111),
        secondary = accent, tertiary = accent,
        background = Color(0xFFF4F4F6), onBackground = Color(0xFF111111), surface = Color(0xFFF4F4F6), onSurface = Color(0xFF111111),
        surfaceVariant = Color(0xFFEAEAEE), onSurfaceVariant = Color(0xFF6C6C72),
        surfaceContainerLowest = Color.White, surfaceContainerLow = Color(0xFFFAFAFB), surfaceContainer = Color.White,
        surfaceContainerHigh = Color(0xFFF0F0F3), surfaceContainerHighest = Color(0xFFE8E8EC),
        outline = Color(0x22000000), outlineVariant = Color(0x12000000), error = Color(0xFFE5484D),
    )
    val look = Look(
        a = a, dark = dark, accent = scheme.primary, onAccent = scheme.onPrimary, anim = a.animSpeed, haptics = a.haptics,
        bg = scheme.background,
        card = scheme.surfaceContainer.copy(alpha = a.cardAlpha.coerceIn(0.2f, 1f)),
        divider = scheme.outlineVariant,
        muted = scheme.onSurfaceVariant,
    )
    val fam = remember(a.font) { a.font.family() }
    val typo = remember(fam) { typography(fam) }
    val density = LocalDensity.current
    CompositionLocalProvider(
        LocalLook provides look,
        LocalDensity provides Density(density.density, density.fontScale * a.fontScale),
    ) {
        MaterialTheme(colorScheme = scheme, typography = typo) {
            CompositionLocalProvider(androidx.compose.material3.LocalContentColor provides scheme.onBackground, content = content)
        }
    }
}

val Palette = listOf(
    0xFF3E91FF, 0xFF5B6CFF, 0xFF8B5CF6, 0xFFC084FC, 0xFFFF6FA8, 0xFFFF5A5F, 0xFFFF8A3D,
    0xFFFFB020, 0xFFE8C840, 0xFF4CC46B, 0xFF1FB89A, 0xFF22B5C9, 0xFF8E8E93, 0xFF111111,
)
