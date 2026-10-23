package app.cuki.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.ui.composed
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.MutableIntState
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.fragment.app.FragmentActivity
import app.cuki.data.Store
import app.cuki.security.Auth
import app.cuki.ui.components.HeaderIcon
import app.cuki.ui.components.StyledBackground
import app.cuki.ui.theme.LocalLook
import app.cuki.ui.theme.color

private data class Tab(val label: String, val icon: ImageVector)
private val tabs = listOf(
    Tab("Today", Icons.Rounded.WbSunny), Tab("Notes", Icons.Rounded.EditNote), Tab("Clock", Icons.Rounded.Alarm),
    Tab("Stopwatch", Icons.Rounded.Timer), Tab("Calendar", Icons.Rounded.CalendarMonth),
)

/** Full-screen pages (editors) drawn above the tabs and bottom bar. */
val LocalOverlay = staticCompositionLocalOf<MutableState<(@Composable () -> Unit)?>> { mutableStateOf(null) }

/** Draws the user's chosen app background, if any. */
@Composable
fun AppBackdrop() {
    val look = LocalLook.current
    val b = look.a.backdrop
    StyledBackground(b.kind, b.color1.color(), b.color2.color(), b.imageUri, b.dim, scrim = if (look.dark) Color.Black else Color.White)
}

@Composable
fun Shell(activity: FragmentActivity, tab: MutableIntState) {
    var settings by rememberSaveable { mutableStateOf(false) }
    val overlay = remember { mutableStateOf<(@Composable () -> Unit)?>(null) }
    val look = LocalLook.current
    BackHandler(settings && overlay.value == null) { settings = false }
    BackHandler(!settings && overlay.value == null && tab.intValue != 0) { tab.intValue = 0 }

    CompositionLocalProvider(LocalOverlay provides overlay) {
        Box(Modifier.fillMaxSize().background(look.bg)) {
            AppBackdrop()
            // While an editor covers the tabs, keep TalkBack from reaching the hidden page underneath.
            val hidden = if (overlay.value != null) Modifier.clearAndSetSemantics { } else Modifier
            AnimatedContent(settings, hidden, transitionSpec = { fadeIn(look.tween(180)).togetherWith(fadeOut(look.tween(120))) }, label = "settings") { open ->
                if (open) SettingsScreen(activity) { settings = false }
                else Column(Modifier.fillMaxSize()) {
                    Box(Modifier.weight(1f).safeTop()) {
                        AnimatedContent(tab.intValue, transitionSpec = { fadeIn(look.tween(160)).togetherWith(fadeOut(look.tween(100))) }, label = "tab") { t ->
                            val openSettings = { settings = true }
                            when (t) {
                                0 -> TodayScreen(openSettings)
                                1 -> NotesScreen(openSettings)
                                2 -> ClockScreen(openSettings)
                                3 -> StopwatchScreen(openSettings)
                                else -> CalendarScreen(openSettings)
                            }
                        }
                    }
                    BottomBar(tab.intValue) { tab.intValue = it }
                }
            }
            AnimatedContent(
                overlay.value,
                transitionSpec = {
                    (slideInHorizontally(look.spring(stiff = 700f)) { it / 4 } + fadeIn(look.tween(150)))
                        .togetherWith(slideOutHorizontally(look.spring(stiff = 700f)) { it / 4 } + fadeOut(look.tween(120)))
                },
                label = "overlay",
            ) { page -> page?.invoke() }
        }
    }
}

@Composable
private fun BottomBar(selected: Int, onSelect: (Int) -> Unit) {
    val look = LocalLook.current
    val solid = look.a.backdrop.kind == null
    Column(Modifier.fillMaxWidth().background(if (solid) look.bg else look.card)) {
        HorizontalDivider(thickness = 0.5.dp, color = look.divider)
        Row(Modifier.fillMaxWidth().windowInsetsPadding(WindowInsets.navigationBars).height(64.dp)) {
            tabs.forEachIndexed { i, t ->
                val sel = i == selected
                Column(
                    Modifier.weight(1f).fillMaxHeight().clickable { onSelect(i) }.semantics { this.selected = sel },
                    horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center,
                ) {
                    Icon(t.icon, null, tint = if (sel) look.accent else look.muted, modifier = Modifier.size(24.dp))
                    Spacer(Modifier.height(3.dp))
                    Text(
                        t.label, style = MaterialTheme.typography.labelSmall.copy(fontWeight = if (sel) FontWeight.Bold else FontWeight.Medium),
                        color = if (sel) MaterialTheme.colorScheme.onSurface else look.muted, maxLines = 1, overflow = TextOverflow.Clip,
                    )
                }
            }
        }
    }
}

/** Page title row with the lock and settings buttons. */
@Composable
fun PageHeader(title: String, onSettings: () -> Unit, actions: @Composable RowScope.() -> Unit = {}) {
    val d by Store.state.collectAsState()
    Row(Modifier.fillMaxWidth().padding(start = 24.dp, end = 8.dp, top = 14.dp, bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(title, style = MaterialTheme.typography.headlineMedium, modifier = Modifier.weight(1f))
        actions()
        if (d.security.anyLock) HeaderIcon(Icons.Rounded.Lock, "Lock now") { Auth.lock() }
        HeaderIcon(Icons.Rounded.Settings, "Settings", onSettings)
    }
}

/** A full-screen sub-page with a back arrow, used for editors and settings sections. */
@Composable
fun FullPage(
    title: String,
    onBack: () -> Unit,
    actions: @Composable RowScope.() -> Unit = {},
    bottomBar: (@Composable () -> Unit)? = null,
    content: LazyListScope.() -> Unit,
) {
    val look = LocalLook.current
    BackHandler(onBack = onBack)
    Box(Modifier.fillMaxSize().background(look.bg)) {
        AppBackdrop()
        Column(Modifier.fillMaxSize().safeTop()) {
            Row(Modifier.fillMaxWidth().padding(start = 8.dp, end = 8.dp, top = 8.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                HeaderIcon(Icons.AutoMirrored.Rounded.ArrowBack, "Back", onBack)
                Text(title, style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f).padding(start = 8.dp), maxLines = 1, overflow = TextOverflow.Ellipsis)
                actions()
            }
            LazyColumn(
                Modifier.fillMaxWidth().weight(1f),
                contentPadding = PaddingValues(start = 12.dp, end = 12.dp, bottom = 32.dp),
                content = { content(); if (bottomBar == null) item { Spacer(Modifier.navigationBarsPadding()) } },
            )
            if (bottomBar != null) Box(Modifier.fillMaxWidth().navigationBarsPadding()) { bottomBar() }
        }
    }
}

/** One UI style "Cancel | Save" footer for editors. */
@Composable
fun EditorBar(onCancel: () -> Unit, onSave: () -> Unit, saveEnabled: Boolean = true, saveText: String = "Save") {
    val look = LocalLook.current
    Row(Modifier.fillMaxWidth().background(look.bg).padding(horizontal = 12.dp, vertical = 6.dp)) {
        listOf("Cancel" to onCancel, saveText to onSave).forEachIndexed { i, (t, f) ->
            val on = i == 0 || saveEnabled
            Box(Modifier.weight(1f).height(52.dp).clickable(enabled = on, onClick = f), contentAlignment = Alignment.Center) {
                Text(t, style = MaterialTheme.typography.titleMedium, color = if (on) MaterialTheme.colorScheme.onSurface else look.muted)
            }
        }
    }
}

/** Status bar, camera cutout and side insets, so headers sit clear of them on every phone. */
fun Modifier.safeTop(): Modifier = composed { windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal)) }
