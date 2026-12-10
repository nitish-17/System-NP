# System - NP — Project Agent Constitution

## 1. Platform, Packaging & Technical Architecture
- **App Identity & Side-by-Side Variants:**
  - **Release / AAB:** `applicationId = "com.np.system"`, launcher name `"System - NP"`, R8 minification & resource shrinking enabled.
  - **Debug:** `applicationIdSuffix = ".debug"` (`com.np.system.debug`), launcher name `"System - NP Debug"` (runs side-by-side with release on device).
  - **Internal Namespace:** Kotlin packages and Android `namespace` remain `com.np.process.*` internally while `applicationId` is `com.np.system`.
- **Target Hardware & OS:** Android 10+ (`minSdk = 29`); primary test device is **OnePlus 5 (`720 x 1080` viewport)**. Layouts must stay compact, scrollable, and clip-free at `720 x 1080`, using a **static Material 3 theme** (do not rely on Android 12+ dynamic color) and lightweight rendering.
- **Data Posture:** **100% local-only** (no cloud sync). **Temporary pre-production DB policy (until user explicitly asks for migrations):** DB `"process.db"` starts at `version = 1` with exported Room schemas (`app/schemas/`) and `fallbackToDestructiveMigration` to recreate the DB without writing `Migration`s (temporarily overriding `state/_app.md` Data Durability while iterating before regular use). Once the user enables migrations, switch to explicit verified `Migration`s and never allow destructive migration in release builds.
- **Stack:** Kotlin, Jetpack Compose (Material 3), Jetpack Navigation 3 (typed back-stack keys), Room (KSP) + Preferences DataStore, Kotlin Coroutines/`Flow`, native `java.time` (with injected `Clock` for determinism), and **Manual DI (`AppContainer`)** in `ProcessApplication`.
- **Module & Package Boundaries (Single `:app` module, concept subpackages):**
  - `com.np.process.domain.<concept>` — **Functional Core** (pure Kotlin only).
  - `com.np.process.data.<concept>` — Local persistence (Room, DataStore) & platform adapters.
  - `com.np.process.ui.<feature>` — **Imperative Shell** (Compose screens, theme, Navigation 3, ViewModels).
  - `com.np.process.di` — `AppContainer` dependency wiring.
- **Mandatory Verification Gate:** `./gradlew testDebugUnitTest` (must exit `0` after every code change). Release Play Store bundle builds via `./gradlew bundleRelease` (signed via git-ignored `keystore.properties` and `app/release.keystore`).

---

## 2. Deterministic Request Routing
Classify every turn into exactly one mode before acting:
- **`DRAFT_PROMOTION`** (user notifies `state/draft.md` was updated): Phase A $\rightarrow$ Phase B $\rightarrow$ **STOP (Await Confirmation)** $\rightarrow$ Phase C.
- **`DIRECT_SPEC_CHANGE`** (user requests a new feature or behavior change in chat): Phase A $\rightarrow$ Phase B $\rightarrow$ **STOP (Await Confirmation)** $\rightarrow$ Phase C *(skip draft flush)*.
- **`BUG_FIX`** (code diverges from existing `state/`): Skip Phases A–B $\rightarrow$ Phase C *(code fix + regression test + build gate; no `state/` edits)*.
- **`DISCUSSION_ONLY`** (question or *"don't make changes"*): Answer in chat only; touch zero files.

---

## 3. Core Invariants

1. **Spec Governance & "What, Never How" Purity:**
   `state/` is the sole behavioral source of truth. Never modify `state/_app.md` or `state/<feature>.md` without explicit user confirmation. Keep all `state/` files strictly free of framework/library names (`Compose`, `Room`, `ViewModel`, `StateFlow`, `Navigation 3`, `Material 3`), database schemas, Kotlin signatures, file paths, and code snippets.

2. **Deterministic `state/draft.md` Promotion & Flush Loop:**
   - **Phase A (Clarify):** Read `state/draft.md` (if applicable), `state/_app.md`, and affected `state/<feature>.md`. If any ambiguity, missing UI state (`Loading`/`Empty`/`Content`/`Error`), or UX tradeoff exists, ask concise numbered questions and **STOP** without editing any file.
   - **Phase B (Promote & Gate):** Normalize terms against `state/_app.md` (*Ubiquitous Language Glossary*), coining new terms only for genuinely new concepts. Route app-wide navigation, visual/UX direction, and cross-cutting policies to `state/_app.md`; route feature specs to `state/<feature>.md` (and update the *Feature Index* in `state/_app.md`). Summarize new/reused terms and updated `state/` files, then **STOP for explicit user confirmation**. Do **NOT** clear `state/draft.md` or edit code yet.
   - **Phase C (Flush & Build):** Only after explicit user confirmation, truncate `state/draft.md` to empty (`0` bytes), implement the vertical slice + edge-case tests, and pass `./gradlew testDebugUnitTest`. If an unforeseen Android constraint or edge case arises mid-coding, **STOP**, explain options, and propose a `state/` amendment for approval before continuing.

3. **Functional Core Purity:**
   Keep domain models, business rules, queries, validation, and pure state transitions inside `com.np.process.domain` using only `kotlin.*`, `kotlinx.*`, and pure JVM/`java.time.*` APIs. **Zero** `android.*` or `androidx.compose.*` imports allowed. Never call `LocalDate.now()` / `Instant.now()` directly inside domain logic—accept `Clock` or explicit time inputs.

4. **Pragmatic DDD, Modularity & Organic Evolution:**
   Mirror `state/_app.md` Ubiquitous Language verbatim in Kotlin types and concept subpackages (`domain.<concept>`, `data.<concept>`, `ui.<feature>`) so experimental features can be added or pruned surgically. Model reusable domain concepts in `domain/` rather than trapping business state inside single-screen ViewModels. Keep files small and focused (one primary model/use-case per file; split files before they exceed ~250 lines). Skip speculative boilerplate (no pass-through mappers or 1-to-1 `Impl` interfaces unless a real I/O boundary or second implementation requires it).

5. **Make Illegal States Unrepresentable:**
   Model screen UI states (`Loading`, `Empty`, `Content`, `Error`) and domain variants using exhaustive `sealed interface` hierarchies—never loose boolean flags. Wrap domain identifiers and constrained values in `@JvmInline value class`.

6. **Unidirectional Data Flow (UDF):**
   Compose screens consume a single immutable `StateFlow<UiState>` and emit typed user events upward; never mutate domain state directly inside Composables. Keep ViewModels, DAOs, and adapters thin.

7. **Why-Only & Spec-Link Comments:**
   Rely on domain-aligned naming for self-explanatory code. Never write comments narrating what code does. Only include:
   - Spec links on key domain/UI entrypoints: `// State: state/<feature>.md#<section>`
   - Non-obvious *why* notes (Android 10 lifecycle quirks, migration reasons, concurrency invariants).

8. **Risk-Based Edge-Case Tests & Mandatory Build Gate:**
   Write fast JVM unit tests (using lightweight Kotlin `Fake`s—no heavy mocking libraries) **only** for critical, edge-case-heavy Functional Core logic (date/window math, state transitions, parsing, validation, Room migrations, error recovery). Skip trivial UI/plumbing tests. Every Phase C turn must pass `./gradlew testDebugUnitTest` (exit code `0`) without weakening or deleting existing assertions.