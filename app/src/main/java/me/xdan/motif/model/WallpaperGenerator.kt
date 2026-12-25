package me.xdan.motif.model

import kotlin.random.Random

/**
 * Curated offline featured wallpapers and deterministic procedural generator across
 * Calm, Playful, Bold, and Organic moods (Phase 4 of ROADMAP.md).
 */
object WallpaperGenerator {

    fun featuredPresets(): List<WallpaperProject> = listOf(
        WallpaperProject(
            id = "featured-tide-pool",
            name = "Tide pool",
            seedArgb = 0xFF006A6A.toInt(),
            dark = false,
            backgroundRole = PaletteRole.PRIMARY,
            layers = listOf(
                MotifLayer("tp-1", "Wave Leaf", ShapeKind.LEAF, xFrac = 0.78f, yFrac = 0.14f, widthFrac = 0.72f, heightFrac = 0.72f, rotationDeg = 22f, colorRole = PaletteRole.SECONDARY),
                MotifLayer("tp-2", "Sun Drop", ShapeKind.CIRCLE, xFrac = 0.24f, yFrac = 0.36f, widthFrac = 0.36f, heightFrac = 0.36f, colorRole = PaletteRole.TERTIARY_CONTAINER),
                MotifLayer("tp-3", "Drift Pill", ShapeKind.PILL, xFrac = 0.26f, yFrac = 0.74f, widthFrac = 0.78f, heightFrac = 0.30f, rotationDeg = -14f, colorRole = PaletteRole.PRIMARY_CONTAINER),
                MotifLayer("tp-4", "Center Gem", ShapeKind.LEAF, xFrac = 0.52f, yFrac = 0.50f, widthFrac = 0.28f, heightFrac = 0.28f, rotationDeg = 0f, colorRole = PaletteRole.SECONDARY_CONTAINER),
            ),
        ),
        WallpaperProject(
            id = "featured-soft-orbit",
            name = "Soft orbit",
            seedArgb = 0xFF6750A4.toInt(),
            dark = true,
            backgroundRole = PaletteRole.BACKGROUND,
            layers = listOf(
                MotifLayer("so-1", "Outer Halo", ShapeKind.CIRCLE, xFrac = 0.50f, yFrac = 0.44f, widthFrac = 0.84f, heightFrac = 0.84f, fillStyle = FillStyle.SOFT_GLOW, opacity = 0.55f, colorRole = PaletteRole.PRIMARY_CONTAINER),
                MotifLayer("so-2", "Ring", ShapeKind.CIRCLE, xFrac = 0.50f, yFrac = 0.44f, widthFrac = 0.62f, heightFrac = 0.62f, fillStyle = FillStyle.OUTLINE, strokeFrac = 0.024f, colorRole = PaletteRole.PRIMARY),
                MotifLayer("so-3", "Moon", ShapeKind.CIRCLE, xFrac = 0.78f, yFrac = 0.28f, widthFrac = 0.22f, heightFrac = 0.22f, colorRole = PaletteRole.TERTIARY),
                MotifLayer("so-4", "Horizon", ShapeKind.PILL, xFrac = 0.35f, yFrac = 0.78f, widthFrac = 0.74f, heightFrac = 0.22f, rotationDeg = -10f, colorRole = PaletteRole.SECONDARY_CONTAINER),
            ),
        ),
        WallpaperProject(
            id = "featured-coral-cut",
            name = "Coral cut",
            seedArgb = 0xFFD9654C.toInt(),
            dark = false,
            backgroundRole = PaletteRole.TERTIARY_CONTAINER,
            layers = listOf(
                MotifLayer("cc-1", "Hex Core", ShapeKind.POLYGON, xFrac = 0.76f, yFrac = 0.22f, widthFrac = 0.68f, heightFrac = 0.68f, sides = 6, rotationDeg = 18f, colorRole = PaletteRole.PRIMARY),
                MotifLayer("cc-2", "Ribbon", ShapeKind.LINE, xFrac = 0.50f, yFrac = 0.54f, widthFrac = 0.92f, heightFrac = 0.08f, rotationDeg = -22f, strokeFrac = 0.032f, colorRole = PaletteRole.SECONDARY),
                MotifLayer("cc-3", "Rounded Tile", ShapeKind.ROUNDED_RECT, xFrac = 0.28f, yFrac = 0.66f, widthFrac = 0.52f, heightFrac = 0.52f, rotationDeg = 12f, cornerFrac = 0.34f, colorRole = PaletteRole.PRIMARY_CONTAINER),
                MotifLayer("cc-4", "Accent Dot", ShapeKind.CIRCLE, xFrac = 0.72f, yFrac = 0.78f, widthFrac = 0.24f, heightFrac = 0.24f, colorRole = PaletteRole.SECONDARY),
            ),
        ),
    )

    fun generate(
        mood: WallpaperMood,
        seed: Long = System.nanoTime(),
        dark: Boolean = false,
        seedArgb: Int? = null,
        widthPx: Int = 1080,
        heightPx: Int = 2340,
    ): WallpaperProject {
        val rng = Random(seed)
        val chosenSeed = seedArgb ?: MotifSeedSwatches[rng.nextInt(MotifSeedSwatches.size)].second
        val bgRole = when (mood) {
            WallpaperMood.CALM -> if (dark) PaletteRole.BACKGROUND else PaletteRole.SURFACE_VARIANT
            WallpaperMood.PLAYFUL -> if (dark) PaletteRole.BACKGROUND else PaletteRole.PRIMARY_CONTAINER
            WallpaperMood.BOLD -> if (dark) PaletteRole.BACKGROUND else PaletteRole.PRIMARY
            WallpaperMood.ORGANIC -> if (dark) PaletteRole.SURFACE_VARIANT else PaletteRole.SECONDARY_CONTAINER
        }

        val count = when (mood) {
            WallpaperMood.CALM -> 4
            WallpaperMood.PLAYFUL -> 6
            WallpaperMood.BOLD -> 5
            WallpaperMood.ORGANIC -> 5
        }

        val rolePool = listOf(
            PaletteRole.PRIMARY,
            PaletteRole.SECONDARY,
            PaletteRole.TERTIARY,
            PaletteRole.PRIMARY_CONTAINER,
            PaletteRole.SECONDARY_CONTAINER,
            PaletteRole.TERTIARY_CONTAINER,
        ).filter { it != bgRole }

        val shapePool = when (mood) {
            WallpaperMood.CALM -> listOf(ShapeKind.CIRCLE, ShapeKind.PILL, ShapeKind.LEAF)
            WallpaperMood.PLAYFUL -> listOf(ShapeKind.CIRCLE, ShapeKind.LEAF, ShapeKind.POLYGON, ShapeKind.PILL, ShapeKind.ROUNDED_RECT)
            WallpaperMood.BOLD -> listOf(ShapeKind.ROUNDED_RECT, ShapeKind.POLYGON, ShapeKind.LINE, ShapeKind.CIRCLE)
            WallpaperMood.ORGANIC -> listOf(ShapeKind.LEAF, ShapeKind.CIRCLE, ShapeKind.PILL)
        }

        val layers = mutableListOf<MotifLayer>()
        // Soft ambient glow anchor first for Calm / Organic moods.
        if (mood == WallpaperMood.CALM || mood == WallpaperMood.ORGANIC) {
            layers += MotifLayer(
                id = "gen-${seed}-0",
                name = "Ambient Glow",
                kind = ShapeKind.CIRCLE,
                xFrac = 0.25f + rng.nextFloat() * 0.50f,
                yFrac = 0.22f + rng.nextFloat() * 0.45f,
                widthFrac = 0.78f + rng.nextFloat() * 0.30f,
                fillStyle = FillStyle.SOFT_GLOW,
                opacity = 0.48f,
                colorRole = rolePool[rng.nextInt(rolePool.size)],
            )
        }

        for (i in layers.size until count) {
            val kind = shapePool[rng.nextInt(shapePool.size)]
            val role = rolePool[i % rolePool.size]
            val scale = when (mood) {
                WallpaperMood.CALM -> 0.24f + rng.nextFloat() * 0.34f
                WallpaperMood.PLAYFUL -> 0.18f + rng.nextFloat() * 0.36f
                WallpaperMood.BOLD -> 0.32f + rng.nextFloat() * 0.42f
                WallpaperMood.ORGANIC -> 0.28f + rng.nextFloat() * 0.44f
            }
            val heightFrac = when (kind) {
                ShapeKind.PILL -> scale * 0.42f
                ShapeKind.LINE -> 0.08f
                else -> scale
            }
            val fill = when {
                kind == ShapeKind.LINE -> FillStyle.SOLID
                mood == WallpaperMood.CALM && i == count - 1 -> FillStyle.OUTLINE
                mood == WallpaperMood.PLAYFUL && rng.nextFloat() < 0.25f -> FillStyle.OUTLINE
                else -> FillStyle.SOLID
            }
            // Distribute vertically in balanced bands to avoid cluttering one spot.
            val bandTop = 0.12f + (i.toFloat() / count) * 0.72f
            val yFrac = (bandTop + (rng.nextFloat() - 0.5f) * 0.16f).coerceIn(0.08f, 0.92f)
            val xFrac = (0.14f + rng.nextFloat() * 0.72f).coerceIn(0.10f, 0.90f)
            val rot = when (mood) {
                WallpaperMood.CALM -> (rng.nextFloat() - 0.5f) * 32f
                WallpaperMood.BOLD -> listOf(-30f, -15f, 0f, 15f, 30f, 45f)[rng.nextInt(6)]
                else -> (rng.nextFloat() - 0.5f) * 90f
            }
            layers += MotifLayer(
                id = "gen-$seed-$i",
                name = "${kind.label} ${i + 1}",
                kind = kind,
                xFrac = xFrac,
                yFrac = yFrac,
                widthFrac = scale,
                heightFrac = heightFrac,
                rotationDeg = rot,
                sides = if (kind == ShapeKind.POLYGON) listOf(3, 5, 6, 8)[rng.nextInt(4)] else 6,
                opacity = if (mood == WallpaperMood.ORGANIC) 0.78f + rng.nextFloat() * 0.22f else 1f,
                fillStyle = fill,
                colorRole = role,
            )
        }

        val adjectives = listOf("Soft", "Bright", "Quiet", "Warm", "Velvet", "Solar", "Pebble", "Drift")
        val nouns = listOf("Bloom", "Orbit", "Cove", "Pulse", "Arc", "Fold", "Tide", "Cut")
        val title = "${adjectives[rng.nextInt(adjectives.size)]} ${nouns[rng.nextInt(nouns.size)]}"

        return WallpaperProject(
            id = "motif-${seed.toULong().toString(16)}",
            name = title,
            widthPx = widthPx,
            heightPx = heightPx,
            seedArgb = chosenSeed,
            dark = dark,
            backgroundRole = bgRole,
            layers = layers,
        )
    }
}
