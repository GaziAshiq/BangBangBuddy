package com.drafteye.mlbb.feature.draft.engine

enum class Side(val label: String) {
    BLUE("Blue"),
    RED("Red"),
    ;

    val opponent: Side get() = if (this == BLUE) RED else BLUE
}
