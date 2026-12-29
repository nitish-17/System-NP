# Next-Actions

## 1. Purpose
Provide a single-threaded daily execution **Next-Actions Pipeline** where concrete, time-boxed actions (`15m`, `30m`, `45m`, or `60m`) are ordered strictly by queue position (`1..N`), executed one at a time from position `#1`, recovered cleanly when time estimates overrun, and reviewed alongside a progressive completion **History** (`Today` first, then `7`-day chunks) and parent review logs.

## 2. Screen Placement & Structure
- **Placement:** **Pinned Screen** on the **Daily Loop** (default **Screen 1**).
- **Sections (`Top Section Bar`):**
  1. **Pipeline:** Ordered active execution queue (`#1..#N`) rendered as a single unified vertical stack of full-width interlocking upward-pointing chevron (`^`) conveyor-belt cards (each card's top and bottom edges peaking upward at the center, with zero gap between segments, a single shared boundary edge between adjacent cards, and alternating yellow (`#DB9901`) and grey (`#716562`) fills with high-contrast dark/light ink), displaying the position badge, duration/logged-time pill, **Success Criteria**, and optional **Notes**—without an extra `Logged:` text line or inline **Complete** / **Log & Requeue** buttons on `#1`—paired with a compact Today/queue summary and quick standalone **Next-Action** creation.
  2. **History:** Completed **Next-Actions** grouped reverse-chronologically by completion calendar date, showing **Today only** by default and expanding progressively via a bottom action button first to the **last 7 days** (`Today` through `6` days prior) and then **7 more days** per tap.

## 3. Capabilities
- **Next-Action Fields:**
  - **Action:** Required non-blank verb/process description (multi-line).
  - **Success Criteria:** Required non-blank completion definition (multi-line).
  - **Notes:** Optional multi-line notes.
  - **Time Estimate:** Required single selection from fixed `15m`, `30m`, `45m`, or `60m` durations.
  - **Actual Time Taken History:** Chronological list of logged work intervals (`+15m`, `+20m`, ...), starting empty on creation.
  - **Parent (Optional):** Link to a **Sub-Tab**, or standalone (`None`) when created without a parent.
- **Creation Workflows:**
  - Supports creating a **Next-Action** from a **Sub-Tab** as well as standalone creation from **Next-Actions · Pipeline**.
  - On creation, defaults queue placement to the bottom of the active queue (`#N+1`), with quick choice to place at `#1` (Top) or any valid position `1..N+1`.
  - Creating a **Next-Action** immediately awards `5 XP` (permanent on insert; never deducted on edit or delete).
- **Queue Priority & Reprioritization:**
  - An active **Next-Action**'s `1`-based queue position (`#1` through `#N`) is its priority.
  - Only the head item (`#1`) can be marked completed or paused/skipped (via **Complete** or **Log** in `#1`'s unified popup). Queued items `#2..#N` cannot be completed directly until promoted to `#1`.
  - **Single Card Tap & Unified Popup:** Every active card (`#1..#N`) has a single tap target (with no separate tap target on the position number badge). Arrow buttons (`↑`/`↓`) and inline card action buttons are omitted:
    - Tapping `#1` opens a single unified **`#1` Next-Action** popup with an in-place **Complete | Log | Edit** mode switcher (defaulting to **Complete**), with zero secondary dialog hops and zero repeated editable fields:
      - **Complete:** Shows a concise read-only action summary (**Action**, **Success Criteria**, optional **Notes**, **Parent**, and already-logged time) alongside final push duration (`15m`, `30m`, `45m`, `60m`, `0m` if already logged, or custom minutes) and **Mark Done**.
      - **Log:** Shows the same concise action summary alongside minutes worked (`15m`, `30m`, `45m`, `60m`, `0m (skip)`, or `0–1440` custom minutes) and target queue position (when `2+` items are queued) with **Log & Move** (`Log Time` when only `1` item is queued; or **Move** / **Done** when `0m` is chosen).
      - **Edit:** Shows **Parent**, editable **Action**, **Success Criteria**, **Notes**, **Time Estimate**, **Queue Position** (`1..N` plus **First (`1`)** / **Last (`N`)** shortcuts when `2+` items are queued), and **Delete** (with confirmation), carrying any in-popup text edits into **Complete** or **Log** seamlessly.
    - Tapping `#2..#N` opens **Edit Action** directly (no mode switcher or **Complete** / **Log** controls).
- **Overrun & Blocker Recovery (Log):**
  - When `#1` exceeds its estimate, needs to pause, or hits a blocker (`0m (skip)`), the user logs minutes (`0–1440`) and moves it to a lower queue position (defaulting to the bottom of the queue when `2+` items are queued), saving any in-popup edits to **Action**, **Success Criteria**, or **Notes** at the same time while advancing `#2` to `#1`.
  - Non-zero minutes (`1+`) create a dated time-log entry for Today and award `1 XP` per minute logged; `0m` moves `#1` and saves edits without creating a time-log entry or awarding **XP**.
- **Completing `#1`:**
  - Prompts for final minutes spent on this push (`15m`, `30m`, `45m`, `60m`, `0m` if time was already logged via partial progress, or custom positive minutes), saves any in-popup edits to **Action**, **Success Criteria**, and **Notes**, logs any non-zero final minutes for Today (`1 XP` per minute), records Today's completion date/time, removes the item from the active queue, and advances `#2` to `#1`.
  - Completion awards no extra special bonus beyond the minutes logged (`1 XP` per minute).
- **History & Independent Parent Lifecycle:**
  - **Next-Actions · History** loads **Today only** (`Today` through `Today`) by default grouped under the `Today` date header. Whenever completed records exist prior to the currently loaded window, displays a bottom action button: **"Show last 7 days"** on the initial Today-only view (expanding to `Today` through `6` days prior) and **"Load 7 more days"** thereafter (extending lookback by `7` additional days per tap). Each completed row displays non-blank **Notes** directly without tapping, and tapping a history row opens the shared **Completed Action** detail dialog displaying **Action** (read-only), **Success Criteria** (read-only), editable optional **Notes** (saving edits directly), and time-log breakdown, or allows deleting the record (also shared when tapping completed **Next-Actions** in **Focus Screens**).
  - **Clear Full History:** A fixed muted-grey trash icon at the far right of the **Next-Actions** **Top Section Bar** (**Pipeline** | **History**) opens a confirmation dialog requiring the user to type `"clear full history"` (trimmed, case-insensitive) to permanently delete all completed **Next-Actions** and their history logs while preserving active queued **Next-Actions**, custom **Screens**, and earned **XP**.
  - **Next-Actions** operate independently from their parents: deleting a parent **Focus Screen**, **Section**, or **Focus Sub-Tab** preserves all linked **Next-Actions**, time logs, and **XP** using a frozen parent label snapshot.
  - Deleting any **Next-Action** removes the action and its time logs while keeping all earned **XP** intact (confirmation warns only about removing the record).
- **XP & Persistence:**
  - Creating a **Next-Action** awards `5 XP` (permanent) and logging work minutes awards `1 XP` per minute with immediate reward feedback on **Dashboard** and active **Screens**.
  - Active and completed **Next-Actions** and their time logs persist locally across restarts and are included in full-app **JSON Backup** and **Reset All Data**.

## 4. Screen States
- **Loading:** Displays a centered loading indicator while the active queue or history window loads.
- **Empty:** Shows concise guidance and a **+ Next Action** action when the active queue is empty, or a clear empty state for the loaded window (showing the **"Show last 7 days"** / **"Load 7 more days"** action when earlier records exist) in **History**.
- **Content:** Renders the unified `#1..#N` conveyor-belt queue (with single-tap all-in-one editing/reordering/execution) and progressive grouped **History** cleanly within `720 × 1080` without clipping.
- **Recoverable Error:** Shows a non-blocking inline error message with retry on load failure without discarding stored records, and preserves form inputs alongside an inline error message if saving fails.
