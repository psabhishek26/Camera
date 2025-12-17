package com.psabhishek26.camera.presentation.camera

import android.content.Context
import android.hardware.camera2.CameraCharacteristics
import android.net.Uri
import android.util.Log
import android.util.Range
import androidx.annotation.OptIn
import androidx.camera.camera2.interop.Camera2CameraInfo
import androidx.camera.camera2.interop.ExperimentalCamera2Interop
import androidx.camera.core.*
import androidx.camera.video.*
import androidx.camera.view.PreviewView
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import android.media.MediaRecorder
import com.psabhishek26.camera.data.model.CameraAspectRatio
import com.psabhishek26.camera.data.model.CameraCapabilities
import com.psabhishek26.camera.data.model.CaptureMode
import com.psabhishek26.camera.data.model.FlashMode
import com.psabhishek26.camera.data.model.MediaItem
import com.psabhishek26.camera.data.model.VideoConfig
import com.psabhishek26.camera.data.model.VideoFrameRate
import com.psabhishek26.camera.data.model.VideoResolution
import com.psabhishek26.camera.data.preferences.CameraPreferences
import com.psabhishek26.camera.domain.usecase.CaptureImageUseCase
import com.psabhishek26.camera.domain.usecase.GetMediaItemsUseCase
import com.psabhishek26.camera.domain.usecase.RecordVideoUseCase
import com.psabhishek26.camera.domain.usecase.VideoRecordingState
import com.psabhishek26.camera.util.CameraState
import com.psabhishek26.camera.util.PermissionManager
import com.psabhishek26.camera.util.getCameraProvider
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject

sealed class CameraUiState {
    object Loading : CameraUiState()
    data class Ready(
        val flashMode: FlashMode = FlashMode.OFF,
        val captureMode: CaptureMode = CaptureMode.PHOTO,
        val isGridEnabled: Boolean = false,
        val timerSeconds: Int = 0,
        val isFrontCamera: Boolean = false,
        val zoomRatio: Float = 1f,
        val isRecording: Boolean = false,
        val isPaused: Boolean = false,
        val recordingDuration: Long = 0,
        val recentMedia: List<MediaItem> = emptyList(),
        val hasFlashUnit: Boolean = false,
        val maxZoomRatio: Float = 1f,
        val minZoomRatio: Float = 1f,
        val aspectRatio: CameraAspectRatio = CameraAspectRatio.RATIO_4_3,
        val capabilities: CameraCapabilities = CameraCapabilities(),
        val videoConfig: VideoConfig = VideoConfig(VideoResolution.FHD, VideoFrameRate.FPS_30),
    ) : CameraUiState()

    data class Error(val message: String) : CameraUiState()
}

sealed class CameraEvent {
    data class CaptureSuccess(val uri: Uri) : CameraEvent()
    data class CaptureError(val message: String) : CameraEvent()
    data class VideoRecordingStarted(val duration: Long) : CameraEvent()
    data class VideoRecordingStopped(val uri: Uri) : CameraEvent()
    data class TimerStarted(val seconds: Int) : CameraEvent()
}

@HiltViewModel
class CameraViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val cameraPreferences: CameraPreferences,
    private val permissionManager: PermissionManager,
    private val captureImageUseCase: CaptureImageUseCase,
    private val recordVideoUseCase: RecordVideoUseCase,
    private val getMediaItemsUseCase: GetMediaItemsUseCase,
) : ViewModel() {

    private val _uiState = MutableStateFlow<CameraUiState>(CameraUiState.Loading)
    val uiState: StateFlow<CameraUiState> = _uiState.asStateFlow()

    private val _events = MutableSharedFlow<CameraEvent>()
    val events: SharedFlow<CameraEvent> = _events.asSharedFlow()

    private val _cameraState = MutableStateFlow(CameraState())

    private var lensFacing = CameraSelector.LENS_FACING_BACK
    private var timerJob: kotlinx.coroutines.Job? = null

    private val imageExecutor = java.util.concurrent.Executors.newSingleThreadExecutor()

    private val capabilitiesCache =
        mutableMapOf<Int, CameraCapabilities>()

    private var zoomObserverAttached = false

    init {
        loadPreferences()
        loadRecentMedia()
    }

    private fun loadPreferences() {
        viewModelScope.launch {
            combine(
                cameraPreferences.flashMode,
                cameraPreferences.captureMode,
                cameraPreferences.gridEnabled,
                cameraPreferences.timerSeconds,
                cameraPreferences.isFrontCamera,
                cameraPreferences.aspectRatio
            ) { flows ->
                // Extract values from the array
                val flashMode = flows[0] as FlashMode
                val captureMode = flows[1] as CaptureMode
                val gridEnabled = flows[2] as Boolean
                val timerSeconds = flows[3] as Int
                val isFrontCamera = flows[4] as Boolean
                val aspectRatio = flows[5] as CameraAspectRatio

                if (_uiState.value is CameraUiState.Ready) {
                    (_uiState.value as CameraUiState.Ready).copy(
                        flashMode = flashMode,
                        captureMode = captureMode,
                        isGridEnabled = gridEnabled,
                        timerSeconds = timerSeconds,
                        isFrontCamera = isFrontCamera,
                        aspectRatio = aspectRatio
                    )
                } else {
                    CameraUiState.Ready(
                        flashMode = flashMode,
                        captureMode = captureMode,
                        isGridEnabled = gridEnabled,
                        timerSeconds = timerSeconds,
                        isFrontCamera = isFrontCamera,
                        aspectRatio = aspectRatio
                    )
                }
            }.collect { state ->
                _uiState.value = state
                if (state.isFrontCamera) {
                    lensFacing = CameraSelector.LENS_FACING_FRONT
                } else {
                    lensFacing = CameraSelector.LENS_FACING_BACK
                }
            }
        }
    }

    private fun loadRecentMedia() {
        viewModelScope.launch {
            getMediaItemsUseCase(limit = 1).collect { mediaItems ->
                if (_uiState.value is CameraUiState.Ready) {
                    _uiState.value = (_uiState.value as CameraUiState.Ready).copy(
                        recentMedia = mediaItems
                    )
                }
            }
        }
    }

    @OptIn(ExperimentalCamera2Interop::class)
    private suspend fun detectFrameRatesPerResolution(
        cameraInfo: CameraInfo
    ): Map<VideoResolution, Set<VideoFrameRate>> = withContext(Dispatchers.Default) {
        val camera2Info = Camera2CameraInfo.from(cameraInfo)


        val aeRanges = camera2Info.getCameraCharacteristic(
            CameraCharacteristics.CONTROL_AE_AVAILABLE_TARGET_FPS_RANGES
        ) ?: emptyArray()

        val streamMap = camera2Info.getCameraCharacteristic(
            CameraCharacteristics.SCALER_STREAM_CONFIGURATION_MAP
        ) ?: return@withContext emptyMap()

        val result = mutableMapOf<VideoResolution, MutableSet<VideoFrameRate>>()

        val videoSizes =
            streamMap.getOutputSizes(MediaRecorder::class.java) ?: emptyArray()

        videoSizes.forEach { size ->
            val resolution = when {
                size.width >= 3840 -> VideoResolution.UHD
                size.width >= 1920 -> VideoResolution.FHD
                size.width >= 1280 -> VideoResolution.HD
                else -> VideoResolution.SD
            }

            val fpsSet = result.getOrPut(resolution) {
                mutableSetOf(VideoFrameRate.FPS_30)
            }

            val supports60 = aeRanges.any {
                it.lower <= 60 && it.upper >= 60
            }

            if (supports60) {
                fpsSet.add(VideoFrameRate.FPS_60)
            }
        }

        // ---- High-speed pipeline (slow motion) ----
        streamMap.highSpeedVideoFpsRanges?.forEach { range ->
            if (range.upper >= 60) {
                streamMap.getHighSpeedVideoSizesFor(range)?.forEach { size ->
                    val resolution = when {
                        size.width >= 3840 -> VideoResolution.UHD
                        size.width >= 1920 -> VideoResolution.FHD
                        size.width >= 1280 -> VideoResolution.HD
                        else -> VideoResolution.SD
                    }
                    result.getOrPut(resolution) {
                        mutableSetOf(VideoFrameRate.FPS_30)
                    }.add(VideoFrameRate.FPS_60)
                }
            }
        }

        result
    }

    @OptIn(ExperimentalCamera2Interop::class)
    private suspend fun detectCameraCapabilities(cameraInfo: CameraInfo) {
        val lens = lensFacing
        capabilitiesCache[lens]?.let {
            applyCapabilities(it)
            return
        }

        val currentState = _uiState.value as? CameraUiState.Ready ?: return

        val supportedResolutions =
            QualitySelector.getSupportedQualities(cameraInfo)
                .mapNotNull { quality ->
                    when (quality) {
                        Quality.UHD -> VideoResolution.UHD
                        Quality.FHD -> VideoResolution.FHD
                        Quality.HD -> VideoResolution.HD
                        else -> null
                    }
                }
                .distinct()
                .sortedByDescending { it.pixelCount }

        val fpsPerResolution = try {
            detectFrameRatesPerResolution(cameraInfo)
        } catch (e: Exception) {
            VideoResolution.entries.associateWith { setOf(VideoFrameRate.FPS_30) }
        }

        val zoomState = cameraInfo.zoomState.value
        val minZoom = zoomState?.minZoomRatio ?: 1f
        val maxZoom = zoomState?.maxZoomRatio ?: 1f

        Log.d(TAG, "CameraX Zoom Range: min=$minZoom, max=$maxZoom")

        val ultraWideZoom: Float? = if (minZoom < 0.95f) minZoom else null
        val telephotoZooms = detectTelephotoLevels(maxZoom)

        Log.d(TAG, "Ultra-wide: $ultraWideZoom, Telephotos: $telephotoZooms")

        val currentConfig = currentState.videoConfig
        val validResolution =
            supportedResolutions.firstOrNull { it == currentConfig.resolution }
                ?: supportedResolutions.firstOrNull()
                ?: VideoResolution.FHD

        val validFps =
            fpsPerResolution[validResolution]?.firstOrNull { it == currentConfig.frameRate }
                ?: VideoFrameRate.FPS_30

        val capabilities = CameraCapabilities(
            supportedResolutions = supportedResolutions,
            supportedFrameRates = fpsPerResolution[validResolution]?.toList()
                ?: listOf(VideoFrameRate.FPS_30),
            minZoom = minZoom,
            maxZoom = maxZoom,
            ultraWideZoom = ultraWideZoom,
            telephotoZooms = telephotoZooms,
            hasMultipleLenses = ultraWideZoom != null || telephotoZooms.isNotEmpty()
        )

        capabilitiesCache[lens] = capabilities

        _uiState.value = currentState.copy(
            capabilities = capabilities,
            videoConfig = VideoConfig(validResolution, validFps),
            minZoomRatio = minZoom,
            maxZoomRatio = maxZoom
        )
    }

    private fun applyCapabilities(capabilities: CameraCapabilities) {
        val currentState = _uiState.value as? CameraUiState.Ready ?: return

        _uiState.value = currentState.copy(
            capabilities = capabilities,
            minZoomRatio = capabilities.minZoom,
            maxZoomRatio = capabilities.maxZoom
        )
    }

    private fun detectTelephotoLevels(maxZoom: Float): List<Float> {
        val telephotoZooms = mutableListOf<Float>()

        // Common telephoto
        val commonLevels = listOf(2f, 3f, 5f, 10f)

        for (level in commonLevels) {
            if (maxZoom >= level + 0.1f) {
                telephotoZooms.add(level)
            }
        }

        return telephotoZooms
    }

    @OptIn(ExperimentalZeroShutterLag::class)
    suspend fun initializeCamera(lifecycleOwner: LifecycleOwner, previewView: PreviewView) {
        try {
            val cameraProvider = context.getCameraProvider()
            cameraProvider.unbindAll()

            val currentState = _uiState.value as? CameraUiState.Ready
            val resolution = currentState?.videoConfig?.resolution ?: VideoResolution.FHD
            val fps = currentState?.videoConfig?.frameRate ?: VideoFrameRate.FPS_30

            val qualitySelector = QualitySelector.from(
                resolution.quality,
                FallbackStrategy.higherQualityOrLowerThan(resolution.quality)
            )

            val recorder = Recorder.Builder()
                .setQualitySelector(qualitySelector)
                .build()

            val videoCapture = VideoCapture.Builder(recorder)
                .setTargetFrameRate(Range(fps.value, fps.value)) // Force 30 or 60
                .build()

            val preview = Preview.Builder().build()

            val imageCaptureMode = if (currentState?.captureMode == CaptureMode.VIDEO) {
                // While recording video, minimal processing to avoid glitches
                ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY
            } else {
                // If the device doesn't support ZSL, it falls back to MINIMIZE_LATENCY automatically
                ImageCapture.CAPTURE_MODE_ZERO_SHUTTER_LAG
            }

            val imageCapture = ImageCapture.Builder()
                .setCaptureMode(imageCaptureMode)
                .setIoExecutor(imageExecutor)
                .build()

            val cameraSelector = CameraSelector.Builder()
                .requireLensFacing(lensFacing)
                .build()

            val camera = cameraProvider.bindToLifecycle(
                lifecycleOwner,
                cameraSelector,
                preview, videoCapture, imageCapture
            )

            preview.surfaceProvider = previewView.surfaceProvider

            _cameraState.value = CameraState(
                camera = camera,
                videoCapture = videoCapture,
                imageCapture = imageCapture,
            )

            detectCameraCapabilities(camera.cameraInfo)

            // Observe Zoom State
            if (!zoomObserverAttached) {
                camera.cameraInfo.zoomState.observe(lifecycleOwner) { zState ->
                    val current = _uiState.value
                    if (current is CameraUiState.Ready) {
                        _uiState.value = current.copy(
                            zoomRatio = zState.zoomRatio
                        )
                    }
                }
                zoomObserverAttached = true
            }

        } catch (e: Exception) {
            Log.e(TAG, "Failed to initialize camera", e)
        }
    }

    fun setVideoConfig(
        config: VideoConfig,
        lifecycleOwner: LifecycleOwner,
        previewView: PreviewView
    ) {
        viewModelScope.launch {
            val currentState = _uiState.value
            if (currentState is CameraUiState.Ready) {
                _uiState.value = currentState.copy(videoConfig = config)
                initializeCamera(lifecycleOwner, previewView)
            }
        }
    }

    fun setAspectRatio(
        ratio: CameraAspectRatio,
        lifecycleOwner: LifecycleOwner,
        previewView: PreviewView
    ) {
        viewModelScope.launch {
            cameraPreferences.setAspectRatio(ratio)
            initializeCamera(lifecycleOwner, previewView)
        }
    }

    fun capturePhoto() {
        val currentState = _uiState.value
        if (currentState !is CameraUiState.Ready) return

        val imageCapture = _cameraState.value.imageCapture ?: return

        if (currentState.timerSeconds > 0) {
            startTimer(currentState.timerSeconds) {
                performCapture(imageCapture)
            }
        } else {
            performCapture(imageCapture)
        }
    }

    private fun startTimer(seconds: Int, onComplete: () -> Unit) {
        timerJob?.cancel()
        timerJob = viewModelScope.launch {
            _events.emit(CameraEvent.TimerStarted(seconds))
            delay(seconds * 1000L)
            onComplete()
        }
    }

    private fun performCapture(imageCapture: ImageCapture) {
        viewModelScope.launch {
            try {
                val result = captureImageUseCase(imageCapture)
                result.fold(
                    onSuccess = { uri ->
                        _events.emit(CameraEvent.CaptureSuccess(uri))
                        loadRecentMedia()
                    },
                    onFailure = { error ->
                        _events.emit(CameraEvent.CaptureError(error.message ?: "Unknown error"))
                    }
                )
            } catch (e: Exception) {
                _events.emit(CameraEvent.CaptureError(e.message ?: "Capture failed"))
            }
        }
    }

    fun capturePhotoWhileRecording() {
        val currentState = _uiState.value
        if (currentState !is CameraUiState.Ready || !currentState.isRecording) {
            Log.w(TAG, "Cannot capture photo: not recording")
            return
        }

        val imageCapture = _cameraState.value.imageCapture ?: run {
            Log.w(TAG, "ImageCapture is null")
            return
        }

        viewModelScope.launch {
            try {
                val result = captureImageUseCase(imageCapture)
                result.fold(
                    onSuccess = { uri ->
                        Log.d(TAG, "Photo captured during video: $uri")
                        _events.emit(CameraEvent.CaptureSuccess(uri))
                        loadRecentMedia()
                    },
                    onFailure = { error ->
                        Log.e(TAG, "Photo capture during video failed", error)
                        _events.emit(
                            CameraEvent.CaptureError(
                                error.message ?: "Photo capture failed"
                            )
                        )
                    }
                )
            } catch (e: Exception) {
                Log.e(TAG, "Exception during photo capture", e)
                _events.emit(CameraEvent.CaptureError(e.message ?: "Photo capture failed"))
            }
        }
    }


    fun startVideoRecording() {
        val currentState = _uiState.value
        if (currentState !is CameraUiState.Ready) return

        timerJob?.cancel()
        if (currentState.timerSeconds > 0) {
            startTimer(currentState.timerSeconds) {
                performRecording()
            }
        } else {
            performRecording()
        }
    }

    fun pauseVideoRecording() {
        val currentState = _uiState.value as? CameraUiState.Ready ?: return
        if (currentState.isPaused) return

        _uiState.value = currentState.copy(isPaused = true)

        viewModelScope.launch {
            try {
                recordVideoUseCase.pauseRecording()
            } catch (e: Exception) {
                _uiState.value = currentState.copy(isPaused = false)
            }
        }
    }

    fun resumeVideoRecording() {
        val currentState = _uiState.value as? CameraUiState.Ready ?: return
        if (!currentState.isPaused) return

        _uiState.value = currentState.copy(isPaused = false)

        viewModelScope.launch {
            try {
                recordVideoUseCase.resumeRecording()
            } catch (e: Exception) {
                _uiState.value = currentState.copy(isPaused = true)
            }
        }
    }

    private fun performRecording() {
        val currentState = _uiState.value
        if (currentState !is CameraUiState.Ready) return
        val videoCapture = _cameraState.value.videoCapture ?: return

        viewModelScope.launch {
            try {
                recordVideoUseCase.startRecording(videoCapture).collectLatest { state ->
                    when (state) {
                        is VideoRecordingState.Recording -> {
                            if (_uiState.value is CameraUiState.Ready) {
                                val currentReady = _uiState.value as CameraUiState.Ready

                                _uiState.value = currentReady.copy(
                                    isRecording = true,
                                    recordingDuration = state.duration
                                )
                            }

                            if (state.duration == 0L) {
                                _events.emit(CameraEvent.VideoRecordingStarted(0))
                            }
                        }

                        is VideoRecordingState.Paused -> {
                            if (_uiState.value is CameraUiState.Ready) {
                                _uiState.value = (_uiState.value as CameraUiState.Ready).copy(
                                    isRecording = true,
                                    isPaused = true,
                                    recordingDuration = state.duration
                                )
                            }
                        }

                        is VideoRecordingState.Finalized -> {
                            if (_uiState.value is CameraUiState.Ready) {
                                _uiState.value = (_uiState.value as CameraUiState.Ready).copy(
                                    isRecording = false,
                                    isPaused = false,
                                    recordingDuration = 0
                                )
                            }
                            _events.emit(CameraEvent.VideoRecordingStopped(state.uri))
                            loadRecentMedia()
                        }

                        is VideoRecordingState.Error -> {
                            if (_uiState.value is CameraUiState.Ready) {
                                _uiState.value = (_uiState.value as CameraUiState.Ready).copy(
                                    isRecording = false,
                                    isPaused = false,
                                    recordingDuration = 0
                                )
                            }
                            _events.emit(CameraEvent.CaptureError(state.message))
                        }

                        VideoRecordingState.Idle -> {}
                    }
                }
            } catch (e: Exception) {
                _events.emit(CameraEvent.CaptureError(e.message ?: "Recording failed"))
                // Reset state
                if (_uiState.value is CameraUiState.Ready) {
                    _uiState.value = (_uiState.value as CameraUiState.Ready).copy(
                        isRecording = false,
                        isPaused = false
                    )
                }
            }
        }
    }

    fun stopVideoRecording() {
        timerJob?.cancel()
        timerJob = null
        recordVideoUseCase.stopRecording()

        viewModelScope.launch {
            if (_uiState.value is CameraUiState.Ready) {
                _uiState.value = (_uiState.value as CameraUiState.Ready).copy(
                    isRecording = false,
                    isPaused = false,
                    recordingDuration = 0
                )
            }
        }
    }

    fun toggleFlashMode() {
        viewModelScope.launch {
            val currentState = _uiState.value
            if (currentState is CameraUiState.Ready) {
                val newFlashMode = currentState.flashMode.next()
                cameraPreferences.setFlashMode(newFlashMode)
                _cameraState.value.imageCapture?.flashMode = newFlashMode.value
            }
        }
    }

    fun switchCamera(lifecycleOwner: LifecycleOwner, previewView: PreviewView) {
        viewModelScope.launch {
            val currentState = _uiState.value
            if (currentState is CameraUiState.Ready) {
                val newIsFront = !currentState.isFrontCamera
                lensFacing = if (newIsFront) {
                    CameraSelector.LENS_FACING_FRONT
                } else {
                    CameraSelector.LENS_FACING_BACK
                }
                cameraPreferences.setFrontCamera(newIsFront)
                initializeCamera(lifecycleOwner, previewView)
            }
        }
    }

    fun setCaptureMode(
        mode: CaptureMode,
        lifecycleOwner: LifecycleOwner,
        previewView: PreviewView
    ) {
        viewModelScope.launch {
            val newRatio = if (mode == CaptureMode.VIDEO) {
                CameraAspectRatio.RATIO_16_9
            } else {
                CameraAspectRatio.RATIO_4_3
            }
            cameraPreferences.setAspectRatio(newRatio)
            cameraPreferences.setCaptureMode(mode)

            initializeCamera(lifecycleOwner, previewView)
        }
    }

    fun toggleGrid() {
        viewModelScope.launch {
            val currentState = _uiState.value
            if (currentState is CameraUiState.Ready) {
                cameraPreferences.setGridEnabled(!currentState.isGridEnabled)
            }
        }
    }

    fun setTimer(seconds: Int) {
        viewModelScope.launch {
            cameraPreferences.setTimerSeconds(seconds)
        }
    }

    fun setZoomRatio(ratio: Float) {
        _cameraState.value.camera?.cameraControl?.setZoomRatio(ratio)
    }

    fun setAspectRatio(ratio: CameraAspectRatio) {
        viewModelScope.launch {
            cameraPreferences.setAspectRatio(ratio)
        }
    }

    fun incrementZoom(delta: Float) {
        val currentState = _uiState.value
        if (currentState is CameraUiState.Ready) {
            val newRatio = (currentState.zoomRatio + delta).coerceIn(
                currentState.minZoomRatio,
                currentState.maxZoomRatio
            )
            setZoomRatio(newRatio)
        }
    }

    fun hasAllPermissions(): Boolean {
        return permissionManager.hasAllPermissions()
    }

    fun getMissingPermissions(): List<String> {
        return permissionManager.getMissingPermissions()
    }

    override fun onCleared() {
        super.onCleared()
        imageExecutor.shutdown()
        captureImageUseCase.cleanup()
        recordVideoUseCase.stopRecording()
        _cameraState.value.cameraProvider?.unbindAll()
    }

    companion object {
        private const val TAG = "CameraViewModel"
    }
}