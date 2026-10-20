package app.cuki.data

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.temporal.ChronoUnit

val Reminder.start: LocalDateTime get() = LocalDateTime.parse(at)
val Reminder.end: LocalDateTime? get() = endAt?.let { LocalDateTime.parse(it) }

private fun Reminder.nth(k: Long): LocalDateTime {
    val n = repeatEvery.coerceAtLeast(1).toLong()
    return when (repeat) {
        Repeat.NONE -> start
        Repeat.DAILY -> start.plusDays(k * n)
        Repeat.WEEKDAYS -> start.plusDays(k)
        Repeat.WEEKLY -> start.plusWeeks(k * n)
        Repeat.MONTHLY -> start.plusMonths(k * n)
        Repeat.YEARLY -> start.plusYears(k * n)
    }
}

private fun Reminder.estimateK(t: LocalDateTime): Long {
    if (!t.isAfter(start)) return 0
    val n = repeatEvery.coerceAtLeast(1).toLong()
    val k = when (repeat) {
        Repeat.NONE -> 0
        Repeat.DAILY -> ChronoUnit.DAYS.between(start, t) / n
        Repeat.WEEKDAYS -> ChronoUnit.DAYS.between(start, t)
        Repeat.WEEKLY -> ChronoUnit.WEEKS.between(start, t) / n
        Repeat.MONTHLY -> ChronoUnit.MONTHS.between(start, t) / n
        Repeat.YEARLY -> ChronoUnit.YEARS.between(start, t) / n
    }
    return (k - 1).coerceAtLeast(0)
}

private fun LocalDateTime.isWeekend() = dayOfWeek == DayOfWeek.SATURDAY || dayOfWeek == DayOfWeek.SUNDAY

/** Occurrences whose start is >= [from], in order, lazily. */
fun Reminder.occurrencesFrom(from: LocalDateTime): Sequence<LocalDateTime> = sequence {
    val until = repeatUntil?.let { LocalDate.parse(it) }
    if (repeat == Repeat.NONE) {
        if (!start.isBefore(from)) yield(start)
        return@sequence
    }
    var k = estimateK(from)
    var guard = 0
    while (guard++ < 5000) {
        val o = nth(k++)
        if (until != null && o.toLocalDate().isAfter(until)) break
        if (o.isBefore(from)) continue
        if (repeat == Repeat.WEEKDAYS && o.isWeekend()) continue
        yield(o)
    }
}

fun Reminder.occurrencesOn(day: LocalDate): List<LocalDateTime> {
    val dayStart = day.atStartOfDay()
    val dur = end?.let { ChronoUnit.MINUTES.between(start, it).coerceAtLeast(0) } ?: 0
    // include multi-day events that started before but run into this day
    return occurrencesFrom(dayStart.minusMinutes(dur)).takeWhile { it.toLocalDate() <= day }
        .filter { it.toLocalDate() == day || (dur > 0 && it.plusMinutes(dur).isAfter(dayStart)) }
        .toList()
}

fun Reminder.isDone(occ: LocalDateTime) = if (repeat == Repeat.NONE) done else occ.toString() in doneOccurrences

data class Fire(val at: Long, val occurrence: LocalDateTime?, val offset: Int)

/** Next alert (strictly after [nowMs]) for a reminder, honouring every pre-alert offset. */
fun Reminder.nextFire(nowMs: Long, zone: ZoneId = ZoneId.systemDefault()): Fire? {
    var best: Fire? = snoozeUntil?.takeIf { it > nowMs }?.let { Fire(it, null, -1) }
    val now = LocalDateTime.ofInstant(java.time.Instant.ofEpochMilli(nowMs), zone)
    for (occ in occurrencesFrom(now.minusSeconds(1)).take(12)) {
        if (isDone(occ)) continue
        for (off in offsets) {
            val t = occ.minusMinutes(off.toLong()).atZone(zone).toInstant().toEpochMilli()
            if (t > nowMs && (best == null || t < best.at)) best = Fire(t, occ, off)
        }
    }
    return best
}

fun Alarm.nextTrigger(nowMs: Long, zone: ZoneId = ZoneId.systemDefault()): Long? {
    if (!enabled) return null
    snoozedUntil?.takeIf { it > nowMs }?.let { return it }
    val now = LocalDateTime.ofInstant(java.time.Instant.ofEpochMilli(nowMs), zone)
    var d = now.toLocalDate()
    repeat(15) {
        val t = d.atTime(hour, minute)
        if (t.isAfter(now) && (days.isEmpty() || d.dayOfWeek.value in days)) {
            val ms = t.atZone(zone).toInstant().toEpochMilli()
            if (skipNext == null || ms != skipNext) return ms
        }
        d = d.plusDays(1)
    }
    return null
}
