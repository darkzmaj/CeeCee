package app.cuki.ui.screens

import android.Manifest
import android.app.NotificationManager
import android.content.ClipData
import android.content.ClipDescription
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import android.os.PersistableBundle
import android.os.PowerManager
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Animation
import androidx.compose.material.icons.rounded.BatterySaver
import androidx.compose.material.icons.rounded.BlurOn
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Label
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.ScreenLockPortrait
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.Wallpaper
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.runtime.DisposableEffect
import app.cuki.BuildConfig
import app.cuki.core.Native
import app.cuki.data.BgStyle
import app.cuki.data.FontChoice
import app.cuki.data.Security
import app.cuki.data.Store
import app.cuki.data.ThemeMode
import app.cuki.data.UnlockPolicy
import app.cuki.security.Auth
import app.cuki.sched.Scheduler
import app.cuki.ui.components.ColorDot
import app.cuki.ui.components.GlassCard
import app.cuki.ui.components.GradientButton
import app.cuki.ui.components.IconBubble
import app.cuki.ui.components.OffsetsPicker
import app.cuki.ui.components.Pill
import app.cuki.ui.components.SectionTitle
import app.cuki.ui.components.SoftButton
import app.cuki.ui.components.SoundPicker
import app.cuki.ui.components.ToggleRow
import app.cuki.ui.components.VibePicker
import app.cuki.ui.components.bounceClick
import app.cuki.ui.theme.LocalLook
import app.cuki.ui.theme.Palette
import app.cuki.ui.theme.argb
import app.cuki.ui.theme.color
import app.cuki.ui.theme.family
import java.time.ZoneId

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(activity: FragmentActivity, onBack: () -> Unit) {
    val d by Store.state.collectAsState()
    val a = d.appearance
    val look = LocalLook.current
    val ctx = activity

    LazyColumn(Modifier.fillMaxSize().statusBarsPadding(), contentPadding = PaddingValues(start = 18.dp, end = 18.dp, bottom = 60.dp)) {
        item {
            Row(Modifier.padding(top = 10.dp, bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                HeaderIcon(Icons.AutoMirrored.Rounded.ArrowBack, "Back", onBack)
                Spacer(Modifier.width(12.dp))
                Text("Settings", style = MaterialTheme.typography.headlineLarge)
            }
        }

        // ---------------- Appearance ----------------
        item { SectionTitle("Theme") }
        item {
            GlassCard(Modifier.fillMaxWidth()) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    ThemeMode.entries.forEach { m ->
                        Pill(m.name.lowercase().replaceFirstChar { it.uppercase() }.replace("Amoled", "AMOLED black"), a.mode == m) { Store.appearance { it.copy(mode = m) } }
                    }
                }
                if (Build.VERSION.SDK_INT >= 31) ToggleRow("Material You", "Use colours from your wallpaper", a.dynamicColor, Icons.Rounded.Wallpaper) { v -> Store.appearance { it.copy(dynamicColor = v) } }
            }
        }
        item { SectionTitle("Colours") }
        item {
            GlassCard(Modifier.fillMaxWidth()) {
                var which by remember { mutableIntStateOf(0) }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Pill("Primary", which == 0, color = a.accent.color()) { which = 0 }
                    Pill("Secondary", which == 1, color = a.accent2.color()) { which = 1 }
                }
                Spacer(Modifier.height(14.dp))
                val cur = if (which == 0) a.accent else a.accent2
                fun setC(c: Long) = Store.appearance { if (which == 0) it.copy(accent = c, dynamicColor = false) else it.copy(accent2 = c, dynamicColor = false) }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Palette.forEach { c -> ColorDot(c.color(), cur == c) { setC(c) } }
                }
                Spacer(Modifier.height(14.dp))
                HsvEditor(cur) { setC(it) }
                Spacer(Modifier.height(8.dp))
                Box(Modifier.fillMaxWidth().height(54.dp).clip(RoundedCornerShape(look.corner)).background(Brush.linearGradient(listOf(look.accent, look.accent2))), contentAlignment = Alignment.Center) {
                    Text("Preview gradient", color = Color.White, style = MaterialTheme.typography.labelLarge)
                }
            }
        }
        item { SectionTitle("Background") }
        item {
            GlassCard(Modifier.fillMaxWidth()) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    BgStyle.entries.forEach { b -> Pill(b.label, a.bg == b) { Store.appearance { it.copy(bg = b) } } }
                }
                LabeledSlider("Intensity", a.bgIntensity, 0f..1.5f, "${(a.bgIntensity * 100).toInt()}%") { v -> Store.appearance { it.copy(bgIntensity = v) } }
                ToggleRow("Glass cards", "Translucent frosted surfaces", a.glass, Icons.Rounded.BlurOn) { v -> Store.appearance { it.copy(glass = v) } }
            }
        }
        item { SectionTitle("Font") }
        item {
            GlassCard(Modifier.fillMaxWidth()) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    FontChoice.entries.forEach { f ->
                        val fam = remember(f) { f.family() }
                        val sel = a.font == f
                        Box(
                            Modifier.clip(RoundedCornerShape(14.dp)).bounceClick { Store.appearance { it.copy(font = f) } }
                                .background(if (sel) look.accent else look.muted.copy(alpha = 0.1f)).padding(horizontal = 14.dp, vertical = 10.dp)
                        ) { Text(f.label, fontFamily = fam, fontSize = 16.sp, color = if (sel) Color.White else MaterialTheme.colorScheme.onSurface) }
                    }
                }
                LabeledSlider("Text size", a.fontScale, 0.85f..1.3f, "${(a.fontScale * 100).toInt()}%") { v -> Store.appearance { it.copy(fontScale = v) } }
            }
        }
        item { SectionTitle("Shape & motion") }
        item {
            GlassCard(Modifier.fillMaxWidth()) {
                LabeledSlider("Corners", a.corner.toFloat(), 4f..36f, "${a.corner}dp") { v -> Store.appearance { it.copy(corner = v.toInt()) } }
                LabeledSlider("Animation speed", a.animSpeed, 0f..2f, if (a.animSpeed < 0.1f) "Off" else "%.1fx".format(a.animSpeed)) { v ->
                    Store.appearance { it.copy(animSpeed = if (v < 0.1f) 0f else v) }
                }
                ToggleRow("Haptic feedback", null, a.haptics, Icons.Rounded.TouchApp) { v -> Store.appearance { it.copy(haptics = v) } }
                ToggleRow("Labels in navigation bar", null, a.navLabels, Icons.Rounded.Label) { v -> Store.appearance { it.copy(navLabels = v) } }
                Spacer(Modifier.height(6.dp))
                SoftButton("Reset appearance", icon = Icons.Rounded.Animation) { Store.update { it.copy(appearance = app.cuki.data.Appearance()) } }
            }
        }

        // ---------------- Time ----------------
        item { SectionTitle("Time & date") }
        item {
            GlassCard(Modifier.fillMaxWidth()) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Pill("System", a.clock24h == null) { Store.appearance { it.copy(clock24h = null) } }
                    Pill("12-hour", a.clock24h == false) { Store.appearance { it.copy(clock24h = false) } }
                    Pill("24-hour", a.clock24h == true) { Store.appearance { it.copy(clock24h = true) } }
                }
                ToggleRow("Show seconds", null, a.showSeconds, Icons.Rounded.Timer) { v -> Store.appearance { it.copy(showSeconds = v) } }
                ToggleRow("Week starts on Monday", null, a.weekStartsMonday, Icons.Rounded.Schedule) { v -> Store.appearance { it.copy(weekStartsMonday = v) } }
                Text("Time zone: ${ZoneId.systemDefault().id} — follows your device automatically, so reminders always ring on local time wherever you are.",
                    style = MaterialTheme.typography.bodySmall, color = look.muted, modifier = Modifier.padding(top = 6.dp))
            }
        }

        // ---------------- Notification defaults ----------------
        item { SectionTitle("Defaults for new reminders") }
        item {
            GlassCard(Modifier.fillMaxWidth()) {
                Text("Alert me", style = MaterialTheme.typography.titleSmall)
                Spacer(Modifier.height(8.dp))
                OffsetsPicker(d.defaults.reminderOffsets) { v -> Store.defaults { it.copy(reminderOffsets = v) } }
                Spacer(Modifier.height(14.dp))
                Text("Reminder sound", style = MaterialTheme.typography.titleSmall)
                Spacer(Modifier.height(8.dp))
                SoundPicker(d.defaults.reminderSound, RingtoneManager.TYPE_NOTIFICATION) { v -> Store.defaults { it.copy(reminderSound = v) } }
                Spacer(Modifier.height(8.dp))
                VibePicker(d.defaults.reminderSound.vibe) { v -> Store.defaults { it.copy(reminderSound = it.reminderSound.copy(vibe = v)) } }
            }
        }
        item { SectionTitle("Defaults for alarms & timers") }
        item {
            GlassCard(Modifier.fillMaxWidth()) {
                Text("Alarm sound", style = MaterialTheme.typography.titleSmall); Spacer(Modifier.height(8.dp))
                SoundPicker(d.defaults.alarmSound, RingtoneManager.TYPE_ALARM) { v -> Store.defaults { it.copy(alarmSound = v) } }
                Spacer(Modifier.height(8.dp))
                VibePicker(d.defaults.alarmSound.vibe) { v -> Store.defaults { it.copy(alarmSound = it.alarmSound.copy(vibe = v)) } }
                Spacer(Modifier.height(14.dp))
                Text("Timer sound", style = MaterialTheme.typography.titleSmall); Spacer(Modifier.height(8.dp))
                SoundPicker(d.defaults.timerSound, RingtoneManager.TYPE_ALARM) { v -> Store.defaults { it.copy(timerSound = v) } }
                Spacer(Modifier.height(8.dp))
                VibePicker(d.defaults.timerSound.vibe) { v -> Store.defaults { it.copy(timerSound = it.timerSound.copy(vibe = v)) } }
                Spacer(Modifier.height(14.dp))
                Text("Snooze length", style = MaterialTheme.typography.titleSmall); Spacer(Modifier.height(8.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(1, 3, 5, 10, 15, 30).forEach { m -> Pill("$m min", d.defaults.snoozeMin == m) { Store.defaults { it.copy(snoozeMin = m) } } }
                }
            }
        }

        // ---------------- Security ----------------
        item { SectionTitle("Security & privacy") }
        item { SecurityCard(activity, d.security) }

        // ---------------- Permissions ----------------
        item { SectionTitle("Reliability") }
        item { PermissionsCard(ctx) }

        // ---------------- About ----------------
        item { SectionTitle("About") }
        item {
            GlassCard(Modifier.fillMaxWidth()) {
                Text("Cuki ${BuildConfig.VERSION_NAME}", style = MaterialTheme.typography.titleMedium)
                Text(
                    "Native core: ${runCatching { Native.version() }.getOrDefault("unavailable")}\n" +
                        "Storage: AES-256-GCM vault, key wrapped by Android Keystore\n" +
                        "Network: none — the app has no internet permission\nBackups: disabled, nothing leaves this device",
                    style = MaterialTheme.typography.bodySmall, color = look.muted, modifier = Modifier.padding(top = 4.dp),
                )
                Spacer(Modifier.height(14.dp))
                var confirm by remember { mutableStateOf(false) }
                SoftButton("Erase all data", icon = Icons.Rounded.DeleteForever, color = MaterialTheme.colorScheme.error) { confirm = true }
                if (confirm) AlertDialog(
                    onDismissRequest = { confirm = false },
                    title = { Text("Erase everything?") },
                    text = { Text("All reminders, alarms, timers, settings and the encryption key are destroyed. This cannot be undone.") },
                    confirmButton = { TextButton({ confirm = false; Store.wipeAll(); Auth.markUnlocked(); onBack() }) { Text("Erase", color = MaterialTheme.colorScheme.error) } },
                    dismissButton = { TextButton({ confirm = false }) { Text("Cancel") } },
                )
            }
        }
    }
}

@Composable
private fun LabeledSlider(label: String, value: Float, range: ClosedFloatingPointRange<Float>, valueText: String, onChange: (Float) -> Unit) {
    val look = LocalLook.current
    Row(Modifier.padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.width(118.dp))
        Slider(value, onChange, valueRange = range, modifier = Modifier.weight(1f),
            colors = SliderDefaults.colors(thumbColor = look.accent, activeTrackColor = look.accent))
        Text(valueText, style = MaterialTheme.typography.labelMedium, color = look.muted, modifier = Modifier.width(48.dp), textAlign = TextAlign.End)
    }
}

@Composable
private fun HsvEditor(argb: Long, onChange: (Long) -> Unit) {
    val hsv = FloatArray(3).also { android.graphics.Color.colorToHSV(argb.toInt(), it) }
    fun emit(h: Float = hsv[0], s: Float = hsv[1], v: Float = hsv[2]) = onChange(android.graphics.Color.HSVToColor(floatArrayOf(h, s, v)).toLong() and 0xFFFFFFFFL)
    val hues = (0..6).map { Color.hsv(it * 60f % 360f, 1f, 1f) }
    Column {
        Box(Modifier.fillMaxWidth().height(10.dp).padding(horizontal = 10.dp).clip(CircleShape).background(Brush.horizontalGradient(hues)))
        LabeledSlider("Hue", hsv[0], 0f..359f, "${hsv[0].toInt()}°") { emit(h = it) }
        LabeledSlider("Saturation", hsv[1], 0f..1f, "${(hsv[1] * 100).toInt()}%") { emit(s = it) }
        LabeledSlider("Brightness", hsv[2], 0.2f..1f, "${(hsv[2] * 100).toInt()}%") { emit(v = it) }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SecurityCard(activity: FragmentActivity, s: Security) {
    val look = LocalLook.current
    var setupTotp by remember { mutableStateOf(false) }
    var confirmDisableTotp by remember { mutableStateOf(false) }
    val bioAvail = Auth.biometricAvailable(activity)
    GlassCard(Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconBubble(Icons.Rounded.Shield, Color(0xFF34C77B))
            Spacer(Modifier.width(12.dp))
            Column {
                Text(if (s.anyLock) "Protected" else "Open — no login", style = MaterialTheme.typography.titleMedium)
                Text("Data is always encrypted on-device. A lock adds a login on top.", style = MaterialTheme.typography.bodySmall, color = look.muted)
            }
        }
        Spacer(Modifier.height(10.dp))
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            IconBubble(Icons.Rounded.Key, look.accent, size = 36.dp)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text("Google Authenticator", style = MaterialTheme.typography.bodyLarge)
                Text(if (s.totpEnabled) "On · 6-digit code required" else "Off", style = MaterialTheme.typography.bodySmall, color = look.muted)
            }
            if (s.totpEnabled) SoftButton("Turn off", color = MaterialTheme.colorScheme.error) { confirmDisableTotp = true }
            else SoftButton("Set up") { setupTotp = true }
        }
        ToggleRow(
            "Fingerprint", if (bioAvail) "Unlock with your fingerprint" else "No fingerprint enrolled on this device", s.biometric, Icons.Rounded.Fingerprint,
        ) { on ->
            if (!bioAvail && on) { Toast.makeText(activity, "Enrol a fingerprint in Android settings first", Toast.LENGTH_LONG).show(); return@ToggleRow }
            Auth.promptBiometric(activity, if (on) "Confirm to enable" else "Confirm to disable") { ok, _ ->
                if (ok) Store.security { it.copy(biometric = on) }
            }
        }
        AnimatedVisibility(s.totpEnabled && s.biometric, enter = expandVertically() + fadeIn(), exit = shrinkVertically() + fadeOut()) {
            Column {
                Text("Unlock requires", style = MaterialTheme.typography.titleSmall, modifier = Modifier.padding(top = 8.dp, bottom = 8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Pill("Either one", s.policy == UnlockPolicy.EITHER) { Store.security { it.copy(policy = UnlockPolicy.EITHER) } }
                    Pill("Both (2-factor)", s.policy == UnlockPolicy.BOTH) { Store.security { it.copy(policy = UnlockPolicy.BOTH) } }
                }
            }
        }
        AnimatedVisibility(s.anyLock, enter = expandVertically() + fadeIn(), exit = shrinkVertically() + fadeOut()) {
            Column {
                Text("Auto-lock after leaving the app", style = MaterialTheme.typography.titleSmall, modifier = Modifier.padding(top = 12.dp, bottom = 8.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(0 to "Immediately", 30 to "30 s", 60 to "1 min", 300 to "5 min", 900 to "15 min").forEach { (sec, l) ->
                        Pill(l, s.autoLockSec == sec) { Store.security { it.copy(autoLockSec = sec) } }
                    }
                }
            }
        }
        ToggleRow("Block screenshots", "Hides Cuki in recent apps & screen recordings", s.secureScreen, Icons.Rounded.ScreenLockPortrait) { v -> Store.security { it.copy(secureScreen = v) } }
        ToggleRow("Private notifications", "Show \"Cuki reminder\" instead of the title", s.hideNotificationContent, Icons.Rounded.VisibilityOff) { v -> Store.security { it.copy(hideNotificationContent = v) } }
    }
    if (setupTotp) TotpSetup { setupTotp = false }
    if (confirmDisableTotp) ConfirmCode("Turn off Authenticator", { confirmDisableTotp = false }) {
        Store.security { it.copy(totpSecret = null, totpLastStep = -1, policy = UnlockPolicy.EITHER) }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TotpSetup(onClose: () -> Unit) {
    val look = LocalLook.current
    val c = app.cuki.ui.components.ctx()
    val secret = remember { Auth.newSecret() }
    val b32 = remember { Auth.secretBase32(secret) }
    val uri = remember { Auth.otpauth(secret) }
    val qr = remember { Native.qr(uri) }
    var code by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    val sheet = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet({ secret.fill(0); onClose() }, sheetState = sheet, containerColor = MaterialTheme.colorScheme.surfaceContainerLow) {
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 22.dp).navigationBarsPadding(), horizontalAlignment = Alignment.CenterHorizontally) {
            Text("Set up Google Authenticator", style = MaterialTheme.typography.headlineSmall)
            Text("1. In Google Authenticator tap + → Scan a QR code.\n2. Enter the 6-digit code it shows.", style = MaterialTheme.typography.bodyMedium, color = look.muted,
                modifier = Modifier.padding(vertical = 10.dp))
            if (qr != null) {
                val n = kotlin.math.sqrt(qr.size.toDouble()).toInt()
                Box(Modifier.size(232.dp).clip(RoundedCornerShape(20.dp)).background(Color.White).padding(16.dp)) {
                    Canvas(Modifier.fillMaxSize()) {
                        val cell = size.width / n
                        for (y in 0 until n) for (x in 0 until n) if (qr[y * n + x]) drawRect(Color.Black, Offset(x * cell, y * cell), Size(cell + 0.5f, cell + 0.5f))
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
            Text("Or enter this key manually:", style = MaterialTheme.typography.labelMedium, color = look.muted)
            Text(b32.chunked(4).joinToString(" "), fontFamily = FontFamily.Monospace, style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Center)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 8.dp)) {
                SoftButton("Copy key", icon = Icons.Rounded.ContentCopy) {
                    val cm = c.getSystemService(ClipboardManager::class.java)
                    val clip = ClipData.newPlainText("Cuki key", b32)
                    if (Build.VERSION.SDK_INT >= 33) clip.description.extras = PersistableBundle().apply { putBoolean(ClipDescription.EXTRA_IS_SENSITIVE, true) }
                    cm.setPrimaryClip(clip)
                }
                SoftButton("Open app") {
                    Auth.expectReturn(); runCatching { c.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(uri))) }
                        .onFailure { Toast.makeText(c, "Google Authenticator not found — scan the QR or type the key", Toast.LENGTH_LONG).show() }
                }
            }
            Spacer(Modifier.height(18.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                repeat(6) { i ->
                    Box(Modifier.size(42.dp, 52.dp).clip(RoundedCornerShape(12.dp)).background(look.card), contentAlignment = Alignment.Center) {
                        Text(code.getOrNull(i)?.toString() ?: "", style = MaterialTheme.typography.headlineSmall)
                    }
                }
            }
            error?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 6.dp)) }
            Spacer(Modifier.height(12.dp))
            Keypad(enabled = true, showBio = false, onDigit = { ch ->
                if (code.length < 6) code += ch
                if (code.length == 6) {
                    val step = Auth.verifyCandidate(secret, code)
                    if (step >= 0) {
                        Store.security { it.copy(totpSecret = Auth.encodeSecret(secret), totpLastStep = step, failedAttempts = 0, lockoutUntil = 0) }
                        secret.fill(0)
                        Toast.makeText(c, "Authenticator enabled", Toast.LENGTH_SHORT).show()
                        onClose()
                    } else { error = "That code didn't match — check your phone's clock and try again"; code = "" }
                }
            }, onBack = { code = code.dropLast(1) }, onBio = {})
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun ConfirmCode(title: String, onDismiss: () -> Unit, onOk: () -> Unit) {
    var code by remember { mutableStateOf("") }
    var err by remember { mutableStateOf<String?>(null) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("Enter your current Authenticator code", style = MaterialTheme.typography.bodyMedium)
                Spacer(Modifier.height(10.dp))
                Text(code.padEnd(6, '•'), style = MaterialTheme.typography.headlineMedium, fontFamily = FontFamily.Monospace)
                err?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
                Spacer(Modifier.height(10.dp))
                Keypad(true, false, onDigit = { ch ->
                    if (code.length < 6) code += ch
                    if (code.length == 6) when (val r = Auth.verifyCode(code)) {
                        Auth.Check.Ok -> { onOk(); onDismiss() }
                        is Auth.Check.Wrong -> { err = "Wrong code (${r.left} left)"; code = "" }
                        is Auth.Check.LockedOut -> { err = "Locked out — try later"; code = "" }
                    }
                }, onBack = { code = code.dropLast(1) }, onBio = {})
            }
        },
        confirmButton = {}, dismissButton = { TextButton(onDismiss) { Text("Cancel") } },
    )
}

@Composable
private fun PermissionsCard(ctx: Context) {
    val look = LocalLook.current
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
    GlassCard(Modifier.fillMaxWidth()) {
        PermRow(Icons.Rounded.Notifications, "Notifications", notifOk) {
            if (Build.VERSION.SDK_INT >= 33) { Auth.expectReturn(); runCatching { notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) } }
        }
        PermRow(Icons.Rounded.Schedule, "Exact alarms", exactOk) {
            if (Build.VERSION.SDK_INT >= 31) { Auth.expectReturn(); runCatching { ctx.startActivity(Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.parse("package:${ctx.packageName}"))) } }
        }
        PermRow(Icons.Rounded.Fullscreen, "Full-screen alarms", fullOk) {
            if (Build.VERSION.SDK_INT >= 34) { Auth.expectReturn(); runCatching { ctx.startActivity(Intent(Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT, Uri.parse("package:${ctx.packageName}"))) } }
        }
        PermRow(Icons.Rounded.BatterySaver, "Unrestricted battery", batteryOk) {
            @Suppress("BatteryLife")
            Auth.expectReturn(); runCatching { ctx.startActivity(Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, Uri.parse("package:${ctx.packageName}"))) }
        }
        Text("All green = alerts fire on the exact second, even in deep sleep.", style = MaterialTheme.typography.bodySmall, color = look.muted, modifier = Modifier.padding(top = 6.dp))
    }
}

@Composable
private fun PermRow(icon: ImageVector, title: String, ok: Boolean, fix: () -> Unit) {
    val look = LocalLook.current
    Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        IconBubble(icon, if (ok) Color(0xFF34C77B) else Color(0xFFFFB547), size = 36.dp)
        Spacer(Modifier.width(12.dp))
        Text(title, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
        if (ok) Text("Allowed", style = MaterialTheme.typography.labelMedium, color = Color(0xFF34C77B))
        else SoftButton("Allow", color = Color(0xFFFFB547), onClick = fix)
    }
}
