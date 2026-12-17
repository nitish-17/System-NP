package com.np.process.data.growth

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.np.process.data.parseScheduleDaysCsv
import com.np.process.domain.growth.AdventureFocus
import com.np.process.domain.growth.AdventureFocusId
import com.np.process.domain.growth.AdventureId
import com.np.process.domain.growth.AdventureSection

@Entity(
    tableName = "adventure_sections",
    indices = [Index(value = ["sortOrder", "id"])],
)
data class AdventureSectionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val scheduleDaysCsv: String,
    val sortOrder: Int,
    val updatedAtEpochMillis: Long,
)

@Entity(
    tableName = "adventure_focuses",
    indices = [Index(value = ["adventureId", "sortOrder", "id"])],
)
data class AdventureFocusEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val adventureId: Long,
    val name: String,
    val sortOrder: Int,
    val updatedAtEpochMillis: Long,
)

internal fun AdventureSectionEntity.toDomain(): AdventureSection =
    AdventureSection(
        id = AdventureId(id),
        name = name,
        scheduleDays = parseScheduleDaysCsv(scheduleDaysCsv),
        sortOrder = sortOrder,
        updatedAtEpochMillis = updatedAtEpochMillis,
    )

internal fun AdventureFocusEntity.toDomain(): AdventureFocus =
    AdventureFocus(
        id = AdventureFocusId(id),
        adventureId = AdventureId(adventureId),
        name = name,
        sortOrder = sortOrder,
        updatedAtEpochMillis = updatedAtEpochMillis,
    )
