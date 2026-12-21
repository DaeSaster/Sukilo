package com.sukilo.pos

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val KeyEdge = Color(0xFFBCAF98)
private val KeyShape = RoundedCornerShape(12.dp)
private val WeightOptions = listOf(250L, 500L, 750L, 1000L, 2000L)
private val BudgetOptions = listOf(5000L, 10000L, 15000L, 20000L, 50000L)

@Composable
fun SellScreen(register: Register, actions: Actions) {
    val draft = register.draft
    val product = register.products.find { it.id == draft.selected }
    val pending = preview(register)
    var custom by rememberSaveable(product?.id, draft.mode) { mutableStateOf(false) }
    if (custom && product != null) {
        CustomAmount(product, draft, actions) { custom = false }
    }
    Column(Modifier.fillMaxSize().background(Cream)) {
        LazyColumn(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(bottom = 8.dp),
        ) {
            item { MarketHeader("Sell", compact = true) }
            if (register.products.isEmpty()) {
                item {
                    ActionButton(
                        "Set up products",
                        onClick = { actions.go(Page.PRODUCTS) },
                        modifier = Modifier.fillMaxWidth().padding(16.dp),
                    )
                }
            } else {
                item {
                    ProductPicker(register.products, draft.selected, actions)
                    if (product == null) {
                        Text("Select a product to see prices.", Modifier.padding(16.dp), color = Green)
                    } else {
                        QuantityPicker(product, draft, pending, actions) { custom = true }
                    }
                }
            }
            item {
                OrderHeader(draft.lines.size)
            }
            items(draft.lines, key = { it.id }) { line ->
                OrderRow(
                    line,
                    modifier = Modifier.animateItem(),
                    onRemove = { actions.remove(line.id) },
                )
            }
        }
        CheckoutBar(draft, actions)
    }
}

@Composable
private fun ProductPicker(products: List<Product>, selected: Long?, actions: Actions) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp)
            .selectableGroup(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        products.chunked(2).forEach { pair ->
            Row(
                Modifier.fillMaxWidth().height(IntrinsicSize.Min),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                pair.forEach { product ->
                    key(product.id) {
                        ProductTile(
                            product, product.id == selected,
                            modifier = Modifier.weight(1f).fillMaxHeight(),
                            onSelect = { actions.select(product.id) },
                        )
                    }
                }
                if (pair.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun ProductTile(product: Product, active: Boolean, modifier: Modifier, onSelect: () -> Unit) {
    val fill by animateColorAsState(if (active) Blush else Paper, tween(160), label = "Product fill")
    val edge by animateColorAsState(if (active) Ink else KeyEdge, tween(160), label = "Product edge")
    Column(
        modifier.heightIn(min = 66.dp)
            .background(edge, KeyShape).padding(bottom = 2.dp)
            .clip(KeyShape).background(fill).border(if (active) 1.5.dp else 1.dp, edge, KeyShape)
            .selectable(active, role = Role.RadioButton, onClick = onSelect)
            .testTag("product-${product.id}")
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.Center,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                product.name, Modifier.weight(1f), color = Ink,
                fontWeight = FontWeight.Bold, fontSize = 17.sp,
            )
            if (active) {
                Canvas(Modifier.size(18.dp).background(Ink, CircleShape)) {
                    val unit = size.width / 18f
                    drawPath(
                        Path().apply {
                            moveTo(5 * unit, 9 * unit)
                            lineTo(8 * unit, 12 * unit)
                            lineTo(13 * unit, 6 * unit)
                        }, color = Paper, style = Stroke(1.7.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
                    )
                }
            }
        }
        Text("${money(product.rate)} / kg", color = Ink, fontFamily = Mono, fontSize = 13.sp)
    }
}

@Composable
private fun QuantityPicker(
    product: Product,
    draft: Draft,
    pending: Line?,
    actions: Actions,
    openCustom: () -> Unit,
) {
    val shape = RoundedCornerShape(14.dp)
    Column(
        Modifier.padding(horizontal = 16.dp).clip(shape).background(Paper).border(1.dp, KeyEdge, shape),
    ) {
        Row(Modifier.fillMaxWidth().selectableGroup().height(IntrinsicSize.Min)) {
            Mode.entries.forEach { mode ->
                val active = draft.mode == mode
                val color by animateColorAsState(
                    if (active) Paper else Color(0xFFF0CBCD), tween(150), label = "Tab fill",
                )
                Box(
                    Modifier.weight(1f).fillMaxHeight().heightIn(min = 48.dp)
                        .background(color, RoundedCornerShape(topStart = 14.dp, topEnd = 14.dp))
                        .selectable(active, role = Role.Tab) { if (!active) actions.mode(mode) }
                        .padding(6.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        if (mode == Mode.WEIGHT) "By weight" else "By budget",
                        modifier = Modifier.drawBehind {
                            if (active) {
                                val y = size.height + 2.dp.toPx()
                                drawLine(Pink, Offset(0f, y), Offset(size.width, y - 1.dp.toPx()),
                                    3.dp.toPx(), StrokeCap.Round)
                            }
                        },
                        color = Ink, fontFamily = Mono, fontSize = 15.sp, textAlign = TextAlign.Center,
                    )
                }
            }
        }
        Crossfade(targetState = draft.mode, animationSpec = tween(150), label = "Pricing mode") { mode ->
            val byWeight = mode == Mode.WEIGHT
            val presets = if (byWeight) WeightOptions else BudgetOptions
            Column(
                Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                presets.chunked(3).forEach { row ->
                    Row(
                        Modifier.fillMaxWidth().height(IntrinsicSize.Min),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        row.forEach { value ->
                            val quote = price(product, mode, value)
                            AmountKey(
                                title = if (byWeight) weight(value) else money(value),
                                detail = if (byWeight) quote?.let { money(it.amount) } else null,
                                active = mode == draft.mode && value in draft.taps,
                                enabled = quote != null && mode == draft.mode,
                                modifier = Modifier.weight(1f).fillMaxHeight(),
                                onClick = { actions.enter(value) },
                            )
                        }
                        if (row.size == 2) {
                            AmountKey(
                                "Custom", null, false, mode == draft.mode,
                                modifier = Modifier.weight(1f).fillMaxHeight(), onClick = openCustom,
                            )
                        }
                    }
                }
            }
        }
        PendingItem(draft, pending, actions)
    }
}

@Composable
private fun AmountKey(
    title: String,
    detail: String?,
    active: Boolean,
    enabled: Boolean,
    modifier: Modifier,
    onClick: () -> Unit,
) {
    val background by animateColorAsState(if (active) Blush else Cream, tween(120), label = "Key fill")
    val isCustom = title == "Custom"
    val large = LocalDensity.current.fontScale > 1.15f
    Column(
        modifier.heightIn(min = 58.dp).clip(KeyShape).background(background)
            .border(if (active) 1.5.dp else 1.dp, if (active) Ink else Color(0xFFDED0BA), KeyShape)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .semantics { selected = active }
            .padding(horizontal = 3.dp, vertical = 5.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(
            title, fontSize = when {
                isCustom -> 14.sp
                large -> 16.sp
                else -> 19.sp
            }, color = when {
                !enabled -> Ink.copy(alpha = 0.45f)
                isCustom -> Green
                else -> Ink
            },
            textAlign = TextAlign.Center,
            fontWeight = FontWeight.Bold,
        )
        if (detail != null) {
            Text(detail, fontFamily = Mono, fontSize = 12.sp, color = Ink, textAlign = TextAlign.Center)
        }
    }
}

private fun Line.quantity(): String = if (mode == Mode.BUDGET) "≈ $grams g" else weight(grams)

@Composable
private fun PendingItem(draft: Draft, pending: Line?, actions: Actions) {
    Row(
        Modifier.fillMaxWidth().padding(start = 12.dp, end = 10.dp, bottom = 10.dp, top = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f).semantics { liveRegion = LiveRegionMode.Polite }) {
            if (pending != null) {
                Text(
                    "${pending.product.name} · ${pending.quantity()}", color = Ink,
                    fontWeight = FontWeight.Bold, fontSize = 14.sp, maxLines = 2, overflow = TextOverflow.Ellipsis,
                )
                Text(money(pending.amount), color = Ink, fontFamily = Mono, fontSize = 16.sp)
            } else {
                Text(
                    if (draft.mode == Mode.WEIGHT) "Select a weight" else "Select a budget",
                    color = Green, fontFamily = Mono, fontSize = 13.sp,
                )
            }
        }
        if (draft.taps.isNotEmpty()) {
            IconButton(
                onClick = actions::undo,
                modifier = Modifier.semantics { contentDescription = "Undo last selection" },
            ) {
                Canvas(Modifier.size(22.dp)) {
                    val unit = size.width / 24
                    drawPath(
                        Path().apply {
                            moveTo(9 * unit, 5 * unit)
                            lineTo(3 * unit, 11 * unit)
                            lineTo(9 * unit, 17 * unit)
                            moveTo(3 * unit, 11 * unit)
                            lineTo(13 * unit, 11 * unit)
                            quadraticTo(21 * unit, 11 * unit, 21 * unit, 19 * unit)
                        }, color = Green, style = Stroke(2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
                    )
                }
            }
        }
        ActionButton(
            "OK", actions::confirm, modifier = Modifier.width(85.dp),
            enabled = pending != null, color = Pink,
        )
    }
}

@Composable
private fun CustomAmount(product: Product, draft: Draft, actions: Actions, dismiss: () -> Unit) {
    var input by rememberSaveable { mutableStateOf("") }
    val byWeight = draft.mode == Mode.WEIGHT
    val parsed = if (byWeight) parseGrams(input) else parseMoney(input)
    val line = parsed?.let { price(product, draft.mode, it) }
    AlertDialog(
        onDismissRequest = dismiss,
        title = { Text(product.name, maxLines = 2, overflow = TextOverflow.Ellipsis) },
        containerColor = Paper,
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = input, onValueChange = { input = it },
                    label = { Text(if (byWeight) "Weight in grams" else "Budget (₱)") },
                    singleLine = true, isError = input.isNotEmpty() && line == null,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = if (byWeight) KeyboardType.Number else KeyboardType.Decimal,
                    ),
                )
                when {
                    line != null -> Text("${line.quantity()} · ${money(line.amount)}", fontFamily = Mono, color = Green)
                    input.isNotEmpty() -> Text(
                        if (byWeight) "Use 1 to 99,999 whole grams with a positive price."
                        else "Enter a peso amount with up to two decimal places for 1 to 99,999 g.",
                        color = Color(0xFFA42E35),
                    )
                }
                Text(if (draft.taps.isEmpty()) "Tap OK on Sell to add the item."
                    else "This replaces the pending amount. Tap OK on Sell to add it.")
            }
        },
        dismissButton = { TextButton(onClick = dismiss) { Text("Cancel") } },
        confirmButton = {
            Button(
                enabled = line != null,
                onClick = {
                    if (parsed != null && line != null) {
                        actions.enter(parsed, replace = true)
                        dismiss()
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = Green, contentColor = Paper),
            ) { Text(if (byWeight) "Use weight" else "Use budget") }
        },
    )
}

@Composable
private fun OrderHeader(count: Int) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp).padding(top = 14.dp)
            .background(Paper, RoundedCornerShape(topStart = 12.dp, topEnd = 12.dp))
            .padding(horizontal = 13.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text("CURRENT ORDER", Modifier.weight(1f), fontFamily = Mono, fontSize = 12.sp, color = Ink)
        Text(if (count == 1) "1 item" else "$count items", fontFamily = Mono, fontSize = 12.sp, color = Green)
    }
    if (count == 0) {
        Text(
            "No items added yet",
            Modifier.fillMaxWidth().padding(horizontal = 16.dp)
                .background(Paper, RoundedCornerShape(bottomStart = 12.dp, bottomEnd = 12.dp))
                .padding(start = 13.dp, bottom = 15.dp, end = 13.dp),
            fontSize = 14.sp, color = Ink.copy(alpha = 0.72f),
        )
    }
}

@Composable
private fun OrderRow(line: Line, modifier: Modifier, onRemove: () -> Unit) {
    Row(
        modifier.fillMaxWidth().padding(horizontal = 16.dp).background(Paper).padding(start = 13.dp, end = 6.dp)
            .drawBehind {
                drawLine(KeyEdge, Offset.Zero, Offset(size.width, 0f), 1.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 7f)))
            }.padding(vertical = 5.dp),
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(line.product.name, fontWeight = FontWeight.Bold, color = Ink)
            Text(
                line.quantity() + if (line.mode == Mode.BUDGET) " · Budget" else "",
                fontFamily = Mono, fontSize = 12.sp, color = Green,
            )
        }
        Text(money(line.amount), fontFamily = Mono, fontSize = 15.sp, color = Ink)
        IconButton(
            onClick = onRemove,
            modifier = Modifier.semantics { contentDescription = "Remove ${line.product.name}" },
        ) {
            Box(Modifier.size(34.dp).border(1.dp, Color(0xFFDAAD9C), CircleShape),
                contentAlignment = Alignment.Center) {
                Text("×", fontSize = 22.sp, color = Color(0xFFA42E35))
            }
        }
    }
}

@Composable
private fun CheckoutBar(draft: Draft, actions: Actions) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Column(Modifier.weight(1f)) {
            Text("TOTAL", fontFamily = Mono, fontSize = 12.sp, color = Green, letterSpacing = 1.sp)
            AnimatedContent(
                targetState = draft.total,
                transitionSpec = {
                    val direction = if (targetState > initialState) 1 else -1
                    (fadeIn(tween(165)) + slideInVertically(tween(165)) { direction * it / 3 })
                        .togetherWith(fadeOut(tween(100)) + slideOutVertically(tween(100)) { -direction * it / 3 })
                },
                label = "Order total",
                modifier = Modifier.testTag("order-total"),
            ) { amount ->
                Text(money(amount), fontFamily = Display, color = Ink, fontSize = 22.sp)
            }
        }
        ActionButton(
            "Checkout", onClick = { actions.go(Page.RECEIPT) },
            modifier = Modifier.weight(1f),
            enabled = draft.lines.isNotEmpty() && draft.taps.isEmpty(),
        )
    }
}
