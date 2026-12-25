package me.xdan.motif

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.platform.LocalContext
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import me.xdan.motif.data.ProjectRepository
import me.xdan.motif.model.WallpaperGenerator
import me.xdan.motif.model.WallpaperMood
import me.xdan.motif.model.WallpaperProject
import me.xdan.motif.ui.editor.EditorScreen
import me.xdan.motif.ui.home.HomeScreen
import java.io.File

private const val HomeRoute = "home"
private const val EditorRoute = "editor/{origin}"
private const val NavigationTransitionDuration = 420

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun MotifApp(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val repo = remember(context) { ProjectRepository(File(context.filesDir, "projects")) }
    val featured = remember { WallpaperGenerator.featuredPresets() }
    var savedProjects by remember { mutableStateOf(repo.list()) }
    var activeProject by remember { mutableStateOf<WallpaperProject?>(null) }

    val navController = rememberNavController()

    fun openEditorWith(origin: String, project: WallpaperProject) {
        activeProject = project
        navController.navigate("editor/$origin")
    }

    SharedTransitionLayout {
        NavHost(
            navController = navController,
            startDestination = HomeRoute,
            modifier = modifier,
            enterTransition = { EnterTransition.None },
            exitTransition = { ExitTransition.None },
            popEnterTransition = { EnterTransition.None },
            popExitTransition = {
                scaleOut(
                    targetScale = 0.9f,
                    transformOrigin = TransformOrigin(0.5f, 0.5f),
                    animationSpec = tween(
                        durationMillis = NavigationTransitionDuration,
                        easing = FastOutSlowInEasing,
                    ),
                ) + slideOutHorizontally(
                    animationSpec = tween(
                        durationMillis = NavigationTransitionDuration,
                        easing = FastOutSlowInEasing,
                    ),
                ) { width -> width / 8 }
            },
        ) {
            composable(HomeRoute) {
                HomeScreen(
                    savedProjects = savedProjects,
                    featuredProjects = featured,
                    onCreateWallpaper = {
                        val base = featured.first().copy(
                            id = "project-${System.currentTimeMillis()}",
                            name = "Untitled wallpaper",
                        )
                        openEditorWith("create", base)
                    },
                    onRandomWallpaper = {
                        val moods = WallpaperMood.entries
                        val mood = moods[(System.nanoTime() % moods.size).toInt().coerceAtLeast(0)]
                        val generated = WallpaperGenerator.generate(mood = mood)
                        openEditorWith("surprise", generated)
                    },
                    onOpenProject = { origin, project ->
                        val editable = if (origin.startsWith("featured-")) {
                            project.copy(id = "project-${System.currentTimeMillis()}")
                        } else {
                            project
                        }
                        openEditorWith(origin, editable)
                    },
                    sharedTransitionScope = this@SharedTransitionLayout,
                    animatedVisibilityScope = this@composable,
                )
            }

            composable(
                route = EditorRoute,
                arguments = listOf(
                    navArgument("origin") { type = NavType.StringType },
                ),
            ) { backStackEntry ->
                val origin = backStackEntry.arguments?.getString("origin") ?: "create"
                val initial = activeProject ?: featured.first()
                EditorScreen(
                    origin = origin,
                    initialProject = initial,
                    onProjectChanged = { updated ->
                        repo.save(updated)
                        activeProject = updated
                        savedProjects = repo.list()
                    },
                    onNavigateBack = {
                        savedProjects = repo.list()
                        navController.popBackStack()
                    },
                    sharedTransitionScope = this@SharedTransitionLayout,
                    animatedVisibilityScope = this@composable,
                )
            }
        }
    }
}
