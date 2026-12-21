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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val KeyShape = RoundedCornerShape(9.dp)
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
            modifier = Modifier.weight(1f).fillMaxWidth().testTag("sellList"),
            contentPadding = PaddingValues(bottom = 8.dp),
        ) {
            item { MarketHeader("Sell") }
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
                        Text("Select a product to see prices.", Modifier.padding(horizontal = 16.dp), color = Muted)
                    } else {
                        QuantityPicker(product, draft, pending, actions) { custom = true }
                    }
                }
            }
            item {
                OrderHeader(draft.lines.size)
            }
            itemsIndexed(draft.lines, key = { _, line -> line.id }) { index, line ->
                OrderRow(
                    line,
                    modifier = Modifier.animateItem().orderPanel(last = index == draft.lines.lastIndex),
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
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp).padding(top = 6.dp, bottom = 12.dp)
            .selectableGroup(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        products.chunked(2).forEach { pair ->
            Row(
                Modifier.fillMaxWidth().height(IntrinsicSize.Min),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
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
    val fill by animateColorAsState(if (active) Aqua else Paper, tween(160), label = "Product fill")
    Column(
        modifier.heightIn(min = 58.dp).panel(fill, radius = 11.dp)
            .selectable(active, role = Role.RadioButton, onClick = onSelect)
            .testTag("product-${product.id}")
            .padding(horizontal = 11.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.Center,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                product.name, Modifier.weight(1f), color = Ink,
                fontWeight = FontWeight.Bold, fontSize = 16.sp, lineHeight = 21.sp,
            )
            if (active) {
                Canvas(Modifier.size(16.dp).border(1.4.dp, Ink, CircleShape)) {
                    val unit = size.width / 18f
                    drawPath(
                        Path().apply {
                            moveTo(5 * unit, 9 * unit)
                            lineTo(8 * unit, 12 * unit)
                            lineTo(13 * unit, 6 * unit)
                        }, color = Ink, style = Stroke(1.7.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
                    )
                }
            }
        }
        Text("${money(product.rate)} / kg", color = Ink, fontSize = 13.sp, lineHeight = 18.sp)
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
    Column(Modifier.padding(horizontal = 16.dp).panel()) {
        Row(Modifier.fillMaxWidth().selectableGroup().height(IntrinsicSize.Min)) {
            Mode.entries.forEach { mode ->
                val active = draft.mode == mode
                val color by animateColorAsState(if (active) Aqua else Paper, tween(150), label = "Tab fill")
                if (mode == Mode.BUDGET) VerticalDivider(color = Outline)
                Box(
                    Modifier.weight(1f).fillMaxHeight().heightIn(min = 48.dp).background(color)
                        .selectable(active, role = Role.Tab) { if (!active) actions.mode(mode) }
                        .padding(6.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(if (mode == Mode.WEIGHT) "By weight" else "By budget",
                        color = Ink, fontSize = 14.sp, textAlign = TextAlign.Center)
                }
            }
        }
        HorizontalDivider(color = Outline)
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
                                if (byWeight) "Custom kg" else "Custom ₱", null,
                                active = mode == draft.mode && draft.taps.any { it !in presets },
                                enabled = mode == draft.mode, custom = true,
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
    custom: Boolean = false,
) {
    val background by animateColorAsState(
        if (active) Aqua else if (custom) Lilac else Paper, tween(120), label = "Key fill",
    )
    val large = LocalDensity.current.fontScale > 1.15f
    Column(
        modifier.heightIn(min = 48.dp).clip(KeyShape).background(background)
            .border(if (active) 2.dp else 1.dp, Outline, KeyShape)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .semantics { selected = active }
            .padding(horizontal = 3.dp, vertical = 3.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(
            title, fontSize = if (custom) 14.sp else if (large) 15.sp else 16.sp,
            lineHeight = 20.sp, color = if (enabled) Ink else Muted,
            textAlign = TextAlign.Center,
            fontWeight = FontWeight.Bold,
        )
        if (detail != null) {
            Text(detail, fontSize = 13.sp, lineHeight = 17.sp, color = Ink, textAlign = TextAlign.Center)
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
        Text(
            when {
                pending != null -> "${pending.quantity()} · ${money(pending.amount)}"
                draft.mode == Mode.WEIGHT -> "Select a weight"
                else -> "Select a budget"
            },
            Modifier.weight(1f).semantics { liveRegion = LiveRegionMode.Polite },
            color = Ink, fontSize = 14.sp, lineHeight = 19.sp,
        )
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
                        }, color = Ink, style = Stroke(2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
                    )
                }
            }
        }
        ActionButton(
            "OK", actions::confirm, modifier = Modifier.width(85.dp),
            enabled = pending != null,
        )
    }
}

@Composable
private fun CustomAmount(product: Product, draft: Draft, actions: Actions, dismiss: () -> Unit) {
    var input by rememberSaveable { mutableStateOf("") }
    val byWeight = draft.mode == Mode.WEIGHT
    val parsed = if (byWeight) parseKilograms(input) else parseMoney(input)
    val line = parsed?.let { price(product, draft.mode, it) }
    val error = when {
        input.isEmpty() || line != null -> null
        !byWeight -> "Enter a peso amount with up to two decimals for 1 to 99,999 g."
        input.trim().substringAfter('.', "").length > 3 -> "Enter up to 3 decimal places."
        parsed == null -> "Enter 0.001 to 99.999 kg."
        else -> "Choose a weight worth at least ₱0.01."
    }
    EditorDialog(
        title = if (byWeight) "Custom weight" else "Custom budget",
        confirm = if (byWeight) "Use weight" else "Use budget",
        dismiss = dismiss, enabled = line != null,
        accept = {
            if (parsed != null && line != null) {
                actions.enter(parsed, replace = true)
                dismiss()
            }
        },
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(product.name, Modifier.weight(1f), fontSize = 16.sp, color = Ink)
            Text("${money(product.rate)} / kg", fontSize = 14.sp, color = Ink)
        }
        EditorField(
            if (byWeight) "Weight" else "Amount", "customAmount", input, { input = it },
            unit = if (byWeight) "kg" else "₱", error = error,
        )
        if (line != null) {
            Row(
                Modifier.fillMaxWidth().panel(if (byWeight) Peach else Lilac, 10.dp, raised = false)
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(if (byWeight) "Item price" else "Estimated weight", Modifier.weight(1f), fontSize = 14.sp)
                Text(if (byWeight) money(line.amount) else line.quantity(), fontSize = 20.sp)
            }
        }
        Text(if (draft.taps.isEmpty()) "Tap OK in Sell to add the item."
            else "This replaces the pending amount. Tap OK in Sell to add it.",
            color = Muted, fontSize = 13.sp, lineHeight = 18.sp)
    }
}

// Paint a single outline while still composing just the visible rows of a long order.
private fun Modifier.orderPanel(first: Boolean = false, last: Boolean = false): Modifier {
    val top = if (first) 12.dp else 0.dp
    val bottom = if (last) 12.dp else 0.dp
    val shape = RoundedCornerShape(top, top, bottom, bottom)
    return fillMaxWidth().padding(horizontal = 16.dp).background(Outline, shape)
        .padding(start = 1.dp, end = 1.dp, top = if (first) 1.dp else 0.dp, bottom = if (last) 1.dp else 0.dp)
        .background(Paper, shape).padding(horizontal = 12.dp)
}

@Composable
private fun OrderHeader(count: Int) {
    Column(Modifier.padding(top = 14.dp).orderPanel(first = true, last = count == 0)) {
        Row(
            Modifier.fillMaxWidth().padding(vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("CURRENT ORDER", Modifier.weight(1f), fontFamily = Mono, fontSize = 12.sp, color = Ink)
            Text(if (count == 1) "1 item" else "$count items", fontSize = 13.sp, color = Ink)
        }
        if (count == 0) {
            DashedRule()
            Column(
                Modifier.fillMaxWidth().heightIn(min = 142.dp).padding(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp, Alignment.CenterVertically),
            ) {
                Canvas(Modifier.size(26.dp)) {
                    val u = size.width / 24f
                    val stroke = Stroke(1.8f * u)
                    drawRoundRect(Ink, Offset(3*u, 7*u), Size(18*u, 14*u), CornerRadius(3*u), style = stroke)
                    drawArc(Ink, 180f, 180f, false, Offset(8*u, 2*u), Size(8*u, 10*u), style = stroke)
                }
                Text("No items added yet", fontSize = 14.sp, color = Muted)
            }
        }
    }
}

@Composable
private fun OrderRow(line: Line, modifier: Modifier, onRemove: () -> Unit) {
    Column(modifier) {
        DashedRule()
        Row(
            Modifier.fillMaxWidth().heightIn(min = 68.dp).padding(vertical = 5.dp),
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val stacked = LocalDensity.current.fontScale > 1.4f || line.amount >= 1_000_000L
            Column(Modifier.weight(1f)) {
                Text(line.product.name, fontWeight = FontWeight.Bold, color = Ink)
                Text(
                    line.quantity() + if (line.mode == Mode.BUDGET) " · Budget" else " · ${money(line.product.rate)}/kg",
                    fontSize = 13.sp, lineHeight = 18.sp, color = Muted,
                )
                if (stacked) Text(money(line.amount), fontSize = 17.sp, color = Ink)
            }
            if (!stacked) Text(money(line.amount), fontSize = 17.sp, color = Ink)
            IconButton(
                onClick = onRemove,
                modifier = Modifier.semantics { contentDescription = "Remove ${line.product.name}" },
            ) {
                Box(Modifier.size(32.dp).panel(Rose, 8.dp, raised = false), contentAlignment = Alignment.Center) {
                    Text("×", fontSize = 20.sp, color = Berry)
                }
            }
        }
    }
}

@Composable
private fun CheckoutBar(draft: Draft, actions: Actions) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp).height(IntrinsicSize.Min),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Column(Modifier.weight(1.35f).panel(Peach, 11.dp).padding(horizontal = 12.dp, vertical = 8.dp)) {
            Text("TOTAL", fontFamily = Mono, fontSize = 12.sp, lineHeight = 16.sp, color = Ink, letterSpacing = 1.sp)
            AnimatedContent(
                targetState = draft.total,
                transitionSpec = {
                    val direction = if (targetState > initialState) 1 else -1
                    (fadeIn(tween(165)) + slideInVertically(tween(165)) { direction * it / 3 })
                        .togetherWith(fadeOut(tween(100)) + slideOutVertically(tween(100)) { -direction * it / 3 })
                },
                label = "Order total",
            ) { amount ->
                val amountText = money(amount)
                val size = when {
                    amountText.length > 10 -> 16.sp
                    amountText.length > 7 -> 20.sp
                    else -> 27.sp
                }
                Text(amountText, Modifier.testTag("order-total"), fontWeight = FontWeight.Bold,
                    color = Ink, fontSize = size, lineHeight = 31.sp)
            }
        }
        ActionButton(
            "Checkout", onClick = { actions.go(Page.RECEIPT) },
            modifier = Modifier.weight(1f).fillMaxHeight(),
            enabled = draft.lines.isNotEmpty() && draft.taps.isEmpty(),
        )
    }
}
