<div align="center">

# Next Action

**An open-source, 100% local-only next-action queue for focused daily execution, custom screens, and leveling up.**

<br />

<a href="https://play.google.com/store/apps/details?id=com.np.system">
  <img src="https://img.shields.io/badge/Google_Play-Download_Next_Action-1F6FEB?style=for-the-badge&logo=google-play&logoColor=white" alt="Get it on Google Play" height="44" />
</a>

<br />
<br />

**[Get Next Action on Google Play](https://play.google.com/store/apps/details?id=com.np.system)**

*Opinionated by design. Zero accounts, zero cloud, zero tracking.*  
*Want it tailored to your own workflow? Fork this repo and customize it with an AI agent.*

</div>

---

## Features

* **Next-Actions Pipeline & History:** Execute a single-threaded `#1..#N` priority queue of time-boxed actions (`15m`, `30m`, `45m`, `60m`) with completion criteria and optional notes. Tap `#1` for an in-place **Complete | Log | Edit** popup (including a `0m (skip)` option for blockers), inspect progressive **History** (`Today` first, expanding `7` days at a time), or clear history cleanly while keeping earned **XP**.
* **Custom Focus Screens (`Screen → Tab → Sub-Tab`):** Create custom workspaces from the fixed `+` button on the bottom bar with a searchable 2,100+ icon catalog, manage tabs and sub-tabs through tap/long-press popups, and pin, unpin, or reorder screens in **Screens List**.
* **Dashboard (Level, XP & Life Bar):** Earn permanent **XP** (`5 XP` per action created + `1 XP` per logged minute; `1,000 XP` per level indefinitely) alongside an optional **Life Progress** card powered by `DD/MM/YYYY` Date of Birth and Life Expectancy in **Settings**.
* **Settings & Portable Backups:** Clean Light & Dark themes, manual **Set Level** restore, destructive **Reset All Data**, and full-app JSON backup export, share, and replace-on-import (`next_action_backup_*.json`).

---

## Customize With an AI Agent

### 1. Setup
* Install the **Android plugin** for **Antigravity** (or equivalent Android SDK / ADB tooling for your preferred AI agent/IDE).
* Clone/fork the repo and open it in your agent IDE.

### 2. Recommended Workflow *(optional, but keeps changes clean)*
The project follows a spec-driven loop defined in [`AGENTS.md`](AGENTS.md) and [`state/`](state/):

1. **Describe changes in plain text:** Write what you want to add, modify, or remove in [`state/draft.md`](state/draft.md) — or just explain it in chat and ask the AI to update `state/draft.md`.
2. **Update & review specs:** Ask the AI to promote the changes into [`state/`](state/) (`_app.md` and affected feature specs) and review the proposed spec changes.
3. **Approve code changes:** Confirm once you're happy with the spec so the AI implements the vertical slice, writes unit tests, and verifies `./gradlew testDebugUnitTest`.
4. **Deploy to your phone:** Ask the AI to build and install to your device (`debug` for side-by-side testing, `release` APK, or `.aab`).
5. **One-time setup & troubleshooting:** First-time setup (such as creating `keystore.properties` / a signing keystore or configuring `local.properties`) and any build/device blockers—the AI will handle or walk you through them.

---

## Architecture & Build

Single `:app` module targeting **Android 10+ (`minSdk = 29`)** (`applicationId = "com.np.system"`, `.debug` suffix for side-by-side dev installs), structured around **Pragmatic DDD** and **Functional Core / Imperative Shell**:

* **Functional Core (`domain.<concept>`):** Pure Kotlin only (`backup`, `dashboard`, `focusscreens`, `navigation`, `nextactions`, `settings`, `xp`), `java.time` with injected `Clock`, `sealed interface` state hierarchies, and `@JvmInline value class` domain types.
* **Data (`data.<concept>`):** Local-only Room (`next-action.db`) + Preferences DataStore persistence and platform file adapters.
* **Imperative Shell (`ui.<feature>`):** Jetpack Compose (Material 3) + Navigation 3 with Unidirectional Data Flow (single immutable `StateFlow<UiState>`, typed UI events).
* **Manual DI (`di`):** Plain `AppContainer` wiring in `ProcessApplication`—no DI framework magic.
* **Spec-Driven & Tested:** Behavioral specs live in [`state/`](state/) (mirroring the Ubiquitous Language in [`state/_app.md`](state/_app.md)) alongside fast JVM unit tests with lightweight fakes (`./gradlew testDebugUnitTest`, debug build `./gradlew assembleDebug`, release Play Store bundle `./gradlew bundleRelease`). See [`AGENTS.md`](AGENTS.md) for full conventions.

---

## License

[WTFPL v2](LICENSE) — do whatever you want with it.
