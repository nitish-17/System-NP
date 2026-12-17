package com.np.process.data.growth

import android.database.sqlite.SQLiteException
import androidx.room.withTransaction
import com.np.process.data.db.ProcessDatabase
import com.np.process.data.formatScheduleDaysCsv
import com.np.process.data.nextactions.NextActionsDao
import com.np.process.data.parseScheduleDaysCsv
import com.np.process.domain.growth.AdventureFocusId
import com.np.process.domain.growth.AdventureFocusValidationResult
import com.np.process.domain.growth.AdventureId
import com.np.process.domain.growth.AdventureSectionValidationResult
import com.np.process.domain.growth.GrowthLoadState
import com.np.process.domain.growth.GrowthPolicies
import com.np.process.domain.growth.GrowthRepository
import com.np.process.domain.growth.GrowthSummary
import com.np.process.domain.nextactions.NextActionParentType
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.onStart
import java.io.IOException
import java.time.Clock
import java.time.DayOfWeek

// State: state/growth.md#3-capabilities
@OptIn(ExperimentalCoroutinesApi::class)
class RoomGrowthRepository(
    private val database: ProcessDatabase,
    private val dao: GrowthDao,
    private val clock: Clock,
    private val nextActionsDao: NextActionsDao? = null,
) : GrowthRepository {
    private val retryTrigger = MutableStateFlow(0)

    override val growthState: Flow<GrowthLoadState> =
        retryTrigger.flatMapLatest {
            combine(
                dao.observeSections(),
                dao.observeFocuses(),
            ) { sectionEntities, focusEntities ->
                val summary =
                    GrowthSummary(
                        sections = sectionEntities.map { it.toDomain() },
                        focuses = focusEntities.map { it.toDomain() },
                    )
                GrowthLoadState.Loaded(summary) as GrowthLoadState
            }.flowOn(Dispatchers.Default)
                .onStart { emit(GrowthLoadState.Loading) }
                .catch { throwable ->
                    if (throwable is SQLiteException || throwable is IOException) {
                        emit(GrowthLoadState.Error("Unable to load Growth records."))
                    } else {
                        throw throwable
                    }
                }
        }

    override fun retryLoad() {
        retryTrigger.value += 1
    }

    override suspend fun createAdventureSection(name: String): Result<AdventureId> =
        runSafeWriteResult {
            database.withTransaction {
                val existing = dao.getSectionsOnce().map { it.toDomain() }
                when (val validation = GrowthPolicies.validateAdventureName(name, existing)) {
                    is AdventureSectionValidationResult.Invalid -> error(validation.nameError)
                    is AdventureSectionValidationResult.Valid -> {
                        val nextSortOrder = (dao.getMaxSectionSortOrder() ?: -1) + 1
                        val insertedId =
                            dao.insertSection(
                                AdventureSectionEntity(
                                    name = validation.name,
                                    scheduleDaysCsv = "",
                                    sortOrder = nextSortOrder,
                                    updatedAtEpochMillis = clock.millis(),
                                ),
                            )
                        AdventureId(insertedId)
                    }
                }
            }
        }

    override suspend fun renameAdventureSection(
        id: AdventureId,
        name: String,
    ): Result<Unit> =
        runSafeWrite {
            database.withTransaction {
                val existingSections = dao.getSectionsOnce().map { it.toDomain() }
                val existing = dao.getSectionById(id.value) ?: error("Adventure section not found.")
                when (val validation = GrowthPolicies.validateAdventureName(name, existingSections, editingId = id)) {
                    is AdventureSectionValidationResult.Invalid -> error(validation.nameError)
                    is AdventureSectionValidationResult.Valid -> {
                        dao.updateSection(
                            existing.copy(
                                name = validation.name,
                                updatedAtEpochMillis = clock.millis(),
                            ),
                        )
                        dao.getFocusesForAdventureOnce(id.value).forEach { focusEntity ->
                            nextActionsDao?.updateParentSnapshotTitle(
                                parentTypeName = NextActionParentType.ADVENTURE_FOCUS.name,
                                parentId = focusEntity.id,
                                snapshotTitle = focusEntity.toDomain().snapshotLabel(validation.name),
                            )
                        }
                    }
                }
            }
        }

    override suspend fun deleteAdventureSection(id: AdventureId): Result<Unit> =
        runSafeWrite {
            database.withTransaction {
                val section = dao.getSectionById(id.value) ?: return@withTransaction
                dao.getFocusesForAdventureOnce(id.value).forEach { focusEntity ->
                    nextActionsDao?.detachParent(
                        parentTypeName = NextActionParentType.ADVENTURE_FOCUS.name,
                        parentId = focusEntity.id,
                        snapshotTitle = focusEntity.toDomain().snapshotLabel(section.name),
                    )
                }
                dao.deleteFocusesForAdventure(id.value)
                dao.deleteSectionById(id.value)
            }
        }

    override suspend fun togglePracticeDay(
        adventureId: AdventureId,
        day: DayOfWeek,
    ): Result<Unit> =
        runSafeWrite {
            database.withTransaction {
                val section = dao.getSectionById(adventureId.value) ?: error("Adventure section not found.")
                val current = parseScheduleDaysCsv(section.scheduleDaysCsv)
                val updated = if (day in current) current - day else current + day
                dao.updateSection(
                    section.copy(
                        scheduleDaysCsv = formatScheduleDaysCsv(updated),
                        updatedAtEpochMillis = clock.millis(),
                    ),
                )
            }
        }

    override suspend fun createFocus(
        adventureId: AdventureId,
        name: String,
    ): Result<AdventureFocusId> =
        runSafeWriteResult {
            database.withTransaction {
                val section = dao.getSectionById(adventureId.value) ?: error("Adventure section not found.")
                val existingFocuses = dao.getFocusesForAdventureOnce(adventureId.value).map { it.toDomain() }
                when (
                    val validation =
                        GrowthPolicies.validateFocusName(
                            nameInput = name,
                            adventureId = adventureId,
                            adventureName = section.name,
                            existingFocuses = existingFocuses,
                        )
                ) {
                    is AdventureFocusValidationResult.Invalid -> error(validation.nameError)
                    is AdventureFocusValidationResult.Valid -> {
                        val nextOrder = (dao.getMaxFocusSortOrder(adventureId.value) ?: -1) + 1
                        val insertedId =
                            dao.upsertFocus(
                                AdventureFocusEntity(
                                    adventureId = adventureId.value,
                                    name = validation.name,
                                    sortOrder = nextOrder,
                                    updatedAtEpochMillis = clock.millis(),
                                ),
                            )
                        AdventureFocusId(insertedId)
                    }
                }
            }
        }

    override suspend fun renameFocus(
        id: AdventureFocusId,
        name: String,
    ): Result<Unit> =
        runSafeWrite {
            database.withTransaction {
                val existingEntity = dao.getFocusById(id.value) ?: error("Focus not found.")
                val section = dao.getSectionById(existingEntity.adventureId) ?: error("Adventure section not found.")
                val sameAdventureFocuses =
                    dao.getFocusesForAdventureOnce(existingEntity.adventureId).map { it.toDomain() }
                when (
                    val validation =
                        GrowthPolicies.validateFocusName(
                            nameInput = name,
                            adventureId = AdventureId(existingEntity.adventureId),
                            adventureName = section.name,
                            existingFocuses = sameAdventureFocuses,
                            excludingId = id,
                        )
                ) {
                    is AdventureFocusValidationResult.Invalid -> error(validation.nameError)
                    is AdventureFocusValidationResult.Valid -> {
                        val updated =
                            existingEntity.copy(
                                name = validation.name,
                                updatedAtEpochMillis = clock.millis(),
                            )
                        dao.upsertFocus(updated)
                        nextActionsDao?.updateParentSnapshotTitle(
                            parentTypeName = NextActionParentType.ADVENTURE_FOCUS.name,
                            parentId = id.value,
                            snapshotTitle = updated.toDomain().snapshotLabel(section.name),
                        )
                    }
                }
            }
        }

    override suspend fun deleteFocus(id: AdventureFocusId): Result<Unit> =
        runSafeWrite {
            database.withTransaction {
                val existing = dao.getFocusById(id.value) ?: return@withTransaction
                val section = dao.getSectionById(existing.adventureId)
                val snapshotLabel =
                    if (section != null) {
                        existing.toDomain().snapshotLabel(section.name)
                    } else {
                        existing.name
                    }
                nextActionsDao?.detachParent(
                    parentTypeName = NextActionParentType.ADVENTURE_FOCUS.name,
                    parentId = id.value,
                    snapshotTitle = snapshotLabel,
                )
                dao.deleteFocusById(id.value)
            }
        }

    private suspend inline fun runSafeWrite(crossinline block: suspend () -> Unit): Result<Unit> =
        try {
            block()
            Result.success(Unit)
        } catch (cancellation: CancellationException) {
            throw cancellation
        } catch (throwable: Exception) {
            Result.failure(throwable)
        }

    private suspend inline fun <T> runSafeWriteResult(crossinline block: suspend () -> T): Result<T> =
        try {
            Result.success(block())
        } catch (cancellation: CancellationException) {
            throw cancellation
        } catch (throwable: Exception) {
            Result.failure(throwable)
        }
}
