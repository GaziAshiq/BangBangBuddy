package com.drafteye.mlbb.core.data.db

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface HeroDao {

    @Upsert
    suspend fun upsertAll(rows: List<HeroEntity>)

    @Query("SELECT * FROM heroes ORDER BY winRate DESC")
    fun observeAll(): Flow<List<HeroEntity>>

    @Query("SELECT * FROM heroes WHERE roles LIKE '%' || :role || '%' ORDER BY winRate DESC")
    fun observeByRole(role: String): Flow<List<HeroEntity>>

    @Query("SELECT * FROM heroes WHERE heroId = :heroId LIMIT 1")
    suspend fun findById(heroId: Int): HeroEntity?

    @Query("SELECT MAX(lastSyncedAt) FROM heroes")
    suspend fun latestSyncMillis(): Long?

    @Query("SELECT COUNT(*) FROM heroes")
    suspend fun count(): Int

    @Query("DELETE FROM heroes")
    suspend fun clear()
}
