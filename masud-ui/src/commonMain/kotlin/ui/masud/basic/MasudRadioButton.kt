// Copyright 2026, masud-ui contributors
// SPDX-License-Identifier: Apache-2.0

package ui.masud.basic

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import ui.masud.anim.MasudMotionTokens
import ui.masud.anim.masudReduceMotion
import ui.masud.basic.parts.controlAlpha
import ui.masud.effect.glow.masudPressIndication
import ui.masud.shape.LocalMasudPreviewOnly
import ui.masud.shape.MasudCapsule
import ui.masud.shape.masudFocusRing
import ui.masud.theme.MasudTheme

/**
 * 从一组互斥的选项里选一个，例如音质或排序方式。
 * 选项只有两到四个且文字很短时，可以改用 [MasudSegmentedControl]。可以多选时用 [MasudCheckbox]。
 *
 * 每个选项放一个，由调用方保存选中的是哪一项。单独使用时，给外层加 `Modifier.selectableGroup()`，并为每个按钮设置 `contentDescription`。
 *
 * 放在列表行尾时让整行可点：给 `MasudListRow` 传 `onClick`、`selected` 和 `role = Role.RadioButton`，这里的 [onClick] 传 `null`。
 *
 * @param selected 当前选项是否选中。
 * @param onClick 点击时调用。传 `null` 时只显示状态，点击交给外层处理。
 */
@Composable
public fun MasudRadioButton(
    selected: Boolean,
    onClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    colors: MasudRadioButtonColors = MasudRadioButtonDefaults.colors(),
) {
    val fraction = animateFloatAsState(
        if (selected) 1f else 0f,
        if (masudReduceMotion()) snap() else MasudMotionTokens.Settle,
        label = "selection",
    )
    val target = MasudRadioButtonDefaults.TouchSize
    val previewOnly = LocalMasudPreviewOnly.current
    val input = if (onClick == null) {
        Modifier
    } else {
        Modifier
            .sizeIn(minWidth = target, minHeight = target)
            .masudFocusRing(MasudCapsule, inset = 4.dp)
            .selectable(
                selected = selected,
                interactionSource = null,
                indication = masudPressIndication(MasudTheme.shapes.full),
                enabled = enabled && !previewOnly,
                role = Role.RadioButton,
                onClick = onClick,
            )
    }
    Box(modifier.then(input), contentAlignment = Alignment.Center) {
        Canvas(Modifier.size(MasudRadioButtonDefaults.Size).alpha(controlAlpha(enabled))) {
            val progress = fraction.value.coerceIn(0f, 1f)
            val stroke = 2.dp.toPx().coerceAtMost(size.minDimension / 2f)
            val radius = (size.minDimension - stroke) / 2f
            drawCircle(lerp(colors.unselected, colors.selected, progress), radius, style = Stroke(stroke))
            if (progress > 0f) drawCircle(colors.selected, radius * 0.55f * progress)
        }
    }
}
