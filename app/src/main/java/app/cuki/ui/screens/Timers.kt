package app.cuki.ui.screens

import android.media.RingtoneManager
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Tune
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.cuki.data.CukiTimer
import app.cuki.data.Store
import app.cuki.data.TimerState
import app.cuki.sched.RingService
import app.cuki.ui.components.ColorDot
import app.cuki.ui.components.GlassCard
import app.cuki.ui.components.GradientButton
import app.cuki.ui.components.Pill
import app.cuki.ui.components.SectionTitle
import app.cuki.ui.components.SoftButton
import app.cuki.ui.components.SoundPicker
import app.cuki.ui.components.VibePicker
import app.cuki.ui.components.VolumeRow
import app.cuki.ui.components.bounceClick
import app.cuki.ui.components.ctx
import app.cuki.ui.components.rememberFrameNow
import app.cuki.ui.fmtDuration
import app.cuki.ui.theme.LocalLook
import app.cuki.ui.theme.Palette
import app.cuki.ui.theme.color

private fun digitsToMs(d: String): Long {
    val p = d.padStart(6, '0')
    return (p.substring(0, 2).toLong() * 3600 + p.substring(2, 4).toLong() * 60 + p.substring(4, 6).toLong()) * 1000
}

fun startTimer(ms: Long, label: String = "") {
    if (ms <= 0) return
    val def = Store.now.defaults
    val palette = listOf(0xFFFF8A7CL, 0xFF7C8CFFL, 0xFF34D3A6L, 0xFFFFB547L, 0xFFC084FCL, 0xFF7FC8FFL)
    Store.upsertTimer(
        CukiTimer(
            Store.newId(), label, ms, TimerState.RUNNING, System.currentTimeMillis() + ms, ms, def.timerSound,
            color = palette[Store.now.timers.size % palette.size],
        )
    )
}

@Composable
fun TimersScreen(onSettings: () -> Unit) {
    val d by Store.state.collectAsState()
    val look = LocalLook.current
    var composing by rememberSaveable { mutableStateOf(d.timers.isEmpty()) }
    var editing by remember { mutableStateOf<CukiTimer?>(null) }
    val now = rememberFrameNow()

    LazyColumn(contentPadding = PaddingValues(start = 18.dp, end = 18.dp, bottom = 190.dp)) {
        item {
            ScreenHeader("Timers", if (d.timers.isEmpty()) "Countdowns that ring when done" else "${d.timers.count { it.state == TimerState.RUNNING }} running", onSettings, inset = 4.dp) {
                if (d.timers.isNotEmpty()) HeaderIcon(if (composing) Icons.Rounded.Close else Icons.Rounded.PlayArrow, if (composing) "Close new timer" else "New timer") { composing = !composing }
            }
        }
        item {
            AnimatedVisibility(composing || d.timers.isEmpty(), enter = expandVertically(look.spring()) + fadeIn(), exit = shrinkVertically(look.spring()) + fadeOut()) {
                Composer { ms, label -> startTimer(ms, label); composing = false }
            }
        }
        items(d.timers.sortedWith(compareBy({ it.state != TimerState.RINGING }, { it.state != TimerState.RUNNING }, { it.endAt })), key = { it.id }) { t ->
            Box(Modifier.animateItem().padding(vertical = 6.dp)) { TimerCard(t, now) { editing = t } }
        }
    }
    editing?.let { t -> TimerSettings(d.timers.firstOrNull { it.id == t.id } ?: t) { editing = null } }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Composer(onStart: (Long, String) -> Unit) {
    val look = LocalLook.current
    var digits by rememberSaveable { mutableStateOf("") }
    var label by rememberSaveable { mutableStateOf("") }
    val p = digits.padStart(6, '0')
    GlassCard(Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 6.dp), tint = look.accent, padding = 18.dp) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.Bottom) {
            listOf(p.substring(0, 2) to "h", p.substring(2, 4) to "m", p.substring(4, 6) to "s").forEachIndexed { i, (v, u) ->
                val active = digits.length > (4 - i * 2).coerceAtLeast(0) || (i == 2 && digits.isNotEmpty())
                Text(v, style = MaterialTheme.typography.displayMedium.copy(fontWeight = FontWeight.Light, fontSize = 50.sp),
                    color = if (active) MaterialTheme.colorScheme.onSurface else look.muted.copy(alpha = 0.5f))
                Text(u, style = MaterialTheme.typography.titleMedium, color = look.accent, modifier = Modifier.padding(start = 2.dp, end = 10.dp, bottom = 10.dp))
            }
        }
        Spacer(Modifier.height(8.dp))
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(listOf(1, 3, 5, 10, 15, 25, 30, 45, 60, 90)) { m ->
                Pill(if (m < 60) "${m}m" else "${m / 60}h${if (m % 60 > 0) " ${m % 60}m" else ""}", false) { onStart(m * 60_000L, label) }
            }
        }
        Spacer(Modifier.height(12.dp))
        val keys = listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "00", "0", "⌫")
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            keys.chunked(3).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    row.forEach { k ->
                        Box(
                            Modifier.weight(1f).height(54.dp).clip(RoundedCornerShape(16.dp)).bounceClick(scaleDown = 0.9f) {
                                digits = when (k) {
                                    "⌫" -> digits.dropLast(1)
                                    else -> (digits + k).trimStart('0').take(6)
                                }
                            }.background(look.card).border(1.dp, look.cardBorder, RoundedCornerShape(16.dp)),
                            contentAlignment = Alignment.Center,
                        ) {
                            if (k == "⌫") Icon(Icons.AutoMirrored.Rounded.Backspace, "Delete", Modifier.size(22.dp))
                            else Text(k, style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Medium))
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        OutlinedTextField(
            label, { label = it }, placeholder = { Text("Label (e.g. Pizza 🍕)") }, singleLine = true, modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp), colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = look.accent, cursorColor = look.accent),
        )
        Spacer(Modifier.height(12.dp))
        GradientButton("Start", Modifier.fillMaxWidth(), icon = Icons.Rounded.PlayArrow, enabled = digitsToMs(digits) > 0) {
            onStart(digitsToMs(digits), label.trim()); digits = ""; label = ""
        }
    }
}

@Composable
private fun TimerCard(t: CukiTimer, now: Long, onSettings: () -> Unit) {
    val look = LocalLook.current
    val context = ctx()
    val c = t.color.color()
    val remaining = when (t.state) {
        TimerState.RUNNING -> (t.endAt - now).coerceAtLeast(0)
        TimerState.RINGING -> 0
        else -> t.remainingMs
    }
    val progress = if (t.durationMs > 0) remaining.toFloat() / t.durationMs else 0f
    val inf = rememberInfiniteTransition(label = "ring")
    val pulse by inf.animateFloat(1f, 1.05f, infiniteRepeatable(tween(look.ms(500).coerceAtLeast(1)), RepeatMode.Reverse), label = "p")
    val ringing = t.state == TimerState.RINGING
    GlassCard(Modifier.fillMaxWidth().graphicsLayer { if (ringing) { scaleX = pulse; scaleY = pulse } }, tint = c, padding = 16.dp) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(92.dp), contentAlignment = Alignment.Center) {
                val track = look.muted.copy(alpha = 0.15f)
                Canvas(Modifier.fillMaxSize()) {
                    drawArc(track, 0f, 360f, false, style = Stroke(12f))
                    drawArc(Brush.sweepGradient(listOf(c.copy(alpha = 0.5f), c, c.copy(alpha = 0.5f))), -90f, 360f * progress, false, style = Stroke(12f, cap = StrokeCap.Round))
                }
                Text("${(progress * 100).toInt()}%", style = MaterialTheme.typography.labelMedium, color = look.muted)
            }
            Spacer(Modifier.width(16.dp))
            Column(Modifier.weight(1f)) {
                Text(t.label.ifBlank { "Timer · " + fmtDuration(t.durationMs) }, style = MaterialTheme.typography.titleSmall, color = look.muted, maxLines = 1)
                Text(if (ringing) "Time's up!" else fmtDuration(remaining + 999), style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.Normal, fontSize = 38.sp),
                    color = if (ringing) c else MaterialTheme.colorScheme.onSurface)
            }
            Box(Modifier.size(36.dp).clip(CircleShape).bounceClick(onClick = onSettings), contentAlignment = Alignment.Center) {
                Icon(Icons.Rounded.Tune, "Customise", tint = look.muted, modifier = Modifier.size(20.dp))
            }
        }
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            when (t.state) {
                TimerState.RUNNING -> SoftButton("Pause", icon = Icons.Rounded.Pause, color = c) {
                    Store.upsertTimer(t.copy(state = TimerState.PAUSED, remainingMs = (t.endAt - System.currentTimeMillis()).coerceAtLeast(0)))
                }
                TimerState.RINGING -> SoftButton("Stop", icon = Icons.Rounded.Stop, color = c) {
                    if (RingService.current.value?.id == t.id) RingService.dismiss(context)
                    else Store.upsertTimer(t.copy(state = TimerState.IDLE, remainingMs = t.durationMs))
                }
                else -> SoftButton("Start", icon = Icons.Rounded.PlayArrow, color = c) {
                    Store.upsertTimer(t.copy(state = TimerState.RUNNING, endAt = System.currentTimeMillis() + t.remainingMs))
                }
            }
            SoftButton("+1:00", color = c) {
                when (t.state) {
                    TimerState.RUNNING -> Store.upsertTimer(t.copy(endAt = t.endAt + 60_000, durationMs = t.durationMs + 60_000))
                    TimerState.RINGING ->
                        if (RingService.current.value?.id == t.id) RingService.timerPlus(context, 60_000)
                        else Store.upsertTimer(t.copy(state = TimerState.RUNNING, endAt = System.currentTimeMillis() + 60_000, remainingMs = 60_000))
                    else -> Store.upsertTimer(t.copy(remainingMs = t.remainingMs + 60_000, durationMs = t.durationMs + 60_000))
                }
            }
            if (t.state == TimerState.PAUSED) SoftButton("", icon = Icons.Rounded.Refresh, color = c) {
                Store.upsertTimer(t.copy(state = TimerState.IDLE, remainingMs = t.durationMs))
            }
            Spacer(Modifier.weight(1f))
            SoftButton("", icon = Icons.Rounded.DeleteOutline, color = MaterialTheme.colorScheme.error) { Store.deleteTimer(t.id) }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun TimerSettings(t: CukiTimer, onClose: () -> Unit) {
    val look = LocalLook.current
    val sheet = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var label by remember { mutableStateOf(t.label) }
    ModalBottomSheet(onClose, sheetState = sheet, containerColor = MaterialTheme.colorScheme.surfaceContainerLow) {
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 22.dp).navigationBarsPadding()) {
            Text("Customise timer", style = MaterialTheme.typography.headlineSmall)
            Spacer(Modifier.height(12.dp))
            OutlinedTextField(
                label, { label = it; Store.upsertTimer(t.copy(label = it)) }, label = { Text("Label") }, singleLine = true, modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp), colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = look.accent, cursorColor = look.accent),
            )
            SectionTitle("Sound")
            SoundPicker(t.sound, RingtoneManager.TYPE_ALARM) { Store.upsertTimer(t.copy(sound = it)) }
            VolumeRow(t.sound) { Store.upsertTimer(t.copy(sound = it)) }
            SectionTitle("Vibration")
            VibePicker(t.sound.vibe) { Store.upsertTimer(t.copy(sound = t.sound.copy(vibe = it))) }
            SectionTitle("Colour")
            FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Palette.dropLast(2).forEach { c -> ColorDot(c.color(), t.color == c, 30.dp) { Store.upsertTimer(t.copy(color = c)) } }
            }
            Spacer(Modifier.height(28.dp))
        }
    }
}
