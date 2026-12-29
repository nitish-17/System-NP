# Dashboard

## 1. Purpose
Serve as the progression overview of **Next Action**, uniting overall progression (**Level** and **XP**) and the optional **Life Bar**—keeping **Dashboard** minimal and clutter-free without inline logging forms, **What I Did Today**, or **Up Next Today** sections.

## 2. Screen Placement & Structure
- **Placement:** **Pinned Screen** on the **Daily Loop** (default position `2`, after **Next-Actions**).
- **Sections:** Single continuous view with no **Top Section Bar**.

## 3. Capabilities
- **Life Bar (Time Left):**
  - Displayed directly above the **Level** / **XP** progress card using a compact card layout without extra clutter.
  - Shown **only** when both **Date of Birth** and **Life Expectancy** are populated in **Settings · Profile** (and **Date of Birth** is on or before Today).
  - When **Life Bar** is omitted, displays a single compact, low-key redirection row underneath the **Level** / **XP** card (`Set DOB & life expectancy for Life Progress` with **`Settings ›`**) that navigates directly to **Settings**, keeping **Dashboard** clean and balanced even if left unset.
  - Computes total expected weeks from **Date of Birth** to `Date of Birth + Life Expectancy` years and elapsed weeks up to Today (clamped to `[0, total]` so remaining weeks never drop below `0`).
  - Header displays `Life Progress` alongside a compact pill showing elapsed life percentage and configured **Life Expectancy** (e.g., `37.5% · 80 yrs`), followed by a prominent remaining-weeks readout (`<remaining> weeks left`) paired with `<elapsed> / <total> wks`, and a horizontal life-weeks progress bar with a crisp current-position marker.
  - Separated cleanly below the life bar within the same card, displays the current weekday name (e.g., `Thursday`) alongside `Day <N> of 7`, followed by `7` equal-width day segments (`Monday` through `Sunday`) with aligned single-letter day labels (`M` through `S`) underneath: completed days earlier in the week use a muted theme accent fill, Today uses a vivid theme accent fill with an emphasized day label, and remaining days through `Sunday` use a neutral muted track (adapting to **Light** and **Dark** **Theme Mode**), updating automatically when midnight passes.
- **Single Overall Level & XP Progress:**
  - Uses a fixed `1000 XP` per **Level** indefinitely (`Level 1 = 0–999 XP`, `Level 2 = 1000–1999 XP`, and so on).
  - Displays current **Level**, **XP** earned in the current level in the top-right pill (e.g., `415 XP`), completion percentage for the current tier, and remaining **XP** needed for the next level below the progress bar (e.g., `585 XP to Level 2`).
  - Supports manual **Level** reset via **Settings** (setting total **XP** to `(Level - 1) × 1000 XP` without altering logged records).
- **Activity XP Rules:**
  - Awards **XP** immediately for **Next-Action** activity:
    - **Next-Action**: `5 XP` on creation plus `1 XP` per logged work minute *(awarded on partial progress or completion, while completion awards no extra bonus beyond logged minutes)*
  - Editing an existing record never double-counts **XP**.
  - All earned **XP** is permanent: deleting any **Next-Action** or other record never reduces total **XP** (**XP** only decreases via manual **Settings → Level** adjustment, **JSON Backup** replace-on-import, or **Reset All Data**).
- **Immediate Reward Feedback:**
  - Creating a **Next-Action** or logging **Next-Action** work minutes on **Next-Actions** or **Focus Screens** displays a brief notification banner anchored at the top center of the active screen area below the top header / **Top Section Bar** (`+<N> XP · LEVELED UP!!`, or `+<N> XP · LEVEL <L>!` when crossing a `1000 XP` boundary), keeping bottom controls unobstructed.
  - Styled distinctly (without altering other banners or alerts) as a compact, centered floating glassmorphic pill derived from the app's blue accent palette, displaying the unchanged text on a translucent multi-tone blue glass surface with a top-edge specular highlight, a crisp luminous blue border, and a soft ambient blue outer glow across both **Light** and **Dark** **Theme Mode**.
  - The banner displays without a separate dismiss button; tapping anywhere on the banner dismisses it.
  - Timing and transitions: fades in with a subtle downward glide and gentle scale over `0.25s`, remains visible for `2s`, and fades out over `0.25s` (tapping early to dismiss also triggers the `0.25s` fade-out transition).

## 4. Screen States
- **Loading:** Displays a centered loading indicator while overall **Level** / **XP** and optional **Profile Baseline** load.
- **Empty:** When **XP** is `0`, displays the **Life Bar** (when configured in **Settings**) and the **Level** / **XP** card cleanly within `720 × 1080`.
- **Content:** Displays the **Life Bar** (when configured in **Settings**) and the overall **Level** / **XP** card cleanly within `720 × 1080` without clipping.
- **Recoverable Error:** If loading fails, shows a concise non-blocking inline error message with retry without discarding stored records.
