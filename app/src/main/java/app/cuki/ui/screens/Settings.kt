package app.cuki.ui.screens

import android.Manifest
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import app.cuki.BuildConfig
import app.cuki.core.Native
import app.cuki.data.Backdrop
import app.cuki.data.BgKind
import app.cuki.data.ButtonShape
import app.cuki.data.FontChoice
import app.cuki.data.Store
import app.cuki.data.ThemeMode
import app.cuki.sched.Scheduler
import app.cuki.security.Auth
import app.cuki.ui.components.BgPalette
import app.cuki.ui.components.ChoiceDialog
import app.cuki.ui.components.ColorDot
import app.cuki.ui.components.DotRow
import app.cuki.ui.components.HeaderIcon
import app.cuki.ui.components.LabeledSlider
import app.cuki.ui.components.Panel
import app.cuki.ui.components.Pill
import app.cuki.ui.components.PrimaryButton
import app.cuki.ui.components.RowDivider
import app.cuki.ui.components.SectionLabel
import app.cuki.ui.components.SettingRow
import app.cuki.ui.components.SoftButton
import app.cuki.ui.components.SwitchRow
import app.cuki.ui.theme.LocalLook
import app.cuki.ui.theme.Palette
import app.cuki.ui.theme.color
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.ZoneId

const val DEVELOPER_URL = "https://darkzmaj.eu"
const val SOURCE_URL = "https://github.com/darkzmaj/CeeCee"

private fun openUrl(ctx: Context, url: String) {
    Auth.expectReturn()
    runCatching { ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
        .onFailure { Toast.makeText(ctx, "No browser installed", Toast.LENGTH_SHORT).show() }
}

@Composable
fun SettingsScreen(activity: FragmentActivity, onBack: () -> Unit) {
    val d by Store.state.collectAsState()
    val look = LocalLook.current
    val overlay = LocalOverlay.current
    fun page(p: @Composable (() -> Unit) -> Unit) { overlay.value = { p { overlay.value = null } } }
    BackHandler(onBack = onBack)

    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(start = 12.dp, end = 12.dp, bottom = 32.dp)) {
        item {
            Column(Modifier.fillMaxWidth()) {
                Box(Modifier.padding(start = 4.dp, top = 6.dp)) { HeaderIcon(Icons.AutoMirrored.Rounded.ArrowBack, "Back", onBack) }
                Box(Modifier.fillMaxWidth().height(170.dp), contentAlignment = Alignment.Center) {
                    Text("Settings", style = MaterialTheme.typography.displaySmall)
                }
            }
        }
        item {
            Panel {
                SettingRow("Appearance", "Theme, colours, font, background, buttons", Icons.Rounded.Palette, Color(0xFF3E91FF), onClick = { page { AppearancePage(it) } })
                RowDivider()
                SettingRow("Lock & privacy", if (d.security.anyLock) (if (d.security.biometric) "Password and fingerprint" else "Password") else "No lock",
                    Icons.Rounded.Lock, Color(0xFF8B5CF6), onClick = { page { LockPage(activity, it) } })
                RowDivider()
                SettingRow("Date & time", "Clock format, first day of week", Icons.Rounded.Schedule, Color(0xFF2FAF5F), onClick = { page { TimePage(it) } })
            }
        }
        item { Spacer(Modifier.height(14.dp)) }
        item {
            Panel {
                SettingRow("Notifications & alarms", "Make sure alerts are never late", Icons.Rounded.NotificationsActive, Color(0xFFFF8A3D), onClick = { page { ReliabilityPage(it) } })
                RowDivider()
                SettingRow("About CeeCee", "Version ${BuildConfig.VERSION_NAME}", Icons.Rounded.Info, Color(0xFF8E8E93), onClick = { page { AboutPage(it, onBack) } })
            }
        }
        item { Spacer(Modifier.height(14.dp)) }
        item {
            Panel {
                SettingRow("Developed by Maj Kovačič aka DarkZmaj", "darkzmaj.eu", Icons.Rounded.Person, look.accent, onClick = { openUrl(activity, DEVELOPER_URL) })
                RowDivider()
                SettingRow("Source code", "github.com/darkzmaj/CeeCee", Icons.Rounded.Code, Color(0xFF6E6E73), onClick = { openUrl(activity, SOURCE_URL) })
            }
        }
    }
}

// ---------------------------------------------------------------- appearance

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AppearancePage(onBack: () -> Unit) {
    val d by Store.state.collectAsState()
    val a = d.appearance
    val c = app.cuki.ui.components.ctx()
    var fontDlg by remember { mutableStateOf(false) }
    val pickImage = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            runCatching { c.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION) }
            Store.appearance { it.copy(backdrop = it.backdrop.copy(kind = BgKind.IMAGE, imageUri = uri.toString()), cardAlpha = it.cardAlpha.coerceAtMost(0.85f)) }
        }
    }
    fun bd(f: (Backdrop) -> Backdrop) = Store.appearance { it.copy(backdrop = f(it.backdrop)) }
    FullPage("Appearance", onBack) {
        item { SectionLabel("Theme") }
        item {
            Panel {
                Row(Modifier.padding(horizontal = 20.dp, vertical = 14.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ThemeMode.entries.forEach { m -> Pill(m.label, a.mode == m) { Store.appearance { it.copy(mode = m) } } }
                }
                if (Build.VERSION.SDK_INT >= 31) { RowDivider(); SwitchRow("Wallpaper colours", "Use colours from your wallpaper", a.dynamicColor) { v -> Store.appearance { it.copy(dynamicColor = v) } } }
            }
        }
        item { SectionLabel("Accent colour") }
        item {
            Panel {
                LazyRow(contentPadding = PaddingValues(20.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(Palette) { col -> ColorDot(col.color(), a.accent == col && !a.dynamicColor) { Store.appearance { it.copy(accent = col, dynamicColor = false) } } }
                }
            }
        }
        item { SectionLabel("Text") }
        item {
            Panel {
                SettingRow("Font", a.font.label, onClick = { fontDlg = true })
                RowDivider()
                LabeledSlider("Text size", a.fontScale, 0.85f..1.3f, "${(a.fontScale * 100).toInt()}%") { v -> Store.appearance { it.copy(fontScale = v) } }
            }
        }
        item { SectionLabel("Background") }
        item {
            Panel {
                FlowRow(Modifier.padding(horizontal = 20.dp, vertical = 14.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Pill("None", a.backdrop.kind == null) { bd { it.copy(kind = null) } }
                    BgKind.entries.forEach { k ->
                        Pill(k.label, a.backdrop.kind == k) {
                            if (k == BgKind.IMAGE) { Auth.expectReturn(); pickImage.launch(arrayOf("image/*")) } else bd { it.copy(kind = k) }
                        }
                    }
                }
                when (a.backdrop.kind) {
                    BgKind.COLOR -> DotRow("Colour", BgPalette, a.backdrop.color1) { v -> bd { it.copy(color1 = v) } }
                    BgKind.GRADIENT -> {
                        DotRow("Top colour", BgPalette, a.backdrop.color1) { v -> bd { it.copy(color1 = v) } }
                        DotRow("Bottom colour", BgPalette, a.backdrop.color2) { v -> bd { it.copy(color2 = v) } }
                    }
                    BgKind.IMAGE -> {
                        SettingRow("Change image", chevron = true, onClick = { Auth.expectReturn(); pickImage.launch(arrayOf("image/*")) })
                        LabeledSlider("Fade image", a.backdrop.dim, 0f..0.9f, "${(a.backdrop.dim * 100).toInt()}%") { v -> bd { it.copy(dim = v) } }
                    }
                    null -> Unit
                }
                if (a.backdrop.kind != null) {
                    RowDivider()
                    LabeledSlider("Card transparency", 1f - a.cardAlpha, 0f..0.8f, "${((1f - a.cardAlpha) * 100).toInt()}%") { v -> Store.appearance { it.copy(cardAlpha = 1f - v) } }
                }
            }
        }
        item { SectionLabel("Buttons") }
        item {
            Panel {
                Row(Modifier.padding(horizontal = 20.dp, vertical = 14.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ButtonShape.entries.filter { it != ButtonShape.CIRCLE }.forEach { b -> Pill(b.label, a.buttonShape == b) { Store.appearance { it.copy(buttonShape = b) } } }
                }
                Row(Modifier.padding(start = 20.dp, end = 20.dp, bottom = 18.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    PrimaryButton("Preview", Modifier.weight(1f)) {}
                    SoftButton("Secondary", Modifier.weight(1f)) {}
                }
            }
        }
        item { SectionLabel("Motion & feel") }
        item {
            Panel {
                LabeledSlider("Animations", a.animSpeed, 0f..2f, if (a.animSpeed < 0.1f) "Off" else "%.1fx".format(a.animSpeed)) { v ->
                    Store.appearance { it.copy(animSpeed = if (v < 0.1f) 0f else v) }
                }
                RowDivider()
                SwitchRow("Vibrate on touch", null, a.haptics) { v -> Store.appearance { it.copy(haptics = v) } }
                RowDivider()
                SettingRow("Reset appearance", onClick = { Store.update { it.copy(appearance = app.cuki.data.Appearance()) } })
            }
        }
    }
    if (fontDlg) ChoiceDialog("Font", FontChoice.entries, a.font, { it.label }, { fontDlg = false }) { f -> Store.appearance { it.copy(font = f) }; fontDlg = false }
}

// ---------------------------------------------------------------- lock

@Composable
private fun LockPage(activity: FragmentActivity, onBack: () -> Unit) {
    val d by Store.state.collectAsState()
    val s = d.security
    var setPw by remember { mutableStateOf(false) }
    var confirmOff by remember { mutableStateOf(false) }
    var autoDlg by remember { mutableStateOf(false) }
    val bioAvail = Auth.biometricAvailable(activity)
    val autoOpts = listOf(0 to "Immediately", 30 to "After 30 seconds", 60 to "After 1 minute", 300 to "After 5 minutes", 900 to "After 15 minutes")
    FullPage("Lock & privacy", onBack) {
        item { SectionLabel("Screen lock") }
        item {
            Panel {
                SwitchRow("Password", if (s.anyLock) "On" else "Off — anyone with your phone can open CeeCee", s.anyLock) { on -> if (on) setPw = true else confirmOff = true }
                if (s.anyLock) {
                    RowDivider()
                    SettingRow("Change password", onClick = { setPw = true })
                    RowDivider()
                    SwitchRow(
                        "Fingerprint", if (bioAvail) "Unlock with your fingerprint; the password still works" else "Add a fingerprint in your phone's settings first",
                        s.biometric, enabled = bioAvail,
                    ) { on ->
                        Auth.promptBiometric(activity, if (on) "Confirm fingerprint" else "Confirm to turn off") { ok, _ -> if (ok) Store.security { it.copy(biometric = on) } }
                    }
                    RowDivider()
                    SettingRow("Lock automatically", autoOpts.firstOrNull { it.first == s.autoLockSec }?.second ?: "Immediately", onClick = { autoDlg = true })
                }
            }
        }
        item { SectionLabel("Privacy") }
        item {
            Panel {
                SwitchRow("Block screenshots", "Also hides CeeCee in recent apps", s.secureScreen) { v -> Store.security { it.copy(secureScreen = v) } }
                RowDivider()
                SwitchRow("Hide notification text", "Show \"CeeCee reminder\" instead of the title", s.hideNotificationContent) { v -> Store.security { it.copy(hideNotificationContent = v) } }
            }
        }
        item {
            Text(
                "Your data is always encrypted on this phone (AES-256-GCM, key kept in the Android Keystore). The lock adds a login on top. Alarms still ring while CeeCee is locked.",
                style = MaterialTheme.typography.bodySmall, color = LocalLook.current.muted, modifier = Modifier.padding(20.dp),
            )
        }
    }
    if (setPw) PasswordDialog(needCurrent = s.anyLock, onDismiss = { setPw = false })
    if (confirmOff) PasswordDialog(needCurrent = true, turnOff = true, onDismiss = { confirmOff = false })
    if (autoDlg) ChoiceDialog("Lock automatically", autoOpts, autoOpts.firstOrNull { it.first == s.autoLockSec } ?: autoOpts[0], { it.second }, { autoDlg = false }) { o ->
        Store.security { it.copy(autoLockSec = o.first) }; autoDlg = false
    }
}

@Composable
private fun PasswordDialog(needCurrent: Boolean, turnOff: Boolean = false, onDismiss: () -> Unit) {
    var current by remember { mutableStateOf("") }
    var pw by remember { mutableStateOf("") }
    var again by remember { mutableStateOf("") }
    var err by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val c = app.cuki.ui.components.ctx()
    val valid = (!needCurrent || current.isNotEmpty()) && (turnOff || (pw.length >= 4 && pw == again))
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (turnOff) "Turn off password" else if (needCurrent) "Change password" else "Set a password") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                @Composable fun field(v: String, label: String, set: (String) -> Unit) = OutlinedTextField(
                    v, { set(it); err = null }, label = { Text(label) }, singleLine = true,
                    visualTransformation = PasswordVisualTransformation(), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                )
                if (needCurrent) field(current, "Current password") { current = it }
                if (!turnOff) {
                    field(pw, "New password") { pw = it }
                    field(again, "Confirm new password") { again = it }
                    Text(if (pw.isNotEmpty() && pw.length < 4) "Use at least 4 characters" else if (again.isNotEmpty() && pw != again) "Passwords don't match" else "",
                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                }
                err?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error) }
            }
        },
        confirmButton = {
            TextButton(enabled = valid && !busy, onClick = {
                busy = true
                scope.launch {
                    val ok = !needCurrent || withContext(Dispatchers.Default) { Auth.verifyPassword(current) } == Auth.Check.Ok
                    if (!ok) { err = "Current password is wrong"; busy = false; return@launch }
                    if (turnOff) Auth.clearPassword() else withContext(Dispatchers.Default) { Auth.setPassword(pw) }
                    Auth.markUnlocked()
                    Toast.makeText(c, if (turnOff) "Lock turned off" else "Password saved", Toast.LENGTH_SHORT).show()
                    onDismiss()
                }
            }) { Text(if (busy) "…" else if (turnOff) "Turn off" else "Save") }
        },
        dismissButton = { TextButton(onDismiss) { Text("Cancel") } },
    )
}

// ---------------------------------------------------------------- date & time

@Composable
private fun TimePage(onBack: () -> Unit) {
    val d by Store.state.collectAsState()
    val a = d.appearance
    FullPage("Date & time", onBack) {
        item { SectionLabel("Clock format") }
        item {
            Panel {
                Row(Modifier.padding(horizontal = 20.dp, vertical = 14.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Pill("Phone setting", a.clock24h == null) { Store.appearance { it.copy(clock24h = null) } }
                    Pill("12-hour", a.clock24h == false) { Store.appearance { it.copy(clock24h = false) } }
                    Pill("24-hour", a.clock24h == true) { Store.appearance { it.copy(clock24h = true) } }
                }
                RowDivider()
                SwitchRow("Week starts on Monday", null, a.weekStartsMonday) { v -> Store.appearance { it.copy(weekStartsMonday = v) } }
            }
        }
        item {
            Text("Time zone: ${ZoneId.systemDefault().id}. CeeCee follows your phone, so alerts always ring on local time when you travel.",
                style = MaterialTheme.typography.bodySmall, color = LocalLook.current.muted, modifier = Modifier.padding(20.dp))
        }
    }
}

// ---------------------------------------------------------------- reliability

@Composable
private fun ReliabilityPage(onBack: () -> Unit) {
    val ctx = app.cuki.ui.components.ctx()
    var tick by remember { mutableIntStateOf(0) }
    val owner = LocalLifecycleOwner.current
    DisposableEffect(owner) {
        val o = LifecycleEventObserver { _, e -> if (e == Lifecycle.Event.ON_RESUME) tick++ }
        owner.lifecycle.addObserver(o); onDispose { owner.lifecycle.removeObserver(o) }
    }
    val notifLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { tick++ }
    @Suppress("UNUSED_EXPRESSION") tick
    val nm = ctx.getSystemService(NotificationManager::class.java)
    val notifOk = Build.VERSION.SDK_INT < 33 || ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
    val exactOk = Scheduler.canExact(ctx)
    val fullOk = Build.VERSION.SDK_INT < 34 || nm.canUseFullScreenIntent()
    val batteryOk = ctx.getSystemService(PowerManager::class.java).isIgnoringBatteryOptimizations(ctx.packageName)
    fun settings(action: String) { Auth.expectReturn(); runCatching { ctx.startActivity(Intent(action, Uri.parse("package:${ctx.packageName}"))) } }
    FullPage("Notifications & alarms", onBack) {
        item { SectionLabel("Permissions") }
        item {
            Panel {
                PermRow("Notifications", "Reminders and note deadlines", notifOk) {
                    if (Build.VERSION.SDK_INT >= 33) { Auth.expectReturn(); runCatching { notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) } }
                }
                RowDivider()
                PermRow("Exact alarms", "Ring on the exact minute", exactOk) { if (Build.VERSION.SDK_INT >= 31) settings(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM) }
                RowDivider()
                PermRow("Full-screen alarms", "Show the ring screen over the lock screen", fullOk) { if (Build.VERSION.SDK_INT >= 34) settings(Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT) }
                RowDivider()
                @Suppress("BatteryLife")
                PermRow("No battery limits", "Stops the phone from delaying alarms", batteryOk) { settings(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS) }
            }
        }
        item {
            Text("When everything says Allowed, alarms and reminders fire on time even when the phone is asleep.",
                style = MaterialTheme.typography.bodySmall, color = LocalLook.current.muted, modifier = Modifier.padding(20.dp))
        }
    }
}

@Composable
private fun PermRow(title: String, sub: String, ok: Boolean, fix: () -> Unit) {
    SettingRow(title, sub, onClick = if (ok) null else fix) {
        Text(if (ok) "Allowed" else "Allow", style = MaterialTheme.typography.labelLarge, color = if (ok) Color(0xFF2FAF5F) else LocalLook.current.accent,
            modifier = Modifier.padding(start = 12.dp))
    }
}

// ---------------------------------------------------------------- about

@Composable
private fun AboutPage(onBack: () -> Unit, closeSettings: () -> Unit) {
    val look = LocalLook.current
    val c = app.cuki.ui.components.ctx()
    var confirm by remember { mutableStateOf(false) }
    FullPage("About CeeCee", onBack) {
        item {
            Column(Modifier.fillMaxWidth().padding(vertical = 28.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Logo(84.dp)
                Spacer(Modifier.height(14.dp))
                Text("CeeCee", style = MaterialTheme.typography.headlineSmall)
                Text("Version ${BuildConfig.VERSION_NAME}", style = MaterialTheme.typography.bodyMedium, color = look.muted)
            }
        }
        item {
            Panel {
                SettingRow("Developed by Maj Kovačič aka DarkZmaj", "darkzmaj.eu", onClick = { openUrl(c, DEVELOPER_URL) })
                RowDivider()
                SettingRow("Source code", "github.com/darkzmaj/CeeCee", onClick = { openUrl(c, SOURCE_URL) })
            }
        }
        item { SectionLabel("Security") }
        item {
            Panel {
                SettingRow("Storage", "AES-256-GCM, key in Android Keystore")
                RowDivider()
                SettingRow("Network", "None. CeeCee has no internet permission")
                RowDivider()
                SettingRow("Backups", "Off. Nothing leaves this phone")
                RowDivider()
                SettingRow("Native core", runCatching { Native.version() }.getOrDefault("unavailable"))
            }
        }
        item {
            Box(Modifier.fillMaxWidth().padding(top = 20.dp), contentAlignment = Alignment.Center) {
                SoftButton("Erase all data", color = MaterialTheme.colorScheme.error) { confirm = true }
            }
        }
    }
    if (confirm) AlertDialog(
        onDismissRequest = { confirm = false },
        title = { Text("Erase everything?") },
        text = { Text("All notes, reminders, alarms, timers, settings and the encryption key are destroyed. This can't be undone.") },
        confirmButton = { TextButton({ confirm = false; Store.wipeAll(); Auth.markUnlocked(); onBack(); closeSettings() }) { Text("Erase", color = MaterialTheme.colorScheme.error) } },
        dismissButton = { TextButton({ confirm = false }) { Text("Cancel") } },
    )
}

