package com.drafteye.mlbb.core.data.db

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface CounterDao {

    @Upsert
    suspend fun upsertAll(rows: List<CounterEntity>)

    @Query("SELECT * FROM counters WHERE heroId = :heroId AND kind = :kind ORDER BY score DESC")
    fun observeByHeroAndKind(heroId: Int, kind: String): Flow<List<CounterEntity>>

    @Query("SELECT * FROM counters WHERE heroId = :heroId ORDER BY kind, score DESC")
    fun observeByHero(heroId: Int): Flow<List<CounterEntity>>

    @Query("SELECT * FROM counters WHERE kind = :kind")
    suspend fun allByKind(kind: String): List<CounterEntity>

    @Query("SELECT * FROM counters")
    fun observeAll(): Flow<List<CounterEntity>>

    @Query("SELECT * FROM counters WHERE heroId = :heroId AND kind = :kind")
    suspend fun snapshotByHeroAndKind(heroId: Int, kind: String): List<CounterEntity>

    @Query("DELETE FROM counters WHERE heroId = :heroId AND kind = :kind")
    suspend fun deleteByHeroAndKind(heroId: Int, kind: String)

    @Query("DELETE FROM counters")
    suspend fun clear()
}
