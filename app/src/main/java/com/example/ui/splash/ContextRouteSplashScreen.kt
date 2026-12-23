package com.example.ui.splash

import android.app.Activity
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import com.example.R
import kotlinx.coroutines.launch

@Composable
fun ContextRouteSplashScreen(
    onSplashFinished: () -> Unit,
    modifier: Modifier = Modifier
) {
    val view = LocalView.current
    val context = LocalContext.current

    DisposableEffect(view) {
        val window = (context as? Activity)?.window
        if (window != null) {
            val controller = WindowCompat.getInsetsController(window, view)
            val previousLightStatusBars = controller.isAppearanceLightStatusBars
            controller.isAppearanceLightStatusBars = false
            onDispose { controller.isAppearanceLightStatusBars = previousLightStatusBars }
        } else {
            onDispose { }
        }
    }

    val logoAlpha = remember { Animatable(0f) }
    val logoScale = remember { Animatable(0.92f) }
    val progress = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        launch {
            logoAlpha.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 600, easing = FastOutSlowInEasing)
            )
        }
        launch {
            logoScale.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 600, easing = FastOutSlowInEasing)
            )
        }

        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 1400, easing = FastOutSlowInEasing)
        )

        onSplashFinished()
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFF101C32), Color(0xFF092C64), Color(0xFF005BDB)))),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFF9CCAFF).copy(alpha = 0.17f), Color.Transparent),
                    center = Offset(w * 0.55f, h * 0.34f),
                    radius = size.minDimension
                ),
                radius = size.minDimension,
                center = Offset(w * 0.55f, h * 0.34f)
            )
            // Original vector landscape; scalable without external image downloads.
            drawPath(
                path = Path().apply {
                    moveTo(0f, h * 0.80f)
                    lineTo(w * 0.20f, h * 0.67f)
                    lineTo(w * 0.43f, h * 0.76f)
                    lineTo(w * 0.74f, h * 0.64f)
                    lineTo(w, h * 0.77f)
                    lineTo(w, h)
                    lineTo(0f, h)
                    close()
                },
                color = Color(0xFF1558AA)
            )
            drawPath(
                path = Path().apply {
                    moveTo(0f, h * 0.86f)
                    quadraticBezierTo(w * 0.27f, h * 0.73f, w * 0.52f, h * 0.83f)
                    quadraticBezierTo(w * 0.76f, h * 0.94f, w, h * 0.77f)
                    lineTo(w, h)
                    lineTo(0f, h)
                    close()
                },
                color = Color(0xFF092C64)
            )
            drawPath(
                path = Path().apply {
                    moveTo(w * 0.16f, h)
                    cubicTo(w * 0.28f, h * 0.90f, w * 0.77f, h * 0.87f, w * 0.56f, h * 0.79f)
                    cubicTo(w * 0.91f, h * 0.87f, w * 0.57f, h * 0.94f, w * 0.79f, h)
                    close()
                },
                color = Color(0xFF101C32)
            )
            drawPath(
                path = Path().apply {
                    moveTo(w * 0.48f, h)
                    cubicTo(w * 0.42f, h * 0.94f, w * 0.84f, h * 0.87f, w * 0.56f, h * 0.79f)
                },
                color = Color(0xFF9CCAFF).copy(alpha = 0.8f),
                style = androidx.compose.ui.graphics.drawscope.Stroke(width = 2.dp.toPx())
            )
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier
                .alpha(logoAlpha.value)
                .scale(logoScale.value)
        ) {
            Image(
                painter = painterResource(id = R.drawable.ic_contextroute_logo),
                contentDescription = "ContextRoute AI Logo",
                modifier = Modifier.size(180.dp),
                contentScale = ContentScale.Fit
            )

            Spacer(modifier = Modifier.height(20.dp))

            Text(
                text = buildAnnotatedString {
                    withStyle(
                        SpanStyle(
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = (-0.5).sp
                        )
                    ) {
                        append("ContextRoute ")
                    }
                    withStyle(
                        SpanStyle(
                            color = Color(0xFF9CCAFF),
                            fontWeight = FontWeight.Bold
                        )
                    ) {
                        append("AI")
                    }
                },
                fontSize = 32.sp,
                style = MaterialTheme.typography.headlineLarge
            )

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = "Context-Aware Intelligent Navigation",
                style = MaterialTheme.typography.bodyMedium,
                color = Color(0xFFEAF3FF),
                fontSize = 15.sp,
                fontWeight = FontWeight.Normal
            )
        }

        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 72.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .width(220.dp)
                    .height(8.dp)
                    .clip(CircleShape)
                    .border(BorderStroke(1.dp, Color(0xFF9CCAFF).copy(alpha = 0.45f)), CircleShape)
                    .background(Color(0xFF174B91))
            ) {
                LinearProgressIndicator(
                    progress = { progress.value },
                    modifier = Modifier.fillMaxSize(),
                    color = Color(0xFF9CCAFF),
                    trackColor = Color.Transparent
                )
            }
        }

        Text(
            text = "Made by Team ATS",
            style = MaterialTheme.typography.labelSmall,
            color = Color(0xFFEAF3FF),
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 16.dp)
        )
    }
}
