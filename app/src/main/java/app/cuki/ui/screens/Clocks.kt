package app.cuki.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.cuki.data.Stopwatch
import app.cuki.data.Store
import app.cuki.data.WorldClock
import app.cuki.ui.ampm
import app.cuki.ui.components.GlassCard
import app.cuki.ui.components.RollingText
import app.cuki.ui.components.SectionTitle
import app.cuki.ui.components.bounceClick
import app.cuki.ui.components.rememberFrameNow
import app.cuki.ui.components.rememberNow
import app.cuki.ui.fmtDuration
import app.cuki.ui.fmtTime
import app.cuki.ui.gmtOffset
import app.cuki.ui.hourStr
import app.cuki.ui.theme.LocalLook
import app.cuki.ui.use24h
import app.cuki.ui.zoneCity
import app.cuki.ui.zoneName
import java.time.Instant
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.temporal.ChronoUnit
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun ClocksScreen(onSettings: () -> Unit) {
    var mode by rememberSaveable { mutableStateOf(0) }
    val look = LocalLook.current
    Column(Modifier.fillMaxSize()) {
        ScreenHeader(if (mode == 0) "World clock" else "Stopwatch", null, onSettings)
        Segmented(listOf("World", "Stopwatch"), mode, Modifier.padding(horizontal = 18.dp, vertical = 8.dp)) { mode = it }
        AnimatedContent(mode, transitionSpec = { (fadeIn(look.tween(250)) + scaleIn(initialScale = 0.96f)).togetherWith(fadeOut(look.tween(150))) }, label = "clk") {
            if (it == 0) WorldClocks() else StopwatchView()
        }
    }
}

@Composable
fun Segmented(options: List<String>, selected: Int, modifier: Modifier = Modifier, onSelect: (Int) -> Unit) {
    val look = LocalLook.current
    BoxWithConstraints(modifier.fillMaxWidth().height(46.dp).clip(CircleShape).background(look.card).border(1.dp, look.cardBorder, CircleShape).padding(4.dp)) {
        val w = maxWidth / options.size
        val x by animateDpAsState(w * selected, look.spring(stiff = 500f, damp = 0.75f), label = "seg")
        Box(Modifier.offset(x = x).width(w).fillMaxHeight().clip(CircleShape).background(Brush.linearGradient(listOf(look.accent, look.accent2))))
        Row(Modifier.fillMaxSize()) {
            options.forEachIndexed { i, o ->
                Box(Modifier.weight(1f).fillMaxHeight().clip(CircleShape).bounceClick(scaleDown = 0.95f) { onSelect(i) }, contentAlignment = Alignment.Center) {
                    Text(o, style = MaterialTheme.typography.labelLarge, color = if (i == selected) Color.White else MaterialTheme.colorScheme.onSurface)
                }
            }
        }
    }
}

@Composable
fun AnalogClock(epochMs: Long, zone: ZoneId, size: Dp, modifier: Modifier = Modifier) {
    val look = LocalLook.current
    val onS = MaterialTheme.colorScheme.onSurface
    val z = Instant.ofEpochMilli(epochMs).atZone(zone)
    val sec = z.second + z.nano / 1e9f
    val min = z.minute + sec / 60f
    val hr = (z.hour % 12) + min / 60f
    Canvas(modifier.size(size)) {
        val r = this.size.minDimension / 2
        val c = center
        drawCircle(Brush.radialGradient(listOf(look.accent.copy(alpha = 0.18f), look.accent.copy(alpha = 0.02f)), c, r), r)
        drawCircle(look.accent.copy(alpha = 0.35f), r - 2f, style = Stroke(3f))
        for (i in 0 until 60) {
            val a = Math.toRadians(i * 6.0 - 90)
            val major = i % 5 == 0
            val r1 = r * (if (major) 0.82f else 0.88f)
            val r2 = r * 0.93f
            drawLine(
                onS.copy(alpha = if (major) 0.8f else 0.25f),
                Offset(c.x + r1 * cos(a).toFloat(), c.y + r1 * sin(a).toFloat()), Offset(c.x + r2 * cos(a).toFloat(), c.y + r2 * sin(a).toFloat()),
                strokeWidth = if (major) 5f else 2.5f, cap = StrokeCap.Round,
            )
        }
        fun hand(deg: Float, len: Float, w: Float, col: Color, tail: Float = 0.12f) = rotate(deg, c) {
            drawLine(col, Offset(c.x, c.y + r * tail), Offset(c.x, c.y - r * len), strokeWidth = w, cap = StrokeCap.Round)
        }
        hand(hr * 30f, 0.5f, 12f, onS)
        hand(min * 6f, 0.72f, 8f, onS.copy(alpha = 0.85f))
        hand(sec * 6f, 0.8f, 3.5f, look.accent, 0.2f)
        drawCircle(look.accent, 9f, c)
        drawCircle(Color.White, 3.5f, c)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun WorldClocks() {
    val d by Store.state.collectAsState()
    val look = LocalLook.current
    val h24 = use24h()
    val frame = if (look.anim > 0 && look.a.showSeconds) rememberFrameNow() else rememberNow(1000)
    val zone = ZoneId.systemDefault()
    var adding by remember { mutableStateOf(false) }
    val local = Instant.ofEpochMilli(frame).atZone(zone)

    Box(Modifier.fillMaxSize()) {
        LazyColumn(contentPadding = PaddingValues(start = 18.dp, end = 18.dp, bottom = 190.dp)) {
            item {
                GlassCard(Modifier.fillMaxWidth().padding(top = 6.dp), tint = look.accent, padding = 20.dp) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        AnalogClock(frame, zone, 132.dp)
                        Spacer(Modifier.width(18.dp))
                        Column {
                            Text("Your time", style = MaterialTheme.typography.labelMedium, color = look.muted)
                            Row(verticalAlignment = Alignment.Bottom) {
                                RollingText(hourStr(local.toLocalTime(), h24) + ":" + "%02d".format(local.minute), MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.Normal))
                                if (!h24) Text(ampm(local.toLocalTime()), style = MaterialTheme.typography.labelLarge, color = look.muted, modifier = Modifier.padding(start = 4.dp, bottom = 6.dp))
                            }
                            Text(zoneCity(zone.id), style = MaterialTheme.typography.titleSmall)
                            Text("${zoneName(zone)}\n${gmtOffset(zone)} · detected automatically", style = MaterialTheme.typography.bodySmall, color = look.muted)
                        }
                    }
                }
            }
            item { SectionTitle("Around the world") }
            items(d.clocks, key = { it.zone }) { wc ->
                Box(Modifier.animateItem().padding(vertical = 5.dp)) { WorldRow(wc, frame, local, h24) }
            }
        }
        AddFab(Modifier.align(Alignment.BottomEnd), "City") { adding = true }
    }
    if (adding) {
        val sheet = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet({ adding = false }, sheetState = sheet, containerColor = MaterialTheme.colorScheme.surfaceContainerLow) {
            ZonePicker { z ->
                Store.update { s -> if (s.clocks.any { it.zone == z }) s else s.copy(clocks = s.clocks + WorldClock(z)) }
                adding = false
            }
        }
    }
}

@Composable
private fun WorldRow(wc: WorldClock, now: Long, local: ZonedDateTime, h24: Boolean) {
    val look = LocalLook.current
    val z = runCatching { ZoneId.of(wc.zone) }.getOrNull() ?: return
    val t = Instant.ofEpochMilli(now).atZone(z)
    val diffMin = (t.offset.totalSeconds - local.offset.totalSeconds) / 60
    val dayDiff = ChronoUnit.DAYS.between(local.toLocalDate(), t.toLocalDate())
    val dayTxt = when (dayDiff) { 0L -> "Today"; 1L -> "Tomorrow"; -1L -> "Yesterday"; else -> "" }
    val diffTxt = when {
        diffMin == 0 -> "Same time"
        diffMin % 60 == 0 -> (if (diffMin > 0) "+" else "−") + "${kotlin.math.abs(diffMin / 60)}h"
        else -> (if (diffMin > 0) "+" else "−") + "${kotlin.math.abs(diffMin) / 60}h ${kotlin.math.abs(diffMin) % 60}m"
    }
    val day = t.hour in 6..17
    GlassCard(Modifier.fillMaxWidth(), padding = 16.dp) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(44.dp).clip(CircleShape).background(if (day) Color(0xFFFFC857).copy(alpha = 0.2f) else Color(0xFF7C8CFF).copy(alpha = 0.2f)),
                contentAlignment = Alignment.Center,
            ) { Icon(if (day) Icons.Rounded.WbSunny else Icons.Rounded.Bedtime, null, tint = if (day) Color(0xFFFFB020) else Color(0xFF8C9BFF)) }
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(wc.label ?: zoneCity(wc.zone), style = MaterialTheme.typography.titleMedium)
                Text("$dayTxt, $diffTxt · ${gmtOffset(z)}", style = MaterialTheme.typography.bodySmall, color = look.muted)
            }
            Text(fmtTime(t.toLocalTime(), h24), style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Normal))
            Box(Modifier.padding(start = 6.dp).size(32.dp).clip(CircleShape).bounceClick {
                Store.update { s -> s.copy(clocks = s.clocks.filterNot { it.zone == wc.zone }) }
            }, contentAlignment = Alignment.Center) { Icon(Icons.Rounded.Close, "Remove", tint = look.muted, modifier = Modifier.size(18.dp)) }
        }
    }
}

private val allZones: List<String> by lazy {
    ZoneId.getAvailableZoneIds().filter { it.contains('/') && !it.startsWith("Etc/") && !it.startsWith("SystemV/") && !it.startsWith("US/") }
        .sortedBy { zoneCity(it) }
}

@Composable
private fun ZonePicker(onPick: (String) -> Unit) {
    val look = LocalLook.current
    var q by remember { mutableStateOf("") }
    val now = Instant.now()
    val list = remember(q) { if (q.isBlank()) allZones else allZones.filter { it.replace('_', ' ').contains(q.trim(), true) } }
    Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp).navigationBarsPadding()) {
        Text("Add a city", style = MaterialTheme.typography.headlineSmall)
        Spacer(Modifier.height(12.dp))
        OutlinedTextField(
            q, { q = it }, leadingIcon = { Icon(Icons.Rounded.Search, null) }, placeholder = { Text("Search city or region") },
            singleLine = true, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(18.dp),
            colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = look.accent, cursorColor = look.accent),
        )
        LazyColumn(Modifier.fillMaxWidth().height(460.dp).padding(top = 8.dp)) {
            items(list, key = { it }) { id ->
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).bounceClick(scaleDown = 0.98f) { onPick(id) }.padding(vertical = 12.dp, horizontal = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(zoneCity(id), style = MaterialTheme.typography.bodyLarge)
                        Text(id.substringBeforeLast('/').replace('_', ' '), style = MaterialTheme.typography.bodySmall, color = look.muted)
                    }
                    Text(gmtOffset(ZoneId.of(id), now), style = MaterialTheme.typography.labelMedium, color = look.accent)
                    Icon(Icons.Rounded.Add, null, tint = look.muted, modifier = Modifier.padding(start = 8.dp).size(18.dp))
                }
            }
        }
    }
}

@Composable
private fun StopwatchView() {
    val d by Store.state.collectAsState()
    val sw = d.stopwatch
    val look = LocalLook.current
    val now = if (sw.running) rememberFrameNow() else System.currentTimeMillis()
    val elapsed = sw.accumulated + if (sw.running) now - sw.startedAt else 0
    fun set(s: Stopwatch) = Store.update { it.copy(stopwatch = s) }

    LazyColumn(contentPadding = PaddingValues(start = 18.dp, end = 18.dp, bottom = 190.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        item {
            Box(Modifier.padding(vertical = 16.dp).size(270.dp), contentAlignment = Alignment.Center) {
                val track = look.muted.copy(alpha = 0.15f)
                Canvas(Modifier.fillMaxSize()) {
                    val sweep = (elapsed % 60_000) / 60_000f * 360f
                    drawArc(track, 0f, 360f, false, style = Stroke(16f, cap = StrokeCap.Round))
                    drawArc(Brush.sweepGradient(listOf(look.accent2, look.accent, look.accent2)), -90f, sweep, false, style = Stroke(16f, cap = StrokeCap.Round))
                    val a = Math.toRadians(sweep - 90.0)
                    val r = size.minDimension / 2
                    drawCircle(Color.White, 11f, Offset(center.x + r * cos(a).toFloat(), center.y + r * sin(a).toFloat()))
                    drawCircle(look.accent, 7f, Offset(center.x + r * cos(a).toFloat(), center.y + r * sin(a).toFloat()))
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(fmtDuration(elapsed), style = MaterialTheme.typography.displayMedium.copy(fontWeight = FontWeight.Light, fontSize = 54.sp))
                    Text(".%02d".format((elapsed / 10) % 100), style = MaterialTheme.typography.headlineSmall, color = look.accent)
                }
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(24.dp), verticalAlignment = Alignment.CenterVertically) {
                RoundAction(if (sw.running) Icons.Rounded.Flag else Icons.Rounded.Refresh, if (sw.running) "Lap" else "Reset", false, enabled = sw.running || elapsed > 0) {
                    if (sw.running) set(sw.copy(laps = sw.laps + elapsed)) else set(Stopwatch())
                }
                RoundAction(if (sw.running) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, if (sw.running) "Pause" else "Start", true, big = true) {
                    val t = System.currentTimeMillis()
                    if (sw.running) set(sw.copy(running = false, accumulated = sw.accumulated + (t - sw.startedAt)))
                    else set(sw.copy(running = true, startedAt = t))
                }
            }
        }
        if (sw.laps.isNotEmpty()) {
            val splits = sw.laps.mapIndexed { i, total -> total - (if (i == 0) 0 else sw.laps[i - 1]) }
            val best = splits.minOrNull(); val worst = splits.maxOrNull()
            item { SectionTitle("Laps") }
            itemsIndexed(splits.reversed(), key = { i, _ -> splits.size - i }) { i, s ->
                val n = splits.size - i
                val col = when { splits.size < 2 -> MaterialTheme.colorScheme.onSurface; s == best -> Color(0xFF34C77B); s == worst -> Color(0xFFFF6B81); else -> MaterialTheme.colorScheme.onSurface }
                Row(Modifier.animateItem().fillMaxWidth().padding(vertical = 8.dp, horizontal = 6.dp)) {
                    Text("Lap $n", Modifier.weight(1f), color = look.muted)
                    Text(fmtDuration(s, true), Modifier.weight(1f), color = col, fontWeight = FontWeight.Medium)
                    Text(fmtDuration(sw.laps[n - 1], true), color = look.muted)
                }
            }
        }
    }
}

@Composable
fun RoundAction(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, primary: Boolean, big: Boolean = false, enabled: Boolean = true, onClick: () -> Unit) {
    val look = LocalLook.current
    val size = if (big) 84.dp else 68.dp
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            Modifier.size(size).clip(CircleShape).bounceClick(enabled, scaleDown = 0.88f, onClick = onClick)
                .background(if (primary) Brush.linearGradient(listOf(look.accent, look.accent2)) else Brush.linearGradient(listOf(look.card, look.card)))
                .border(1.dp, if (primary) Color.Transparent else look.cardBorder, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            AnimatedContent(icon, transitionSpec = { (scaleIn(look.spring()) + fadeIn()).togetherWith(scaleOut() + fadeOut()) }, label = "ic") {
                Icon(it, label, tint = if (primary) Color.White else MaterialTheme.colorScheme.onSurface.copy(alpha = if (enabled) 1f else 0.35f), modifier = Modifier.size(size * 0.42f))
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(label, style = MaterialTheme.typography.labelMedium, color = look.muted)
    }
}
