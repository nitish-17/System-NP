package com.np.process.data.mind

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface MindDao {
    @Query("SELECT * FROM journal_entries ORDER BY dateEpochDay DESC, updatedAtEpochMillis DESC, id DESC")
    fun observeJournalEntries(): Flow<List<JournalEntryEntity>>

    @Query("SELECT * FROM journal_entries WHERE dateEpochDay = :dateEpochDay")
    fun observeJournalForDate(dateEpochDay: Long): Flow<List<JournalEntryEntity>>

    @Query("SELECT * FROM journal_entries WHERE dateEpochDay BETWEEN :startEpochDay AND :endEpochDay")
    fun observeJournalInRange(
        startEpochDay: Long,
        endEpochDay: Long,
    ): Flow<List<JournalEntryEntity>>

    @Upsert
    suspend fun upsertJournalEntry(entity: JournalEntryEntity)

    @Query("DELETE FROM journal_entries WHERE id = :id")
    suspend fun deleteJournalEntryById(id: Long): Int

    @Query("SELECT * FROM personal_principles ORDER BY sortOrder ASC, id ASC")
    fun observePersonalPrinciples(): Flow<List<PersonalPrincipleEntity>>

    @Query("SELECT * FROM personal_principles ORDER BY sortOrder ASC, id ASC")
    suspend fun getAllPersonalPrinciplesOnce(): List<PersonalPrincipleEntity>

    @Query("SELECT * FROM personal_principles WHERE id = :id LIMIT 1")
    suspend fun getPersonalPrincipleById(id: Long): PersonalPrincipleEntity?

    @Query("SELECT MAX(sortOrder) FROM personal_principles")
    suspend fun getMaxPrincipleSortOrder(): Int?

    @Upsert
    suspend fun upsertPersonalPrinciple(entity: PersonalPrincipleEntity)

    @Upsert
    suspend fun upsertPersonalPrinciples(entities: List<PersonalPrincipleEntity>)

    @Query("DELETE FROM personal_principles WHERE id = :id")
    suspend fun deletePersonalPrincipleById(id: Long): Int

    @Query("SELECT * FROM writing_pieces ORDER BY dateEpochDay DESC, updatedAtEpochMillis DESC, id DESC")
    fun observeWritingPieces(): Flow<List<WritingPieceEntity>>

    @Query("SELECT * FROM writing_pieces WHERE dateEpochDay = :dateEpochDay")
    fun observeWritingForDate(dateEpochDay: Long): Flow<List<WritingPieceEntity>>

    @Query("SELECT * FROM writing_pieces WHERE dateEpochDay BETWEEN :startEpochDay AND :endEpochDay")
    fun observeWritingInRange(
        startEpochDay: Long,
        endEpochDay: Long,
    ): Flow<List<WritingPieceEntity>>

    @Query(
        "SELECT EXISTS(SELECT 1 FROM journal_entries WHERE dateEpochDay < :beforeEpochDay) " +
            "OR EXISTS(SELECT 1 FROM writing_pieces WHERE dateEpochDay < :beforeEpochDay)",
    )
    fun observeHasMindEntriesBefore(beforeEpochDay: Long): Flow<Boolean>

    @Upsert
    suspend fun upsertWritingPiece(entity: WritingPieceEntity)

    @Query("DELETE FROM writing_pieces WHERE id = :id")
    suspend fun deleteWritingPieceById(id: Long): Int
}
