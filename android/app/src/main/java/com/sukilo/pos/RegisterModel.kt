package com.sukilo.pos

import android.app.Application
import android.net.Uri
import androidx.compose.runtime.*
import androidx.core.content.edit
import androidx.lifecycle.AndroidViewModel
import kotlinx.coroutines.*
import kotlinx.coroutines.channels.Channel
import java.io.ByteArrayOutputStream

data class Destination(val page: Page, val receipt: Long? = null)
enum class Picker { EXPORT, IMPORT }
data class RestorePreview(val bytes: ByteArray, val data: Register)

class RegisterModel(app: Application) : AndroidViewModel(app), Actions {
    private val store = RegisterStore(app)
    private val setup = app.getSharedPreferences("setup", 0)
    private val resolver = app.contentResolver
    private val commands = Channel<suspend () -> Unit>(Channel.UNLIMITED)
    val messages = Channel<String>(Channel.CONFLATED)
    var state by mutableStateOf<Register?>(null)
        private set
    var destination by mutableStateOf(Destination(Page.PRODUCTS))
        private set
    var busy by mutableStateOf(true)
        private set
    var failure by mutableStateOf<String?>(null)
        private set
    var picker by mutableStateOf<Picker?>(null)
    var restorePreview by mutableStateOf<RestorePreview?>(null)
        private set
    var restoreVersion by mutableIntStateOf(0)
        private set
    private var pendingPayment: Draft? = null

    init {
        // Apply input immediately on the main thread. Persist snapshots in tap order,
        // with payment and backups queued behind all outstanding draft writes.
        // Closing the activity closes the channel, but lets accepted writes finish.
        CoroutineScope(Dispatchers.Main.immediate).launch {
            try {
                for (work in commands) {
                    try {
                        work()
                    } catch (cancelled: CancellationException) {
                        throw cancelled
                    } catch (_: Exception) {
                        failure = "Storage unavailable. Check free space and retry before continuing."
                        busy = false
                    }
                }
            } finally {
                withContext(NonCancellable + Dispatchers.IO) { store.close() }
            }
        }
        retry()
    }

    override fun onCleared() {
        commands.close()
    }

    fun retry() {
        busy = true
        failure = null
        commands.trySend {
            val payment = pendingPayment
            if (payment != null) {
                finishPayment(payment)
            } else {
                val current = state
                if (current == null) {
                    val saved = store.load()
                    state = saved
                    if (saved.draft.lines.isNotEmpty() || saved.draft.taps.isNotEmpty() ||
                        (saved.products.isNotEmpty() && setup.getBoolean("selling", false))) {
                        destination = Destination(Page.SELL)
                    }
                } else {
                    store.save(current)
                }
                busy = false
            }
        }
    }

    private fun hint(text: String) { messages.trySend(text) }

    private val active: Register?
        get() = state?.takeUnless { busy || failure != null || restorePreview != null }

    private fun update(register: Register, draft: Draft = register.draft) {
        val next = register.copy(draft = draft.copy(revision = draft.revision + 1))
        state = next
        commands.trySend { if (failure == null) store.save(next) }
    }

    override fun go(page: Page) {
        val current = active ?: return
        if (page == Page.SELL) setup.edit { putBoolean("selling", true) }
        if (page == Page.RECEIPT && current.draft.taps.isNotEmpty()) {
            hint("Confirm the item or undo the selection first.")
            destination = Destination(Page.SELL)
            return
        }
        destination = Destination(page)
    }

    fun back() {
        if (destination.receipt != null) go(Page.SALES)
        else if (destination.page == Page.RECEIPT) go(Page.SELL)
        else go(Page.PRODUCTS)
    }

    override fun saveProduct(id: Long?, name: String, rate: Long) {
        val current = active ?: return
        val clean = name.trim()
        val products = current.products
        if (rate !in 100L..999_999L || clean.length !in 1..80 || clean.any(Char::isISOControl) ||
            products.any { it.id != id && it.name.lowercase() == clean.lowercase() }
        ) return hint("Use a unique name and a valid price.")
        if (id == null && products.size >= 500) return hint("The product list is full.")
        val list = if (id == null) {
            val maxId = maxOf(
                products.maxOfOrNull { it.id } ?: 0,
                current.draft.lines.maxOfOrNull { it.product.id } ?: 0,
                current.receipts.maxOfOrNull { r -> r.lines.maxOf { it.product.id } } ?: 0,
            )
            products + Product(maxId + 1, clean, rate)
        } else products.map { if (it.id == id) Product(id, clean, rate) else it }
        val draft = current.draft
        val changed = id != null && draft.selected == id && draft.taps.isNotEmpty()
        update(current.copy(products = list), if (changed) draft.copy(taps = emptyList()) else draft)
        if (changed) hint("Product edited. Choose its quantity again.")
    }

    override fun archive(id: Long) {
        val current = active ?: return
        val draft = current.draft
        update(current.copy(products = current.products.filterNot { it.id == id }),
            if (draft.selected == id) draft.copy(selected = null, taps = emptyList()) else draft)
    }

    override fun select(id: Long) {
        val current = active ?: return
        if (current.draft.selected == id || current.products.none { it.id == id }) return
        update(current, current.draft.copy(selected = id, taps = emptyList()))
    }

    override fun mode(mode: Mode) {
        val current = active ?: return
        if (current.draft.mode != mode) update(current, current.draft.copy(mode = mode, taps = emptyList()))
    }

    override fun enter(value: Long, replace: Boolean) {
        val current = active ?: return
        val draft = current.draft
        if (value !in 1L..100_000_000L) return hint("Enter a valid amount.")
        val taps = if (replace || draft.mode == Mode.BUDGET) listOf(value) else draft.taps + value
        val next = draft.copy(taps = taps)
        if (taps.size > 1000 || preview(current.copy(draft = next)) == null) {
            return hint("Choose a quantity between 1 g and 99,999 g with a positive price.")
        }
        update(current, next)
    }

    override fun undo() {
        val current = active ?: return
        val draft = current.draft
        if (draft.taps.isNotEmpty()) update(current, draft.copy(taps = draft.taps.dropLast(1)))
    }

    override fun confirm() {
        val current = active ?: return
        val next = current.confirmed() ?: return
        if (next.lines.size > 500) return hint("Complete this order before adding more items.")
        update(current, next)
    }

    override fun remove(id: Long) {
        val current = active ?: return
        val draft = current.draft
        if (draft.lines.none { it.id == id }) return
        update(current, draft.copy(lines = draft.lines.filterNot { it.id == id }, cash = ""))
    }

    override fun cash(text: String) {
        val current = active ?: return
        if (destination != Destination(Page.RECEIPT) || !text.matches(Regex("""[0-9]{0,15}(?:\.[0-9]{0,2})?"""))) return
        update(current, current.draft.copy(cash = text))
    }

    override fun pay() {
        val draft = active?.draft ?: return
        if (destination != Destination(Page.RECEIPT) || draft.lines.isEmpty() || draft.taps.isNotEmpty()) return
        if ((parseMoney(draft.cash) ?: 0) < draft.total) return hint("Enter enough cash to pay the total.")
        busy = true
        pendingPayment = draft
        commands.trySend { if (failure == null) finishPayment(draft) }
    }

    private suspend fun finishPayment(draft: Draft) {
        // A lost acknowledgement may mean Room already replaced this draft.
        val current = requireNotNull(state)
        if (store.activeDraft().id == draft.id) store.save(current)
        val receipt = store.pay(draft, System.currentTimeMillis())
        state = current.copy(draft = store.activeDraft(), receipts = listOf(receipt) + current.receipts)
        destination = Destination(Page.RECEIPT, receipt.number)
        pendingPayment = null
        busy = false
    }

    override fun openReceipt(number: Long) {
        if (active?.receipts?.any { it.number == number } == true) destination = Destination(Page.RECEIPT, number)
    }

    override fun newSale() = go(Page.SELL)
    override fun backup() { if (active != null) picker = Picker.EXPORT }
    override fun restore() { if (active != null) picker = Picker.IMPORT }

    fun handleFile(uri: Uri?, exporting: Boolean) {
        if (uri == null || active == null) return
        busy = true
        commands.trySend {
            if (failure == null) try {
                if (exporting) {
                    val bytes = store.exportBackup()
                    withContext(Dispatchers.IO) {
                        requireNotNull(resolver.openOutputStream(uri, "wt")).use { it.write(bytes) }
                    }
                    hint("Backup saved.")
                } else {
                    val bytes = withContext(Dispatchers.IO) {
                        requireNotNull(resolver.openInputStream(uri)).use { input ->
                            val out = ByteArrayOutputStream()
                            val buffer = ByteArray(8192)
                            while (true) {
                                val n = input.read(buffer)
                                if (n == -1) break
                                require(out.size() + n <= RegisterStore.MAX_BACKUP_BYTES)
                                out.write(buffer, 0, n)
                            }
                            out.toByteArray()
                        }
                    }
                    restorePreview = RestorePreview(bytes, store.inspectBackup(bytes))
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                hint(if (exporting) "Backup failed. Try another location." else "Cannot read this backup. Nothing changed.")
            } finally {
                busy = false
            }
        }
    }

    fun confirmRestore(approved: Boolean) {
        val preview = restorePreview ?: return
        restorePreview = null
        if (!approved) return
        busy = true
        commands.trySend {
            try {
                state = store.restoreBackup(preview.bytes)
                restoreVersion++
                destination = Destination(Page.PRODUCTS)
                hint("Backup restored.")
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                hint("Restore failed. Your records were kept.")
            } finally {
                busy = false
            }
        }
    }
}

fun Register.confirmed(): Draft? {
    val pending = preview(this) ?: return null
    val nextId = maxOf(draft.revision, draft.lines.maxOfOrNull { it.id } ?: 0) + 1L
    return draft.copy(lines = draft.lines + pending.copy(id = nextId), taps = emptyList(), cash = "")
}
