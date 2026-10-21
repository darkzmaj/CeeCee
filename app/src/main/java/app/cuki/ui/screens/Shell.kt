package app.cuki.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableIntState
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.fragment.app.FragmentActivity
import app.cuki.data.Store
import app.cuki.security.Auth
import app.cuki.ui.components.bounceClick
import app.cuki.ui.theme.LocalLook

private data class Tab(val label: String, val icon: ImageVector)
private val tabs = listOf(
    Tab("Today", Icons.Rounded.WbSunny), Tab("Calendar", Icons.Rounded.CalendarMonth), Tab("Alarms", Icons.Rounded.Alarm),
    Tab("Clocks", Icons.Rounded.Public), Tab("Timers", Icons.Rounded.Timer),
)

@Composable
fun Shell(activity: FragmentActivity, tab: MutableIntState) {
    var settings by rememberSaveable { mutableStateOf(false) }
    val look = LocalLook.current
    BackHandler(settings) { settings = false }
    BackHandler(!settings && tab.intValue != 0) { tab.intValue = 0 }

    AnimatedContent(
        settings,
        transitionSpec = {
            if (targetState) (slideInHorizontally(look.spring()) { it / 3 } + fadeIn(look.tween(250))).togetherWith(fadeOut(look.tween(200)))
            else fadeIn(look.tween(250)).togetherWith(slideOutHorizontally(look.spring()) { it / 3 } + fadeOut(look.tween(200)))
        },
        label = "settings",
    ) { open ->
        if (open) SettingsScreen(activity) { settings = false }
        else Box(Modifier.fillMaxSize()) {
            var prev by remember { mutableStateOf(tab.intValue) }
            AnimatedContent(
                tab.intValue,
                transitionSpec = {
                    val dir = if (targetState > initialState) 1 else -1
                    (slideInHorizontally(look.spring(stiff = 380f, damp = 0.86f)) { dir * it / 5 } + fadeIn(look.tween(240)))
                        .togetherWith(slideOutHorizontally(look.spring(stiff = 380f, damp = 0.86f)) { -dir * it / 5 } + fadeOut(look.tween(160)))
                },
                label = "tab",
            ) { t ->
                Column(Modifier.fillMaxSize().statusBarsPadding()) {
                    val openSettings = { settings = true }
                    when (t) {
                        0 -> TodayScreen(openSettings)
                        1 -> CalendarScreen(openSettings)
                        2 -> AlarmsScreen(openSettings)
                        3 -> ClocksScreen(openSettings)
                        else -> TimersScreen(openSettings)
                    }
                }
            }
            FloatingNav(tab.intValue, Modifier.align(Alignment.BottomCenter)) { prev = tab.intValue; tab.intValue = it }
        }
    }
}

@Composable
private fun FloatingNav(selected: Int, modifier: Modifier, onSelect: (Int) -> Unit) {
    val look = LocalLook.current
    val cs = MaterialTheme.colorScheme
    val showLabels = look.a.navLabels
    val shape = RoundedCornerShape(30.dp)
    Box(
        modifier
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(horizontal = 16.dp, vertical = 10.dp)
            .fillMaxWidth()
            .height(if (showLabels) 70.dp else 62.dp)
            .shadow(24.dp, shape, ambientColor = look.accent.copy(alpha = 0.4f), spotColor = look.accent.copy(alpha = 0.35f))
            .clip(shape)
            .background(if (look.dark) (if (look.amoled) Color(0xFF101010) else cs.surfaceContainerHigh.copy(alpha = 0.96f)) else Color.White.copy(alpha = 0.97f))
            .border(1.dp, look.cardBorder, shape),
    ) {
        BoxWithConstraints(Modifier.fillMaxSize().padding(6.dp)) {
            val w = maxWidth / tabs.size
            val x by animateDpAsState(w * selected, look.spring(stiff = 420f, damp = 0.72f), label = "navx")
            Box(
                Modifier.offset(x = x).width(w).fillMaxHeight().clip(RoundedCornerShape(24.dp))
                    .background(Brush.linearGradient(listOf(look.accent.copy(alpha = 0.95f), look.accent2.copy(alpha = 0.95f))))
            )
            Row(Modifier.fillMaxSize()) {
                tabs.forEachIndexed { i, t ->
                    val sel = i == selected
                    val s by animateFloatAsState(if (sel) 1.12f else 1f, look.spring(stiff = 500f, damp = 0.45f), label = "ic$i")
                    val tint = if (sel) Color.White else cs.onSurfaceVariant
                    Column(
                        Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(24.dp)).bounceClick(scaleDown = 0.88f) { onSelect(i) },
                        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center,
                    ) {
                        Icon(t.icon, t.label, tint = tint, modifier = Modifier.size(23.dp).graphicsLayer { scaleX = s; scaleY = s })
                        if (showLabels) {
                            Spacer(Modifier.height(2.dp))
                            Text(t.label, color = tint, style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Clip)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ScreenHeader(title: String, subtitle: String?, onSettings: () -> Unit, inset: androidx.compose.ui.unit.Dp = 22.dp, extra: @Composable (() -> Unit)? = null) {
    val look = LocalLook.current
    val sec by Store.state.collectAsState()
    Row(Modifier.fillMaxWidth().padding(start = inset, end = (inset - 10.dp).coerceAtLeast(0.dp), top = 12.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.headlineLarge)
            if (subtitle != null) Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = look.muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        extra?.invoke()
        AnimatedVisibility(sec.security.anyLock, enter = expandHorizontally() + fadeIn(), exit = shrinkHorizontally() + fadeOut()) {
            HeaderIcon(Icons.Rounded.Lock, "Lock now") { Auth.lock() }
        }
        HeaderIcon(Icons.Rounded.Settings, "Settings", onSettings)
    }
}

@Composable
fun HeaderIcon(icon: ImageVector, desc: String, onClick: () -> Unit) {
    val look = LocalLook.current
    Box(
        Modifier.padding(start = 6.dp).size(44.dp).clip(CircleShape).bounceClick(onClick = onClick).background(look.card).border(1.dp, look.cardBorder, CircleShape),
        contentAlignment = Alignment.Center,
    ) { Icon(icon, desc, tint = MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(21.dp)) }
}

/** Fades content in with a small rise; [index] staggers list items. */
@Composable
fun Stagger(index: Int, content: @Composable () -> Unit) {
    val look = LocalLook.current
    var shown by remember { mutableStateOf(look.anim <= 0f) }
    androidx.compose.runtime.LaunchedEffect(Unit) { kotlinx.coroutines.delay((index.coerceAtMost(10) * 45L / look.anim.coerceAtLeast(0.1f)).toLong()); shown = true }
    AnimatedVisibility(
        shown,
        enter = fadeIn(look.tween(320)) + slideInVertically(look.spring(stiff = 300f, damp = 0.8f)) { it / 3 },
        exit = fadeOut() + slideOutVertically(),
    ) { content() }
}
