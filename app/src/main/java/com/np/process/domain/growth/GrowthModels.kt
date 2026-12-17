package com.np.process.domain.growth

import com.np.process.domain.navigation.SectionId
import java.time.DayOfWeek

@JvmInline
value class AdventureId(val value: Long)

@JvmInline
value class AdventureFocusId(val value: Long)

// State: state/growth.md#2-screen-placement--structure
data class AdventureSection(
    val id: AdventureId,
    val name: String,
    val scheduleDays: Set<DayOfWeek>,
    val sortOrder: Int,
    val updatedAtEpochMillis: Long,
) {
    val sectionId: SectionId
        get() = sectionIdFor(id)

    companion object {
        fun sectionIdFor(id: AdventureId): SectionId = SectionId("adventure_${id.value}")
    }
}

// State: state/growth.md#3-capabilities
data class AdventureFocus(
    val id: AdventureFocusId,
    val adventureId: AdventureId,
    val name: String,
    val sortOrder: Int,
    val updatedAtEpochMillis: Long,
) {
    fun snapshotLabel(adventureName: String): String = "$adventureName · $name"
}

data class GrowthSummary(
    val sections: List<AdventureSection> = emptyList(),
    val focuses: List<AdventureFocus> = emptyList(),
)
