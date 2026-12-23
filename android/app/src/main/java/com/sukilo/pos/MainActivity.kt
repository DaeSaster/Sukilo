package com.sukilo.pos

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.*
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.LocalDate

class MainActivity : ComponentActivity() {
    private val model: RegisterModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val bars = SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.BLACK)
        enableEdgeToEdge(statusBarStyle = bars, navigationBarStyle = bars)
        setContent { MarketTheme { RegisterApp(model) } }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RegisterApp(model: RegisterModel) {
    val register = model.state
    val destination = model.destination
    val messages = remember { SnackbarHostState() }
    val focus = LocalFocusManager.current
    LaunchedEffect(model) {
        for (message in model.messages) messages.showSnackbar(message, duration = SnackbarDuration.Short)
    }
    LaunchedEffect(destination) { focus.clearFocus() }
    BackHandler(enabled = destination.page != Page.OVERVIEW) { model.back() }
    FileControls(model)
    Scaffold(
        modifier = Modifier.fillMaxSize().background(Cream).safeDrawingPadding(),
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = {
            SnackbarHost(messages) { data ->
                val text = data.visuals.message
                val success = text == "Backup saved." || text == "Backup restored." || text == "Order discarded."
                Text(
                    text,
                    Modifier.padding(16.dp).fillMaxWidth().panel(if (success) Mint else Rose).padding(15.dp),
                    color = if (success) Leaf else Berry,
                )
            }
        },
        containerColor = Cream,
        bottomBar = {
            if (register != null && !WindowInsets.isImeVisible) {
                Navigation(destination.tab, model::go)
            }
        },
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.TopCenter) {
            if (register != null) key(model.restoreVersion) {
                val holder = rememberSaveableStateHolder()
                LaunchedEffect(destination) {
                    // A newly paid or latest receipt belongs to the current day. Only a
                    // receipt opened from history should return to a pinned past date.
                    if (destination.receipt != null && destination.origin != Page.SALES) {
                        holder.removeState(Page.SALES.name)
                    }
                }
                AnimatedContent(
                    targetState = destination,
                    modifier = Modifier.widthIn(max = 620.dp).fillMaxSize(),
                    transitionSpec = {
                        val sign = if (targetState.page.ordinal >= initialState.page.ordinal) 1 else -1
                        (slideInHorizontally(tween(230)) { it / 7 * sign } + fadeIn(tween(180, 45)))
                            .togetherWith(slideOutHorizontally(tween(180)) { -it / 9 * sign } + fadeOut(tween(135)))
                            .using(SizeTransform(clip = true) { _, _ -> tween(180) })
                    },
                    label = "Register page",
                ) { screen ->
                    val saved = screen.receipt?.let { number -> register.receipts.find { it.number == number } }
                    val pageKey = screen.page.name + (screen.receipt ?: "")
                    // Retain only the frequently revisited lists, not one scroll state per receipt.
                    if (screen.page == Page.RECEIPT) {
                        ReceiptScreen(register, saved, model, model.busy,
                            justPaid = screen.receipt != null && screen.origin == null)
                    } else holder.SaveableStateProvider(pageKey) {
                        when (screen.page) {
                            Page.OVERVIEW -> OverviewScreen(register, model)
                            Page.PRODUCTS -> ProductsScreen(register, model)
                            Page.SELL -> SellScreen(register, model)
                            Page.SALES -> SalesScreen(register, model)
                            else -> Unit
                        }
                    }
                }
            }
            if (model.busy) LinearProgressIndicator(Modifier.fillMaxWidth())
        }
    }
}

@Composable
private fun FileControls(model: RegisterModel) {
    val save = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) {
        model.handleFile(it, true)
    }
    val open = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) {
        model.handleFile(it, false)
    }
    LaunchedEffect(model.picker) {
        val requested = model.picker ?: return@LaunchedEffect
        model.picker = null
        if (requested == Picker.EXPORT) save.launch("Sukilo-${LocalDate.now()}.json")
        else open.launch(arrayOf("application/json", "text/plain", "application/octet-stream"))
    }
    model.failure?.let { reason ->
        EditorDialog("Unable to save", "Retry", {}, model::retry, cancel = null, danger = true) {
            Text(reason)
        }
    }
    model.restorePreview?.data?.let { incoming ->
        EditorDialog(
            "Replace this register?", "Replace all", { model.confirmRestore(false) },
            { model.confirmRestore(true) }, danger = true,
        ) {
            Text("The selected backup contains")
            Text(
                "${incoming.products.size} products · ${incoming.receipts.size} receipts\n" +
                    "${incoming.draft.lines.size} draft items",
                Modifier.fillMaxWidth().panel(Ice, 10.dp, raised = false).padding(12.dp),
            )
            Text("Restoring it replaces all products, the current order and " +
                "${model.state?.receipts?.size} saved receipts. Back up your current register first.")
        }
    }
}

private val tabs = listOf(Page.OVERVIEW, Page.PRODUCTS, Page.SELL, Page.SALES)

@Composable
private fun Navigation(active: Page, open: (Page) -> Unit) {
    Box(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp), contentAlignment = Alignment.Center) {
        Row(Modifier.widthIn(max = 588.dp).fillMaxWidth().panel().padding(5.dp).selectableGroup()) {
            tabs.forEach { page ->
                val selected = page == active
                val fill by animateColorAsState(if (selected) Blush else Paper, tween(160), label = "Tab fill")
                val edge by animateColorAsState(if (selected) Outline else Paper, tween(160), label = "Tab edge")
                val shape = RoundedCornerShape(9.dp)
                Column(
                    Modifier.weight(1f).heightIn(min = 52.dp).background(fill, shape).border(1.dp, edge, shape)
                        .selectable(selected, role = Role.Tab, onClick = { open(page) }),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    PageIcon(page, Ink)
                    Text(
                        page.name.lowercase().replaceFirstChar { it.uppercase() },
                        Modifier.padding(horizontal = 4.dp), color = Ink, maxLines = 1,
                        fontWeight = FontWeight.Bold, lineHeight = 17.sp,
                        autoSize = TextAutoSize.StepBased(minFontSize = 8.sp, maxFontSize = 12.sp),
                    )
                }
            }
        }
    }
}

@Composable
private fun PageIcon(page: Page, color: Color) {
    Canvas(Modifier.size(20.dp)) {
        val u = size.width / 24f
        val stroke = Stroke(1.8f * u, cap = StrokeCap.Round, join = StrokeJoin.Round)
        fun line(x: Int, y: Int, a: Int, b: Int) =
            drawLine(color, Offset(x * u, y * u), Offset(a * u, b * u), stroke.width, StrokeCap.Round)
        when (page) {
            Page.PRODUCTS -> for (x in listOf(3, 14)) for (y in listOf(3, 14)) {
                drawRoundRect(color, Offset(x*u, y*u), Size(7*u, 7*u), CornerRadius(1.5f*u), style = stroke)
            }
            Page.SELL -> {
                drawRoundRect(color, Offset(3*u, 7*u), Size(18*u, 14*u), CornerRadius(3*u), style = stroke)
                drawArc(color, 180f, 180f, false, Offset(8*u, 2*u), Size(8*u, 10*u), style = stroke)
                line(9, 14, 15, 14)
                line(12, 11, 12, 17)
            }
            Page.OVERVIEW -> {
                line(3, 10, 12, 3)
                line(12, 3, 21, 10)
                line(3, 10, 3, 20)
                line(3, 20, 9, 20)
                line(9, 20, 9, 14)
                line(9, 14, 15, 14)
                line(15, 14, 15, 20)
                line(15, 20, 21, 20)
                line(21, 20, 21, 10)
            }
            Page.RECEIPT -> error("Receipt is a detail screen")
            Page.SALES -> {
                line(3, 20, 21, 20)
                line(6, 16, 6, 11)
                line(12, 16, 12, 4)
                line(18, 16, 18, 8)
            }
        }
    }
}
