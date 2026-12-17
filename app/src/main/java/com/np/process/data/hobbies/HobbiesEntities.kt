package com.np.process.data.hobbies

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.np.process.data.parseScheduleDaysCsv
import com.np.process.domain.hobbies.HobbyFocus
import com.np.process.domain.hobbies.HobbyFocusId
import com.np.process.domain.hobbies.HobbyId
import com.np.process.domain.hobbies.HobbySection

@Entity(
    tableName = "hobby_sections",
    indices = [Index(value = ["sortOrder", "id"])],
)
data class HobbySectionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val scheduleDaysCsv: String,
    val sortOrder: Int,
    val updatedAtEpochMillis: Long,
)

@Entity(
    tableName = "hobby_focuses",
    indices = [Index(value = ["hobbyId", "sortOrder", "id"])],
)
data class HobbyFocusEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val hobbyId: Long,
    val name: String,
    val sortOrder: Int,
    val updatedAtEpochMillis: Long,
)

internal fun HobbySectionEntity.toDomain(): HobbySection =
    HobbySection(
        id = HobbyId(id),
        name = name,
        scheduleDays = parseScheduleDaysCsv(scheduleDaysCsv),
        sortOrder = sortOrder,
        updatedAtEpochMillis = updatedAtEpochMillis,
    )

internal fun HobbyFocusEntity.toDomain(): HobbyFocus =
    HobbyFocus(
        id = HobbyFocusId(id),
        hobbyId = HobbyId(hobbyId),
        name = name,
        sortOrder = sortOrder,
        updatedAtEpochMillis = updatedAtEpochMillis,
    )
