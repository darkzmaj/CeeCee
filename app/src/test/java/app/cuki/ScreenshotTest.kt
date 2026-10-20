package app.cuki

import android.app.Application
import android.graphics.Bitmap
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onRoot
import androidx.fragment.app.FragmentActivity
import app.cuki.data.Alarm
import app.cuki.data.Appearance
import app.cuki.data.BgStyle
import app.cuki.data.CukiTimer
import app.cuki.data.FontChoice
import app.cuki.data.Reminder
import app.cuki.data.Repeat
import app.cuki.data.Security
import app.cuki.data.Stopwatch
import app.cuki.data.Store
import app.cuki.data.ThemeMode
import app.cuki.data.TimerState
import app.cuki.data.VaultData
import app.cuki.ui.components.AnimatedBackdrop
import app.cuki.ui.screens.LockScreen
import app.cuki.ui.screens.Onboarding
import app.cuki.ui.screens.SettingsScreen
import app.cuki.ui.screens.Shell
import app.cuki.ui.theme.CukiTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.time.LocalDate
import java.time.LocalDateTime

/** Writes PNGs to build/screens when -Pshots is used (run: ./gradlew testDebugUnitTest --tests '*ScreenshotTest*'). */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], application = Application::class, qualifiers = "w411dp-h891dp-xxhdpi")
class ScreenshotTest {
    @get:Rule val rule = createAndroidComposeRule<FragmentActivity>()
    private val out = File(System.getProperty("user.dir"), "build/screens").apply { mkdirs() }

    private fun data(a: Appearance = Appearance(mode = ThemeMode.DARK)): VaultData {
        val now = LocalDateTime.now().withSecond(0).withNano(0)
        val today = LocalDate.now()
        return VaultData(
            onboarded = true, appearance = a,
            reminders = listOf(
                Reminder("1", "Design review", at = now.plusHours(2).toString(), offsets = listOf(15, 10, 5, 0), isEvent = true, endAt = now.plusHours(3).toString()),
                Reminder("2", "Take vitamins", at = today.minusDays(3).atTime(8, 0).toString(), repeat = Repeat.DAILY, offsets = listOf(0), color = 0xFF34D3A6),
                Reminder("5", "Call mum", at = now.plusHours(5).toString(), offsets = listOf(10, 0), color = 0xFFFF7AB6),
                Reminder("3", "Pay rent", at = today.plusDays(4).atTime(12, 0).toString(), repeat = Repeat.MONTHLY, ringLikeAlarm = true, color = 0xFFFFB547),
                Reminder("6", "Dentist", at = today.plusDays(1).atTime(14, 30).toString(), offsets = listOf(60, 15), color = 0xFF7FC8FF, isEvent = true),
                Reminder("7", "Gym", at = today.plusDays(2).atTime(18, 0).toString(), repeat = Repeat.WEEKLY, color = 0xFF8B5CF6),
            ),
            alarms = listOf(Alarm("a", 7, 30, days = setOf(1, 2, 3, 4, 5), label = "Work"), Alarm("b", 9, 0, days = setOf(6, 7), label = "Weekend", enabled = false, color = 0xFFFF8A5B)),
            timers = listOf(
                CukiTimer("t1", "Pizza 🍕", 931_000, TimerState.RUNNING, System.currentTimeMillis() + 512_000, 931_000),
                CukiTimer("t2", "Tea", 300_000, TimerState.PAUSED, 0, 120_000, color = 0xFF34D3A6),
            ),
            stopwatch = Stopwatch(false, 0, 83_450, listOf(20_000, 41_000, 83_000)),
        )
    }

    private fun shot(name: String, d: VaultData, content: @Composable () -> Unit) {
        Store.seed(d)
        rule.mainClock.autoAdvance = false
        rule.setContent { CukiTheme(d.appearance) { Box(Modifier.fillMaxSize()) { AnimatedBackdrop(); content() } } }
        rule.mainClock.advanceTimeBy(2_500)
        rule.runOnUiThread {
            val v = rule.activity.window.decorView
            val bmp = Bitmap.createBitmap(v.width, v.height, Bitmap.Config.ARGB_8888)
            v.draw(android.graphics.Canvas(bmp))
            File(out, "$name.png").outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        }
    }

    private fun tab(i: Int, name: String, d: VaultData) = shot(name, d) { Shell(rule.activity, mutableIntStateOf(i)) }

    @Test fun s01_today() = tab(0, "01_today_dark", data())
    @Test fun s02_calendar() = tab(1, "02_calendar_dark", data())
    @Test fun s03_alarms() = tab(2, "03_alarms_dark", data())
    @Test fun s04_clocks() = tab(3, "04_clocks_dark", data())
    @Test fun s05_timers() = tab(4, "05_timers_dark", data())
    @Test fun s06_todayLight() = tab(0, "06_today_light", data(Appearance(mode = ThemeMode.LIGHT, accent = 0xFFFF7AB6, accent2 = 0xFFFFB547, font = FontChoice.SORA)))
    @Test fun s07_calendarAmoled() = tab(1, "07_calendar_amoled", data(Appearance(mode = ThemeMode.AMOLED, accent = 0xFF34D3A6, accent2 = 0xFF7FC8FF, bg = BgStyle.MESH, font = FontChoice.SPACE_GROTESK)))
    @Test fun s08_lock() = shot("08_lock", data().copy(security = Security(totpSecret = "AAAA"))) { LockScreen(rule.activity) }
    @Test fun s09_onboarding() = shot("09_onboarding", VaultData()) { Onboarding() }
    @Test fun s10_settings() = shot("10_settings", data()) { SettingsScreen(rule.activity) {} }
}
