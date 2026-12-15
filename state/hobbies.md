# Hobbies

## 1. Purpose
Provide a dynamic creative- and skill-practice **Rare Screen** with user-defined hobby **Sections** (pre-seeded with **Music** and **Art**, plus any custom hobby name), uniting configurable weekly practice days, an ordered **Lesson Queue** that advances automatically upon completion, and a dated **Practice Session** log connected to **Dashboard** cues and **XP**.

## 2. Screen Placement & Structure
- **Placement:** Registered as a **Rare Screen** by default (accessible via **Screens List**, pinnable to the **Bottom Bar** anytime).
- **Dynamic Sections (`Top Section Bar` & Hobby Management):**
  - Displays one **Section** tab per configured hobby in the **Top Section Bar** (automatically hidden when `0` or `1` hobby section exists, matching **Navigation Shell** rules).
  - Pre-seeded initially with two default hobbies—**Music** (`Mon / Wed / Fri`) and **Art** (`Tue / Thu / Sat`)—while preserving existing schedules, lessons, and practice logs across upgrades.
  - Supports **Add Hobby** (via a single required non-blank text field, unique case-insensitively), **Rename** (on any hobby including **Music** and **Art**), and **Delete** (including deleting all hobbies down to `0`).

## 3. Capabilities
- **Dynamic Hobby Management:**
  - **Add Hobby:** Creates a new hobby **Section** with the user-entered name and starts its **Hobby Practice Schedule** with **no weekdays selected** initially, selecting the new section automatically.
  - **Rename Hobby:** Updates the hobby **Section** name cleanly across **Top Section Bar**, **Dashboard** (**What I Did Today**, **Activity History**, and **Up Next Today**), and local persistence while preserving its schedule, **Lesson Queue**, and **Practice Sessions** (rejects blank or duplicate names case-insensitively).
  - **Delete Hobby:** Requires explicit confirmation stating that its lessons and practice logs will also be removed; confirming deletes that hobby's **Hobby Practice Schedule**, all pending/completed **Lesson Queue** items, and all **Practice Sessions**, deducting `50 XP` per deleted **Practice Session** per **Dashboard** **XP** rules.
- **Weekly Practice Schedule:**
  - Each hobby **Section** stores an editable **Hobby Practice Schedule** of weekdays (`Mon` through `Sun`), persisted locally.
  - **Defaults:** Initial **Music** defaults to `Mon / Wed / Fri`; initial **Art** defaults to `Tue / Thu / Sat`; newly created hobby sections start with no weekdays selected.
  - Feeds one consolidated **Hobbies** cue in **Dashboard · Up Next Today** whenever `1` or more hobbies include Today in their **Hobby Practice Schedule** and have zero **Practice Sessions** logged for that hobby Today.
- **Ordered Lesson Queue:**
  - Each lesson belongs to a specific hobby **Section** and consists of a required **Title** and optional **Notes**.
  - Highlights the **Current Lesson** (the first pending lesson in queue order) with a one-tap **Complete & Advance** action that:
    1. Marks the **Current Lesson** completed and advances the queue to the next pending lesson, and
    2. Automatically creates a **Practice Session** for Today (recording the completed lesson's title and awarding `50 XP`).
  - Supports Add, Edit, Move Up / Move Down reordering, and Delete on pending lessons.
  - Completed lessons remain accessible in a compact collapsible **Completed** history supporting **Reopen** (moves back to the active queue without modifying practice logs or **XP**) and **Delete**.
- **Practice Log:**
  - Supports standalone `+ Log Practice` as well as entries created by **Complete & Advance**.
  - Each **Practice Session** belongs to a hobby **Section** and captures:
    - **Date:** Calendar date (defaults to Today; editable).
    - **Duration:** Optional positive whole minutes (`min`).
    - **Lesson Title:** Optional lesson label (pre-filled when logged via **Complete & Advance**).
    - **Notes:** Optional short text note.
  - Displays a scrollable reverse-chronological history with Add, Edit, and Delete (`50 XP` on create, deducted on delete, no double-count on edit), feeding today's sessions into **Dashboard**'s **What I Did Today** and past days into **Activity History** under the hobby's current name.
- **Persistence & Backup:**
  - Dynamic hobby sections, schedules, lessons, and practice sessions persist locally across app restarts and are included in full-app **JSON Backup** and **Reset All Data**.

## 4. Screen States
- **Loading:** Displays a centered loading indicator while hobby sections, schedules, **Lesson Queues**, and **Practice Sessions** load.
- **Empty:**
  - When `0` hobby sections exist, displays a clear empty state prompting the user to add their first hobby section (`+ Add Hobby`).
  - When an active hobby section has zero queued lessons and zero practice entries, displays its **Hobby Practice Schedule**, hobby management controls, and clear prompts to add a first lesson or log a practice session.
- **Content:** Renders the active hobby section's **Hobby Practice Schedule**, hobby actions (**Add**, **Rename**, **Delete**), highlighted **Current Lesson** / **Lesson Queue** (plus collapsible **Completed** lessons), and **Practice Session** history cleanly on `720 × 1080` without clipping.
- **Recoverable Error:** If loading, adding/renaming/deleting a hobby, saving, reordering, or deleting fails, shows a concise non-blocking inline error message with retry while preserving valid in-progress form entries.
