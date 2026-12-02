package com.example.animood

import android.net.Uri

/**
 * A playback session returned by a provider that has explicitly authorized
 * embedding its player in third-party Android applications.
 *
 * The provider may return an iframe URL rather than a raw media URL.
 */
sealed interface ProviderPlayback {
    data class DirectStream(val uri: Uri) : ProviderPlayback
    data class EmbeddedPlayer(val uri: Uri, val providerName: String) : ProviderPlayback
}

/** Stable episode metadata used by provider adapters. */
data class ProviderEpisode(
    val id: String,
    val number: Int,
    val title: String
)

/**
 * Contract for a future approved provider adapter.
 *
 * Implementations must call an authorized provider API. Private API keys must
 * stay on a backend and must never be embedded in the Android application.
 */
interface AuthorizedVideoProvider {
    val providerId: String

    suspend fun findEpisodes(animeId: String): List<ProviderEpisode>

    /** Returns null when no playable episode or provider session is available. */
    suspend fun createPlayback(
        animeId: String,
        episodeId: String
    ): ProviderPlayback?
}

/** Reject insecure or malformed playback URLs before opening a provider player. */
fun validateProviderPlayback(uri: Uri): Boolean {
    return uri.scheme.equals("https", ignoreCase = true) && !uri.host.isNullOrBlank()
}
