package com.drafteye.mlbb.core.data.db

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface HeroDao {

    @Upsert
    suspend fun upsertAll(rows: List<HeroEntity>)

    @Query("SELECT * FROM heroes WHERE rankLevel = :rankLevel ORDER BY winRate DESC")
    fun observeByRank(rankLevel: String): Flow<List<HeroEntity>>

    @Query("SELECT * FROM heroes WHERE rankLevel = :rankLevel AND roles LIKE '%' || :role || '%' ORDER BY winRate DESC")
    fun observeByRankAndRole(rankLevel: String, role: String): Flow<List<HeroEntity>>

    @Query("SELECT * FROM heroes GROUP BY heroId ORDER BY winRate DESC")
    fun observeAll(): Flow<List<HeroEntity>>

    @Query("SELECT * FROM heroes WHERE roles LIKE '%' || :role || '%' GROUP BY heroId ORDER BY winRate DESC")
    fun observeByRole(role: String): Flow<List<HeroEntity>>

    @Query("SELECT * FROM heroes WHERE heroId = :heroId LIMIT 1")
    suspend fun findById(heroId: Int): HeroEntity?

    @Query("SELECT * FROM heroes WHERE heroId = :heroId AND rankLevel = :rankLevel LIMIT 1")
    suspend fun findByIdAndRank(heroId: Int, rankLevel: String): HeroEntity?

    @Query("SELECT MAX(lastSyncedAt) FROM heroes WHERE rankLevel = :rankLevel")
    suspend fun latestSyncMillisForRank(rankLevel: String): Long?

    @Query("SELECT MAX(lastSyncedAt) FROM heroes")
    suspend fun latestSyncMillis(): Long?

    @Query("SELECT COUNT(*) FROM heroes WHERE rankLevel = :rankLevel")
    suspend fun countForRank(rankLevel: String): Int

    @Query("SELECT COUNT(*) FROM heroes")
    suspend fun count(): Int

    @Query("DELETE FROM heroes WHERE rankLevel = :rankLevel")
    suspend fun clearRank(rankLevel: String)

    @Query("DELETE FROM heroes")
    suspend fun clear()
}
