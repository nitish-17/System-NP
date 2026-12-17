package com.np.process.ui.navigation

import com.np.process.domain.navigation.NavigationLoadState
import com.np.process.domain.navigation.NavigationShellPolicy
import com.np.process.domain.navigation.ScreenDescriptor
import com.np.process.domain.navigation.ScreenId
import com.np.process.domain.navigation.ScreenRegistry
import com.np.process.domain.navigation.ScreenSection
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
)

internal fun mapToProcessUiState(
    navState: NavigationLoadState,
    settingsState: SettingsLoadState,
    local: EphemeralShellState,
    dynamicHobbySections: List<ScreenSection>? = null,
    dynamicGrowthSections: List<ScreenSection>? = null,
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

    val withDynamicSections: (ScreenDescriptor) -> ScreenDescriptor = { descriptor ->
        when {
            descriptor.id == ScreenRegistry.HOBBIES && dynamicHobbySections != null ->
                descriptor.copy(sections = dynamicHobbySections)
            descriptor.id == ScreenRegistry.GROWTH && dynamicGrowthSections != null ->
                descriptor.copy(sections = dynamicGrowthSections)
            else -> descriptor
        }
    }

    val normalizedPinnedIds = NavigationShellPolicy.normalizePinnedScreenIds(pinnedIds)
    val pinnedScreens = normalizedPinnedIds.mapNotNull(ScreenRegistry::findById).map(withDynamicSections)
    val pinnedSet = normalizedPinnedIds.toSet()
    val rareScreens = ScreenRegistry.allScreens.filter { it.id !in pinnedSet }.map(withDynamicSections)

    val resolvedActiveId =
        local.activeScreenId?.takeIf(ScreenRegistry::contains)
            ?: normalizedPinnedIds.first()
    val activeScreen =
        ScreenRegistry.findById(resolvedActiveId)?.let(withDynamicSections)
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
        inlineErrorMessage = local.inlineErrorMessage ?: navError ?: settingsError,
        activeXpBanner = local.activeXpBanner,
    )
}
