package com.sukilo.pos

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ConfirmAction(
    title: String,
    label: String,
    amount: String,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Column(
            Modifier.imePadding().padding(20.dp).widthIn(max = 420.dp).fillMaxWidth()
                .panel(radius = 16.dp).verticalScroll(rememberScrollState()),
        ) {
            Row(
                Modifier.fillMaxWidth().background(Rose).heightIn(min = 62.dp)
                    .padding(start = 18.dp, end = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    title, Modifier.weight(1f).padding(vertical = 10.dp).semantics { heading() },
                    fontSize = 20.sp, fontWeight = FontWeight.Bold, color = Berry,
                )
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("confirmClose").semantics { contentDescription = "Close" },
                ) {
                    Text("×", fontSize = 24.sp, color = Berry)
                }
            }
            HorizontalDivider(color = Outline)
            FlowRow(
                Modifier.fillMaxWidth().padding(18.dp, 26.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalArrangement = Arrangement.spacedBy(6.dp),
                itemVerticalAlignment = Alignment.CenterVertically,
            ) {
                Text(label, Modifier.padding(end = 12.dp), fontWeight = FontWeight.Bold, color = Ink)
                Text(
                    amount, color = Ink,
                    fontSize = 24.sp, lineHeight = 32.sp, fontWeight = FontWeight.Bold,
                )
            }
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 18.dp).padding(bottom = 18.dp)
                    .height(IntrinsicSize.Min),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                ActionButton("No", onDismiss, Modifier.weight(1f).fillMaxHeight().testTag("confirmNo"), color = Paper)
                ActionButton("Yes", onConfirm, Modifier.weight(1f).fillMaxHeight().testTag("confirmYes"), color = Rose)
            }
        }
    }
}

@Composable
fun EditorDialog(
    title: String,
    confirm: String,
    dismiss: () -> Unit,
    accept: () -> Unit,
    enabled: Boolean = true,
    cancel: String? = "Cancel",
    danger: Boolean = false,
    content: @Composable ColumnScope.() -> Unit,
) {
    Dialog(
        onDismissRequest = dismiss,
        properties = DialogProperties(
            dismissOnBackPress = cancel != null,
            dismissOnClickOutside = cancel != null,
            usePlatformDefaultWidth = false,
        ),
    ) {
        Column(
            Modifier.imePadding().padding(20.dp).widthIn(max = 420.dp).fillMaxWidth()
                .panel(radius = 16.dp).verticalScroll(rememberScrollState()),
        ) {
            Row(
                Modifier.fillMaxWidth().background(if (danger) Rose else Lilac)
                    .heightIn(min = 60.dp).padding(start = 17.dp, end = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    title, Modifier.weight(1f).padding(vertical = 10.dp).semantics { heading() },
                    fontSize = 20.sp, fontWeight = FontWeight.Bold, color = if (danger) Berry else Ink,
                )
                if (danger) {
                    Canvas(Modifier.padding(horizontal = 12.dp).size(22.dp)) {
                        val u = size.width / 22
                        val stroke = 1.6.dp.toPx()
                        drawPath(Path().apply {
                            moveTo(11*u, 2*u)
                            lineTo(21*u, 20*u)
                            lineTo(u, 20*u)
                            close()
                        }, Berry, style = Stroke(stroke))
                        drawLine(Berry, Offset(11*u, 8*u), Offset(11*u, 13*u), stroke, StrokeCap.Round)
                        drawCircle(Berry, u, Offset(11*u, 16*u))
                    }
                } else if (cancel != null) {
                    IconButton(onClick = dismiss, modifier = Modifier.semantics { contentDescription = "Close" }) {
                        Text("×", fontSize = 24.sp, color = Ink)
                    }
                }
            }
            HorizontalDivider(color = Outline)
            Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                content()
                if (cancel == null || LocalDensity.current.fontScale > 1.2f) {
                    ActionButton(confirm, accept, Modifier.fillMaxWidth(), enabled, if (danger && cancel != null) Rose else Sky)
                    if (cancel != null) ActionButton(cancel, dismiss, Modifier.fillMaxWidth(), color = Paper)
                } else {
                    Row(
                        Modifier.fillMaxWidth().height(IntrinsicSize.Min),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        ActionButton(cancel, dismiss, Modifier.weight(1f).fillMaxHeight(), color = Paper)
                        ActionButton(confirm, accept, Modifier.weight(1.45f).fillMaxHeight(), enabled,
                            if (danger) Rose else Sky)
                    }
                }
            }
        }
    }
}

@Composable
internal fun EditorField(
    label: String,
    tag: String,
    value: String,
    onChange: (String) -> Unit,
    error: String? = null,
) {
    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Text(label, color = Ink, fontSize = 14.sp, lineHeight = 18.sp)
        OutlinedTextField(
            value = value, onValueChange = onChange,
            modifier = Modifier.fillMaxWidth().testTag(tag).semantics { contentDescription = label },
            shape = RoundedCornerShape(10.dp),
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
            singleLine = true, isError = error != null,
            colors = OutlinedTextFieldDefaults.colors(
                unfocusedBorderColor = Outline, focusedBorderColor = Ink,
                errorContainerColor = Rose.copy(alpha = .32f), errorBorderColor = Berry,
            ),
        )
        if (error != null) Text(error, color = Berry, fontSize = 13.sp, lineHeight = 18.sp)
    }
}

@Composable
internal fun DashedRule() {
    Canvas(Modifier.fillMaxWidth().height(1.dp)) {
        val dash = 3.dp.toPx()
        drawLine(Outline.copy(alpha = .53f), Offset.Zero, Offset(size.width, 0f), 1.dp.toPx(),
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(dash, 2.dp.toPx())))
    }
}
