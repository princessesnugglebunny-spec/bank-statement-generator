# Pirax — Australian synthetic document generator

Android app (Kotlin + Jetpack Compose) for creating **synthetic** Australian-format bank statements and ID sample cards. Local-only: no server, no login, no remote database.

## Safety / disclaimers
- Bank statements: `Generated statement — synthetic data, not an official bank record.`
- ID cards: `SAMPLE • NOT A GOVERNMENT ID • NOT VALID FOR IDENTIFICATION`
- No official government marks, crests, licences, or trademarks are reproduced. Templates marked `Driver-Style (Novelty Sample)` and `18+ Proof of Age (Novelty Sample)` are novelty samples with fictional issuer `Pirax Sample Identity` and synthetic `PX*` numbers.
- 18+ templates validate date of birth (`dd/MM/yyyy`, age >= 18).

## Features
- **Bank Statements (AU):** 54 selectable Australian bank templates (stylized wordmarks, not trademark reproductions), custom logo upload, editable identity/BSB/account/address/period/balance plus account type, statement number, customer phone/email, magic monthly-income generator with income-tier-ranked merchants, deterministic stable-seed generation, weekend spend bias, rounding, density and pay cadence controls, realtime preview toggle, 2-column action button grid, full-page preview toggle, AUD `$` / BSB `XXX-XXX` / 6–9 digit account numbers / AU data pools, PDF export & share.
- **ID Cards (AU synthetic port):** 7 templates (18+ Proof of Age Novelty, Driver-Style Novelty, Employee, Student, Visitor, Membership, Volunteer), full field editor, photo + logo upload, optional QR (ZXing), deterministic "magic generate", realtime preview, 2-column action button grid, card colour swatches, emergency contact + signature fields, local save/load/delete (versioned JSON, up to 50 records, corruption backup), PNG and PDF export + Android share.
- **Updates:** About tab → "Check for updates (GitHub)" queries `https://api.github.com/repos/princessesnugglebunny-spec/bank-statement-generator/releases/latest`, compares semver/versionCode, shows an explicit confirmation dialog (Release page / Download APK) before opening. No auto-install. Requires `INTERNET` permission; degrades gracefully offline.
- **Australian defaults:** en-AU dates (`dd/MM/yyyy`), AU states/suburbs/postcodes, `+61`/`04xx xxx xxx` phones, `Australia/Sydney` convention.

## Ported from `The-Online-ID-Generator-System`
Ported feature concepts (template catalog, field customization, generation, image export, optional QR) into native Kotlin/Compose. Removed PHP/AdminLTE/DB/admin login/credentials/timezone and all source branding. See `brand.json` for the removal ledger.

## Build & verify
Requirements: JDK 21, Android SDK (platform 36, build-tools 35.0.0), Gradle 8.10 wrapper.

```bash
./gradlew testDebugUnitTest lintDebug detekt assembleDebug
# APK: app/build/outputs/apk/debug/app-debug.apk
```

On aarch64 Linux/proot where the Maven AAPT2 x86_64 binary cannot run directly:
```bash
./gradlew testDebugUnitTest lintDebug detekt assembleDebug \
  -Pandroid.aapt2FromMavenOverride=/tmp/opencode/qemu-aapt2/aapt2
```
where `/tmp/opencode/qemu-aapt2/aapt2` wraps `qemu-x86_64 <sdk>/build-tools/35.0.0/aapt2 "$@"`.

## CI
`.github/workflows/android-ci.yml` runs unit tests, lint, detekt and debug APK assembly on x86_64 GitHub runners. On tags matching `v*`, a release job builds a signed APK (from `PIRAX_*` env secrets) and creates a GitHub Release. Dependabot keeps Gradle and GitHub Actions dependencies current; Gitleaks scans for secrets.

Release signing requires `PIRAX_KEYSTORE_BASE64`, `PIRAX_KEYSTORE_PASSWORD`, `PIRAX_KEY_ALIAS` and `PIRAX_KEY_PASSWORD` environment variables.

## Release signing setup (one-time)

Generate a new keystore and configure GitHub secrets:

```bash
# 1. Generate a release keystore
keytool -genkey -keyalg RSA -alias pirax -keystore release.jks \
  -validity 10000 -storepass YOUR_STORE_PASSWORD -keypass YOUR_KEY_PASSWORD \
  -dname "cn=Pirax, ou=Desiigna, o=Statement, c=AU"

# 2. Base64-encode it (copy the entire output for PIRAX_KEYSTORE_BASE64)
base64 -w0 release.jks > pirax-base64.txt

# 3. Set GitHub repository secrets (Settings → Secrets → Actions → New repository secret):
#    PIRAX_KEYSTORE_BASE64   ← output from step 2 (1000+ char base64 string)
#    PIRAX_KEYSTORE_PASSWORD ← YOUR_STORE_PASSWORD
#    PIRAX_KEY_ALIAS         ← pirax
#    PIRAX_KEY_PASSWORD     ← YOUR_KEY_PASSWORD
```

## Cut a release

1. Ensure `./gradlew testDebugUnitTest lintDebug detekt assembleDebug` is green.
2. `git tag v<versionName>+<versionCode>` and push the tag.
3. CI builds the signed release APK and attaches it to the GitHub Release.
4. Verify in-app: About → Check updates shows the new tag.

Manual fallback (debug-signed, same as early releases): build `assembleDebug`
and `gh release create <tag> app/build/outputs/apk/debug/app-debug.apk`.
Note debug-signed APKs do not update signed installs in place.

## Install / update
```bash
adb devices -l
adb install -r app/build/outputs/apk/debug/app-debug.apk
adb shell monkey -p com.desiigna.statement -c android.intent.category.LAUNCHER 1
```
If `INSTALL_FAILED_UPDATE_INCOMPATIBLE` occurs (different signing key from an older installed build), confirm before `adb uninstall com.desiigna.statement`; uninstall removes local app data. In-app GitHub update check reports new versions but Android still requires a compatible signature for in-place install.
