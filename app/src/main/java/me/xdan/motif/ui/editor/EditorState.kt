package me.xdan.motif.ui.editor

import me.xdan.motif.model.CanvasPreset
import me.xdan.motif.model.FillStyle
import me.xdan.motif.model.MotifLayer
import me.xdan.motif.model.PaletteRole
import me.xdan.motif.model.ShapeKind
import me.xdan.motif.model.WallpaperGenerator
import me.xdan.motif.model.WallpaperMood
import me.xdan.motif.model.WallpaperProject
import kotlin.math.abs

/**
 * Pure-Kotlin immutable editor document state with full undo/redo history, layer editing,
 * z-order reordering, alignment snap, and mood regeneration.
 */
class EditorHistory(initial: WallpaperProject, private val maxHistory: Int = 50) {
    private val undoStack = ArrayDeque<WallpaperProject>()
    private val redoStack = ArrayDeque<WallpaperProject>()

    var current: WallpaperProject = initial
        private set

    val canUndo: Boolean get() = undoStack.isNotEmpty()
    val canRedo: Boolean get() = redoStack.isNotEmpty()

    /** Pushes [current] onto undo history and replaces it with [next]. */
    fun commit(next: WallpaperProject): WallpaperProject {
        if (next == current) return current
        undoStack.addLast(current)
        while (undoStack.size > maxHistory) undoStack.removeFirst()
        redoStack.clear()
        current = next
        return current
    }

    /** Updates [current] live during continuous gesture without spamming the undo stack. */
    fun replaceLive(next: WallpaperProject): WallpaperProject {
        current = next
        return current
    }

    /** Records a pre-gesture snapshot before a continuous drag/pinch begins. */
    fun beginGestureSnapshot() {
        undoStack.addLast(current)
        while (undoStack.size > maxHistory) undoStack.removeFirst()
        redoStack.clear()
    }

    fun undo(): WallpaperProject {
        if (undoStack.isEmpty()) return current
        redoStack.addLast(current)
        current = undoStack.removeLast()
        return current
    }

    fun redo(): WallpaperProject {
        if (redoStack.isEmpty()) return current
        undoStack.addLast(current)
        current = redoStack.removeLast()
        return current
    }
}

object EditorOperations {
    private const val SNAP_THRESHOLD = 0.022f

    data class SnapResult(
        val xFrac: Float,
        val yFrac: Float,
        val snappedCenterX: Boolean,
        val snappedCenterY: Boolean,
    )

    fun snapPosition(xFrac: Float, yFrac: Float): SnapResult {
        val sx = abs(xFrac - 0.5f) <= SNAP_THRESHOLD
        val sy = abs(yFrac - 0.5f) <= SNAP_THRESHOLD
        return SnapResult(
            xFrac = if (sx) 0.5f else xFrac.coerceIn(-0.15f, 1.15f),
            yFrac = if (sy) 0.5f else yFrac.coerceIn(-0.15f, 1.15f),
            snappedCenterX = sx,
            snappedCenterY = sy,
        )
    }

    fun addLayer(project: WallpaperProject, kind: ShapeKind, id: String = "layer-${System.nanoTime()}"): Pair<WallpaperProject, MotifLayer> {
        val nextNum = project.layers.size + 1
        val roles = listOf(
            PaletteRole.SECONDARY,
            PaletteRole.TERTIARY_CONTAINER,
            PaletteRole.PRIMARY_CONTAINER,
            PaletteRole.SECONDARY_CONTAINER,
            PaletteRole.TERTIARY,
            PaletteRole.PRIMARY,
        ).filter { it != project.backgroundRole }
        val role = roles[(nextNum - 1) % roles.size]
        val w = when (kind) {
            ShapeKind.PILL -> 0.56f
            ShapeKind.LINE -> 0.70f
            else -> 0.34f
        }
        val h = when (kind) {
            ShapeKind.PILL -> 0.24f
            ShapeKind.LINE -> 0.08f
            else -> 0.34f
        }
        val layer = MotifLayer(
            id = id,
            name = "${kind.label} $nextNum",
            kind = kind,
            xFrac = 0.5f,
            yFrac = 0.5f,
            widthFrac = w,
            heightFrac = h,
            colorRole = role,
        )
        return project.copy(layers = project.layers + layer) to layer
    }

    fun duplicateLayer(project: WallpaperProject, layerId: String, newId: String = "layer-${System.nanoTime()}"): Pair<WallpaperProject, MotifLayer?> {
        val idx = project.layers.indexOfFirst { it.id == layerId }
        if (idx < 0) return project to null
        val src = project.layers[idx]
        val copy = src.copy(
            id = newId,
            name = "${src.name} copy",
            xFrac = (src.xFrac + 0.05f).coerceAtMost(0.95f),
            yFrac = (src.yFrac + 0.04f).coerceAtMost(0.95f),
        )
        val mutable = project.layers.toMutableList()
        mutable.add(idx + 1, copy)
        return project.copy(layers = mutable) to copy
    }

    fun deleteLayer(project: WallpaperProject, layerId: String): WallpaperProject =
        project.copy(layers = project.layers.filterNot { it.id == layerId })

    fun moveLayerZ(project: WallpaperProject, layerId: String, delta: Int): WallpaperProject {
        val idx = project.layers.indexOfFirst { it.id == layerId }
        if (idx < 0) return project
        val target = (idx + delta).coerceIn(0, project.layers.lastIndex)
        if (target == idx) return project
        val list = project.layers.toMutableList()
        val item = list.removeAt(idx)
        list.add(target, item)
        return project.copy(layers = list)
    }

    fun updateLayer(project: WallpaperProject, layerId: String, transform: (MotifLayer) -> MotifLayer): WallpaperProject =
        project.copy(layers = project.layers.map { if (it.id == layerId) transform(it) else it })

    fun applyTransform(
        project: WallpaperProject,
        layerId: String,
        dxFrac: Float,
        dyFrac: Float,
        zoom: Float,
        rotationDelta: Float,
    ): Pair<WallpaperProject, SnapResult> {
        val existing = project.layers.firstOrNull { it.id == layerId }
            ?: return project to SnapResult(0.5f, 0.5f, false, false)
        val snapped = snapPosition(existing.xFrac + dxFrac, existing.yFrac + dyFrac)
        val nextW = (existing.widthFrac * zoom).coerceIn(0.08f, 1.45f)
        val nextH = (existing.heightFrac * zoom).coerceIn(0.04f, 1.45f)
        val nextRot = (existing.rotationDeg + rotationDelta) % 360f
        val updated = updateLayer(project, layerId) {
            it.copy(
                xFrac = snapped.xFrac,
                yFrac = snapped.yFrac,
                widthFrac = nextW,
                heightFrac = nextH,
                rotationDeg = nextRot,
            )
        }
        return updated to snapped
    }

    fun applyPreset(project: WallpaperProject, preset: CanvasPreset): WallpaperProject =
        project.copy(widthPx = preset.widthPx, heightPx = preset.heightPx)

    fun regenerate(project: WallpaperProject, mood: WallpaperMood, seed: Long = System.nanoTime()): WallpaperProject {
        val gen = WallpaperGenerator.generate(
            mood = mood,
            seed = seed,
            dark = project.dark,
            seedArgb = project.seedArgb,
            widthPx = project.widthPx,
            heightPx = project.heightPx,
        )
        return project.copy(
            backgroundRole = gen.backgroundRole,
            layers = gen.layers,
        )
    }
}
