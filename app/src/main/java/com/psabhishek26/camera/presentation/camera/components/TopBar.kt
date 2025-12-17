package com.psabhishek26.camera.presentation.camera.components

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.psabhishek26.camera.data.model.CameraAspectRatio
import com.psabhishek26.camera.data.model.CameraCapabilities
import com.psabhishek26.camera.data.model.FlashMode
import com.psabhishek26.camera.data.model.VideoConfig
import com.psabhishek26.camera.ui.theme.Blue
import com.psabhishek26.camera.ui.theme.LiquidGlassTint
import com.psabhishek26.camera.util.formatDuration
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut

@Composable
fun CameraTopBar(
    flashMode: FlashMode,
    hasFlashUnit: Boolean,
    isGridEnabled: Boolean,
    isVideoMode: Boolean,
    isRecording: Boolean,
    isPaused: Boolean,
    recordingDuration: Long,
    videoConfig: VideoConfig,
    capabilities: CameraCapabilities,
    timerSeconds: Int,
    aspectRatio: CameraAspectRatio,
    onFlashClick: () -> Unit,
    onGridClick: () -> Unit,
    onTimerClick: () -> Unit,
    onRatioClick: () -> Unit,
    onVideoConfigChanged: (newConfig: VideoConfig) -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(vertical = 35.dp, horizontal = 5.dp)
            .clip(RoundedCornerShape(24.dp))
    ) {
        Crossfade(
            targetState = isRecording,
            animationSpec = tween(300),
            label = "topbar_crossfade"
        ) { recording ->
            if (recording) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    RecordingIndicator(
                        duration = recordingDuration,
                        isPaused = isPaused
                    )
                }
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    /* ───────── LEFT SLOT ───────── */
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (hasFlashUnit) {
                            LiquidIconButton(
                                onClick = onFlashClick,
                                icon = when (flashMode) {
                                    FlashMode.OFF -> Icons.Outlined.FlashOff
                                    FlashMode.ON -> Icons.Filled.FlashOn
                                    FlashMode.AUTO -> Icons.Outlined.FlashAuto
                                },
                                isActive = flashMode != FlashMode.OFF,
                                activeColor = Color(0xFFFFCC00),
                                label = when (flashMode) {
                                    FlashMode.ON -> "ON"
                                    FlashMode.AUTO -> "AUTO"
                                    else -> null
                                }
                            )
                        }

                        LiquidIconButton(
                            onClick = onRatioClick,
                            icon = Icons.Outlined.AspectRatio,
                            label = aspectRatio.ratio,
                            isActive = aspectRatio != CameraAspectRatio.RATIO_4_3
                        )

                        if (isVideoMode) {
                            VideoConfigControl(
                                config = videoConfig,
                                capabilities = capabilities,
                                onConfigChanged = onVideoConfigChanged
                            )
                        }
                    }

                    /* ───────── RIGHT SLOT ───────── */
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        LiquidIconButton(
                            onClick = onTimerClick,
                            icon = Icons.Outlined.Timer,
                            label = if (timerSeconds > 0) "${timerSeconds}s" else null,
                            isActive = timerSeconds > 0,
                            activeColor = Blue
                        )

                        LiquidIconButton(
                            onClick = onGridClick,
                            icon = Icons.Outlined.GridOn,
                            isActive = isGridEnabled,
                            activeColor = Blue
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun LiquidIconButton(
    onClick: () -> Unit,
    icon: ImageVector,
    isActive: Boolean = false,
    label: String? = null,
    activeColor: Color = LiquidGlassTint,
    modifier: Modifier = Modifier
) {
    val backgroundColor by animateColorAsState(
        targetValue = if (isActive) activeColor.copy(alpha = 0.2f)
        else Color.White.copy(alpha = 0.1f),
        animationSpec = tween(300),
        label = "bg_color"
    )

    val iconColor by animateColorAsState(
        targetValue = if (isActive) activeColor else Color.White,
        label = "icon_color"
    )

    val borderColor =
        if (isActive) activeColor.copy(alpha = 0.5f) else Color.White.copy(alpha = 0.2f)

    Box(
        modifier = modifier
            .height(36.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(backgroundColor)
            .border(1.dp, borderColor, RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
                tint = iconColor
            )

            AnimatedVisibility(
                visible = label != null,
                enter = fadeIn() + expandHorizontally(),
                exit = fadeOut() + shrinkHorizontally()
            ) {
                label?.let {
                    Text(
                        text = it,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = iconColor,
                        modifier = Modifier.padding(start = 4.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun TimerDialog(
    currentTimer: Int,
    onDismiss: () -> Unit,
    onTimerSelected: (Int) -> Unit
) {
    Dialog(onDismiss = onDismiss, title = "Timer") {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            listOf(0, 3, 5, 10).forEach { seconds ->
                DialogChip(
                    text = if (seconds == 0) "Off" else "${seconds}s",
                    isSelected = seconds == currentTimer,
                    onClick = {
                        onTimerSelected(seconds)
                        onDismiss()
                    }
                )
            }
        }
    }
}

@Composable
fun AspectRatioDialog(
    currentRatio: CameraAspectRatio,
    onDismiss: () -> Unit,
    onRatioSelected: (CameraAspectRatio) -> Unit
) {
    Dialog(onDismiss = onDismiss, title = "Aspect Ratio") {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            CameraAspectRatio.entries.forEach { ratio ->
                DialogRow(
                    text = ratio.ratio,
                    subtext = when (ratio) {
                        CameraAspectRatio.RATIO_4_3 -> "Standard"
                        CameraAspectRatio.RATIO_16_9 -> "Cinema"
                        CameraAspectRatio.RATIO_1_1 -> "Square"
                        CameraAspectRatio.RATIO_FULL -> "Full"
                    },
                    isSelected = ratio == currentRatio,
                    onClick = {
                        onRatioSelected(ratio)
                        onDismiss()
                    }
                )
            }
        }
    }
}

@Composable
fun Dialog(
    onDismiss: () -> Unit,
    title: String,
    content: @Composable ColumnScope.() -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color(0xFF1A1A1A).copy(alpha = 0.95f),
        titleContentColor = Color.White,
        title = { Text(title, fontSize = 18.sp, fontWeight = FontWeight.Bold) },
        text = { Column(content = content) },
        confirmButton = {},
        shape = RoundedCornerShape(24.dp),
        modifier = Modifier.border(1.dp, Color.White.copy(alpha = 0.1f), RoundedCornerShape(24.dp))
    )
}

@Composable
fun DialogChip(
    text: String,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    val bgColor = if (isSelected) LiquidGlassTint else Color.White.copy(alpha = 0.1f)
    val textColor = if (isSelected) Color.Black else Color.White

    Box(
        modifier = Modifier
            .clip(CircleShape)
            .background(bgColor)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 10.dp)
    ) {
        Text(text, color = textColor, fontWeight = FontWeight.Medium)
    }
}

@Composable
fun DialogRow(
    text: String,
    subtext: String,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(if (isSelected) LiquidGlassTint.copy(alpha = 0.15f) else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column {
            Text(
                text,
                color = if (isSelected) LiquidGlassTint else Color.White,
                fontWeight = FontWeight.Bold
            )
            Text(subtext, color = Color.White.copy(alpha = 0.5f), fontSize = 12.sp)
        }
        if (isSelected) {
            Icon(Icons.Default.CheckCircle, null, tint = LiquidGlassTint)
        }
    }
}

@Composable
fun RecordingIndicator(duration: Long, isPaused: Boolean) {
    val infiniteTransition = rememberInfiniteTransition(label = "recording_pulse")
    val alpha by infiniteTransition.animateFloat(
        initialValue = 0.5f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1000, easing = EaseInOutQuad),
            repeatMode = RepeatMode.Reverse
        ),
        label = "alpha"
    )

    val backgroundColor = if (isPaused) Color(0xFFFFA726) else Color(0xFFFF3D00)

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = backgroundColor.copy(alpha = 0.15f),
        border = BorderStroke(1.dp, backgroundColor.copy(alpha = 0.3f)),
        modifier = Modifier.height(36.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (!isPaused) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(backgroundColor.copy(alpha = alpha))
                )
            } else {
                Icon(
                    imageVector = Icons.Filled.Pause,
                    contentDescription = null,
                    tint = backgroundColor,
                    modifier = Modifier.size(16.dp)
                )
            }
            Text(
                text = duration.formatDuration(),
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                color = Color.White,
                letterSpacing = 1.sp
            )
        }
    }
}