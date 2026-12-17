# Next-Action System — Evolving Design Proposal

> **Status:** Temporary working design note (`temp/next-action.md`).  
> **Scope:** Exploratory architecture for a future evolution of **System - NP**—only promoted into `state/` and implemented if/when explicitly decided later. *(Database migrations are out of scope for now while iterating without production user data.)*

---

## 1. Core Shift: High-Level Actions $\rightarrow$ Next-Actions

All existing **Screens** in **System - NP** can be viewed through one unifying lens: each screen manages a specific kind of **High-Level Action** (habits/routines, one-off tasks, workout routines, hobby lessons, upskilling topics, ventures, recurring bills, relationship catch-ups, etc.).

Right now, only `Scratchpad Entries`, `Tasks`, and `Routines` support sub-steps (`Item Steps`), and execution happens separately inside each screen.

Under the **Next-Action** model:
- **Every High-Level Action entity can have `1..N` associated `Next-Actions`** (just as tasks/scratchpad items have steps today).
- **Execution is centralized into a single pipeline**, rather than forcing you to scan 9–12 screens when deciding what to do next (especially on waking up in the morning or after a nap).

---

## 2. Anatomy of a `Next-Action`

Every `Next-Action` must satisfy three invariants:

1. **Intentional (Parent-Linked):**
   - Explicitly attached to a parent **High-Level Action** (e.g., *Task*, *Routine*, *Workout*, *Hobby Lesson*, *Venture*, *Bill*, *Person*, or *Scratchpad* promotion).
   - Always displays the **parent's title/context** alongside the action so you never lose sight of *why* you're doing it.
2. **Scoped (Bounded in Size & Effort):**
   - **Duration (`min`):** Concrete single-sitting time estimate (e.g., `2m`, `8m`, `10m`, `30m`).
   - **Energy Required:** Effort/focus tag (e.g., `Low`, `Medium`, `High`, or numeric effort tier) so tired states never get ambushed by heavy work.
3. **Queued or Strictly Scheduled:**
   - Participates in explicit ordering/timing rules so the system presents **one clear item at a time** rather than an overwhelming wall of choices.

---

## 3. Core Queueing & Scheduling Workflows

### A. The Main `Next-Action` Queue *(Flexible Single-Threaded Belt)*
- One unified queue pulling **Next-Actions** across screens.
- **Top item = current single focus** (showing action text, parent context, `Duration`, and `Energy`).
- **Energy adjustment without guilt:** If the top item exceeds your current energy, you can **move it later** in the queue (pushing down / swapping) so an appropriate item steps up—preserving momentum instead of forcing an unsustainable plan.
- **One at a time:** You execute the head item, mark it **Done**, and the next item slides into focus (syncing completion/progress back to the parent High-Level Action where applicable).

### B. Split & Reschedule Workflow *(Handling Oversized Actions)*
- **Scenario:** You identify a `40 min` Next-Action, but right now you only have `10 min` (or limited energy).
- **Workflow:**
  1. Trigger **Split** on the `Next-Action`.
  2. Divide it into **`10 min`** *(do right now / keep at head of queue)* and **`30 min`** *(remainder)*.
  3. Keep the `10 min` slice on the active queue and **defer/schedule** the `30 min` slice for another time (later today, a specific future date, or downstream in the queue).
- **Result:** Forward progress happens immediately with zero all-or-nothing paralysis.

### C. Strict / Calendar-Like Scheduling *(The "Washing Machine" Pattern)*
- **Scenario:** You run a `2 min` action (loading the washing machine), which creates a mandatory follow-up `30 min` later (check machine & spend `8 min` hanging clothes to dry). Unlike flexible backlog work, **this cannot sit passively at the bottom of a queue—if ignored, clothes stink.**
- **Workflow:**
  - Support **Strict Time-Bound Scheduling** alongside the flexible queue:
    - Triggered either as a **chained follow-up** from an action you just started (*"Remind/schedule follow-up in +30m for 8m"*) or as a **fixed clock-time slot**.
    - Carries a hard timestamp (`HH:mm` / relative `+N min`) rather than soft queue order.
  - **Priority Preemption:** When a strictly scheduled `Next-Action` becomes due (or within its lead window), it **cuts to the front / surfaces urgently** (and ideally fires a local notification/alarm) ahead of flexible queued items.

---

## 4. Mapping Existing App Entities to High-Level Actions *(Draft)*

| Screen / Entity | High-Level Action Example | Example `Next-Actions` |
|---|---|---|
| **Responsibilities** (`Task`, `Routine`) | *"File taxes"*, *"Morning reset"* | `10m Low: Gather PDFs`, `15m High: Submit form` |
| **Scratchpad** (`Scratchpad Entry`) | Raw capture hopper | Quick promotion into a scoped `Next-Action` (linked or standalone) |
| **Movement** (`Running`, `Workout Queue`) | *"Strength Push"*, *"Zone-2 Run"* | `2m Low: Shoes + warm-up`, `35m High: Push routine` |
| **Hobbies** (`Lesson Queue`) | *"Music — Chord transitions"* | `10m Med: Slow metronome drill (60 BPM)` |
| **Growth** (`Learning Topic`, `Venture`, `Cert`) | *"Get a job"*, *"Ship prototype"* | `10m High: Rewrite 2 resume bullets` |
| **Finances** (`Recurring Bill`, `Account`) | *"Electricity bill"* | `5m Low: Pay bill before due day` *(strictly dated)* |
| **People** (`Person`, `Occasion`) | *"Catch up with Mom"* | `10m Low: Call / message check-in` |
| **Food / Me** | Meal prep / checkup | `10m Low: Log weight`, `15m Med: Prep lunch` |

---

## 5. Triggered Next-Action Automations *(Speculative)*

Simple 1-hop **Event $\rightarrow$ Action** wiring (Factorio-style inserters / habit stacking) without building a complex scripting engine:

- **Supported Events:** `On Start` or `On Complete` of a `Next-Action` / High-Level Action.
- **Supported Outcomes:**
  1. **Delayed Strict Follow-Up:** e.g., Starting `"Load washing machine (2m)"` $\rightarrow$ strictly schedules `"Unload & hang laundry (8m)"` for `now + 30 min`.
  2. **Time-Window / Habit-Stack Pull:** e.g., During that `30 min` wait—or right after completing `"Breakfast"` or `"Running"`—pull the top eligible `Next-Action` from a target screen/queue (`Hobbies`, `Growth`, `Movement`, `Mind & Journal`), optionally capped by remaining wait duration (`<= 25m`) and current energy.
- **Guardrails Against Over-Automation:**
  - **Keep rules strictly 1-hop** (no tangled multi-branch scripts to maintain/debug).
  - **Prevent phantom queue bloat:** Prefer **`Prompt / 1-Tap Confirm`** (or an explicit `Auto` vs. `Ask` flag per rule) so your mind still approves the energy budget before items flood the main queue.

### Textual "Wiring Canvas" DSL *(Alternative to Drag-and-Drop Graph UI)*
Instead of building a heavy visual node/belt editor on a `720 × 1080` phone, a compact declarative **Wiring DSL** acts as the factory blueprint:
- **Conceptual shape:** Flat `when <event> -> <action>` rules (not a Turing-complete scripting language):
  ```text
  on start(responsibilities:"Wash clothes") -> schedule("Unload laundry", +30m, strict)
  on start(responsibilities:"Wash clothes") -> pull(hobbies, max=25m)
  on complete(food:breakfast)               -> pull(responsibilities, energy<=med)
  on complete(movement:running)             -> queue(movement:mobility.next)
  ```
- **Design guardrails if ever built:**
  - **Pure & declarative:** Flat rule list parsed in pure Kotlin (easy to validate, preview, export in JSON Backup, and unit test).
  - **Cycle-safe:** Automated actions do *not* recursively fire other rules (1-hop guarantee).
  - **Rename-safe + phone-friendly:** Use tap-to-pick chips/IDs in a lightweight builder that *renders* as readable DSL text (and allows raw text edit/paste for power use), avoiding fragile string matching or thumb-typing syntax errors.

---

## 6. Calendar / Timeline Visualization *(Projection vs. Manual Edits)*

An in-app day timeline (or lightweight open-source Compose calendar/timeline view) can visualize how Today's strict items and flexible queued items fit into the remaining hours:

- **Queue + Strict Rules Remain the Single Source of Truth:**
  - **Strict items** (e.g., `1:55 PM Unload laundry`) anchor at their fixed clock timestamp.
  - **Flexible queued items** are **projected forward sequentially from `Now`** around strict anchors based on their `Duration`, showing realistically whether Today's belt fits before sleep without manual calendar micromanagement.
- **Read-Only Projection vs. Editable Timeline:**
  - **Recommended default: Read-only timeline projection** (or tap-to-edit item properties directly) — avoids brittle two-way calendar sync or cascade-rescheduling bugs when you take a break.
  - **If manual drag/pin on the timeline is added later:** Dragging a flexible item to a clock slot simply promotes it to a **strict-pinned time**, rather than maintaining a separate duplicate calendar store.
  - **External device calendars (if ever integrated):** Prefer **one-way read** of external busy blocks (so the pipeline routes around meetings) or **one-way read-only export** rather than two-way sync.

---

## 7. Patterns & Open Questions to Explore in Real-Life Usage

1. **Flexible Queue vs. Strict Schedule UI:** Should strictly scheduled items live at the top of the same unified Queue view (pinned by time countdown / urgency) with a distinct visual treatment, or have a dedicated **Timed / Upcoming** strip above the flexible belt?
2. **Cold-Start / Morning & Post-Nap Entry:** When opening the app groggy, should there be a 1-tap **"Current Energy (`Low / Med / High`) + Available Time (`10m / 20m / 45m+`)"** filter that automatically surfaces the best matching head item?
3. **Chained Follow-Ups (`2m` $\rightarrow$ wait `30m` $\rightarrow$ `8m`):** Should a High-Level Action support simple **delayed recipes** (e.g., completing Step 1 auto-schedules Step 2 at `now + 30m`), or just a fast *"Follow up in +N min"* action when completing/starting any item?
4. **Notification & Overdue Behavior:** How intrusive should strict-scheduled reminders be on Android (standard notification vs. persistent/high-priority reminder until acknowledged), and what happens if a strict item is missed?
5. **Auto-Pull vs. Manual Pull:** Should completing the active `Next-Action` of a parent (like a `Lesson` or `Task`) automatically pull the parent's next queued step onto the main belt, or wait for you to pull it during planning/review?
6. **Additional real-life workflows to capture as discovered:** *(Add concrete daily friction cases here as they come up—e.g., batching errands when leaving home, recurring chores with cooldowns, energy-recovery triggers after deep work, etc.)*

---

## 8. Anti-Bloat Guardrail ("Don't Build Premium Todoist")

The further we speculate (DSL + timeline calendar + universal rule engine), the closer this drifts toward a generic bloated Todoist clone—where maintaining the tool becomes heavier than doing the work.

- **What actually beats Todoist for this app's purpose:**
  - Todoist gives you **lists, filters, due dates, and calendars**, which still dump 20 tasks on screen at once and force your brain to decide while groggy or tired.
  - **System - NP's edge** is *subtraction*, not more features: **1 scoped (`<= 20m`) item at the top**, matched to your energy, tied directly to your existing life stations (`Movement`, `Food`, `Hobbies`, `Growth`, `People`, `Responsibilities`), with zero guilt when pushing heavy work down.
- **Practical staging if ever built:**
  - **First (High signal, tiny scope):** Simple single-focus **Next-Action Queue** (`Duration` + `Energy` + parent context + `Split`) + optional strict timed follow-up (`+30m`).
  - **Defer until actually needed in daily use:** Timeline calendar UI, Wiring DSL, and cross-screen auto-pull scripting.
