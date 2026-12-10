package com.np.process.domain

import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime

class TimeProvider(
    private val clock: Clock,
) {
    fun currentInstant(): Instant = clock.instant()

    fun currentDate(): LocalDate = LocalDate.now(clock)

    fun currentTime(): LocalTime = LocalTime.now(clock)
}
