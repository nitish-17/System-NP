# People

## 1. Purpose
Maintain intentional relationships across **Family**, **Relatives**, and **Friends** by tracking contacts in **Social Circles**, recording dated **Catch-Up Logs**, and surfacing gentle reminders for overdue check-ins and upcoming **Occasions** on **Dashboard**.

## 2. Screen Placement & Structure
- **Placement:** **Rare Screen** (not pinned initially to the **Bottom Bar**; accessible anytime via **Screens List** and pinnable by the user).
- **Sections (`Top Section Bar`):**
  1. **Circles:** Manage **People** grouped across **Social Circles** (`Family`, `Relatives`, `Friends`, `Other`), displaying the latest catch-up date, optional **Catch-Up Cadence** status, and a one-tap **"+ Catch-Up"** action.
  2. **Catch-Ups:** Chronological history of dated **Catch-Up Logs** (`Call`, `Visit / Meet`, `Message`, `Event`).
  3. **Occasions:** Upcoming and recurring personal milestones (birthdays, weddings, functions, get-togethers).

## 3. Capabilities
- **People & Catch-Up Cadence (`Circles`):**
  - Fields: required `Name` (non-blank), **Social Circle** (`Family`, `Relatives`, `Friends`, `Other`), optional `Relationship / Role` note (e.g., `Parents`, `Sibling`, `College friend`), optional positive integer **Catch-Up Cadence** in days (`1–365`, e.g. every `14` days), and optional `Notes`.
  - Supports Add, Edit, Delete (with confirmation; deleting a **Person** deletes their **Catch-Up Logs** and deducts earned **XP**).
  - Latest catch-up date per **Person** is derived automatically from their **Catch-Up Logs** (`date desc`).
  - A **Person** is due for a gentle catch-up nudge when `Catch-Up Cadence` is configured and either zero **Catch-Up Logs** exist for them or `daysSinceLatestCatchUp >= cadenceDays`.
- **Catch-Up Logs (`Catch-Ups`):**
  - Fields: linked **Person** (selected from existing **People**), editable calendar `Date` (defaults to Today), **Catch-Up Kind** (`Call`, `Visit / Meet`, `Message`, `Event`), and optional `Notes`.
  - Supports Add (pre-filled when launched from a **Person** card), Edit, and Delete (with confirmation).
  - Creating a new **Catch-Up Log** awards `25 XP` (deleting deducts `25 XP`; editing never double-counts **XP**).
- **Occasions (`Occasions`):**
  - Fields: required `Title` (non-blank), `Social Circle` (`Family`, `Relatives`, `Friends`, `Other`), editable `Date`, `Recurring Yearly` toggle (when enabled, computes the next upcoming calendar date for reminders including Feb 29 handling), and optional `Notes`.
  - Supports Add, Edit, and Delete (with confirmation).
- **Dashboard Integration:**
  - **Catch-Up Logs** dated Today feed **Dashboard · What I Did Today** (`25 XP` each, tapping jumps to **People · Catch-Ups**).
  - Whenever an **Occasion** falls within `7` calendar days from Today (inclusive of Today) **or** one or more **People** have an overdue **Catch-Up Cadence**, **Dashboard · Up Next Today** shows **one consolidated cue** (`People`) prioritizing upcoming **Occasions** (`People · Occasions`) first and otherwise listing overdue catch-ups (`People · Circles`).

## 4. Screen States
- **Loading:** Displays a centered loading indicator while **People**, **Catch-Up Logs**, and **Occasions** load.
- **Empty:** Shows concise guidance and Add actions when no **People**, **Catch-Up Logs**, or **Occasions** exist yet.
- **Content:** Renders circle-grouped contacts, catch-up histories, and sorted upcoming occasions cleanly within `720 × 1080` without clipping.
- **Recoverable Error:** Shows a non-blocking inline error message with retry on load failure without losing stored records, and preserves dialog inputs alongside an inline save error if saving fails.
