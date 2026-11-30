package com.dskmusic.eliminai.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.Brush
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.CropSquare
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Gesture
import androidx.compose.material.icons.filled.InvertColors
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.PanTool
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.dskmusic.eliminai.R
import com.dskmusic.eliminai.editor.EditorViewModel
import com.dskmusic.eliminai.editor.Mode
import com.dskmusic.eliminai.editor.Tool

@Composable
private fun ToolTile(selected: Boolean, label: Int, icon: ImageVector, onClick: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    Column(
        Modifier.clip(RoundedCornerShape(14.dp)).background(if (selected) cs.primaryContainer else cs.surfaceContainerHigh)
            .clickable(onClick = onClick).padding(horizontal = 12.dp, vertical = 8.dp).widthIn(min = 62.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(icon, null, Modifier.size(22.dp), tint = if (selected) cs.primary else cs.onSurfaceVariant)
        Text(stringResource(label), style = MaterialTheme.typography.labelSmall, maxLines = 1, color = if (selected) cs.onSurface else cs.onSurfaceVariant)
    }
}

@Composable
private fun ModeSwitch(vm: EditorViewModel, busy: Boolean) {
    val cs = MaterialTheme.colorScheme
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(cs.surfaceContainerHigh).padding(4.dp)) {
        listOf(Triple(Mode.REMOVE, R.string.mode_remove, Icons.Default.AutoFixHigh), Triple(Mode.BG, R.string.mode_bg, Icons.Default.Layers)).forEach { (m, label, icon) ->
            val on = vm.mode == m
            Row(
                Modifier.weight(1f).clip(RoundedCornerShape(20.dp)).background(if (on) cs.primary else Color.Transparent)
                    .clickable(enabled = !busy) { vm.switchMode(m) }.padding(vertical = 8.dp),
                horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(icon, null, Modifier.size(18.dp), tint = if (on) cs.onPrimary else cs.onSurfaceVariant)
                Text(stringResource(label), Modifier.padding(start = 6.dp), style = MaterialTheme.typography.labelLarge, color = if (on) cs.onPrimary else cs.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun OptionsCard(content: @Composable ColumnScope.() -> Unit) {
    Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surfaceContainerHigh, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp), content = content)
    }
}

@Composable
private fun Hint(r: Int) = Text(stringResource(r), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)

@Composable
private fun SmallBtn(icon: ImageVector?, label: Int, enabled: Boolean, onClick: () -> Unit) {
    OutlinedButton(onClick, enabled = enabled) {
        if (icon != null) Icon(icon, null, Modifier.size(18.dp))
        Text(stringResource(label), Modifier.padding(start = if (icon != null) 4.dp else 0.dp), maxLines = 1)
    }
}

@Composable
internal fun Panel(vm: EditorViewModel, pickBg: () -> Unit, modifier: Modifier) {
    val busy = vm.busyRes != null
    Surface(modifier, color = MaterialTheme.colorScheme.surfaceContainer, shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp)) {
        Column {
            Box(Modifier.padding(start = 12.dp, end = 12.dp, top = 10.dp, bottom = 6.dp)) { ModeSwitch(vm, busy) }
            Column(
                Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()).padding(horizontal = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (vm.mode == Mode.REMOVE) RemoveContent(vm, busy) else BgContent(vm, busy, pickBg)
            }
            // Acción principal siempre visible, fuera del scroll.
            Row(Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (vm.mode == Mode.REMOVE) RemoveAction(vm, busy) else BgAction(vm, busy)
            }
        }
    }
}

@Composable
private fun BrushControls(vm: EditorViewModel) {
    LabeledSlider(stringResource(R.string.brush_size), vm.brush, 6f..120f, "${vm.brush.toInt()}") { vm.brush = it }
    LabeledSlider(stringResource(R.string.hardness), vm.hardness, 0f..1f, "${(vm.hardness * 100).toInt()} %") { vm.hardness = it }
}

@Composable
private fun RemoveContent(vm: EditorViewModel, busy: Boolean) {
    val toolsScroll = rememberHintedRowScroll({ vm.toolsHinted }, { vm.toolsHinted = true })
    Row(Modifier.horizontalScroll(toolsScroll), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        ToolTile(vm.tool == Tool.HAND, R.string.tool_hand, Icons.Default.PanTool) { vm.selectTool(Tool.HAND) }
        ToolTile(vm.tool == Tool.BRUSH, R.string.tool_brush, Icons.Default.Brush) { vm.selectTool(Tool.BRUSH) }
        ToolTile(vm.tool == Tool.ERASER, R.string.tool_eraser, Icons.Default.Clear) { vm.selectTool(Tool.ERASER) }
        ToolTile(vm.tool == Tool.LASSO, R.string.tool_lasso, Icons.Default.Gesture) { vm.selectTool(Tool.LASSO) }
        ToolTile(vm.tool == Tool.RECT, R.string.tool_rect, Icons.Default.CropSquare) { vm.selectTool(Tool.RECT) }
        ToolTile(vm.tool == Tool.TAP, R.string.tool_tap, Icons.Default.TouchApp) { vm.selectTool(Tool.TAP) }
        ToolTile(vm.tool == Tool.TEXT, R.string.tool_text, Icons.Default.TextFields) { vm.selectTool(Tool.TEXT) }
        ToolTile(vm.tool == Tool.OBJECTS, R.string.tool_objects, Icons.Default.Category) { vm.selectTool(Tool.OBJECTS) }
    }
    OptionsCard {
        when (vm.tool) {
            Tool.BRUSH, Tool.ERASER -> BrushControls(vm)
            Tool.LASSO, Tool.RECT -> Hint(R.string.shape_hint)
            Tool.TAP -> {
                Hint(R.string.tap_hint)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    FilterChip(vm.samPositive, { vm.samPositive = true }, { Text(stringResource(R.string.sam_positive)) }, leadingIcon = { Icon(Icons.Default.Add, null, Modifier.size(18.dp)) })
                    FilterChip(!vm.samPositive, { vm.samPositive = false }, { Text(stringResource(R.string.sam_negative)) }, leadingIcon = { Icon(Icons.Default.Remove, null, Modifier.size(18.dp)) })
                    SmallBtn(null, R.string.sam_reset, vm.samPoints.isNotEmpty() && !busy) { vm.samReset() }
                    Button({ vm.samDone() }, enabled = vm.samPoints.isNotEmpty() && !busy) {
                        Icon(Icons.Default.Check, null, Modifier.size(18.dp)); Text(stringResource(R.string.sam_done), Modifier.padding(start = 4.dp), maxLines = 1)
                    }
                }
            }
            Tool.TEXT, Tool.OBJECTS -> {
                val isText = vm.tool == Tool.TEXT
                Hint(if (isText) R.string.text_hint else R.string.objects_hint)
                OutlinedButton({ if (isText) vm.detectText() else vm.detectObjects() }, enabled = !busy, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(if (isText) R.string.detect_text else R.string.detect_objects))
                }
                if (vm.boxes.isNotEmpty() && vm.boxesKind == vm.tool) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TextButton({ vm.setAllBoxes(true) }) { Text(stringResource(R.string.select_all)) }
                        TextButton({ vm.setAllBoxes(false) }) { Text(stringResource(R.string.select_none)) }
                        TextButton({ vm.boxesToMask(false) }, enabled = !busy) { Text(stringResource(R.string.add_to_selection), maxLines = 1) }
                    }
                    Button({ vm.boxesToMask(true) }, enabled = !busy, modifier = Modifier.fillMaxWidth()) {
                        Text(stringResource(if (isText) R.string.remove_text else R.string.remove_selected))
                    }
                }
            }
            else -> Hint(R.string.hand_hint)
        }
    }
    OptionsCard {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            SmallBtn(Icons.Default.InvertColors, R.string.invert, !busy) { vm.invertMask() }
            SmallBtn(Icons.Default.Add, R.string.grow, !busy) { vm.growMask(4) }
            SmallBtn(Icons.Default.Remove, R.string.shrink, !busy) { vm.growMask(-4) }
            SmallBtn(Icons.Default.Delete, R.string.clear_selection, !busy) { vm.clearMask() }
        }
        LabeledSlider(stringResource(R.string.expand_edge), vm.expandPx.toFloat(), 0f..30f, "${vm.expandPx} px") { vm.expandPx = it.toInt() }
    }
}

@Composable
private fun RowScope.RemoveAction(vm: EditorViewModel, busy: Boolean) {
    Button({ vm.removeSelection() }, enabled = !busy, modifier = Modifier.weight(1f)) {
        Icon(Icons.Default.AutoFixHigh, null); Text(stringResource(R.string.remove_btn), Modifier.padding(start = 8.dp))
    }
}

@Composable
private fun BgContent(vm: EditorViewModel, busy: Boolean, pickBg: () -> Unit) {
    val matteRev = vm.matteRev   // el panel reacciona al aparecer/desaparecer el recorte
    if (matteRev >= 0 && vm.matte == null) {
        OptionsCard {
            Hint(R.string.bg_hint)
            OutlinedButton({ vm.matteFromSelection() }, enabled = !busy, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.bg_from_selection)) }
        }
        return
    }
    Row(Modifier.horizontalScrollCompat(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        ToolTile(vm.tool == Tool.HAND, R.string.tool_hand, Icons.Default.PanTool) { vm.selectTool(Tool.HAND) }
        ToolTile(vm.tool == Tool.RESTORE, R.string.tool_restore, Icons.Default.Brush) { vm.selectTool(Tool.RESTORE) }
        ToolTile(vm.tool == Tool.ERASE_BG, R.string.tool_erase_bg, Icons.Default.Clear) { vm.selectTool(Tool.ERASE_BG) }
    }
    if (vm.tool == Tool.RESTORE || vm.tool == Tool.ERASE_BG) OptionsCard { BrushControls(vm) }
    OptionsCard {
        LabeledSlider(stringResource(R.string.bg_edge_shift), vm.edgeShift.toFloat(), -12f..12f, "${vm.edgeShift} px") { vm.edgeShift = it.toInt() }
        LabeledSlider(stringResource(R.string.bg_edge_feather), vm.edgeFeather.toFloat(), 0f..12f, "${vm.edgeFeather} px") { vm.edgeFeather = it.toInt() }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SmallBtn(null, R.string.bg_apply_edge, !busy) { vm.applyEdge() }
            SmallBtn(null, R.string.invert, !busy) { vm.invertMatte() }
        }
    }
    OptionsCard {
        val kinds = listOf(R.string.bg_transparent, R.string.bg_color, R.string.bg_gradient, R.string.bg_blur, R.string.bg_image)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            kinds.forEachIndexed { i, r -> FilterChip(vm.bg.kind == i, { if (i == 4 && vm.bg.image == null) pickBg() else vm.bg = vm.bg.copy(kind = i) }, { Text(stringResource(r)) }) }
        }
        when (vm.bg.kind) {
            1 -> ColorField(stringResource(R.string.color_1), vm.bg.color1) { vm.bg = vm.bg.copy(color1 = it) }
            2 -> { ColorField(stringResource(R.string.color_1), vm.bg.color1) { vm.bg = vm.bg.copy(color1 = it) }; ColorField(stringResource(R.string.color_2), vm.bg.color2) { vm.bg = vm.bg.copy(color2 = it) } }
            3 -> LabeledSlider(stringResource(R.string.blur_amount), vm.bg.blur.toFloat(), 4f..48f, "${vm.bg.blur}") { vm.bg = vm.bg.copy(blur = it.toInt()) }
            4 -> OutlinedButton(pickBg, Modifier.fillMaxWidth()) { Text(stringResource(R.string.bg_pick_image)) }
        }
    }
}

@Composable
private fun RowScope.BgAction(vm: EditorViewModel, busy: Boolean) {
    val rev = vm.matteRev
    if (rev >= 0 && vm.matte == null) {
        Button({ vm.removeBackground() }, enabled = !busy, modifier = Modifier.weight(1f)) {
            Icon(Icons.Default.AutoFixHigh, null); Text(stringResource(R.string.bg_detect), Modifier.padding(start = 8.dp))
        }
    } else {
        OutlinedButton({ vm.discardMatte() }, enabled = !busy) { Text(stringResource(R.string.bg_discard)) }
        Button({ vm.applyBackground() }, enabled = !busy, modifier = Modifier.weight(1f)) {
            Icon(Icons.Default.Check, null); Text(stringResource(R.string.bg_apply), Modifier.padding(start = 8.dp))
        }
    }
}
