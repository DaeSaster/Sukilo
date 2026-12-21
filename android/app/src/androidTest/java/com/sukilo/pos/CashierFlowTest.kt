package com.sukilo.pos

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.lifecycle.ViewModelProvider
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assume.assumeTrue
import org.junit.Rule
import org.junit.Test

/** Run on a disposable, newly installed debug build. The test leaves one sample receipt. */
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

    private fun customCash(amount: String) {
        reveal("receiptList", hasTestTag("cashCustom")).performClick()
        for (digit in amount) press(if (digit == '.') "cashDecimal" else "cashKey$digit")
        press("useCash")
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
        await(hasTestTag("product-1")).performClick()
        tap("Custom kg")
        await(hasTestTag("customAmount")).performTextReplacement("0.625")
        tap("Use weight")
        await(hasTestTag("order-total")).assertTextEquals("₱0")
        tap("OK")
        await(hasTestTag("order-total") and hasText("₱175"))
        tap("Overview")
        await(hasTestTag("overviewTotal")).assertTextEquals("₱0")
        tap("Back to order")
        reveal("sellList", hasContentDescription("Remove Pork")).performClick()
        await(hasTestTag("order-total") and hasText("₱0"))
        tap("By budget")
        tap("₱100")
        await(hasText("Checkout")).assertIsNotEnabled()
        tap("OK")
        await(hasText("Checkout") and isEnabled())
        screen.activityRule.scenario.recreate()
        await(hasText("Checkout") and isEnabled())
        await(hasTestTag("product-2")).performClick()
        tap("By weight")
        tap("½ kg")
        await(hasText("Checkout")).assertIsNotEnabled()
        tap("OK")
        tap("Checkout")

        reveal("receiptList", hasTestTag("receiptTotal")).assertTextEquals("₱160")
        screen.onNodeWithContentDescription("Remove Pork").assertDoesNotExist()
        customCash("150")
        await(hasTestTag("paymentDifference") and hasText("−₱10"))
        await(hasText("Short"))
        await(hasText("Complete sale")).assertIsNotEnabled()
        reveal("receiptList", hasTestTag("cashExact")).performClick()
        await(hasTestTag("paymentDifference") and hasText("₱0"))
        reveal("receiptList", hasTestTag("cash500")).performClick()
        await(hasTestTag("paymentDifference") and hasText("₱340"))
        reveal("receiptList", hasTestTag("cash1000")).performClick()
        await(hasTestTag("paymentDifference") and hasText("₱840"))
        reveal("receiptList", hasTestTag("cashInput")).performClick()
        press("cashKey1")
        press("cashClose")
        await(hasTestTag("paymentDifference") and hasText("₱840"))
        customCash("200.25")
        await(hasTestTag("paymentDifference") and hasText("₱40.25"))
        customCash("200")
        await(hasTestTag("paymentDifference") and hasText("₱40"))
        tap("Complete sale")
        await(hasTestTag("paidStamp")).assertTextEquals("PAID")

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
        await(hasTestTag("cashReceived")).assertTextEquals("₱200")
        screen.onNodeWithTag("cashInput").assertDoesNotExist()
        screen.onNodeWithText("Complete sale").assertDoesNotExist()

        // Keep the same disposable register so there is a paid receipt to protect.
        screen.runOnIdle {
            val model = ViewModelProvider(screen.activity)[RegisterModel::class.java]
            model.pay()
            assertEquals(1, model.state!!.receipts.size)
            verifyDraftEdits(model)
            model.saveProduct(1, "Fresh pork", 30000)
            model.select(1)
            model.enter(500)
            assertEquals(15000L, preview(model.state!!)!!.amount)
            assertEquals(seed.first(), model.state!!.receipts.single().lines.first().product)
            model.undo()
        }
        screen.waitUntil(timeoutMillis = 20_000) {
            val saved = readRegister()
            saved.products.first().rate == 30000L && saved.draft.taps.isEmpty()
        }
        assertEquals(sale, readRegister().receipts.single())
    }

    private fun verifyDraftEdits(model: RegisterModel) = with(model) {
        fun draft() = state!!.draft
        fun clearLines() = draft().lines.forEach { remove(it.id) }
        newSale()
        select(1)
        enter(1000)
        enter(500)
        assertEquals(42000L, preview(state!!)!!.amount)
        undo()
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
        mode(Mode.WEIGHT)
        enter(500)
        assertEquals(10000L, draft().total)
        confirm()
        assertEquals(16000L, draft().total)
        go(Page.RECEIPT)
        cash("200")
        remove(draft().lines.last().id)
        assertEquals(16000L, draft().total)
        go(Page.SELL)
        remove(draft().lines.last().id)
        assertEquals("", draft().cash)
        assertEquals(10000L, draft().total)
        clearLines()

        go(Page.SELL)
        enter(250)
        select(1)
        assertEquals(emptyList<Long>(), draft().taps)
        enter(675, replace = true)
        confirm()
        confirm()
        assertEquals(18900L, draft().lines.single().amount)
        enter(675, replace = true)
        confirm()
        val second = draft().lines[1]
        remove(draft().lines.first().id)
        assertEquals(second, draft().lines.single())
        remove(second.id)
        assertEquals(0L, draft().total)
    }
}
