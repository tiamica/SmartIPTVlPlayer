package com.example.data.repository

import androidx.room.withTransaction
import com.example.data.local.CategoryEntity
import com.example.data.local.ChannelItemEntity
import com.example.data.local.EpgProgramEntity
import com.example.data.local.MediaKind
import com.example.data.local.NovaTvDatabase
import com.example.data.local.PlayerPreferences
import com.example.data.local.PlayerPreferencesStore
import com.example.data.local.ProviderProfileEntity
import com.example.data.local.ProviderType
import com.example.data.local.WatchHistoryEntity
import com.example.data.network.M3uPlaylistFetcher
import com.example.data.network.UrlValidator
import com.example.data.network.XmltvEpgFetcher
import com.example.data.network.XtreamClient
import com.example.data.network.XtreamSeriesDetail
import com.example.data.network.XtreamVodDetail
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import java.io.IOException

class IptvRepository(
    private val database: NovaTvDatabase,
    private val xtreamClient: XtreamClient,
    private val m3uFetcher: M3uPlaylistFetcher,
    private val xmltvFetcher: XmltvEpgFetcher,
    private val prefsStore: PlayerPreferencesStore
) {
    private val providerDao = database.providerDao()
    private val categoryDao = database.categoryDao()
    private val channelDao = database.channelDao()
    private val epgDao = database.epgDao()
    private val historyDao = database.watchHistoryDao()

    val providers: Flow<List<ProviderProfileEntity>> = providerDao.observeAllProviders()
    val activeProvider: Flow<ProviderProfileEntity?> = providerDao.observeActiveProvider()
    val watchHistory: Flow<List<WatchHistoryEntity>> = historyDao.observeHistory()
    val playerPreferences: Flow<PlayerPreferences> = prefsStore.preferences

    fun observeCategories(providerId: Long, mediaKind: String): Flow<List<CategoryEntity>> =
        categoryDao.observeCategories(providerId, mediaKind)

    fun observeItems(
        providerId: Long,
        mediaKind: String,
        categoryId: String,
        query: String
    ): Flow<List<ChannelItemEntity>> =
        channelDao.observeItems(providerId, mediaKind, categoryId, query.trim())

    fun observeFavorites(providerId: Long): Flow<List<ChannelItemEntity>> =
        channelDao.observeFavorites(providerId)

    fun observeActiveEpg(providerId: Long): Flow<List<EpgProgramEntity>> {
        val now = System.currentTimeMillis()
        val horizon = now + 12L * 60L * 60L * 1000L
        return epgDao.observeActivePrograms(providerId, now, horizon)
    }

    suspend fun addAndSyncXtreamProvider(
        profileName: String,
        rawServerUrl: String,
        username: String,
        password: String,
        customUserAgent: String,
        onStatus: (String) -> Unit = {}
    ): ProviderProfileEntity = withContext(Dispatchers.IO) {
        val baseUrl = UrlValidator.normalizeXtreamBaseUrl(rawServerUrl)
            ?: throw IOException("Enter a valid http:// or https:// Xtream server URL.")
        val cleanUser = username.trim()
        val cleanPass = password.trim()
        if (cleanUser.isEmpty() || cleanPass.isEmpty()) {
            throw IOException("Username and password are required.")
        }

        val prefs = prefsStore.preferences.first()
        val effectiveUa = customUserAgent.trim().ifBlank { prefs.defaultUserAgent }

        onStatus("Authenticating with Xtream portal…")
        val auth = xtreamClient.authenticate(baseUrl, cleanUser, cleanPass, effectiveUa)

        val profile = ProviderProfileEntity(
            name = profileName.trim().ifBlank { baseUrl.substringAfter("://").substringBefore("/") },
            type = ProviderType.XTREAM,
            serverUrl = baseUrl,
            username = cleanUser,
            password = cleanPass,
            customUserAgent = customUserAgent.trim(),
            isActive = true,
            accountStatus = auth.status,
            expDateEpochSec = auth.expDateEpochSec,
            activeConnections = auth.activeConnections,
            maxConnections = auth.maxConnections
        )

        val savedId = database.withTransaction {
            providerDao.clearActiveFlags()
            providerDao.insertProvider(profile)
        }
        val persisted = profile.copy(id = savedId)
        syncProvider(persisted, onStatus)
    }

    suspend fun addAndSyncM3uProvider(
        profileName: String,
        rawPlaylistUrl: String,
        rawEpgUrl: String,
        username: String,
        password: String,
        customUserAgent: String,
        onStatus: (String) -> Unit = {}
    ): ProviderProfileEntity = withContext(Dispatchers.IO) {
        val playlistUrl = UrlValidator.normalizeHttpUrl(rawPlaylistUrl)
            ?: throw IOException("Enter a valid http:// or https:// M3U playlist URL.")
        val epgUrl = rawEpgUrl.trim().takeIf { it.isNotEmpty() }?.let {
            UrlValidator.normalizeHttpUrl(it)
                ?: throw IOException("EPG URL must be a valid http:// or https:// address.")
        }.orEmpty()

        val profile = ProviderProfileEntity(
            name = profileName.trim().ifBlank { "M3U Playlist" },
            type = ProviderType.M3U,
            serverUrl = playlistUrl,
            username = username.trim(),
            password = password.trim(),
            epgUrl = epgUrl,
            customUserAgent = customUserAgent.trim(),
            isActive = true,
            accountStatus = "Active"
        )

        val savedId = database.withTransaction {
            providerDao.clearActiveFlags()
            providerDao.insertProvider(profile)
        }
        val persisted = profile.copy(id = savedId)
        syncProvider(persisted, onStatus)
    }

    suspend fun syncProvider(
        provider: ProviderProfileEntity,
        onStatus: (String) -> Unit = {}
    ): ProviderProfileEntity = withContext(Dispatchers.IO) {
        val prefs = prefsStore.preferences.first()
        val effectiveUa = provider.customUserAgent.ifBlank { prefs.defaultUserAgent }
        val existingFavorites = channelDao.getFavoriteIds(provider.id).toSet()

        if (provider.type == ProviderType.XTREAM) {
            syncXtreamProvider(provider, effectiveUa, prefs, existingFavorites, onStatus)
        } else {
            syncM3uProvider(provider, effectiveUa, existingFavorites, onStatus)
        }
    }

    private suspend fun syncXtreamProvider(
        provider: ProviderProfileEntity,
        userAgent: String,
        prefs: PlayerPreferences,
        existingFavorites: Set<String>,
        onStatus: (String) -> Unit
    ): ProviderProfileEntity {
        onStatus("Verifying Xtream account status…")
        val auth = xtreamClient.authenticate(
            provider.serverUrl,
            provider.username,
            provider.password,
            userAgent
        )

        val primaryLiveExt = prefs.liveStreamFormat.ifBlank { "m3u8" }
        val fallbackLiveExt = if (primaryLiveExt == "m3u8") "ts" else "m3u8"

        onStatus("Fetching Live TV channels…")
        val liveCats = runCatching {
            xtreamClient.fetchCategories(
                provider.serverUrl, provider.username, provider.password, "get_live_categories", userAgent
            )
        }.getOrDefault(emptyList())
        val liveStreams = runCatching {
            xtreamClient.fetchStreams(
                provider.serverUrl, provider.username, provider.password, "get_live_streams", userAgent
            )
        }.getOrDefault(emptyList())

        onStatus("Fetching VOD Movies…")
        val vodCats = runCatching {
            xtreamClient.fetchCategories(
                provider.serverUrl, provider.username, provider.password, "get_vod_categories", userAgent
            )
        }.getOrDefault(emptyList())
        val vodStreams = runCatching {
            xtreamClient.fetchStreams(
                provider.serverUrl, provider.username, provider.password, "get_vod_streams", userAgent
            )
        }.getOrDefault(emptyList())

        onStatus("Fetching TV Series…")
        val seriesCats = runCatching {
            xtreamClient.fetchCategories(
                provider.serverUrl, provider.username, provider.password, "get_series_categories", userAgent
            )
        }.getOrDefault(emptyList())
        val seriesList = runCatching {
            xtreamClient.fetchSeriesList(
                provider.serverUrl, provider.username, provider.password, userAgent
            )
        }.getOrDefault(emptyList())

        val liveCatMap = liveCats.associate { it.categoryId to it.categoryName }
        val vodCatMap = vodCats.associate { it.categoryId to it.categoryName }
        val seriesCatMap = seriesCats.associate { it.categoryId to it.categoryName }

        val categoryEntities = buildList {
            liveCats.forEachIndexed { idx, c ->
                add(CategoryEntity("${provider.id}:${MediaKind.LIVE}:${c.categoryId}", provider.id, c.categoryId, MediaKind.LIVE, c.categoryName, idx))
            }
            vodCats.forEachIndexed { idx, c ->
                add(CategoryEntity("${provider.id}:${MediaKind.MOVIE}:${c.categoryId}", provider.id, c.categoryId, MediaKind.MOVIE, c.categoryName, idx))
            }
            seriesCats.forEachIndexed { idx, c ->
                add(CategoryEntity("${provider.id}:${MediaKind.SERIES}:${c.categoryId}", provider.id, c.categoryId, MediaKind.SERIES, c.categoryName, idx))
            }
        }

        val itemEntities = buildList(liveStreams.size + vodStreams.size + seriesList.size) {
            liveStreams.forEach { s ->
                val cid = "${provider.id}:${MediaKind.LIVE}:${s.streamId}"
                add(
                    ChannelItemEntity(
                        compositeId = cid,
                        providerId = provider.id,
                        remoteId = s.streamId,
                        mediaKind = MediaKind.LIVE,
                        name = s.name,
                        categoryId = s.categoryId,
                        categoryName = liveCatMap[s.categoryId] ?: "Live TV",
                        streamUrl = UrlValidator.buildXtreamLiveUrl(
                            provider.serverUrl, provider.username, provider.password, s.streamId, primaryLiveExt
                        ),
                        fallbackStreamUrl = UrlValidator.buildXtreamLiveUrl(
                            provider.serverUrl, provider.username, provider.password, s.streamId, fallbackLiveExt
                        ),
                        logoUrl = s.streamIcon,
                        epgChannelId = s.epgChannelId.ifBlank { s.streamId },
                        containerExtension = primaryLiveExt,
                        channelNumber = s.num,
                        customUserAgent = provider.customUserAgent,
                        isFavorite = cid in existingFavorites
                    )
                )
            }
            vodStreams.forEach { v ->
                val cid = "${provider.id}:${MediaKind.MOVIE}:${v.streamId}"
                val ext = v.containerExtension.ifBlank { "mp4" }
                add(
                    ChannelItemEntity(
                        compositeId = cid,
                        providerId = provider.id,
                        remoteId = v.streamId,
                        mediaKind = MediaKind.MOVIE,
                        name = v.name,
                        categoryId = v.categoryId,
                        categoryName = vodCatMap[v.categoryId] ?: "Movies",
                        streamUrl = UrlValidator.buildXtreamMovieUrl(
                            provider.serverUrl, provider.username, provider.password, v.streamId, ext
                        ),
                        logoUrl = v.streamIcon,
                        containerExtension = ext,
                        rating = v.rating,
                        channelNumber = v.num,
                        customUserAgent = provider.customUserAgent,
                        isFavorite = cid in existingFavorites
                    )
                )
            }
            seriesList.forEachIndexed { idx, sr ->
                val cid = "${provider.id}:${MediaKind.SERIES}:${sr.seriesId}"
                add(
                    ChannelItemEntity(
                        compositeId = cid,
                        providerId = provider.id,
                        remoteId = sr.seriesId,
                        mediaKind = MediaKind.SERIES,
                        name = sr.name,
                        categoryId = sr.categoryId,
                        categoryName = seriesCatMap[sr.categoryId] ?: "Series",
                        streamUrl = "",
                        logoUrl = sr.cover,
                        rating = sr.rating,
                        plot = sr.plot,
                        genre = sr.genre,
                        releaseYear = sr.releaseDate,
                        cast = sr.cast,
                        director = sr.director,
                        channelNumber = idx + 1,
                        customUserAgent = provider.customUserAgent,
                        isFavorite = cid in existingFavorites
                    )
                )
            }
        }

        val updatedProvider = provider.copy(
            accountStatus = auth.status,
            expDateEpochSec = auth.expDateEpochSec,
            activeConnections = auth.activeConnections,
            maxConnections = auth.maxConnections,
            liveCount = liveStreams.size,
            movieCount = vodStreams.size,
            seriesCount = seriesList.size,
            lastSyncedAt = System.currentTimeMillis()
        )

        onStatus("Saving ${itemEntities.size} titles to local library…")
        database.withTransaction {
            categoryDao.deleteForProvider(provider.id)
            channelDao.deleteForProvider(provider.id)
            categoryDao.insertAll(categoryEntities)
            itemEntities.chunked(500).forEach { chunk ->
                channelDao.insertAll(chunk)
            }
            providerDao.updateProvider(updatedProvider)
        }
        return updatedProvider
    }

    private suspend fun syncM3uProvider(
        provider: ProviderProfileEntity,
        userAgent: String,
        existingFavorites: Set<String>,
        onStatus: (String) -> Unit
    ): ProviderProfileEntity {
        onStatus("Downloading & parsing M3U playlist…")
        val parsed = m3uFetcher.fetchAndParse(
            playlistUrl = provider.serverUrl,
            username = provider.username,
            password = provider.password,
            userAgent = userAgent
        )
        if (parsed.entries.isEmpty()) {
            throw IOException("Playlist was fetched but contained no playable http/https streams.")
        }

        val categories = linkedMapOf<String, CategoryEntity>()
        val items = mutableListOf<ChannelItemEntity>()
        var liveCount = 0
        var movieCount = 0
        var seriesCount = 0

        parsed.entries.forEach { entry ->
            when (entry.mediaKind) {
                MediaKind.LIVE -> liveCount++
                MediaKind.MOVIE -> movieCount++
                MediaKind.SERIES -> seriesCount++
            }
            val catId = entry.groupTitle.lowercase().replace(Regex("[^a-z0-9]+"), "_").ifBlank { "general" }
            val catKey = "${provider.id}:${entry.mediaKind}:$catId"
            if (catKey !in categories) {
                categories[catKey] = CategoryEntity(
                    compositeId = catKey,
                    providerId = provider.id,
                    categoryId = catId,
                    mediaKind = entry.mediaKind,
                    name = entry.groupTitle,
                    sortOrder = categories.size
                )
            }
            val cid = "${provider.id}:${entry.mediaKind}:${entry.id}"
            items.add(
                ChannelItemEntity(
                    compositeId = cid,
                    providerId = provider.id,
                    remoteId = entry.id,
                    mediaKind = entry.mediaKind,
                    name = entry.name,
                    categoryId = catId,
                    categoryName = entry.groupTitle,
                    streamUrl = entry.streamUrl,
                    logoUrl = entry.logoUrl,
                    epgChannelId = entry.tvgId,
                    containerExtension = entry.containerExtension,
                    channelNumber = entry.channelNumber,
                    customUserAgent = entry.userAgent.ifBlank { provider.customUserAgent },
                    customReferrer = entry.referrer,
                    isFavorite = cid in existingFavorites
                )
            )
        }

        val effectiveEpgUrl = provider.epgUrl.ifBlank { parsed.detectedEpgUrl }
        val updatedProvider = provider.copy(
            epgUrl = effectiveEpgUrl,
            accountStatus = "Active",
            liveCount = liveCount,
            movieCount = movieCount,
            seriesCount = seriesCount,
            lastSyncedAt = System.currentTimeMillis()
        )

        onStatus("Saving ${items.size} channels locally…")
        database.withTransaction {
            categoryDao.deleteForProvider(provider.id)
            channelDao.deleteForProvider(provider.id)
            categoryDao.insertAll(categories.values.toList())
            items.chunked(500).forEach { chunk -> channelDao.insertAll(chunk) }
            providerDao.updateProvider(updatedProvider)
        }

        if (effectiveEpgUrl.isNotBlank()) {
            onStatus("Loading XMLTV EPG guide…")
            val programs = runCatching {
                xmltvFetcher.fetchPrograms(effectiveEpgUrl, userAgent)
            }.getOrDefault(emptyList())
            if (programs.isNotEmpty()) {
                val epgEntities = programs.map { p ->
                    EpgProgramEntity(
                        providerId = provider.id,
                        epgChannelId = p.channelId,
                        title = p.title,
                        description = p.description,
                        startTimeMs = p.startTimeMs,
                        endTimeMs = p.endTimeMs
                    )
                }
                database.withTransaction {
                    epgDao.deleteForProvider(provider.id)
                    epgEntities.chunked(500).forEach { chunk -> epgDao.insertAll(chunk) }
                }
            }
        }
        return updatedProvider
    }

    suspend fun loadShortEpgForChannel(
        provider: ProviderProfileEntity,
        channel: ChannelItemEntity
    ): List<EpgProgramEntity> = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        val cached = if (channel.epgChannelId.isNotBlank()) {
            epgDao.getProgramsForChannel(provider.id, channel.epgChannelId, now)
        } else {
            emptyList()
        }
        if (cached.isNotEmpty() || provider.type != ProviderType.XTREAM) {
            return@withContext cached
        }
        val prefs = prefsStore.preferences.first()
        val ua = provider.customUserAgent.ifBlank { prefs.defaultUserAgent }
        val listings = runCatching {
            xtreamClient.fetchShortEpg(
                baseUrl = provider.serverUrl,
                username = provider.username,
                password = provider.password,
                streamId = channel.remoteId,
                userAgent = ua
            )
        }.getOrDefault(emptyList())

        if (listings.isNotEmpty()) {
            val key = channel.epgChannelId.ifBlank { channel.remoteId }
            val entities = listings.map { l ->
                EpgProgramEntity(
                    providerId = provider.id,
                    epgChannelId = key,
                    title = l.title,
                    description = l.description,
                    startTimeMs = l.startTimeMs,
                    endTimeMs = l.endTimeMs
                )
            }
            database.withTransaction {
                epgDao.deleteForChannel(provider.id, key)
                epgDao.insertAll(entities)
            }
            return@withContext entities
        }
        emptyList()
    }

    suspend fun loadXtreamSeriesDetail(
        provider: ProviderProfileEntity,
        seriesId: String
    ): XtreamSeriesDetail {
        val prefs = prefsStore.preferences.first()
        val ua = provider.customUserAgent.ifBlank { prefs.defaultUserAgent }
        return xtreamClient.fetchSeriesInfo(
            baseUrl = provider.serverUrl,
            username = provider.username,
            password = provider.password,
            seriesId = seriesId,
            userAgent = ua
        )
    }

    suspend fun loadXtreamVodDetail(
        provider: ProviderProfileEntity,
        vodId: String
    ): XtreamVodDetail {
        val prefs = prefsStore.preferences.first()
        val ua = provider.customUserAgent.ifBlank { prefs.defaultUserAgent }
        return xtreamClient.fetchVodInfo(
            baseUrl = provider.serverUrl,
            username = provider.username,
            password = provider.password,
            vodId = vodId,
            userAgent = ua
        )
    }

    suspend fun setActiveProvider(providerId: Long) = withContext(Dispatchers.IO) {
        database.withTransaction {
            providerDao.clearActiveFlags()
            providerDao.setActiveProvider(providerId)
        }
    }

    suspend fun deleteProvider(providerId: Long) = withContext(Dispatchers.IO) {
        database.withTransaction {
            epgDao.deleteForProvider(providerId)
            channelDao.deleteForProvider(providerId)
            categoryDao.deleteForProvider(providerId)
            historyDao.deleteForProvider(providerId)
            providerDao.deleteProvider(providerId)
            val remaining = providerDao.observeAllProviders().first()
            if (remaining.isNotEmpty() && remaining.none { it.isActive }) {
                providerDao.setActiveProvider(remaining.first().id)
            }
        }
    }

    suspend fun toggleFavorite(compositeId: String, currentlyFavorite: Boolean) = withContext(Dispatchers.IO) {
        channelDao.setFavorite(compositeId, !currentlyFavorite)
    }

    suspend fun recordWatchHistory(entry: WatchHistoryEntity) = withContext(Dispatchers.IO) {
        historyDao.upsert(entry)
    }

    suspend fun getResumePosition(compositeId: String): Long = withContext(Dispatchers.IO) {
        historyDao.getHistoryEntry(compositeId)?.positionMs ?: 0L
    }

    suspend fun clearWatchHistory() = withContext(Dispatchers.IO) {
        historyDao.clearAll()
    }

    suspend fun updateLiveStreamFormat(format: String) = prefsStore.setLiveStreamFormat(format)
    suspend fun updateAutoFallback(enabled: Boolean) = prefsStore.setAutoFallbackFormat(enabled)
    suspend fun updateHardwareDecoder(enabled: Boolean) = prefsStore.setPreferHardwareDecoder(enabled)
    suspend fun updateDefaultUserAgent(ua: String) = prefsStore.setDefaultUserAgent(ua)
    suspend fun updateLiveGridLayout(grid: Boolean) = prefsStore.setLiveGridLayout(grid)
}
