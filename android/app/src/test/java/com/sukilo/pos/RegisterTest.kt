package com.sukilo.pos

import org.junit.Assert.*
import org.junit.Test

class RegisterTest {
    private val pork = Product(1, "Pork", 28000)
    private fun order(p: Product, taps: List<Long>) = Register(
        listOf(p), Draft(selected = p.id, taps = taps), emptyList(), "Asia/Manila"
    )

    @Test fun combinedTapsRoundOnlyOnce() {
        val item = pork.copy(rate = 10002)
        assertEquals(2501L, preview(order(item, listOf(250)))?.amount)
        assertEquals(5001L, preview(order(item, listOf(250, 250)))?.amount)
        assertEquals(18900L, price(pork, Mode.WEIGHT, 675)?.amount)
    }

    @Test fun doubleConfirmationIsIgnoredButNewSelectionIsIndependent() {
        val initial = order(pork, listOf(1000))
        assertEquals(0L, initial.draft.total)
        val once = initial.copy(draft = initial.confirmed()!!)
        assertNull(once.confirmed())
        assertNull(once.draft.selected)
        val twice = once.copy(draft = once.draft.copy(selected = pork.id, taps = listOf(1000))).confirmed()!!
        assertEquals(56000L, twice.total)
        assertNotEquals(twice.lines.first().id, twice.lines.last().id)
    }

    @Test fun budgetIsNotRepriced() {
        val item = price(pork, Mode.BUDGET, 10000)!!
        assertEquals(357L, item.grams)
        assertEquals(10000L, item.amount)
        assertEquals(16000L, item.amount + price(Product(2, "Liver", 12000), Mode.WEIGHT, 500)!!.amount)
    }

    @Test fun invalidOrZeroChargeRejected() {
        assertNull(price(pork, Mode.WEIGHT, 100000))
        assertNull(price(pork.copy(rate = 100), Mode.WEIGHT, 1))
        assertNull(price(pork, Mode.BUDGET, 1))
        assertNull(price(pork, Mode.BUDGET, Long.MAX_VALUE))
        assertNull(price(pork.copy(rate = 0), Mode.WEIGHT, 1000))
        assertNull(price(pork, Mode.WEIGHT, -1))
    }
}
