# Item Steps

## 1. Purpose
Provide a full-screen pen-and-paper **Steps Overlay** for pre-visualizing and organizing ordered, checkable **Item Steps** in advance on supported items across **System - NP**.

## 2. Supported Items & Entry Points
- **Initial Supported Targets (Extensible):**
  - **Scratchpad Entries** (via long-press on an entry outside its checkbox slot).
  - **Responsibilities** **Tasks** (both uncompleted and completed) and **Routines** (via long-press on a row outside its completion checkbox and `+ Today` action).
  - *(Backed by a shared target-type + item-id model so additional **Screens** and item types can opt in later.)*
- **Parent Step Count Indicator:**
  - Parent rows with `1` or more **Item Steps** display a subtle step-count indicator (`N steps`); items with `0` steps show no extra indicator.

## 3. Capabilities
- **Full-Screen Steps Overlay:**
  - Opens full-screen over the active **Screen**, displaying the parent item's title/text and a Close action (also dismissible via system Back, returning to the underlying screen's scroll position).
  - Plain pen-and-paper surface matching **Scratchpad** — no cards, borders, or per-step background fills, separated only by subtle hairline dividers.
- **Top Bar Area & Clear All:**
  - Displays the step count and a **Clear** button (disabled when `0` **Item Steps** exist).
  - Tapping **Clear** opens a confirmation prompt requiring the user to type `"delete"` (trimmed, case-insensitive) before deleting all **Item Steps** for that target item.
- **Step Row Structure & Mode Toggle:**
  - Each **Item Step** renders as `<number-or-checkbox> <multi-line step text> <move-up / move-down arrows>`.
  - **Number / Checkbox Slot:** Vertically centered relative to the multi-line step text, preserving checked state across mode toggles:
    - **Number Mode (default on insert):** Displays the step's 1-based sequence number (`1.`, `2.`, `3.`, ...). Tapping the number switches that step to **Checkbox** mode.
    - **Checkbox Mode:** Displays an interactive checkbox (unchecked initially). Tapping the checkbox toggles checked/unchecked without changing text color or applying strike-through; **long-pressing** the checkbox switches that step back to its 1-based number.
    - **Routine Steps:** Checked step states inside a **Routine** remain manual (never auto-unchecked on **Routine** completion or day change).
  - **Step Text & Log to Responsibilities:** Plain readable multi-line text; tapping the step text opens an **Edit** dialog (`Save`, `Cancel`, `Delete` for that single step, and **Log to…**; blank text rejected).
    - **Log to…** offers two **Responsibilities** destinations: **Active Task** and **Completed Task**.
    - Selecting a destination opens a pre-filled **Task** creation prompt with the step text as `Title`, the parent item's title/text pre-filled in `Notes` for context, and Today as the default date (`Due Date` = Today for **Active Task**; completion date = Today for **Completed Task**). Canceling discards only the draft **Task**.
    - Saving creates the **Task** under standard **Responsibilities** **XP** and **Dashboard** rules (`0 XP` on **Active Task** save; `25 XP` on **Completed Task** save, independent of the permanent `5 XP` earned on **Item Step** insert), while **always keeping** the original **Item Step** intact inside **Steps Overlay**.
  - **Reorder Arrows:** Compact Move Up / Move Down arrow controls on each step row (`1.`, `2.`, `3.` update dynamically with position).
- **Bottom Input Bar:**
  - Multi-line text input expanding up to `3` visible lines at a time (scrolling internally beyond `3` lines) paired with an **Insert** button (disabled/ignored when blank).
  - Inserts new **Item Steps** at the bottom in **Number** mode and auto-scrolls to the newly inserted step, while keeping the input field focused and the on-screen keyboard open for consecutive entries.
  - Dismissing the on-screen keyboard (including via system Back) also clears focus from the input field.
- **XP, Parent Deletion & Backup:**
  - Inserting a new **Item Step** immediately awards `5 XP` (permanent — editing, reordering, deleting a single step, or clearing all steps never deducts **XP**).
  - **Item Steps** are excluded from **Dashboard**'s **What I Did Today** and **Up Next Today**.
  - Deleting a parent **Scratchpad Entry**, **Task**, or **Routine** (or clearing **Scratchpad**) automatically removes all **Item Steps** attached to that item without deducting **XP**.
  - **Item Steps** persist locally across app restarts and are included in full-app **JSON Backup** and **Reset All Data**.

## 4. Overlay States
- **Loading:** Centered loading indicator while the target item's **Item Steps** load.
- **Empty:** Plain, borderless empty prompt (with **Clear** disabled and the bottom input bar ready).
- **Content:** Renders the header + **Clear** button, scrollable step list with hairline dividers and reorder arrows, and bottom multi-line input bar cleanly on `720 × 1080` without clipping.
- **Recoverable Error:** Non-blocking inline error message with retry while preserving unsaved input text and existing **Item Steps** (including if a **Log to…** save fails).
