# Hobbies

## 1. Purpose
Provide a dedicated creative-practice **Rare Screen** for structured **Music** and **Art** learning, uniting configurable weekly practice days, an ordered **Lesson Queue** that advances automatically upon completion, and a dated **Practice Session** log connected to **Dashboard** cues and **XP**.

## 2. Screen Placement & Structure
- **Placement:** Registered as a **Rare Screen** by default (accessible via **Screens List**, pinnable to the **Bottom Bar** anytime).
- **Sections (**Top Section Bar**):** Two inner **Sections** selectable from the **Top Section Bar**:
  1. **Music**
  2. **Art**

## 3. Capabilities
- **Weekly Practice Schedule:**
  - Each **Section** (**Music** and **Art**) stores an editable **Hobby Practice Schedule** of weekdays (`Mon` through `Sun`), persisted locally.
  - **Defaults:** **Music** defaults to `Mon / Wed / Fri`; **Art** defaults to `Tue / Thu / Sat`.
  - Feeds **Dashboard**'s **Up Next Today** whenever Today matches a section's configured practice day and no **Practice Session** has been logged for that section today.
- **Ordered Lesson Queue:**
  - Each lesson consists of a required **Title** and optional **Notes**.
  - Highlights the **Current Lesson** (the first pending lesson in queue order) with a one-tap **Complete & Advance** action that:
    1. Marks the **Current Lesson** completed and advances the queue to the next pending lesson, and
    2. Automatically creates a **Practice Session** for Today (recording the completed lesson's title and awarding `50 XP`).
  - Supports Add, Edit, Move Up / Move Down reordering, and Delete on pending lessons.
  - Completed lessons remain accessible in a compact collapsible **Completed** history supporting **Reopen** (moves back to the active queue without modifying practice logs or **XP**) and **Delete**.
- **Practice Log:**
  - Supports standalone `+ Log Practice` as well as entries created by **Complete & Advance**.
  - Each **Practice Session** captures:
    - **Date:** Calendar date (defaults to Today; editable).
    - **Duration:** Optional positive whole minutes (`min`).
    - **Lesson Title:** Optional lesson label (pre-filled when logged via **Complete & Advance**).
    - **Notes:** Optional short text note.
  - Displays a scrollable reverse-chronological history with Add, Edit, and Delete (`50 XP` on create, deducted on delete, no double-count on edit), feeding today's sessions into **Dashboard**'s **What I Did Today**.

## 4. Screen States
- **Loading:** Displays a centered loading indicator while schedules, **Lesson Queues**, and **Practice Sessions** load.
- **Empty:** When a section has zero queued lessons and zero practice entries, displays the **Hobby Practice Schedule** alongside clear prompts to add a first lesson or log a practice session.
- **Content:** Renders the active section's **Hobby Practice Schedule**, highlighted **Current Lesson** / **Lesson Queue** (plus collapsible **Completed** lessons), and **Practice Session** history cleanly on `720 × 1080` without clipping.
- **Recoverable Error:** If loading, saving, reordering, or deleting fails, shows a concise non-blocking inline error message with retry while preserving valid in-progress form entries.
