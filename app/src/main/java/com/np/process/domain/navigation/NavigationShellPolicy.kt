package com.np.process.domain.navigation

data class NavigationConfig(
    val pinnedScreenIds: List<ScreenId>,
) {
    val screenOneId: ScreenId
        get() = pinnedScreenIds.first()
}

sealed interface BackAction {
    data object CloseDrawer : BackAction

    data class NavigateTo(val screenId: ScreenId) : BackAction

    data object StayOnScreenOne : BackAction
}

// State: state/navigation-shell.md#3-swipe--system-back-rules
object NavigationShellPolicy {
    fun normalizePinnedScreenIds(
        rawIds: List<ScreenId>,
        isKnownScreen: (ScreenId) -> Boolean = { ScreenRegistry.contains(it) },
        replacements: Map<ScreenId, ScreenId> = ScreenRegistry.retiredScreenReplacements,
        fallbackScreenId: ScreenId = ScreenRegistry.SCREENS_LIST,
    ): List<ScreenId> {
        val valid =
            rawIds
                .map { id -> replacements[id] ?: id }
                .filter(isKnownScreen)
                .distinct()
        return valid.ifEmpty { listOf(fallbackScreenId) }
    }

    fun promoteNextActionsScreenOneOnce(
        pinned: List<ScreenId>,
        nextActionsId: ScreenId = ScreenRegistry.NEXT_ACTIONS,
        isKnownScreen: (ScreenId) -> Boolean = { ScreenRegistry.contains(it) },
    ): List<ScreenId> {
        val normalized = normalizePinnedScreenIds(pinned, isKnownScreen = isKnownScreen)
        if (!isKnownScreen(nextActionsId)) {
            return normalized
        }
        return listOf(nextActionsId) + normalized.filterNot { it == nextActionsId }
    }

    fun pinScreen(
        currentPinned: List<ScreenId>,
        targetId: ScreenId,
        isKnownScreen: (ScreenId) -> Boolean = { ScreenRegistry.contains(it) },
    ): List<ScreenId> {
        val normalized = normalizePinnedScreenIds(currentPinned, isKnownScreen)
        if (!isKnownScreen(targetId) || targetId in normalized) {
            return normalized
        }
        return normalized + targetId
    }

    fun unpinScreen(
        currentPinned: List<ScreenId>,
        targetId: ScreenId,
        isKnownScreen: (ScreenId) -> Boolean = { ScreenRegistry.contains(it) },
        fallbackScreenId: ScreenId = ScreenRegistry.SCREENS_LIST,
    ): List<ScreenId> {
        val normalized =
            normalizePinnedScreenIds(
                rawIds = currentPinned,
                isKnownScreen = isKnownScreen,
                fallbackScreenId = fallbackScreenId,
            )
        val remaining = normalized.filterNot { it == targetId }
        return remaining.ifEmpty { listOf(fallbackScreenId) }
    }

    fun movePinnedScreenUp(
        currentPinned: List<ScreenId>,
        targetId: ScreenId,
        isKnownScreen: (ScreenId) -> Boolean = { ScreenRegistry.contains(it) },
    ): List<ScreenId> {
        val normalized = normalizePinnedScreenIds(currentPinned, isKnownScreen)
        val index = normalized.indexOf(targetId)
        if (index <= 0) return normalized
        return normalized.toMutableList().apply {
            val prev = this[index - 1]
            this[index - 1] = this[index]
            this[index] = prev
        }
    }

    fun movePinnedScreenDown(
        currentPinned: List<ScreenId>,
        targetId: ScreenId,
        isKnownScreen: (ScreenId) -> Boolean = { ScreenRegistry.contains(it) },
    ): List<ScreenId> {
        val normalized = normalizePinnedScreenIds(currentPinned, isKnownScreen)
        val index = normalized.indexOf(targetId)
        if (index == -1 || index >= normalized.lastIndex) return normalized
        return normalized.toMutableList().apply {
            val next = this[index + 1]
            this[index + 1] = this[index]
            this[index] = next
        }
    }

    fun nextPinnedScreen(
        pinned: List<ScreenId>,
        currentId: ScreenId,
    ): ScreenId {
        if (pinned.isEmpty()) return ScreenRegistry.SCREENS_LIST
        val index = pinned.indexOf(currentId)
        if (index == -1) return pinned.first()
        return pinned[(index + 1) % pinned.size]
    }

    fun previousPinnedScreen(
        pinned: List<ScreenId>,
        currentId: ScreenId,
    ): ScreenId {
        if (pinned.isEmpty()) return ScreenRegistry.SCREENS_LIST
        val index = pinned.indexOf(currentId)
        if (index == -1) return pinned.first()
        val prevIndex = (index - 1 + pinned.size) % pinned.size
        return pinned[prevIndex]
    }

    fun isRareContentScreen(
        screenId: ScreenId,
        pinned: List<ScreenId>,
    ): Boolean {
        if (screenId in pinned) return false
        return screenId != ScreenRegistry.SCREENS_LIST && screenId != ScreenRegistry.SETTINGS
    }

    fun resolveRareSwipeTarget(
        screenId: ScreenId,
        pinned: List<ScreenId>,
    ): ScreenId? =
        if (isRareContentScreen(screenId, pinned)) {
            ScreenRegistry.SCREENS_LIST
        } else {
            null
        }

    fun resolveSystemBack(
        isDrawerOpen: Boolean,
        activeScreenId: ScreenId,
        pinned: List<ScreenId>,
    ): BackAction {
        if (isDrawerOpen) return BackAction.CloseDrawer
        if (pinned.isEmpty()) return BackAction.StayOnScreenOne

        if (isRareContentScreen(activeScreenId, pinned)) {
            return BackAction.NavigateTo(ScreenRegistry.SCREENS_LIST)
        }

        val screenOne = pinned.first()
        return if (activeScreenId == screenOne) {
            BackAction.StayOnScreenOne
        } else {
            BackAction.NavigateTo(screenOne)
        }
    }

    fun visibleSectionsFor(descriptor: ScreenDescriptor): List<ScreenSection> =
        if (descriptor.sections.isNotEmpty()) descriptor.sections else emptyList()
}
