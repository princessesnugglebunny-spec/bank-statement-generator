# Australian Bank Statement Generator (Android)

Generates synthetic Australian bank statements as PDFs with AUD (`$`) currency,
Australian BSB (`XXX-XXX`), 6–9 digit account numbers, AU names/suburbs/postcodes,
55 Australian bank / mutual templates, and a one-touch **magic income generator**
that ranks merchant transactions by income tier.

All generated statements carry the footer:
`Generated statement — synthetic data, not an official bank record.`

Bank marks are stylized representative wordmarks, not reproductions of
trademarked logos. Tap the logo area to replace the mark with an uploaded image.
BSB prefixes are representative for synthetic generation and are not
routing-verified.

## Requirements

- Android 8.0+ (API 26), target SDK 36
- JDK 21 and Android SDK platform 36 + build-tools 35.0.0 to build locally

## Build

Debug APK is built by GitHub Actions on every push to `main` and uploaded as
artifact `bank-statement-debug-apk`.

Local build (with Android SDK installed and `ANDROID_HOME` set):

```bash
./gradlew testDebugUnitTest lintDebug detekt assembleDebug
# APK: app/build/outputs/apk/debug/app-debug.apk
```

CI installs Gradle 8.10 directly rather than relying on the wrapper, but the
bundled wrapper jar is the official Gradle 8.10 wrapper and pins 8.10.

## Install / verify / uninstall (ADB or Shizuku shell)

```bash
adb install -r app/build/outputs/apk/debug/app-debug.apk
adb shell monkey -p com.desiigna.statement -c android.intent.category.LAUNCHER 1
adb logcat -c && adb logcat | grep -i "desiigna\|AndroidRuntime\|FATAL EXCEPTION"
# Uninstall (removes only this app and its generated files):
adb uninstall com.desiigna.statement
```

Manual verification checklist:
1. Pick a bank template, tap the logo area and upload an image.
2. Enter a monthly income (e.g. `3000`, then `20000`) and tap **Generate from income**;
   higher income should show higher-tier merchants and larger salary/balances.
3. Preview the statement (check AUD `$`, BSB `XXX-XXX`, AU address, disclaimer footer).
4. **Save PDF** (Downloads) and **Share**.

## Architecture

- `data/BankTemplates.kt` — 55 AU templates, `incomeTier()`, `findTemplate()`
- `data/DataPools.kt` — 100+ tier-ranked AU merchants, AU names/suburbs/postcodes, BSB/account validators
- `data/StatementGenerator.kt` — `generate()`, `generateFromMonthlyIncome()`, `randomize()`
- `data/StatementRepository.kt`, `ui/StatementViewModel.kt` — off-main-thread generation and validation
- `pdf/StatementPdfRenderer.kt` — A4 PDF renderer with optional uploaded logo bitmap and disclaimer footer
- `ui/MainScreen.kt`, `ui/PreviewScreen.kt`, `ui/Theme.kt` — Compose UI

## Income tiers

| Tier | Monthly income | Merchant pool |
|---|---|---|
| Low | `< $4,000` | Budget / discount |
| Medium | `$4,000 – $8,000` | Low + mid-market (3x weighted) |
| High | `$8,000 – $15,000` | Low + mid + high (3x weighted) |
| Premium | `$15,000+` | All + premium (3x weighted) |

Salary is fortnightly ≈ monthly income; rent ≈ 35%, bills ≈ 15%,
discretionary ≈ 40%; the running-balance guard allows down to `-$50`.
