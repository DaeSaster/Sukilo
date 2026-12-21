package com.sukilo.pos

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val Rule = Color(0xFFD3C6B0)
private val Removal = Color(0xFFA42E35)

@Composable
fun MarketTabs(sales: Boolean, actions: Actions) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 30.dp)
            .selectableGroup().height(IntrinsicSize.Min),
        verticalAlignment = Alignment.Bottom,
    ) {
        listOf(Page.PRODUCTS, Page.SALES).forEach { page ->
            val active = sales == (page == Page.SALES)
            val shape = RoundedCornerShape(topStart = 15.dp, topEnd = 15.dp)
            Box(
                Modifier.weight(1f).fillMaxHeight().heightIn(min = 48.dp)
                    .background(Rule, shape).padding(start = 1.dp, end = 1.dp, top = 1.dp)
                    .clip(shape).background(if (active) Paper else Blush)
                    .selectable(active, role = Role.Tab) { if (!active) actions.go(page) }
                    .padding(horizontal = 4.dp, vertical = 8.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    if (page == Page.PRODUCTS) "PRICE LIST" else "SALES LOG",
                    color = if (active) Green else Ink,
                    fontFamily = Mono,
                    fontSize = 13.sp,
                    letterSpacing = 1.sp,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

@Composable
fun ProductsScreen(register: Register, actions: Actions) {
    val products = register.products
    val hasOrder = register.draft.lines.isNotEmpty()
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
            MarketTabs(sales = false, actions)
            Column(
                Modifier.fillMaxWidth().padding(horizontal = 10.dp)
                    .background(Paper, RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp))
                    .padding(horizontal = 14.dp, vertical = 12.dp),
            ) {
                Row(
                    Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        if (products.size == 1) "1 product" else "${products.size} products",
                        modifier = Modifier.weight(1f),
                        color = Green,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                    )
                    Row(
                        Modifier.widthIn(max = 156.dp).heightIn(min = 48.dp)
                            .clip(CircleShape).background(Blush).border(1.dp, Ink, CircleShape)
                            .clickable(role = Role.Button) { adding = true }
                            .padding(horizontal = 13.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("+", color = Ink, fontSize = 20.sp)
                        Spacer(Modifier.width(5.dp))
                        Text("Add product", color = Ink, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    }
                }
                if (products.isEmpty()) {
                    Text(
                        "Add your first product and price per kg to start selling.",
                        modifier = Modifier.padding(vertical = 24.dp),
                        color = Ink,
                    )
                } else {
                    Row(
                        Modifier.fillMaxWidth().padding(top = 20.dp, bottom = 10.dp, end = 56.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("PRODUCT NAME", Modifier.weight(1f), fontFamily = Mono, fontSize = 12.sp)
                        Text("PRICE / KG", Modifier.weight(1f), fontFamily = Mono,
                            fontSize = 12.sp, textAlign = TextAlign.End)
                    }
                    Column(Modifier.animateContentSize()) {
                        products.forEach { product ->
                            key(product.id) {
                                HorizontalDivider(color = Rule)
                                ProductRow(product) { editing = product.id }
                            }
                        }
                    }
                }
                HorizontalDivider(color = Rule)
            }
        }
        ActionButton(
            if (hasOrder) "Back to order" else "Start selling",
            onClick = { actions.go(Page.SELL) },
            modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp)
                .background(Paper).padding(14.dp),
            enabled = products.isNotEmpty() || hasOrder,
        )
    }
}

@Composable
private fun ProductRow(product: Product, onEdit: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 72.dp).clickable(role = Role.Button, onClick = onEdit)
            .semantics { contentDescription = "Edit ${product.name}" }.padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(product.name, Modifier.weight(1f), color = Ink, fontWeight = FontWeight.Bold, fontSize = 18.sp)
        Text(money(product.rate), color = Ink, fontFamily = Mono, fontSize = 17.sp)
        Box(Modifier.size(48.dp), contentAlignment = Alignment.Center) {
            Canvas(Modifier.size(38.dp).border(1.dp, Rule, CircleShape).padding(10.dp)) {
                val unit = size.width / 20
                drawPath(Path().apply {
                    moveTo(2 * unit, 18 * unit)
                    lineTo(3 * unit, 13 * unit)
                    lineTo(14 * unit, 2 * unit)
                    lineTo(18 * unit, 6 * unit)
                    lineTo(7 * unit, 17 * unit)
                    close()
                }, color = Green, style = Stroke(width = 1.7.dp.toPx()))
                drawLine(Green, Offset(11 * unit, 5 * unit), Offset(15 * unit, 9 * unit), 1.7.dp.toPx())
            }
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
    val rate = parseMoney(amount)
    val trimmed = name.trim()
    val nameError = when {
        trimmed.isBlank() && name.isNotEmpty() -> "Enter a product name."
        trimmed.length > 80 -> "Use up to 80 characters."
        products.any { it.id != current?.id && it.name.trim().equals(trimmed, ignoreCase = true) } ->
            "That product already exists."
        else -> null
    }
    val rateOk = rate != null && rate in 100L..999999L
    if (removing && current != null) {
        AlertDialog(
            onDismissRequest = { removing = false },
            title = { Text("Remove product?") },
            text = {
                Text(
                    "${current.name} will no longer appear in Sell. Confirmed items and paid receipts stay unchanged.",
                    Modifier.verticalScroll(rememberScrollState()),
                )
            },
            containerColor = Paper,
            confirmButton = {
                TextButton(onClick = { actions.archive(current.id); dismiss() }) {
                    Text("Remove", color = Removal)
                }
            },
            dismissButton = { TextButton(onClick = { removing = false }) { Text("Keep") } },
        )
        return
    }
    AlertDialog(
        onDismissRequest = dismiss,
        containerColor = Paper,
        title = { Text(if (current == null) "Add product" else "Edit product", fontWeight = FontWeight.Bold) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Product name") },
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                    singleLine = true,
                    isError = nameError != null,
                )
                if (nameError != null) Text(nameError, color = Removal)
                OutlinedTextField(
                    value = amount,
                    onValueChange = { amount = it },
                    label = { Text("Price per kg (₱)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    isError = amount.isNotEmpty() && !rateOk,
                )
                if (amount.isNotEmpty() && !rateOk) {
                    Text("Enter ₱1 to ₱9,999.99 with up to two decimal places.", color = Removal)
                }
                if (current != null) {
                    Text("Changes apply to new items only.")
                    TextButton(onClick = { removing = true }) { Text("Remove product", color = Removal) }
                }
            }
        },
        confirmButton = {
            Button(
                enabled = trimmed.isNotEmpty() && nameError == null && rateOk,
                onClick = {
                    if (rate != null) {
                        actions.saveProduct(current?.id, trimmed, rate)
                        dismiss()
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = Green, contentColor = Paper),
            ) { Text("Save product") }
        },
        dismissButton = { TextButton(onClick = dismiss) { Text("Cancel") } },
    )
}
