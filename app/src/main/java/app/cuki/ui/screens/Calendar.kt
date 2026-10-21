package app.cuki.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.EventNote
import androidx.compose.material.icons.rounded.Today
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import app.cuki.data.Reminder
import app.cuki.data.Store
import app.cuki.data.isDone
import app.cuki.ui.components.EmptyState
import app.cuki.ui.components.GlassCard
import app.cuki.ui.components.SectionTitle
import app.cuki.ui.components.bounceClick
import app.cuki.ui.components.rememberNow
import app.cuki.ui.dayLabel
import app.cuki.ui.theme.LocalLook
import app.cuki.ui.theme.color
import app.cuki.ui.use24h
import kotlinx.coroutines.launch
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

private const val CENTER = 1200

@Composable
fun CalendarScreen(onSettings: () -> Unit) {
    val d by Store.state.collectAsState()
    val look = LocalLook.current
    val now = rememberNow(60_000)
    val today = LocalDate.now()
    val base = YearMonth.from(today)
    val pager = rememberPagerState(CENTER) { CENTER * 2 }
    val scope = rememberCoroutineScope()
    var selectedEpoch by rememberSaveable { mutableStateOf(today.toEpochDay()) }
    val selected = LocalDate.ofEpochDay(selectedEpoch)
    var editing by remember { mutableStateOf<Reminder?>(null) }
    val month = base.plusMonths((pager.currentPage - CENTER).toLong())
    val h24 = use24h()
    val mondayFirst = look.a.weekStartsMonday

    Box(Modifier.fillMaxSize()) {
        LazyColumn(contentPadding = PaddingValues(start = 14.dp, end = 14.dp, bottom = 190.dp)) {
            item {
                ScreenHeader("Calendar", null, onSettings, inset = 8.dp) {
                    HeaderIcon(Icons.Rounded.Today, "Jump to today") {
                        selectedEpoch = today.toEpochDay()
                        scope.launch { pager.animateScrollToPage(CENTER) }
                    }
                }
            }
            item {
                GlassCard(Modifier.fillMaxWidth().padding(top = 6.dp), padding = 12.dp) {
                    AnimatedContent(
                        month,
                        transitionSpec = {
                            val up = targetState > initialState
                            (slideInVertically(look.spring()) { if (up) it else -it } + fadeIn(look.tween(200)))
                                .togetherWith(slideOutVertically(look.spring()) { if (up) -it else it } + fadeOut(look.tween(150)))
                        },
                        label = "month",
                    ) { m ->
                        Row(Modifier.padding(horizontal = 8.dp, vertical = 6.dp), verticalAlignment = Alignment.Bottom) {
                            Text(m.month.getDisplayName(TextStyle.FULL, Locale.getDefault()), style = MaterialTheme.typography.headlineSmall)
                            Spacer(Modifier.size(8.dp))
                            Text(m.year.toString(), style = MaterialTheme.typography.titleMedium, color = look.accent)
                        }
                    }
                    val dows = if (mondayFirst) DayOfWeek.entries else listOf(DayOfWeek.SUNDAY) + DayOfWeek.entries.dropLast(1)
                    Row(Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
                        dows.forEach {
                            Text(it.getDisplayName(TextStyle.NARROW, Locale.getDefault()), Modifier.weight(1f), textAlign = TextAlign.Center,
                                style = MaterialTheme.typography.labelMedium, color = look.muted)
                        }
                    }
                    HorizontalPager(pager, Modifier.fillMaxWidth(), beyondViewportPageCount = 1) { page ->
                        val ym = base.plusMonths((page - CENTER).toLong())
                        MonthGrid(ym, d.reminders, today, selected, mondayFirst) { selectedEpoch = it.toEpochDay() }
                    }
                }
            }
            val dayItems = agenda(d.reminders, selected, 1)
            item(key = "sel$selectedEpoch") {
                SectionTitle(dayLabel(selected, today) + " · " + selected.format(DateTimeFormatter.ofPattern("d MMMM")), Modifier.padding(horizontal = 6.dp))
            }
            if (dayItems.isEmpty()) item { EmptyState(Icons.Rounded.EventNote, "Free day", "Nothing scheduled — tap + to plan something") }
            items(dayItems, key = { it.key }) { o -> Box(Modifier.animateItem().padding(horizontal = 4.dp)) { ReminderRow(o, h24, now) { editing = o.r } } }
        }
        AddFab(Modifier.align(Alignment.BottomEnd)) { editing = newReminder(selected) }
    }
    editing?.let { ReminderEditor(it) { editing = null } }
}

@Composable
private fun MonthGrid(ym: YearMonth, reminders: List<Reminder>, today: LocalDate, selected: LocalDate, mondayFirst: Boolean, onPick: (LocalDate) -> Unit) {
    val first = ym.atDay(1)
    val shift = if (mondayFirst) first.dayOfWeek.value - 1 else first.dayOfWeek.value % 7
    val gridStart = first.minusDays(shift.toLong())
    val marks = remember(reminders, ym, mondayFirst) {
        agenda(reminders, gridStart, 42).groupBy({ it.at.toLocalDate() }, { it.r.color to it.r.isDone(it.at) })
    }
    Column {
        for (w in 0 until 6) {
            Row(Modifier.fillMaxWidth()) {
                for (i in 0 until 7) {
                    val day = gridStart.plusDays((w * 7 + i).toLong())
                    DayCell(day, Modifier.weight(1f), day.month == ym.month, day == today, day == selected, marks[day].orEmpty()) { onPick(day) }
                }
            }
        }
    }
}

@Composable
private fun DayCell(day: LocalDate, modifier: Modifier, inMonth: Boolean, isToday: Boolean, isSel: Boolean, marks: List<Pair<Long, Boolean>>, onClick: () -> Unit) {
    val look = LocalLook.current
    val sel by animateFloatAsState(if (isSel) 1f else 0f, look.spring(stiff = 600f, damp = 0.55f), label = "sel")
    val txt by animateColorAsState(
        when { isSel -> Color.White; !inMonth -> look.muted.copy(alpha = 0.45f); else -> MaterialTheme.colorScheme.onSurface },
        look.tween(200), label = "txt",
    )
    Box(modifier.aspectRatio(1f).padding(3.dp).clip(CircleShape).bounceClick(scaleDown = 0.85f, onClick = onClick), contentAlignment = Alignment.Center) {
        Box(
            Modifier.fillMaxSize().graphicsLayer { scaleX = sel; scaleY = sel; alpha = sel }.clip(CircleShape)
                .background(Brush.linearGradient(listOf(look.accent, look.accent2)))
        )
        if (isToday && !isSel) Box(Modifier.fillMaxSize().border(2.dp, look.accent, CircleShape))
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(day.dayOfMonth.toString(), color = txt, style = MaterialTheme.typography.bodyLarge.copy(fontWeight = if (isToday || isSel) FontWeight.Bold else FontWeight.Normal))
            Row(Modifier.height(6.dp), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                marks.distinctBy { it.first }.take(3).forEach { (c, done) ->
                    Box(Modifier.size(5.dp).clip(CircleShape).background(if (isSel) Color.White else c.color().copy(alpha = if (done) 0.35f else 1f)))
                }
            }
        }
    }
}
