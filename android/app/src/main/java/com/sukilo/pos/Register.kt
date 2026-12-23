package com.sukilo.pos

import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

data class Product(val id: Long, val name: String, val rate: Long)
enum class Mode { WEIGHT, BUDGET }
data class Line(val id: Long, val product: Product, val mode: Mode, val grams: Long, val amount: Long)
data class Draft(
    val id: String = java.util.UUID.randomUUID().toString(),
    val revision: Long = 0,
    val lines: List<Line> = emptyList(),
    val selected: Long? = null,
    val mode: Mode = Mode.WEIGHT,
    val taps: List<Long> = emptyList(),
    val cash: String = "",
    // Transient picker presentation. A reopened order resumes only confirmed lines.
    val modeActive: Boolean = true,
    val custom: Boolean = false,
) {
    val total: Long get() = lines.sumOf { it.amount }
}
data class Receipt(
    val number: Long, val time: Long, val date: String, val lines: List<Line>, val cash: Long,
    val voidedAt: Long? = null,
) {
    val total: Long get() = lines.sumOf { it.amount }
    val change: Long get() = cash - total
}
data class Register(val products: List<Product>, val draft: Draft, val receipts: List<Receipt>, val zone: String)
enum class Page { OVERVIEW, PRODUCTS, SELL, RECEIPT, SALES }

interface Actions {
    fun go(page: Page)
    fun saveProduct(id: Long?, name: String, rate: Long)
    fun archive(id: Long)
    fun select(id: Long)
    fun mode(mode: Mode)
    fun enter(value: Long, replace: Boolean = false) // gram taps or budget cents
    fun undo()
    fun confirm()
    fun remove(id: Long)
    fun discard()
    fun voidSale(number: Long)
    fun cash(text: String)
    fun pay()
    fun openReceipt(number: Long)
    fun newSale()
    fun backup()
    fun restore()
}

fun price(product: Product, mode: Mode, value: Long): Line? {
    if (product.rate !in 100L..999_999L || value !in 1L..100_000_000L) return null
    // Round the combined line once. An estimated budget weight never changes the charge.
    val grams = if (mode == Mode.WEIGHT) value else (value * 1000 + product.rate / 2) / product.rate
    if (grams !in 1L..99_999L) return null
    val amount = if (mode == Mode.BUDGET) value else (grams * product.rate + 500) / 1000
    return if (amount > 0) Line(0, product, mode, grams, amount) else null
}

fun preview(register: Register): Line? {
    val draft = register.draft
    val product = register.products.find { it.id == draft.selected } ?: return null
    return price(product, draft.mode, draft.taps.sum())
}

fun timeLabel(receipt: Receipt, zone: String): String =
    Instant.ofEpochMilli(receipt.time).atZone(ZoneId.of(zone))
        .format(DateTimeFormatter.ofPattern("h:mm a", Locale.ENGLISH))
