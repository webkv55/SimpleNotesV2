package com.webkv.notebook

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.webkv.notebook.data.Note
import com.webkv.notebook.data.NoteDatabase
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import java.text.DateFormat
import java.util.Date

private val Ink = Color(0xFF202A35)
private val Muted = Color(0xFF7C8792)
private val Accent = Color(0xFF397C78)
private val Canvas = Color(0xFFF5F6F4)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { NoteBookApp() }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun NoteBookApp() {
    val context = androidx.compose.ui.platform.LocalContext.current
    val db = remember { NoteDatabase.get(context) }
    val dao = remember { db.notes() }
    val notes by dao.observeAll().collectAsStateWithLifecycle(emptyList())
    val notebooks by dao.observeNotebooks().collectAsStateWithLifecycle(emptyList())
    val scope = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }

    var query by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf("Все записи") }
    var editing by remember { mutableStateOf<Note?>(null) }
    var creating by remember { mutableStateOf(false) }
    var menu by remember { mutableStateOf(false) }

    val shown = notes.filter {
        (filter == "Все записи" || (filter == "Избранное" && it.favorite) || it.notebook == filter) &&
        (query.isBlank() || it.title.contains(query, true) ||
            it.body.contains(query, true) || it.tags.contains(query, true))
    }

    MaterialTheme(colorScheme = lightColorScheme(primary = Accent, background = Canvas)) {
        Scaffold(
            containerColor = Canvas,
            snackbarHost = { SnackbarHost(snackbar) },
            floatingActionButton = {
                FloatingActionButton(onClick = { creating = true; editing = null }, containerColor = Accent) {
                    Text("+", color = Color.White, fontSize = 28.sp)
                }
            },
            topBar = {
                TopAppBar(
                    title = { Text("NoteBook", color = Ink, fontWeight = FontWeight.Bold) },
                    actions = {
                        Box {
                            TextButton(onClick = { menu = true }) { Text("⋮", fontSize = 23.sp) }
                            DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                                DropdownMenuItem(
                                    text = { Text("Экспорт JSON") },
                                    onClick = {
                                        menu = false
                                        scope.launch {
                                            runCatching {
                                                val arr = JSONArray()
                                                dao.exportAll().forEach { n ->
                                                    arr.put(JSONObject().put("title", n.title)
                                                        .put("body", n.body).put("notebook", n.notebook)
                                                        .put("tags", n.tags).put("favorite", n.favorite)
                                                        .put("createdAt", n.createdAt).put("updatedAt", n.updatedAt))
                                                }
                                                val json = JSONObject().put("format", "webkv-notebook")
                                                    .put("version", 1).put("notes", arr).toString(2)
                                                val backupDir = java.io.File(context.cacheDir, "backups").apply { mkdirs() }
                                                val file = java.io.File(backupDir, "NoteBook-backup.json")
                                                file.writeText(json)
                                                val uri = androidx.core.content.FileProvider.getUriForFile(
                                                    context, "${context.packageName}.provider", file
                                                )
                                                val intent = android.content.Intent(android.content.Intent.ACTION_SEND)
                                                    .setType("application/json").putExtra(android.content.Intent.EXTRA_STREAM, uri)
                                                    .addFlags(android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                                context.startActivity(android.content.Intent.createChooser(intent, "Сохранить резервную копию"))
                                            }.onFailure { snackbar.showSnackbar("Ошибка экспорта: ${it.message}") }
                                        }
                                    }
                                )
                            }
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = Canvas)
                )
            }
        ) { padding ->
            Column(Modifier.fillMaxSize().padding(padding).padding(horizontal = 18.dp)) {
                Text("Ваши заметки", fontSize = 23.sp, fontWeight = FontWeight.SemiBold, color = Ink)
                Text("Всё важное — в одном месте", fontSize = 13.sp, color = Muted)
                Spacer(Modifier.height(14.dp))
                OutlinedTextField(
                    value = query, onValueChange = { query = it },
                    modifier = Modifier.fillMaxWidth(), singleLine = true,
                    placeholder = { Text("Поиск по заметкам и тегам…") },
                    shape = RoundedCornerShape(14.dp)
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    var expanded by remember { mutableStateOf(false) }
                    Box {
                        TextButton(onClick = { expanded = true }) { Text("$filter  ▾", color = Accent) }
                        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                            (listOf("Все записи", "Избранное") + notebooks).distinct().forEach { item ->
                                DropdownMenuItem(text = { Text(item) }, onClick = {
                                    filter = item; expanded = false
                                })
                            }
                        }
                    }
                    Spacer(Modifier.weight(1f))
                    Text("${shown.size} записей", color = Muted, fontSize = 12.sp)
                }
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                    contentPadding = PaddingValues(bottom = 90.dp)
                ) {
                    items(shown, key = { it.id }) { note ->
                        Column(
                            Modifier.fillMaxWidth().background(Color.White, RoundedCornerShape(11.dp))
                                .clickable { editing = note; creating = false }
                                .padding(horizontal = 14.dp, vertical = 13.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(note.title.ifBlank { "Без названия" }, color = Ink,
                                    fontSize = 16.sp, fontWeight = FontWeight.Medium,
                                    modifier = Modifier.weight(1f))
                                TextButton(onClick = {
                                    scope.launch { dao.update(note.copy(favorite = !note.favorite, updatedAt = System.currentTimeMillis())) }
                                }) { Text(if (note.favorite) "★" else "☆", color = Accent) }
                            }
                            if (note.body.isNotBlank()) Text(note.body.replace('\n', ' ').take(120),
                                color = Muted, fontSize = 13.sp, maxLines = 2)
                            Spacer(Modifier.height(5.dp))
                            Row {
                                Text(note.notebook, color = Accent, fontSize = 11.sp)
                                if (note.tags.isNotBlank()) Text(" · ${note.tags}", color = Muted, fontSize = 11.sp)
                                Spacer(Modifier.weight(1f))
                                Text(DateFormat.getDateInstance(DateFormat.MEDIUM).format(Date(note.updatedAt)),
                                    color = Muted, fontSize = 10.sp)
                            }
                        }
                    }
                    if (shown.isEmpty()) item {
                        Text("Пока нет заметок. Нажмите +, чтобы создать первую.",
                            color = Muted, modifier = Modifier.padding(24.dp))
                    }
                }
            }
        }
    }

    if (creating || editing != null) {
        NoteDialog(
            initial = editing,
            notebooks = notebooks,
            onClose = { creating = false; editing = null },
            onSave = { note ->
                scope.launch {
                    if (note.id == 0L) dao.insert(note)
                    else dao.update(note.copy(updatedAt = System.currentTimeMillis()))
                    creating = false; editing = null
                }
            },
            onDelete = { note ->
                scope.launch { dao.delete(note); creating = false; editing = null }
            }
        )
    }
}

@Composable
private fun NoteDialog(
    initial: Note?,
    notebooks: List<String>,
    onClose: () -> Unit,
    onSave: (Note) -> Unit,
    onDelete: (Note) -> Unit
) {
    var title by remember(initial?.id) { mutableStateOf(initial?.title.orEmpty()) }
    var body by remember(initial?.id) { mutableStateOf(initial?.body.orEmpty()) }
    var notebook by remember(initial?.id) { mutableStateOf(initial?.notebook ?: "Личное") }
    var tags by remember(initial?.id) { mutableStateOf(initial?.tags.orEmpty()) }
    var favorite by remember(initial?.id) { mutableStateOf(initial?.favorite ?: false) }
    var chooseNotebook by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onClose,
        title = { Text(if (initial == null) "Новая заметка" else "Редактирование") },
        text = {
            Column(Modifier.fillMaxWidth().heightIn(max = 520.dp)) {
                OutlinedTextField(title, { title = it }, label = { Text("Название") },
                    modifier = Modifier.fillMaxWidth(), singleLine = true)
                Box {
                    TextButton(onClick = { chooseNotebook = true }) { Text("Блокнот: $notebook ▾") }
                    DropdownMenu(expanded = chooseNotebook, onDismissRequest = { chooseNotebook = false }) {
                        (listOf("Личное", "Работа", "Идеи") + notebooks).distinct().forEach { name ->
                            DropdownMenuItem(text = { Text(name) }, onClick = {
                                notebook = name; chooseNotebook = false
                            })
                        }
                    }
                }
                OutlinedTextField(body, { body = it }, label = { Text("Текст заметки") },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 170.dp, max = 280.dp),
                    minLines = 6)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    TextButton(onClick = { body += "\n\n**жирный текст**" }) { Text("Жирный") }
                    TextButton(onClick = { body += "\n_курсив_" }) { Text("Курсив") }
                    TextButton(onClick = { body += "\n• " }) { Text("Список") }
                }
                OutlinedTextField(tags, { tags = it }, label = { Text("Теги через запятую") },
                    modifier = Modifier.fillMaxWidth(), singleLine = true)
                TextButton(onClick = { favorite = !favorite }) {
                    Text(if (favorite) "★ В избранном" else "☆ В избранное")
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val now = System.currentTimeMillis()
                onSave(Note(
                    id = initial?.id ?: 0L, title = title.trim(), body = body,
                    notebook = notebook, tags = tags.trim(), favorite = favorite,
                    createdAt = initial?.createdAt ?: now, updatedAt = now
                ))
            }) { Text("Сохранить") }
        },
        dismissButton = {
            Row {
                if (initial != null) TextButton(onClick = { onDelete(initial) }) {
                    Text("Удалить", color = Color(0xFFB3261E))
                }
                TextButton(onClick = onClose) { Text("Отмена") }
            }
        }
    )
}
