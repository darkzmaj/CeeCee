package app.cuki

import android.app.Application
import android.graphics.Bitmap
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.fragment.app.FragmentActivity
import app.cuki.data.Appearance
import app.cuki.data.Backdrop
import app.cuki.data.BgKind
import app.cuki.data.RingPresets
import app.cuki.data.Security
import app.cuki.data.Store
import app.cuki.data.ThemeMode
import app.cuki.data.VaultData
import app.cuki.ui.components.RingFace
import app.cuki.ui.screens.AlarmEditor
import app.cuki.ui.screens.FullPage
import app.cuki.ui.screens.LockScreen
import app.cuki.ui.screens.NoteEditor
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

/** Writes PNGs to app/build/screens. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], application = Application::class, qualifiers = "w411dp-h891dp-xxhdpi")
class ScreenshotTest {
    @get:Rule val rule = createAndroidComposeRule<FragmentActivity>()
    private val out = File(System.getProperty("user.dir"), "build/screens").apply { mkdirs() }

    private fun shot(name: String, d: VaultData, content: @Composable () -> Unit) {
        Store.seed(d)
        rule.mainClock.autoAdvance = false
        rule.setContent { CukiTheme(d.appearance) { Box(Modifier.fillMaxSize()) { content() } } }
        rule.mainClock.advanceTimeBy(1_500)
        rule.runOnUiThread {
            val v = rule.activity.window.decorView
            val bmp = Bitmap.createBitmap(v.width, v.height, Bitmap.Config.ARGB_8888)
            v.draw(android.graphics.Canvas(bmp))
            File(out, "$name.png").outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        }
    }

    private fun tab(i: Int, name: String, d: VaultData = sampleData()) = shot(name, d) { Shell(rule.activity, mutableIntStateOf(i)) }
    private val light = sampleData(ThemeMode.LIGHT)

    @Test fun s01() = tab(0, "01_today_dark")
    @Test fun s02() = tab(1, "02_notes_dark")
    @Test fun s03() = tab(2, "03_clock_dark")
    @Test fun s04() = tab(3, "04_stopwatch_dark")
    @Test fun s05() = tab(4, "05_calendar_dark")
    @Test fun s06() = tab(0, "06_today_light", light)
    @Test fun s07() = tab(1, "07_notes_light", light)
    @Test fun s08() = tab(2, "08_clock_light", light)
    @Test fun s09() = shot("09_alarm_editor", light) { AlarmEditor("a") {} }
    @Test fun s10() = shot("10_note_editor", sampleData()) { NoteEditor(sampleData().notes[0]) {} }
    @Test fun s11() = shot("11_ring_sunrise", sampleData()) { RingFace(RingPresets[2], "11:51 PM", "Thu, 23 Oct", "Work", "Alarm", {}, onSnooze = {}) }
    @Test fun s12() = shot("12_ring_designer", sampleData()) {
        FullPage("Ring screen", {}) { item { app.cuki.ui.components.RingStyleEditor(RingPresets[0]) {} } }
    }
    @Test fun s13() = shot("13_settings_light", light) { SettingsScreen(rule.activity) {} }
    @Test fun s14() = shot("14_lock", light.copy(security = Security(passwordHash = "AAAA", passwordSalt = "AAAA", biometric = true))) { LockScreen(rule.activity) }
    @Test fun s15() = shot("15_onboarding", VaultData()) { Onboarding() }
    @Test fun s16() = tab(1, "16_notes_gradient_bg", sampleData().copy(appearance = Appearance(mode = ThemeMode.DARK, cardAlpha = 0.6f,
        backdrop = Backdrop(BgKind.GRADIENT, 0xFF1E2A44, 0xFF0E1116))))
}
