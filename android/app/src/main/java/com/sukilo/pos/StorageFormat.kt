package com.sukilo.pos

import android.util.JsonReader
import android.util.JsonToken
import android.util.JsonWriter
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.StringReader
import java.io.StringWriter
import java.security.DigestOutputStream
import java.security.MessageDigest
import java.time.ZoneId
import java.util.Base64

private const val MAX_PRODUCTS = 500
private const val MAX_LINES = 500
private const val MAX_TAPS = 1_000
private const val MAX_SALES = 200_000
private const val BACKUP_VERSION = 2L
private val editableCash = Regex("""[0-9]{0,15}(?:\.[0-9]{0,2})?""")
private val draftIdentifier = Regex("[a-zA-Z0-9_-]{1,100}")

private fun Product.validate() {
    require(id > 0 && rate in 100L..999_999L)
    require(name.isNotBlank() && name == name.trim() && name.length <= 80)
    require(name.none(Char::isISOControl))
}

private fun List<Line>.validate() {
    require(size <= MAX_LINES && distinctBy { it.id }.size == size)
    for (line in this) {
        line.product.validate()
        require(line.id > 0 && line.grams in 1L..99_999L && line.amount in 1L..100_000_000L)
        val input = if (line.mode == Mode.WEIGHT) line.grams else line.amount
        val expected = price(line.product, line.mode, input)
        require(expected?.copy(id = line.id) == line)
    }
}

private fun Draft.validate(products: List<Product>) {
    require(id.matches(draftIdentifier) && revision in 0 until Long.MAX_VALUE)
    require(cash.matches(editableCash))
    require(products.size <= MAX_PRODUCTS && products.distinctBy { it.id }.size == products.size)
    products.forEach { it.validate() }
    require(products.distinctBy { it.name.lowercase() }.size == products.size)
    require(selected == null || products.any { it.id == selected })
    require(taps.size <= MAX_TAPS && taps.all { it in 1L..100_000_000L })
    if (taps.isNotEmpty()) {
        val product = products.first { it.id == selected }
        require(mode == Mode.WEIGHT || taps.size == 1)
        require(price(product, mode, taps.sum()) != null)
    }
    lines.validate()
}

private fun json(write: JsonWriter.() -> Unit): String {
    val buffer = StringWriter()
    JsonWriter(buffer).use { it.write() }
    return buffer.toString()
}

private fun JsonWriter.product(product: Product) {
    beginArray().value(product.id).value(product.name).value(product.rate).endArray()
}

private fun JsonReader.product(): Product {
    beginArray()
    return Product(nextLong(), nextString(), nextLong()).also { endArray() }
}

private fun <T> JsonReader.list(limit: Int, read: JsonReader.() -> T): List<T> {
    beginArray()
    val result = mutableListOf<T>()
    while (hasNext()) {
        require(result.size < limit)
        result.add(read())
    }
    endArray()
    return result
}

private fun JsonWriter.lines(lines: List<Line>) {
    beginArray()
    for (line in lines) {
        beginArray().value(line.id)
        product(line.product)
        value(line.mode.name).value(line.grams).value(line.amount).endArray()
    }
    endArray()
}

private fun JsonReader.lines(): List<Line> = list(MAX_LINES) {
    beginArray()
    Line(nextLong(), product(), Mode.valueOf(nextString()), nextLong(), nextLong()).also { endArray() }
}

internal fun writeLines(lines: List<Line>): String = json { lines(lines) }

internal fun readLines(text: String): List<Line> =
    JsonReader(StringReader(text)).use { it.lines() }

internal fun writeActive(products: List<Product>, draft: Draft): String {
    draft.validate(products)
    return json {
        beginArray()
        beginArray()
        products.forEach { product(it) }
        endArray()
        value(draft.id).value(draft.revision)
        lines(draft.lines)
        value(draft.selected ?: 0L).value(draft.mode.name)
        beginArray()
        draft.taps.forEach { value(it) }
        endArray()
        value(draft.cash)
        endArray()
    }
}

internal fun readActive(text: String): Pair<List<Product>, Draft> =
    JsonReader(StringReader(text)).use { reader ->
        with(reader) {
            beginArray()
            val products = list(MAX_PRODUCTS) { product() }
            val draft = Draft(
                id = nextString(),
                revision = nextLong(),
                lines = lines(),
                selected = nextLong().takeUnless { it == 0L },
                mode = Mode.valueOf(nextString()),
                taps = list(MAX_TAPS) { nextLong() },
                cash = nextString(),
            )
            endArray()
            products to draft
        }
    }

// The checksum detects accidental damage. The file is neither encrypted nor signed.
internal data class Backup(
    val head: RegisterHead,
    val sales: List<PaidSale>,
    private val version: Long = BACKUP_VERSION,
) {
    fun register(): Register {
        val (products, draft) = readActive(head.active)
        return Register(products, draft, sales.map { it.receipt() }, head.zone)
    }

    fun encode(): ByteArray {
        require(sales.size <= MAX_SALES)
        val buffer = ByteArrayOutputStream()
        val digest = MessageDigest.getInstance("SHA-256")
        JsonWriter(DigestOutputStream(buffer, digest).writer(Charsets.UTF_8)).use { writer ->
            with(writer) {
                beginObject()
                name("format").value("Sukilo")
                name("version").value(version)
                name("zone").value(head.zone)
                name("next").value(head.nextNumber)
                name("active").value(head.active)
                name("receipts").beginArray()
                for (sale in sales) {
                    beginArray().value(sale.number).value(sale.source).value(sale.time).value(sale.date)
                    value(sale.cash).value(sale.total).value(sale.change).value(sale.lines)
                    when {
                        version == 1L -> require(sale.voidedAt == null)
                        sale.voidedAt == null -> nullValue()
                        else -> value(sale.voidedAt)
                    }
                    endArray()
                    require(buffer.size() <= RegisterStore.MAX_BACKUP_BYTES)
                }
                endArray()
                flush()
                name("sha256").value(Base64.getEncoder().encodeToString(digest.digest()))
                endObject()
            }
        }
        require(buffer.size() <= RegisterStore.MAX_BACKUP_BYTES)
        return buffer.toByteArray()
    }
}

private fun JsonReader.field(key: String) = require(nextName() == key)

internal fun readBackup(bytes: ByteArray): Backup {
    require(bytes.size in 1..RegisterStore.MAX_BACKUP_BYTES)
    val backup = JsonReader(ByteArrayInputStream(bytes).reader(Charsets.UTF_8)).use { reader ->
        with(reader) {
            beginObject()
            field("format")
            require(nextString() == "Sukilo")
            field("version")
            val version = nextLong()
            require(version in 1L..BACKUP_VERSION)
            field("zone")
            val zone = nextString()
            ZoneId.of(zone)
            field("next")
            val next = nextLong()
            field("active")
            val active = nextString()
            require(active.length <= 1_000_000)
            val (products, draft) = readActive(active)
            require(writeActive(products, draft) == active)
            field("receipts")
            val sources = mutableSetOf(draft.id)
            val numbers = mutableSetOf<Long>()
            val sales = list(MAX_SALES) {
                beginArray()
                val sale = PaidSale(
                    nextLong(), nextString(), nextLong(), nextString(),
                    nextLong(), nextLong(), nextLong(), nextString(),
                    voidedAt = when {
                        version == 1L -> null
                        peek() == JsonToken.NULL -> {
                            nextNull()
                            null
                        }
                        else -> nextLong().also { require(it > 0L) }
                    },
                )
                endArray()
                require(sale.number in 1 until next && numbers.add(sale.number))
                require(sale.source.matches(draftIdentifier) && sources.add(sale.source))
                require(sale.date == businessDate(sale.time, zone))
                require(sale.lines.length <= 500_000)
                val receipt = sale.receipt()
                receipt.lines.validate()
                require(receipt.lines.isNotEmpty() && writeLines(receipt.lines) == sale.lines)
                require(sale.cash in receipt.total..99_999_999_999_999_999L)
                require(sale.total == receipt.total && sale.change == receipt.change)
                sale
            }
            require(next == sales.size + 1L)
            field("sha256")
            nextString()
            endObject()
            Backup(RegisterHead(zone = zone, nextNumber = next, active = active), sales, version)
        }
    }
    // Re-encode using the source version so old backups still verify byte-for-byte. Also
    // rejects trailing content, coercions and duplicate keys before any DB writes.
    require(backup.encode().contentEquals(bytes))
    return backup
}
