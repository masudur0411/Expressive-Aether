// Copyright 2026, masud-ui contributors
// SPDX-License-Identifier: Apache-2.0

package ui.masud.basic

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import ui.masud.anim.MasudMotionTokens
import ui.masud.basic.parts.MasudGlyphs
import ui.masud.effect.content.MasudBlurCrossfade
import ui.masud.effect.content.MasudBlurTransitions
import ui.masud.effect.elastic.masudPressDeform
import ui.masud.shape.G2PathCache
import ui.masud.shape.LocalMasudPreviewOnly
import ui.masud.shape.MasudRoundedRectangle
import ui.masud.shape.masudBorder
import ui.masud.shape.masudFocusRing
import ui.masud.theme.MasudTheme

/**
 * 可以单选的预览卡片，适合选择主题、壁纸或布局。选中时外圈亮起并略微放大。
 * 常与 [MasudMiniature] 搭配，在卡片里显示缩小的真实界面。
 *
 * [content] 只用于展示，里面的控件不会响应点击。
 *
 * ```kotlin
 * Column(horizontalAlignment = Alignment.CenterHorizontally) {
 *     MasudSelectFrame(selected = dark, onClick = { dark = true }, Modifier.size(84.dp, 150.dp)) {
 *         MasudMiniature(0.5f) { SettingsPreview() }
 *     }
 *     Text("深色")
 *     MasudSelectionCheck(dark)
 * }
 * ```
 *
 * @param selected 是否选中。
 * @param onClick 点击卡片时调用。
 * @param cornerRadius 外圈的圆角半径，里面的预览会按间距自动缩小圆角。
 * @param content 卡片里的预览。
 */
@Composable
public fun MasudSelectFrame(
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    cornerRadius: Dp = MasudSelectFrameDefaults.CornerRadius,
    content: @Composable () -> Unit,
) {
    // 选中时带回弹弹起来（和卡片弹出同一种手感），没选中的收小一点；状态仅在图层和绘制阶段读取，避免包裹的预览每帧重组
    val selState = animateFloatAsState(if (selected) 1f else 0f, MasudMotionTokens.Bounce, label = "selectFrame")
    val cs = MasudTheme.colorScheme
    val haptics = ui.masud.utils.rememberMasudHaptics()
    val inset = MasudSelectFrameDefaults.Gap
    val outerShape = remember(cornerRadius) { MasudRoundedRectangle(cornerRadius) }
    val innerShape = remember(cornerRadius) { MasudRoundedRectangle((cornerRadius - inset).coerceAtLeast(0.dp)) }
    val borderCache = remember { G2PathCache() }
    val previewOnly = LocalMasudPreviewOnly.current
    Box(
        modifier
            .masudPressDeform()
            .graphicsLayer {
                val s = 0.95f + 0.05f * selState.value
                scaleX = s
                scaleY = s
            }
            // 连续圆角抗锯齿描边：没选中也有一圈细描边，选中时加粗并变成主色
            .drawWithContent {
                drawContent()
                val t = selState.value.coerceIn(0f, 1f)
                val w = (1.5.dp + 1.dp * t).toPx()
                val ring = lerp(cs.outlineVariant, cs.primary, t)
                val rect = Rect(w / 2f, w / 2f, (size.width - w / 2f).coerceAtLeast(w / 2f), (size.height - w / 2f).coerceAtLeast(w / 2f))
                if (rect.width > 0f && rect.height > 0f) {
                    val path = borderCache.get(rect, (cornerRadius.toPx() - w / 2f).coerceAtLeast(0f), 1f)
                    drawPath(path, ring, style = Stroke(w))
                }
            },
    ) {
        Box(Modifier.fillMaxSize().padding(inset)) {
            Box(
                Modifier.fillMaxSize().graphicsLayer {
                    shape = innerShape
                    clip = true
                },
            ) {
                CompositionLocalProvider(LocalMasudPreviewOnly provides true) {
                    content()
                }
            }
        }
        // 盖在最上面接住点击，下面的预览控件收不到
        Box(
            Modifier
                .matchParentSize()
                .masudFocusRing(outerShape, inset = (-3).dp)
                .selectable(
                    selected = selected,
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    enabled = !previewOnly,
                    role = Role.RadioButton,
                    onClick = {
                        if (!selected) haptics.tick()
                        onClick()
                    },
                ),
        )
    }
}

/**
 * 放在 [MasudSelectFrame] 下方的圆形勾选标记，只显示状态，不响应点击。
 *
 * @param selected 是否选中。
 */
@Composable
public fun MasudSelectionCheck(selected: Boolean, modifier: Modifier = Modifier) {
    val cs = MasudTheme.colorScheme
    val circle = remember { MasudRoundedRectangle(MasudSelectFrameDefaults.CheckSize / 2) }
    MasudBlurCrossfade(selected, modifier, transition = MasudBlurTransitions.Appear) { on ->
        Box(
            Modifier
                .size(MasudSelectFrameDefaults.CheckSize)
                .then(if (on) Modifier.background(cs.primary, circle) else Modifier.masudBorder(1.5.dp, cs.outlineVariant, circle)),
            contentAlignment = Alignment.Center,
        ) {
            if (on) MasudGlyphs.Check(cs.onPrimary, size = 16.dp)
        }
    }
}

/** [MasudSelectFrame] 的默认尺寸 */
public object MasudSelectFrameDefaults {
    /** 外圈描边的默认圆角 */
    public val CornerRadius: Dp = 22.dp

    /** 描边和里面预览之间的缝 */
    public val Gap: Dp = 6.dp

    /** [MasudSelectionCheck] 的直径 */
    public val CheckSize: Dp = 24.dp
}
