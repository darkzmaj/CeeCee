package app.cuki.ui.screens

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckBox
import androidx.compose.material.icons.rounded.CheckBoxOutlineBlank
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.cuki.data.CheckItem
import app.cuki.data.LogEntry
import app.cuki.data.Note
import app.cuki.data.NoteStatus
import app.cuki.data.Project
import app.cuki.data.Store
import app.cuki.ui.components.ColorDot
import app.cuki.ui.components.DateDialog
import app.cuki.ui.components.Dot
import app.cuki.ui.components.EmptyState
import app.cuki.ui.components.HeaderIcon
import app.cuki.ui.components.OffsetsPicker
import app.cuki.ui.components.Panel
import app.cuki.ui.components.Pill
import app.cuki.ui.components.RowDivider
import app.cuki.ui.components.SectionLabel
import app.cuki.ui.components.SettingRow
import app.cuki.ui.components.SoftButton
import app.cuki.ui.components.SwitchRow
import app.cuki.ui.components.TimeDialog
import app.cuki.ui.components.rememberNow
import app.cuki.ui.dayLabel
import app.cuki.ui.fmtTime
import app.cuki.ui.theme.LocalLook
import app.cuki.ui.theme.Palette
import app.cuki.ui.theme.color
import app.cuki.ui.untilText
import app.cuki.ui.use24h
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

private fun dueMs(n: Note) = n.dueAt?.let { LocalDateTime.parse(it).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli() }

@Composable
fun NotesScreen(onSettings: () -> Unit) {
    val d by Store.state.collectAsState()
    val look = LocalLook.current
    val overlay = LocalOverlay.current
    val now = rememberNow(60_000)
    var project by rememberSaveable { mutableStateOf<String?>(null) }
    var status by rememberSaveable { mutableStateOf<NoteStatus?>(null) }
    var query by rememberSaveable { mutableStateOf<String?>(null) }
    var editProject by remember { mutableStateOf<Project?>(null) }
    fun open(n: Note) { overlay.value = { NoteEditor(n) { overlay.value = null } } }

    val shown = d.notes
        .filter { project == null || it.projectId == project }
        .filter { status == null || it.status == status }
        .filter { q -> query.isNullOrBlank() || listOf(q.title, q.body).any { it.contains(query!!.trim(), true) } || q.checklist.any { it.text.contains(query!!.trim(), true) } }
        .sortedWith(compareBy({ !it.pinned }, { it.status == NoteStatus.DONE }, { dueMs(it) ?: Long.MAX_VALUE }, { -it.updated }))

    Column(Modifier.fillMaxSize()) {
        PageHeader("Notes", onSettings) {
            HeaderIcon(Icons.Rounded.Search, "Search") { query = if (query == null) "" else null }
            HeaderIcon(Icons.Rounded.Add, "New note") { open(Note(id = "", projectId = project, status = status ?: NoteStatus.TODO)) }
        }
        if (query != null) OutlinedTextField(
            query!!, { query = it }, placeholder = { Text("Search notes") }, singleLine = true,
            leadingIcon = { Icon(Icons.Rounded.Search, null) },
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp), shape = RoundedCornerShape(26.dp),
            colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = look.accent, cursorColor = look.accent),
        )
        LazyRow(contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            item { Pill("All projects", project == null) { project = null } }
            items(d.projects, key = { it.id }) { p ->
                ProjectPill(p, project == p.id, { project = if (project == p.id) null else p.id }) { editProject = p }
            }
            item { Pill("Project", false, icon = Icons.Rounded.Add) { editProject = Project("", "", Palette[d.projects.size % Palette.size]) } }
        }
        LazyRow(contentPadding = PaddingValues(horizontal = 16.dp, vertical = 2.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            item { Pill("All", status == null) { status = null } }
            items(NoteStatus.entries) { s ->
                val count = d.notes.count { it.status == s && (project == null || it.projectId == project) }
                Pill("${s.label} $count", status == s) { status = if (status == s) null else s }
            }
        }
        LazyColumn(Modifier.weight(1f), contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 8.dp, bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            if (shown.isEmpty()) item { EmptyState(Icons.Rounded.EditNote, "No notes here", "Tap + to write one") }
            items(shown, key = { it.id }) { n ->
                Box(Modifier.animateItem()) { NoteCard(n, d.projects.firstOrNull { it.id == n.projectId }, now) { open(n) } }
            }
        }
    }
    editProject?.let { p -> ProjectDialog(p) { editProject = null; if (project != null && Store.now.projects.none { it.id == project }) project = null } }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ProjectPill(p: Project, selected: Boolean, onClick: () -> Unit, onLong: () -> Unit) {
    val look = LocalLook.current
    val c = p.color.color()
    Row(
        Modifier.clip(RoundedCornerShape(50)).combinedClickable(onClick = onClick, onLongClick = onLong)
            .background(if (selected) c.copy(alpha = 0.18f) else Color.Transparent)
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Dot(c, 9.dp); Spacer(Modifier.width(8.dp))
        Text(p.name, style = MaterialTheme.typography.labelLarge, color = if (selected) MaterialTheme.colorScheme.onSurface else look.muted)
    }
}

@Composable
private fun NoteCard(n: Note, project: Project?, now: Long, onClick: () -> Unit) {
    val look = LocalLook.current
    val done = n.status == NoteStatus.DONE
    Panel(padding = 18.dp, onClick = onClick) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Dot(n.color.color())
            Spacer(Modifier.width(10.dp))
            Text(
                n.title.ifBlank { n.body.lineSequence().firstOrNull()?.take(60) ?: "Untitled" }.ifBlank { "Untitled" },
                style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f),
                textDecoration = if (done) TextDecoration.LineThrough else null,
            )
            if (n.pinned) Icon(Icons.Rounded.PushPin, "Pinned", tint = look.muted, modifier = Modifier.size(16.dp))
        }
        val preview = n.body.takeIf { n.title.isNotBlank() }?.trim().orEmpty()
        if (preview.isNotEmpty()) Text(preview, style = MaterialTheme.typography.bodyMedium, color = look.muted, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 4.dp))
        val meta = listOfNotNull(
            project?.name,
            n.status.label,
            n.checklist.takeIf { it.isNotEmpty() }?.let { "${it.count { c -> c.done }}/${it.size} done" },
            n.log.takeIf { it.isNotEmpty() }?.let { "${it.size} message${if (it.size == 1) "" else "s"}" },
        )
        Row(Modifier.padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(meta.joinToString(" · "), style = MaterialTheme.typography.bodySmall, color = look.muted, modifier = Modifier.weight(1f), maxLines = 1)
            dueMs(n)?.let { ms ->
                val overdue = ms < now && !done
                Text(if (overdue) "Overdue" else "Due " + untilText(ms - now), style = MaterialTheme.typography.labelMedium,
                    color = if (overdue) MaterialTheme.colorScheme.error else look.accent)
            }
        }
    }
}

@Composable
private fun ProjectDialog(p: Project, onClose: () -> Unit) {
    var name by remember { mutableStateOf(p.name) }
    var color by remember { mutableStateOf(p.color) }
    val isNew = p.id.isEmpty()
    AlertDialog(
        onDismissRequest = onClose,
        title = { Text(if (isNew) "New project" else "Edit project") },
        text = {
            Column {
                OutlinedTextField(name, { name = it }, label = { Text("Name") }, singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences))
                Spacer(Modifier.height(14.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) { items(Palette) { c -> ColorDot(c.color(), color == c, 30.dp) { color = c } } }
                if (!isNew) TextButton({ Store.deleteProject(p.id); onClose() }, Modifier.padding(top = 8.dp)) {
                    Text("Delete project (notes are kept)", color = MaterialTheme.colorScheme.error)
                }
            }
        },
        confirmButton = {
            TextButton({ Store.upsertProject(p.copy(id = p.id.ifEmpty { Store.newId() }, name = name.trim(), color = color)); onClose() }, enabled = name.isNotBlank()) { Text("Save") }
        },
        dismissButton = { TextButton(onClose) { Text("Cancel") } },
    )
}

/** Full-screen note editor. Saves when you leave it; a brand-new empty note is discarded. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun NoteEditor(initial: Note, onClose: () -> Unit) {
    val d by Store.state.collectAsState()
    val look = LocalLook.current
    val h24 = use24h()
    var n by remember { mutableStateOf(initial) }
    var pickDate by remember { mutableStateOf(false) }
    var pickTime by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf("") }
    val isNew = initial.id.isEmpty()
    val empty = n.title.isBlank() && n.body.isBlank() && n.checklist.isEmpty() && n.log.isEmpty()
    fun leave() {
        if (!(isNew && empty) && n != initial) Store.upsertNote(n.copy(id = n.id.ifEmpty { Store.newId() }))
        onClose()
    }
    val bare = OutlinedTextFieldDefaults.colors(focusedBorderColor = Color.Transparent, unfocusedBorderColor = Color.Transparent, cursorColor = look.accent)

    FullPage(if (isNew) "New note" else "Note", ::leave, actions = {
        IconButton({ n = n.copy(pinned = !n.pinned) }) { Icon(Icons.Rounded.PushPin, if (n.pinned) "Unpin" else "Pin", tint = if (n.pinned) look.accent else look.muted) }
        if (!isNew) IconButton({ confirmDelete = true }) { Icon(Icons.Rounded.DeleteOutline, "Delete note") }
    }) {
        item {
            OutlinedTextField(
                n.title, { n = n.copy(title = it) }, placeholder = { Text("Title", style = MaterialTheme.typography.headlineSmall) },
                textStyle = MaterialTheme.typography.headlineSmall, singleLine = true, colors = bare, modifier = Modifier.fillMaxWidth(),
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
            )
            OutlinedTextField(
                n.body, { n = n.copy(body = it) }, placeholder = { Text("Write something…") }, minLines = 4, colors = bare, modifier = Modifier.fillMaxWidth(),
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
            )
        }
        item {
            SectionLabel("Status")
            FlowRow(Modifier.padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                NoteStatus.entries.forEach { s -> Pill(s.label, n.status == s) { n = n.copy(status = s) } }
            }
            SectionLabel("Project")
            FlowRow(Modifier.padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Pill("None", n.projectId == null) { n = n.copy(projectId = null) }
                d.projects.forEach { p -> Pill(p.name, n.projectId == p.id, color = p.color.color()) { n = n.copy(projectId = p.id, color = p.color) } }
            }
            SectionLabel("Colour")
            LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                items(Palette) { c -> ColorDot(c.color(), n.color == c, 30.dp) { n = n.copy(color = c) } }
            }
        }
        item {
            SectionLabel("Checklist")
            Panel {
                n.checklist.forEachIndexed { i, ci ->
                    if (i > 0) RowDivider()
                    Row(Modifier.fillMaxWidth().padding(start = 8.dp, end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                        IconButton({ n = n.copy(checklist = n.checklist.map { if (it.id == ci.id) it.copy(done = !it.done) else it }) }) {
                            Icon(if (ci.done) Icons.Rounded.CheckBox else Icons.Rounded.CheckBoxOutlineBlank, if (ci.done) "Done" else "Not done", tint = if (ci.done) look.accent else look.muted)
                        }
                        OutlinedTextField(
                            ci.text, { t -> n = n.copy(checklist = n.checklist.map { if (it.id == ci.id) it.copy(text = t) else it }) },
                            Modifier.weight(1f), colors = bare, singleLine = true, placeholder = { Text("Item") },
                            textStyle = MaterialTheme.typography.bodyLarge.copy(textDecoration = if (ci.done) TextDecoration.LineThrough else null),
                        )
                        IconButton({ n = n.copy(checklist = n.checklist.filterNot { it.id == ci.id }) }) { Icon(Icons.Rounded.Close, "Remove item", tint = look.muted) }
                    }
                }
                if (n.checklist.isNotEmpty()) RowDivider()
                SettingRow("Add item", icon = null, onClick = { n = n.copy(checklist = n.checklist + CheckItem(Store.newId(), "")) }) {
                    Icon(Icons.Rounded.Add, null, tint = look.accent)
                }
            }
        }
        item {
            SectionLabel("Due date & warnings")
            Panel {
                val due = n.dueAt?.let(LocalDateTime::parse)
                SwitchRow("Due date", due?.let { dayLabel(it.toLocalDate()) + " " + fmtTime(it, h24) } ?: "Off", due != null) { on ->
                    n = n.copy(dueAt = if (on) LocalDate.now().plusDays(1).atTime(9, 0).toString() else null)
                }
                if (due != null) {
                    RowDivider()
                    SettingRow("Date", dayLabel(due.toLocalDate()), onClick = { pickDate = true })
                    RowDivider()
                    SettingRow("Time", fmtTime(due, h24), onClick = { pickTime = true })
                    RowDivider()
                    Text("Warn me", style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(start = 20.dp, top = 14.dp))
                    OffsetsPicker(n.warnBefore) { n = n.copy(warnBefore = it) }
                }
            }
        }
        item {
            SectionLabel("Log")
            Panel(padding = 14.dp) {
                if (n.log.isEmpty()) Text("Jot quick updates here, like a chat with yourself.", style = MaterialTheme.typography.bodyMedium, color = look.muted, modifier = Modifier.padding(6.dp))
                n.log.forEach { e ->
                    Column(Modifier.fillMaxWidth().padding(vertical = 4.dp), horizontalAlignment = Alignment.End) {
                        Box(Modifier.widthIn(max = 300.dp).clip(RoundedCornerShape(18.dp, 18.dp, 4.dp, 18.dp)).background(look.accent).padding(horizontal = 14.dp, vertical = 10.dp)) {
                            Text(e.text, color = look.onAccent, style = MaterialTheme.typography.bodyLarge)
                        }
                        val at = LocalDateTime.ofInstant(Instant.ofEpochMilli(e.at), ZoneId.systemDefault())
                        Text(dayLabel(at.toLocalDate()) + " " + fmtTime(at, h24), style = MaterialTheme.typography.labelSmall, color = look.muted, modifier = Modifier.padding(top = 2.dp, end = 4.dp))
                    }
                }
                Row(Modifier.fillMaxWidth().padding(top = 6.dp).imePadding(), verticalAlignment = Alignment.CenterVertically) {
                    fun send() { if (message.isNotBlank()) { n = n.copy(log = n.log + LogEntry(System.currentTimeMillis(), message.trim())); message = "" } }
                    OutlinedTextField(
                        message, { message = it }, Modifier.weight(1f), placeholder = { Text("Add an update") }, shape = RoundedCornerShape(24.dp),
                        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = look.accent, cursorColor = look.accent),
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Send),
                        keyboardActions = KeyboardActions(onSend = { send() }),
                    )
                    IconButton(::send, enabled = message.isNotBlank()) { Icon(Icons.AutoMirrored.Rounded.Send, "Send", tint = if (message.isNotBlank()) look.accent else look.muted) }
                }
            }
        }
        item {
            Box(Modifier.fillMaxWidth().padding(top = 18.dp), contentAlignment = Alignment.Center) {
                SoftButton("Done", Modifier.width(200.dp), color = look.accent) { leave() }
            }
        }
    }
    val due = n.dueAt?.let(LocalDateTime::parse)
    if (pickDate && due != null) DateDialog(due.toLocalDate(), { pickDate = false }) { n = n.copy(dueAt = due.with(it).toString()) }
    if (pickTime && due != null) TimeDialog(due.toLocalTime(), h24, "Due time", { pickTime = false }) { n = n.copy(dueAt = due.with(it).toString()) }
    if (confirmDelete) AlertDialog(
        onDismissRequest = { confirmDelete = false },
        title = { Text("Delete this note?") },
        confirmButton = { TextButton({ Store.deleteNote(n.id); confirmDelete = false; onClose() }) { Text("Delete", color = MaterialTheme.colorScheme.error) } },
        dismissButton = { TextButton({ confirmDelete = false }) { Text("Cancel") } },
    )
}

