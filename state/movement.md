# Movement

## 1. Purpose
Provide a unified daily activity log on the **Daily Loop** covering cardiovascular running, bodyweight/strength training, and mobility/recovery work, alongside **Weekly Workout Rhythm** tracking (with per-section **Next-On Date** deferral), ordered **Workout Queues** for **Strength** and **Mobility**, and a lightweight distance/**RPE** trend graph.

## 2. Screen Placement & Structure
- **Placement:** **Pinned Screen** by default, replacing starter **Running Tracking** and **Workouts** while preserving the earlier saved **Bottom Bar** slot without creating duplicates (and staying unpinned if neither placeholder was pinned).
- **Sections (**Top Section Bar**):** Three inner **Sections** selectable from the **Top Section Bar**:
  1. **Running**
  2. **Strength**
  3. **Mobility**

## 3. Capabilities
- **Shared Me Context:**
  - Displays the latest **Weight Snapshot** from **Me** (`kg` and date) as read-only context when available, without requiring re-entry.
- **Running Section:**
  - **Session Logging:** Supports Add, Edit, and Delete for **Running** **Movement Sessions** consisting of:
    - **Date:** Calendar date (defaults to Today; editable).
    - **Distance:** Positive decimal in kilometers (`km`, required).
    - **Duration:** Positive whole minutes (`min`, required).
    - **RPE:** Required integer on a `1–10` scale.
    - **Notes:** Optional short text note.
  - **Weekly Zone-2 Rhythm:**
    - Counts all logged **Running** sessions in the current Monday–Sunday calendar week against a user-editable weekly target (default `3`, configurable within `1–7` runs/week) and persists the target locally.
    - Displays top-right **Next on** controls (`Tomorrow` pill and date-picker pill showing the active future `<date>` when set, with quick clear) so the user can defer the **Dashboard** cue until that date (`Today >= Next-On Date`) without affecting or disabling **Running** session logging.
  - **Trend Graph:**
    - Displays a compact dual-series line trend graph comparing `distance` (`km`) and `RPE` (`1–10`) chronologically across up to the `12` most recent logged **Running** sessions (shown once `2` or more runs exist).
  - **History:** Displays a scrollable reverse-chronological session history (newest date first, tie-broken by most recently created or updated record).
- **Strength Section:**
  - **Weekly Strength Rhythm:**
    - Counts all logged **Strength** sessions in the current Monday–Sunday calendar week (`X/n sessions this week`) against a user-editable weekly target (default `0`, configurable within `0–7` sessions/week; `0` disables **Dashboard** cues) and persists locally.
    - Displays the same top-right **Next on** controls (`Tomorrow` pill and date-picker pill with quick clear) to hide the **Strength** portion of the **Dashboard** cue until `Today >= Next-On Date` without affecting session logging.
  - **Ordered Workout Queue:**
    - Supports manually added upcoming **Strength** workouts, each consisting of a required **Routine / Focus** title and optional **Notes**.
    - Highlights the **Current Workout** (first pending workout in queue order) with a one-tap **Complete & Advance** action that marks it completed, advances the queue, and automatically logs a **Strength** **Movement Session** for Today (`80 XP`).
    - Supports Add, Edit, Move Up / Move Down reordering, and Delete on pending workouts.
    - Keeps completed workouts in a compact collapsible **Completed** history supporting **Reopen** (moves back to the active queue without modifying logged sessions or **XP**) and **Delete**.
  - **Session Logging:** Supports standalone Add, Edit, and Delete (alongside entries created via **Complete & Advance**) for **Strength** **Movement Sessions** consisting of:
    - **Date:** Calendar date (defaults to Today; editable).
    - **Routine / Focus Label:** Required non-blank label (e.g., *Push*, *Pull*, *Full Body*).
    - **Exercises / Sets Notes:** Optional summary or notes.
    - **RPE:** Optional integer on a `1–10` scale.
  - **History:** Displays a scrollable reverse-chronological session history.
- **Mobility Section:**
  - **Weekly Mobility Rhythm:**
    - Counts all logged **Mobility** sessions in the current Monday–Sunday calendar week (`X/n sessions this week`) against a user-editable weekly target (default `0`, configurable within `0–7` sessions/week; `0` disables **Dashboard** cues) and persists locally.
    - Displays the same top-right **Next on** controls (`Tomorrow` pill and date-picker pill with quick clear) to hide the **Mobility** portion of the **Dashboard** cue until `Today >= Next-On Date` without affecting session logging.
  - **Ordered Workout Queue:**
    - Supports manually added upcoming **Mobility** workouts, each consisting of a required **Activity Type** title (supporting quick presets **Yoga**, **Tai Chi**, **Morning Park**, **Walk** or custom text) and optional **Notes**.
    - Highlights the **Current Workout** (first pending workout in queue order) with a one-tap **Complete & Advance** action that marks it completed, advances the queue, and automatically logs a **Mobility** **Movement Session** for Today (`50 XP`).
    - Supports Add, Edit, Move Up / Move Down reordering, and Delete on pending workouts.
    - Keeps completed workouts in a compact collapsible **Completed** history supporting **Reopen** (moves back to the active queue without modifying logged sessions or **XP**) and **Delete**.
  - **Session Logging:** Supports standalone Add, Edit, and Delete (alongside entries created via **Complete & Advance**) for **Mobility** **Movement Sessions** consisting of:
    - **Date:** Calendar date (defaults to Today; editable).
    - **Activity Type:** Required non-blank label with quick presets (**Yoga**, **Tai Chi**, **Morning Park**, **Walk**) plus custom text entry.
    - **Duration:** Optional positive whole minutes (`min`).
    - **Notes:** Optional short text note.
  - **History:** Displays a scrollable reverse-chronological session history.
- **Persistence & Backup:**
  - Weekly rhythm targets, **Next-On Dates**, and **Workout Queue** items (pending and completed) persist locally across restarts and are included in full-app **JSON Backup** and **Reset All Data**.

## 4. Screen States
- **Loading:** Displays a centered loading indicator while **Movement Sessions**, weekly rhythm settings, **Workout Queues**, and shared **Me** weight context load.
- **Empty:** Each **Section** (**Running**, **Strength**, **Mobility**) displays its weekly rhythm card and **Workout Queue** (on **Strength** and **Mobility**) alongside a clear section-specific empty session prompt with a direct action to log its first **Movement Session** (while keeping the **Top Section Bar** accessible).
- **Content:** Renders the active **Section** cleanly on `720 × 1080` without clipping, including read-only latest weight context when available, weekly rhythm card with **Next on** pills, **Workout Queue** (on **Strength** and **Mobility**) / trend graph (on **Running**), and scrollable session history.
- **Recoverable Error:** If loading, saving, reordering, or deleting fails, shows a concise non-blocking inline error message with retry while preserving valid in-progress form entries.
