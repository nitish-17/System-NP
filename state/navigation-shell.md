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
  - Positioned directly below the top header as a horizontally scrollable underline-tab strip of **Sections** belonging to the currently active **Screen** (matching the underline-tab styling of **Focus Sub-Tabs** rather than pill buttons).
  - Automatically hidden only when the active **Screen** defines zero **Sections**; always shown whenever `1` or more **Sections** exist (including when a **Focus Screen** has its first **Section**).
  - When visible, tapping an inactive **Section** switches the inner view of the active **Screen**. On **Focus Screens**, displays a uniform compact trailing `+` trigger to add a **Tab**, and tapping the active **Tab** (or long-pressing any **Tab**) opens its **Rename** / **Delete** contextual popup. On **Next-Actions**, displays a fixed muted-grey trash icon at the far right to launch the **Clear Full History** confirmation prompt.
- **Bottom Bar:**
  - Positioned at the bottom of the screen displaying **only icons** for all currently **Pinned Screens** (horizontally scrollable when needed) in their configured order (**Screen 1**, **Screen 2**, ...), followed at the extreme right by a hairline-separated fixed `+` button to create a new **Focus Screen** from anywhere.
  - Visually highlights whichever **Pinned Screen** is currently active (none highlighted when viewing a **Rare Screen**, or unpinned **Settings** / **Screens List**).
  - Tapping any screen icon switches directly to that **Pinned Screen**; tapping `+` opens the **New Screen** dialog.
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

## 4. Registered Screens
- The built-in screen registry includes:
  1. **Next-Actions** *(pinned initially as default **Screen 1**; defines two **Sections**: **Pipeline**, **History**)*
  2. **Dashboard** *(pinned initially right after **Next-Actions**)*
- No **Focus Screens** are pre-seeded on fresh install or reset. User-created **Focus Screens** added via the **Bottom Bar**'s `+` button appear dynamically in the registry and default to **Selected (Bottom Bar)** on creation, participating identically in circular swipe, **Top Section Bar** auto-hide (when `0` sections exist), **Pinned Screen** reordering, **Rare Screen** swipe, and system Back routing.
- **Settings** and **Screens List** are registered management **Screens** (unpinned initially, accessible via the **Sidebar** or **Screens List**, and selectable for pinning in **Screens List**).

## 5. Screen States
- **Loading:** Shows a minimal centered progress indicator while saved navigation order and preferences load on startup.
- **Empty:** Never reaches an empty **Bottom Bar** because at least one **Pinned Screen** (falling back to **Screens List**) is always enforced.
- **Content:** Renders the active **Screen** content between the top header (+ **Top Section Bar** when applicable) and the icon-only **Bottom Bar**.
- **Error:** If saved navigation state fails to load or save, displays a concise non-blocking error message and falls back safely to the default **Pinned Screens** without crashing or losing valid records.
