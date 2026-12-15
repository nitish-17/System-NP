package com.np.process.domain.dashboard

import com.np.process.domain.finances.AccountCategory
import com.np.process.domain.finances.BalanceSnapshot
import com.np.process.domain.finances.BalanceSnapshotId
import com.np.process.domain.finances.CurrencyOption
import com.np.process.domain.finances.FinancialAccount
import com.np.process.domain.finances.FinancialAccountId
import com.np.process.domain.finances.MoneyAmount
import com.np.process.domain.food.MealEntry
import com.np.process.domain.food.MealEntryId
import com.np.process.domain.food.MealSlot
import com.np.process.domain.growth.GrowthCueRecommendation
import com.np.process.domain.growth.GrowthMinutes
import com.np.process.domain.growth.StudySession
import com.np.process.domain.growth.StudySessionId
import com.np.process.domain.hobbies.HobbyId
import com.np.process.domain.hobbies.HobbyLesson
import com.np.process.domain.hobbies.HobbyLessonId
import com.np.process.domain.hobbies.HobbyPracticeId
import com.np.process.domain.hobbies.HobbyPracticeSession
import com.np.process.domain.hobbies.HobbySection
import com.np.process.domain.hobbies.PracticeMinutes
import com.np.process.domain.me.WeightKg
import com.np.process.domain.me.WeightSnapshot
import com.np.process.domain.me.WeightSnapshotId
import com.np.process.domain.mind.JournalEntry
import com.np.process.domain.mind.JournalEntryId
import com.np.process.domain.mind.WritingPiece
import com.np.process.domain.mind.WritingPieceId
import com.np.process.domain.movement.DistanceKm
import com.np.process.domain.movement.DurationMinutes
import com.np.process.domain.movement.MovementSection
import com.np.process.domain.movement.MovementWorkoutItem
import com.np.process.domain.movement.RpeScore
import com.np.process.domain.movement.RunningSession
import com.np.process.domain.movement.RunningSessionId
import com.np.process.domain.movement.WeeklyRhythmProgress
import com.np.process.domain.movement.WeeklyZone2Progress
import com.np.process.domain.movement.WorkoutQueueItemId
import com.np.process.domain.navigation.ScreenRegistry
import com.np.process.domain.people.CatchUpKind
import com.np.process.domain.people.CatchUpLog
import com.np.process.domain.people.CatchUpLogId
import com.np.process.domain.people.PeopleCueRecommendation
import com.np.process.domain.people.PersonId
import com.np.process.domain.people.PersonRecord
import com.np.process.domain.people.SocialCircle
import com.np.process.domain.responsibilities.EnergyLevel
import com.np.process.domain.responsibilities.ResponsibilityCategory
import com.np.process.domain.responsibilities.ResponsibilityTask
import com.np.process.domain.responsibilities.TaskId
import com.np.process.domain.responsibilities.TimeBlock
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneOffset

class DashboardPoliciesTest {
    private val today = LocalDate.of(2026, 12, 8)
    private val zone = ZoneOffset.UTC

    @Test
    fun buildTodayFeed_sortsChronologicallyAcrossDomainsWithXpAmounts() {
        val mealMillis = today.atTime(8, 30).atZone(zone).toInstant().toEpochMilli()
        val weightMillis = today.atTime(7, 0).atZone(zone).toInstant().toEpochMilli()
        val runMillis = today.atTime(18, 0).atZone(zone).toInstant().toEpochMilli()

        val feed =
            DashboardPolicies.buildTodayFeed(
                today = today,
                zoneId = zone,
                runningSessions =
                    listOf(
                        RunningSession(
                            id = RunningSessionId(1),
                            date = today,
                            distanceKm = DistanceKm(5.0),
                            durationMinutes = DurationMinutes(30),
                            rpe = RpeScore(6),
                            notes = null,
                            updatedAtEpochMillis = runMillis,
                        ),
                    ),
                strengthSessions = emptyList(),
                mobilitySessions = emptyList(),
                mealEntries =
                    listOf(
                        MealEntry(
                            id = MealEntryId(1),
                            date = today,
                            slot = MealSlot.BREAKFAST,
                            foodText = "Oats",
                            portionNote = null,
                            time = LocalTime.of(8, 30),
                            createdAtEpochMillis = mealMillis + 5_000L,
                        ),
                    ),
                weightSnapshots =
                    listOf(
                        WeightSnapshot(
                            id = WeightSnapshotId(1),
                            weightKg = WeightKg(71.5),
                            date = today,
                            note = null,
                            updatedAtEpochMillis = weightMillis,
                        ),
                    ),
                eyesightSnapshots = emptyList(),
                journalEntries =
                    listOf(
                        JournalEntry(
                            id = JournalEntryId(1),
                            date = today,
                            reflectionText = "Clear mind",
                            updatedAtEpochMillis = runMillis + 1_000L,
                        ),
                    ),
                writingPieces =
                    listOf(
                        WritingPiece(
                            id = WritingPieceId(1),
                            date = today,
                            title = "Essay",
                            body = "Body",
                            updatedAtEpochMillis = runMillis + 2_000L,
                        ),
                    ),
                hobbySectionsById =
                    mapOf(
                        HobbyId(1) to HobbySection(HobbyId(1), "Music", HobbySection.DEFAULT_MUSIC_DAYS, 0, 1L),
                    ),
                hobbyPractices =
                    listOf(
                        HobbyPracticeSession(
                            id = HobbyPracticeId(1),
                            hobbyId = HobbyId(1),
                            date = today,
                            durationMinutes = PracticeMinutes(30),
                            lessonTitle = "Scales",
                            notes = null,
                            updatedAtEpochMillis = runMillis + 3_000L,
                        ),
                    ),
                completedTasksToday =
                    listOf(
                        ResponsibilityTask(
                            id = TaskId(1),
                            title = "Send weekly status",
                            dueDate = today,
                            category = ResponsibilityCategory.WORK,
                            timeBlock = TimeBlock.MORNING,
                            energyLevel = EnergyLevel.MEDIUM,
                            notes = null,
                            completedOnDate = today,
                            completedAtEpochMillis = runMillis + 4_000L,
                            updatedAtEpochMillis = runMillis + 4_000L,
                        ),
                    ),
                financeCurrency = CurrencyOption.INR,
                financeAccountsById =
                    mapOf(
                        FinancialAccountId(1) to FinancialAccount(FinancialAccountId(1), "HDFC", AccountCategory.BANK_CASH, null, 1L),
                    ),
                balanceSnapshotsToday =
                    listOf(
                        BalanceSnapshot(
                            id = BalanceSnapshotId(1),
                            accountId = FinancialAccountId(1),
                            amount = MoneyAmount(100000.0),
                            date = today,
                            note = null,
                            updatedAtEpochMillis = runMillis + 5_000L,
                        ),
                    ),
                studySessionsToday =
                    listOf(
                        StudySession(
                            id = StudySessionId(1),
                            date = today,
                            durationMinutes = GrowthMinutes(35),
                            topicTitle = "Compilers",
                            notes = null,
                            updatedAtEpochMillis = runMillis + 6_000L,
                        ),
                    ),
                peopleById =
                    mapOf(
                        PersonId(1) to PersonRecord(PersonId(1), "Mom", SocialCircle.FAMILY, null, null, null, 1L),
                    ),
                catchUpsToday =
                    listOf(
                        CatchUpLog(
                            id = CatchUpLogId(1),
                            personId = PersonId(1),
                            date = today,
                            kind = CatchUpKind.CALL,
                            notes = null,
                            updatedAtEpochMillis = runMillis + 7_000L,
                        ),
                    ),
            )

        assertEquals(
            listOf("Weight", "Food", "Running", "Journal", "Writing", "Music", "Responsibilities", "Finances", "Growth", "People"),
            feed.map { it.domainTag },
        )
        assertEquals(listOf(25, 25, 100, 25, 50, 50, 25, 25, 50, 25), feed.map { it.xpEarned })
    }

    @Test
    fun buildUpNextCues_reflectsActiveDomainProgressAndClearsWhenComplete() {
        val musicSection = HobbySection(HobbyId(1), "Music", HobbySection.DEFAULT_MUSIC_DAYS, 0, 1L)
        val artSection = HobbySection(HobbyId(2), "Art", HobbySection.DEFAULT_ART_DAYS, 1, 1L)
        val cuesMissingAll =
            DashboardPolicies.buildUpNextCues(
                today = today,
                nowTime = LocalTime.of(9, 0),
                weeklyZone2Progress = WeeklyZone2Progress(1, 3, today, today.plusDays(6)),
                todayRunsCount = 0,
                todayMeals = emptyList(),
                todayJournalCount = 0,
                hasWeightSnapshot = false,
                hobbySections = listOf(musicSection, artSection),
                todayHobbyPractices = emptyList(),
                pendingHobbyLessons =
                    listOf(
                        HobbyLesson(HobbyLessonId(1), artSection.id, "Perspective", null, false, 0, null, 1L),
                    ),
                remainingResponsibilitiesCount = 2,
                dueSoonUnpaidBillsCount = 1,
                growthCueRecommendation =
                    GrowthCueRecommendation(ScreenRegistry.GROWTH_SECTION_VENTURES, "Venture: Ship MVP"),
                peopleCueRecommendation =
                    PeopleCueRecommendation(ScreenRegistry.PEOPLE_SECTION_OCCASIONS, "Occasion: Mom Birthday"),
            )
        assertEquals(
            listOf(
                ScreenRegistry.MOVEMENT,
                ScreenRegistry.RESPONSIBILITIES,
                ScreenRegistry.FINANCES,
                ScreenRegistry.GROWTH,
                ScreenRegistry.PEOPLE,
                ScreenRegistry.FOOD,
                ScreenRegistry.MIND_JOURNAL,
                ScreenRegistry.HOBBIES,
                ScreenRegistry.ME,
            ),
            cuesMissingAll.map { it.targetScreenId },
        )
        assertEquals(ScreenRegistry.MOVEMENT_SECTION_RUNNING, cuesMissingAll.first().targetSectionId)
        val respCue = cuesMissingAll.first { it.targetScreenId == ScreenRegistry.RESPONSIBILITIES }
        assertEquals(ScreenRegistry.RESPONSIBILITIES_SECTION_TODAY, respCue.targetSectionId)
        val finCue = cuesMissingAll.first { it.targetScreenId == ScreenRegistry.FINANCES }
        assertEquals(ScreenRegistry.FINANCES_SECTION_BILLS, finCue.targetSectionId)
        val growthCue = cuesMissingAll.first { it.targetScreenId == ScreenRegistry.GROWTH }
        assertEquals(ScreenRegistry.GROWTH_SECTION_VENTURES, growthCue.targetSectionId)
        val peopleCue = cuesMissingAll.first { it.targetScreenId == ScreenRegistry.PEOPLE }
        assertEquals(ScreenRegistry.PEOPLE_SECTION_OCCASIONS, peopleCue.targetSectionId)
        val hobbyCue = cuesMissingAll.first { it.targetScreenId == ScreenRegistry.HOBBIES }
        assertEquals(artSection.sectionId, hobbyCue.targetSectionId)
        assertEquals("Art · Next: Perspective", hobbyCue.subtitle)

        val tuesdayGame =
            HobbySection(
                id = HobbyId(3),
                name = "Game",
                scheduleDays = setOf(today.dayOfWeek),
                sortOrder = 2,
                updatedAtEpochMillis = 1L,
            )
        val combinedCue =
            DashboardPolicies.buildUpNextCues(
                today = today,
                weeklyZone2Progress = WeeklyZone2Progress(3, 3, today, today.plusDays(6)),
                todayRunsCount = 1,
                todayMeals =
                    listOf(
                        MealEntry(
                            id = MealEntryId(1),
                            date = today,
                            slot = MealSlot.BREAKFAST,
                            foodText = "Oats",
                            portionNote = null,
                            time = LocalTime.of(8, 30),
                            createdAtEpochMillis = 1L,
                        ),
                    ),
                todayJournalCount = 1,
                hasWeightSnapshot = true,
                hobbySections = listOf(musicSection, artSection, tuesdayGame),
            ).single { it.targetScreenId == ScreenRegistry.HOBBIES }
        assertEquals("Due today: Art, Game", combinedCue.subtitle)
        assertEquals(artSection.sectionId, combinedCue.targetSectionId)

        val cuesAllDone =
            DashboardPolicies.buildUpNextCues(
                today = today,
                nowTime = LocalTime.of(9, 0),
                weeklyZone2Progress = WeeklyZone2Progress(3, 3, today, today.plusDays(6)),
                todayRunsCount = 1,
                todayMeals =
                    listOf(
                        MealEntry(
                            id = MealEntryId(1),
                            date = today,
                            slot = MealSlot.BREAKFAST,
                            foodText = "Oats",
                            portionNote = null,
                            time = LocalTime.of(8, 30),
                            createdAtEpochMillis = 1L,
                        ),
                    ),
                todayJournalCount = 1,
                hasWeightSnapshot = true,
                hobbySections = listOf(musicSection, artSection),
                todayHobbyPractices =
                    listOf(
                        HobbyPracticeSession(
                            id = HobbyPracticeId(2),
                            hobbyId = artSection.id,
                            date = today,
                            durationMinutes = null,
                            lessonTitle = "Perspective",
                            notes = null,
                            updatedAtEpochMillis = 1L,
                        ),
                    ),
                remainingResponsibilitiesCount = 0,
                dueSoonUnpaidBillsCount = 0,
                growthCueRecommendation = null,
                peopleCueRecommendation = null,
            )
        assertTrue(cuesAllDone.isEmpty())
    }

    @Test
    fun buildUpNextCues_suppressesMovementCueOnceRunIsLoggedToday() {
        val beforeRunToday =
            DashboardPolicies.buildUpNextCues(
                today = today,
                nowTime = LocalTime.of(9, 0),
                weeklyZone2Progress = WeeklyZone2Progress(1, 3, today, today.plusDays(6)),
                todayRunsCount = 0,
                todayMeals = emptyList(),
                todayJournalCount = 1,
                hasWeightSnapshot = true,
            )
        assertTrue(beforeRunToday.any { it.id == "cue_movement_today" })

        val afterRunToday =
            DashboardPolicies.buildUpNextCues(
                today = today,
                nowTime = LocalTime.of(9, 0),
                weeklyZone2Progress = WeeklyZone2Progress(1, 3, today, today.plusDays(6)),
                todayRunsCount = 1,
                todayMeals = emptyList(),
                todayJournalCount = 1,
                hasWeightSnapshot = true,
            )
        assertFalse(afterRunToday.any { it.id == "cue_movement_today" })
    }

    @Test
    fun buildUpNextCues_movementRespectsNextOnDateAndConsolidatesSections() {
        val monday = today
        val sunday = today.plusDays(6)

        // Running deferred until tomorrow -> omitted when Strength/Mobility target is 0
        val deferredRunOnly =
            DashboardPolicies.buildUpNextCues(
                today = today,
                weeklyZone2Progress = WeeklyZone2Progress(1, 3, monday, sunday, nextOnDate = today.plusDays(1)),
                todayRunsCount = 0,
                hasWeightSnapshot = true,
                todayJournalCount = 1,
            )
        assertFalse(deferredRunOnly.any { it.id == "cue_movement_today" })

        // Becomes active again on the exact Next-On Date (today == nextOnDate)
        val resumedToday =
            DashboardPolicies.buildUpNextCues(
                today = today,
                weeklyZone2Progress = WeeklyZone2Progress(1, 3, monday, sunday, nextOnDate = today),
                todayRunsCount = 0,
                hasWeightSnapshot = true,
                todayJournalCount = 1,
            )
        val resumedCue = resumedToday.first { it.id == "cue_movement_today" }
        assertEquals(ScreenRegistry.MOVEMENT_SECTION_RUNNING, resumedCue.targetSectionId)

        // Multiple Movement sections (Running deferred, Strength + Mobility eligible with Strength queued workout)
        val queuedStrength =
            MovementWorkoutItem(
                id = WorkoutQueueItemId(1),
                section = MovementSection.STRENGTH,
                title = "Upper Push",
                notes = null,
                isCompleted = false,
                sortOrder = 0,
                completedAtEpochMillis = null,
                updatedAtEpochMillis = 10L,
            )
        val combined =
            DashboardPolicies.buildUpNextCues(
                today = today,
                weeklyZone2Progress = WeeklyZone2Progress(1, 3, monday, sunday, nextOnDate = today.plusDays(2)),
                weeklyStrengthProgress = WeeklyRhythmProgress(0, 2, monday, sunday),
                weeklyMobilityProgress = WeeklyRhythmProgress(1, 3, monday, sunday),
                pendingMovementWorkouts = listOf(queuedStrength),
                hasWeightSnapshot = true,
                todayJournalCount = 1,
            )
        val movementCues = combined.filter { it.targetScreenId == ScreenRegistry.MOVEMENT }
        assertEquals(1, movementCues.size)
        val cue = movementCues.single()
        assertEquals("Movement", cue.title)
        assertEquals(ScreenRegistry.MOVEMENT_SECTION_STRENGTH, cue.targetSectionId)
        assertTrue(cue.subtitle.contains("Strength: Upper Push (0/2)"))
        assertTrue(cue.subtitle.contains("Mobility (1/3)"))
        assertFalse(cue.subtitle.contains("Running"))
    }

    @Test
    fun activeFoodSlotFor_matchesAllWindowBoundaries() {
        assertEquals(MealSlot.BREAKFAST, DashboardPolicies.activeFoodSlotFor(LocalTime.of(0, 0)))
        assertEquals(MealSlot.BREAKFAST, DashboardPolicies.activeFoodSlotFor(LocalTime.of(10, 59)))
        assertEquals(MealSlot.LUNCH, DashboardPolicies.activeFoodSlotFor(LocalTime.of(11, 0)))
        assertEquals(MealSlot.LUNCH, DashboardPolicies.activeFoodSlotFor(LocalTime.of(15, 59)))
        assertEquals(MealSlot.DINNER, DashboardPolicies.activeFoodSlotFor(LocalTime.of(16, 0)))
        assertEquals(MealSlot.DINNER, DashboardPolicies.activeFoodSlotFor(LocalTime.of(19, 59)))
        assertEquals(MealSlot.SNACK, DashboardPolicies.activeFoodSlotFor(LocalTime.of(20, 0)))
        assertEquals(MealSlot.SNACK, DashboardPolicies.activeFoodSlotFor(LocalTime.of(23, 59)))
    }

    @Test
    fun buildUpNextCues_foodCueTracksActiveTimeWindowAndIgnoresEarlierSkippedSlots() {
        val breakfast =
            MealEntry(
                id = MealEntryId(1),
                date = today,
                slot = MealSlot.BREAKFAST,
                foodText = "Eggs",
                portionNote = null,
                time = LocalTime.of(8, 30),
                createdAtEpochMillis = 1L,
            )
        val lunch =
            MealEntry(
                id = MealEntryId(2),
                date = today,
                slot = MealSlot.LUNCH,
                foodText = "Rice",
                portionNote = null,
                time = LocalTime.of(13, 0),
                createdAtEpochMillis = 2L,
            )
        val dinner =
            MealEntry(
                id = MealEntryId(3),
                date = today,
                slot = MealSlot.DINNER,
                foodText = "Soup",
                portionNote = null,
                time = LocalTime.of(19, 0),
                createdAtEpochMillis = 3L,
            )
        val snack =
            MealEntry(
                id = MealEntryId(4),
                date = today,
                slot = MealSlot.SNACK,
                foodText = "Apple",
                portionNote = null,
                time = LocalTime.of(21, 0),
                createdAtEpochMillis = 4L,
            )

        fun foodCueAt(
            time: LocalTime,
            meals: List<MealEntry>,
        ): DashboardCue? =
            DashboardPolicies
                .buildUpNextCues(
                    today = today,
                    nowTime = time,
                    weeklyZone2Progress = WeeklyZone2Progress(3, 3, today, today.plusDays(6)),
                    todayRunsCount = 1,
                    todayMeals = meals,
                    todayJournalCount = 1,
                    hasWeightSnapshot = true,
                ).firstOrNull { it.id == "cue_food_today" }

        assertEquals("Breakfast not logged today yet", foodCueAt(LocalTime.of(9, 30), emptyList())?.subtitle)
        assertEquals(null, foodCueAt(LocalTime.of(9, 30), listOf(breakfast)))

        // Logging breakfast does not clear the Lunch window cue once 11:00 arrives
        assertEquals("Lunch not logged today yet", foodCueAt(LocalTime.of(12, 30), listOf(breakfast))?.subtitle)
        // Skipping breakfast and logging lunch still clears the Lunch window cue
        assertEquals(null, foodCueAt(LocalTime.of(12, 30), listOf(lunch)))

        assertEquals("Dinner not logged today yet", foodCueAt(LocalTime.of(18, 0), listOf(breakfast, lunch))?.subtitle)
        assertEquals(null, foodCueAt(LocalTime.of(18, 0), listOf(dinner)))

        assertEquals("Snack not logged today yet", foodCueAt(LocalTime.of(21, 30), listOf(breakfast, lunch, dinner))?.subtitle)
        assertEquals(null, foodCueAt(LocalTime.of(21, 30), listOf(snack)))
    }
}
