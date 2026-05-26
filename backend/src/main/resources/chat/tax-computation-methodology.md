# How StateTrack computes tax (Tax Buddy reference)

StateTrack is a multi-state work-log app. Tax is computed in `TaxComputationService` from the user's **tax profile**, **work day entries**, and **database rules** (federal brackets, state rules, reciprocity). This is an educational model for the app—not IRS filing software.

## Inputs required

1. **Tax profile** for the year: home state, filing status (SINGLE, MFJ, MFS, HOH), dependent count.
2. **Work day entries** linked to that profile: date range, state worked, income amount per entry.
3. If either is missing, compute fails or returns no data.

## Step 1 — Gross income

- Sum income from all work day entries for the profile/year.
- Group entries by **work state** (state where work was performed).
- **Days worked** per state = calendar days spanned from min entry date to max entry date in that state (inclusive).

## Step 2 — Federal tax

- Apply **federal marginal brackets** for the tax year and filing status to **total gross income** (nationwide, not per state).
- Each bracket: taxable amount in bracket × rate, summed.
- `federal.totalFederalTax` and bracket breakdown are in compute JSON.

## Step 3 — State tax (per state with work)

For each state that has work day income:

1. **Filing threshold**: If days worked &lt; `filingThresholdDays` from `state_tax_rules`, state tax is **zero** and `belowThreshold` is true (no filing obligation in app model).
2. **Bracket type** from rules:
   - **NONE**: no state tax.
   - **MARGINAL**: state brackets (like federal) on state taxable income.
   - **FLAT**: flat rate × taxable income.
3. **State taxable income** = state income − standard deduction (by state/year/filing status) − (dependent exemption × dependent count from profile).
4. **State tax before credits** = tax from brackets or flat rate.

Non-home states are listed as work states. Home state is computed separately for reciprocity.

## Step 4 — Reciprocity credits (home state)

- If home state has reciprocity agreements with work states, **credits** reduce home state tax for tax paid to work states.
- Credit types: **FULL** (credit = tax paid to work state) or **PARTIAL** (50% of tax paid to work state).
- `reciprocityCredits` array in compute JSON explains each credit.
- Home state's `stateTaxAfterCredits` reflects credits; work states keep tax before credits.

## Step 5 — Totals

- `totalStateTaxBeforeCredits` = sum of each state's tax before credits.
- `totalReciprocityCredits` = sum of reciprocity credit amounts.
- `totalStateTaxAfterCredits` = total state before credits − reciprocity credits.
- **`totalTax`** = federal tax + `totalStateTaxAfterCredits`.
- **`overallEffectiveRate`** = totalTax ÷ totalGrossIncome.

## How to explain to users

- Always call **get_tax_compute** for their dollar amounts for a year; never invent amounts.
- Use the methodology above to explain **why** (thresholds, brackets, reciprocity, which state income matters).
- For "why is state X zero?" check `belowThreshold`, `bracketType` NONE, or missing brackets in data.
- For legal filing advice, say: consult a tax professional; StateTrack is a tracker.
