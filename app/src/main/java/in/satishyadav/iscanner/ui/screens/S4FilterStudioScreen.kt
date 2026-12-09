package `in`.satishyadav.iscanner.ui.screens

import android.graphics.Bitmap
import android.graphics.Matrix
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.RotateLeft
import androidx.compose.material.icons.automirrored.outlined.RotateRight
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Contrast
import androidx.compose.material.icons.outlined.Crop
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import `in`.satishyadav.iscanner.domain.imaging.DocumentFilterEngine
import `in`.satishyadav.iscanner.domain.imaging.PerspectiveWarper
import `in`.satishyadav.iscanner.domain.model.FilterMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private val STUDIO_BG = Color(0xFF120C09)
private val STUDIO_BAR_BG = Color(0xFF18110D)
private val STUDIO_GOLD = Color(0xFFDFB48C)
private val STUDIO_LATTE = Color(0xFFFAF4EE)
private val STUDIO_GREEN = Color(0xFF4CAF50)

@Composable
fun S4FilterStudioScreen(
    warpedImagePath: String,
    initialFilterMode: FilterMode,
    initialIsBlackAndWhite: Boolean,
    pageIndicator: String?,
    perspectiveWarper: PerspectiveWarper,
    filterEngine: DocumentFilterEngine,
    isWideScreen: Boolean,
    isProcessing: Boolean,
    onBackToCropS3: () -> Unit,
    onConfirmPage: (filterMode: FilterMode, isBlackAndWhite: Boolean, extraRotationDegrees: Int) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedFilter by remember(warpedImagePath) { mutableStateOf(initialFilterMode) }
    var isBlackAndWhite by remember(warpedImagePath) { mutableStateOf(initialIsBlackAndWhite) }
    var extraRotation by remember(warpedImagePath) { mutableIntStateOf(0) }

    var zoomScale by remember(warpedImagePath) { mutableFloatStateOf(1f) }
    var panOffset by remember(warpedImagePath) { mutableStateOf(Offset.Zero) }

    val baseBitmap by produceState<Bitmap?>(initialValue = null, key1 = warpedImagePath) {
        value = withContext(Dispatchers.IO) {
            perspectiveWarper.decodeNormalizedBitmap(warpedImagePath, maxDimensionPx = 1800)
        }
    }

    val filteredPreview by produceState<Bitmap?>(
        initialValue = null,
        key1 = baseBitmap,
        key2 = selectedFilter,
        key3 = Triple(isBlackAndWhite, extraRotation, warpedImagePath)
    ) {
        val src = baseBitmap ?: return@produceState
        value = withContext(Dispatchers.Default) {
            val rotated = if (extraRotation != 0) {
                val matrix = Matrix().apply { postRotate(extraRotation.toFloat()) }
                Bitmap.createBitmap(src, 0, 0, src.width, src.height, matrix, true)
            } else {
                src
            }
            val enhanced = filterEngine.applyFilter(rotated, selectedFilter, isBlackAndWhite)
            if (rotated !== src && enhanced !== rotated) rotated.recycle()
            enhanced
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = STUDIO_BG,
        topBar = {
            // Top Bar (TB): 4 filter preset buttons ("Original", "Photo", "Docs", "Clear") + B&W/Color toggle
            Surface(
                color = STUDIO_BAR_BG,
                border = BorderStroke(1.dp, Color(0xFF523E30))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (pageIndicator != null) {
                        Text(
                            text = pageIndicator,
                            style = MaterialTheme.typography.labelMedium,
                            color = STUDIO_GOLD,
                            modifier = Modifier.align(Alignment.CenterHorizontally)
                        )
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val presets = listOf(
                            FilterMode.ORIGINAL to "Original",
                            FilterMode.PHOTO to "Photo",
                            FilterMode.DOCS to "Docs",
                            FilterMode.CLEAR to "Clear"
                        )
                        presets.forEach { (mode, label) ->
                            val active = selectedFilter == mode
                            Surface(
                                color = if (active) STUDIO_GOLD else Color(0xFF261B14),
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(
                                    1.dp,
                                    if (active) STUDIO_GOLD else Color(0xFF523E30)
                                ),
                                modifier = Modifier.clickable { selectedFilter = mode }
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                    color = if (active) Color(0xFF18110D) else STUDIO_LATTE,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                                )
                            }
                        }

                        // Black & White / Color toggle button
                        Surface(
                            color = if (isBlackAndWhite) STUDIO_LATTE else Color(0xFF261B14),
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, STUDIO_GOLD),
                            modifier = Modifier.clickable { isBlackAndWhite = !isBlackAndWhite }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Contrast,
                                    contentDescription = "Toggle Black & White or Color",
                                    tint = if (isBlackAndWhite) Color(0xFF18110D) else STUDIO_GOLD,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = if (isBlackAndWhite) "B&W" else "Color",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (isBlackAndWhite) Color(0xFF18110D) else STUDIO_LATTE
                                )
                            }
                        }
                    }
                }
            }
        },
        bottomBar = {
            if (!isWideScreen) {
                S4BottomActionBar(
                    isProcessing = isProcessing,
                    onCrop = onBackToCropS3,
                    onRotateLeft = { extraRotation = (extraRotation + 270) % 360 },
                    onRotateRight = { extraRotation = (extraRotation + 90) % 360 },
                    onConfirm = { onConfirmPage(selectedFilter, isBlackAndWhite, extraRotation) }
                )
            }
        }
    ) { innerPadding ->
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // High-resolution zoomable/pannable live preview
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .clipToBounds()
                    .pointerInput(Unit) {
                        detectTapGestures(
                            onDoubleTap = {
                                if (zoomScale > 1.05f) {
                                    zoomScale = 1f
                                    panOffset = Offset.Zero
                                } else {
                                    zoomScale = 2.2f
                                }
                            }
                        )
                    }
                    .pointerInput(Unit) {
                        detectTransformGestures { _, pan, zoom, _ ->
                            val nextScale = (zoomScale * zoom).coerceIn(1f, 4f)
                            zoomScale = nextScale
                            panOffset = if (nextScale <= 1.02f) {
                                Offset.Zero
                            } else {
                                panOffset + pan
                            }
                        }
                    }
                    .padding(14.dp),
                contentAlignment = Alignment.Center
            ) {
                val bmp = filteredPreview
                if (bmp == null) {
                    CircularProgressIndicator(color = STUDIO_GOLD)
                } else {
                    Image(
                        bitmap = bmp.asImageBitmap(),
                        contentDescription = "Enhanced document preview",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                scaleX = zoomScale
                                scaleY = zoomScale
                                translationX = panOffset.x
                                translationY = panOffset.y
                            }
                    )
                }

                if (isProcessing) {
                    Surface(color = Color(0xCC18110D), shape = CircleShape) {
                        CircularProgressIndicator(
                            color = STUDIO_GOLD,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
            }

            if (isWideScreen) {
                S4SideActionRail(
                    isProcessing = isProcessing,
                    onCrop = onBackToCropS3,
                    onRotateLeft = { extraRotation = (extraRotation + 270) % 360 },
                    onRotateRight = { extraRotation = (extraRotation + 90) % 360 },
                    onConfirm = { onConfirmPage(selectedFilter, isBlackAndWhite, extraRotation) }
                )
            }
        }
    }
}

@Composable
private fun S4BottomActionBar(
    isProcessing: Boolean,
    onCrop: () -> Unit,
    onRotateLeft: () -> Unit,
    onRotateRight: () -> Unit,
    onConfirm: () -> Unit
) {
    Surface(
        color = STUDIO_BAR_BG,
        border = BorderStroke(1.dp, Color(0xFF523E30))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            S4ActionButton(
                icon = Icons.Outlined.Crop,
                label = "Crop",
                tint = STUDIO_GOLD,
                enabled = !isProcessing,
                onClick = onCrop
            )
            S4ActionButton(
                icon = Icons.AutoMirrored.Outlined.RotateLeft,
                label = "-90°",
                tint = STUDIO_LATTE,
                enabled = !isProcessing,
                onClick = onRotateLeft
            )
            S4ActionButton(
                icon = Icons.AutoMirrored.Outlined.RotateRight,
                label = "+90°",
                tint = STUDIO_LATTE,
                enabled = !isProcessing,
                onClick = onRotateRight
            )
            S4ActionButton(
                icon = Icons.Outlined.Check,
                label = "Confirm",
                tint = STUDIO_GREEN,
                enabled = !isProcessing,
                onClick = onConfirm
            )
        }
    }
}

@Composable
private fun S4SideActionRail(
    isProcessing: Boolean,
    onCrop: () -> Unit,
    onRotateLeft: () -> Unit,
    onRotateRight: () -> Unit,
    onConfirm: () -> Unit
) {
    Surface(
        color = STUDIO_BAR_BG,
        border = BorderStroke(1.dp, Color(0xFF523E30)),
        modifier = Modifier
            .fillMaxHeight()
            .width(96.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
                .padding(vertical = 12.dp),
            verticalArrangement = Arrangement.SpaceEvenly,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            S4ActionButton(
                icon = Icons.Outlined.Crop,
                label = "Crop",
                tint = STUDIO_GOLD,
                enabled = !isProcessing,
                onClick = onCrop
            )
            S4ActionButton(
                icon = Icons.AutoMirrored.Outlined.RotateLeft,
                label = "-90°",
                tint = STUDIO_LATTE,
                enabled = !isProcessing,
                onClick = onRotateLeft
            )
            S4ActionButton(
                icon = Icons.AutoMirrored.Outlined.RotateRight,
                label = "+90°",
                tint = STUDIO_LATTE,
                enabled = !isProcessing,
                onClick = onRotateRight
            )
            S4ActionButton(
                icon = Icons.Outlined.Check,
                label = "Confirm",
                tint = STUDIO_GREEN,
                enabled = !isProcessing,
                onClick = onConfirm
            )
        }
    }
}

@Composable
private fun S4ActionButton(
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
