# Screens List

## 1. Purpose
Serve as the central directory for browsing all registered **Screens**, launching any **Screen** directly, editing/deleting user-manageable **Focus Screens**, choosing which **Screens** appear in the **Bottom Bar**, and ordering **Pinned Screens** (which also determines **Screen 1**).

## 2. Layout & Grouping
- **Two Grouped Sections:**
  - **Top Section — Rare Screens:** Lists all currently unpinned **Screens** (including unpinned starter/feature screens and **Settings** if unpinned).
  - **Bottom Section — Selected (Bottom Bar):** Lists all currently **Pinned Screens** in their exact **Bottom Bar** order (**1**, **2**, ...), clearly indicating which one is **Screen 1**.
- **Pinnable Scope:** Every registered **Screen** — including **Settings** and **Screens List** itself — can be pinned or unpinned.
- *(Creating a new **Focus Screen** is accessed from the fixed trailing `+` button in the persistent **Bottom Bar** rather than a separate button inside **Screens List**.)*

## 3. User Actions
- **Open Screen:** Tapping a **Screen** row opens that **Screen** immediately.
- **Edit Screen:** Every custom **Screen** exposes an **Edit** action to update its **Name** and **Icon**, immediately updating the **Bottom Bar**, **Screens List**, and active **Next-Actions** parent badges.
- **Delete Screen:** Every custom **Screen** exposes a **Delete** action with confirmation explaining that its **Tabs** and **Sub-Tabs** will be removed while preserving linked **Next-Actions**, time logs, and earned **XP** via frozen snapshot labels. (If the deleted screen was the sole **Pinned Screen**, **Screens List** becomes the single **Pinned Screen** automatically.)
- **Pin Screen:** Tapping the pin action on a **Rare Screen** moves it to the end of the **Selected (Bottom Bar)** list and adds its icon to the **Bottom Bar**.
- **Unpin Screen:** Tapping the unpin action on a **Pinned Screen** moves it back to **Rare Screens** and removes it from the **Bottom Bar**, subject to the minimum-one invariant:
  - At least one **Screen** must remain pinned at all times.
  - If the user unpins the last remaining pinned **Screen** other than **Screens List**, **Screens List** is automatically pinned as the single remaining **Bottom Bar** item.
  - If **Screens List** is the sole **Pinned Screen**, it cannot be unpinned until another **Screen** is pinned.
- **Reorder Pinned Screens:** Each **Pinned Screen** provides simple move-up and move-down controls to adjust its position in the **Bottom Bar** (updating **Screen 1** when position 1 changes).
- **Persistence:** Every pin, unpin, and reorder change is applied immediately to the **Bottom Bar** and persisted locally across app restarts.

## 4. Screen States
- **Loading:** Displays a compact loading indicator while reading saved pin state and order.
- **Empty:** If every **Screen** is pinned, the **Rare Screens** section shows a concise empty note (e.g., *"All screens are pinned to the bottom bar"*). The **Selected (Bottom Bar)** section is never empty.
- **Content:** Displays the scrollable two-section list (**Rare Screens** above, **Selected (Bottom Bar)** below) sized cleanly for `720 × 1080`.
- **Error:** If reading or saving screen configuration fails, shows an inline error banner with retry and preserves the last valid in-memory configuration.
