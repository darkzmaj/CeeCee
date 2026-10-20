package app.cuki

import android.app.Application
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onRoot
import androidx.fragment.app.FragmentActivity
import app.cuki.data.Alarm
import app.cuki.data.Appearance
import app.cuki.data.CukiTimer
import app.cuki.data.Reminder
import app.cuki.data.Repeat
import app.cuki.data.Security
import app.cuki.data.Stopwatch
import app.cuki.data.Store
import app.cuki.data.ThemeMode
import app.cuki.data.TimerState
import app.cuki.data.VaultData
import app.cuki.ui.components.AnimatedBackdrop
import app.cuki.ui.screens.AlarmsScreen
import app.cuki.ui.screens.CalendarScreen
import app.cuki.ui.screens.ClocksScreen
import app.cuki.ui.screens.LockScreen
import app.cuki.ui.screens.Onboarding
import app.cuki.ui.screens.Shell
import app.cuki.ui.screens.TimersScreen
import app.cuki.ui.screens.TodayScreen
import app.cuki.ui.theme.CukiTheme
import androidx.compose.runtime.Composable
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.LocalDate
import java.time.LocalDateTime

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = Application::class, qualifiers = "w411dp-h891dp-xxhdpi")
class ScreensRenderTest {
    @get:Rule val rule = createAndroidComposeRule<FragmentActivity>()

    private fun sample(mode: ThemeMode = ThemeMode.DARK): VaultData {
        val now = LocalDateTime.now().withSecond(0).withNano(0)
        return VaultData(
            onboarded = true,
            reminders = listOf(
                Reminder("1", "Team sync", at = now.plusHours(2).toString(), offsets = listOf(15, 10, 5, 0), isEvent = true, endAt = now.plusHours(3).toString()),
                Reminder("2", "Vitamins", at = now.minusDays(3).withHour(8).toString(), repeat = Repeat.DAILY, offsets = listOf(0), color = 0xFF34D3A6),
                Reminder("3", "Pay rent", at = LocalDate.now().plusDays(4).atTime(12, 0).toString(), repeat = Repeat.MONTHLY, ringLikeAlarm = true),
                Reminder("4", "Old thing", at = now.minusDays(2).toString(), offsets = listOf(0)),
            ),
            alarms = listOf(Alarm("a", 7, 30, days = setOf(1, 2, 3, 4, 5), label = "Work"), Alarm("b", 9, 0, enabled = false)),
            timers = listOf(
                CukiTimer("t1", "Pizza", 931_000, TimerState.RUNNING, System.currentTimeMillis() + 500_000, 931_000),
                CukiTimer("t2", "", 300_000, TimerState.PAUSED, 0, 120_000),
            ),
            stopwatch = Stopwatch(false, 0, 83_450, listOf(20_000, 41_000, 83_000)),
            appearance = Appearance(mode = mode),
        )
    }

    private fun render(d: VaultData, content: @Composable () -> Unit) {
        Store.seed(d)
        rule.mainClock.autoAdvance = false
        rule.setContent { CukiTheme(d.appearance) { AnimatedBackdrop(); content() } }
        rule.mainClock.advanceTimeBy(3_000)
        rule.onRoot().assertExists()
    }

    @Test fun today() = render(sample()) { TodayScreen {} }.also { check(rule.onAllNodesWithText("Team sync").fetchSemanticsNodes().isNotEmpty()) }
    @Test fun todayLight() = render(sample(ThemeMode.LIGHT)) { TodayScreen {} }
    @Test fun todayEmpty() = render(VaultData(onboarded = true)) { TodayScreen {} }
    @Test fun calendar() = render(sample()) { CalendarScreen {} }
    @Test fun alarms() = render(sample()) { AlarmsScreen {} }
    @Test fun clocks() = render(sample()) { ClocksScreen {} }
    @Test fun timers() = render(sample()) { TimersScreen {} }
    @Test fun timersEmpty() = render(VaultData(onboarded = true)) { TimersScreen {} }
    @Test fun onboarding() = render(VaultData()) { Onboarding() }
    @Test fun lockTotp() = render(sample().copy(security = Security(totpSecret = "AAAAAAAAAAAAAAAAAAAAAAAAAAA="))) { LockScreen(rule.activity) }
    @Test fun shellAllTabs() {
        val tab = mutableIntStateOf(0)
        render(sample()) { Shell(rule.activity, tab) }
        for (i in 1..4) { rule.runOnUiThread { tab.intValue = i }; rule.mainClock.advanceTimeBy(2_000); rule.onRoot().assertExists() }
    }
    @Test fun settings() = render(sample()) { app.cuki.ui.screens.SettingsScreen(rule.activity) {} }
    @Test fun settingsLight() = render(sample(ThemeMode.LIGHT).copy(security = Security(totpSecret = "AAAA", biometric = true))) { app.cuki.ui.screens.SettingsScreen(rule.activity) {} }
}
