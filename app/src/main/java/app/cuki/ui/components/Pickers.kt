package app.cuki.ui.components

import android.app.Activity
import android.content.Intent
import android.media.RingtoneManager
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TimePickerDefaults
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import app.cuki.data.SoundSpec
import app.cuki.data.Vibe
import app.cuki.ui.offsetLabel
import app.cuki.ui.theme.LocalLook
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneOffset

/** Row that opens the system ringtone picker; the switch turns sound off. type: RingtoneManager.TYPE_ALARM / TYPE_NOTIFICATION */
@Composable
fun SoundRow(spec: SoundSpec, type: Int, title: String = "Sound", onChange: (SoundSpec) -> Unit) {
    val c = ctx()
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { res ->
        if (res.resultCode == Activity.RESULT_OK) {
            @Suppress("DEPRECATION")
            val uri: Uri? = res.data?.getParcelableExtra(RingtoneManager.EXTRA_RINGTONE_PICKED_URI)
            if (uri == null) onChange(spec.copy(uri = "silent", name = "Silent"))
            else onChange(spec.copy(uri = uri.toString(), name = runCatching { RingtoneManager.getRingtone(c, uri)?.getTitle(c) }.getOrNull() ?: "Custom"))
        }
    }
    val on = spec.uri != "silent"
    SettingRow(title, if (on) spec.name else "Off", onClick = {
        val i = Intent(RingtoneManager.ACTION_RINGTONE_PICKER)
            .putExtra(RingtoneManager.EXTRA_RINGTONE_TYPE, type)
            .putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_SILENT, true)
            .putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_DEFAULT, true)
            .putExtra(RingtoneManager.EXTRA_RINGTONE_TITLE, title)
            .putExtra(RingtoneManager.EXTRA_RINGTONE_EXISTING_URI, spec.uri?.takeIf { it != "silent" }?.let(Uri::parse))
        app.cuki.security.Auth.expectReturn()
        launcher.launch(i)
    }) {
        Spacer(Modifier.width(12.dp))
        CSwitch(on, { v -> onChange(if (v) spec.copy(uri = null, name = "Default") else spec.copy(uri = "silent", name = "Silent")) })
    }
}

@Composable
fun VibeRow(v: Vibe, onChange: (Vibe) -> Unit) {
    val c = ctx()
    var open by remember { mutableStateOf(false) }
    SettingRow("Vibration", if (v == Vibe.NONE) "Off" else v.label, onClick = { open = true }) {
        Spacer(Modifier.width(12.dp))
        CSwitch(v != Vibe.NONE, { on -> onChange(if (on) Vibe.DEFAULT else Vibe.NONE) })
    }
    if (open) ChoiceDialog("Vibration pattern", Vibe.entries.filter { it != Vibe.NONE }, v, { it.label }, { open = false }) {
        onChange(it); previewVibe(c, it)
    }
}

/** Radio list in a dialog. Selecting keeps it open so sounds/vibrations can be previewed. */
@Composable
fun <T> ChoiceDialog(title: String, options: List<T>, selected: T, label: (T) -> String, onDismiss: () -> Unit, onPick: (T) -> Unit) {
    val look = LocalLook.current
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                options.forEach { o ->
                    Row(Modifier.fillMaxWidth().clickable { onPick(o) }.padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                        RadioButton(o == selected, { onPick(o) }, colors = RadioButtonDefaults.colors(selectedColor = look.accent))
                        Text(label(o), style = MaterialTheme.typography.bodyLarge)
                    }
                }
            }
        },
        confirmButton = { TextButton(onDismiss) { Text("Done") } },
    )
}

@Composable
fun LabeledSlider(label: String, value: Float, range: ClosedFloatingPointRange<Float>, valueText: String, onChange: (Float) -> Unit) {
    val look = LocalLook.current
    Column(Modifier.padding(horizontal = 20.dp, vertical = 10.dp)) {
        Row {
            Text(label, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
            Text(valueText, style = MaterialTheme.typography.bodyMedium, color = look.accent)
        }
        Slider(
            value, onChange, valueRange = range,
            colors = SliderDefaults.colors(thumbColor = look.accent, activeTrackColor = look.accent, inactiveTrackColor = look.muted.copy(alpha = 0.25f)),
        )
    }
}

@Composable
fun VolumeRows(spec: SoundSpec, onChange: (SoundSpec) -> Unit) {
    LabeledSlider("Volume", spec.volume, 0.05f..1f, "${(spec.volume * 100).toInt()}%") { onChange(spec.copy(volume = it)) }
    SwitchRow("Gradually increase volume", "Fades in over 30 seconds", spec.ramp) { onChange(spec.copy(ramp = it)) }
}

val OffsetPresets = listOf(0, 5, 10, 15, 30, 60, 120, 1440, 2880, 10080)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OffsetsPicker(selected: List<Int>, onChange: (List<Int>) -> Unit) {
    var custom by remember { mutableStateOf(false) }
    val all = (OffsetPresets + selected).distinct().sorted()
    FlowRow(Modifier.padding(horizontal = 20.dp, vertical = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        all.forEach { m ->
            Pill(offsetLabel(m), m in selected) { onChange(if (m in selected) selected - m else (selected + m).sortedDescending()) }
        }
        Pill("Custom", false, icon = Icons.Rounded.Add) { custom = true }
    }
    if (custom) {
        var amount by remember { mutableStateOf("") }
        var unit by remember { mutableStateOf(1) }
        AlertDialog(
            onDismissRequest = { custom = false },
            title = { Text("Custom warning") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(amount, { amount = it.filter(Char::isDigit).take(4) }, label = { Text("How long before") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Pill("Minutes", unit == 1) { unit = 1 }; Pill("Hours", unit == 60) { unit = 60 }; Pill("Days", unit == 1440) { unit = 1440 }
                    }
                }
            },
            confirmButton = {
                TextButton({ amount.toIntOrNull()?.let { onChange((selected + it * unit).distinct().sortedDescending()) }; custom = false }) { Text("Add") }
            },
            dismissButton = { TextButton({ custom = false }) { Text("Cancel") } },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DateDialog(initial: LocalDate, onDismiss: () -> Unit, onPick: (LocalDate) -> Unit) {
    val st = rememberDatePickerState(initial.atStartOfDay().toInstant(ZoneOffset.UTC).toEpochMilli())
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton({ st.selectedDateMillis?.let { onPick(Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate()) }; onDismiss() }) { Text("OK") }
        },
        dismissButton = { TextButton(onDismiss) { Text("Cancel") } },
    ) { DatePicker(st) }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TimeDialog(initial: LocalTime, is24: Boolean, title: String = "Pick time", onDismiss: () -> Unit, onPick: (LocalTime) -> Unit) {
    val st = rememberTimePickerState(initial.hour, initial.minute, is24)
    val look = LocalLook.current
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            TimePicker(
                st,
                colors = TimePickerDefaults.colors(
                    selectorColor = look.accent,
                    timeSelectorSelectedContainerColor = look.accent.copy(alpha = 0.2f),
                    periodSelectorSelectedContainerColor = look.accent.copy(alpha = 0.2f),
                ),
            )
        },
        confirmButton = { TextButton({ onPick(LocalTime.of(st.hour, st.minute)); onDismiss() }) { Text("OK") } },
        dismissButton = { TextButton(onDismiss) { Text("Cancel") } },
    )
}
