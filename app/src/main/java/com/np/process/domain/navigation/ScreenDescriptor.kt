package com.np.process.domain.navigation

enum class ScreenKind {
    STARTER_PLACEHOLDER,
    FEATURE,
    MANAGEMENT,
}

enum class ScreenIcon {
    DASHBOARD,
    NEXT_ACTIONS,
    RESPONSIBILITIES,
    FOOD,
    MOVEMENT,
    MIND_JOURNAL,
    SCRATCHPAD,
    HOBBIES,
    FINANCES,
    GROWTH,
    PEOPLE,
    SCREENS_LIST,
    SETTINGS,
}

data class ScreenSection(
    val id: SectionId,
    val title: String,
)

data class ScreenDescriptor(
    val id: ScreenId,
    val title: String,
    val icon: ScreenIcon,
    val kind: ScreenKind,
    val sections: List<ScreenSection> = emptyList(),
)
