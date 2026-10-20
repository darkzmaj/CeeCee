package app.cuki.ui.screens

import android.media.RingtoneManager
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.unit.dp
import app.cuki.data.Reminder
import app.cuki.data.Repeat
import app.cuki.data.Store
import app.cuki.ui.components.ColorDot
import app.cuki.ui.components.DateDialog
import app.cuki.ui.components.GradientButton
import app.cuki.ui.components.OffsetsPicker
import app.cuki.ui.components.Pill
import app.cuki.ui.components.SectionTitle
import app.cuki.ui.components.SoftButton
import app.cuki.ui.components.SoundPicker
import app.cuki.ui.components.TimeDialog
import app.cuki.ui.components.ToggleRow
import app.cuki.ui.components.VibePicker
import app.cuki.ui.components.VolumeRow
import app.cuki.ui.dayLabel
import app.cuki.ui.fmtTime
import app.cuki.ui.theme.LocalLook
import app.cuki.ui.theme.Palette
import app.cuki.ui.theme.color
import app.cuki.ui.use24h
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

fun newReminder(date: LocalDate? = null): Reminder {
    val d = Store.now.defaults
    val now = LocalDateTime.now()
    val base = (date ?: now.toLocalDate()).atTime(
        if (date == null || date == now.toLocalDate()) now.toLocalTime().plusHours(1).withMinute(0).withSecond(0).withNano(0) else LocalTime.of(9, 0)
    )
    val fixed = if (date == null && base.toLocalTime().hour == 0) base.plusDays(1) else base
    return Reminder(
        id = "", title = "", at = fixed.toString(), offsets = d.reminderOffsets, sound = d.reminderSound,
        color = Store.now.appearance.accent,
    )
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ReminderEditor(initial: Reminder, onClose: () -> Unit) {
    val look = LocalLook.current
    val h24 = use24h()
    val sheet = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var r by remember { mutableStateOf(initial) }
    var pickDate by remember { mutableStateOf(false) }
    var pickTime by remember { mutableStateOf(false) }
    var pickEnd by remember { mutableStateOf(false) }
    var pickUntil by remember { mutableStateOf(false) }
    val start = LocalDateTime.parse(r.at)
    val isNew = initial.id.isEmpty()

    ModalBottomSheet(onClose, sheetState = sheet, containerColor = MaterialTheme.colorScheme.surfaceContainerLow, shape = RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp)) {
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 22.dp).navigationBarsPadding().imePadding()
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(if (isNew) "New ${if (r.isEvent) "event" else "reminder"}" else "Edit", style = MaterialTheme.typography.headlineSmall, modifier = Modifier.weight(1f))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Pill("Reminder", !r.isEvent, icon = Icons.Rounded.TaskAlt) { r = r.copy(isEvent = false) }
                    Pill("Event", r.isEvent, icon = Icons.Rounded.Event) { r = r.copy(isEvent = true) }
                }
            }
            Spacer(Modifier.height(14.dp))
            val tfColors = OutlinedTextFieldDefaults.colors(focusedBorderColor = look.accent, cursorColor = look.accent, focusedLabelColor = look.accent)
            OutlinedTextField(
                r.title, { r = r.copy(title = it) }, label = { Text("Title") }, singleLine = true, modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp), colors = tfColors,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
            )
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(
                r.notes, { r = r.copy(notes = it) }, label = { Text("Notes") }, modifier = Modifier.fillMaxWidth(), minLines = 2,
                shape = RoundedCornerShape(16.dp), colors = tfColors,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
            )

            SectionTitle("When")
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Pill(dayLabel(start.toLocalDate()), true, icon = Icons.Rounded.CalendarToday) { pickDate = true }
                if (!r.allDay) Pill(fmtTime(start, h24), true, icon = Icons.Rounded.Schedule) { pickTime = true }
                if (r.isEvent) {
                    Pill("All day", r.allDay) { r = r.copy(allDay = !r.allDay, at = if (!r.allDay) start.toLocalDate().atTime(9, 0).toString() else r.at) }
                    if (!r.allDay) Pill(r.endAt?.let { "Ends " + fmtTime(LocalDateTime.parse(it), h24) } ?: "Add end time", r.endAt != null) { pickEnd = true }
                }
            }
            SectionTitle("Repeat")
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(Repeat.NONE to "Never", Repeat.DAILY to "Daily", Repeat.WEEKDAYS to "Weekdays", Repeat.WEEKLY to "Weekly", Repeat.MONTHLY to "Monthly", Repeat.YEARLY to "Yearly")
                    .forEach { (rp, l) -> Pill(l, r.repeat == rp) { r = r.copy(repeat = rp) } }
            }
            AnimatedVisibility(r.repeat != Repeat.NONE && r.repeat != Repeat.WEEKDAYS, enter = expandVertically() + fadeIn(), exit = shrinkVertically() + fadeOut()) {
                Row(Modifier.padding(top = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("Every", style = MaterialTheme.typography.bodyLarge)
                    Spacer(Modifier.width(10.dp))
                    SoftButton("−") { r = r.copy(repeatEvery = (r.repeatEvery - 1).coerceAtLeast(1)) }
                    Text(" ${r.repeatEvery} ", style = MaterialTheme.typography.titleLarge)
                    SoftButton("+") { r = r.copy(repeatEvery = (r.repeatEvery + 1).coerceAtMost(99)) }
                    Spacer(Modifier.width(10.dp))
                    Text(when (r.repeat) { Repeat.DAILY -> "day(s)"; Repeat.WEEKLY -> "week(s)"; Repeat.MONTHLY -> "month(s)"; else -> "year(s)" }, color = look.muted)
                }
            }
            AnimatedVisibility(r.repeat != Repeat.NONE, enter = expandVertically() + fadeIn(), exit = shrinkVertically() + fadeOut()) {
                Row(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Pill(r.repeatUntil?.let { "Until " + dayLabel(LocalDate.parse(it)) } ?: "Forever", true) { pickUntil = true }
                    if (r.repeatUntil != null) Pill("Clear end", false) { r = r.copy(repeatUntil = null) }
                }
            }

            SectionTitle("Alerts")
            OffsetsPicker(r.offsets) { r = r.copy(offsets = it) }
            if (r.offsets.isEmpty()) Text("No alerts — this will only show in your agenda.", color = look.muted, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 6.dp))

            SectionTitle("Sound & vibration")
            SoundPicker(r.sound, if (r.ringLikeAlarm) RingtoneManager.TYPE_ALARM else RingtoneManager.TYPE_NOTIFICATION) { r = r.copy(sound = it) }
            Spacer(Modifier.height(10.dp))
            VibePicker(r.sound.vibe) { r = r.copy(sound = r.sound.copy(vibe = it)) }
            ToggleRow("Ring like an alarm", "Full-screen, loops until you dismiss", r.ringLikeAlarm, Icons.Rounded.Alarm) { r = r.copy(ringLikeAlarm = it) }
            AnimatedVisibility(r.ringLikeAlarm) { VolumeRow(r.sound) { r = r.copy(sound = it) } }
            ToggleRow("Keep notification pinned", "Stays until you mark it done", r.persistent, Icons.Rounded.PushPin) { r = r.copy(persistent = it) }

            SectionTitle("Colour")
            FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Palette.dropLast(2).forEach { c -> ColorDot(c.color(), r.color == c) { r = r.copy(color = c) } }
            }

            Spacer(Modifier.height(24.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                if (!isNew) SoftButton("", icon = Icons.Rounded.DeleteOutline, color = MaterialTheme.colorScheme.error) { Store.deleteReminder(r.id); onClose() }
                GradientButton(if (isNew) "Create" else "Save", Modifier.weight(1f), icon = if (isNew) Icons.Rounded.NotificationsActive else Icons.Rounded.Check, enabled = r.title.isNotBlank()) {
                    val saved = r.copy(id = r.id.ifEmpty { Store.newId() }, title = r.title.trim(), done = if (r.at != initial.at) false else r.done, snoozeUntil = null)
                    Store.upsertReminder(saved); onClose()
                }
            }
            Spacer(Modifier.height(20.dp))
        }
    }
    if (pickDate) DateDialog(start.toLocalDate(), { pickDate = false }) { d ->
        val shift = java.time.temporal.ChronoUnit.DAYS.between(start.toLocalDate(), d)
        r = r.copy(at = start.with(d).toString(), endAt = r.endAt?.let { LocalDateTime.parse(it).plusDays(shift).toString() })
    }
    if (pickTime) TimeDialog(start.toLocalTime(), h24, onDismiss = { pickTime = false }) { t ->
        val ns = start.with(t)
        val dur = r.endAt?.let { java.time.Duration.between(start, LocalDateTime.parse(it)) }
        r = r.copy(at = ns.toString(), endAt = dur?.let { ns.plus(it).toString() })
    }
    if (pickEnd) TimeDialog(r.endAt?.let { LocalDateTime.parse(it).toLocalTime() } ?: start.toLocalTime().plusHours(1), h24, "End time", { pickEnd = false }) { t ->
        var e = start.with(t); if (!e.isAfter(start)) e = e.plusDays(1)
        r = r.copy(endAt = e.toString())
    }
    if (pickUntil) DateDialog(r.repeatUntil?.let(LocalDate::parse) ?: start.toLocalDate().plusMonths(1), { pickUntil = false }) { r = r.copy(repeatUntil = it.toString()) }
}
