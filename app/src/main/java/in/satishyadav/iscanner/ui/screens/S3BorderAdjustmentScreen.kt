package `in`.satishyadav.iscanner.ui.screens

import android.graphics.Bitmap
import android.graphics.Matrix
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.RotateLeft
import androidx.compose.material.icons.automirrored.outlined.RotateRight
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.CropFree
import androidx.compose.material.icons.outlined.Replay
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import `in`.satishyadav.iscanner.domain.imaging.PerspectiveWarper
import `in`.satishyadav.iscanner.domain.model.NormalizedPoint
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private val FULL_FRAME_QUAD = listOf(
    NormalizedPoint(0f, 0f),
    NormalizedPoint(1f, 0f),
    NormalizedPoint(1f, 1f),
    NormalizedPoint(0f, 1f)
)

private val BORDER_GREEN = Color(0xFF4CAF50)
private val LOUPE_GOLD = Color(0xFFDFB48C)

private sealed interface DragTarget {
    data class Corner(val index: Int) : DragTarget
    data class EdgeMidpoint(val index: Int) : DragTarget
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun S3BorderAdjustmentScreen(
    rawImagePath: String,
    initialQuad: List<NormalizedPoint>,
    pageIndicator: String?,
    perspectiveWarper: PerspectiveWarper,
    isWideScreen: Boolean,
    isProcessing: Boolean,
    onConfirm: (quad: List<NormalizedPoint>, rotationDegrees: Int) -> Unit,
    onRetake: () -> Unit,
    modifier: Modifier = Modifier
) {
    var rotationDegrees by remember(rawImagePath) { mutableIntStateOf(0) }
    var autoDetectedQuad by remember(rawImagePath, initialQuad) {
        mutableStateOf(if (initialQuad.size == 4) initialQuad else perspectiveWarper.fallbackQuad())
    }
    var activeQuad by remember(rawImagePath, initialQuad) {
        mutableStateOf(if (initialQuad.size == 4) initialQuad else perspectiveWarper.fallbackQuad())
    }
    var isFullFrame by remember(rawImagePath) { mutableStateOf(false) }

    var baseBitmap by remember(rawImagePath) { mutableStateOf<Bitmap?>(null) }
    var displayBitmap by remember(rawImagePath) { mutableStateOf<Bitmap?>(null) }

    LaunchedEffect(rawImagePath) {
        val decoded = withContext(Dispatchers.IO) {
            perspectiveWarper.decodeNormalizedBitmap(rawImagePath, maxDimensionPx = 1440)
        }
        baseBitmap = decoded
        if (decoded != null && initialQuad.isEmpty()) {
            val detected = withContext(Dispatchers.IO) {
                perspectiveWarper.detectDocumentQuad(decoded)
            }
            autoDetectedQuad = detected
            activeQuad = detected
        }
    }

    LaunchedEffect(baseBitmap, rotationDegrees) {
        val src = baseBitmap ?: return@LaunchedEffect
        displayBitmap = withContext(Dispatchers.Default) {
            if (rotationDegrees == 0) {
                src
            } else {
                val matrix = Matrix().apply { postRotate(rotationDegrees.toFloat()) }
                Bitmap.createBitmap(src, 0, 0, src.width, src.height, matrix, true)
            }
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = Color(0xFF120C09),
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "Border Adjustment",
                            style = MaterialTheme.typography.titleLarge,
                            color = Color(0xFFFAF4EE)
                        )
                        pageIndicator?.let {
                            Text(
                                text = it,
                                style = MaterialTheme.typography.labelMedium,
                                color = LOUPE_GOLD
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                    containerColor = Color(0xFF18110D)
                )
            )
        },
        bottomBar = {
            if (!isWideScreen) {
                S3BottomActionBar(
                    isFullFrame = isFullFrame,
                    isProcessing = isProcessing,
                    onToggleAutoFull = {
                        if (isFullFrame) {
                            activeQuad = autoDetectedQuad
                            isFullFrame = false
                        } else {
                            activeQuad = FULL_FRAME_QUAD
                            isFullFrame = true
                        }
                    },
                    onRotateLeft = {
                        rotationDegrees = (rotationDegrees + 270) % 360
                        activeQuad = rotateQuadCcw(activeQuad)
                        autoDetectedQuad = rotateQuadCcw(autoDetectedQuad)
                    },
                    onRotateRight = {
                        rotationDegrees = (rotationDegrees + 90) % 360
                        activeQuad = rotateQuadCw(activeQuad)
                        autoDetectedQuad = rotateQuadCw(autoDetectedQuad)
                    },
                    onConfirm = { onConfirm(activeQuad, rotationDegrees) },
                    onRetake = onRetake
                )
            }
        }
    ) { innerPadding ->
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .padding(12.dp),
                contentAlignment = Alignment.Center
            ) {
                val bmp = displayBitmap
                if (bmp == null) {
                    CircularProgressIndicator(color = LOUPE_GOLD)
                } else {
                    InteractiveBorderCanvas(
                        bitmap = bmp,
                        quad = activeQuad,
                        onQuadChanged = {
                            activeQuad = it
                            isFullFrame = false
                        },
                        modifier = Modifier.fillMaxSize()
                    )
                }

                if (isProcessing) {
                    Surface(
                        color = Color(0xCC18110D),
                        shape = CircleShape
                    ) {
                        CircularProgressIndicator(
                            color = LOUPE_GOLD,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
            }

            if (isWideScreen) {
                S3SideActionRail(
                    isFullFrame = isFullFrame,
                    isProcessing = isProcessing,
                    onToggleAutoFull = {
                        if (isFullFrame) {
                            activeQuad = autoDetectedQuad
                            isFullFrame = false
                        } else {
                            activeQuad = FULL_FRAME_QUAD
                            isFullFrame = true
                        }
                    },
                    onRotateLeft = {
                        rotationDegrees = (rotationDegrees + 270) % 360
                        activeQuad = rotateQuadCcw(activeQuad)
                        autoDetectedQuad = rotateQuadCcw(autoDetectedQuad)
                    },
                    onRotateRight = {
                        rotationDegrees = (rotationDegrees + 90) % 360
                        activeQuad = rotateQuadCw(activeQuad)
                        autoDetectedQuad = rotateQuadCw(autoDetectedQuad)
                    },
                    onConfirm = { onConfirm(activeQuad, rotationDegrees) },
                    onRetake = onRetake
                )
            }
        }
    }
}

@Composable
private fun InteractiveBorderCanvas(
    bitmap: Bitmap,
    quad: List<NormalizedPoint>,
    onQuadChanged: (List<NormalizedPoint>) -> Unit,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    val touchSlopPx = with(density) { 48.dp.toPx() }
    val loupeRadiusPx = with(density) { 54.dp.toPx() }
    val loupeOffsetPx = with(density) { 108.dp.toPx() }

    var canvasSize by remember { mutableStateOf(IntSize.Zero) }
    var localQuad by remember { mutableStateOf(quad) }
    var isDragging by remember { mutableStateOf(false) }
    var dragTarget by remember { mutableStateOf<DragTarget?>(null) }
    var grabOffset by remember { mutableStateOf(Offset.Zero) }
    var edgeStartQuad by remember { mutableStateOf(quad) }
    var edgeStartPointer by remember { mutableStateOf(Offset.Zero) }
    var activeFocusNorm by remember { mutableStateOf<NormalizedPoint?>(null) }
    var activeFingerPos by remember { mutableStateOf<Offset?>(null) }

    val latestOnQuadChanged by rememberUpdatedState(onQuadChanged)

    LaunchedEffect(quad) {
        if (!isDragging) {
            localQuad = quad
        }
    }

    val imageBitmap = remember(bitmap) { bitmap.asImageBitmap() }

    val imageRect = remember(canvasSize, bitmap.width, bitmap.height) {
        if (canvasSize.width == 0 || canvasSize.height == 0) {
            Rect.Zero
        } else {
            val scale = min(
                canvasSize.width.toFloat() / bitmap.width.coerceAtLeast(1),
                canvasSize.height.toFloat() / bitmap.height.coerceAtLeast(1)
            )
            val drawW = bitmap.width * scale
            val drawH = bitmap.height * scale
            val left = (canvasSize.width - drawW) * 0.5f
            val top = (canvasSize.height - drawH) * 0.5f
            Rect(left, top, left + drawW, top + drawH)
        }
    }

    fun toCanvasOffset(pt: NormalizedPoint): Offset = Offset(
        x = imageRect.left + pt.x * imageRect.width,
        y = imageRect.top + pt.y * imageRect.height
    )

    Canvas(
        modifier = modifier
            .onSizeChanged { canvasSize = it }
            .pointerInput(imageRect) {
                detectDragGestures(
                    onDragStart = { start ->
                        if (imageRect.width <= 1f || imageRect.height <= 1f) return@detectDragGestures
                        val active = localQuad
                        val corners = active.map(::toCanvasOffset)
                        val midpoints = (0 until 4).map { idx ->
                            val a = corners[idx]
                            val b = corners[(idx + 1) % 4]
                            Offset((a.x + b.x) * 0.5f, (a.y + b.y) * 0.5f)
                        }

                        val nearestCorner = corners.withIndex().minByOrNull {
                            hypot(it.value.x - start.x, it.value.y - start.y)
                        }
                        val nearestEdge = midpoints.withIndex().minByOrNull {
                            hypot(it.value.x - start.x, it.value.y - start.y)
                        }

                        val cornerDist = nearestCorner?.let {
                            hypot(it.value.x - start.x, it.value.y - start.y)
                        } ?: Float.MAX_VALUE
                        val edgeDist = nearestEdge?.let {
                            hypot(it.value.x - start.x, it.value.y - start.y)
                        } ?: Float.MAX_VALUE

                        when {
                            cornerDist <= touchSlopPx && cornerDist <= edgeDist * 1.15f -> {
                                val idx = nearestCorner!!.index
                                isDragging = true
                                dragTarget = DragTarget.Corner(idx)
                                grabOffset = corners[idx] - start
                                activeFocusNorm = active[idx]
                                activeFingerPos = corners[idx]
                            }

                            edgeDist <= touchSlopPx -> {
                                val idx = nearestEdge!!.index
                                isDragging = true
                                dragTarget = DragTarget.EdgeMidpoint(idx)
                                edgeStartQuad = active
                                edgeStartPointer = start
                                val p0 = active[idx]
                                val p1 = active[(idx + 1) % 4]
                                activeFocusNorm = NormalizedPoint((p0.x + p1.x) * 0.5f, (p0.y + p1.y) * 0.5f)
                                activeFingerPos = midpoints[idx]
                            }

                            else -> {
                                isDragging = false
                                dragTarget = null
                                activeFocusNorm = null
                                activeFingerPos = null
                            }
                        }
                    },
                    onDrag = { change, _ ->
                        val target = dragTarget ?: return@detectDragGestures
                        if (imageRect.width <= 1f || imageRect.height <= 1f) return@detectDragGestures
                        change.consume()

                        val updated = localQuad.toMutableList()
                        when (target) {
                            is DragTarget.Corner -> {
                                val adjusted = change.position + grabOffset
                                val nextPt = NormalizedPoint(
                                    x = ((adjusted.x - imageRect.left) / imageRect.width).coerceIn(0f, 1f),
                                    y = ((adjusted.y - imageRect.top) / imageRect.height).coerceIn(0f, 1f)
                                )
                                updated[target.index] = nextPt
                                activeFocusNorm = nextPt
                                activeFingerPos = toCanvasOffset(nextPt)
                            }

                            is DragTarget.EdgeMidpoint -> {
                                val dx = (change.position.x - edgeStartPointer.x) / imageRect.width
                                val dy = (change.position.y - edgeStartPointer.y) / imageRect.height
                                val idxA = target.index
                                val idxB = (target.index + 1) % 4
                                val baseA = edgeStartQuad[idxA]
                                val baseB = edgeStartQuad[idxB]
                                val newA = NormalizedPoint(
                                    x = (baseA.x + dx).coerceIn(0f, 1f),
                                    y = (baseA.y + dy).coerceIn(0f, 1f)
                                )
                                val newB = NormalizedPoint(
                                    x = (baseB.x + dx).coerceIn(0f, 1f),
                                    y = (baseB.y + dy).coerceIn(0f, 1f)
                                )
                                updated[idxA] = newA
                                updated[idxB] = newB
                                val mid = NormalizedPoint((newA.x + newB.x) * 0.5f, (newA.y + newB.y) * 0.5f)
                                activeFocusNorm = mid
                                activeFingerPos = toCanvasOffset(mid)
                            }
                        }

                        localQuad = updated
                        latestOnQuadChanged(updated)
                    },
                    onDragEnd = {
                        isDragging = false
                        dragTarget = null
                        activeFocusNorm = null
                        activeFingerPos = null
                    },
                    onDragCancel = {
                        isDragging = false
                        dragTarget = null
                        activeFocusNorm = null
                        activeFingerPos = null
                    }
                )
            }
    ) {
        if (imageRect.width <= 1f || imageRect.height <= 1f) return@Canvas

        // Draw fitted photo
        drawImage(
            image = imageBitmap,
            dstOffset = IntOffset(imageRect.left.roundToInt(), imageRect.top.roundToInt()),
            dstSize = IntSize(imageRect.width.roundToInt(), imageRect.height.roundToInt())
        )

        val corners = localQuad.map(::toCanvasOffset)
        val quadPath = Path().apply {
            moveTo(corners[0].x, corners[0].y)
            lineTo(corners[1].x, corners[1].y)
            lineTo(corners[2].x, corners[2].y)
            lineTo(corners[3].x, corners[3].y)
            close()
        }

        // Scrim outside scannable area + translucent green polygon inside
        val scrimPath = Path().apply {
            fillType = PathFillType.EvenOdd
            addRect(imageRect)
            addPath(quadPath)
        }
        drawPath(scrimPath, color = Color(0x88000000))
        drawPath(quadPath, color = BORDER_GREEN.copy(alpha = 0.16f))
        drawPath(quadPath, color = BORDER_GREEN, style = Stroke(width = 2.5.dp.toPx()))

        // 4 edge midpoint handles
        for (i in 0 until 4) {
            val a = corners[i]
            val b = corners[(i + 1) % 4]
            val mid = Offset((a.x + b.x) * 0.5f, (a.y + b.y) * 0.5f)
            drawCircle(color = Color.White, radius = 7.dp.toPx(), center = mid)
            drawCircle(
                color = BORDER_GREEN,
                radius = 7.dp.toPx(),
                center = mid,
                style = Stroke(width = 2.dp.toPx())
            )
        }

        // 4 corner handles
        corners.forEach { corner ->
            drawCircle(color = BORDER_GREEN, radius = 10.dp.toPx(), center = corner)
            drawCircle(
                color = Color.White,
                radius = 10.dp.toPx(),
                center = corner,
                style = Stroke(width = 2.5.dp.toPx())
            )
        }

        // 2.5x Circular Magnifying Loupe near active finger
        val focusNorm = activeFocusNorm
        val finger = activeFingerPos
        if (focusNorm != null && finger != null) {
            val loupeY = if (finger.y - loupeOffsetPx - loupeRadiusPx > 8f) {
                finger.y - loupeOffsetPx
            } else {
                finger.y + loupeOffsetPx
            }
            val loupeCenter = Offset(
                x = finger.x.coerceIn(loupeRadiusPx + 8f, size.width - loupeRadiusPx - 8f),
                y = loupeY.coerceIn(loupeRadiusPx + 8f, size.height - loupeRadiusPx - 8f)
            )

            val zoomScale = 2.5f
            val srcCenterX = (focusNorm.x * bitmap.width).roundToInt()
            val srcCenterY = (focusNorm.y * bitmap.height).roundToInt()
            val displayToSrcRatio = bitmap.width / imageRect.width.coerceAtLeast(1f)
            val srcRadius = ((loupeRadiusPx / zoomScale) * displayToSrcRatio).roundToInt().coerceAtLeast(16)

            val srcLeft = (srcCenterX - srcRadius).coerceIn(0, (bitmap.width - 2).coerceAtLeast(0))
            val srcTop = (srcCenterY - srcRadius).coerceIn(0, (bitmap.height - 2).coerceAtLeast(0))
            val srcRight = (srcCenterX + srcRadius).coerceIn(srcLeft + 1, bitmap.width)
            val srcBottom = (srcCenterY + srcRadius).coerceIn(srcTop + 1, bitmap.height)

            val clipCircle = Path().apply {
                addOval(
                    Rect(
                        loupeCenter.x - loupeRadiusPx,
                        loupeCenter.y - loupeRadiusPx,
                        loupeCenter.x + loupeRadiusPx,
                        loupeCenter.y + loupeRadiusPx
                    )
                )
            }

            clipPath(clipCircle) {
                drawRect(
                    color = Color.Black,
                    topLeft = Offset(loupeCenter.x - loupeRadiusPx, loupeCenter.y - loupeRadiusPx),
                    size = Size(loupeRadiusPx * 2f, loupeRadiusPx * 2f)
                )
                drawImage(
                    image = imageBitmap,
                    srcOffset = IntOffset(srcLeft, srcTop),
                    srcSize = IntSize((srcRight - srcLeft).coerceAtLeast(1), (srcBottom - srcTop).coerceAtLeast(1)),
                    dstOffset = IntOffset(
                        (loupeCenter.x - loupeRadiusPx).roundToInt(),
                        (loupeCenter.y - loupeRadiusPx).roundToInt()
                    ),
                    dstSize = IntSize((loupeRadiusPx * 2f).roundToInt(), (loupeRadiusPx * 2f).roundToInt())
                )
                // Crosshair inside 2.5x loupe
                drawLine(
                    color = BORDER_GREEN,
                    start = Offset(loupeCenter.x - 14.dp.toPx(), loupeCenter.y),
                    end = Offset(loupeCenter.x + 14.dp.toPx(), loupeCenter.y),
                    strokeWidth = 1.8.dp.toPx()
                )
                drawLine(
                    color = BORDER_GREEN,
                    start = Offset(loupeCenter.x, loupeCenter.y - 14.dp.toPx()),
                    end = Offset(loupeCenter.x, loupeCenter.y + 14.dp.toPx()),
                    strokeWidth = 1.8.dp.toPx()
                )
            }

            drawCircle(
                color = LOUPE_GOLD,
                radius = loupeRadiusPx,
                center = loupeCenter,
                style = Stroke(width = 3.dp.toPx())
            )
        }
    }
}

@Composable
private fun S3BottomActionBar(
    isFullFrame: Boolean,
    isProcessing: Boolean,
    onToggleAutoFull: () -> Unit,
    onRotateLeft: () -> Unit,
    onRotateRight: () -> Unit,
    onConfirm: () -> Unit,
    onRetake: () -> Unit
) {
    Surface(
        color = Color(0xFF18110D),
        border = BorderStroke(1.dp, Color(0xFF523E30))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 10.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            S3ActionIconButton(
                icon = Icons.Outlined.CropFree,
                label = if (isFullFrame) "Auto" else "Full",
                tint = LOUPE_GOLD,
                enabled = !isProcessing,
                onClick = onToggleAutoFull
            )
            S3ActionIconButton(
                icon = Icons.AutoMirrored.Outlined.RotateLeft,
                label = "-90°",
                tint = Color(0xFFFAF4EE),
                enabled = !isProcessing,
                onClick = onRotateLeft
            )
            S3ActionIconButton(
                icon = Icons.AutoMirrored.Outlined.RotateRight,
                label = "+90°",
                tint = Color(0xFFFAF4EE),
                enabled = !isProcessing,
                onClick = onRotateRight
            )
            S3ActionIconButton(
                icon = Icons.Outlined.Check,
                label = "Confirm",
                tint = BORDER_GREEN,
                enabled = !isProcessing,
                onClick = onConfirm
            )
            S3ActionIconButton(
                icon = Icons.Outlined.Replay,
                label = "Retake",
                tint = Color(0xFFEF9A9A),
                enabled = !isProcessing,
                onClick = onRetake
            )
        }
    }
}

@Composable
private fun S3SideActionRail(
    isFullFrame: Boolean,
    isProcessing: Boolean,
    onToggleAutoFull: () -> Unit,
    onRotateLeft: () -> Unit,
    onRotateRight: () -> Unit,
    onConfirm: () -> Unit,
    onRetake: () -> Unit
) {
    Surface(
        color = Color(0xFF18110D),
        border = BorderStroke(1.dp, Color(0xFF523E30)),
        modifier = Modifier.fillMaxHeight().width(96.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
                .padding(vertical = 12.dp),
            verticalArrangement = Arrangement.SpaceEvenly,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            S3ActionIconButton(
                icon = Icons.Outlined.CropFree,
                label = if (isFullFrame) "Auto" else "Full",
                tint = LOUPE_GOLD,
                enabled = !isProcessing,
                onClick = onToggleAutoFull
            )
            S3ActionIconButton(
                icon = Icons.AutoMirrored.Outlined.RotateLeft,
                label = "-90°",
                tint = Color(0xFFFAF4EE),
                enabled = !isProcessing,
                onClick = onRotateLeft
            )
            S3ActionIconButton(
                icon = Icons.AutoMirrored.Outlined.RotateRight,
                label = "+90°",
                tint = Color(0xFFFAF4EE),
                enabled = !isProcessing,
                onClick = onRotateRight
            )
            S3ActionIconButton(
                icon = Icons.Outlined.Check,
                label = "Confirm",
                tint = BORDER_GREEN,
                enabled = !isProcessing,
                onClick = onConfirm
            )
            S3ActionIconButton(
                icon = Icons.Outlined.Replay,
                label = "Retake",
                tint = Color(0xFFEF9A9A),
                enabled = !isProcessing,
                onClick = onRetake
            )
        }
    }
}

@Composable
private fun S3ActionIconButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    tint: Color,
    enabled: Boolean,
    onClick: () -> Unit
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        IconButton(onClick = onClick, enabled = enabled) {
            Icon(imageVector = icon, contentDescription = label, tint = tint)
        }
        Text(text = label, style = MaterialTheme.typography.labelMedium, color = tint)
    }
}

fun rotateQuadCw(quad: List<NormalizedPoint>): List<NormalizedPoint> {
    if (quad.size != 4) return quad
    val rotated = quad.map { pt -> NormalizedPoint(x = 1f - pt.y, y = pt.x) }
    return listOf(rotated[3], rotated[0], rotated[1], rotated[2])
}

fun rotateQuadCcw(quad: List<NormalizedPoint>): List<NormalizedPoint> {
    if (quad.size != 4) return quad
    val rotated = quad.map { pt -> NormalizedPoint(x = pt.y, y = 1f - pt.x) }
    return listOf(rotated[1], rotated[2], rotated[3], rotated[0])
}
