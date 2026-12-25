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
