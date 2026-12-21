package com.sukilo.pos

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.roundToInt

private object SlipShape : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val teeth = with(density) { (size.width / 12.dp.toPx()).roundToInt().coerceAtLeast(1) }
        val width = size.width / teeth
        return Outline.Generic(Path().apply {
            moveTo(0f, 0f)
            lineTo(size.width, 0f)
            lineTo(size.width, size.height)
            for (i in teeth downTo 1) {
                lineTo((i - 0.5f) * width, size.height - width / 2)
                lineTo((i - 1) * width, size.height)
            }
            close()
        })
    }
}

@Composable
fun ReceiptScreen(register: Register, paid: Receipt?, actions: Actions, busy: Boolean) {
    val draft = register.draft
    val lines = paid?.lines ?: draft.lines
    val total = paid?.total ?: draft.total
    val cash = paid?.cash ?: parseMoney(draft.cash)
    val pending = draft.taps.isNotEmpty()
    val focus = LocalFocusManager.current
    val hasOrder = draft.lines.isNotEmpty() || pending
    Column(Modifier.fillMaxSize().background(Cream).imePadding()) {
        key(paid?.number, draft.id) {
            LazyColumn(
                Modifier.weight(1f).fillMaxWidth().testTag("receiptList"),
                contentPadding = PaddingValues(bottom = 12.dp),
            ) {
                item { MarketHeader("Receipt", compact = true) }
                if (lines.isEmpty()) {
                    item {
                        Text(
                            "No items yet",
                            Modifier.fillMaxWidth().padding(vertical = 44.dp),
                            textAlign = TextAlign.Center,
                            color = Green,
                            fontFamily = Display,
                            fontSize = 21.sp,
                        )
                    }
                } else {
                    item {
                        SlipHeading(paid, register.zone, lines.size, busy) { actions.go(Page.SELL) }
                    }
                    // Keep large orders scrollable without rasterizing a single screen-long shadow.
                    val slip = Modifier.fillMaxWidth().padding(horizontal = 16.dp)
                    items(lines, key = { it.id }) { line ->
                        Column(slip.background(Paper).padding(horizontal = 15.dp)) {
                            SlipLine(line, paid == null, !busy) { actions.remove(line.id) }
                            DottedRule()
                        }
                    }
                    item {
                        Column(
                            slip.background(Paper, SlipShape)
                                .padding(start = 15.dp, end = 15.dp, top = 4.dp, bottom = 23.dp),
                        ) {
                            SlipAmount("Total", total, "receiptTotal")
                            if (paid != null) SlipAmount("Cash received", paid.cash, "cashReceived", compact = true)
                        }
                    }
                    item {
                        Column(
                            slip.padding(top = 14.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp),
                        ) {
                            if (paid != null) {
                                TextButton(onClick = { actions.go(Page.SALES) }, modifier = Modifier.fillMaxWidth()) {
                                    Text("Back to sales", color = Green, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                                }
                            } else if (pending) {
                                Text("Confirm or undo the pending item in Sell before taking payment.", color = Green)
                            } else {
                                CashEntry(draft.cash, total, actions, busy)
                            }
                        }
                    }
                }
            }
        }
        PaymentFooter(cash, total, showDifference = paid != null || (lines.isNotEmpty() && !pending)) {
            when {
                paid != null -> ActionButton(
                    if (hasOrder) "Back to order" else "New sale",
                    { if (hasOrder) actions.go(Page.SELL) else actions.newSale() },
                    Modifier.fillMaxWidth(), enabled = !busy,
                )
                lines.isEmpty() || pending -> ActionButton(
                    if (hasOrder) "Back to order" else "Start selling",
                    { actions.go(Page.SELL) }, Modifier.fillMaxWidth(), enabled = !busy,
                )
                else -> ActionButton(
                    "Complete sale",
                    { focus.clearFocus(); actions.pay() },
                    Modifier.fillMaxWidth().testTag("completeSale"),
                    enabled = !busy && total > 0 && cash != null && cash >= total,
                )
            }
        }
    }
}

@Composable
private fun PaymentFooter(
    cash: Long?, total: Long, showDifference: Boolean, action: @Composable () -> Unit,
) {
    BoxWithConstraints(Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
        // Reserve space for the focused cash field even in split screen with large text.
        val compact = maxHeight < 340.dp
        val controls = Modifier.fillMaxWidth().heightIn(max = maxHeight * 0.65f)
            .verticalScroll(rememberScrollState()).padding(vertical = if (compact) 4.dp else 10.dp)
        if (showDifference && compact && maxWidth >= 450.dp) {
            Row(controls, horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.weight(1.6f)) { Difference(cash, total, compact = true) }
                Box(Modifier.weight(1f)) { action() }
            }
        } else {
            Column(controls, verticalArrangement = Arrangement.spacedBy(if (compact) 6.dp else 10.dp)) {
                if (showDifference) Difference(cash, total, compact)
                action()
            }
        }
    }
}

@Composable
private fun SlipHeading(paid: Receipt?, zone: String, count: Int, busy: Boolean, edit: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, bottom = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (paid == null) {
            val label = if (count == 1) "1 ITEM" else "$count ITEMS"
            Text(label, Modifier.weight(1f), color = Green, fontFamily = Mono, fontSize = 13.sp)
            SlipButton("Edit order", edit, enabled = !busy, selected = true)
        } else {
            Column(Modifier.weight(1f)) {
                Text(
                    "Receipt #${paid.number.toString().padStart(3, '0')}",
                    color = Ink, fontWeight = FontWeight.Bold, fontSize = 18.sp,
                )
                val day = LocalDate.parse(paid.date).format(DateTimeFormatter.ofPattern("MMM d, uuuu", Locale.ENGLISH))
                Text("$day · ${timeLabel(paid, zone)}", color = Green, fontFamily = Mono, fontSize = 12.sp)
            }
            PaidStamp()
        }
    }
}

@Composable
private fun PaidStamp() {
    val stamp = remember { Animatable(1.22f) }
    LaunchedEffect(Unit) { stamp.animateTo(1f, tween(190)) }
    Text(
        "PAID",
        Modifier.padding(6.dp).testTag("paidStamp").rotate(-7f).scale(stamp.value)
            .border(2.dp, Green, RoundedCornerShape(5.dp)).padding(3.dp)
            .border(1.dp, Green, RoundedCornerShape(3.dp)).padding(horizontal = 10.dp, vertical = 3.dp),
        fontFamily = Display, fontSize = 18.sp, letterSpacing = 2.sp, color = Green,
    )
}

@Composable
private fun DottedRule() {
    Canvas(Modifier.fillMaxWidth().height(1.dp)) {
        val dash = 3.dp.toPx()
        drawLine(
            Ink.copy(alpha = 0.30f), Offset.Zero, Offset(size.width, 0f),
            strokeWidth = 1.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(dash, dash)),
        )
    }
}

@Composable
private fun SlipLine(line: Line, editing: Boolean, enabled: Boolean, remove: () -> Unit) {
    val amount = money(line.amount)
    val size = if (line.mode == Mode.BUDGET) "≈ ${line.grams} g · Budget" else weight(line.grams)
    Row(
        Modifier.fillMaxWidth().heightIn(min = 70.dp).padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f).padding(end = 6.dp)) {
            Text(line.product.name, fontSize = 17.sp, fontWeight = FontWeight.Bold, color = Ink)
            Text(
                "$size · ${money(line.product.rate)}/kg",
                color = Ink.copy(alpha = 0.76f), fontFamily = Mono, fontSize = 12.sp, lineHeight = 17.sp,
            )
        }
        Text(
            amount, Modifier.widthIn(max = 112.dp), textAlign = TextAlign.End, color = Ink,
            fontSize = if (amount.length > 8) 14.sp else 17.sp, fontFamily = Mono,
        )
        if (editing) {
            IconButton(
                onClick = remove, enabled = enabled,
                modifier = Modifier.size(48.dp).semantics { contentDescription = "Remove ${line.product.name}" },
            ) {
                Box(
                    Modifier.size(34.dp).border(1.dp, Ink.copy(alpha = 0.3f), CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Text("×", color = Green, fontSize = 22.sp)
                }
            }
        }
    }
}

@Composable
private fun SlipAmount(label: String, cents: Long, tag: String, compact: Boolean = false) {
    val amount = money(cents)
    Row(Modifier.fillMaxWidth().padding(top = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(
            label, Modifier.weight(1f), fontFamily = Mono, color = Ink,
            fontSize = if (compact) 14.sp else 22.sp,
        )
        Text(
            amount, Modifier.testTag(tag).weight(1.55f), fontFamily = Mono, color = Ink,
            fontSize = if (compact || amount.length > 10) 16.sp else 23.sp, textAlign = TextAlign.End,
        )
    }
}

@Composable
private fun CashEntry(text: String, total: Long, actions: Actions, busy: Boolean) {
    val error = text.isNotEmpty() && parseMoney(text) == null
    val focus = LocalFocusManager.current
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Cash received (₱)", fontWeight = FontWeight.Bold, color = Ink)
        OutlinedTextField(
            value = text,
            onValueChange = actions::cash,
            modifier = Modifier.fillMaxWidth().testTag("cashInput").semantics { contentDescription = "Cash received" },
            textStyle = MaterialTheme.typography.titleLarge.copy(fontFamily = Mono),
            placeholder = { Text("0.00", fontFamily = Mono) },
            trailingIcon = if (text.isEmpty()) null else {
                {
                    IconButton(
                        onClick = { actions.cash("") },
                        modifier = Modifier.semantics { contentDescription = "Clear cash" },
                    ) { Text("×", color = Green, fontSize = 24.sp) }
                }
            },
            shape = RoundedCornerShape(12.dp),
            enabled = !busy,
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { focus.clearFocus() }),
            isError = error,
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = Paper, unfocusedContainerColor = Paper,
                focusedBorderColor = Green, unfocusedBorderColor = Ink,
                focusedTextColor = Ink, unfocusedTextColor = Ink,
            ),
        )
        if (error) {
            Text("Enter a positive amount with up to two decimals.", color = Color(0xFF932636), fontSize = 14.sp)
        }
        val options = listOf(20000L, 50000L, 100000L, 200000L, 500000L, 1000000L, 2000000L, 5000000L)
            .filter { it > total }.take(2)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            for (amount in options + total) {
                SlipButton(
                    if (amount == total) "Exact" else money(amount),
                    { focus.clearFocus(); actions.cash(decimal(amount)) },
                    Modifier.weight(1f), enabled = !busy, selected = parseMoney(text) == amount,
                )
            }
        }
    }
}

@Composable
private fun SlipButton(
    label: String, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean, selected: Boolean,
) {
    val shape = RoundedCornerShape(12.dp)
    Surface(
        onClick = onClick, modifier = modifier.heightIn(min = 48.dp), shape = shape,
        color = if (selected) Blush else Paper, enabled = enabled,
        border = androidx.compose.foundation.BorderStroke(1.dp, Ink.copy(alpha = if (selected) 0.8f else 0.28f)),
    ) {
        Box(Modifier.padding(horizontal = 10.dp, vertical = 6.dp), contentAlignment = Alignment.Center) {
            Text(label, color = Ink, fontWeight = FontWeight.Bold, fontSize = 15.sp, textAlign = TextAlign.Center)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Difference(cash: Long?, total: Long, compact: Boolean) {
    val short = cash != null && cash < total
    val value = when {
        cash == null -> "—"
        short -> money(total - cash)
        else -> money(cash - total)
    }
    // Change the amount in place so TalkBack never reads a previous amount with a new label.
    val scale = remember(value) { Animatable(0.96f) }
    LaunchedEffect(scale) { scale.animateTo(1f, tween(145)) }
    FlowRow(
        Modifier.fillMaxWidth().background(Blush, RoundedCornerShape(14.dp))
            .border(1.dp, Color(0xFFCA858F), RoundedCornerShape(14.dp))
            .padding(horizontal = 15.dp, vertical = if (compact) 5.dp else 12.dp)
            .semantics { liveRegion = LiveRegionMode.Polite },
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            if (short) "STILL DUE" else "CHANGE", Modifier.align(Alignment.CenterVertically).padding(end = 8.dp),
            fontFamily = Mono, color = Ink, fontSize = 15.sp,
        )
        Text(
            value, Modifier.align(Alignment.CenterVertically).testTag("paymentDifference").scale(scale.value),
            color = if (short) Color(0xFF932636) else Ink,
            fontSize = when { value.length > 10 -> 16.sp; compact || value.length > 7 -> 22.sp; else -> 30.sp },
            fontFamily = Display, textAlign = TextAlign.End,
        )
    }
}
