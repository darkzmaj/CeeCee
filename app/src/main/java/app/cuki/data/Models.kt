package app.cuki.data

import kotlinx.serialization.Serializable

@Serializable
enum class Repeat { NONE, DAILY, WEEKDAYS, WEEKLY, MONTHLY, YEARLY }

@Serializable
enum class Vibe(val label: String, val pattern: LongArray) {
    DEFAULT("Default", longArrayOf(0, 400, 200, 400)),
    HEARTBEAT("Heartbeat", longArrayOf(0, 120, 120, 120, 700)),
    RAPID("Rapid", longArrayOf(0, 90, 70, 90, 70, 90, 70, 90, 400)),
    WAVE("Wave", longArrayOf(0, 200, 100, 350, 100, 500, 100, 700, 300)),
    LONG("Long buzz", longArrayOf(0, 1500, 600)),
    GENTLE("Gentle", longArrayOf(0, 60, 900)),
    SOS("SOS", longArrayOf(0, 100, 100, 100, 100, 100, 300, 300, 100, 300, 100, 300, 300, 100, 100, 100, 100, 100, 900)),
    TICKTOCK("Tick-tock", longArrayOf(0, 40, 460, 40, 460)),
    NONE("Off", longArrayOf(0));
}

/** How an alert sounds & feels. uri: null = default for the category, "silent" = no sound. */
@Serializable
data class SoundSpec(
    val uri: String? = null,
    val name: String = "Default",
    val vibe: Vibe = Vibe.DEFAULT,
    val volume: Float = 1f,
    val ramp: Boolean = false,
)

@Serializable
enum class BgKind(val label: String) { COLOR("Colour"), GRADIENT("Gradient"), IMAGE("Image") }

@Serializable
enum class ButtonShape(val label: String) { PILL("Pill"), ROUNDED("Rounded"), SQUARE("Square"), CIRCLE("Circle") }

/** Look of the full-screen ring screen. Every alarm/timer carries its own copy. */
@Serializable
data class RingStyle(
    val name: String = "Midnight",
    val bg: BgKind = BgKind.COLOR,
    val color1: Long = 0xFF0E1116,
    val color2: Long = 0xFF1E2A44,
    val imageUri: String? = null,
    /** 0 = image/colour as is, 1 = fully darkened. */
    val dim: Float = 0.35f,
    val textColor: Long = 0xFFFFFFFF,
    val accent: Long = 0xFF3E91FF,
    val buttonShape: ButtonShape = ButtonShape.PILL,
    /** Opacity of buttons and the slider track. */
    val buttonAlpha: Float = 0.18f,
)

val RingPresets = listOf(
    RingStyle(),
    RingStyle("Daylight", BgKind.COLOR, 0xFFF4F4F6, 0xFFFFFFFF, textColor = 0xFF111111, accent = 0xFF3E91FF, buttonAlpha = 0.10f),
    RingStyle("Sunrise", BgKind.GRADIENT, 0xFFFF9A5C, 0xFF5B3A8C, accent = 0xFFFFFFFF, buttonAlpha = 0.22f, dim = 0.1f),
    RingStyle("Ocean", BgKind.GRADIENT, 0xFF0B3D5C, 0xFF07131F, accent = 0xFF4FC3F7, dim = 0.1f),
    RingStyle("Forest", BgKind.GRADIENT, 0xFF1F3B2C, 0xFF0B1410, accent = 0xFF7BD88F, buttonShape = ButtonShape.ROUNDED, dim = 0.1f),
    RingStyle("Mono", BgKind.COLOR, 0xFF000000, 0xFF000000, accent = 0xFFFFFFFF, buttonShape = ButtonShape.SQUARE, buttonAlpha = 0.14f),
    RingStyle("Rose", BgKind.GRADIENT, 0xFF4A1830, 0xFF14080F, accent = 0xFFFF7AB6, buttonShape = ButtonShape.CIRCLE, dim = 0.1f),
)

@Serializable
data class Reminder(
    val id: String,
    val title: String,
    val notes: String = "",
    /** Floating local date-time (ISO): follows your current time zone automatically. */
    val at: String,
    val endAt: String? = null,
    val allDay: Boolean = false,
    val isEvent: Boolean = false,
    val repeat: Repeat = Repeat.NONE,
    val repeatEvery: Int = 1,
    val repeatUntil: String? = null,
    /** Minutes before the start at which to alert. 0 = on time. */
    val offsets: List<Int> = listOf(0),
    val sound: SoundSpec = SoundSpec(),
    val ringLikeAlarm: Boolean = false,
    val persistent: Boolean = false,
    val snoozeMin: Int = 10,
    val color: Long = 0xFF3E91FF,
    val done: Boolean = false,
    val doneOccurrences: Set<String> = emptySet(),
    val snoozeUntil: Long? = null,
    /** When this task was marked done; completed tasks are auto-removed 24h later. */
    val completedAt: Long? = null,
    /** Set when this reminder is the due date of a note. */
    val noteId: String? = null,
    val created: Long = System.currentTimeMillis(),
)

@Serializable
data class Alarm(
    val id: String,
    val hour: Int,
    val minute: Int,
    /** ISO day-of-week 1..7 (Mon..Sun). Empty = one-shot. */
    val days: Set<Int> = emptySet(),
    val label: String = "",
    val enabled: Boolean = true,
    val sound: SoundSpec = SoundSpec(ramp = true),
    val snoozeMin: Int = 5,
    val snoozeEnabled: Boolean = true,
    val autoSilenceMin: Int = 10,
    val skipNext: Long? = null,
    val snoozedUntil: Long? = null,
    val style: RingStyle = RingStyle(),
)

@Serializable
enum class TimerState { IDLE, RUNNING, PAUSED, RINGING }

@Serializable
data class CukiTimer(
    val id: String,
    val label: String = "",
    val durationMs: Long,
    val state: TimerState = TimerState.IDLE,
    val endAt: Long = 0,
    val remainingMs: Long = durationMs,
    val sound: SoundSpec = SoundSpec(),
    val style: RingStyle = RingStyle(),
)

@Serializable
data class Stopwatch(
    val running: Boolean = false,
    val startedAt: Long = 0,
    val accumulated: Long = 0,
)

@Serializable
data class WorldClock(val zone: String, val label: String? = null)

@Serializable
enum class NoteStatus(val label: String) { TODO("To do"), DOING("In progress"), DONE("Done"), IDEA("Ideas") }

@Serializable
data class CheckItem(val id: String, val text: String, val done: Boolean = false)

@Serializable
data class LogEntry(val at: Long, val text: String)

@Serializable
data class Note(
    val id: String,
    val title: String = "",
    val body: String = "",
    val projectId: String? = null,
    val status: NoteStatus = NoteStatus.TODO,
    val checklist: List<CheckItem> = emptyList(),
    /** Chat-style running log: short timestamped messages to yourself. */
    val log: List<LogEntry> = emptyList(),
    val pinned: Boolean = false,
    val color: Long = 0xFF3E91FF,
    /** Local ISO date-time; when set, a linked reminder warns you before it. */
    val dueAt: String? = null,
    val warnBefore: List<Int> = listOf(1440, 60, 0),
    val updated: Long = System.currentTimeMillis(),
)

@Serializable
data class Project(val id: String, val name: String, val color: Long = 0xFF3E91FF)

@Serializable
enum class ThemeMode(val label: String) { SYSTEM("System"), LIGHT("Light"), DARK("Dark") }

@Serializable
enum class FontChoice(val label: String) {
    SYSTEM("System"), INTER("Inter"), OUTFIT("Outfit"), MANROPE("Manrope"), SORA("Sora"), SPACE_GROTESK("Space Grotesk"),
    NUNITO("Nunito"), COMFORTAA("Comfortaa"), LORA("Lora (serif)"), JETBRAINS_MONO("JetBrains Mono")
}

/** App-wide wallpaper behind every page. */
@Serializable
data class Backdrop(
    val kind: BgKind? = null,
    val color1: Long = 0xFF1E2A44,
    val color2: Long = 0xFF0E1116,
    val imageUri: String? = null,
    val dim: Float = 0.4f,
)

@Serializable
data class Appearance(
    val mode: ThemeMode = ThemeMode.SYSTEM,
    val accent: Long = 0xFF3E91FF,
    val dynamicColor: Boolean = false,
    val font: FontChoice = FontChoice.SYSTEM,
    val fontScale: Float = 1f,
    val animSpeed: Float = 1f,
    val backdrop: Backdrop = Backdrop(),
    /** Opacity of cards; lower it to let a custom background show through. */
    val cardAlpha: Float = 1f,
    val buttonShape: ButtonShape = ButtonShape.PILL,
    val clock24h: Boolean? = null,
    val weekStartsMonday: Boolean = true,
    val haptics: Boolean = true,
)

@Serializable
data class Security(
    /** PBKDF2-HMAC-SHA256 of the app password, base64. null = no lock. */
    val passwordHash: String? = null,
    val passwordSalt: String? = null,
    val biometric: Boolean = false,
    val autoLockSec: Int = 0,
    val secureScreen: Boolean = true,
    val hideNotificationContent: Boolean = false,
    val failedAttempts: Int = 0,
    val lockoutUntil: Long = 0,
) {
    val anyLock get() = passwordHash != null
}

@Serializable
data class VaultData(
    val version: Int = 2,
    val reminders: List<Reminder> = emptyList(),
    val alarms: List<Alarm> = emptyList(),
    val timers: List<CukiTimer> = emptyList(),
    val stopwatch: Stopwatch = Stopwatch(),
    val clocks: List<WorldClock> = listOf(WorldClock("Europe/London"), WorldClock("America/New_York"), WorldClock("Asia/Tokyo")),
    val notes: List<Note> = emptyList(),
    val projects: List<Project> = emptyList(),
    val appearance: Appearance = Appearance(),
    val security: Security = Security(),
    val onboarded: Boolean = false,
)
