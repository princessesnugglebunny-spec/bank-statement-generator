# Australian Payslips — Pirax reference

Local-only payslip generation for AU-style pay summaries.

## Templates
- **Generic**: clean paper payslip with accent header, earnings/deductions/YTD/net.
- **Professional**: adds trading name, employer contact, address, super fund/payment details block; logo slot.

## Inputs
Employer (name/trading name/ABN/address/contact), employee (name/address/type), pay period/frequency, hours + hourly rate, overtime hours/rate, allowances, deductions, PAYG withholding (manual), super (manual or magic-calc 11.5%), YTD gross/tax/super, payment method/BSB/account/reference, notes, accent colour, optional logo.

## Magic / generation
- **Magic calc**: gross = ordinary hours × hourly rate + overtime hours × overtime rate + allowances; super = gross × 11.5% (editable). Net = gross − deductions − PAYG.
- **Generate 3**: creates 3 weekly (Mon–Sun) payslips starting the Monday 3 weeks before the current week’s Monday. Pay date defaults to period end. YTD accumulates across the 3 generated slips.

## Implementation mapping
- Model/store: `data/PayslipModels.kt`, `data/PayslipStore.kt`
- UI: `ui/PayslipScreen.kt`, `ui/PayslipViewModel.kt`, `ui/DocumentsHub.kt` (Payslips segment)
- PDF: `pdf/PayslipPdfRenderer.kt`, `core/DocumentExporter.kt`
- Tests: `core/PayslipGeneratorTest.kt`

## Notes
- Money stored as integer cents; AU date format dd/MM/yyyy.
- No ATO/STP compliance claims; PAYG is user-entered.
