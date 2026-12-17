# Next-Actions

## 1. Purpose
Provide a single-threaded daily execution **Next-Actions Pipeline** where concrete, time-boxed actions (`15m`, `30m`, `45m`, or `60m`) are ordered strictly by queue position (`1..N`), executed one at a time from position `#1`, recovered cleanly when time estimates overrun, and reviewed alongside a `7`-day chunked **History** and parent review logs.

## 2. Screen Placement & Structure
- **Placement:** **Pinned Screen** on the **Daily Loop** (default position `2`, immediately after **Dashboard**). On existing installs upgrading to **Next-Actions**, **Next-Actions** is placed once automatically right after **Dashboard** while preserving the relative order of all other **Pinned Screens** and respecting any subsequent user reordering or unpinning.
- **Sections (`Top Section Bar`):**
  1. **Pipeline:** Ordered active execution queue showing the priority `#1` focus item at the head and queued items `#2..#N` below, plus quick standalone **Next-Action** creation.
  2. **History:** Completed **Next-Actions** grouped reverse-chronologically by completion calendar date across an initial `7`-day window (`Today` through `6` days prior) with incremental `7`-day **Load earlier** paging.

## 3. Capabilities
- **Mandatory Next-Action Fields:**
  - **Action:** Required non-blank verb/process description (multi-line).
  - **Success Criteria:** Required non-blank completion definition (multi-line).
  - **Time Estimate:** Required single selection from fixed `15m`, `30m`, `45m`, or `60m` durations.
  - **Actual Time Taken History:** Chronological list of logged work intervals (`+15m`, `+20m`, ...), starting empty on creation.
  - **Parent (Optional):** Link to a supported parent entity (such as a **Task**, **Routine**, **Inbox Entry**, **Movement Focus**, **Hobby Focus**, or **Adventure Focus**), or standalone (`None`) when created without a parent.
- **Creation Workflows:**
  - Supports creating a **Next-Action** from a supported parent item (or from an **Item Step** inside the **Item Inspector**, linking to the step's root parent while pre-filling **Action** from the step text and leaving the source step intact) as well as standalone creation from **Next-Actions · Pipeline**.
  - On creation, defaults queue placement to the bottom of the active queue (`#N+1`), with quick choice to place at `#1` (Top) or any valid position `1..N+1`.
  - Creating a **Next-Action** immediately awards `5 XP` (permanent on insert; never deducted on edit or delete).
- **Queue Priority & Reprioritization:**
  - An active **Next-Action**'s `1`-based queue position (`#1` through `#N`) is its priority.
  - Only the head item (`#1`) can be marked completed. Queued items `#2..#N` cannot be completed directly until promoted to `#1`.
  - Any active item supports editing its fields by tapping its card (`#1` omits a separate **Edit** button), **Jump to Position** (entering a valid integer `1..N` and confirming to place it directly at that rank), **Move Up** / **Move Down** (`±1`), **Move to Top (`#1`)**, **Move to Bottom (`#N`)**, and **Delete** (with confirmation).
- **Overrun Recovery (Log Time & Requeue):**
  - When an active item (such as `#1`) exceeds its estimate or needs to pause, the user can record actual minutes worked (`1..1440`) and move it to a lower queue position (defaulting to the bottom of the queue), preserving momentum on the next item.
  - Logging partial time creates a dated time-log entry for Today and awards `1 XP` per minute logged.
- **Completing `#1`:**
  - Completing the `#1` item prompts for final minutes spent on this push (`15m`, `30m`, `45m`, `60m`, `0m` if time was already logged via partial progress, or custom positive minutes), logs any non-zero final minutes for Today (`1 XP` per minute), records Today's completion date/time, removes the item from the active queue, and advances `#2` to `#1`.
  - Completion awards no extra special bonus beyond the minutes logged (`1 XP` per minute).
- **History & Independent Parent Lifecycle:**
  - **Next-Actions · History** loads an initial `7`-day window (`Today` through `6` days prior) grouped under date headers (`Today`, `Yesterday`, `<Date>`) with **Load earlier** loading `7` additional days per tap; tapping a history row inspects its full **Success Criteria** and time-log breakdown or deletes the record.
  - **Next-Actions** operate independently from their parents: completing a **Next-Action** never automatically completes its parent, and deleting a parent (or clearing **Inbox**) preserves all linked **Next-Actions**, time logs, and **XP** using a frozen parent label snapshot.
  - Promoting an **Inbox Entry** via **Move** to **Responsibilities** automatically re-links all active and completed **Next-Actions** from that entry onto the new **Task** or **Routine**.
  - Deleting any **Next-Action** deducts the **XP** earned from its logged work minutes (`1 XP` per minute, clamped at `0` minimum), while retaining the permanent `5 XP` creation reward.
- **Dashboard Integration:**
  - Dated **Next-Action** work intervals (and zero-minute completions on Today when no work interval was logged that day) feed **Dashboard · What I Did Today** and **Activity History** under **Next-Actions**, navigating to **Next-Actions** on tap.
  - Whenever `1` or more active **Next-Actions** exist in the queue, **Dashboard · Up Next Today** shows one consolidated cue highlighting `#1` and the remaining queue count, opening **Next-Actions · Pipeline** on tap.
- **Persistence & Backup:**
  - Active and completed **Next-Actions** and their time logs persist locally across restarts and are included in full-app **JSON Backup** and **Reset All Data**.

## 4. Screen States
- **Loading:** Displays a centered loading indicator while the active queue or history window loads.
- **Empty:** Shows concise guidance and a **+ Next Action** action when the active queue is empty, or a clear `7`-day empty state (with **Load earlier** when older records exist) in **History**.
- **Content:** Renders the highlighted `#1` focus card, ordered `#2..#N` queue with quick priority controls, and `7`-day grouped **History** cleanly within `720 × 1080` without clipping.
- **Recoverable Error:** Shows a non-blocking inline error message with retry on load failure without discarding stored records, and preserves form inputs alongside an inline error message if saving fails.
