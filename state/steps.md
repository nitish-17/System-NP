# Item Steps

## 1. Purpose
Provide a unified full-screen **Item Inspector** combining pen-and-paper **Item Steps** (for pre-visualizing ordered, checkable steps) and parent-linked **Next-Actions** (active queued items and completed execution history) on supported items across **System - NP**.

## 2. Supported Items & Entry Points
- **Initial Supported Targets (Extensible):**
  - **Inbox Entries** (via tapping the entry text, tapping its metadata pill, or long-pressing outside its timestamp/checkbox slot).
  - **Responsibilities** **Tasks** (both uncompleted and completed) and **Routines** (via tapping a row, tapping its metadata pill, or long-pressing outside its completion checkbox and `+ Today` action).
  - *(Backed by a shared target-type + item-id model so additional **Screens** and item types can opt in later.)*
- **Parent Indicator:**
  - Parent rows with `1` or more **Item Steps** or linked **Next-Actions** display a concise, tappable indicator summarizing counts and invested time (e.g., `2 steps · 1 queued · 45m done`); items with `0` steps and `0` linked **Next-Actions** show no extra indicator.

## 3. Capabilities
- **Full-Screen Item Inspector (`Steps` | `Next Actions` Tabs):**
  - Opens full-screen over the active **Screen**, displaying the parent item's title/text, optional parent summary, **`Edit`** action (for **Responsibilities** and **Inbox Entries**), **`+ Next Action`** action in the header, and a Close action (also dismissible via system Back, returning to the underlying screen's scroll position).
  - Switches cleanly between **`Steps`** (plain pen-and-paper surface matching **Inbox** — no cards, borders, or per-step background fills) and **`Next Actions`** (showing a roll-up of completed count and total logged minutes, active queued items with priority `#k` and partial minutes, and reverse-chronological completed **Next-Actions** with actual-time breakdown, estimate, date, and expandable **Success Criteria**).
  - Tapping a queued item in the **`Next Actions`** tab navigates straight to **Next-Actions · Pipeline**.
- **Top Bar Area & Clear All:**
  - Displays the step count and a **Clear** button (disabled when `0` **Item Steps** exist).
  - Tapping **Clear** opens a confirmation prompt requiring the user to type `"delete"` (trimmed, case-insensitive) before deleting all **Item Steps** for that target item.
- **Step Row Structure & Mode Toggle:**
  - Each **Item Step** renders as `<number-or-checkbox> <multi-line step text> <move-up / move-down arrows>`.
  - **Number / Checkbox Slot:** Vertically centered relative to the multi-line step text, preserving checked state across mode toggles:
    - **Number Mode (default on insert):** Displays the step's 1-based sequence number (`1.`, `2.`, `3.`, ...). Tapping the number switches that step to **Checkbox** mode.
    - **Checkbox Mode:** Displays an interactive checkbox (unchecked initially). Tapping the checkbox toggles checked/unchecked without changing text color or applying strike-through; **long-pressing** the checkbox switches that step back to its 1-based number.
    - **Routine Steps:** Checked step states inside a **Routine** remain manual (never auto-unchecked on **Routine** completion or day change).
  - **Step Text, Next-Action Creation & Move to Responsibilities:** Plain readable multi-line text; tapping the step text opens an **Edit** dialog (`Save`, `Cancel`, `Add as Next Action`, `Move`, and `Delete` for that single step; blank text rejected).
    - **Add as Next Action** opens the **Next-Action** quick-compose form pre-filled with the step text as **Action** and linked to the step's root parent item, leaving the original **Item Step** intact.
    - **Move** offers two uncompleted **Responsibilities** destinations: **Routines** and **Backlog**.
    - Selecting **Routines** opens a pre-filled **Routine** creation form (`Title` from the step text or its first non-blank line, parent item's title/text plus any extra step lines in `Notes`, and **Routine Cadence** defaulting to `Daily`).
    - Selecting **Backlog** opens a pre-filled uncompleted **Task** creation form (`Title` and `Notes` as above, with `Due Date` unset by default). Canceling discards only the draft.
    - Saving creates the uncompleted **Routine** or **Task** under standard **Responsibilities** **XP** rules (`0 XP` on save; `25 XP` on later completion, independent of the permanent `5 XP` earned on **Item Step** insert), and deletes the original **Item Step** from **Steps Overlay** without deducting its permanent `5 XP`.
  - **Reorder Arrows:** Compact Move Up / Move Down arrow controls on each step row (`1.`, `2.`, `3.` update dynamically with position).
- **Bottom Input Bar:**
  - Multi-line text input expanding up to `3` visible lines at a time (scrolling internally beyond `3` lines) paired with an **Insert** button (disabled/ignored when blank).
  - Inserts new **Item Steps** at the bottom in **Number** mode and auto-scrolls to the newly inserted step, while keeping the input field focused and the on-screen keyboard open for consecutive entries.
  - Dismissing the on-screen keyboard (including via system Back) also clears focus from the input field.
- **XP, Parent Deletion & Backup:**
  - Inserting a new **Item Step** immediately awards `5 XP` (permanent — editing, reordering, deleting a single step, or clearing all steps never deducts **XP**).
  - **Item Steps** are excluded from **Dashboard**'s **What I Did Today** and **Up Next Today**.
  - Deleting a parent **Inbox Entry**, **Task**, or **Routine** (or clearing **Inbox**) automatically removes all **Item Steps** attached to that item without deducting **XP**.
  - **Item Steps** persist locally across app restarts and are included in full-app **JSON Backup** and **Reset All Data**.

## 4. Overlay States
- **Loading:** Centered loading indicator while the target item's **Item Steps** load.
- **Empty:** Plain, borderless empty prompt (with **Clear** disabled and the bottom input bar ready).
- **Content:** Renders the header + **Clear** button, scrollable step list with hairline dividers and reorder arrows, and bottom multi-line input bar cleanly on `720 × 1080` without clipping.
- **Recoverable Error:** Non-blocking inline error message with retry while preserving unsaved input text and existing **Item Steps** (including if a **Move** save fails).
