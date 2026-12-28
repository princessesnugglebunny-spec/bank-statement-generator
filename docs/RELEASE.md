# Release signing runbook (R12)

## Required GitHub Actions secrets (Settings → Secrets → Actions)

- `PIRAX_KEYSTORE_BASE64` — base64 of your `.jks` keystore (`base64 -w0 release.jks`)
- `PIRAX_KEYSTORE_PASSWORD`
- `PIRAX_KEY_ALIAS`
- `PIRAX_KEY_PASSWORD`

Without these the tag workflow's signed-release job fails at the keystore
decode step; debug APK artifacts still build.

## Cut a release

1. Bump `versionCode`/`versionName` in `app/build.gradle.kts`.
2. `./gradlew testDebugUnitTest lintDebug detekt assembleDebug` — must be green.
3. `git tag v<versionName>+<versionCode>` and push the tag.
4. CI builds the signed release APK and attaches it to the GitHub Release.
5. Verify in-app: About → Check updates shows the new tag.

Manual fallback (debug-signed, same as early releases): build `assembleDebug`
and `gh release create <tag> app/build/outputs/apk/debug/app-debug.apk`.
Note debug-signed APKs do not update signed installs in place.

## 🔧 Troubleshooting: PIRAX_* Secrets

**Problem:** Signed-release job fails with "keystore file exists but is empty" or "Invalid keystore format".

**Cause:** GitHub secrets `PIRAX_KEYSTORE_BASE64` contains invalid/base64-decoded content that is not a valid PKCS12/JKS keystore.

**Current state (this repo):** All 4 PIRAX_* secrets were initialized with timestamp placeholder values instead of real keystore data.

**Fix:**

```bash
# 1. Generate a new release keystore locally
keytool -genkey -keyalg RSA -alias pirax -keystore release.jks \
  -validity 10000 -storepass YOUR_STORE_PASSWORD -keypass YOUR_KEY_PASSWORD \
  -dname "cn=Pirax, ou=Desiigna, o=Statement, c=AU"

# 2. Base64-encode the PKCS12 keystore
base64 -w0 release.jks
# → Copy the entire output (1000+ characters)

# 3. Update GitHub secrets:
#    Settings → Secrets and variables → Actions → New repository secret
#    PIRAX_KEYSTORE_BASE64   ← base64 output from step 2
#    PIRAX_KEYSTORE_PASSWORD ← YOUR_STORE_PASSWORD
#    PIRAX_KEY_ALIAS         ← pirax
#    PIRAX_KEY_PASSWORD     ← YOUR_KEY_PASSWORD

# 4. Trigger the release by pushing the tag:
#    git tag v1.5.5+27 && git push origin v1.5.5+27
```

After fixing the secrets, the GitHub Actions workflow will:
1. Decode the base64 keystore ✅
2. Build signed release APK ✅
3. Create GitHub Release with the APK ✅
