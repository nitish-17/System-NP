package com.np.process.data.mind

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.np.process.domain.mind.JournalEntry
import com.np.process.domain.mind.JournalEntryId
import com.np.process.domain.mind.PersonalPrinciple
import com.np.process.domain.mind.PersonalPrincipleId
import com.np.process.domain.mind.WritingPiece
import com.np.process.domain.mind.WritingPieceId
import java.time.LocalDate

@Entity(
    tableName = "journal_entries",
    indices = [Index(value = ["dateEpochDay", "updatedAtEpochMillis"])],
)
data class JournalEntryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val dateEpochDay: Long,
    val reflectionText: String,
    val updatedAtEpochMillis: Long,
)

@Entity(
    tableName = "personal_principles",
    indices = [Index(value = ["sortOrder"])],
)
data class PersonalPrincipleEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val title: String,
    val details: String?,
    val category: String?,
    val sortOrder: Int,
    val updatedAtEpochMillis: Long,
)

@Entity(
    tableName = "writing_pieces",
    indices = [Index(value = ["dateEpochDay", "updatedAtEpochMillis"])],
)
data class WritingPieceEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val dateEpochDay: Long,
    val title: String,
    val body: String,
    val updatedAtEpochMillis: Long,
)

internal fun JournalEntryEntity.toDomain(): JournalEntry =
    JournalEntry(
        id = JournalEntryId(id),
        date = LocalDate.ofEpochDay(dateEpochDay),
        reflectionText = reflectionText,
        updatedAtEpochMillis = updatedAtEpochMillis,
    )

internal fun PersonalPrincipleEntity.toDomain(): PersonalPrinciple =
    PersonalPrinciple(
        id = PersonalPrincipleId(id),
        title = title,
        details = details,
        category = category,
        sortOrder = sortOrder,
        updatedAtEpochMillis = updatedAtEpochMillis,
    )

internal fun WritingPieceEntity.toDomain(): WritingPiece =
    WritingPiece(
        id = WritingPieceId(id),
        date = LocalDate.ofEpochDay(dateEpochDay),
        title = title,
        body = body,
        updatedAtEpochMillis = updatedAtEpochMillis,
    )
