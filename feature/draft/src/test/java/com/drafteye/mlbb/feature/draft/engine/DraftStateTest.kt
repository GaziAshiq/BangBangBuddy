package com.drafteye.mlbb.feature.draft.engine

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class DraftStateTest {

    private fun startBan1(rank: RankTier = RankTier.MYTHIC): DraftState =
        DraftState.initial(rank, Side.BLUE, Lane.JUNGLE)
            .copy(phase = DraftPhase.BAN1)

    @Test
    fun `mythic full simulation walks setup to completed with correct counts`() {
        var s = startBan1(RankTier.MYTHIC)
        // BAN1: 3 each side, alternating BLUE first.
        val ban1Names = listOf("B1", "R1", "B2", "R2", "B3", "R3")
        ban1Names.forEach { s = s.applyChoice(it).advance() }
        assertEquals(DraftPhase.BAN2, s.phase)
        assertEquals(listOf("B1", "B2", "B3"), s.blueBans)
        assertEquals(listOf("R1", "R2", "R3"), s.redBans)

        // BAN2: 2 each side.
        listOf("B4", "R4", "B5", "R5").forEach { s = s.applyChoice(it).advance() }
        assertEquals(DraftPhase.PICK1, s.phase)
        assertEquals(5, s.blueBans.size)
        assertEquals(5, s.redBans.size)

        // Picks: 1-2-2-2-2-1.
        listOf("BP1").forEach { s = s.applyChoice(it).advance() }
        assertEquals(DraftPhase.PICK2, s.phase)
        listOf("RP1", "RP2").forEach { s = s.applyChoice(it).advance() }
        assertEquals(DraftPhase.PICK3, s.phase)
        listOf("BP2", "BP3").forEach { s = s.applyChoice(it).advance() }
        listOf("RP3", "RP4").forEach { s = s.applyChoice(it).advance() }
        listOf("BP4", "BP5").forEach { s = s.applyChoice(it).advance() }
        listOf("RP5").forEach { s = s.applyChoice(it).advance() }
        assertEquals(DraftPhase.COMPLETED, s.phase)
        assertEquals(5, s.bluePicks.size)
        assertEquals(5, s.redPicks.size)
    }

    @Test
    fun `epic skips structurally — fewer ban1 slots before ban2`() {
        var s = startBan1(RankTier.EPIC)
        // Epic: ban1=1, ban2=2 → 3 bans per side total.
        listOf("B1", "R1").forEach { s = s.applyChoice(it).advance() }
        assertEquals(DraftPhase.BAN2, s.phase)
        listOf("B2", "R2", "B3", "R3").forEach { s = s.applyChoice(it).advance() }
        assertEquals(DraftPhase.PICK1, s.phase)
    }

    @Test
    fun `applyChoice rejects already-picked hero in pick phase`() {
        var s = startBan1()
        listOf("X", "R1", "B2", "R2", "B3", "R3").forEach { s = s.applyChoice(it).advance() }
        listOf("B4", "R4", "B5", "R5").forEach { s = s.applyChoice(it).advance() }
        // Now PICK1; "X" was banned, can't be picked.
        assertThrows(IllegalArgumentException::class.java) { s.applyChoice("X") }
    }

    @Test
    fun `same hero may be banned by both sides`() {
        var s = startBan1()
        s = s.applyChoice("Franco").advance()  // blue bans Franco
        // Now red's turn — should be allowed to also ban Franco.
        s = s.applyChoice("Franco").advance()
        assertEquals(listOf("Franco"), s.blueBans)
        assertEquals(listOf("Franco"), s.redBans)
    }

    @Test
    fun `currentSide alternates within ban phases`() {
        var s = startBan1()
        assertEquals(Side.BLUE, s.currentSide)
        s = s.applyChoice("B1")
        assertEquals(Side.RED, s.currentSide)
        s = s.applyChoice("R1").advance()
        assertEquals(Side.BLUE, s.currentSide)
    }

    @Test
    fun `advance is no-op until phase quota satisfied`() {
        var s = startBan1()
        s = s.applyChoice("B1")
        // BAN1 needs both sides to ban 3; only 1 in.
        val sBefore = s.advance()
        assertEquals(DraftPhase.BAN1, sBefore.phase)
    }

    @Test
    fun `advance throws from SETUP`() {
        val s = DraftState.initial(RankTier.MYTHIC, Side.BLUE, Lane.ANY)
        assertThrows(IllegalStateException::class.java) { s.advance() }
    }

    @Test
    fun `clearLastChoice removes most recent pick`() {
        var s = startBan1()
        // Fill all bans.
        listOf("B1", "R1", "B2", "R2", "B3", "R3", "B4", "R4", "B5", "R5")
            .forEach { s = s.applyChoice(it).advance() }
        assertEquals(DraftPhase.PICK1, s.phase)
        s = s.applyChoice("BP1").advance()
        assertEquals(DraftPhase.PICK2, s.phase)
        s = s.clearLastChoice()
        assertEquals(DraftPhase.PICK1, s.phase)
        assertTrue(s.bluePicks.isEmpty())
    }
}
