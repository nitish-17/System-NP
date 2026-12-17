# Settings

## 1. Purpose
Provide a dedicated **Screen** for app-wide preferences, **Profile Baseline** details, full-app **JSON Backup** management, and local data reset, accessible from the **Sidebar** (and optionally pinnable to the **Bottom Bar** via **Screens List**).

## 2. Capabilities
- **Appearance (Theme Mode Toggle):**
  - Offers a two-way **Light** / **Dark** appearance control (**Light** by default on a fresh install).
  - Switching **Theme Mode** updates the entire app appearance immediately and persists locally across app restarts.
- **Profile (Profile Baseline):**
  - Displays and edits optional **Profile Baseline** fields (`0 XP`, persisted locally across restarts and shared immediately across **Dashboard**, **Food**, and **Movement**):
    - **Date of Birth:** Optional calendar date (when set on or before Today, displays derived **Age** in whole years).
    - **Life Expectancy:** Optional positive whole number (`1–150` years); pairs with **Date of Birth** to power **Dashboard**'s **Life Bar**.
    - **Weight:** Optional positive decimal measurement in kilograms (`kg`), displayed as read-only context in **Movement** and **Food**.
  - Supports updating or clearing any field independently without affecting logged activity records or **XP**.
- **Backup & Restore:**
  - Provides a concise overview and three side-by-side actions: **Save**, **Share**, and **Import**.
  - **Full-App JSON Backup Scope:** Exports a versioned **JSON Backup** containing all local **Screen** records (**Profile Baseline**, **Food**, **Movement**, **Next-Actions**, **XP**, **Mind & Journal**, **Inbox**, **Item Steps**, **Hobbies**, **Responsibilities**, **Finances**, **Growth**, **People**) and all persisted preferences (**Theme Mode**, **Pinned Screens** and **Bottom Bar** order, **Movement** weekly rhythm targets and **Next-On Dates**, **Hobby Practice Schedules**, **Adventure Practice Schedules**, and **Finances** baseline settings). Older backups containing retired **Me** (`weightSnapshots`, `eyesightSnapshots`), **Movement**, **Hobbies** (`hobbyLessons`, `hobbyPractices`), or **Growth** (`learningTopics`, `studySessions`, `ventures`, `ventureUpdates`, `certTalks`) keys continue importing cleanly while ignoring retired fields.
  - **Save:** Writes a timestamped `.json` **JSON Backup** file to the device's Downloads location and shows confirmation with the saved filename (or a concise recoverable error if saving fails).
  - **Share:** Writes a timestamped `.json` **JSON Backup** file and opens the system share sheet so the user can send or store the backup externally (or shows a concise recoverable error if sharing fails).
  - **Import:** Opens the system file picker to choose a `.json` **JSON Backup** file, reads and validates its structure before prompting, shows a concise error without touching existing data if empty/unreadable/invalid, and when valid displays a summary of restored records and asks for explicit destructive confirmation requiring the user to type `"yes"` (case-insensitive). Upon confirmation, atomically replaces all local **Screen** records and persisted preferences, updates **XP** / **Level** and active **Screens** immediately, and shows a completion summary.
- **Progression (Set Level):**
  - Displays a **Set Level** action (alongside the current **Level**) that lets the user set their overall **Level** to any positive whole number (`>= 1`, e.g., `1`, `5`, `34`) without modifying or deleting any local records or preferences.
  - Opens a confirmation dialog containing a numeric **Level** input (`>= 1`) and requiring the user to type `"yes"` (trimmed, case-insensitive) to confirm.
  - Upon confirmation, sets total **XP** to `(Level - 1) × 1000 XP` (`0 / 1000 XP` into the chosen **Level**), updates **Dashboard** immediately, and displays confirmation feedback.
- **Data & Privacy (Reset All Data):**
  - Separate section containing only the **Reset All Data** action (without a static local-only informational row).
  - Opens a destructive confirmation prompt explaining that all local **Screen** records and preferences will be permanently deleted, requiring the user to type `"delete"` (case-insensitive) to confirm.
  - Upon confirmation, permanently deletes all local **Screen** records and resets persisted preferences back to clean defaults, showing confirmation feedback.

## 3. Screen States
- **Loading:** Displays a compact loading state while stored preferences load.
- **Empty:** Not applicable once loaded because **Profile**, **Theme Mode**, **Backup & Restore**, **Set Level**, and **Reset All Data** are always available.
- **Content:** Displays the **Profile**, **Appearance**, **Backup & Restore**, **Progression**, and **Data & Privacy** sections cleanly within `720 × 1080`, disabling overlapping backup, level, or reset actions while an export, import, level update, or reset is in progress.
- **Recoverable Error:** If reading/persisting **Theme Mode**, saving/sharing/importing a **JSON Backup**, updating **Level**, or resetting data fails, displays a concise recoverable error message without discarding or corrupting existing local data.
