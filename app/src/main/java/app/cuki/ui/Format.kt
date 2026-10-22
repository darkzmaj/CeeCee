package app.cuki.ui

import android.text.format.DateFormat
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import app.cuki.ui.theme.LocalLook
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale
import kotlin.math.abs

@Composable
fun use24h(): Boolean = LocalLook.current.a.clock24h ?: DateFormat.is24HourFormat(LocalContext.current)

fun fmtTime(t: LocalTime, h24: Boolean): String =
    if (h24) "%02d:%02d".format(t.hour, t.minute)
    else "%d:%02d %s".format(((t.hour + 11) % 12) + 1, t.minute, if (t.hour < 12) "AM" else "PM")

fun fmtTime(t: LocalDateTime, h24: Boolean) = fmtTime(t.toLocalTime(), h24)

fun ampm(t: LocalTime) = if (t.hour < 12) "AM" else "PM"
fun hourStr(t: LocalTime, h24: Boolean) = if (h24) "%02d".format(t.hour) else (((t.hour + 11) % 12) + 1).toString()

fun dayLabel(d: LocalDate, today: LocalDate = LocalDate.now()): String = when (d) {
    today -> "Today"
    today.plusDays(1) -> "Tomorrow"
    today.minusDays(1) -> "Yesterday"
    else -> d.format(DateTimeFormatter.ofPattern(if (d.year == today.year) "EEE, d MMM" else "EEE, d MMM yyyy"))
}

fun untilText(ms: Long): String {
    val m = (abs(ms) + 59_999) / 60_000
    val d = m / 1440; val h = (m % 1440) / 60; val mm = m % 60
    val s = buildString {
        if (d > 0) append("${d}d ")
        if (h > 0) append("${h}h ")
        if (d == 0L && (mm > 0 || h == 0L)) append("${mm}m")
    }.trim()
    return if (ms >= 0) "in $s" else "$s ago"
}

fun fmtDuration(ms: Long, centis: Boolean = false): String {
    val total = ms.coerceAtLeast(0)
    val h = total / 3_600_000; val m = (total / 60_000) % 60; val s = (total / 1000) % 60; val cs = (total / 10) % 100
    val base = if (h > 0) "%d:%02d:%02d".format(h, m, s) else "%02d:%02d".format(m, s)
    return if (centis) "$base.%02d".format(cs) else base
}

fun offsetLabel(min: Int): String = when {
    min == 0 -> "On time"
    min < 60 -> "${min}m before"
    min % 1440 == 0 -> "${min / 1440}d before"
    min % 60 == 0 -> "${min / 60}h before"
    else -> "${min / 60}h ${min % 60}m before"
}

fun offsetShort(min: Int): String = when {
    min == 0 -> "now"
    min < 60 -> "${min}m"
    min % 1440 == 0 -> "${min / 1440}d"
    min % 60 == 0 -> "${min / 60}h"
    else -> "${min / 60}h${min % 60}"
}

fun zoneCity(id: String) = id.substringAfterLast('/').replace('_', ' ')
fun zoneName(z: ZoneId): String = z.getDisplayName(TextStyle.FULL, Locale.getDefault())
fun gmtOffset(z: ZoneId, at: java.time.Instant = java.time.Instant.now()): String {
    val s = z.rules.getOffset(at).totalSeconds
    val h = abs(s) / 3600; val m = (abs(s) % 3600) / 60
    return "GMT" + (if (s >= 0) "+" else "−") + h + (if (m > 0) ":%02d".format(m) else "")
}

/** "7 hours 12 minutes", the way One UI Clock words the time until an alarm. */
fun countdownText(ms: Long): String {
    if (ms < 60_000) return "less than a minute"
    val m = (ms + 59_999) / 60_000
    val d = m / 1440; val h = (m % 1440) / 60; val mm = m % 60
    fun p(n: Long, w: String) = "$n $w${if (n == 1L) "" else "s"}"
    return listOfNotNull(if (d > 0) p(d, "day") else null, if (h > 0) p(h, "hour") else null, if (mm > 0 && d == 0L) p(mm, "minute") else null).joinToString(" ")
}
