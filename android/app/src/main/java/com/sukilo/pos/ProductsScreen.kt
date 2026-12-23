package com.sukilo.pos

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun ProductsScreen(register: Register, actions: Actions) {
    val products = register.products
    val hasOrder = register.draft.lines.isNotEmpty() || register.draft.taps.isNotEmpty()
    var adding by rememberSaveable { mutableStateOf(false) }
    var editing by rememberSaveable { mutableStateOf<Long?>(null) }
    val current = products.find { it.id == editing }
    if (adding || current != null) {
        ProductEditor(current, products, actions) {
            adding = false
            editing = null
        }
    }
    Column(Modifier.fillMaxSize().background(Cream)) {
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
            MarketHeader("Products")
            Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp).panel()) {
                Row(
                    Modifier.fillMaxWidth().background(Lilac).padding(horizontal = 13.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        if (products.size == 1) "1 product" else "${products.size} products",
                        modifier = Modifier.weight(1f), color = Ink, fontSize = 17.sp, fontWeight = FontWeight.Bold,
                    )
                    Canvas(
                        Modifier.size(48.dp).panel(radius = 11.dp, raised = false)
                            .semantics { contentDescription = "Add product" }
                            .clickable(role = Role.Button) { adding = true }.padding(14.dp),
                    ) {
                        drawLine(Ink, Offset(0f, center.y), Offset(size.width, center.y), 2.dp.toPx())
                        drawLine(Ink, Offset(center.x, 0f), Offset(center.x, size.height), 2.dp.toPx())
                    }
                }
                HorizontalDivider(color = Outline)
                if (products.isEmpty()) {
                    Text("Add your first product and price per kg to start selling.", Modifier.padding(20.dp), color = Ink)
                } else {
                    Column(Modifier.padding(horizontal = 14.dp).animateContentSize()) {
                        Row(
                            Modifier.fillMaxWidth().padding(top = 18.dp, bottom = 10.dp, end = 58.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text("PRODUCT NAME", Modifier.weight(1f), fontFamily = Mono, fontSize = 12.sp)
                            Text("PRICE / KG", Modifier.weight(1f), fontFamily = Mono,
                                fontSize = 12.sp, textAlign = TextAlign.End)
                        }
                        HorizontalDivider(color = Outline.copy(alpha = .28f))
                        products.forEachIndexed { i, product ->
                            key(product.id) {
                                if (i > 0) DashedRule()
                                ProductRow(product) { editing = product.id }
                            }
                        }
                    }
                }
            }
        }
        ActionButton(
            if (hasOrder) "Back to order" else "Start selling",
            onClick = { actions.go(Page.SELL) },
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
            enabled = products.isNotEmpty() || hasOrder,
        )
    }
}

@Composable
private fun ProductRow(product: Product, onEdit: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 72.dp).padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val price = money(product.rate)
        if (LocalDensity.current.fontScale > 1.45f) {
            Column(Modifier.weight(1f)) {
                Text(product.name, color = Ink, fontWeight = FontWeight.Bold, fontSize = 17.sp)
                Text("$price / kg", color = Muted, fontSize = 14.sp)
            }
        } else {
            Text(product.name, Modifier.weight(1f), color = Ink, fontWeight = FontWeight.Bold, fontSize = 17.sp)
            Text(price, color = Ink, fontWeight = FontWeight.Bold, fontSize = 18.sp)
        }
        Canvas(
            Modifier.size(48.dp).panel(Lilac, radius = 11.dp)
                .semantics { contentDescription = "Edit ${product.name}" }
                .clickable(role = Role.Button, onClick = onEdit).padding(13.dp),
        ) {
            val unit = size.width / 20
            drawPath(Path().apply {
                moveTo(2 * unit, 18 * unit)
                lineTo(3 * unit, 13 * unit)
                lineTo(14 * unit, 2 * unit)
                lineTo(18 * unit, 6 * unit)
                lineTo(7 * unit, 17 * unit)
                close()
            }, color = Ink, style = Stroke(width = 1.5.dp.toPx()))
            drawLine(Ink, Offset(11 * unit, 5 * unit), Offset(15 * unit, 9 * unit), 1.5.dp.toPx())
        }
    }
}

@Composable
private fun ProductEditor(
    current: Product?,
    products: List<Product>,
    actions: Actions,
    dismiss: () -> Unit,
) {
    var name by rememberSaveable(current?.id) { mutableStateOf(current?.name.orEmpty()) }
    var amount by rememberSaveable(current?.id) { mutableStateOf(current?.let { decimal(it.rate) }.orEmpty()) }
    var removing by rememberSaveable(current?.id) { mutableStateOf(false) }
    var editingRate by rememberSaveable(current?.id) { mutableStateOf(false) }
    val rate = parseMoney(amount)
    val trimmed = name.trim()
    val nameError = when {
        trimmed.isBlank() && name.isNotEmpty() -> "Enter a product name."
        trimmed.length > 80 -> "Use up to 80 characters."
        trimmed.any(Char::isISOControl) -> "Use a single line for the product name."
        products.any { it.id != current?.id && it.name.lowercase() == trimmed.lowercase() } ->
            "$trimmed is already in your price list."
        else -> null
    }
    val rateOk = rate != null && rate in 100L..999_999L
    if (removing && current != null) {
        EditorDialog(
            title = "Remove product?", confirm = "Remove", cancel = "Keep", danger = true,
            dismiss = { removing = false },
            accept = { actions.archive(current.id); dismiss() },
        ) {
            Text("${current.name} will disappear from Sell. Items already in the order and paid receipts keep their names and prices.")
        }
        return
    }
    EditorDialog(
        title = if (current == null) "Add product" else "Edit product",
        confirm = "Save product", dismiss = dismiss,
        enabled = trimmed.isNotEmpty() && nameError == null && rateOk,
        accept = {
            if (rate != null) {
                actions.saveProduct(current?.id, trimmed, rate)
                dismiss()
            }
        },
    ) {
        EditorField("Product name", "productName", name, { name = it }, error = nameError)
        val focus = LocalFocusManager.current
        Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Text("Price per kg", color = Ink, fontSize = 14.sp, lineHeight = 18.sp)
            Row(
                Modifier.fillMaxWidth().heightIn(min = 54.dp).panel(Ice, 10.dp, raised = false)
                    .testTag("productRate").semantics { contentDescription = "Price per kg" }
                    .clickable(role = Role.Button) {
                        focus.clearFocus()
                        editingRate = true
                    }.padding(13.dp, 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(rate?.let(::money) ?: "₱", Modifier.weight(1f), color = Ocean,
                    fontWeight = FontWeight.Bold, fontSize = 19.sp)
                Text("per kg", color = Muted, fontSize = 14.sp)
            }
        }
        if (current != null) {
            Text("Changes apply to new items only.", color = Ink, fontSize = 13.sp)
            TextButton(onClick = { removing = true }) { Text("Remove product", color = Berry) }
        }
    }
    if (editingRate) {
        NumericDialog(
            title = "Price per kg", initial = "", unit = "₱ / kg", decimals = 2, maxWhole = 4,
            context = trimmed.ifEmpty { "New product" }, submit = "Use price",
            preview = { input ->
                parseMoney(input)?.takeIf { it in 100L..999_999L }?.let {
                    if (rate == null) "Price per kg · ${money(it)}" else "Current price · ${money(rate)} / kg"
                }
            },
            onDismiss = { editingRate = false },
            onSubmit = {
                amount = it
                editingRate = false
            },
        )
    }
}
