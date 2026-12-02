package com.example.animood

import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

private data class PlaylistItem(val number: Int, val label: String, val url: String)

/** A local playlist editor for direct streams supplied by the user or an authorized provider. */
@Composable
fun EpisodePlaylistPanel(onPlay: (String) -> Unit) {
    val playlist = remember { mutableStateListOf<PlaylistItem>() }
    var title by remember { mutableStateOf("") }
    var url by remember { mutableStateOf("") }
    var error by remember { mutableStateOf("") }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("Список серий", style = MaterialTheme.typography.titleLarge)
        Text(
            "Добавляй ссылки на видео, которыми разрешено пользоваться. MP4 и HLS поддерживаются плеером.",
            style = MaterialTheme.typography.bodySmall
        )
        OutlinedTextField(
            value = title,
            onValueChange = { title = it },
            label = { Text("Название серии (необязательно)") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true
        )
        OutlinedTextField(
            value = url,
            onValueChange = { url = it; error = "" },
            label = { Text("Прямая ссылка на видео") },
            modifier = Modifier.fillMaxWidth(),
            minLines = 2
        )
        if (error.isNotBlank()) Text(error, color = MaterialTheme.colorScheme.error)
        Button(
            onClick = {
                val parsed = Uri.parse(url.trim())
                if (parsed.scheme in listOf("http", "https") && !parsed.host.isNullOrBlank()) {
                    val number = (playlist.maxOfOrNull { it.number } ?: 0) + 1
                    playlist.add(
                        PlaylistItem(
                            number,
                            title.trim().ifBlank { "Серия $number" },
                            url.trim()
                        )
                    )
                    title = ""
                    url = ""
                    error = ""
                } else {
                    error = "Введите корректную ссылку http или https."
                }
            },
            modifier = Modifier.fillMaxWidth()
        ) { Text("Добавить серию") }

        if (playlist.isEmpty()) {
            Text("Плейлист пока пуст. Добавь ссылку для первой серии.", style = MaterialTheme.typography.bodySmall)
        } else {
            // The parent details screen is already vertically scrollable; do not nest LazyColumn here.
            playlist.forEach { item ->
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(item.label, style = MaterialTheme.typography.titleMedium)
                        Text("Серия ${item.number}", style = MaterialTheme.typography.bodySmall)
                    }
                    TextButton(onClick = { onPlay(item.url) }) { Text("▶ Смотреть") }
                    TextButton(onClick = { playlist.remove(item) }) { Text("Удалить") }
                }
            }
        }
    }
}
