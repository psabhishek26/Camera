package com.psabhishek26.camera.presentation.camera

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.VibrationEffect
import android.os.VibratorManager
import android.view.HapticFeedbackConstants
import android.widget.Toast
import androidx.camera.view.PreviewView
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.core.net.toUri
import androidx.hilt.navigation.compose.hiltViewModel
import com.google.accompanist.permissions.ExperimentalPermissionsApi
import com.google.accompanist.permissions.rememberMultiplePermissionsState
import com.psabhishek26.camera.data.model.CaptureMode
import com.psabhishek26.camera.presentation.camera.components.*
import com.psabhishek26.camera.ui.theme.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import com.psabhishek26.camera.R

@OptIn(ExperimentalPermissionsApi::class)
@Composable
fun CameraScreen(
    viewModel: CameraViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()
    val view = LocalView.current

    val uiState by viewModel.uiState.collectAsState()

    var previewView by remember { mutableStateOf<PreviewView?>(null) }
    var showTimerDialog by remember { mutableStateOf(false) }
    var showRatioDialog by remember { mutableStateOf(false) }

    // Animation states
    var showFlash by remember { mutableStateOf(false) }
    var showSuccessIndicator by remember { mutableStateOf(false) }
    var showErrorIndicator by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf("") }

    val permissionsState = rememberMultiplePermissionsState(
        permissions = viewModel.getMissingPermissions()
    )

    var timerCountdown by remember { mutableStateOf<Int?>(null) }

    LaunchedEffect(permissionsState.allPermissionsGranted) {
        if (permissionsState.allPermissionsGranted) {
            previewView?.let { preview ->
                viewModel.initializeCamera(lifecycleOwner, preview)
            }
        }
    }

    LaunchedEffect(Unit) {
        if (!permissionsState.allPermissionsGranted) {
            permissionsState.launchMultiplePermissionRequest()
        }
    }

    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            when (event) {
                is CameraEvent.CaptureError -> {
                    performErrorHaptic(context)
                    errorMessage = event.message
                    showErrorIndicator = true
                    delay(2500)
                    showErrorIndicator = false
                }

                is CameraEvent.VideoRecordingStopped -> {
                    performSuccessHaptic(context)
                    showSuccessIndicator = true
                    delay(1500)
                    showSuccessIndicator = false
                }

                is CameraEvent.TimerStarted -> {
                    val seconds = event.seconds
                    if (seconds > 0) {
                        for (i in seconds downTo 1) {
                            timerCountdown = i
                            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                            delay(1000)
                        }
                        timerCountdown = null

                        // Screen flash
                        showFlash = true
                        delay(100)
                        showFlash = false
                    }
                }

                else -> {}
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Black)
    ) {
        when {
            !permissionsState.allPermissionsGranted -> {
                PermissionScreen(
                    onRequestPermissions = {
                        permissionsState.launchMultiplePermissionRequest()
                    }
                )
            }

            uiState is CameraUiState.Loading -> {
                LoadingScreen()
            }

            uiState is CameraUiState.Error -> {
                ErrorScreen(message = (uiState as CameraUiState.Error).message)
            }

            uiState is CameraUiState.Ready -> {
                val state = uiState as CameraUiState.Ready

                // Block all interaction during countdown
                if (timerCountdown != null) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .zIndex(999f)
                            .background(Color.Transparent)
                            .pointerInput(Unit) {
                                awaitPointerEventScope {
                                    while (true) {
                                        val event = awaitPointerEvent()
                                        event.changes.forEach { it.consume() }
                                    }
                                }
                            }
                    )
                }

                // Camera preview
                CameraPreview(
                    aspectRatio = state.aspectRatio,
                    modifier = Modifier.fillMaxSize(),
                    onPreviewViewCreated = { preview ->
                        previewView = preview
                        scope.launch {
                            viewModel.initializeCamera(lifecycleOwner, preview)
                        }
                    },
                    onZoomChange = { zoom ->
                        viewModel.setZoomRatio(zoom)
                    },
                    isGridEnabled = state.isGridEnabled
                )

                // Flash overlay (white screen flash)
                AnimatedVisibility(
                    visible = showFlash,
                    enter = fadeIn(tween(50)),
                    exit = fadeOut(tween(100))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.White)
                    )
                }

                // Timer Countdown Overlay
                AnimatedVisibility(
                    visible = timerCountdown != null,
                    enter = scaleIn(initialScale = 0.5f) + fadeIn(),
                    exit = scaleOut(targetScale = 1.5f) + fadeOut(),
                    modifier = Modifier.align(Alignment.Center)
                ) {
                    TimerCountdownOverlay(countdown = timerCountdown ?: 0)
                }

                // Top bar
                CameraTopBar(
                    flashMode = state.flashMode,
                    hasFlashUnit = state.hasFlashUnit,
                    isGridEnabled = state.isGridEnabled,
                    isVideoMode = state.captureMode == CaptureMode.VIDEO,
                    isRecording = state.isRecording,
                    isPaused = state.isPaused,
                    recordingDuration = state.recordingDuration,
                    videoConfig = state.videoConfig,
                    capabilities = state.capabilities,
                    timerSeconds = state.timerSeconds,
                    onFlashClick = {
                        view.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK)
                        viewModel.toggleFlashMode()
                    },
                    onGridClick = {
                        view.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK)
                        viewModel.toggleGrid()
                    },
                    onTimerClick = {
                        view.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK)
                        showTimerDialog = true
                    },
                    aspectRatio = state.aspectRatio,
                    onRatioClick = {
                        view.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK)
                        showRatioDialog = true
                    },
                    onVideoConfigChanged = { newConfig ->
                        previewView?.let {
                            viewModel.setVideoConfig(newConfig, lifecycleOwner, it)
                        }
                    },
                    modifier = Modifier.align(Alignment.TopCenter)
                )

                // Success indicator
                AnimatedVisibility(
                    visible = showSuccessIndicator,
                    enter = fadeIn() + scaleIn(initialScale = 0.8f),
                    exit = fadeOut() + scaleOut(targetScale = 0.8f),
                    modifier = Modifier.align(Alignment.Center)
                ) { }

                // Error indicator
                AnimatedVisibility(
                    visible = showErrorIndicator,
                    enter = slideInVertically(initialOffsetY = { -it }) + fadeIn(),
                    exit = slideOutVertically(targetOffsetY = { -it }) + fadeOut(),
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 100.dp)
                ) {
                    ErrorFeedback(message = errorMessage)
                }

                // Bottom bar
                CameraBottomBar(
                    captureMode = state.captureMode,
                    isRecording = state.isRecording,
                    isPaused = state.isPaused,
                    recentMedia = state.recentMedia,
                    capabilities = state.capabilities,
                    currentZoom = state.zoomRatio,
                    onCaptureModeChange = { mode ->
                        view.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK)
                        previewView?.let { preview ->
                            viewModel.setCaptureMode(mode, lifecycleOwner, preview)
                        }
                    },
                    onCaptureClick = {
                        view.performHapticFeedback(HapticFeedbackConstants.CONFIRM)

                        when (state.captureMode) {
                            CaptureMode.VIDEO -> {
                                if (state.isRecording) {
                                    viewModel.stopVideoRecording()
                                } else {
                                    viewModel.startVideoRecording()
                                }
                            }

                            else -> {
                                if (state.timerSeconds == 0) {
                                    showFlash = true
                                    scope.launch {
                                        delay(100)
                                        showFlash = false
                                    }
                                }

                                viewModel.capturePhoto()
                            }
                        }
                    },
                    onFlipCamera = {
                        view.performHapticFeedback(HapticFeedbackConstants.GESTURE_START)
                        previewView?.let { preview ->
                            viewModel.switchCamera(lifecycleOwner, preview)
                        }
                    },
                    onGalleryClick = {
                        view.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK)
                        val latestMedia = state.recentMedia.firstOrNull()
                        if (latestMedia != null) {
                            openMediaViewer(context, latestMedia.uri.toUri(), latestMedia.isVideo)
                        } else {
                            openDeviceGallery(context)
                        }
                    },
                    onZoomSelected = { zoom ->
                        view.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK)
                        viewModel.setZoomRatio(zoom)
                    },
                    onPauseResumeClick = {
                        view.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK)
                        if (state.isPaused) {
                            viewModel.resumeVideoRecording()
                        } else {
                            viewModel.pauseVideoRecording()
                        }
                    },
                    onPhotoInVideoClick = {
                        view.performHapticFeedback(HapticFeedbackConstants.CONFIRM)

                        showFlash = true
                        scope.launch {
                            delay(100)
                            showFlash = false
                        }

                        viewModel.capturePhotoWhileRecording()
                    },
                    modifier = Modifier.align(Alignment.BottomCenter)
                )

                // Dialogs
                if (showTimerDialog) {
                    TimerDialog(
                        currentTimer = state.timerSeconds,
                        onDismiss = { showTimerDialog = false },
                        onTimerSelected = { seconds ->
                            view.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK)
                            viewModel.setTimer(seconds)
                        }
                    )
                }

                if (showRatioDialog) {
                    AspectRatioDialog(
                        currentRatio = state.aspectRatio,
                        onDismiss = { showRatioDialog = false },
                        onRatioSelected = { ratio ->
                            view.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK)
                            previewView?.let { preview ->
                                viewModel.setAspectRatio(ratio, lifecycleOwner, preview)
                            }
                        }
                    )
                }
            }
        }
    }
}

@Composable
fun ErrorFeedback(message: String) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = Red.copy(alpha = 0.95f),
        shadowElevation = 8.dp,
        modifier = Modifier.padding(horizontal = 24.dp)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Outlined.ErrorOutline,
                contentDescription = "Error",
                tint = Color.White,
                modifier = Modifier.size(24.dp)
            )
            Text(
                text = message,
                color = Color.White,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium
            )
        }
    }
}

@Composable
fun LoadingScreen() {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Black),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            CircularProgressIndicator(
                color = Blue,
                strokeWidth = 3.dp,
                modifier = Modifier.size(48.dp)
            )
            Text(
                text = "Initializing Camera...",
                color = Color.White.copy(alpha = 0.7f),
                fontSize = 14.sp
            )
        }
    }
}

@Composable
fun ErrorScreen(message: String) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Black)
            .padding(32.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            Icon(
                imageVector = Icons.Outlined.ErrorOutline,
                contentDescription = null,
                tint = Red,
                modifier = Modifier.size(64.dp)
            )
            Text(
                text = "Camera Error",
                style = MaterialTheme.typography.headlineMedium,
                color = Color.White,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = message,
                style = MaterialTheme.typography.bodyLarge,
                color = Color.White.copy(alpha = 0.7f),
                textAlign = androidx.compose.ui.text.style.TextAlign.Center
            )
        }
    }
}

@Composable
fun PermissionScreen(
    onRequestPermissions: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Black)
            .padding(32.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(24.dp)
        ) {
            Image(
                painter = painterResource(R.drawable.app_logo),
                contentDescription = null,
                modifier = Modifier.size(250.dp)
            )

            Text(
                text = "Camera Permissions",
                style = MaterialTheme.typography.headlineMedium,
                color = Color.White,
                fontWeight = FontWeight.Bold
            )

            Text(
                text = "This app needs camera, microphone, and storage permissions to capture photos and videos.",
                style = MaterialTheme.typography.bodyLarge,
                color = Color.White.copy(alpha = 0.7f),
                textAlign = androidx.compose.ui.text.style.TextAlign.Center
            )

            Button(
                onClick = onRequestPermissions,
                colors = ButtonDefaults.buttonColors(
                    containerColor = LiquidGlassTint,
                    contentColor = Color.Black
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
            ) {
                Text(
                    text = "Grant Permissions",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

// Haptic feedback helpers
fun performSuccessHaptic(context: Context) {
    val vibratorManager =
        context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
    val vibrator = vibratorManager.defaultVibrator

    vibrator.vibrate(VibrationEffect.createPredefined(VibrationEffect.EFFECT_CLICK))
}

fun performErrorHaptic(context: Context) {
    val vibratorManager =
        context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
    val vibrator = vibratorManager.defaultVibrator

    vibrator.vibrate(VibrationEffect.createPredefined(VibrationEffect.EFFECT_DOUBLE_CLICK))
}

// Gallery helpers
fun openMediaViewer(context: Context, uri: Uri, isVideo: Boolean) {
    val intent = Intent(Intent.ACTION_VIEW).apply {
        setDataAndType(uri, if (isVideo) "video/*" else "image/*")
        flags = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK
    }

    try {
        context.startActivity(intent)
    } catch (e: Exception) {
        Toast.makeText(context, "Cannot open media", Toast.LENGTH_SHORT).show()
    }
}

fun openDeviceGallery(context: Context) {
    val intent = Intent(Intent.ACTION_VIEW).apply {
        type = "image/*"
        flags = Intent.FLAG_ACTIVITY_NEW_TASK
    }

    try {
        context.startActivity(intent)
    } catch (e: Exception) {
        Toast.makeText(context, "No gallery app found", Toast.LENGTH_SHORT).show()
    }
}