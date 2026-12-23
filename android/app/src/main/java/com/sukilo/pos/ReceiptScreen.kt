package com.sukilo.pos

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.foundation.text.TextAutoSize
import androidx.activity.compose.BackHandler
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun ReceiptScreen(register: Register, paid: Receipt?, actions: Actions, busy: Boolean, justPaid: Boolean) {
    val draft = register.draft
    val lines = paid?.lines ?: draft.lines
    val total = paid?.total ?: draft.total
    val cash = paid?.cash ?: parseMoney(draft.cash)
    val hasOrder = draft.lines.isNotEmpty() || draft.taps.isNotEmpty()
    val takingCash = paid == null && lines.isNotEmpty() && draft.taps.isEmpty()
    var showPad by rememberSaveable(draft.id) { mutableStateOf(false) }
    var chosen by rememberSaveable(draft.id, total) { mutableIntStateOf(-1) }
    var voidPrompt by rememberSaveable(paid?.number) { mutableStateOf(false) }
    if (paid != null && paid.voidedAt == null && voidPrompt) {
        EditorDialog(
            "Void sale?", "Void sale", { voidPrompt = false },
            { voidPrompt = false; actions.voidSale(paid.number) },
            enabled = !busy, cancel = "Keep sale", danger = true,
        ) {
            Text("This removes the sale from your totals. The receipt stays in Sales as voided. This cannot be undone.")
            Column(Modifier.fillMaxWidth().panel(Peach, raised = false).padding(12.dp)) {
                Text("Receipt #${paid.number.toString().padStart(3, '0')} · ${paid.date}", color = Ink)
                Text(money(paid.total), color = Ink, fontSize = 23.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
    // Start a just-completed sale at its cash/change row, even on long orders.
    // Receipts opened for review start at the header instead.
    val listState = rememberLazyListState(initialFirstVisibleItemIndex = if (justPaid) lines.size + 3 else 0)

    if (showPad && takingCash) {
        InlineCash(draft, busy, chosen, onCancel = { showPad = false }) { amount, shortcut ->
            actions.cash(amount)
            chosen = shortcut
            showPad = false
        }
        return
    }

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val narrow = maxWidth.value / LocalDensity.current.fontScale < 345f
        val stacked = narrow || lines.any {
            it.amount >= 10_000_000L || (it.amount >= 100_000L && it.amount % 100L != 0L) ||
                (it.product.rate >= 100_000L && it.product.rate % 100L != 0L)
        }
        val shortScreen = maxHeight < 480.dp
        val footerLimit = maxHeight * .55f
        Column(Modifier.fillMaxSize()) {
            LazyColumn(
                Modifier.weight(1f).fillMaxWidth().testTag("receiptList"),
                state = listState,
                contentPadding = PaddingValues(bottom = 10.dp),
            ) {
                item { MarketHeader(if (paid == null) "Checkout" else "Receipt") }
                if (lines.isEmpty()) {
                    item { Text("No items yet", Modifier.padding(18.dp), color = Ink) }
                } else {
                    item {
                        SlipHeading(paid, register.zone, lines.size, busy) { actions.go(Page.SELL) }
                        ReceiptRow(null, stacked)
                    }
                    items(lines, key = { it.id }) { line -> ReceiptRow(line, stacked) }
                    item {
                        AmountBand("Total", money(total), Color.Transparent, Ink, "receiptTotal",
                            Modifier.tableSection(Peach, bottom = true))
                    }
                    item {
                        Column(Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp)) {
                            if (paid != null) {
                                Column(Modifier.fillMaxWidth().panel()) {
                                    AmountBand("Cash received", money(paid.cash), Ice, Ocean, "cashReceived",
                                        icon = Mark.BILL)
                                    DottedRule()
                                    Difference(paid.cash, total)
                                }
                            } else if (takingCash) {
                                CashEntry(draft.cash, total, busy, chosen, open = { showPad = true }) { index, amount ->
                                    chosen = index
                                    actions.cash(amount)
                                }
                            } else {
                                Text("Confirm or undo the pending item in Sell before taking payment.")
                            }
                            if (lines.any { it.mode == Mode.BUDGET }) {
                                Text("≈ Estimated weight for a fixed budget.", Modifier.padding(top = 12.dp),
                                    fontSize = 13.sp, color = Ink)
                            }
                            if (paid != null) {
                                if (paid.voidedAt == null) {
                                    Row(Modifier.padding(top = 8.dp).fillMaxWidth().heightIn(min = 48.dp)
                                        .testTag("voidSale").clickable(!busy, role = Role.Button) { voidPrompt = true },
                                        horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                                        BinIcon()
                                        Spacer(Modifier.width(7.dp))
                                        Text("Void sale", color = Berry, fontWeight = FontWeight.Bold)
                                    }
                                } else {
                                    Text("Excluded from sales totals", color = Berry, textAlign = TextAlign.Center,
                                        modifier = Modifier.fillMaxWidth().padding(top = 12.dp)
                                            .panel(Rose, raised = false).padding(12.dp))
                                }
                            }
                        }
                    }
                }
            }
            Column(
                Modifier.fillMaxWidth().heightIn(max = footerLimit).verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = if (shortScreen) 4.dp else 10.dp),
                verticalArrangement = Arrangement.spacedBy(if (shortScreen) 6.dp else 12.dp),
            ) {
                when {
                    paid != null -> {
                        ActionButton("Back to sales", { actions.go(Page.SALES) }, Modifier.fillMaxWidth(), !busy, Paper)
                        ActionButton(if (hasOrder) "Back to order" else "New sale", actions::newSale,
                            Modifier.fillMaxWidth(), !busy)
                    }
                    takingCash -> {
                        Difference(cash, total, framed = true, compact = shortScreen)
                        ActionButton("Complete sale", actions::pay, Modifier.fillMaxWidth().testTag("completeSale"),
                            enabled = !busy && total > 0 && cash != null && cash >= total)
                    }
                    else -> ActionButton(if (hasOrder) "Back to order" else "Start selling",
                        { actions.go(Page.SELL) }, Modifier.fillMaxWidth(), !busy)
                }
            }
        }
    }
}

@Composable
private fun SlipHeading(paid: Receipt?, zone: String, count: Int, busy: Boolean, edit: () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(16.dp, 10.dp, 16.dp, 12.dp),
        verticalAlignment = Alignment.CenterVertically) {
        if (paid == null) {
            Text(if (count == 1) "1 item" else "$count items", Modifier.weight(1f),
                color = Ink, fontWeight = FontWeight.Bold, fontSize = 20.sp)
            Box(Modifier.size(48.dp).panel(Lilac, 10.dp, raised = false)
                .semantics { contentDescription = "Edit order" }
                .clickable(!busy, role = Role.Button, onClick = edit), contentAlignment = Alignment.Center) {
                Symbol(Mark.EDIT, Ink)
            }
        } else {
            Column(Modifier.weight(1f)) {
                Text("Receipt #" + paid.number.toString().padStart(3, '0'), fontWeight = FontWeight.Bold,
                    color = Ink, fontSize = 20.sp)
                val day = LocalDate.parse(paid.date).format(DateTimeFormatter.ofPattern("MMM d, uuuu", Locale.ENGLISH))
                Text(day + " · " + timeLabel(paid, zone), color = Ink, fontSize = 13.sp)
            }
            val stamp = remember { Animatable(1.16f) }
            LaunchedEffect(stamp) { stamp.animateTo(1f, tween(190)) }
            val voided = paid.voidedAt != null
            val stampColor = if (voided) Berry else Leaf
            Row(Modifier.rotate(-4f).scale(stamp.value).background(if (voided) Rose else Mint, RoundedCornerShape(7.dp))
                .border(1.dp, stampColor, RoundedCornerShape(7.dp)).padding(9.dp, 6.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                if (!voided) Symbol(Mark.CHECK, Leaf)
                Text(if (voided) "VOIDED" else "PAID", Modifier.testTag(if (voided) "voidedStamp" else "paidStamp"),
                    fontSize = 13.sp, color = stampColor)
            }
        }
    }
}

// The table is drawn one lazy row at a time. Even 500 lines never need a single tall bitmap.
private fun Modifier.tableSection(fill: Color, top: Boolean = false, bottom: Boolean = false) =
    fillMaxWidth().padding(horizontal = 16.dp).drawBehind {
        val radius = 14.dp.toPx()
        val stroke = 1.dp.toPx()
        val y = if (top) 0f else -radius
        val extent = size.height + (if (bottom) 0f else radius) - y
        val corner = CornerRadius(radius)
        clipRect(right = size.width + 3.dp.toPx(), bottom = size.height + if (bottom) 3.dp.toPx() else 0f) {
            val box = Size(size.width - stroke, extent - stroke)
            val origin = Offset(stroke / 2, y + stroke / 2)
            val shadow = origin + Offset(2.dp.toPx(), 2.dp.toPx())
            drawRoundRect(Peach, shadow, box, corner)
            drawRoundRect(Outline, shadow, box, corner, style = Stroke(stroke))
            drawRoundRect(fill, origin, box, corner)
            drawRoundRect(Outline, origin, box, corner, style = Stroke(stroke))
        }
    }

@Composable
private fun DottedRule() {
    Canvas(Modifier.fillMaxWidth().height(1.dp)) {
        val dash = 3.dp.toPx()
        drawLine(Ink.copy(alpha = .43f), Offset.Zero, Offset(size.width, 0f),
            strokeWidth = 1.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(dash, dash)))
    }
}

@Composable
private fun ReceiptRow(line: Line?, stacked: Boolean) {
    val header = line == null
    val budget = line?.mode == Mode.BUDGET
    val quantity = when {
        line == null -> "Weight"
        budget -> "≈ " + line.grams + " g"
        else -> weight(line.grams)
    }
    val rate = if (line == null) "Price/kg" else money(line.product.rate)
    val amount = if (line == null) "Amount" else money(line.amount)
    val styleSize = if (header) 12.sp else 14.sp
    Column(Modifier.tableSection(if (header) Lilac else Paper, top = header)) {
        Column(Modifier.fillMaxWidth().heightIn(min = if (header) 41.dp else 56.dp).padding(12.dp, 7.dp),
            verticalArrangement = Arrangement.Center) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Column(Modifier.weight(if (stacked) 1f else .31f)) {
                    Text(line?.product?.name ?: "Item", color = Ink, fontSize = styleSize, lineHeight = 18.sp)
                    if (budget) Text("Budget", Modifier.background(Lilac, RoundedCornerShape(4.dp)).padding(3.dp, 1.dp),
                        color = Ink, fontSize = 12.sp, lineHeight = 16.sp)
                }
                if (!stacked) {
                    Text(quantity, Modifier.weight(.25f), color = Ink, textAlign = TextAlign.End, fontSize = styleSize)
                    Text(rate, Modifier.weight(.21f), color = Ink, textAlign = TextAlign.End, fontSize = styleSize)
                }
                Text(amount, Modifier.weight(if (stacked) 1f else .23f), color = Ink, textAlign = TextAlign.End,
                    fontSize = if (header) 12.sp else 15.sp, fontWeight = FontWeight.Bold)
            }
            if (stacked && !header) Text("$quantity  ·  $rate/kg", color = Ink, fontSize = 14.sp)
        }
        if (header) HorizontalDivider(color = Ink.copy(alpha = .4f)) else DottedRule()
    }
}

private enum class Mark { EDIT, BILL, CHECK, CHANGE, SHORT }

@Composable
private fun Symbol(mark: Mark, color: Color) {
    Canvas(Modifier.size(if (mark == Mark.CHECK) 13.dp else 18.dp)) {
        val u = size.width / 24
        val stroke = Stroke(2f * u)
        fun line(x: Int, y: Int, a: Int, b: Int) =
            drawLine(color, Offset(x*u, y*u), Offset(a*u, b*u), stroke.width, StrokeCap.Round)
        when (mark) {
            Mark.EDIT -> {
                line(3, 21, 4, 16); line(4, 16, 17, 3); line(17, 3, 21, 7); line(21, 7, 8, 20)
                line(8, 20, 3, 21); line(14, 6, 18, 10)
            }
            Mark.BILL -> {
                drawRoundRect(color, Offset(2*u, 5*u), Size(20*u, 14*u), CornerRadius(2*u), style = stroke)
                drawCircle(color, 3*u, style = stroke)
            }
            else -> {
                if (mark != Mark.CHECK) drawCircle(color, 10*u, style = stroke)
                if (mark == Mark.SHORT) line(7, 12, 17, 12)
                else { line(7, 12, 11, 16); line(11, 16, 17, 8) }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AmountBand(
    label: String, value: String, fill: Color, ink: Color, tag: String, modifier: Modifier = Modifier,
    icon: Mark? = null, compact: Boolean = false,
) {
    val tender = icon == Mark.BILL || icon == Mark.EDIT
    val amountSize = when {
        value.length > 15 -> 17
        compact || value.length > 10 -> 22
        tender || value.length > 7 -> 28
        else -> 34
    }
    FlowRow(
        modifier.fillMaxWidth().heightIn(min = when { compact -> 48.dp; tender -> 68.dp; else -> 74.dp })
            .background(fill).padding(horizontal = 13.dp, vertical = 7.dp),
        horizontalArrangement = Arrangement.SpaceBetween, verticalArrangement = Arrangement.Center,
        itemVerticalAlignment = Alignment.CenterVertically,
    ) {
        Row(Modifier.padding(end = 6.dp), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp)) {
            if (icon != null) Symbol(icon, ink)
            Text(label, color = ink, fontWeight = FontWeight.Bold, fontSize = if (tender || compact) 16.sp else 18.sp)
        }
        Text(value, Modifier.testTag(tag), color = ink, fontWeight = FontWeight.Bold,
            fontSize = amountSize.sp, lineHeight = (amountSize + 5).sp, textAlign = TextAlign.End)
    }
}

@Composable
private fun Difference(cash: Long?, total: Long, framed: Boolean = false, compact: Boolean = false) {
    val result = paymentFeedback(cash, total)
    val fill by androidx.compose.animation.animateColorAsState(result.fill, tween(140), label = "Payment status")
    val icon = when { cash == null || framed -> null; cash < total -> Mark.SHORT; else -> Mark.CHANGE }
    val frame = if (framed) Modifier.panel(fill, raised = false) else Modifier
    AmountBand(result.label, result.value, fill, result.ink, "paymentDifference",
        frame.semantics { liveRegion = LiveRegionMode.Polite }, icon, compact)
}

@Composable
private fun CashEntry(
    input: String, total: Long, busy: Boolean, chosen: Int, open: (() -> Unit)?, setCash: (Int, String) -> Unit,
) {
    val labels = listOf("Exact", "₱500", "₱1,000")
    val amounts = listOf(total, 50_000L, 100_000L)
    val tags = listOf("cashExact", "cash500", "cash1000")
    Column(Modifier.fillMaxWidth().panel()) {
        Row(Modifier.fillMaxWidth().background(Ice).padding(11.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("Cash received", Modifier.weight(.9f).padding(end = 6.dp), color = Ocean,
                fontWeight = FontWeight.Bold, fontSize = 15.sp)
            val tap = if (open == null) Modifier else Modifier.clickable(!busy, role = Role.Button, onClick = open)
            Row(Modifier.weight(1.1f).heightIn(min = 48.dp).testTag("cashInput")
                .panel(Paper, 10.dp, raised = false).then(tap)
                .semantics { contentDescription = "Enter cash received" }.padding(horizontal = 9.dp),
                verticalAlignment = Alignment.CenterVertically) {
                Text("₱", color = Ocean, fontSize = 17.sp)
                Text(input, Modifier.weight(1f).testTag("checkoutAmount"), color = Ocean,
                    textAlign = TextAlign.End, fontWeight = FontWeight.Bold,
                    autoSize = TextAutoSize.StepBased(minFontSize = 10.sp, maxFontSize = 25.sp),
                    maxLines = if (input.length > 12) 2 else 1)
                if (open == null || input.isEmpty()) {
                    Box(Modifier.padding(start = 2.dp).size(2.dp, 22.dp).background(Ocean))
                }
            }
        }
        DottedRule()
        Row(Modifier.fillMaxWidth().padding(9.dp), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
            for (i in labels.indices) {
                val active = chosen == i && parseMoney(input) == amounts[i]
                Box(Modifier.weight(1f).heightIn(min = 48.dp).testTag(tags[i])
                    .panel(if (active) Aqua else Paper, 10.dp, raised = false)
                    .semantics { selected = active }
                    .clickable(!busy, role = Role.Button) {
                        setCash(if (active) -1 else i, if (active) "" else decimal(amounts[i]))
                    }.padding(horizontal = 3.dp), contentAlignment = Alignment.Center) {
                    Text(labels[i], color = Ink, fontWeight = FontWeight.Bold, maxLines = 1,
                        autoSize = TextAutoSize.StepBased(minFontSize = 10.sp, maxFontSize = 16.sp))
                }
            }
        }
    }
}

@Composable
private fun InlineCash(draft: Draft, busy: Boolean, chosen: Int, onCancel: () -> Unit, onDone: (String, Int) -> Unit) {
    var input by rememberSaveable(draft.id) { mutableStateOf(draft.cash) }
    var replace by rememberSaveable(draft.id) { mutableStateOf(true) }
    var selected by rememberSaveable(draft.id) { mutableIntStateOf(chosen) }
    BackHandler(onBack = onCancel)
    val amount = input.removeSuffix(".")
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)) {
        AmountBand(if (draft.lines.size == 1) "1 item · Total" else "${draft.lines.size} items · Total",
            money(draft.total), Peach, Ink, "receiptTotal", Modifier.panel(Peach), compact = true)
        CashEntry(input, draft.total, busy, selected, open = null) { index, value ->
            input = value
            selected = index
            replace = true
        }
        Difference(parseMoney(amount), draft.total, framed = true, compact = true)
        NumberKeys({ input }, 2, 15, replaceNext = { replace }) {
            replace = false
            selected = -1
            input = it
        }
        ActionButton("Done", { onDone(amount, selected) }, Modifier.fillMaxWidth().testTag("useCash"), !busy)
    }
}
