package com.np.process.domain.navigation

// State: state/navigation-shell.md#4-registered-screens
object ScreenRegistry {
    val DASHBOARD = ScreenId("dashboard")
    val NEXT_ACTIONS = ScreenId("next_actions")

    val NEXT_ACTIONS_SECTION_PIPELINE = SectionId("pipeline")
    val NEXT_ACTIONS_SECTION_HISTORY = SectionId("history")

    val SCREENS_LIST = ScreenId("screens_list")
    val SETTINGS = ScreenId("settings")

    val retiredScreenReplacements: Map<ScreenId, ScreenId> = emptyMap()

    val defaultPinnedScreenIds: List<ScreenId> =
        listOf(
            NEXT_ACTIONS,
            DASHBOARD,
        )

    val builtInScreens: List<ScreenDescriptor> =
        listOf(
            ScreenDescriptor(
                id = NEXT_ACTIONS,
                title = "Next-Actions",
                icon = ScreenIconRef.Library("label_important"),
                kind = ScreenKind.FEATURE,
                sections =
                    listOf(
                        ScreenSection(NEXT_ACTIONS_SECTION_PIPELINE, "Pipeline"),
                        ScreenSection(NEXT_ACTIONS_SECTION_HISTORY, "History"),
                    ),
            ),
            ScreenDescriptor(
                id = DASHBOARD,
                title = "Dashboard",
                icon = ScreenIconRef.Library("dashboard"),
                kind = ScreenKind.FEATURE,
            ),
            ScreenDescriptor(
                id = SCREENS_LIST,
                title = "Screens List",
                icon = ScreenIconRef.Library("tune"),
                kind = ScreenKind.MANAGEMENT,
            ),
            ScreenDescriptor(
                id = SETTINGS,
                title = "Settings",
                icon = ScreenIconRef.Library("settings"),
                kind = ScreenKind.MANAGEMENT,
            ),
        )

    private val builtInById: Map<ScreenId, ScreenDescriptor> = builtInScreens.associateBy { it.id }

    fun findBuiltInById(id: ScreenId): ScreenDescriptor? = builtInById[id]

    fun isBuiltIn(id: ScreenId): Boolean = builtInById.containsKey(id)

    fun contains(
        id: ScreenId,
        dynamicScreens: List<ScreenDescriptor> = emptyList(),
    ): Boolean = builtInById.containsKey(id) || dynamicScreens.any { it.id == id }

    fun mergedScreens(dynamicScreens: List<ScreenDescriptor>): List<ScreenDescriptor> {
        val management = builtInScreens.filter { it.kind == ScreenKind.MANAGEMENT }
        val builtInFeatures = builtInScreens.filter { it.kind != ScreenKind.MANAGEMENT }
        return builtInFeatures + dynamicScreens + management
    }
}
