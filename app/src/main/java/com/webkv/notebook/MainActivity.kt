package com.webkv.notebook

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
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

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { NoteBookApp() }
    }
}

@Composable
fun NoteBookApp() {
    var query by remember { mutableStateOf("") }
    val notes = listOf(
        "Мои идеи" to "Идеи и планы на будущее",
        "Рабочие задачи" to "Список текущих задач и проектов",
        "Покупки" to "Список покупок на неделю",
        "Важные записи" to "Полезная информация и заметки",
        "Личное" to "Мысли, планы и напоминания"
    )
    val filtered = notes.filter { it.first.contains(query, true) || it.second.contains(query, true) }
    val ink = Color(0xFF202A35)
    val muted = Color(0xFF7C8792)
    val accent = Color(0xFF397C78)
    val canvas = Color(0xFFF5F6F4)
    MaterialTheme(colorScheme = lightColorScheme(primary = accent, background = canvas)) {
        Surface(modifier = Modifier.fillMaxSize(), color = canvas) {
            Column(modifier = Modifier.fillMaxSize().padding(horizontal = 20.dp, vertical = 18.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    Text("NoteBook", fontSize = 25.sp, fontWeight = FontWeight.Bold, color = ink)
                    Spacer(Modifier.weight(1f))
                    Text("•••", fontSize = 22.sp, color = muted)
                }
                Spacer(Modifier.height(24.dp))
                Text("Ваши заметки", fontSize = 22.sp, fontWeight = FontWeight.SemiBold, color = ink)
                Spacer(Modifier.height(5.dp))
                Text("Всё важное — в одном месте", fontSize = 13.sp, color = muted)
                Spacer(Modifier.height(20.dp))
                OutlinedTextField(value = query, onValueChange = { query = it }, modifier = Modifier.fillMaxWidth(), placeholder = { Text("Поиск заметок...") }, singleLine = true, shape = RoundedCornerShape(14.dp))
                Spacer(Modifier.height(18.dp))
                Text("ПОСЛЕДНИЕ ЗАПИСИ", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = muted, letterSpacing = 1.sp)
                Spacer(Modifier.height(8.dp))
                LazyColumn(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    items(filtered) { note ->
                        Column(modifier = Modifier.fillMaxWidth().background(Color.White, RoundedCornerShape(12.dp)).padding(horizontal = 15.dp, vertical = 14.dp)) {
                            Text(note.first, fontSize = 16.sp, fontWeight = FontWeight.Medium, color = ink)
                            Spacer(Modifier.height(4.dp))
                            Text(note.second, fontSize = 13.sp, color = muted)
                        }
                    }
                }
            }
        }
    }
}
