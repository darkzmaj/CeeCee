package app.cuki.ui.screens

import android.media.RingtoneManager
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.cuki.data.CukiTimer
import app.cuki.data.RingStyle
import app.cuki.data.Stopwatch
import app.cuki.data.Store
import app.cuki.data.TimerState
import app.cuki.sched.RingService
import app.cuki.ui.components.Panel
import app.cuki.ui.components.Pill
import app.cuki.ui.components.PrimaryButton
import app.cuki.ui.components.RingPreview
import app.cuki.ui.components.RingStyleEditor
import app.cuki.ui.components.RowDivider
import app.cuki.ui.components.Segmented
import app.cuki.ui.components.SoftButton
import app.cuki.ui.components.SoundRow
import app.cuki.ui.components.VibeRow
import app.cuki.ui.components.VolumeRows
import app.cuki.ui.components.WheelPicker
import app.cuki.ui.components.ctx
import app.cuki.ui.components.rememberFrameNow
import app.cuki.ui.components.rememberNow
import app.cuki.ui.fmtDuration
import app.cuki.ui.theme.LocalLook

private val tabular = "tnum"

@Composable
fun StopwatchScreen(onSettings: () -> Unit) {
    var mode by rememberSaveable { mutableIntStateOf(if (Store.now.timers.any { it.state != TimerState.IDLE }) 1 else 0) }
    Column(Modifier.fillMaxSize()) {
        PageHeader("Stopwatch", onSettings)
        Segmented(listOf("Stopwatch", "Timer"), mode, Modifier.padding(horizontal = 24.dp, vertical = 6.dp)) { mode = it }
        if (mode == 0) StopwatchView() else TimerView()
    }
}

// ---------------------------------------------------------------- stopwatch

@Composable
private fun StopwatchView() {
    val d by Store.state.collectAsState()
    val sw = d.stopwatch
    val look = LocalLook.current
    val now = if (sw.running) rememberFrameNow() else System.currentTimeMillis()
    val elapsed = sw.accumulated + if (sw.running) now - sw.startedAt else 0
    fun set(s: Stopwatch) = Store.update { it.copy(stopwatch = s) }
    val digits = MaterialTheme.typography.displayLarge.copy(fontSize = 64.sp, fontWeight = FontWeight.Light, fontFeatureSettings = tabular)

    Column(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxWidth().padding(top = 36.dp, bottom = 20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Row(verticalAlignment = Alignment.Bottom) {
                Text(fmtDuration(elapsed), style = digits)
                Text(".%02d".format((elapsed / 10) % 100), style = digits.copy(fontSize = 40.sp), color = look.muted, modifier = Modifier.padding(bottom = 6.dp))
            }
        }
        if (sw.laps.isNotEmpty()) {
            val splits = sw.laps.mapIndexed { i, total -> total - (if (i == 0) 0 else sw.laps[i - 1]) }
            val best = splits.minOrNull(); val worst = splits.maxOrNull()
            val small = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = tabular)
            Row(Modifier.fillMaxWidth().padding(horizontal = 28.dp, vertical = 8.dp)) {
                listOf("Lap", "Lap times", "Overall time").forEachIndexed { i, h ->
                    Text(h, Modifier.weight(1f), style = MaterialTheme.typography.labelMedium, color = look.muted, textAlign = if (i == 0) TextAlign.Start else TextAlign.End)
                }
            }
            LazyColumn(Modifier.weight(1f), contentPadding = PaddingValues(horizontal = 28.dp)) {
                itemsIndexed(splits.reversed(), key = { i, _ -> splits.size - i }) { i, s ->
                    val n = splits.size - i
                    val col = when { splits.size < 2 -> MaterialTheme.colorScheme.onSurface; s == best -> Color(0xFF2FAF5F); s == worst -> Color(0xFFE5484D); else -> MaterialTheme.colorScheme.onSurface }
                    Row(Modifier.fillMaxWidth().padding(vertical = 10.dp)) {
                        Text("%02d".format(n), Modifier.weight(1f), style = small, color = look.muted)
                        Text(fmtDuration(s, true), Modifier.weight(1f), style = small, color = col, textAlign = TextAlign.End)
                        Text(fmtDuration(sw.laps[n - 1], true), Modifier.weight(1f), style = small, textAlign = TextAlign.End)
                    }
                }
            }
        } else Spacer(Modifier.weight(1f))
        Row(Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            when {
                sw.running -> {
                    SoftButton("Lap", Modifier.weight(1f)) { set(sw.copy(laps = sw.laps + elapsed)) }
                    PrimaryButton("Stop", Modifier.weight(1f), color = Color(0xFFE5484D)) {
                        set(sw.copy(running = false, accumulated = sw.accumulated + (System.currentTimeMillis() - sw.startedAt)))
                    }
                }
                elapsed > 0 -> {
                    SoftButton("Reset", Modifier.weight(1f)) { set(Stopwatch()) }
                    PrimaryButton("Resume", Modifier.weight(1f)) { set(sw.copy(running = true, startedAt = System.currentTimeMillis())) }
                }
                else -> PrimaryButton("Start", Modifier.weight(1f)) { set(sw.copy(running = true, startedAt = System.currentTimeMillis())) }
            }
        }
    }
}

// ---------------------------------------------------------------- timer

fun startTimer(ms: Long, label: String = "", style: RingStyle = RingStyle()) {
    if (ms <= 0) return
    Store.upsertTimer(CukiTimer(Store.newId(), label, ms, TimerState.RUNNING, System.currentTimeMillis() + ms, ms, style = style))
}

@Composable
private fun TimerView() {
    val d by Store.state.collectAsState()
    var composing by rememberSaveable { mutableStateOf(false) }
    val showComposer = composing || d.timers.isEmpty()
    val overlay = LocalOverlay.current
    val now = rememberNow(250)
    if (showComposer) TimerComposer(onCancel = if (d.timers.isNotEmpty()) ({ composing = false }) else null) { composing = false }
    else LazyColumn(contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 8.dp, bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        val sorted = d.timers.sortedWith(compareBy({ it.state != TimerState.RINGING }, { it.state != TimerState.RUNNING }, { it.endAt }))
        itemsIndexed(sorted, key = { _, t -> t.id }) { i, t ->
            Box(Modifier.animateItem()) { TimerCard(t, now, big = i == 0) { overlay.value = { TimerSettings(t.id) { overlay.value = null } } } }
        }
        item {
            Box(Modifier.fillMaxWidth().padding(top = 6.dp), contentAlignment = Alignment.Center) {
                SoftButton("Add timer", icon = Icons.Rounded.Add) { composing = true }
            }
        }
    }
}

@Composable
private fun TimerComposer(onCancel: (() -> Unit)?, onStarted: () -> Unit) {
    val look = LocalLook.current
    var h by rememberSaveable { mutableIntStateOf(0) }
    var m by rememberSaveable { mutableIntStateOf(5) }
    var s by rememberSaveable { mutableIntStateOf(0) }
    var label by rememberSaveable { mutableStateOf("") }
    val ms = ((h * 60L + m) * 60 + s) * 1000
    Column(Modifier.fillMaxSize()) {
        LazyColumn(Modifier.weight(1f), contentPadding = PaddingValues(horizontal = 12.dp)) {
            item {
                Panel(Modifier.padding(top = 8.dp)) {
                    Row(Modifier.fillMaxWidth().padding(top = 12.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
                        listOf("Hours", "Minutes", "Seconds").forEach { Text(it, style = MaterialTheme.typography.labelMedium, color = look.muted) }
                    }
                    Row(Modifier.fillMaxWidth().padding(bottom = 10.dp), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                        val st = MaterialTheme.typography.displayMedium.copy(fontWeight = FontWeight.Light)
                        WheelPicker(100, h, { h = it }, Modifier.width(96.dp), st)
                        Text(":", style = st)
                        WheelPicker(60, m, { m = it }, Modifier.width(96.dp), st)
                        Text(":", style = st)
                        WheelPicker(60, s, { s = it }, Modifier.width(96.dp), st)
                    }
                }
            }
            item {
                LazyRow(Modifier.padding(vertical = 14.dp), contentPadding = PaddingValues(horizontal = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(listOf(1, 3, 5, 10, 15, 30, 45, 60)) { p ->
                        Pill(if (p < 60) "$p min" else "1 hour", h * 60 + m == p && s == 0) { h = p / 60; m = p % 60; s = 0 }
                    }
                }
            }
            item {
                Panel {
                    OutlinedTextField(
                        label, { label = it }, placeholder = { Text("Timer name") }, singleLine = true,
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp),
                        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = Color.Transparent, unfocusedBorderColor = Color.Transparent, cursorColor = look.accent),
                    )
                }
            }
        }
        Row(Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            if (onCancel != null) SoftButton("Cancel", Modifier.weight(1f), onClick = onCancel)
            PrimaryButton("Start", Modifier.weight(1f), enabled = ms > 0) { startTimer(ms, label.trim()); label = ""; onStarted() }
        }
    }
}

@Composable
private fun TimerCard(t: CukiTimer, now: Long, big: Boolean, onSettings: () -> Unit) {
    val look = LocalLook.current
    val context = ctx()
    val remaining = when (t.state) {
        TimerState.RUNNING -> (t.endAt - now).coerceAtLeast(0)
        TimerState.RINGING -> 0
        else -> t.remainingMs
    }
    val progress = if (t.durationMs > 0) remaining.toFloat() / t.durationMs else 0f
    val ringing = t.state == TimerState.RINGING
    val ringSize = if (big) 240.dp else 72.dp
    val track = look.muted.copy(alpha = 0.15f)
    val accent = look.accent
    Panel(padding = 18.dp) {
        @Composable fun ring() = Box(Modifier.size(ringSize), contentAlignment = Alignment.Center) {
            Canvas(Modifier.fillMaxSize()) {
                val w = if (big) 14f else 8f
                drawArc(track, 0f, 360f, false, style = Stroke(w))
                drawArc(accent, -90f, 360f * progress, false, style = Stroke(w, cap = StrokeCap.Round))
            }
            if (big) Column(horizontalAlignment = Alignment.CenterHorizontally) {
                if (t.label.isNotBlank()) Text(t.label, style = MaterialTheme.typography.bodyMedium, color = look.muted, maxLines = 1)
                Text(if (ringing) "Time's up" else fmtDuration(remaining + 999),
                    style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.Light, fontFeatureSettings = tabular))
                Text(fmtDuration(t.durationMs), style = MaterialTheme.typography.bodySmall, color = look.muted)
            }
        }
        if (big) Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) { ring() }
        else Row(verticalAlignment = Alignment.CenterVertically) {
            ring()
            Column(Modifier.weight(1f).padding(start = 16.dp)) {
                Text(t.label.ifBlank { "Timer · " + fmtDuration(t.durationMs) }, style = MaterialTheme.typography.bodyMedium, color = look.muted, maxLines = 1)
                Text(if (ringing) "Time's up" else fmtDuration(remaining + 999),
                    style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Light, fontFeatureSettings = tabular))
            }
        }
        Spacer(Modifier.height(14.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            when (t.state) {
                TimerState.RUNNING -> PrimaryButton("Pause", Modifier.weight(1f)) {
                    Store.upsertTimer(t.copy(state = TimerState.PAUSED, remainingMs = (t.endAt - System.currentTimeMillis()).coerceAtLeast(0)))
                }
                TimerState.RINGING -> PrimaryButton("Stop", Modifier.weight(1f)) {
                    if (RingService.current.value?.id == t.id) RingService.dismiss(context)
                    else Store.upsertTimer(t.copy(state = TimerState.IDLE, remainingMs = t.durationMs))
                }
                else -> PrimaryButton(if (t.state == TimerState.PAUSED) "Resume" else "Start", Modifier.weight(1f)) {
                    Store.upsertTimer(t.copy(state = TimerState.RUNNING, endAt = System.currentTimeMillis() + t.remainingMs))
                }
            }
            SoftButton("+1 min") {
                when (t.state) {
                    TimerState.RUNNING -> Store.upsertTimer(t.copy(endAt = t.endAt + 60_000, durationMs = t.durationMs + 60_000))
                    TimerState.RINGING ->
                        if (RingService.current.value?.id == t.id) RingService.timerPlus(context, 60_000)
                        else Store.upsertTimer(t.copy(state = TimerState.RUNNING, endAt = System.currentTimeMillis() + 60_000, remainingMs = 60_000))
                    else -> Store.upsertTimer(t.copy(remainingMs = t.remainingMs + 60_000, durationMs = t.durationMs + 60_000))
                }
            }
            if (t.state == TimerState.PAUSED) SoftButton("Reset") { Store.upsertTimer(t.copy(state = TimerState.IDLE, remainingMs = t.durationMs)) }
            IconButton(onSettings) { Icon(Icons.Rounded.MoreVert, "Timer settings", tint = look.muted) }
        }
    }
}

@Composable
private fun TimerSettings(id: String, onClose: () -> Unit) {
    val d by Store.state.collectAsState()
    val t = d.timers.firstOrNull { it.id == id } ?: return
    val context = ctx()
    val look = LocalLook.current
    var designing by remember { mutableStateOf(false) }
    if (designing) {
        FullPage("Ring screen", { designing = false }) { item { RingStyleEditor(t.style) { Store.upsertTimer(t.copy(style = it)) } } }
        return
    }
    FullPage("Timer settings", onClose) {
        item {
            Panel(Modifier.padding(vertical = 6.dp)) {
                OutlinedTextField(
                    t.label, { Store.upsertTimer(t.copy(label = it)) }, placeholder = { Text("Timer name") }, singleLine = true,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp),
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = Color.Transparent, unfocusedBorderColor = Color.Transparent, cursorColor = look.accent),
                )
                RowDivider()
                SoundRow(t.sound, RingtoneManager.TYPE_ALARM, "Timer sound") { Store.upsertTimer(t.copy(sound = it)) }
                RowDivider()
                VibeRow(t.sound.vibe) { Store.upsertTimer(t.copy(sound = t.sound.copy(vibe = it))) }
                RowDivider()
                VolumeRows(t.sound) { Store.upsertTimer(t.copy(sound = it)) }
            }
        }
        item {
            Panel(Modifier.padding(vertical = 6.dp), onClick = { designing = true }) {
                Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    RingPreview(t.style, 64.dp)
                    Column(Modifier.weight(1f).padding(start = 16.dp)) {
                        Text("Ring screen design", style = MaterialTheme.typography.bodyLarge)
                        Text(t.style.name, style = MaterialTheme.typography.bodyMedium, color = look.accent)
                    }
                }
            }
        }
        item {
            Box(Modifier.fillMaxWidth().padding(top = 10.dp), contentAlignment = Alignment.Center) {
                SoftButton("Delete timer", icon = Icons.Rounded.DeleteOutline, color = MaterialTheme.colorScheme.error) {
                    if (RingService.current.value?.id == t.id) RingService.dismiss(context)
                    Store.deleteTimer(t.id); onClose()
                }
            }
        }
    }
}
