# Growth

## 1. Purpose
Provide a dynamic personal-growth **Screen** on the **Daily Loop** organized into user-defined **Adventure** **Sections** (such as `App Dev`), uniting configurable weekly practice days and user-defined **Adventure Focus** sub-tabs to add focused **Next-Actions** into the **Next-Actions · Pipeline** and review completed items.

## 2. Screen Placement & Structure
- **Placement:** **Pinned Screen** on the **Daily Loop** by default (unpinnable and reorderable anytime via **Screens List**).
- **Dynamic Sections (`Top Section Bar` & Adventure Management):**
  - Starts with zero **Adventure** sections by default.
  - Displays one **Section** tab per configured **Adventure** in the **Top Section Bar** (automatically hidden when `0` or `1` adventure exists, matching **Navigation Shell** rules).
  - Supports **Add Adventure** (single required non-blank text field, unique case-insensitively), **Rename** (rejects blank or duplicate names case-insensitively), and **Delete** (including deleting all adventures down to `0`).

## 3. Capabilities
- **Dynamic Adventure Management:**
  - **Add Adventure:** Creates a new **Adventure** **Section** with the user-entered name and starts its **Adventure Practice Schedule** with **no weekdays selected** initially, selecting the new section automatically.
  - **Rename Adventure:** Updates the **Adventure** **Section** name cleanly across **Top Section Bar**, **Dashboard · Up Next Today**, linked **Next-Actions** snapshot labels (`<Adventure> · <Focus>`), and local persistence while preserving its schedule and **Adventure Focus** sub-tabs.
  - **Delete Adventure:** Requires explicit confirmation stating that its schedule and **Adventure Focus** sub-tabs will be removed while preserving linked **Next-Actions**, time logs, and earned **XP** with frozen snapshot labels; confirming deletes that adventure's **Adventure Practice Schedule** and **Adventure Focus** sub-tabs cleanly.
- **Weekly Practice Schedule:**
  - Each **Adventure** **Section** stores an editable **Adventure Practice Schedule** of weekdays (`Mon` through `Sun`), persisted locally.
  - **Dashboard Cue Integration:** Feeds one consolidated **Growth** cue in **Dashboard · Up Next Today** whenever `1` or more adventures include Today in their **Adventure Practice Schedule** and have zero completed **Next-Actions** linked to any **Adventure Focus** in that adventure Today.
- **Adventure Focus Sub-Tabs:**
  - **Empty by Default:** Every adventure starts with zero **Adventure Focus** sub-tabs.
  - **Permanent Buckets:** Each **Adventure Focus** is a permanent organizational bucket (no completion checkmark); only **Add**, **Rename**, and **Delete** (with confirmation) exist.
  - **Uniqueness:** Focus names are trimmed, non-empty, and case-insensitively unique within the same adventure.
  - **Horizontally Scrollable Sub-Tabs:** Displays user-created focuses as sub-tabs plus an **`+ Add`** trigger.
  - **Active Focus Content:**
    - Header with **`+ Next Action`**, **Rename**, and **Delete**.
    - **`+ Next Action`** opens the shared **Next-Actions** creation dialog pre-linked to the active **Adventure Focus** (`<Adventure> · <Focus>`).
    - **Queued Next-Actions:** Lists active (non-completed) **Next-Actions** linked to this focus; tapping navigates to **Next-Actions · Pipeline**.
    - **Completed History:** Lists completed **Next-Actions** linked to this focus in reverse-chronological order (completion date, actual time breakdown vs. estimate, and expandable success criteria).
  - **Delete Safety:** Deleting an **Adventure Focus** does not delete its **Next-Actions**, time logs, or earned **XP**; linked **Next-Actions** retain a frozen snapshot label (e.g., `App Dev · UI`).
- **Persistence & Backup:**
  - Dynamic adventures, schedules, and **Adventure Focus** sub-tabs persist locally across app restarts and are included in full-app **JSON Backup** and **Reset All Data**.

## 4. Screen States
- **Loading:** Displays a centered loading indicator while adventure sections, schedules, **Adventure Focus** sub-tabs, and linked **Next-Actions** load.
- **Empty:**
  - When `0` adventure sections exist, displays a clear empty state prompting the user to add their first adventure (`+ Add Adventure`).
  - When an active adventure has zero **Adventure Focus** sub-tabs, displays its **Adventure Practice Schedule**, adventure management controls, and a clear prompt to create its first **Adventure Focus** sub-tab (`+ Add`).
- **Content:** Renders the active adventure's **Adventure Practice Schedule**, adventure actions (**Add**, **Rename**, **Delete**), and horizontally scrollable **Adventure Focus** sub-tabs with queued & completed **Next-Actions** cleanly on `720 × 1080` without clipping.
- **Recoverable Error:** If loading, adding/renaming/deleting an adventure or focus, or saving fails, shows a concise non-blocking inline error message with retry while preserving valid in-progress form entries.
