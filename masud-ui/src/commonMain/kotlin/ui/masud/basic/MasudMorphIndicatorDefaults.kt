// Copyright 2026, masud-ui contributors
// SPDX-License-Identifier: Apache-2.0

package ui.masud.basic

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import ui.masud.shape.MasudCapsule
import ui.masud.shape.MasudExpressiveShapes
import ui.masud.shape.MasudPolygon
import ui.masud.theme.MasudTheme

/**
 * [MasudMorphIndicator] 与 [MasudContainedMorphIndicator] 的前景色与容器底色配置。
 */
@Immutable
public class MasudMorphIndicatorColors(public val indicatorColor: Color, public val containerColor: Color) {
    override fun equals(other: Any?): Boolean = other is MasudMorphIndicatorColors &&
        other.indicatorColor == indicatorColor &&
        other.containerColor == containerColor

    override fun hashCode(): Int = indicatorColor.hashCode() * 31 + containerColor.hashCode()
}

/**
 * 多边形变形加载指示器的默认尺寸、形状序列与主题配色。
 */
public object MasudMorphIndicatorDefaults {
    /** 无底托独立变形指示器的默认宽高 */
    public val Size: Dp = 38.dp

    /** 带底托指示器的外层容器默认宽高 */
    public val ContainerSize: Dp = 48.dp

    /** 带底托指示器的外层容器默认宽高别名 */
    public val ContainedSize: Dp = ContainerSize

    /** 带底色时，图标的默认边长。 */
    public val ContainedIndicatorSize: Dp = 28.dp

    /** 带底色时，图标占底块的比例。 */
    public const val ActiveIndicatorScale: Float = 38f / 48f

    /** 底块的默认形状。 */
    public val ContainerShape: Shape = MasudCapsule

    /** 不定进度指示器循环变形的 7 个表现力多边形序列 */
    public val IndeterminatePolygons: ImmutableList<MasudPolygon> by lazy(LazyThreadSafetyMode.PUBLICATION) {
        persistentListOf(
            MasudExpressiveShapes.SoftBurst,
            MasudExpressiveShapes.Cookie9Sided,
            MasudExpressiveShapes.Pentagon,
            MasudExpressiveShapes.Pill,
            MasudExpressiveShapes.Sunny,
            MasudExpressiveShapes.Cookie4Sided,
            MasudExpressiveShapes.Oval,
        )
    }

    /** 定进度指示器随 `0f..1f` 连续插值的默认多边形序列 */
    public val DeterminatePolygons: ImmutableList<MasudPolygon> by lazy(LazyThreadSafetyMode.PUBLICATION) {
        persistentListOf(
            MasudExpressiveShapes.Circle.rotated(18f),
            MasudExpressiveShapes.SoftBurst,
        )
    }

    /** 创建不带底色的加载图标配色。带底色时用 [containedColors]。 */
    @Composable
    public fun colors(
        indicatorColor: Color = MasudTheme.colorScheme.primary,
        containerColor: Color = Color.Transparent,
    ): MasudMorphIndicatorColors = remember(indicatorColor, containerColor) {
        MasudMorphIndicatorColors(indicatorColor, containerColor)
    }

    /** [MasudContainedMorphIndicator] 的默认配色，带主题色底块。 */
    @Composable
    public fun containedColors(
        indicatorColor: Color = MasudTheme.colorScheme.onPrimaryContainer,
        containerColor: Color = MasudTheme.colorScheme.primaryContainer,
    ): MasudMorphIndicatorColors = remember(indicatorColor, containerColor) {
        MasudMorphIndicatorColors(indicatorColor, containerColor)
    }
}
