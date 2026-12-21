package com.sukilo.pos

import android.app.DatePickerDialog
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlinx.coroutines.delay

private val SalesRule = Color(0xFFD3C6B0)
private val SalesDate = DateTimeFormatter.ofPattern("MMM d, uuuu", Locale.ENGLISH)

@Composable
fun SalesScreen(register: Register, actions: Actions) {
    val zone = remember(register.zone) { ZoneId.of(register.zone) }
    val today by produceState(LocalDate.now(zone), zone) {
        while (true) {
            val now = Instant.now()
            value = now.atZone(zone).toLocalDate()
            val midnight = value.plusDays(1).atStartOfDay(zone).toInstant()
            delay(Duration.between(now, midnight).toMillis().coerceIn(1L, 60_000L))
        }
    }
    // Null follows the register's business day across midnight. A chosen date stays fixed.
    var selected by rememberSaveable(register.zone) { mutableStateOf<String?>(null) }
    val date = selected?.let { LocalDate.parse(it) } ?: today
    val sales = remember(date, register.receipts) {
        val key = date.toString()
        register.receipts.filter { it.date == key }
            .sortedWith(compareByDescending<Receipt> { it.time }.thenByDescending { it.number })
    }
    val total = remember(sales) { sales.sumOf { it.total } }
    val inProgress = register.draft.lines.isNotEmpty() || register.draft.taps.isNotEmpty()
    val paper = Modifier.fillMaxWidth().padding(horizontal = 10.dp)
    Column(Modifier.fillMaxSize().background(Cream)) {
        LazyColumn(Modifier.fillMaxWidth().weight(1f).testTag("salesList")) {
            item(key = "header") {
                MarketHeader("Sales")
                MarketTabs(sales = true, actions = actions)
                Column(
                    paper.background(Paper, RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp))
                        .padding(start = 14.dp, end = 14.dp, top = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    SalesActions(actions) { selected = null }
                    DateControl(date, today) { selected = if (it == today) null else it.toString() }
                    DaySummary(total, sales.size)
                    LedgerColumns()
                }
            }
            if (sales.isEmpty()) {
                item(key = "empty") {
                    Column(
                        paper.background(Paper).padding(horizontal = 16.dp, vertical = 34.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Text("No sales on this date", color = Ink, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                        Text(
                            "Paid receipts appear here.",
                            color = Ink.copy(alpha = 0.72f), textAlign = TextAlign.Center, fontSize = 14.sp,
                        )
                    }
                }
            }
            items(sales, key = { it.number }) { receipt ->
                SaleRow(
                    receipt = receipt,
                    zone = register.zone,
                    modifier = paper.background(Paper),
                    open = { actions.openReceipt(receipt.number) },
                )
            }
        }
        Box(paper.background(Paper).padding(horizontal = 14.dp, vertical = 10.dp)) {
            ActionButton(
                if (inProgress) "Back to order" else "New sale",
                { if (inProgress) actions.go(Page.SELL) else actions.newSale() },
                Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun SalesActions(actions: Actions, showToday: () -> Unit) {
    var menuOpen by remember { mutableStateOf(false) }
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text("Sales date", Modifier.weight(1f), color = Ink, fontSize = 17.sp, fontWeight = FontWeight.Bold)
        Box(
            Modifier.heightIn(min = 48.dp).clip(CircleShape).background(Blush)
                .border(1.dp, Ink, CircleShape).clickable(role = Role.Button, onClick = showToday)
                .padding(horizontal = 16.dp, vertical = 8.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text("Today", color = Ink, fontWeight = FontWeight.Bold)
        }
        Box {
            IconButton(
                onClick = { menuOpen = true },
                modifier = Modifier.testTag("backupMenu").semantics { contentDescription = "Backup options" },
            ) {
                Canvas(Modifier.size(24.dp)) {
                    for (index in 1..3) {
                        drawCircle(Green, radius = 2.dp.toPx(), center = Offset(center.x, size.height * index / 4f))
                    }
                }
            }
            DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }, containerColor = Paper) {
                DropdownMenuItem(text = { Text("Back up data", color = Green) }, onClick = {
                    menuOpen = false
                    actions.backup()
                })
                DropdownMenuItem(text = { Text("Restore backup", color = Green) }, onClick = {
                    menuOpen = false
                    actions.restore()
                })
            }
        }
    }
}

@Composable
private fun DateControl(day: LocalDate, today: LocalDate, choose: (LocalDate) -> Unit) {
    var picking by rememberSaveable { mutableStateOf(false) }
    val context = LocalContext.current
    if (picking) {
        DisposableEffect(context, today) {
            val picker = DatePickerDialog(
                context,
                { _, year, month, date ->
                    choose(LocalDate.of(year, month + 1, date))
                    picking = false
                },
                day.year, day.monthValue - 1, day.dayOfMonth,
            )
            // The Android picker speaks device-local milliseconds. Map the business date by calendar fields.
            picker.datePicker.maxDate = today.plusDays(1).atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli() - 1
            picker.setOnDismissListener { picking = false }
            picker.show()
            onDispose {
                picker.setOnDismissListener(null)
                picker.dismiss()
            }
        }
    }
    Row(
        Modifier.fillMaxWidth().border(1.dp, SalesRule, RoundedCornerShape(12.dp)),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(
            onClick = { choose(day.minusDays(1)) },
            enabled = day.isAfter(LocalDate.of(1900, 1, 1)),
            modifier = Modifier.testTag("previousDay").semantics { contentDescription = "Previous day" },
        ) { LedgerArrow(previous = true) }
        Box(
            Modifier.weight(1f).heightIn(min = 48.dp).testTag("salesDate")
                .clickable(role = Role.Button, onClickLabel = "Choose sales date") { picking = true },
            contentAlignment = Alignment.Center,
        ) {
            Text(day.format(SalesDate), fontFamily = Mono, fontSize = 16.sp, color = Green, textAlign = TextAlign.Center)
        }
        IconButton(
            onClick = { choose(day.plusDays(1)) },
            enabled = day < today,
            modifier = Modifier.testTag("nextDay").semantics { contentDescription = "Next day" },
        ) { LedgerArrow() }
    }
}

@Composable
private fun LedgerArrow(previous: Boolean = false) {
    val color = LocalContentColor.current
    Canvas(Modifier.size(18.dp)) {
        val dx = size.width * if (previous) -0.16f else 0.16f
        val end = Offset(center.x + dx, center.y)
        for (edge in listOf(0.2f, 0.8f)) {
            drawLine(color, Offset(center.x - dx, size.height * edge), end, strokeWidth = 2.dp.toPx(), cap = StrokeCap.Round)
        }
    }
}

@Composable
private fun DaySummary(total: Long, count: Int) {
    val amount = money(total)
    Row(
        Modifier.fillMaxWidth().padding(top = 6.dp).background(Blush, RoundedCornerShape(13.dp))
            .height(IntrinsicSize.Min).padding(horizontal = 14.dp, vertical = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(Modifier.weight(1.85f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text("TOTAL COLLECTED", fontSize = 12.sp, fontFamily = Mono, color = Ink)
            AnimatedContent(
                targetState = amount,
                transitionSpec = { fadeIn(tween(155)) togetherWith fadeOut(tween(85)) },
                label = "Day total",
            ) {
                Text(
                    it, Modifier.testTag("salesTotal"), color = Ink, fontFamily = Display,
                    fontSize = when { it.length <= 7 -> 28.sp; it.length <= 10 -> 21.sp; else -> 16.sp },
                )
            }
        }
        VerticalDivider(color = Ink.copy(alpha = 0.24f))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text("RECEIPTS", fontSize = 12.sp, fontFamily = Mono, color = Ink)
            Text(count.toString(), Modifier.testTag("salesCount"), fontSize = 28.sp, fontFamily = Display, color = Ink)
        }
    }
}

@Composable
private fun LedgerColumns() {
    Row(Modifier.fillMaxWidth().padding(top = 14.dp, bottom = 12.dp)) {
        Text("RECEIPT", Modifier.weight(1f), fontSize = 12.sp, fontFamily = Mono, color = Ink)
        Text("TIME", Modifier.weight(1.1f), fontSize = 12.sp, fontFamily = Mono, color = Ink)
        Text("AMOUNT", Modifier.weight(1.65f), fontSize = 12.sp, fontFamily = Mono, color = Ink, textAlign = TextAlign.End)
    }
    HorizontalDivider(color = SalesRule)
}

@Composable
private fun SaleRow(receipt: Receipt, zone: String, modifier: Modifier, open: () -> Unit) {
    val number = "#" + receipt.number.toString().padStart(3, '0')
    val amount = money(receipt.total)
    Column(
        modifier.testTag("receipt-${receipt.number}")
            .clickable(role = Role.Button, onClickLabel = "Open receipt $number", onClick = open)
            .padding(horizontal = 14.dp),
    ) {
        Row(
            Modifier.fillMaxWidth().heightIn(min = 60.dp).padding(vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(number, Modifier.weight(1f), fontFamily = Mono, fontWeight = FontWeight.Bold, fontSize = 15.sp, color = Green)
            Text(timeLabel(receipt, zone), Modifier.weight(1.1f), fontFamily = Mono, fontSize = 13.sp, color = Ink)
            Row(Modifier.weight(1.65f), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    amount, Modifier.weight(1f), fontFamily = Mono, fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.End, fontSize = if (amount.length > 8) 13.sp else 16.sp, color = Ink,
                )
                LedgerArrow()
            }
        }
        HorizontalDivider(color = SalesRule)
    }
}
