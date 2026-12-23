package com.sukilo.pos

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.TextAutoSize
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
    else -> if ('.' in this) substringAfter('.').length < decimals else this == "0" || length < maxWhole
}

// Read through the state getter on each tap so two rapid taps cannot overwrite one another.
@Composable
private fun NumberKeys(
    value: () -> String, decimals: Int, maxWhole: Int,
    replaceNext: () -> Boolean, onChange: (String) -> Unit,
) {
    // Reopening cash lets a digit replace the previous amount or backspace edit it.
    fun buffer(key: Char) = if (key != '⌫' && replaceNext()) "" else value()
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(11.dp)) {
        for (keys in listOf("123", "456", "789", ".0⌫")) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(11.dp)) {
                for (key in keys) {
                    val tag = when (key) {
                        '⌫' -> "cashBackspace"
                        '.' -> "cashDecimal"
                        else -> "cashKey$key"
                    }
                    val enabled = buffer(key).accepts(key, decimals, maxWhole)
                    Box(
                        Modifier.weight(1f).heightIn(min = 56.dp).testTag(tag)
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
                            fontSize = 24.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

internal val UnitInk = Color(0xff596064)

@Composable
private fun NumericDisplay(input: String, unit: String) {
    Row(
        Modifier.fillMaxWidth().panel(Ice, 12.dp, raised = false)
            .heightIn(min = 76.dp).padding(16.dp, 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(7.dp),
    ) {
        if (unit != "kg") Text("₱", color = UnitInk, fontSize = 24.sp)
        Text(
            input,
            Modifier.weight(1f).testTag("numericBuffer").semantics { liveRegion = LiveRegionMode.Polite },
            color = Ocean, fontWeight = FontWeight.Bold, textAlign = TextAlign.End,
            autoSize = TextAutoSize.StepBased(minFontSize = 8.sp, maxFontSize = 35.sp),
            maxLines = 1,
        )
        if (unit != "₱") Text(if (unit == "kg") "kg" else "/kg", color = UnitInk, fontSize = 20.sp)
    }
}

// Keep tentative digits local until the cashier accepts the edit.
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun NumericDialog(
    title: String,
    initial: String,
    unit: String,
    decimals: Int,
    maxWhole: Int,
    isValid: (String) -> Boolean,
    onDismiss: () -> Unit,
    onSubmit: (String) -> Unit,
) {
    var input by rememberSaveable(title, initial) { mutableStateOf(initial) }
    var replace by rememberSaveable(title, initial) { mutableStateOf(initial.isNotEmpty()) }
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
                Text(title, Modifier.weight(1f).semantics { heading() }, color = Ink,
                    fontWeight = FontWeight.Bold, fontSize = 21.sp, lineHeight = 26.sp)
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("numericClose").semantics { contentDescription = "Cancel $title" },
                ) {
                    Text("×", fontSize = 24.sp, color = Ink)
                }
            }
            NumericDisplay(input, unit)
            NumberKeys({ input }, decimals, maxWhole, replaceNext = { replace }) {
                replace = false
                input = it
            }
            ActionButton("OK", { if (isValid(input)) onSubmit(input) },
                Modifier.fillMaxWidth().heightIn(min = 54.dp).testTag("numericSubmit"), enabled = isValid(input))
        }
    }
}
