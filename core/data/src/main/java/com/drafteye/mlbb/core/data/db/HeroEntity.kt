package com.drafteye.mlbb.core.data.db

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "heroes")
data class HeroEntity(
    @PrimaryKey val heroId: Int,
    val name: String,
    val imageUrl: String,
    val winRate: Double,
    val pickRate: Double,
    val banRate: Double,
    val roles: String,          // csv, e.g. "Mage,Support"
    val tier: String,           // S / A / B / C / D
    val lastSyncedAt: Long,     // epoch millis
)
