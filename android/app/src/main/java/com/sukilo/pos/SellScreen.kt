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
import androidx.compose.ui.graphics.Color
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
private val SelectedProduct = Color(0xffffccdf)
private val PriceLabel = Color(0xff596064)
private val WeightOptions = listOf(250L, 500L, 750L, 1000L, 2000L)
private val BudgetOptions = listOf(5000L, 10000L, 15000L, 20000L, 50000L)

@Composable
fun SellScreen(register: Register, actions: Actions) {
    val draft = register.draft
    val product = register.products.find { it.id == draft.selected }
    val pending = preview(register)
    var custom by rememberSaveable(product?.id, draft.mode, draft.modeActive) { mutableStateOf(false) }
    var discard by rememberSaveable(draft.id) { mutableStateOf(false) }
    if (custom && product != null && draft.modeActive) {
        CustomAmount(product, draft, actions) { custom = false }
    }
    if (discard && draft.lines.isNotEmpty()) {
        EditorDialog(
            title = "Discard order?", confirm = "Discard all", cancel = "Keep order", danger = true,
            dismiss = { discard = false },
            accept = {
                discard = false
                actions.discard()
            },
        ) {
            Text("Remove all items and start a new order? This cannot be undone.", color = Ink)
            Row(
                Modifier.fillMaxWidth().panel(Peach, 10.dp, raised = false).padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("${itemCount(draft.lines.size)} · Total", Modifier.weight(1f), color = Ink)
                Text(money(draft.total), fontSize = 20.sp, fontWeight = FontWeight.Bold, color = Ink)
            }
        }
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
                        Text(
                            if (draft.lines.isEmpty()) "Select a product to start." else "Select a product to add another item.",
                            Modifier.padding(horizontal = 16.dp), color = Muted,
                        )
                    } else {
                        QuantityPicker(product, draft, pending, actions) { custom = true }
                    }
                }
            }
            item {
                OrderHeader(draft.lines.size) { discard = true }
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
    val fill by animateColorAsState(if (active) SelectedProduct else Paper, tween(160), label = "Product fill")
    Column(
        modifier.heightIn(min = 62.dp).panel(fill, radius = 11.dp)
            .selectable(active, role = Role.Button, onClick = onSelect)
            .testTag("product-${product.id}")
            .padding(horizontal = 11.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.Center,
    ) {
        Text(product.name, color = Ink, fontWeight = FontWeight.Bold, fontSize = 19.sp, lineHeight = 24.sp)
        Text("${money(product.rate)} / kg", color = PriceLabel, fontSize = 13.sp, lineHeight = 18.sp)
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
                val active = draft.modeActive && draft.mode == mode
                val color by animateColorAsState(if (active) Aqua else Paper, tween(150), label = "Tab fill")
                if (mode == Mode.BUDGET) VerticalDivider(color = Outline)
                Box(
                    Modifier.weight(1f).fillMaxHeight().heightIn(min = 48.dp).background(color)
                        .selectable(active, role = Role.Tab) { actions.mode(mode) }
                        .padding(6.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(if (mode == Mode.WEIGHT) "By weight" else "By budget",
                        color = Ink, fontSize = 14.sp, textAlign = TextAlign.Center)
                }
            }
        }
        HorizontalDivider(color = Outline)
        if (!draft.modeActive) {
            Text(
                "Choose weight or budget.", Modifier.fillMaxWidth().padding(20.dp),
                color = Muted, textAlign = TextAlign.Center, fontSize = 14.sp,
            )
            return@Column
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
                                active = mode == draft.mode && !draft.custom && draft.taps.singleOrNull() == value,
                                enabled = quote != null && mode == draft.mode,
                                modifier = Modifier.weight(1f).fillMaxHeight(),
                                onClick = { actions.enter(value) },
                            )
                        }
                        if (row.size == 2) {
                            AmountKey(
                                if (byWeight) "Custom kg" else "Custom ₱", null,
                                active = mode == draft.mode && draft.custom,
                                enabled = mode == draft.mode, custom = true,
                                modifier = Modifier.weight(1f).fillMaxHeight(),
                                onClick = {
                                    if (draft.custom) actions.enter(draft.taps.sum(), replace = true)
                                    else openCustom()
                                },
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
        modifier.heightIn(min = 51.dp).clip(KeyShape).background(background)
            .border(1.dp, Outline, KeyShape)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .semantics { selected = active }
            .padding(horizontal = 3.dp, vertical = 3.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(
            title, fontSize = if (custom) 14.sp else if (large) 15.sp else 17.sp,
            lineHeight = 20.sp, color = if (enabled) Ink else Muted,
            textAlign = TextAlign.Center,
            fontWeight = FontWeight.Bold,
        )
        if (detail != null) {
            Text(detail, fontSize = 13.sp, lineHeight = 17.sp, color = PriceLabel, textAlign = TextAlign.Center)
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
        ActionButton(
            "OK", actions::confirm, modifier = Modifier.width(85.dp),
            enabled = pending != null,
        )
    }
}

@Composable
private fun CustomAmount(product: Product, draft: Draft, actions: Actions, dismiss: () -> Unit) {
    val byWeight = draft.mode == Mode.WEIGHT
    fun parse(input: String) = if (byWeight) parseKilograms(input) else parseMoney(input)
    NumericDialog(
        title = if (byWeight) "Custom weight" else "Custom budget",
        initial = "", unit = if (byWeight) "kg" else "₱",
        decimals = if (byWeight) 3 else 2, maxWhole = if (byWeight) 2 else 7,
        submit = if (byWeight) "Use weight" else "Use budget",
        preview = { input ->
            parse(input)?.let { price(product, draft.mode, it) }?.let { line ->
                if (byWeight) "Item price · ${money(line.amount)}"
                else "Estimated weight · ${line.quantity()}"
            }
        },
        onDismiss = dismiss,
        context = "${product.name} · ${money(product.rate)} per kg",
        onSubmit = { input ->
            parse(input)?.let { actions.enter(it, replace = true) }
            dismiss()
        },
    )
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

private fun itemCount(count: Int) = if (count == 1) "1 item" else "$count items"

@Composable
private fun OrderHeader(count: Int, onDiscard: () -> Unit) {
    Column(Modifier.padding(top = 14.dp).orderPanel(first = true, last = count == 0)) {
        Row(
            Modifier.fillMaxWidth().heightIn(min = 48.dp).padding(vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text("CURRENT ORDER", Modifier.weight(1f), fontFamily = Mono, fontSize = 12.sp, color = Ink)
            Text(itemCount(count), fontSize = 13.sp, color = Ink)
            if (count > 0) {
                Box(
                    Modifier.size(48.dp).panel(Rose, 10.dp, raised = false)
                        .clickable(role = Role.Button, onClick = onDiscard)
                        .testTag("discardOrder").semantics { contentDescription = "Discard order" },
                    contentAlignment = Alignment.Center,
                ) {
                    BinIcon()
                }
            }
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
        val stacked = LocalDensity.current.fontScale > 1.15f || money(draft.total).length > 7
        Row(
            Modifier.weight(1f).heightIn(min = 66.dp).panel(Peach, 11.dp)
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (!stacked) Text("Total", Modifier.weight(1f), fontSize = 17.sp, color = Ink)
            Column {
                if (stacked) Text("Total", fontSize = 14.sp, lineHeight = 18.sp, color = Ink)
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
                        amountText.length > 5 -> 24.sp
                        else -> 30.sp
                    }
                    Text(amountText, Modifier.testTag("order-total"), fontWeight = FontWeight.Bold,
                        color = Ink, fontSize = size, lineHeight = 34.sp)
                }
            }
        }
        val enabled = draft.lines.isNotEmpty() && draft.taps.isEmpty()
        val fill by animateColorAsState(if (enabled) Sky else Color(0xfff1f2f2), tween(150), label = "Checkout fill")
        Box(
            Modifier.width(84.dp).fillMaxHeight().panel(fill, 11.dp, raised = enabled)
                .clickable(enabled = enabled, role = Role.Button) { actions.go(Page.RECEIPT) }
                .testTag("checkout").semantics { contentDescription = "Checkout" },
            contentAlignment = Alignment.Center,
        ) {
            Canvas(Modifier.size(32.dp)) {
                val u = size.width / 24f
                drawPath(Path().apply {
                    moveTo(3*u, 12*u)
                    lineTo(21*u, 12*u)
                    moveTo(14*u, 5*u)
                    lineTo(21*u, 12*u)
                    lineTo(14*u, 19*u)
                }, if (enabled) Ink else Muted, style = Stroke(2*u, cap = StrokeCap.Round, join = StrokeJoin.Round))
            }
        }
    }
}

@Composable
internal fun BinIcon() {
    Canvas(Modifier.size(22.dp)) {
        val u = size.width / 24f
        val stroke = Stroke(1.8f * u, cap = StrokeCap.Round, join = StrokeJoin.Round)
        drawPath(Path().apply {
            moveTo(3*u, 6*u)
            lineTo(21*u, 6*u)
            moveTo(9*u, 6*u)
            lineTo(9*u, 3*u)
            lineTo(15*u, 3*u)
            lineTo(15*u, 6*u)
            moveTo(5*u, 6*u)
            lineTo(6*u, 21*u)
            lineTo(18*u, 21*u)
            lineTo(19*u, 6*u)
            moveTo(10*u, 10*u)
            lineTo(10*u, 17*u)
            moveTo(14*u, 10*u)
            lineTo(14*u, 17*u)
        }, Berry, style = stroke)
    }
}
