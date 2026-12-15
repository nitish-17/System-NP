# Dashboard

## 1. Purpose
Serve as the home overview (**Screen 1**) of **System - NP**, uniting overall progression (**Level** and **XP**), a read-only chronological summary of **What I Did Today**, a full-screen **Activity History** overlay for reviewing past days, and lightweight **Up Next Today** cues that jump directly into the right **Screen** to act—keeping **Dashboard** fast and clutter-free with no inline logging forms.

## 2. Screen Placement & Structure
- **Placement:** **Pinned Screen** and default **Screen 1** in the **Bottom Bar**. On existing installs upgrading to **Dashboard**, **Dashboard** is promoted once automatically to position 1 while preserving the relative order of all other **Pinned Screens** (subsequent user reordering or unpinning is respected).
- **Sections:** Single continuous view with no **Top Section Bar**.

## 3. Capabilities
- **Life Bar (Time Left):**
  - Displayed directly above the **Level** / **XP** progress card using the same compact card and horizontal progress bar layout without extra clutter.
  - Shown **only** when both **Date of Birth** and **Life Expectancy** are populated in **Me** (and **Date of Birth** is on or before Today); omitted completely otherwise.
  - Computes total expected weeks from **Date of Birth** to `Date of Birth + Life Expectancy` years and elapsed weeks up to Today (clamped to `[0, total]` so remaining weeks never drop below `0`), displaying `TIME LEFT: - <weeks> weeks` alongside elapsed vs. total weeks progress.
  - Directly below the **Life Progress** heading, displays `7` equal-width dashes (`Monday` through `Sunday`) spanning the same width and bar thickness as the weeks bar: days from `Monday` through Today (elapsed + active day of the current week) use the theme accent blue, while remaining days through `Sunday` use muted grey (adapting to **Light** and **Dark** **Theme Mode**), updating automatically when midnight passes.
- **Single Overall Level & XP Progress:**
  - Uses a fixed `1000 XP` per **Level** indefinitely (`Level 1 = 0–999 XP`, `Level 2 = 1000–1999 XP`, and so on).
  - Displays current **Level**, total **XP**, and progress within the current `1000 XP` tier (e.g., `350 / 1000 XP to Level 2`).
  - Supports manual **Level** reset via **Settings** (setting total **XP** to `(Level - 1) × 1000 XP` without altering logged records).
- **Activity XP Rules:**
  - Awards **XP** immediately when creating a new record across active **Screens**:
    - **Running** session: `100 XP`
    - **Strength** session: `80 XP`
    - **Mobility** session: `50 XP`
    - **Meal Entry**: `25 XP`
    - **Weight Snapshot** or **Eyesight Snapshot**: `25 XP`
    - **Journal Entry**: `25 XP`
    - **Writing Piece**: `50 XP`
    - **Practice Session**: `50 XP`
    - **Task** completion or daily **Routine** completion: `25 XP`
    - **Balance Snapshot** or **Bill Payment**: `25 XP`
    - **Study Session**, **Venture Update**, or completed **Cert / Talk**: `50 XP`
    - **Catch-Up Log**: `25 XP`
    - **Scratchpad Entry**: `5 XP` *(permanent on insert; not deducted when edited, deleted, or cleared)*
    - **Item Step**: `5 XP` *(permanent on insert; not deducted when edited, reordered, deleted, or cleared)*
    - *(**Personal Principles** remain timeless reference items at `0 XP`.)*
  - Editing an existing record never double-counts **XP**.
  - Deleting a record deducts its earned **XP** (clamped at `0` minimum, except **Scratchpad Entries** and **Item Steps** which are never deducted), while maintaining fast summary reads even as long-term history grows across years.
- **Immediate Reward Feedback:**
  - Creating a new eligible record (or completing a **Task** / daily **Routine** / **Cert / Talk**) on **Me**, **Food**, **Movement**, **Responsibilities**, **Mind & Journal**, **Scratchpad**, **Item Steps**, **Hobbies**, **Finances**, **Growth**, or **People** displays a brief dismissible notification anchored at the top of the active screen area below the top header / **Top Section Bar** (`+<N> XP`, or `+<N> XP · Leveled Up! Level <L>` when crossing a `1000 XP` boundary), keeping bottom controls unobstructed.
- **What I Did Today:**
  - Read-only chronological feed aggregating today's logged records across **Food**, **Movement**, **Responsibilities** (**Tasks** and **Routines** completed Today), **Me** (**Weight Snapshots** and **Eyesight Snapshots** dated Today), **Mind & Journal** (**Journal Entries** and **Writing Pieces** dated Today), **Hobbies** (**Practice Sessions** dated Today), **Finances** (**Balance Snapshots** and **Bill Payments** dated Today), **Growth** (**Study Sessions**, **Venture Updates**, and **Certs & Talks** completed Today), and **People** (**Catch-Up Logs** dated Today). *(Temporary **Scratchpad Entries** and **Item Steps** are intentionally excluded.)*
  - Automatically refreshes to the new calendar day whenever midnight passes while the app remains open.
  - Each row shows time (when available), domain tag, a concise 1-line summary, and **XP** earned.
  - Tapping any item navigates directly to its source **Screen**.
  - Displays a **History** trigger in its header to open **Activity History**.
- **Activity History (Full-Screen Overlay):**
  - Opens full-screen over **Dashboard** (dismissible via a Close action or system Back, returning directly to **Dashboard** without altering the **Bottom Bar** or adding a **Top Section Bar**).
  - Displays horizontally scrollable domain filter chips (**All** by default, plus **Food**, **Movement**, **Responsibilities**, **Mind & Journal**, **Hobbies**, **Me**, **Finances**, **Growth**, and **People**) without top date-window pills.
  - Loads an initial `7`-day window (`Today` through `6` days prior) grouped reverse-chronologically under calendar date headers (`Today`, `Yesterday`, `<Date>`), showing rows in the same format as **What I Did Today** and navigating directly to the item's source **Screen** (and **Section**) on tap while closing the overlay.
  - Displays a **Load earlier** action at the bottom whenever records exist prior to the currently loaded window, extending lookback by `7` additional days per tap so initial opens stay fast across years of history.
- **Up Next Today:**
  - Lightweight read-only daily cues pointing to actionable items without inline logging forms:
    - **Movement:** Single consolidated cue covering active **Movement** **Sections** (**Running**, **Strength**, **Mobility**) whenever `1` or more sections have a weekly target greater than `0`, are below their Monday–Sunday weekly target, have zero sessions logged for that section Today, and are not suppressed by a future **Next-On Date** (`Today < Next-On Date`); tapping opens the first eligible **Section**.
    - **Responsibilities:** Single consolidated prompt showing remaining uncompleted due **Tasks** and **Routines** for Today (cleared automatically once Today is done).
    - **Finances:** Consolidated cue when one or more active **Recurring Bills** with a due day are unpaid this cycle and due within `3` days (or overdue in the current cycle).
    - **Growth:** Consolidated cue when active Growth work exists (upcoming **Cert / Talk** within `7` days, `Active` **Venture**, or `In Progress` **Learning Topic**) and zero **Growth** activity is logged Today.
    - **People:** Consolidated cue when an **Occasion** falls within `7` days or one or more **People** have an overdue **Catch-Up Cadence**.
    - **Food:** Time-windowed prompt for Today's active **Meal Slot** (`< 11:00` **Breakfast**, `11:00–15:59` **Lunch**, `16:00–19:59` **Dinner**, `20:00+` **Snack**) when that **Meal Slot** has zero **Meal Entries** logged Today (cleared once an entry is logged for that slot Today, without prompting for earlier passed windows).
    - **Mind & Journal:** Gentle prompt when zero **Journal Entries** have been logged today.
    - **Hobbies:** One consolidated scheduled-day cue listing all hobbies whose **Hobby Practice Schedule** includes Today and have zero **Practice Sessions** logged for that hobby Today (updated as each due hobby logs Today, cleared once none remain due Today, and opening **Hobbies** on the first due hobby on tap).
    - **Me:** Gentle prompt when no **Weight Snapshot** has been logged yet.
  - Tapping a cue navigates directly to the target **Screen**.

## 4. Screen States
- **Loading:** Displays a centered loading indicator while overall **Level** / **XP**, today's feed, and daily cues load.
- **Empty:** When zero activities are logged today, displays the **Life Bar** (when configured in **Me**), the **Level** / **XP** card, any active **Up Next Today** cues, and a concise prompt inviting the user to log today's first activity from any **Screen** in the **Bottom Bar** or **Up Next Today**.
- **Content:** Displays the **Life Bar** (when configured in **Me**), the overall **Level** / **XP** card, **Up Next Today** cues (when any apply), and **What I Did Today** feed cleanly within `720 × 1080` without clipping.
- **Recoverable Error:** If loading fails, shows a concise non-blocking inline error message with retry without discarding stored records.
- **Activity History Overlay States:**
  - **Loading:** Centered loading indicator while the initial `7`-day window loads.
  - **Empty:** When zero entries match the loaded window and active domain filter, shows a concise empty prompt while keeping the domain filter chips and **Load earlier** (when earlier records exist) accessible.
  - **Content:** Renders the overlay header + Close action, domain filter chips, reverse-chronological date groups with activity rows, and bottom **Load earlier** (when earlier records exist) cleanly on `720 × 1080` without clipping.
  - **Recoverable Error:** Non-blocking inline error message with retry without discarding already-loaded history entries.
