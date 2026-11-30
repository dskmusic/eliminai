package com.dskmusic.eliminai.ui

import android.content.res.Configuration
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Redo
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.Brush
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Compare
import androidx.compose.material.icons.filled.CropSquare
import androidx.compose.material.icons.filled.FitScreen
import androidx.compose.material.icons.filled.Gesture
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PanTool
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.dskmusic.eliminai.EliminaiApp
import com.dskmusic.eliminai.Nav
import com.dskmusic.eliminai.R
import com.dskmusic.eliminai.Screen
import com.dskmusic.eliminai.editor.EditorViewModel
import com.dskmusic.eliminai.editor.Mode
import com.dskmusic.eliminai.editor.Tool
import kotlinx.coroutines.CoroutineScope

@Composable
fun EditorScreen(vm: EditorViewModel, nav: Nav, onExit: () -> Unit) {
    val ctx = LocalContext.current
    val vt = remember { ViewTransform() }
    val scope = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }
    val landscape = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE
    var menu by remember { mutableStateOf(false) }

    LaunchedEffect(vm.msg?.id) {
        vm.msg?.let { m -> snackbar.showSnackbar(if (m.arg != null) ctx.getString(m.res, m.arg) else ctx.getString(m.res)) }
    }
    val bgPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri -> if (uri != null) vm.setBgImage(uri) }
    val perm = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { vm.save() }
    fun doSave() {
        if (Build.VERSION.SDK_INT < 29 && ctx.checkSelfPermission(android.Manifest.permission.WRITE_EXTERNAL_STORAGE) != android.content.pm.PackageManager.PERMISSION_GRANTED)
            perm.launch(android.Manifest.permission.WRITE_EXTERNAL_STORAGE)
        else vm.save()
    }
    vm.needGroup?.let { g -> NeedModelDialog(g, { vm.needGroup = null }, { vm.needGroup = null; nav.push(Screen.Models) }) }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbar) },
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.app_name)) },
                navigationIcon = { BackButton(onExit) },
                actions = {
                    IconButton({ vm.undo() }, enabled = vm.history.canUndo && vm.busyRes == null) { Icon(Icons.AutoMirrored.Filled.Undo, stringResource(R.string.undo)) }
                    IconButton({ vm.redo() }, enabled = vm.history.canRedo && vm.busyRes == null) { Icon(Icons.AutoMirrored.Filled.Redo, stringResource(R.string.redo)) }
                    // Mantener pulsado = ver la imagen original.
                    Box(
                        Modifier.size(48.dp).pointerInput(Unit) { detectTapGestures(onPress = { vm.comparing = true; tryAwaitRelease(); vm.comparing = false }) },
                        contentAlignment = Alignment.Center,
                    ) { Icon(Icons.Default.Compare, stringResource(R.string.compare)) }
                    Box {
                        IconButton({ menu = true }) { Icon(Icons.Default.MoreVert, null) }
                        DropdownMenu(menu, { menu = false }) {
                            DropdownMenuItem({ Text(stringResource(R.string.save)) }, { menu = false; doSave() })
                            DropdownMenuItem({ Text(stringResource(R.string.share)) }, { menu = false; vm.share { ctx.startActivity(it) } })
                        }
                    }
                },
            )
        },
    ) { pad ->
        Box(Modifier.padding(pad).fillMaxSize()) {
            if (vm.work == null) {
                Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                    if (vm.loading) { CircularProgressIndicator(); Text(stringResource(R.string.loading), Modifier.padding(top = 12.dp)) }
                    else { Text(stringResource(R.string.err_decode)); TextButton(onExit) { Text(stringResource(R.string.back)) } }
                }
            } else if (landscape) {
                Row(Modifier.fillMaxSize()) {
                    CanvasArea(vm, vt, scope, Modifier.weight(1f).fillMaxHeight())
                    Panel(vm, vt, { bgPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }, Modifier.width(340.dp).fillMaxHeight())
                }
            } else {
                Column(Modifier.fillMaxSize()) {
                    CanvasArea(vm, vt, scope, Modifier.weight(1f).fillMaxWidth())
                    Panel(vm, vt, { bgPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }, Modifier.fillMaxWidth().heightIn(max = 320.dp))
                }
            }
        }
    }
}

@Composable
private fun CanvasArea(vm: EditorViewModel, vt: ViewTransform, scope: CoroutineScope, modifier: Modifier) {
    Box(modifier.background(MaterialTheme.colorScheme.surfaceVariant)) {
        EditorCanvas(vm, vt, Modifier.fillMaxSize())
        Row(Modifier.align(Alignment.TopEnd).padding(6.dp)) {
            IconButton({ vt.fitScreen(scope) }) { Icon(Icons.Default.FitScreen, stringResource(R.string.fit_screen)) }
            IconButton({ vt.actualPixels(scope) }) { Icon(Icons.Default.ZoomIn, stringResource(R.string.actual_pixels)) }
        }
        vm.busyRes?.let { r ->
            Box(Modifier.fillMaxSize().background(androidx.compose.ui.graphics.Color(0x66000000)), contentAlignment = Alignment.Center) {
                Surface(shape = RoundedCornerShape(16.dp), tonalElevation = 6.dp) {
                    Column(Modifier.padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(stringResource(r), style = MaterialTheme.typography.titleSmall)
                        if (vm.progress > 0f) LinearProgressIndicator({ vm.progress }, Modifier.width(180.dp)) else LinearProgressIndicator(Modifier.width(180.dp))
                        OutlinedButton({ vm.cancelAi() }) { Text(stringResource(R.string.cancel)) }
                    }
                }
            }
        }
    }
}

@Composable
private fun ToolChip(selected: Boolean, label: Int, icon: ImageVector, onClick: () -> Unit) {
    FilterChip(selected, onClick, { Text(stringResource(label)) }, leadingIcon = { Icon(icon, null, Modifier.size(18.dp)) })
}

@Composable
private fun Panel(vm: EditorViewModel, vt: ViewTransform, pickBg: () -> Unit, modifier: Modifier) {
    val busy = vm.busyRes != null
    Surface(modifier, color = MaterialTheme.colorScheme.surfaceContainer) {
        Column(Modifier.verticalScroll(rememberScrollState()).padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(vm.mode == Mode.REMOVE, { vm.setMode(Mode.REMOVE) }, { Text(stringResource(R.string.mode_remove)) }, enabled = !busy)
                FilterChip(vm.mode == Mode.BG, { vm.setMode(Mode.BG) }, { Text(stringResource(R.string.mode_bg)) }, enabled = !busy)
            }
            if (vm.mode == Mode.REMOVE) RemovePanel(vm, busy) else BgPanel(vm, busy, pickBg)
        }
    }
}

@Composable
private fun BrushControls(vm: EditorViewModel) {
    LabeledSlider(stringResource(R.string.brush_size), vm.brush, 6f..120f, "${vm.brush.toInt()}") { vm.brush = it }
    LabeledSlider(stringResource(R.string.hardness), vm.hardness, 0f..1f, "${(vm.hardness * 100).toInt()} %") { vm.hardness = it }
}

@Composable
private fun RemovePanel(vm: EditorViewModel, busy: Boolean) {
    Row(Modifier.horizontalScrollCompat(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        ToolChip(vm.tool == Tool.HAND, R.string.tool_hand, Icons.Default.PanTool) { vm.selectTool(Tool.HAND) }
        ToolChip(vm.tool == Tool.BRUSH, R.string.tool_brush, Icons.Default.Brush) { vm.selectTool(Tool.BRUSH) }
        ToolChip(vm.tool == Tool.ERASER, R.string.tool_eraser, Icons.Default.Clear) { vm.selectTool(Tool.ERASER) }
        ToolChip(vm.tool == Tool.LASSO, R.string.tool_lasso, Icons.Default.Gesture) { vm.selectTool(Tool.LASSO) }
        ToolChip(vm.tool == Tool.RECT, R.string.tool_rect, Icons.Default.CropSquare) { vm.selectTool(Tool.RECT) }
        ToolChip(vm.tool == Tool.TAP, R.string.tool_tap, Icons.Default.TouchApp) { vm.selectTool(Tool.TAP) }
        ToolChip(vm.tool == Tool.TEXT, R.string.tool_text, Icons.Default.TextFields) { vm.selectTool(Tool.TEXT) }
        ToolChip(vm.tool == Tool.OBJECTS, R.string.tool_objects, Icons.Default.Category) { vm.selectTool(Tool.OBJECTS) }
    }
    when (vm.tool) {
        Tool.BRUSH, Tool.ERASER -> BrushControls(vm)
        Tool.TAP -> {
            Text(stringResource(R.string.tap_hint), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                FilterChip(vm.samPositive, { vm.samPositive = true }, { Text(stringResource(R.string.sam_positive)) })
                FilterChip(!vm.samPositive, { vm.samPositive = false }, { Text(stringResource(R.string.sam_negative)) })
                TextButton({ vm.samReset() }, enabled = vm.samPoints.isNotEmpty() && !busy) { Text(stringResource(R.string.sam_reset)) }
                TextButton({ vm.samDone() }, enabled = vm.samPoints.isNotEmpty() && !busy) { Text(stringResource(R.string.sam_done)) }
            }
        }
        Tool.TEXT, Tool.OBJECTS -> {
            val isText = vm.tool == Tool.TEXT
            Text(stringResource(if (isText) R.string.text_hint else R.string.objects_hint), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            OutlinedButton({ if (isText) vm.detectText() else vm.detectObjects() }, enabled = !busy, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(if (isText) R.string.detect_text else R.string.detect_objects))
            }
            if (vm.boxes.isNotEmpty() && vm.boxesKind == vm.tool) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton({ vm.setAllBoxes(true) }) { Text(stringResource(R.string.select_all)) }
                    TextButton({ vm.setAllBoxes(false) }) { Text(stringResource(R.string.select_none)) }
                    TextButton({ vm.boxesToMask(false) }, enabled = !busy) { Text(stringResource(R.string.add_to_selection)) }
                }
                Button({ vm.boxesToMask(true) }, enabled = !busy, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(if (isText) R.string.remove_text else R.string.remove_selected))
                }
            }
        }
        else -> {}
    }
    if (vm.tool == Tool.LASSO || vm.tool == Tool.RECT) Text(stringResource(R.string.shape_hint), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    HorizontalDivider()
    Row(Modifier.horizontalScrollCompat(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedButton({ vm.invertMask() }, enabled = !busy) { Text(stringResource(R.string.invert)) }
        OutlinedButton({ vm.growMask(4) }, enabled = !busy) { Text(stringResource(R.string.grow)) }
        OutlinedButton({ vm.growMask(-4) }, enabled = !busy) { Text(stringResource(R.string.shrink)) }
        OutlinedButton({ vm.clearMask() }, enabled = !busy) { Text(stringResource(R.string.clear_selection)) }
    }
    LabeledSlider(stringResource(R.string.expand_edge), vm.expandPx.toFloat(), 0f..30f, "${vm.expandPx} px") { vm.expandPx = it.toInt() }
    Button({ vm.removeSelection() }, enabled = !busy, modifier = Modifier.fillMaxWidth()) {
        Icon(Icons.Default.AutoFixHigh, null); Text(stringResource(R.string.remove_btn), Modifier.padding(start = 8.dp))
    }
}

@Composable
private fun BgPanel(vm: EditorViewModel, busy: Boolean, pickBg: () -> Unit) {
    val matteRev = vm.matteRev   // el panel reacciona al aparecer/desaparecer el recorte
    if (matteRev >= 0 && vm.matte == null) {
        Text(stringResource(R.string.bg_hint), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Button({ vm.removeBackground() }, enabled = !busy, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.bg_detect)) }
        OutlinedButton({ vm.matteFromSelection() }, enabled = !busy, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.bg_from_selection)) }
        return
    }
    Row(Modifier.horizontalScrollCompat(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        ToolChip(vm.tool == Tool.HAND, R.string.tool_hand, Icons.Default.PanTool) { vm.selectTool(Tool.HAND) }
        ToolChip(vm.tool == Tool.RESTORE, R.string.tool_restore, Icons.Default.Brush) { vm.selectTool(Tool.RESTORE) }
        ToolChip(vm.tool == Tool.ERASE_BG, R.string.tool_erase_bg, Icons.Default.Clear) { vm.selectTool(Tool.ERASE_BG) }
    }
    if (vm.tool == Tool.RESTORE || vm.tool == Tool.ERASE_BG) BrushControls(vm)
    LabeledSlider(stringResource(R.string.bg_edge_shift), vm.edgeShift.toFloat(), -12f..12f, "${vm.edgeShift} px") { vm.edgeShift = it.toInt() }
    LabeledSlider(stringResource(R.string.bg_edge_feather), vm.edgeFeather.toFloat(), 0f..12f, "${vm.edgeFeather} px") { vm.edgeFeather = it.toInt() }
    Row(Modifier.horizontalScrollCompat(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedButton({ vm.applyEdge() }, enabled = !busy) { Text(stringResource(R.string.bg_apply_edge)) }
        OutlinedButton({ vm.invertMatte() }, enabled = !busy) { Text(stringResource(R.string.invert)) }
    }
    HorizontalDivider()
    val kinds = listOf(R.string.bg_transparent, R.string.bg_color, R.string.bg_gradient, R.string.bg_blur, R.string.bg_image)
    Row(Modifier.horizontalScrollCompat(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        kinds.forEachIndexed { i, r -> FilterChip(vm.bg.kind == i, { if (i == 4 && vm.bg.image == null) pickBg() else vm.bg = vm.bg.copy(kind = i) }, { Text(stringResource(r)) }) }
    }
    when (vm.bg.kind) {
        1 -> ColorField(stringResource(R.string.color_1), vm.bg.color1) { vm.bg = vm.bg.copy(color1 = it) }
        2 -> { ColorField(stringResource(R.string.color_1), vm.bg.color1) { vm.bg = vm.bg.copy(color1 = it) }; ColorField(stringResource(R.string.color_2), vm.bg.color2) { vm.bg = vm.bg.copy(color2 = it) } }
        3 -> LabeledSlider(stringResource(R.string.blur_amount), vm.bg.blur.toFloat(), 4f..48f, "${vm.bg.blur}") { vm.bg = vm.bg.copy(blur = it.toInt()) }
        4 -> OutlinedButton(pickBg, Modifier.fillMaxWidth()) { Text(stringResource(R.string.bg_pick_image)) }
    }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
        Button({ vm.applyBackground() }, enabled = !busy, modifier = Modifier.weight(1f)) { Text(stringResource(R.string.bg_apply)) }
        OutlinedButton({ vm.discardMatte() }, enabled = !busy) { Text(stringResource(R.string.bg_discard)) }
    }
}
