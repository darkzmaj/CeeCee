package app.cuki

import app.cuki.data.Alarm
import app.cuki.data.Reminder
import app.cuki.data.Repeat
import app.cuki.data.nextFire
import app.cuki.data.nextTrigger
import app.cuki.data.occurrencesFrom
import app.cuki.data.occurrencesOn
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

class RecurrenceTest {
    private val zone = ZoneId.of("Europe/Prague")
    private fun ms(s: String) = LocalDateTime.parse(s).atZone(zone).toInstant().toEpochMilli()

    @Test fun preAlertsFireInOrder() {
        val r = Reminder("a", "Meeting", at = "2026-10-21T10:00", offsets = listOf(15, 10, 5, 0))
        var now = ms("2026-10-21T09:00")
        val seen = mutableListOf<Int>()
        repeat(5) {
            val f = r.nextFire(now, zone) ?: return@repeat
            seen += f.offset
            now = f.at
        }
        assertEquals(listOf(15, 10, 5, 0), seen)
        assertNull(r.nextFire(ms("2026-10-21T10:00"), zone))
    }

    @Test fun dailyRepeatAndDone() {
        val r = Reminder("b", "Pills", at = "2026-10-01T08:00", repeat = Repeat.DAILY, offsets = listOf(0),
            doneOccurrences = setOf("2026-10-21T08:00"))
        val f = r.nextFire(ms("2026-10-20T09:00"), zone)!!
        assertEquals(LocalDateTime.parse("2026-10-22T08:00"), f.occurrence)
    }

    @Test fun weekdaysSkipWeekend() {
        val r = Reminder("c", "Standup", at = "2026-10-23T09:30", repeat = Repeat.WEEKDAYS) // Friday
        val next = r.occurrencesFrom(LocalDateTime.parse("2026-10-23T10:00")).first()
        assertEquals(LocalDateTime.parse("2026-10-26T09:30"), next) // Monday
    }

    @Test fun monthlyClampsWithoutDrift() {
        val r = Reminder("d", "Rent", at = "2026-01-31T12:00", repeat = Repeat.MONTHLY)
        val list = r.occurrencesFrom(LocalDateTime.parse("2026-01-01T00:00")).take(4).toList()
        assertEquals(listOf("2026-01-31T12:00", "2026-02-28T12:00", "2026-03-31T12:00", "2026-04-30T12:00"), list.map { it.toString() })
    }

    @Test fun repeatUntilStops() {
        val r = Reminder("e", "Course", at = "2026-10-01T18:00", repeat = Repeat.WEEKLY, repeatUntil = "2026-10-20")
        assertEquals(3, r.occurrencesFrom(LocalDateTime.parse("2026-10-01T00:00")).count())
    }

    @Test fun calendarDayIncludesOccurrence() {
        val r = Reminder("f", "Gym", at = "2026-10-05T07:00", repeat = Repeat.WEEKLY, repeatEvery = 2)
        assertEquals(1, r.occurrencesOn(LocalDate.parse("2026-10-19")).size)
        assertEquals(0, r.occurrencesOn(LocalDate.parse("2026-10-12")).size)
    }

    @Test fun alarmNextTriggerAndSkip() {
        val a = Alarm("g", 7, 0, days = setOf(1, 2, 3, 4, 5)) // weekdays
        val now = ms("2026-10-23T08:00") // Friday after alarm
        assertEquals(ms("2026-10-26T07:00"), a.nextTrigger(now, zone))
        val skipped = a.copy(skipNext = ms("2026-10-26T07:00"))
        assertEquals(ms("2026-10-27T07:00"), skipped.nextTrigger(now, zone))
        assertNull(a.copy(enabled = false).nextTrigger(now, zone))
    }

    @Test fun snoozeWins() {
        val r = Reminder("h", "Call", at = "2026-10-21T10:00", snoozeUntil = ms("2026-10-20T12:05"))
        assertEquals(-1, r.nextFire(ms("2026-10-20T12:00"), zone)!!.offset)
    }
}
