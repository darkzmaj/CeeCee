package app.cuki.ui.theme

import android.os.Build
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.isSystemInDarkTheme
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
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
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.cuki.R
import app.cuki.data.Appearance
import app.cuki.data.FontChoice
import app.cuki.data.ThemeMode

@Immutable
data class Look(
    val a: Appearance,
    val dark: Boolean,
    val amoled: Boolean,
    val accent: Color,
    val accent2: Color,
    val corner: Dp,
    val anim: Float,
    val glass: Boolean,
    val haptics: Boolean,
    val card: Color,
    val cardBorder: Color,
    val muted: Color,
) {
    fun <T> spring(stiff: Float = Spring.StiffnessMediumLow, damp: Float = Spring.DampingRatioLowBouncy): FiniteAnimationSpec<T> =
        if (anim <= 0f) snap() else androidx.compose.animation.core.spring(dampingRatio = damp, stiffness = stiff * anim * anim)
    fun <T> tween(ms: Int): FiniteAnimationSpec<T> = if (anim <= 0f) snap() else androidx.compose.animation.core.tween((ms / anim).toInt())
    fun ms(base: Int) = if (anim <= 0f) 0 else (base / anim).toInt()
}

val LocalLook = staticCompositionLocalOf<Look> { error("no look") }

@OptIn(ExperimentalTextApi::class)
private fun variable(res: Int) = FontFamily(
    listOf(300, 400, 500, 600, 700, 800).map { w ->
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
        displayLarge = b.displayLarge.x(FontWeight.Light, -1.5f), displayMedium = b.displayMedium.x(FontWeight.Light, -1f),
        displaySmall = b.displaySmall.x(FontWeight.Normal), headlineLarge = b.headlineLarge.x(FontWeight.SemiBold, -0.5f),
        headlineMedium = b.headlineMedium.x(FontWeight.SemiBold, -0.4f), headlineSmall = b.headlineSmall.x(FontWeight.SemiBold),
        titleLarge = b.titleLarge.x(FontWeight.SemiBold), titleMedium = b.titleMedium.x(FontWeight.SemiBold), titleSmall = b.titleSmall.x(FontWeight.Medium),
        bodyLarge = b.bodyLarge.x(), bodyMedium = b.bodyMedium.x(), bodySmall = b.bodySmall.x(),
        labelLarge = b.labelLarge.x(FontWeight.SemiBold), labelMedium = b.labelMedium.x(FontWeight.Medium), labelSmall = b.labelSmall.x(FontWeight.Medium),
    )
}

fun Long.color() = Color(this.toInt())
fun Color.argb(): Long = (((alpha * 255).toInt() shl 24) or ((red * 255).toInt() shl 16) or ((green * 255).toInt() shl 8) or (blue * 255).toInt()).toLong() and 0xFFFFFFFFL

@Composable
fun CukiTheme(a: Appearance, content: @Composable () -> Unit) {
    val sysDark = isSystemInDarkTheme()
    val dark = when (a.mode) { ThemeMode.SYSTEM -> sysDark; ThemeMode.LIGHT -> false; else -> true }
    val amoled = a.mode == ThemeMode.AMOLED
    val ctx = LocalContext.current
    val tgtAccent = a.accent.color()
    val tgtAccent2 = a.accent2.color()
    val anim = a.animSpeed
    val accent by animateColorAsState(tgtAccent, if (anim <= 0) snap() else tween(500), label = "accent")
    val accent2 by animateColorAsState(tgtAccent2, if (anim <= 0) snap() else tween(500), label = "accent2")

    val scheme: ColorScheme = if (a.dynamicColor && Build.VERSION.SDK_INT >= 31) {
        if (dark) dynamicDarkColorScheme(ctx) else dynamicLightColorScheme(ctx)
    } else {
        val onAccent = if (accent.luminance() > 0.55f) Color(0xFF111322) else Color.White
        if (dark) {
            val bg = if (amoled) Color.Black else lerp(Color(0xFF0A0C16), accent, 0.04f)
            darkColorScheme(
                primary = accent, onPrimary = onAccent, primaryContainer = lerp(bg, accent, 0.28f), onPrimaryContainer = Color.White,
                secondary = accent2, onSecondary = Color(0xFF0B0D17), secondaryContainer = lerp(bg, accent2, 0.22f),
                tertiary = lerp(accent, Color(0xFFFF8FB1), 0.6f),
                background = bg, onBackground = Color(0xFFEDEFFA), surface = bg, onSurface = Color(0xFFEDEFFA),
                surfaceVariant = lerp(bg, Color.White, 0.08f), onSurfaceVariant = Color(0xFFA9AEC6),
                surfaceContainer = lerp(bg, Color.White, 0.06f), surfaceContainerHigh = lerp(bg, Color.White, 0.09f),
                surfaceContainerHighest = lerp(bg, Color.White, 0.12f), surfaceContainerLow = lerp(bg, Color.White, 0.04f),
                outline = Color(0x33FFFFFF), outlineVariant = Color(0x1FFFFFFF), error = Color(0xFFFF6B81),
            )
        } else {
            val bg = lerp(Color(0xFFF6F7FD), accent, 0.05f)
            lightColorScheme(
                primary = accent, onPrimary = onAccent, primaryContainer = lerp(Color.White, accent, 0.18f), onPrimaryContainer = Color(0xFF15183A),
                secondary = accent2, secondaryContainer = lerp(Color.White, accent2, 0.18f),
                tertiary = lerp(accent, Color(0xFFFF6F9A), 0.6f),
                background = bg, onBackground = Color(0xFF14162A), surface = bg, onSurface = Color(0xFF14162A),
                surfaceVariant = lerp(bg, accent, 0.07f), onSurfaceVariant = Color(0xFF5D6380),
                surfaceContainer = Color.White, surfaceContainerHigh = lerp(Color.White, accent, 0.05f),
                surfaceContainerHighest = lerp(Color.White, accent, 0.09f), surfaceContainerLow = lerp(bg, Color.White, 0.5f),
                outline = Color(0x22000000), outlineVariant = Color(0x14000000), error = Color(0xFFE5484D),
            )
        }
    }
    val look = Look(
        a = a, dark = dark, amoled = amoled, accent = scheme.primary, accent2 = scheme.secondary,
        corner = a.corner.dp, anim = anim, glass = a.glass, haptics = a.haptics,
        card = if (dark) (if (a.glass) Color.White.copy(alpha = if (amoled) 0.07f else 0.055f) else scheme.surfaceContainer)
        else (if (a.glass) Color.White.copy(alpha = 0.72f) else Color.White),
        cardBorder = if (dark) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.05f),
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
    0xFF7C8CFF, 0xFF7FC8FF, 0xFF5B8CFF, 0xFF8B5CF6, 0xFFC084FC, 0xFFFF7AB6, 0xFFFF6B81, 0xFFFF8A5B,
    0xFFFFB547, 0xFFE8D44D, 0xFF7BD88F, 0xFF34D3A6, 0xFF2EC5CE, 0xFF94A3B8, 0xFFFFFFFF, 0xFF1F2440,
)
