# Pirax comprehensive redesign — confirmed plan

Status: confirmed by operator (all defaults). Phases 0–7 implemented (see git history); hardening/device QA pending reachable phone.

## Direction

Paper ledger with instrument-grade checks: accurate AU documents, honest math, local-first privacy.

## Base plan (confirmed)

- Tabs: Today · Documents (Statements/Receipts/Income/ID) · Check · Oz · Guides
- Dark-mode token set alongside paper/ink/ember; paper preview stays paper
- AU core validators (BSB/ABN/money/date), integer-cents reconciler
- Replace templates with repo-sourced AU layout families (CBA/ANZ/NAB/Westpac)
- Xero/MYOB/CSV/QIF export; AU statement CSV import (bank quirks)
- Scam checker (local), Receipt + Income Summary docs, Profile Vault (local, redacted backup)
- Oz tools for the above; honest error cards (no refusal-bypass)
- Phases 0–7 each gated on tests/lint/detekt/build + device smoke

## Confirmed additions

- Agentic: A1 Doctor, A2 Consistency Agent, A3 BSB Lookup, A4 Scam Check tool,
  A5 Payslip-Credit Researcher, A6 Import Assistant, A7 Export Assistant,
  A8 Budget Coach, A9 Starting-Fresh Planner, A10 Memory Curator,
  A11 Audit Explainer, A12 Multi-step Task Mode
- Deferred: A13 background scans, A14 voice input
- Recommendations: R1 Today dashboard, R2 Documents hub, R3 dark mode,
  R4 integer-cents money type, R5 share-intent intake, R6 onboarding,
  R7 crash-log viewer, R8 evidence manifest, R9 subscription detector,
  R10 savings-goal tracker (optional, wired same way), R12 release-signing runbook
- Deferred: R11 encrypted backup

## Wiring rule

Every item ships only with entry point + backend + persistence + Oz exposure
(or stated local-only exception) + tests. Research clones live in
`rebrands/sources/` (gitignored, never vendored).
