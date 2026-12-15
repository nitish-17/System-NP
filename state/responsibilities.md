# Responsibilities

## 1. Purpose
Manage one-off **Tasks** and recurring **Routines** across daily work, home chores, errands, and recovery rhythms so the user can focus clearly on what is due Today, filter by **Time Block** or **Energy Level**, and reflect completed actions on **Dashboard**.

## 2. Screen Placement & Structure
- **Placement:** **Pinned Screen** (default `Screen 2`) in the **Bottom Bar**, replacing the starter **Responsibilities** placeholder while preserving its saved pin state and **Bottom Bar** order.
- **Sections (`Top Section Bar`):**
  1. **Today:** Active daily execution queue combining uncompleted **Tasks** due Today (or overdue) and recurring **Routines** due Today, filterable by **Time Block** or **Energy Level**, alongside Today's completed items.
  2. **Routines:** Manage reusable recurring **Routines** with configurable **Routine Cadence**, context tags, and one-tap completion for Today.
  3. **Backlog:** Manage all uncompleted non-recurring **Tasks** (scheduled later or unscheduled), with one-tap scheduling to Today or direct completion, plus a collapsible completed-task history.

## 3. Capabilities
- **One-Off Tasks:**
  - Captures required `Title` (non-blank), optional `Due Date` (defaults to Today when added from **Today**, or unset when added from **Backlog**), `Category` (`Work`, `Home`, `Errands`, `Other`), **Time Block** (`Anytime`, `Morning`, `Afternoon`, `Evening`, `Night`), **Energy Level** (`Any`, `Low`, `Medium`, `High`), and optional `Notes`.
  - Supports Add, Edit, Schedule for Today, Complete, Undo / Reopen, and Delete (with confirmation), as well as pre-filled creation via **Log to…** from **Scratchpad** (including copying attached **Item Steps**) and **Steps Overlay**.
  - Completing a **Task** records Today's completion date, awards `25 XP`, and displays a reward notification.
  - Undoing / reopening a completed **Task** or deleting a completed **Task** clears that completion and deducts its `25 XP`. Editing an existing **Task** never double-counts **XP**.
- **Recurring Routines:**
  - Captures required `Title` (non-blank), **Routine Cadence** (`Daily`, `Specific Weekdays`, or `Every N Days` with `N >= 2`), `Category` (`Work`, `Home`, `Errands`, `Recovery`), **Time Block** (`Anytime`, `Morning`, `Afternoon`, `Evening`, `Night`), **Energy Level** (`Any`, `Low`, `Medium`, `High`), and optional `Notes`.
  - Due calculation rules:
    - **Daily:** Due every calendar day.
    - **Specific Weekdays:** Due when Today's weekday matches any selected day (`Mon–Sun`).
    - **Every N Days:** Due immediately when never completed, or once at least `N` calendar days have elapsed since its latest completion.
  - Completing a **Routine** creates at most one completion record for Today's calendar date (preventing duplicate completion or **XP** farming within the same day) and awards `25 XP`.
  - Undoing Today's completion removes Today's completion record and deducts its `25 XP`. Deleting a **Routine** removes its completions and deducts their associated **XP**.
- **Context Filtering in Today:**
  - Compact filter controls in **Today** let the user narrow Today's active items by **Time Block** or **Energy Level** (defaulting to `All`).
- **Dashboard Integration:**
  - Today's completed **Tasks** and **Routine** completions feed **Dashboard · What I Did Today** (`25 XP` each) with direct navigation to **Responsibilities**.
  - Whenever Today still has at least one uncompleted due **Task** or due **Routine**, **Dashboard · Up Next Today** shows **one consolidated cue** summarizing how many items remain today and opens **Responsibilities · Today** on tap.
- **Item Steps Visualization:**
  - Long-pressing any **Task** (uncompleted or completed) or **Routine** row (outside its completion checkbox and `+ Today` pill) opens its full-screen **Steps Overlay**.
  - Rows with `1` or more **Item Steps** display a subtle `N steps` pill; deleting a **Task** or **Routine** automatically removes its attached **Item Steps**.
- **Boundary with Finances:**
  - Recurring monetary bills and subscriptions belong in **Finances** rather than **Responsibilities**.

## 4. Screen States
- **Loading:** Displays a centered loading indicator while **Tasks**, **Routines**, and completions load.
- **Empty:** Shows concise guidance and add actions when **Routines** or **Backlog** has no items, or a calm all-clear message in **Today** when no due items remain.
- **Content:** Renders section lists, compact filters, and quick actions cleanly within `720 × 1080` without clipping.
- **Recoverable Error:** Shows a concise non-blocking inline error message with retry on load failure without discarding stored data, and preserves dialog inputs alongside an inline error message if saving fails.
