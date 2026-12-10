package com.np.process.domain.navigation

// State: state/navigation-shell.md#4-feature--starter-placeholder-screens
object ScreenRegistry {
    val DASHBOARD = ScreenId("dashboard")
    val RESPONSIBILITIES = ScreenId("responsibilities")
    val FOOD = ScreenId("food")
    val MOVEMENT = ScreenId("movement")
    val MIND_JOURNAL = ScreenId("mind_journal")
    val SCRATCHPAD = ScreenId("scratchpad")
    val ME = ScreenId("me")
    val HOBBIES = ScreenId("hobbies")
    val FINANCES = ScreenId("finances")
    val GROWTH = ScreenId("growth")
    val PEOPLE = ScreenId("people")

    val MOVEMENT_SECTION_RUNNING = SectionId("running")
    val MOVEMENT_SECTION_STRENGTH = SectionId("strength")
    val MOVEMENT_SECTION_MOBILITY = SectionId("mobility")

    val MIND_SECTION_JOURNAL = SectionId("journal")
    val MIND_SECTION_PRINCIPLES = SectionId("principles")
    val MIND_SECTION_WRITING = SectionId("writing")

    val HOBBIES_SECTION_MUSIC = SectionId("music")
    val HOBBIES_SECTION_ART = SectionId("art")

    val RESPONSIBILITIES_SECTION_TODAY = SectionId("today")
    val RESPONSIBILITIES_SECTION_ROUTINES = SectionId("routines")
    val RESPONSIBILITIES_SECTION_BACKLOG = SectionId("backlog")

    val FINANCES_SECTION_OVERVIEW = SectionId("overview")
    val FINANCES_SECTION_ACCOUNTS = SectionId("accounts")
    val FINANCES_SECTION_BILLS = SectionId("bills")

    val GROWTH_SECTION_UPSKILLING = SectionId("upskilling")
    val GROWTH_SECTION_VENTURES = SectionId("ventures")
    val GROWTH_SECTION_CERTS_TALKS = SectionId("certs_talks")

    val PEOPLE_SECTION_CIRCLES = SectionId("circles")
    val PEOPLE_SECTION_CATCH_UPS = SectionId("catch_ups")
    val PEOPLE_SECTION_OCCASIONS = SectionId("occasions")

    val SCREENS_LIST = ScreenId("screens_list")
    val SETTINGS = ScreenId("settings")

    val retiredScreenReplacements: Map<ScreenId, ScreenId> =
        mapOf(
            ScreenId("food_tracking") to FOOD,
            ScreenId("running_tracking") to MOVEMENT,
            ScreenId("workouts") to MOVEMENT,
            ScreenId("daily_notes") to MIND_JOURNAL,
        )

    val defaultPinnedScreenIds: List<ScreenId> =
        listOf(
            DASHBOARD,
            RESPONSIBILITIES,
            FOOD,
            MOVEMENT,
            MIND_JOURNAL,
            SCRATCHPAD,
        )

    val allScreens: List<ScreenDescriptor> =
        listOf(
            ScreenDescriptor(
                id = DASHBOARD,
                title = "Dashboard",
                icon = ScreenIcon.DASHBOARD,
                kind = ScreenKind.FEATURE,
            ),
            ScreenDescriptor(
                id = RESPONSIBILITIES,
                title = "Responsibilities",
                icon = ScreenIcon.RESPONSIBILITIES,
                kind = ScreenKind.FEATURE,
                sections =
                    listOf(
                        ScreenSection(RESPONSIBILITIES_SECTION_TODAY, "Today"),
                        ScreenSection(RESPONSIBILITIES_SECTION_ROUTINES, "Routines"),
                        ScreenSection(RESPONSIBILITIES_SECTION_BACKLOG, "Backlog"),
                    ),
            ),
            ScreenDescriptor(
                id = FOOD,
                title = "Food",
                icon = ScreenIcon.FOOD,
                kind = ScreenKind.FEATURE,
            ),
            ScreenDescriptor(
                id = MOVEMENT,
                title = "Movement",
                icon = ScreenIcon.MOVEMENT,
                kind = ScreenKind.FEATURE,
                sections =
                    listOf(
                        ScreenSection(MOVEMENT_SECTION_RUNNING, "Running"),
                        ScreenSection(MOVEMENT_SECTION_STRENGTH, "Strength"),
                        ScreenSection(MOVEMENT_SECTION_MOBILITY, "Mobility"),
                    ),
            ),
            ScreenDescriptor(
                id = MIND_JOURNAL,
                title = "Mind & Journal",
                icon = ScreenIcon.MIND_JOURNAL,
                kind = ScreenKind.FEATURE,
                sections =
                    listOf(
                        ScreenSection(MIND_SECTION_JOURNAL, "Journal"),
                        ScreenSection(MIND_SECTION_PRINCIPLES, "Principles"),
                        ScreenSection(MIND_SECTION_WRITING, "Writing"),
                    ),
            ),
            ScreenDescriptor(
                id = SCRATCHPAD,
                title = "Scratchpad",
                icon = ScreenIcon.SCRATCHPAD,
                kind = ScreenKind.FEATURE,
            ),
            ScreenDescriptor(
                id = ME,
                title = "Me",
                icon = ScreenIcon.ME,
                kind = ScreenKind.FEATURE,
            ),
            ScreenDescriptor(
                id = HOBBIES,
                title = "Hobbies",
                icon = ScreenIcon.HOBBIES,
                kind = ScreenKind.FEATURE,
                sections =
                    listOf(
                        ScreenSection(HOBBIES_SECTION_MUSIC, "Music"),
                        ScreenSection(HOBBIES_SECTION_ART, "Art"),
                    ),
            ),
            ScreenDescriptor(
                id = FINANCES,
                title = "Finances",
                icon = ScreenIcon.FINANCES,
                kind = ScreenKind.FEATURE,
                sections =
                    listOf(
                        ScreenSection(FINANCES_SECTION_OVERVIEW, "Overview"),
                        ScreenSection(FINANCES_SECTION_ACCOUNTS, "Accounts"),
                        ScreenSection(FINANCES_SECTION_BILLS, "Bills"),
                    ),
            ),
            ScreenDescriptor(
                id = GROWTH,
                title = "Growth",
                icon = ScreenIcon.GROWTH,
                kind = ScreenKind.FEATURE,
                sections =
                    listOf(
                        ScreenSection(GROWTH_SECTION_UPSKILLING, "Upskilling"),
                        ScreenSection(GROWTH_SECTION_VENTURES, "Ventures"),
                        ScreenSection(GROWTH_SECTION_CERTS_TALKS, "Certs & Talks"),
                    ),
            ),
            ScreenDescriptor(
                id = PEOPLE,
                title = "People",
                icon = ScreenIcon.PEOPLE,
                kind = ScreenKind.FEATURE,
                sections =
                    listOf(
                        ScreenSection(PEOPLE_SECTION_CIRCLES, "Circles"),
                        ScreenSection(PEOPLE_SECTION_CATCH_UPS, "Catch-Ups"),
                        ScreenSection(PEOPLE_SECTION_OCCASIONS, "Occasions"),
                    ),
            ),
            ScreenDescriptor(
                id = SCREENS_LIST,
                title = "Screens List",
                icon = ScreenIcon.SCREENS_LIST,
                kind = ScreenKind.MANAGEMENT,
            ),
            ScreenDescriptor(
                id = SETTINGS,
                title = "Settings",
                icon = ScreenIcon.SETTINGS,
                kind = ScreenKind.MANAGEMENT,
            ),
        )

    private val screensById: Map<ScreenId, ScreenDescriptor> = allScreens.associateBy { it.id }

    fun findById(id: ScreenId): ScreenDescriptor? = screensById[id]

    fun contains(id: ScreenId): Boolean = screensById.containsKey(id)
}
