package app.cuki.ui.components

import android.content.Context
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import app.cuki.data.BgKind
import app.cuki.data.Vibe
import app.cuki.ui.theme.LocalLook
import app.cuki.ui.theme.readableOn
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.abs
import kotlin.math.roundToInt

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

/** Click with a slight press-in; no bounce. */
fun Modifier.bounceClick(enabled: Boolean = true, scaleDown: Float = 0.97f, onClick: () -> Unit): Modifier = composed {
    val look = LocalLook.current
    val haptic = LocalHapticFeedback.current
    val src = remember { MutableInteractionSource() }
    val pressed by src.collectIsPressedAsState()
    val s by animateFloatAsState(if (pressed) scaleDown else 1f, look.tween(120), label = "press")
    this
        .graphicsLayer { scaleX = s; scaleY = s }
        .clickable(src, null, enabled) {
            if (look.haptics) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            onClick()
        }
}

// ---------------------------------------------------------------- backgrounds

/** Decodes a content:// image off the main thread, downsampled to about [maxPx]. */
@Composable
fun rememberUriBitmap(uri: String?, maxPx: Int = 1600): ImageBitmap? {
    val ctx = LocalContext.current
    val bmp by produceState<ImageBitmap?>(null, uri) {
        value = if (uri == null) null else withContext(Dispatchers.IO) {
            runCatching {
                val u = Uri.parse(uri)
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                ctx.contentResolver.openInputStream(u)?.use { BitmapFactory.decodeStream(it, null, bounds) }
                var sample = 1
                while (maxOf(bounds.outWidth, bounds.outHeight) / (sample * 2) >= maxPx) sample *= 2
                ctx.contentResolver.openInputStream(u)?.use { BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = sample }) }?.asImageBitmap()
            }.getOrNull()
        }
    }
    return bmp
}

/** Solid colour, two-colour gradient, or a picked photo darkened by [dim]. kind == null draws nothing. */
@Composable
fun StyledBackground(kind: BgKind?, c1: Color, c2: Color, imageUri: String?, dim: Float, modifier: Modifier = Modifier, scrim: Color = Color.Black) {
    when (kind) {
        null -> Unit
        BgKind.COLOR -> Box(modifier.fillMaxSize().background(c1))
        BgKind.GRADIENT -> Box(modifier.fillMaxSize().background(Brush.verticalGradient(listOf(c1, c2))))
        BgKind.IMAGE -> Box(modifier.fillMaxSize().background(c1)) {
            rememberUriBitmap(imageUri)?.let { Image(it, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop) }
            Box(Modifier.fillMaxSize().background(scrim.copy(alpha = dim.coerceIn(0f, 0.9f))))
        }
    }
}

// ---------------------------------------------------------------- surfaces & rows

/** Flat rounded group, like One UI settings cards. */
@Composable
fun Panel(modifier: Modifier = Modifier, padding: Dp = 0.dp, onClick: (() -> Unit)? = null, content: @Composable ColumnScope.() -> Unit) {
    val look = LocalLook.current
    Column(
        modifier.fillMaxWidth().clip(look.cardShape).background(look.card)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(padding),
        content = content,
    )
}

@Composable
fun SectionLabel(text: String, modifier: Modifier = Modifier) {
    Text(
        text, style = MaterialTheme.typography.labelLarge, color = LocalLook.current.muted,
        modifier = modifier.padding(start = 24.dp, end = 24.dp, top = 22.dp, bottom = 8.dp),
    )
}

@Composable
fun RowDivider() = HorizontalDivider(Modifier.padding(horizontal = 20.dp), thickness = 0.5.dp, color = LocalLook.current.divider)

/** A settings-style row: title, optional summary in accent, optional trailing slot. */
@Composable
fun SettingRow(
    title: String,
    summary: String? = null,
    icon: ImageVector? = null,
    iconTint: Color? = null,
    chevron: Boolean = false,
    enabled: Boolean = true,
    onClick: (() -> Unit)? = null,
    trailing: @Composable (RowScope.() -> Unit)? = null,
) {
    val look = LocalLook.current
    Row(
        Modifier.fillMaxWidth().then(if (onClick != null && enabled) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = 20.dp, vertical = 16.dp).graphicsLayer { alpha = if (enabled) 1f else 0.4f },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            val t = iconTint ?: look.accent
            Box(Modifier.size(34.dp).clip(CircleShape).background(t), contentAlignment = Alignment.Center) {
                Icon(icon, null, tint = t.readableOn(), modifier = Modifier.size(19.dp))
            }
            Spacer(Modifier.width(16.dp))
        }
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            if (summary != null) Text(summary, style = MaterialTheme.typography.bodyMedium, color = look.accent, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
        trailing?.invoke(this)
        if (chevron) Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, tint = look.muted)
    }
}

@Composable
fun SwitchRow(title: String, summary: String? = null, checked: Boolean, icon: ImageVector? = null, enabled: Boolean = true, onChange: (Boolean) -> Unit) =
    SettingRow(title, summary, icon, enabled = enabled, onClick = { onChange(!checked) }) {
        Spacer(Modifier.width(12.dp)); CSwitch(checked, enabled = enabled, onChange = onChange)
    }

@Composable
fun CSwitch(checked: Boolean, onChange: (Boolean) -> Unit, enabled: Boolean = true, color: Color? = null) {
    val look = LocalLook.current
    val c = color ?: look.accent
    val x by animateDpAsState(if (checked) 22.dp else 3.dp, look.spring(stiff = Spring.StiffnessMedium), label = "knob")
    val track by animateColorAsState(if (checked) c else look.muted.copy(alpha = 0.35f), look.tween(160), label = "track")
    Box(
        Modifier.width(48.dp).height(26.dp).clip(CircleShape).background(track)
            .clickable(enabled = enabled) { onChange(!checked) }.semantics { selected = checked },
        contentAlignment = Alignment.CenterStart,
    ) { Box(Modifier.offset(x = x).size(20.dp).clip(CircleShape).background(Color.White)) }
}

@Composable
fun Pill(text: String, selected: Boolean, modifier: Modifier = Modifier, icon: ImageVector? = null, color: Color? = null, onClick: () -> Unit) {
    val look = LocalLook.current
    val c = color ?: look.accent
    val bg by animateColorAsState(if (selected) c else Color.Transparent, look.tween(160), label = "pillbg")
    val fg = if (selected) c.readableOn() else MaterialTheme.colorScheme.onSurface
    Row(
        modifier.clip(CircleShape).clickable(onClick = onClick).semantics { this.selected = selected }
            .background(bg, CircleShape)
            .border(1.dp, if (selected) Color.Transparent else look.divider, CircleShape)
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) Icon(icon, null, tint = fg, modifier = Modifier.padding(end = 6.dp).size(17.dp))
        Text(text, color = fg, style = MaterialTheme.typography.labelLarge)
    }
}

@Composable
fun ColorDot(c: Color, selected: Boolean, size: Dp = 34.dp, onClick: () -> Unit) {
    val look = LocalLook.current
    Box(
        Modifier.size(size).clip(CircleShape).clickable(onClick = onClick).semantics { this.selected = selected }
            .background(c, CircleShape)
            .border(if (selected) 2.5.dp else 1.dp, if (selected) MaterialTheme.colorScheme.onBackground else look.divider, CircleShape),
        contentAlignment = Alignment.Center,
    ) { if (selected) Icon(Icons.Rounded.Check, null, tint = c.readableOn(), modifier = Modifier.size(16.dp)) }
}

/** Filled call-to-action in the user's chosen button shape. */
@Composable
fun PrimaryButton(text: String, modifier: Modifier = Modifier, icon: ImageVector? = null, enabled: Boolean = true, color: Color? = null, onClick: () -> Unit) {
    val look = LocalLook.current
    val c = color ?: look.accent
    Row(
        modifier.height(52.dp).clip(look.button).bounceClick(enabled, onClick = onClick)
            .background(if (enabled) c else look.muted.copy(alpha = 0.25f)).padding(horizontal = 24.dp),
        horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically,
    ) {
        val fg = if (enabled) c.readableOn() else look.muted
        if (icon != null) { Icon(icon, null, tint = fg, modifier = Modifier.size(20.dp)); Spacer(Modifier.width(8.dp)) }
        Text(text, color = fg, style = MaterialTheme.typography.titleSmall)
    }
}

/** Tonal secondary button. */
@Composable
fun SoftButton(text: String, modifier: Modifier = Modifier, icon: ImageVector? = null, color: Color? = null, onClick: () -> Unit) {
    val look = LocalLook.current
    val c = color ?: MaterialTheme.colorScheme.onSurface
    Row(
        modifier.height(48.dp).clip(look.button).bounceClick(onClick = onClick).background(look.muted.copy(alpha = 0.14f)).padding(horizontal = 18.dp),
        horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) { Icon(icon, if (text.isEmpty()) text else null, tint = c, modifier = Modifier.size(20.dp)); if (text.isNotEmpty()) Spacer(Modifier.width(8.dp)) }
        if (text.isNotEmpty()) Text(text, color = c, style = MaterialTheme.typography.labelLarge)
    }
}

@Composable
fun EmptyState(icon: ImageVector, title: String, sub: String, modifier: Modifier = Modifier) {
    val look = LocalLook.current
    Column(modifier.fillMaxWidth().padding(vertical = 48.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Icon(icon, null, tint = look.muted.copy(alpha = 0.6f), modifier = Modifier.size(44.dp))
        Spacer(Modifier.height(12.dp))
        Text(title, style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(4.dp))
        Text(sub, style = MaterialTheme.typography.bodyMedium, color = look.muted)
    }
}

/** Two or more categories on one page, e.g. Alarms | World clock. */
@Composable
fun Segmented(options: List<String>, selected: Int, modifier: Modifier = Modifier, onSelect: (Int) -> Unit) {
    val look = LocalLook.current
    Row(modifier.fillMaxWidth().height(44.dp).clip(CircleShape).background(look.muted.copy(alpha = 0.12f)).padding(3.dp)) {
        options.forEachIndexed { i, o ->
            val sel = i == selected
            val bg by animateColorAsState(if (sel) look.card.copy(alpha = 1f) else Color.Transparent, look.tween(160), label = "seg$i")
            Box(
                Modifier.weight(1f).fillMaxHeight().clip(CircleShape).background(bg).clickable { onSelect(i) }.semantics { this.selected = sel },
                contentAlignment = Alignment.Center,
            ) { Text(o, style = MaterialTheme.typography.labelLarge, color = if (sel) MaterialTheme.colorScheme.onSurface else look.muted) }
        }
    }
}

// ---------------------------------------------------------------- wheel picker

/** Endless snapping wheel, like the One UI time picker. Shows three rows; the middle one is the value. */
@Composable
fun WheelPicker(
    count: Int,
    value: Int,
    onChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
    style: TextStyle = MaterialTheme.typography.displayMedium,
    rowHeight: Dp = 64.dp,
    label: (Int) -> String = { "%02d".format(it) },
) {
    val look = LocalLook.current
    val haptic = LocalHapticFeedback.current
    val total = count * 2000
    val origin = total / 2 - (total / 2) % count
    val state = rememberLazyListState(origin + value - 1)
    val fling = rememberSnapFlingBehavior(state)
    val centered by remember {
        derivedStateOf {
            val li = state.layoutInfo
            val mid = (li.viewportStartOffset + li.viewportEndOffset) / 2
            li.visibleItemsInfo.minByOrNull { abs(it.offset + it.size / 2 - mid) }?.index ?: (origin + value)
        }
    }
    LaunchedEffect(centered) {
        val v = centered % count
        if (v != value) { if (look.haptics) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove); onChange(v) }
    }
    LaunchedEffect(value) { if (centered % count != value && !state.isScrollInProgress) state.scrollToItem(centered - centered % count + value - 1) }
    LazyColumn(modifier.height(rowHeight * 3), state = state, flingBehavior = fling, horizontalAlignment = Alignment.CenterHorizontally) {
        items(total) { i ->
            val sel = i == centered
            Box(Modifier.height(rowHeight).fillMaxWidth(), contentAlignment = Alignment.Center) {
                Text(label(i % count), style = style, color = if (sel) MaterialTheme.colorScheme.onSurface else look.muted.copy(alpha = 0.35f))
            }
        }
    }
}

// ---------------------------------------------------------------- slide to confirm

/**
 * Drag the knob to the end to confirm. Fills behind the knob, ticks every 10 %, springs back if let go early.
 * TalkBack users get a plain click action instead of the drag.
 */
@Composable
fun SlideToConfirm(
    text: String,
    onDone: () -> Unit,
    modifier: Modifier = Modifier,
    accent: Color = LocalLook.current.accent,
    track: Color = LocalLook.current.muted.copy(alpha = 0.15f),
    textColor: Color = MaterialTheme.colorScheme.onSurface,
    shape: Shape = CircleShape,
    haptics: Boolean = LocalLook.current.haptics,
) {
    val scope = rememberCoroutineScope()
    val x = remember { Animatable(0f) }
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    var dragging by remember { mutableStateOf(false) }
    var done by remember { mutableStateOf(false) }
    val knobScale by animateFloatAsState(if (dragging) 1.06f else 1f, spring(stiffness = Spring.StiffnessMedium), label = "knob")
    BoxWithConstraints(modifier.fillMaxWidth().height(76.dp).clip(shape).background(track).semantics { onClick(text) { onDone(); true } }) {
        val pad = 6.dp
        val knob = 64.dp
        val max = with(density) { (maxWidth - knob - pad * 2).toPx() }.coerceAtLeast(1f)
        val frac = (x.value / max).coerceIn(0f, 1f)
        Box(
            Modifier.padding(pad).fillMaxHeight().width(knob + (maxWidth - knob - pad * 2) * frac)
                .clip(shape).background(accent.copy(alpha = 0.28f))
        )
        Text(
            text, Modifier.align(Alignment.Center).padding(start = knob * 0.6f).graphicsLayer { alpha = (1f - frac * 1.6f).coerceAtLeast(0f) },
            style = MaterialTheme.typography.titleSmall, color = textColor.copy(alpha = 0.75f),
        )
        Box(
            Modifier.padding(pad).offset { IntOffset(x.value.roundToInt(), 0) }.size(knob)
                .graphicsLayer { scaleX = knobScale; scaleY = knobScale }
                .clip(shape).background(accent)
                .pointerInput(max) {
                    detectHorizontalDragGestures(
                        onDragStart = { dragging = true },
                        onDragCancel = { dragging = false; scope.launch { x.animateTo(0f, spring(dampingRatio = 0.55f, stiffness = 500f)) } },
                        onDragEnd = {
                            dragging = false
                            scope.launch {
                                if (x.value > max * 0.82f && !done) {
                                    done = true
                                    x.animateTo(max, spring(stiffness = Spring.StiffnessMedium))
                                    if (haptics) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    onDone()
                                } else x.animateTo(0f, spring(dampingRatio = 0.55f, stiffness = 500f))
                            }
                        },
                    ) { change, dx ->
                        change.consume()
                        val old = x.value
                        val nv = (old + dx).coerceIn(0f, max)
                        scope.launch { x.snapTo(nv) }
                        if (haptics && (nv / max * 10).toInt() != (old / max * 10).toInt()) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    }
                },
            contentAlignment = Alignment.Center,
        ) { Icon(Icons.AutoMirrored.Rounded.ArrowForward, null, tint = accent.readableOn(), modifier = Modifier.size(28.dp)) }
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

/** Rounded square used for chip-like icon buttons in headers. */
@Composable
fun HeaderIcon(icon: ImageVector, desc: String, onClick: () -> Unit) {
    Box(Modifier.size(44.dp).clip(RoundedCornerShape(50)).clickable(onClick = onClick), contentAlignment = Alignment.Center) {
        Icon(icon, desc, tint = MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(24.dp))
    }
}
