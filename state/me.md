# Me

## 1. Purpose
Serve as the shared personal anchor **Rare Screen** for the user's core personal baseline and physical checkup records (**Profile Baseline**, **Weight Snapshots**, and **Eyesight Snapshots**). Changes to the latest **Weight Snapshot** are shared automatically across related **Screens** (such as **Food** and **Movement**) so weight never needs to be re-entered elsewhere.

## 2. Screen Placement & Structure
- **Placement:** Registered as a **Rare Screen** by default (accessible from **Screens List** and pinnable to the **Bottom Bar** anytime).
- **Sections:** Single continuous view with no **Top Section Bar**.

## 3. Capabilities
- **Profile Baseline:**
  - Stores optional, independently editable personal baseline details:
    - **Date of Birth:** Optional calendar date; when present, displays derived **Age** in whole years relative to the current calendar date.
    - **Life Expectancy:** Optional positive whole number of years (`1–150`).
    - **Height:** Optional positive measurement in centimeters (`cm`).
    - **Focus / Life Pillars Note:** Optional short text note describing current personal focus or life pillars.
  - Any individual field can be added, updated, or cleared without requiring the remaining baseline fields.
  - **Weight Snapshots** and **Eyesight Snapshots** can be logged even when **Profile Baseline** is completely empty.
- **Weight Snapshots:**
  - Stores dated body-weight records consisting of:
    - **Weight:** Positive decimal measurement in kilograms (`kg`, required).
    - **Date:** Calendar date (defaults to Today; editable, supporting past dates and multiple entries on the same day).
    - **Note:** Optional short text note.
  - **Latest Weight Selection:** Highlights the most recent **Weight Snapshot** (newest calendar date, tie-broken by most recently created or updated record) and exposes it automatically as read-only context to related **Screens**.
  - **History & Management:** Displays a scrollable reverse-chronological history with Add, Edit, and Delete actions. Deleting or editing snapshots immediately updates the highlighted latest weight across the app.
- **Eyesight Snapshots:**
  - Stores dated optical prescription records consisting of:
    - **Date:** Calendar date (defaults to Today; editable, supporting past dates).
    - **Left Eye & Right Eye Prescriptions:** Structured optical fields per eye:
      - **SPH** (Sphere): Optional signed decimal (e.g., `-1.25`, `+0.50`, `0.00`).
      - **CYL** (Cylinder): Optional signed decimal (e.g., `-0.75`).
      - **AXIS** (Axis): Integer in the `0–180` range; optional when **CYL** is blank, required when **CYL** is entered.
    - **Checkup Note:** Optional short text note.
  - **Validation:** At least one eye must have at least one prescription field entered before saving.
  - **History & Management:** Highlights the latest **Eyesight Snapshot** (newest calendar date, tie-broken by most recently created or updated record) and displays a scrollable reverse-chronological history with Add, Edit, and Delete actions.

## 4. Screen States
- **Loading:** Displays a centered loading indicator while **Profile Baseline** and snapshot records load from local storage.
- **Empty:**
  - When **Profile Baseline**, **Weight Snapshots**, and **Eyesight Snapshots** are all empty, displays a clear prompt inviting the user to enter baseline details or log a first weight or eyesight snapshot.
  - When some groups have data and others do not, each empty group shows a concise inline prompt with a direct action to add its first record.
- **Content:** Displays **Profile Baseline**, highlighted latest Weight and Eyesight summaries, and scrollable snapshot histories cleanly on `720 × 1080` without clipping.
- **Recoverable Error:** If loading, saving, or deleting fails, shows a concise non-blocking inline error message with retry while preserving valid in-progress form entries.
