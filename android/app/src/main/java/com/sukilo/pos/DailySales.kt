package com.sukilo.pos

import java.time.LocalDate

/** A single business date. Every figure uses the amount charged on the saved receipt. */
internal class DailySales(history: List<Receipt>, date: LocalDate) {
    private val dateKey = date.toString()
    private val entries = history.filter { it.date == dateKey }
        .sortedWith(compareByDescending<Receipt> { it.time }.thenByDescending { it.number })
        .partition { it.voidedAt == null }
    val receipts = entries.first
    val voided = entries.second
    val total = receipts.sumOf { it.total }
    val average = if (receipts.isEmpty()) null else (total + receipts.size / 2) / receipts.size

    // Name and rate edits must never relabel a previous sale. Combine price changes under
    // one displayed name, keeping old names visible even after a product has been removed.
    val byProduct by lazy {
        val amounts = mutableMapOf<String, Long>()
        for (receipt in receipts) {
            for (line in receipt.lines) {
                val name = line.product.name
                amounts[name] = amounts.getOrDefault(name, 0L) + line.amount
            }
        }
        amounts.toList().sortedByDescending { it.second }
    }
}
