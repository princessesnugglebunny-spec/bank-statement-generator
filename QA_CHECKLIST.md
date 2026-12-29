# Pirax QA Checklist

## Device smoke (required before release)
- Install debug/release APK on SM-X230 (Android 16) and a narrow phone profile.
- Launch app: no crash, no ANR, no `FATAL EXCEPTION` in logcat.
- Statements: select template, edit fields, realtime preview updates, generate/regenerate, save to library, open saved record, duplicate, delete.
- Export: Save PDF to device (SAF), confirm file opens, then Share saved PDF.
- ID: generate sample, switch templates, set transparent/no-colour, edit layout (drag blocks, reset), upload/remove photo/logo, save PNG/PDF, share saved file.
- About: check updates (online/offline), export backup JSON, import backup JSON, clear all data confirmation.
- Verify local-only: no unexpected network calls except manual update check.

## Accessibility/layout
- TalkBack: labels for actions, switches, sliders, colour swatches, drag handles.
- Font size 200% / display size large: no clipped text or unreachable buttons.
- Landscape and tablet width: no overlap/cut-off; sticky actions usable.
- Touch targets >= 48dp.

## Release
- Configure `PIRAX_KEYSTORE_BASE64`, `PIRAX_KEYSTORE_PASSWORD`, `PIRAX_KEY_ALIAS`, `PIRAX_KEY_PASSWORD`.
- Tag `vX.Y.Z+N` and confirm GitHub Actions signed release APK/AAB.

## Redesign flows (Phases 0–7)
- Today: totals match active statement; reconciler banner appears only on mismatch; top spend & recurring charges sane; empty state CTA works.
- Check: paste AU scam samples (toll/parcel/Hi Mum/bank-change) — verdict + highlights + evidence list; clean text = LOW; BSB decode hint + ABN checksum examples.
- Interchange: export Xero/MYOB/QIF from a known statement and re-import the Xero CSV — totals preserved, blank dates carried forward, opening balance detected.
- Paperwork: save receipt + income summary (bad ABN blocked), export PDFs open correctly, delete from library.
- Profile: save vault, Fill from profile on Statements + Paperwork, confirm backup JSON contains no vault keys, clear-all wipes vault.
- Oz: /balance /doctor /bsb /scam /budget /guides /plan→GO receipts; memory_set + places_scan approval cards; offline error card keeps draft.
- Share intake: share text from another app → lands in Check with text loaded; onboarding shows once (clear app data to re-see).
- Appearance: app is light-only (original paper/ink palette); Live background is off by default and can be enabled in About → Appearance; preview stays paper.

## Overhaul phases 1–5
- Navigation: bottom bar shows Today / Documents / Check / Oz / About only; Documents hub segments switch Statements / Receipts / Income / ID; Today CTA routes into the right Documents section; shared text lands in Check.
- Statement form: Account & contact, Address, and Statement period & balance cards are readable and collapsible; generator controls collapsed by default; Fill from profile still applies.
- Import/export: import a known CommBank/ANZ/NAB/Westpac/ING/Macquarie-shaped CSV — import summary reports count/skipped/reconcile result; NAB blank dates/opening rows handled; PDF overflow page shows closing balance with template suffix.
- Plan: Check → Plan shows safe-to-spend from active statement closing balance; changing bills/days/buffer updates totals/per-day; 50/30/20 split shown only when safe-to-spend > 0; starting-fresh checklist toggles persist after restart.
- Oz: money_plan/checklist_status/checklist_set tools appear; checklist_set requires confirmation; no network needed for money/checklist tools.

## v1.5.5 on-device observations (2026-12-27, SM-X230 via adb 10.118.161.93:38315)

- Installed debug APK v1.5.5 (versionCode 27); package reports versionName=1.5.5, versionCode=27.
- App launch: no crash/ANR; Today screen renders (bottom bar, sections, empty states).
- New v1.5.5 symbols present in APK dex: BackupCrypto, SourceCard, FileRow, undo_last_sandbox, pdf_render_page, action_timeline, isLocalUrl, safeSandboxFile.
- Gate: testDebugUnitTest + lintDebug + detekt + assembleDebug — BUILD SUCCESSFUL (91 unit tests incl. BackupCryptoTest, OzSafetyTest).
- Releases: v1.5.5+27 (debug-signed, manual) and tag v1.5.5 (CI signed release once PIRAX_* secrets set).

## v1.5.6 changes (2026-12-29)

- CI unblocked: detekt 0 weighted issues; Magic profile button wired to `MagicProfile.generate()` (AU-valid deterministic profile, mod-89 ABN, validator-clean).
- GUI polish via real Compose 1.6.8 APIs: rounded translucent soul stats panel with `contentDescription`, selected segment chip `shadow` + semantics, `AnimatedContent` crossfade on section switch, 48 dp profile button targets with semantics.
- Dark theme synced to `isSystemInDarkTheme()`; translucent navigation and wallpaper-off fallback; live weather wallpaper spans all 5 tabs.
- `PiraxColors.Muted` adjusted `#78716C` → `#736D68` for WCAG AA (4.77:1 on Paper, 4.62:1 on SurfaceMuted).
- `DESIGN.md` reconciled to runtime tokens; `/root/pirax` gains `DESIGN_SYSTEM.md`, `specs/banks.json`, `specs/licences.json`, `scripts/validate_specs.py` (12 banks, 8 states).
- Structural split: `OzTools.kt` → `OzToolNames.kt`, `OzWebHelpers.kt`, `OzDraftPreviews.kt`, `OzSandboxTools.kt`, `OzToolExecutor.kt`; `OzUiState.kt`; `MainActivitySupport.kt`. No source file exceeds 666 lines (max 659).
- Gate: `compileDebugKotlin`, `lintDebug`, `detekt`, `testDebugUnitTest` (93 tests), `assembleDebug`, `validate_specs.py` — all PASS.

## 🔐 PIRAX_* Secrets Status

**Current:** All 4 `PIRAX_*` GitHub secrets are configured with valid keystore data; signed release `v1.5.5+27` was published with `app-release.apk`.

- CI `build` job runs `testDebugUnitTest`, `lintDebug`, `detekt`, `assembleDebug`.
- CI `release` job (tag `v*`) decodes the keystore, runs `assembleRelease`, and attaches `app-release.apk` to the GitHub Release.
- Setup/rotation steps remain in `docs/RELEASE.md` and `README.md`.
