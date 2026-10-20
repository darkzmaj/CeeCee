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
    val color: Long = 0xFF7C8CFF,
    val done: Boolean = false,
    val doneOccurrences: Set<String> = emptySet(),
    val snoozeUntil: Long? = null,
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
    val snoozeMin: Int = 10,
    val autoSilenceMin: Int = 10,
    val skipNext: Long? = null,
    val snoozedUntil: Long? = null,
    val color: Long = 0xFF7C8CFF,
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
    val color: Long = 0xFFFF8A7C,
)

@Serializable
data class Stopwatch(
    val running: Boolean = false,
    val startedAt: Long = 0,
    val accumulated: Long = 0,
    val laps: List<Long> = emptyList(),
)

@Serializable
data class WorldClock(val zone: String, val label: String? = null)

@Serializable
enum class ThemeMode { SYSTEM, LIGHT, DARK, AMOLED }

@Serializable
enum class FontChoice(val label: String) {
    OUTFIT("Outfit"), INTER("Inter"), SPACE_GROTESK("Space Grotesk"), SORA("Sora"), MANROPE("Manrope"),
    NUNITO("Nunito"), COMFORTAA("Comfortaa"), LORA("Lora (serif)"), JETBRAINS_MONO("JetBrains Mono"), SYSTEM("System")
}

@Serializable
enum class BgStyle(val label: String) { AURORA("Aurora"), MESH("Mesh"), SOLID("Solid") }

@Serializable
data class Appearance(
    val mode: ThemeMode = ThemeMode.SYSTEM,
    val accent: Long = 0xFF7C8CFF,
    val accent2: Long = 0xFF7FC8FF,
    val dynamicColor: Boolean = false,
    val font: FontChoice = FontChoice.OUTFIT,
    val fontScale: Float = 1f,
    val corner: Int = 22,
    val animSpeed: Float = 1f,
    val bg: BgStyle = BgStyle.AURORA,
    val bgIntensity: Float = 0.8f,
    val clock24h: Boolean? = null,
    val showSeconds: Boolean = true,
    val weekStartsMonday: Boolean = true,
    val haptics: Boolean = true,
    val navLabels: Boolean = true,
    val glass: Boolean = true,
)

@Serializable
enum class UnlockPolicy { EITHER, BOTH }

@Serializable
data class Security(
    val totpSecret: String? = null, // base64
    val totpLastStep: Long = -1,
    val biometric: Boolean = false,
    val policy: UnlockPolicy = UnlockPolicy.EITHER,
    val autoLockSec: Int = 0,
    val secureScreen: Boolean = true,
    val hideNotificationContent: Boolean = false,
    val failedAttempts: Int = 0,
    val lockoutUntil: Long = 0,
) {
    val totpEnabled get() = totpSecret != null
    val anyLock get() = totpEnabled || biometric
}

@Serializable
data class Defaults(
    val reminderOffsets: List<Int> = listOf(15, 10, 5, 0),
    val reminderSound: SoundSpec = SoundSpec(),
    val alarmSound: SoundSpec = SoundSpec(ramp = true),
    val timerSound: SoundSpec = SoundSpec(),
    val snoozeMin: Int = 10,
)

@Serializable
data class VaultData(
    val version: Int = 1,
    val reminders: List<Reminder> = emptyList(),
    val alarms: List<Alarm> = emptyList(),
    val timers: List<CukiTimer> = emptyList(),
    val stopwatch: Stopwatch = Stopwatch(),
    val clocks: List<WorldClock> = listOf(WorldClock("Europe/London"), WorldClock("America/New_York"), WorldClock("Asia/Tokyo")),
    val appearance: Appearance = Appearance(),
    val security: Security = Security(),
    val defaults: Defaults = Defaults(),
    val onboarded: Boolean = false,
)
