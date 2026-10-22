package app.cuki.ui

import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import app.cuki.data.RingStyle
import app.cuki.data.Store
import app.cuki.sched.RingService
import app.cuki.sched.Scheduler
import app.cuki.ui.components.RingFace
import app.cuki.ui.components.rememberNow
import app.cuki.ui.theme.CukiTheme
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter

class RingActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        if (Build.VERSION.SDK_INT >= 27) { setShowWhenLocked(true); setTurnScreenOn(true) }
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        Store.init(this)
        setContent {
            val ring by RingService.current.collectAsState()
            val d by Store.state.collectAsState()
            LaunchedEffect(ring) { if (ring == null) finish() }
            val r = ring ?: return@setContent
            val alarm = d.alarms.firstOrNull { it.id == r.id }.takeIf { r.kind == Scheduler.KIND_ALARM }
            val style = when (r.kind) {
                Scheduler.KIND_ALARM -> alarm?.style
                Scheduler.KIND_TIMER -> d.timers.firstOrNull { it.id == r.id }?.style
                else -> null
            } ?: RingStyle()
            CukiTheme(d.appearance) {
                rememberNow(1000)
                RingFace(
                    style,
                    time = fmtTime(LocalTime.now(), use24h()),
                    date = LocalDate.now().format(DateTimeFormatter.ofPattern("EEE, d MMM")),
                    title = r.title, sub = r.sub,
                    onStop = { RingService.dismiss(this) },
                    onSnooze = if (r.kind != Scheduler.KIND_TIMER && alarm?.snoozeEnabled != false) ({ RingService.snooze(this) }) else null,
                    onPlus = if (r.kind == Scheduler.KIND_TIMER) ({ RingService.timerPlus(this, 60_000) }) else null,
                    snoozeText = alarm?.let { "Snooze ${it.snoozeMin} min" } ?: "Snooze",
                    insets = Modifier.statusBarsPadding().navigationBarsPadding(),
                )
            }
        }
    }
}
