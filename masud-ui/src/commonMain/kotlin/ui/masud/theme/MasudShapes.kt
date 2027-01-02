// Copyright 2026, masud-ui contributors
// SPDX-License-Identifier: Apache-2.0

package ui.masud.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp
import ui.masud.shape.MasudCapsule
import ui.masud.shape.MasudRoundedRectangle

/**
 * 应用统一使用的圆角，从小到大排列。通过 `MasudTheme.shapes` 读取，都使用平滑的连续圆角。
 *
 * @property extraSmall 最小的圆角。
 * @property small 小圆角。
 * @property medium 中等圆角。
 * @property large 大圆角，也是普通容器的默认圆角。
 * @property largeIncreased 比 [large] 稍大。
 * @property extraLarge 特大圆角。
 * @property extraLargeIncreased 比 [extraLarge] 稍大。
 * @property extraExtraLarge 最大的圆角。
 * @property full 胶囊形。
 */
@Immutable
public data class MasudShapes(
    val extraSmall: Shape = ShapeExtraSmall,
    val small: Shape = ShapeSmall,
    val medium: Shape = ShapeMedium,
    val large: Shape = ShapeLarge,
    val largeIncreased: Shape = ShapeLargeIncreased,
    val extraLarge: Shape = ShapeExtraLarge,
    val extraLargeIncreased: Shape = ShapeExtraLargeIncreased,
    val extraExtraLarge: Shape = ShapeExtraExtraLarge,
    val full: Shape = MasudCapsule,
)

private val ShapeExtraSmall: Shape = MasudRoundedRectangle(4.dp)
private val ShapeSmall: Shape = MasudRoundedRectangle(8.dp)
private val ShapeMedium: Shape = MasudRoundedRectangle(12.dp)
private val ShapeLarge: Shape = MasudRoundedRectangle(16.dp)
private val ShapeLargeIncreased: Shape = MasudRoundedRectangle(20.dp)
private val ShapeExtraLarge: Shape = MasudRoundedRectangle(28.dp)
private val ShapeExtraLargeIncreased: Shape = MasudRoundedRectangle(32.dp)
private val ShapeExtraExtraLarge: Shape = MasudRoundedRectangle(48.dp)

private val DefaultShapes = MasudShapes()

/** 返回主题共用的默认圆角形状。 */
public fun defaultShapes(): MasudShapes = DefaultShapes
