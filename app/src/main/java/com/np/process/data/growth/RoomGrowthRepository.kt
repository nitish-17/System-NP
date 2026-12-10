package com.np.process.data.growth

import android.database.sqlite.SQLiteException
import androidx.room.withTransaction
import com.np.process.data.db.ProcessDatabase
import com.np.process.data.xp.RoomXpRepository
import com.np.process.domain.growth.CertTalkId
import com.np.process.domain.growth.CertTalkKind
import com.np.process.domain.growth.CertTalkStatus
import com.np.process.domain.growth.GrowthLoadState
import com.np.process.domain.growth.GrowthMinutes
import com.np.process.domain.growth.GrowthRepository
import com.np.process.domain.growth.GrowthSummary
import com.np.process.domain.growth.LearningTopicId
import com.np.process.domain.growth.LearningTopicStatus
import com.np.process.domain.growth.StudySessionId
import com.np.process.domain.growth.VentureId
import com.np.process.domain.growth.VentureStatus
import com.np.process.domain.growth.VentureUpdateId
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

// State: state/growth.md#3-capabilities
@OptIn(ExperimentalCoroutinesApi::class)
class RoomGrowthRepository(
    private val database: ProcessDatabase,
    private val dao: GrowthDao,
    private val xpRepository: RoomXpRepository,
    private val clock: Clock,
) : GrowthRepository {
    private val retryTrigger = MutableStateFlow(0)

    override val growthState: Flow<GrowthLoadState> =
        retryTrigger.flatMapLatest {
            combine(
                dao.observeTopics(),
                dao.observeStudySessions(),
                dao.observeVentures(),
                dao.observeVentureUpdates(),
                dao.observeCertTalks(),
            ) { topics, sessions, ventures, updates, certTalks ->
                val summary =
                    GrowthSummary(
                        topics = topics.map { it.toDomain() },
                        studySessions = sessions.map { it.toDomain() },
                        ventures = ventures.map { it.toDomain() },
                        ventureUpdates = updates.map { it.toDomain() },
                        certTalks = certTalks.map { it.toDomain() },
                    )
                GrowthLoadState.Loaded(summary) as GrowthLoadState
            }.flowOn(Dispatchers.Default)
                .onStart {
                emit(GrowthLoadState.Loading)
            }.catch { throwable ->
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

    override suspend fun upsertTopic(
        id: LearningTopicId?,
        title: String,
        status: LearningTopicStatus,
        reference: String?,
        notes: String?,
    ): Result<Unit> =
        runSafeWrite {
            database.withTransaction {
                val existing = id?.let { dao.getTopicById(it.value) }
                dao.upsertTopic(
                    LearningTopicEntity(
                        id = existing?.id ?: 0L,
                        title = title,
                        statusName = status.name,
                        reference = reference,
                        notes = notes,
                        updatedAtEpochMillis = clock.millis(),
                    ),
                )
            }
        }

    override suspend fun setTopicStatus(
        id: LearningTopicId,
        status: LearningTopicStatus,
    ): Result<Unit> =
        runSafeWrite {
            database.withTransaction {
                val existing = dao.getTopicById(id.value) ?: return@withTransaction
                dao.upsertTopic(
                    existing.copy(
                        statusName = status.name,
                        updatedAtEpochMillis = clock.millis(),
                    ),
                )
            }
        }

    override suspend fun deleteTopic(id: LearningTopicId): Result<Unit> =
        runSafeWrite {
            dao.deleteTopicById(id.value)
        }

    override suspend fun upsertStudySession(
        id: StudySessionId?,
        date: LocalDate,
        durationMinutes: GrowthMinutes?,
        topicTitle: String?,
        notes: String?,
    ): Result<Unit> =
        runSafeWrite {
            xpRepository.trackUpsert(
                activity = XpActivityType.STUDY_SESSION,
                isCreate = id == null,
            ) {
                val existing = id?.let { dao.getStudySessionById(it.value) }
                dao.upsertStudySession(
                    StudySessionEntity(
                        id = existing?.id ?: 0L,
                        dateEpochDay = date.toEpochDay(),
                        durationMinutes = durationMinutes?.value,
                        topicTitle = topicTitle,
                        notes = notes,
                        updatedAtEpochMillis = clock.millis(),
                    ),
                )
            }
        }

    override suspend fun deleteStudySession(id: StudySessionId): Result<Unit> =
        runSafeWrite {
            xpRepository.trackDelete(XpActivityType.STUDY_SESSION) {
                dao.deleteStudySessionById(id.value)
            }
        }

    override suspend fun upsertVenture(
        id: VentureId?,
        title: String,
        status: VentureStatus,
        nextStep: String?,
        notes: String?,
    ): Result<Unit> =
        runSafeWrite {
            database.withTransaction {
                val existing = id?.let { dao.getVentureById(it.value) }
                dao.upsertVenture(
                    VentureEntity(
                        id = existing?.id ?: 0L,
                        title = title,
                        statusName = status.name,
                        nextStep = nextStep,
                        notes = notes,
                        updatedAtEpochMillis = clock.millis(),
                    ),
                )
            }
        }

    override suspend fun deleteVenture(id: VentureId): Result<Unit> =
        runSafeWrite {
            xpRepository.deductCount(XpActivityType.VENTURE_UPDATE) {
                val updateCount = dao.countUpdatesForVenture(id.value).toInt()
                val deleted = dao.deleteVentureById(id.value)
                if (deleted > 0) updateCount else 0
            }
        }

    override suspend fun upsertVentureUpdate(
        id: VentureUpdateId?,
        ventureId: VentureId,
        date: LocalDate,
        summary: String,
        timeSpentMinutes: GrowthMinutes?,
    ): Result<Unit> =
        runSafeWrite {
            xpRepository.trackUpsert(
                activity = XpActivityType.VENTURE_UPDATE,
                isCreate = id == null,
            ) {
                val existing = id?.let { dao.getVentureUpdateById(it.value) }
                dao.upsertVentureUpdate(
                    VentureUpdateEntity(
                        id = existing?.id ?: 0L,
                        ventureId = existing?.ventureId ?: ventureId.value,
                        dateEpochDay = date.toEpochDay(),
                        summary = summary,
                        timeSpentMinutes = timeSpentMinutes?.value,
                        updatedAtEpochMillis = clock.millis(),
                    ),
                )
            }
        }

    override suspend fun deleteVentureUpdate(id: VentureUpdateId): Result<Unit> =
        runSafeWrite {
            xpRepository.trackDelete(XpActivityType.VENTURE_UPDATE) {
                dao.deleteVentureUpdateById(id.value)
            }
        }

    override suspend fun upsertCertTalk(
        id: CertTalkId?,
        title: String,
        kind: CertTalkKind,
        status: CertTalkStatus,
        targetDate: LocalDate?,
        notes: String?,
        today: LocalDate,
    ): Result<Unit> =
        runSafeWrite {
            val existing = id?.let { dao.getCertTalkById(it.value) }
            val wasDone = existing?.statusName == CertTalkStatus.DONE.name
            val willBeDone = status == CertTalkStatus.DONE
            val now = clock.millis()
            val completedDate =
                when {
                    !willBeDone -> null
                    wasDone -> existing.completedDateEpochDay ?: today.toEpochDay()
                    else -> today.toEpochDay()
                }
            val completedAt =
                when {
                    !willBeDone -> null
                    wasDone -> existing.completedAtEpochMillis ?: now
                    else -> now
                }
            val entity =
                CertTalkEntity(
                    id = existing?.id ?: 0L,
                    title = title,
                    kindName = kind.name,
                    statusName = status.name,
                    targetDateEpochDay = targetDate?.toEpochDay(),
                    completedDateEpochDay = completedDate,
                    completedAtEpochMillis = completedAt,
                    notes = notes,
                    updatedAtEpochMillis = now,
                )
            when {
                !wasDone && willBeDone ->
                    xpRepository.awardIf(XpActivityType.CERT_TALK_COMPLETED) {
                        dao.upsertCertTalk(entity)
                        true
                    }
                wasDone && !willBeDone ->
                    xpRepository.deductCount(XpActivityType.CERT_TALK_COMPLETED) {
                        dao.upsertCertTalk(entity)
                        1
                    }
                else ->
                    database.withTransaction {
                        dao.upsertCertTalk(entity)
                    }
            }
        }

    override suspend fun setCertTalkDone(
        id: CertTalkId,
        done: Boolean,
        today: LocalDate,
    ): Result<Unit> =
        runSafeWrite {
            if (done) {
                xpRepository.awardIf(XpActivityType.CERT_TALK_COMPLETED) {
                    val existing = dao.getCertTalkById(id.value) ?: return@awardIf false
                    if (existing.statusName == CertTalkStatus.DONE.name) return@awardIf false
                    val now = clock.millis()
                    dao.upsertCertTalk(
                        existing.copy(
                            statusName = CertTalkStatus.DONE.name,
                            completedDateEpochDay = today.toEpochDay(),
                            completedAtEpochMillis = now,
                            updatedAtEpochMillis = now,
                        ),
                    )
                    true
                }
            } else {
                xpRepository.deductCount(XpActivityType.CERT_TALK_COMPLETED) {
                    val existing = dao.getCertTalkById(id.value) ?: return@deductCount 0
                    if (existing.statusName != CertTalkStatus.DONE.name) return@deductCount 0
                    dao.upsertCertTalk(
                        existing.copy(
                            statusName = CertTalkStatus.PREPARING.name,
                            completedDateEpochDay = null,
                            completedAtEpochMillis = null,
                            updatedAtEpochMillis = clock.millis(),
                        ),
                    )
                    1
                }
            }
        }

    override suspend fun deleteCertTalk(id: CertTalkId): Result<Unit> =
        runSafeWrite {
            xpRepository.deductCount(XpActivityType.CERT_TALK_COMPLETED) {
                val existing = dao.getCertTalkById(id.value) ?: return@deductCount 0
                val wasDone = existing.statusName == CertTalkStatus.DONE.name
                val deleted = dao.deleteCertTalkById(id.value)
                if (deleted > 0 && wasDone) 1 else 0
            }
        }

    private suspend inline fun runSafeWrite(crossinline action: suspend () -> Unit): Result<Unit> =
        try {
            action()
            Result.success(Unit)
        } catch (cancellation: CancellationException) {
            throw cancellation
        } catch (e: SQLiteException) {
            Result.failure(e)
        } catch (e: IOException) {
            Result.failure(e)
        }
}
