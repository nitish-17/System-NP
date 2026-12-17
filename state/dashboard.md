# Dashboard

## 1. Purpose
Serve as the home overview (**Screen 1**) of **System - NP**, uniting overall progression (**Level** and **XP**), a read-only chronological summary of **What I Did Today**, a full-screen **Activity History** overlay for reviewing past days, and lightweight **Up Next Today** cues that jump directly into the right **Screen** to act—keeping **Dashboard** fast and clutter-free with no inline logging forms.

## 2. Screen Placement & Structure
- **Placement:** **Pinned Screen** and default **Screen 1** in the **Bottom Bar**. On existing installs upgrading to **Dashboard**, **Dashboard** is promoted once automatically to position 1 while preserving the relative order of all other **Pinned Screens** (subsequent user reordering or unpinning is respected).
- **Sections:** Single continuous view with no **Top Section Bar**.

## 3. Capabilities
- **Life Bar (Time Left):**
  - Displayed directly above the **Level** / **XP** progress card using a compact card layout without extra clutter.
  - Shown **only** when both **Date of Birth** and **Life Expectancy** are populated in **Settings · Profile** (and **Date of Birth** is on or before Today); omitted completely otherwise.
  - Computes total expected weeks from **Date of Birth** to `Date of Birth + Life Expectancy` years and elapsed weeks up to Today (clamped to `[0, total]` so remaining weeks never drop below `0`).
  - Header displays `Life Progress` alongside a compact pill showing elapsed life percentage and configured **Life Expectancy** (e.g., `37.5% · 80 yrs`), followed by a prominent remaining-weeks readout (`<remaining> weeks left`) paired with `<elapsed> / <total> wks`, and a horizontal life-weeks progress bar with a crisp current-position marker.
  - Separated cleanly below the life bar within the same card, displays the current weekday name (e.g., `Thursday`) alongside `Day <N> of 7`, followed by `7` equal-width day segments (`Monday` through `Sunday`) with aligned single-letter day labels (`M` through `S`) underneath: completed days earlier in the week use a muted theme accent fill, Today uses a vivid theme accent fill with an emphasized day label, and remaining days through `Sunday` use a neutral muted track (adapting to **Light** and **Dark** **Theme Mode**), updating automatically when midnight passes.
- **Single Overall Level & XP Progress:**
  - Uses a fixed `1000 XP` per **Level** indefinitely (`Level 1 = 0–999 XP`, `Level 2 = 1000–1999 XP`, and so on).
  - Displays current **Level**, total **XP**, and progress within the current `1000 XP` tier (e.g., `350 / 1000 XP to Level 2`).
  - Supports manual **Level** reset via **Settings** (setting total **XP** to `(Level - 1) × 1000 XP` without altering logged records).
- **Activity XP Rules:**
  - Awards **XP** immediately when creating a new record across active **Screens**:
    - **Running** session: `100 XP`
    - **Meal Entry**: `25 XP`
    - **Journal Entry**: `25 XP`
    - **Writing Piece**: `50 XP`
    - **Task** completion or daily **Routine** completion: `25 XP`
    - **Balance Snapshot** or **Bill Payment**: `25 XP`
    - **Catch-Up Log**: `25 XP`
    - **Inbox Entry**: `5 XP` *(permanent on insert; not deducted when edited, deleted, or cleared)*
    - **Item Step**: `5 XP` *(permanent on insert; not deducted when edited, reordered, deleted, or cleared)*
    - **Next-Action**: `5 XP` *(permanent on creation)* plus `1 XP` per logged work minute *(awarded on partial progress or completion; work-minute XP is deducted on **Next-Action** delete, while completion awards no extra bonus beyond logged minutes)*
    - *(**Personal Principles** remain timeless reference items at `0 XP`.)*
  - Editing an existing record never double-counts **XP**.
  - Deleting a record deducts its earned **XP** (clamped at `0` minimum, except **Inbox Entries**, **Item Steps**, and **Next-Action** insert rewards which are never deducted), while maintaining fast summary reads even as long-term history grows across years.
- **Immediate Reward Feedback:**
  - Creating a new eligible record (or logging **Next-Action** work minutes, or completing a **Task** / daily **Routine**) on **Food**, **Movement**, **Next-Actions**, **Responsibilities**, **Mind & Journal**, **Inbox**, **Item Steps**, **Hobbies**, **Finances**, **Growth**, or **People** displays a brief notification banner anchored at the top center of the active screen area below the top header / **Top Section Bar** (`+<N> XP · LEVELED UP!!`, or `+<N> XP · LEVEL <L>!` when crossing a `1000 XP` boundary), keeping bottom controls unobstructed.
  - Styled distinctly (without altering other banners or alerts) as a compact, centered floating glassmorphic pill derived from the app's blue accent palette, displaying the unchanged text on a translucent multi-tone blue glass surface with a top-edge specular highlight, a crisp luminous blue border, and a soft ambient blue outer glow across both **Light** and **Dark** **Theme Mode**.
  - The banner displays without a separate dismiss button; tapping anywhere on the banner dismisses it.
  - Timing and transitions: fades in with a subtle downward glide and gentle scale over `0.25s`, remains visible for `2s`, and fades out over `0.25s` (tapping early to dismiss also triggers the `0.25s` fade-out transition).
- **What I Did Today:**
  - Read-only chronological feed aggregating today's logged records across **Food**, **Movement** (**Running** sessions), **Next-Actions** (work intervals logged Today and zero-minute completions on Today), **Responsibilities** (**Tasks** and **Routines** completed Today), **Mind & Journal** (**Journal Entries** and **Writing Pieces** dated Today), **Finances** (**Balance Snapshots** and **Bill Payments** dated Today), and **People** (**Catch-Up Logs** dated Today). *(Temporary **Inbox Entries** and **Item Steps** are intentionally excluded.)*
  - Automatically refreshes to the new calendar day whenever midnight passes while the app remains open.
  - Each row shows time (when available), domain tag, a concise 1-line summary, and **XP** earned.
  - Tapping any item navigates directly to its source **Screen**.
  - Displays a **History** trigger in its header to open **Activity History**.
- **Activity History (Full-Screen Overlay):**
  - Opens full-screen over **Dashboard** (dismissible via a Close action or system Back, returning directly to **Dashboard** without altering the **Bottom Bar** or adding a **Top Section Bar**).
  - Displays horizontally scrollable domain filter chips (**All** by default, plus **Food**, **Movement**, **Next-Actions**, **Responsibilities**, **Mind & Journal**, **Finances**, and **People**) without top date-window pills.
  - Loads an initial `7`-day window (`Today` through `6` days prior) grouped reverse-chronologically under calendar date headers (`Today`, `Yesterday`, `<Date>`), showing rows in the same format as **What I Did Today** and navigating directly to the item's source **Screen** (and **Section**) on tap while closing the overlay.
  - Displays a **Load earlier** action at the bottom whenever records exist prior to the currently loaded window, extending lookback by `7` additional days per tap so initial opens stay fast across years of history.
- **Up Next Today:**
  - Lightweight read-only daily cues pointing to actionable items without inline logging forms:
    - **Next-Actions:** Single consolidated cue whenever `1` or more active **Next-Actions** exist in the queue, showing priority `#1` and queue count and opening **Next-Actions · Pipeline** on tap.
    - **Movement:** Single consolidated cue covering active **Movement** **Sections** (**Running**, **Strength**, **Mobility**) whenever `1` or more sections have a weekly target greater than `0`, are below their Monday–Sunday weekly target, have zero qualifying activity Today (`0` logged runs for **Running**, or `0` completed **Movement Focus** **Next-Actions** Today for **Strength** / **Mobility**), and are not suppressed by a future **Next-On Date** (`Today < Next-On Date`); tapping opens the first eligible **Section**.
    - **Responsibilities:** Single consolidated prompt showing remaining uncompleted due **Tasks** and **Routines** for Today (cleared automatically once Today is done).
    - **Finances:** Consolidated cue when one or more active **Recurring Bills** with a due day are unpaid this cycle and due within `3` days (or overdue in the current cycle).
    - **Growth:** One consolidated scheduled-day cue listing all adventures whose **Adventure Practice Schedule** includes Today and have zero completed **Adventure Focus** **Next-Actions** Today (displaying only the due adventure name(s), e.g., `App Dev`, updated as each due adventure completes a focus **Next-Action** Today, cleared once none remain due Today, and opening **Growth** on the first due adventure on tap).
    - **People:** Consolidated cue when an **Occasion** falls within `7` days or one or more **People** have an overdue **Catch-Up Cadence**.
    - **Food:** Time-windowed prompt for Today's active **Meal Slot** (`< 11:00` **Breakfast**, `11:00–15:59` **Lunch**, `16:00–19:59` **Dinner**, `20:00+` **Snack**) when that **Meal Slot** has zero **Meal Entries** logged Today (cleared once an entry is logged for that slot Today, without prompting for earlier passed windows).
    - **Mind & Journal:** Gentle prompt when zero **Journal Entries** have been logged today.
    - **Hobbies:** One consolidated scheduled-day cue listing all hobbies whose **Hobby Practice Schedule** includes Today and have zero completed **Hobby Focus** **Next-Actions** Today (displaying only the due hobby name(s), e.g., `Music` or `Music, Art`, updated as each due hobby completes a focus **Next-Action** Today, cleared once none remain due Today, and opening **Hobbies** on the first due hobby on tap).
  - Tapping a cue navigates directly to the target **Screen**.

## 4. Screen States
- **Loading:** Displays a centered loading indicator while overall **Level** / **XP**, today's feed, and daily cues load.
- **Empty:** When zero activities are logged today, displays the **Life Bar** (when configured in **Settings**), the **Level** / **XP** card, any active **Up Next Today** cues, and a concise prompt inviting the user to log today's first activity from any **Screen** in the **Bottom Bar** or **Up Next Today**.
- **Content:** Displays the **Life Bar** (when configured in **Settings**), the overall **Level** / **XP** card, **Up Next Today** cues (when any apply), and **What I Did Today** feed cleanly within `720 × 1080` without clipping.
- **Recoverable Error:** If loading fails, shows a concise non-blocking inline error message with retry without discarding stored records.
- **Activity History Overlay States:**
  - **Loading:** Centered loading indicator while the initial `7`-day window loads.
  - **Empty:** When zero entries match the loaded window and active domain filter, shows a concise empty prompt while keeping the domain filter chips and **Load earlier** (when earlier records exist) accessible.
  - **Content:** Renders the overlay header + Close action, domain filter chips, reverse-chronological date groups with activity rows, and bottom **Load earlier** (when earlier records exist) cleanly on `720 × 1080` without clipping.
  - **Recoverable Error:** Non-blocking inline error message with retry without discarding already-loaded history entries.
