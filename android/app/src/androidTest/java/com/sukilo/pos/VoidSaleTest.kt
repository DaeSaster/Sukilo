package com.sukilo.pos

import android.content.Context
import androidx.test.platform.app.InstrumentationRegistry
import java.time.LocalDate
import java.util.UUID
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class VoidSaleTest {
    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val name = "void-test-${UUID.randomUUID()}.db"

    @After
    fun cleanup() {
        context.deleteDatabase(name)
    }

    private suspend fun startOrder(store: RegisterStore, amount: Long): Draft {
        val state = store.load()
        val item = requireNotNull(price(state.products.first(), Mode.BUDGET, amount))
        val draft = state.draft.copy(lines = listOf(item.copy(id = 1)), revision = 1, cash = "500")
        store.save(state.copy(draft = draft))
        return draft
    }

    @Test
    fun voidSurvivesRetryRestartAndRestoreWithoutChangingCurrentOrder() = runBlocking {
        val saved = RegisterStore(context, name).use { store ->
            val submitted = startOrder(store, 10_000)
            val paid = store.pay(submitted, 1_000)
            val other = store.pay(startOrder(store, 7_000), 1_000)
            val pending = startOrder(store, 15_000)
            val corrected = store.voidSale(paid.number)
            val void = corrected.receipts.single { it.number == paid.number }
            assertTrue(requireNotNull(void.voidedAt) > 0)
            assertEquals(paid, void.copy(voidedAt = null))
            assertEquals(pending, corrected.draft)
            assertEquals(corrected, store.voidSale(paid.number))
            assertTrue(runCatching { store.voidSale(999) }.isFailure)
            assertEquals(void, store.pay(submitted, 2_000))
            assertEquals(corrected, store.load())

            val day = DailySales(corrected.receipts, LocalDate.parse(paid.date))
            assertEquals(listOf(other), day.receipts)
            assertEquals(listOf(void), day.voided)
            assertEquals(7_000L, day.total)
            assertEquals(7_000L, day.average)
            assertEquals(listOf(other.lines.single().product.name to 7_000L), day.byProduct)
            corrected
        }
        RegisterStore(context, name).use { store ->
            assertEquals(saved, store.load())
            val bytes = store.exportBackup()
            assertEquals(saved, store.inspectBackup(bytes))
            val none = store.voidSale(2)
            val day = DailySales(none.receipts, LocalDate.parse(none.receipts.first().date))
            assertEquals(0L, day.total)
            assertNull(day.average)
            assertTrue(day.receipts.isEmpty() && day.byProduct.isEmpty())
            val invalid = readBackup(bytes).let { backup ->
                backup.copy(sales = backup.sales.map { it.copy(voidedAt = -1) }).encode()
            }
            val unknown = bytes.decodeToString().replace("\"version\":2", "\"version\":3").encodeToByteArray()
            for (broken in listOf(invalid, unknown)) {
                assertTrue(runCatching { store.restoreBackup(broken) }.isFailure)
                assertEquals(none, store.load())
            }
            assertEquals(saved, store.restoreBackup(bytes))
            assertEquals(saved, store.load())
            assertEquals(3L, store.pay(saved.draft, 3_000).number)
        }
    }

    @Test
    fun upgradeAndLegacyBackupKeepReceiptNumbersAndDraft() = runBlocking {
        val product = Product(1, "Sample", 28_000)
        val line = Line(1, product, Mode.WEIGHT, 250, 7_000)
        val draft = Draft(id = "pending", revision = 3, lines = listOf(line), cash = "200")
        val head = RegisterHead(zone = "UTC", nextNumber = 2, active = writeActive(listOf(product), draft))
        val lines = writeLines(listOf(line))
        val sale = PaidSale(1, "paid", 1_000, "1970-01-01", 10_000, 7_000, 3_000, lines)
        // Reproduce the exported v1 schema without using Room's current table definitions.
        context.openOrCreateDatabase(name, Context.MODE_PRIVATE, null).use { db ->
            db.execSQL(
                "CREATE TABLE register (slot INTEGER NOT NULL PRIMARY KEY, zone TEXT NOT NULL, " +
                    "nextNumber INTEGER NOT NULL, active TEXT NOT NULL)",
            )
            db.execSQL(
                "CREATE TABLE receipts (number INTEGER NOT NULL PRIMARY KEY, source TEXT NOT NULL, " +
                    "time INTEGER NOT NULL, date TEXT NOT NULL, cash INTEGER NOT NULL, total INTEGER NOT NULL, " +
                    "change INTEGER NOT NULL, lines TEXT NOT NULL)",
            )
            db.execSQL("CREATE UNIQUE INDEX index_receipts_source ON receipts(source)")
            db.execSQL("CREATE INDEX index_receipts_date_time ON receipts(date, time)")
            db.execSQL("INSERT INTO register VALUES (1, 'UTC', 2, ?)", arrayOf(head.active))
            db.execSQL("INSERT INTO receipts VALUES (1, 'paid', 1000, '1970-01-01', 10000, 7000, 3000, ?)", arrayOf(lines))
            db.version = 1
        }
        RegisterStore(context, name).use { store ->
            val expected = Register(listOf(product), draft, listOf(sale.receipt()), "UTC")
            assertEquals(expected, store.load())
            val legacy = Backup(head, listOf(sale), version = 1L).encode()
            store.voidSale(1)
            assertEquals(expected, store.restoreBackup(legacy))
            assertEquals(expected, store.load())
            assertEquals(2L, store.pay(draft, 2_000).number)
        }
    }
}
