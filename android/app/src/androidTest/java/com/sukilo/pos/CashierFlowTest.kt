package com.sukilo.pos

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.lifecycle.ViewModelProvider
import androidx.test.espresso.Espresso.pressBack
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assume.assumeTrue
import org.junit.Rule
import org.junit.Test

/** Run only on a fresh disposable register. Leaves one voided receipt and an unrelated draft. */
class CashierFlowTest {
    @get:Rule
    val screen = createAndroidComposeRule<MainActivity>()

    private fun await(matcher: SemanticsMatcher): SemanticsNodeInteraction {
        screen.waitUntil(timeoutMillis = 20_000) {
            screen.onAllNodes(matcher).fetchSemanticsNodes().size == 1
        }
        return screen.onNode(matcher)
    }

    private fun tap(label: String) {
        await(hasText(label) and hasClickAction() and isEnabled()).performClick()
    }

    private fun reveal(list: String, matcher: SemanticsMatcher): SemanticsNodeInteraction {
        await(hasTestTag(list)).performScrollToNode(matcher)
        return await(matcher)
    }

    private fun press(tag: String) {
        await(hasTestTag(tag) and isEnabled()).performScrollTo().performClick()
    }

    private fun checkout() {
        await(hasTestTag("checkout") and hasContentDescription("Checkout") and isEnabled()).performClick()
    }

    private fun digits(amount: String) {
        for (digit in amount) press(if (digit == '.') "cashDecimal" else "cashKey$digit")
    }

    private fun customCash(amount: String) {
        reveal("receiptList", hasTestTag("cashInput")).performClick()
        digits(amount)
        press("numericSubmit")
    }

    private fun verifyConfirmation(title: String, open: () -> Unit) {
        for (cancel in listOf("confirmNo", "confirmClose", "back")) {
            open()
            await(hasText(title))
            if (cancel == "back") pressBack() else press(cancel)
            screen.waitUntil(timeoutMillis = 10_000) {
                screen.onAllNodesWithTag("confirmYes").fetchSemanticsNodes().isEmpty()
            }
        }
        open()
        await(hasText(title))
        press("confirmYes")
    }

    private fun readRegister(): Register =
        RegisterStore(screen.activity.applicationContext).use { store -> runBlocking { store.load() } }

    @Test
    fun mixedOrderRequiresFullCashAndReopensFromSales() {
        val before = readRegister()
        val seed = listOf(
            Product(1, "Pork", 28000), Product(2, "Liver", 12000),
            Product(3, "Intestines", 10000), Product(4, "Head", 16000),
        )
        // Do not clear, reprice or append to a register that has already been used.
        assumeTrue(
            "Requires an unused debug register",
            screen.activity.packageName.endsWith(".debug") && before.products == seed &&
                before.receipts.isEmpty() && before.draft == Draft(id = before.draft.id),
        )

        await(hasTestTag("overviewTotal")).assertTextEquals("₱0")
        screen.onNodeWithText("Receipt").assertDoesNotExist()
        tap("Sales")
        press("previousDay")
        await(hasText("No sales on this date"))
        tap("New sale")
        verifySelectionsAndDiscard()
        press("product-1")
        tap("Custom kg")
        await(hasTestTag("numericSubmit")).assertIsNotEnabled()
        screen.onNodeWithTag("numericClear").assertDoesNotExist()
        digits("0.625")
        await(hasTestTag("cashKey1")).assertIsNotEnabled()
        press("numericSubmit")
        await(hasTestTag("order-total")).assertTextEquals("₱0")
        tap("OK")
        await(hasTestTag("order-total") and hasText("₱175"))
        await(hasTestTag("product-1")).assertIsNotSelected()
        press("product-2")
        tap("½ kg")
        tap("Overview")
        await(hasTestTag("overviewTotal")).assertTextEquals("₱0")
        tap("Back to order")
        await(hasTestTag("product-2")).assertIsNotSelected()
        await(hasTestTag("checkout")).assertIsEnabled()
        reveal("sellList", hasContentDescription("Remove Pork")).performClick()
        await(hasTestTag("order-total") and hasText("₱0"))
        press("product-1")
        tap("By budget")
        tap("₱100")
        await(hasContentDescription("Checkout")).assertIsNotEnabled()
        tap("OK")
        await(hasContentDescription("Checkout") and isEnabled())
        screen.activityRule.scenario.recreate()
        await(hasContentDescription("Checkout") and isEnabled())
        press("product-2")
        tap("½ kg")
        await(hasContentDescription("Checkout")).assertIsNotEnabled()
        tap("OK")
        checkout()

        reveal("receiptList", hasTestTag("receiptTotal")).assertTextEquals("₱160")
        screen.onNodeWithContentDescription("Remove Pork").assertDoesNotExist()
        screen.onNodeWithTag("cashCustom").assertDoesNotExist()
        customCash("150")
        await(hasTestTag("paymentDifference") and hasText("−₱10"))
        await(hasText("Short"))
        await(hasText("Complete sale")).assertIsNotEnabled()
        reveal("receiptList", hasTestTag("cashExact")).performClick()
        await(hasTestTag("paymentDifference") and hasText("₱0"))
        reveal("receiptList", hasTestTag("cash500")).performClick()
        await(hasTestTag("paymentDifference") and hasText("₱340"))
        reveal("receiptList", hasTestTag("cashInput")).performClick()
        press("numericSubmit")
        reveal("receiptList", hasTestTag("cash500")).assertIsSelected()
        reveal("receiptList", hasTestTag("cash1000")).performClick()
        await(hasTestTag("paymentDifference") and hasText("₱840"))
        reveal("receiptList", hasTestTag("cashInput")).performClick()
        press("cashKey1")
        await(hasTestTag("numericBuffer")).assertTextEquals("1")
        press("numericClose")
        reveal("receiptList", hasTestTag("cash1000")).assertIsSelected()
        await(hasTestTag("paymentDifference") and hasText("₱840"))
        reveal("receiptList", hasTestTag("cashInput")).performClick()
        repeat(4) { press("cashBackspace") }
        press("numericSubmit")
        await(hasTestTag("paymentDifference") and hasText("—"))
        await(hasTestTag("completeSale")).assertIsNotEnabled()
        reveal("receiptList", hasTestTag("cash1000")).assertIsNotSelected()
        customCash("200.25")
        await(hasTestTag("paymentDifference") and hasText("₱40.25"))
        reveal("receiptList", hasContentDescription("Edit order")).performClick()
        checkout()
        await(hasTestTag("completeSale")).assertIsNotEnabled()
        customCash("200")
        await(hasTestTag("paymentDifference") and hasText("₱40"))
        tap("Complete sale")
        await(hasText("Back to sales") and isEnabled())
        reveal("receiptList", hasTestTag("paidStamp")).assertTextEquals("PAID")

        val after = readRegister()
        assertEquals(before.receipts.size + 1, after.receipts.size)
        val sale = after.receipts.first()
        assertEquals(16000L, sale.total)
        assertEquals(4000L, sale.change)
        assertEquals(listOf(357L, 500L), sale.lines.map { it.grams })
        assertEquals(listOf(10000L, 6000L), sale.lines.map { it.amount })

        tap("Back to sales")
        await(hasTestTag("salesTotal")).assertTextEquals("₱160")
        tap("Overview")
        await(hasTestTag("overviewTotal")).assertTextEquals("₱160")
        reveal("overviewList", hasTestTag("latestReceipt")).performClick()
        await(hasTestTag("paidStamp"))
        tap("Back to sales")
        screen.onNodeWithText("Today").assertDoesNotExist()
        await(hasTestTag("salesCount")).assertTextEquals(after.receipts.size.toString())
        await(hasTestTag("salesTotal")).assertTextEquals("₱160")
        reveal("salesList", hasTestTag("receipt-${sale.number}")).performClick()
        await(hasTestTag("paidStamp")).assertTextEquals("PAID")
        await(hasText("Receipt #${sale.number.toString().padStart(3, '0')}"))
        reveal("receiptList", hasTestTag("receiptTotal")).assertTextEquals("₱160")
        reveal("receiptList", hasTestTag("cashReceived")).assertTextEquals("₱200")
        screen.onNodeWithTag("cashInput").assertDoesNotExist()
        screen.onNodeWithText("Complete sale").assertDoesNotExist()

        // Keep the same disposable register so there is a paid receipt to protect.
        screen.runOnIdle {
            val model = ViewModelProvider(screen.activity)[RegisterModel::class.java]
            model.pay()
            assertEquals(1, model.state!!.receipts.size)
            verifyDraftEdits(model)
        }
        tap("Products")
        await(hasText("Pork")).assertHasNoClickAction()
        await(hasContentDescription("Edit Pork")).performClick()
        press("productRate")
        digits("300")
        press("numericSubmit")
        tap("Save product")
        tap("Start selling")
        press("product-1")
        tap("½ kg")
        tap("OK")
        await(hasTestTag("order-total") and hasText("₱150"))
        screen.waitUntil(timeoutMillis = 20_000) {
            val saved = readRegister()
            saved.products.first().rate == 30000L && saved.draft.total == 15000L
        }
        assertEquals(sale, readRegister().receipts.single())
        verifyVoiding(sale)

        val saved = readRegister()
        tap("Products")
        await(hasContentDescription("Edit Liver")).performClick()
        verifyConfirmation("Remove product?") { tap("Remove product") }
        screen.waitUntil(timeoutMillis = 20_000) { readRegister().products.size == 3 }
        val edited = readRegister()
        assertEquals(saved.products.filterNot { it.id == 2L }, edited.products)
        assertEquals(saved.receipts, edited.receipts)
        assertEquals(saved.draft.copy(revision = saved.draft.revision + 1), edited.draft)
    }

    private fun verifySelectionsAndDiscard() {
        press("product-1")
        tap("¼ kg")
        tap("½ kg")
        await(hasText("½ kg · ₱140"))
        tap("½ kg")
        await(hasText("OK")).assertIsNotEnabled()
        tap("By weight")
        await(hasText("Choose weight or budget."))
        await(hasTestTag("product-1")).assertIsSelected()
        tap("By budget")
        tap("₱100")
        tap("₱100")
        await(hasText("OK")).assertIsNotEnabled()
        tap("Custom ₱")
        digits("20")
        press("cashBackspace")
        press("cashBackspace")
        await(hasTestTag("numericSubmit")).assertIsNotEnabled()
        digits("125")
        press("numericSubmit")
        await(hasText("≈ 446 g · ₱125"))
        tap("Custom ₱")
        await(hasText("OK")).assertIsNotEnabled()
        press("product-1")
        await(hasTestTag("product-1")).assertIsNotSelected()
        press("product-1")
        tap("¼ kg")
        tap("OK")
        verifyConfirmation("Discard order?") {
            await(hasTestTag("order-total") and hasText("₱70"))
            reveal("sellList", hasTestTag("discardOrder")).performClick()
        }
        await(hasTestTag("order-total") and hasText("₱0"))
        await(hasContentDescription("Checkout")).assertIsNotEnabled()
    }

    private fun verifyVoiding(sale: Receipt) {
        val draft = readRegister().draft
        tap("Sales")
        reveal("salesList", hasTestTag("receipt-${sale.number}")).performClick()
        verifyConfirmation("Void sale?") {
            assertEquals(sale, readRegister().receipts.single())
            reveal("receiptList", hasTestTag("voidSale")).performClick()
        }
        screen.waitUntil(timeoutMillis = 20_000) {
            readRegister().receipts.single().voidedAt != null
        }
        reveal("receiptList", hasTestTag("voidedStamp")).assertTextEquals("VOIDED")
        screen.onNodeWithTag("voidSale").assertDoesNotExist()
        val saved = readRegister()
        assertEquals(draft, saved.draft)
        val voided = saved.receipts.single()
        assertNotNull(voided.voidedAt)
        assertEquals(sale, voided.copy(voidedAt = null))
        tap("Back to sales")
        await(hasTestTag("salesTotal")).assertTextEquals("₱0")
        await(hasTestTag("salesCount")).assertTextEquals("0")
        reveal("salesList", hasTestTag("filterPaid")).assertIsSelected()
        screen.onNodeWithTag("receipt-${sale.number}").assertDoesNotExist()
        reveal("salesList", hasTestTag("filterVoided")).performClick()
        reveal("salesList", hasTestTag("receipt-${sale.number}")).performClick()
        reveal("receiptList", hasTestTag("voidedStamp")).assertTextEquals("VOIDED")
        reveal("receiptList", hasTestTag("cashReceived")).assertTextEquals("₱200")
        screen.onNodeWithTag("voidSale").assertDoesNotExist()
        tap("Overview")
        await(hasTestTag("overviewTotal")).assertTextEquals("₱0")
        tap("Back to order")
        await(hasTestTag("order-total")).assertTextEquals("₱150")
    }

    private fun verifyDraftEdits(model: RegisterModel) = with(model) {
        fun draft() = state!!.draft
        fun clearLines() = draft().lines.forEach { remove(it.id) }
        newSale()
        select(1)
        enter(1000)
        enter(500)
        assertEquals(14000L, preview(state!!)!!.amount)
        undo()
        confirm()
        assertEquals(0L, draft().total)
        enter(1000)
        confirm()
        assertEquals(28000L, draft().total)
        clearLines()

        select(3)
        enter(750)
        confirm()
        select(4)
        enter(250)
        confirm()
        assertEquals(11500L, draft().total)
        clearLines()

        select(1)
        mode(Mode.BUDGET)
        enter(10000)
        confirm()
        select(2)
        enter(500)
        assertEquals(10000L, draft().total)
        confirm()
        assertEquals(16000L, draft().total)
        go(Page.RECEIPT)
        cash("200")
        remove(draft().lines.last().id)
        assertEquals(16000L, draft().total)
        go(Page.SELL)
        assertEquals("", draft().cash)
        remove(draft().lines.last().id)
        assertEquals("", draft().cash)
        assertEquals(10000L, draft().total)
        clearLines()

        go(Page.SELL)
        select(2)
        enter(250)
        select(1)
        assertEquals(emptyList<Long>(), draft().taps)
        enter(675, replace = true)
        confirm()
        confirm()
        assertEquals(18900L, draft().lines.single().amount)
        select(1)
        enter(675, replace = true)
        confirm()
        val second = draft().lines[1]
        remove(draft().lines.first().id)
        assertEquals(second, draft().lines.single())
        remove(second.id)
        assertEquals(0L, draft().total)
    }
}
