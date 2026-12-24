package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow

@Composable
fun ContextRouteBrand(
    onBlue: Boolean,
    style: TextStyle,
    modifier: Modifier = Modifier
) {
    Text(
        buildAnnotatedString {
            withStyle(SpanStyle(color = if (onBlue) Color.White else MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.Bold)) { append("ContextRoute ") }
            withStyle(SpanStyle(color = if (onBlue) Color(0xFF76D3FF) else MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold)) { append("AI") }
        },
        modifier = modifier, style = style, maxLines = 1, overflow = TextOverflow.Ellipsis
    )
}
