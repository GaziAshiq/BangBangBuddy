package com.drafteye.mlbb.feature.draft.engine

enum class DraftPhase {
    SETUP,
    BAN1,
    BAN2,
    PICK1,
    PICK2,
    PICK3,
    PICK4,
    PICK5,
    PICK6,
    COMPLETED,
    ;

    val isBan: Boolean get() = this == BAN1 || this == BAN2
    val isPick: Boolean get() = this == PICK1 || this == PICK2 || this == PICK3 ||
        this == PICK4 || this == PICK5 || this == PICK6
}
