package com.example.data.network

import android.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException

data class XtreamAuthInfo(
    val status: String,
    val expDateEpochSec: Long,
    val activeConnections: Int,
    val maxConnections: Int,
    val allowedOutputFormats: List<String>,
    val serverTimezone: String
)

data class XtreamCategoryDto(
    val categoryId: String,
    val categoryName: String
)

data class XtreamStreamDto(
    val streamId: String,
    val name: String,
    val categoryId: String,
    val streamIcon: String,
    val epgChannelId: String,
    val containerExtension: String,
    val rating: String,
    val num: Int
)

data class XtreamSeriesDto(
    val seriesId: String,
    val name: String,
    val categoryId: String,
    val cover: String,
    val plot: String,
    val cast: String,
    val director: String,
    val genre: String,
    val releaseDate: String,
    val rating: String
)

data class XtreamEpisodeDto(
    val id: String,
    val seasonNumber: Int,
    val episodeNum: Int,
    val title: String,
    val containerExtension: String,
    val plot: String,
    val duration: String,
    val coverUrl: String
)

data class XtreamSeriesDetail(
    val plot: String,
    val cast: String,
    val director: String,
    val genre: String,
    val releaseDate: String,
    val rating: String,
    val coverUrl: String,
    val seasons: Map<Int, List<XtreamEpisodeDto>>
)

data class XtreamVodDetail(
    val plot: String,
    val cast: String,
    val director: String,
    val genre: String,
    val releaseDate: String,
    val duration: String,
    val rating: String,
    val coverUrl: String
)

data class XtreamEpgListingDto(
    val title: String,
    val description: String,
    val startTimeMs: Long,
    val endTimeMs: Long
)

class XtreamClient(private val httpClient: OkHttpClient) {

    suspend fun authenticate(
        baseUrl: String,
        username: String,
        password: String,
        userAgent: String
    ): XtreamAuthInfo = withContext(Dispatchers.IO) {
        val url = UrlValidator.buildXtreamApiUrl(baseUrl, username, password)
        val body = executeGet(url, userAgent)
        val root = runCatching { JSONObject(body) }.getOrElse {
            throw IOException("Server did not return a valid Xtream Codes JSON response.")
        }
        val userInfo = root.optJSONObject("user_info")
            ?: throw IOException("Authentication failed: missing user_info from server.")
        val authFlag = userInfo.optString("auth", "0")
        if (authFlag == "0" || authFlag.equals("false", ignoreCase = true)) {
            val message = userInfo.optString("message").ifBlank { "Invalid username or password." }
            throw IOException(message)
        }
        val status = userInfo.optString("status", "Active")
        val expDate = userInfo.optString("exp_date", "0").toLongOrNull() ?: 0L
        val activeCons = userInfo.optString("active_cons", "0").toIntOrNull() ?: 0
        val maxCons = userInfo.optString("max_connections", "1").toIntOrNull() ?: 1
        val formatsArray = userInfo.optJSONArray("allowed_output_formats")
        val formats = buildList {
            if (formatsArray != null) {
                for (i in 0 until formatsArray.length()) {
                    val fmt = formatsArray.optString(i).trim()
                    if (fmt.isNotEmpty()) add(fmt)
                }
            }
        }
        val serverInfo = root.optJSONObject("server_info")
        val timezone = serverInfo?.optString("timezone", "").orEmpty()
        XtreamAuthInfo(
            status = status,
            expDateEpochSec = expDate,
            activeConnections = activeCons,
            maxConnections = maxCons,
            allowedOutputFormats = formats,
            serverTimezone = timezone
        )
    }

    suspend fun fetchCategories(
        baseUrl: String,
        username: String,
        password: String,
        action: String,
        userAgent: String
    ): List<XtreamCategoryDto> = withContext(Dispatchers.IO) {
        val url = UrlValidator.buildXtreamApiUrl(baseUrl, username, password, action)
        val body = executeGet(url, userAgent)
        val arr = parseArrayLenient(body)
        buildList(arr.length()) {
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val id = obj.optString("category_id").trim()
                val name = obj.optString("category_name").trim()
                if (id.isNotEmpty() && name.isNotEmpty()) {
                    add(XtreamCategoryDto(id, name))
                }
            }
        }
    }

    suspend fun fetchStreams(
        baseUrl: String,
        username: String,
        password: String,
        action: String,
        userAgent: String
    ): List<XtreamStreamDto> = withContext(Dispatchers.IO) {
        val url = UrlValidator.buildXtreamApiUrl(baseUrl, username, password, action)
        val body = executeGet(url, userAgent)
        val arr = parseArrayLenient(body)
        buildList(arr.length()) {
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val streamId = obj.optString("stream_id").trim()
                val name = obj.optString("name").trim()
                if (streamId.isEmpty() || name.isEmpty()) continue
                add(
                    XtreamStreamDto(
                        streamId = streamId,
                        name = name,
                        categoryId = obj.optString("category_id", "0").trim(),
                        streamIcon = sanitizeImageUrl(obj.optString("stream_icon", "")),
                        epgChannelId = obj.optString("epg_channel_id", "").trim(),
                        containerExtension = obj.optString("container_extension", "").trim(),
                        rating = obj.optString("rating", "").trim(),
                        num = obj.optInt("num", i + 1)
                    )
                )
            }
        }
    }

    suspend fun fetchSeriesList(
        baseUrl: String,
        username: String,
        password: String,
        userAgent: String
    ): List<XtreamSeriesDto> = withContext(Dispatchers.IO) {
        val url = UrlValidator.buildXtreamApiUrl(baseUrl, username, password, "get_series")
        val body = executeGet(url, userAgent)
        val arr = parseArrayLenient(body)
        buildList(arr.length()) {
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val seriesId = obj.optString("series_id").trim()
                val name = obj.optString("name").trim()
                if (seriesId.isEmpty() || name.isEmpty()) continue
                add(
                    XtreamSeriesDto(
                        seriesId = seriesId,
                        name = name,
                        categoryId = obj.optString("category_id", "0").trim(),
                        cover = sanitizeImageUrl(obj.optString("cover", "")),
                        plot = obj.optString("plot", "").trim(),
                        cast = obj.optString("cast", "").trim(),
                        director = obj.optString("director", "").trim(),
                        genre = obj.optString("genre", "").trim(),
                        releaseDate = obj.optString("releaseDate", obj.optString("year", "")).trim(),
                        rating = obj.optString("rating", "").trim()
                    )
                )
            }
        }
    }

    suspend fun fetchSeriesInfo(
        baseUrl: String,
        username: String,
        password: String,
        seriesId: String,
        userAgent: String
    ): XtreamSeriesDetail = withContext(Dispatchers.IO) {
        val url = UrlValidator.buildXtreamApiUrl(
            baseUrl = baseUrl,
            username = username,
            password = password,
            action = "get_series_info",
            extraParams = mapOf("series_id" to seriesId)
        )
        val body = executeGet(url, userAgent)
        val root = JSONObject(body)
        val info = root.optJSONObject("info") ?: JSONObject()
        val seasonsMap = sortedMapOf<Int, MutableList<XtreamEpisodeDto>>()

        val episodesObj = root.optJSONObject("episodes")
        if (episodesObj != null) {
            val keys = episodesObj.keys()
            while (keys.hasNext()) {
                val seasonKey = keys.next()
                val seasonNum = seasonKey.toIntOrNull() ?: 1
                val epArray = episodesObj.optJSONArray(seasonKey) ?: continue
                val list = seasonsMap.getOrPut(seasonNum) { mutableListOf() }
                for (i in 0 until epArray.length()) {
                    val ep = epArray.optJSONObject(i) ?: continue
                    list.add(parseEpisode(ep, seasonNum, i + 1))
                }
            }
        } else {
            val episodesArr = root.optJSONArray("episodes")
            if (episodesArr != null) {
                for (i in 0 until episodesArr.length()) {
                    val seasonArr = episodesArr.optJSONArray(i)
                    if (seasonArr != null) {
                        val seasonNum = i + 1
                        val list = seasonsMap.getOrPut(seasonNum) { mutableListOf() }
                        for (j in 0 until seasonArr.length()) {
                            val ep = seasonArr.optJSONObject(j) ?: continue
                            list.add(parseEpisode(ep, seasonNum, j + 1))
                        }
                    } else {
                        val ep = episodesArr.optJSONObject(i) ?: continue
                        val seasonNum = ep.optString("season", "1").toIntOrNull() ?: 1
                        val list = seasonsMap.getOrPut(seasonNum) { mutableListOf() }
                        list.add(parseEpisode(ep, seasonNum, i + 1))
                    }
                }
            }
        }

        seasonsMap.values.forEach { list -> list.sortBy { it.episodeNum } }

        XtreamSeriesDetail(
            plot = info.optString("plot", "").trim(),
            cast = info.optString("cast", "").trim(),
            director = info.optString("director", "").trim(),
            genre = info.optString("genre", "").trim(),
            releaseDate = info.optString("releaseDate", "").trim(),
            rating = info.optString("rating", "").trim(),
            coverUrl = sanitizeImageUrl(info.optString("cover", "")),
            seasons = seasonsMap
        )
    }

    suspend fun fetchVodInfo(
        baseUrl: String,
        username: String,
        password: String,
        vodId: String,
        userAgent: String
    ): XtreamVodDetail = withContext(Dispatchers.IO) {
        val url = UrlValidator.buildXtreamApiUrl(
            baseUrl = baseUrl,
            username = username,
            password = password,
            action = "get_vod_info",
            extraParams = mapOf("vod_id" to vodId)
        )
        val body = executeGet(url, userAgent)
        val root = JSONObject(body)
        val info = root.optJSONObject("info") ?: JSONObject()
        XtreamVodDetail(
            plot = info.optString("plot", info.optString("description", "")).trim(),
            cast = info.optString("cast", info.optString("actors", "")).trim(),
            director = info.optString("director", "").trim(),
            genre = info.optString("genre", "").trim(),
            releaseDate = info.optString("releasedate", info.optString("release_date", "")).trim(),
            duration = info.optString("duration", "").trim(),
            rating = info.optString("rating", "").trim(),
            coverUrl = sanitizeImageUrl(info.optString("movie_image", info.optString("cover_big", "")))
        )
    }

    suspend fun fetchShortEpg(
        baseUrl: String,
        username: String,
        password: String,
        streamId: String,
        userAgent: String,
        limit: Int = 6
    ): List<XtreamEpgListingDto> = withContext(Dispatchers.IO) {
        val url = UrlValidator.buildXtreamApiUrl(
            baseUrl = baseUrl,
            username = username,
            password = password,
            action = "get_short_epg",
            extraParams = mapOf("stream_id" to streamId, "limit" to limit.toString())
        )
        val body = executeGet(url, userAgent)
        val root = runCatching { JSONObject(body) }.getOrNull() ?: return@withContext emptyList()
        val listings = root.optJSONArray("epg_listings") ?: return@withContext emptyList()
        buildList(listings.length()) {
            for (i in 0 until listings.length()) {
                val item = listings.optJSONObject(i) ?: continue
                val title = decodeMaybeBase64(item.optString("title", ""))
                val desc = decodeMaybeBase64(item.optString("description", ""))
                val startSec = item.optString("start_timestamp", "0").toLongOrNull() ?: 0L
                val stopSec = item.optString("stop_timestamp", "0").toLongOrNull() ?: 0L
                if (title.isNotBlank() && startSec > 0L && stopSec > startSec) {
                    add(
                        XtreamEpgListingDto(
                            title = title,
                            description = desc,
                            startTimeMs = startSec * 1000L,
                            endTimeMs = stopSec * 1000L
                        )
                    )
                }
            }
        }
    }

    private fun parseEpisode(ep: JSONObject, seasonNum: Int, fallbackNum: Int): XtreamEpisodeDto {
        val epInfo = ep.optJSONObject("info")
        val epId = ep.optString("id").trim()
        val epNum = ep.optString("episode_num", fallbackNum.toString()).toIntOrNull() ?: fallbackNum
        val title = ep.optString("title", "Episode $epNum").trim().ifEmpty { "Episode $epNum" }
        val ext = ep.optString("container_extension", "mp4").trim().ifEmpty { "mp4" }
        val plot = epInfo?.optString("plot", "").orEmpty().trim()
        val duration = epInfo?.optString("duration", "").orEmpty().trim()
        val cover = sanitizeImageUrl(epInfo?.optString("movie_image", "").orEmpty())
        return XtreamEpisodeDto(
            id = epId,
            seasonNumber = seasonNum,
            episodeNum = epNum,
            title = title,
            containerExtension = ext,
            plot = plot,
            duration = duration,
            coverUrl = cover
        )
    }

    private fun executeGet(url: String, userAgent: String): String {
        val request = Request.Builder()
            .url(url)
            .header("User-Agent", userAgent)
            .header("Accept", "application/json, */*")
            .get()
            .build()
        httpClient.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                throw IOException("Server returned HTTP ${response.code}: ${response.message}")
            }
            return response.body?.string() ?: throw IOException("Empty response from server.")
        }
    }

    private fun parseArrayLenient(body: String): JSONArray {
        val trimmed = body.trim()
        if (trimmed.isEmpty() || trimmed == "null" || trimmed == "{}") return JSONArray()
        return runCatching { JSONArray(trimmed) }.getOrElse { JSONArray() }
    }

    private fun sanitizeImageUrl(raw: String): String {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return ""
        return if (trimmed.startsWith("http://", true) || trimmed.startsWith("https://", true)) {
            trimmed
        } else {
            ""
        }
    }

    private fun decodeMaybeBase64(raw: String): String {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return ""
        return try {
            val decoded = Base64.decode(trimmed, Base64.DEFAULT)
            val text = String(decoded, Charsets.UTF_8).trim()
            if (text.isNotEmpty() && text.none { it.code < 9 }) text else trimmed
        } catch (_: IllegalArgumentException) {
            trimmed
        }
    }
}
