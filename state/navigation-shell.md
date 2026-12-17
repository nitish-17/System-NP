# Navigation Shell & Starter Screens

## 1. Purpose
Provide a lightweight, customizable navigation structure upfront so new **Screens** and fragmented feature ideas can be added, reordered, accessed, and removed effortlessly without reworking core flows.

## 2. Navigation Elements
- **Top Header & Hamburger Trigger:**
  - Displays a top-left hamburger button that toggles the **Sidebar** open or closed, paired with the current **Screen** title.
  - Opening or closing the **Sidebar** is triggered strictly by the hamburger button (or tapping outside an open **Sidebar** / pressing system Back to dismiss it); edge-swiping does not open the **Sidebar**.
- **Sidebar:**
  - Displays its own header with a top-left hamburger button (closing the **Sidebar** when tapped) alongside the app title.
  - Lists two permanent management entries: **Settings** and **Screens List**.
  - Displays the two-way **Light** / **Dark** **Theme Mode** toggle horizontally centered at the top of the **Sidebar** (above **Screens List** and **Settings**, without a section heading, card wrapper, or divider), updating appearance immediately and persisting locally across restarts.
  - Selecting a destination entry closes the **Sidebar** and navigates to that **Screen**.
  - Tapping anywhere outside the open **Sidebar** closes it.
- **Top Section Bar:**
  - Positioned directly below the top header as a horizontally scrollable strip of **Sections** belonging to the currently active **Screen**.
  - Automatically hidden when the active **Screen** defines zero or one **Section**, reclaiming vertical space on `720 × 1080`.
  - When visible, tapping a **Section** switches the inner view of the active **Screen**.
- **Bottom Bar:**
  - Positioned at the bottom of the screen as a horizontally scrollable strip showing **only icons** for all currently **Pinned Screens**, in their configured order (**Screen 1**, **Screen 2**, ...).
  - Visually highlights whichever **Pinned Screen** is currently active (none highlighted when viewing a **Rare Screen**, or unpinned **Settings** / **Screens List**).
  - Tapping any icon switches directly to that **Pinned Screen**.
  - Must always contain at least one **Pinned Screen**. If all other screens are unpinned, **Screens List** automatically becomes the single **Pinned Screen**.

## 3. Swipe & System Back Rules
- **Circular Horizontal Swipe (Pinned Screens):**
  - When viewing any **Pinned Screen**, swiping left moves to the next **Pinned Screen** (wrapping from the last **Pinned Screen** back to **Screen 1**), and swiping right moves to the previous **Pinned Screen** (wrapping from **Screen 1** to the last **Pinned Screen**).
  - When only one **Pinned Screen** exists, horizontal swipes remain on that **Screen**.
- **Rare Screen Swipe:**
  - When viewing any **Rare Screen** (opened from **Screens List**), swiping horizontally in either direction navigates to **Screens List** for quick exploration across rare screens.
- **System Back (No On-Screen Back Buttons):**
  - If the **Sidebar** is open, system Back closes the **Sidebar**.
  - Otherwise, when on a **Rare Screen** (an unpinned content/placeholder **Screen**), system Back navigates to **Screens List**.
  - When on any **Pinned Screen** other than **Screen 1**, or when on unpinned **Settings** or unpinned **Screens List**, system Back navigates to **Screen 1**.
  - When already on **Screen 1** with the **Sidebar** closed, system Back does nothing and remains on **Screen 1**.

## 4. Feature & Starter Placeholder Screens
- Until real vertical-slice features replace starter placeholders one by one, the registry includes active feature **Screens** alongside remaining starter placeholder **Screens**:
  1. **Dashboard** *(active feature — pinned initially as default **Screen 1**; promoted automatically once to position 1 on existing installs while preserving relative order of other **Pinned Screens** and allowing future reordering)*
  2. **Next-Actions** *(active feature — pinned initially right after **Dashboard** on existing installs once while respecting subsequent unpinning or reordering; defines two **Sections**: **Pipeline**, **History**)*
  3. **Responsibilities** *(active feature — pinned initially; replaces starter **Responsibilities** while preserving saved pin state and **Bottom Bar** position; defines three **Sections**: **Today**, **Routines**, **Backlog**)*
  4. **Inbox** *(active feature — pinned initially; single continuous view with no **Top Section Bar**)*
  5. **Food** *(active feature — pinned initially; replaces starter **Food Tracking** while preserving saved pin state and **Bottom Bar** position)*
  6. **Movement** *(active feature — pinned initially; replaces starter **Running Tracking** and **Workouts**, preserving the earlier saved pin slot without duplicates; defines three **Sections**: **Running**, **Strength**, **Mobility**)*
  7. **Growth** *(active feature — pinned initially; dynamic user-managed **Adventure** **Sections**)*
  8. **Hobbies** *(active feature — pinned initially; dynamic user-managed **Sections**, pre-seeded with **Music** and **Art**)*
  9. **Mind & Journal** *(active feature — pinned initially; replaces starter **Daily Notes** while preserving saved pin state and **Bottom Bar** position; defines three **Sections**: **Journal**, **Principles**, **Writing**)*
- **Finances** *(active feature — **Rare Screen** by default; defines three **Sections**: **Overview**, **Accounts**, **Bills**)*, **People** *(active feature — **Rare Screen** by default; defines three **Sections**: **Circles**, **Catch-Ups**, **Occasions**)*, **Settings**, and **Screens List** are also registered **Screens** (unpinned initially, accessible via **Screens List** or the **Sidebar**, and selectable for pinning in **Screens List**).

## 5. Screen States
- **Loading:** Shows a minimal centered progress indicator while saved navigation order and preferences load on startup.
- **Empty:** Never reaches an empty **Bottom Bar** because at least one **Pinned Screen** (falling back to **Screens List**) is always enforced. Individual starter **Screens** display their title and a brief placeholder note until replaced by real features.
- **Content:** Renders the active **Screen** content between the top header (+ **Top Section Bar** when applicable) and the icon-only **Bottom Bar**.
- **Error:** If saved navigation state fails to load or save, displays a concise non-blocking error message and falls back safely to the default **Pinned Screens** without crashing or losing valid records.
