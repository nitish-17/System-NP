package com.np.process.data.focusscreens

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.np.process.domain.focusscreens.FocusScreen
import com.np.process.domain.focusscreens.FocusScreenId
import com.np.process.domain.focusscreens.FocusSection
import com.np.process.domain.focusscreens.FocusSectionId
import com.np.process.domain.focusscreens.FocusSubTab
import com.np.process.domain.focusscreens.FocusSubTabId

@Entity(
    tableName = "focus_screens",
    indices = [
        Index(value = ["screenKey"], unique = true),
        Index(value = ["sortOrder"]),
    ],
)
data class FocusScreenEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val screenKey: String,
    val name: String,
    val iconKey: String,
    val sortOrder: Int,
    val updatedAtEpochMillis: Long,
)

@Entity(
    tableName = "focus_sections",
    foreignKeys = [
        ForeignKey(
            entity = FocusScreenEntity::class,
            parentColumns = ["id"],
            childColumns = ["focusScreenId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [
        Index(value = ["focusScreenId"]),
        Index(value = ["sortOrder"]),
    ],
)
data class FocusSectionEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val focusScreenId: Long,
    val name: String,
    val sortOrder: Int,
    val updatedAtEpochMillis: Long,
)

@Entity(
    tableName = "focus_sub_tabs",
    foreignKeys = [
        ForeignKey(
            entity = FocusSectionEntity::class,
            parentColumns = ["id"],
            childColumns = ["sectionId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [
        Index(value = ["sectionId"]),
        Index(value = ["sortOrder"]),
    ],
)
data class FocusSubTabEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val sectionId: Long,
    val name: String,
    val sortOrder: Int,
    val updatedAtEpochMillis: Long,
)

fun FocusScreenEntity.toDomain(): FocusScreen =
    FocusScreen(
        id = FocusScreenId(id),
        screenKey = screenKey,
        name = name,
        iconKey = iconKey,
        sortOrder = sortOrder,
        updatedAtEpochMillis = updatedAtEpochMillis,
    )

fun FocusScreen.toEntity(): FocusScreenEntity =
    FocusScreenEntity(
        id = id.value,
        screenKey = screenKey,
        name = name,
        iconKey = iconKey,
        sortOrder = sortOrder,
        updatedAtEpochMillis = updatedAtEpochMillis,
    )

fun FocusSectionEntity.toDomain(): FocusSection =
    FocusSection(
        id = FocusSectionId(id),
        focusScreenId = FocusScreenId(focusScreenId),
        name = name,
        sortOrder = sortOrder,
        updatedAtEpochMillis = updatedAtEpochMillis,
    )

fun FocusSection.toEntity(): FocusSectionEntity =
    FocusSectionEntity(
        id = id.value,
        focusScreenId = focusScreenId.value,
        name = name,
        sortOrder = sortOrder,
        updatedAtEpochMillis = updatedAtEpochMillis,
    )

fun FocusSubTabEntity.toDomain(): FocusSubTab =
    FocusSubTab(
        id = FocusSubTabId(id),
        sectionId = FocusSectionId(sectionId),
        name = name,
        sortOrder = sortOrder,
        updatedAtEpochMillis = updatedAtEpochMillis,
    )

fun FocusSubTab.toEntity(): FocusSubTabEntity =
    FocusSubTabEntity(
        id = id.value,
        sectionId = sectionId.value,
        name = name,
        sortOrder = sortOrder,
        updatedAtEpochMillis = updatedAtEpochMillis,
    )
