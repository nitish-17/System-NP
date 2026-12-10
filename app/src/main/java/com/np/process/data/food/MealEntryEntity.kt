package com.np.process.data.food

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.np.process.domain.food.MealEntry
import com.np.process.domain.food.MealEntryId
import com.np.process.domain.food.MealSlot
import java.time.LocalDate
import java.time.LocalTime

@Entity(
    tableName = "meal_entries",
    indices = [Index(value = ["dateEpochDay", "slotName"])],
)
data class MealEntryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val dateEpochDay: Long,
    val slotName: String,
    val foodText: String,
    val portionNote: String?,
    val timeMinuteOfDay: Int?,
    val createdAtEpochMillis: Long,
)

internal fun MealEntryEntity.toDomain(): MealEntry =
    MealEntry(
        id = MealEntryId(id),
        date = LocalDate.ofEpochDay(dateEpochDay),
        slot = MealSlot.valueOf(slotName),
        foodText = foodText,
        portionNote = portionNote,
        time = timeMinuteOfDay?.let { minutes -> LocalTime.of(minutes / 60, minutes % 60) },
        createdAtEpochMillis = createdAtEpochMillis,
    )
