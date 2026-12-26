package com.desiigna.statement.data

data class Guide(val id: String, val title: String, val subtitle: String, val body: List<String>)

/** Plain-language AU guides shown in About. Information only — not financial advice. */
object Guides {
    val all: List<Guide> = listOf(
        Guide(
            id = "payslip-credit",
            title = "Credit assessed from payslips",
            subtitle = "How document-based lending differs from bank linking",
            body = listOf(
                "Some lenders assess applications from documents you upload — payslips, employment proof, and ID — instead of connecting to your bank account or scraping your banking.",
                "Typical document path: recent payslips (often the most recent 2–3), a signed employment contract or employer letter for new jobs, and photo ID. Self-employed applicants are usually asked for tax returns or an accountant's letter instead.",
                "To check any lender yourself: open its official site and read the \"What you need to apply\" page. Note which documents are required, whether bank statements or account connection are also asked for, all fees and the interest rate, and the total repayable amount.",
                "Names people commonly search include Money3, Beforepay, MyPayNow and Wallet Wizard. Treat any list as leads to verify — terms, fees and document rules change. Use Oz: ask for a payslip-credit research run and it returns sourced pages to check.",
                "Red flags: upfront fees to \"unlock\" approval, requests for your banking password or one-time codes, pressure to sign immediately, or a lender that won't show total cost. Real lenders never ask for your banking password.",
            ),
        ),
        Guide(
            id = "reading-payslip",
            title = "Reading your payslip",
            subtitle = "Gross, tax, net, super and YTD",
            body = listOf(
                "Gross pay is your total before deductions. Tax withheld is the amount your employer sends to the ATO on your behalf. Net pay (take-home) is gross minus tax and any agreed deductions.",
                "Superannuation guarantee is paid by your employer on top of gross (12% from 1 July 2025 for most awards) — it should not be deducted from your take-home pay.",
                "Year-to-date (YTD) figures run from 1 July. If YTD gross is less than this pay's gross, something is off — ask payroll.",
                "Check every pay: employer legal name and ABN, pay period dates, hours/rate, leave balances, and that the bank account paid matches yours.",
            ),
        ),
        Guide(
            id = "reading-statement",
            title = "Reading a bank statement",
            subtitle = "Balances, debits, credits",
            body = listOf(
                "Opening balance plus all credits minus all debits must equal the closing balance — to the cent. Pirax checks this for you on the Today tab and preview.",
                "Australian statements are day-first (dd/MM/yyyy). Some banks print the date once per day and leave later rows blank; Pirax carries the date forward when importing CSVs.",
                "Recurring debits (subscriptions, direct debits) are worth a monthly sweep — the Today tab lists merchants charged more than once.",
            ),
        ),
        Guide(
            id = "starting-fresh",
            title = "Starting fresh checklist",
            subtitle = "New job, new address, rebuilt records",
            body = listOf(
                "New job: confirm pay day, probation terms, super fund choice, and where payslips live. Save your first payslip and contract in Paperwork → Income.",
                "New address: update your bank, employer payroll, Medicare, and subscriptions. Keep proof-of-address letters (utility bills in your name).",
                "Rebuilding records: gather ID documents, your most recent payslips and statements, and tax notices into one place. Use the Profile Vault so forms fill consistently — it stays encrypted on this device.",
                "Money basics: one everyday account for bills, a separate savings account, and a small buffer target (start with one pay cycle of expenses).",
            ),
        ),
    )

    fun byId(id: String): Guide? = all.firstOrNull { it.id == id }
}
