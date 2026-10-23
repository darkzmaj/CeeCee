package app.cuki.ui.screens

import android.media.RingtoneManager
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AlarmOff
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.cuki.data.Alarm
import app.cuki.data.Store
import app.cuki.data.WorldClock
import app.cuki.data.nextTrigger
import app.cuki.ui.ampm
import app.cuki.ui.components.CSwitch
import app.cuki.ui.components.ChoiceDialog
import app.cuki.ui.components.EmptyState
import app.cuki.ui.components.HeaderIcon
import app.cuki.ui.components.Panel
import app.cuki.ui.components.RingPreview
import app.cuki.ui.components.RingStyleEditor
import app.cuki.ui.components.RowDivider
import app.cuki.ui.components.Segmented
import app.cuki.ui.components.SettingRow
import app.cuki.ui.components.SoftButton
import app.cuki.ui.components.SoundRow
import app.cuki.ui.components.SwitchRow
import app.cuki.ui.components.VibeRow
import app.cuki.ui.components.VolumeRows
import app.cuki.ui.components.WheelPicker
import app.cuki.ui.components.rememberFrameNow
import app.cuki.ui.components.rememberNow
import app.cuki.ui.countdownText
import app.cuki.ui.fmtTime
import app.cuki.ui.gmtOffset
import app.cuki.ui.hourStr
import app.cuki.ui.theme.LocalLook
import app.cuki.ui.use24h
import app.cuki.ui.zoneCity
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.time.temporal.ChronoUnit
import java.util.Locale
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun ClockScreen(onSettings: () -> Unit) {
    var mode by rememberSaveable { mutableStateOf(0) }
    val overlay = LocalOverlay.current
    Column(Modifier.fillMaxSize()) {
        PageHeader("Clock", onSettings) {
            HeaderIcon(Icons.Rounded.Add, if (mode == 0) "Add alarm" else "Add city") {
                if (mode == 0) overlay.value = { AlarmEditor(null) { overlay.value = null } }
                else overlay.value = {
                    CityPicker({ overlay.value = null }) { z ->
                        Store.update { s -> if (s.clocks.any { it.zone == z }) s else s.copy(clocks = s.clocks + WorldClock(z)) }
                        overlay.value = null
                    }
                }
            }
        }
        Segmented(listOf("Alarms", "World clock"), mode, Modifier.padding(horizontal = 24.dp, vertical = 6.dp)) { mode = it }
        if (mode == 0) AlarmList() else WorldClockList()
    }
}

// ---------------------------------------------------------------- alarms

@Composable
private fun AlarmList() {
    val d by Store.state.collectAsState()
    val now = rememberNow(1000)
    val h24 = use24h()
    val look = LocalLook.current
    val overlay = LocalOverlay.current
    val next = d.alarms.mapNotNull { a -> a.nextTrigger(now)?.let { a to it } }.minByOrNull { it.second }
    val sorted = remember(d.alarms) { d.alarms.sortedBy { it.hour * 60 + it.minute } }

    LazyColumn(contentPadding = PaddingValues(start = 12.dp, end = 12.dp, bottom = 24.dp)) {
        item {
            Column(Modifier.fillMaxWidth().height(200.dp).padding(horizontal = 24.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                if (next == null) Text("All alarms are off", style = MaterialTheme.typography.headlineSmall, textAlign = TextAlign.Center)
                else {
                    Text("Alarm in\n" + countdownText(next.second - now), style = MaterialTheme.typography.headlineSmall, textAlign = TextAlign.Center)
                    Spacer(Modifier.height(8.dp))
                    val at = LocalDateTime.ofInstant(Instant.ofEpochMilli(next.second), ZoneId.systemDefault())
                    Text(at.format(DateTimeFormatter.ofPattern("EEE, d MMM")) + " " + fmtTime(at, h24), style = MaterialTheme.typography.bodyLarge, color = look.muted)
                }
            }
        }
        if (d.alarms.isEmpty()) item { EmptyState(Icons.Rounded.AlarmOff, "No alarms", "Tap + to add one") }
        items(sorted, key = { it.id }) { a ->
            Box(Modifier.animateItem().padding(vertical = 5.dp)) {
                AlarmCard(a, h24, now) { overlay.value = { AlarmEditor(a.id) { overlay.value = null } } }
            }
        }
    }
}

@Composable
private fun AlarmCard(a: Alarm, h24: Boolean, now: Long, onOpen: () -> Unit) {
    val look = LocalLook.current
    val fg = if (a.enabled) MaterialTheme.colorScheme.onSurface else look.muted
    Panel(onClick = onOpen) {
        Row(Modifier.padding(horizontal = 22.dp, vertical = 18.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                if (a.label.isNotBlank()) Text(a.label, style = MaterialTheme.typography.bodyMedium, color = look.muted, maxLines = 1)
                Row(verticalAlignment = Alignment.Bottom) {
                    val t = LocalTime.of(a.hour, a.minute)
                    if (!h24) Text(ampm(t), style = MaterialTheme.typography.titleMedium, color = fg, modifier = Modifier.padding(end = 6.dp, bottom = 8.dp))
                    Text(hourStr(t, h24) + ":" + "%02d".format(a.minute), style = MaterialTheme.typography.displaySmall.copy(fontSize = 44.sp, fontWeight = FontWeight.Light), color = fg)
                }
            }
            if (a.days.isEmpty()) {
                val at = a.nextTrigger(now)
                val txt = at?.let { val day = LocalDateTime.ofInstant(Instant.ofEpochMilli(it), ZoneId.systemDefault()).toLocalDate(); app.cuki.ui.dayLabel(day) }
                    ?: (if (LocalTime.now().isBefore(LocalTime.of(a.hour, a.minute))) "Today" else "Tomorrow")
                Text(txt, style = MaterialTheme.typography.bodyMedium, color = look.muted, modifier = Modifier.padding(end = 16.dp))
            } else Row(Modifier.padding(end = 14.dp), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                DayOfWeek.entries.forEach { dw ->
                    val on = dw.value in a.days
                    Text(dw.getDisplayName(TextStyle.NARROW, Locale.getDefault()), style = MaterialTheme.typography.labelMedium.copy(fontWeight = if (on) FontWeight.Bold else FontWeight.Normal),
                        color = if (on && a.enabled) look.accent else look.muted.copy(alpha = if (on) 0.9f else 0.45f))
                }
            }
            CSwitch(a.enabled, { Store.upsertAlarm(a.copy(enabled = it, skipNext = null, snoozedUntil = null)) })
        }
    }
}

/** Full-screen alarm editor. id == null creates a new alarm. */
@Composable
fun AlarmEditor(id: String?, onClose: () -> Unit) {
    val look = LocalLook.current
    val h24 = use24h()
    val existing = remember { Store.now.alarms.firstOrNull { it.id == id } }
    val initial = remember {
        existing ?: LocalTime.now().plusHours(1).withMinute(0).let { Alarm("", it.hour, it.minute) }
    }
    var a by remember { mutableStateOf(initial) }
    var designing by remember { mutableStateOf(false) }
    var snoozeDlg by remember { mutableStateOf(false) }
    var silenceDlg by remember { mutableStateOf(false) }
    val now = rememberNow(1000)
    fun save() { Store.upsertAlarm(a.copy(id = a.id.ifEmpty { Store.newId() }, enabled = true, skipNext = null, snoozedUntil = null)); onClose() }

    if (designing) {
        FullPage("Ring screen", { designing = false }) { item { RingStyleEditor(a.style) { a = a.copy(style = it) } } }
        return
    }
    FullPage(if (existing == null) "Add alarm" else "Edit alarm", onClose, bottomBar = { EditorBar(onClose, ::save) }) {
        item {
            val preview = a.copy(enabled = true, skipNext = null, snoozedUntil = null).nextTrigger(now)
            Text(
                preview?.let { "Alarm in " + countdownText(it - now) } ?: "", style = MaterialTheme.typography.titleMedium, color = look.muted,
                textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 4.dp),
            )
            Panel(Modifier.padding(vertical = 6.dp)) {
                Row(Modifier.fillMaxWidth().padding(vertical = 10.dp), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                    val style = MaterialTheme.typography.displayMedium.copy(fontWeight = FontWeight.Light)
                    if (h24) WheelPicker(24, a.hour, { a = a.copy(hour = it) }, Modifier.width(100.dp), style)
                    else {
                        WheelPicker(12, (a.hour + 11) % 12, { v -> a = a.copy(hour = (v + 1) % 12 + if (a.hour >= 12) 12 else 0) }, Modifier.width(100.dp), style) { "%d".format(it + 1) }
                    }
                    Text(":", style = style, modifier = Modifier.padding(horizontal = 6.dp))
                    WheelPicker(60, a.minute, { a = a.copy(minute = it) }, Modifier.width(100.dp), style)
                    if (!h24) Column(Modifier.padding(start = 14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("AM" to false, "PM" to true).forEach { (l, pm) ->
                            val sel = (a.hour >= 12) == pm
                            Text(
                                l, style = MaterialTheme.typography.titleMedium, color = if (sel) look.accent else look.muted,
                                modifier = Modifier.clip(RoundedCornerShape(10.dp)).clickable { if (!sel) a = a.copy(hour = (a.hour + 12) % 24) }
                                    .semantics { selected = sel }.padding(horizontal = 10.dp, vertical = 6.dp),
                            )
                        }
                    }
                }
                RowDivider()
                Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                    DayOfWeek.entries.forEach { dw ->
                        val on = dw.value in a.days
                        Box(
                            Modifier.size(38.dp).clip(CircleShape).background(if (on) look.accent else look.muted.copy(alpha = 0.1f))
                                .clickable { a = a.copy(days = if (on) a.days - dw.value else a.days + dw.value) }.semantics { selected = on },
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(dw.getDisplayName(TextStyle.NARROW, Locale.getDefault()), style = MaterialTheme.typography.labelLarge,
                                color = if (on) look.onAccent else MaterialTheme.colorScheme.onSurface)
                        }
                    }
                }
            }
        }
        item {
            Panel(Modifier.padding(vertical = 6.dp)) {
                OutlinedTextField(
                    a.label, { a = a.copy(label = it) }, placeholder = { Text("Alarm name") }, singleLine = true,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = androidx.compose.ui.graphics.Color.Transparent, unfocusedBorderColor = androidx.compose.ui.graphics.Color.Transparent,
                        cursorColor = look.accent,
                    ),
                )
                RowDivider()
                SoundRow(a.sound, RingtoneManager.TYPE_ALARM, "Alarm sound") { a = a.copy(sound = it) }
                RowDivider()
                VibeRow(a.sound.vibe) { a = a.copy(sound = a.sound.copy(vibe = it)) }
                RowDivider()
                VolumeRows(a.sound) { a = a.copy(sound = it) }
                RowDivider()
                SettingRow("Snooze", if (a.snoozeEnabled) "${a.snoozeMin} minutes" else "Off", onClick = { snoozeDlg = true }) {
                    Spacer(Modifier.width(12.dp)); CSwitch(a.snoozeEnabled, { a = a.copy(snoozeEnabled = it) })
                }
                RowDivider()
                SettingRow("Stop ringing after", "${a.autoSilenceMin} minutes", onClick = { silenceDlg = true })
            }
        }
        item {
            Panel(Modifier.padding(vertical = 6.dp), onClick = { designing = true }) {
                Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    RingPreview(a.style, 64.dp)
                    Column(Modifier.weight(1f).padding(start = 16.dp)) {
                        Text("Ring screen design", style = MaterialTheme.typography.bodyLarge)
                        Text(a.style.name, style = MaterialTheme.typography.bodyMedium, color = look.accent)
                        Text("Background, colours, buttons, transparency", style = MaterialTheme.typography.bodySmall, color = look.muted)
                    }
                }
            }
        }
        if (existing != null) item {
            Column(Modifier.fillMaxWidth().padding(top = 10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                if (a.days.isNotEmpty() && existing.enabled) {
                    val skipping = existing.skipNext != null
                    SettingRow(if (skipping) "Don't skip next alarm" else "Skip next alarm", onClick = {
                        Store.upsertAlarm(if (skipping) existing.copy(skipNext = null) else existing.copy(skipNext = existing.nextTrigger(System.currentTimeMillis())))
                        onClose()
                    })
                }
                SoftButton("Delete alarm", icon = Icons.Rounded.DeleteOutline, color = MaterialTheme.colorScheme.error) { Store.deleteAlarm(existing.id); onClose() }
            }
        }
    }
    if (snoozeDlg) ChoiceDialog("Snooze interval", listOf(1, 3, 5, 10, 15, 30), a.snoozeMin, { "$it minutes" }, { snoozeDlg = false }) {
        a = a.copy(snoozeMin = it, snoozeEnabled = true); snoozeDlg = false
    }
    if (silenceDlg) ChoiceDialog("Stop ringing after", listOf(1, 5, 10, 15, 30), a.autoSilenceMin, { "$it minutes" }, { silenceDlg = false }) {
        a = a.copy(autoSilenceMin = it); silenceDlg = false
    }
}

// ---------------------------------------------------------------- world clock

@Composable
fun AnalogClock(zone: ZoneId, size: Dp, modifier: Modifier = Modifier) {
    val look = LocalLook.current
    val onS = MaterialTheme.colorScheme.onSurface
    // Frame-timed so the second hand sweeps smoothly; falls back to per-second ticks when motion is off.
    val now = if (look.anim > 0f) rememberFrameNow() else rememberNow(1000)
    val z = Instant.ofEpochMilli(now).atZone(zone)
    val sec = z.second + z.nano / 1e9f
    val min = z.minute + sec / 60f
    val hr = (z.hour % 12) + min / 60f
    Canvas(modifier.size(size)) {
        val r = this.size.minDimension / 2
        val c = center
        drawCircle(look.card.copy(alpha = 1f), r)
        for (i in 0 until 12) {
            val ang = Math.toRadians(i * 30.0 - 90)
            val r1 = r * 0.84f; val r2 = r * 0.92f
            drawLine(onS.copy(alpha = 0.5f), Offset(c.x + r1 * cos(ang).toFloat(), c.y + r1 * sin(ang).toFloat()),
                Offset(c.x + r2 * cos(ang).toFloat(), c.y + r2 * sin(ang).toFloat()), strokeWidth = 4f, cap = StrokeCap.Round)
        }
        fun hand(deg: Float, len: Float, w: Float, col: androidx.compose.ui.graphics.Color) = rotate(deg, c) {
            drawLine(col, c, Offset(c.x, c.y - r * len), strokeWidth = w, cap = StrokeCap.Round)
        }
        hand(hr * 30f, 0.5f, 10f, onS)
        hand(min * 6f, 0.72f, 6f, onS)
        hand(sec * 6f, 0.8f, 2.5f, look.accent)
        drawCircle(look.accent, 6f, c)
        drawCircle(look.divider, r, style = Stroke(2f))
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun WorldClockList() {
    val d by Store.state.collectAsState()
    val look = LocalLook.current
    val h24 = use24h()
    val now = rememberNow(1000)
    val zone = ZoneId.systemDefault()
    val local = Instant.ofEpochMilli(now).atZone(zone)
    var removing by remember { mutableStateOf<WorldClock?>(null) }

    LazyColumn(contentPadding = PaddingValues(start = 12.dp, end = 12.dp, bottom = 24.dp)) {
        item {
            Column(Modifier.fillMaxWidth().padding(vertical = 20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                AnalogClock(zone, 200.dp)
                Spacer(Modifier.height(16.dp))
                Text(fmtTime(local.toLocalTime(), h24), style = MaterialTheme.typography.displaySmall)
                Text("${zoneCity(zone.id)} · local time", style = MaterialTheme.typography.bodyMedium, color = look.muted)
            }
        }
        if (d.clocks.isNotEmpty()) item {
            Panel {
                d.clocks.forEachIndexed { i, wc ->
                    val z = runCatching { ZoneId.of(wc.zone) }.getOrNull() ?: return@forEachIndexed
                    val t = Instant.ofEpochMilli(now).atZone(z)
                    val diff = (t.offset.totalSeconds - local.offset.totalSeconds) / 60
                    val dayDiff = ChronoUnit.DAYS.between(local.toLocalDate(), t.toLocalDate())
                    val day = when (dayDiff) { 0L -> "Today"; 1L -> "Tomorrow"; -1L -> "Yesterday"; else -> "" }
                    val rel = when {
                        diff == 0 -> "same time"
                        else -> { val h = abs(diff) / 60; val m = abs(diff) % 60
                            (if (h > 0) "$h hour${if (h == 1) "" else "s"}" else "") + (if (m > 0) " $m min" else "") + if (diff > 0) " ahead" else " behind" }
                    }
                    if (i > 0) RowDivider()
                    Row(
                        Modifier.fillMaxWidth().combinedClickable(onClick = {}, onLongClick = { removing = wc }).padding(horizontal = 22.dp, vertical = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(wc.label ?: zoneCity(wc.zone), style = MaterialTheme.typography.titleMedium)
                            Text("$day, ${rel.trim()}", style = MaterialTheme.typography.bodyMedium, color = look.muted)
                        }
                        Text(fmtTime(t.toLocalTime(), h24), style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Light))
                    }
                }
            }
        }
        item { Text("Touch and hold a city to remove it.", style = MaterialTheme.typography.bodySmall, color = look.muted, modifier = Modifier.padding(16.dp)) }
    }
    removing?.let { wc ->
        AlertDialog(
            onDismissRequest = { removing = null },
            title = { Text("Remove ${wc.label ?: zoneCity(wc.zone)}?") },
            confirmButton = { TextButton({ Store.update { s -> s.copy(clocks = s.clocks.filterNot { it.zone == wc.zone }) }; removing = null }) { Text("Remove") } },
            dismissButton = { TextButton({ removing = null }) { Text("Cancel") } },
        )
    }
}

private val allZones: List<String> by lazy {
    ZoneId.getAvailableZoneIds().filter { it.contains('/') && !it.startsWith("Etc/") && !it.startsWith("SystemV/") && !it.startsWith("US/") }
        .sortedBy { zoneCity(it) }
}

@Composable
private fun CityPicker(onClose: () -> Unit, onPick: (String) -> Unit) {
    val look = LocalLook.current
    var q by remember { mutableStateOf("") }
    val now = Instant.now()
    val list = remember(q) { if (q.isBlank()) allZones else allZones.filter { it.replace('_', ' ').contains(q.trim(), true) } }
    FullPage("Add city", onClose) {
        item {
            OutlinedTextField(
                q, { q = it }, leadingIcon = { Icon(Icons.Rounded.Search, null) }, placeholder = { Text("Search city or region") },
                singleLine = true, modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 8.dp), shape = RoundedCornerShape(26.dp),
                colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = look.accent, cursorColor = look.accent),
            )
        }
        items(list, key = { it }) { id ->
            Row(Modifier.fillMaxWidth().clickable { onPick(id) }.padding(horizontal = 16.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(zoneCity(id), style = MaterialTheme.typography.bodyLarge)
                    Text(id.substringBeforeLast('/').replace('_', ' '), style = MaterialTheme.typography.bodySmall, color = look.muted)
                }
                Text(gmtOffset(ZoneId.of(id), now), style = MaterialTheme.typography.labelLarge, color = look.muted)
            }
        }
    }
}
