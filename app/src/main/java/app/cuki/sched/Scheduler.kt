package app.cuki.sched

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import app.cuki.data.Store
import app.cuki.data.TimerState
import app.cuki.data.VaultData
import app.cuki.data.nextFire
import app.cuki.data.nextTrigger
import app.cuki.ui.MainActivity

object Scheduler {
    const val KIND_REMINDER = "reminder"
    const val KIND_ALARM = "alarm"
    const val KIND_TIMER = "timer"

    private fun pi(ctx: Context, kind: String, id: String, extras: Intent.() -> Unit = {}): PendingIntent {
        val i = Intent(ctx, AlertReceiver::class.java).setAction("cuki.fire.$kind").putExtra("kind", kind).putExtra("id", id).apply(extras)
        return PendingIntent.getBroadcast(ctx, "$kind:$id".hashCode(), i, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
    }

    fun canExact(ctx: Context): Boolean {
        val am = ctx.getSystemService(AlarmManager::class.java)
        return Build.VERSION.SDK_INT < 31 || am.canScheduleExactAlarms()
    }

    private fun setExact(ctx: Context, at: Long, p: PendingIntent) {
        val am = ctx.getSystemService(AlarmManager::class.java)
        if (canExact(ctx)) am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, p)
        else am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, p)
    }

    private fun setClock(ctx: Context, at: Long, p: PendingIntent) {
        val am = ctx.getSystemService(AlarmManager::class.java)
        if (!canExact(ctx)) return setExact(ctx, at, p)
        val show = PendingIntent.getActivity(ctx, 7, Intent(ctx, MainActivity::class.java).putExtra("tab", 2), PendingIntent.FLAG_IMMUTABLE)
        am.setAlarmClock(AlarmManager.AlarmClockInfo(at, show), p)
    }

    private fun cancel(ctx: Context, kind: String, id: String) =
        ctx.getSystemService(AlarmManager::class.java).cancel(pi(ctx, kind, id))

    /** Diff-aware re-sync of every OS alarm. Cheap: runs after each mutation. */
    fun sync(ctx: Context, old: VaultData?, new: VaultData) {
        val now = System.currentTimeMillis()
        old?.let { o ->
            o.reminders.filter { r -> new.reminders.none { it.id == r.id } }.forEach { cancel(ctx, KIND_REMINDER, it.id) }
            o.alarms.filter { a -> new.alarms.none { it.id == a.id } }.forEach { cancel(ctx, KIND_ALARM, it.id) }
            o.timers.filter { t -> new.timers.none { it.id == t.id } }.forEach { cancel(ctx, KIND_TIMER, it.id) }
        }
        for (r in new.reminders) {
            val f = r.nextFire(now)
            if (f == null) cancel(ctx, KIND_REMINDER, r.id)
            else setExact(ctx, f.at, pi(ctx, KIND_REMINDER, r.id) {
                putExtra("occ", f.occurrence?.toString()); putExtra("offset", f.offset)
            })
        }
        for (a in new.alarms) {
            val t = a.nextTrigger(now)
            if (t == null) cancel(ctx, KIND_ALARM, a.id) else setClock(ctx, t, pi(ctx, KIND_ALARM, a.id))
        }
        for (t in new.timers) {
            if (t.state == TimerState.RUNNING) setExact(ctx, t.endAt, pi(ctx, KIND_TIMER, t.id))
            else cancel(ctx, KIND_TIMER, t.id)
        }
        Notifier.updateLiveTimers(ctx, new)
    }

    fun cancelAll(ctx: Context, d: VaultData) {
        d.reminders.forEach { cancel(ctx, KIND_REMINDER, it.id) }
        d.alarms.forEach { cancel(ctx, KIND_ALARM, it.id) }
        d.timers.forEach { cancel(ctx, KIND_TIMER, it.id) }
    }

    fun resyncAll(ctx: Context) { Store.init(ctx); sync(ctx, null, Store.now) }
}
