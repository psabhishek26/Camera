package com.psabhishek26.camera.presentation.camera.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.psabhishek26.camera.data.model.CameraCapabilities
import com.psabhishek26.camera.data.model.VideoConfig

@Composable
fun VideoConfigControl(
    config: VideoConfig,
    capabilities: CameraCapabilities,
    onConfigChanged: (VideoConfig) -> Unit
) {
    var showDialog by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(Color.White.copy(alpha = 0.1f))
            .border(1.dp, Color.White.copy(alpha = 0.2f), RoundedCornerShape(50))
            .clickable { showDialog = true }
            .padding(horizontal = 12.dp, vertical = 6.dp)
    ) {
        Text(
            text = "${config.resolution.label} · ${config.frameRate.value}",
            color = Color.White,
            fontWeight = FontWeight.Bold,
            fontSize = 12.sp
        )
    }

    if (showDialog) {
        Dialog(onDismiss = { showDialog = false }, title = "Video Quality") {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {

                // Resolution
                Text("Resolution", color = Color.White.copy(0.7f), fontSize = 14.sp)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    capabilities.supportedResolutions.forEach { res ->
                        DialogChip(
                            text = res.label,
                            isSelected = config.resolution == res,
                            onClick = { onConfigChanged(config.copy(resolution = res)) }
                        )
                    }
                }

                // Frame Rate
                Text("Frame Rate", color = Color.White.copy(0.7f), fontSize = 14.sp)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    capabilities.supportedFrameRates.forEach { fps ->
                        DialogChip(
                            text = fps.label,
                            isSelected = config.frameRate == fps,
                            onClick = { onConfigChanged(config.copy(frameRate = fps)) }
                        )
                    }
                }
            }
        }
    }
}