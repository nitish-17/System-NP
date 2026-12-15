# System - NP — App Specification

## 1. App Purpose

System - NP is a local-first Android application designed to evolve organically around personal workflows and structured daily records.

## 2. Feature Index

- [Navigation Shell](navigation-shell.md) — Global navigation frame (scrollable icon bottom bar, circular screen swipe, auto-hiding top section bar, hamburger sidebar, and system back routing).
- [Screens List](screens-list.md) — Directory of all screens for opening any screen, pinning/unpinning screens to the bottom bar, and reordering pinned screens.
- [Settings](settings.md) — App-wide preferences (**Theme Mode**), full-app **JSON Backup** (**Save**, **Share**, **Import**), and **Reset All Data**.
- [Me](me.md) — Shared personal anchor screen for **Profile Baseline**, **Weight Snapshots**, and **Eyesight Snapshots**.
- [Food](food.md) — Daily meal log across **Meal Slots**, read-only latest **Weight Snapshot** context from **Me**, and plain-text **AI Report Export**.
- [Movement](movement.md) — Multi-section **Screen** (**Running**, **Strength**, **Mobility**) with **Weekly Zone-2 Rhythm** and **Weekly Workout Rhythm** targets, optional **Next-On Date** cue deferral, **Workout Queues** for **Strength** and **Mobility**, distance/RPE trend graph, and workout/recovery logs.
- [Dashboard](dashboard.md) — Default **Screen 1** showing overall **Level** / **XP**, **What I Did Today**, **Up Next Today**, **Activity History**, and immediate XP reward feedback.
- [Responsibilities](responsibilities.md) — Multi-section **Screen** (**Today**, **Routines**, **Backlog**) managing one-off **Tasks** and recurring **Routines** with **Time Block** and **Energy Level** context.
- [Mind & Journal](mind-journal.md) — Multi-section **Screen** (**Journal**, **Principles**, **Writing**) with built-in **Philosophy Presets**, editable **Personal Principles**, and **AI Reflection Export**.
- [Scratchpad](scratchpad.md) — Lightweight pen-and-paper working-memory **Screen** for timestamped or checkable quick entries, tap edit, long-press **Steps Overlay**, **Log to…** promotion into **Responsibilities**, and typed confirmation **Clear All**.
- [Item Steps](steps.md) — Full-screen pen-and-paper **Steps Overlay** for pre-visualizing numbered or checkable **Item Steps** on **Scratchpad Entries** and **Responsibilities** (**Tasks** and **Routines**), including **Log to…** promotion into **Responsibilities**.
- [Hobbies](hobbies.md) — Dynamic user-defined hobby **Sections** (initially **Music** and **Art**, with Add, Rename, and Delete) uniting configurable **Hobby Practice Schedules**, ordered **Lesson Queues**, and **Practice Sessions**.
- [Finances](finances.md) — Multi-section **Rare Screen** (**Overview**, **Accounts**, **Bills**) for **Financial Accounts**, dated **Balance Snapshots**, **Recurring Bills**, and **Survival Runway** / **FI Target** summary.
- [Growth](growth.md) — Multi-section **Rare Screen** (**Upskilling**, **Ventures**, **Certs & Talks**) for **Learning Topics**, **Study Sessions**, entrepreneurial **Ventures**, and certification/speaking milestones.
- [People](people.md) — Multi-section **Rare Screen** (**Circles**, **Catch-Ups**, **Occasions**) for intentional **Family**, **Relatives**, and **Friends** relationships.

## 3. Ubiquitous Language Glossary

- **Screen:** A registered top-level destination with a stable identifier, label, icon, optional inner **Sections**, and placement state (**Pinned Screen** or **Rare Screen**).
- **Pinned Screen:** A **Screen** selected to appear in the **Bottom Bar** in an explicit user-defined order.
- **Screen 1:** The first **Pinned Screen** in the **Bottom Bar** order; serves as the app launch destination and root Back target.
- **Rare Screen:** Any **Screen** not currently pinned to the **Bottom Bar**, accessible from **Screens List**.
- **Section:** A named inner sub-view within a **Screen**, selectable from the **Top Section Bar**.
- **Bottom Bar:** The horizontally scrollable icon-only strip at the bottom of the viewport showing **Pinned Screens** in configured order.
- **Top Section Bar:** The horizontally scrollable bar at the top of a **Screen** for switching between its **Sections**, hidden when the **Screen** has zero or one **Section**.
- **Sidebar:** The collapsible navigation panel opened and closed strictly via the top-left hamburger button, listing **Settings** and **Screens List**.
- **Theme Mode:** The user's persisted two-way appearance selection (**Light** or **Dark**).
- **JSON Backup:** A versioned, self-contained local backup snapshot exporting all **Screen** records and persisted preferences for saving, sharing, or full replace-on-import restore.
- **Daily Loop:** The core set of pinned daily **Screens** (**Dashboard**, **Responsibilities**, **Movement**, **Food**, **Mind & Journal**, **Scratchpad**).
- **Profile Baseline:** Optional personal baseline details stored in **Me** (Date of Birth with derived Age in years, optional Life Expectancy in years, Height in `cm`, and optional Focus / Life Pillars note).
- **Weight Snapshot:** A dated body-weight record (`kg` and optional note) stored in **Me**, whose latest entry is shared automatically across related **Screens**.
- **Eyesight Snapshot:** A dated optical prescription record (`SPH`, `CYL`, `AXIS` per eye and optional checkup note) stored in **Me**.
- **Meal Slot:** One of the four daily groupings in **Food** (**Breakfast**, **Lunch**, **Dinner**, **Snack**).
- **Meal Entry:** A single logged food record for a calendar date and **Meal Slot** (required item description, optional portion/notes, and optional time).
- **AI Report Export:** A generated plain-text summary of **Meal Entries** across a selected date window paired with shared **Me** context for one-tap copy or share.
- **Movement Session:** A dated activity record logged under one of **Movement**'s three **Sections** (**Running**, **Strength**, or **Mobility**).
- **Weekly Zone-2 Rhythm:** Weekly running consistency progress comparing logged runs in the current Monday–Sunday week against a configurable weekly target (default `3`).
- **Weekly Workout Rhythm:** Weekly session consistency progress across **Movement** (**Weekly Zone-2 Rhythm** for **Running**, plus configurable Monday–Sunday targets for **Strength** and **Mobility**), each supporting an optional **Next-On Date** to hide its **Dashboard** cue temporarily.
- **Next-On Date:** An optional calendar date set on a **Movement** weekly rhythm card (`Tomorrow` quick pill or picked date); while Today is before that date, the section is suppressed from **Dashboard · Up Next Today** while keeping logging completely unaffected.
- **Workout Queue:** An ordered list of manually added upcoming workouts (`Title` and optional `Notes`) in **Movement** (**Strength** and **Mobility**) where completing the current workout advances the queue and logs a **Movement Session** for Today.
- **RPE:** Rate of Perceived Exertion recorded as an integer from `1` to `10`.
- **Level:** The user's overall progression rank starting at Level `1` (`0–999 XP`) and advancing indefinitely by `1` every `1000 XP`.
- **Life Bar:** Conditional **Dashboard** progress card shown above **Level** / **XP** when both Date of Birth and Life Expectancy are set in **Me**, displaying `TIME LEFT: - <weeks> weeks` alongside elapsed vs. total weeks.
- **XP (Experience Points):** Points awarded once per newly created activity record across active **Screens** and deducted if that record is deleted.
- **What I Did Today:** The read-only chronological feed on **Dashboard** summarizing today's logged records across active **Screens**.
- **Activity History:** The full-screen read-only overlay opened from **Dashboard** showing day-grouped past records across active **Screens**, filterable by domain and paged incrementally in `7`-day chunks.
- **Up Next Today:** Lightweight read-only daily cues on **Dashboard** pointing straight to target **Screens** without inline logging forms.
- **Journal Entry:** A dated reflection note in **Mind & Journal** (**Journal**) capturing a calendar date and reflection text.
- **Philosophy Preset:** One of the `15` built-in, non-editable, non-removable friction-guide entries organized into `5` themes.
- **Personal Principle:** A user-authored insight in **Mind & Journal** (**Principles**) supporting Add, Edit, Delete, and Move Up / Move Down ordering.
- **Writing Piece:** A dated longer-form essay or note in **Mind & Journal** (**Writing**) capturing a calendar date, title, and body.
- **AI Reflection Export:** A generated plain-text summary over Today, Last 7 Days, or Last 30 Days with selectable inclusions for one-tap copy or share.
- **Scratchpad Entry:** A lightweight working-memory log item in **Scratchpad** storing multi-line text, an original creation time (`h:mm` / `am|pm`), and a per-entry toggle between timestamp display and an interactive checkmark (`5 XP` on insert, never deducted on delete or clear).
- **Item Step:** An ordered, pre-visualized execution step attached to a supported parent item (such as a **Scratchpad Entry**, **Task**, or **Routine**) with multi-line text and a per-step toggle between its 1-based number (`1.`, `2.`, ...) and an interactive checkmark (`5 XP` on insert, never deducted on delete or clear).
- **Steps Overlay:** The full-screen pen-and-paper overlay opened by long-pressing a supported item to view, add, reorder, toggle, edit, delete, or clear its **Item Steps**.
- **Hobby Practice Schedule:** Configurable weekly practice days per hobby **Section** (pre-seeded **Music** defaults to Mon/Wed/Fri and **Art** to Tue/Thu/Sat; newly created hobbies start with no days selected).
- **Lesson Queue:** An ordered list of upcoming lessons (required Title and optional Notes) where completing the current lesson advances to the next and logs a **Practice Session** for Today.
- **Practice Session:** A dated hobby practice entry in **Hobbies** (`date`, optional `duration` in minutes, optional lesson title, and optional notes) awarding `50 XP` on create.
- **Task:** A one-off responsibility item in **Responsibilities** with required `Title`, optional due date, category, **Time Block**, **Energy Level**, and completion status (`25 XP` on completion).
- **Routine:** A reusable recurring responsibility in **Responsibilities** driven by a **Routine Cadence** (`Daily`, `Specific Weekdays`, or `Every N Days`), awarding `25 XP` per completed day (at most once per calendar date).
- **Routine Cadence:** The recurrence rule defining when a **Routine** becomes due (**Daily**, **Specific Weekdays**, or **Every N Days**).
- **Time Block:** Optional time-of-day context (`Anytime`, `Morning`, `Afternoon`, `Evening`, `Night`) used to organize and filter **Tasks** and **Routines**.
- **Energy Level:** Optional effort/focus tag (`Any`, `Low`, `Medium`, `High`) used to match **Tasks** and **Routines** to current energy.
- **Financial Account:** A named bucket in **Finances** (**Bank / Cash**, **Savings**, **Investments**, or **Debt / Liability**) tracked through dated **Balance Snapshots**.
- **Balance Snapshot:** A dated numeric valuation recorded for a **Financial Account** (`25 XP` on create), whose newest entry drives **Finances** totals.
- **Recurring Bill:** A repeating payment obligation in **Finances** (**Monthly**, **Quarterly**, or **Yearly**) contributing its normalized monthly share to **Monthly Survival Burn**.
- **Bill Payment:** A cycle-scoped payment record confirming a **Recurring Bill** was paid in the current billing period (`25 XP`, at most once per cycle).
- **Monthly Survival Burn:** Normalized monthly sum of active **Recurring Bills** plus optional **Monthly Living Essentials**.
- **Survival Runway:** Estimated months covered by liquid balances divided by **Monthly Survival Burn**.
- **Learning Topic:** A tracked technical learning subject in **Growth** (**Upskilling**) with `Queued`, `In Progress`, or `Completed` status.
- **Study Session:** A dated upskilling log in **Growth** (`Date`, optional `Duration`, optional `Topic Title`, optional `Notes`) awarding `50 XP` on create.
- **Venture:** An entrepreneurial experiment or side bet in **Growth** (**Ventures**) with status (`Idea`, `Active`, `Paused`, `Shipped`) and optional `Next Step`.
- **Venture Update:** A dated progress entry logged against a **Venture** in **Growth** awarding `50 XP` on create.
- **Cert / Talk:** A certification, workshop, or speaking milestone in **Growth** (**Certs & Talks**) awarding `50 XP` upon completion.
- **Social Circle:** Relationship grouping in **People** (`Family`, `Relatives`, `Friends`, `Other`).
- **Person:** A tracked individual or household entry in **People** with optional **Catch-Up Cadence** in days.
- **Catch-Up Log:** A dated interaction record in **People** (`Call`, `Visit / Meet`, `Message`, or `Event`) awarding `25 XP` on create.
- **Occasion:** A dated (or yearly recurring) relationship milestone, function, or birthday in **People**.

## 4. Design & Interaction System

- **Viewport & Ergonomics:** Designed to display cleanly without horizontal or vertical clipping on a compact `720 × 1080` phone screen (Android 10 and above). All content screens must scroll gracefully when content exceeds the viewport.
- **Visual Theme:** Consistent static theme across all supported Android versions (does not depend on wallpaper-derived OS theming), supporting a user-selectable two-way **Theme Mode** (**Light** or **Dark**), following a simple, utilitarian Things 3 (iPhone)-inspired aesthetic: crisp high-contrast neutral surfaces (clean white and soft off-white in light mode; muted charcoal in dark mode), a single restrained cool-blue accent, subtle dividers, and clean readable typography.
- **Navigation Shell:** Structured around a top bar (with a top-left hamburger trigger for the **Sidebar** and an optional **Top Section Bar** when a **Screen** has multiple **Sections**) and an icon-only horizontally scrollable **Bottom Bar** for **Pinned Screens**. Horizontal swipes switch screens rather than opening the **Sidebar**.
- **Layout & Component Style:** Prioritize speed and clarity over visual polish: plain vertical lists, compact cards, simple text buttons, and zero custom animations or decorative graphics. Every feature defaults to the simplest functional layout that fits cleanly on `720 × 1080`.
- **Performance Feel:** Responsive interactions without custom animations, and smooth scrolling on older Android 10 hardware.
- **App Identity:** Release build displays as **System - NP**; side-by-side development build displays as **System - NP Debug**.
- **App Icon:** Circular disk in the app's cool-blue accent with a white outer border and solid white `NP` letters centered inside, using matching stroke weight for the border and letters.

## 5. Shared Flows & App-Wide Policies

- **Local-Only Data Ownership:** All user data resides exclusively on the device with no cloud sync or remote account requirement.
- **Connected Entity Data Flow:** Features operate on shared local entity records rather than isolated screen-private copies, so changes made in one **Screen** are reflected immediately across related **Screens** and summaries.
- **Data Durability Across Updates:** App updates must always preserve existing local user data without silent resets or data loss.
- **Error & Empty Feedback:** Every screen must explicitly handle loading, empty, content, and recoverable error states with clear user-facing feedback.
- **Navigation & System Back Policy:** Navigation relies on **Bottom Bar** taps, horizontal swipes, **Sidebar** selection, **Screens List**, and system Back (without duplicate on-screen back buttons). System Back always returns from a **Rare Screen** to **Screens List**, returns from any other non-**Screen 1** destination to **Screen 1**, and remains on **Screen 1** without exiting or hiding the app.
- **Metric-Only Units Policy:** All measurement-based **Screens** use metric units exclusively (`kg` for weight, `cm` for height, `km` for distance) without an imperial unit toggle.
- **Default UI & Layout Policy:** Unless the user explicitly requests custom UI, do not ask UI, styling, or layout questions when specifying features; default to the simplest functional layout fitting `720 × 1080` under the Design & Interaction System.

## 6. Screen Lineup

- **Daily Loop (Pinned Screens in Bottom Bar):**
  1. **Dashboard** *(default **Screen 1**)*
  2. **Responsibilities**
  3. **Movement**
  4. **Food**
  5. **Mind & Journal**
  6. **Scratchpad**
- **Rare Screens (Opened via Screens List, Pinnable Anytime):** **Me**, **Hobbies**, **Finances**, **Growth**, **People** *(plus management **Screens**: **Settings** and **Screens List**)*.
