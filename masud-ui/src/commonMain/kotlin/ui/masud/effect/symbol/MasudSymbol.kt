// Copyright 2026, masud-ui contributors
// SPDX-License-Identifier: Apache-2.0

package ui.masud.effect.symbol

import androidx.compose.animation.core.snap
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import ui.masud.anim.MasudSprings
import ui.masud.anim.masudSpring
import ui.masud.effect.content.MasudBlurCrossfade
import ui.masud.effect.content.MasudBlurTransition
import ui.masud.effect.content.MasudBlurVisibility
import ui.masud.effect.content.MasudMorphIcon
import ui.masud.theme.LocalContentColor

/** 更换图标时使用的过渡方式。 */
public enum class MasudSymbolReplaceStyle {
    /** 旧图标缩小消失，新图标放大出现。 */
    DownUp,

    /** 旧图标放大消失，新图标放大出现。 */
    UpUp,

    /** 旧图标立即消失，新图标放大出现。 */
    OffUp,

    /** 旧图标的线条变形成新图标，适合形状相近的图标。 */
    Magic,
}

/** [MasudSymbol] 的默认尺寸和过渡动画。 */
public object MasudSymbolDefaults {
    /** 默认边长，和 [MasudMorphIcon] 一致 */
    public val Size: Dp = 24.dp

    /** 显隐、替换时完全隐去那一刻的模糊半径 = 边长 × 这个比例（24dp 图标约 4.8dp） */
    public const val BlurFraction: Float = 0.2f

    /** 从小长出 / 缩小淡去时的大小 */
    public const val SmallScale: Float = 0.5f

    /** 从大缩回 / 放大淡去时的大小 */
    public const val LargeScale: Float = 1.35f

    /** 替换时新图标从多大长出来（比显隐温和一些） */
    public const val ReplaceScale: Float = 0.6f

    /**
     * 创建图标出现和消失的过渡，传给 [MasudBlurVisibility] 使用。
     *
     * @param appear 出现时从小变到正常大小，还是从大变到正常大小。
     * @param disappear 消失时放大还是缩小。
     * @param size 图标大小，用来决定模糊程度。
     */
    public fun visibilityTransition(
        appear: MasudSymbolScaleDirection = MasudSymbolScaleDirection.Up,
        disappear: MasudSymbolScaleDirection = MasudSymbolScaleDirection.Down,
        size: Dp = Size,
    ): MasudBlurTransition = MasudBlurTransition(
        blur = size * BlurFraction,
        scale = if (appear == MasudSymbolScaleDirection.Up) SmallScale else LargeScale,
        exitScale = if (disappear == MasudSymbolScaleDirection.Up) LargeScale else SmallScale,
        enter = SymbolEnterSpring,
        exit = SymbolExitSpring,
    )

    /**
     * 创建更换图标的过渡，传给 [MasudBlurCrossfade] 使用。
     * [MasudSymbolReplaceStyle.Magic] 需要用 [MasudMorphIcon] 实现，这里会按 [MasudSymbolReplaceStyle.DownUp] 处理。
     *
     * @param style 过渡方式。
     * @param size 图标大小，用来决定模糊程度。
     */
    public fun replaceTransition(style: MasudSymbolReplaceStyle = MasudSymbolReplaceStyle.DownUp, size: Dp = Size): MasudBlurTransition =
        MasudBlurTransition(
            blur = size * BlurFraction,
            scale = ReplaceScale,
            exitScale = if (style == MasudSymbolReplaceStyle.UpUp) LargeScale else ReplaceScale,
            enter = SymbolEnterSpring,
            exit = if (style == MasudSymbolReplaceStyle.OffUp) snap() else SymbolReplaceExitSpring,
        )
}

/** 新图标长出来：比内容变换的 snappy 多一点回弹（回弹只体现在缩放上，透明度和模糊截断） */
private val SymbolEnterSpring = masudSpring(380, 0.22, visibilityThreshold = 0.001f)

/** 消失：内容变换的 snappy 300ms */
private val SymbolExitSpring = MasudSprings.snappy(300, visibilityThreshold = 0.001f)

/** 替换时旧图标先让开 */
private val SymbolReplaceExitSpring = MasudSprings.snappy(220, visibilityThreshold = 0.001f)

/**
 * 带过渡动画的图标。更换图标、显示和隐藏时都不会突然变化，适合静音、收藏等会切换状态的图标。
 * 不会变化的图标直接用普通图标组件即可。
 *
 * 隐藏后仍然占据原来的位置。希望旁边的内容补上空位时，用 [MasudSymbolVisibility]。
 *
 * ```kotlin
 * MasudSymbol(
 *     imageVector = if (muted) speakerOff else speakerOn,
 *     contentDescription = if (muted) "取消静音" else "静音",
 *     modifier = Modifier.masudSymbolEffect(MasudSymbolEffect.Bounce(), trigger = taps.takeIf { it > 0 }),
 * )
 * ```
 *
 * @param imageVector 当前图标。
 * @param contentDescription 读屏念出的名称。只作装饰时传 `null`。
 * @param tint 图标颜色。
 * @param size 图标边长。
 * @param visible 是否显示。
 * @param replace 更换图标的过渡方式。
 * @param appear 出现时的缩放方向。
 * @param disappear 消失时的缩放方向。
 */
@Composable
public fun MasudSymbol(
    imageVector: ImageVector,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    tint: Color = LocalContentColor.current,
    size: Dp = MasudSymbolDefaults.Size,
    visible: Boolean = true,
    replace: MasudSymbolReplaceStyle = MasudSymbolReplaceStyle.DownUp,
    appear: MasudSymbolScaleDirection = MasudSymbolScaleDirection.Up,
    disappear: MasudSymbolScaleDirection = MasudSymbolScaleDirection.Down,
) {
    val semantics = if (visible && contentDescription != null) {
        Modifier.semantics {
            this.contentDescription = contentDescription
            role = Role.Image
        }
    } else {
        Modifier
    }
    val visibility = remember(appear, disappear, size) { MasudSymbolDefaults.visibilityTransition(appear, disappear, size) }
    Box(modifier.then(semantics).size(size), contentAlignment = Alignment.Center) {
        MasudBlurVisibility(visible, transition = visibility) {
            if (replace == MasudSymbolReplaceStyle.Magic) {
                MasudMorphIcon(imageVector, tint = tint, size = size)
            } else {
                val transition = remember(replace, size) { MasudSymbolDefaults.replaceTransition(replace, size) }
                MasudBlurCrossfade(imageVector, transition = transition) { SymbolImage(it, tint, size) }
            }
        }
    }
}

/**
 * 显示或隐藏图标大小的内容，旁边的内容会平滑让出或补上位置。需要保留位置时用 [MasudSymbol]。
 *
 * @param visible 是否显示。
 * @param appear 出现时的缩放方向。
 * @param disappear 消失时的缩放方向。
 * @param size 内容大小，用来决定模糊程度。
 * @param content 要显示或隐藏的内容。
 */
@Composable
public fun MasudSymbolVisibility(
    visible: Boolean,
    modifier: Modifier = Modifier,
    appear: MasudSymbolScaleDirection = MasudSymbolScaleDirection.Up,
    disappear: MasudSymbolScaleDirection = MasudSymbolScaleDirection.Down,
    size: Dp = MasudSymbolDefaults.Size,
    content: @Composable () -> Unit,
) {
    val transition = remember(appear, disappear, size) { MasudSymbolDefaults.visibilityTransition(appear, disappear, size) }
    MasudBlurVisibility(visible, modifier, transition, content = content)
}

/** 画一个矢量图标：边长 [size]，[tint] 着色（Unspecified = 用图标自己的颜色） */
@Composable
internal fun SymbolImage(vector: ImageVector, tint: Color, size: Dp, modifier: Modifier = Modifier) {
    val painter = rememberVectorPainter(vector)
    val filter = remember(tint) { if (tint != Color.Unspecified) ColorFilter.tint(tint) else null }
    Image(painter, contentDescription = null, modifier = modifier.size(size), colorFilter = filter)
}
