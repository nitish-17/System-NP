package com.np.process.domain

import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.isActive
import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

class TimeProvider(
    private val clock: Clock,
) {
    fun currentInstant(): Instant = clock.instant()

    fun currentDate(): LocalDate = LocalDate.now(clock)

    fun currentTime(): LocalTime = LocalTime.now(clock)

    fun zoneId(): ZoneId = clock.zone

    fun observeCurrentDate(): Flow<LocalDate> =
        flow {
            while (currentCoroutineContext().isActive) {
                val now = clock.instant().atZone(clock.zone)
                val today = now.toLocalDate()
                emit(today)
                val nextMidnight = today.plusDays(1).atStartOfDay(clock.zone).toInstant()
                val delayMillis = Duration.between(now.toInstant(), nextMidnight).toMillis().coerceAtLeast(1_000L)
                delay(delayMillis)
            }
        }.distinctUntilChanged()
}
