# Hobbies

## 1. Purpose
Provide a dynamic creative- and skill-practice **Screen** on the **Daily Loop** with user-defined hobby **Sections** (pre-seeded with **Music**, **Art**, and **Game**, plus any custom hobby name), uniting configurable weekly practice days and user-defined **Hobby Focus** sub-tabs to add focused **Next-Actions** into the **Next-Actions · Pipeline** and review completed items.

## 2. Screen Placement & Structure
- **Placement:** **Pinned Screen** on the **Daily Loop** by default (unpinnable and reorderable anytime via **Screens List**).
- **Dynamic Sections (`Top Section Bar` & Hobby Management):**
  - Displays one **Section** tab per configured hobby in the **Top Section Bar** (automatically hidden when `0` or `1` hobby section exists, matching **Navigation Shell** rules).
  - Pre-seeded initially with three default hobbies—**Music** (`Mon / Thu`), **Art** (`Tue / Fri`), and **Game** (`Wed / Sat`), leaving Sunday free—while preserving existing hobby sections and schedules across upgrades.
  - Supports **Add Hobby** (via a single required non-blank text field, unique case-insensitively), **Rename** (on any hobby including **Music**, **Art**, and **Game**), and **Delete** (including deleting all hobbies down to `0`).

## 3. Capabilities
- **Dynamic Hobby Management:**
  - **Add Hobby:** Creates a new hobby **Section** with the user-entered name and starts its **Hobby Practice Schedule** with **no weekdays selected** initially, selecting the new section automatically.
  - **Rename Hobby:** Updates the hobby **Section** name cleanly across **Top Section Bar**, **Dashboard · Up Next Today**, linked **Next-Actions** snapshot labels (`<Hobby> · <Focus>`), and local persistence while preserving its schedule and **Hobby Focus** sub-tabs (rejects blank or duplicate names case-insensitively).
  - **Delete Hobby:** Requires explicit confirmation stating that its schedule and **Hobby Focus** sub-tabs will be removed while preserving linked **Next-Actions**, time logs, and earned **XP** with frozen snapshot labels; confirming deletes that hobby's **Hobby Practice Schedule** and **Hobby Focus** sub-tabs cleanly.
- **Weekly Practice Schedule:**
  - Each hobby **Section** stores an editable **Hobby Practice Schedule** of weekdays (`Mon` through `Sun`), persisted locally.
  - **Defaults:** Initial **Music** defaults to `Mon / Thu`, **Art** defaults to `Tue / Fri`, and **Game** defaults to `Wed / Sat` (leaving Sunday free); newly created hobby sections start with no weekdays selected.
  - **Dashboard Cue Integration:** Feeds one consolidated **Hobbies** cue in **Dashboard · Up Next Today** whenever `1` or more hobbies include Today in their **Hobby Practice Schedule** and have zero completed **Next-Actions** linked to any **Hobby Focus** in that hobby Today.
- **Hobby Focus Sub-Tabs:**
  - **Empty by Default:** Every hobby section starts with zero **Hobby Focus** sub-tabs.
  - **Permanent Buckets:** Each **Hobby Focus** is a permanent organizational bucket (no completion checkmark); only **Add**, **Rename**, and **Delete** (with confirmation) exist.
  - **Uniqueness:** Focus names are trimmed, non-empty, and case-insensitively unique within the same hobby section.
  - **Horizontally Scrollable Sub-Tabs:** Displays user-created focuses as sub-tabs plus an **`+ Add`** trigger.
  - **Active Focus Content:**
    - Header with **`+ Next Action`**, **Rename**, and **Delete**.
    - **`+ Next Action`** opens the shared **Next-Actions** creation dialog pre-linked to the active **Hobby Focus** (`<Hobby> · <Focus>`).
    - **Queued Next-Actions:** Lists active (non-completed) **Next-Actions** linked to this focus; tapping navigates to **Next-Actions · Pipeline**.
    - **Completed History:** Lists completed **Next-Actions** linked to this focus in reverse-chronological order (completion date, actual time breakdown vs. estimate, and expandable success criteria).
  - **Delete Safety:** Deleting a **Hobby Focus** does not delete its **Next-Actions**, time logs, or earned **XP**; linked **Next-Actions** retain a frozen snapshot label (e.g., `Music · Guitar`).
- **Persistence & Backup:**
  - Dynamic hobby sections, schedules, and **Hobby Focus** sub-tabs persist locally across app restarts and are included in full-app **JSON Backup** and **Reset All Data**.

## 4. Screen States
- **Loading:** Displays a centered loading indicator while hobby sections, schedules, **Hobby Focus** sub-tabs, and linked **Next-Actions** load.
- **Empty:**
  - When `0` hobby sections exist, displays a clear empty state prompting the user to add their first hobby section (`+ Add Hobby`).
  - When an active hobby section has zero **Hobby Focus** sub-tabs, displays its **Hobby Practice Schedule**, hobby management controls, and a clear prompt to create its first **Hobby Focus** sub-tab (`+ Add`).
- **Content:** Renders the active hobby section's **Hobby Practice Schedule**, hobby actions (**Add**, **Rename**, **Delete**), and horizontally scrollable **Hobby Focus** sub-tabs with queued & completed **Next-Actions** cleanly on `720 × 1080` without clipping.
- **Recoverable Error:** If loading, adding/renaming/deleting a hobby or focus, or saving fails, shows a concise non-blocking inline error message with retry while preserving valid in-progress form entries.
