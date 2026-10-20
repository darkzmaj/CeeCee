package app.cuki.ui

import android.app.KeyguardManager
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Snooze
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.cuki.data.Store
import app.cuki.sched.RingService
import app.cuki.sched.Scheduler
import app.cuki.ui.components.AnimatedBackdrop
import app.cuki.ui.components.SoftButton
import app.cuki.ui.components.rememberNow
import app.cuki.ui.theme.CukiTheme
import app.cuki.ui.theme.LocalLook
import kotlinx.coroutines.launch
import java.time.LocalTime
import kotlin.math.roundToInt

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
            CukiTheme(d.appearance) {
                Box(Modifier.fillMaxSize()) {
                    AnimatedBackdrop()
                    ring?.let { RingUi(it) }
                }
            }
        }
    }
}

@Composable
private fun RingUi(r: RingService.Ring) {
    val look = LocalLook.current
    val ctx = androidx.compose.ui.platform.LocalContext.current
    val now = rememberNow(1000)
    val h24 = use24h()
    val inf = rememberInfiniteTransition(label = "ring")
    val p by inf.animateFloat(0f, 1f, infiniteRepeatable(tween(look.ms(1800).coerceAtLeast(600), easing = LinearEasing)), label = "p")
    val wobble by inf.animateFloat(-9f, 9f, infiniteRepeatable(tween(110), RepeatMode.Reverse), label = "w")
    val icon = when (r.kind) { Scheduler.KIND_TIMER -> Icons.Rounded.Timer; Scheduler.KIND_REMINDER -> Icons.Rounded.NotificationsActive; else -> Icons.Rounded.Alarm }

    Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(28.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Spacer(Modifier.weight(0.5f))
        Text(fmtTime(LocalTime.now(), h24), style = MaterialTheme.typography.displayLarge.copy(fontSize = 76.sp, fontWeight = FontWeight.Light))
        Text(r.sub, style = MaterialTheme.typography.titleMedium, color = look.muted)
        Spacer(Modifier.weight(0.4f))
        Box(Modifier.size(240.dp), contentAlignment = Alignment.Center) {
            Canvas(Modifier.fillMaxSize()) {
                for (i in 0 until 3) {
                    val f = (p + i / 3f) % 1f
                    drawCircle(look.accent.copy(alpha = (1f - f) * 0.5f), radius = size.minDimension / 2 * (0.35f + 0.65f * f), style = Stroke(6f * (1f - f) + 1f))
                }
            }
            Box(
                Modifier.size(110.dp).graphicsLayer { rotationZ = wobble }.clip(CircleShape).background(Brush.linearGradient(listOf(look.accent, look.accent2))),
                contentAlignment = Alignment.Center,
            ) { Icon(icon, null, tint = Color.White, modifier = Modifier.size(54.dp)) }
        }
        Spacer(Modifier.height(18.dp))
        Text(r.title, style = MaterialTheme.typography.headlineMedium)
        Text("Ringing for ${((now - r.since) / 1000).coerceAtLeast(0)}s", style = MaterialTheme.typography.bodySmall, color = look.muted)
        Spacer(Modifier.weight(0.6f))
        if (r.kind == Scheduler.KIND_TIMER) SoftButton("+1 minute", icon = Icons.Rounded.Timer) { RingService.timerPlus(ctx, 60_000) }
        else SoftButton("Snooze", icon = Icons.Rounded.Snooze) { RingService.snooze(ctx) }
        Spacer(Modifier.height(20.dp))
        SlideToStop { RingService.dismiss(ctx) }
    }
}

@Composable
private fun SlideToStop(onDone: () -> Unit) {
    val look = LocalLook.current
    val scope = rememberCoroutineScope()
    val x = remember { Animatable(0f) }
    val density = LocalDensity.current
    val inf = rememberInfiniteTransition(label = "hint")
    val shimmer by inf.animateFloat(0f, 1f, infiniteRepeatable(tween(1600, easing = LinearEasing)), label = "sh")
    BoxWithConstraints(
        Modifier.fillMaxWidth().height(72.dp).clip(CircleShape).background(look.card).border(1.dp, look.cardBorder, CircleShape).padding(6.dp)
    ) {
        val knob = 60.dp
        val max = with(density) { (maxWidth - knob).toPx() }
        Text(
            "Slide to stop", Modifier.align(Alignment.Center).graphicsLayer { alpha = (0.45f + 0.55f * kotlin.math.abs(kotlin.math.sin(shimmer * Math.PI)).toFloat()) * (1f - x.value / max) },
            style = MaterialTheme.typography.titleSmall, color = look.muted,
        )
        Box(
            Modifier.offset { IntOffset(x.value.roundToInt(), 0) }.size(knob).clip(CircleShape)
                .background(Brush.linearGradient(listOf(look.accent, look.accent2)))
                .pointerInput(max) {
                    detectHorizontalDragGestures(
                        onDragEnd = {
                            scope.launch {
                                if (x.value > max * 0.75f) { x.animateTo(max); onDone() } else x.animateTo(0f, look.spring())
                            }
                        },
                    ) { _, dx -> scope.launch { x.snapTo((x.value + dx).coerceIn(0f, max)) } }
                },
            contentAlignment = Alignment.Center,
        ) { Icon(Icons.Rounded.ChevronRight, "Stop", tint = Color.White, modifier = Modifier.size(32.dp)) }
    }
}
