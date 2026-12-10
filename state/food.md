# Food

## 1. Purpose
Provide a fast, clutter-free daily meal journal on the **Daily Loop** for recording what was eaten across **Meal Slots**, displaying read-only **Weight Snapshot** context from **Me**, and generating a plain-text **AI Report Export** for external nutrition and trajectory feedback.

## 2. Screen Placement & Structure
- **Placement:** **Pinned Screen** by default, replacing starter **Food Tracking** while preserving its saved pin state and **Bottom Bar** position.
- **Sections:** Single continuous view with no **Top Section Bar**.

## 3. Capabilities
- **Date Navigation:**
  - Defaults to Today on launch.
  - Supports stepping to the previous day, stepping to the next day, selecting a calendar date directly, and returning to Today in one tap whenever viewing another date.
  - Allows viewing and logging **Meal Entries** on any calendar date (past, Today, and future dates for meal planning).
- **Daily Meal Log:**
  - Groups **Meal Entries** into four **Meal Slots**: **Breakfast**, **Lunch**, **Dinner**, and **Snack**.
  - Supports multiple **Meal Entries** per **Meal Slot** with quick Add, Edit, and Delete actions.
  - Each **Meal Entry** captures:
    - **Food / What Was Eaten:** Required non-blank text.
    - **Portion / Notes:** Optional short text note.
    - **Time:** Optional time-of-day (defaults to blank, with a quick *Now* fill available when logging on Today).
  - **Ordering Within a Slot:** Timed **Meal Entries** appear in chronological ascending order, followed by untimed **Meal Entries** in creation order.
- **Shared Me Context:**
  - Displays the latest **Weight Snapshot** from **Me** (`kg` and date) as read-only context when available, without requiring re-entry.
- **AI Report Export:**
  - Generates a structured plain-text summary for a selectable window ending on the currently viewed date: **Selected Day**, **Last 7 Days**, or **Last 14 Days**.
  - Includes **Meal Entries** grouped chronologically by date and **Meal Slot** (with time and portion/notes when present), plus shared **Me** context (**Profile Baseline** Age and Height in `cm` when present, and latest **Weight Snapshot** in `kg` when present).
  - Clearly indicates when a date window contains no logged **Meal Entries**.
  - Provides one-tap **Copy** and **Share** actions for external AI tools.

## 4. Screen States
- **Loading:** Displays a centered loading indicator while meal records and shared **Me** context load.
- **Empty:** When the selected calendar date has zero **Meal Entries**, displays a clear empty-day prompt inviting the user to log a meal into any **Meal Slot** (while keeping date navigation, shared **Me** context if present, and **AI Report Export** accessible).
- **Content:** Displays the date navigator, read-only latest weight context (when available), the four **Meal Slots** with their entries and quick Add actions, and the **AI Report Export** action cleanly within `720 × 1080`.
- **Recoverable Error:** If loading, saving, or deleting fails, shows a concise non-blocking inline error message with retry while preserving valid in-progress form entries.
