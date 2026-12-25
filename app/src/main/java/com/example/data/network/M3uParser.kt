package com.example.data.network

import android.util.Xml
import com.example.data.local.MediaKind
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.Credentials
import okhttp3.OkHttpClient
import okhttp3.Request
import org.xmlpull.v1.XmlPullParser
import java.io.BufferedReader
import java.io.IOException
import java.io.InputStream
import java.io.InputStreamReader
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone

data class ParsedM3uEntry(
    val id: String,
    val name: String,
    val streamUrl: String,
    val groupTitle: String,
    val logoUrl: String,
    val tvgId: String,
    val channelNumber: Int,
    val mediaKind: String,
    val containerExtension: String,
    val userAgent: String,
    val referrer: String
)

data class ParsedM3uResult(
    val entries: List<ParsedM3uEntry>,
    val detectedEpgUrl: String
)

data class ParsedXmltvProgram(
    val channelId: String,
    val title: String,
    val description: String,
    val startTimeMs: Long,
    val endTimeMs: Long
)

class M3uPlaylistFetcher(private val httpClient: OkHttpClient) {

    private val attrRegex = Regex("""([a-zA-Z0-9_-]+)="([^"]*)"""")
    private val seriesPattern = Regex("""(?i)\bS\d{1,2}\s*E\d{1,2}\b|/series/""")
    private val movieExtensions = setOf("mp4", "mkv", "avi", "mov", "wmv", "flv", "webm", "m4v")

    suspend fun fetchAndParse(
        playlistUrl: String,
        username: String = "",
        password: String = "",
        userAgent: String
    ): ParsedM3uResult = withContext(Dispatchers.IO) {
        val validated = UrlValidator.normalizeHttpUrl(playlistUrl)
            ?: throw IOException("Please enter a valid http:// or https:// playlist URL.")

        val requestBuilder = Request.Builder()
            .url(validated)
            .header("User-Agent", userAgent)
            .get()

        if (username.isNotBlank() || password.isNotBlank()) {
            requestBuilder.header("Authorization", Credentials.basic(username, password))
        }

        httpClient.newCall(requestBuilder.build()).execute().use { response ->
            if (!response.isSuccessful) {
                throw IOException("Failed to fetch M3U playlist (HTTP ${response.code}).")
            }
            val stream = response.body?.byteStream()
                ?: throw IOException("Empty playlist body.")
            parseStream(stream)
        }
    }

    fun parseStream(inputStream: InputStream): ParsedM3uResult {
        val entries = mutableListOf<ParsedM3uEntry>()
        var detectedEpgUrl = ""

        var currentTitle = ""
        var currentGroup = "Uncategorized"
        var currentLogo = ""
        var currentTvgId = ""
        var currentChNo = 0
        var currentUserAgent = ""
        var currentReferrer = ""
        var pendingExtInf = false

        BufferedReader(InputStreamReader(inputStream, Charsets.UTF_8)).use { reader ->
            var line: String? = reader.readLine()
            var index = 0
            while (line != null) {
                val trimmed = line.trim()
                when {
                    trimmed.isEmpty() -> Unit
                    trimmed.startsWith("#EXTM3U", ignoreCase = true) -> {
                        val attrs = parseAttributes(trimmed)
                        val epg = attrs["url-tvg"] ?: attrs["x-tvg-url"] ?: ""
                        if (epg.startsWith("http://", true) || epg.startsWith("https://", true)) {
                            detectedEpgUrl = epg.substringBefore(",").trim()
                        }
                    }

                    trimmed.startsWith("#EXTINF:", ignoreCase = true) -> {
                        pendingExtInf = true
                        currentUserAgent = ""
                        currentReferrer = ""
                        val attrs = parseAttributes(trimmed)
                        val commaIdx = trimmed.lastIndexOf(',')
                        val rawName = if (commaIdx >= 0 && commaIdx < trimmed.length - 1) {
                            trimmed.substring(commaIdx + 1).trim()
                        } else {
                            ""
                        }
                        currentTitle = rawName.ifBlank {
                            attrs["tvg-name"].orEmpty().trim().ifBlank { "Channel ${index + 1}" }
                        }
                        currentGroup = attrs["group-title"].orEmpty().trim().ifBlank { "General" }
                        currentLogo = attrs["tvg-logo"].orEmpty().trim().takeIf {
                            it.startsWith("http://", true) || it.startsWith("https://", true)
                        }.orEmpty()
                        currentTvgId = attrs["tvg-id"].orEmpty().trim()
                        currentChNo = attrs["tvg-chno"]?.toIntOrNull() ?: 0
                    }

                    trimmed.startsWith("#EXTGRP:", ignoreCase = true) -> {
                        val grp = trimmed.substringAfter(":").trim()
                        if (grp.isNotEmpty()) currentGroup = grp
                    }

                    trimmed.startsWith("#EXTVLCOPT:", ignoreCase = true) -> {
                        val opt = trimmed.substringAfter(":")
                        when {
                            opt.startsWith("http-user-agent=", ignoreCase = true) -> {
                                currentUserAgent = opt.substringAfter("=").trim()
                            }

                            opt.startsWith("http-referrer=", ignoreCase = true) -> {
                                currentReferrer = opt.substringAfter("=").trim()
                            }
                        }
                    }

                    !trimmed.startsWith("#") -> {
                        val validUrl = UrlValidator.normalizeHttpUrl(trimmed)
                        if (validUrl != null) {
                            index++
                            val title = if (pendingExtInf && currentTitle.isNotBlank()) {
                                currentTitle
                            } else {
                                "Stream $index"
                            }
                            val ext = extractExtension(validUrl)
                            val kind = classifyMediaKind(validUrl, currentGroup, title, ext)
                            entries.add(
                                ParsedM3uEntry(
                                    id = "m3u_${index}_${validUrl.hashCode()}",
                                    name = title,
                                    streamUrl = validUrl,
                                    groupTitle = currentGroup.ifBlank { "General" },
                                    logoUrl = currentLogo,
                                    tvgId = currentTvgId,
                                    channelNumber = if (currentChNo > 0) currentChNo else index,
                                    mediaKind = kind,
                                    containerExtension = ext,
                                    userAgent = currentUserAgent,
                                    referrer = currentReferrer
                                )
                            )
                        }
                        pendingExtInf = false
                        currentTitle = ""
                        currentGroup = "General"
                        currentLogo = ""
                        currentTvgId = ""
                        currentChNo = 0
                        currentUserAgent = ""
                        currentReferrer = ""
                    }
                }
                line = reader.readLine()
            }
        }

        return ParsedM3uResult(entries = entries, detectedEpgUrl = detectedEpgUrl)
    }

    private fun parseAttributes(headerLine: String): Map<String, String> {
        val result = mutableMapOf<String, String>()
        attrRegex.findAll(headerLine).forEach { match ->
            result[match.groupValues[1].lowercase(Locale.ROOT)] = match.groupValues[2]
        }
        return result
    }

    private fun extractExtension(url: String): String {
        val path = url.substringBefore('?').substringBefore('#')
        val lastDot = path.lastIndexOf('.')
        val lastSlash = path.lastIndexOf('/')
        if (lastDot > lastSlash && lastDot < path.length - 1) {
            return path.substring(lastDot + 1).lowercase(Locale.ROOT).take(6)
        }
        return ""
    }

    private fun classifyMediaKind(
        url: String,
        group: String,
        title: String,
        ext: String
    ): String {
        val lowerGroup = group.lowercase(Locale.ROOT)
        val lowerUrl = url.lowercase(Locale.ROOT)
        if (seriesPattern.containsMatchIn(title) || seriesPattern.containsMatchIn(lowerUrl) ||
            lowerGroup.contains("series") || lowerGroup.contains("tv show")
        ) {
            return MediaKind.SERIES
        }
        if (ext in movieExtensions || lowerUrl.contains("/movie/") ||
            lowerGroup.contains("vod") || lowerGroup.contains("movie") || lowerGroup.contains("film")
        ) {
            return MediaKind.MOVIE
        }
        return MediaKind.LIVE
    }
}

class XmltvEpgFetcher(private val httpClient: OkHttpClient) {

    suspend fun fetchPrograms(
        epgUrl: String,
        userAgent: String,
        maxPrograms: Int = 8000
    ): List<ParsedXmltvProgram> = withContext(Dispatchers.IO) {
        val validated = UrlValidator.normalizeHttpUrl(epgUrl) ?: return@withContext emptyList()
        val request = Request.Builder()
            .url(validated)
            .header("User-Agent", userAgent)
            .get()
            .build()

        val nowMs = System.currentTimeMillis()
        val horizonMs = nowMs + 24L * 60L * 60L * 1000L
        val programs = mutableListOf<ParsedXmltvProgram>()

        httpClient.newCall(request).execute().use { response ->
            if (!response.isSuccessful) return@withContext emptyList()
            val stream = response.body?.byteStream() ?: return@withContext emptyList()

            val parser = Xml.newPullParser()
            parser.setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, false)
            parser.setInput(stream, null)

            var eventType = parser.eventType
            var inProgramme = false
            var channelId = ""
            var startMs = 0L
            var stopMs = 0L
            var title = ""
            var desc = ""

            while (eventType != XmlPullParser.END_DOCUMENT && programs.size < maxPrograms) {
                when (eventType) {
                    XmlPullParser.START_TAG -> {
                        when (parser.name.lowercase(Locale.ROOT)) {
                            "programme" -> {
                                inProgramme = true
                                channelId = parser.getAttributeValue(null, "channel").orEmpty().trim()
                                startMs = parseXmltvTime(parser.getAttributeValue(null, "start"))
                                stopMs = parseXmltvTime(parser.getAttributeValue(null, "stop"))
                                title = ""
                                desc = ""
                            }

                            "title" -> if (inProgramme && title.isEmpty()) {
                                title = runCatching { parser.nextText().trim() }.getOrDefault("")
                            }

                            "desc" -> if (inProgramme && desc.isEmpty()) {
                                desc = runCatching { parser.nextText().trim() }.getOrDefault("")
                            }
                        }
                    }

                    XmlPullParser.END_TAG -> {
                        if (parser.name.equals("programme", ignoreCase = true) && inProgramme) {
                            if (channelId.isNotEmpty() && title.isNotEmpty() &&
                                stopMs > nowMs && startMs < horizonMs && stopMs > startMs
                            ) {
                                programs.add(
                                    ParsedXmltvProgram(
                                        channelId = channelId,
                                        title = title,
                                        description = desc,
                                        startTimeMs = startMs,
                                        endTimeMs = stopMs
                                    )
                                )
                            }
                            inProgramme = false
                        }
                    }
                }
                eventType = parser.next()
            }
        }
        programs
    }

    private fun parseXmltvTime(raw: String?): Long {
        if (raw.isNullOrBlank()) return 0L
        val cleaned = raw.trim()
        val formats = listOf("yyyyMMddHHmmss Z", "yyyyMMddHHmmss")
        for (pattern in formats) {
            try {
                val sdf = SimpleDateFormat(pattern, Locale.US).apply {
                    if (!pattern.contains("Z")) timeZone = TimeZone.getTimeZone("UTC")
                }
                val parsed = sdf.parse(cleaned)
                if (parsed != null) return parsed.time
            } catch (_: Exception) {
                // Try next format
            }
        }
        return 0L
    }
}
