# Next-Actions Pipeline — Discussion & Decisions Record

> **Status:** Temporary discussion & decision log (`temp/next-actions-pipeline-discussion.md`, following up on [next-action.md](next-action.md)).  
> **Scope:** Captures the 2026-12-17 design discussion and user choices. Not yet promoted to `state/` and no code or `state/` changes have been made.

---

## 1. Core Concept: Next-Actions Pipeline Screen

- **Dedicated Execution Screen (`Top Section Bar`: `Pipeline` | `History`):**
  1. **`Pipeline` Section (Active Queue):**
     - Styled and behaved like a single-threaded queue / pipeline.
     - **Position = Priority:** Every active item's position in the queue (`1..N`) *is* its priority.
     - **Strict Head-of-Queue Execution (`#1` Only):** Only the item at priority **`#1`** can be checked off / marked as completed. Lower items cannot be cherry-picked without explicitly promoting them first.
     - **Fast Reprioritization Controls:**
       - **Direct Priority Jump:** Select an item $\rightarrow$ open priority number input $\rightarrow$ enter a valid position (`1..N`, bounded by current queue length) $\rightarrow$ press Enter to move it straight to that slot (e.g., `#5`).
       - **Relative / Endpoint Moves:** Also support **Move Up / Move Down** (`±1`), **Move to Top (`#1`)**, and **Move to Bottom (`#N`)**.
     - **Quick Standalone Creation:** Includes a **Slice / Add** action using the same fast-fill compose flow (defaulting `Parent = None`).
  2. **`History` Section (Completed Next-Actions Log):**
     - Because Next Actions are independent of their parents (including standalone actions and items whose parent was later deleted or cleared), all completed Next Actions remain viewable in one dedicated **History** tab on the Next-Actions screen itself.
     - **7-Day Grouped Window (`Dashboard · Activity History` pattern):** Loads an initial `7`-day window (`Today` through `6` days prior) grouped reverse-chronologically under calendar date headers (`Today`, `Yesterday`, `<Date>`), with a bottom **`Load earlier`** action extending lookback in `7`-day chunks so long-term history stays fast on `720 × 1080`.
     - Each completed row displays `✓` Action text, actual time taken (`+15m + 30m = 45m` vs. estimate), parent context badge (or `Standalone` / frozen snapshot label if parent was removed), and tap-to-inspect details (including Success Criteria).

---

## 2. Mandatory Anatomy of a Next-Action Item

1. **Clear Action (`verb / process`):** Multi-line text area describing the concrete physical action.
2. **Clear Success Criteria:** Multi-line text area defining what "done" looks like for this slice.
3. **Time Estimate:** Strictly capped to four quick pills—**`15m`**, **`30m`**, **`45m`**, **`60m`**—enforcing small, single-sitting actions.
4. **Actual Time Taken History:** Incremental session log attached to the item (e.g., `+15m`, `+20m`, `+30m`, ...).
5. **Parent (Optional):** Link to a parent entity (e.g., a Responsibility `Task` or `Routine`, `Scratchpad Entry`, or later `Lesson` / `Growth` item), or **`None` (standalone)** when created without a parent.

---

## 3. Core Workflows

### A. Slicing & Quick Capture
- **From a Parent (e.g., `Responsibilities`):** Pressing **Slice** opens a fast-fill compose flow pre-linked to that parent (acting as a relevance anchor), inserts at the bottom of the queue by default (or lets the user assign an initial priority), and allows rapid completion of the mandatory fields.
- **Without a Parent (Standalone):** Users can also add a Next Action directly without a parent, ideally using the **same Slice / quick-compose workflow** so creation feels uniform and fast.
- **From an `Item Step`:** Slicing an existing `Item Step` (e.g., inside `Steps Overlay`) is supported as well—recommended behavior is to pre-fill the `Action` text from the step and link `Parent` to the **root parent entity** (rather than the step ID) so history stays intact if steps are edited or cleared.

### B. Execution & Timebox Recovery (Overrun Handling)
- Work on `#1`.
- **If underestimated / unfinished:** Log the actual time spent (e.g., `+30m`) as partial progress and **demote / move the item back in the queue** so `#2` steps into `#1` immediately.
- **When completed (`#1` only):** Mark as completed (capturing any final time block), remove from the active queue, move into **Next-Actions · `History`**, log to **Dashboard** (`What I Did Today` / `Activity History`), and surface the completed Next-Action record inside its linked parent (if it has one) for review and history.

---

## 4. XP Philosophy

- **Proportional to Time Spent:** Reward real execution time (`+15m`, `+20m`, etc.) so partial progress and final completion are valued fairly by effort/duration.
- **No Special Completion Pedestal:** Marking an item complete should **not** carry a special bonus that outweighs time spent (preventing artificial splitting of a `60m` task into four `15m` completions just to farm completion XP).
- **Slicing / Adding vs. Doing:** Different XP tiers apply across **Adding/Slicing** (e.g., small fixed framing reward or `0 XP`), **Partial Progress** (time-proportional), and **Completion** (time-proportional for the final stretch, without privileged bonus). *(Exact numeric rates to be finalized during `Phase A` spec promotion.)*

---

## 5. UI/UX Architecture & Parent Integration (`720 × 1080`)

- **Unified Parent Inspector (`Steps` | `Next Actions`) Instead of Fragmented Modals:**
  - Upgrade the existing full-screen `StepsOverlay` into a unified **Item Inspector** with two tabs (**`Steps`** | **`Next Actions`**) and a shared header (`Parent Title` + **`+ Slice`** button).
  - Keeping `Steps` and `Next Actions` in separate tabs avoids keyboard collision on `720 × 1080` between the sticky `Steps` bottom input bar and the Next-Actions history list.
- **Discoverability for General Users (Beyond Long-Press):**
  - Long-press remains supported as a fast shortcut, **not** the sole entry point.
  - **`Responsibilities` (`Tasks` & `Routines`):**
    - *Recommended UX:* Tapping a row opens the unified **Item Detail / Inspector** view (showing Title, Notes, metadata chips, **`Edit`**, **`Slice`**, **`Steps`**, and **`Next Actions`**) rather than jumping straight into a raw form modal. *(Alternatively, if keeping `Tap = Edit Dialog`, expose **`Slice`** in the row/dialog and make the combined count pill—e.g. `2 steps · 3 done (1h 15m) ›`—directly tappable to open the Inspector.)*
  - **`Scratchpad` (Pen-and-Paper Minimalism):**
    - Keep rows pure (`<timestamp/checkbox> <multi-line text>`), adding at most one subtle, **tappable** muted metadata tag when sub-items exist (e.g. `2 steps · 1 done · 30m ›`) to open the Inspector alongside long-press.
    - Place **`Slice`** inside the single-tap Edit dialog right next to **`Move`** (`Slice` | `Move` | `Delete`), keeping the writing stream clutter-free.
- **Layout of the `Next Actions` Tab Inside a Parent:**
  - **Roll-up Header:** e.g. `2 completed · 1h 15m invested` + **`+ Slice`** action.
  - **Active / Queued Section (if any):** Shows `#<priority>` badge, Action text, `Est <X>m`, and accumulated partial time (`+<Y>m so far`); tapping navigates to that item in **Next-Actions · `Pipeline`**.
  - **Completed History Section (reverse-chronological):**
    - Line 1: `✓` + **Action text**
    - Line 2: `45m actual (15m + 30m) · Est 30m · Dec 17`
    - Line 3 (muted, compact/expandable): `Criteria: <success criteria>`
- **Lifecycle Edge Cases:**
  - **`Scratchpad` $\rightarrow$ `Move` to `Responsibilities`:** Automatically re-links all queued and completed Next Actions from that `Scratchpad Entry` onto the newly created `Task` or `Routine` (matching `Item Steps` behavior).
  - **Parent Deleted or `Scratchpad Clear All`:** Next Actions, time logs, and XP remain intact; store a frozen parent label snapshot (e.g., `From: "<old title>"`) so the **Next-Actions · `History`** tab stays meaningful.

---

## 6. Key Architectural Decisions Made in This Discussion

1. **Standalone Next Actions Allowed:**
   - Yes—Next Actions can be created **with no parent**, while keeping the **Slice-style quick-fill workflow** as the ideal creation path.
2. **Parent & Next-Action Independence:**
   - Parent entities and Next Actions must work **as independently as possible**:
     - Completing a Next Action does **not** auto-complete or mutate the parent's completion status.
     - Deleting a parent does **not** break or wipe Next-Action history/XP (all records also live permanently in **Next-Actions · `History`**).
     - The primary reason to link a parent is **relevance context during execution** and **history/review visibility** inside the parent (e.g., reviewing past completed Next Actions under a `Responsibilities` item).
3. **Relationship to `Item Steps` (`steps.md`):**
   - Pipeline execution overlaps with `Item Steps` on `Responsibilities · Tasks`; keeping `Item Steps` primarily for reusable checklists (`Routines`) and rough outlining (`Scratchpad`), while allowing `Item Steps` to be **Sliced** into the pipeline, avoids double maintenance.
4. **Phased Parent Scope:**
   - Model the parent link generically (`targetType + targetId`, nullable for standalone items) so any screen can opt in later.
   - Start initial rollout focused on **`Responsibilities`** and **`Scratchpad`** (+ their **`Item Steps`**) + **Standalone**, keeping future expansion open for **`Growth`** and **`Hobbies` (`Lessons`)** without requiring upfront edits across every screen.
5. **App Simplification Deferred:**
   - What existing screens or features to remove/simplify is **out of scope / irrelevant for this change** and will be tackled separately later.

---

## 7. Open Details to Lock Before Spec Promotion (`Phase A`)

- Exact XP formula (e.g., `XP` on slice/create vs. exact `XP per minute` or `XP per 15m` logged).
- Completion time prompt on `#1` (e.g., quick `+15m / +30m / custom / +0m if already logged` vs. always entering final minutes).
- Exact behavior on `Item Steps` when sliced (whether the source step remains as a checked outline item, shows an `"in pipeline"` badge, or is removed like `Move`).
- Exact `Bottom Bar` placement for the new **Next-Actions Pipeline** screen and whether `Tap` on `Responsibilities` rows opens the unified Detail view directly vs. keeping the current Edit dialog + tappable pill.
