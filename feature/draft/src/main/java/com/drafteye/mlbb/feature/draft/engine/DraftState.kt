package com.drafteye.mlbb.feature.draft.engine

/**
 * Immutable snapshot of an in-progress draft. Phase transitions are pure:
 * [applyChoice] appends to the current slot; [advance] moves phase forward
 * iff the current phase's quota is satisfied. The VM calls these as a pair.
 *
 * Pick order (1-2-2-2-2-1 snake): PICK1 = Blue×1, PICK2 = Red×2,
 * PICK3 = Blue×2, PICK4 = Red×2, PICK5 = Blue×2, PICK6 = Red×1.
 *
 * Ban phases: blind/simultaneous in spirit, but presented as alternating turns
 * starting with Blue. Both sides may ban the same hero.
 */
data class DraftState(
    val rank: RankTier,
    val userSide: Side,
    val userLane: Lane,
    val phase: DraftPhase,
    val blueBans: List<String> = emptyList(),
    val redBans: List<String> = emptyList(),
    val bluePicks: List<String> = emptyList(),
    val redPicks: List<String> = emptyList(),
) {
    /** All hero names that may not be picked again. */
    val unavailable: Set<String>
        get() = (blueBans + redBans + bluePicks + redPicks).toSet()

    /** Whose turn it is given the phase + current slot counts. */
    val currentSide: Side
        get() = when (phase) {
            DraftPhase.SETUP, DraftPhase.COMPLETED -> userSide
            DraftPhase.BAN1 ->
                if (blueBans.size <= redBans.size) Side.BLUE else Side.RED
            DraftPhase.BAN2 -> {
                val b2 = blueBans.size - rank.ban1
                val r2 = redBans.size - rank.ban1
                if (b2 <= r2) Side.BLUE else Side.RED
            }
            DraftPhase.PICK1, DraftPhase.PICK3, DraftPhase.PICK5 -> Side.BLUE
            DraftPhase.PICK2, DraftPhase.PICK4, DraftPhase.PICK6 -> Side.RED
        }

    val isPhaseSatisfied: Boolean
        get() = when (phase) {
            DraftPhase.SETUP, DraftPhase.COMPLETED -> false
            DraftPhase.BAN1 ->
                blueBans.size == rank.ban1 && redBans.size == rank.ban1
            DraftPhase.BAN2 ->
                blueBans.size == rank.totalBansPerSide &&
                    redBans.size == rank.totalBansPerSide
            DraftPhase.PICK1 -> bluePicks.size == 1 && redPicks.isEmpty()
            DraftPhase.PICK2 -> bluePicks.size == 1 && redPicks.size == 2
            DraftPhase.PICK3 -> bluePicks.size == 3 && redPicks.size == 2
            DraftPhase.PICK4 -> bluePicks.size == 3 && redPicks.size == 4
            DraftPhase.PICK5 -> bluePicks.size == 5 && redPicks.size == 4
            DraftPhase.PICK6 -> bluePicks.size == 5 && redPicks.size == 5
        }

    /**
     * Append [heroName] to the current side's slot for the current phase.
     * Throws if [heroName] is already unavailable (picks must be unique and
     * cannot match any ban; same-side ban duplicates are also rejected).
     */
    fun applyChoice(heroName: String): DraftState {
        require(phase != DraftPhase.SETUP && phase != DraftPhase.COMPLETED) {
            "applyChoice called outside an active draft phase ($phase)"
        }
        val side = currentSide
        return if (phase.isBan) {
            val sameSide = if (side == Side.BLUE) blueBans else redBans
            require(heroName !in sameSide) {
                "$heroName already banned by $side"
            }
            require(heroName !in bluePicks && heroName !in redPicks) {
                "$heroName already picked"
            }
            if (side == Side.BLUE) copy(blueBans = blueBans + heroName)
            else copy(redBans = redBans + heroName)
        } else {
            require(heroName !in unavailable) {
                "$heroName is unavailable (banned or already picked)"
            }
            if (side == Side.BLUE) copy(bluePicks = bluePicks + heroName)
            else copy(redPicks = redPicks + heroName)
        }
    }

    /**
     * Advance phase iff the current phase's quota is satisfied; otherwise
     * return this. Throws on SETUP (caller must transition via VM start).
     */
    fun advance(): DraftState {
        if (phase == DraftPhase.SETUP) {
            throw IllegalStateException("Cannot advance from SETUP — call startDraft")
        }
        if (phase == DraftPhase.COMPLETED) return this
        if (!isPhaseSatisfied) return this
        val next = when (phase) {
            DraftPhase.BAN1 -> DraftPhase.BAN2
            DraftPhase.BAN2 -> DraftPhase.PICK1
            DraftPhase.PICK1 -> DraftPhase.PICK2
            DraftPhase.PICK2 -> DraftPhase.PICK3
            DraftPhase.PICK3 -> DraftPhase.PICK4
            DraftPhase.PICK4 -> DraftPhase.PICK5
            DraftPhase.PICK5 -> DraftPhase.PICK6
            DraftPhase.PICK6 -> DraftPhase.COMPLETED
            else -> phase
        }
        return copy(phase = next)
    }

    /**
     * Remove the most recently filled slot, regardless of phase. Used by the
     * long-press undo gesture. Returns this if no slots are filled.
     */
    fun clearLastChoice(): DraftState {
        // Latest pick first, then latest ban (alternating-aware reverse).
        if (phase != DraftPhase.SETUP && (bluePicks.isNotEmpty() || redPicks.isNotEmpty())) {
            // Determine which pick was last given the snake order.
            val picksDone = bluePicks.size + redPicks.size
            val rolledBackPhase = pickPhaseAfter(picksDone - 1)
            // Side of pick at 0-indexed position p:
            // p in 0..0 -> BLUE; 1..2 -> RED; 3..4 -> BLUE; 5..6 -> RED;
            // 7..8 -> BLUE; 9 -> RED
            val p = picksDone - 1
            val sideOfLast = when (p) {
                0, 3, 4, 7, 8 -> Side.BLUE
                1, 2, 5, 6, 9 -> Side.RED
                else -> Side.BLUE
            }
            return if (sideOfLast == Side.BLUE)
                copy(phase = rolledBackPhase, bluePicks = bluePicks.dropLast(1))
            else
                copy(phase = rolledBackPhase, redPicks = redPicks.dropLast(1))
        }
        if (phase != DraftPhase.SETUP && (blueBans.isNotEmpty() || redBans.isNotEmpty())) {
            // Bans: alternating, so "last" is whichever side has more.
            val rolledBackPhase = if (phase == DraftPhase.PICK1) DraftPhase.BAN2 else phase
            val blueDone = blueBans.size
            val redDone = redBans.size
            return if (blueDone > redDone)
                copy(phase = rolledBackPhase, blueBans = blueBans.dropLast(1))
            else
                copy(phase = rolledBackPhase, redBans = redBans.dropLast(1))
        }
        return this
    }

    /** Maps a 0-indexed pick count back to the phase that contains that pick. */
    private fun pickPhaseAfter(pickIndex: Int): DraftPhase = when (pickIndex) {
        0 -> DraftPhase.PICK1
        1, 2 -> DraftPhase.PICK2
        3, 4 -> DraftPhase.PICK3
        5, 6 -> DraftPhase.PICK4
        7, 8 -> DraftPhase.PICK5
        9 -> DraftPhase.PICK6
        else -> phase
    }

    companion object {
        fun initial(rank: RankTier, side: Side, lane: Lane): DraftState =
            DraftState(rank = rank, userSide = side, userLane = lane, phase = DraftPhase.SETUP)
    }
}
