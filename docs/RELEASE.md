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
