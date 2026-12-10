# Finances

## 1. Purpose
Provide a lightweight, local-first view of personal **Financial Accounts**, dated **Balance Snapshots**, **Recurring Bills**, and **Survival Runway** / **FI Target** progress—without tedious daily micro-expense tracking—while surfacing bill reminders and activity on **Dashboard**.

## 2. Screen Placement & Structure
- **Placement:** **Rare Screen** (not pinned initially to the **Bottom Bar**; accessible anytime via **Screens List** and pinnable by the user).
- **Sections (`Top Section Bar`):**
  1. **Overview:** Read-only summary of Total Liquid (`Bank / Cash` + `Savings`), Total Invested / Assets, Total Liabilities (`Debt`), Net Worth (`Total Assets − Total Liabilities`), **Monthly Survival Burn**, **Survival Runway** in months, and optional **FI Target** progress, alongside a **Baseline Settings** editor (`Currency`, optional **Monthly Living Essentials**, optional **FI Target**).
  2. **Accounts:** Manage **Financial Accounts** categorized as `Bank / Cash`, `Savings`, `Investments`, or `Debt / Liability`, each holding dated **Balance Snapshots** (newest date first, with latest-updated tie-breaker driving **Overview**).
  3. **Bills:** Manage **Recurring Bills** (`Monthly`, `Quarterly`, `Yearly`), normalized monthly cost, optional due day of month (`1–31`), current-cycle paid status (**Mark Paid** / **Undo**), and active/paused toggle.

## 3. Capabilities
- **Currency Selection:**
  - Defaults to `INR (₹)`, with configurable switch across common currencies (`INR ₹`, `USD $`, `EUR €`, `GBP £`).
- **Financial Accounts & Balance Snapshots:**
  - Account fields: required `Name` (non-blank), `Account Category` (`Bank / Cash`, `Savings`, `Investments`, `Debt / Liability`), and optional `Notes`. Supports Add, Edit, and Delete (with confirmation; deleting an account deletes its snapshots and deducts their earned **XP**).
  - Snapshot fields: non-negative numeric amount, editable calendar `Date` (defaults to Today), and optional `Note`. Supports Add, Edit, and Delete (with confirmation).
  - Recording a new **Balance Snapshot** awards `25 XP` (deleted snapshots deduct `25 XP`; editing never double-counts **XP**).
- **Recurring Bills & Current-Cycle Payments:**
  - Bill fields: required `Name` (non-blank), positive numeric `Amount`, **Billing Cycle** (`Monthly`, `Quarterly`, `Yearly`), optional `Due Day` (`1–31`, clamped safely to month length on shorter months), `Active` toggle, and optional `Notes`. Supports Add, Edit, and Delete (with confirmation).
  - Monthly equivalent burn per active bill:
    - `Monthly`: full amount (`amount`)
    - `Quarterly`: `amount / 3`
    - `Yearly`: `amount / 12`
  - **Current-Cycle Payment:** Marking an active bill paid records a **Bill Payment** for the current billing period (month for `Monthly`, quarter for `Quarterly`, calendar year for `Yearly`), dated Today, awarding `25 XP` (at most one **Bill Payment** per cycle period). Undoing the payment or deleting the bill removes the corresponding **Bill Payment** records and deducts their `25 XP`.
- **Survival Baseline, Runway & FI Summary:**
  - User may configure optional **Monthly Living Essentials** (non-negative estimate for food/utilities/variable needs beyond recurring bills) and an optional positive **FI Target**.
  - **Monthly Survival Burn** = `(sum of monthly equivalents of active Recurring Bills) + Monthly Living Essentials`.
  - **Survival Runway** = `Liquid Balance ÷ Monthly Survival Burn` (shown in months when `Monthly Survival Burn > 0`).
  - **FI Progress** = `Net Worth ÷ FI Target` (shown when **FI Target** is configured).
- **Boundary with Me:**
  - Financial **Financial Accounts** and **Balance Snapshots** belong exclusively in **Finances** rather than **Me**.
- **Dashboard Integration:**
  - **Balance Snapshots** and **Bill Payments** dated Today feed **Dashboard · What I Did Today** (`25 XP` each), tapping jumps to **Finances** (`Accounts` or `Bills`).
  - Whenever at least one active **Recurring Bill** with a `Due Day` is unpaid for the current cycle and is due within the next `3` calendar days (including Today or already past its due day earlier in the current cycle), **Dashboard · Up Next Today** shows **one consolidated cue** (`Finances`) opening **Finances · Bills**.

## 4. Screen States
- **Loading:** Displays a centered progress indicator while **Financial Accounts**, **Balance Snapshots**, **Recurring Bills**, **Bill Payments**, and **Finances** settings load.
- **Empty:** Shows concise guidance and Add actions when no **Financial Accounts** or **Recurring Bills** exist yet (and a clear baseline summary prompt in **Overview**).
- **Content:** Renders currency formatting, metrics cards, account snapshots, and bill lists cleanly within `720 × 1080` without clipping.
- **Recoverable Error:** Shows a non-blocking inline error message with retry on load failure without losing stored records, and preserves dialog inputs alongside an inline save error if saving fails.
