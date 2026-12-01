package com.example.mintline.data.provider

import org.junit.Assert.assertEquals
import org.junit.Test

class EspnSummaryRoutingTest {
    @Test fun canonicalYouthCompetitionsResolveThroughEspnAll() {
        assertEquals("all", espnSummaryLeague("af.587"))
        assertEquals("all", espnSummaryLeague("af.950"))
        assertEquals("all", espnSummaryLeague("s365.5582"))
    }
    @Test fun espnLeagueSlugsRemainUnchanged() {
        assertEquals("eng.1", espnSummaryLeague("eng.1"))
        assertEquals("fifa.world.u17", espnSummaryLeague("fifa.world.u17"))
        assertEquals("all", espnSummaryLeague("other"))
    }
}
