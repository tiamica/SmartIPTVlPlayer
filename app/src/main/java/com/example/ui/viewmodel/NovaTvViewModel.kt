package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.CategoryEntity
import com.example.data.local.ChannelItemEntity
import com.example.data.local.EpgProgramEntity
import com.example.data.local.MediaKind
import com.example.data.local.PlayerPreferences
import com.example.data.local.ProviderProfileEntity
import com.example.data.local.ProviderType
import com.example.data.local.WatchHistoryEntity
import com.example.data.network.UrlValidator
import com.example.data.network.XtreamEpisodeDto
import com.example.data.repository.IptvRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class NovaTvViewModel(
    private val repository: IptvRepository
) : ViewModel() {

    val providers: StateFlow<List<ProviderProfileEntity>?> = repository.providers
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val activeProvider: StateFlow<ProviderProfileEntity?> = repository.activeProvider
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val playerPreferences: StateFlow<PlayerPreferences> = repository.playerPreferences
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), PlayerPreferences())

    val watchHistory: StateFlow<List<WatchHistoryEntity>> = repository.watchHistory
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _syncState = MutableStateFlow<SyncUiState>(SyncUiState.Idle)
    val syncState: StateFlow<SyncUiState> = _syncState.asStateFlow()

    // Live TV Filters
    private val _liveSelectedCategory = MutableStateFlow("")
    val liveSelectedCategory: StateFlow<String> = _liveSelectedCategory.asStateFlow()

    private val _liveSearchQuery = MutableStateFlow("")
    val liveSearchQuery: StateFlow<String> = _liveSearchQuery.asStateFlow()

    val liveCategories: StateFlow<List<CategoryEntity>> = activeProvider
        .flatMapLatest { p ->
            if (p == null) flowOf(emptyList()) else repository.observeCategories(p.id, MediaKind.LIVE)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val liveChannels: StateFlow<List<ChannelItemEntity>> = combine(
        activeProvider,
        _liveSelectedCategory,
        _liveSearchQuery
    ) { provider, cat, query -> Triple(provider, cat, query) }
        .flatMapLatest { (provider, cat, query) ->
            if (provider == null) flowOf(emptyList())
            else repository.observeItems(provider.id, MediaKind.LIVE, cat, query)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val epgByChannelId: StateFlow<Map<String, List<EpgProgramEntity>>> = activeProvider
        .flatMapLatest { p ->
            if (p == null) flowOf(emptyList()) else repository.observeActiveEpg(p.id)
        }
        .map { programs -> programs.groupBy { it.epgChannelId } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    // Movies (VOD) Filters
    private val _movieSelectedCategory = MutableStateFlow("")
    val movieSelectedCategory: StateFlow<String> = _movieSelectedCategory.asStateFlow()

    private val _movieSearchQuery = MutableStateFlow("")
    val movieSearchQuery: StateFlow<String> = _movieSearchQuery.asStateFlow()

    val movieCategories: StateFlow<List<CategoryEntity>> = activeProvider
        .flatMapLatest { p ->
            if (p == null) flowOf(emptyList()) else repository.observeCategories(p.id, MediaKind.MOVIE)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val movies: StateFlow<List<ChannelItemEntity>> = combine(
        activeProvider,
        _movieSelectedCategory,
        _movieSearchQuery
    ) { provider, cat, query -> Triple(provider, cat, query) }
        .flatMapLatest { (provider, cat, query) ->
            if (provider == null) flowOf(emptyList())
            else repository.observeItems(provider.id, MediaKind.MOVIE, cat, query)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Series Filters
    private val _seriesSelectedCategory = MutableStateFlow("")
    val seriesSelectedCategory: StateFlow<String> = _seriesSelectedCategory.asStateFlow()

    private val _seriesSearchQuery = MutableStateFlow("")
    val seriesSearchQuery: StateFlow<String> = _seriesSearchQuery.asStateFlow()

    val seriesCategories: StateFlow<List<CategoryEntity>> = activeProvider
        .flatMapLatest { p ->
            if (p == null) flowOf(emptyList()) else repository.observeCategories(p.id, MediaKind.SERIES)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val seriesList: StateFlow<List<ChannelItemEntity>> = combine(
        activeProvider,
        _seriesSelectedCategory,
        _seriesSearchQuery
    ) { provider, cat, query -> Triple(provider, cat, query) }
        .flatMapLatest { (provider, cat, query) ->
            if (provider == null) flowOf(emptyList())
            else repository.observeItems(provider.id, MediaKind.SERIES, cat, query)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val favorites: StateFlow<List<ChannelItemEntity>> = activeProvider
        .flatMapLatest { p ->
            if (p == null) flowOf(emptyList()) else repository.observeFavorites(p.id)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Detail States
    private val _selectedMovie = MutableStateFlow<ChannelItemEntity?>(null)
    val selectedMovie: StateFlow<ChannelItemEntity?> = _selectedMovie.asStateFlow()

    private val _vodDetailState = MutableStateFlow<VodDetailUiState>(VodDetailUiState.Idle)
    val vodDetailState: StateFlow<VodDetailUiState> = _vodDetailState.asStateFlow()

    private val _selectedSeries = MutableStateFlow<ChannelItemEntity?>(null)
    val selectedSeries: StateFlow<ChannelItemEntity?> = _selectedSeries.asStateFlow()

    private val _seriesDetailState = MutableStateFlow<SeriesDetailUiState>(SeriesDetailUiState.Idle)
    val seriesDetailState: StateFlow<SeriesDetailUiState> = _seriesDetailState.asStateFlow()

    // Active Player State
    private val _currentPlayback = MutableStateFlow<PlaybackItem?>(null)
    val currentPlayback: StateFlow<PlaybackItem?> = _currentPlayback.asStateFlow()

    private val _playerChannelQueue = MutableStateFlow<List<PlaybackItem>>(emptyList())
    val playerChannelQueue: StateFlow<List<PlaybackItem>> = _playerChannelQueue.asStateFlow()

    private val _activeChannelEpg = MutableStateFlow<List<EpgProgramEntity>>(emptyList())
    val activeChannelEpg: StateFlow<List<EpgProgramEntity>> = _activeChannelEpg.asStateFlow()

    fun setLiveCategory(categoryId: String) {
        _liveSelectedCategory.value = categoryId
    }

    fun setLiveSearch(query: String) {
        _liveSearchQuery.value = query
    }

    fun setMovieCategory(categoryId: String) {
        _movieSelectedCategory.value = categoryId
    }

    fun setMovieSearch(query: String) {
        _movieSearchQuery.value = query
    }

    fun setSeriesCategory(categoryId: String) {
        _seriesSelectedCategory.value = categoryId
    }

    fun setSeriesSearch(query: String) {
        _seriesSearchQuery.value = query
    }

    fun clearSyncMessage() {
        _syncState.value = SyncUiState.Idle
    }

    fun connectXtreamProvider(
        profileName: String,
        serverUrl: String,
        username: String,
        password: String,
        customUserAgent: String,
        onConnected: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _syncState.value = SyncUiState.Syncing("Connecting to Xtream Codes portal…")
            runCatching {
                repository.addAndSyncXtreamProvider(
                    profileName = profileName,
                    rawServerUrl = serverUrl,
                    username = username,
                    password = password,
                    customUserAgent = customUserAgent,
                    onStatus = { status -> _syncState.value = SyncUiState.Syncing(status) }
                )
            }.onSuccess { saved ->
                resetCategoryFilters()
                _syncState.value = SyncUiState.Success(
                    "Connected to ${saved.name} (${saved.liveCount} live, ${saved.movieCount} movies, ${saved.seriesCount} series)"
                )
                onConnected()
            }.onFailure { err ->
                _syncState.value = SyncUiState.Error(
                    err.message ?: "Unable to connect to Xtream Codes portal."
                )
            }
        }
    }

    fun connectM3uProvider(
        profileName: String,
        playlistUrl: String,
        epgUrl: String,
        username: String,
        password: String,
        customUserAgent: String,
        onConnected: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _syncState.value = SyncUiState.Syncing("Fetching M3U playlist…")
            runCatching {
                repository.addAndSyncM3uProvider(
                    profileName = profileName,
                    rawPlaylistUrl = playlistUrl,
                    rawEpgUrl = epgUrl,
                    username = username,
                    password = password,
                    customUserAgent = customUserAgent,
                    onStatus = { status -> _syncState.value = SyncUiState.Syncing(status) }
                )
            }.onSuccess { saved ->
                resetCategoryFilters()
                _syncState.value = SyncUiState.Success(
                    "Loaded ${saved.name} (${saved.liveCount} live, ${saved.movieCount} movies, ${saved.seriesCount} series)"
                )
                onConnected()
            }.onFailure { err ->
                _syncState.value = SyncUiState.Error(
                    err.message ?: "Unable to load M3U playlist."
                )
            }
        }
    }

    fun syncActiveProvider() {
        val provider = activeProvider.value ?: return
        syncProvider(provider)
    }

    fun syncProvider(provider: ProviderProfileEntity) {
        viewModelScope.launch {
            _syncState.value = SyncUiState.Syncing("Refreshing ${provider.name}…")
            runCatching {
                repository.syncProvider(provider) { status ->
                    _syncState.value = SyncUiState.Syncing(status)
                }
            }.onSuccess { updated ->
                _syncState.value = SyncUiState.Success(
                    "Synced ${updated.liveCount} live channels, ${updated.movieCount} movies, ${updated.seriesCount} series"
                )
            }.onFailure { err ->
                _syncState.value = SyncUiState.Error(err.message ?: "Sync failed.")
            }
        }
    }

    fun switchProvider(providerId: Long) {
        viewModelScope.launch {
            repository.setActiveProvider(providerId)
            resetCategoryFilters()
        }
    }

    fun deleteProvider(providerId: Long) {
        viewModelScope.launch {
            repository.deleteProvider(providerId)
            resetCategoryFilters()
        }
    }

    fun toggleFavorite(item: ChannelItemEntity) {
        viewModelScope.launch {
            repository.toggleFavorite(item.compositeId, item.isFavorite)
            val current = _currentPlayback.value
            if (current != null && current.compositeId == item.compositeId) {
                _currentPlayback.value = current.copy(isFavorite = !item.isFavorite)
            }
        }
    }

    fun toggleCurrentPlaybackFavorite() {
        val current = _currentPlayback.value ?: return
        if (current.providerId <= 0L) return
        viewModelScope.launch {
            repository.toggleFavorite(current.compositeId, current.isFavorite)
            _currentPlayback.value = current.copy(isFavorite = !current.isFavorite)
        }
    }

    fun openMovieDetails(movie: ChannelItemEntity) {
        _selectedMovie.value = movie
        val provider = activeProvider.value
        if (provider != null && provider.type == ProviderType.XTREAM) {
            _vodDetailState.value = VodDetailUiState.Loading
            viewModelScope.launch {
                runCatching {
                    repository.loadXtreamVodDetail(provider, movie.remoteId)
                }.onSuccess { detail ->
                    _vodDetailState.value = VodDetailUiState.Success(detail)
                }.onFailure { err ->
                    _vodDetailState.value = VodDetailUiState.Error(
                        err.message ?: "Could not fetch movie metadata."
                    )
                }
            }
        } else {
            _vodDetailState.value = VodDetailUiState.Idle
        }
    }

    fun dismissMovieDetails() {
        _selectedMovie.value = null
        _vodDetailState.value = VodDetailUiState.Idle
    }

    fun openSeriesDetails(series: ChannelItemEntity) {
        _selectedSeries.value = series
        val provider = activeProvider.value
        if (provider != null && provider.type == ProviderType.XTREAM) {
            _seriesDetailState.value = SeriesDetailUiState.Loading
            viewModelScope.launch {
                runCatching {
                    repository.loadXtreamSeriesDetail(provider, series.remoteId)
                }.onSuccess { detail ->
                    _seriesDetailState.value = SeriesDetailUiState.Success(detail)
                }.onFailure { err ->
                    _seriesDetailState.value = SeriesDetailUiState.Error(
                        err.message ?: "Could not load episodes for this series."
                    )
                }
            }
        } else if (series.streamUrl.isNotBlank()) {
            // M3U single series stream — play directly
            playItem(series)
            _selectedSeries.value = null
        } else {
            _seriesDetailState.value = SeriesDetailUiState.Error("No playable episodes available.")
        }
    }

    fun dismissSeriesDetails() {
        _selectedSeries.value = null
        _seriesDetailState.value = SeriesDetailUiState.Idle
    }

    fun playItem(item: ChannelItemEntity, queue: List<ChannelItemEntity> = emptyList()) {
        viewModelScope.launch {
            val resumeMs = if (item.mediaKind == MediaKind.LIVE) {
                0L
            } else {
                repository.getResumePosition(item.compositeId)
            }
            val playback = item.toPlaybackItem(startPositionMs = resumeMs)
            _playerChannelQueue.value = if (item.mediaKind == MediaKind.LIVE) {
                (queue.ifEmpty { liveChannels.value }).map { it.toPlaybackItem() }
            } else {
                emptyList()
            }
            _currentPlayback.value = playback
            loadEpgForPlayback(playback)
        }
    }

    fun playSeriesEpisode(series: ChannelItemEntity, episode: XtreamEpisodeDto) {
        val provider = activeProvider.value ?: return
        viewModelScope.launch {
            val epCompositeId = "${provider.id}:EPISODE:${series.remoteId}:${episode.id}"
            val resumeMs = repository.getResumePosition(epCompositeId)
            val streamUrl = UrlValidator.buildXtreamSeriesEpisodeUrl(
                baseUrl = provider.serverUrl,
                username = provider.username,
                password = provider.password,
                episodeId = episode.id,
                extension = episode.containerExtension
            )
            val playback = PlaybackItem(
                compositeId = epCompositeId,
                providerId = provider.id,
                remoteId = episode.id,
                mediaKind = MediaKind.SERIES,
                title = "${series.name} • S${episode.seasonNumber}E${episode.episodeNum}",
                subtitle = episode.title,
                logoUrl = episode.coverUrl.ifBlank { series.logoUrl },
                streamUrl = streamUrl,
                customUserAgent = provider.customUserAgent,
                startPositionMs = resumeMs
            )
            _playerChannelQueue.value = emptyList()
            _currentPlayback.value = playback
            _activeChannelEpg.value = emptyList()
        }
    }

    fun playFromHistory(entry: WatchHistoryEntity) {
        val playback = entry.toPlaybackItem()
        _playerChannelQueue.value = if (entry.mediaKind == MediaKind.LIVE) {
            liveChannels.value.map { it.toPlaybackItem() }
        } else {
            emptyList()
        }
        _currentPlayback.value = playback
        loadEpgForPlayback(playback)
    }

    fun playDirectStreamUrl(
        rawUrl: String,
        title: String,
        customUserAgent: String,
        onError: (String) -> Unit
    ) {
        val validUrl = UrlValidator.normalizeHttpUrl(rawUrl)
        if (validUrl == null) {
            onError("Enter a valid http:// or https:// stream URL (.m3u8, .mpd, .ts, .mp4).")
            return
        }
        val cleanTitle = title.trim().ifBlank {
            validUrl.substringAfterLast('/').substringBefore('?').ifBlank { "Direct Stream" }
        }
        val isLikelyVod = validUrl.substringBefore('?').lowercase().let {
            it.endsWith(".mp4") || it.endsWith(".mkv") || it.endsWith(".webm") || it.endsWith(".avi")
        }
        val playback = PlaybackItem(
            compositeId = "direct:${validUrl.hashCode()}",
            providerId = 0L,
            remoteId = validUrl.hashCode().toString(),
            mediaKind = if (isLikelyVod) MediaKind.MOVIE else MediaKind.LIVE,
            title = cleanTitle,
            subtitle = "Direct Stream",
            streamUrl = validUrl,
            customUserAgent = customUserAgent.trim()
        )
        _playerChannelQueue.value = emptyList()
        _currentPlayback.value = playback
        _activeChannelEpg.value = emptyList()
    }

    fun switchToQueuedChannel(item: PlaybackItem) {
        _currentPlayback.value = item
        loadEpgForPlayback(item)
    }

    fun zapChannel(delta: Int) {
        val queue = _playerChannelQueue.value
        val current = _currentPlayback.value ?: return
        if (queue.size < 2) return
        val idx = queue.indexOfFirst { it.compositeId == current.compositeId }
        val nextIdx = if (idx < 0) 0 else (idx + delta + queue.size) % queue.size
        val next = queue[nextIdx]
        _currentPlayback.value = next
        loadEpgForPlayback(next)
    }

    fun closePlayer() {
        _currentPlayback.value = null
        _activeChannelEpg.value = emptyList()
    }

    fun saveWatchProgress(item: PlaybackItem, positionMs: Long, durationMs: Long) {
        viewModelScope.launch {
            repository.recordWatchHistory(
                WatchHistoryEntity(
                    itemCompositeId = item.compositeId,
                    providerId = item.providerId,
                    mediaKind = item.mediaKind,
                    title = item.title,
                    subtitle = item.subtitle,
                    logoUrl = item.logoUrl,
                    streamUrl = item.streamUrl,
                    fallbackStreamUrl = item.fallbackStreamUrl,
                    customUserAgent = item.customUserAgent,
                    customReferrer = item.customReferrer,
                    positionMs = if (item.isLive) 0L else positionMs.coerceAtLeast(0L),
                    durationMs = if (item.isLive) 0L else durationMs.coerceAtLeast(0L),
                    watchedAtMs = System.currentTimeMillis()
                )
            )
        }
    }

    fun clearWatchHistory() {
        viewModelScope.launch { repository.clearWatchHistory() }
    }

    fun setLiveStreamFormat(format: String) {
        viewModelScope.launch {
            repository.updateLiveStreamFormat(format)
            // Re-sync active Xtream provider so URLs pick up the new stream format
            val provider = activeProvider.value
            if (provider != null && provider.type == ProviderType.XTREAM) {
                syncProvider(provider)
            }
        }
    }

    fun setAutoFallback(enabled: Boolean) {
        viewModelScope.launch { repository.updateAutoFallback(enabled) }
    }

    fun setPreferHardwareDecoder(enabled: Boolean) {
        viewModelScope.launch { repository.updateHardwareDecoder(enabled) }
    }

    fun setDefaultUserAgent(ua: String) {
        viewModelScope.launch { repository.updateDefaultUserAgent(ua) }
    }

    fun setLiveGridLayout(grid: Boolean) {
        viewModelScope.launch { repository.updateLiveGridLayout(grid) }
    }

    private fun loadEpgForPlayback(item: PlaybackItem) {
        if (!item.isLive) {
            _activeChannelEpg.value = emptyList()
            return
        }
        val provider = activeProvider.value ?: return
        viewModelScope.launch {
            val channelStub = ChannelItemEntity(
                compositeId = item.compositeId,
                providerId = item.providerId,
                remoteId = item.remoteId,
                mediaKind = item.mediaKind,
                name = item.title,
                categoryId = "",
                categoryName = item.subtitle,
                streamUrl = item.streamUrl,
                epgChannelId = item.epgChannelId
            )
            _activeChannelEpg.value = repository.loadShortEpgForChannel(provider, channelStub)
        }
    }

    private fun resetCategoryFilters() {
        _liveSelectedCategory.value = ""
        _liveSearchQuery.value = ""
        _movieSelectedCategory.value = ""
        _movieSearchQuery.value = ""
        _seriesSelectedCategory.value = ""
        _seriesSearchQuery.value = ""
    }

    companion object {
        fun factory(repository: IptvRepository): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return NovaTvViewModel(repository) as T
                }
            }
    }
}
