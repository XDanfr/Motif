package me.xdan.motif.ui.home

import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import me.xdan.motif.model.WallpaperGenerator
import me.xdan.motif.model.WallpaperProject
import me.xdan.motif.ui.components.WallpaperCanvasContent
import me.xdan.motif.ui.theme.MotifTheme

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun HomeScreen(
    savedProjects: List<WallpaperProject> = emptyList(),
    featuredProjects: List<WallpaperProject> = WallpaperGenerator.featuredPresets(),
    onCreateWallpaper: () -> Unit = {},
    onRandomWallpaper: () -> Unit = {},
    onOpenProject: (origin: String, project: WallpaperProject) -> Unit = { _, _ -> },
    sharedTransitionScope: SharedTransitionScope? = null,
    animatedVisibilityScope: AnimatedVisibilityScope? = null,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            item { MotifHeader() }
            item {
                CreateHero(
                    onCreateWallpaper = onCreateWallpaper,
                    onRandomWallpaper = onRandomWallpaper,
                    sharedTransitionScope = sharedTransitionScope,
                    animatedVisibilityScope = animatedVisibilityScope,
                )
            }
            if (savedProjects.isNotEmpty()) {
                item {
                    WallpaperSection(
                        title = "Saved",
                        subtitle = "${savedProjects.size} ${if (savedProjects.size == 1) "design" else "designs"}",
                        wallpapers = savedProjects,
                        originPrefix = "saved",
                        onOpenProject = onOpenProject,
                        sharedTransitionScope = sharedTransitionScope,
                        animatedVisibilityScope = animatedVisibilityScope,
                    )
                }
            }
            item {
                WallpaperSection(
                    title = "Featured by Motif",
                    subtitle = "Included offline",
                    wallpapers = featuredProjects,
                    originPrefix = "featured",
                    onOpenProject = onOpenProject,
                    sharedTransitionScope = sharedTransitionScope,
                    animatedVisibilityScope = animatedVisibilityScope,
                )
            }
        }
    }
}

@Composable
private fun MotifHeader() {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Surface(
            modifier = Modifier.size(48.dp),
            shape = RoundedCornerShape(18.dp, 18.dp, 18.dp, 7.dp),
            color = MaterialTheme.colorScheme.primary,
        ) {
            Box(contentAlignment = Alignment.Center) {
                Text(
                    text = "✦",
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onPrimary,
                )
            }
        }
        Spacer(Modifier.width(12.dp))
        Column {
            Text(text = "Motif", style = MaterialTheme.typography.headlineLarge)
            Text(
                text = "Make your screen feel like yours",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
private fun CreateHero(
    onCreateWallpaper: () -> Unit,
    onRandomWallpaper: () -> Unit,
    sharedTransitionScope: SharedTransitionScope?,
    animatedVisibilityScope: AnimatedVisibilityScope?,
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .height(250.dp),
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.primaryContainer,
        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
    ) {
        Box(Modifier.fillMaxSize()) {
            Box(
                Modifier
                    .size(180.dp)
                    .offset(x = 230.dp, y = (-55).dp)
                    .rotate(22f)
                    .clip(RoundedCornerShape(56.dp, 20.dp, 56.dp, 20.dp))
                    .background(MaterialTheme.colorScheme.secondaryContainer),
            )
            Box(
                Modifier
                    .size(92.dp)
                    .offset(x = 265.dp, y = 145.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.tertiary),
            )
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                verticalArrangement = Arrangement.Bottom,
            ) {
                Text(
                    text = "Start something\nexpressive.",
                    style = MaterialTheme.typography.displaySmall,
                )
                Spacer(Modifier.height(18.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = onCreateWallpaper,
                        modifier = Modifier.wallpaperSharedBounds(
                            key = "create",
                            shape = RoundedCornerShape(22.dp, 22.dp, 22.dp, 8.dp),
                            sharedTransitionScope = sharedTransitionScope,
                            animatedVisibilityScope = animatedVisibilityScope,
                        ),
                        shape = RoundedCornerShape(22.dp, 22.dp, 22.dp, 8.dp),
                    ) {
                        Text("Create wallpaper")
                    }
                    FilledTonalButton(
                        onClick = onRandomWallpaper,
                        modifier = Modifier.wallpaperSharedBounds(
                            key = "surprise",
                            shape = CircleShape,
                            sharedTransitionScope = sharedTransitionScope,
                            animatedVisibilityScope = animatedVisibilityScope,
                        ),
                        shape = CircleShape,
                    ) {
                        Text("Surprise me")
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
private fun WallpaperSection(
    title: String,
    subtitle: String,
    wallpapers: List<WallpaperProject>,
    originPrefix: String,
    onOpenProject: (origin: String, project: WallpaperProject) -> Unit,
    sharedTransitionScope: SharedTransitionScope?,
    animatedVisibilityScope: AnimatedVisibilityScope?,
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Bottom,
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            itemsIndexed(wallpapers, key = { _, w -> "$originPrefix-${w.id}" }) { index, wallpaper ->
                val origin = "$originPrefix-${wallpaper.id}"
                WallpaperCard(
                    wallpaper = wallpaper,
                    variant = index % 3,
                    onClick = { onOpenProject(origin, wallpaper) },
                    sharedTransitionKey = origin,
                    sharedTransitionScope = sharedTransitionScope,
                    animatedVisibilityScope = animatedVisibilityScope,
                )
            }
        }
    }
}

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
private fun WallpaperCard(
    wallpaper: WallpaperProject,
    variant: Int,
    onClick: () -> Unit,
    sharedTransitionKey: String,
    sharedTransitionScope: SharedTransitionScope?,
    animatedVisibilityScope: AnimatedVisibilityScope?,
) {
    val shape = wallpaperShape(variant)

    Surface(
        onClick = onClick,
        modifier = Modifier
            .width(132.dp)
            .height(192.dp)
            .wallpaperSharedBounds(
                key = sharedTransitionKey,
                shape = shape,
                sharedTransitionScope = sharedTransitionScope,
                animatedVisibilityScope = animatedVisibilityScope,
            ),
        shape = shape,
        shadowElevation = 2.dp,
    ) {
        Box(Modifier.fillMaxSize()) {
            WallpaperCanvasContent(project = wallpaper)
            Box(
                Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .height(60.dp)
                    .background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.52f)))),
            )
            Text(
                text = wallpaper.name,
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(12.dp),
                style = MaterialTheme.typography.labelLarge,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
private fun Modifier.wallpaperSharedBounds(
    key: String,
    shape: Shape,
    sharedTransitionScope: SharedTransitionScope?,
    animatedVisibilityScope: AnimatedVisibilityScope?,
): Modifier {
    if (sharedTransitionScope == null || animatedVisibilityScope == null) {
        return this
    }

    return with(sharedTransitionScope) {
        this@wallpaperSharedBounds.sharedBounds(
            sharedContentState = rememberSharedContentState(key = "wallpaper-$key"),
            animatedVisibilityScope = animatedVisibilityScope,
            boundsTransform = { _, _ ->
                tween(
                    durationMillis = 420,
                    easing = FastOutSlowInEasing,
                )
            },
            clipInOverlayDuringTransition = OverlayClip(clipShape = shape),
        )
    }
}

private fun wallpaperShape(variant: Int): Shape = when (variant) {
    1 -> RoundedCornerShape(32.dp, 10.dp, 32.dp, 32.dp)
    2 -> RoundedCornerShape(10.dp, 32.dp, 32.dp, 32.dp)
    else -> RoundedCornerShape(32.dp, 32.dp, 32.dp, 10.dp)
}

@Preview(showBackground = true)
@Composable
private fun HomeScreenPreview() {
    MotifTheme {
        HomeScreen()
    }
}
