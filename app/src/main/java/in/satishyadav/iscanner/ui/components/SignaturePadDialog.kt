package `in`.satishyadav.iscanner.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Clear
import androidx.compose.material.icons.outlined.Undo
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import `in`.satishyadav.iscanner.domain.imaging.SignatureCodec
import `in`.satishyadav.iscanner.domain.imaging.SignaturePoint
import `in`.satishyadav.iscanner.domain.imaging.SignatureStroke
import `in`.satishyadav.iscanner.domain.model.SavedSignature

private val INK_COLORS = listOf(
    0xFF18110D, // Espresso Ink
    0xFF0B3D91, // Royal Blue Ink
    0xFF1B5E20, // Emerald Ink
    0xFF9A1B2E  // Crimson Ink
)

@Composable
fun SignaturePadDialog(
    savedSignatures: List<SavedSignature>,
    onDismiss: () -> Unit,
    onSaveAndApply: (name: String, strokePathsJson: String, colorArgb: Long) -> Unit,
    onApplyExisting: (SavedSignature, Long) -> Unit
) {
    val strokes = remember { mutableStateListOf<SignatureStroke>() }
    var activePoints by remember { mutableStateOf<List<SignaturePoint>>(emptyList()) }
    var padSize by remember { mutableStateOf(IntSize.Zero) }
    var signatureName by remember { mutableStateOf("My Signature") }
    var selectedColorIndex by remember { mutableIntStateOf(0) }
    val selectedColorArgb = INK_COLORS[selectedColorIndex]

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Signature & Stamp Pad",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )

                if (savedSignatures.isNotEmpty()) {
                    Text(
                        text = "Saved Signatures",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        savedSignatures.take(3).forEach { saved ->
                            OutlinedButton(
                                onClick = { onApplyExisting(saved, selectedColorArgb) }
                            ) {
                                Text(saved.name)
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = signatureName,
                    onValueChange = { signatureName = it },
                    singleLine = true,
                    label = { Text("Signature label") },
                    modifier = Modifier.fillMaxWidth()
                )

                // Smooth Bezier Drawing Canvas
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(180.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color.White)
                        .border(1.5.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(12.dp))
                        .onSizeChanged { padSize = it }
                        .pointerInput(Unit) {
                            detectDragGestures(
                                onDragStart = { offset ->
                                    if (padSize.width > 0 && padSize.height > 0) {
                                        activePoints = listOf(
                                            SignaturePoint(
                                                x = (offset.x / padSize.width).coerceIn(0f, 1f),
                                                y = (offset.y / padSize.height).coerceIn(0f, 1f)
                                            )
                                        )
                                    }
                                },
                                onDrag = { change, _ ->
                                    change.consume()
                                    if (padSize.width > 0 && padSize.height > 0) {
                                        val nextPt = SignaturePoint(
                                            x = (change.position.x / padSize.width).coerceIn(0f, 1f),
                                            y = (change.position.y / padSize.height).coerceIn(0f, 1f)
                                        )
                                        activePoints = activePoints + nextPt
                                    }
                                },
                                onDragEnd = {
                                    if (activePoints.isNotEmpty()) {
                                        strokes.add(SignatureStroke(points = activePoints))
                                        activePoints = emptyList()
                                    }
                                },
                                onDragCancel = { activePoints = emptyList() }
                            )
                        }
                ) {
                    Canvas(modifier = Modifier.matchParentSize()) {
                        val inkColor = Color(selectedColorArgb)
                        val strokeStyle = Stroke(
                            width = (size.width * 0.012f).coerceAtLeast(4f),
                            cap = StrokeCap.Round,
                            join = StrokeJoin.Round
                        )
                        val allStrokes = strokes + if (activePoints.isNotEmpty()) {
                            listOf(SignatureStroke(activePoints))
                        } else {
                            emptyList()
                        }

                        allStrokes.forEach { stroke ->
                            val pts = stroke.points
                            if (pts.isEmpty()) return@forEach
                            val path = Path()
                            path.moveTo(pts.first().x * size.width, pts.first().y * size.height)
                            if (pts.size == 1) {
                                path.lineTo(pts.first().x * size.width + 0.5f, pts.first().y * size.height + 0.5f)
                            } else {
                                for (i in 1 until pts.size) {
                                    val prevX = pts[i - 1].x * size.width
                                    val prevY = pts[i - 1].y * size.height
                                    val currX = pts[i].x * size.width
                                    val currY = pts[i].y * size.height
                                    path.quadraticTo(
                                        prevX,
                                        prevY,
                                        (prevX + currX) * 0.5f,
                                        (prevY + currY) * 0.5f
                                    )
                                }
                                path.lineTo(pts.last().x * size.width, pts.last().y * size.height)
                            }
                            drawPath(path = path, color = inkColor, style = strokeStyle)
                        }
                    }

                    if (strokes.isEmpty() && activePoints.isEmpty()) {
                        Text(
                            text = "Sign here with your finger or stylus",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color(0xFF7B6F67),
                            modifier = Modifier.align(Alignment.Center)
                        )
                    }
                }

                // Ink colors + Undo/Clear
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        INK_COLORS.forEachIndexed { idx, argb ->
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .background(Color(argb))
                                    .border(
                                        width = if (idx == selectedColorIndex) 2.5.dp else 1.dp,
                                        color = if (idx == selectedColorIndex) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.outline
                                        },
                                        shape = CircleShape
                                    )
                                    .clickable { selectedColorIndex = idx }
                            )
                        }
                    }

                    Row {
                        IconButton(
                            enabled = strokes.isNotEmpty(),
                            onClick = { if (strokes.isNotEmpty()) strokes.removeAt(strokes.lastIndex) }
                        ) {
                            Icon(Icons.Outlined.Undo, contentDescription = "Undo stroke")
                        }
                        IconButton(
                            enabled = strokes.isNotEmpty(),
                            onClick = { strokes.clear() }
                        ) {
                            Icon(Icons.Outlined.Clear, contentDescription = "Clear signature")
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onDismiss) {
                        Text("Cancel")
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        enabled = strokes.isNotEmpty(),
                        onClick = {
                            onSaveAndApply(
                                signatureName.trim().ifBlank { "Signature" },
                                SignatureCodec.encodeStrokes(strokes.toList()),
                                selectedColorArgb
                            )
                        }
                    ) {
                        Text("Save & Stamp")
                    }
                }
            }
        }
    }
}
