package com.example.mintline.notifications

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class KickoffReminderTimingTest {
    @Test fun schedulesFifteenMinutesBeforeKickoff() {
        assertEquals(1_100_000L, kickoffReminderAt(2_000_000, 100_000, 0))
    }
    @Test fun choosingTeamInsideReminderWindowAlertsImmediately() {
        assertEquals(1_501_000L, kickoffReminderAt(2_000_000, 1_500_000, 0))
    }
    @Test fun ignoresStartedMatchesAndAlreadyDeliveredReminder() {
        assertNull(kickoffReminderAt(2_000_000, 2_000_000, 0))
        assertNull(kickoffReminderAt(2_000_000, 100_000, 2_000_000))
    }
    @Test fun changedKickoffAllowsNewReminder() {
        assertEquals(1_100_000L, kickoffReminderAt(2_000_000, 100_000, 1_000_000))
    }
}
