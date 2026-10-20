package app.cuki.sched

import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.PowerManager
import android.os.VibrationAttributes
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import app.cuki.data.SoundSpec
import app.cuki.data.Store
import app.cuki.data.TimerState
import app.cuki.data.Vibe
import app.cuki.ui.RingActivity
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/** Plays alarms/timers with full control over sound, volume ramp and vibration pattern. */
class RingService : Service() {

    data class Ring(val kind: String, val id: String, val title: String, val sub: String, val since: Long)

    companion object {
        private val _current = MutableStateFlow<Ring?>(null)
        val current: StateFlow<Ring?> = _current
        private var instance: RingService? = null

        fun start(ctx: Context, kind: String, id: String, title: String, sub: String, sound: SoundSpec, autoSilenceMin: Int = 10) {
            val i = Intent(ctx, RingService::class.java)
                .putExtra("kind", kind).putExtra("id", id).putExtra("title", title).putExtra("sub", sub)
                .putExtra("sound", Store.json.encodeToString(SoundSpec.serializer(), sound))
                .putExtra("silence", autoSilenceMin)
            ctx.startForegroundService(i)
        }

        fun dismiss(ctx: Context) { val r = _current.value; instance?.finish() ?: Unit; r?.let { afterDismiss(it) } }

        fun snooze(ctx: Context) {
            val r = _current.value ?: return
            instance?.finish()
            val now = System.currentTimeMillis()
            when (r.kind) {
                Scheduler.KIND_ALARM -> Store.now.alarms.firstOrNull { it.id == r.id }?.let {
                    Store.upsertAlarm(it.copy(snoozedUntil = now + it.snoozeMin * 60_000L, enabled = true))
                }
                Scheduler.KIND_REMINDER -> Store.now.reminders.firstOrNull { it.id == r.id }?.let {
                    Store.upsertReminder(it.copy(snoozeUntil = now + Store.now.defaults.snoozeMin * 60_000L))
                }
            }
        }

        fun timerPlus(ctx: Context, ms: Long) {
            val r = _current.value ?: return
            instance?.finish()
            Store.now.timers.firstOrNull { it.id == r.id }?.let {
                Store.upsertTimer(it.copy(state = TimerState.RUNNING, endAt = System.currentTimeMillis() + ms, remainingMs = ms))
            }
        }

        private fun afterDismiss(r: Ring) {
            if (r.kind == Scheduler.KIND_TIMER) Store.now.timers.firstOrNull { it.id == r.id }?.let {
                Store.upsertTimer(it.copy(state = TimerState.IDLE, remainingMs = it.durationMs))
            }
        }
    }

    private var player: MediaPlayer? = null
    private var vibrator: Vibrator? = null
    private var wake: PowerManager.WakeLock? = null
    private val h = Handler(Looper.getMainLooper())

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() { super.onCreate(); instance = this; Store.init(this); Notifier.ensureBase(this) }

    override fun onStartCommand(i: Intent?, flags: Int, startId: Int): Int {
        if (i == null) { stopSelf(); return START_NOT_STICKY }
        val kind = i.getStringExtra("kind") ?: Scheduler.KIND_ALARM
        val id = i.getStringExtra("id") ?: ""
        val title = i.getStringExtra("title") ?: "Cuki"
        val sub = i.getStringExtra("sub") ?: ""
        val sound = runCatching { Store.json.decodeFromString(SoundSpec.serializer(), i.getStringExtra("sound")!!) }.getOrDefault(SoundSpec())
        val notif = Notifier.ringNotification(this, kind, id, title, sub)
        if (Build.VERSION.SDK_INT >= 29) startForeground(1, notif, ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK)
        else startForeground(1, notif)

        stopOutput()
        _current.value = Ring(kind, id, title, sub, System.currentTimeMillis())
        wake = getSystemService(PowerManager::class.java).newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "cuki:ring").apply { acquire(15 * 60_000L) }
        play(sound)
        vibrate(sound.vibe)
        runCatching {
            startActivity(Intent(this, RingActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }
        val silence = i.getIntExtra("silence", 10).coerceAtLeast(1)
        h.removeCallbacksAndMessages(null)
        h.postDelayed({ dismiss(this) }, silence * 60_000L)
        return START_NOT_STICKY
    }

    private fun play(s: SoundSpec) {
        if (s.uri == "silent") return
        val uri: Uri = s.uri?.let(Uri::parse)
            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)
        val mp = MediaPlayer()
        try {
            mp.setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ALARM).setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build())
            mp.setDataSource(this, uri)
            mp.isLooping = true
            mp.prepare()
        } catch (e: Exception) {
            runCatching {
                mp.reset()
                mp.setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ALARM).build())
                mp.setDataSource(this, RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM))
                mp.isLooping = true; mp.prepare()
            }.onFailure { mp.release(); return }
        }
        val target = s.volume.coerceIn(0.05f, 1f)
        if (s.ramp) {
            var v = 0.04f
            mp.setVolume(v, v)
            val step = object : Runnable {
                override fun run() {
                    v = (v + target / 30f).coerceAtMost(target)
                    runCatching { mp.setVolume(v, v) }
                    if (v < target) h.postDelayed(this, 1000)
                }
            }
            h.postDelayed(step, 1000)
        } else mp.setVolume(target, target)
        mp.start()
        player = mp
    }

    private fun vibrate(v: Vibe) {
        if (v == Vibe.NONE) return
        val vib = if (Build.VERSION.SDK_INT >= 31) getSystemService(VibratorManager::class.java).defaultVibrator
        else @Suppress("DEPRECATION") getSystemService(Vibrator::class.java)
        val effect = VibrationEffect.createWaveform(v.pattern, 0)
        if (Build.VERSION.SDK_INT >= 33) vib.vibrate(effect, VibrationAttributes.createForUsage(VibrationAttributes.USAGE_ALARM))
        else @Suppress("DEPRECATION") vib.vibrate(effect, AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ALARM).build())
        vibrator = vib
    }

    private fun stopOutput() {
        player?.runCatching { stop(); release() }; player = null
        vibrator?.cancel(); vibrator = null
        wake?.runCatching { if (isHeld) release() }; wake = null
    }

    fun finish() {
        h.removeCallbacksAndMessages(null)
        stopOutput()
        _current.value = null
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    override fun onDestroy() { stopOutput(); instance = null; super.onDestroy() }
}
