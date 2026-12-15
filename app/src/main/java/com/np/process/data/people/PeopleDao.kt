package com.np.process.data.people

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface PeopleDao {
    @Query("SELECT * FROM people_contacts")
    fun observePeople(): Flow<List<PersonEntity>>

    @Query("SELECT * FROM people_contacts WHERE id = :id LIMIT 1")
    suspend fun getPersonById(id: Long): PersonEntity?

    @Upsert
    suspend fun upsertPerson(entity: PersonEntity): Long

    @Query("DELETE FROM people_contacts WHERE id = :id")
    suspend fun deletePersonById(id: Long): Int

    @Query("SELECT * FROM catch_up_logs")
    fun observeCatchUps(): Flow<List<CatchUpLogEntity>>

    @Query("SELECT * FROM catch_up_logs WHERE dateEpochDay BETWEEN :startEpochDay AND :endEpochDay")
    fun observeCatchUpsInRange(
        startEpochDay: Long,
        endEpochDay: Long,
    ): Flow<List<CatchUpLogEntity>>

    @Query("SELECT EXISTS(SELECT 1 FROM catch_up_logs WHERE dateEpochDay < :beforeEpochDay)")
    fun observeHasCatchUpsBefore(beforeEpochDay: Long): Flow<Boolean>

    @Query("SELECT * FROM catch_up_logs WHERE id = :id LIMIT 1")
    suspend fun getCatchUpById(id: Long): CatchUpLogEntity?

    @Query("SELECT COUNT(*) FROM catch_up_logs WHERE personId = :personId")
    suspend fun countCatchUpsForPerson(personId: Long): Long

    @Upsert
    suspend fun upsertCatchUp(entity: CatchUpLogEntity): Long

    @Query("DELETE FROM catch_up_logs WHERE id = :id")
    suspend fun deleteCatchUpById(id: Long): Int

    @Query("SELECT * FROM people_occasions")
    fun observeOccasions(): Flow<List<OccasionEntity>>

    @Query("SELECT * FROM people_occasions WHERE id = :id LIMIT 1")
    suspend fun getOccasionById(id: Long): OccasionEntity?

    @Upsert
    suspend fun upsertOccasion(entity: OccasionEntity): Long

    @Query("DELETE FROM people_occasions WHERE id = :id")
    suspend fun deleteOccasionById(id: Long): Int
}
