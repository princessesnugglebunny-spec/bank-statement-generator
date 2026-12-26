# Australian Driver's Licences — Technical Breakdown

Reference for reconstructing licence card layouts. All cards are ISO/IEC 7810
ID-1 (85.60 x 53.98 mm, ~3.375 x 2.125 in), CR-80. Colours and exact
field placement vary by state; verify against current state RTA samples.

## Common elements (all states)

- Card size: 85.6 x 54.0 mm, rounded corners (radius ~3.18 mm).
- Material: polycarbonate, laser-engraved (tactile), optically variable ink.
- Portrait orientation of holder photo: left or right side, ~25 x 32 mm.
- Fields: licence number, surname, given name(s), date of birth, address,
  licence class (C, R, LR, MR, HR, HC, MC etc.), conditions, expiry date,
  issue date, state of issue.
- Security features: hologram, microtext, UV printing, tactile laser engraving,
  ghost image, barcode/2D barcode (PDF417), chip (some states).
- Font: state-specific; mostly sans-serif. Name in larger bold caps.
- Colours: state brand colours; often a gradient background.

## 1. New South Wales (NSW) — Service NSW

- Card: portrait photo left; licence number top-right.
- Background: light blue/grey gradient with NSW waratah motif.
- Header: "NEW SOUTH WALES" + "DRIVER LICENCE" text, state coat of arms.
- Fields stacked: Surname, Given Names, Date of Birth, Address, Licence Class,
  Conditions, Expiry.
- Colour accent: blue (#002664) header bar.
- Licence number format: 8 digits (e.g. 12345678) or with check digit.
- Classes: C, R, LR, MR, HR, HC, MC, RE (rider).
- Security: holographic NSW emblem, tactile laser engraving on photo/name.

## 2. Victoria (VIC) — VicRoads

- Card: portrait photo left; "VICTORIA" header.
- Background: blue/grey with Victorian coat of arms / "V" motif.
- Header text: "VICTORIA" / "DRIVER LICENCE".
- Licence number: 9-10 alphanumeric (e.g. 012345678).
- Classes: Car (C), Motorcycle (R), Light Rigid (LR), Medium Rigid (MR),
  Heavy Rigid (HR), Heavy Combination (HC), Multi Combination (MC).
- Accent: navy blue (#001F5B).

## 3. Queensland (QLD) — Department of Transport and Main Roads

- Card: portrait photo right or left; maroon/red accent.
- Header: "QUEENSLAND" / "DRIVER LICENCE".
- Background: light with Queensland coat of arms.
- Licence number: 9 digits.
- Classes: C, RE, R, LR, MR, HR, HC, MC.
- Accent: maroon (#7F1416) / maroon + gold.

## 4. South Australia (SA) — Service SA

- Card: portrait photo left; blue header.
- Header: "SOUTH AUSTRALIA" / "DRIVER'S LICENCE".
- Licence number: 6 digits + letter (e.g. 123456A) or 6 digits.
- Classes: C, R, LR, MR, HR, HC, MC.
- Accent: dark blue (#003366) + red.

## 5. Western Australia (WA) — Department of Transport

- Card: portrait photo; black/gold accent.
- Header: "WESTERN AUSTRALIA" / "DRIVER'S LICENCE".
- Background: light with WA black swan motif.
- Licence number: 7 digits.
- Classes: C, R, LR, MR, HR, HC, MC, RE.
- Accent: black + gold (#C9A227).

## 6. Tasmania (TAS) — Service Tasmania

- Card: portrait photo; green accent.
- Header: "TASMANIA" / "DRIVER LICENCE".
- Licence number: 6 digits + 2 letters (e.g. 123456AB).
- Accent: green (#006633) + maroon.

## 7. Australian Capital Territory (ACT) — Access Canberra

- Card: portrait photo; blue/yellow accent.
- Header: "AUSTRALIAN CAPITAL TERRITORY" / "DRIVER LICENCE".
- Licence number: 5-6 digits.
- Accent: blue (#003399) + yellow.

## 8. Northern Territory (NT) — MVR

- Card: portrait photo; orange/ochre accent.
- Header: "NORTHERN TERRITORY" / "DRIVER LICENCE".
- Licence number: 6-7 digits.
- Accent: ochre (#CC6600) + black.

## Field layout (generic ID-1)

```
+----------------------------------------------+
| [STATE NAME]          [COAT OF ARMS / LOGO]  |
| DRIVER LICENCE                               |
| +--------+  Surname:   XXXXXXX                 |
| | PHOTO  |  Given:     XXX XXX                |
| |        |  DOB:       DD/MM/YYYY             |
| |        |  Licence No: XXXXXXXX              |
| +--------+  Address:   ...                     |
|             Class:     C                       |
|             Conditions: None                   |
|             Expiry:    DD/MM/YYYY              |
|             Issue:     DD/MM/YYYY              |
+----------------------------------------------+
| [2D BARCODE / PDF417]   [HOLOGRAM]           |
+----------------------------------------------+
```

## Pirax implementation mapping

- Template types: `app/src/main/java/com/desiigna/statement/core/IdCardModels.kt` (`IdTemplateType`: AGE_PROOF_18_PLUS, DRIVER_STYLE_NOVELTY, EMPLOYEE, STUDENT, VISITOR, MEMBERSHIP, VOLUNTEER).
- Layout/positioning: `app/src/main/java/com/desiigna/statement/core/IdLayout.kt` (drag/resize/reset, mm-based).
- Rendering: `app/src/main/java/com/desiigna/statement/ui/IdCardScreen.kt` (preview/editor) and `app/src/main/java/com/desiigna/statement/core/IdCardPdfRenderer.kt` (export).
- Generation: `app/src/main/java/com/desiigna/statement/core/IdCardGenerator.kt`.

## Notes for generation

- Real cards use microtext and tactile laser engraving; synthetic should
  reproduce visual layout only (no real security features).
- Do not reproduce real licence numbers or personal data; use clearly fake
  samples.
- Include only one state per card; mixing state branding is invalid.
- Photo placeholder: grey silhouette or clearly synthetic avatar.
- Back of card: additional conditions, organ donor, restrictions, barcode.
- Expiry typically 1, 3, 5 or 10 years depending on age/state.
