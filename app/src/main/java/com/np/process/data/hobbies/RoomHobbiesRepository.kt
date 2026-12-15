package com.np.process.data.hobbies

import android.database.sqlite.SQLiteException
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.room.withTransaction
import com.np.process.data.db.ProcessDatabase
import com.np.process.data.xp.RoomXpRepository
import com.np.process.domain.hobbies.HobbiesLoadState
import com.np.process.domain.hobbies.HobbiesPolicies
import com.np.process.domain.hobbies.HobbiesRepository
import com.np.process.domain.hobbies.HobbiesSummary
import com.np.process.domain.hobbies.HobbyId
import com.np.process.domain.hobbies.HobbyLessonId
import com.np.process.domain.hobbies.HobbyPracticeId
import com.np.process.domain.hobbies.HobbySection
import com.np.process.domain.hobbies.PracticeMinutes
import com.np.process.domain.xp.XpActivityType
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
import java.time.LocalDate

// State: state/hobbies.md#3-capabilities
@OptIn(ExperimentalCoroutinesApi::class)
class RoomHobbiesRepository(
    private val database: ProcessDatabase,
    private val dao: HobbiesDao,
    private val dataStore: DataStore<Preferences>,
    private val xpRepository: RoomXpRepository,
    private val clock: Clock,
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
                dao.observeLessons(),
                dao.observePracticeSessions(),
            ) { _, sectionEntities, lessonEntities, practiceEntities ->
                val summary =
                    HobbiesSummary(
                        sections = sectionEntities.map { it.toDomain() },
                        lessons = lessonEntities.map { it.toDomain() },
                        practiceSessions = HobbiesPolicies.sortPractices(practiceEntities.map { it.toDomain() }),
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
                val nextSortOrder = (dao.getMaxSectionSortOrder() ?: -1) + 1
                val insertedId =
                    dao.insertSection(
                        HobbySectionEntity(
                            name = name,
                            scheduleDaysCsv = "",
                            sortOrder = nextSortOrder,
                            updatedAtEpochMillis = clock.millis(),
                        ),
                    )
                HobbyId(insertedId)
            }
        }

    override suspend fun renameHobbySection(
        id: HobbyId,
        name: String,
    ): Result<Unit> =
        runSafeWrite {
            database.withTransaction {
                val existing = dao.getSectionById(id.value) ?: error("Hobby section not found")
                dao.updateSection(
                    existing.copy(
                        name = name,
                        updatedAtEpochMillis = clock.millis(),
                    ),
                )
            }
        }

    override suspend fun deleteHobbySection(id: HobbyId): Result<Unit> =
        runSafeWrite {
            HobbiesPreferences.markSeeded(dataStore)
            xpRepository.deductCount(XpActivityType.HOBBY_PRACTICE) {
                val deletedPractices = dao.countPracticesForHobby(id.value)
                dao.deletePracticesForHobby(id.value)
                dao.deleteLessonsForHobby(id.value)
                dao.deleteSectionById(id.value)
                deletedPractices
            }
        }

    override suspend fun togglePracticeDay(
        hobbyId: HobbyId,
        day: DayOfWeek,
    ): Result<Unit> =
        runSafeWrite {
            database.withTransaction {
                val section = dao.getSectionById(hobbyId.value) ?: error("Hobby section not found")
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

    override suspend fun upsertLesson(
        id: HobbyLessonId?,
        hobbyId: HobbyId,
        title: String,
        notes: String?,
    ): Result<Unit> =
        runSafeWrite {
            database.withTransaction {
                val existing = id?.let { dao.getLessonById(it.value) }
                val sortOrder =
                    existing?.sortOrder ?: ((dao.getMaxPendingSortOrder(hobbyId.value) ?: -1) + 1)
                dao.upsertLesson(
                    HobbyLessonEntity(
                        id = existing?.id ?: 0L,
                        hobbyId = existing?.hobbyId ?: hobbyId.value,
                        title = title,
                        notes = notes,
                        isCompleted = existing?.isCompleted ?: false,
                        sortOrder = sortOrder,
                        completedAtEpochMillis = existing?.completedAtEpochMillis,
                        updatedAtEpochMillis = clock.millis(),
                    ),
                )
            }
        }

    override suspend fun deleteLesson(id: HobbyLessonId): Result<Unit> =
        runSafeWrite {
            dao.deleteLessonById(id.value)
        }

    override suspend fun moveLessonUp(
        hobbyId: HobbyId,
        id: HobbyLessonId,
    ): Result<Unit> = reorderLesson(hobbyId, id, moveUp = true)

    override suspend fun moveLessonDown(
        hobbyId: HobbyId,
        id: HobbyLessonId,
    ): Result<Unit> = reorderLesson(hobbyId, id, moveUp = false)

    private suspend fun reorderLesson(
        hobbyId: HobbyId,
        id: HobbyLessonId,
        moveUp: Boolean,
    ): Result<Unit> =
        runSafeWrite {
            database.withTransaction {
                val existing = dao.getPendingLessonsOnce(hobbyId.value)
                val domain = existing.map { it.toDomain() }
                val reordered =
                    if (moveUp) {
                        HobbiesPolicies.moveLessonUp(domain, hobbyId, id)
                    } else {
                        HobbiesPolicies.moveLessonDown(domain, hobbyId, id)
                    }
                val byId = existing.associateBy { it.id }
                val updated =
                    reordered.mapNotNull { item ->
                        byId[item.id.value]?.copy(sortOrder = item.sortOrder)
                    }
                dao.upsertLessons(updated)
            }
        }

    override suspend fun completeAndAdvanceLesson(
        id: HobbyLessonId,
        today: LocalDate,
    ): Result<Unit> =
        runSafeWrite {
            xpRepository.trackUpsert(
                activity = XpActivityType.HOBBY_PRACTICE,
                isCreate = true,
            ) {
                val lesson = dao.getLessonById(id.value) ?: error("Lesson not found")
                val now = clock.millis()
                dao.upsertLesson(
                    lesson.copy(
                        isCompleted = true,
                        completedAtEpochMillis = now,
                        updatedAtEpochMillis = now,
                    ),
                )
                dao.upsertPracticeSession(
                    HobbyPracticeEntity(
                        id = 0L,
                        hobbyId = lesson.hobbyId,
                        dateEpochDay = today.toEpochDay(),
                        durationMinutes = null,
                        lessonTitle = lesson.title,
                        notes = null,
                        updatedAtEpochMillis = now,
                    ),
                )
            }
        }

    override suspend fun reopenLesson(id: HobbyLessonId): Result<Unit> =
        runSafeWrite {
            database.withTransaction {
                val lesson = dao.getLessonById(id.value) ?: return@withTransaction
                val nextSortOrder = (dao.getMaxPendingSortOrder(lesson.hobbyId) ?: -1) + 1
                dao.upsertLesson(
                    lesson.copy(
                        isCompleted = false,
                        completedAtEpochMillis = null,
                        sortOrder = nextSortOrder,
                        updatedAtEpochMillis = clock.millis(),
                    ),
                )
            }
        }

    override suspend fun upsertPracticeSession(
        id: HobbyPracticeId?,
        hobbyId: HobbyId,
        date: LocalDate,
        durationMinutes: PracticeMinutes?,
        lessonTitle: String?,
        notes: String?,
    ): Result<Unit> =
        runSafeWrite {
            xpRepository.trackUpsert(
                activity = XpActivityType.HOBBY_PRACTICE,
                isCreate = id == null,
            ) {
                dao.upsertPracticeSession(
                    HobbyPracticeEntity(
                        id = id?.value ?: 0L,
                        hobbyId = hobbyId.value,
                        dateEpochDay = date.toEpochDay(),
                        durationMinutes = durationMinutes?.value,
                        lessonTitle = lessonTitle,
                        notes = notes,
                        updatedAtEpochMillis = clock.millis(),
                    ),
                )
            }
        }

    override suspend fun deletePracticeSession(id: HobbyPracticeId): Result<Unit> =
        runSafeWrite {
            xpRepository.trackDelete(XpActivityType.HOBBY_PRACTICE) {
                dao.deletePracticeSessionById(id.value)
            }
        }

    private suspend fun runSafeWrite(block: suspend () -> Unit): Result<Unit> =
        runSafeWriteResult(block)

    private suspend fun <T> runSafeWriteResult(block: suspend () -> T): Result<T> =
        try {
            Result.success(block())
        } catch (cancellation: CancellationException) {
            throw cancellation
        } catch (throwable: Exception) {
            Result.failure(throwable)
        }
}
