package app.cuki.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.EventAvailable
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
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
import app.cuki.ui.components.GlassCard
import app.cuki.ui.components.GradientButton
import app.cuki.ui.components.RollingText
import app.cuki.ui.components.SectionTitle
import app.cuki.ui.components.bounceClick
import app.cuki.ui.components.rememberNow
import app.cuki.ui.dayLabel
import app.cuki.ui.fmtDuration
import app.cuki.ui.fmtTime
import app.cuki.ui.gmtOffset
import app.cuki.ui.hourStr
import app.cuki.ui.offsetShort
import app.cuki.ui.theme.LocalLook
import app.cuki.ui.theme.color
import app.cuki.ui.untilText
import app.cuki.ui.use24h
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

@Composable
fun TodayScreen(onSettings: () -> Unit) {
    val d by Store.state.collectAsState()
    val look = LocalLook.current
    val now = rememberNow(1000)
    val zone = ZoneId.systemDefault()
    val ldt = LocalDateTime.ofInstant(Instant.ofEpochMilli(now), zone)
    val today = ldt.toLocalDate()
    val h24 = use24h()
    var editing by remember { mutableStateOf<Reminder?>(null) }
    val greeting = when (ldt.hour) { in 5..11 -> "Good morning"; in 12..16 -> "Good afternoon"; in 17..21 -> "Good evening"; else -> "Good night" }
    val items = remember(d.reminders, today) { agenda(d.reminders, today, 30) }
    val overdue = remember(d.reminders, today) {
        d.reminders.filter { it.repeat == Repeat.NONE && !it.done && it.start.toLocalDate().isBefore(today) && it.start.toLocalDate().isAfter(today.minusDays(14)) }
            .map { Occ(it, it.start) }
    }
    val grouped = remember(items) { items.groupBy { it.at.toLocalDate() } }

    Box(Modifier.fillMaxSize()) {
        LazyColumn(contentPadding = PaddingValues(start = 18.dp, end = 18.dp, bottom = 190.dp)) {
            item { ScreenHeader(greeting, today.format(DateTimeFormatter.ofPattern("EEEE, d MMMM")), onSettings, inset = 4.dp) }
            item {
                GlassCard(Modifier.fillMaxWidth().padding(top = 8.dp), tint = look.accent, padding = 22.dp) {
                    Row(verticalAlignment = Alignment.Bottom) {
                        val t = ldt.toLocalTime()
                        val big = MaterialTheme.typography.displayLarge.copy(fontSize = 68.sp, fontWeight = FontWeight.Light)
                        RollingText(hourStr(t, h24) + ":" + "%02d".format(t.minute), big)
                        if (look.a.showSeconds) RollingText("%02d".format(t.second), MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Normal),
                            color = look.accent, modifier = Modifier.padding(start = 6.dp, bottom = 14.dp))
                        if (!h24) Text(ampm(t), style = MaterialTheme.typography.titleMedium, color = look.muted, modifier = Modifier.padding(start = 6.dp, bottom = 16.dp))
                    }
                    Text("${zone.id.replace('_', ' ')} · ${gmtOffset(zone)} · auto", style = MaterialTheme.typography.bodySmall, color = look.muted)
                    Spacer(Modifier.height(14.dp))
                    val nextAlarm = d.alarms.mapNotNull { a -> a.nextTrigger(now)?.let { a to it } }.minByOrNull { it.second }
                    val runningTimers = d.timers.filter { it.state == TimerState.RUNNING }
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        item {
                            Chip(Icons.Rounded.Alarm, nextAlarm?.let { "Alarm " + untilText(it.second - now) } ?: "No alarms set")
                        }
                        items(runningTimers, key = { it.id }) { t -> Chip(Icons.Rounded.Timer, "${t.label.ifBlank { "Timer" }} ${fmtDuration(t.endAt - now)}") }
                        item {
                            val left = items.count { it.at.toLocalDate() == today && !it.r.isDone(it.at) }
                            Chip(Icons.Rounded.EventAvailable, if (left == 0) "All clear today" else "$left left today")
                        }
                    }
                }
            }
            if (overdue.isNotEmpty()) {
                item { SectionTitle("Overdue") }
                items(overdue, key = { "o" + it.key }) { o -> Box(Modifier.animateItem()) { ReminderRow(o, h24, now, showDate = true) { editing = o.r } } }
            }
            if (items.isEmpty() && overdue.isEmpty()) item {
                EmptyState(Icons.Rounded.NotificationsActive, "Nothing planned", "Tap + to add a reminder or event")
            }
            grouped.forEach { (day, list) ->
                item(key = "h$day") { SectionTitle(dayLabel(day, today) + if (day.isAfter(today.plusDays(1))) "" else " · " + day.format(DateTimeFormatter.ofPattern("d MMM")), Modifier.animateItem()) }
                items(list, key = { it.key }) { o -> Box(Modifier.animateItem()) { ReminderRow(o, h24, now) { editing = o.r } } }
            }
        }
        AddFab(Modifier.align(Alignment.BottomEnd)) { editing = newReminder() }
    }
    editing?.let { ReminderEditor(it) { editing = null } }
}

@Composable
fun Chip(icon: androidx.compose.ui.graphics.vector.ImageVector, text: String) {
    val look = LocalLook.current
    Row(
        Modifier.clip(CircleShape).background(look.accent.copy(alpha = 0.14f)).padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, null, tint = look.accent, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(6.dp))
        Text(text, style = MaterialTheme.typography.labelMedium)
    }
}

@Composable
fun AddFab(modifier: Modifier, text: String = "New", onClick: () -> Unit) {
    GradientButton(
        text, modifier.windowInsetsPadding(WindowInsets.navigationBars).padding(end = 22.dp, bottom = 96.dp),
        icon = Icons.Rounded.Add, onClick = onClick,
    )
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
        modifier = Modifier.padding(vertical = 5.dp),
        backgroundContent = {
            if (swipe.dismissDirection == SwipeToDismissBoxValue.Settled) return@SwipeToDismissBox
            val toDelete = swipe.dismissDirection == SwipeToDismissBoxValue.EndToStart
            val bg = if (toDelete) MaterialTheme.colorScheme.error else Color(0xFF34C77B)
            Box(
                Modifier.fillMaxSize().clip(RoundedCornerShape(look.corner)).background(bg.copy(alpha = 0.85f)).padding(horizontal = 24.dp),
                contentAlignment = if (toDelete) Alignment.CenterEnd else Alignment.CenterStart,
            ) { Icon(if (toDelete) Icons.Rounded.DeleteOutline else Icons.Rounded.Check, null, tint = Color.White) }
        },
    ) {
        val alpha by animateFloatAsState(if (done) 0.5f else 1f, look.tween(300), label = "a")
        GlassCard(Modifier.fillMaxWidth().graphicsLayer { this.alpha = alpha }, padding = 14.dp, onClick = onClick) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                CheckCircle(done, c) { toggleDone(o) }
                Spacer(Modifier.width(12.dp))
                Box(Modifier.width(4.dp).height(38.dp).clip(CircleShape).background(Brush.verticalGradient(listOf(c, c.copy(alpha = 0.3f)))))
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        r.title, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis,
                        textDecoration = if (done) TextDecoration.LineThrough else null,
                    )
                    val ms = o.at.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli() - now
                    val time = if (r.allDay) "All day" else fmtTime(o.at, h24) + (r.endAt?.let { " – " + fmtTime(LocalDateTime.parse(it).toLocalTime(), h24) } ?: "")
                    val parts = listOfNotNull(
                        if (showDate) dayLabel(o.at.toLocalDate()) else null, time,
                        if (!done && ms > 0 && ms < 86_400_000) untilText(ms) else null,
                    )
                    Text(parts.joinToString(" · "), style = MaterialTheme.typography.bodySmall, color = look.muted, maxLines = 1)
                }
                if (r.repeat != Repeat.NONE) Icon(Icons.Rounded.Repeat, null, tint = look.muted, modifier = Modifier.size(16.dp).padding(end = 2.dp))
                if (r.offsets.isNotEmpty()) {
                    Spacer(Modifier.width(6.dp))
                    Row(
                        Modifier.clip(CircleShape).background(c.copy(alpha = 0.15f)).padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(if (r.ringLikeAlarm) Icons.Rounded.Alarm else Icons.Rounded.NotificationsActive, null, tint = c, modifier = Modifier.size(13.dp))
                        Spacer(Modifier.width(3.dp))
                        Text(r.offsets.sortedDescending().take(3).joinToString(" ") { offsetShort(it) } + if (r.offsets.size > 3) "…" else "",
                            style = MaterialTheme.typography.labelSmall, color = c)
                    }
                }
            }
        }
    }
}

@Composable
fun CheckCircle(done: Boolean, c: Color, onToggle: () -> Unit) {
    val look = LocalLook.current
    val fill by animateColorAsState(if (done) c else Color.Transparent, look.tween(220), label = "fill")
    val s by animateFloatAsState(if (done) 1f else 0f, look.spring(stiff = 700f, damp = 0.45f), label = "chk")
    Box(
        Modifier.size(28.dp).clip(CircleShape).bounceClick(scaleDown = 0.8f, onClick = onToggle).background(fill).border(2.dp, c, CircleShape),
        contentAlignment = Alignment.Center,
    ) { Icon(Icons.Rounded.Check, null, tint = Color.White, modifier = Modifier.size(18.dp).graphicsLayer { scaleX = s; scaleY = s }) }
}
