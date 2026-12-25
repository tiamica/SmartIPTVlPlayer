package com.example.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

object ProviderType {
    const val XTREAM = "XTREAM"
    const val M3U = "M3U"
}

object MediaKind {
    const val LIVE = "LIVE"
    const val MOVIE = "MOVIE"
    const val SERIES = "SERIES"
}

@Entity(tableName = "provider_profiles")
data class ProviderProfileEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val type: String, // ProviderType.XTREAM or ProviderType.M3U
    val serverUrl: String, // Base URL for Xtream or Playlist URL for M3U
    val username: String = "",
    val password: String = "",
    val epgUrl: String = "",
    val customUserAgent: String = "",
    val isActive: Boolean = false,
    val accountStatus: String = "",
    val expDateEpochSec: Long = 0L,
    val activeConnections: Int = 0,
    val maxConnections: Int = 0,
    val liveCount: Int = 0,
    val movieCount: Int = 0,
    val seriesCount: Int = 0,
    val lastSyncedAt: Long = 0L
)

@Entity(
    tableName = "categories",
    indices = [Index(value = ["providerId", "mediaKind"])]
)
data class CategoryEntity(
    @PrimaryKey val compositeId: String, // "$providerId:$mediaKind:$categoryId"
    val providerId: Long,
    val categoryId: String,
    val mediaKind: String,
    val name: String,
    val sortOrder: Int = 0
)

@Entity(
    tableName = "channel_items",
    indices = [
        Index(value = ["providerId", "mediaKind", "categoryId"]),
        Index(value = ["providerId", "mediaKind", "isFavorite"]),
        Index(value = ["providerId", "epgChannelId"])
    ]
)
data class ChannelItemEntity(
    @PrimaryKey val compositeId: String, // "$providerId:$mediaKind:$remoteId"
    val providerId: Long,
    val remoteId: String,
    val mediaKind: String, // LIVE, MOVIE, SERIES
    val name: String,
    val categoryId: String,
    val categoryName: String,
    val streamUrl: String,
    val fallbackStreamUrl: String = "",
    val logoUrl: String = "",
    val epgChannelId: String = "",
    val containerExtension: String = "",
    val rating: String = "",
    val plot: String = "",
    val genre: String = "",
    val releaseYear: String = "",
    val cast: String = "",
    val director: String = "",
    val channelNumber: Int = 0,
    val customUserAgent: String = "",
    val customReferrer: String = "",
    val isFavorite: Boolean = false
)

@Entity(
    tableName = "epg_programs",
    indices = [Index(value = ["providerId", "epgChannelId", "startTimeMs"])]
)
data class EpgProgramEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val providerId: Long,
    val epgChannelId: String,
    val title: String,
    val description: String = "",
    val startTimeMs: Long,
    val endTimeMs: Long
)

@Entity(
    tableName = "watch_history",
    indices = [Index(value = ["watchedAtMs"])]
)
data class WatchHistoryEntity(
    @PrimaryKey val itemCompositeId: String,
    val providerId: Long,
    val mediaKind: String,
    val title: String,
    val subtitle: String = "",
    val logoUrl: String = "",
    val streamUrl: String,
    val fallbackStreamUrl: String = "",
    val customUserAgent: String = "",
    val customReferrer: String = "",
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val watchedAtMs: Long = System.currentTimeMillis()
)
