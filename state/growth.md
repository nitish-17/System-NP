# Growth

## 1. Purpose
Provide a focused home for ongoing technical **Upskilling**, entrepreneurial **Ventures**, and **Certs & Talks** milestones so deliberate skill building, experiments, and speaking/certification goals feed cleanly into daily reflection and **Dashboard** progression.

## 2. Screen Placement & Structure
- **Placement:** **Rare Screen** (not pinned initially to the **Bottom Bar**; accessible anytime via **Screens List** and pinnable by the user).
- **Sections (`Top Section Bar`):**
  1. **Upskilling:** Manage **Learning Topics** and dated **Study Sessions**.
  2. **Ventures:** Track entrepreneurial **Ventures** (`Idea`, `Active`, `Paused`, `Shipped`) alongside dated **Venture Updates**.
  3. **Certs & Talks:** Track certifications and talks / workshops (`Planned`, `Preparing`, `Done`).

## 3. Capabilities
- **Upskilling (`Learning Topics` & `Study Sessions`):**
  - **Learning Topic** fields: required `Title` (non-blank), `Status` (`Queued`, `In Progress`, `Completed`), optional `Reference` (book, course, URL label, or note), and optional `Notes`. Supports Add, Edit, status changes, and Delete (with confirmation).
  - **Study Session** fields: editable calendar `Date` (defaults to Today), optional positive `Duration` (`min`, `1–1440`), optional `Topic Title`, and optional `Notes`. Supports Add, quick **"Log Session"** pre-filled from any active topic, Edit, and Delete (with confirmation).
  - Creating a new **Study Session** awards `50 XP` (deleted sessions deduct `50 XP`; editing never double-counts **XP**).
- **Ventures & Venture Updates:**
  - **Venture** fields: required `Title` (non-blank), `Status` (`Idea`, `Active`, `Paused`, `Shipped`), optional `Next Step`, and optional `Notes`. Supports Add, Edit, and Delete (with confirmation; deleting a **Venture** removes its associated **Venture Updates** and deducts their **XP**).
  - **Venture Update** fields: dated `Summary` (required non-blank note) with editable `Date` (defaults to Today) and optional `Time Spent` (`min`, `1–1440`) or notes, triggered quickly via **"Log Progress"** on any **Venture** or from the recent updates list.
  - Creating a new **Venture Update** awards `50 XP` (deleted updates deduct `50 XP`; editing never double-counts **XP**).
- **Certs & Talks:**
  - Fields: required `Title` (non-blank), `Kind` (`Certification`, `Talk / Workshop`), `Status` (`Planned`, `Preparing`, `Done`), optional `Target Date`, optional `Notes`, and `Completed Date` (automatically set to Today when marked `Done`, cleared if reverted from `Done`).
  - Supports Add, Edit, status transitions (`Mark Done` / `Reopen`), and Delete (with confirmation).
  - Marking a **Cert / Talk** `Done` awards `50 XP` (reopening or deleting a `Done` item deducts that `50 XP`; editing an already-`Done` item never double-counts **XP**).
- **Dashboard Integration:**
  - **Study Sessions**, **Venture Updates**, and **Certs & Talks** completed on Today's calendar date feed **Dashboard · What I Did Today** (`50 XP` each), tapping navigates directly to **Growth** (**Upskilling**, **Ventures**, or **Certs & Talks**).
  - Whenever zero **Growth** activity is logged Today **and** at least one actionable Growth focus exists (`In Progress` **Learning Topic**, `Active` **Venture**, or non-`Done` **Cert / Talk** with `Target Date` on or within `7` days from Today), **Dashboard · Up Next Today** shows **one consolidated cue** (`Growth`) navigating to the most relevant **Growth** **Section** (prioritizing imminent `Certs & Talks`, then `Active` **Ventures**, then `In Progress` **Upskilling**), clearing immediately once any Growth entry is logged Today.

## 4. Screen States
- **Loading:** Displays a centered loading indicator while **Learning Topics**, **Study Sessions**, **Ventures**, **Venture Updates**, and **Certs & Talks** load.
- **Empty:** Shows concise guidance and Add actions when a **Section** (**Upskilling**, **Ventures**, or **Certs & Talks**) has no entries yet.
- **Content:** Renders structured lists, status tags, and quick logging actions cleanly within `720 × 1080` without clipping.
- **Recoverable Error:** Shows a non-blocking inline error message with retry on load failure without discarding stored records, and preserves dialog inputs alongside an inline save error if saving fails.
