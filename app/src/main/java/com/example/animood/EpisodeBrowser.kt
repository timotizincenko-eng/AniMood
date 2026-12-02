package com.example.animood

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

/** Metadata for an episode returned by an authorized provider or supplied by the user. */
data class AnimeEpisode(
    val id: String,
    val number: Int,
    val title: String,
    val playbackUri: String? = null
)

/** Provider boundary: implementations should use APIs/content sources they are authorized to access. */
interface EpisodeProvider {
    suspend fun episodesFor(animeId: String): List<AnimeEpisode>
}

/** Reusable episode selector; playback is handed to the existing player via the callback. */
@Composable
fun EpisodeBrowser(
    episodes: List<AnimeEpisode>,
    onEpisodeSelected: (AnimeEpisode) -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(modifier = modifier) {
        items(episodes, key = { it.id }) { episode ->
            Surface(
                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                color = MaterialTheme.colorScheme.surface
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth()
                        .clickable(enabled = episode.playbackUri != null) {
                            onEpisodeSelected(episode)
                        }.padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text("Серия ${episode.number}", style = MaterialTheme.typography.titleMedium)
                        Text(episode.title, style = MaterialTheme.typography.bodyMedium)
                    }
                    Text(
                        if (episode.playbackUri != null) "▶" else "Нет видео",
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }
    }
}
