# In-Place Pruning & General-Public Refocus Plan

**Goal:** Transform this codebase in-place from a personal all-in-one life tracker (`System - NP`) into a focused, general-public **Next-Action Queueing & Custom Focus Spaces** Android app—removing non-core life-tracking domains cleanly while preserving the modular execution engine.

> **Governance Reminder (`AGENTS.md`):** Before editing code in `app/`, update `state/` specs (`_app.md` and affected feature specs) and confirm the spec diff first, then implement code changes and pass `./gradlew testDebugUnitTest`.

---

## 1. Target Product Scope

### Keep (Core Execution Stack)
- **Dashboard (`dashboard`):** Screen 1 home overview (`Level` / `XP`, `What I Did Today`, `Up Next Today`, `Activity History` 7-day overlay, and optional `Life Bar` decision).
- **Next-Actions (`next_actions`):** Flagship `#1`-only single-threaded execution queue, time-boxing, overrun recovery (`Log & Requeue`), and `History`.
- **Focus Screens (`focusscreens`):** User-customizable spaces/tabs (generalized away from personal `Growth` / `Hobbies` `Music`–`Art`–`Game` defaults) with weekly practice schedules and sub-tabs feeding `Next-Actions`.
- **Responsibilities (`responsibilities`):** `Today`, `Routines`, and `Backlog` feeding `Next-Actions` and `Dashboard`.
- **Inbox (`scratchpad`):** Fast pen-and-paper capture with `Move` promotion to `Responsibilities` and `Add as Next Action`.
- **Item Steps (`steps`):** Shared `Item Inspector` (`Steps` + `Next Actions` tabs).
- **Navigation Shell, Screens List, Settings, Backup, XP:** Core app frame, backup/restore, theme mode, and progression.

### Prune Completely (Non-Core Domains)
1. **Finances (`finances`)** — accounts, balance snapshots, recurring bills, FIRE runway.
2. **Food (`food`)** — meal slots, meal entries, AI report export, shared weight banner.
3. **Movement (`movement`)** — running logs, 4-metric trend chart, weekly running/workout rhythm, `MOVEMENT_FOCUS` next-action parent type.
4. **People (`people`)** — social circles, catch-up logs, occasions.

### Optional Prune Decision: Mind & Journal (`mind` / `mind-journal.md`)
- **Recommended:** **Prune `Mind & Journal`** (or replace later with a lightweight daily focus wrap-up note), because `15` uneditable `Philosophy Presets` and a `Writing` essay editor pull the app away from being a crisp Next-Action Queueing product.
- Both options are separated cleanly in the checklist below so you can decide before Phase 2 execution.

---

## 2. Phase 1 — Update `state/` Specifications

1. **Delete pruned spec files:**
   - `state/finances.md`
   - `state/food.md`
   - `state/movement.md`
   - `state/people.md`
   - *(If pruning Mind & Journal)* `state/mind-journal.md`
2. **Edit remaining specs:**
   - `state/_app.md`:
     - Update **App Purpose**, **Feature Index**, **Ubiquitous Language Glossary**, **Screen Lineup**, and remove the **Metric-Only Units Policy** (no longer applicable without weight/distance tracking, or replace with general locale flexibility).
   - `state/navigation-shell.md`:
     - Remove `Food`, `Movement`, `Finances`, `People` (and optionally `Mind & Journal`) from starter/registered screens and remove retired-placeholder migration text (`food_tracking`, `running_tracking`, `workouts`, `daily_notes`).
   - `state/dashboard.md`:
     - Remove `Food`, `Movement`, `Finances`, `People` (and optionally `Mind & Journal`) from **Activity XP Rules**, **What I Did Today**, **Activity History** domain filters, and **Up Next Today** cues.
     - Decide whether to keep `Life Bar` as opt-in or remove it from `Dashboard`.
   - `state/settings.md`:
     - Remove **Weight (`kg`)** from **Profile Baseline** (and remove `Date of Birth` / `Life Expectancy` if `Life Bar` is removed).
     - Remove pruned modules and preferences from **Full-App JSON Backup Scope**.
     - Plan brand update for **About (Open Source)** repository link / app name when rebranding.
   - `state/next-actions.md`:
     - Remove `Movement Focus` from **Parent** types (keep `Task`, `Routine`, `Inbox Entry`, `Focus Sub-Tab`).
   - `state/responsibilities.md`:
     - Remove the **Boundary with Finances** note (and legacy `Home` / `Recovery` import notes if dropping legacy migration).
   - `state/focus-screens.md` & `state/screens-list.md`:
     - Replace personal pre-seeded `Hobbies` (`Music` Mon/Thu, `Art` Tue/Fri, `Game` Wed/Sat) and `Growth` (`Adventure`) defaults with general-public defaults/templates (see Phase 5).

---

## 3. Phase 2 — Delete Feature Packages, Resources & Tests

### A. Domain Layer (`app/src/main/java/com/np/process/domain/`)
- Delete directory: `domain/finances/` (`FinancesModels.kt`, `FinancesPolicies.kt`, `FinancesRepository.kt`)
- Delete directory: `domain/food/` (`FoodModels.kt`, `FoodPolicies.kt`, `FoodReportFormatter.kt`, `FoodRepository.kt`)
- Delete directory: `domain/movement/` (`MovementModels.kt`, `MovementPolicies.kt`, `MovementQueuePolicies.kt`, `MovementRepository.kt`)
- Delete directory: `domain/people/` (`PeopleModels.kt`, `PeoplePolicies.kt`, `PeopleRepository.kt`)
- *(If pruning Mind & Journal)* Delete directory: `domain/mind/` (`BuiltInPhilosophyGuide.kt`, `MindModels.kt`, `MindPolicies.kt`, `MindRepository.kt`)

### B. Data Layer (`app/src/main/java/com/np/process/data/`)
- Delete directory: `data/finances/` (`FinancesDao.kt`, `FinancesEntities.kt`, `FinancesPreferences.kt`, `RoomFinancesRepository.kt`)
- Delete directory: `data/food/` (`FoodDao.kt`, `MealEntryEntity.kt`, `RoomFoodRepository.kt`)
- Delete directory: `data/movement/` (`MovementDao.kt`, `MovementEntities.kt`, `MovementPreferences.kt`, `RoomMovementRepository.kt`)
- Delete directory: `data/people/` (`PeopleDao.kt`, `PeopleEntities.kt`, `RoomPeopleRepository.kt`)
- *(If pruning Mind & Journal)* Delete directory: `data/mind/` (`MindDao.kt`, `MindEntities.kt`, `RoomMindRepository.kt`)

### C. UI Layer & Drawables (`app/src/main/java/com/np/process/ui/` & `res/`)
- Delete directory: `ui/finances/` (`FinancesCards.kt`, `FinancesDialogs.kt`, `FinancesEntryDialogs.kt`, `FinancesOverviewCards.kt`, `FinancesScreen.kt`, `FinancesUiState.kt`, `FinancesViewModel.kt`)
- Delete directory: `ui/food/` (`FoodCards.kt`, `FoodDialogs.kt`, `FoodExportDialog.kt`, `FoodMealCards.kt`, `FoodScreen.kt`, `FoodUiState.kt`, `FoodViewModel.kt`)
- Delete directory: `ui/movement/` (`MovementCards.kt`, `MovementDialogs.kt`, `MovementHistorySections.kt`, `MovementScreen.kt`, `MovementSessionDialogs.kt`, `MovementTrendChart.kt`, `MovementUiState.kt`, `MovementViewModel.kt`)
- Delete directory: `ui/people/` (`PeopleCards.kt`, `PeopleDialogs.kt`, `PeopleEntryDialogs.kt`, `PeopleScreen.kt`, `PeopleUiState.kt`, `PeopleViewModel.kt`)
- Delete shared food/movement banner: `ui/common/ProfileWeightContextBanner.kt`
- *(If pruning Mind & Journal)* Delete directory: `ui/mind/` (`MindDialogs.kt`, `MindPrinciplesSection.kt`, `MindScreen.kt`, `MindSections.kt`, `MindUiState.kt`, `MindViewModel.kt`, `MindWritingDialog.kt`)
- Delete screen drawables (`app/src/main/res/drawable/`):
  - `ic_screen_finances.xml`
  - `ic_screen_food.xml`
  - `ic_screen_movement.xml`
  - `ic_screen_people.xml`
  - *(If pruning Mind & Journal)* `ic_screen_mind_journal.xml`

### D. Feature Unit Tests (`app/src/test/java/com/np/process/`)
- Delete domain tests:
  - `domain/finances/FinancesPoliciesTest.kt`
  - `domain/food/FoodPoliciesTest.kt`
  - `domain/food/FoodReportFormatterTest.kt`
  - `domain/movement/MovementPoliciesTest.kt`
  - `domain/movement/MovementQueuePoliciesTest.kt`
  - `domain/people/PeoplePoliciesTest.kt`
  - *(If pruning Mind & Journal)* `domain/mind/MindPoliciesTest.kt`
- Delete ViewModel tests:
  - `ui/finances/FinancesViewModelTest.kt`
  - `ui/food/FoodViewModelTest.kt`
  - `ui/movement/MovementViewModelTest.kt`
  - `ui/people/PeopleViewModelTest.kt`
  - *(If pruning Mind & Journal)* `ui/mind/MindViewModelTest.kt`

---

## 4. Phase 3 — Clean Up Cross-Cutting Integrations

Update shared files where pruned modules are wired in:

1. **Navigation & Icons:**
   - `domain/navigation/ScreenRegistry.kt`: Remove `FOOD`, `MOVEMENT`, `FINANCES`, `PEOPLE` (and `MIND_JOURNAL` if pruned), their `*_SECTION_*` constants, `retiredScreenReplacements`, and update `defaultPinnedScreenIds` & `builtInScreens`.
   - `domain/navigation/ScreenDescriptor.kt`: Remove `FOOD`, `MOVEMENT`, `FINANCES`, `PEOPLE` (and `MIND_JOURNAL` if pruned) from `ScreenIcon`.
   - `ui/navigation/ScreenIconMapper.kt`: Remove removed `ScreenIcon` branches.
   - `ui/navigation/ShellDestinationContent.kt`, `ui/navigation/ProcessNavHost.kt`, `MainActivity.kt`: Remove pruned ViewModel instantiation, `FeatureViewModels` fields, and `when (screen.id)` branches.
2. **Database & Schema Reset:**
   - `data/db/ProcessDatabase.kt`: Remove pruned entities (`MealEntryEntity`, `RunningSessionEntity`, `MovementFocusEntity`, `FinancialAccountEntity`, `BalanceSnapshotEntity`, `RecurringBillEntity`, `BillPaymentEntity`, `PersonEntity`, `CatchUpLogEntity`, `OccasionEntity`, and optionally `JournalEntryEntity`, `PersonalPrincipleEntity`, `WritingPieceEntity`) and DAOs (`foodDao`, `movementDao`, `financesDao`, `peopleDao`, optionally `mindDao`).
   - Because there are **0 existing users**, reset `ProcessDatabase` `version = 1` and remove stale `app/schemas/com.np.process.data.db.ProcessDatabase/1..12.json` so a clean `1.json` is exported on build.
   - Check `data/db/EnumMapping.kt` for any unused enum mapping helpers.
3. **DI Container:**
   - `di/AppContainer.kt`: Remove `foodRepository`, `movementRepository`, `financesRepository`, `peopleRepository` (and optionally `mindRepository`), and clean up `dashboardRepository` constructor arguments.
4. **Next-Actions:**
   - `domain/nextactions/NextActionModels.kt`: Remove `NextActionParentType.MOVEMENT_FOCUS`.
   - `ui/nextactions/NextActionDialogs.kt`, `data/nextactions/*`: Remove any `MOVEMENT_FOCUS` branches/snapshot formatting.
5. **XP & Dashboard:**
   - `domain/xp/XpModels.kt` & `domain/xp/XpPolicies.kt`: Remove `RUNNING_SESSION`, `MEAL_ENTRY`, `BALANCE_SNAPSHOT`, `BILL_PAYMENT`, `CATCH_UP_LOG` (and optionally `JOURNAL_ENTRY`, `WRITING_PIECE`) from `XpActivityType`.
   - `domain/dashboard/DashboardModels.kt`, `DashboardPolicies.kt`, `DashboardHistoryPolicies.kt`: Remove pruned `DashboardHistoryDomainFilter` entries, Today feed builders, and Up Next Today cue builders.
   - `data/dashboard/DashboardHistorySource.kt` & `RoomDashboardRepository.kt`: Remove pruned DAO/DataStore reads and mappings.
   - `ui/dashboard/DashboardViewModel.kt` (+ `DashboardScreen.kt` / `DashboardHistoryOverlay.kt` if needed): Remove pruned domain assumptions.
6. **Settings, Profile & Preferences:**
   - `domain/settings/ProfileModels.kt` & `ProfilePolicies.kt`: Remove `WeightKg` / `weightKg` (used only by Food & Movement). Decide whether to also remove `dateOfBirth` / `lifeExpectancyYears` + `LifeProgressCard.kt` or keep `Life Bar` as an opt-in card.
   - `data/PreferencesDataStore.kt`: Remove `FINANCES_*` and `MOVEMENT_*` preference keys (and weight key if removed).
   - `data/settings/DataStoreSettingsRepository.kt`, `ui/settings/SettingsScreen.kt`, `SettingsSections.kt`, `SettingsDialogs.kt`, `SettingsUiState.kt`, `SettingsViewModel.kt`, `ui/common/DisplayFormatters.kt`: Remove weight UI/formatting and pruned module notes.
7. **Backup & Restore:**
   - `data/backup/BackupDao.kt`, `BackupEntityMappers.kt`, `RoomBackupRepository.kt` and `domain/backup/BackupModels.kt`, `BackupPolicies.kt`, `BackupJsonCodec.kt`: Remove pruned tables, preference fields, and retired-field legacy handling.
8. **Update Remaining Tests:**
   - `NavigationShellPolicyTest.kt`, `NavigationShellViewModelTest.kt`
   - `DashboardPoliciesTest.kt`, `DashboardHistoryPoliciesTest.kt`, `DashboardViewModelTest.kt`
   - `BackupJsonCodecAndPoliciesTest.kt`
   - `ProfilePoliciesTest.kt`, `SettingsViewModelTest.kt`
   - `XpPoliciesTest.kt`
   - `NextActionsPoliciesTest.kt`, `NextActionsViewModelTest.kt`

---

## 5. Phase 4 — Verification Gate (After Pruning)

Run and confirm passing with exit code `0`:
1. `./gradlew testDebugUnitTest`
2. `./gradlew assembleDebug` (verifies KSP/Room clean `1.json` schema generation, R8/resources, and Compose compilation)
3. Manual smoke check on emulator/device: fresh install, onboarding/empty state, Inbox insert → Move to Responsibilities → Steps → Next-Action slice → `#1` complete / requeue → Dashboard Today & History → Backup export/import.

---

## 6. Phase 5 — Follow-Up Product Refocus (To Make It General-Public Ready)

Once the codebase is pruned and green, execute these product upgrades in separate focused iterations:

1. **Rebrand & Packaging (`app/build.gradle.kts`, `AndroidManifest.xml`, `res/`):**
   - Replace `"System - NP"` / `com.np.system` / `NP` launcher icon with a public product name, new `applicationId`, and neutral icon.
   - Update `Settings` **About** link and default `versionCode = 1` / `versionName = "1.0"`.
2. **Rename Developer Jargon & Remove Personal Defaults:**
   - Rename `Focus Screens` → **Spaces** (or **Areas**), `Rare Screens` → **Hidden Tabs**, `Screens List` → **Customize Tabs**.
   - Replace hardcoded `Hobbies` (`Music` Mon/Thu, `Art` Tue/Fri, `Game` Wed/Sat) and `Growth` (`Adventure`) pre-seeds with optional starter templates during first-run onboarding.
3. **Elevate the Hero Feature (`Next-Actions`):**
   - Add an optional **live Focus Timer** on `#1` that auto-populates actual minutes into **Complete** or **Log & Requeue**.
   - Make **Success Criteria** optional (with a helpful hint) and add quick `5m` / `10m` estimates for low-friction daily adoption.
4. **Simplify Capture & UX Discoverability:**
   - Replace hidden long-press checkbox/timestamp toggle in `Inbox` / `Steps` with explicit controls.
   - Replace `"yes"` / `"delete"` typed confirmations (except **Reset All Data**) with standard dialogs + **Undo** snackbars.
   - Add text labels or clearer tab affordances and standard Android Back navigation.
   - Add local scheduled reminders and an **Inbox** home-screen quick-capture widget.
