package com.sukilo.pos

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

private val ShortDay = DateTimeFormatter.ofPattern("EEE, MMM d", Locale.ENGLISH)
private val BarColors = listOf(Color(0xff76dccb), Color(0xffffa3bf), Color(0xffbfb1f8), Color(0xffffcd86))

@Composable
fun OverviewScreen(register: Register, actions: Actions) {
    val day = currentBusinessDay(register.zone)
    val sales = remember(day, register.receipts) { DailySales(register.receipts, day) }
    val draft = register.draft
    val pending = draft.taps.isNotEmpty()
    val resume = draft.lines.isNotEmpty() || pending
    val start = { actions.go(Page.SELL) }
    Column(Modifier.fillMaxSize().background(Cream)) {
        MarketHeader("Overview")
        LazyColumn(
            Modifier.weight(1f).fillMaxWidth().testTag("overviewList"),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item { OverviewSummary(day, sales) }
            item {
                if (sales.receipts.isEmpty()) {
                    EmptyLedger("No sales yet", "Your first paid order will appear here.")
                } else {
                    ProductBreakdown(sales)
                }
            }
            if (resume) {
                item {
                    val count = draft.lines.size
                    val status = when {
                        count == 0 -> "Selection pending"
                        count == 1 -> "1 item · Not paid"
                        else -> "$count items · Not paid"
                    }
                    OverviewLink("Order in progress", status, draft.total, true, start)
                }
            } else sales.receipts.firstOrNull()?.let { receipt ->
                item {
                    val number = receipt.number.toString().padStart(3, '0')
                    OverviewLink("Latest receipt", "#$number · " + timeLabel(receipt, register.zone), receipt.total, false) {
                        actions.openReceipt(receipt.number)
                    }
                }
            }
        }
        ActionButton(
            if (resume) "Back to order" else "Start selling", start,
            Modifier.padding(horizontal = 16.dp, vertical = 10.dp).fillMaxWidth(),
        )
    }
}

@Composable
private fun OverviewSummary(day: LocalDate, sales: DailySales) {
    val value = money(sales.total)
    val average = sales.average?.let(::money) ?: "–"
    BoxWithConstraints(Modifier.fillMaxWidth().panel(Peach)) {
        val available = maxWidth.value / LocalDensity.current.fontScale
        val drawArt = available >= 245 && value.length <= 9
        Column {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                        CalendarGlyph()
                        Text(day.format(ShortDay), color = Ink, fontSize = 15.sp)
                    }
                    val size = when {
                        value.length <= 5 -> 46
                        value.length <= 8 -> 32
                        value.length <= 11 -> 26
                        else -> 20
                    }
                    Text(value, Modifier.testTag("overviewTotal"), color = Ink,
                        fontWeight = FontWeight.Bold, fontSize = size.sp, lineHeight = (size + 4).sp,
                        letterSpacing = (-1).sp)
                    LedgerLabel("SALES SO FAR")
                }
                if (drawArt) ReceiptArt()
            }
            DashedRule()
            val cream = Color(0xfffffaf2)
            if (available < 238 || average.length > 10) {
                Column(Modifier.fillMaxWidth().background(cream)) {
                    LedgerMetric("RECEIPTS", sales.receipts.size.toString(), "overviewCount")
                    DashedRule()
                    LedgerMetric("AVERAGE SALE", average, "overviewAverage")
                }
            } else {
                Row(Modifier.fillMaxWidth().background(cream).height(IntrinsicSize.Min)) {
                    LedgerMetric("RECEIPTS", sales.receipts.size.toString(), "overviewCount", Modifier.weight(.44f))
                    LedgerVerticalRule()
                    LedgerMetric("AVERAGE SALE", average, "overviewAverage", Modifier.weight(.56f))
                }
            }
        }
    }
}

@Composable
private fun ProductBreakdown(sales: DailySales) {
    Column(Modifier.fillMaxWidth().panel()) {
        Row(
            Modifier.fillMaxWidth().background(Lilac).padding(15.dp, 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("Sales by product", Modifier.weight(1f), fontSize = 17.sp, color = Ink)
            LedgerLabel("PHP")
        }
        HorizontalDivider(color = Outline)
        Column(Modifier.padding(15.dp, 12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            sales.byProduct.forEachIndexed { index, (name, amount) ->
                Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(name, Modifier.weight(1f), color = Ink, fontSize = 15.sp, lineHeight = 20.sp)
                        Text(money(amount), color = Ink, fontSize = 16.sp, lineHeight = 20.sp,
                            modifier = Modifier.widthIn(max = 148.dp))
                    }
                    val shape = RoundedCornerShape(8.dp)
                    Box(Modifier.fillMaxWidth().height(9.dp).clip(shape).background(Color(0xffeeefeb))) {
                        Box(Modifier.fillMaxWidth(amount.toFloat() / sales.total).fillMaxHeight()
                            .background(BarColors[index % BarColors.size], shape))
                    }
                }
            }
        }
    }
}

@Composable
private fun OverviewLink(title: String, detail: String, amount: Long, draft: Boolean, open: () -> Unit) {
    BoxWithConstraints(
        Modifier.fillMaxWidth().panel().testTag(if (draft) "draftOrder" else "latestReceipt")
            .clickable(role = Role.Button, onClick = open).padding(14.dp, 12.dp),
    ) {
        val value = money(amount)
        val compact = maxWidth.value / LocalDensity.current.fontScale < 267 || value.length > 8
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Box(Modifier.size(34.dp).panel(Aqua, 9.dp, raised = false), contentAlignment = Alignment.Center) {
                LedgerGlyph(draft)
            }
            Column(Modifier.weight(1f)) {
                Text(title, color = Ink, fontSize = 16.sp)
                Text(detail, color = Ink.copy(alpha = .75f), fontSize = 13.sp)
                if (compact) Text(value, color = Ink, fontSize = 17.sp)
            }
            if (!compact) Text(value, color = Ink, fontSize = 18.sp)
            LedgerArrow()
        }
    }
}

@Composable
private fun ReceiptArt() {
    Canvas(Modifier.size(96.dp)) {
        val edge = Stroke(2.1f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        fun path(shape: Path, fill: Color) {
            drawPath(shape, fill)
            drawPath(shape, Ink, style = edge)
        }
        fun mark(x: Int, y: Int, u: Int, v: Int, stroke: Float = 2.1f) =
            drawLine(Ink, Offset(x.toFloat(), y.toFloat()), Offset(u.toFloat(), v.toFloat()), stroke, StrokeCap.Round)
        scale(size.width / 110f, pivot = Offset.Zero) {
            rotate(12f, Offset(53f, 52f)) {
                val slip = Path().apply {
                    moveTo(22f, 15f)
                    lineTo(76f, 15f)
                    lineTo(76f, 88f)
                    repeat(4) {
                        lineTo(69f - it * 13.5f, 83f)
                        lineTo(62.5f - it * 13.5f, 88f)
                    }
                    close()
                }
                translate(4f, 5f) { path(slip, Ink) }
                path(slip, Color.White)
                for (y in listOf(31, 41, 52)) {
                    for (x in 33..63 step 6) {
                        if (y == 52 || x < 45 || x >= 57) mark(x, y, x + 3, y)
                    }
                }
                drawRect(Color(0xffff8ab3), Offset(32f, 63f), Size(22f, 9f))
                drawRect(Ink, Offset(32f, 63f), Size(22f, 9f), style = edge)
            }
            drawCircle(Ink, 22f, Offset(75f, 72f))
            drawCircle(Aqua, 21f, Offset(73f, 69f))
            drawCircle(Ink, 21f, Offset(73f, 69f), style = edge)
            mark(64, 69, 70, 75, 3.5f)
            mark(70, 75, 82, 62, 3.5f)
            path(Path().apply {
                moveTo(13f, 3f)
                quadraticTo(14f, 12f, 22f, 14f)
                quadraticTo(14f, 15f, 13f, 24f)
                quadraticTo(11f, 15f, 3f, 14f)
                quadraticTo(11f, 12f, 13f, 3f)
                close()
            }, Pink)
            mark(92, 36, 98, 30)
            mark(95, 44, 105, 43)
        }
    }
}
