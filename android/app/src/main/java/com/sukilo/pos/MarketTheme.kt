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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.*
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

val Paper = Color(0xfffffaee)
val Ink = Color(0xff20221f)
val Green = Color(0xff094b37)
val Pink = Color(0xfffc5990)
val Blush = Color(0xffffdadc)
val Cream = Color(0xfff5eedc)
val Mono = FontFamily(Font(R.font.dm_mono))
val Display = FontFamily(Font(R.font.archivo_black))
private val Sans = FontFamily(Font(R.font.dm_sans, FontWeight.Bold))

private val palette = lightColorScheme(
    primary = Green, onPrimary = Paper, primaryContainer = Blush, onPrimaryContainer = Ink,
    secondary = Green, secondaryContainer = Blush, onSecondaryContainer = Ink,
    surface = Paper, background = Cream, onBackground = Ink, onSurface = Ink,
    surfaceContainerHigh = Paper, surfaceContainer = Cream, surfaceVariant = Cream,
    surfaceTint = Green, outline = Green, onSurfaceVariant = Ink,
)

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
    Box(Modifier.fillMaxWidth().heightIn(min = if (compact) 52.dp else 146.dp).background(Cream)) {
        if (!compact) Image(
            painterResource(R.drawable.market), null,
            Modifier.align(Alignment.BottomEnd).widthIn(max = 440.dp).fillMaxWidth().height(88.dp),
            contentScale = androidx.compose.ui.layout.ContentScale.FillBounds,
        )
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = if (compact) 7.dp else 13.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Image(painterResource(R.drawable.wordmark), "Sukilo",
                Modifier.width(if (compact) 112.dp else 166.dp).aspectRatio(300f / 90f))
            Spacer(Modifier.width(6.dp))
            Text(title.uppercase(), fontFamily = Mono, color = Green, fontSize = 13.sp,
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
    color: Color = Green,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) .975f else 1f, tween(95), label = "Press")
    val fill by animateColorAsState(if (enabled) color else Color(0xffe2dbca), tween(150), label = "Action")
    val content = if (!enabled) Color(0xff6d695f) else if (color == Green) Paper else Ink
    Box(
        modifier.graphicsLayer { scaleX = scale; scaleY = scale }
            .heightIn(min = 52.dp).clip(RoundedCornerShape(15.dp)).background(fill)
            .clickable(interactionSource = interaction, indication = ripple(), enabled = enabled,
                role = Role.Button, onClick = onClick).padding(12.dp, 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, color = content, fontSize = 17.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
    }
}
