# Inbox

## 1. Purpose
Provide a lightweight, temporary pen-and-paper working-memory **Screen** on the **Daily Loop** for rapid capture of short thoughts or micro-items without cards, borders, or cluttering **Dashboard** summaries.

## 2. Screen Placement & Structure
- **Placement:** **Pinned Screen** in the **Bottom Bar** by default (appended once automatically at the end of existing installs' **Bottom Bar** while preserving relative order, and freely unpinnable or reorderable anytime from **Screens List**).
- **Sections:** Single continuous view with no **Top Section Bar**.

## 3. Capabilities
- **Pen-and-Paper Entry Stream:**
  - Displays **Inbox Entries** on a plain surface with no cards, borders, or per-entry background fills, separated only by a subtle hairline divider.
  - Ordered chronologically from oldest at the top to newest at the bottom, right above the bottom input bar (auto-scrolling to the newest entry on insert), with no sorting controls.
- **Bottom Input Bar:**
  - Provides a multi-line text input expanding up to `3` visible lines at a time (scrolling internally beyond `3` lines) paired with an **Insert** action.
  - Blank or whitespace-only input cannot be inserted.
  - Pressing **Insert** keeps the input field focused and the on-screen keyboard open for consecutive entries.
  - Dismissing the on-screen keyboard (including via system Back) also clears focus from the input field.
- **Entry Row Layout & Mode Toggle:**
  - Each **Inbox Entry** renders as `<timestamp-or-checkbox> <multi-line text>`.
  - **Timestamp / Checkbox Slot:** Vertically centered relative to the multi-line text, preserving both original creation time and checked state across mode toggles:
    - **Timestamp Mode:** Displays the original creation time in `h:mm` format with `am` or `pm` stacked directly below `h:mm` (without date headers). Tapping the timestamp switches the entry to **Checkbox** mode.
    - **Checkbox Mode:** Displays an interactive checkbox (unchecked initially). Tapping the checkbox updates only the checkmark status without changing text color or applying strike-through; long-pressing the checkbox switches the entry back to **Timestamp** mode.
  - **Entry Text & Item Inspector Interaction:** Single-tapping the entry text (outside the timestamp/checkbox slot), tapping its sub-item indicator, or long-pressing it opens the full-screen **Item Inspector** (**Steps** and **Next Actions** tabs) with header **`Edit`** and **`+ Slice`** actions (matching **Responsibilities**). Tapping **`Edit`** opens the entry editor directly to edit its non-blank text (preserving its original creation time and mode/checked state), **Slice** into a **Next-Action** linked to that entry, **Move** that entry to **Responsibilities**, or **Delete** that single entry.
  - **Move to Responsibilities:**
    - Inside the entry editor, **Move** offers two uncompleted **Responsibilities** destinations: **Routines** and **Backlog** (leaving all existing row and checkbox gestures unchanged).
    - Selecting **Routines** opens a pre-filled **Routine** creation form (`Title` from the entry text—or its first non-blank line with remaining lines placed in `Notes` when multi-line—plus **Routine Cadence** defaulting to `Daily`, `Category`, **Time Block**, and **Energy Level**).
    - Selecting **Backlog** opens a pre-filled uncompleted **Task** creation form (`Title` and `Notes` as above, `Due Date` unset by default, plus `Category`, **Time Block**, and **Energy Level**).
    - Canceling at either prompt discards only the draft without altering the entry or its steps.
    - Saving creates the uncompleted **Routine** or **Task**, moves all **Item Steps** attached to that **Inbox Entry** onto the new item in the same order, `Number`/`Checkbox` mode, and checked state (without re-awarding `5 XP`), automatically re-links all queued and completed **Next-Actions** from that **Inbox Entry** onto the new item, and deletes the original **Inbox Entry** from **Inbox** without deducting its permanent `5 XP`.
    - Newly created items follow standard **Responsibilities** **XP** and **Dashboard** rules (`0 XP` on save; `25 XP` on later completion), independent of the permanent `5 XP` already awarded on insert.
- **Sub-Item Indicator & Lifecycle:** When an **Inbox Entry** has `1` or more **Item Steps** or linked **Next-Actions**, displays a subtle tappable indicator alongside the entry (e.g., `2 steps · 1 done · 30m`). Deleting or clearing **Inbox Entries** removes attached **Item Steps** while preserving linked **Next-Actions** (detaching them with a frozen parent label snapshot).
- **Clear All:**
  - Displays a **Clear** button in the top area of the **Screen** (disabled when zero **Inbox Entries** exist).
  - Tapping **Clear** opens a confirmation prompt requiring the user to type `"delete"` (trimmed, case-insensitive) before deleting all **Inbox Entries**.
- **XP & Dashboard Rules:**
  - Inserting a new **Inbox Entry** immediately awards `5 XP`.
  - Editing, deleting a single **Inbox Entry**, or running **Clear** never deducts **XP**.
  - **Inbox Entries** are excluded from **Dashboard**'s **What I Did Today** and **Up Next Today**.
- **Persistence & Backup:**
  - **Inbox Entries** persist locally across app restarts and are included in full-app **JSON Backup** and **Reset All Data**.

## 4. Screen States
- **Loading:** Displays a centered loading indicator while **Inbox Entries** load.
- **Empty:** Displays a plain, borderless empty prompt (with **Clear** disabled and the bottom input bar ready to insert the first **Inbox Entry**).
- **Content:** Renders the top **Clear** button, scrollable chronological entry stream with subtle dividers, and bottom multi-line input bar cleanly on `720 × 1080` without clipping.
- **Recoverable Error:** If loading, inserting, updating, deleting, clearing, or moving to **Responsibilities** fails, shows a concise non-blocking inline error message with retry while preserving unsaved input text and keeping existing **Inbox Entries** intact.
