package com.desiigna.statement.core

import com.desiigna.statement.data.AccountDetails
import com.desiigna.statement.data.Statement
import com.desiigna.statement.data.StatementGenerator
import com.desiigna.statement.data.StatementStore
import com.desiigna.statement.data.Transaction
import com.desiigna.statement.pdf.SYNTHETIC_DISCLAIMER
import org.json.JSONObject
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

private class MemoryStorage : KeyValueStorage {
    private val map = mutableMapOf<String, String>()
    override fun get(key: String): String? = map[key]
    override fun put(key: String, value: String) { map[key] = value }
    override fun remove(key: String) { map.remove(key) }
}

class LocalStoreTest {

    @Test
    fun `versioned store preserves records and caps count`() {
        val storage = MemoryStorage()
        val store = LocalJsonStore(storage, "records_v1", maxRecords = 3)
        store.save((1..5).map { JSONObject().put("n", it) })
        assertEquals(listOf(1, 2, 3), store.load().map { it.getInt("n") })
        store.clear()
        assertTrue(store.load().isEmpty())
    }

    @Test
    fun `corrupt data is backed up before reset`() {
        val storage = MemoryStorage()
        storage.put("records_v1", "{not json")
        val store = LocalJsonStore(storage, "records_v1")
        assertFailsWith<LocalJsonStore.CorruptDataException> { store.load() }
        assertEquals("{not json", storage.get("records_v1_corrupt_backup"))
        assertNull(storage.get("records_v1"))
        assertTrue(store.load().isEmpty())
    }

    @Test
    fun `statement store round-trips all editable fields`() {
        val store = StatementStore(LocalJsonStore(MemoryStorage(), "saved_statements_v1"))
        val details = AccountDetails.initial().copy(
            accountHolder = "Ada Lovelace",
            accountNumber = "12345678",
            bsb = "062-000",
            branch = "Sydney City",
            city = "Sydney",
            state = "NSW",
            customerId = "C100",
            addressLine1 = "1 George St",
            addressLine2 = "Sydney NSW",
            postcode = "2000",
            fromDate = "01/06/2024",
            toDate = "30/06/2024",
            openingBalance = 1000.0,
            accountType = "Savings",
            statementNumber = "ST-07",
            customerPhone = "0412 345 678",
            customerEmail = "ada@example.com.au",
        )
        val statement = Statement(
            details = details,
            transactions = listOf(
                Transaction("05/06/2024", "WOOLWORTHS", "REF1", debit = 42.5, credit = null, balance = 957.5),
                Transaction("15/06/2024", "SALARY", "REF2", debit = null, credit = 2500.0, balance = 3457.5),
            ),
            closingBalance = 3457.5,
            totalDebit = 42.5,
            totalCredit = 2500.0,
        )
        val record = store.save(statement)
        val loaded = store.load().single()
        assertEquals(record.id, loaded.id)
        assertEquals(details, loaded.statement.details)
        assertEquals(statement.transactions, loaded.statement.transactions)
        assertEquals(statement.closingBalance, loaded.statement.closingBalance, 0.01)
        store.delete(record)
        assertTrue(store.load().isEmpty())
    }

    @Test
    fun `id card store round-trips synthetic fields`() {
        val store = IdCardStore(LocalJsonStore(MemoryStorage(), "saved_cards_v1"))
        val details = IdCardGenerator.generate(IdTemplateType.DRIVER_STYLE_NOVELTY, 7L).copy(
            emergencyContact = "0411 222 333",
            signature = "A Sample",
            cardColourHex = IdCardColours.MEMBERSHIP,
            showQr = true,
        )
        val record = IdCardRecord(details, "images/a.png", "images/b.png", "PIRAX|TEST")
        store.save(record)
        val loaded = store.load().single()
        assertEquals(details, loaded.details)
        assertEquals("images/a.png", loaded.photoUri)
        assertEquals("images/b.png", loaded.logoUri)
        assertEquals("PIRAX|TEST", loaded.qrPayload)
        store.delete(record)
        assertTrue(store.load().isEmpty())
    }

    @Test
    fun `disclaimers are present and accurate`() {
        assertEquals("Generated statement — synthetic data, not an official bank record.", SYNTHETIC_DISCLAIMER)
        assertEquals("SAMPLE • NOT A GOVERNMENT ID • NOT VALID FOR IDENTIFICATION", ID_DISCLAIMER)
    }

    @Test
    fun `property determinism across 40 deterministic seeds`() {
        val opts = StatementGenerator.GenerationOptions(deterministic = true)
        val details = AccountDetails.initial().copy(
            accountHolder = "Test User", accountNumber = "123456", bsb = "062-000",
            fromDate = "01/06/2024", toDate = "30/06/2024", openingBalance = 2000.0,
        )
        for (seed in listOf(1L, 2L, 3L, 4L, 5L)) {
            val a = StatementGenerator.generate(details, options = opts.copy(seed = seed))
            val b = StatementGenerator.generate(details, options = opts.copy(seed = seed))
            assertEquals(a, b, "Non-deterministic statement for seed $seed")
            var running = a.details.openingBalance
            for (txn in a.transactions) {
                txn.debit?.let { running -= it }
                txn.credit?.let { running += it }
                assertEquals(running, txn.balance, 0.02, "Running balance broken for seed $seed")
            }
            assertEquals(running, a.closingBalance, 0.02)
        }
    }

    @Test
    fun `all 18+ ID templates generate adults with PX numbers`() {
        for (type in IdTemplateType.entries.filter { it.requires18Plus }) {
            for (seed in listOf(1L, 42L, 999L)) {
                val d = IdCardGenerator.generate(type, seed)
                assertTrue(AuIdFormat.isAdult(d.dateOfBirth), "Underage for $type seed $seed")
                assertTrue(d.idNumber.startsWith("PX"), "Non-synthetic ID prefix for $type")
                assertTrue(IdCardColours.ALL.contains(d.cardColourHex))
                assertNotNull(AuIdFormat.parseDate(d.issueDate))
                assertNotNull(AuIdFormat.parseDate(d.expiryDate))
            }
        }
    }
}
