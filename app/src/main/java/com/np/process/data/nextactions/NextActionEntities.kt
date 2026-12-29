package com.np.process.data.nextactions

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Relation
import com.np.process.domain.nextactions.NextActionEstimate
import com.np.process.domain.nextactions.NextActionId
import com.np.process.domain.nextactions.NextActionItem
import com.np.process.domain.nextactions.NextActionParentRef
import com.np.process.domain.nextactions.NextActionParentType
import com.np.process.domain.nextactions.NextActionTimeLog
import com.np.process.domain.nextactions.NextActionTimeLogId
import java.time.LocalDate

@Entity(
    tableName = "next_actions",
    indices = [
        Index(value = ["completedDateEpochDay", "queuePosition"]),
        Index(value = ["parentTypeName", "parentId"]),
    ],
)
data class NextActionEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val action: String,
    val successCriteria: String,
    val notes: String? = null,
    val estimateMinutes: Int,
    val parentTypeName: String? = null,
    val parentId: Long? = null,
    val parentSnapshotTitle: String? = null,
    val queuePosition: Int? = null,
    val completedDateEpochDay: Long? = null,
    val completedAtEpochMillis: Long? = null,
    val createdAtEpochMillis: Long,
    val updatedAtEpochMillis: Long,
) {
    fun toDomain(timeLogs: List<NextActionTimeLog> = emptyList()): NextActionItem {
        val parentRef =
            if (parentTypeName == NextActionParentType.FOCUS_SUB_TAB.name && parentId != null) {
                NextActionParentRef(
                    type = NextActionParentType.FOCUS_SUB_TAB,
                    targetId = parentId,
                )
            } else {
                null
            }
        return NextActionItem(
            id = NextActionId(id),
            action = action,
            successCriteria = successCriteria,
            notes = notes,
            estimate = NextActionEstimate.fromMinutes(estimateMinutes),
            parent = parentRef,
            parentSnapshotTitle = parentSnapshotTitle,
            queuePosition = queuePosition,
            timeLogs = timeLogs,
            completedDate = completedDateEpochDay?.let(LocalDate::ofEpochDay),
            completedAtEpochMillis = completedAtEpochMillis,
            createdAtEpochMillis = createdAtEpochMillis,
            updatedAtEpochMillis = updatedAtEpochMillis,
        )
    }
}

@Entity(
    tableName = "next_action_time_logs",
    foreignKeys = [
        ForeignKey(
            entity = NextActionEntity::class,
            parentColumns = ["id"],
            childColumns = ["nextActionId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [
        Index(value = ["nextActionId"]),
        Index(value = ["loggedDateEpochDay"]),
    ],
)
data class NextActionTimeLogEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val nextActionId: Long,
    val durationMinutes: Int,
    val loggedDateEpochDay: Long,
    val loggedAtEpochMillis: Long,
) {
    fun toDomain(): NextActionTimeLog =
        NextActionTimeLog(
            id = NextActionTimeLogId(id),
            nextActionId = NextActionId(nextActionId),
            durationMinutes = durationMinutes,
            loggedDate = LocalDate.ofEpochDay(loggedDateEpochDay),
            loggedAtEpochMillis = loggedAtEpochMillis,
        )
}

data class NextActionWithLogs(
    @Embedded val item: NextActionEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "nextActionId",
    )
    val logs: List<NextActionTimeLogEntity>,
) {
    fun toDomain(): NextActionItem {
        val sortedLogs =
            logs
                .sortedWith(compareBy<NextActionTimeLogEntity> { it.loggedAtEpochMillis }.thenBy { it.id })
                .map { it.toDomain() }
        return item.toDomain(sortedLogs)
    }
}
