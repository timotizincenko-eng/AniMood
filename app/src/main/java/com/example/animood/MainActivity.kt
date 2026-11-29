package com.example.animood

import android.os.Bundle
import android.content.Intent
import android.net.Uri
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

private val Background = Color(0xFF0A0A10)
private val CardSurface = Color(0xFF171722)
private val Muted = Color(0xFFA09DAC)
private val Accent = Color(0xFFAA78FF)
private val Pink = Color(0xFFFF6D9C)

private data class Anime(
    val id: Int,
    val title: String,
    val coverUrl: String?,
    val description: String,
    val year: Int?,
    val episodes: Int?,
    val score: Int?,
    val trailerUrl: String?
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            AniMoodApp()
        }
    }
}

@Composable
private fun AniMoodApp() {
    var animeList by remember { mutableStateOf<List<Anime>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf(false) }
    var retry by remember { mutableStateOf(0) }
    var searchText by remember { mutableStateOf("") }

    LaunchedEffect(retry, searchText) {
        loading = true
        error = false
        if (searchText.isNotBlank()) delay(400)

        try {
            animeList = loadPopularAnime(searchText.trim())
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            animeList = emptyList()
            error = true
        } finally {
            loading = false
        }
    }

    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = Accent,
            secondary = Pink,
            background = Background,
            surface = CardSurface
        )
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = Background
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 18.dp)
            ) {
                Spacer(Modifier.height(18.dp))
                AppHeader()
                Spacer(Modifier.height(24.dp))

                Text(
                    text = "Популярное аниме",
                    color = Color.White,
                    fontSize = 25.sp,
                    fontWeight = FontWeight.Bold
                )

                Spacer(Modifier.height(5.dp))

                Text(
                    text = "Выбери историю для следующего вечера",
                    color = Muted,
                    fontSize = 14.sp
                )

                OutlinedTextField(
                    value = searchText,
                    onValueChange = { searchText = it },
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = { Text("Поиск аниме…") },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White,
                        cursorColor = Accent,
                        focusedContainerColor = CardSurface,
                        unfocusedContainerColor = CardSurface,
                        focusedBorderColor = Accent,
                        unfocusedBorderColor = Color.Transparent
                    )
                )
                Spacer(Modifier.height(12.dp))

                when {
                    loading -> {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                CircularProgressIndicator(color = Accent)
                                Text("Загружаем каталог…", color = Muted)
                            }
                        }
                    }

                    error -> {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Text(
                                text = "Не удалось загрузить каталог. Проверь интернет.",
                                color = Muted
                            )
                            Spacer(Modifier.height(12.dp))
                            Button(
                                onClick = { retry++ },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Accent
                                )
                            ) {
                                Text("Попробовать ещё раз")
                            }
                        }
                    }

                    animeList.isEmpty() -> {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("Каталог пока пуст.", color = Muted)
                        }
                    }

                    else -> {
                        LazyColumn(
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(bottom = 14.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(
                                items = animeList,
                                key = { anime -> anime.id }
                            ) { anime ->
                                AnimeCard(anime)
                            }
                        }
                    }
                }

                Text(
                    text = "Информация предоставляется AniList · видео в приложении нет",
                    modifier = Modifier.padding(vertical = 10.dp),
                    color = Muted,
                    fontSize = 11.sp
                )
            }
        }
    }
}

@Composable
private fun AppHeader() {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(RoundedCornerShape(15.dp))
                .background(
                    Brush.linearGradient(listOf(Accent, Pink))
                ),
            contentAlignment = Alignment.Center
        ) {
            Text("✦", color = Color.White, fontSize = 24.sp)
        }

        Spacer(Modifier.width(11.dp))

        Column {
            Text(
                text = "AniMood",
                color = Color.White,
                fontSize = 21.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "КАТАЛОГ АНИМЕ",
                color = Muted,
                fontSize = 9.sp,
                letterSpacing = 1.3.sp
            )
        }
    }
}

@Composable
private fun AnimeCard(anime: Anime) {
    val context = androidx.compose.ui.platform.LocalContext.current
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = CardSurface)
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.Top
        ) {
            Box(
                modifier = Modifier
                    .width(92.dp)
                    .height(132.dp)
                    .clip(RoundedCornerShape(13.dp))
                    .background(
                        Brush.linearGradient(
                            listOf(Color(0xFF49346F), Color(0xFF252536))
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                if (anime.coverUrl != null) {
                    AsyncImage(
                        model = anime.coverUrl,
                        contentDescription = anime.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Text("✦", color = Accent, fontSize = 28.sp)
                }
            }

            Spacer(Modifier.width(13.dp))

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                Text(
                    text = anime.title,
                    color = Color.White,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                Text(
                    text = anime.meta(),
                    color = Accent,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium
                )

                Text(
                    text = anime.description.ifBlank {
                        "Описание пока не добавлено."
                    },
                    color = Muted,
                    fontSize = 12.sp,
                    lineHeight = 17.sp,
                    maxLines = 4,
                    overflow = TextOverflow.Ellipsis
                )

                if (anime.trailerUrl != null) {
                    OutlinedButton(
                        onClick = {
                            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(anime.trailerUrl))
                            context.startActivity(intent)
                        },
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                    ) {
                        Text("Смотреть трейлер")
                    }
                }
            }
        }
    }
}

private suspend fun loadPopularAnime(search: String): List<Anime> =
    withContext(Dispatchers.IO) {
        val connection =
            URL("https://graphql.anilist.co").openConnection() as HttpURLConnection

        connection.requestMethod = "POST"
        connection.connectTimeout = 15_000
        connection.readTimeout = 20_000
        connection.doOutput = true
        connection.setRequestProperty("Content-Type", "application/json")
        connection.setRequestProperty("Accept", "application/json")

        try {
            val body = JSONObject()
                .put("query", ANILIST_QUERY)
                .toString()

            connection.outputStream.use { output ->
                output.write(body.toByteArray(Charsets.UTF_8))
            }

            val status = connection.responseCode
            val stream = if (status in 200..299) {
                connection.inputStream
            } else {
                connection.errorStream
            }

            val responseText = stream
                ?.bufferedReader()
                ?.use { it.readText() }
                .orEmpty()

            if (status !in 200..299) {
                throw IOException("Ошибка сети: $status")
            }

            val root = JSONObject(responseText)
            val errors = root.optJSONArray("errors")

            if (errors != null && errors.length() > 0) {
                throw IOException("AniList вернул ошибку")
            }

            val media = root
                .getJSONObject("data")
                .getJSONObject("Page")
                .getJSONArray("media")

            val result = mutableListOf<Anime>()

            for (index in 0 until media.length()) {
                parseAnime(media.optJSONObject(index))?.let {
                    result.add(it)
                }
            }

            result
        } finally {
            connection.disconnect()
        }
    }

private const val ANILIST_QUERY = """
    query {
      Page(page: 1, perPage: 18) {
        media(type: ANIME, isAdult: false, sort: POPULARITY_DESC) {
          id
          title {
            userPreferred
            english
            romaji
          }
          coverImage {
            large
          }
          description(asHtml: false)
          episodes
          averageScore
          seasonYear
          trailer {
            id
            site
          }
        }
      }
    }
"""

private fun parseAnime(json: JSONObject?): Anime? {
    if (json == null) return null

    val id = json.optInt("id", -1)
    if (id <= 0) return null

    val titleObject = json.optJSONObject("title")
    val title = titleObject?.stringOrNull("userPreferred")
        ?: titleObject?.stringOrNull("english")
        ?: titleObject?.stringOrNull("romaji")
        ?: "Без названия"

    val coverUrl = json
        .optJSONObject("coverImage")
        ?.stringOrNull("large")

    val description = json.stringOrNull("description")
        .orEmpty()
        .replace(Regex("<[^>]*>"), " ")
        .replace(Regex("\\s+"), " ")
        .trim()

    return Anime(
        id = id,
        title = title,
        coverUrl = coverUrl,
        description = description,
        year = if (json.isNull("seasonYear")) {
            null
        } else {
            json.optInt("seasonYear").takeIf { it > 0 }
        },
        episodes = if (json.isNull("episodes")) {
            null
        } else {
            json.optInt("episodes").takeIf { it > 0 }
        },
        score = if (json.isNull("averageScore")) {
            null
        } else {
            json.optInt("averageScore").takeIf { it > 0 }
        },
        trailerUrl = json.optJSONObject("trailer")?.let { trailer ->
            val id = trailer.stringOrNull("id")
            val site = trailer.stringOrNull("site")
            when {
                id.isNullOrBlank() || site.isNullOrBlank() -> null
                site.equals("youtube", ignoreCase = true) ->
                    "https://www.youtube.com/watch?v=$id"
                site.equals("dailymotion", ignoreCase = true) ->
                    "https://www.dailymotion.com/video/$id"
                else -> null
            }
        }
    )
}

private fun JSONObject.stringOrNull(key: String): String? {
    if (isNull(key)) return null
    return optString(key).takeIf { it.isNotBlank() && it != "null" }
}

private fun Anime.meta(): String {
    return listOfNotNull(
        year?.toString(),
        episodes?.let { "$it серий" },
        score?.let { "★ $it" }
    ).joinToString(" · ").ifBlank { "Аниме" }
}