package `in`.satishyadav.iscanner.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.BitmapFactory
import android.media.MediaActionSound
import android.util.Size
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.core.resolutionselector.ResolutionSelector
import androidx.camera.core.resolutionselector.ResolutionStrategy
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Adjust
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CameraEnhance
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.CropRotate
import androidx.compose.material.icons.outlined.FlashAuto
import androidx.compose.material.icons.outlined.FlashOff
import androidx.compose.material.icons.outlined.FlashOn
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import `in`.satishyadav.iscanner.data.sensor.DeviceLevelSensorObserver
import `in`.satishyadav.iscanner.data.sensor.DeviceTiltState
import `in`.satishyadav.iscanner.domain.imaging.IdCardSessionState
import `in`.satishyadav.iscanner.domain.imaging.PerspectiveWarper
import `in`.satishyadav.iscanner.domain.model.CameraResolutionPreset
import `in`.satishyadav.iscanner.domain.model.CaptureMode
import `in`.satishyadav.iscanner.domain.model.NormalizedPoint
import `in`.satishyadav.iscanner.domain.model.ScannerSettings
import java.io.File
import java.util.UUID
import java.util.concurrent.Executors
import kotlin.math.abs

private val HUD_COFFEE_BG = Color(0xCC18110D)
private val HUD_GOLD = Color(0xFFDFB48C)
private val HUD_LATTE = Color(0xFFFAF4EE)
private val HUD_GREEN = Color(0xFF4CAF50)

@Composable
fun S2CameraScannerScreen(
    captureMode: CaptureMode,
    scannerSettings: ScannerSettings,
    perspectiveWarper: PerspectiveWarper,
    batchThumbnails: List<String>,
    idCardSession: IdCardSessionState,
    isWideScreen: Boolean,
    onSelectCaptureMode: (CaptureMode) -> Unit,
    onUpdateResolution: (CameraResolutionPreset) -> Unit,
    onToggleGridLines: (Boolean) -> Unit,
    onToggleCaptureSound: (Boolean) -> Unit,
    onPhotoCaptured: (filePath: String, detectedQuad: List<NormalizedPoint>, autoTilt: Boolean) -> Unit,
    onFinishBatch: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        )
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasCameraPermission = granted
    }

    LaunchedEffect(Unit) {
        if (!hasCameraPermission) {
            permissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    var autoTiltEnabled by remember { mutableStateOf(true) }
    var levelerEnabled by remember { mutableStateOf(false) }
    var autoCaptureEnabled by remember { mutableStateOf(false) }
    var flashMode by remember { mutableIntStateOf(ImageCapture.FLASH_MODE_AUTO) }
    var showCameraSettings by remember { mutableStateOf(false) }
    var isCapturing by remember { mutableStateOf(false) }

    val liveQuadState = remember { mutableStateOf(perspectiveWarper.fallbackQuad()) }
    val steadyProgressState = remember { mutableFloatStateOf(0f) }
    var lastAutoCaptureMs by remember { mutableLongStateOf(0L) }

    val sensorObserver = remember(context) { DeviceLevelSensorObserver(context.applicationContext) }
    val tiltStateHolder = if (levelerEnabled) {
        sensorObserver.observeTilt().collectAsStateWithLifecycle(initialValue = DeviceTiltState())
    } else {
        remember { mutableStateOf(DeviceTiltState()) }
    }
    val isDeviceLevel by remember {
        derivedStateOf { tiltStateHolder.value.isLevel }
    }

    val shutterSound = remember {
        MediaActionSound().apply {
            runCatching { load(MediaActionSound.SHUTTER_CLICK) }
        }
    }
    DisposableEffect(Unit) {
        onDispose { runCatching { shutterSound.release() } }
    }

    val analysisExecutor = remember { Executors.newSingleThreadExecutor() }
    DisposableEffect(Unit) {
        onDispose { analysisExecutor.shutdown() }
    }

    var imageCaptureRef by remember { mutableStateOf<ImageCapture?>(null) }

    fun triggerCapture() {
        val imageCapture = imageCaptureRef ?: return
        if (isCapturing) return
        isCapturing = true

        if (scannerSettings.captureSoundEnabled) {
            runCatching { shutterSound.play(MediaActionSound.SHUTTER_CLICK) }
        }

        val draftDir = File(context.cacheDir, "draft_captures").apply { mkdirs() }
        val outputFile = File(draftDir, "scan_${UUID.randomUUID()}.jpg")
        val outputOptions = ImageCapture.OutputFileOptions.Builder(outputFile).build()
        val capturedQuad = liveQuadState.value

        imageCapture.takePicture(
            outputOptions,
            ContextCompat.getMainExecutor(context),
            object : ImageCapture.OnImageSavedCallback {
                override fun onImageSaved(outputFileResults: ImageCapture.OutputFileResults) {
                    isCapturing = false
                    steadyProgressState.floatValue = 0f
                    onPhotoCaptured(outputFile.absolutePath, capturedQuad, autoTiltEnabled)
                }

                override fun onError(exception: ImageCaptureException) {
                    isCapturing = false
                }
            }
        )
    }

    // Trigger auto-capture when steadyProgress reaches 1f
    val isSteadyReady by remember {
        derivedStateOf { steadyProgressState.floatValue >= 1f }
    }
    LaunchedEffect(isSteadyReady, autoCaptureEnabled) {
        val now = System.currentTimeMillis()
        if (autoCaptureEnabled && isSteadyReady && !isCapturing && now - lastAutoCaptureMs > 2_500L) {
            lastAutoCaptureMs = now
            triggerCapture()
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        if (hasCameraPermission) {
            // Full-bleed CameraX PreviewView in fast PERFORMANCE (SurfaceView) mode
            val previewView = remember {
                PreviewView(context).apply {
                    implementationMode = PreviewView.ImplementationMode.PERFORMANCE
                    scaleType = PreviewView.ScaleType.FILL_CENTER
                }
            }

            LaunchedEffect(flashMode) {
                imageCaptureRef?.flashMode = flashMode
            }

            DisposableEffect(
                lifecycleOwner,
                scannerSettings.cameraResolution
            ) {
                val cameraProviderFuture = ProcessCameraProvider.getInstance(context)
                val mainExecutor = ContextCompat.getMainExecutor(context)
                val listener = Runnable {
                    val cameraProvider = cameraProviderFuture.get()
                    val resolutionSelector = ResolutionSelector.Builder()
                        .setResolutionStrategy(
                            ResolutionStrategy(
                                Size(
                                    scannerSettings.cameraResolution.targetShortSidePx,
                                    (scannerSettings.cameraResolution.targetShortSidePx * 4) / 3
                                ),
                                ResolutionStrategy.FALLBACK_RULE_CLOSEST_HIGHER_THEN_LOWER
                            )
                        )
                        .build()

                    val preview = Preview.Builder()
                        .setResolutionSelector(resolutionSelector)
                        .build().also {
                            it.surfaceProvider = previewView.surfaceProvider
                        }

                    val capture = ImageCapture.Builder()
                        .setFlashMode(flashMode)
                        .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
                        .setResolutionSelector(resolutionSelector)
                        .build()
                    imageCaptureRef = capture

                    val analyzer = ImageAnalysis.Builder()
                        .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                        .build()
                        .also { analysis ->
                            var previousQuad = perspectiveWarper.fallbackQuad()
                            var steadyFrames = 0
                            var lastAnalyzedMs = 0L
                            analysis.setAnalyzer(analysisExecutor) { imageProxy ->
                                val now = android.os.SystemClock.elapsedRealtime()
                                if (now - lastAnalyzedMs < 95L) {
                                    imageProxy.close()
                                    return@setAnalyzer
                                }
                                lastAnalyzedMs = now
                                val detected = analyzeProxyQuad(imageProxy, perspectiveWarper)
                                val delta = quadMaxDelta(previousQuad, detected)
                                val isNotFallback = detected != perspectiveWarper.fallbackQuad()
                                if (isNotFallback && delta < 0.035f) {
                                    steadyFrames = (steadyFrames + 1).coerceAtMost(6)
                                } else {
                                    steadyFrames = (steadyFrames - 1).coerceAtLeast(0)
                                }
                                previousQuad = detected
                                val nextProgress = steadyFrames / 6f
                                mainExecutor.execute {
                                    liveQuadState.value = detected
                                    steadyProgressState.floatValue = nextProgress
                                }
                                imageProxy.close()
                            }
                        }

                    runCatching {
                        cameraProvider.unbindAll()
                        cameraProvider.bindToLifecycle(
                            lifecycleOwner,
                            CameraSelector.DEFAULT_BACK_CAMERA,
                            preview,
                            capture,
                            analyzer
                        )
                    }
                }

                cameraProviderFuture.addListener(listener, mainExecutor)
                onDispose {
                    runCatching { cameraProviderFuture.get().unbindAll() }
                }
            }

            AndroidView(
                factory = { previewView },
                modifier = Modifier.fillMaxSize()
            )

            // Real-time Green Quad + Grid + Animated Scan Line + Leveler HUD (draw-phase only)
            CameraHudOverlayCanvas(
                quadProvider = { liveQuadState.value },
                showGrid = scannerSettings.showGridLines,
                levelerEnabled = levelerEnabled,
                tiltProvider = { tiltStateHolder.value },
                modifier = Modifier.fillMaxSize()
            )
        } else {
            // Permission rationale state
            Column(
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(28.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.PhotoCamera,
                    contentDescription = null,
                    tint = HUD_GOLD,
                    modifier = Modifier.size(56.dp)
                )
                Text(
                    text = "Camera Permission Needed",
                    style = MaterialTheme.typography.titleLarge,
                    color = HUD_LATTE
                )
                Text(
                    text = "iScanner only requests CAMERA permission for offline scanning—zero internet access.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = HUD_GOLD
                )
                Button(onClick = { permissionLauncher.launch(Manifest.permission.CAMERA) }) {
                    Text("Grant Camera Access")
                }
            }
        }

        // Top Bar (TB) from left to right: Auto-Tilt, Leveler, Camera-with-Auto, Flash, Camera Settings
        Surface(
            color = HUD_COFFEE_BG,
            shape = RoundedCornerShape(24.dp),
            border = BorderStroke(1.dp, HUD_GOLD.copy(alpha = 0.25f)),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(horizontal = 12.dp, vertical = 10.dp)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // 1. Auto-Tilt toggle icon
                HudIconToggle(
                    icon = Icons.Outlined.CropRotate,
                    contentDescription = "Auto-Tilt skew correction",
                    active = autoTiltEnabled,
                    onClick = { autoTiltEnabled = !autoTiltEnabled }
                )

                // 2. Leveler toggle icon
                HudIconToggle(
                    icon = Icons.Outlined.Adjust,
                    contentDescription = "Gyroscope Leveler HUD",
                    active = levelerEnabled,
                    activeTint = if (isDeviceLevel) HUD_GREEN else HUD_GOLD,
                    onClick = { levelerEnabled = !levelerEnabled }
                )

                // 3. Camera-with-Auto shutter icon
                HudIconToggle(
                    icon = Icons.Outlined.CameraEnhance,
                    contentDescription = "Auto-Capture steady frame",
                    active = autoCaptureEnabled,
                    onClick = { autoCaptureEnabled = !autoCaptureEnabled }
                )

                // 4. Flash On/Off/Auto toggle
                val flashIcon = when (flashMode) {
                    ImageCapture.FLASH_MODE_ON -> Icons.Outlined.FlashOn
                    ImageCapture.FLASH_MODE_OFF -> Icons.Outlined.FlashOff
                    else -> Icons.Outlined.FlashAuto
                }
                HudIconToggle(
                    icon = flashIcon,
                    contentDescription = "Toggle Flash",
                    active = flashMode != ImageCapture.FLASH_MODE_OFF,
                    onClick = {
                        flashMode = when (flashMode) {
                            ImageCapture.FLASH_MODE_AUTO -> ImageCapture.FLASH_MODE_ON
                            ImageCapture.FLASH_MODE_ON -> ImageCapture.FLASH_MODE_OFF
                            else -> ImageCapture.FLASH_MODE_AUTO
                        }
                    }
                )

                // 5. Camera Settings icon
                HudIconToggle(
                    icon = Icons.Outlined.Tune,
                    contentDescription = "Camera Settings",
                    active = showCameraSettings,
                    onClick = { showCameraSettings = true }
                )
            }
        }

        // Floating Back & ID/Passport Guidance Banner below Top Bar
        Column(
            modifier = Modifier
                .align(Alignment.TopStart)
                .statusBarsPadding()
                .padding(start = 14.dp, top = 74.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Surface(
                color = HUD_COFFEE_BG,
                shape = CircleShape,
                modifier = Modifier.clickable(onClick = onBack)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                    contentDescription = "Back to My Docs",
                    tint = HUD_LATTE,
                    modifier = Modifier.padding(10.dp)
                )
            }

            if (captureMode == CaptureMode.ID_CARD || captureMode == CaptureMode.PASSPORT) {
                Surface(
                    color = HUD_COFFEE_BG,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, HUD_GOLD.copy(alpha = 0.5f))
                ) {
                    Text(
                        text = idCardSession.guidanceLabel,
                        style = MaterialTheme.typography.labelMedium,
                        color = HUD_LATTE,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }
        }

        if (isWideScreen) {
            // Landscape HUD dock on right edge
            Surface(
                color = HUD_COFFEE_BG,
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .fillMaxHeight()
                    .width(196.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .navigationBarsPadding()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.SpaceBetween,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    BatchThumbnailPill(
                        captureMode = captureMode,
                        batchThumbnails = batchThumbnails,
                        onFinishBatch = onFinishBatch
                    )

                    ShutterButton(
                        isCapturing = isCapturing,
                        autoCaptureEnabled = autoCaptureEnabled,
                        steadyProgressProvider = { steadyProgressState.floatValue },
                        enabled = hasCameraPermission,
                        onClick = { triggerCapture() }
                    )

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        CaptureModeRow(
                            selectedMode = captureMode,
                            onSelectMode = onSelectCaptureMode,
                            vertical = true
                        )
                    }
                }
            }
        } else {
            // Portrait Bottom HUD + 4-mode Bottom Bar
            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .background(HUD_COFFEE_BG)
                    .navigationBarsPadding()
                    .padding(horizontal = 12.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    Box(modifier = Modifier.align(Alignment.CenterStart)) {
                        BatchThumbnailPill(
                            captureMode = captureMode,
                            batchThumbnails = batchThumbnails,
                            onFinishBatch = onFinishBatch
                        )
                    }

                    Box(modifier = Modifier.align(Alignment.Center)) {
                        ShutterButton(
                            isCapturing = isCapturing,
                            autoCaptureEnabled = autoCaptureEnabled,
                            steadyProgressProvider = { steadyProgressState.floatValue },
                            enabled = hasCameraPermission,
                            onClick = { triggerCapture() }
                        )
                    }
                }

                // Bottom Bar (BB): 4 mode selector buttons ("Single", "Batch", "ID Card", "Passport")
                CaptureModeRow(
                    selectedMode = captureMode,
                    onSelectMode = onSelectCaptureMode,
                    vertical = false
                )
            }
        }
    }

    if (showCameraSettings) {
        CameraSettingsDialog(
            settings = scannerSettings,
            onUpdateResolution = onUpdateResolution,
            onToggleGridLines = onToggleGridLines,
            onToggleCaptureSound = onToggleCaptureSound,
            onDismiss = { showCameraSettings = false }
        )
    }
}

@Composable
private fun HudIconToggle(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    active: Boolean,
    activeTint: Color = HUD_GOLD,
    onClick: () -> Unit
) {
    IconButton(
        onClick = onClick,
        modifier = Modifier
            .size(40.dp)
            .clip(CircleShape)
            .background(if (active) activeTint.copy(alpha = 0.22f) else Color.Transparent)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = if (active) activeTint else HUD_LATTE.copy(alpha = 0.80f),
            modifier = Modifier.size(21.dp)
        )
    }
}

@Composable
private fun ShutterButton(
    isCapturing: Boolean,
    autoCaptureEnabled: Boolean,
    steadyProgressProvider: () -> Float,
    enabled: Boolean,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(74.dp)
            .clip(CircleShape)
            .clickable(enabled = enabled && !isCapturing, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawCircle(
                color = HUD_LATTE.copy(alpha = 0.35f),
                style = Stroke(width = 4.dp.toPx())
            )
            val progress = steadyProgressProvider()
            if (autoCaptureEnabled && progress > 0f) {
                drawArc(
                    color = HUD_GREEN,
                    startAngle = -90f,
                    sweepAngle = 360f * progress,
                    useCenter = false,
                    style = Stroke(width = 5.dp.toPx(), cap = StrokeCap.Round)
                )
            }
        }
        Box(
            modifier = Modifier
                .size(56.dp)
                .clip(CircleShape)
                .background(if (isCapturing) HUD_GOLD else HUD_LATTE)
        )
    }
}

@Composable
private fun BatchThumbnailPill(
    captureMode: CaptureMode,
    batchThumbnails: List<String>,
    onFinishBatch: () -> Unit
) {
    if (captureMode != CaptureMode.BATCH || batchThumbnails.isEmpty()) return

    val latestPath = batchThumbnails.last()
    val thumbBitmap = remember(latestPath) {
        runCatching {
            val opts = BitmapFactory.Options().apply { inSampleSize = 8 }
            BitmapFactory.decodeFile(latestPath, opts)
        }.getOrNull()
    }

    Surface(
        color = Color(0xEE261B14),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, HUD_GOLD),
        modifier = Modifier.clickable(onClick = onFinishBatch)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (thumbBitmap != null) {
                Image(
                    bitmap = thumbBitmap.asImageBitmap(),
                    contentDescription = "Batch thumbnail",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(8.dp))
                )
            }
            Text(
                text = "${batchThumbnails.size}",
                style = MaterialTheme.typography.titleMedium,
                color = HUD_LATTE
            )
            Icon(
                imageVector = Icons.Outlined.Check,
                contentDescription = "Finish batch",
                tint = HUD_GREEN,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
private fun CaptureModeRow(
    selectedMode: CaptureMode,
    onSelectMode: (CaptureMode) -> Unit,
    vertical: Boolean
) {
    val modes = listOf(
        CaptureMode.SINGLE to "Single",
        CaptureMode.BATCH to "Batch",
        CaptureMode.ID_CARD to "ID Card",
        CaptureMode.PASSPORT to "Passport"
    )

    if (vertical) {
        modes.forEach { (mode, label) ->
            val selected = selectedMode == mode
            Surface(
                color = if (selected) HUD_GOLD else Color.Transparent,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onSelectMode(mode) }
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    color = if (selected) Color(0xFF18110D) else HUD_LATTE,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                )
            }
        }
    } else {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            modes.forEach { (mode, label) ->
                val selected = selectedMode == mode
                Surface(
                    color = if (selected) HUD_GOLD else Color.Transparent,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.clickable { onSelectMode(mode) }
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        color = if (selected) Color(0xFF18110D) else HUD_LATTE,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun CameraHudOverlayCanvas(
    quadProvider: () -> List<NormalizedPoint>,
    showGrid: Boolean,
    levelerEnabled: Boolean,
    tiltProvider: () -> DeviceTiltState,
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "scan_line")
    val scanProgress by transition.animateFloat(
        initialValue = 0.14f,
        targetValue = 0.86f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2200, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "scan_y"
    )

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val quad = quadProvider()

        // Rule-of-thirds grid lines
        if (showGrid) {
            val gridColor = HUD_LATTE.copy(alpha = 0.25f)
            drawLine(gridColor, Offset(w / 3f, 0f), Offset(w / 3f, h), strokeWidth = 1.dp.toPx())
            drawLine(gridColor, Offset(2 * w / 3f, 0f), Offset(2 * w / 3f, h), strokeWidth = 1.dp.toPx())
            drawLine(gridColor, Offset(0f, h / 3f), Offset(w, h / 3f), strokeWidth = 1.dp.toPx())
            drawLine(gridColor, Offset(0f, 2 * h / 3f), Offset(w, 2 * h / 3f), strokeWidth = 1.dp.toPx())
        }

        // Real-time green quadrilateral document boundary tracking
        if (quad.size == 4) {
            val path = Path().apply {
                moveTo(quad[0].x * w, quad[0].y * h)
                lineTo(quad[1].x * w, quad[1].y * h)
                lineTo(quad[2].x * w, quad[2].y * h)
                lineTo(quad[3].x * w, quad[3].y * h)
                close()
            }
            drawPath(path, color = HUD_GREEN.copy(alpha = 0.12f))
            drawPath(path, color = HUD_GREEN, style = Stroke(width = 2.5.dp.toPx()))
            quad.forEach { pt ->
                drawCircle(
                    color = HUD_GREEN,
                    radius = 5.dp.toPx(),
                    center = Offset(pt.x * w, pt.y * h)
                )
            }
        }

        // Animated scan-line guide
        val laserY = h * scanProgress
        drawLine(
            color = HUD_GOLD.copy(alpha = 0.65f),
            start = Offset(w * 0.10f, laserY),
            end = Offset(w * 0.90f, laserY),
            strokeWidth = 2.dp.toPx(),
            cap = StrokeCap.Round
        )

        // Live gyroscope pitch/roll bubble & crosshair HUD
        if (levelerEnabled) {
            val tiltState = tiltProvider()
            val center = Offset(w * 0.5f, h * 0.5f)
            val ringRadius = 38.dp.toPx()
            val hudColor = if (tiltState.isLevel) HUD_GREEN else HUD_GOLD

            drawCircle(
                color = hudColor,
                radius = ringRadius,
                center = center,
                style = Stroke(width = 2.dp.toPx())
            )
            // Crosshair
            drawLine(
                color = hudColor.copy(alpha = 0.7f),
                start = Offset(center.x - ringRadius * 1.3f, center.y),
                end = Offset(center.x + ringRadius * 1.3f, center.y),
                strokeWidth = 1.5.dp.toPx()
            )
            drawLine(
                color = hudColor.copy(alpha = 0.7f),
                start = Offset(center.x, center.y - ringRadius * 1.3f),
                end = Offset(center.x, center.y + ringRadius * 1.3f),
                strokeWidth = 1.5.dp.toPx()
            )

            // Bubble offset proportional to roll & pitch
            val offsetX = (tiltState.rollDegrees / 20f).coerceIn(-1f, 1f) * (ringRadius * 0.75f)
            val offsetY = (tiltState.pitchDegrees / 20f).coerceIn(-1f, 1f) * (ringRadius * 0.75f)
            drawCircle(
                color = hudColor.copy(alpha = 0.85f),
                radius = 9.dp.toPx(),
                center = Offset(center.x + offsetX, center.y + offsetY)
            )
        }
    }
}

@Composable
private fun CameraSettingsDialog(
    settings: ScannerSettings,
    onUpdateResolution: (CameraResolutionPreset) -> Unit,
    onToggleGridLines: (Boolean) -> Unit,
    onToggleCaptureSound: (Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Camera Settings") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Camera Resolution", style = MaterialTheme.typography.labelMedium)
                CameraResolutionPreset.entries.forEach { preset ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onUpdateResolution(preset) },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = settings.cameraResolution == preset,
                            onClick = { onUpdateResolution(preset) }
                        )
                        Text("${preset.label} (${preset.targetShortSidePx}p)")
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Grid lines")
                    Switch(
                        checked = settings.showGridLines,
                        onCheckedChange = onToggleGridLines
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Capture sound")
                    Switch(
                        checked = settings.captureSoundEnabled,
                        onCheckedChange = onToggleCaptureSound
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Done") }
        }
    )
}

private fun analyzeProxyQuad(
    imageProxy: ImageProxy,
    warper: PerspectiveWarper
): List<NormalizedPoint> {
    val plane = imageProxy.planes.firstOrNull() ?: return warper.fallbackQuad()
    val width = imageProxy.width
    val height = imageProxy.height
    val rowStride = plane.rowStride
    val buffer = plane.buffer

    val targetW = 96
    val targetH = 128
    val luma = IntArray(targetW * targetH)
    val rotation = imageProxy.imageInfo.rotationDegrees

    for (ty in 0 until targetH) {
        val ny = ty.toFloat() / (targetH - 1)
        for (tx in 0 until targetW) {
            val nx = tx.toFloat() / (targetW - 1)
            val sx: Int
            val sy: Int
            when (rotation) {
                90 -> {
                    sx = (ny * (width - 1)).toInt()
                    sy = ((1f - nx) * (height - 1)).toInt()
                }
                180 -> {
                    sx = ((1f - nx) * (width - 1)).toInt()
                    sy = ((1f - ny) * (height - 1)).toInt()
                }
                270 -> {
                    sx = ((1f - ny) * (width - 1)).toInt()
                    sy = (nx * (height - 1)).toInt()
                }
                else -> {
                    sx = (nx * (width - 1)).toInt()
                    sy = (ny * (height - 1)).toInt()
                }
            }
            val idx = sy.coerceIn(0, height - 1) * rowStride + sx.coerceIn(0, width - 1)
            luma[ty * targetW + tx] = buffer.get(idx).toInt() and 0xFF
        }
    }
    return warper.detectQuadFromLuma(luma, targetW, targetH)
}

private fun quadMaxDelta(a: List<NormalizedPoint>, b: List<NormalizedPoint>): Float {
    if (a.size != 4 || b.size != 4) return 1f
    var maxD = 0f
    for (i in 0 until 4) {
        maxD = maxOf(maxD, abs(a[i].x - b[i].x), abs(a[i].y - b[i].y))
    }
    return maxD
}
