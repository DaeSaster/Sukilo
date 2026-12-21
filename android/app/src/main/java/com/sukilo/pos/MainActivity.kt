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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
    BackHandler(enabled = destination.page != Page.PRODUCTS) { model.back() }
    FileControls(model)
    Scaffold(
        modifier = Modifier.fillMaxSize().background(Cream).safeDrawingPadding(),
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = { SnackbarHost(messages) },
        containerColor = Cream,
        bottomBar = {
            if (register != null && !WindowInsets.isImeVisible) {
                Navigation(destination.page, register.draft.lines.size, model::go)
            }
        },
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.TopCenter) {
            if (register != null) key(model.restoreVersion) {
                val holder = rememberSaveableStateHolder()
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
                        ReceiptScreen(register, saved, model, model.busy)
                    } else holder.SaveableStateProvider(pageKey) {
                        when (screen.page) {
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
        AlertDialog(onDismissRequest = {}, title = { Text("Unable to save") }, text = { Text(reason) },
            confirmButton = { TextButton(onClick = model::retry) { Text("Retry") } })
    }
    model.restorePreview?.data?.let { incoming ->
        val cancel = { model.confirmRestore(false) }
        AlertDialog(
            onDismissRequest = cancel,
            title = { Text("Replace this register?") },
            text = {
                Text("This backup contains ${incoming.products.size} products, ${incoming.receipts.size} receipts " +
                    "and ${incoming.draft.lines.size} draft items.\n\n" +
                    "It will replace all products, the current order and ${model.state?.receipts?.size} saved receipts. " +
                    "Back up the current register first if you need to keep it.",
                    Modifier.verticalScroll(rememberScrollState()))
            },
            confirmButton = { TextButton(onClick = { model.confirmRestore(true) }) { Text("Replace all") } },
            dismissButton = { TextButton(onClick = cancel) { Text("Cancel") } },
        )
    }
}

@Composable
private fun Navigation(active: Page, count: Int, open: (Page) -> Unit) {
    Column(Modifier.background(Paper)) {
        HorizontalDivider(color = Color(0xffd9cfbc))
        Row(Modifier.fillMaxWidth().selectableGroup().padding(vertical = 5.dp)) {
            Page.entries.forEach { page ->
                val selected = page == active
                val color by animateColorAsState(if (selected) Green else Ink, tween(150), label = "Tab")
                val fill by animateColorAsState(if (selected) Blush else Color.Transparent, tween(170), label = "Tab fill")
                Column(Modifier.weight(1f).heightIn(min = 58.dp)
                    .selectable(selected, role = Role.Tab, onClick = { open(page) }),
                    horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                    Box(Modifier.clip(RoundedCornerShape(20.dp)).background(fill).padding(15.dp, 4.dp)) {
                        PageIcon(page, color)
                        if (count > 0 && page == Page.SELL) {
                            Badge(Modifier.align(Alignment.TopEnd).offset(x = 13.dp, y = (-3).dp),
                                containerColor = Green, contentColor = Paper) { Text(count.toString()) }
                        }
                    }
                    Text(page.name.lowercase().replaceFirstChar { it.uppercase() }, color = color, maxLines = 1,
                        fontWeight = FontWeight.Bold, fontSize = 12.sp, lineHeight = 17.sp)
                }
            }
        }
    }
}

@Composable
private fun PageIcon(page: Page, color: Color) {
    Canvas(Modifier.size(23.dp)) {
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
            Page.RECEIPT -> {
                drawRoundRect(color, Offset(5*u, 2*u), Size(14*u, 20*u), CornerRadius(1.5f*u), style = stroke)
                for (y in listOf(7, 11, 16)) line(8, y, if (y == 16) 13 else 16, y)
            }
            Page.SALES -> {
                line(3, 20, 21, 20)
                line(6, 16, 6, 11)
                line(12, 16, 12, 4)
                line(18, 16, 18, 8)
            }
        }
    }
}
