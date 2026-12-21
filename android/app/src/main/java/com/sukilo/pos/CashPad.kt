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

private fun String.accepts(key: Char): Boolean = when (key) {
    '⌫' -> isNotEmpty()
    '.' -> '.' !in this
    else -> if ('.' in this) substringAfter('.').length < 2 else length < 15
}

// The sheet is a private edit buffer. Dismissing it never commits a partial amount to the draft.
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
internal fun CashPad(total: Long, close: () -> Unit, apply: (Long) -> Unit) {
    var text by rememberSaveable { mutableStateOf("") }
    val cash = parseMoney(text)
    val status = paymentFeedback(parseMoney(text.removeSuffix(".")), total)
    ModalBottomSheet(
        onDismissRequest = close,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = Cream,
        scrimColor = Ink.copy(alpha = .24f),
        dragHandle = null,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
    ) {
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(16.dp, 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(Modifier.align(Alignment.CenterHorizontally).size(42.dp, 4.dp)
                .background(Ink.copy(alpha = .36f), RoundedCornerShape(4.dp)))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Custom cash", Modifier.weight(1f), color = Ink, fontWeight = FontWeight.Bold, fontSize = 21.sp)
                Box(Modifier.size(48.dp).testTag("cashClose").semantics { contentDescription = "Cancel custom cash" }
                    .clickable(role = Role.Button, onClick = close).padding(6.dp).panel(Lilac, 10.dp, raised = false),
                    contentAlignment = Alignment.Center) {
                    Text("×", fontSize = 21.sp, color = Ink)
                }
            }
            FlowRow(
                Modifier.fillMaxWidth().panel(Ice, 12.dp, raised = false).heightIn(min = 68.dp).padding(13.dp, 7.dp),
                horizontalArrangement = Arrangement.SpaceBetween, verticalArrangement = Arrangement.Center,
                itemVerticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Cash received", Modifier.padding(end = 8.dp), color = Ocean, fontSize = 16.sp)
                Text("₱" + text.ifEmpty { "0" }, Modifier.testTag("cashBuffer")
                    .semantics { liveRegion = LiveRegionMode.Polite }, color = Ocean, fontWeight = FontWeight.Bold,
                    fontSize = if (text.length > 8) 21.sp else 32.sp, lineHeight = 38.sp)
            }
            Row(Modifier.fillMaxWidth().panel(Paper, 12.dp, raised = false).height(IntrinsicSize.Min)) {
                PadSummary("Total", money(total), Peach, Ink)
                VerticalDivider(color = Outline)
                PadSummary(status.label, status.value, status.fill, status.ink)
            }
            for (keys in listOf("123", "456", "789", ".0⌫")) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                    for (key in keys) {
                        val tag = when (key) {
                            '⌫' -> "cashBackspace"
                            '.' -> "cashDecimal"
                            else -> "cashKey$key"
                        }
                        val enabled = text.accepts(key)
                        Box(
                            Modifier.weight(1f).heightIn(min = 50.dp).testTag(tag)
                                .panel(if (key == '⌫') Lilac else Paper, 10.dp)
                                .semantics {
                                    if (key == '⌫') contentDescription = "Delete last digit"
                                    if (key == '.') contentDescription = "Decimal point"
                                }
                                .clickable(enabled = enabled, role = Role.Button) {
                                    // Two taps can arrive before disabled keys recompose.
                                    if (!text.accepts(key)) return@clickable
                                    text = when (key) {
                                        '⌫' -> text.dropLast(1)
                                        '.' -> text.ifEmpty { "0" } + "."
                                        else -> if (text == "0") key.toString() else text + key
                                    }
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(key.toString(), color = if (enabled) Ink else Ink.copy(alpha = .44f),
                                fontSize = 22.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
            ActionButton(cash?.let { "Use " + money(it) } ?: "Use amount", { parseMoney(text)?.let(apply) },
                Modifier.fillMaxWidth().testTag("useCash"), enabled = cash != null)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RowScope.PadSummary(label: String, value: String, fill: Color, color: Color) {
    FlowRow(
        Modifier.weight(1f).fillMaxHeight().heightIn(min = 60.dp).background(fill).padding(9.dp, 5.dp),
        horizontalArrangement = Arrangement.SpaceBetween, verticalArrangement = Arrangement.Center,
        itemVerticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, Modifier.padding(end = 6.dp), color = color, fontSize = 14.sp, lineHeight = 18.sp)
        Text(value, color = color, textAlign = TextAlign.End, fontWeight = FontWeight.Bold,
            fontSize = if (value.length > 9) 16.sp else 22.sp, lineHeight = 26.sp)
    }
}
