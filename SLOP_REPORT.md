# SLOP REPORT

BRIEF: Pirax — local-only AU synthetic bank statement + ID sample Android app.
DIRECTION: Paper/ink/ember print aesthetic because the outputs are document artifacts, not dashboards.
MEDIUM: Kotlin/Compose code + PDF/PNG renderers.
STATES: loading, empty, error, offline update-check, form validation, saved/empty history, realtime preview toggle, action button grids.

T1 FAIL: none
T2 FAIL: none
T3 WARN: none (deprecated `ListAlt`/`Label` icons replaced with `Tag`/`Numbers`; `MediaStore.Images.Media.getBitmap` removed in favour of `LocalImageStore` app-owned PNG files; all references externalised into `strings.xml`).
PASS: contrast checks on ember button (`#FFFFFF` on `#C7380F` = 5.25:1), body text (`#5B6470` on `#F6F2E9` = 5.37:1), caution (`#8A3A00` on `#F6F2E9` = 7.00:1), card footer (`#F7D9A8` on all 7 card colours >= 5.39:1), card labels (`#E8EFEC` on lightest card `#7A4B1F` = 6.30:1); explicit loading/error/empty/validation states; no decorative filler; full file externalisation; accessibility content descriptions on preview and delete actions.
VERDICT: PASS
