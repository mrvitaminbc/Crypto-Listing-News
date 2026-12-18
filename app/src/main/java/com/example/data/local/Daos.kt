package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface NewsDao {
  @Query("SELECT * FROM listing_news ORDER BY publishedAtMillis DESC, pumpScore DESC LIMIT 300")
  fun observeAllNews(): Flow<List<NewsEntity>>

  @Query("SELECT * FROM listing_news WHERE id = :id LIMIT 1")
  fun observeNewsById(id: String): Flow<NewsEntity?>

  @Query("SELECT * FROM listing_news WHERE id = :id LIMIT 1")
  suspend fun getNewsById(id: String): NewsEntity?

  @Query("SELECT id FROM listing_news WHERE isBookmarked = 1")
  suspend fun getBookmarkedIds(): List<String>

  @Query("SELECT id FROM listing_news WHERE isNotified = 1")
  suspend fun getNotifiedIds(): List<String>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertAll(items: List<NewsEntity>)

  @Query("UPDATE listing_news SET isBookmarked = :bookmarked WHERE id = :id")
  suspend fun setBookmarked(id: String, bookmarked: Boolean)

  @Query("UPDATE listing_news SET isNotified = 1 WHERE id IN (:ids)")
  suspend fun markNotified(ids: List<String>)

  @Query("DELETE FROM listing_news WHERE isBookmarked = 0 AND fetchedAtMillis < :olderThanMillis")
  suspend fun pruneOldNews(olderThanMillis: Long)
}

@Dao
interface WatchlistDao {
  @Query("SELECT * FROM watchlist_tokens ORDER BY addedAtMillis DESC")
  fun observeWatchlist(): Flow<List<WatchlistEntity>>

  @Query("SELECT symbol FROM watchlist_tokens")
  suspend fun getAllSymbols(): List<String>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun addToken(entity: WatchlistEntity)

  @Query("DELETE FROM watchlist_tokens WHERE symbol = :symbol")
  suspend fun removeToken(symbol: String)
}

@Dao
interface SourceStatusDao {
  @Query("SELECT * FROM source_statuses")
  fun observeStatuses(): Flow<List<SourceStatusEntity>>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertAll(statuses: List<SourceStatusEntity>)
}

@Dao
interface CustomSourceDao {
  @Query("SELECT * FROM custom_sources ORDER BY addedAtMillis DESC")
  fun observeCustomSources(): Flow<List<CustomSourceEntity>>

  @Query("SELECT * FROM custom_sources ORDER BY addedAtMillis DESC")
  suspend fun getAllCustomSources(): List<CustomSourceEntity>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsert(entity: CustomSourceEntity)

  @Query("UPDATE custom_sources SET isEnabled = :enabled WHERE id = :id")
  suspend fun setEnabled(id: String, enabled: Boolean)

  @Query("DELETE FROM custom_sources WHERE id = :id")
  suspend fun deleteById(id: String)
}
