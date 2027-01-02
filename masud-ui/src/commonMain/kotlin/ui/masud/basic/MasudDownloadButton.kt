// Copyright 2026, masud-ui contributors
// SPDX-License-Identifier: Apache-2.0

package ui.masud.basic

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFontFamilyResolver
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import ui.masud.anim.MasudMotions
import ui.masud.basic.parts.drawG2Capsule
import ui.masud.basic.parts.masudPointerInput
import ui.masud.effect.content.MasudBlurCrossfade
import ui.masud.effect.elastic.masudPressDeform
import ui.masud.effect.glow.masudPressGlow
import ui.masud.effect.glow.rememberMasudGlowState
import ui.masud.shape.G2PathCache
import ui.masud.shape.MasudCapsule
import ui.masud.shape.MasudRoundedRectangle
import ui.masud.theme.MasudTheme

/** [MasudDownloadButton] 的状态 */
@Immutable
public sealed interface MasudDownloadState {
    /** 还没下：显示 [MasudDownloadButton] 的 label（「获取」「下载」「更新」） */
    public data object Idle : MasudDownloadState

    /** 排队 / 连接中：转圈 */
    public data object Waiting : MasudDownloadState

    /** 下载中：进度圈，中间一个停止方块，[progress] 0..1 */
    public data class Loading(val progress: Float) : MasudDownloadState

    /** 下完了：显示 doneLabel（「打开」「安装」） */
    public data object Done : MasudDownloadState
}

/** 下载按钮在文字胶囊和圆形进度状态间切换时使用的尺寸。 */
public object MasudDownloadButtonDefaults {
    /** 胶囊的高度，也是进度圈所占区域的直径。 */
    public val Height: Dp = 30.dp

    /** 文字两端各自预留的宽度。 */
    public val HorizontalPadding: Dp = 16.dp
}

/**
 * 显示下载过程的按钮：点击后变成转圈，再变成进度环，完成后变成「打开」。
 * 不需要在按钮上显示进度时，用 [MasudButton] 即可。
 *
 * 下载本身由调用方负责，通过 [state] 告诉按钮当前进度。
 *
 * ```kotlin
 * MasudDownloadButton(
 *     state = downloadState,
 *     label = "下载",
 *     doneLabel = "打开",
 *     onClick = { onDownloadButtonClick() },
 * )
 * ```
 *
 * @param state 当前是未开始、下载中还是已完成。
 * @param label 未开始时的文字。
 * @param onClick 任何状态下点击都会调用，由调用方根据 [state] 决定开始、取消还是打开。
 * @param doneLabel 完成后的文字。
 */
@Composable
public fun MasudDownloadButton(
    state: MasudDownloadState,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    doneLabel: String = label,
    enabled: Boolean = true,
) {
    val cs = MasudTheme.colorScheme
    val style = MasudTheme.textStyles.subhead
    val ring = state is MasudDownloadState.Waiting || state is MasudDownloadState.Loading
    val text = if (state is MasudDownloadState.Done) doneLabel else label
    val measurer = rememberTextMeasurer(cacheSize = 0)
    val density = LocalDensity.current
    val fontResolver = LocalFontFamilyResolver.current
    val textWidth = remember(text, style, density, fontResolver) {
        with(density) { measurer.measure(text, style, maxLines = 1, softWrap = false).size.width.toDp() }
    }
    val h = MasudDownloadButtonDefaults.Height
    val pillWidth = maxOf(textWidth + MasudDownloadButtonDefaults.HorizontalPadding * 2, h * 2.4f)
    val widthState = animateDpAsState(
        if (ring) h else pillWidth,
        DownloadWidthSpring,
        label = "downloadWidth",
    )
    // 收成圈时底板淡掉，只剩进度圈
    val plateState = animateFloatAsState(if (ring) 0f else 1f, DownloadPlateSpring, label = "downloadPlate")
    val glow = rememberMasudGlowState()
    val plateCache = remember { G2PathCache() }
    val haptics = ui.masud.utils.rememberMasudHaptics()
    val currentHaptics by rememberUpdatedState(haptics)
    val currentOnClick by rememberUpdatedState(onClick)
    val prevState = remember { arrayOf(state) }
    LaunchedEffect(state) {
        val prev = prevState[0]
        prevState[0] = state
        if (prev !is MasudDownloadState.Done && state is MasudDownloadState.Done) {
            currentHaptics.confirm()
        }
    }
    val content = if (enabled) cs.primary else cs.onSurfaceVariant
    Box(
        modifier
            .layout { measurable, constraints ->
                val wPx = widthState.value.roundToPx().coerceAtLeast(0)
                val clampedW = if (constraints.hasBoundedWidth) wPx.coerceAtMost(constraints.maxWidth) else wPx
                val hPx = h.roundToPx().coerceAtLeast(0)
                val placeable = measurable.measure(Constraints.fixed(clampedW, hPx))
                layout(clampedW, hPx) { placeable.place(0, 0) }
            }
            .then(if (enabled) Modifier.masudPressDeform() else Modifier)
            .drawBehind {
                val a = (cs.secondaryContainer.alpha * plateState.value).coerceIn(0f, 1f)
                if (a > 0.001f) {
                    drawG2Capsule(plateCache, Rect(Offset.Zero, size), cs.secondaryContainer.copy(alpha = 1f), alpha = a)
                }
            }
            .then(if (enabled) Modifier.masudPressGlow(glow, MasudCapsule) else Modifier)
            .semantics {
                role = Role.Button
                if (!enabled) {
                    disabled()
                } else {
                    onClick {
                        currentOnClick()
                        true
                    }
                }
            }
            .then(
                if (enabled) {
                    Modifier.masudPointerInput(Unit) {
                        detectTapGestures {
                            currentOnClick()
                        }
                    }
                } else {
                    Modifier
                },
            ),
        contentAlignment = Alignment.Center,
    ) {
        // 进度变化不换内容（不然每一点进度都交叉淡变一次）：按状态的种类切
        val kind = when (state) {
            MasudDownloadState.Idle -> 0
            MasudDownloadState.Waiting -> 1
            is MasudDownloadState.Loading -> 2
            MasudDownloadState.Done -> 3
        }
        MasudBlurCrossfade(kind) { k ->
            when (k) {
                1 -> MasudProgressRing(null, size = h - 2.dp, strokeWidth = 2.5.dp)

                2 -> MasudProgressRing((state as? MasudDownloadState.Loading)?.progress ?: 0f, size = h - 2.dp, strokeWidth = 2.5.dp) {
                    Box(Modifier.size(9.dp).background(cs.primary, StopSquareShape))
                }

                else -> CompositionLocalProvider(LocalMasudSingleLineButtonText provides !ring) {
                    Text(
                        text = if (k == 3) doneLabel else label,
                        modifier = Modifier.padding(horizontal = DownloadMinHorizontalPadding),
                        style = style,
                        color = content,
                        maxLines = 1,
                        softWrap = false,
                    )
                }
            }
        }
    }
}

private val DownloadMinHorizontalPadding = 10.dp

// 宽度略微欠阻尼展开胶囊，与底板临界阻尼配合托出文字。
private val DownloadWidthSpring = spring<Dp>(dampingRatio = 0.82f, stiffness = MasudMotions.stiffnessFor(0.4f))
private val DownloadPlateSpring = MasudMotions.responseSpring(0.3f, 1f)
private val StopSquareShape = MasudRoundedRectangle(2.dp)
