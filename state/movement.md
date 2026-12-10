# Movement

## 1. Purpose
Provide a unified daily activity log on the **Daily Loop** covering cardiovascular running, bodyweight/strength training, and mobility/recovery work, alongside **Weekly Zone-2 Rhythm** tracking and a lightweight distance/**RPE** trend graph.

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
  - **Trend Graph:**
    - Displays a compact dual-series line trend graph comparing `distance` (`km`) and `RPE` (`1–10`) chronologically across up to the `12` most recent logged **Running** sessions (shown once `2` or more runs exist).
  - **History:** Displays a scrollable reverse-chronological session history (newest date first, tie-broken by most recently created or updated record).
- **Strength Section:**
  - **Session Logging:** Supports Add, Edit, and Delete for **Strength** **Movement Sessions** consisting of:
    - **Date:** Calendar date (defaults to Today; editable).
    - **Routine / Focus Label:** Required non-blank label (e.g., *Push*, *Pull*, *Full Body*).
    - **Exercises / Sets Notes:** Optional summary or notes.
    - **RPE:** Optional integer on a `1–10` scale.
  - **History:** Displays a scrollable reverse-chronological session history.
- **Mobility Section:**
  - **Session Logging:** Supports Add, Edit, and Delete for **Mobility** **Movement Sessions** consisting of:
    - **Date:** Calendar date (defaults to Today; editable).
    - **Activity Type:** Required non-blank label with quick presets (**Yoga**, **Tai Chi**, **Morning Park**, **Walk**) plus custom text entry.
    - **Duration:** Optional positive whole minutes (`min`).
    - **Notes:** Optional short text note.
  - **History:** Displays a scrollable reverse-chronological session history.

## 4. Screen States
- **Loading:** Displays a centered loading indicator while **Movement Sessions**, weekly rhythm settings, and shared **Me** weight context load.
- **Empty:** Each **Section** (**Running**, **Strength**, **Mobility**) displays a clear section-specific empty prompt with a direct action to log its first **Movement Session** (while keeping the **Top Section Bar** and **Weekly Zone-2 Rhythm** target accessible on **Running**).
- **Content:** Renders the active **Section** cleanly on `720 × 1080` without clipping, including read-only latest weight context when available, section-specific summaries/graph, and scrollable session history.
- **Recoverable Error:** If loading, saving, or deleting fails, shows a concise non-blocking inline error message with retry while preserving valid in-progress form entries.
