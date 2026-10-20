package app.cuki.sched

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import app.cuki.data.Repeat
import app.cuki.data.Store
import app.cuki.data.TimerState

class AlertReceiver : BroadcastReceiver() {
    override fun onReceive(ctx: Context, i: Intent) {
        Store.init(ctx)
        val id = i.getStringExtra("id") ?: return
        val d = Store.now
        when (i.getStringExtra("kind")) {
            Scheduler.KIND_REMINDER -> {
                val r = d.reminders.firstOrNull { it.id == id } ?: return
                val offset = i.getIntExtra("offset", 0)
                val occ = i.getStringExtra("occ")
                if (offset < 0) Store.upsertReminder(r.copy(snoozeUntil = null))
                if (r.ringLikeAlarm && offset <= 0) {
                    RingService.start(ctx, Scheduler.KIND_REMINDER, r.id, r.title, if (offset < 0) "Snoozed reminder" else "Reminder", r.sound)
                } else {
                    Notifier.showReminder(ctx, r, occ, offset, d.security.hideNotificationContent, d.defaults.snoozeMin)
                }
            }
            Scheduler.KIND_ALARM -> {
                val a = d.alarms.firstOrNull { it.id == id } ?: return
                Store.upsertAlarm(a.copy(snoozedUntil = null, skipNext = null, enabled = a.days.isNotEmpty()))
                val time = "%02d:%02d".format(a.hour, a.minute)
                RingService.start(ctx, Scheduler.KIND_ALARM, a.id, a.label.ifBlank { "Alarm" }, time, a.sound, a.autoSilenceMin)
            }
            Scheduler.KIND_TIMER -> {
                val t = d.timers.firstOrNull { it.id == id } ?: return
                if (t.state != TimerState.RUNNING) return
                Store.upsertTimer(t.copy(state = TimerState.RINGING, remainingMs = 0))
                RingService.start(ctx, Scheduler.KIND_TIMER, t.id, t.label.ifBlank { "Time's up" }, "Timer finished", t.sound)
            }
        }
        // Make sure the following alert is queued (also covers repeats).
        Scheduler.sync(ctx, null, Store.now)
        Store.flush()
    }
}

class ActionReceiver : BroadcastReceiver() {
    companion object {
        const val DONE = "cuki.act.done"
        const val DISMISS = "cuki.act.dismiss"
        const val SNOOZE_REM = "cuki.act.snooze_rem"
        const val STOP_RING = "cuki.act.stop_ring"
        const val SNOOZE_RING = "cuki.act.snooze_ring"
        const val TIMER_PLUS = "cuki.act.timer_plus"
        const val TIMER_PAUSE = "cuki.act.timer_pause"
    }

    override fun onReceive(ctx: Context, i: Intent) {
        Store.init(ctx)
        val id = i.getStringExtra("id") ?: return
        when (i.action) {
            DONE -> {
                Store.now.reminders.firstOrNull { it.id == id }?.let { r ->
                    val occ = i.getStringExtra("occ")
                    Store.upsertReminder(
                        if (r.repeat == Repeat.NONE || occ == null) r.copy(done = true)
                        else r.copy(doneOccurrences = r.doneOccurrences + occ)
                    )
                }
                Notifier.nm(ctx).cancel(Notifier.reminderId(id))
            }
            DISMISS -> Notifier.nm(ctx).cancel(Notifier.reminderId(id))
            SNOOZE_REM -> {
                val min = i.getIntExtra("min", 10)
                Store.now.reminders.firstOrNull { it.id == id }?.let {
                    Store.upsertReminder(it.copy(snoozeUntil = System.currentTimeMillis() + min * 60_000L))
                }
                Notifier.nm(ctx).cancel(Notifier.reminderId(id))
            }
            STOP_RING -> RingService.dismiss(ctx)
            SNOOZE_RING -> RingService.snooze(ctx)
            TIMER_PLUS -> RingService.timerPlus(ctx, 60_000)
            TIMER_PAUSE -> Store.now.timers.firstOrNull { it.id == id }?.let {
                Store.upsertTimer(it.copy(state = TimerState.PAUSED, remainingMs = (it.endAt - System.currentTimeMillis()).coerceAtLeast(0)))
            }
        }
        Store.flush()
    }
}

/** Boot, app update, manual clock change and time-zone travel all re-anchor every alert. */
class SystemReceiver : BroadcastReceiver() {
    override fun onReceive(ctx: Context, i: Intent) {
        Notifier.ensureBase(ctx)
        Scheduler.resyncAll(ctx)
    }
}
