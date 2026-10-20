package app.cuki.ui.screens

import android.media.RingtoneManager
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AlarmOff
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.cuki.data.Alarm
import app.cuki.data.Store
import app.cuki.data.nextTrigger
import app.cuki.ui.ampm
import app.cuki.ui.components.ColorDot
import app.cuki.ui.components.CukiSwitch
import app.cuki.ui.components.EmptyState
import app.cuki.ui.components.GlassCard
import app.cuki.ui.components.Pill
import app.cuki.ui.components.SectionTitle
import app.cuki.ui.components.SoftButton
import app.cuki.ui.components.SoundPicker
import app.cuki.ui.components.TimeDialog
import app.cuki.ui.components.VibePicker
import app.cuki.ui.components.VolumeRow
import app.cuki.ui.components.bounceClick
import app.cuki.ui.components.rememberNow
import app.cuki.ui.fmtTime
import app.cuki.ui.hourStr
import app.cuki.ui.theme.LocalLook
import app.cuki.ui.theme.Palette
import app.cuki.ui.theme.color
import app.cuki.ui.untilText
import app.cuki.ui.use24h
import java.time.DayOfWeek
import java.time.LocalTime
import java.time.format.TextStyle
import java.util.Locale

@Composable
fun AlarmsScreen(onSettings: () -> Unit) {
    val d by Store.state.collectAsState()
    val now = rememberNow(30_000)
    val h24 = use24h()
    var adding by remember { mutableStateOf(false) }
    var expanded by remember { mutableStateOf<String?>(null) }
    val next = d.alarms.mapNotNull { a -> a.nextTrigger(now) }.minOrNull()
    val sorted = remember(d.alarms) { d.alarms.sortedBy { it.hour * 60 + it.minute } }

    Box(Modifier.fillMaxSize()) {
        LazyColumn(contentPadding = PaddingValues(start = 18.dp, end = 18.dp, bottom = 190.dp)) {
            item { ScreenHeader("Alarms", next?.let { "Next alarm " + untilText(it - now) } ?: "No alarms on", onSettings, inset = 4.dp) }
            if (d.alarms.isEmpty()) item { EmptyState(Icons.Rounded.AlarmOff, "No alarms yet", "Tap + to wake up on your terms") }
            items(sorted, key = { it.id }) { a ->
                Box(Modifier.animateItem().padding(vertical = 6.dp)) {
                    AlarmCard(a, h24, now, expanded == a.id) { expanded = if (expanded == a.id) null else a.id }
                }
            }
        }
        AddFab(Modifier.align(Alignment.BottomEnd)) { adding = true }
    }
    if (adding) TimeDialog(LocalTime.now().plusHours(1).withMinute(0), h24, "New alarm", { adding = false }) { t ->
        val a = Alarm(Store.newId(), t.hour, t.minute, sound = Store.now.defaults.alarmSound, snoozeMin = Store.now.defaults.snoozeMin, color = Store.now.appearance.accent)
        Store.upsertAlarm(a); expanded = a.id
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AlarmCard(a: Alarm, h24: Boolean, now: Long, open: Boolean, onToggleOpen: () -> Unit) {
    val look = LocalLook.current
    val c = a.color.color()
    var pickTime by remember { mutableStateOf(false) }
    val timeColor by animateColorAsState(if (a.enabled) MaterialTheme.colorScheme.onSurface else look.muted, look.tween(250), label = "tc")
    val rot by animateFloatAsState(if (open) 180f else 0f, look.spring(), label = "rot")
    GlassCard(Modifier.fillMaxWidth().animateContentSize(look.spring(stiff = 400f, damp = 0.85f)), tint = if (a.enabled) c else null, padding = 18.dp) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f).clip(RoundedCornerShape(12.dp)).bounceClick(scaleDown = 0.97f) { pickTime = true }) {
                Row(verticalAlignment = Alignment.Bottom) {
                    val t = LocalTime.of(a.hour, a.minute)
                    Text(hourStr(t, h24) + ":" + "%02d".format(a.minute), style = MaterialTheme.typography.displayMedium.copy(fontSize = 52.sp, fontWeight = FontWeight.Light), color = timeColor)
                    if (!h24) Text(ampm(t), style = MaterialTheme.typography.titleMedium, color = look.muted, modifier = Modifier.padding(start = 6.dp, bottom = 10.dp))
                }
                val sub = buildString {
                    append(a.label.ifBlank { "Alarm" })
                    append(" · ")
                    append(daysText(a.days))
                    if (a.enabled) a.nextTrigger(now)?.let { append(" · "); append(untilText(it - now)) }
                }
                Text(sub, style = MaterialTheme.typography.bodySmall, color = look.muted, maxLines = 1)
            }
            CukiSwitch(a.enabled, { Store.upsertAlarm(a.copy(enabled = it, skipNext = null, snoozedUntil = null)) }, c)
        }
        Spacer(Modifier.height(12.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                DayOfWeek.entries.forEach { dw ->
                    val on = dw.value in a.days
                    val bg by animateColorAsState(if (on) c else look.muted.copy(alpha = 0.12f), look.tween(200), label = "d")
                    Box(
                        Modifier.size(32.dp).clip(CircleShape).bounceClick(scaleDown = 0.8f) {
                            Store.upsertAlarm(a.copy(days = if (on) a.days - dw.value else a.days + dw.value, enabled = true))
                        }.background(bg),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(dw.getDisplayName(TextStyle.NARROW, Locale.getDefault()), style = MaterialTheme.typography.labelMedium,
                            color = if (on) Color.White else MaterialTheme.colorScheme.onSurface)
                    }
                }
            }
            Box(Modifier.size(36.dp).clip(CircleShape).bounceClick(onClick = onToggleOpen), contentAlignment = Alignment.Center) {
                Icon(Icons.Rounded.ExpandMore, "More", Modifier.graphicsLayer { rotationZ = rot })
            }
        }
        AnimatedVisibility(open, enter = expandVertically(look.spring()) + fadeIn(), exit = shrinkVertically(look.spring()) + fadeOut()) {
            Column {
                var label by remember(a.id) { mutableStateOf(a.label) }
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    label, { label = it; Store.upsertAlarm(a.copy(label = it)) }, label = { Text("Label") }, singleLine = true,
                    modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = c, cursorColor = c, focusedLabelColor = c),
                )
                SectionTitle("Sound")
                SoundPicker(a.sound, RingtoneManager.TYPE_ALARM) { Store.upsertAlarm(a.copy(sound = it)) }
                VolumeRow(a.sound) { Store.upsertAlarm(a.copy(sound = it)) }
                SectionTitle("Vibration")
                VibePicker(a.sound.vibe) { Store.upsertAlarm(a.copy(sound = a.sound.copy(vibe = it))) }
                SectionTitle("Snooze length")
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(1, 3, 5, 10, 15, 20, 30).forEach { m -> Pill("$m min", a.snoozeMin == m) { Store.upsertAlarm(a.copy(snoozeMin = m)) } }
                }
                SectionTitle("Auto-silence after")
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(1, 5, 10, 15, 30).forEach { m -> Pill("$m min", a.autoSilenceMin == m) { Store.upsertAlarm(a.copy(autoSilenceMin = m)) } }
                }
                SectionTitle("Colour")
                FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Palette.dropLast(2).forEach { col -> ColorDot(col.color(), a.color == col, 30.dp) { Store.upsertAlarm(a.copy(color = col)) } }
                }
                Spacer(Modifier.height(16.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (a.days.isNotEmpty() && a.enabled) {
                        val skipping = a.skipNext != null
                        SoftButton(if (skipping) "Undo skip" else "Skip next", icon = Icons.Rounded.SkipNext, color = c) {
                            Store.upsertAlarm(if (skipping) a.copy(skipNext = null) else a.copy(skipNext = a.nextTrigger(System.currentTimeMillis())))
                        }
                    }
                    SoftButton("Delete", icon = Icons.Rounded.DeleteOutline, color = MaterialTheme.colorScheme.error) { Store.deleteAlarm(a.id) }
                }
            }
        }
    }
    if (pickTime) TimeDialog(LocalTime.of(a.hour, a.minute), h24, "Alarm time", { pickTime = false }) {
        Store.upsertAlarm(a.copy(hour = it.hour, minute = it.minute, enabled = true, skipNext = null, snoozedUntil = null))
    }
}

fun daysText(days: Set<Int>): String = when {
    days.isEmpty() -> "Once"
    days.size == 7 -> "Every day"
    days == setOf(1, 2, 3, 4, 5) -> "Weekdays"
    days == setOf(6, 7) -> "Weekends"
    else -> days.sorted().joinToString(" ") { DayOfWeek.of(it).getDisplayName(TextStyle.SHORT, Locale.getDefault()) }
}
