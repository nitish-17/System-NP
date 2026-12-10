package com.np.process.domain

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

class TimeProviderTest {
    @Test
    fun `returns deterministic instant and date from injected clock`() {
        val fixedInstant = Instant.parse("2026-12-01T16:00:00Z")
        val fixedClock = Clock.fixed(fixedInstant, ZoneOffset.UTC)
        val timeProvider = TimeProvider(fixedClock)

        assertEquals(fixedInstant, timeProvider.currentInstant())
        assertEquals(LocalDate.of(2026, 12, 1), timeProvider.currentDate())
    }
}
