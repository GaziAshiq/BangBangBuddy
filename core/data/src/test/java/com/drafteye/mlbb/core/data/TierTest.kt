package com.drafteye.mlbb.core.data

import com.drafteye.mlbb.core.model.Tier
import org.junit.Assert.assertEquals
import org.junit.Test

class TierTest {
    @Test fun `thresholds assign tiers at boundaries`() {
        assertEquals(Tier.S, Tier.fromWinRatePercent(54.0))
        assertEquals(Tier.S, Tier.fromWinRatePercent(60.0))
        assertEquals(Tier.A, Tier.fromWinRatePercent(53.99))
        assertEquals(Tier.A, Tier.fromWinRatePercent(52.0))
        assertEquals(Tier.B, Tier.fromWinRatePercent(51.99))
        assertEquals(Tier.B, Tier.fromWinRatePercent(50.0))
        assertEquals(Tier.C, Tier.fromWinRatePercent(49.99))
        assertEquals(Tier.C, Tier.fromWinRatePercent(48.0))
        assertEquals(Tier.D, Tier.fromWinRatePercent(47.99))
        assertEquals(Tier.D, Tier.fromWinRatePercent(0.0))
    }
}
