package com.np.process.ui.navigation

import com.np.process.domain.focusscreens.FocusScreen
import com.np.process.domain.focusscreens.FocusScreensLoadState
import com.np.process.domain.focusscreens.FocusScreensPolicies
import com.np.process.domain.navigation.NavigationLoadState
import com.np.process.domain.navigation.NavigationShellPolicy
import com.np.process.domain.navigation.ScreenDescriptor
import com.np.process.domain.navigation.ScreenId
import com.np.process.domain.navigation.ScreenRegistry
import com.np.process.domain.navigation.SectionId
import com.np.process.domain.settings.SettingsLoadState
import com.np.process.domain.settings.ThemeMode

internal data class EphemeralShellState(
    val activeScreenId: ScreenId? = null,
    val activeSections: Map<ScreenId, SectionId> = emptyMap(),
    val isDrawerOpen: Boolean = false,
    val inlineErrorMessage: String? = null,
    val activeXpBanner: XpRewardBannerState? = null,
    val fallbackPinnedIds: List<ScreenId> = ScreenRegistry.defaultPinnedScreenIds,
    val fallbackThemeMode: ThemeMode = ThemeMode.LIGHT,
    val focusScreenEditor: FocusScreenEditorState? = null,
    val pendingDeleteFocusScreen: PendingDeleteFocusScreen? = null,
)

internal fun mapToProcessUiState(
    navState: NavigationLoadState,
    settingsState: SettingsLoadState,
    focusScreensState: FocusScreensLoadState,
    local: EphemeralShellState,
): ProcessUiState {
    val (pinnedIds, navError) =
        when (navState) {
            is NavigationLoadState.Loaded -> navState.config.pinnedScreenIds to null
            is NavigationLoadState.Error -> local.fallbackPinnedIds to navState.message
        }
    val (themeMode, settingsError) =
        when (settingsState) {
            is SettingsLoadState.Loaded -> settingsState.themeMode to null
            is SettingsLoadState.Error -> local.fallbackThemeMode to settingsState.message
        }

    val (focusScreens, dynamicDescriptors, focusError) =
        when (focusScreensState) {
            FocusScreensLoadState.Loading -> Triple(emptyList<FocusScreen>(), emptyList<ScreenDescriptor>(), null)
            is FocusScreensLoadState.Error -> Triple(emptyList(), emptyList(), focusScreensState.message)
            is FocusScreensLoadState.Loaded -> {
                val catalog = focusScreensState.catalog
                val descriptors =
                    catalog.screens.map { screen ->
                        val sections = FocusScreensPolicies.sectionsForScreen(catalog.sections, screen.id)
                        screen.toScreenDescriptor(sections)
                    }
                Triple(catalog.screens, descriptors, null)
            }
        }

    val allScreens = ScreenRegistry.mergedScreens(dynamicDescriptors)
    val screensById = allScreens.associateBy { it.id }
    val isKnown: (ScreenId) -> Boolean = { id -> screensById.containsKey(id) }

    val normalizedPinnedIds =
        NavigationShellPolicy.normalizePinnedScreenIds(
            rawIds = pinnedIds,
            isKnownScreen = isKnown,
        )
    val pinnedScreens = normalizedPinnedIds.mapNotNull(screensById::get)
    val pinnedSet = normalizedPinnedIds.toSet()
    val rareScreens = allScreens.filter { it.id !in pinnedSet }

    val resolvedActiveId =
        local.activeScreenId?.takeIf(isKnown)
            ?: normalizedPinnedIds.first()
    val activeScreen =
        screensById[resolvedActiveId]
            ?: return ProcessUiState.Error("No valid screen available.")

    val visibleSections = NavigationShellPolicy.visibleSectionsFor(activeScreen)
    val activeSectionId =
        if (visibleSections.isEmpty()) {
            null
        } else {
            val chosen = local.activeSections[activeScreen.id]
            visibleSections.firstOrNull { it.id == chosen }?.id ?: visibleSections.first().id
        }

    val isRareActive = NavigationShellPolicy.isRareContentScreen(activeScreen.id, normalizedPinnedIds)

    return ProcessUiState.Content(
        themeMode = themeMode,
        activeScreen = activeScreen,
        pinnedScreens = pinnedScreens,
        rareScreens = rareScreens,
        visibleSections = visibleSections,
        activeSectionId = activeSectionId,
        isDrawerOpen = local.isDrawerOpen,
        isRareActive = isRareActive,
        canSwipePinned = !isRareActive && activeScreen.id in pinnedSet && pinnedScreens.size > 1,
        focusScreens = focusScreens,
        focusScreenEditor = local.focusScreenEditor,
        pendingDeleteFocusScreen = local.pendingDeleteFocusScreen,
        inlineErrorMessage = local.inlineErrorMessage ?: navError ?: settingsError ?: focusError,
        activeXpBanner = local.activeXpBanner,
    )
}
