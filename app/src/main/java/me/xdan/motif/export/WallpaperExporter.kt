package me.xdan.motif.export

import android.app.WallpaperManager
import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import me.xdan.motif.model.FillStyle
import me.xdan.motif.model.MotifLayer
import me.xdan.motif.model.ShapeKind
import me.xdan.motif.model.WallpaperProject
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

enum class WallpaperTarget(val label: String) {
    HOME("Home screen"),
    LOCK("Lock screen"),
    BOTH("Home & Lock"),
}

/**
 * Renders [WallpaperProject] to a full-resolution Android [Bitmap] and saves to Gallery
 * via MediaStore or applies directly via [WallpaperManager].
 */
object WallpaperExporter {

    fun renderBitmap(project: WallpaperProject): Bitmap {
        val w = project.widthPx.coerceIn(256, 4096)
        val h = project.heightPx.coerceIn(256, 4096)
        val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val palette = project.palette()
        canvas.drawColor(palette.resolve(project.backgroundRole))

        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        project.layers.forEach { layer ->
            if (!layer.visible || layer.opacity <= 0.01f) return@forEach
            drawLayer(canvas, paint, layer, palette.resolve(layer.colorRole, layer.customColorArgb), w.toFloat(), h.toFloat())
        }
        return bitmap
    }

    private fun drawLayer(
        canvas: Canvas,
        paint: Paint,
        layer: MotifLayer,
        argb: Int,
        w: Float,
        h: Float,
    ) {
        val cx = layer.xFrac * w
        val cy = layer.yFrac * h
        val lw = layer.widthFrac * w
        val lh = layer.heightFrac * w
        val alpha = (layer.opacity.coerceIn(0f, 1f) * 255f).toInt()
        val colorWithAlpha = (alpha shl 24) or (argb and 0x00FFFFFF)

        canvas.save()
        canvas.translate(cx, cy)
        canvas.rotate(layer.rotationDeg)

        paint.reset()
        paint.isAntiAlias = true

        if (layer.fillStyle == FillStyle.SOFT_GLOW) {
            val r = (maxOf(lw, lh) * 0.5f).coerceAtLeast(1f)
            paint.shader = RadialGradient(
                0f, 0f, r,
                intArrayOf(colorWithAlpha, Color.TRANSPARENT),
                floatArrayOf(0f, 1f),
                Shader.TileMode.CLAMP,
            )
            canvas.drawCircle(0f, 0f, r, paint)
            canvas.restore()
            return
        }

        paint.color = colorWithAlpha
        if (layer.fillStyle == FillStyle.OUTLINE && layer.kind != ShapeKind.LINE) {
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = (layer.strokeFrac * w).coerceAtLeast(2f)
            paint.strokeCap = Paint.Cap.ROUND
            paint.strokeJoin = Paint.Join.ROUND
        } else {
            paint.style = Paint.Style.FILL
        }

        when (layer.kind) {
            ShapeKind.CIRCLE -> {
                canvas.drawCircle(0f, 0f, min(lw, lh) * 0.5f, paint)
            }
            ShapeKind.ROUNDED_RECT -> {
                val rect = RectF(-lw * 0.5f, -lh * 0.5f, lw * 0.5f, lh * 0.5f)
                val r = min(lw, lh) * layer.cornerFrac.coerceIn(0f, 0.5f)
                canvas.drawRoundRect(rect, r, r, paint)
            }
            ShapeKind.PILL -> {
                val rect = RectF(-lw * 0.5f, -lh * 0.5f, lw * 0.5f, lh * 0.5f)
                val r = min(lw, lh) * 0.5f
                canvas.drawRoundRect(rect, r, r, paint)
            }
            ShapeKind.LEAF -> {
                val rect = RectF(-lw * 0.5f, -lh * 0.5f, lw * 0.5f, lh * 0.5f)
                val big = min(lw, lh) * 0.44f
                val small = min(lw, lh) * 0.14f
                val path = Path().apply {
                    addRoundRect(rect, floatArrayOf(big, big, small, small, big, big, small, small), Path.Direction.CW)
                }
                canvas.drawPath(path, paint)
            }
            ShapeKind.POLYGON -> {
                val sides = layer.sides.coerceIn(3, 12)
                val r = min(lw, lh) * 0.5f
                val path = Path()
                for (i in 0 until sides) {
                    val angle = -PI / 2.0 + (2.0 * PI * i / sides)
                    val px = (cos(angle) * r).toFloat()
                    val py = (sin(angle) * r).toFloat()
                    if (i == 0) path.moveTo(px, py) else path.lineTo(px, py)
                }
                path.close()
                canvas.drawPath(path, paint)
            }
            ShapeKind.LINE -> {
                paint.style = Paint.Style.STROKE
                paint.strokeWidth = (layer.strokeFrac * w).coerceAtLeast(4f)
                paint.strokeCap = Paint.Cap.ROUND
                canvas.drawLine(-lw * 0.5f, 0f, lw * 0.5f, 0f, paint)
            }
        }
        canvas.restore()
    }

    fun savePngToGallery(context: Context, project: WallpaperProject): Result<String> = runCatching {
        val bitmap = renderBitmap(project)
        val safeName = project.name.lowercase().replace(Regex("[^a-z0-9]+"), "-").trim('-').ifBlank { "motif" }
        val fileName = "${safeName}-${System.currentTimeMillis()}.png"
        val resolver = context.contentResolver
        val values = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
            put(MediaStore.Images.Media.MIME_TYPE, "image/png")
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/Motif")
                put(MediaStore.Images.Media.IS_PENDING, 1)
            }
        }
        val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
            ?: error("Could not create MediaStore entry")
        resolver.openOutputStream(uri)?.use { out ->
            check(bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)) { "PNG compression failed" }
        } ?: error("Could not open output stream")
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val done = ContentValues().apply { put(MediaStore.Images.Media.IS_PENDING, 0) }
            resolver.update(uri, done, null, null)
        }
        bitmap.recycle()
        fileName
    }

    fun applyWallpaper(context: Context, project: WallpaperProject, target: WallpaperTarget): Result<Unit> = runCatching {
        val bitmap = renderBitmap(project)
        val wm = WallpaperManager.getInstance(context)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            val flags = when (target) {
                WallpaperTarget.HOME -> WallpaperManager.FLAG_SYSTEM
                WallpaperTarget.LOCK -> WallpaperManager.FLAG_LOCK
                WallpaperTarget.BOTH -> WallpaperManager.FLAG_SYSTEM or WallpaperManager.FLAG_LOCK
            }
            wm.setBitmap(bitmap, null, true, flags)
        } else {
            wm.setBitmap(bitmap)
        }
        bitmap.recycle()
    }
}
