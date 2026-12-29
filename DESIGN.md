# Pirax — Design System

## Direction

Australian synthetic document generator (bank statements + ID sample cards).
The visual grammar is a paper/ink/ember print aesthetic: documents, not
dashboards. Every screen carries its synthetic disclaimer; no decorative
filler, no generic card grids, no official government marks.

## Brand

- Name: Pirax
- Application ID: com.desiigna.statement
- Tagline: Australian synthetic document generator (local-only)
- Voice: direct, plain Australian English; synthetic-only disclaimer on every document.

## Scope (Australia only)

- Currency: AUD `$`. BSB `XXX-XXX`. Account numbers 6–9 digits.
- Dates: `dd/MM/yyyy` (en-AU).
- Names/addresses/suburbs/states/postcodes from AU data pools.
- Phones: `04xx xxx xxx` / `+61 x xxxx xxx`.
- Bank statements: 54 selectable AU bank templates (stylized wordmarks, not trademark copies), custom logo upload, editable identity/BSB/account/address/period/balance, magic monthly-income generator with income-tier-ranked merchants, deterministic stable-seed generation, weekend spend bias, rounding, density and pay cadence controls, realtime preview, AUD/BSD/AU data, PDF export & share.
- ID cards: 7 synthetic sample templates (18+ Proof of Age Novelty, Driver-Style Novelty, Employee, Student, Visitor, Membership, Volunteer), full field editor, photo + logo upload, optional QR (ZXing), deterministic "magic generate", realtime preview, local save/load/delete (50-record cap), PNG and PDF export + Android share.
- 18+ templates enforce DOB age ≥ 18. Fictional issuer `Pirax Sample Identity`, synthetic `PX*` numbers.
- Updates: manual GitHub Releases check via `https://api.github.com/repos/princessesnugglebunny-spec/bank-statement-generator/releases/latest`; explicit confirmation dialog before opening release page or downloading APK. No auto-install.

## Tokens (primitive → semantic → component)

Primitives (single source of truth: `app/src/main/java/com/desiigna/statement/ui/PiraxColors.kt`):

| Token | Value | Role |
|---|---|---|
| `--ink-900` | #1C1917 | primary text (`PiraxColors.Ink`) |
| `--paper-100` | #FAF7F2 | page background (`PiraxColors.Paper`) |
| `--ember-500` | #C2410C | primary action / accent (`PiraxColors.Accent`) |
| `--ember-700` | #9A3412 | pressed accent (`PiraxColors.AccentPressed`) |
| `--slate-600` | #736D68 | secondary / muted text (`PiraxColors.Muted`, ≥4.62:1 on paper/surfaces) |
| `--slate-300` | #E7E2DA | borders, hairlines (`PiraxColors.Line`) |
| `--slate-100` | #F7F3EE | muted surface (`PiraxColors.SurfaceMuted`) |
| `--panel-100` | #FFFFFF/E6 | translucent panel (`PiraxColors.Surface`) |
| `--caution-500` | #B45309 | disclaimer / warning text (`PiraxColors.CautionText`) |
| `--success-600` | #15803D | success (`PiraxColors.Success`) |
| `--dark-bg` | #141210 | system dark background (`PiraxColors.DarkBackground`) |
| `--dark-surface` | #201D1A | system dark surface (`PiraxColors.DarkSurface`) |
| `--dark-ink` | #F5F0EA | system dark primary text (`PiraxColors.DarkInk`) |
| `--dark-accent` | #FF9A6B | system dark accent (`PiraxColors.DarkAccent`) |

Layout tokens live in `Theme.kt`: `SectionSpacing = 24.dp`, `BlockSpacing = 16.dp`,
`TightSpacing = 8.dp`, `MaxCardWidthDp = 600.dp`, `TopBarHeight = 56.dp`.

Semantic:

| Token | Derived from | Use |
|---|---|---|
| `--color-text` | ink-900 | body text |
| `--color-text-muted` | slate-600 | labels, captions |
| `--color-border` | slate-300 | input borders, table hairlines |
| `--color-surface` | paper-100 | page background |
| `--color-surface-raised` | slate-100 | input fields, statement card |
| `--color-panel` | panel-100 | card containers |
| `--color-accent` | ember-500 | primary buttons, active states |
| `--color-caution` | caution-500 | validation errors, disclaimers |
| `--color-success` | success-600 | magic-income actions |

Type scale:

| Role | Size | Weight | Use |
|---|---|---|---|
| caption | 11sp | 500 | field labels, table headers |
| body | 13sp | 400 | paragraph text, values |
| lead | 15sp | 500 | section headings |
| h2 | 18sp | 600 | screen titles |

Layout:

- Breakpoint 700dp: two-column reflow (preview + controls side-by-side); below 700dp single column.
- Buttons in 2-column grids on Statements and ID Cards instead of single rows.
- Statement preview bounded height on tablets (360–760dp), full-page toggle; phones 240dp default.
- Card preview aspect ratio 1012:638.

## Contrast (verified pairs)

- ember button `#FFFFFF` on `#C7380F`: 5.25:1 (pass ≥ 4.5:1 large text)
- body `#5B6470` on `#F6F2E9`: 5.37:1 (pass)
- caution `#8A3A00` on `#F6F2E9`: 7.00:1 (pass)
- ID card footer `#F7D9A8` on all 7 card colours: ≥ 5.39:1 (pass)
- card labels `#E8EFEC` on lightest card `#7A4B1F`: 6.30:1 (pass)
