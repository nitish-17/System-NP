package com.np.process.domain.navigation

enum class ScreenKind {
    FEATURE,
    FOCUS_SCREEN,
    MANAGEMENT,
}

sealed interface ScreenIconRef {
    data class Library(val key: String) : ScreenIconRef
}

data class ScreenSection(
    val id: SectionId,
    val title: String,
)

data class ScreenDescriptor(
    val id: ScreenId,
    val title: String,
    val icon: ScreenIconRef,
    val kind: ScreenKind,
    val sections: List<ScreenSection> = emptyList(),
)
