package me.xdan.motif.ui.editor

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import me.xdan.motif.export.WallpaperExporter
import me.xdan.motif.export.WallpaperTarget
import me.xdan.motif.model.FillStyle
import me.xdan.motif.model.MotifCanvasPresets
import me.xdan.motif.model.MotifLayer
import me.xdan.motif.model.MotifSeedSwatches
import me.xdan.motif.model.PaletteRole
import me.xdan.motif.model.ShapeKind
import me.xdan.motif.model.WallpaperGenerator
import me.xdan.motif.model.WallpaperMood
import me.xdan.motif.model.WallpaperProject
import me.xdan.motif.ui.components.WallpaperCanvasContent
import me.xdan.motif.ui.theme.MotifTheme

private enum class ToolTab(val symbol: String, val label: String) {
    SHAPE("＋", "Shape"),
    COLOUR("●", "Colour"),
    LAYERS("▧", "Layers"),
    MORE("✦", "Generate"),
}

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun EditorScreen(
    origin: String,
    initialProject: WallpaperProject = remember(origin) { WallpaperGenerator.featuredPresets().first() },
    onProjectChanged: (WallpaperProject) -> Unit = {},
    onNavigateBack: () -> Unit,
    sharedTransitionScope: SharedTransitionScope? = null,
    animatedVisibilityScope: AnimatedVisibilityScope? = null,
    modifier: Modifier = Modifier,
) {
    val screenShape = RoundedCornerShape(32.dp)
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }

    val history = remember(initialProject.id) { EditorHistory(initialProject) }
    var project by remember(initialProject.id) { mutableStateOf(initialProject) }
    var selectedLayerId by remember(initialProject.id) { mutableStateOf(initialProject.layers.lastOrNull()?.id) }
    var activeTab by remember { mutableStateOf(ToolTab.SHAPE) }
    var mood by remember { mutableStateOf(WallpaperMood.PLAYFUL) }
    var snapX by remember { mutableStateOf(false) }
    var snapY by remember { mutableStateOf(false) }
    var showExportDialog by remember { mutableStateOf(false) }
    var exporting by remember { mutableStateOf(false) }
    var historyVersion by remember { mutableIntStateOf(0) }

    fun commitProject(next: WallpaperProject) {
        project = history.commit(next)
        historyVersion++
        onProjectChanged(project)
    }

    fun undo() {
        project = history.undo()
        historyVersion++
        if (selectedLayerId != null && project.layers.none { it.id == selectedLayerId }) {
            selectedLayerId = project.layers.lastOrNull()?.id
        }
        onProjectChanged(project)
    }

    fun redo() {
        project = history.redo()
        historyVersion++
        onProjectChanged(project)
    }

    // Clear center snap guides shortly after gestures finish
    LaunchedEffect(snapX, snapY) {
        if (snapX || snapY) {
            kotlinx.coroutines.delay(550)
            snapX = false
            snapY = false
        }
    }

    val selectedLayer = project.layers.firstOrNull { it.id == selectedLayerId }

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .clip(screenShape),
        containerColor = MaterialTheme.colorScheme.surface,
        snackbarHost = { SnackbarHost(snackbar) },
        topBar = {
            @Suppress("UNUSED_VARIABLE")
            val rev = historyVersion
            EditorTopBar(
                project = project,
                canUndo = history.canUndo,
                canRedo = history.canRedo,
                onNavigateBack = onNavigateBack,
                onUndo = ::undo,
                onRedo = ::redo,
                onExport = { showExportDialog = true },
            )
        },
        bottomBar = {
            EditorTools(
                activeTab = activeTab,
                onSelectTab = { activeTab = it },
                project = project,
                selectedLayer = selectedLayer,
                mood = mood,
                onSelectMood = { mood = it },
                onAddShape = { kind ->
                    val (next, added) = EditorOperations.addLayer(project, kind)
                    selectedLayerId = added.id
                    commitProject(next)
                },
                onDuplicateSelected = {
                    val id = selectedLayerId ?: return@EditorTools
                    val (next, copy) = EditorOperations.duplicateLayer(project, id)
                    if (copy != null) {
                        selectedLayerId = copy.id
                        commitProject(next)
                    }
                },
                onDeleteSelected = {
                    val id = selectedLayerId ?: return@EditorTools
                    val next = EditorOperations.deleteLayer(project, id)
                    selectedLayerId = next.layers.lastOrNull()?.id
                    commitProject(next)
                },
                onUpdateSelected = { transform ->
                    val id = selectedLayerId ?: return@EditorTools
                    commitProject(EditorOperations.updateLayer(project, id, transform))
                },
                onUpdateProject = { commitProject(it) },
                onSelectLayer = { selectedLayerId = it },
                onMoveLayerZ = { id, delta ->
                    commitProject(EditorOperations.moveLayerZ(project, id, delta))
                },
                onToggleVisible = { id ->
                    commitProject(EditorOperations.updateLayer(project, id) { it.copy(visible = !it.visible) })
                },
                onRegenerate = {
                    val next = EditorOperations.regenerate(project, mood)
                    selectedLayerId = next.layers.lastOrNull()?.id
                    commitProject(next)
                },
            )
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 24.dp, vertical = 12.dp),
            contentAlignment = Alignment.Center,
        ) {
            InteractiveWallpaperCanvas(
                origin = origin,
                project = project,
                selectedLayerId = selectedLayerId,
                showSnapX = snapX,
                showSnapY = snapY,
                onSelectLayer = { selectedLayerId = it },
                onGestureStart = { history.beginGestureSnapshot() },
                onTransformLive = { dxFrac, dyFrac, zoom, rotDelta ->
                    val id = selectedLayerId ?: return@InteractiveWallpaperCanvas
                    val (updated, snap) = EditorOperations.applyTransform(project, id, dxFrac, dyFrac, zoom, rotDelta)
                    project = history.replaceLive(updated)
                    snapX = snap.snappedCenterX
                    snapY = snap.snappedCenterY
                },
                onGestureEnd = {
                    historyVersion++
                    onProjectChanged(project)
                },
                sharedTransitionScope = sharedTransitionScope,
                animatedVisibilityScope = animatedVisibilityScope,
            )
        }
    }

    if (showExportDialog) {
        ExportDialog(
            project = project,
            exporting = exporting,
            onDismiss = { if (!exporting) showExportDialog = false },
            onSavePng = {
                exporting = true
                scope.launch {
                    val result = withContext(Dispatchers.IO) {
                        WallpaperExporter.savePngToGallery(context, project)
                    }
                    exporting = false
                    showExportDialog = false
                    snackbar.showSnackbar(
                        result.fold(
                            onSuccess = { name -> "Saved to Pictures/Motif/$name" },
                            onFailure = { err -> "Export failed: ${err.message}" },
                        ),
                    )
                }
            },
            onApply = { target ->
                exporting = true
                scope.launch {
                    val result = withContext(Dispatchers.IO) {
                        WallpaperExporter.applyWallpaper(context, project, target)
                    }
                    exporting = false
                    showExportDialog = false
                    snackbar.showSnackbar(
                        result.fold(
                            onSuccess = { "Applied to ${target.label}" },
                            onFailure = { err -> "Could not apply: ${err.message}" },
                        ),
                    )
                }
            },
        )
    }
}

@Composable
private fun EditorTopBar(
    project: WallpaperProject,
    canUndo: Boolean,
    canRedo: Boolean,
    onNavigateBack: () -> Unit,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    onExport: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = onNavigateBack) {
            Text(text = "←", style = MaterialTheme.typography.headlineSmall)
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = project.name,
                style = MaterialTheme.typography.titleLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = "${project.widthPx} × ${project.heightPx} · ${project.layers.size} layers",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        IconButton(onClick = onUndo, enabled = canUndo) {
            Text("↶", style = MaterialTheme.typography.titleLarge)
        }
        IconButton(onClick = onRedo, enabled = canRedo) {
            Text("↷", style = MaterialTheme.typography.titleLarge)
        }
        Spacer(Modifier.width(4.dp))
        Button(
            onClick = onExport,
            shape = RoundedCornerShape(20.dp, 20.dp, 20.dp, 8.dp),
        ) {
            Text("Export")
        }
    }
}

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
private fun InteractiveWallpaperCanvas(
    origin: String,
    project: WallpaperProject,
    selectedLayerId: String?,
    showSnapX: Boolean,
    showSnapY: Boolean,
    onSelectLayer: (String?) -> Unit,
    onGestureStart: () -> Unit,
    onTransformLive: (dxFrac: Float, dyFrac: Float, zoom: Float, rotDelta: Float) -> Unit,
    onGestureEnd: () -> Unit,
    sharedTransitionScope: SharedTransitionScope?,
    animatedVisibilityScope: AnimatedVisibilityScope?,
) {
    var canvasSize by remember { mutableStateOf(IntSize.Zero) }
    val latestProject by rememberUpdatedState(project)
    val latestSelected by rememberUpdatedState(selectedLayerId)
    val latestOnSelect by rememberUpdatedState(onSelectLayer)
    val latestOnTransform by rememberUpdatedState(onTransformLive)
    val latestOnStart by rememberUpdatedState(onGestureStart)
    val latestOnEnd by rememberUpdatedState(onGestureEnd)

    Surface(
        modifier = Modifier
            .fillMaxWidth(0.74f)
            .widthIn(max = 330.dp)
            .aspectRatio(project.aspectRatio)
            .wallpaperSharedBounds(
                key = origin,
                shape = RoundedCornerShape(28.dp),
                sharedTransitionScope = sharedTransitionScope,
                animatedVisibilityScope = animatedVisibilityScope,
            )
            .onSizeChanged { canvasSize = it }
            .pointerInput(Unit) {
                detectTapGestures { offset ->
                    val w = canvasSize.width.toFloat()
                    val h = canvasSize.height.toFloat()
                    val hit = latestProject.hitTestTopLayer(offset.x, offset.y, w, h)
                    latestOnSelect(hit?.id)
                }
            }
            .pointerInput(Unit) {
                var gestureActive = false
                detectTransformGestures { _, pan, zoom, rotation ->
                    if (latestSelected == null) return@detectTransformGestures
                    val w = canvasSize.width.toFloat().coerceAtLeast(1f)
                    val h = canvasSize.height.toFloat().coerceAtLeast(1f)
                    if (!gestureActive) {
                        gestureActive = true
                        latestOnStart()
                    }
                    latestOnTransform(pan.x / w, pan.y / h, zoom, rotation)
                    latestOnEnd()
                }
            },
        shape = RoundedCornerShape(28.dp),
        color = Color(project.palette().resolve(project.backgroundRole)),
        shadowElevation = 12.dp,
    ) {
        WallpaperCanvasContent(
            project = project,
            selectedLayerId = selectedLayerId,
            showSnapX = showSnapX,
            showSnapY = showSnapY,
        )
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

@Composable
private fun EditorTools(
    activeTab: ToolTab,
    onSelectTab: (ToolTab) -> Unit,
    project: WallpaperProject,
    selectedLayer: MotifLayer?,
    mood: WallpaperMood,
    onSelectMood: (WallpaperMood) -> Unit,
    onAddShape: (ShapeKind) -> Unit,
    onDuplicateSelected: () -> Unit,
    onDeleteSelected: () -> Unit,
    onUpdateSelected: ((MotifLayer) -> MotifLayer) -> Unit,
    onUpdateProject: (WallpaperProject) -> Unit,
    onSelectLayer: (String) -> Unit,
    onMoveLayerZ: (String, Int) -> Unit,
    onToggleVisible: (String) -> Unit,
    onRegenerate: () -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(topStart = 34.dp, topEnd = 34.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        tonalElevation = 3.dp,
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .size(width = 36.dp, height = 4.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
            )

            AnimatedContent(targetState = activeTab, label = "toolPanel") { tab ->
                when (tab) {
                    ToolTab.SHAPE -> ShapeToolPanel(
                        selectedLayer = selectedLayer,
                        onAddShape = onAddShape,
                        onDuplicate = onDuplicateSelected,
                        onDelete = onDeleteSelected,
                        onRotateStep = { deg -> onUpdateSelected { it.copy(rotationDeg = (it.rotationDeg + deg) % 360f) } },
                        onResetRotation = { onUpdateSelected { it.copy(rotationDeg = 0f) } },
                    )
                    ToolTab.COLOUR -> ColourToolPanel(
                        project = project,
                        selectedLayer = selectedLayer,
                        onUpdateProject = onUpdateProject,
                        onUpdateSelected = onUpdateSelected,
                    )
                    ToolTab.LAYERS -> LayersToolPanel(
                        project = project,
                        selectedLayerId = selectedLayer?.id,
                        onSelect = onSelectLayer,
                        onMoveZ = onMoveLayerZ,
                        onToggleVisible = onToggleVisible,
                    )
                    ToolTab.MORE -> GenerateAndCanvasPanel(
                        project = project,
                        mood = mood,
                        onSelectMood = onSelectMood,
                        onRegenerate = onRegenerate,
                        onUpdateProject = onUpdateProject,
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                ToolTab.entries.forEach { tab ->
                    ToolButton(
                        symbol = tab.symbol,
                        label = tab.label,
                        selected = tab == activeTab,
                        onClick = { onSelectTab(tab) },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

@Composable
private fun ShapeToolPanel(
    selectedLayer: MotifLayer?,
    onAddShape: (ShapeKind) -> Unit,
    onDuplicate: () -> Unit,
    onDelete: () -> Unit,
    onRotateStep: (Float) -> Unit,
    onResetRotation: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Add shape", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(ShapeKind.entries) { kind ->
                FilledTonalButton(
                    onClick = { onAddShape(kind) },
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                ) {
                    Text(kind.label)
                }
            }
        }
        if (selectedLayer != null) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    selectedLayer.name,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                OutlinedButton(onClick = { onRotateStep(15f) }, contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)) {
                    Text("+15°")
                }
                OutlinedButton(onClick = onResetRotation, contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)) {
                    Text("0°")
                }
                OutlinedButton(onClick = onDuplicate, contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)) {
                    Text("Copy")
                }
                TextButton(onClick = onDelete, contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)) {
                    Text("Delete", color = MaterialTheme.colorScheme.error)
                }
            }
        } else {
            Text(
                "Tap any shape on the canvas to drag, pinch-scale, or rotate it.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun ColourToolPanel(
    project: WallpaperProject,
    selectedLayer: MotifLayer?,
    onUpdateProject: (WallpaperProject) -> Unit,
    onUpdateSelected: ((MotifLayer) -> MotifLayer) -> Unit,
) {
    val palette = project.palette()
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Seed palette", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
            FilterChip(
                selected = project.dark,
                onClick = { onUpdateProject(project.copy(dark = !project.dark)) },
                label = { Text(if (project.dark) "Dark" else "Light") },
            )
        }
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(MotifSeedSwatches) { (_, argb) ->
                val active = project.seedArgb == argb
                Surface(
                    onClick = { onUpdateProject(project.copy(seedArgb = argb)) },
                    shape = CircleShape,
                    color = Color(argb),
                    border = if (active) BorderStroke(3.dp, MaterialTheme.colorScheme.onSurface) else null,
                    modifier = Modifier.size(34.dp),
                ) {}
            }
        }
        val roles = listOf(
            PaletteRole.BACKGROUND,
            PaletteRole.PRIMARY,
            PaletteRole.SECONDARY,
            PaletteRole.TERTIARY,
            PaletteRole.PRIMARY_CONTAINER,
            PaletteRole.SECONDARY_CONTAINER,
            PaletteRole.TERTIARY_CONTAINER,
        )
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(roles) { role ->
                val isSelected = if (selectedLayer != null) selectedLayer.colorRole == role else project.backgroundRole == role
                Surface(
                    onClick = {
                        if (selectedLayer != null) onUpdateSelected { it.copy(colorRole = role) }
                        else onUpdateProject(project.copy(backgroundRole = role))
                    },
                    shape = RoundedCornerShape(14.dp),
                    color = Color(palette.resolve(role)),
                    border = if (isSelected) BorderStroke(2.5.dp, MaterialTheme.colorScheme.onSurface) else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.size(width = 42.dp, height = 28.dp),
                ) {}
            }
        }
        if (selectedLayer != null) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                FillStyle.entries.forEach { style ->
                    FilterChip(
                        selected = selectedLayer.fillStyle == style,
                        onClick = { onUpdateSelected { it.copy(fillStyle = style) } },
                        label = { Text(style.label) },
                    )
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Opacity", style = MaterialTheme.typography.labelMedium)
                Slider(
                    value = selectedLayer.opacity,
                    onValueChange = { v -> onUpdateSelected { it.copy(opacity = v) } },
                    valueRange = 0.1f..1f,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun LayersToolPanel(
    project: WallpaperProject,
    selectedLayerId: String?,
    onSelect: (String) -> Unit,
    onMoveZ: (String, Int) -> Unit,
    onToggleVisible: (String) -> Unit,
) {
    val palette = project.palette()
    val reversed = project.layers.asReversed()
    LazyColumn(
        modifier = Modifier.fillMaxWidth().heightIn(max = 156.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        itemsIndexed(reversed, key = { _, l -> l.id }) { revIdx, layer ->
            val selected = layer.id == selectedLayerId
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = if (selected) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
                modifier = Modifier.fillMaxWidth().clickable { onSelect(layer.id) },
            ) {
                Row(
                    Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Box(
                        Modifier
                            .size(18.dp)
                            .clip(CircleShape)
                            .background(Color(palette.resolve(layer.colorRole, layer.customColorArgb))),
                    )
                    Text(
                        layer.name,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.weight(1f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    TextButton(onClick = { onToggleVisible(layer.id) }, contentPadding = PaddingValues(horizontal = 6.dp)) {
                        Text(if (layer.visible) "Hide" else "Show")
                    }
                    TextButton(
                        onClick = { onMoveZ(layer.id, +1) },
                        enabled = revIdx > 0,
                        contentPadding = PaddingValues(horizontal = 6.dp),
                    ) { Text("↑") }
                    TextButton(
                        onClick = { onMoveZ(layer.id, -1) },
                        enabled = revIdx < reversed.lastIndex,
                        contentPadding = PaddingValues(horizontal = 6.dp),
                    ) { Text("↓") }
                }
            }
        }
    }
}

@Composable
private fun GenerateAndCanvasPanel(
    project: WallpaperProject,
    mood: WallpaperMood,
    onSelectMood: (WallpaperMood) -> Unit,
    onRegenerate: () -> Unit,
    onUpdateProject: (WallpaperProject) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.weight(1f)) {
                items(WallpaperMood.entries) { m ->
                    FilterChip(
                        selected = m == mood,
                        onClick = { onSelectMood(m) },
                        label = { Text(m.label) },
                    )
                }
            }
            Button(onClick = onRegenerate, contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)) {
                Text("Regenerate")
            }
        }
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(MotifCanvasPresets) { preset ->
                val active = project.widthPx == preset.widthPx && project.heightPx == preset.heightPx
                FilterChip(
                    selected = active,
                    onClick = { onUpdateProject(EditorOperations.applyPreset(project, preset)) },
                    label = { Text("${preset.label} (${preset.widthPx}×${preset.heightPx})") },
                )
            }
        }
    }
}

@Composable
private fun ExportDialog(
    project: WallpaperProject,
    exporting: Boolean,
    onDismiss: () -> Unit,
    onSavePng: () -> Unit,
    onApply: (WallpaperTarget) -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Export wallpaper") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "${project.name} · ${project.widthPx} × ${project.heightPx} PNG",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Button(onClick = onSavePng, enabled = !exporting, modifier = Modifier.fillMaxWidth()) {
                    Text(if (exporting) "Rendering…" else "Save PNG to Gallery")
                }
                WallpaperTarget.entries.forEach { target ->
                    FilledTonalButton(
                        onClick = { onApply(target) },
                        enabled = !exporting,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text("Apply to ${target.label}")
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss, enabled = !exporting) { Text("Close") }
        },
    )
}

@Composable
private fun ToolButton(
    symbol: String,
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(20.dp, 20.dp, 20.dp, 8.dp),
        color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.secondaryContainer,
        contentColor = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSecondaryContainer,
    ) {
        Column(
            modifier = Modifier.padding(vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(symbol, style = MaterialTheme.typography.titleMedium)
            Text(label, style = MaterialTheme.typography.labelMedium)
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun EditorScreenPreview() {
    MotifTheme {
        EditorScreen(
            origin = "create",
            onNavigateBack = {},
        )
    }
}
