// Copyright 2026, masud-ui contributors
// SPDX-License-Identifier: Apache-2.0

package ui.masud.basic

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import ui.masud.anim.MasudMotionTokens
import ui.masud.anim.masudReduceMotion
import ui.masud.basic.parts.controlAlpha
import ui.masud.basic.parts.masudPointerInput
import ui.masud.shape.LocalMasudPreviewOnly
import ui.masud.shape.MasudCapsule
import ui.masud.shape.masudFocusRing
import ui.masud.shape.masudKeyboardActivation
import ui.masud.theme.MasudTheme
import ui.masud.utils.lerp
import ui.masud.utils.rememberMasudHaptics

/**
 * [MasudCheckbox] 的颜色。
 *
 * @property checked 选中时的底色。
 * @property checkmark 对勾的颜色。
 * @property ring 未选中时圆圈的颜色。
 */
@Immutable
public data class MasudCheckboxColors(
    /** 勾上后的实心圆 */
    val checked: Color,
    /** 圆里的对勾 */
    val checkmark: Color,
    /** 没勾时的空心圈 */
    val ring: Color,
)

/** 勾选圈的尺寸和配色。 */
public object MasudCheckboxDefaults {
    /** 圆圈的默认直径。 */
    public val Size: Dp = 24.dp

    /** 创建勾选圈的配色。没有传入的颜色取自当前主题。 */
    @Composable
    public fun colors(
        checked: Color = MasudTheme.colorScheme.primary,
        checkmark: Color = MasudTheme.colorScheme.onPrimary,
        ring: Color = MasudTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f),
    ): MasudCheckboxColors = remember(checked, checkmark, ring) { MasudCheckboxColors(checked, checkmark, ring) }
}

/**
 * 圆形勾选框，用来从一组选项里选任意多个，或确认「不再提示」这类附加选项。
 * 只能选一个时用 [MasudRadioButton]，立即生效的设置用 [MasudSwitch]，需要「部分选中」时用 [MasudTriStateCheckbox]。
 *
 * 旁边有文字时，让整行可以点击：外层处理点击，这里的 [onCheckedChange] 传 `null`。
 *
 * @param checked 是否选中。
 * @param onCheckedChange 用户点击时调用，参数是新值。传 `null` 时只显示状态。
 */
@Composable
public fun MasudCheckbox(
    checked: Boolean,
    onCheckedChange: ((Boolean) -> Unit)?,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    colors: MasudCheckboxColors = MasudCheckboxDefaults.colors(),
) {
    val style = LocalMasudControlStyle.current
    if (style != null) {
        val change = onCheckedChange.takeUnless { LocalMasudPreviewOnly.current }
        style.Checkbox(
            state = ToggleableState(checked),
            onClick = if (change != null) ({ change(!checked) }) else null,
            modifier = modifier.checkboxFootprint(),
            enabled = enabled,
            colors = colors.takeUnless { it == MasudCheckboxDefaults.colors() },
        )
        return
    }
    val haptics = rememberMasudHaptics()
    val currentHaptics by rememberUpdatedState(haptics)
    val target = if (checked) 1f else 0f
    val progressState = if (masudReduceMotion()) {
        rememberUpdatedState(target)
    } else {
        animateFloatAsState(target, MasudMotionTokens.Settle, label = "check")
    }
    val currentChecked by rememberUpdatedState(checked)
    val currentOnChange by rememberUpdatedState(onCheckedChange)
    val interactive = onCheckedChange != null
    val previewOnly = LocalMasudPreviewOnly.current
    MasudCheckCircle(
        progress = { progressState.value },
        colors = colors,
        modifier = modifier
            .then(
                if (!interactive) {
                    Modifier
                } else {
                    Modifier
                        .masudFocusRing(MasudCapsule, inset = (-2).dp)
                        .semantics {
                            role = Role.Checkbox
                            toggleableState = ToggleableState(checked)
                            if (!enabled) {
                                disabled()
                            } else {
                                onClick {
                                    currentHaptics.confirm()
                                    currentOnChange?.invoke(!currentChecked)
                                    true
                                }
                            }
                        }
                        .masudKeyboardActivation(enabled = enabled && !previewOnly) {
                            currentHaptics.confirm()
                            currentOnChange?.invoke(!currentChecked)
                        }
                        .then(
                            if (enabled) {
                                Modifier.masudPointerInput(Unit) {
                                    detectTapGestures {
                                        currentHaptics.confirm()
                                        currentOnChange?.invoke(!currentChecked)
                                    }
                                }
                            } else {
                                Modifier
                            },
                        )
                },
            )
            .alpha(controlAlpha(enabled)),
    )
}

/** 勾选圈的画法：[progress] 0 = 空心圈，1 = 实心圆加对勾。列表编辑模式和 [MasudCheckbox] 共用 */
@Composable
internal fun MasudCheckCircle(progress: Float, colors: MasudCheckboxColors, modifier: Modifier = Modifier) {
    MasudCheckCircle(progress = { progress }, colors = colors, modifier = modifier)
}

@Composable
internal fun MasudCheckCircle(
    progress: () -> Float,
    colors: MasudCheckboxColors,
    modifier: Modifier = Modifier,
    dash: () -> Float = { 0f },
) {
    Spacer(
        modifier
            .size(MasudCheckboxDefaults.Size)
            .drawWithCache {
                val r = size.minDimension / 2f
                val ringRadius = r - 0.75.dp.toPx()
                val ringStroke = Stroke(1.5.dp.toPx())
                val checkStroke = Stroke(2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                val fullCheck = Path()
                var lastDash = Float.NaN
                var measure: PathMeasure? = null
                var seg: Path? = null
                onDrawBehind {
                    val p = progress()
                    if (p < 1f) drawCircle(colors.ring, ringRadius, style = ringStroke)
                    if (p > 0f) {
                        val clamped = p.coerceIn(0f, 1f)
                        drawCircle(colors.checked, r * (0.6f + 0.4f * p), alpha = clamped)
                        val mix = dash().coerceIn(0f, 1f)
                        if (lastDash != mix) {
                            lastDash = mix
                            fullCheck.rewind()
                            fullCheck.moveTo(size.width * 0.28f, size.height * lerp(0.52f, 0.5f, mix))
                            fullCheck.lineTo(size.width * lerp(0.44f, 0.5f, mix), size.height * lerp(0.67f, 0.5f, mix))
                            fullCheck.lineTo(size.width * lerp(0.73f, 0.72f, mix), size.height * lerp(0.36f, 0.5f, mix))
                            measure?.setPath(fullCheck, false)
                        }
                        if (p >= 1f) {
                            drawPath(fullCheck, colors.checkmark, style = checkStroke)
                        } else {
                            val pm = measure ?: PathMeasure().also {
                                it.setPath(fullCheck, false)
                                measure = it
                            }
                            val s = seg ?: Path().also { seg = it }
                            s.reset()
                            pm.getSegment(0f, pm.length * clamped, s, true)
                            drawPath(s, colors.checkmark, style = checkStroke)
                        }
                    }
                }
            },
    )
}
