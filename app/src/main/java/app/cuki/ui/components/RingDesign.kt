package app.cuki.ui.components

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Snooze
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.cuki.data.BgKind
import app.cuki.data.ButtonShape
import app.cuki.data.RingPresets
import app.cuki.data.RingStyle
import app.cuki.ui.theme.LocalLook
import app.cuki.ui.theme.color
import app.cuki.ui.theme.shape

val BgPalette = listOf(
    0xFF000000, 0xFF0E1116, 0xFF1E2A44, 0xFF0B3D5C, 0xFF1F3B2C, 0xFF4A1830, 0xFF5B3A8C, 0xFFFF9A5C,
    0xFFF4F4F6, 0xFFFFFFFF, 0xFFFFE7C2, 0xFFD8ECFF,
)
val AccentPalette = listOf(0xFFFFFFFF, 0xFF3E91FF, 0xFF4FC3F7, 0xFF7BD88F, 0xFFFFB020, 0xFFFF8A3D, 0xFFFF5A5F, 0xFFFF7AB6, 0xFFC084FC, 0xFF111111)

/**
 * The ring screen itself. Used live by RingActivity and, scaled down, as a preview.
 * [onSnooze] / [onPlus] null hides that button.
 */
@Composable
fun RingFace(
    s: RingStyle,
    time: String,
    date: String,
    title: String,
    sub: String,
    onStop: () -> Unit,
    onSnooze: (() -> Unit)? = null,
    onPlus: (() -> Unit)? = null,
    snoozeText: String = "Snooze",
    modifier: Modifier = Modifier,
    insets: Modifier = Modifier,
) {
    val text = s.textColor.color()
    val accent = s.accent.color()
    val shape = s.buttonShape.shape()
    val tint = text.copy(alpha = s.buttonAlpha.coerceIn(0.05f, 1f))
    Box(modifier.fillMaxSize().background(s.color1.color())) {
        StyledBackground(s.bg, s.color1.color(), s.color2.color(), s.imageUri, s.dim)
        Column(Modifier.fillMaxSize().then(insets).padding(horizontal = 28.dp, vertical = 36.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Spacer(Modifier.height(48.dp))
            Text(date, style = MaterialTheme.typography.titleMedium, color = text.copy(alpha = 0.75f))
            // Keep the clock on one line: hours:minutes big, any AM/PM smaller alongside.
            val period = time.substringAfter(' ', "")
            val clock = time.substringBefore(' ')
            Row(verticalAlignment = Alignment.Bottom) {
                Text(clock, style = MaterialTheme.typography.displayLarge.copy(fontSize = 88.sp, fontWeight = FontWeight.Light), color = text, maxLines = 1, softWrap = false)
                if (period.isNotEmpty()) Text(period, style = MaterialTheme.typography.headlineMedium, color = text.copy(alpha = 0.85f), modifier = Modifier.padding(start = 8.dp, bottom = 14.dp))
            }
            Spacer(Modifier.height(8.dp))
            Text(title, style = MaterialTheme.typography.headlineSmall, color = text, textAlign = TextAlign.Center)
            if (sub.isNotBlank()) Text(sub, style = MaterialTheme.typography.bodyLarge, color = text.copy(alpha = 0.7f))
            Spacer(Modifier.weight(1f))
            val second = onSnooze?.let { Triple(snoozeText, Icons.Rounded.Snooze, it) } ?: onPlus?.let { Triple("+1 min", Icons.Rounded.Timer, it) }
            if (second != null) {
                val (label, icon, act) = second
                if (s.buttonShape == ButtonShape.CIRCLE) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(Modifier.size(84.dp).clip(CircleShape).background(tint).clickable(onClick = act), contentAlignment = Alignment.Center) {
                            Icon(icon, label, tint = text, modifier = Modifier.size(34.dp))
                        }
                        Spacer(Modifier.height(8.dp))
                        Text(label, color = text, style = MaterialTheme.typography.labelLarge)
                    }
                } else Row(
                    Modifier.height(60.dp).clip(shape).background(tint).clickable(onClick = act).padding(horizontal = 36.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(icon, null, tint = text, modifier = Modifier.size(22.dp)); Spacer(Modifier.width(10.dp))
                    Text(label, color = text, style = MaterialTheme.typography.titleMedium)
                }
                Spacer(Modifier.height(28.dp))
            }
            SlideToConfirm(
                "Slide to stop", onStop, accent = accent, track = tint, textColor = text,
                shape = if (s.buttonShape == ButtonShape.CIRCLE) CircleShape else shape,
            )
        }
    }
}

/** Phone-shaped, non-interactive miniature of [RingFace]. */
@Composable
fun RingPreview(s: RingStyle, width: Dp, selected: Boolean = false, onClick: (() -> Unit)? = null) {
    val look = LocalLook.current
    val full = 380.dp
    val scale = width / full
    Box(
        Modifier.width(width).height(width * 2.05f).clip(RoundedCornerShape(width * 0.12f))
            .border(if (selected) 3.dp else 1.dp, if (selected) look.accent else look.divider, RoundedCornerShape(width * 0.12f)),
        contentAlignment = Alignment.Center,
    ) {
        Box(Modifier.requiredSize(full, full * 2.05f).graphicsLayer { scaleX = scale; scaleY = scale }) {
            RingFace(s, "07:30", "Thu, 23 Oct", "Wake up", "", onStop = {}, onSnooze = {})
        }
        // Swallow touches so the preview's own buttons/slider can't be used.
        Box(Modifier.fillMaxSize().then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier.clickable(enabled = false) {}))
    }
}

/** Everything about how an alarm/timer looks when it rings. */
@Composable
fun RingStyleEditor(s: RingStyle, onChange: (RingStyle) -> Unit) {
    val c = ctx()
    val look = LocalLook.current
    val pickImage = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            runCatching { c.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION) }
            onChange(s.copy(bg = BgKind.IMAGE, imageUri = uri.toString(), name = "Custom", dim = s.dim.coerceAtLeast(0.3f)))
        }
    }
    SectionLabel("Designs")
    LazyRow(contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        items(RingPresets) { p ->
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                RingPreview(p, 104.dp, selected = s.name == p.name) { onChange(p) }
                Spacer(Modifier.height(6.dp))
                Text(p.name, style = MaterialTheme.typography.labelMedium, color = if (s.name == p.name) look.accent else look.muted)
            }
        }
    }
    SectionLabel("Background")
    Panel {
        Row(Modifier.padding(horizontal = 20.dp, vertical = 14.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            BgKind.entries.forEach { k ->
                Pill(k.label, s.bg == k) {
                    if (k == BgKind.IMAGE) { app.cuki.security.Auth.expectReturn(); pickImage.launch(arrayOf("image/*")) }
                    else onChange(s.copy(bg = k, name = "Custom"))
                }
            }
        }
        RowDivider()
        DotRow(if (s.bg == BgKind.GRADIENT) "Top colour" else "Colour", BgPalette, s.color1) { onChange(s.copy(color1 = it, name = "Custom")) }
        if (s.bg == BgKind.GRADIENT) DotRow("Bottom colour", BgPalette, s.color2) { onChange(s.copy(color2 = it, name = "Custom")) }
        if (s.bg == BgKind.IMAGE) {
            SettingRow("Change image", onClick = { app.cuki.security.Auth.expectReturn(); pickImage.launch(arrayOf("image/*")) }, chevron = true)
            LabeledSlider("Darken image", s.dim, 0f..0.9f, "${(s.dim * 100).toInt()}%") { onChange(s.copy(dim = it, name = "Custom")) }
        }
    }
    SectionLabel("Text & buttons")
    Panel {
        DotRow("Text colour", listOf(0xFFFFFFFF, 0xFFF4F4F6, 0xFF111111, 0xFF000000), s.textColor) { onChange(s.copy(textColor = it, name = "Custom")) }
        DotRow("Slider colour", AccentPalette, s.accent) { onChange(s.copy(accent = it, name = "Custom")) }
        Row(Modifier.padding(horizontal = 20.dp, vertical = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ButtonShape.entries.forEach { b -> Pill(b.label, s.buttonShape == b) { onChange(s.copy(buttonShape = b, name = "Custom")) } }
        }
        LabeledSlider("Button transparency", 1f - s.buttonAlpha, 0f..0.95f, "${((1f - s.buttonAlpha) * 100).toInt()}%") {
            onChange(s.copy(buttonAlpha = 1f - it, name = "Custom"))
        }
    }
    SectionLabel("Preview")
    Box(Modifier.fillMaxWidth().padding(bottom = 8.dp), contentAlignment = Alignment.Center) { RingPreview(s, 200.dp) }
}

@Composable
fun DotRow(label: String, colors: List<Long>, value: Long, onPick: (Long) -> Unit) {
    Column(Modifier.padding(vertical = 10.dp)) {
        Text(label, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(horizontal = 20.dp))
        Spacer(Modifier.height(10.dp))
        LazyRow(contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            items(colors) { col -> ColorDot(Color(col.toInt()), value == col, 32.dp) { onPick(col) } }
        }
    }
}

/** Accent dot used in lists to hint an item's colour. */
@Composable
fun Dot(c: Color, size: Dp = 10.dp) = Box(Modifier.size(size).clip(CircleShape).background(c))

