# Focus Screens

## 1. Purpose
Provide a unified, user-manageable **Screen** template for user-created screens (such as **Work Projects**, **Personal Projects**, or **Hobbies**) using a simple **Screen → Tab → Sub-Tab** hierarchy to organize **Next-Actions**.

## 2. Screen Configuration & Defaults
- **Configurable Properties (Create via Bottom Bar `+`; Edit via Screens List):**
  - **Screen Name:** Required trimmed non-blank **Screen** title, case-insensitively unique across all registered **Screens** (used in headers, **Screens List**, and **Next-Actions** parent badges).
  - **Icon:** Required icon selection from the integrated searchable icon library catalog, rendered in the **Bottom Bar**, **Screens List**, and **Sidebar** / headers.
- **Fresh Install / Reset All Data:**
  - Starts with `0` pre-seeded custom screens; users create custom screens directly with just **Screen Name** and **Icon** from the **Bottom Bar**'s `+` button.

## 3. Capabilities
- **Dynamic Tab Management (`Top Section Bar`):**
  - Displays one underline tab per configured **Tab** (**Section**) in the **Top Section Bar** whenever `1` or more **Tabs** exist (always visible even with a single **Tab**, and hidden only when `0` **Tabs** exist), with a compact trailing `+` button to add a new **Tab**.
  - Tapping an inactive **Tab** switches to it; tapping the already-active **Tab** (or long-pressing any **Tab**) opens a compact contextual popup with **Rename** and **Delete**.
  - Supports **Add Tab** (required trimmed non-blank name, case-insensitively unique within that screen, selecting the new tab automatically), **Rename Tab** (updates **Top Section Bar** and linked **Next-Actions** snapshots), and **Delete Tab** (down to `0` tabs, with confirmation preserving linked **Next-Actions**, time logs, and **XP** via frozen snapshots).
- **Sub-Tabs:**
  - **Empty by Default:** Every **Tab** starts with zero **Sub-Tabs**.
  - **Permanent Buckets:** Each **Sub-Tab** is a permanent organizational bucket (no completion checkmark); only **Add**, **Rename**, and **Delete** (with confirmation) exist.
  - **Uniqueness:** Sub-tab names are trimmed, non-empty, and case-insensitively unique within the same **Tab**.
  - **Integrated Sub-Tab Strip:** When `1` or more **Sub-Tabs** exist inside the active **Tab**, displays them across the top of the workspace card as a horizontally scrollable underline tab strip with a uniform compact trailing `+` button (matching the **Tab** strip). Tapping an inactive **Sub-Tab** switches to it; tapping the already-active **Sub-Tab** (or long-pressing any **Sub-Tab**) opens a compact contextual popup with **Rename** and **Delete**.
  - **Active Sub-Tab Card:**
    - Single summary header row showing compact queued/completed/logged-time counts alongside a **`+ Next Action`** button (without repeating the active **Sub-Tab** title or inline management buttons).
    - **`+ Next Action`** opens the shared **Next-Actions** creation dialog pre-linked to that **Sub-Tab** (`<Screen Name>: <Tab> · <Sub-Tab>`).
    - **Queued Next-Actions:** Lists active (non-completed) **Next-Actions** linked to this sub-tab cleanly (position index, title, estimate, single-line criteria, and optional **Notes**); tapping navigates to **Next-Actions · Pipeline**.
    - **Completed History:** Lists completed **Next-Actions** linked to this sub-tab in reverse-chronological order cleanly (status indicator, title, right-aligned actual vs. estimated time, compact date/breakdown line, and any non-blank **Notes** visible directly without tapping); tapping a completed row opens the shared **Completed Action** detail dialog to view **Action** and **Success Criteria**, edit **Notes**, or delete the record.
  - **Delete Safety:** Deleting a custom **Screen**, **Tab**, or **Sub-Tab** does not delete its **Next-Actions**, time logs, or earned **XP**; linked **Next-Actions** retain a frozen snapshot label (e.g., `Projects: Mobile · UI`).
- **Persistence & Backup:**
  - Custom **Screens**, their **Icons**, **Tabs**, and **Sub-Tabs** persist locally across restarts and are included in full-app **JSON Backup** and **Reset All Data**.

## 4. Screen States
- **Loading:** Centered loading indicator while the **Screen**, its **Tabs**, **Sub-Tabs**, and linked **Next-Actions** load.
- **Empty:**
  - When `0` **Tabs** exist, displays a concise empty state (`No tabs yet`) prompting the user to add their first tab (`+ Add Tab`).
  - When an active **Tab** has zero **Sub-Tabs**, displays a concise empty state (`No sub-tabs yet`) prompting the user to add their first sub-tab (`+ Add Sub-Tab`).
  - When an active **Sub-Tab** has zero queued or completed **Next-Actions**, displays a concise empty note (`No Next Actions yet.`) inside the card.
- **Content:** Renders the active **Tab** strip (with trailing `+` and tap/long-press popup) and integrated **Sub-Tab** workspace card with queued & completed **Next-Actions** cleanly on `720 × 1080` without clipping or inline management clutter.
- **Recoverable Error:** Shows a concise non-blocking inline error message with retry on load failure, and preserves dialog inputs alongside an inline error message if saving or deleting fails.
