package com.np.process.domain.navigation

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class NavigationShellPolicyTest {
    @Test
    fun normalizePinnedScreenIds_filtersUnknownAndDuplicatesPreservingOrder() {
        val normalized =
            NavigationShellPolicy.normalizePinnedScreenIds(
                rawIds =
                    listOf(
                        ScreenId("missing_screen"),
                        ScreenRegistry.FOOD,
                        ScreenRegistry.RESPONSIBILITIES,
                        ScreenRegistry.FOOD,
                    ),
            )

        assertEquals(
            listOf(ScreenRegistry.FOOD, ScreenRegistry.RESPONSIBILITIES),
            normalized,
        )
    }

    @Test
    fun normalizePinnedScreenIds_migratesRetiredFoodTrackingAndDropsHydration() {
        val migrated =
            NavigationShellPolicy.normalizePinnedScreenIds(
                rawIds =
                    listOf(
                        ScreenRegistry.RESPONSIBILITIES,
                        ScreenId("food_tracking"),
                        ScreenId("hydration"),
                        ScreenRegistry.MOVEMENT,
                    ),
            )

        assertEquals(
            listOf(
                ScreenRegistry.RESPONSIBILITIES,
                ScreenRegistry.FOOD,
                ScreenRegistry.MOVEMENT,
            ),
            migrated,
        )
    }

    @Test
    fun normalizePinnedScreenIds_emptyFallsBackToScreensList() {
        val normalized =
            NavigationShellPolicy.normalizePinnedScreenIds(
                rawIds = listOf(ScreenId("obsolete_screen")),
            )

        assertEquals(listOf(ScreenRegistry.SCREENS_LIST), normalized)
    }

    @Test
    fun pinScreen_allowsSettingsAndScreensListAndIgnoresDuplicates() {
        val initial = listOf(ScreenRegistry.RESPONSIBILITIES)
        val afterSettings = NavigationShellPolicy.pinScreen(initial, ScreenRegistry.SETTINGS)
        val afterScreensList = NavigationShellPolicy.pinScreen(afterSettings, ScreenRegistry.SCREENS_LIST)
        val afterDuplicate = NavigationShellPolicy.pinScreen(afterScreensList, ScreenRegistry.SETTINGS)

        assertEquals(
            listOf(
                ScreenRegistry.RESPONSIBILITIES,
                ScreenRegistry.SETTINGS,
                ScreenRegistry.SCREENS_LIST,
            ),
            afterDuplicate,
        )
    }

    @Test
    fun unpinScreen_unpinningLastOtherScreenFallsBackToScreensList() {
        val result =
            NavigationShellPolicy.unpinScreen(
                currentPinned = listOf(ScreenRegistry.RESPONSIBILITIES),
                targetId = ScreenRegistry.RESPONSIBILITIES,
            )

        assertEquals(listOf(ScreenRegistry.SCREENS_LIST), result)
    }

    @Test
    fun unpinScreen_cannotLeaveZeroPinnedWhenScreensListIsSolePinned() {
        val result =
            NavigationShellPolicy.unpinScreen(
                currentPinned = listOf(ScreenRegistry.SCREENS_LIST),
                targetId = ScreenRegistry.SCREENS_LIST,
            )

        assertEquals(listOf(ScreenRegistry.SCREENS_LIST), result)
    }

    @Test
    fun moveUpAndDown_updatesOrderAndScreenOneRespectingBounds() {
        val initial =
            listOf(
                ScreenRegistry.RESPONSIBILITIES,
                ScreenRegistry.FOOD,
                ScreenRegistry.MOVEMENT,
            )

        assertEquals(initial, NavigationShellPolicy.movePinnedScreenUp(initial, ScreenRegistry.RESPONSIBILITIES))
        assertEquals(initial, NavigationShellPolicy.movePinnedScreenDown(initial, ScreenRegistry.MOVEMENT))

        val promoted = NavigationShellPolicy.movePinnedScreenUp(initial, ScreenRegistry.FOOD)
        assertEquals(
            listOf(
                ScreenRegistry.FOOD,
                ScreenRegistry.RESPONSIBILITIES,
                ScreenRegistry.MOVEMENT,
            ),
            promoted,
        )

        val demoted = NavigationShellPolicy.movePinnedScreenDown(promoted, ScreenRegistry.FOOD)
        assertEquals(initial, demoted)
    }

    @Test
    fun nextAndPreviousPinnedScreen_wrapCircularly() {
        val pinned =
            listOf(
                ScreenRegistry.RESPONSIBILITIES,
                ScreenRegistry.FOOD,
                ScreenRegistry.MOVEMENT,
            )

        assertEquals(
            ScreenRegistry.FOOD,
            NavigationShellPolicy.nextPinnedScreen(pinned, ScreenRegistry.RESPONSIBILITIES),
        )
        assertEquals(
            ScreenRegistry.RESPONSIBILITIES,
            NavigationShellPolicy.nextPinnedScreen(pinned, ScreenRegistry.MOVEMENT),
        )
        assertEquals(
            ScreenRegistry.MOVEMENT,
            NavigationShellPolicy.previousPinnedScreen(pinned, ScreenRegistry.RESPONSIBILITIES),
        )
        assertEquals(
            ScreenRegistry.FOOD,
            NavigationShellPolicy.previousPinnedScreen(pinned, ScreenRegistry.MOVEMENT),
        )

        val single = listOf(ScreenRegistry.SCREENS_LIST)
        assertEquals(
            ScreenRegistry.SCREENS_LIST,
            NavigationShellPolicy.nextPinnedScreen(single, ScreenRegistry.SCREENS_LIST),
        )
        assertEquals(
            ScreenRegistry.SCREENS_LIST,
            NavigationShellPolicy.previousPinnedScreen(single, ScreenRegistry.SCREENS_LIST),
        )
    }

    @Test
    fun defaultPinnedLineup_pinsNineCoreScreensInOrderAndKeepsRareScreensUnpinned() {
        assertEquals(
            listOf(
                ScreenRegistry.DASHBOARD,
                ScreenRegistry.NEXT_ACTIONS,
                ScreenRegistry.RESPONSIBILITIES,
                ScreenRegistry.SCRATCHPAD,
                ScreenRegistry.FOOD,
                ScreenRegistry.MOVEMENT,
                ScreenRegistry.GROWTH,
                ScreenRegistry.HOBBIES,
                ScreenRegistry.MIND_JOURNAL,
            ),
            ScreenRegistry.defaultPinnedScreenIds,
        )
        assertTrue(ScreenRegistry.FINANCES !in ScreenRegistry.defaultPinnedScreenIds)
        assertTrue(ScreenRegistry.PEOPLE !in ScreenRegistry.defaultPinnedScreenIds)
        assertTrue(ScreenRegistry.SCREENS_LIST !in ScreenRegistry.defaultPinnedScreenIds)
        assertTrue(ScreenRegistry.SETTINGS !in ScreenRegistry.defaultPinnedScreenIds)
        assertNull(ScreenRegistry.findById(ScreenId("me")))
    }

    @Test
    fun rareSwipeTarget_returnsScreensListOnlyForUnpinnedContentScreens() {
        val pinned = listOf(ScreenRegistry.RESPONSIBILITIES, ScreenRegistry.FOOD)

        assertTrue(NavigationShellPolicy.isRareContentScreen(ScreenRegistry.FINANCES, pinned))
        assertEquals(
            ScreenRegistry.SCREENS_LIST,
            NavigationShellPolicy.resolveRareSwipeTarget(ScreenRegistry.FINANCES, pinned),
        )

        assertFalse(NavigationShellPolicy.isRareContentScreen(ScreenRegistry.RESPONSIBILITIES, pinned))
        assertNull(NavigationShellPolicy.resolveRareSwipeTarget(ScreenRegistry.RESPONSIBILITIES, pinned))

        assertFalse(NavigationShellPolicy.isRareContentScreen(ScreenRegistry.SCREENS_LIST, pinned))
        assertFalse(NavigationShellPolicy.isRareContentScreen(ScreenRegistry.SETTINGS, pinned))
    }

    @Test
    fun resolveSystemBack_followsDrawerRareScreenAndScreenOneMatrix() {
        val pinned =
            listOf(
                ScreenRegistry.FOOD,
                ScreenRegistry.RESPONSIBILITIES,
            )

        assertEquals(
            BackAction.CloseDrawer,
            NavigationShellPolicy.resolveSystemBack(
                isDrawerOpen = true,
                activeScreenId = ScreenRegistry.FOOD,
                pinned = pinned,
            ),
        )
        assertEquals(
            BackAction.NavigateTo(ScreenRegistry.SCREENS_LIST),
            NavigationShellPolicy.resolveSystemBack(
                isDrawerOpen = false,
                activeScreenId = ScreenRegistry.FINANCES,
                pinned = pinned,
            ),
        )
        assertEquals(
            BackAction.NavigateTo(ScreenRegistry.FOOD),
            NavigationShellPolicy.resolveSystemBack(
                isDrawerOpen = false,
                activeScreenId = ScreenRegistry.RESPONSIBILITIES,
                pinned = pinned,
            ),
        )
        assertEquals(
            BackAction.NavigateTo(ScreenRegistry.FOOD),
            NavigationShellPolicy.resolveSystemBack(
                isDrawerOpen = false,
                activeScreenId = ScreenRegistry.SETTINGS,
                pinned = pinned,
            ),
        )
        assertEquals(
            BackAction.NavigateTo(ScreenRegistry.FOOD),
            NavigationShellPolicy.resolveSystemBack(
                isDrawerOpen = false,
                activeScreenId = ScreenRegistry.SCREENS_LIST,
                pinned = pinned,
            ),
        )
        assertEquals(
            BackAction.StayOnScreenOne,
            NavigationShellPolicy.resolveSystemBack(
                isDrawerOpen = false,
                activeScreenId = ScreenRegistry.FOOD,
                pinned = pinned,
            ),
        )
    }

    @Test
    fun visibleSectionsFor_hidesZeroOrSingleSectionAndShowsMultiple() {
        val singleSection =
            ScreenDescriptor(
                id = ScreenId("single"),
                title = "Single",
                icon = ScreenIcon.DASHBOARD,
                kind = ScreenKind.STARTER_PLACEHOLDER,
                sections = listOf(ScreenSection(SectionId("main"), "Main")),
            )
        val twoSections =
            singleSection.copy(
                sections =
                    listOf(
                        ScreenSection(SectionId("log"), "Log"),
                        ScreenSection(SectionId("stats"), "Stats"),
                    ),
            )

        assertTrue(NavigationShellPolicy.visibleSectionsFor(singleSection).isEmpty())
        assertEquals(2, NavigationShellPolicy.visibleSectionsFor(twoSections).size)
    }

    @Test
    fun retiredMeScreen_isDroppedFromPinnedAndNavigation() {
        assertNull(ScreenRegistry.findById(ScreenId("me")))
        val normalized =
            NavigationShellPolicy.normalizePinnedScreenIds(
                rawIds = listOf(ScreenRegistry.DASHBOARD, ScreenId("me"), ScreenRegistry.FOOD),
            )
        assertEquals(listOf(ScreenRegistry.DASHBOARD, ScreenRegistry.FOOD), normalized)
    }

    @Test
    fun movementMigration_deduplicatesRunningTrackingAndWorkoutsAndExposesThreeSections() {
        val migrated =
            NavigationShellPolicy.normalizePinnedScreenIds(
                rawIds =
                    listOf(
                        ScreenRegistry.RESPONSIBILITIES,
                        ScreenId("running_tracking"),
                        ScreenRegistry.FOOD,
                        ScreenId("workouts"),
                    ),
            )
        assertEquals(
            listOf(
                ScreenRegistry.RESPONSIBILITIES,
                ScreenRegistry.MOVEMENT,
                ScreenRegistry.FOOD,
            ),
            migrated,
        )

        val movement = ScreenRegistry.findById(ScreenRegistry.MOVEMENT)!!
        assertEquals(ScreenKind.FEATURE, movement.kind)
        assertEquals(
            listOf("Running", "Strength", "Mobility"),
            NavigationShellPolicy.visibleSectionsFor(movement).map { it.title },
        )
    }

    @Test
    fun promoteDashboardOnce_placesDashboardFirstPreservingRelativeOrderWithoutDuplicates() {
        val promoted =
            NavigationShellPolicy.promoteDashboardOnce(
                pinned =
                    listOf(
                        ScreenRegistry.RESPONSIBILITIES,
                        ScreenRegistry.FOOD,
                        ScreenRegistry.DASHBOARD,
                        ScreenRegistry.MOVEMENT,
                    ),
            )
        assertEquals(
            listOf(
                ScreenRegistry.DASHBOARD,
                ScreenRegistry.RESPONSIBILITIES,
                ScreenRegistry.FOOD,
                ScreenRegistry.MOVEMENT,
            ),
            promoted,
        )
    }

    @Test
    fun mindJournalMigration_replacesDailyNotesInPlaceAndExposesThreeSections() {
        val migrated =
            NavigationShellPolicy.normalizePinnedScreenIds(
                rawIds =
                    listOf(
                        ScreenRegistry.DASHBOARD,
                        ScreenRegistry.FOOD,
                        ScreenId("daily_notes"),
                    ),
            )
        assertEquals(
            listOf(
                ScreenRegistry.DASHBOARD,
                ScreenRegistry.FOOD,
                ScreenRegistry.MIND_JOURNAL,
            ),
            migrated,
        )

        val mind = ScreenRegistry.findById(ScreenRegistry.MIND_JOURNAL)!!
        assertEquals(ScreenKind.FEATURE, mind.kind)
        assertEquals(
            listOf("Journal", "Principles", "Writing"),
            NavigationShellPolicy.visibleSectionsFor(mind).map { it.title },
        )
    }

    @Test
    fun hobbiesScreen_isRegisteredAsPinnedFeatureWithDynamicSections() {
        val hobbies = ScreenRegistry.findById(ScreenRegistry.HOBBIES)!!
        assertEquals(ScreenKind.FEATURE, hobbies.kind)
        assertTrue(ScreenRegistry.HOBBIES in ScreenRegistry.defaultPinnedScreenIds)
        assertTrue(NavigationShellPolicy.visibleSectionsFor(hobbies).isEmpty())
        assertEquals(
            listOf("Music", "Game"),
            NavigationShellPolicy
                .visibleSectionsFor(
                    hobbies.copy(
                        sections =
                            listOf(
                                ScreenSection(SectionId("hobby_1"), "Music"),
                                ScreenSection(SectionId("hobby_3"), "Game"),
                            ),
                    ),
                ).map { it.title },
        )
    }

    @Test
    fun responsibilitiesScreen_isRegisteredAsPinnedFeatureWithThreeSections() {
        val resp = ScreenRegistry.findById(ScreenRegistry.RESPONSIBILITIES)!!
        assertEquals(ScreenKind.FEATURE, resp.kind)
        assertTrue(ScreenRegistry.RESPONSIBILITIES in ScreenRegistry.defaultPinnedScreenIds)
        assertEquals(
            listOf("Today", "Routines", "Backlog"),
            NavigationShellPolicy.visibleSectionsFor(resp).map { it.title },
        )
    }

    @Test
    fun financesScreen_isRegisteredAsRareFeatureWithThreeSections() {
        val finances = ScreenRegistry.findById(ScreenRegistry.FINANCES)!!
        assertEquals(ScreenKind.FEATURE, finances.kind)
        assertTrue(ScreenRegistry.FINANCES !in ScreenRegistry.defaultPinnedScreenIds)
        assertEquals(
            listOf("Overview", "Accounts", "Bills"),
            NavigationShellPolicy.visibleSectionsFor(finances).map { it.title },
        )
    }

    @Test
    fun growthScreen_isRegisteredAsPinnedFeatureWithDynamicSections() {
        val growth = ScreenRegistry.findById(ScreenRegistry.GROWTH)!!
        assertEquals(ScreenKind.FEATURE, growth.kind)
        assertTrue(ScreenRegistry.GROWTH in ScreenRegistry.defaultPinnedScreenIds)
        assertTrue(NavigationShellPolicy.visibleSectionsFor(growth).isEmpty())
    }

    @Test
    fun peopleScreen_isRegisteredAsRareFeatureWithThreeSections() {
        val people = ScreenRegistry.findById(ScreenRegistry.PEOPLE)!!
        assertEquals(ScreenKind.FEATURE, people.kind)
        assertTrue(ScreenRegistry.PEOPLE !in ScreenRegistry.defaultPinnedScreenIds)
        assertEquals(
            listOf("Circles", "Catch-Ups", "Occasions"),
            NavigationShellPolicy.visibleSectionsFor(people).map { it.title },
        )
    }

    @Test
    fun inboxScreen_isRegisteredAsPinnedFeatureWithNoSections() {
        val inbox = ScreenRegistry.findById(ScreenRegistry.SCRATCHPAD)!!
        assertEquals("Inbox", inbox.title)
        assertEquals(ScreenKind.FEATURE, inbox.kind)
        assertTrue(ScreenRegistry.SCRATCHPAD in ScreenRegistry.defaultPinnedScreenIds)
        assertTrue(NavigationShellPolicy.visibleSectionsFor(inbox).isEmpty())
    }

    @Test
    fun nextActionsScreen_isRegisteredAsPinnedWithTwoSectionsAndPromotesAfterDashboardOnce() {
        val nextActions = ScreenRegistry.findById(ScreenRegistry.NEXT_ACTIONS)!!
        assertEquals(ScreenKind.FEATURE, nextActions.kind)
        assertTrue(ScreenRegistry.NEXT_ACTIONS in ScreenRegistry.defaultPinnedScreenIds)
        assertEquals(
            listOf("Pipeline", "History"),
            NavigationShellPolicy.visibleSectionsFor(nextActions).map { it.title },
        )

        val promoted =
            NavigationShellPolicy.promoteNextActionsOnce(
                pinned = listOf(ScreenRegistry.DASHBOARD, ScreenRegistry.RESPONSIBILITIES, ScreenRegistry.FOOD),
            )
        assertEquals(
            listOf(
                ScreenRegistry.DASHBOARD,
                ScreenRegistry.NEXT_ACTIONS,
                ScreenRegistry.RESPONSIBILITIES,
                ScreenRegistry.FOOD,
            ),
            promoted,
        )
        assertEquals(promoted, NavigationShellPolicy.promoteNextActionsOnce(promoted))
    }
}
