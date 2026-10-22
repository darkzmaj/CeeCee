package app.cuki.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.EventAvailable
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.cuki.data.Reminder
import app.cuki.data.Repeat
import app.cuki.data.Store
import app.cuki.data.TimerState
import app.cuki.data.isDone
import app.cuki.data.nextTrigger
import app.cuki.data.occurrencesFrom
import app.cuki.data.start
import app.cuki.ui.ampm
import app.cuki.ui.components.EmptyState
import app.cuki.ui.components.HeaderIcon
import app.cuki.ui.components.Panel
import app.cuki.ui.components.RowDivider
import app.cuki.ui.components.SectionLabel
import app.cuki.ui.components.rememberNow
import app.cuki.ui.countdownText
import app.cuki.ui.dayLabel
import app.cuki.ui.fmtDuration
import app.cuki.ui.fmtTime
import app.cuki.ui.hourStr
import app.cuki.ui.theme.LocalLook
import app.cuki.ui.theme.color
import app.cuki.ui.untilText
import app.cuki.ui.use24h
import app.cuki.ui.zoneCity
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter

data class Occ(val r: Reminder, val at: LocalDateTime) { val key = "${r.id}@$at" }

fun agenda(list: List<Reminder>, from: LocalDate, days: Long): List<Occ> {
    val start = from.atStartOfDay()
    val end = from.plusDays(days).atStartOfDay()
    return list.flatMap { r -> r.occurrencesFrom(start).takeWhile { it.isBefore(end) }.take(400).map { Occ(r, it) }.toList() }
        .sortedWith(compareBy({ it.at }, { it.r.title }))
}

fun toggleDone(o: Occ) {
    val r = o.r
    Store.upsertReminder(
        if (r.repeat == Repeat.NONE) r.copy(done = !r.done)
        else { val k = o.at.toString(); r.copy(doneOccurrences = if (k in r.doneOccurrences) r.doneOccurrences - k else r.doneOccurrences + k) }
    )
}

/** Notes' deadlines open the note; everything else opens the reminder editor. */
fun openReminder(overlay: MutableState<(@Composable () -> Unit)?>, r: Reminder) {
    val note = r.noteId?.let { id -> Store.now.notes.firstOrNull { it.id == id } }
    overlay.value = if (note != null) ({ NoteEditor(note) { overlay.value = null } }) else ({ ReminderEditor(r) { overlay.value = null } })
}

@Composable
fun TodayScreen(onSettings: () -> Unit) {
    val d by Store.state.collectAsState()
    val look = LocalLook.current
    val overlay = LocalOverlay.current
    val now = rememberNow(1000)
    val zone = ZoneId.systemDefault()
    val ldt = LocalDateTime.ofInstant(Instant.ofEpochMilli(now), zone)
    val today = ldt.toLocalDate()
    val h24 = use24h()
    val items = remember(d.reminders, today) { agenda(d.reminders, today, 14) }
    val overdue = remember(d.reminders, today) {
        d.reminders.filter { it.repeat == Repeat.NONE && !it.done && it.start.toLocalDate().isBefore(today) && it.start.toLocalDate().isAfter(today.minusDays(30)) }
            .map { Occ(it, it.start) }
    }
    val grouped = remember(items) { items.groupBy { it.at.toLocalDate() } }

    Column(Modifier.fillMaxSize()) {
        PageHeader("Today", onSettings) { HeaderIcon(Icons.Rounded.Add, "New reminder") { openReminder(overlay, newReminder()) } }
        LazyColumn(contentPadding = PaddingValues(start = 12.dp, end = 12.dp, bottom = 24.dp)) {
            item {
                Panel(Modifier.padding(top = 6.dp), padding = 24.dp) {
                    Text(today.format(DateTimeFormatter.ofPattern("EEEE, d MMMM")), style = MaterialTheme.typography.titleMedium, color = look.muted)
                    Row(verticalAlignment = Alignment.Bottom) {
                        val t = ldt.toLocalTime()
                        Text(hourStr(t, h24) + ":" + "%02d".format(t.minute), style = MaterialTheme.typography.displayLarge.copy(fontSize = 72.sp, fontWeight = FontWeight.Light))
                        if (!h24) Text(ampm(t), style = MaterialTheme.typography.titleLarge, color = look.muted, modifier = Modifier.padding(start = 8.dp, bottom = 14.dp))
                    }
                    Text(zoneCity(zone.id), style = MaterialTheme.typography.bodyMedium, color = look.muted)
                    Spacer(Modifier.height(20.dp))
                    val nextAlarm = d.alarms.mapNotNull { a -> a.nextTrigger(now) }.minOrNull()
                    val timer = d.timers.filter { it.state == TimerState.RUNNING }.minByOrNull { it.endAt }
                    val left = items.count { it.at.toLocalDate() == today && !it.r.isDone(it.at) }
                    Row(Modifier.fillMaxWidth()) {
                        Stat("Next alarm", nextAlarm?.let { countdownText(it - now).replace(" hours", " h").replace(" hour", " h").replace(" minutes", " min").replace(" minute", " min") } ?: "Off", Modifier.weight(1f))
                        if (timer != null) Stat(timer.label.ifBlank { "Timer" }, fmtDuration(timer.endAt - now + 999), Modifier.weight(1f))
                        Stat("Left today", if (left == 0) "All clear" else "$left", Modifier.weight(1f))
                    }
                }
            }
            if (overdue.isNotEmpty()) {
                item { SectionLabel("Overdue") }
                item { OccGroup(overdue, h24, now, showDate = true) { openReminder(overlay, it) } }
            }
            if (items.isEmpty() && overdue.isEmpty()) item { EmptyState(Icons.Rounded.EventAvailable, "Nothing planned", "Tap + to add a reminder") }
            grouped.forEach { (day, list) ->
                item(key = "h$day") { SectionLabel(dayLabel(day, today) + if (day.isAfter(today.plusDays(1))) "" else " · " + day.format(DateTimeFormatter.ofPattern("d MMM"))) }
                item(key = "g$day") { OccGroup(list, h24, now) { openReminder(overlay, it) } }
            }
        }
    }
}

@Composable
private fun Stat(label: String, value: String, modifier: Modifier) {
    val look = LocalLook.current
    Column(modifier) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = look.muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(value, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
fun OccGroup(list: List<Occ>, h24: Boolean, now: Long, showDate: Boolean = false, onOpen: (Reminder) -> Unit) {
    Panel {
        list.forEachIndexed { i, o ->
            if (i > 0) RowDivider()
            ReminderRow(o, h24, now, showDate) { onOpen(o.r) }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReminderRow(o: Occ, h24: Boolean, now: Long, showDate: Boolean = false, onClick: () -> Unit) {
    val look = LocalLook.current
    val r = o.r
    val done = r.isDone(o.at)
    val c = r.color.color()
    val swipe = rememberSwipeToDismissBoxState(confirmValueChange = {
        when (it) {
            SwipeToDismissBoxValue.EndToStart -> { Store.deleteReminder(r.id); true }
            SwipeToDismissBoxValue.StartToEnd -> { toggleDone(o); false }
            else -> false
        }
    })
    SwipeToDismissBox(
        swipe,
        backgroundContent = {
            if (swipe.dismissDirection == SwipeToDismissBoxValue.Settled) return@SwipeToDismissBox
            val toDelete = swipe.dismissDirection == SwipeToDismissBoxValue.EndToStart
            Box(
                Modifier.fillMaxSize().background(if (toDelete) MaterialTheme.colorScheme.error else Color(0xFF2FAF5F)).padding(horizontal = 24.dp),
                contentAlignment = if (toDelete) Alignment.CenterEnd else Alignment.CenterStart,
            ) { Icon(if (toDelete) Icons.Rounded.DeleteOutline else Icons.Rounded.Check, if (toDelete) "Delete" else "Done", tint = Color.White) }
        },
    ) {
        Row(Modifier.fillMaxWidth().background(look.card.copy(alpha = 1f)).clickable(onClick = onClick).padding(horizontal = 18.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
            CheckCircle(done, c) { toggleDone(o) }
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(r.title, style = MaterialTheme.typography.bodyLarge, maxLines = 1, overflow = TextOverflow.Ellipsis,
                    textDecoration = if (done) TextDecoration.LineThrough else null, color = if (done) look.muted else MaterialTheme.colorScheme.onSurface)
                val ms = o.at.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli() - now
                val time = if (r.allDay) "All day" else fmtTime(o.at, h24) + (r.endAt?.let { " – " + fmtTime(LocalDateTime.parse(it).toLocalTime(), h24) } ?: "")
                val parts = listOfNotNull(
                    if (showDate) dayLabel(o.at.toLocalDate()) else null, time,
                    if (!done && ms > 0 && ms < 86_400_000) untilText(ms) else null,
                )
                Text(parts.joinToString(" · "), style = MaterialTheme.typography.bodyMedium, color = look.muted, maxLines = 1)
            }
            if (r.noteId != null) Icon(Icons.Rounded.EditNote, "From a note", tint = look.muted, modifier = Modifier.size(18.dp))
            if (r.repeat != Repeat.NONE) Icon(Icons.Rounded.Repeat, "Repeats", tint = look.muted, modifier = Modifier.size(16.dp))
        }
    }
}

@Composable
fun CheckCircle(done: Boolean, c: Color, onToggle: () -> Unit) {
    val look = LocalLook.current
    val fill by animateColorAsState(if (done) c else Color.Transparent, look.tween(160), label = "fill")
    Box(
        Modifier.size(24.dp).clip(CircleShape).clickable(onClick = onToggle).background(fill).border(2.dp, c, CircleShape),
        contentAlignment = Alignment.Center,
    ) { if (done) Icon(Icons.Rounded.Check, "Done", tint = Color.White, modifier = Modifier.size(16.dp)) }
}
