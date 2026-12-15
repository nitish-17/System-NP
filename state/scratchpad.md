# Scratchpad

## 1. Purpose
Provide a lightweight, temporary pen-and-paper working-memory **Screen** on the **Daily Loop** for rapid capture of short thoughts or micro-items without cards, borders, or cluttering **Dashboard** summaries.

## 2. Screen Placement & Structure
- **Placement:** **Pinned Screen** in the **Bottom Bar** by default (appended once automatically at the end of existing installs' **Bottom Bar** while preserving relative order, and freely unpinnable or reorderable anytime from **Screens List**).
- **Sections:** Single continuous view with no **Top Section Bar**.

## 3. Capabilities
- **Pen-and-Paper Entry Stream:**
  - Displays **Scratchpad Entries** on a plain surface with no cards, borders, or per-entry background fills, separated only by a subtle hairline divider.
  - Ordered chronologically from oldest at the top to newest at the bottom, right above the bottom input bar (auto-scrolling to the newest entry on insert), with no sorting controls.
- **Bottom Input Bar:**
  - Provides a multi-line text input expanding up to `3` visible lines at a time (scrolling internally beyond `3` lines) paired with an **Insert** action.
  - Blank or whitespace-only input cannot be inserted.
  - Pressing **Insert** keeps the input field focused and the on-screen keyboard open for consecutive entries.
  - Dismissing the on-screen keyboard (including via system Back) also clears focus from the input field.
- **Entry Row Layout & Mode Toggle:**
  - Each **Scratchpad Entry** renders as `<timestamp-or-checkbox> <multi-line text>`.
  - **Timestamp / Checkbox Slot:** Vertically centered relative to the multi-line text, preserving both original creation time and checked state across mode toggles:
    - **Timestamp Mode:** Displays the original creation time in `h:mm` format with `am` or `pm` stacked directly below `h:mm` (without date headers). Tapping the timestamp switches the entry to **Checkbox** mode.
    - **Checkbox Mode:** Displays an interactive checkbox (unchecked initially). Tapping the checkbox updates only the checkmark status without changing text color or applying strike-through; long-pressing the checkbox switches the entry back to **Timestamp** mode.
  - **Entry Text Interaction:** Single-tapping the entry text opens the entry editor directly to **Edit** its non-blank text (preserving its original creation time and mode/checked state), **Delete** that single entry, or **Log to…** **Responsibilities**.
  - **Log to Responsibilities:**
    - Inside the single-tap entry editor, **Log to…** offers two **Responsibilities** destinations: **Active Task** and **Completed Task** (leaving all existing row, checkbox, and long-press gestures unchanged).
    - Selecting a destination opens a pre-filled **Task** creation prompt for review before saving (`Title` from the entry text—or its first non-blank line with remaining lines placed in `Notes` when multi-line—plus standard `Category`, **Time Block**, **Energy Level**, and optional `Due Date` defaulting to Today for **Active Task**, or pre-marked completed using the **Scratchpad Entry**'s original creation date for **Completed Task**). Canceling discards only the draft **Task** without altering the entry.
    - Saving creates the **Task** and copies all **Item Steps** attached to that **Scratchpad Entry** onto the new **Task** in the same order, `Number`/`Checkbox` mode, and checked state (without re-awarding `5 XP` for copied steps).
    - The original **Scratchpad Entry** and its attached **Item Steps** are **always kept** intact in **Scratchpad** (only future edits, deletes, or **Clear** remove them).
    - Newly created **Tasks** follow standard **Responsibilities** **XP** and **Dashboard** rules (`0 XP` on **Active Task** save and `25 XP` on later completion; `25 XP` on **Completed Task** save, surfacing in **What I Did Today** when dated Today and in **Activity History**, and deducted if later reopened or deleted), independent of the permanent `5 XP` already awarded on insert.
  - **Step Count Indicator:** When a **Scratchpad Entry** has `1` or more **Item Steps**, displays a subtle step-count label (`N steps`) alongside the entry.
- **Long-Press Steps Overlay:**
  - Long-pressing a **Scratchpad Entry** (outside the checkbox slot) opens its full-screen **Steps Overlay**. Deleting or clearing **Scratchpad Entries** also removes their attached **Item Steps**.
- **Clear All:**
  - Displays a **Clear** button in the top area of the **Screen** (disabled when zero **Scratchpad Entries** exist).
  - Tapping **Clear** opens a confirmation prompt requiring the user to type `"delete"` (trimmed, case-insensitive) before deleting all **Scratchpad Entries**.
- **XP & Dashboard Rules:**
  - Inserting a new **Scratchpad Entry** immediately awards `5 XP`.
  - Editing, deleting a single **Scratchpad Entry**, or running **Clear** never deducts **XP**.
  - **Scratchpad Entries** are excluded from **Dashboard**'s **What I Did Today** and **Up Next Today**.
- **Persistence & Backup:**
  - **Scratchpad Entries** persist locally across app restarts and are included in full-app **JSON Backup** and **Reset All Data**.

## 4. Screen States
- **Loading:** Displays a centered loading indicator while **Scratchpad Entries** load.
- **Empty:** Displays a plain, borderless empty prompt (with **Clear** disabled and the bottom input bar ready to insert the first **Scratchpad Entry**).
- **Content:** Renders the top **Clear** button, scrollable chronological entry stream with subtle dividers, and bottom multi-line input bar cleanly on `720 × 1080` without clipping.
- **Recoverable Error:** If loading, inserting, updating, deleting, clearing, or logging out a **Task** fails, shows a concise non-blocking inline error message with retry while preserving unsaved input text and keeping existing **Scratchpad Entries** intact.
