package com.example.ui.viewmodel

import com.example.data.local.ChannelItemEntity
import com.example.data.local.MediaKind
import com.example.data.local.WatchHistoryEntity
import com.example.data.network.XtreamSeriesDetail
import com.example.data.network.XtreamVodDetail

data class PlaybackItem(
    val compositeId: String,
    val providerId: Long,
    val remoteId: String,
    val mediaKind: String,
    val title: String,
    val subtitle: String = "",
    val logoUrl: String = "",
    val streamUrl: String,
    val fallbackStreamUrl: String = "",
    val customUserAgent: String = "",
    val customReferrer: String = "",
    val epgChannelId: String = "",
    val isFavorite: Boolean = false,
    val startPositionMs: Long = 0L
) {
    val isLive: Boolean get() = mediaKind == MediaKind.LIVE
}

fun ChannelItemEntity.toPlaybackItem(startPositionMs: Long = 0L): PlaybackItem = PlaybackItem(
    compositeId = compositeId,
    providerId = providerId,
    remoteId = remoteId,
    mediaKind = mediaKind,
    title = name,
    subtitle = categoryName,
    logoUrl = logoUrl,
    streamUrl = streamUrl,
    fallbackStreamUrl = fallbackStreamUrl,
    customUserAgent = customUserAgent,
    customReferrer = customReferrer,
    epgChannelId = epgChannelId,
    isFavorite = isFavorite,
    startPositionMs = startPositionMs
)

fun WatchHistoryEntity.toPlaybackItem(): PlaybackItem = PlaybackItem(
    compositeId = itemCompositeId,
    providerId = providerId,
    remoteId = itemCompositeId.substringAfterLast(':'),
    mediaKind = mediaKind,
    title = title,
    subtitle = subtitle,
    logoUrl = logoUrl,
    streamUrl = streamUrl,
    fallbackStreamUrl = fallbackStreamUrl,
    customUserAgent = customUserAgent,
    customReferrer = customReferrer,
    startPositionMs = if (mediaKind == MediaKind.LIVE) 0L else positionMs
)

sealed interface SyncUiState {
    data object Idle : SyncUiState
    data class Syncing(val message: String) : SyncUiState
    data class Error(val message: String) : SyncUiState
    data class Success(val message: String) : SyncUiState
}

sealed interface SeriesDetailUiState {
    data object Idle : SeriesDetailUiState
    data object Loading : SeriesDetailUiState
    data class Success(val detail: XtreamSeriesDetail) : SeriesDetailUiState
    data class Error(val message: String) : SeriesDetailUiState
}

sealed interface VodDetailUiState {
    data object Idle : VodDetailUiState
    data object Loading : VodDetailUiState
    data class Success(val detail: XtreamVodDetail) : VodDetailUiState
    data class Error(val message: String) : VodDetailUiState
}

data class TrackOption(
    val groupIndex: Int,
    val trackIndex: Int,
    val label: String,
    val detail: String,
    val isSelected: Boolean
)

enum class AspectResizeOption(val label: String) {
    FIT("Fit"),
    FILL("Fill"),
    ZOOM("Zoom"),
    FIXED_WIDTH("16:9")
}
