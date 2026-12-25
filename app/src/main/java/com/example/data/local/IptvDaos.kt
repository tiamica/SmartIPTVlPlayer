package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface ProviderDao {
    @Query("SELECT * FROM provider_profiles ORDER BY isActive DESC, id DESC")
    fun observeAllProviders(): Flow<List<ProviderProfileEntity>>

    @Query("SELECT * FROM provider_profiles WHERE isActive = 1 LIMIT 1")
    fun observeActiveProvider(): Flow<ProviderProfileEntity?>

    @Query("SELECT * FROM provider_profiles WHERE id = :id LIMIT 1")
    suspend fun getProviderById(id: Long): ProviderProfileEntity?

    @Query("SELECT * FROM provider_profiles WHERE isActive = 1 LIMIT 1")
    suspend fun getActiveProvider(): ProviderProfileEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProvider(provider: ProviderProfileEntity): Long

    @Update
    suspend fun updateProvider(provider: ProviderProfileEntity)

    @Query("UPDATE provider_profiles SET isActive = 0")
    suspend fun clearActiveFlags()

    @Query("UPDATE provider_profiles SET isActive = 1 WHERE id = :id")
    suspend fun setActiveProvider(id: Long)

    @Query("DELETE FROM provider_profiles WHERE id = :id")
    suspend fun deleteProvider(id: Long)
}

@Dao
interface CategoryDao {
    @Query(
        "SELECT * FROM categories WHERE providerId = :providerId AND mediaKind = :mediaKind ORDER BY sortOrder ASC, name ASC"
    )
    fun observeCategories(providerId: Long, mediaKind: String): Flow<List<CategoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(categories: List<CategoryEntity>)

    @Query("DELETE FROM categories WHERE providerId = :providerId")
    suspend fun deleteForProvider(providerId: Long)
}

@Dao
interface ChannelDao {
    @Query(
        """
        SELECT * FROM channel_items
        WHERE providerId = :providerId
          AND mediaKind = :mediaKind
          AND (:categoryId = '' OR categoryId = :categoryId)
          AND (:query = '' OR name LIKE '%' || :query || '%' OR categoryName LIKE '%' || :query || '%')
        ORDER BY CASE WHEN channelNumber > 0 THEN channelNumber ELSE 999999 END ASC, name ASC
        LIMIT 800
        """
    )
    fun observeItems(
        providerId: Long,
        mediaKind: String,
        categoryId: String,
        query: String
    ): Flow<List<ChannelItemEntity>>

    @Query(
        """
        SELECT * FROM channel_items
        WHERE providerId = :providerId AND isFavorite = 1
        ORDER BY mediaKind ASC, name ASC
        """
    )
    fun observeFavorites(providerId: Long): Flow<List<ChannelItemEntity>>

    @Query("SELECT compositeId FROM channel_items WHERE providerId = :providerId AND isFavorite = 1")
    suspend fun getFavoriteIds(providerId: Long): List<String>

    @Query("SELECT * FROM channel_items WHERE compositeId = :compositeId LIMIT 1")
    suspend fun getItemById(compositeId: String): ChannelItemEntity?

    @Query("UPDATE channel_items SET isFavorite = :isFavorite WHERE compositeId = :compositeId")
    suspend fun setFavorite(compositeId: String, isFavorite: Boolean)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<ChannelItemEntity>)

    @Query("DELETE FROM channel_items WHERE providerId = :providerId")
    suspend fun deleteForProvider(providerId: Long)
}

@Dao
interface EpgDao {
    @Query(
        """
        SELECT * FROM epg_programs
        WHERE providerId = :providerId AND endTimeMs > :nowMs AND startTimeMs < :horizonMs
        ORDER BY startTimeMs ASC
        """
    )
    fun observeActivePrograms(
        providerId: Long,
        nowMs: Long,
        horizonMs: Long
    ): Flow<List<EpgProgramEntity>>

    @Query(
        """
        SELECT * FROM epg_programs
        WHERE providerId = :providerId AND epgChannelId = :epgChannelId AND endTimeMs > :nowMs
        ORDER BY startTimeMs ASC
        LIMIT 8
        """
    )
    suspend fun getProgramsForChannel(
        providerId: Long,
        epgChannelId: String,
        nowMs: Long
    ): List<EpgProgramEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(programs: List<EpgProgramEntity>)

    @Query("DELETE FROM epg_programs WHERE providerId = :providerId")
    suspend fun deleteForProvider(providerId: Long)

    @Query("DELETE FROM epg_programs WHERE providerId = :providerId AND epgChannelId = :epgChannelId")
    suspend fun deleteForChannel(providerId: Long, epgChannelId: String)
}

@Dao
interface WatchHistoryDao {
    @Query("SELECT * FROM watch_history ORDER BY watchedAtMs DESC LIMIT 40")
    fun observeHistory(): Flow<List<WatchHistoryEntity>>

    @Query("SELECT * FROM watch_history WHERE itemCompositeId = :compositeId LIMIT 1")
    suspend fun getHistoryEntry(compositeId: String): WatchHistoryEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entry: WatchHistoryEntity)

    @Query("DELETE FROM watch_history WHERE itemCompositeId = :compositeId")
    suspend fun deleteEntry(compositeId: String)

    @Query("DELETE FROM watch_history WHERE providerId = :providerId")
    suspend fun deleteForProvider(providerId: Long)

    @Query("DELETE FROM watch_history")
    suspend fun clearAll()
}
