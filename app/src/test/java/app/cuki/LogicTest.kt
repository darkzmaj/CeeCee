package app.cuki

import app.cuki.data.Note
import app.cuki.data.NoteStatus
import app.cuki.data.Repeat
import app.cuki.data.sweepCompleted
import app.cuki.data.VaultData
import app.cuki.data.Reminder
import app.cuki.data.withNoteReminder
import app.cuki.security.Auth
import app.cuki.ui.countdownText
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LogicTest {
    @Test fun passwordHashIsDeterministicAndSaltSensitive() {
        val salt = ByteArray(16) { it.toByte() }
        val a = Auth.hash("hunter22", salt, 1000)
        assertEquals(32, a.size)
        assertArrayEquals(a, Auth.hash("hunter22", salt, 1000))
        assertFalse(a.contentEquals(Auth.hash("hunter23", salt, 1000)))
        assertFalse(a.contentEquals(Auth.hash("hunter22", ByteArray(16), 1000)))
    }

    @Test fun noteDueDateCreatesUpdatesAndRemovesItsReminder() {
        val other = Reminder("x", "Other", at = "2030-01-01T09:00")
        val n = Note("n1", title = "Report", dueAt = "2030-02-01T17:00", warnBefore = listOf(1440, 0))
        val withDue = withNoteReminder(listOf(other), n)
        val r = withDue.single { it.noteId == "n1" }
        assertEquals("note:n1", r.id); assertEquals("Report", r.title); assertEquals(listOf(1440, 0), r.offsets); assertFalse(r.done)
        assertTrue(withNoteReminder(withDue, n.copy(status = NoteStatus.DONE)).single { it.noteId == "n1" }.done)
        assertEquals(listOf(other), withNoteReminder(withDue, n.copy(dueAt = null)))
    }

    @Test fun countdownReadsLikeOneUi() {
        assertEquals("less than a minute", countdownText(30_000))
        assertEquals("1 minute", countdownText(60_000))
        assertEquals("7 hours 12 minutes", countdownText((7 * 60 + 12) * 60_000L))
        assertEquals("1 day 2 hours", countdownText((26 * 60 + 5) * 60_000L))
    }

    @Test fun completedTasksAreRemovedAfterTwentyFourHours() {
        val now = 1_000_000_000_000L
        val base = Reminder("keepRecent", "Recent", at = "2030-01-01T09:00", done = true, completedAt = now - 23 * 3_600_000L)
        val data = VaultData(reminders = listOf(
            base,
            base.copy(id = "goneOld", completedAt = now - 25 * 3_600_000L),
            base.copy(id = "keepOpen", done = false, completedAt = null),
            base.copy(id = "keepRepeat", repeat = Repeat.DAILY, completedAt = now - 48 * 3_600_000L),
            base.copy(id = "keepNote", noteId = "n1", completedAt = now - 48 * 3_600_000L),
        ))
        assertEquals(setOf("keepRecent", "keepOpen", "keepRepeat", "keepNote"), sweepCompleted(data, now).reminders.map { it.id }.toSet())
    }
}
