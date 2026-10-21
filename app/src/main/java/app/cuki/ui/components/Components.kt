package app.cuki.ui.components

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.cuki.data.BgStyle
import app.cuki.data.Vibe
import app.cuki.ui.theme.LocalLook
import kotlinx.coroutines.delay
import kotlin.math.cos
import kotlin.math.sin

/** Live wall-clock that ticks aligned to the next [stepMs] boundary. */
@Composable
fun rememberNow(stepMs: Long = 1000): Long {
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(stepMs) {
        while (true) {
            val t = System.currentTimeMillis()
            now = t
            delay(stepMs - t % stepMs + 2)
        }
    }
    return now
}

@Composable
fun rememberFrameNow(): Long {
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) { while (true) { androidx.compose.runtime.withFrameMillis { now = System.currentTimeMillis() } } }
    return now
}

fun Modifier.bounceClick(enabled: Boolean = true, scaleDown: Float = 0.94f, onClick: () -> Unit): Modifier = composed {
    val look = LocalLook.current
    val haptic = LocalHapticFeedback.current
    val src = remember { MutableInteractionSource() }
    val pressed by src.collectIsPressedAsState()
    val s by animateFloatAsState(if (pressed) scaleDown else 1f, look.spring(stiff = 900f, damp = 0.55f), label = "press")
    this
        .graphicsLayer { scaleX = s; scaleY = s }
        .clickable(src, null, enabled) {
            if (look.haptics) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            onClick()
        }
}

@Composable
fun AnimatedBackdrop(modifier: Modifier = Modifier) {
    val look = LocalLook.current
    val cs = MaterialTheme.colorScheme
    Box(modifier.fillMaxSize().background(cs.background)) {
        if (look.a.bg == BgStyle.SOLID) return@Box
        val inf = rememberInfiniteTransition(label = "bg")
        val dur = if (look.anim <= 0f) 1_000_000 else (22000 / look.anim).toInt()
        val t by inf.animateFloat(0f, (2 * Math.PI).toFloat(), infiniteRepeatable(tween(dur, easing = LinearEasing)), label = "t")
        val k = look.a.bgIntensity * if (look.dark) 0.55f else 0.38f
        val a1 = look.accent; val a2 = look.accent2; val a3 = cs.tertiary
        Canvas(Modifier.fillMaxSize()) {
            val w = size.width; val h = size.height
            fun blob(c: Color, cx: Float, cy: Float, r: Float, alpha: Float) =
                drawCircle(Brush.radialGradient(listOf(c.copy(alpha = alpha), c.copy(alpha = 0f)), Offset(cx, cy), r), r, Offset(cx, cy))
            if (look.a.bg == BgStyle.AURORA) {
                blob(a1, w * (0.15f + 0.25f * cos(t)), h * (0.12f + 0.08f * sin(t * 2)), w * 0.95f, k)
                blob(a2, w * (0.9f + 0.15f * sin(t)), h * (0.35f + 0.12f * cos(t)), w * 0.8f, k * 0.85f)
                blob(a3, w * (0.4f + 0.3f * sin(t + 1f)), h * (0.92f + 0.05f * cos(t * 2)), w * 0.9f, k * 0.6f)
            } else {
                for (i in 0 until 4) {
                    val ph = t + i * 1.6f
                    val c = listOf(a1, a2, a3, lerp(a1, a2, 0.5f))[i]
                    blob(c, w * (0.5f + 0.42f * cos(ph)), h * (0.5f + 0.4f * sin(ph * 0.7f)), w * 0.7f, k * 0.7f)
                }
            }
        }
    }
}

@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    tint: Color? = null,
    corner: Dp? = null,
    padding: Dp = 18.dp,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val look = LocalLook.current
    val shape = RoundedCornerShape(corner ?: look.corner)
    val bg = if (tint != null) lerp(look.card, tint, if (look.dark) 0.16f else 0.10f) else look.card
    Column(
        modifier
            .clip(shape)
            .then(if (onClick != null) Modifier.bounceClick(scaleDown = 0.97f, onClick = onClick) else Modifier)
            .background(bg, shape)
            .border(BorderStroke(1.dp, look.cardBorder), shape)
            .padding(padding),
        content = content,
    )
}

@Composable
fun SectionTitle(text: String, modifier: Modifier = Modifier, trailing: @Composable (() -> Unit)? = null) {
    Row(modifier.fillMaxWidth().padding(top = 18.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(text.uppercase(), style = MaterialTheme.typography.labelMedium, color = LocalLook.current.muted, modifier = Modifier.weight(1f))
        trailing?.invoke()
    }
}

@Composable
fun Pill(
    text: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    color: Color? = null,
    onClick: () -> Unit,
) {
    val look = LocalLook.current
    val c = color ?: look.accent
    val bg by animateColorAsState(if (selected) c else look.card, look.tween(220), label = "pillbg")
    val fg by animateColorAsState(
        if (selected) (if (c.red * 0.3f + c.green * 0.59f + c.blue * 0.11f > 0.6f) Color(0xFF111322) else Color.White) else MaterialTheme.colorScheme.onSurface,
        look.tween(220), label = "pillfg",
    )
    Row(
        modifier
            .clip(CircleShape)
            .bounceClick(onClick = onClick)
            .semantics { this.selected = selected }
            .background(bg, CircleShape)
            .border(1.dp, if (selected) Color.Transparent else look.cardBorder, CircleShape)
            .padding(horizontal = 14.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AnimatedVisibility(selected && icon == null, enter = expandHorizontally() + fadeIn(), exit = shrinkHorizontally() + fadeOut()) {
            Icon(Icons.Rounded.Check, null, tint = fg, modifier = Modifier.padding(end = 6.dp).size(16.dp))
        }
        if (icon != null) Icon(icon, null, tint = fg, modifier = Modifier.padding(end = 6.dp).size(18.dp))
        Text(text, color = fg, style = MaterialTheme.typography.labelLarge)
    }
}

@Composable
fun ColorDot(c: Color, selected: Boolean, size: Dp = 34.dp, onClick: () -> Unit) {
    val look = LocalLook.current
    val ring by animateDpAsState(if (selected) 3.dp else 0.dp, look.spring(), label = "ring")
    val s by animateFloatAsState(if (selected) 1.12f else 1f, look.spring(), label = "s")
    Box(
        Modifier.size(size).graphicsLayer { scaleX = s; scaleY = s }.clip(CircleShape).bounceClick(onClick = onClick)
            .semantics { this.selected = selected }
            .background(c, CircleShape)
            .border(ring, MaterialTheme.colorScheme.onBackground.copy(alpha = 0.85f), CircleShape)
            .border(1.dp, Color.Black.copy(alpha = 0.08f), CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        AnimatedVisibility(selected, enter = scaleIn(look.spring()) + fadeIn(), exit = scaleOut() + fadeOut()) {
            Icon(Icons.Rounded.Check, null, tint = if (c.red + c.green + c.blue > 2.2f) Color.Black else Color.White, modifier = Modifier.size(16.dp))
        }
    }
}

@Composable
fun IconBubble(icon: ImageVector, tint: Color, modifier: Modifier = Modifier, size: Dp = 40.dp) {
    Box(modifier.size(size).clip(CircleShape).background(tint.copy(alpha = 0.16f)), contentAlignment = Alignment.Center) {
        Icon(icon, null, tint = tint, modifier = Modifier.size(size * 0.52f))
    }
}

/** Primary call-to-action with a gradient fill. */
@Composable
fun GradientButton(text: String, modifier: Modifier = Modifier, icon: ImageVector? = null, enabled: Boolean = true, onClick: () -> Unit) {
    val look = LocalLook.current
    val shape = RoundedCornerShape(look.corner.coerceAtMost(28.dp))
    Row(
        modifier
            .clip(shape)
            .bounceClick(enabled) { onClick() }
            .background(
                if (enabled) Brush.linearGradient(listOf(look.accent, look.accent2))
                else Brush.linearGradient(listOf(look.muted.copy(alpha = 0.3f), look.muted.copy(alpha = 0.3f))),
                shape,
            )
            .padding(horizontal = 22.dp, vertical = 15.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) { Icon(icon, null, tint = Color.White, modifier = Modifier.size(20.dp)); Spacer(Modifier.width(8.dp)) }
        Text(text, color = Color.White, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold))
    }
}

@Composable
fun SoftButton(text: String, modifier: Modifier = Modifier, icon: ImageVector? = null, color: Color? = null, onClick: () -> Unit) {
    val look = LocalLook.current
    val c = color ?: look.accent
    val shape = RoundedCornerShape(look.corner.coerceAtMost(28.dp))
    Row(
        modifier.clip(shape).bounceClick(onClick = onClick).background(c.copy(alpha = 0.14f), shape).padding(horizontal = 18.dp, vertical = 13.dp),
        horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) { Icon(icon, null, tint = c, modifier = Modifier.size(19.dp)); if (text.isNotEmpty()) Spacer(Modifier.width(8.dp)) }
        if (text.isNotEmpty()) Text(text, color = c, style = MaterialTheme.typography.labelLarge)
    }
}

/** Digits that roll vertically when they change. */
@Composable
fun RollingText(text: String, style: androidx.compose.ui.text.TextStyle, color: Color = Color.Unspecified, modifier: Modifier = Modifier) {
    val look = LocalLook.current
    Row(modifier) {
        text.forEachIndexed { i, ch ->
            AnimatedContent(
                targetState = ch,
                transitionSpec = {
                    (slideInVertically(look.spring(stiff = 500f, damp = 0.8f)) { -it } + fadeIn(look.tween(180)))
                        .togetherWith(slideOutVertically(look.spring(stiff = 500f, damp = 0.8f)) { it } + fadeOut(look.tween(140)))
                },
                label = "digit$i",
            ) { c -> Text(c.toString(), style = style, color = color) }
        }
    }
}

@Composable
fun EmptyState(icon: ImageVector, title: String, sub: String, modifier: Modifier = Modifier) {
    val look = LocalLook.current
    val inf = rememberInfiniteTransition(label = "empty")
    val y by inf.animateFloat(-6f, 6f, infiniteRepeatable(tween(look.ms(1800).coerceAtLeast(1)), RepeatMode.Reverse), label = "y")
    Column(modifier.fillMaxWidth().padding(vertical = 36.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            Modifier.graphicsLayer { translationY = y }.size(84.dp).clip(CircleShape)
                .background(Brush.linearGradient(listOf(look.accent.copy(alpha = 0.25f), look.accent2.copy(alpha = 0.18f)))),
            contentAlignment = Alignment.Center,
        ) { Icon(icon, null, tint = look.accent, modifier = Modifier.size(38.dp)) }
        Spacer(Modifier.height(14.dp))
        Text(title, style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(4.dp))
        Text(sub, style = MaterialTheme.typography.bodyMedium, color = look.muted)
    }
}

@Composable
fun ToggleRow(title: String, sub: String? = null, checked: Boolean, icon: ImageVector? = null, onChange: (Boolean) -> Unit) {
    val look = LocalLook.current
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).clickable { onChange(!checked) }.padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) { IconBubble(icon, look.accent, size = 36.dp); Spacer(Modifier.width(12.dp)) }
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            if (sub != null) Text(sub, style = MaterialTheme.typography.bodySmall, color = look.muted)
        }
        CukiSwitch(checked, onChange)
    }
}

/** Custom animated switch. */
@Composable
fun CukiSwitch(checked: Boolean, onChange: (Boolean) -> Unit, color: Color? = null) {
    val look = LocalLook.current
    val c = color ?: look.accent
    val x by animateDpAsState(if (checked) 22.dp else 2.dp, look.spring(stiff = 700f, damp = 0.6f), label = "knob")
    val track by animateColorAsState(if (checked) c else look.muted.copy(alpha = 0.28f), look.tween(200), label = "track")
    val knobW by animateDpAsState(if (checked) 24.dp else 22.dp, look.spring(), label = "kw")
    Box(
        Modifier.width(50.dp).height(28.dp).clip(CircleShape).background(track).bounceClick(scaleDown = 0.9f) { onChange(!checked) },
        contentAlignment = Alignment.CenterStart,
    ) {
        Box(Modifier.padding(start = x).size(width = knobW, height = 24.dp).clip(CircleShape).background(Color.White))
    }
}

fun previewVibe(ctx: Context, v: Vibe) {
    if (v == Vibe.NONE) return
    val vib = if (Build.VERSION.SDK_INT >= 31) ctx.getSystemService(VibratorManager::class.java).defaultVibrator
    else @Suppress("DEPRECATION") ctx.getSystemService(Vibrator::class.java)
    vib.vibrate(VibrationEffect.createWaveform(v.pattern, -1))
}

@Composable
fun Centered(modifier: Modifier = Modifier, content: @Composable BoxScope.() -> Unit) =
    Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center, content = content)

@Composable
fun ctx(): Context = LocalContext.current
