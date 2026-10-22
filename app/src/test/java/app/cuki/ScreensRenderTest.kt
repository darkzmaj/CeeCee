package app.cuki

import android.app.Application
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onRoot
import androidx.fragment.app.FragmentActivity
import app.cuki.data.Alarm
import app.cuki.data.Appearance
import app.cuki.data.CheckItem
import app.cuki.data.CukiTimer
import app.cuki.data.LogEntry
import app.cuki.data.Note
import app.cuki.data.NoteStatus
import app.cuki.data.Project
import app.cuki.data.Reminder
import app.cuki.data.Repeat
import app.cuki.data.RingPresets
import app.cuki.data.Security
import app.cuki.data.Stopwatch
import app.cuki.data.Store
import app.cuki.data.ThemeMode
import app.cuki.data.TimerState
import app.cuki.data.VaultData
import app.cuki.ui.components.RingFace
import app.cuki.ui.screens.AlarmEditor
import app.cuki.ui.screens.CalendarScreen
import app.cuki.ui.screens.ClockScreen
import app.cuki.ui.screens.LockScreen
import app.cuki.ui.screens.NoteEditor
import app.cuki.ui.screens.NotesScreen
import app.cuki.ui.screens.Onboarding
import app.cuki.ui.screens.SettingsScreen
import app.cuki.ui.screens.Shell
import app.cuki.ui.screens.StopwatchScreen
import app.cuki.ui.screens.TodayScreen
import app.cuki.ui.theme.CukiTheme
import androidx.compose.ui.unit.dp
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.LocalDate
import java.time.LocalDateTime

fun sampleData(mode: ThemeMode = ThemeMode.DARK): VaultData {
    val now = LocalDateTime.now().withSecond(0).withNano(0)
    val today = LocalDate.now()
    return VaultData(
        onboarded = true,
        reminders = listOf(
            Reminder("1", "Design review", at = now.plusHours(2).toString(), offsets = listOf(15, 0), isEvent = true, endAt = now.plusHours(3).toString()),
            Reminder("2", "Take vitamins", at = today.minusDays(3).atTime(8, 0).toString(), repeat = Repeat.DAILY, color = 0xFF1FB89A),
            Reminder("3", "Pay rent", at = today.plusDays(4).atTime(12, 0).toString(), repeat = Repeat.MONTHLY, ringLikeAlarm = true, color = 0xFFFFB020),
            Reminder("4", "Return library books", at = now.minusDays(2).toString()),
            Reminder("note:n1", "Quarterly report", at = today.plusDays(2).atTime(17, 0).toString(), offsets = listOf(1440, 60), noteId = "n1"),
        ),
        alarms = listOf(
            Alarm("a", 7, 30, days = setOf(1, 2, 3, 4, 5), label = "Work"),
            Alarm("b", 9, 0, days = setOf(6, 7), label = "Weekend", enabled = false, style = RingPresets[2]),
            Alarm("c", 6, 15),
        ),
        timers = listOf(
            CukiTimer("t1", "Pizza", 931_000, TimerState.RUNNING, System.currentTimeMillis() + 512_000, 931_000),
            CukiTimer("t2", "Tea", 300_000, TimerState.PAUSED, 0, 120_000),
        ),
        stopwatch = Stopwatch(false, 0, 83_450, listOf(20_000, 41_000, 83_000)),
        projects = listOf(Project("p1", "Work", 0xFF3E91FF), Project("p2", "Home", 0xFF4CC46B)),
        notes = listOf(
            Note("n1", "Quarterly report", "Numbers from finance, then slides.", "p1", NoteStatus.DOING,
                checklist = listOf(CheckItem("c1", "Get numbers", true), CheckItem("c2", "Draft slides")),
                log = listOf(LogEntry(System.currentTimeMillis() - 3_600_000, "Finance sent the sheet")),
                dueAt = today.plusDays(2).atTime(17, 0).toString(), pinned = true),
            Note("n2", "Paint the fence", "", "p2", NoteStatus.TODO, color = 0xFF4CC46B),
            Note("n3", "App idea: plant watering log", "Photo per plant, reminders by season.", null, NoteStatus.IDEA, color = 0xFFC084FC),
            Note("n4", "Renew passport", "", null, NoteStatus.DONE),
        ),
        appearance = Appearance(mode = mode),
    )
}

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = Application::class, qualifiers = "w411dp-h891dp-xxhdpi")
class ScreensRenderTest {
    @get:Rule val rule = createAndroidComposeRule<FragmentActivity>()

    private fun render(d: VaultData, content: @Composable () -> Unit) {
        Store.seed(d)
        rule.mainClock.autoAdvance = false
        rule.setContent { CukiTheme(d.appearance) { content() } }
        rule.mainClock.advanceTimeBy(2_000)
        rule.onRoot().assertExists()
    }
    private fun has(text: String) = check(rule.onAllNodesWithText(text, substring = true).fetchSemanticsNodes().isNotEmpty()) { "missing: $text" }

    @Test fun today() = render(sampleData()) { TodayScreen {} }.also { has("Design review") }
    @Test fun todayLight() = render(sampleData(ThemeMode.LIGHT)) { TodayScreen {} }
    @Test fun todayEmpty() = render(VaultData(onboarded = true)) { TodayScreen {} }
    @Test fun notes() = render(sampleData()) { NotesScreen {} }.also { has("Quarterly report"); has("Paint the fence") }
    @Test fun notesEmpty() = render(VaultData(onboarded = true)) { NotesScreen {} }
    @Test fun noteEditor() = render(sampleData()) { NoteEditor(sampleData().notes[0]) {} }.also { has("Quarterly report") }
    @Test fun clock() = render(sampleData()) { ClockScreen {} }.also { has("Alarm in") }
    @Test fun alarmEditor() = render(sampleData()) { AlarmEditor("a") {} }.also { has("Alarm in") }
    @Test fun stopwatch() = render(sampleData()) { StopwatchScreen {} }.also { has("Pizza") }
    @Test fun calendar() = render(sampleData()) { CalendarScreen {} }
    @Test fun ringFace() = render(sampleData()) { RingFace(RingPresets[2], "07:30", "Thu, 23 Oct", "Wake up", "Alarm", {}, onSnooze = {}) }.also { has("Slide to stop") }
    @Test fun ringPreviews() = render(sampleData()) {
        androidx.compose.foundation.layout.Row { RingPresets.forEach { app.cuki.ui.components.RingPreview(it, 56.dp) } }
    }
    @Test fun onboarding() = render(VaultData()) { Onboarding() }.also { has("CeeCee") }
    @Test fun lock() = render(sampleData().copy(security = Security(passwordHash = "AAAA", passwordSalt = "AAAA"))) { LockScreen(rule.activity) }.also { has("CeeCee is locked") }
    @Test fun settings() = render(sampleData()) { SettingsScreen(rule.activity) {} }.also { has("Maj Kovačič"); has("Source code") }
    @Test fun shellAllTabs() {
        val tab = mutableIntStateOf(0)
        render(sampleData()) { Shell(rule.activity, tab) }
        for (i in 1..4) { rule.runOnUiThread { tab.intValue = i }; rule.mainClock.advanceTimeBy(1_000); rule.onRoot().assertExists() }
    }
}
