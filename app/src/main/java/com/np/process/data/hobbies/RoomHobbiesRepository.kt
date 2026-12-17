package com.np.process.data.hobbies

import android.database.sqlite.SQLiteException
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.room.withTransaction
import com.np.process.data.db.ProcessDatabase
import com.np.process.data.formatScheduleDaysCsv
import com.np.process.data.nextactions.NextActionsDao
import com.np.process.data.parseScheduleDaysCsv
import com.np.process.domain.hobbies.HobbiesLoadState
import com.np.process.domain.hobbies.HobbiesPolicies
import com.np.process.domain.hobbies.HobbiesRepository
import com.np.process.domain.hobbies.HobbiesSummary
import com.np.process.domain.hobbies.HobbyFocusId
import com.np.process.domain.hobbies.HobbyFocusValidationResult
import com.np.process.domain.hobbies.HobbyId
import com.np.process.domain.hobbies.HobbySection
import com.np.process.domain.hobbies.HobbySectionValidationResult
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
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.io.IOException
import java.time.Clock
import java.time.DayOfWeek

// State: state/hobbies.md#3-capabilities
@OptIn(ExperimentalCoroutinesApi::class)
class RoomHobbiesRepository(
    private val database: ProcessDatabase,
    private val dao: HobbiesDao,
    private val dataStore: DataStore<Preferences>,
    private val clock: Clock,
    private val nextActionsDao: NextActionsDao? = null,
) : HobbiesRepository {
    private val retryTrigger = MutableStateFlow(0)
    private val seedMutex = Mutex()

    override val hobbiesState: Flow<HobbiesLoadState> =
        retryTrigger.flatMapLatest {
            val seededFlow =
                HobbiesPreferences.observeSeeded(dataStore).onEach { seeded ->
                    if (!seeded) ensureDefaultSectionsSeeded()
                }
            combine(
                seededFlow,
                dao.observeSections(),
                dao.observeFocuses(),
            ) { _, sectionEntities, focusEntities ->
                val summary =
                    HobbiesSummary(
                        sections = sectionEntities.map { it.toDomain() },
                        focuses = focusEntities.map { it.toDomain() },
                    )
                HobbiesLoadState.Loaded(summary) as HobbiesLoadState
            }.flowOn(Dispatchers.Default)
                .onStart {
                    ensureDefaultSectionsSeeded()
                    emit(HobbiesLoadState.Loading)
                }.catch { throwable ->
                    if (throwable is SQLiteException || throwable is IOException) {
                        emit(HobbiesLoadState.Error("Unable to load Hobbies records."))
                    } else {
                        throw throwable
                    }
                }
        }

    override fun retryLoad() {
        retryTrigger.value += 1
    }

    private suspend fun ensureDefaultSectionsSeeded() {
        seedMutex.withLock {
            if (HobbiesPreferences.readSeededOnce(dataStore)) return
            val existing = dao.getSectionsOnce()
            if (existing.isEmpty()) {
                val (musicCsv, artCsv) = HobbiesPreferences.readLegacyMusicAndArtCsv(dataStore)
                val now = clock.millis()
                database.withTransaction {
                    if (dao.getSectionsOnce().isEmpty()) {
                        dao.insertSection(
                            HobbySectionEntity(
                                name = HobbySection.DEFAULT_MUSIC_NAME,
                                scheduleDaysCsv = musicCsv,
                                sortOrder = 0,
                                updatedAtEpochMillis = now,
                            ),
                        )
                        dao.insertSection(
                            HobbySectionEntity(
                                name = HobbySection.DEFAULT_ART_NAME,
                                scheduleDaysCsv = artCsv,
                                sortOrder = 1,
                                updatedAtEpochMillis = now,
                            ),
                        )
                        dao.insertSection(
                            HobbySectionEntity(
                                name = HobbySection.DEFAULT_GAME_NAME,
                                scheduleDaysCsv = formatScheduleDaysCsv(HobbySection.DEFAULT_GAME_DAYS),
                                sortOrder = 2,
                                updatedAtEpochMillis = now,
                            ),
                        )
                    }
                }
            }
            HobbiesPreferences.markSeeded(dataStore)
        }
    }

    override suspend fun createHobbySection(name: String): Result<HobbyId> =
        runSafeWriteResult {
            ensureDefaultSectionsSeeded()
            database.withTransaction {
                val existing = dao.getSectionsOnce().map { it.toDomain() }
                when (val validation = HobbiesPolicies.validateHobbyName(name, existing)) {
                    is HobbySectionValidationResult.Invalid -> error(validation.nameError)
                    is HobbySectionValidationResult.Valid -> {
                        val nextSortOrder = (dao.getMaxSectionSortOrder() ?: -1) + 1
                        val insertedId =
                            dao.insertSection(
                                HobbySectionEntity(
                                    name = validation.name,
                                    scheduleDaysCsv = "",
                                    sortOrder = nextSortOrder,
                                    updatedAtEpochMillis = clock.millis(),
                                ),
                            )
                        HobbyId(insertedId)
                    }
                }
            }
        }

    override suspend fun renameHobbySection(
        id: HobbyId,
        name: String,
    ): Result<Unit> =
        runSafeWrite {
            database.withTransaction {
                val existingSections = dao.getSectionsOnce().map { it.toDomain() }
                val existing = dao.getSectionById(id.value) ?: error("Hobby section not found.")
                when (val validation = HobbiesPolicies.validateHobbyName(name, existingSections, editingId = id)) {
                    is HobbySectionValidationResult.Invalid -> error(validation.nameError)
                    is HobbySectionValidationResult.Valid -> {
                        dao.updateSection(
                            existing.copy(
                                name = validation.name,
                                updatedAtEpochMillis = clock.millis(),
                            ),
                        )
                        dao.getFocusesForHobbyOnce(id.value).forEach { focusEntity ->
                            nextActionsDao?.updateParentSnapshotTitle(
                                parentTypeName = NextActionParentType.HOBBY_FOCUS.name,
                                parentId = focusEntity.id,
                                snapshotTitle = focusEntity.toDomain().snapshotLabel(validation.name),
                            )
                        }
                    }
                }
            }
        }

    override suspend fun deleteHobbySection(id: HobbyId): Result<Unit> =
        runSafeWrite {
            HobbiesPreferences.markSeeded(dataStore)
            database.withTransaction {
                val section = dao.getSectionById(id.value) ?: return@withTransaction
                dao.getFocusesForHobbyOnce(id.value).forEach { focusEntity ->
                    nextActionsDao?.detachParent(
                        parentTypeName = NextActionParentType.HOBBY_FOCUS.name,
                        parentId = focusEntity.id,
                        snapshotTitle = focusEntity.toDomain().snapshotLabel(section.name),
                    )
                }
                dao.deleteFocusesForHobby(id.value)
                dao.deleteSectionById(id.value)
            }
        }

    override suspend fun togglePracticeDay(
        hobbyId: HobbyId,
        day: DayOfWeek,
    ): Result<Unit> =
        runSafeWrite {
            database.withTransaction {
                val section = dao.getSectionById(hobbyId.value) ?: error("Hobby section not found.")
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
        hobbyId: HobbyId,
        name: String,
    ): Result<HobbyFocusId> =
        runSafeWriteResult {
            database.withTransaction {
                val section = dao.getSectionById(hobbyId.value) ?: error("Hobby section not found.")
                val existingFocuses = dao.getFocusesForHobbyOnce(hobbyId.value).map { it.toDomain() }
                when (
                    val validation =
                        HobbiesPolicies.validateFocusName(
                            nameInput = name,
                            hobbyId = hobbyId,
                            hobbyName = section.name,
                            existingFocuses = existingFocuses,
                        )
                ) {
                    is HobbyFocusValidationResult.Invalid -> error(validation.nameError)
                    is HobbyFocusValidationResult.Valid -> {
                        val nextOrder = (dao.getMaxFocusSortOrder(hobbyId.value) ?: -1) + 1
                        val insertedId =
                            dao.upsertFocus(
                                HobbyFocusEntity(
                                    hobbyId = hobbyId.value,
                                    name = validation.name,
                                    sortOrder = nextOrder,
                                    updatedAtEpochMillis = clock.millis(),
                                ),
                            )
                        HobbyFocusId(insertedId)
                    }
                }
            }
        }

    override suspend fun renameFocus(
        id: HobbyFocusId,
        name: String,
    ): Result<Unit> =
        runSafeWrite {
            database.withTransaction {
                val existingEntity = dao.getFocusById(id.value) ?: error("Focus not found.")
                val section = dao.getSectionById(existingEntity.hobbyId) ?: error("Hobby section not found.")
                val sameHobbyFocuses = dao.getFocusesForHobbyOnce(existingEntity.hobbyId).map { it.toDomain() }
                when (
                    val validation =
                        HobbiesPolicies.validateFocusName(
                            nameInput = name,
                            hobbyId = HobbyId(existingEntity.hobbyId),
                            hobbyName = section.name,
                            existingFocuses = sameHobbyFocuses,
                            excludingId = id,
                        )
                ) {
                    is HobbyFocusValidationResult.Invalid -> error(validation.nameError)
                    is HobbyFocusValidationResult.Valid -> {
                        val updated =
                            existingEntity.copy(
                                name = validation.name,
                                updatedAtEpochMillis = clock.millis(),
                            )
                        dao.upsertFocus(updated)
                        nextActionsDao?.updateParentSnapshotTitle(
                            parentTypeName = NextActionParentType.HOBBY_FOCUS.name,
                            parentId = id.value,
                            snapshotTitle = updated.toDomain().snapshotLabel(section.name),
                        )
                    }
                }
            }
        }

    override suspend fun deleteFocus(id: HobbyFocusId): Result<Unit> =
        runSafeWrite {
            database.withTransaction {
                val existing = dao.getFocusById(id.value) ?: return@withTransaction
                val section = dao.getSectionById(existing.hobbyId)
                val snapshotLabel =
                    if (section != null) {
                        existing.toDomain().snapshotLabel(section.name)
                    } else {
                        existing.name
                    }
                nextActionsDao?.detachParent(
                    parentTypeName = NextActionParentType.HOBBY_FOCUS.name,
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
