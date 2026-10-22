package app.cuki.ui.screens

import android.media.RingtoneManager
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import app.cuki.data.Reminder
import app.cuki.data.Repeat
import app.cuki.data.Store
import app.cuki.ui.components.ChoiceDialog
import app.cuki.ui.components.ColorDot
import app.cuki.ui.components.DateDialog
import app.cuki.ui.components.OffsetsPicker
import app.cuki.ui.components.Panel
import app.cuki.ui.components.Pill
import app.cuki.ui.components.RowDivider
import app.cuki.ui.components.SectionLabel
import app.cuki.ui.components.SettingRow
import app.cuki.ui.components.SoftButton
import app.cuki.ui.components.SoundRow
import app.cuki.ui.components.SwitchRow
import app.cuki.ui.components.TimeDialog
import app.cuki.ui.components.VibeRow
import app.cuki.ui.components.VolumeRows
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
    val now = LocalDateTime.now()
    val base = (date ?: now.toLocalDate()).atTime(
        if (date == null || date == now.toLocalDate()) now.toLocalTime().plusHours(1).withMinute(0).withSecond(0).withNano(0) else LocalTime.of(9, 0)
    )
    val fixed = if (date == null && base.toLocalTime().hour == 0) base.plusDays(1) else base
    return Reminder(id = "", title = "", at = fixed.toString(), offsets = listOf(15, 0), color = Store.now.appearance.accent)
}

private val repeatLabels = listOf(Repeat.NONE to "Never", Repeat.DAILY to "Daily", Repeat.WEEKDAYS to "Weekdays", Repeat.WEEKLY to "Weekly", Repeat.MONTHLY to "Monthly", Repeat.YEARLY to "Yearly")

@Composable
fun ReminderEditor(initial: Reminder, onClose: () -> Unit) {
    val look = LocalLook.current
    val h24 = use24h()
    var r by remember { mutableStateOf(initial) }
    var pickDate by remember { mutableStateOf(false) }
    var pickTime by remember { mutableStateOf(false) }
    var pickEnd by remember { mutableStateOf(false) }
    var pickUntil by remember { mutableStateOf(false) }
    var repeatDlg by remember { mutableStateOf(false) }
    var everyDlg by remember { mutableStateOf(false) }
    var snoozeDlg by remember { mutableStateOf(false) }
    val start = LocalDateTime.parse(r.at)
    val isNew = initial.id.isEmpty()
    val bare = OutlinedTextFieldDefaults.colors(focusedBorderColor = Color.Transparent, unfocusedBorderColor = Color.Transparent, cursorColor = look.accent)
    fun save() {
        Store.upsertReminder(r.copy(id = r.id.ifEmpty { Store.newId() }, title = r.title.trim(), done = if (r.at != initial.at) false else r.done, snoozeUntil = null))
        onClose()
    }

    FullPage(if (isNew) "New reminder" else "Edit reminder", onClose, bottomBar = { EditorBar(onClose, ::save, r.title.isNotBlank()) }) {
        item {
            Panel(Modifier.padding(vertical = 6.dp)) {
                OutlinedTextField(
                    r.title, { r = r.copy(title = it) }, placeholder = { Text("Title") }, singleLine = true, colors = bare,
                    textStyle = MaterialTheme.typography.titleLarge, modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp),
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                )
                RowDivider()
                OutlinedTextField(
                    r.notes, { r = r.copy(notes = it) }, placeholder = { Text("Notes") }, minLines = 2, colors = bare,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp),
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                )
            }
        }
        item {
            Row(Modifier.padding(horizontal = 12.dp, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Pill("Reminder", !r.isEvent) { r = r.copy(isEvent = false) }
                Pill("Event", r.isEvent) { r = r.copy(isEvent = true) }
            }
            Panel(Modifier.padding(vertical = 6.dp)) {
                SettingRow("Date", dayLabel(start.toLocalDate()), onClick = { pickDate = true })
                if (r.isEvent) { RowDivider(); SwitchRow("All day", null, r.allDay) { v -> r = r.copy(allDay = v, at = if (v) start.toLocalDate().atTime(9, 0).toString() else r.at) } }
                if (!r.allDay) { RowDivider(); SettingRow("Time", fmtTime(start, h24), onClick = { pickTime = true }) }
                if (r.isEvent && !r.allDay) {
                    RowDivider()
                    SettingRow("Ends", r.endAt?.let { fmtTime(LocalDateTime.parse(it), h24) } ?: "No end time", onClick = { pickEnd = true })
                }
                RowDivider()
                SettingRow("Repeat", repeatLabels.first { it.first == r.repeat }.second + if (r.repeatEvery > 1 && r.repeat != Repeat.WEEKDAYS) " · every ${r.repeatEvery}" else "", onClick = { repeatDlg = true })
                if (r.repeat != Repeat.NONE) {
                    if (r.repeat != Repeat.WEEKDAYS) { RowDivider(); SettingRow("Repeat every", "${r.repeatEvery}", onClick = { everyDlg = true }) }
                    RowDivider()
                    SettingRow("Ends", r.repeatUntil?.let { "Until " + dayLabel(LocalDate.parse(it)) } ?: "Never", onClick = { pickUntil = true })
                }
            }
        }
        item {
            SectionLabel("Alerts")
            Panel {
                OffsetsPicker(r.offsets) { r = r.copy(offsets = it) }
                if (r.offsets.isEmpty()) Text("No alerts. This will only show in Today and Calendar.", color = look.muted, style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(start = 20.dp, bottom = 12.dp))
                RowDivider()
                SoundRow(r.sound, if (r.ringLikeAlarm) RingtoneManager.TYPE_ALARM else RingtoneManager.TYPE_NOTIFICATION) { r = r.copy(sound = it) }
                RowDivider()
                VibeRow(r.sound.vibe) { r = r.copy(sound = r.sound.copy(vibe = it)) }
                RowDivider()
                SwitchRow("Ring like an alarm", "Full screen, rings until dismissed", r.ringLikeAlarm) { r = r.copy(ringLikeAlarm = it) }
                if (r.ringLikeAlarm) VolumeRows(r.sound) { r = r.copy(sound = it) }
                RowDivider()
                SwitchRow("Keep notification", "Stays until you mark it done", r.persistent) { r = r.copy(persistent = it) }
                RowDivider()
                SettingRow("Snooze", "${r.snoozeMin} minutes", onClick = { snoozeDlg = true })
            }
        }
        item {
            SectionLabel("Colour")
            LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                items(Palette) { c -> ColorDot(c.color(), r.color == c, 30.dp) { r = r.copy(color = c) } }
            }
        }
        if (!isNew) item {
            Box(Modifier.fillMaxWidth().padding(top = 20.dp), contentAlignment = Alignment.Center) {
                SoftButton("Delete", icon = Icons.Rounded.DeleteOutline, color = MaterialTheme.colorScheme.error) { Store.deleteReminder(r.id); onClose() }
            }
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
    if (repeatDlg) ChoiceDialog("Repeat", repeatLabels, repeatLabels.first { it.first == r.repeat }, { it.second }, { repeatDlg = false }) {
        r = r.copy(repeat = it.first); repeatDlg = false
    }
    if (everyDlg) ChoiceDialog("Repeat every", (1..12).toList(), r.repeatEvery, { "$it" }, { everyDlg = false }) { r = r.copy(repeatEvery = it); everyDlg = false }
    if (snoozeDlg) ChoiceDialog("Snooze", listOf(5, 10, 15, 30, 60), r.snoozeMin, { "$it minutes" }, { snoozeDlg = false }) { r = r.copy(snoozeMin = it); snoozeDlg = false }
}
