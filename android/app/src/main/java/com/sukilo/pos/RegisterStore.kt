package com.sukilo.pos

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Index
import androidx.room.Insert
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Upsert
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import java.time.Instant
import java.time.ZoneId
import java.util.concurrent.Callable
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

// One bounded, ordered snapshot per editable register. Its existence is the seed flag.
@Entity(tableName = "register")
internal data class RegisterHead(
    @PrimaryKey val slot: Int = 1,
    val zone: String,
    val nextNumber: Long,
    val active: String,
)

@Entity(
    tableName = "receipts",
    indices = [Index(value = ["source"], unique = true), Index(value = ["date", "time"])],
)
internal data class PaidSale(
    @PrimaryKey val number: Long,
    val source: String,
    val time: Long,
    val date: String,
    val cash: Long,
    val total: Long,
    val change: Long,
    val lines: String,
    val voidedAt: Long? = null,
) {
    fun receipt() = Receipt(number, time, date, readLines(lines), cash, voidedAt)
}

@Dao
internal interface RegisterDao {
    @Query("SELECT * FROM register WHERE slot = 1")
    fun head(): RegisterHead?

    @Upsert
    fun write(head: RegisterHead)

    @Query("SELECT * FROM receipts ORDER BY time DESC, number DESC")
    fun history(): List<PaidSale>

    @Query("SELECT * FROM receipts WHERE source = :source LIMIT 1")
    fun bySource(source: String): PaidSale?

    @Insert
    fun insert(sale: PaidSale)

    @Query("UPDATE receipts SET voidedAt = :now WHERE number = :number AND voidedAt IS NULL")
    fun markVoided(number: Long, now: Long)

    @Query("DELETE FROM receipts")
    fun clearHistory()
}

@Database(entities = [RegisterHead::class, PaidSale::class], version = 2, exportSchema = true)
internal abstract class RegisterDatabase : RoomDatabase() {
    abstract fun registerDao(): RegisterDao
}

private val addReceiptVoids = object : Migration(1, 2) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE receipts ADD COLUMN voidedAt INTEGER")
    }
}

class RegisterStore internal constructor(
    context: Context,
    name: String,
    private val afterInsert: () -> Unit = {},
) : AutoCloseable {
    constructor(context: Context) : this(context, "sukilo.db")

    companion object {
        const val MAX_BACKUP_BYTES = 32 * 1024 * 1024
    }

    private val db = Room.databaseBuilder(
        context.applicationContext,
        RegisterDatabase::class.java,
        name,
    ).addMigrations(addReceiptVoids).build()

    private suspend fun <T> transaction(operation: RegisterDao.() -> T): T =
        withContext(Dispatchers.IO) {
            db.runInTransaction(Callable { db.registerDao().operation() })
        }

    private fun RegisterDao.initialized(): RegisterHead {
        head()?.let { return it }
        check(history().isEmpty())
        val products = listOf(
            Product(1, "Pork", 28_000),
            Product(2, "Liver", 12_000),
            Product(3, "Intestines", 10_000),
            Product(4, "Head", 16_000),
        )
        return RegisterHead(
            zone = ZoneId.systemDefault().id,
            nextNumber = 1,
            active = writeActive(products, Draft()),
        ).also { write(it) }
    }

    suspend fun load(): Register = transaction { Backup(initialized(), history()).register() }

    suspend fun activeDraft(): Draft = transaction { readActive(initialized().active).second }

    suspend fun save(register: Register) = transaction {
        val current = initialized()
        val previous = readActive(current.active).second
        val draft = register.draft
        // Delayed UI events from a completed sale must never recreate the old draft.
        require(draft.id == previous.id && draft.revision >= previous.revision)
        require(register.zone == current.zone)
        write(current.copy(active = writeActive(register.products, draft)))
    }

    suspend fun pay(draft: Draft, now: Long): Receipt = transaction {
        // A retry after a successful commit can arrive after a new order has started.
        bySource(draft.id)?.let { return@transaction it.receipt() }
        val current = initialized()
        val (products, saved) = readActive(current.active)
        require(draft == saved && saved.lines.isNotEmpty() && saved.taps.isEmpty())
        val cash = requireNotNull(parseMoney(saved.cash))
        require(cash >= saved.total)
        val sale = PaidSale(
            number = current.nextNumber,
            source = saved.id,
            time = now,
            date = businessDate(now, current.zone),
            cash = cash,
            total = saved.total,
            change = cash - saved.total,
            lines = writeLines(saved.lines),
        )
        insert(sale)
        afterInsert()
        write(current.copy(nextNumber = Math.addExact(sale.number, 1L), active = writeActive(products, Draft())))
        sale.receipt()
    }

    // Keep the original source ID and receipt number reserved even after correction.
    suspend fun voidSale(number: Long): Register = transaction {
        val head = initialized()
        markVoided(number, System.currentTimeMillis())
        val sales = history()
        require(sales.any { it.number == number && it.voidedAt != null })
        Backup(head, sales).register()
    }

    suspend fun exportBackup(): ByteArray = withContext(Dispatchers.IO) {
        transaction { Backup(initialized(), history()) }.encode()
    }

    suspend fun inspectBackup(bytes: ByteArray): Register = withContext(Dispatchers.IO) {
        readBackup(bytes).register()
    }

    suspend fun restoreBackup(bytes: ByteArray): Register = withContext(Dispatchers.IO) {
        // Revalidate even after preview, before acquiring the write lock.
        val backup = readBackup(bytes)
        val register = backup.register()
        transaction {
            clearHistory()
            backup.sales.forEach { insert(it) }
            write(backup.head)
        }
        register
    }

    override fun close() = db.close()
}

internal fun businessDate(epochMillis: Long, zone: String): String =
    Instant.ofEpochMilli(epochMillis).atZone(ZoneId.of(zone)).toLocalDate().toString()
