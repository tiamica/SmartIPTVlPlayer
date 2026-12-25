package com.example.data.network

import android.net.Uri
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull

object UrlValidator {

    fun normalizeHttpUrl(raw: String): String? {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return null
        val withScheme = if (!trimmed.contains("://")) "http://$trimmed" else trimmed
        val parsed = withScheme.toHttpUrlOrNull() ?: return null
        if (parsed.scheme != "http" && parsed.scheme != "https") return null
        if (parsed.host.isBlank()) return null
        return parsed.toString()
    }

    fun normalizeXtreamBaseUrl(raw: String): String? {
        val normalized = normalizeHttpUrl(raw) ?: return null
        val parsed = normalized.toHttpUrlOrNull() ?: return null
        val cleaned = parsed.newBuilder()
            .query(null)
            .fragment(null)
            .build()
            .toString()
            .trimEnd('/')
            .removeSuffix("/player_api.php")
            .removeSuffix("/get.php")
            .trimEnd('/')
        return cleaned.takeIf { it.toHttpUrlOrNull() != null }
    }

    fun buildXtreamApiUrl(
        baseUrl: String,
        username: String,
        password: String,
        action: String? = null,
        extraParams: Map<String, String> = emptyMap()
    ): String {
        val parsed = baseUrl.toHttpUrlOrNull()
            ?: throw IllegalArgumentException("Invalid Xtream server URL")
        val builder = parsed.newBuilder()
            .addPathSegment("player_api.php")
            .addQueryParameter("username", username)
            .addQueryParameter("password", password)
        if (!action.isNullOrBlank()) {
            builder.addQueryParameter("action", action)
        }
        extraParams.forEach { (k, v) -> builder.addQueryParameter(k, v) }
        return builder.build().toString()
    }

    fun buildXtreamLiveUrl(
        baseUrl: String,
        username: String,
        password: String,
        streamId: String,
        extension: String
    ): String {
        val cleanBase = baseUrl.trimEnd('/')
        val u = Uri.encode(username)
        val p = Uri.encode(password)
        val s = Uri.encode(streamId)
        val ext = extension.trimStart('.').ifBlank { "m3u8" }
        return "$cleanBase/live/$u/$p/$s.$ext"
    }

    fun buildXtreamMovieUrl(
        baseUrl: String,
        username: String,
        password: String,
        streamId: String,
        extension: String
    ): String {
        val cleanBase = baseUrl.trimEnd('/')
        val u = Uri.encode(username)
        val p = Uri.encode(password)
        val s = Uri.encode(streamId)
        val ext = extension.trimStart('.').ifBlank { "mp4" }
        return "$cleanBase/movie/$u/$p/$s.$ext"
    }

    fun buildXtreamSeriesEpisodeUrl(
        baseUrl: String,
        username: String,
        password: String,
        episodeId: String,
        extension: String
    ): String {
        val cleanBase = baseUrl.trimEnd('/')
        val u = Uri.encode(username)
        val p = Uri.encode(password)
        val e = Uri.encode(episodeId)
        val ext = extension.trimStart('.').ifBlank { "mp4" }
        return "$cleanBase/series/$u/$p/$e.$ext"
    }
}
