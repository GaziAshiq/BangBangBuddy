package com.drafteye.mlbb.core.model

data class Hero(
    val heroId: Int,
    val name: String,
    val imageUrl: String,
    val winRate: Double,   // percent 0..100
    val pickRate: Double,  // percent
    val banRate: Double,   // percent
    val tier: Tier = Tier.fromWinRatePercent(winRate),
    val roles: List<String> = emptyList(),
    val counters: List<CounterRef> = emptyList(),
)

data class CounterRef(
    val heroId: Int,
    val name: String,
    val winRate: Double,
)

enum class Bigrank(val wireValue: String, val displayName: String) {
    ALL("101", "All"),
    EPIC("5", "Epic"),
    LEGEND("6", "Legend"),
    MYTHIC("7", "Mythic"),
    MYTHICAL_HONOR("8", "Mythical Honor"),
}

enum class DataPeriod(val sourceId: String, val days: Int) {
    ONE_DAY("2756567", 1),
    THREE_DAY("2756568", 3),
    SEVEN_DAY("2756569", 7),
    FIFTEEN_DAY("2756565", 15),
    THIRTY_DAY("2756570", 30),
    ;
    companion object { val Default: DataPeriod = SEVEN_DAY }
}
