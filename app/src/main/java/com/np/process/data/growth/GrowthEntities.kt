package com.np.process.data.growth

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.np.process.data.db.parseEnumOrDefault
import com.np.process.domain.growth.CertTalkId
import com.np.process.domain.growth.CertTalkItem
import com.np.process.domain.growth.CertTalkKind
import com.np.process.domain.growth.CertTalkStatus
import com.np.process.domain.growth.GrowthMinutes
import com.np.process.domain.growth.LearningTopic
import com.np.process.domain.growth.LearningTopicId
import com.np.process.domain.growth.LearningTopicStatus
import com.np.process.domain.growth.StudySession
import com.np.process.domain.growth.StudySessionId
import com.np.process.domain.growth.Venture
import com.np.process.domain.growth.VentureId
import com.np.process.domain.growth.VentureStatus
import com.np.process.domain.growth.VentureUpdate
import com.np.process.domain.growth.VentureUpdateId
import java.time.LocalDate

@Entity(tableName = "learning_topics")
data class LearningTopicEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val title: String,
    val statusName: String,
    val reference: String?,
    val notes: String?,
    val updatedAtEpochMillis: Long,
)

@Entity(tableName = "study_sessions")
data class StudySessionEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val dateEpochDay: Long,
    val durationMinutes: Int?,
    val topicTitle: String?,
    val notes: String?,
    val updatedAtEpochMillis: Long,
)

@Entity(tableName = "ventures")
data class VentureEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val title: String,
    val statusName: String,
    val nextStep: String?,
    val notes: String?,
    val updatedAtEpochMillis: Long,
)

@Entity(
    tableName = "venture_updates",
    foreignKeys = [
        ForeignKey(
            entity = VentureEntity::class,
            parentColumns = ["id"],
            childColumns = ["ventureId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [
        Index(value = ["ventureId", "dateEpochDay"]),
    ],
)
data class VentureUpdateEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val ventureId: Long,
    val dateEpochDay: Long,
    val summary: String,
    val timeSpentMinutes: Int?,
    val updatedAtEpochMillis: Long,
)

@Entity(tableName = "cert_talks")
data class CertTalkEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val title: String,
    val kindName: String,
    val statusName: String,
    val targetDateEpochDay: Long?,
    val completedDateEpochDay: Long?,
    val completedAtEpochMillis: Long?,
    val notes: String?,
    val updatedAtEpochMillis: Long,
)

internal fun LearningTopicEntity.toDomain(): LearningTopic =
    LearningTopic(
        id = LearningTopicId(id),
        title = title,
        status = parseEnumOrDefault(statusName, LearningTopicStatus.QUEUED),
        reference = reference,
        notes = notes,
        updatedAtEpochMillis = updatedAtEpochMillis,
    )

internal fun StudySessionEntity.toDomain(): StudySession =
    StudySession(
        id = StudySessionId(id),
        date = LocalDate.ofEpochDay(dateEpochDay),
        durationMinutes =
            durationMinutes
                ?.takeIf { it in GrowthMinutes.MIN_MINUTES..GrowthMinutes.MAX_MINUTES }
                ?.let(::GrowthMinutes),
        topicTitle = topicTitle,
        notes = notes,
        updatedAtEpochMillis = updatedAtEpochMillis,
    )

internal fun VentureEntity.toDomain(): Venture =
    Venture(
        id = VentureId(id),
        title = title,
        status = parseEnumOrDefault(statusName, VentureStatus.IDEA),
        nextStep = nextStep,
        notes = notes,
        updatedAtEpochMillis = updatedAtEpochMillis,
    )

internal fun VentureUpdateEntity.toDomain(): VentureUpdate =
    VentureUpdate(
        id = VentureUpdateId(id),
        ventureId = VentureId(ventureId),
        date = LocalDate.ofEpochDay(dateEpochDay),
        summary = summary,
        timeSpentMinutes =
            timeSpentMinutes
                ?.takeIf { it in GrowthMinutes.MIN_MINUTES..GrowthMinutes.MAX_MINUTES }
                ?.let(::GrowthMinutes),
        updatedAtEpochMillis = updatedAtEpochMillis,
    )

internal fun CertTalkEntity.toDomain(): CertTalkItem =
    CertTalkItem(
        id = CertTalkId(id),
        title = title,
        kind = parseEnumOrDefault(kindName, CertTalkKind.CERTIFICATION),
        status = parseEnumOrDefault(statusName, CertTalkStatus.PLANNED),
        targetDate = targetDateEpochDay?.let(LocalDate::ofEpochDay),
        completedOnDate = completedDateEpochDay?.let(LocalDate::ofEpochDay),
        completedAtEpochMillis = completedAtEpochMillis,
        notes = notes,
        updatedAtEpochMillis = updatedAtEpochMillis,
    )
