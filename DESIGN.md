# Bank Statement Generator — Design System

## Direction

This looks like an Indian bank passbook statement because the
date/particulars/debit/credit/balance grid with a corporate header block is
the most universally recognizable bank statement format, anchoring legitimacy
through familiarity rather than decoration.

## Brand

- Name: Statement
- Slug: statement
- Tagline: Real-looking bank statements from real data.
- Voice in three adjectives: precise, neutral, functional.

## Tokens (primitive → semantic → component)

Primitives (desiigna palette):

| Token | Value | Role |
|---|---|---|
| `--ink-900` | #141311 | primary text |
| `--paper-100` | #F6F2E9 | page background |
| `--ember-500` | #FF4D1C | primary action / accent |
| `--slate-600` | #5B6470 | secondary / muted text |
| `--slate-300` | #C9D1DE | borders, hairlines |
| `--slate-100` | #EEF2F6 | raised surfaces |

Semantic:

| Token | Derived from | Use |
|---|---|---|
| `--color-text` | ink-900 | body text |
| `--color-text-muted` | slate-600 | labels, captions |
| `--color-border` | slate-300 | input borders, table hairlines |
| `--color-surface` | paper-100 | page, cards |
| `--color-surface-raised` | slate-100 | statement card, input field |
| `--color-accent` | ember-500 | buttons, links, active states |
| `--color-accent-hover` | ember-500 @90% | pressed states |
| `--color-danger` | #B3261E | delete / error |
| `--color-success` | #2E7D32 | saved / generated |

Type scale (1.25 modular):

| Role | Size | Weight | Use |
|---|---|---|---|
| caption | 11px | 500 | field labels |
| body | 15px | 400 | paragraph text |
| lead | 18px | 500 | section headings |
| h2 | 22px | 600 | screen titles |
| display | 28px | 700 | bank name on statement |
| mono | 13px | 500 | amounts, dates, account numbers |

Spacing scale: 4-based. Grid unit 8px.

Component tokens:

| Token | Value | Use |
|---|---|---|
| `--button-height` | 48px | primary button (touch target) |
| `--input-height` | 48px | text fields |
| `--card-radius` | 12px | statement card |
| `--field-radius` | 8px | input fields |
| `--space-section` | 24px | between sections |
| `--space-block` | 16px | between blocks |
| `--space-tight` | 8px | within blocks |

## Layout rules

- One column on phone; statement card centred, max 600dp wide on tablets.
- Top bar 56dp; statement card mirrors a real passbook: bank wordmark top-left,
  "Account Statement" title, account-details grid, then the transaction table.
- Table columns: Date | Particulars | Chq./Ref.No. | Debit | Credit | Balance.
- Numbers right-aligned with tabular figures; text left-aligned.

## States covered

- Empty: no statement generated yet — shows placeholder guidance.
- Loading: PDF generation in progress — skeleton over preview, button busy.
- Error: PDF write failure — inline error with retry action.
- Populated: statement rendered in preview + share/save.
- Long content: multi-page statement, pagination in PDF renderer.
- Small viewport: single-column stack, fields full-width.

## Accessibility

- Every input has a visible label above the field; hints are examples.
- Errors tied to fields via aria-describedby equivalent (TalkBack).
- 44dp minimum touch targets.
- Contrast 4.5:1 body, 3:1 large text, 3:1 UI boundaries.
- Reduced motion honored.
- Zoom/reflow to 200% without loss.

## Edge data

Realistic pools (India): merchant names, UPI handles, IFSC-like codes, account
number formats, transaction descriptions (UPI, ATM, NEFT, IMPS, POS), amounts
with two decimals, dates within the statement period.
