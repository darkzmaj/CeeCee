package app.cuki.data

import android.content.Context
import app.cuki.sched.Scheduler
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.json.Json
import java.util.UUID
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean

/** Single source of truth. Every mutation is persisted (encrypted) and re-synced with the OS scheduler. */
object Store {
    private lateinit var app: Context
    private lateinit var vault: Vault
    val json = Json { ignoreUnknownKeys = true; encodeDefaults = true; coerceInputValues = true }
    private val _state = MutableStateFlow(VaultData())
    val state: StateFlow<VaultData> = _state.asStateFlow()
    val now get() = _state.value
    @Volatile var ready = false; private set
    private val io = Executors.newSingleThreadExecutor { Thread(it, "cuki-vault").apply { priority = Thread.NORM_PRIORITY - 1 } }
    private val pending = AtomicBoolean(false)

    @Synchronized
    fun init(ctx: Context) {
        if (ready) return
        app = ctx.applicationContext
        vault = Vault(app)
        val loaded = runCatching { vault.load()?.let { json.decodeFromString(VaultData.serializer(), it) } }.getOrNull()
        _state.value = loaded ?: VaultData()
        ready = true
    }

    @Synchronized
    fun update(f: (VaultData) -> VaultData) {
        val old = _state.value
        val new = f(old)
        if (new == old) return
        _state.value = new
        persist()
        if (old.reminders != new.reminders || old.alarms != new.alarms || old.timers != new.timers ||
            old.security.hideNotificationContent != new.security.hideNotificationContent
        ) Scheduler.sync(app, old, new)
    }

    /** Coalesces bursts of updates (e.g. slider drags) into a single encrypted write. */
    private fun persist() {
        if (!pending.compareAndSet(false, true)) return
        io.execute {
            pending.set(false)
            runCatching { vault.save(json.encodeToString(VaultData.serializer(), _state.value)) }
        }
    }

    /** Blocks until everything is on disk. Receivers call this before returning. */
    fun flush() { runCatching { io.submit {}.get() } }

    /** Test hook: replaces in-memory state without touching disk. */
    internal fun seed(d: VaultData) { _state.value = d }

    fun upsertReminder(r: Reminder) = update { d ->
        d.copy(reminders = if (d.reminders.any { it.id == r.id }) d.reminders.map { if (it.id == r.id) r else it } else d.reminders + r)
    }
    fun deleteReminder(id: String) = update { d -> d.copy(reminders = d.reminders.filterNot { it.id == id }) }
    fun upsertAlarm(a: Alarm) = update { d ->
        d.copy(alarms = if (d.alarms.any { it.id == a.id }) d.alarms.map { if (it.id == a.id) a else it } else d.alarms + a)
    }
    fun deleteAlarm(id: String) = update { d -> d.copy(alarms = d.alarms.filterNot { it.id == id }) }
    fun upsertTimer(t: CukiTimer) = update { d ->
        d.copy(timers = if (d.timers.any { it.id == t.id }) d.timers.map { if (it.id == t.id) t else it } else d.timers + t)
    }
    fun deleteTimer(id: String) = update { d -> d.copy(timers = d.timers.filterNot { it.id == id }) }
    fun appearance(f: (Appearance) -> Appearance) = update { it.copy(appearance = f(it.appearance)) }
    fun security(f: (Security) -> Security) = update { it.copy(security = f(it.security)) }
    fun defaults(f: (Defaults) -> Defaults) = update { it.copy(defaults = f(it.defaults)) }

    fun wipeAll() {
        Scheduler.cancelAll(app, _state.value)
        vault.wipe()
        vault = Vault(app)
        _state.value = VaultData()
        flush()
        vault.save(json.encodeToString(VaultData.serializer(), _state.value))
    }

    fun newId(): String = UUID.randomUUID().toString()
}
