# Australian Bank Statements — Technical Breakdown

Reference for reconstructing statement layouts in Pirax's document-generation pipeline.
All dimensions are A4 (210 x 297 mm) unless noted. Colours are approximate brand
colours (hex) and should be verified against the bank's current brand guide.

## Common structural elements (all banks)

- Page size: A4 portrait, 10–12 mm margins.
- Header band: bank logo (top-left or top-centre), statement title
  "Account Statement" / "Transaction Statement", statement period dates.
- Account block: account holder name(s), account name, BSB (xxx-xxx), account
  number (masked except last 4 on some banks), customer number.
- Summary box: opening balance, total credits, total debits, closing balance,
  interest earned/paid, fees.
- Transaction table: Date | Description | Debit | Credit | Balance.
  Dates usually DD MMM YYYY or DD/MM/YYYY. Amounts right-aligned, 2 decimals,
  credits sometimes shown in a separate column or with "+".
- Footer: page number "Page X of Y", ABN, AFSL, contact details.
- Font: sans-serif (Helvetica/Arial) 9–10 pt body, 7–8 pt footer.
- Currency: AUD, "$" prefix, thousand separators.

## 1. Commonwealth Bank (CBA / CommBank)

- Brand: yellow (#FFCC00) primary, black text, white background.
- Header: CommBank logo (yellow diamond) top-left; "Account Statement" title.
- Accent colour yellow horizontal rule under header.
- Table header row: light grey (#F2F2F2) fill, bold black.
- Debit/credit columns; balance column bold.
- Footer includes "Commonwealth Bank of Australia ABN 48 123 123 124 AFSL 234945".

## 2. Westpac

- Brand: red (#E31837) primary, black, white.
- Header: Westpac "W" logo red; "Statement of Account".
- Red accent rule; account summary box outlined in grey.
- Table header: red text on white or light grey fill.
- Footer: "Westpac Banking Corporation ABN 33 007 457 141".

## 3. ANZ

- Brand: blue (#007DBA) primary, white.
- Header: ANZ logo (blue) top-left; "Account Statement".
- Blue accent; transaction table zebra striping light blue (#F0F7FB).
- Footer: "Australia and New Zealand Banking Group Limited ABN 11 005 357 522".

## 4. NAB (National Australia Bank)

- Brand: red (#C8102E) primary, black.
- Header: NAB star logo; "Transaction Statement".
- Red accent rule; summary table with grey borders.
- Footer: "National Australia Bank Limited ABN 12 004 044 937 AFSL 230686".

## 5. Macquarie Bank

- Brand: black/grey (#000000, #595959) with white.
- Minimalist: black logo, thin grey rules, generous whitespace.
- Footer: "Macquarie Bank Limited ABN 46 008 583 542".

## 6. ING (Australia)

- Brand: orange (#FF6200) primary, dark grey.
- Header: ING lion logo orange; "Statement".
- Orange accent; clean table with light grey header fill.

## 7. Bendigo Bank

- Brand: red (#CC0000) primary, black.
- Header: Bendigo Bank logo; "Account Statement".

## 8. Suncorp Bank

- Brand: yellow (#FFD100) + dark blue (#003366).
- Header: Suncorp sun logo.

## 9. Bank of Queensland (BOQ)

- Brand: blue (#003DA5) + red (#E31837).
- Header: BOQ logo.

## 10. St.George / Bank of Melbourne / BankSA (Westpac group)

- St.George: red (#E31837) with "St.George" wordmark.
- Bank of Melbourne: blue (#003399).
- BankSA: red/blue.

## Layout template (generic)

```
+--------------------------------------------------+
| [LOGO]                      Statement Period: ... |
| Account Statement                                 |
+--------------------------------------------------+
| Account: Everyday ...   BSB: 06x-xxx              |
| Account No: xxxx xxxx xxxx                        |
| Name: ...                                        |
+--------------------------------------------------+
| Opening Balance | Credits | Debits | Closing Bal |
+--------------------------------------------------+
| Date | Description | Debit | Credit | Balance    |
| ...  | ...         | ...   | ...    | ...        |
+--------------------------------------------------+
| Page X of Y          ABN ... AFSL ...            |
+--------------------------------------------------+
```

## Pirax implementation mapping

- Template catalog: `app/src/main/java/com/desiigna/statement/data/BankTemplates.kt` and `BankTemplatesMore.kt`
- Layout families: `AuStatementLayout` (COMMBANK/ANZ/NAB/WESTPAC/ING/MACQUARIE/GENERIC) controls date style, opening-row wording, debit/credit labels, and balance suffix.
- Renderer: `app/src/main/java/com/desiigna/statement/pdf/StatementPdfRenderer.kt` (PDF) and `app/src/main/java/com/desiigna/statement/ui/PreviewScreen.kt` (on-screen preview).
- Export/import: `app/src/main/java/com/desiigna/statement/core/csv/` (Xero/MYOB/Generic/QIF export, AU CSV import).

## Notes for generation

- Mask account numbers consistently with real statements (show full or last 4).
- Include realistic transaction descriptions (EFTPOS, BPAY, Direct Debit, PayID).
- Interest and fees lines where applicable.
- Statements are usually monthly or on-demand; include statement date.
- Some banks issue PDF with embedded fonts and no selectable text (scanned) —
  for synthetic generation, produce selectable text PDF.
