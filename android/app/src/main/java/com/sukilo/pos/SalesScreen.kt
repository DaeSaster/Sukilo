package com.sukilo.pos

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import java.time.*
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlinx.coroutines.delay

private val SalesDate = DateTimeFormatter.ofPattern("MMM d, uuuu", Locale.ENGLISH)
private val MonthLabel = DateTimeFormatter.ofPattern("MMMM uuuu", Locale.ENGLISH)
private val FirstDate = LocalDate.of(1900, 1, 1)

@Composable
internal fun currentBusinessDay(zoneName: String): LocalDate {
    val zone = remember(zoneName) { ZoneId.of(zoneName) }
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val today by produceState(LocalDate.now(zone), zone, lifecycle) {
        // Recheck immediately after sleep and use the register's zone even if the phone moved.
        lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (true) {
                val now = Instant.now()
                value = now.atZone(zone).toLocalDate()
                val midnight = value.plusDays(1).atStartOfDay(zone).toInstant()
                delay(Duration.between(now, midnight).toMillis().coerceIn(1L, 60_000L))
            }
        }
    }
    return today
}

@Composable
fun SalesScreen(register: Register, actions: Actions) {
    val today = currentBusinessDay(register.zone)
    // A null selection follows the register across midnight. Browsing a past day pins it.
    var selected by rememberSaveable(register.zone) { mutableStateOf<String?>(null) }
    val date = selected?.let(LocalDate::parse) ?: today
    val sales = remember(date, register.receipts) { DailySales(register.receipts, date) }
    var showVoided by rememberSaveable { mutableStateOf(false) }
    val visible = if (showVoided) sales.voided else sales.receipts
    val inProgress = register.draft.lines.isNotEmpty() || register.draft.taps.isNotEmpty()
    Column(Modifier.fillMaxSize().background(Cream)) {
        MarketHeader("Sales")
        BoxWithConstraints(Modifier.weight(1f).fillMaxWidth().padding(16.dp, 6.dp)) {
            val compact = maxWidth.value / LocalDensity.current.fontScale < 272
            LazyColumn(
                Modifier.fillMaxWidth().panel().testTag("salesList"),
                contentPadding = PaddingValues(bottom = 6.dp),
            ) {
                item(key = "header") {
                    SalesActions(actions)
                    Column(Modifier.padding(horizontal = 14.dp)) {
                        DateControl(date, today) { selected = if (it == today) null else it.toString() }
                        DaySummary(sales, compact)
                        Row(Modifier.padding(top = 12.dp).fillMaxWidth().panel(radius = 10.dp, raised = false)) {
                            for (voided in listOf(false, true)) {
                                val active = showVoided == voided
                                val fill = if (!active) Paper else if (voided) Rose else Aqua
                                Box(Modifier.weight(1f).heightIn(min = 48.dp).background(fill)
                                    .testTag(if (voided) "filterVoided" else "filterPaid")
                                    .selectable(active, role = Role.Tab) { showVoided = voided },
                                    contentAlignment = Alignment.Center) {
                                    Text(if (voided) "Voided (${sales.voided.size})" else "Paid (${sales.receipts.size})",
                                        color = if (active && voided) Berry else Ink, fontSize = 15.sp)
                                }
                            }
                        }
                        if (showVoided) Text("Excluded from sales totals", color = Berry, fontSize = 13.sp,
                            modifier = Modifier.padding(top = 8.dp))
                        if (!compact) {
                            Row(Modifier.fillMaxWidth().padding(vertical = 14.dp)) {
                                LedgerLabel("RECEIPT", Modifier.weight(1f))
                                LedgerLabel("TIME", Modifier.weight(1.25f))
                                LedgerLabel("AMOUNT", Modifier.weight(1.65f).padding(end = 20.dp), TextAlign.End)
                            }
                            DashedRule()
                        }
                    }
                }
                if (visible.isEmpty()) {
                    item(key = "empty") {
                        if (showVoided) EmptyLedger("No voids on this date", "Voids appear under the original sale date.")
                        else EmptyLedger("No sales on this date", "Paid receipts appear here.")
                    }
                }
                items(visible, key = { it.number }) { receipt ->
                    SaleRow(receipt, register.zone, compact) { actions.openReceipt(receipt.number) }
                    if (receipt != visible.last()) Box(Modifier.padding(horizontal = 14.dp)) { DashedRule() }
                }
            }
        }
        ActionButton(
            if (inProgress) "Back to order" else "New sale",
            { if (inProgress) actions.go(Page.SELL) else actions.newSale() },
            Modifier.padding(horizontal = 16.dp, vertical = 10.dp).fillMaxWidth(),
        )
    }
}

@Composable
private fun SalesActions(actions: Actions) {
    var menuOpen by remember { mutableStateOf(false) }
    Row(Modifier.fillMaxWidth().background(Lilac).padding(start = 14.dp), verticalAlignment = Alignment.CenterVertically) {
        Text("Sales date", Modifier.weight(1f), color = Ink, fontSize = 17.sp, fontWeight = FontWeight.Bold)
        Box {
            IconButton(
                onClick = { menuOpen = true },
                modifier = Modifier.testTag("backupMenu").semantics { contentDescription = "Backup options" },
            ) {
                Canvas(Modifier.size(24.dp)) {
                    for (index in 1..3) {
                        drawCircle(Ink, radius = 1.7.dp.toPx(), center = Offset(center.x, size.height * index / 4f))
                    }
                }
            }
            DropdownMenu(
                expanded = menuOpen, onDismissRequest = { menuOpen = false }, containerColor = Paper,
                shape = RoundedCornerShape(12.dp), border = BorderStroke(1.dp, Outline),
            ) {
                DropdownMenuItem(text = { Text("Back up data", color = Ink) }, onClick = {
                    menuOpen = false
                    actions.backup()
                })
                DashedRule()
                DropdownMenuItem(text = { Text("Restore backup", color = Ink) }, onClick = {
                    menuOpen = false
                    actions.restore()
                })
            }
        }
    }
    HorizontalDivider(color = Outline)
}

@Composable
private fun DateControl(day: LocalDate, today: LocalDate, choose: (LocalDate) -> Unit) {
    var picking by rememberSaveable { mutableStateOf(false) }
    if (picking) {
        SalesCalendar(day, today, dismiss = { picking = false }) {
            choose(it)
            picking = false
        }
    }
    Row(
        Modifier.fillMaxWidth().padding(vertical = 13.dp).panel(radius = 11.dp, raised = false),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(
            onClick = { choose(day.minusDays(1)) }, enabled = day > FirstDate,
            modifier = Modifier.testTag("previousDay").semantics { contentDescription = "Previous day" },
        ) { LedgerArrow(previous = true) }
        Row(
            Modifier.weight(1f).heightIn(min = 48.dp).testTag("salesDate")
                .clickable(role = Role.Button, onClickLabel = "Choose sales date") { picking = true },
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center,
        ) {
            CalendarGlyph()
            Spacer(Modifier.width(7.dp))
            Text(day.format(SalesDate), fontSize = 16.sp, color = Ink, textAlign = TextAlign.Center)
        }
        IconButton(
            onClick = { choose(day.plusDays(1)) }, enabled = day < today,
            modifier = Modifier.testTag("nextDay").semantics { contentDescription = "Next day" },
        ) { LedgerArrow() }
    }
}

@Composable
private fun SalesCalendar(day: LocalDate, today: LocalDate, dismiss: () -> Unit, choose: (LocalDate) -> Unit) {
    var selected by rememberSaveable { mutableStateOf(day) }
    var month by rememberSaveable { mutableStateOf(YearMonth.from(day)) }
    val valid = selected <= today && YearMonth.from(selected) == month
    EditorDialog("Select date", "OK", dismiss, { choose(selected) }, enabled = valid) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            IconButton(
                { month = month.minusMonths(1) }, enabled = month > YearMonth.from(FirstDate),
                modifier = Modifier.semantics { contentDescription = "Previous month" },
            ) { LedgerArrow(previous = true) }
            Text(month.format(MonthLabel), Modifier.weight(1f), textAlign = TextAlign.Center, color = Ink)
            IconButton(
                { month = month.plusMonths(1) }, enabled = month < YearMonth.from(today),
                modifier = Modifier.semantics { contentDescription = "Next month" },
            ) { LedgerArrow() }
        }
        val offset = month.atDay(1).dayOfWeek.value % 7
        val weeks = (offset + month.lengthOfMonth() + 6) / 7
        Column {
            Row {
                for (label in "SMTWTFS") {
                    Text(label.toString(), Modifier.weight(1f), color = Muted, fontSize = 12.sp, textAlign = TextAlign.Center)
                }
            }
            repeat(weeks) { week ->
                Row {
                    repeat(7) { column ->
                        val index = week * 7 + column - offset + 1
                        if (index in 1..month.lengthOfMonth()) {
                            val date = month.atDay(index)
                            val active = date == selected
                            val available = date <= today
                            Box(
                                Modifier.weight(1f).heightIn(min = 42.dp)
                                    .selectable(active, enabled = available, role = Role.RadioButton) { selected = date }
                                    .semantics { contentDescription = date.format(SalesDate) },
                                contentAlignment = Alignment.Center,
                            ) {
                                val highlight = when {
                                    active -> Modifier.background(Aqua, CircleShape).border(1.dp, Outline, CircleShape)
                                    date == today -> Modifier.border(1.dp, Muted, CircleShape)
                                    else -> Modifier
                                }
                                Box(highlight.sizeIn(minWidth = 34.dp, minHeight = 34.dp), contentAlignment = Alignment.Center) {
                                    Text(index.toString(), color = if (available) Ink else Ink.copy(alpha = .32f), fontSize = 13.sp)
                                }
                            }
                        } else Spacer(Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
private fun DaySummary(sales: DailySales, compact: Boolean) {
    val value = money(sales.total)
    val count = sales.receipts.size.toString()
    val panel = Modifier.fillMaxWidth().panel(Peach, 11.dp, raised = false)
    if (compact || value.length > 10) {
        Column(panel) {
            LedgerMetric("TOTAL COLLECTED", value, "salesTotal")
            DashedRule()
            LedgerMetric("RECEIPTS", count, "salesCount")
        }
    } else {
        Row(panel.height(IntrinsicSize.Min).padding(vertical = 5.dp)) {
            LedgerMetric("TOTAL COLLECTED", value, "salesTotal", Modifier.weight(1.65f))
            LedgerVerticalRule()
            LedgerMetric("RECEIPTS", count, "salesCount", Modifier.weight(1f))
        }
    }
}

@Composable
private fun SaleRow(receipt: Receipt, zone: String, compact: Boolean, open: () -> Unit) {
    val number = (if (receipt.voidedAt == null) "#" else "Void #") + receipt.number.toString().padStart(3, '0')
    val amount = money(receipt.total)
    val time = timeLabel(receipt, zone)
    Row(
        Modifier.fillMaxWidth().heightIn(min = 60.dp).testTag("receipt-" + receipt.number)
            .clickable(role = Role.Button, onClickLabel = "Open receipt $number", onClick = open)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (compact || number.length > 6 || amount.length > 10) {
            Column(Modifier.weight(1f)) {
                Text(number, fontSize = 15.sp, color = Ink)
                Text(time, fontSize = 13.sp, color = Muted)
            }
        } else {
            Text(number, Modifier.weight(1f), fontSize = 15.sp, color = Ink)
            Text(time, Modifier.weight(1.25f), fontSize = 14.sp, color = Ink)
        }
        Row(Modifier.weight(1.65f), verticalAlignment = Alignment.CenterVertically) {
            Text(
                amount, Modifier.weight(1f), color = Ink,
                textAlign = TextAlign.End, fontSize = if (amount.length > 8) 13.sp else 16.sp,
            )
            LedgerArrow()
        }
    }
}

@Composable
internal fun LedgerArrow(previous: Boolean = false) {
    val color = LocalContentColor.current
    Canvas(Modifier.size(18.dp)) {
        val dx = size.width * if (previous) -0.16f else 0.16f
        val end = Offset(center.x + dx, center.y)
        for (edge in listOf(0.2f, 0.8f)) {
            drawLine(color, Offset(center.x - dx, size.height * edge), end, strokeWidth = 1.6.dp.toPx(), cap = StrokeCap.Round)
        }
    }
}

@Composable
internal fun LedgerVerticalRule() {
    Canvas(Modifier.fillMaxHeight().width(1.dp)) {
        drawLine(Outline.copy(alpha = .53f), Offset.Zero, Offset(0f, size.height), 1.dp.toPx(),
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(3.dp.toPx(), 2.dp.toPx())))
    }
}

@Composable
internal fun LedgerLabel(text: String, modifier: Modifier = Modifier, align: TextAlign = TextAlign.Start) {
    Text(text, modifier, fontSize = 12.sp, lineHeight = 16.sp, fontFamily = Mono, color = Ink, textAlign = align)
}

@Composable
internal fun LedgerMetric(label: String, amount: String, tag: String, modifier: Modifier = Modifier) {
    Column(modifier.padding(horizontal = 13.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        LedgerLabel(label)
        val size = when {
            amount.length > 8 -> 18
            amount.length > 6 -> 21
            else -> 24
        }
        Text(amount, Modifier.testTag(tag), fontSize = size.sp, lineHeight = (size + 4).sp, color = Ink)
    }
}

@Composable
internal fun EmptyLedger(title: String, detail: String) {
    Column(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        LedgerGlyph()
        Text(title, color = Ink, textAlign = TextAlign.Center, fontSize = 17.sp)
        Text(detail, color = Muted, textAlign = TextAlign.Center, fontSize = 14.sp)
    }
}

@Composable
internal fun CalendarGlyph() {
    Canvas(Modifier.size(17.dp)) {
        val u = size.width / 18f
        drawRoundRect(Ink, Offset(2*u, 3*u), Size(14*u, 13*u), CornerRadius(2*u), style = Stroke(1.6f*u))
        drawLine(Ink, Offset(2*u, 7*u), Offset(16*u, 7*u), 1.6f*u)
        for (x in listOf(6, 12)) drawLine(Ink, Offset(x*u, u), Offset(x*u, 5*u), 1.6f*u)
    }
}

@Composable
internal fun LedgerGlyph(bag: Boolean = false) {
    Canvas(Modifier.size(19.dp)) {
        val u = size.width / 20f
        val edge = Stroke(1.6f*u, join = StrokeJoin.Round)
        if (bag) {
            drawRoundRect(Ink, Offset(3*u, 6*u), Size(14*u, 12*u), CornerRadius(2*u), style = edge)
            drawArc(Ink, 180f, 180f, false, Offset(7*u, 2*u), Size(6*u, 8*u), style = edge)
        } else {
            drawRect(Ink, Offset(4*u, 2*u), Size(12*u, 16*u), style = edge)
            for (y in listOf(6, 10, 14)) drawLine(Ink, Offset(7*u, y*u), Offset(13*u, y*u), 1.6f*u)
        }
    }
}
