package com.np.process.domain.hobbies

import com.np.process.domain.navigation.SectionId
import java.time.DayOfWeek

@JvmInline
value class HobbyId(val value: Long)

@JvmInline
value class HobbyFocusId(val value: Long)

// State: state/hobbies.md#2-screen-placement--structure
data class HobbySection(
    val id: HobbyId,
    val name: String,
    val scheduleDays: Set<DayOfWeek>,
    val sortOrder: Int,
    val updatedAtEpochMillis: Long,
) {
    val sectionId: SectionId
        get() = sectionIdFor(id)

    companion object {
        const val DEFAULT_MUSIC_NAME = "Music"
        const val DEFAULT_ART_NAME = "Art"
        const val DEFAULT_GAME_NAME = "Game"

        val DEFAULT_MUSIC_DAYS: Set<DayOfWeek> =
            setOf(DayOfWeek.MONDAY, DayOfWeek.THURSDAY)
        val DEFAULT_ART_DAYS: Set<DayOfWeek> =
            setOf(DayOfWeek.TUESDAY, DayOfWeek.FRIDAY)
        val DEFAULT_GAME_DAYS: Set<DayOfWeek> =
            setOf(DayOfWeek.WEDNESDAY, DayOfWeek.SATURDAY)

        fun sectionIdFor(id: HobbyId): SectionId = SectionId("hobby_${id.value}")
    }
}

// State: state/hobbies.md#3-capabilities
data class HobbyFocus(
    val id: HobbyFocusId,
    val hobbyId: HobbyId,
    val name: String,
    val sortOrder: Int,
    val updatedAtEpochMillis: Long,
) {
    fun snapshotLabel(hobbyName: String): String = "$hobbyName · $name"
}

data class HobbiesSummary(
    val sections: List<HobbySection> = emptyList(),
    val focuses: List<HobbyFocus> = emptyList(),
)
