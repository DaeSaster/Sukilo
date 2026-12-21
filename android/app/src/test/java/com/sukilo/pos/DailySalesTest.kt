package com.sukilo.pos

import java.time.Instant
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DailySalesTest {
    private val day = LocalDate.of(2026, 12, 21)
    private val first = Product(1, "Original", 28_000)
    private val second = Product(2, "Other", 10_000)
    private val order = listOf(
        price(first, Mode.WEIGHT, 625)!!.copy(id = 1),
        price(second, Mode.WEIGHT, 250)!!.copy(id = 2),
    )

    @Test
    fun businessMidnightUsesSavedDateAndExcludesChange() {
        val midnight = Instant.parse("2026-12-20T16:00:00Z").toEpochMilli()
        fun sale(number: Long, time: Long) =
            Receipt(number, time, businessDate(time, "Asia/Manila"), order, 35_000)
        val receipts = listOf(sale(1, midnight - 1), sale(2, midnight), sale(3, midnight))
        val summary = DailySales(receipts, day)
        assertEquals(listOf(3L, 2L), summary.receipts.map { it.number })
        assertEquals(40_000L, summary.total)
        assertEquals(20_000L, summary.average)
        assertEquals(listOf("Original" to 35_000L, "Other" to 5_000L), summary.byProduct)
        assertEquals(20_000L, DailySales(receipts, day.minusDays(1)).total)
        val empty = DailySales(receipts, day.plusDays(1))
        assertEquals(0L, empty.total)
        assertTrue(empty.byProduct.isEmpty())
        assertNull(empty.average)
    }

    @Test
    fun budgetUsesChargedCentsAndAverageRoundsHalfUp() {
        val afterEdit = listOf(
            price(first.copy(rate = 30_000), Mode.BUDGET, 10_001)!!.copy(id = 1),
            price(second.copy(name = "New"), Mode.WEIGHT, 500)!!.copy(id = 2),
        )
        val summary = DailySales(
            listOf(
                Receipt(1, 1, day.toString(), order, 20_000),
                Receipt(2, 2, day.toString(), afterEdit, 50_000),
            ),
            day,
        )
        assertEquals(35_001L, summary.total)
        assertEquals(17_501L, summary.average)
        assertEquals(listOf("Original" to 27_501L, "New" to 5_000L, "Other" to 2_500L), summary.byProduct)
    }
}
