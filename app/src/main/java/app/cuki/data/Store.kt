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
        // A note's deadline marked done (e.g. from the notification) completes the note too.
        val notes = if (r.noteId == null) d.notes else d.notes.map { n ->
            if (n.id != r.noteId) n
            else n.copy(status = if (r.done) NoteStatus.DONE else if (n.status == NoteStatus.DONE) NoteStatus.TODO else n.status)
        }
        val stamped = r.copy(completedAt = when {
            !r.done -> null
            r.completedAt != null -> r.completedAt
            else -> System.currentTimeMillis()
        })
        d.copy(notes = notes, reminders = if (d.reminders.any { it.id == stamped.id }) d.reminders.map { if (it.id == stamped.id) stamped else it } else d.reminders + stamped)
    }

    /** Removes standalone tasks completed more than 24h ago. Note deadlines (noteId) are kept. */
    fun cleanupCompleted(now: Long = System.currentTimeMillis()) = update { sweepCompleted(it, now) }
    fun deleteReminder(id: String) = update { d ->
        val noteId = d.reminders.firstOrNull { it.id == id }?.noteId
        d.copy(reminders = d.reminders.filterNot { it.id == id }, notes = d.notes.map { if (it.id == noteId) it.copy(dueAt = null) else it })
    }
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

    /** Saves a note and keeps its due-date reminder (id "note:<id>") in step, so deadlines alert and show in the calendar. */
    fun upsertNote(n: Note) = update { d ->
        val note = n.copy(updated = System.currentTimeMillis())
        val notes = if (d.notes.any { it.id == n.id }) d.notes.map { if (it.id == n.id) note else it } else listOf(note) + d.notes
        d.copy(notes = notes, reminders = withNoteReminder(d.reminders, note))
    }
    fun deleteNote(id: String) = update { d ->
        d.copy(notes = d.notes.filterNot { it.id == id }, reminders = d.reminders.filterNot { it.noteId == id })
    }
    fun upsertProject(p: Project) = update { d ->
        d.copy(projects = if (d.projects.any { it.id == p.id }) d.projects.map { if (it.id == p.id) p else it } else d.projects + p)
    }
    fun deleteProject(id: String) = update { d ->
        d.copy(projects = d.projects.filterNot { it.id == id }, notes = d.notes.map { if (it.projectId == id) it.copy(projectId = null) else it })
    }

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

internal fun withNoteReminder(list: List<Reminder>, n: Note): List<Reminder> {
    val rid = "note:${n.id}"
    val others = list.filterNot { it.id == rid }
    if (n.dueAt == null) return others
    val old = list.firstOrNull { it.id == rid }
    val r = (old ?: Reminder(rid, n.title, at = n.dueAt)).copy(
        title = n.title.ifBlank { "Note due" }, at = n.dueAt, offsets = n.warnBefore, color = n.color, noteId = n.id,
        done = n.status == NoteStatus.DONE, snoozeUntil = if (old?.at == n.dueAt) old.snoozeUntil else null,
    )
    return others + r
}

/** Drops non-repeating standalone tasks completed 24h+ ago; keeps repeats, open tasks and note deadlines. */
internal fun sweepCompleted(d: VaultData, now: Long): VaultData {
    val keep = d.reminders.filterNot { it.repeat == Repeat.NONE && it.noteId == null && it.done && it.completedAt != null && now - it.completedAt >= 86_400_000L }
    return if (keep.size == d.reminders.size) d else d.copy(reminders = keep)
}
