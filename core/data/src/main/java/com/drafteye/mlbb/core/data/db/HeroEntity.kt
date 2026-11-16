package com.drafteye.mlbb.core.data.db

import androidx.room.Entity
import kotlinx.serialization.Serializable

@Serializable
@Entity(
    tableName = "heroes",
    primaryKeys = ["heroId", "rankLevel"],
)
data class HeroEntity(
    val heroId: Int,
    val rankLevel: String,      // e.g. "ALL", "EPIC", "LEGEND", "MYTHIC", "MYTHICAL_HONOR"
    val name: String,
    val imageUrl: String,
    val winRate: Double,
    val pickRate: Double,
    val banRate: Double,
    val roles: String,          // csv, e.g. "Mage,Support"
    val tier: String,           // S / A / B / C / D
    val lastSyncedAt: Long,     // epoch millis
)
