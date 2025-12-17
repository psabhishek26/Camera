package com.psabhishek26.camera.presentation.camera.components

import android.annotation.SuppressLint
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.rememberAsyncImagePainter
import com.psabhishek26.camera.data.model.CameraCapabilities
import com.psabhishek26.camera.data.model.CaptureMode
import com.psabhishek26.camera.data.model.MediaItem
import com.psabhishek26.camera.ui.theme.LiquidGlassTint
import com.psabhishek26.camera.ui.theme.LiquidGlassWhite

@Composable
fun CameraBottomBar(
    captureMode: CaptureMode,
    isRecording: Boolean,
    isPaused: Boolean,
    recentMedia: List<MediaItem>,
    capabilities: CameraCapabilities,
    currentZoom: Float,
    onCaptureModeChange: (CaptureMode) -> Unit,
    onCaptureClick: () -> Unit,
    onFlipCamera: () -> Unit,
    onGalleryClick: () -> Unit,
    onZoomSelected: (Float) -> Unit,
    onPauseResumeClick: () -> Unit,
    onPhotoInVideoClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val transition = updateTransition(
        targetState = isRecording,
        label = "recording_transition"
    )

    // Animated spacing between elements
    val verticalSpacing by transition.animateDp(
        transitionSpec = {
            spring(
                dampingRatio = Spring.DampingRatioMediumBouncy,
                stiffness = Spring.StiffnessMedium
            )
        },
        label = "vertical_spacing"
    ) { recording ->
        if (recording) 16.dp else 20.dp
    }

    // Animated bottom padding
    val bottomPadding by transition.animateDp(
        transitionSpec = {
            spring(
                dampingRatio = Spring.DampingRatioMediumBouncy,
                stiffness = Spring.StiffnessMedium
            )
        },
        label = "bottom_padding"
    ) { recording ->
        if (recording) 28.dp else 20.dp
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(12.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 20.dp, bottom = bottomPadding),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(verticalSpacing)
        ) {
            // Lens Selector
            LensSelector(
                capabilities = capabilities,
                currentZoom = currentZoom,
                onZoomSelected = onZoomSelected,
                modifier = Modifier.padding(bottom = if (isRecording) 0.dp else 10.dp)
            )

            // Mode Selector
            AnimatedVisibility(
                visible = !isRecording,
                enter = fadeIn(
                    animationSpec = tween(400, easing = FastOutSlowInEasing)
                ) + slideInVertically(
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessMedium
                    ),
                    initialOffsetY = { it / 2 }
                ) + expandVertically(
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessMedium
                    )
                ),
                exit = fadeOut(
                    animationSpec = tween(300, easing = FastOutLinearInEasing)
                ) + slideOutVertically(
                    animationSpec = tween(300, easing = FastOutLinearInEasing),
                    targetOffsetY = { -it / 2 }
                ) + shrinkVertically(
                    animationSpec = tween(300, easing = FastOutLinearInEasing)
                )
            ) {
                ModeSelector(
                    currentMode = captureMode,
                    onModeSelected = onCaptureModeChange
                )
            }

            // Main controls
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Left button
                Crossfade(
                    targetState = isRecording,
                    animationSpec = tween(
                        durationMillis = 300,
                        easing = FastOutSlowInEasing
                    ),
                    label = "left_button"
                ) { recording ->
                    if (recording) {
                        PauseResumeButton(
                            isPaused = isPaused,
                            onClick = onPauseResumeClick
                        )
                    } else {
                        GalleryButton(
                            recentMedia = recentMedia,
                            onClick = onGalleryClick
                        )
                    }
                }

                // Capture button
                CaptureButton(
                    captureMode = captureMode,
                    isRecording = isRecording,
                    onClick = onCaptureClick
                )

                // Right button
                Crossfade(
                    targetState = isRecording,
                    animationSpec = tween(
                        durationMillis = 300,
                        easing = FastOutSlowInEasing
                    ),
                    label = "right_button"
                ) { recording ->
                    if (recording) {
                        PhotoInVideoButton(onClick = onPhotoInVideoClick)
                    } else {
                        FlipButton(onClick = onFlipCamera)
                    }
                }
            }
        }
    }
}

@Composable
fun PauseResumeButton(
    isPaused: Boolean,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(56.dp)
            .clip(CircleShape)
            .background(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.15f),
                        Color.White.copy(alpha = 0.05f)
                    )
                )
            )
            .border(1.dp, Color.White.copy(alpha = 0.2f), CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = if (isPaused) Icons.Filled.PlayArrow else Icons.Filled.Pause,
            contentDescription = if (isPaused) "Resume" else "Pause",
            tint = Color.White,
            modifier = Modifier.size(26.dp)
        )
    }
}

@Composable
fun PhotoInVideoButton(onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(56.dp)
            .clip(CircleShape)
            .background(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.15f),
                        Color.White.copy(alpha = 0.05f)
                    )
                )
            )
            .border(1.dp, Color.White.copy(alpha = 0.2f), CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        // Outer circle ring
        Box(
            modifier = Modifier
                .size(30.dp)
                .border(2.dp, Color.White, CircleShape)
        )
        // Inner white circle (mini shutter)
        Box(
            modifier = Modifier
                .size(22.dp)
                .clip(CircleShape)
                .background(Color.White)
        )
    }
}

@Composable
fun ModeSelector(
    currentMode: CaptureMode,
    onModeSelected: (CaptureMode) -> Unit
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .clip(RoundedCornerShape(20.dp))
            .background(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        LiquidGlassWhite.copy(alpha = 0.15f),
                        LiquidGlassTint.copy(alpha = 0.05f),
                        LiquidGlassWhite.copy(alpha = 0.10f)
                    )
                )
            )
            .border(
                width = 1.dp,
                brush = Brush.linearGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.5f),
                        Color.Transparent,
                        Color.White.copy(alpha = 0.2f)
                    ),
                    start = androidx.compose.ui.geometry.Offset(0f, 0f),
                    end = androidx.compose.ui.geometry.Offset(
                        Float.POSITIVE_INFINITY,
                        Float.POSITIVE_INFINITY
                    )
                ),
                shape = RoundedCornerShape(32.dp)
            )
            .padding(4.dp)
    ) {
        CaptureMode.entries.forEach { mode ->
            val isSelected = mode == currentMode

            val animatedColor by animateColorAsState(
                targetValue = if (isSelected) LiquidGlassTint else Color.Transparent,
                label = "color"
            )

            val textColor by animateColorAsState(
                targetValue = if (isSelected) Color.Black else Color.White.copy(alpha = 0.7f),
                label = "text_color"
            )

            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(50.dp))
                    .clickable { onModeSelected(mode) }
                    .background(animatedColor)
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                Text(
                    text = mode.name,
                    fontSize = 13.sp,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                    color = textColor,
                    letterSpacing = 0.5.sp
                )
            }
        }
    }
}

@Composable
fun CaptureButton(
    captureMode: CaptureMode,
    isRecording: Boolean,
    onClick: () -> Unit
) {
    val size by animateDpAsState(
        targetValue = if (isRecording) 70.dp else 80.dp,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "size"
    )

    Box(
        modifier = Modifier.size(90.dp),
        contentAlignment = Alignment.Center
    ) {
        // The Glass Ring
        Box(
            modifier = Modifier
                .size(90.dp)
                .border(
                    width = 2.dp,
                    brush = Brush.sweepGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.1f),
                            Color.White.copy(alpha = 0.8f),
                            Color.White.copy(alpha = 0.1f)
                        )
                    ),
                    shape = CircleShape
                )
        )

        // The "Liquid" Orb Button
        Surface(
            onClick = onClick,
            modifier = Modifier.size(size),
            shape = CircleShape,
            color = Color.Transparent,
            interactionSource = remember { MutableInteractionSource() }
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        brush = Brush.radialGradient(
                            colors = if (captureMode == CaptureMode.VIDEO || isRecording) {
                                listOf(Color(0xFFFF5252), Color(0xFFD32F2F)) // Red for Video
                            } else {
                                listOf(Color.White, Color(0xFFE0E0E0)) // White for Photo
                            },
                            center = androidx.compose.ui.geometry.Offset.Unspecified,
                            radius = 200f
                        )
                    )
                    .border(
                        width = 4.dp,
                        color = Color.Black.copy(alpha = 0.1f),
                        shape = CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                AnimatedVisibility(
                    visible = isRecording,
                    enter = fadeIn() + scaleIn(),
                    exit = fadeOut() + scaleOut()
                ) {
                    Box(
                        modifier = Modifier
                            .size(24.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(Color.White)
                    )
                }
            }
        }
    }
}

@Composable
fun GalleryButton(
    recentMedia: List<MediaItem>,
    onClick: () -> Unit
) {
    val latestMedia = recentMedia.firstOrNull()

    Box(
        modifier = Modifier
            .size(56.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(Color.Black.copy(alpha = 0.3f))
            .border(1.dp, Color.White.copy(alpha = 0.3f), RoundedCornerShape(18.dp))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        if (latestMedia != null) {
            Image(
                painter = rememberAsyncImagePainter(latestMedia.uri),
                contentDescription = "Gallery",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .alpha(0.9f)
            )
            if (latestMedia.isVideo) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.4f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.PlayArrow,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        } else {
            Icon(
                imageVector = Icons.Outlined.Image,
                contentDescription = null,
                tint = Color.White.copy(alpha = 0.8f),
                modifier = Modifier.size(26.dp)
            )
        }
    }
}

@Composable
fun FlipButton(onClick: () -> Unit) {
    var rotationState by remember { mutableFloatStateOf(0f) }
    val rotation by animateFloatAsState(
        targetValue = rotationState,
        animationSpec = spring(stiffness = Spring.StiffnessLow),
        label = "rotation"
    )

    Box(
        modifier = Modifier
            .size(56.dp)
            .clip(CircleShape)
            .background(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.15f),
                        Color.White.copy(alpha = 0.05f)
                    )
                )
            )
            .border(1.dp, Color.White.copy(alpha = 0.2f), CircleShape)
            .clickable {
                rotationState += 180f
                onClick()
            },
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.Filled.Cameraswitch,
            contentDescription = "Flip",
            tint = Color.White,
            modifier = Modifier
                .size(26.dp)
                .rotate(rotation)
        )
    }
}

@SuppressLint("DefaultLocale")
@Composable
fun LensSelector(
    capabilities: CameraCapabilities,
    currentZoom: Float,
    onZoomSelected: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val lenses = remember(capabilities) {
        buildList {
            capabilities.ultraWideZoom?.let { add(it) }
            add(1.0f)
            capabilities.telephotoZooms.forEach { add(it) }
        }.distinct().sorted()
    }

    if (lenses.size <= 1) return

    Row(
        modifier = modifier
            .clip(RoundedCornerShape(24.dp))
            .background(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        LiquidGlassWhite.copy(alpha = 0.15f),
                        LiquidGlassTint.copy(alpha = 0.05f),
                        LiquidGlassWhite.copy(alpha = 0.10f)
                    )
                )
            )
            .border(
                width = 1.dp,
                brush = Brush.linearGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.5f),
                        Color.Transparent,
                        Color.White.copy(alpha = 0.2f)
                    ),
                    start = androidx.compose.ui.geometry.Offset(0f, 0f),
                    end = androidx.compose.ui.geometry.Offset(
                        Float.POSITIVE_INFINITY,
                        Float.POSITIVE_INFINITY
                    )
                ),
                shape = RoundedCornerShape(32.dp)
            )
            .padding(6.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        lenses.forEach { lensZoom ->
            val isSelected = kotlin.math.abs(currentZoom - lensZoom) < 0.15f

            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(
                        if (isSelected) LiquidGlassTint
                        else Color.Transparent
                    )
                    .clickable { onZoomSelected(lensZoom) },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = when {
                        lensZoom < 1f -> String.format("%.1fx", lensZoom)
                        lensZoom % 1f == 0f -> "${lensZoom.toInt()}x"
                        else -> String.format("%.1fx", lensZoom)
                    },
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    color = if (isSelected) Color.Black else Color.White
                )
            }
        }
    }
}
