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
                        ScreenRegistry.NEXT_ACTIONS,
                        ScreenRegistry.DASHBOARD,
                        ScreenRegistry.NEXT_ACTIONS,
                    ),
            )

        assertEquals(
            listOf(ScreenRegistry.NEXT_ACTIONS, ScreenRegistry.DASHBOARD),
            normalized,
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
        val initial = listOf(ScreenRegistry.DASHBOARD)
        val afterSettings = NavigationShellPolicy.pinScreen(initial, ScreenRegistry.SETTINGS)
        val afterScreensList = NavigationShellPolicy.pinScreen(afterSettings, ScreenRegistry.SCREENS_LIST)
        val afterDuplicate = NavigationShellPolicy.pinScreen(afterScreensList, ScreenRegistry.SETTINGS)

        assertEquals(
            listOf(
                ScreenRegistry.DASHBOARD,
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
                currentPinned = listOf(ScreenRegistry.DASHBOARD),
                targetId = ScreenRegistry.DASHBOARD,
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
                ScreenRegistry.DASHBOARD,
                ScreenRegistry.NEXT_ACTIONS,
                ScreenRegistry.SETTINGS,
            )

        assertEquals(initial, NavigationShellPolicy.movePinnedScreenUp(initial, ScreenRegistry.DASHBOARD))
        assertEquals(initial, NavigationShellPolicy.movePinnedScreenDown(initial, ScreenRegistry.SETTINGS))

        val promoted = NavigationShellPolicy.movePinnedScreenUp(initial, ScreenRegistry.NEXT_ACTIONS)
        assertEquals(
            listOf(
                ScreenRegistry.NEXT_ACTIONS,
                ScreenRegistry.DASHBOARD,
                ScreenRegistry.SETTINGS,
            ),
            promoted,
        )

        val demoted = NavigationShellPolicy.movePinnedScreenDown(promoted, ScreenRegistry.NEXT_ACTIONS)
        assertEquals(initial, demoted)
    }

    @Test
    fun nextAndPreviousPinnedScreen_wrapCircularly() {
        val pinned =
            listOf(
                ScreenRegistry.DASHBOARD,
                ScreenRegistry.NEXT_ACTIONS,
                ScreenRegistry.SETTINGS,
            )

        assertEquals(
            ScreenRegistry.NEXT_ACTIONS,
            NavigationShellPolicy.nextPinnedScreen(pinned, ScreenRegistry.DASHBOARD),
        )
        assertEquals(
            ScreenRegistry.DASHBOARD,
            NavigationShellPolicy.nextPinnedScreen(pinned, ScreenRegistry.SETTINGS),
        )
        assertEquals(
            ScreenRegistry.SETTINGS,
            NavigationShellPolicy.previousPinnedScreen(pinned, ScreenRegistry.DASHBOARD),
        )
        assertEquals(
            ScreenRegistry.NEXT_ACTIONS,
            NavigationShellPolicy.previousPinnedScreen(pinned, ScreenRegistry.SETTINGS),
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
    fun defaultPinnedLineup_pinsNextActionsAndDashboardWithZeroPreseededFocusScreens() {
        assertEquals(
            listOf(
                ScreenRegistry.NEXT_ACTIONS,
                ScreenRegistry.DASHBOARD,
            ),
            ScreenRegistry.defaultPinnedScreenIds,
        )
        assertTrue(ScreenRegistry.SCREENS_LIST !in ScreenRegistry.defaultPinnedScreenIds)
        assertTrue(ScreenRegistry.SETTINGS !in ScreenRegistry.defaultPinnedScreenIds)
        assertNull(ScreenRegistry.findBuiltInById(ScreenId("growth")))
        assertNull(ScreenRegistry.findBuiltInById(ScreenId("hobbies")))
        assertEquals(
            ScreenIconRef.Library("label_important"),
            ScreenRegistry.findBuiltInById(ScreenRegistry.NEXT_ACTIONS)?.icon,
        )
        assertEquals(
            ScreenIconRef.Library("dashboard"),
            ScreenRegistry.findBuiltInById(ScreenRegistry.DASHBOARD)?.icon,
        )
        assertEquals(
            ScreenIconRef.Library("tune"),
            ScreenRegistry.findBuiltInById(ScreenRegistry.SCREENS_LIST)?.icon,
        )
        assertEquals(
            ScreenIconRef.Library("settings"),
            ScreenRegistry.findBuiltInById(ScreenRegistry.SETTINGS)?.icon,
        )
    }

    @Test
    fun rareSwipeTarget_returnsScreensListOnlyForUnpinnedContentScreens() {
        val pinned = listOf(ScreenRegistry.NEXT_ACTIONS)

        assertTrue(NavigationShellPolicy.isRareContentScreen(ScreenRegistry.DASHBOARD, pinned))
        assertEquals(
            ScreenRegistry.SCREENS_LIST,
            NavigationShellPolicy.resolveRareSwipeTarget(ScreenRegistry.DASHBOARD, pinned),
        )

        assertFalse(NavigationShellPolicy.isRareContentScreen(ScreenRegistry.NEXT_ACTIONS, pinned))
        assertNull(NavigationShellPolicy.resolveRareSwipeTarget(ScreenRegistry.NEXT_ACTIONS, pinned))

        assertFalse(NavigationShellPolicy.isRareContentScreen(ScreenRegistry.SCREENS_LIST, pinned))
        assertFalse(NavigationShellPolicy.isRareContentScreen(ScreenRegistry.SETTINGS, pinned))
    }

    @Test
    fun resolveSystemBack_followsDrawerRareScreenAndScreenOneMatrix() {
        val pinned =
            listOf(
                ScreenRegistry.NEXT_ACTIONS,
                ScreenRegistry.SETTINGS,
            )

        assertEquals(
            BackAction.CloseDrawer,
            NavigationShellPolicy.resolveSystemBack(
                isDrawerOpen = true,
                activeScreenId = ScreenRegistry.NEXT_ACTIONS,
                pinned = pinned,
            ),
        )
        assertEquals(
            BackAction.NavigateTo(ScreenRegistry.SCREENS_LIST),
            NavigationShellPolicy.resolveSystemBack(
                isDrawerOpen = false,
                activeScreenId = ScreenRegistry.DASHBOARD,
                pinned = pinned,
            ),
        )
        assertEquals(
            BackAction.NavigateTo(ScreenRegistry.NEXT_ACTIONS),
            NavigationShellPolicy.resolveSystemBack(
                isDrawerOpen = false,
                activeScreenId = ScreenRegistry.SETTINGS,
                pinned = pinned,
            ),
        )
        assertEquals(
            BackAction.NavigateTo(ScreenRegistry.NEXT_ACTIONS),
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
                activeScreenId = ScreenRegistry.NEXT_ACTIONS,
                pinned = pinned,
            ),
        )
    }

    @Test
    fun visibleSectionsFor_hidesOnlyZeroSectionsAndShowsSingleOrMultipleSections() {
        val zeroSections =
            ScreenDescriptor(
                id = ScreenId("empty"),
                title = "Empty",
                icon = ScreenIconRef.Library("dashboard"),
                kind = ScreenKind.FEATURE,
                sections = emptyList(),
            )
        val singleSection =
            zeroSections.copy(
                id = ScreenId("single"),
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

        assertTrue(NavigationShellPolicy.visibleSectionsFor(zeroSections).isEmpty())
        assertEquals(listOf("Main"), NavigationShellPolicy.visibleSectionsFor(singleSection).map { it.title })
        assertEquals(listOf("Log", "Stats"), NavigationShellPolicy.visibleSectionsFor(twoSections).map { it.title })
    }

    @Test
    fun promoteNextActionsScreenOneOnce_placesNextActionsFirstPreservingRelativeOrderWithoutDuplicates() {
        val promoted =
            NavigationShellPolicy.promoteNextActionsScreenOneOnce(
                pinned =
                    listOf(
                        ScreenRegistry.DASHBOARD,
                        ScreenRegistry.NEXT_ACTIONS,
                        ScreenRegistry.SETTINGS,
                    ),
            )
        assertEquals(
            listOf(
                ScreenRegistry.NEXT_ACTIONS,
                ScreenRegistry.DASHBOARD,
                ScreenRegistry.SETTINGS,
            ),
            promoted,
        )
        assertEquals(promoted, NavigationShellPolicy.promoteNextActionsScreenOneOnce(promoted))
    }

    @Test
    fun dynamicFocusScreen_supportsZeroOneAndMultipleSectionsInTabBar() {
        val customProjects =
            ScreenDescriptor(
                id = ScreenId("focus_1"),
                title = "Projects",
                icon = ScreenIconRef.Library("work_outline"),
                kind = ScreenKind.FOCUS_SCREEN,
                sections = listOf(ScreenSection(SectionId("focus_section_1"), "Android")),
            )
        assertTrue(ScreenRegistry.contains(customProjects.id, listOf(customProjects)))
        assertEquals(
            listOf("Android"),
            NavigationShellPolicy.visibleSectionsFor(customProjects).map { it.title },
        )
    }

    @Test
    fun nextActionsScreen_isRegisteredAsDefaultScreenOneWithTwoSections() {
        val nextActions = ScreenRegistry.findBuiltInById(ScreenRegistry.NEXT_ACTIONS)!!
        assertEquals(ScreenKind.FEATURE, nextActions.kind)
        assertEquals(ScreenRegistry.NEXT_ACTIONS, ScreenRegistry.defaultPinnedScreenIds.first())
        assertEquals(
            listOf("Pipeline", "History"),
            NavigationShellPolicy.visibleSectionsFor(nextActions).map { it.title },
        )

        val promoted =
            NavigationShellPolicy.promoteNextActionsScreenOneOnce(
                pinned = listOf(ScreenRegistry.DASHBOARD, ScreenRegistry.SETTINGS),
            )
        assertEquals(
            listOf(
                ScreenRegistry.NEXT_ACTIONS,
                ScreenRegistry.DASHBOARD,
                ScreenRegistry.SETTINGS,
            ),
            promoted,
        )
    }
}
