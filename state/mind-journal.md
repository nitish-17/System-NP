# Mind & Journal

## 1. Purpose
Provide a focused space on the **Daily Loop** for daily mental-health reflections, timeless friction-guide and personal guiding **Principles**, longer-form **Writing Pieces**, and a plain-text **AI Reflection Export** for external self-reflection feedback.

## 2. Screen Placement & Structure
- **Placement:** **Pinned Screen** by default, replacing starter **Daily Notes** while preserving its saved pin state and **Bottom Bar** position.
- **Sections (**Top Section Bar**):** Three inner **Sections** selectable from the **Top Section Bar**:
  1. **Journal**
  2. **Principles**
  3. **Writing**

## 3. Capabilities
- **Journal Section:**
  - Supports Add, Edit, and Delete for **Journal Entries** consisting of:
    - **Date:** Calendar date (defaults to Today; editable).
    - **Reflection:** Required non-blank text (no mood rating or separate title required).
  - Displays a scrollable reverse-chronological history (newest date first, tie-broken by most recently created or updated record).
  - Awards `25 XP` on create (deducted on delete, no double-count on edit) and feeds today's entries into **Dashboard**'s **What I Did Today**.
- **Principles Section:**
  - **Personal Principles (Editable):**
    - Supports Add, Edit, Delete, and Move Up / Move Down ordering for user-authored insights as new lessons are learned.
    - Each **Personal Principle** captures a required **Title / Principle** statement, optional **Details / Notes**, and optional **Category** label (offering the 5 built-in theme names as quick choices plus custom text).
    - Remains timeless reference guidance (`0 XP`).
  - **Philosophy Presets (Read-Only):**
    - Displays all `15` built-in, non-editable, non-removable **Philosophy Presets** grouped under their `5` themes (*Starting Friction, Inertia & Overwhelm*; *Overthinking, Overplanning & Complexity*; *Pressure, Anxiety & Self-Attack*; *Getting Derailed & Losing Momentum*; *Relationships & Expectations*), expandable per card for compact reading on `720 × 1080`.
- **Writing Section:**
  - Supports Add, Edit, and Delete for **Writing Pieces** consisting of:
    - **Date:** Calendar date (defaults to Today; editable).
    - **Title:** Required non-blank title.
    - **Body:** Required non-blank longer-form text.
  - Displays a scrollable reverse-chronological list with expandable or detail preview, Edit, and Delete actions.
  - Awards `50 XP` on create (deducted on delete, no double-count on edit) and feeds today's pieces into **Dashboard**'s **What I Did Today**.
- **AI Reflection Export:**
  - Accessible from **Mind & Journal** to generate a structured plain-text summary for external AI reflection.
  - **Window Presets:** **Today**, **Last 7 Days**, or **Last 30 Days** (ending on Today).
  - **Inclusion Toggles:** Selectable checkboxes for **Journal Entries**, **Writing Pieces**, **Personal Principles**, and **Me**'s **Profile Baseline** Focus / Life Pillars note.
  - Clearly states when no items match the selected window/toggles, and provides one-tap **Copy** and **Share** actions.

## 4. Screen States
- **Loading:** Displays a centered loading indicator while **Journal Entries**, **Personal Principles**, and **Writing Pieces** load.
- **Empty:**
  - **Journal** and **Writing** display clear section-specific empty prompts with direct Add actions when they have zero entries.
  - **Principles** displays a concise inline prompt in **Personal Principles** when none have been added yet, while keeping all `15` **Philosophy Presets** visible below.
- **Content:** Renders the active **Section** and **AI Reflection Export** trigger cleanly on `720 × 1080` without clipping.
- **Recoverable Error:** If loading, saving, reordering, or deleting fails, shows a concise non-blocking inline error message with retry while preserving valid in-progress form entries.
