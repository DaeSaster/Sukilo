package com.sukilo.pos

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

internal data class PaymentFeedback(val label: String, val value: String, val fill: Color, val ink: Color)

internal fun paymentFeedback(cash: Long?, total: Long): PaymentFeedback = when {
    cash == null -> PaymentFeedback("Change", "—", Color(0xfff1f2f2), Muted)
    cash < total -> PaymentFeedback("Short", money(cash - total), Rose, Berry)
    cash == total -> PaymentFeedback("Exact", money(0), Mint, Leaf)
    else -> PaymentFeedback("Change", money(cash - total), Mint, Leaf)
}

private fun String.accepts(key: Char, decimals: Int, maxWhole: Int): Boolean = when (key) {
    '⌫' -> isNotEmpty()
    '.' -> '.' !in this && decimals > 0
    else -> if ('.' in this) substringAfter('.').length < decimals else length < maxWhole
}

// Read through the state getter on each tap so two rapid taps cannot overwrite one another.
@Composable
internal fun NumberKeys(
    value: () -> String, decimals: Int, maxWhole: Int,
    replaceNext: () -> Boolean = { false }, onChange: (String) -> Unit,
) {
    // Reopening cash lets a digit replace the previous amount or backspace edit it.
    fun buffer(key: Char) = if (key != '⌫' && replaceNext()) "" else value()
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(9.dp)) {
        for (keys in listOf("123", "456", "789", ".0⌫")) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                for (key in keys) {
                    val tag = when (key) {
                        '⌫' -> "cashBackspace"
                        '.' -> "cashDecimal"
                        else -> "cashKey$key"
                    }
                    val enabled = buffer(key).accepts(key, decimals, maxWhole)
                    Box(
                        Modifier.weight(1f).heightIn(min = 52.dp).testTag(tag)
                            .panel(if (key == '⌫') Lilac else Paper, 10.dp)
                            .semantics {
                                if (key == '⌫') contentDescription = "Delete last digit"
                                if (key == '.') contentDescription = "Decimal point"
                            }
                            .clickable(enabled = enabled, role = Role.Button) {
                                val current = buffer(key)
                                if (!current.accepts(key, decimals, maxWhole)) return@clickable
                                onChange(when (key) {
                                    '⌫' -> current.dropLast(1)
                                    '.' -> current.ifEmpty { "0" } + "."
                                    else -> if (current == "0") key.toString() else current + key
                                })
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(key.toString(), color = if (enabled) Ink else Ink.copy(alpha = .44f),
                            fontSize = 22.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

// Keep tentative digits local until the cashier accepts a valid price, weight or budget.
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
internal fun NumericDialog(
    title: String,
    initial: String,
    unit: String,
    decimals: Int,
    maxWhole: Int,
    submit: String,
    preview: (String) -> String?,
    onDismiss: () -> Unit,
    context: String = "",
    onSubmit: (String) -> Unit,
) {
    var input by rememberSaveable(title, initial) { mutableStateOf(initial) }
    val result = preview(input)
    val label = when (unit) {
        "kg" -> "Weight"
        "₱" -> "Budget"
        else -> "New price"
    }
    val hint = when (unit) {
        "kg" -> "Use 0.001 to 99.999 kg worth at least ₱0.01."
        "₱" -> "Enter a budget for 1 to 99,999 g."
        else -> "Enter ₱1 to ₱9,999.99."
    }
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = Cream,
        scrimColor = Ink.copy(alpha = .24f),
        dragHandle = null,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
    ) {
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(16.dp, 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(Modifier.align(Alignment.CenterHorizontally).size(42.dp, 4.dp)
                .background(Ink.copy(alpha = .36f), RoundedCornerShape(4.dp)))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f).padding(end = 8.dp)) {
                    Text(title, Modifier.semantics { heading() }, color = Ink,
                        fontWeight = FontWeight.Bold, fontSize = 21.sp)
                    if (context.isNotBlank()) Text(context, color = Muted, fontSize = 14.sp, lineHeight = 18.sp)
                }
                Box(Modifier.size(48.dp).testTag("numericClose").semantics { contentDescription = "Cancel $title" }
                    .clickable(role = Role.Button, onClick = onDismiss).padding(6.dp).panel(Lilac, 10.dp, raised = false),
                    contentAlignment = Alignment.Center) {
                    Text("×", fontSize = 21.sp, color = Ink)
                }
            }
            Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                FlowRow(
                    Modifier.weight(1f).fillMaxHeight().panel(Ice, 12.dp, raised = false)
                        .heightIn(min = 66.dp).padding(12.dp, 7.dp),
                    horizontalArrangement = Arrangement.SpaceBetween, verticalArrangement = Arrangement.Center,
                    itemVerticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(label, Modifier.padding(end = 6.dp), color = Ocean, fontSize = 15.sp)
                    val display = when (unit) {
                        "kg" -> "$input kg"
                        "₱" -> "₱$input"
                        else -> "₱$input / kg"
                    }
                    Text(display, Modifier.testTag("numericBuffer").semantics { liveRegion = LiveRegionMode.Polite },
                        color = Ocean, fontWeight = FontWeight.Bold, textAlign = TextAlign.End,
                        fontSize = if (display.length > 8) 21.sp else 26.sp, lineHeight = 30.sp)
                }
                Column(
                    Modifier.widthIn(min = 56.dp).fillMaxHeight().panel(Rose, 11.dp)
                        .testTag("numericClear").clickable(role = Role.Button) { input = "" }
                        .padding(6.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text("C", color = Berry, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                    Text("Clear", color = Berry, fontSize = 12.sp, lineHeight = 16.sp)
                }
            }
            FlowRow(
                Modifier.fillMaxWidth().panel(if (unit == "₱") Lilac else Peach, 12.dp, raised = false)
                    .heightIn(min = 60.dp).padding(13.dp, 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween, verticalArrangement = Arrangement.Center,
                itemVerticalAlignment = Alignment.CenterVertically,
            ) {
                Text(result?.substringBefore(" · ") ?: hint, Modifier.padding(end = 6.dp),
                    color = Ink, fontSize = 15.sp, lineHeight = 19.sp)
                if (result != null && " · " in result) {
                    Text(result.substringAfter(" · "), color = Ink, fontSize = 21.sp, lineHeight = 25.sp,
                        fontWeight = FontWeight.Bold)
                }
            }
            NumberKeys({ input }, decimals, maxWhole) { input = it }
            ActionButton(submit, { if (preview(input) != null) onSubmit(input) },
                Modifier.fillMaxWidth().testTag("numericSubmit"), enabled = result != null)
        }
    }
}
