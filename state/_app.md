# Next Action — App Specification

## 1. App Purpose

**Next Action** is a local-first Android application focused on single-threaded **Next-Action** queueing, user-defined **Focus Screens**, and a minimal progression **Dashboard**.

## 2. Feature Index

- [Navigation Shell](navigation-shell.md) — Global navigation frame (scrollable icon bottom bar with fixed `+` screen trigger, circular screen swipe, auto-hiding top section bar, hamburger sidebar with **Theme Mode** toggle, and system back routing).
- [Screens List](screens-list.md) — Directory of all screens for opening any screen, editing/deleting **Focus Screens**, pinning/unpinning screens to the bottom bar, and reordering pinned screens.
- [Settings](settings.md) — Optional **Profile Baseline** (**Date of Birth** and **Life Expectancy**), full-app **JSON Backup** (**Save**, **Share**, **Import**), **Level** adjustment, and **Reset All Data**.
- [Dashboard](dashboard.md) — **Pinned Screen** on the **Daily Loop** showing overall **Level** / **XP**, optional **Life Bar**, and immediate XP reward feedback.
- [Next-Actions](next-actions.md) — Default **Screen 1** multi-section **Screen** (**Pipeline**, **History**) for single-threaded `#1`-only queue execution of time-boxed **Next-Actions** (`15m`/`30m`/`45m`/`60m`), jump-to-priority reordering, overrun recovery, and progressive **History** (`Today` first, then `7`-day increments).
- [Focus Screens](focus-screens.md) — Unified user-manageable **Screen** template for custom screens with editable **Name**, searchable **Icon**, dynamic **Tabs**, and **Sub-Tabs** linked to **Next-Actions**.

## 3. Ubiquitous Language Glossary

- **Screen:** A registered top-level destination with a stable identifier, label, icon, optional inner **Sections**, and placement state (**Pinned Screen** or **Rare Screen**).
- **Pinned Screen:** A **Screen** selected to appear in the **Bottom Bar** in an explicit user-defined order.
- **Screen 1:** The first **Pinned Screen** in the **Bottom Bar** order; serves as the app launch destination and root Back target.
- **Rare Screen:** Any **Screen** not currently pinned to the **Bottom Bar**, accessible from **Screens List**.
- **Section:** A named inner sub-view within a **Screen**, selectable from the **Top Section Bar**.
- **Bottom Bar:** The horizontally scrollable icon-only strip at the bottom of the viewport showing **Pinned Screens** in configured order alongside a fixed trailing `+` button to create a **Focus Screen**.
- **Top Section Bar:** The horizontally scrollable underline-tab strip at the top of a **Screen** for switching between its **Sections**, hidden only when the **Screen** defines zero **Sections** (always shown when `1` or more **Sections** exist).
- **Sidebar:** The collapsible navigation panel opened and closed strictly via the top-left hamburger button, listing **Settings** and **Screens List**.
- **Theme Mode:** The user's persisted two-way appearance selection (**Light** or **Dark**).
- **JSON Backup:** A versioned, self-contained local backup snapshot exporting all **Screen** records and persisted preferences for saving, sharing, or full replace-on-import restore.
- **Daily Loop:** The core set of pinned daily **Screens** (**Next-Actions** and **Dashboard**, plus any user-created **Focus Screens**).
- **Profile Baseline:** Optional personal baseline details stored in **Settings** (Date of Birth with derived Age in years and optional Life Expectancy in years), used for the optional **Life Bar** on **Dashboard**.
- **Level:** The user's overall progression rank starting at Level `1` (`0–999 XP`) and advancing indefinitely by `1` every `1000 XP`.
- **Life Bar:** Conditional **Dashboard** progress card shown above **Level** / **XP** when both Date of Birth and Life Expectancy are set in **Settings**, displaying remaining weeks alongside elapsed vs. total weeks and current-week day progress.
- **XP (Experience Points):** Permanent points awarded when creating **Next-Actions** (`5 XP`) and logging work minutes (`1 XP` per minute); deleting records never deducts **XP**.
- **Next-Action:** A time-boxed (`15m`, `30m`, `45m`, or `60m`), priority-ranked action in the **Next-Actions Pipeline** with required **Action** and **Success Criteria**, optional **Notes**, an incremental actual-time log (`+Nm`), and an optional **Parent** link (`5 XP` permanent on insert plus `1 XP` per logged work minute).
- **Next-Actions Pipeline:** The active priority queue (`#1..#N`) in **Next-Actions** where only position `#1` can be marked completed and overrun items can log partial minutes and requeue cleanly.
- **Focus Screen:** A user-manageable **Screen** template for user-created screens configured with an editable **Name** and selectable **Icon** from a broad searchable built-in icon library, organizing dynamic **Tabs** (**Sections**) and **Sub-Tabs** linked to **Next-Actions**.
- **Sub-Tab:** A permanent, user-created sub-tab inside a **Focus Screen** **Tab** (with no defaults and no completion checkmarks) used to organize **Next-Actions** (`+ Next Action`) and review their queued and completed history.

## 4. Design & Interaction System

- **Viewport & Ergonomics:** Designed to display cleanly without horizontal or vertical clipping on a compact `720 × 1080` phone screen (Android 10 and above). All content screens must scroll gracefully when content exceeds the viewport.
- **Visual Theme:** Consistent static theme across all supported Android versions (does not depend on wallpaper-derived OS theming), supporting a user-selectable two-way **Theme Mode** (**Light** or **Dark**), following a simple, utilitarian Things 3 (iPhone)-inspired aesthetic: crisp high-contrast neutral surfaces (clean white and soft off-white in light mode; muted charcoal in dark mode), a single restrained cool-blue accent, subtle dividers, and clean readable typography.
- **Navigation Shell:** Structured around a top bar (with a top-left hamburger trigger for the **Sidebar** and an optional **Top Section Bar** when a **Screen** has `1` or more **Sections**) and an icon-only **Bottom Bar** for **Pinned Screens** with a fixed trailing `+` trigger at the extreme right. Horizontal swipes switch screens rather than opening the **Sidebar**.
- **Layout & Component Style:** Prioritize speed and clarity over visual polish: plain vertical lists, compact cards, compact rounded-rectangle action buttons (avoiding capsule/pill-shaped action buttons), and zero decorative graphics or custom animations (aside from explicit subtle transitions specified per feature). Every feature defaults to the simplest functional layout that fits cleanly on `720 × 1080`.
- **Performance Feel:** Responsive interactions without custom animations, and smooth scrolling on older Android 10 hardware.
- **App Identity:** Release build displays as **Next Action**; side-by-side development build displays as **Next Action Debug**.
- **App Icon:** Four stacked, upward-pointing chevron conveyor-belt strips with zero text, thin dark outlines, and alternating amber-gold and warm taupe fills (matching the **Next-Actions** queue strip colors, top strip amber-gold), on a transparent canvas with no backing disk or shape.

## 5. Shared Flows & App-Wide Policies

- **Local-Only Data Ownership:** All user data resides exclusively on the device with no cloud sync or remote account requirement.
- **Connected Entity Data Flow:** Features operate on shared local entity records rather than isolated screen-private copies, so changes made in one **Screen** are reflected immediately across related **Screens** and summaries.
- **Data Durability Across Updates:** App updates must always preserve existing local user data without silent resets or data loss.
- **Error & Empty Feedback:** Every screen must explicitly handle loading, empty, content, and recoverable error states with clear user-facing feedback.
- **Navigation & System Back Policy:** Navigation relies on **Bottom Bar** taps, horizontal swipes, **Sidebar** selection, **Screens List**, and system Back (without duplicate on-screen back buttons). System Back always returns from a **Rare Screen** to **Screens List**, returns from any other non-**Screen 1** destination to **Screen 1**, and remains on **Screen 1** without exiting or hiding the app.
- **Default UI & Layout Policy:** Unless the user explicitly requests custom UI, do not ask UI, styling, or layout questions when specifying features; default to the simplest functional layout fitting `720 × 1080` under the Design & Interaction System.

## 6. Screen Lineup

- **Daily Loop (Pinned Screens in Bottom Bar):**
  1. **Next-Actions** *(default **Screen 1**)*
  2. **Dashboard**
  *(User-created **Focus Screens** are appended to the **Bottom Bar** upon creation and can be pinned/unpinned/reordered anytime.)*
- **Management Screens (Opened via Sidebar or Screens List, Pinnable Anytime):** **Settings**, **Screens List**.
