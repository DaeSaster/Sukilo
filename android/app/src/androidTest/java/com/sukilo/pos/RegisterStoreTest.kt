package com.sukilo.pos

import androidx.test.platform.app.InstrumentationRegistry
import java.time.LocalDate
import java.time.ZoneId
import java.util.UUID
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RegisterStoreTest {
    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val databases = mutableListOf<String>()
    private val stores = mutableListOf<RegisterStore>()

    private fun open(
        name: String = "register-test-${UUID.randomUUID()}.db".also { databases.add(it) },
        fault: () -> Unit = {},
    ) = RegisterStore(context, name, fault).also { stores.add(it) }

    @After
    fun cleanup() {
        stores.forEach { it.close() }
        databases.forEach { context.deleteDatabase(it) }
    }

    private suspend fun order(store: RegisterStore, cash: String = "200"): Draft {
        val register = store.load()
        val pork = requireNotNull(price(register.products.first(), Mode.BUDGET, 10_000))
        val liver = requireNotNull(price(register.products[1], Mode.WEIGHT, 500))
        val draft = register.draft.copy(
            revision = register.draft.revision + 1,
            lines = listOf(pork.copy(id = 1), liver.copy(id = 2)),
            cash = cash,
        )
        store.save(register.copy(draft = draft))
        return draft
    }

    @Test
    fun editingAndReopeningNeverReseedOrCombineConfirmedItems() = runBlocking {
        val store = open()
        val first = store.load()
        assertTrue(first.receipts.isEmpty())
        assertEquals(listOf(28_000L, 12_000L, 10_000L, 16_000L), first.products.map { it.rate })
        val line = requireNotNull(price(first.products[0], Mode.WEIGHT, 250))
        val pending = first.draft.copy(
            revision = 1,
            lines = listOf(line.copy(id = 10), line.copy(id = 11)),
            selected = first.products.first().id,
            taps = listOf(250, 500),
        )
        val saved = first.copy(products = first.products.dropLast(1), draft = pending)
        store.save(saved)
        store.close()
        val reopened = open(databases.single())
        assertEquals(saved, reopened.load())
        assertEquals(14_000L, reopened.load().draft.total)
        assertTrue(runCatching { reopened.pay(pending, 1) }.isFailure)
        val empty = saved.copy(products = emptyList(), draft = Draft(id = pending.id, revision = 2))
        reopened.save(empty)
        assertEquals(empty, reopened.load())
    }

    @Test
    fun shortCashStaleOrdersAndInterruptedWritesKeepTheDraft() = runBlocking {
        val store = open { error("simulated interruption after inserting the receipt") }
        val short = order(store, "150")
        assertTrue(runCatching { store.pay(short, 1) }.exceptionOrNull() is IllegalArgumentException)
        val ready = order(store)
        assertTrue(runCatching { store.pay(short, 2) }.exceptionOrNull() is IllegalArgumentException)
        assertTrue(runCatching { store.pay(ready, 3) }.exceptionOrNull() is IllegalStateException)
        store.close()
        val reopened = open(databases.single())
        assertEquals(ready, reopened.load().draft)
        assertTrue(reopened.load().receipts.isEmpty())
        assertEquals(1L, reopened.pay(ready, 4).number)
    }

    @Test
    fun retryAfterRestartReturnsOriginalReceiptEvenAfterPriceChange() = runBlocking {
        val store = open()
        val submitted = order(store)
        val register = store.load()
        val paid = store.pay(submitted, 1)
        assertEquals(16_000L, paid.total)
        assertEquals(4_000L, paid.change)
        assertEquals(357L, paid.lines.first().grams)
        assertTrue(runCatching { store.save(register) }.isFailure)
        store.close()
        val reopened = open(databases.single())
        val next = reopened.load()
        val updated = next.products.first().copy(name = "Pork cuts", rate = 30_000)
        reopened.save(next.copy(products = listOf(updated) + next.products.drop(1)))
        val another = order(reopened)
        assertEquals(paid, reopened.pay(submitted, 2))
        assertEquals(another, reopened.load().draft)
        assertEquals(listOf(paid), reopened.load().receipts)
        assertEquals("Pork", paid.lines.first().product.name)
        assertEquals(28_000L, paid.lines.first().product.rate)
    }

    @Test
    fun midnightAndVerifiedRestorePreserveDatesAndSequence() = runBlocking {
        val store = open()
        val day = LocalDate.of(2026, 12, 21)
        val midnight = day.atStartOfDay(ZoneId.of(store.load().zone)).toInstant().toEpochMilli()
        val draft = order(store)
        val first = store.pay(draft, midnight - 1)
        val second = store.pay(order(store), midnight)
        assertEquals(day.minusDays(1).toString(), first.date)
        assertEquals(day.toString(), second.date)
        val pending = order(store)
        val bytes = store.exportBackup()
        val other = open()
        val initial = other.load()
        assertEquals(store.load(), other.inspectBackup(bytes))
        assertEquals(initial, other.load())
        val changed = bytes.decodeToString().replace("Pork", "Beef").encodeToByteArray()
        val decoded = readBackup(bytes)
        val invalidSequence = decoded.copy(head = decoded.head.copy(nextNumber = 99)).encode()
        val invalidTotals = decoded.copy(sales = decoded.sales.map { it.copy(total = 1) }).encode()
        for (broken in listOf(changed, bytes.copyOf(bytes.size / 2), invalidSequence, invalidTotals)) {
            assertTrue(runCatching { other.restoreBackup(broken) }.isFailure)
            assertEquals(initial, other.load())
        }
        assertEquals(store.load(), other.restoreBackup(bytes))
        assertEquals(store.load(), other.load())
        assertEquals(first, other.pay(draft, midnight + 1))
        assertEquals(3L, other.pay(pending, midnight + 2).number)
    }
}
