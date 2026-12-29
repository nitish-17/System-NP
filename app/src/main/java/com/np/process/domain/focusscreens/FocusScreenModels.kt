package com.np.process.domain.focusscreens

import com.np.process.domain.navigation.ScreenDescriptor
import com.np.process.domain.navigation.ScreenIconRef
import com.np.process.domain.navigation.ScreenId
import com.np.process.domain.navigation.ScreenKind
import com.np.process.domain.navigation.ScreenSection
import com.np.process.domain.navigation.SectionId

@JvmInline
value class FocusScreenId(val value: Long)

@JvmInline
value class FocusSectionId(val value: Long)

@JvmInline
value class FocusSubTabId(val value: Long)

// State: state/focus-screens.md#2-screen-configuration--defaults
data class FocusScreen(
    val id: FocusScreenId,
    val screenKey: String,
    val name: String,
    val iconKey: String,
    val sortOrder: Int,
    val updatedAtEpochMillis: Long,
) {
    val screenId: ScreenId
        get() = ScreenId(screenKey)

    fun toScreenDescriptor(sections: List<FocusSection>): ScreenDescriptor =
        ScreenDescriptor(
            id = screenId,
            title = name,
            icon = ScreenIconRef.Library(iconKey),
            kind = ScreenKind.FOCUS_SCREEN,
            sections = sections.map { section -> ScreenSection(section.sectionId, section.name) },
        )

    companion object {
        fun screenKeyFor(id: FocusScreenId): String = "focus_${id.value}"
    }
}

// State: state/focus-screens.md#3-capabilities
data class FocusSection(
    val id: FocusSectionId,
    val focusScreenId: FocusScreenId,
    val name: String,
    val sortOrder: Int,
    val updatedAtEpochMillis: Long,
) {
    val sectionId: SectionId
        get() = sectionIdFor(id)

    companion object {
        fun sectionIdFor(id: FocusSectionId): SectionId = SectionId("focus_section_${id.value}")
    }
}

data class FocusSubTab(
    val id: FocusSubTabId,
    val sectionId: FocusSectionId,
    val name: String,
    val sortOrder: Int,
    val updatedAtEpochMillis: Long,
) {
    fun snapshotLabel(
        screenName: String,
        sectionName: String,
    ): String = "$screenName: $sectionName · $name"
}

data class FocusScreensCatalog(
    val screens: List<FocusScreen> = emptyList(),
    val sections: List<FocusSection> = emptyList(),
    val subTabs: List<FocusSubTab> = emptyList(),
)
