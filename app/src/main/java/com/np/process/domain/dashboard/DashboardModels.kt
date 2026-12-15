package com.np.process.domain.dashboard

import com.np.process.domain.finances.BalanceSnapshot
import com.np.process.domain.finances.BillPayment
import com.np.process.domain.finances.CurrencyOption
import com.np.process.domain.finances.FinancialAccount
import com.np.process.domain.finances.FinancialAccountId
import com.np.process.domain.finances.RecurringBill
import com.np.process.domain.finances.RecurringBillId
import com.np.process.domain.food.MealEntry
import com.np.process.domain.growth.CertTalkItem
import com.np.process.domain.growth.StudySession
import com.np.process.domain.growth.Venture
import com.np.process.domain.growth.VentureId
import com.np.process.domain.growth.VentureUpdate
import com.np.process.domain.hobbies.HobbyId
import com.np.process.domain.hobbies.HobbyPracticeSession
import com.np.process.domain.hobbies.HobbySection
import com.np.process.domain.me.EyesightSnapshot
import com.np.process.domain.me.LifeProgress
import com.np.process.domain.me.WeightSnapshot
import com.np.process.domain.mind.JournalEntry
import com.np.process.domain.mind.WritingPiece
import com.np.process.domain.movement.MobilitySession
import com.np.process.domain.movement.RunningSession
import com.np.process.domain.movement.StrengthSession
import com.np.process.domain.navigation.ScreenId
import com.np.process.domain.navigation.ScreenRegistry
import com.np.process.domain.navigation.SectionId
import com.np.process.domain.people.CatchUpLog
import com.np.process.domain.people.PersonId
import com.np.process.domain.people.PersonRecord
import com.np.process.domain.responsibilities.ResponsibilityRoutine
import com.np.process.domain.responsibilities.ResponsibilityTask
import com.np.process.domain.responsibilities.RoutineCompletion
import com.np.process.domain.xp.LevelProgress
import java.time.LocalDate
import java.time.LocalTime

// State: state/dashboard.md#3-capabilities
data class DashboardActivityItem(
    val key: String,
    val targetScreenId: ScreenId,
    val targetSectionId: SectionId? = null,
    val domainTag: String,
    val summary: String,
    val displayTime: LocalTime?,
    val sortEpochMillis: Long,
    val xpEarned: Int,
)

data class DashboardCue(
    val id: String,
    val title: String,
    val subtitle: String,
    val targetScreenId: ScreenId,
    val targetSectionId: SectionId? = null,
)

data class DashboardSummary(
    val levelProgress: LevelProgress,
    val todayFeed: List<DashboardActivityItem>,
    val upNextCues: List<DashboardCue>,
    val lifeProgress: LifeProgress? = null,
)

enum class DashboardHistoryDomainFilter(
    val label: String,
    val targetScreenId: ScreenId?,
) {
    ALL("All", null),
    FOOD("Food", ScreenRegistry.FOOD),
    MOVEMENT("Movement", ScreenRegistry.MOVEMENT),
    RESPONSIBILITIES("Responsibilities", ScreenRegistry.RESPONSIBILITIES),
    MIND("Mind & Journal", ScreenRegistry.MIND_JOURNAL),
    HOBBIES("Hobbies", ScreenRegistry.HOBBIES),
    ME("Me", ScreenRegistry.ME),
    FINANCES("Finances", ScreenRegistry.FINANCES),
    GROWTH("Growth", ScreenRegistry.GROWTH),
    PEOPLE("People", ScreenRegistry.PEOPLE),
}

data class DashboardHistoryDay(
    val date: LocalDate,
    val items: List<DashboardActivityItem>,
)

data class DashboardHistoryPage(
    val days: List<DashboardHistoryDay>,
    val windowStartDate: LocalDate,
    val windowEndDate: LocalDate,
    val hasEarlierEntries: Boolean,
)

data class DashboardHistoryData(
    val runningSessions: List<RunningSession> = emptyList(),
    val strengthSessions: List<StrengthSession> = emptyList(),
    val mobilitySessions: List<MobilitySession> = emptyList(),
    val mealEntries: List<MealEntry> = emptyList(),
    val weightSnapshots: List<WeightSnapshot> = emptyList(),
    val eyesightSnapshots: List<EyesightSnapshot> = emptyList(),
    val journalEntries: List<JournalEntry> = emptyList(),
    val writingPieces: List<WritingPiece> = emptyList(),
    val hobbySectionsById: Map<HobbyId, HobbySection> = emptyMap(),
    val hobbyPractices: List<HobbyPracticeSession> = emptyList(),
    val completedTasks: List<ResponsibilityTask> = emptyList(),
    val routinesById: Map<com.np.process.domain.responsibilities.RoutineId, ResponsibilityRoutine> = emptyMap(),
    val routineCompletions: List<RoutineCompletion> = emptyList(),
    val financeCurrency: CurrencyOption = CurrencyOption.DEFAULT,
    val financeAccountsById: Map<FinancialAccountId, FinancialAccount> = emptyMap(),
    val balanceSnapshots: List<BalanceSnapshot> = emptyList(),
    val financeBillsById: Map<RecurringBillId, RecurringBill> = emptyMap(),
    val billPayments: List<BillPayment> = emptyList(),
    val studySessions: List<StudySession> = emptyList(),
    val venturesById: Map<VentureId, Venture> = emptyMap(),
    val ventureUpdates: List<VentureUpdate> = emptyList(),
    val certTalksCompleted: List<CertTalkItem> = emptyList(),
    val peopleById: Map<PersonId, PersonRecord> = emptyMap(),
    val catchUps: List<CatchUpLog> = emptyList(),
)
