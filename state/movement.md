# Movement

## 1. Purpose
Track **Running**, **Strength**, and **Mobility** training through lightweight, focused rhythms: manual run logging with a multi-metric trend chart for **Running**, plus user-defined **Movement Focus** sub-tabs across all three sections to add focused **Next-Actions** into the **Next-Actions · Pipeline** and review completed items.

---

## 2. Navigation & Layout
- Three sections selectable at the top: **Running**, **Strength**, and **Mobility**.
- Compact scrollable layout tailored for a small phone viewport.

---

## 3. Capabilities & Behavior

### Running
- **Weekly Running Rhythm**
  - Displays progress toward a weekly **Running** target (default `3`, configurable `1`–`7`) across the Monday–Sunday calendar week.
  - Supports **Next-On Date** deferral to snooze **Dashboard · Up Next Today** cues until a chosen future date.
- **Log Run (`+ Log Run`)**
  - Required fields: **Date** (defaults to Today), **Distance (km)** (`> 0`), **Duration (minutes)** (`> 0`), and **RPE** (`1`–`10`).
  - Automatically derives **Pace** (`minutes per km`) from **Duration** and **Distance**.
  - Earns `100 XP` upon logging a new run.
- **4-Metric Running Trend**
  - Plots **Distance** (`km`), **Pace** (`min/km`), **Duration** (`min`), and **RPE** (`1`–`10`) over recent runs (oldest to newest), using staggered metric ranges so overlapping trends remain distinguishable.
- **Running History**
  - Lists logged runs in reverse-chronological order (newest date first; newest created entry first within the same date), with Edit and Delete actions.
- **Movement Focus Sub-Tabs (Drills & Prep)**
  - Shared **Movement Focus** sub-tabs below Running History for drills, warm-ups, or running-related **Next-Actions**.

### Strength & Mobility
- **Weekly Rhythm**
  - Displays **Weekly Strength Rhythm** or **Weekly Mobility Rhythm** against an optional weekly target (`0`–`7`, where `0` clears the target).
  - Counts **distinct calendar days** in the current Monday–Sunday week that have `1` or more **Next-Actions** linked to any **Movement Focus** in that section completed (`1+` completed **Next-Actions** on a day counts as `1` session toward the week).
  - Supports **Next-On Date** deferral for **Dashboard · Up Next Today** cues.
- **Movement Focus Sub-Tabs**
  - **Empty by Default:** Sections start with zero **Movement Focus** sub-tabs.
  - **Permanent Buckets:** Each **Movement Focus** is a permanent organizational bucket (no completion checkmark); only **Add**, **Rename**, and **Delete** (with confirmation) exist.
  - **Uniqueness:** Focus names are trimmed, non-empty, and case-insensitively unique within the same Movement section.
  - **Horizontally Scrollable Sub-Tabs:** Displays user-created focuses as sub-tabs plus an **`+ Add`** trigger.
  - **Active Focus Content:**
    - Header with **`+ Next Action`**, **Rename**, and **Delete**.
    - **`+ Next Action`** opens the shared **Next-Actions** creation dialog pre-linked to the active **Movement Focus** (section + focus name).
    - **Queued Next-Actions:** Lists active (non-completed) **Next-Actions** linked to this focus; tapping navigates to **Next-Actions · Pipeline**.
    - **Completed History:** Lists completed **Next-Actions** linked to this focus in reverse-chronological order (completion date, actual time breakdown vs. estimate, and expandable success criteria).
  - **Delete Safety:** Deleting a **Movement Focus** does not delete its **Next-Actions**, time logs, or earned XP; linked **Next-Actions** retain a frozen snapshot label (e.g., `Strength · Legs`).

---

## 4. UI States
- **Loading:** Centered progress indicator while loading section records and linked **Next-Actions**.
- **Empty:** Clear prompt to `+ Log Run` or create the first **Movement Focus** sub-tab (`+ Add`).
- **Content:** Active section rhythm card, section-specific Running controls/trend/history, and horizontally scrollable **Movement Focus** sub-tabs with queued & completed **Next-Actions**.
- **Error:** Clear error banner with retry action.
