package com.example.animood

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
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
    val score: Int?
)

private data class StreamingEpisode(
    val title: String,
    val site: String,
    val url: String,
    val thumbnail: String?
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { AniMoodApp() }
    }
}

@Composable
private fun AniMoodApp() {
    var animeList by remember { mutableStateOf<List<Anime>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf(false) }
    var retry by remember { mutableIntStateOf(0) }
    var searchText by remember { mutableStateOf("") }
    var selectedAnime by remember { mutableStateOf<Anime?>(null) }
    var playingUrl by remember { mutableStateOf<String?>(null) }
    var embeddedPlayer by remember { mutableStateOf<Pair<Uri, String>?>(null) }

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
        Surface(Modifier.fillMaxSize(), color = Background) {
            when {
                embeddedPlayer != null -> EmbeddedProviderPlayer(
                    playerUri = embeddedPlayer!!.first,
                    providerName = embeddedPlayer!!.second,
                    onBack = { embeddedPlayer = null }
                )
                playingUrl != null -> VideoPlayerScreen(
                    url = playingUrl!!,
                    title = selectedAnime?.title ?: "Видео",
                    onBack = { playingUrl = null }
                )
                selectedAnime != null -> AnimeDetailsScreen(
                    anime = selectedAnime!!,
                    onBack = { selectedAnime = null },
                    onPlay = { playingUrl = it },
                    onPlayEmbedded = { uri, provider -> embeddedPlayer = uri to provider }
                )
                else -> CatalogScreen(
                    animeList = animeList,
                    loading = loading,
                    error = error,
                    searchText = searchText,
                    onSearchChange = { searchText = it },
                    onRetry = { retry++ },
                    onAnimeClick = { selectedAnime = it }
                )
            }
        }
    }
}

@Composable
private fun CatalogScreen(
    animeList: List<Anime>,
    loading: Boolean,
    error: Boolean,
    searchText: String,
    onSearchChange: (String) -> Unit,
    onRetry: () -> Unit,
    onAnimeClick: (Anime) -> Unit
) {
    Column(
        modifier = Modifier.fillMaxSize().padding(horizontal = 18.dp)
    ) {
        Spacer(Modifier.height(18.dp))
        AppHeader()
        Spacer(Modifier.height(24.dp))
        Text("Популярное аниме", color = Color.White, fontSize = 25.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(5.dp))
        Text("Выбери историю для следующего вечера", color = Muted, fontSize = 14.sp)
        Spacer(Modifier.height(12.dp))
        OutlinedTextField(
            value = searchText,
            onValueChange = onSearchChange,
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
            loading -> Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    CircularProgressIndicator(color = Accent)
                    Text("Загружаем каталог…", color = Muted)
                }
            }
            error -> Column(
                Modifier.fillMaxWidth().weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text("Не удалось загрузить каталог. Проверь интернет.", color = Muted)
                Spacer(Modifier.height(12.dp))
                Button(onClick = onRetry, colors = ButtonDefaults.buttonColors(containerColor = Accent)) {
                    Text("Попробовать ещё раз")
                }
            }
            animeList.isEmpty() -> Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                Text("Каталог пока пуст.", color = Muted)
            }
            else -> LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(bottom = 14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(animeList, key = { it.id }) { anime ->
                    AnimeCard(anime = anime, onClick = { onAnimeClick(anime) })
                }
            }
        }
        Text(
            "Каталог AniList · открой карточку, чтобы запустить видео по ссылке",
            Modifier.padding(vertical = 10.dp),
            color = Muted,
            fontSize = 11.sp
        )
    }
}

@Composable
private fun AppHeader() {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier.size(44.dp).clip(RoundedCornerShape(15.dp))
                .background(Brush.linearGradient(listOf(Accent, Pink))),
            contentAlignment = Alignment.Center
        ) { Text("✦", color = Color.White, fontSize = 24.sp) }
        Spacer(Modifier.width(11.dp))
        Column {
            Text("AniMood", color = Color.White, fontSize = 21.sp, fontWeight = FontWeight.Bold)
            Text("КАТАЛОГ АНИМЕ", color = Muted, fontSize = 9.sp, letterSpacing = 1.3.sp)
        }
    }
}

@Composable
private fun AnimeCard(anime: Anime, onClick: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = CardSurface)
    ) {
        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.Top) {
            Poster(anime, Modifier.width(92.dp).height(132.dp))
            Spacer(Modifier.width(13.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                Text(anime.title, color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Text(anime.meta(), color = Accent, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                Text(anime.description.ifBlank { "Описание пока не добавлено." }, color = Muted, fontSize = 12.sp, lineHeight = 17.sp, maxLines = 4, overflow = TextOverflow.Ellipsis)
                Text("Открыть →", color = Pink, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
private fun Poster(anime: Anime, modifier: Modifier = Modifier) {
    Box(
        modifier.clip(RoundedCornerShape(13.dp))
            .background(Brush.linearGradient(listOf(Color(0xFF49346F), Color(0xFF252536)))),
        contentAlignment = Alignment.Center
    ) {
        if (anime.coverUrl != null) {
            AsyncImage(model = anime.coverUrl, contentDescription = anime.title, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
        } else {
            Text("✦", color = Accent, fontSize = 28.sp)
        }
    }
}

@Composable
private fun AnimeDetailsScreen(
    anime: Anime,
    onBack: () -> Unit,
    onPlay: (String) -> Unit,
    onPlayEmbedded: (Uri, String) -> Unit
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    var streamingEpisodes by remember(anime.id) { mutableStateOf<List<StreamingEpisode>>(emptyList()) }
    var streamingLoading by remember(anime.id) { mutableStateOf(true) }
    var streamingError by remember(anime.id) { mutableStateOf(false) }

    LaunchedEffect(anime.id) {
        streamingLoading = true
        streamingError = false
        try {
            streamingEpisodes = loadAniListStreamingEpisodes(anime.id)
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            streamingError = true
            streamingEpisodes = emptyList()
        } finally {
            streamingLoading = false
        }
    }

    Column(Modifier.fillMaxSize().padding(18.dp).verticalScroll(rememberScrollState())) {
        TextButton(onClick = onBack) { Text("← Назад в каталог", color = Accent) }
        Row(verticalAlignment = Alignment.Top) {
            Poster(anime, Modifier.width(112.dp).height(158.dp))
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(anime.title, color = Color.White, fontSize = 21.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(8.dp))
                Text(anime.meta(), color = Accent, fontSize = 13.sp)
                Spacer(Modifier.height(8.dp))
                Text(anime.description.ifBlank { "Описание пока не добавлено." }, color = Muted, fontSize = 12.sp, maxLines = 7, overflow = TextOverflow.Ellipsis)
            }
        }
        Spacer(Modifier.height(24.dp))
        Text("Где посмотреть", color = Color.White, fontSize = 21.sp, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(8.dp))
        when {
            streamingLoading -> Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 18.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                CircularProgressIndicator(color = Accent, modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                Text("Ищем ссылки на просмотр…", color = Muted)
            }
            streamingError -> Text(
                "Не удалось получить ссылки от AniList. Проверь интернет и открой карточку ещё раз.",
                color = Muted,
                fontSize = 13.sp
            )
            streamingEpisodes.isEmpty() -> Text(
                "AniList пока не содержит ссылок на просмотр этого аниме. Для этого тайтла внешние ссылки не опубликованы.",
                color = Muted,
                fontSize = 13.sp
            )
            else -> streamingEpisodes.forEach { episode ->
                Card(
                    modifier = Modifier.fillMaxWidth().clickable {
                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(episode.url)))
                    },
                    colors = CardDefaults.cardColors(containerColor = CardSurface),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(episode.title.ifBlank { "Смотреть на ${episode.site}" }, color = Color.White, fontWeight = FontWeight.Medium)
                            Text(episode.site, color = Accent, fontSize = 12.sp)
                        }
                        Text("Открыть ↗", color = Pink, fontSize = 12.sp)
                    }
                }
            }
        }
        Spacer(Modifier.height(18.dp))
        Text("Своя ссылка на видео", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(8.dp))
        EpisodePlaylistPanel(onPlay = onPlay)
        Spacer(Modifier.height(14.dp))
        OutlinedButton(
            onClick = {
                val subject = Uri.encode("AniMood — запрос партнёрского доступа к API")
                val body = Uri.encode(
                    "Здравствуйте!\n\n" +
                        "Разрабатываю Android-приложение AniMood и изучаю возможность официальной интеграции с AniVibe. " +
                        "Подскажите, пожалуйста, разрешено ли использовать ваш Partner API и встроенный плеер " +
                        "в стороннем Android-приложении?\n\n" +
                        "Также прошу уточнить условия использования, требования к атрибуции, ограничения и " +
                        "необходимость отдельного согласования прав на видеоматериалы.\n\n" +
                        "До получения подтверждения интеграция не будет включать воспроизведение материалов.\n\n" +
                        "Спасибо!"
                )
                val emailIntent = Intent(
                    Intent.ACTION_SENDTO,
                    Uri.parse("mailto:admin@anivibe.pro?subject=$subject&body=$body")
                )
                context.startActivity(emailIntent)
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Запросить партнёрский доступ AniVibe")
        }
        Spacer(Modifier.height(8.dp))
        OutlinedButton(
            onClick = {
                val subject = Uri.encode("Запрос на официальную интеграцию AniMood")
                val body = Uri.encode(
                    "Здравствуйте!\n\n" +
                        "Я разрабатываю бесплатное Android-приложение AniMood с каталогом аниме. " +
                        "Хотелось бы узнать, есть ли у AnimeVost официальный API или разрешённый способ " +
                        "ссылаться на страницы аниме либо встраивать ваш плеер.\n\n" +
                        "Мы не планируем скачивать или хранить видео на своих серверах, копировать материалы " +
                        "или брать плату за доступ. Готовы соблюдать ваши правила и условия.\n\n" +
                        "Подскажите, возможно ли такое сотрудничество и какие требования нужно выполнить?\n\n" +
                        "Спасибо!"
                )
                val emailIntent = Intent(
                    Intent.ACTION_SENDTO,
                    Uri.parse("mailto:staswebseo@mail.ru?subject=$subject&body=$body")
                )
                context.startActivity(emailIntent)
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Запросить разрешение AnimeVost")
        }

    }
}

@Composable
private fun VideoPlayerScreen(url: String, title: String, onBack: () -> Unit) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val player = remember(url) {
        ExoPlayer.Builder(context).build().apply {
            setMediaItem(MediaItem.fromUri(url))
            prepare()
            playWhenReady = false
        }
    }
    DisposableEffect(player) {
        onDispose { player.release() }
    }

    Column(Modifier.fillMaxSize().padding(12.dp)) {
        TextButton(onClick = onBack) { Text("← Назад", color = Accent) }
        Text(title, color = Color.White, fontSize = 19.sp, fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis)
        Spacer(Modifier.height(12.dp))
        AndroidView(
            factory = { viewContext ->
                PlayerView(viewContext).apply {
                    this.player = player
                    useController = true
                    resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT
                }
            },
            update = { it.player = player },
            modifier = Modifier.fillMaxWidth().aspectRatio(16f / 9f)
        )
        Spacer(Modifier.height(12.dp))
        Text("Если видео не запускается, проверь, что ссылка ведёт прямо на MP4 или HLS-поток и доступна без авторизации.", color = Muted, fontSize = 12.sp)
    }
}

private suspend fun loadAniListStreamingEpisodes(animeId: Int): List<StreamingEpisode> = withContext(Dispatchers.IO) {
    val connection = URL("https://graphql.anilist.co").openConnection() as HttpURLConnection
    connection.requestMethod = "POST"
    connection.connectTimeout = 15_000
    connection.readTimeout = 20_000
    connection.doOutput = true
    connection.setRequestProperty("Content-Type", "application/json")
    connection.setRequestProperty("Accept", "application/json")
    try {
        val query = """
            query {
              Media(id: $animeId, type: ANIME) {
                streamingEpisodes {
                  title
                  thumbnail
                  url
                  site
                }
              }
            }
        """.trimIndent()
        val body = JSONObject().put("query", query).put(
            "variables", JSONObject().put("id", animeId)
        ).toString()
        connection.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
        val status = connection.responseCode
        val stream = if (status in 200..299) connection.inputStream else connection.errorStream
        val responseText = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
        if (status !in 200..299) throw IOException("AniList HTTP $status")
        val root = JSONObject(responseText)
        val errors = root.optJSONArray("errors")
        if (errors != null && errors.length() > 0) throw IOException("AniList streaming links query failed")
        val media = root.optJSONObject("data")?.optJSONObject("Media")
        val episodes = media?.optJSONArray("streamingEpisodes") ?: return@withContext emptyList()
        val result = mutableListOf<StreamingEpisode>()
        for (index in 0 until episodes.length()) {
            val item = episodes.optJSONObject(index) ?: continue
            val url = item.stringOrNull("url") ?: continue
            val uri = Uri.parse(url)
            if (!uri.scheme.equals("https", true) || uri.host.isNullOrBlank()) continue
            result.add(
                StreamingEpisode(
                    title = item.stringOrNull("title") ?: "Эпизод ${index + 1}",
                    site = item.stringOrNull("site") ?: "Внешний сервис",
                    url = url,
                    thumbnail = item.stringOrNull("thumbnail")
                )
            )
        }
        result
    } finally {
        connection.disconnect()
    }
}

private suspend fun loadPopularAnime(search: String): List<Anime> = withContext(Dispatchers.IO) {
    val connection = URL("https://graphql.anilist.co").openConnection() as HttpURLConnection
    connection.requestMethod = "POST"
    connection.connectTimeout = 15_000
    connection.readTimeout = 20_000
    connection.doOutput = true
    connection.setRequestProperty("Content-Type", "application/json")
    connection.setRequestProperty("Accept", "application/json")
    try {
        val body = JSONObject().put("query", ANILIST_QUERY).put(
            "variables", JSONObject().put("search", search.ifBlank { JSONObject.NULL })
        ).toString()
        connection.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
        val status = connection.responseCode
        val stream = if (status in 200..299) connection.inputStream else connection.errorStream
        val responseText = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
        if (status !in 200..299) throw IOException("Ошибка сети: $status")
        val root = JSONObject(responseText)
        val errors = root.optJSONArray("errors")
        if (errors != null && errors.length() > 0) throw IOException("AniList вернул ошибку")
        val media = root.getJSONObject("data").getJSONObject("Page").getJSONArray("media")
        val result = mutableListOf<Anime>()
        for (index in 0 until media.length()) parseAnime(media.optJSONObject(index))?.let { result.add(it) }
        result
    } finally {
        connection.disconnect()
    }
}

private const val ANILIST_QUERY = """
    query (${'$'}search: String) {
      Page(page: 1, perPage: 18) {
        media(type: ANIME, search: ${'$'}search, isAdult: false, sort: POPULARITY_DESC) {
          id
          title { userPreferred english romaji }
          coverImage { large }
          description(asHtml: false)
          episodes
          averageScore
          seasonYear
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
    val coverUrl = json.optJSONObject("coverImage")?.stringOrNull("large")
    val description = json.stringOrNull("description").orEmpty()
        .replace(Regex("<[^>]*>"), " ").replace(Regex("\\s+"), " ").trim()
    return Anime(
        id = id, title = title, coverUrl = coverUrl, description = description,
        year = if (json.isNull("seasonYear")) null else json.optInt("seasonYear").takeIf { it > 0 },
        episodes = if (json.isNull("episodes")) null else json.optInt("episodes").takeIf { it > 0 },
        score = if (json.isNull("averageScore")) null else json.optInt("averageScore").takeIf { it > 0 }
    )
}

private fun JSONObject.stringOrNull(key: String): String? {
    if (isNull(key)) return null
    return optString(key).takeIf { it.isNotBlank() && it != "null" }
}

private fun Anime.meta(): String = listOfNotNull(
    year?.toString(), episodes?.let { "$it серий" }, score?.let { "★ $it" }
).joinToString(" · ").ifBlank { "Аниме" }
}id: Int) {
              Media(id: $id, type: ANIME) {
                streamingEpisodes {
                  title
                  thumbnail
                  url
                  site
                }
              }
            }
        """.trimIndent()
        val body = JSONObject().put("query", query).put(
            "variables", JSONObject().put("id", animeId)
        ).toString()
        connection.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
        val status = connection.responseCode
        val stream = if (status in 200..299) connection.inputStream else connection.errorStream
        val responseText = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
        if (status !in 200..299) throw IOException("AniList HTTP $status")
        val root = JSONObject(responseText)
        val errors = root.optJSONArray("errors")
        if (errors != null && errors.length() > 0) throw IOException("AniList streaming links query failed")
        val media = root.optJSONObject("data")?.optJSONObject("Media")
        val episodes = media?.optJSONArray("streamingEpisodes") ?: return@withContext emptyList()
        val result = mutableListOf<StreamingEpisode>()
        for (index in 0 until episodes.length()) {
            val item = episodes.optJSONObject(index) ?: continue
            val url = item.stringOrNull("url") ?: continue
            val uri = Uri.parse(url)
            if (!uri.scheme.equals("https", true) || uri.host.isNullOrBlank()) continue
            result.add(
                StreamingEpisode(
                    title = item.stringOrNull("title") ?: "Эпизод ${index + 1}",
                    site = item.stringOrNull("site") ?: "Внешний сервис",
                    url = url,
                    thumbnail = item.stringOrNull("thumbnail")
                )
            )
        }
        result
    } finally {
        connection.disconnect()
    }
}

private suspend fun loadPopularAnime(search: String): List<Anime> = withContext(Dispatchers.IO) {
    val connection = URL("https://graphql.anilist.co").openConnection() as HttpURLConnection
    connection.requestMethod = "POST"
    connection.connectTimeout = 15_000
    connection.readTimeout = 20_000
    connection.doOutput = true
    connection.setRequestProperty("Content-Type", "application/json")
    connection.setRequestProperty("Accept", "application/json")
    try {
        val body = JSONObject().put("query", ANILIST_QUERY).put(
            "variables", JSONObject().put("search", search.ifBlank { JSONObject.NULL })
        ).toString()
        connection.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
        val status = connection.responseCode
        val stream = if (status in 200..299) connection.inputStream else connection.errorStream
        val responseText = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
        if (status !in 200..299) throw IOException("Ошибка сети: $status")
        val root = JSONObject(responseText)
        val errors = root.optJSONArray("errors")
        if (errors != null && errors.length() > 0) throw IOException("AniList вернул ошибку")
        val media = root.getJSONObject("data").getJSONObject("Page").getJSONArray("media")
        val result = mutableListOf<Anime>()
        for (index in 0 until media.length()) parseAnime(media.optJSONObject(index))?.let { result.add(it) }
        result
    } finally {
        connection.disconnect()
    }
}

private const val ANILIST_QUERY = """
    query (${'$'}search: String) {
      Page(page: 1, perPage: 18) {
        media(type: ANIME, search: ${'$'}search, isAdult: false, sort: POPULARITY_DESC) {
          id
          title { userPreferred english romaji }
          coverImage { large }
          description(asHtml: false)
          episodes
          averageScore
          seasonYear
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
    val coverUrl = json.optJSONObject("coverImage")?.stringOrNull("large")
    val description = json.stringOrNull("description").orEmpty()
        .replace(Regex("<[^>]*>"), " ").replace(Regex("\\s+"), " ").trim()
    return Anime(
        id = id, title = title, coverUrl = coverUrl, description = description,
        year = if (json.isNull("seasonYear")) null else json.optInt("seasonYear").takeIf { it > 0 },
        episodes = if (json.isNull("episodes")) null else json.optInt("episodes").takeIf { it > 0 },
        score = if (json.isNull("averageScore")) null else json.optInt("averageScore").takeIf { it > 0 }
    )
}

private fun JSONObject.stringOrNull(key: String): String? {
    if (isNull(key)) return null
    return optString(key).takeIf { it.isNotBlank() && it != "null" }
}

private fun Anime.meta(): String = listOfNotNull(
    year?.toString(), episodes?.let { "$it серий" }, score?.let { "★ $it" }
).joinToString(" · ").ifBlank { "Аниме" }
}id, type: ANIME) {
                streamingEpisodes {
                  title
                  thumbnail
                  url
                  site
                }
              }
            }
        """.trimIndent()
        val body = JSONObject().put("query", query).put(
            "variables", JSONObject().put("id", animeId)
        ).toString()
        connection.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
        val status = connection.responseCode
        val stream = if (status in 200..299) connection.inputStream else connection.errorStream
        val responseText = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
        if (status !in 200..299) throw IOException("AniList HTTP $status")
        val root = JSONObject(responseText)
        val errors = root.optJSONArray("errors")
        if (errors != null && errors.length() > 0) throw IOException("AniList streaming links query failed")
        val media = root.optJSONObject("data")?.optJSONObject("Media")
        val episodes = media?.optJSONArray("streamingEpisodes") ?: return@withContext emptyList()
        val result = mutableListOf<StreamingEpisode>()
        for (index in 0 until episodes.length()) {
            val item = episodes.optJSONObject(index) ?: continue
            val url = item.stringOrNull("url") ?: continue
            val uri = Uri.parse(url)
            if (!uri.scheme.equals("https", true) || uri.host.isNullOrBlank()) continue
            result.add(
                StreamingEpisode(
                    title = item.stringOrNull("title") ?: "Эпизод ${index + 1}",
                    site = item.stringOrNull("site") ?: "Внешний сервис",
                    url = url,
                    thumbnail = item.stringOrNull("thumbnail")
                )
            )
        }
        result
    } finally {
        connection.disconnect()
    }
}

private suspend fun loadPopularAnime(search: String): List<Anime> = withContext(Dispatchers.IO) {
    val connection = URL("https://graphql.anilist.co").openConnection() as HttpURLConnection
    connection.requestMethod = "POST"
    connection.connectTimeout = 15_000
    connection.readTimeout = 20_000
    connection.doOutput = true
    connection.setRequestProperty("Content-Type", "application/json")
    connection.setRequestProperty("Accept", "application/json")
    try {
        val body = JSONObject().put("query", ANILIST_QUERY).put(
            "variables", JSONObject().put("search", search.ifBlank { JSONObject.NULL })
        ).toString()
        connection.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
        val status = connection.responseCode
        val stream = if (status in 200..299) connection.inputStream else connection.errorStream
        val responseText = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
        if (status !in 200..299) throw IOException("Ошибка сети: $status")
        val root = JSONObject(responseText)
        val errors = root.optJSONArray("errors")
        if (errors != null && errors.length() > 0) throw IOException("AniList вернул ошибку")
        val media = root.getJSONObject("data").getJSONObject("Page").getJSONArray("media")
        val result = mutableListOf<Anime>()
        for (index in 0 until media.length()) parseAnime(media.optJSONObject(index))?.let { result.add(it) }
        result
    } finally {
        connection.disconnect()
    }
}

private const val ANILIST_QUERY = """
    query (${'$'}search: String) {
      Page(page: 1, perPage: 18) {
        media(type: ANIME, search: ${'$'}search, isAdult: false, sort: POPULARITY_DESC) {
          id
          title { userPreferred english romaji }
          coverImage { large }
          description(asHtml: false)
          episodes
          averageScore
          seasonYear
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
    val coverUrl = json.optJSONObject("coverImage")?.stringOrNull("large")
    val description = json.stringOrNull("description").orEmpty()
        .replace(Regex("<[^>]*>"), " ").replace(Regex("\\s+"), " ").trim()
    return Anime(
        id = id, title = title, coverUrl = coverUrl, description = description,
        year = if (json.isNull("seasonYear")) null else json.optInt("seasonYear").takeIf { it > 0 },
        episodes = if (json.isNull("episodes")) null else json.optInt("episodes").takeIf { it > 0 },
        score = if (json.isNull("averageScore")) null else json.optInt("averageScore").takeIf { it > 0 }
    )
}

private fun JSONObject.stringOrNull(key: String): String? {
    if (isNull(key)) return null
    return optString(key).takeIf { it.isNotBlank() && it != "null" }
}

private fun Anime.meta(): String = listOfNotNull(
    year?.toString(), episodes?.let { "$it серий" }, score?.let { "★ $it" }
).joinToString(" · ").ifBlank { "Аниме" }
}id: Int) {
              Media(id: $id, type: ANIME) {
                streamingEpisodes {
                  title
                  thumbnail
                  url
                  site
                }
              }
            }
        """.trimIndent()
        val body = JSONObject().put("query", query).put(
            "variables", JSONObject().put("id", animeId)
        ).toString()
        connection.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
        val status = connection.responseCode
        val stream = if (status in 200..299) connection.inputStream else connection.errorStream
        val responseText = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
        if (status !in 200..299) throw IOException("AniList HTTP $status")
        val root = JSONObject(responseText)
        val errors = root.optJSONArray("errors")
        if (errors != null && errors.length() > 0) throw IOException("AniList streaming links query failed")
        val media = root.optJSONObject("data")?.optJSONObject("Media")
        val episodes = media?.optJSONArray("streamingEpisodes") ?: return@withContext emptyList()
        val result = mutableListOf<StreamingEpisode>()
        for (index in 0 until episodes.length()) {
            val item = episodes.optJSONObject(index) ?: continue
            val url = item.stringOrNull("url") ?: continue
            val uri = Uri.parse(url)
            if (!uri.scheme.equals("https", true) || uri.host.isNullOrBlank()) continue
            result.add(
                StreamingEpisode(
                    title = item.stringOrNull("title") ?: "Эпизод ${index + 1}",
                    site = item.stringOrNull("site") ?: "Внешний сервис",
                    url = url,
                    thumbnail = item.stringOrNull("thumbnail")
                )
            )
        }
        result
    } finally {
        connection.disconnect()
    }
}

private suspend fun loadPopularAnime(search: String): List<Anime> = withContext(Dispatchers.IO) {
    val connection = URL("https://graphql.anilist.co").openConnection() as HttpURLConnection
    connection.requestMethod = "POST"
    connection.connectTimeout = 15_000
    connection.readTimeout = 20_000
    connection.doOutput = true
    connection.setRequestProperty("Content-Type", "application/json")
    connection.setRequestProperty("Accept", "application/json")
    try {
        val body = JSONObject().put("query", ANILIST_QUERY).put(
            "variables", JSONObject().put("search", search.ifBlank { JSONObject.NULL })
        ).toString()
        connection.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
        val status = connection.responseCode
        val stream = if (status in 200..299) connection.inputStream else connection.errorStream
        val responseText = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
        if (status !in 200..299) throw IOException("Ошибка сети: $status")
        val root = JSONObject(responseText)
        val errors = root.optJSONArray("errors")
        if (errors != null && errors.length() > 0) throw IOException("AniList вернул ошибку")
        val media = root.getJSONObject("data").getJSONObject("Page").getJSONArray("media")
        val result = mutableListOf<Anime>()
        for (index in 0 until media.length()) parseAnime(media.optJSONObject(index))?.let { result.add(it) }
        result
    } finally {
        connection.disconnect()
    }
}

private const val ANILIST_QUERY = """
    query (${'$'}search: String) {
      Page(page: 1, perPage: 18) {
        media(type: ANIME, search: ${'$'}search, isAdult: false, sort: POPULARITY_DESC) {
          id
          title { userPreferred english romaji }
          coverImage { large }
          description(asHtml: false)
          episodes
          averageScore
          seasonYear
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
    val coverUrl = json.optJSONObject("coverImage")?.stringOrNull("large")
    val description = json.stringOrNull("description").orEmpty()
        .replace(Regex("<[^>]*>"), " ").replace(Regex("\\s+"), " ").trim()
    return Anime(
        id = id, title = title, coverUrl = coverUrl, description = description,
        year = if (json.isNull("seasonYear")) null else json.optInt("seasonYear").takeIf { it > 0 },
        episodes = if (json.isNull("episodes")) null else json.optInt("episodes").takeIf { it > 0 },
        score = if (json.isNull("averageScore")) null else json.optInt("averageScore").takeIf { it > 0 }
    )
}

private fun JSONObject.stringOrNull(key: String): String? {
    if (isNull(key)) return null
    return optString(key).takeIf { it.isNotBlank() && it != "null" }
}

private fun Anime.meta(): String = listOfNotNull(
    year?.toString(), episodes?.let { "$it серий" }, score?.let { "★ $it" }
).joinToString(" · ").ifBlank { "Аниме" }
