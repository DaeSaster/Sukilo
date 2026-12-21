package com.sukilo.pos

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.*
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.*
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

val Paper = Color.White
val Cream = Color(0xfffffefc)
val Ink = Color(0xff182324)
val Outline = Color(0xff232b2a)
val Muted = Color(0xff595e5e)
val Pink = Color(0xfffc5990)
val Blush = Color(0xffffe1eb)
val Peach = Color(0xffffe8c9)
val Ice = Color(0xffe3f2ff)
val Ocean = Color(0xff193f61)
val Mint = Color(0xffd2f6e4)
val Leaf = Color(0xff104b39)
val Green = Leaf
val Rose = Color(0xffffe1e5)
val Berry = Color(0xff88283d)
val Aqua = Color(0xffa1f0e3)
val Lilac = Color(0xffefedff)
val Sky = Color(0xffcbf1ff)
val Mono = FontFamily(Font(R.font.dm_mono))
val Display = FontFamily(Font(R.font.archivo_black))
private val Sans = FontFamily(Font(R.font.dm_sans, FontWeight.Bold))

private val palette = lightColorScheme(
    primary = Green, onPrimary = Paper, primaryContainer = Blush, onPrimaryContainer = Ink,
    secondary = Green, secondaryContainer = Blush, onSecondaryContainer = Ink,
    surface = Paper, background = Cream, onBackground = Ink, onSurface = Ink,
    surfaceContainerHigh = Paper, surfaceContainer = Cream, surfaceVariant = Cream,
    surfaceTint = Color.Transparent, outline = Outline, onSurfaceVariant = Ink,
    error = Berry, errorContainer = Rose, onErrorContainer = Berry,
)

/** Draw the offset edge outside the face so a clipped child never covers it. */
fun Modifier.panel(fill: Color = Paper, radius: Dp = 14.dp, raised: Boolean = true): Modifier {
    val shape = RoundedCornerShape(radius)
    return drawBehind {
        if (raised) {
            val edge = Offset(2.dp.toPx(), 2.dp.toPx())
            val corner = CornerRadius(radius.toPx())
            drawRoundRect(Peach, edge, size, corner)
            drawRoundRect(Outline, edge, size, corner, style = Stroke(1.dp.toPx()))
        }
    }.border(1.2.dp, Outline, shape).background(fill, shape).clip(shape)
}

@Composable
fun MarketTheme(content: @Composable () -> Unit) {
    val defaults = Typography()
    val type = remember {
        Typography(
            bodyLarge = defaults.bodyLarge.copy(fontFamily = Sans),
            bodyMedium = defaults.bodyMedium.copy(fontFamily = Sans),
            bodySmall = defaults.bodySmall.copy(fontFamily = Sans),
            titleMedium = defaults.titleMedium.copy(fontFamily = Sans),
            labelLarge = defaults.labelLarge.copy(fontFamily = Sans),
        )
    }
    MaterialTheme(colorScheme = palette, typography = type, content = content)
}

@Composable
fun MarketHeader(title: String, compact: Boolean = false) {
    Box(Modifier.fillMaxWidth().heightIn(min = 52.dp).background(Cream)) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = if (compact) 7.dp else 10.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Image(painterResource(R.drawable.wordmark), "Sukilo",
                Modifier.width(118.dp).aspectRatio(300f / 90f))
            Spacer(Modifier.width(6.dp))
            Text(title.uppercase(), fontFamily = Mono, color = Ink, fontSize = 13.sp,
                letterSpacing = 1.2.sp, textAlign = TextAlign.End)
        }
    }
}

@Composable
fun ActionButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    color: Color = Sky,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) .975f else 1f, tween(95), label = "Press")
    val fill by animateColorAsState(if (enabled) color else Color(0xfff1f2f2), tween(150), label = "Action")
    val content = when {
        !enabled -> Muted
        color == Green -> Paper
        color == Rose -> Berry
        else -> Ink
    }
    Box(
        modifier.graphicsLayer { scaleX = scale; scaleY = scale }
            .heightIn(min = 50.dp).panel(fill, 11.dp, raised = enabled && color != Paper)
            .clickable(interactionSource = interaction, indication = ripple(), enabled = enabled,
                role = Role.Button, onClick = onClick).padding(8.dp, 9.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, color = content, fontSize = 16.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
    }
}
