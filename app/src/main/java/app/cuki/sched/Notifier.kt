package app.cuki.sched

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.net.Uri
import androidx.core.app.NotificationCompat
import app.cuki.R
import app.cuki.data.CukiTimer
import app.cuki.data.Reminder
import app.cuki.data.SoundSpec
import app.cuki.data.TimerState
import app.cuki.data.VaultData
import app.cuki.data.Vibe
import app.cuki.ui.MainActivity
import app.cuki.ui.RingActivity

object Notifier {
    const val CH_RING = "cuki.ring"
    const val CH_LIVE = "cuki.live"
    const val LIVE_ID = 4242

    fun nm(ctx: Context) = ctx.getSystemService(NotificationManager::class.java)

    fun ensureBase(ctx: Context) {
        val nm = nm(ctx)
        nm.createNotificationChannel(NotificationChannel(CH_RING, "Alarms & timers", NotificationManager.IMPORTANCE_HIGH).apply {
            description = "Full-screen ringing alarms and finished timers"
            setSound(null, null); enableVibration(false); setBypassDnd(true)
            lockscreenVisibility = Notification.VISIBILITY_PUBLIC
        })
        nm.createNotificationChannel(NotificationChannel(CH_LIVE, "Running timers", NotificationManager.IMPORTANCE_LOW).apply {
            description = "Live countdown of running timers"; setSound(null, null); setShowBadge(false)
        })
    }

    /** Android fixes sound+vibration per channel, so each unique combo gets its own channel. */
    private fun reminderChannel(ctx: Context, s: SoundSpec): String {
        val id = "cuki.rem.${s.vibe.name}.${(s.uri ?: "default").hashCode().toUInt().toString(16)}"
        val nm = nm(ctx)
        if (nm.getNotificationChannel(id) == null) {
            val ch = NotificationChannel(id, "Reminders · ${s.name} · ${s.vibe.label}", NotificationManager.IMPORTANCE_HIGH).apply {
                description = "Reminder alerts using ${s.name} with ${s.vibe.label} vibration"
                val attrs = AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_NOTIFICATION_EVENT)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build()
                when (s.uri) {
                    "silent" -> setSound(null, null)
                    null -> setSound(RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION), attrs)
                    else -> setSound(Uri.parse(s.uri), attrs)
                }
                if (s.vibe == Vibe.NONE) enableVibration(false) else { enableVibration(true); vibrationPattern = s.vibe.pattern }
                enableLights(true)
                lockscreenVisibility = Notification.VISIBILITY_PRIVATE
            }
            nm.createNotificationChannel(ch)
        }
        return id
    }

    fun openApp(ctx: Context, tab: Int = 0) = PendingIntent.getActivity(
        ctx, 100 + tab, Intent(ctx, MainActivity::class.java).putExtra("tab", tab).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )

    private fun action(ctx: Context, act: String, id: String, occ: String?, req: Int, extra: Int = 0) = PendingIntent.getBroadcast(
        ctx, "$act:$id:$req".hashCode(),
        Intent(ctx, ActionReceiver::class.java).setAction(act).putExtra("id", id).putExtra("occ", occ).putExtra("min", extra),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )

    fun reminderId(id: String) = "rem:$id".hashCode()

    fun showReminder(ctx: Context, r: Reminder, occ: String?, offset: Int, hide: Boolean, snoozeMin: Int) {
        val when_ = when {
            offset < 0 -> "Snoozed reminder"
            offset == 0 -> if (r.isEvent) "Starting now" else "Now"
            offset < 60 -> "In $offset min"
            offset % 1440 == 0 -> "In ${offset / 1440} day${if (offset >= 2880) "s" else ""}"
            offset % 60 == 0 -> "In ${offset / 60} h"
            else -> "In ${offset / 60} h ${offset % 60} min"
        }
        val title = if (hide) "CeeCee reminder" else r.title
        val text = if (hide) when_ else listOf(when_, r.notes).filter { it.isNotBlank() }.joinToString(" · ")
        val b = NotificationCompat.Builder(ctx, reminderChannel(ctx, r.sound))
            .setSmallIcon(R.drawable.ic_stat_cuki)
            .setColor(r.color.toInt())
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setCategory(if (r.isEvent) NotificationCompat.CATEGORY_EVENT else NotificationCompat.CATEGORY_REMINDER)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(openApp(ctx, 0))
            .setAutoCancel(!r.persistent)
            .setOngoing(r.persistent && offset <= 0)
            .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
            .setPublicVersion(
                NotificationCompat.Builder(ctx, CH_LIVE).setSmallIcon(R.drawable.ic_stat_cuki)
                    .setContentTitle("CeeCee").setContentText("You have a reminder").build()
            )
            .addAction(0, "Done", action(ctx, ActionReceiver.DONE, r.id, occ, 1))
            .addAction(0, "Snooze $snoozeMin min", action(ctx, ActionReceiver.SNOOZE_REM, r.id, occ, 2, snoozeMin))
        if (offset != 0) b.addAction(0, "Dismiss", action(ctx, ActionReceiver.DISMISS, r.id, occ, 3))
        nm(ctx).notify(reminderId(r.id), b.build())
    }

    fun ringNotification(ctx: Context, kind: String, id: String, title: String, sub: String): Notification {
        val full = PendingIntent.getActivity(
            ctx, 9, Intent(ctx, RingActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_NO_USER_ACTION),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val b = NotificationCompat.Builder(ctx, CH_RING)
            .setSmallIcon(R.drawable.ic_stat_cuki)
            .setContentTitle(title).setContentText(sub)
            .setCategory(if (kind == Scheduler.KIND_TIMER) NotificationCompat.CATEGORY_ALARM else NotificationCompat.CATEGORY_ALARM)
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setFullScreenIntent(full, true)
            .setContentIntent(full)
            .setOngoing(true)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .addAction(0, "Dismiss", action(ctx, ActionReceiver.STOP_RING, id, null, 4))
        val canSnooze = app.cuki.data.Store.now.alarms.firstOrNull { it.id == id }?.snoozeEnabled != false
        if (kind != Scheduler.KIND_TIMER) { if (canSnooze) b.addAction(0, "Snooze", action(ctx, ActionReceiver.SNOOZE_RING, id, null, 5)) }
        else b.addAction(0, "+1 min", action(ctx, ActionReceiver.TIMER_PLUS, id, null, 6))
        return b.build()
    }

    fun updateLiveTimers(ctx: Context, d: VaultData) {
        val running = d.timers.filter { it.state == TimerState.RUNNING }.sortedBy { it.endAt }
        if (running.isEmpty()) { nm(ctx).cancel(LIVE_ID); return }
        val t: CukiTimer = running.first()
        val more = if (running.size > 1) " · +${running.size - 1} more" else ""
        val n = NotificationCompat.Builder(ctx, CH_LIVE)
            .setSmallIcon(R.drawable.ic_stat_cuki)
            .setContentTitle((t.label.ifBlank { "Timer" }) + more)
            .setUsesChronometer(true).setChronometerCountDown(true).setWhen(t.endAt).setShowWhen(true)
            .setOngoing(true).setOnlyAlertOnce(true).setSilent(true)
            .setColor(t.style.accent.toInt())
            .setContentIntent(openApp(ctx, 4))
            .addAction(0, "Pause", action(ctx, ActionReceiver.TIMER_PAUSE, t.id, null, 7))
            .build()
        runCatching { nm(ctx).notify(LIVE_ID, n) }
    }
}
