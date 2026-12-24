package com.example.ui.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

val PremiumNavy = Color(0xFF092C64)
val PremiumBlue = Color(0xFF126AD3)
val PremiumPage = Color(0xFFF5F8FC)

fun Modifier.premiumHeader(): Modifier = background(
    Brush.horizontalGradient(listOf(PremiumNavy, Color(0xFF10458E), PremiumNavy))
)

fun Modifier.premiumHero(fadeTo: Color = PremiumPage): Modifier = drawWithCache {
    val h = size.height
    val w = size.width
    val base = Brush.verticalGradient(
        0f to PremiumNavy, 0.30f to Color(0xFF10458E),
        0.63f to Color(0xFF126AD3), 0.78f to Color(0xFF4295ED),
        1f to fadeTo, startY = 0f, endY = h
    )
    val wave = Path().apply {
        moveTo(0f, h * 0.61f)
        cubicTo(w * 0.35f, h * 0.90f, w * 0.74f, h * 0.26f, w, h * 0.13f)
        lineTo(w, h * 0.80f)
        cubicTo(w * 0.62f, h * 0.83f, w * 0.36f, h * 0.92f, 0f, h * 0.76f)
        close()
    }
    onDrawBehind {
        drawRect(base)
        drawPath(wave, Brush.verticalGradient(
            listOf(Color(0x00188FFF), Color(0x263FA5FF), Color(0x003FA5FF)),
            startY = 0f, endY = h))
    }
}

@Composable
fun MapHeaderFeather(modifier: Modifier = Modifier, height: Dp = 60.dp,
    top: Color = PremiumBlue) {
    Box(modifier.fillMaxWidth().height(height).background(
        Brush.verticalGradient(0f to top, 0.32f to top.copy(alpha = 0.58f),
            0.70f to top.copy(alpha = 0.12f), 1f to Color.Transparent)))
}
