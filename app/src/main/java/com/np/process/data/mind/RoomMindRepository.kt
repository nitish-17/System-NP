package com.np.process.data.mind

import android.database.sqlite.SQLiteException
import androidx.room.withTransaction
import com.np.process.data.db.ProcessDatabase
import com.np.process.data.xp.RoomXpRepository
import com.np.process.domain.mind.JournalEntryId
import com.np.process.domain.mind.MindLoadState
import com.np.process.domain.mind.MindPolicies
import com.np.process.domain.mind.MindRepository
import com.np.process.domain.mind.MindSummary
import com.np.process.domain.mind.PersonalPrincipleId
import com.np.process.domain.mind.WritingPieceId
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
import kotlinx.coroutines.flow.onStart
import java.io.IOException
import java.time.Clock
import java.time.LocalDate

// State: state/mind-journal.md#3-capabilities
@OptIn(ExperimentalCoroutinesApi::class)
class RoomMindRepository(
    private val database: ProcessDatabase,
    private val dao: MindDao,
    private val xpRepository: RoomXpRepository,
    private val clock: Clock,
) : MindRepository {
    private val retryTrigger = MutableStateFlow(0)

    override val mindState: Flow<MindLoadState> =
        retryTrigger.flatMapLatest {
            combine(
                dao.observeJournalEntries(),
                dao.observePersonalPrinciples(),
                dao.observeWritingPieces(),
            ) { journal, principles, writing ->
                val summary =
                    MindSummary(
                        journalEntries = MindPolicies.sortJournalEntries(journal.map { it.toDomain() }),
                        personalPrinciples = MindPolicies.sortPersonalPrinciples(principles.map { it.toDomain() }),
                        writingPieces = MindPolicies.sortWritingPieces(writing.map { it.toDomain() }),
                    )
                MindLoadState.Loaded(summary) as MindLoadState
            }.flowOn(Dispatchers.Default)
                .onStart {
                emit(MindLoadState.Loading)
            }.catch { throwable ->
                if (throwable is SQLiteException || throwable is IOException) {
                    emit(MindLoadState.Error("Unable to load Mind & Journal records."))
                } else {
                    throw throwable
                }
            }
        }

    override fun retryLoad() {
        retryTrigger.value += 1
    }

    override suspend fun upsertJournalEntry(
        id: JournalEntryId?,
        date: LocalDate,
        reflectionText: String,
    ): Result<Unit> =
        runSafeWrite {
            xpRepository.trackUpsert(
                activity = XpActivityType.JOURNAL_ENTRY,
                isCreate = id == null,
            ) {
                dao.upsertJournalEntry(
                    JournalEntryEntity(
                        id = id?.value ?: 0L,
                        dateEpochDay = date.toEpochDay(),
                        reflectionText = reflectionText,
                        updatedAtEpochMillis = clock.millis(),
                    ),
                )
            }
        }

    override suspend fun deleteJournalEntry(id: JournalEntryId): Result<Unit> =
        runSafeWrite {
            xpRepository.trackDelete(XpActivityType.JOURNAL_ENTRY) {
                dao.deleteJournalEntryById(id.value)
            }
        }

    override suspend fun upsertPersonalPrinciple(
        id: PersonalPrincipleId?,
        title: String,
        details: String?,
        category: String?,
    ): Result<Unit> =
        runSafeWrite {
            database.withTransaction {
                val sortOrder =
                    if (id != null) {
                        dao.getPersonalPrincipleById(id.value)?.sortOrder ?: 0
                    } else {
                        (dao.getMaxPrincipleSortOrder() ?: -1) + 1
                    }
                dao.upsertPersonalPrinciple(
                    PersonalPrincipleEntity(
                        id = id?.value ?: 0L,
                        title = title,
                        details = details,
                        category = category,
                        sortOrder = sortOrder,
                        updatedAtEpochMillis = clock.millis(),
                    ),
                )
            }
        }

    override suspend fun deletePersonalPrinciple(id: PersonalPrincipleId): Result<Unit> =
        runSafeWrite {
            dao.deletePersonalPrincipleById(id.value)
        }

    override suspend fun movePersonalPrincipleUp(id: PersonalPrincipleId): Result<Unit> =
        reorderPrinciple(id, moveUp = true)

    override suspend fun movePersonalPrincipleDown(id: PersonalPrincipleId): Result<Unit> =
        reorderPrinciple(id, moveUp = false)

    private suspend fun reorderPrinciple(
        id: PersonalPrincipleId,
        moveUp: Boolean,
    ): Result<Unit> =
        runSafeWrite {
            database.withTransaction {
                val existing = dao.getAllPersonalPrinciplesOnce()
                val domain = existing.map { it.toDomain() }
                val reordered =
                    if (moveUp) {
                        MindPolicies.movePrincipleUp(domain, id)
                    } else {
                        MindPolicies.movePrincipleDown(domain, id)
                    }
                val byId = existing.associateBy { it.id }
                val updatedEntities =
                    reordered.mapNotNull { item ->
                        byId[item.id.value]?.copy(sortOrder = item.sortOrder)
                    }
                dao.upsertPersonalPrinciples(updatedEntities)
            }
        }

    override suspend fun upsertWritingPiece(
        id: WritingPieceId?,
        date: LocalDate,
        title: String,
        body: String,
    ): Result<Unit> =
        runSafeWrite {
            xpRepository.trackUpsert(
                activity = XpActivityType.WRITING_PIECE,
                isCreate = id == null,
            ) {
                dao.upsertWritingPiece(
                    WritingPieceEntity(
                        id = id?.value ?: 0L,
                        dateEpochDay = date.toEpochDay(),
                        title = title,
                        body = body,
                        updatedAtEpochMillis = clock.millis(),
                    ),
                )
            }
        }

    override suspend fun deleteWritingPiece(id: WritingPieceId): Result<Unit> =
        runSafeWrite {
            xpRepository.trackDelete(XpActivityType.WRITING_PIECE) {
                dao.deleteWritingPieceById(id.value)
            }
        }

    private suspend fun runSafeWrite(block: suspend () -> Unit): Result<Unit> =
        try {
            block()
            Result.success(Unit)
        } catch (cancellation: CancellationException) {
            throw cancellation
        } catch (throwable: Exception) {
            Result.failure(throwable)
        }
}
