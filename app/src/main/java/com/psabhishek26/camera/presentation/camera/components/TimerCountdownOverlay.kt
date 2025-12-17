package com.psabhishek26.camera.presentation.camera.components

import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.psabhishek26.camera.ui.theme.LiquidGlassTint

@Composable
fun TimerCountdownOverlay(countdown: Int) {
    val glow by rememberInfiniteTransition(label = "glow").animateFloat(
        initialValue = 0.4f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(800, easing = EaseInOutQuad),
            repeatMode = RepeatMode.Reverse
        ),
        label = "glow"
    )

    Box(
        modifier = Modifier.size(160.dp),
        contentAlignment = Alignment.Center
    ) {
        repeat(3) { index ->
            Box(
                modifier = Modifier
                    .size(160.dp - (index * 20).dp)
                    .background(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                LiquidGlassTint.copy(alpha = glow * 0.3f / (index + 1)),
                                Color.Transparent
                            )
                        ),
                        shape = CircleShape
                    )
            )
        }

        Text(
            text = countdown.toString(),
            fontSize = 96.sp,
            fontWeight = FontWeight.Black,
            color = Color.White,
            style = MaterialTheme.typography.displayLarge.copy(
                shadow = androidx.compose.ui.graphics.Shadow(
                    color = LiquidGlassTint.copy(alpha = glow),
                    offset = androidx.compose.ui.geometry.Offset(0f, 0f),
                    blurRadius = 40f
                )
            )
        )
    }
}