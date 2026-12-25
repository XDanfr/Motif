package me.xdan.motif

import me.xdan.motif.data.ProjectCodec
import me.xdan.motif.data.ProjectRepository
import me.xdan.motif.model.FillStyle
import me.xdan.motif.model.MotifPaletteGenerator
import me.xdan.motif.model.PaletteRole
import me.xdan.motif.model.ShapeKind
import me.xdan.motif.model.WallpaperGenerator
import me.xdan.motif.model.WallpaperMood
import me.xdan.motif.ui.editor.EditorHistory
import me.xdan.motif.ui.editor.EditorOperations
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.nio.file.Files

class MotifEngineTest {

    @Test
    fun paletteGeneratorProducesDistinctLightAndDarkPalettes() {
        val light = MotifPaletteGenerator.fromSeed(0xFF006A6A.toInt(), dark = false)
        val dark = MotifPaletteGenerator.fromSeed(0xFF006A6A.toInt(), dark = true)
        assertNotEquals(light.background, dark.background)
        assertNotEquals(light.primary, light.secondary)
        assertNotEquals(light.primary, light.tertiary)
        assertEquals(light.primary, light.resolve(PaletteRole.PRIMARY))
        assertEquals(0xFF123456.toInt(), light.resolve(PaletteRole.CUSTOM, 0xFF123456.toInt()))
    }

    @Test
    fun generatorCreatesValidCompositionsForAllMoods() {
        WallpaperMood.entries.forEach { mood ->
            val project = WallpaperGenerator.generate(mood = mood, seed = 42L)
            assertTrue("Expected layers for $mood", project.layers.size >= 4)
            project.layers.forEach { l ->
                assertTrue(l.xFrac in 0f..1f)
                assertTrue(l.yFrac in 0f..1f)
                assertTrue(l.widthFrac > 0f)
            }
        }
    }

    @Test
    fun editorOperationsSupportAddDuplicateZOrderTransformSnapAndUndoRedo() {
        val initial = WallpaperGenerator.featuredPresets().first()
        val history = EditorHistory(initial)
        assertFalse(history.canUndo)

        // Add layer
        val (withCircle, circle) = EditorOperations.addLayer(history.current, ShapeKind.CIRCLE, id = "c1")
        history.commit(withCircle)
        assertTrue(history.canUndo)
        assertEquals(initial.layers.size + 1, history.current.layers.size)

        // Hit-test topmost layer at center
        val hit = history.current.hitTestTopLayer(540f, 1170f, 1080f, 2340f)
        assertEquals("c1", hit?.id)

        // Snap near center
        val (moved, snap) = EditorOperations.applyTransform(history.current, "c1", dxFrac = 0.01f, dyFrac = -0.01f, zoom = 1.2f, rotationDelta = 15f)
        assertTrue(snap.snappedCenterX && snap.snappedCenterY)
        history.commit(moved)

        // Duplicate and reorder Z
        val (duped, copy) = EditorOperations.duplicateLayer(history.current, "c1", newId = "c2")
        assertNotNull(copy)
        history.commit(duped)
        val lowered = EditorOperations.moveLayerZ(history.current, "c2", delta = -2)
        assertTrue(lowered.layers.indexOfFirst { it.id == "c2" } < history.current.layers.indexOfFirst { it.id == "c2" })
        history.commit(lowered)

        // Undo & Redo
        val beforeUndo = history.current
        history.undo()
        assertNotEquals(beforeUndo, history.current)
        assertTrue(history.canRedo)
        history.redo()
        assertEquals(beforeUndo, history.current)

        // Delete
        val deleted = EditorOperations.deleteLayer(history.current, "c2")
        assertNull(deleted.layers.firstOrNull { it.id == "c2" })
    }

    @Test
    fun repositoryRoundTripsProjectsCleanly() {
        val dir = Files.createTempDirectory("motif-repo-test").toFile()
        val repo = ProjectRepository(dir)
        val preset = WallpaperGenerator.featuredPresets()[1].copy(
            id = "test-save-1",
            layers = WallpaperGenerator.featuredPresets()[1].layers.mapIndexed { idx, l ->
                if (idx == 0) l.copy(fillStyle = FillStyle.SOFT_GLOW, opacity = 0.6f) else l
            },
        )
        repo.save(preset)
        val loaded = repo.load("test-save-1")
        assertNotNull(loaded)
        assertEquals(preset.name, loaded!!.name)
        assertEquals(preset.layers.size, loaded.layers.size)
        assertEquals(FillStyle.SOFT_GLOW, loaded.layers.first().fillStyle)
        assertEquals(1, repo.list().size)
        assertTrue(repo.delete("test-save-1"))
        assertTrue(repo.list().isEmpty())
        dir.deleteRecursively()
    }
}
