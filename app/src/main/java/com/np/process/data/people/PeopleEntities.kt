package com.np.process.data.people

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.np.process.data.db.parseEnumOrDefault
import com.np.process.domain.people.CatchUpCadenceDays
import com.np.process.domain.people.CatchUpKind
import com.np.process.domain.people.CatchUpLog
import com.np.process.domain.people.CatchUpLogId
import com.np.process.domain.people.OccasionId
import com.np.process.domain.people.OccasionItem
import com.np.process.domain.people.PersonId
import com.np.process.domain.people.PersonRecord
import com.np.process.domain.people.SocialCircle
import java.time.LocalDate

@Entity(tableName = "people_contacts")
data class PersonEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val name: String,
    val circleName: String,
    val relationship: String?,
    val cadenceDays: Int?,
    val notes: String?,
    val updatedAtEpochMillis: Long,
)

@Entity(
    tableName = "catch_up_logs",
    foreignKeys = [
        ForeignKey(
            entity = PersonEntity::class,
            parentColumns = ["id"],
            childColumns = ["personId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [
        Index(value = ["personId", "dateEpochDay"]),
    ],
)
data class CatchUpLogEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val personId: Long,
    val dateEpochDay: Long,
    val kindName: String,
    val notes: String?,
    val updatedAtEpochMillis: Long,
)

@Entity(tableName = "people_occasions")
data class OccasionEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val title: String,
    val circleName: String,
    val dateEpochDay: Long,
    val recurringYearly: Boolean,
    val notes: String?,
    val updatedAtEpochMillis: Long,
)

internal fun PersonEntity.toDomain(): PersonRecord =
    PersonRecord(
        id = PersonId(id),
        name = name,
        circle = parseEnumOrDefault(circleName, SocialCircle.FAMILY),
        relationship = relationship,
        cadenceDays =
            cadenceDays
                ?.takeIf { it in CatchUpCadenceDays.MIN_DAYS..CatchUpCadenceDays.MAX_DAYS }
                ?.let(::CatchUpCadenceDays),
        notes = notes,
        updatedAtEpochMillis = updatedAtEpochMillis,
    )

internal fun CatchUpLogEntity.toDomain(): CatchUpLog =
    CatchUpLog(
        id = CatchUpLogId(id),
        personId = PersonId(personId),
        date = LocalDate.ofEpochDay(dateEpochDay),
        kind = parseEnumOrDefault(kindName, CatchUpKind.CALL),
        notes = notes,
        updatedAtEpochMillis = updatedAtEpochMillis,
    )

internal fun OccasionEntity.toDomain(): OccasionItem =
    OccasionItem(
        id = OccasionId(id),
        title = title,
        circle = parseEnumOrDefault(circleName, SocialCircle.FAMILY),
        date = LocalDate.ofEpochDay(dateEpochDay),
        recurringYearly = recurringYearly,
        notes = notes,
        updatedAtEpochMillis = updatedAtEpochMillis,
    )
