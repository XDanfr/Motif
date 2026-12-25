package me.xdan.motif.model

import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

enum class ShapeKind(val label: String) {
    CIRCLE("Circle"),
    ROUNDED_RECT("Rounded"),
    PILL("Pill"),
    LEAF("Leaf"),
    POLYGON("Polygon"),
    LINE("Line"),
}

enum class FillStyle(val label: String) {
    SOLID("Fill"),
    OUTLINE("Outline"),
    SOFT_GLOW("Glow"),
}

enum class PaletteRole(val label: String) {
    BACKGROUND("Background"),
    PRIMARY("Primary"),
    SECONDARY("Secondary"),
    TERTIARY("Tertiary"),
    PRIMARY_CONTAINER("Primary soft"),
    SECONDARY_CONTAINER("Secondary soft"),
    TERTIARY_CONTAINER("Tertiary soft"),
    SURFACE_VARIANT("Surface"),
    CUSTOM("Custom"),
}

enum class WallpaperMood(val label: String) {
    CALM("Calm"),
    PLAYFUL("Playful"),
    BOLD("Bold"),
    ORGANIC("Organic"),
}

data class CanvasPreset(
    val id: String,
    val label: String,
    val widthPx: Int,
    val heightPx: Int,
)

val MotifCanvasPresets = listOf(
    CanvasPreset("phone", "Phone", 1080, 2340),
    CanvasPreset("fold_cover", "Fold Cover", 904, 2316),
    CanvasPreset("fold_inner", "Fold Unfolded", 1812, 2176),
    CanvasPreset("tablet", "Tablet", 1600, 2560),
    CanvasPreset("square", "Square", 2048, 2048),
)

val MotifSeedSwatches = listOf(
    "Teal" to 0xFF006A6A.toInt(),
    "Coral" to 0xFFD9654C.toInt(),
    "Iris" to 0xFF6750A4.toInt(),
    "Sage" to 0xFF3E6B48.toInt(),
    "Amber" to 0xFF9C6615.toInt(),
    "Cobalt" to 0xFF2B5EA7.toInt(),
    "Rose" to 0xFFB03A64.toInt(),
    "Slate" to 0xFF4B6070.toInt(),
)

data class MotifPalette(
    val seedArgb: Int,
    val dark: Boolean,
    val background: Int,
    val primary: Int,
    val secondary: Int,
    val tertiary: Int,
    val primaryContainer: Int,
    val secondaryContainer: Int,
    val tertiaryContainer: Int,
    val surfaceVariant: Int,
) {
    fun resolve(role: PaletteRole, customArgb: Int? = null): Int = when (role) {
        PaletteRole.BACKGROUND -> background
        PaletteRole.PRIMARY -> primary
        PaletteRole.SECONDARY -> secondary
        PaletteRole.TERTIARY -> tertiary
        PaletteRole.PRIMARY_CONTAINER -> primaryContainer
        PaletteRole.SECONDARY_CONTAINER -> secondaryContainer
        PaletteRole.TERTIARY_CONTAINER -> tertiaryContainer
        PaletteRole.SURFACE_VARIANT -> surfaceVariant
        PaletteRole.CUSTOM -> customArgb ?: primary
    }
}

/**
 * Pure-Kotlin Material-inspired tonal palette generator so unit tests and Canvas export work
 * identically across all API levels without platform dependencies.
 */
object MotifPaletteGenerator {
    fun fromSeed(seedArgb: Int, dark: Boolean): MotifPalette {
        val hsl = argbToHsl(seedArgb)
        val hue = hsl[0]
        val sat = hsl[1].coerceIn(0.28f, 0.85f)
        val secHue = (hue + 34f) % 360f
        val terHue = (hue + 148f) % 360f

        return if (dark) {
            MotifPalette(
                seedArgb = seedArgb,
                dark = true,
                background = hslToArgb(hue, sat * 0.22f, 0.09f),
                primary = hslToArgb(hue, sat * 0.82f, 0.72f),
                secondary = hslToArgb(secHue, sat * 0.62f, 0.66f),
                tertiary = hslToArgb(terHue, sat * 0.70f, 0.70f),
                primaryContainer = hslToArgb(hue, sat * 0.56f, 0.28f),
                secondaryContainer = hslToArgb(secHue, sat * 0.44f, 0.25f),
                tertiaryContainer = hslToArgb(terHue, sat * 0.48f, 0.27f),
                surfaceVariant = hslToArgb(hue, sat * 0.18f, 0.18f),
            )
        } else {
            MotifPalette(
                seedArgb = seedArgb,
                dark = false,
                background = hslToArgb(hue, sat * 0.20f, 0.96f),
                primary = hslToArgb(hue, sat * 0.85f, 0.36f),
                secondary = hslToArgb(secHue, sat * 0.65f, 0.42f),
                tertiary = hslToArgb(terHue, sat * 0.72f, 0.40f),
                primaryContainer = hslToArgb(hue, sat * 0.68f, 0.85f),
                secondaryContainer = hslToArgb(secHue, sat * 0.58f, 0.86f),
                tertiaryContainer = hslToArgb(terHue, sat * 0.62f, 0.84f),
                surfaceVariant = hslToArgb(hue, sat * 0.24f, 0.89f),
            )
        }
    }

    internal fun argbToHsl(argb: Int): FloatArray {
        val r = ((argb shr 16) and 0xFF) / 255f
        val g = ((argb shr 8) and 0xFF) / 255f
        val b = (argb and 0xFF) / 255f
        val maxC = max(r, max(g, b))
        val minC = min(r, min(g, b))
        val l = (maxC + minC) / 2f
        val d = maxC - minC
        if (d < 1e-5f) return floatArrayOf(0f, 0f, l)
        val s = if (l > 0.5f) d / (2f - maxC - minC) else d / (maxC + minC)
        val h = when (maxC) {
            r -> ((g - b) / d + if (g < b) 6f else 0f) * 60f
            g -> ((b - r) / d + 2f) * 60f
            else -> ((r - g) / d + 4f) * 60f
        }
        return floatArrayOf((h + 360f) % 360f, s.coerceIn(0f, 1f), l.coerceIn(0f, 1f))
    }

    internal fun hslToArgb(hDeg: Float, s: Float, l: Float): Int {
        val h = ((hDeg % 360f) + 360f) % 360f
        val sat = s.coerceIn(0f, 1f)
        val lig = l.coerceIn(0f, 1f)
        val c = (1f - abs(2f * lig - 1f)) * sat
        val x = c * (1f - abs((h / 60f) % 2f - 1f))
        val m = lig - c / 2f
        val (r1, g1, b1) = when {
            h < 60f -> Triple(c, x, 0f)
            h < 120f -> Triple(x, c, 0f)
            h < 180f -> Triple(0f, c, x)
            h < 240f -> Triple(0f, x, c)
            h < 300f -> Triple(x, 0f, c)
            else -> Triple(c, 0f, x)
        }
        val r = ((r1 + m).coerceIn(0f, 1f) * 255f).toInt()
        val g = ((g1 + m).coerceIn(0f, 1f) * 255f).toInt()
        val b = ((b1 + m).coerceIn(0f, 1f) * 255f).toInt()
        return (0xFF shl 24) or (r shl 16) or (g shl 8) or b
    }
}

data class MotifLayer(
    val id: String,
    val name: String,
    val kind: ShapeKind,
    /** Center X as a fraction of canvas width (0..1; may slightly overflow edges). */
    val xFrac: Float,
    /** Center Y as a fraction of canvas height (0..1; may slightly overflow edges). */
    val yFrac: Float,
    /** Width as a fraction of canvas width. */
    val widthFrac: Float,
    /** Height as a fraction of canvas width (keeps shapes proportional across aspect ratios). */
    val heightFrac: Float = widthFrac,
    val rotationDeg: Float = 0f,
    val cornerFrac: Float = 0.28f,
    val sides: Int = 6,
    val opacity: Float = 1f,
    val strokeFrac: Float = 0.018f,
    val fillStyle: FillStyle = FillStyle.SOLID,
    val colorRole: PaletteRole = PaletteRole.PRIMARY,
    val customColorArgb: Int? = null,
    val visible: Boolean = true,
) {
    /** Hit-tests a normalized point (px, py) in pixel coordinates against this rotated layer. */
    fun hitTest(px: Float, py: Float, canvasW: Float, canvasH: Float): Boolean {
        if (!visible || canvasW <= 0f || canvasH <= 0f) return false
        val cx = xFrac * canvasW
        val cy = yFrac * canvasH
        val dx = px - cx
        val dy = py - cy
        val rad = Math.toRadians(-rotationDeg.toDouble())
        val cosA = cos(rad).toFloat()
        val sinA = sin(rad).toFloat()
        val localX = dx * cosA - dy * sinA
        val localY = dx * sinA + dy * cosA
        val halfW = (widthFrac * canvasW * 0.5f).coerceAtLeast(24f)
        val halfH = if (kind == ShapeKind.LINE) (strokeFrac * canvasW * 2.4f).coerceAtLeast(24f)
            else (heightFrac * canvasW * 0.5f).coerceAtLeast(24f)
        return when (kind) {
            ShapeKind.CIRCLE -> {
                val r = max(halfW, halfH)
                hypot(localX, localY) <= r
            }
            else -> abs(localX) <= halfW && abs(localY) <= halfH
        }
    }
}

data class WallpaperProject(
    val id: String,
    val name: String,
    val widthPx: Int = 1080,
    val heightPx: Int = 2340,
    val seedArgb: Int = MotifSeedSwatches.first().second,
    val dark: Boolean = false,
    val backgroundRole: PaletteRole = PaletteRole.PRIMARY,
    val layers: List<MotifLayer> = emptyList(),
    val updatedAtMs: Long = System.currentTimeMillis(),
) {
    val aspectRatio: Float get() = (widthPx.toFloat() / heightPx.coerceAtLeast(1).toFloat()).coerceIn(0.35f, 2.0f)

    fun palette(): MotifPalette = MotifPaletteGenerator.fromSeed(seedArgb, dark)

    /** Returns the topmost visible layer hit at (px, py), or null. */
    fun hitTestTopLayer(px: Float, py: Float, canvasW: Float, canvasH: Float): MotifLayer? =
        layers.asReversed().firstOrNull { it.hitTest(px, py, canvasW, canvasH) }
}
