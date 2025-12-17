package com.psabhishek26.camera.presentation.camera.components

import android.annotation.SuppressLint
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.camera.view.PreviewView
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.psabhishek26.camera.data.model.CameraAspectRatio

@SuppressLint("ConfigurationScreenWidthHeight")
@Composable
fun CameraPreview(
    aspectRatio: CameraAspectRatio,
    modifier: Modifier = Modifier,
    onPreviewViewCreated: (PreviewView) -> Unit,
    onZoomChange: (Float) -> Unit = {},
    isGridEnabled: Boolean = false
) {
    var scale by remember { mutableFloatStateOf(1f) }
    var lastScale by remember { mutableFloatStateOf(1f) }
    var isPinching by remember { mutableStateOf(false) }

    val configuration = LocalConfiguration.current
    val screenWidth = configuration.screenWidthDp.dp

    val previewModifier = remember(aspectRatio, screenWidth) {
        when (aspectRatio) {
            CameraAspectRatio.RATIO_1_1 -> Modifier
                .width(screenWidth)
                .height(screenWidth) // Square
            CameraAspectRatio.RATIO_4_3 -> Modifier
                .width(screenWidth)
                .height(screenWidth * 4f / 3f) // Standard Photo
            CameraAspectRatio.RATIO_16_9 -> Modifier
                .width(screenWidth)
                .height(screenWidth * 16f / 9f) // Standard Video
            CameraAspectRatio.RATIO_FULL -> Modifier
                .fillMaxSize() // Full Screen
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black)
            .padding(bottom = if (aspectRatio == CameraAspectRatio.RATIO_4_3) 60.dp else 0.dp),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = previewModifier
                .animateContentSize(
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioNoBouncy,
                        stiffness = Spring.StiffnessMediumLow
                    )
                )
                .clipToBounds()
        ) {
            AndroidView(
                factory = { ctx ->
                    PreviewView(ctx).apply {
                        scaleType = PreviewView.ScaleType.FILL_CENTER
                        implementationMode = PreviewView.ImplementationMode.COMPATIBLE

                        layoutParams = FrameLayout.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.MATCH_PARENT
                        )
                        onPreviewViewCreated(this)
                    }
                },
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(Unit) {
                        detectTransformGestures(
                            panZoomLock = true,
                            onGesture = { _, _, zoom, _ ->
                                if (zoom != 1f) {
                                    isPinching = true
                                    scale = (lastScale * zoom).coerceIn(1f, 10f)
                                    onZoomChange(scale)
                                }
                            }
                        )
                    }
                    .pointerInput(Unit) {
                        awaitPointerEventScope {
                            while (true) {
                                val event = awaitPointerEvent()
                                if (event.changes.isEmpty() || !event.changes.any { it.pressed }) {
                                    if (isPinching) {
                                        lastScale = scale
                                        isPinching = false
                                    }
                                }
                            }
                        }
                    }
            )

            // Grid Overlay
            if (isGridEnabled) {
                GridOverlay()
            }
        }
    }
}

@Composable
fun GridOverlay() {
    Column(modifier = Modifier.fillMaxSize()) {
        repeat(3) { row ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                repeat(3) { col ->
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .then(if (col < 2) Modifier.drawGridLine(isVertical = true) else Modifier)
                            .then(if (row < 2) Modifier.drawGridLine(isVertical = false) else Modifier)
                    )
                }
            }
        }
    }
}

private fun Modifier.drawGridLine(isVertical: Boolean) = this.drawWithContent {
    drawContent()
    val color = Color.White.copy(alpha = 0.5f)
    if (isVertical) {
        drawLine(
            color,
            Offset(size.width, 0f),
            Offset(size.width, size.height)
        )
    } else {
        drawLine(
            color,
            Offset(0f, size.height),
            Offset(size.width, size.height)
        )
    }
}