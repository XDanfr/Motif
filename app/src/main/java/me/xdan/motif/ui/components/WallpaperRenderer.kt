package me.xdan.motif.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import me.xdan.motif.model.FillStyle
import me.xdan.motif.model.MotifLayer
import me.xdan.motif.model.ShapeKind
import me.xdan.motif.model.WallpaperProject
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/**
 * Shared Compose Canvas renderer used by both the interactive Editor and Home thumbnail cards
 * so previews and full-resolution exported PNGs match 1:1.
 */
@Composable
fun WallpaperCanvasContent(
    project: WallpaperProject,
    selectedLayerId: String? = null,
    showSnapX: Boolean = false,
    showSnapY: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val palette = project.palette()
    val bgColor = Color(palette.resolve(project.backgroundRole))

    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        if (w <= 0f || h <= 0f) return@Canvas

        drawRect(color = bgColor)

        project.layers.forEach { layer ->
            if (!layer.visible || layer.opacity <= 0.01f) return@forEach
            val color = Color(palette.resolve(layer.colorRole, layer.customColorArgb))
                .copy(alpha = layer.opacity.coerceIn(0f, 1f))
            drawMotifLayer(layer, color, w, h)
        }

        // Alignment snap guides when dragging near canvas center
        if (showSnapX || showSnapY) {
            val guideColor = if (project.dark) Color.White.copy(alpha = 0.65f) else Color.Black.copy(alpha = 0.45f)
            val dash = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
            if (showSnapX) {
                drawLine(guideColor, Offset(w * 0.5f, 0f), Offset(w * 0.5f, h), strokeWidth = 2f, pathEffect = dash)
            }
            if (showSnapY) {
                drawLine(guideColor, Offset(0f, h * 0.5f), Offset(w, h * 0.5f), strokeWidth = 2f, pathEffect = dash)
            }
        }

        // Selection indicator around the active layer
        if (selectedLayerId != null) {
            val selected = project.layers.firstOrNull { it.id == selectedLayerId && it.visible }
            if (selected != null) {
                drawSelectionFrame(selected, w, h, dark = project.dark)
            }
        }
    }
}

private fun DrawScope.drawMotifLayer(layer: MotifLayer, color: Color, w: Float, h: Float) {
    val cx = layer.xFrac * w
    val cy = layer.yFrac * h
    val lw = layer.widthFrac * w
    val lh = layer.heightFrac * w

    withTransform({
        translate(cx, cy)
        rotate(layer.rotationDeg, Offset.Zero)
    }) {
        if (layer.fillStyle == FillStyle.SOFT_GLOW) {
            val radius = (maxOf(lw, lh) * 0.5f).coerceAtLeast(1f)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(color, Color.Transparent),
                    center = Offset.Zero,
                    radius = radius,
                ),
                radius = radius,
                center = Offset.Zero,
            )
            return@withTransform
        }

        val isOutline = layer.fillStyle == FillStyle.OUTLINE && layer.kind != ShapeKind.LINE
        val stroke = Stroke(
            width = (layer.strokeFrac * w).coerceAtLeast(2f),
            cap = StrokeCap.Round,
            join = StrokeJoin.Round,
        )

        when (layer.kind) {
            ShapeKind.CIRCLE -> {
                val r = min(lw, lh) * 0.5f
                if (isOutline) drawCircle(color, r, Offset.Zero, style = stroke)
                else drawCircle(color, r, Offset.Zero)
            }
            ShapeKind.ROUNDED_RECT -> {
                val r = min(lw, lh) * layer.cornerFrac.coerceIn(0f, 0.5f)
                val tl = Offset(-lw * 0.5f, -lh * 0.5f)
                val sz = Size(lw, lh)
                if (isOutline) drawRoundRect(color, tl, sz, CornerRadius(r, r), style = stroke)
                else drawRoundRect(color, tl, sz, CornerRadius(r, r))
            }
            ShapeKind.PILL -> {
                val r = min(lw, lh) * 0.5f
                val tl = Offset(-lw * 0.5f, -lh * 0.5f)
                val sz = Size(lw, lh)
                if (isOutline) drawRoundRect(color, tl, sz, CornerRadius(r, r), style = stroke)
                else drawRoundRect(color, tl, sz, CornerRadius(r, r))
            }
            ShapeKind.LEAF -> {
                val big = min(lw, lh) * 0.44f
                val small = min(lw, lh) * 0.14f
                val path = Path().apply {
                    addRoundRect(
                        RoundRect(
                            rect = Rect(-lw * 0.5f, -lh * 0.5f, lw * 0.5f, lh * 0.5f),
                            topLeft = CornerRadius(big, big),
                            topRight = CornerRadius(small, small),
                            bottomRight = CornerRadius(big, big),
                            bottomLeft = CornerRadius(small, small),
                        ),
                    )
                }
                if (isOutline) drawPath(path, color, style = stroke)
                else drawPath(path, color)
            }
            ShapeKind.POLYGON -> {
                val sides = layer.sides.coerceIn(3, 12)
                val r = min(lw, lh) * 0.5f
                val path = Path().apply {
                    for (i in 0 until sides) {
                        val a = -PI / 2.0 + (2.0 * PI * i / sides)
                        val px = (cos(a) * r).toFloat()
                        val py = (sin(a) * r).toFloat()
                        if (i == 0) moveTo(px, py) else lineTo(px, py)
                    }
                    close()
                }
                if (isOutline) drawPath(path, color, style = stroke)
                else drawPath(path, color)
            }
            ShapeKind.LINE -> {
                drawLine(
                    color = color,
                    start = Offset(-lw * 0.5f, 0f),
                    end = Offset(lw * 0.5f, 0f),
                    strokeWidth = (layer.strokeFrac * w).coerceAtLeast(4f),
                    cap = StrokeCap.Round,
                )
            }
        }
    }
}

private fun DrawScope.drawSelectionFrame(layer: MotifLayer, w: Float, h: Float, dark: Boolean) {
    val cx = layer.xFrac * w
    val cy = layer.yFrac * h
    val lw = (layer.widthFrac * w).coerceAtLeast(36f)
    val lh = if (layer.kind == ShapeKind.LINE) (layer.strokeFrac * w * 3f).coerceAtLeast(32f)
        else (layer.heightFrac * w).coerceAtLeast(36f)
    val frameColor = if (dark) Color.White.copy(alpha = 0.92f) else Color.Black.copy(alpha = 0.78f)
    val haloColor = if (dark) Color.Black.copy(alpha = 0.45f) else Color.White.copy(alpha = 0.75f)
    val dash = PathEffect.dashPathEffect(floatArrayOf(10f, 6f), 0f)

    withTransform({
        translate(cx, cy)
        rotate(layer.rotationDeg, Offset.Zero)
    }) {
        val pad = 6f
        val tl = Offset(-lw * 0.5f - pad, -lh * 0.5f - pad)
        val sz = Size(lw + pad * 2, lh + pad * 2)
        drawRoundRect(haloColor, tl, sz, CornerRadius(12f, 12f), style = Stroke(width = 4.5f))
        drawRoundRect(frameColor, tl, sz, CornerRadius(12f, 12f), style = Stroke(width = 2.2f, pathEffect = dash))

        val corners = listOf(
            Offset(tl.x, tl.y),
            Offset(tl.x + sz.width, tl.y),
            Offset(tl.x, tl.y + sz.height),
            Offset(tl.x + sz.width, tl.y + sz.height),
        )
        corners.forEach { pt ->
            drawCircle(haloColor, 7f, pt)
            drawCircle(frameColor, 4.5f, pt)
        }
    }
}
