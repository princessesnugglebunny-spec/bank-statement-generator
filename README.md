# Statement (AU Bank Statement Generator)

Android app (Kotlin + Jetpack Compose) that generates realistic Australian bank statement PDFs from customizable inputs.

## What it does
- Australian-only data: AUD (`$`), BSB (`XXX-XXX`), 6–9 digit account numbers, AU names/addresses/suburbs/postcodes/states.
- 55 selectable Australian bank templates (stylized wordmark/logomark placeholders, not trademark reproductions). Upload a custom logo image to replace the template mark.
- Magic income generator: enter monthly income and generate a 30-day statement with income-tier-ranked merchants (Low/Medium/High/Premium), scaled salary/rent/bills/discretionary spend, and a running-balance guard (no overdraft below -$50).
- Deterministic + automated generation: same inputs/options produce the same output (stable seed). Realtime preview updates when deterministic mode is on.
- Behaviour model (synthetic, real-world informed): fortnightly/default pay cadence, housing/utilities/discretionary share bands, weekend spend bias, and income-tier merchant selection (ABS/Fair Work context used as modelling basis; no live personal data).
- Customizable controls: deterministic toggle, weekend bias, round-to-dollars, transaction density, pay cadence.
- Export/share A4 PDF with page numbers and footer: `Generated statement — synthetic data, not an official bank record.`

## Build (local)
Requirements: JDK 21, Android SDK (platform 36, build-tools 35.0.0).

```bash
./gradlew testDebugUnitTest
./gradlew lintDebug
./gradlew detekt
./gradlew assembleDebug
# APK: app/build/outputs/apk/debug/app-debug.apk
```

## CI
GitHub Actions workflow: `.github/workflows/android-ci.yml` (runs tests, lint, detekt, assembles debug APK, uploads artifact).

## Install / verify (ADB)
```bash
adb devices -l
adb install -r app/build/outputs/apk/debug/app-debug.apk
adb shell monkey -p com.desiigna.statement -c android.intent.category.LAUNCHER 1
```
If install fails with `INSTALL_FAILED_UPDATE_INCOMPATIBLE` (different debug signature), confirm then:
```bash
adb uninstall com.desiigna.statement
adb install -r app/build/outputs/apk/debug/app-debug.apk
```
Uninstall removes local app data.

## Manual checks
- Pick template, upload logo, edit identity/BSB/account/address/period/balance.
- Toggle deterministic/weekend bias/rounding/density/cadence and confirm preview updates.
- Generate from income (e.g. $3000 vs $20000) and confirm tier-appropriate merchants/totals.
- Save PDF and Share; confirm AUD/BSB/AU address and disclaimer footer.
- `adb logcat` shows no app crashes.
