// Copyright 2026, masud-ui contributors
// SPDX-License-Identifier: Apache-2.0

package ui.masud.basic

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import ui.masud.basic.parts.MinTouchTarget
import ui.masud.theme.MasudTheme

/** 单选按钮的选中与未选中颜色。 */
@Immutable
public data class MasudRadioButtonColors(val selected: Color, val unselected: Color)

/** 单选按钮的尺寸与配色。 */
public object MasudRadioButtonDefaults {
    /** 圆圈的默认直径。 */
    public val Size: Dp = MasudCheckboxDefaults.Size

    /** 独立按钮预留的最小触控区域。 */
    public val TouchSize: Dp = MinTouchTarget

    /**
     * 创建单选按钮的配色。
     *
     * @param selected 选中时外圈和圆点的颜色。
     * @param unselected 未选中时外圈的颜色。
     */
    @Composable
    public fun colors(
        selected: Color = MasudTheme.colorScheme.primary,
        unselected: Color = MasudTheme.colorScheme.outline,
    ): MasudRadioButtonColors = remember(selected, unselected) { MasudRadioButtonColors(selected, unselected) }
}
