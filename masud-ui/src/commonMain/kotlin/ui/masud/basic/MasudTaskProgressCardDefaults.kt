// Copyright 2026, masud-ui contributors
// SPDX-License-Identifier: Apache-2.0

package ui.masud.basic

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import ui.masud.theme.MasudDefaults
import ui.masud.theme.MasudTheme

/**
 * [MasudTaskProgressCard] 的颜色。
 *
 * @property container 卡片底色。
 * @property title 任务名称的颜色。
 * @property detail 状态和速度的颜色。
 * @property progress 已完成部分的颜色。
 * @property track 未完成部分的颜色。
 */
@Immutable
public data class MasudTaskProgressCardColors(
    val container: Color,
    val title: Color,
    val detail: Color,
    val progress: Color,
    val track: Color,
)

/** [MasudTaskProgressCard] 的间距与配色。 */
public object MasudTaskProgressCardDefaults {
    /** 内容到卡片边缘的距离。 */
    public val Padding: Dp = MasudDefaults.PageHorizontalPadding

    /** 文字与操作、进度条与读数之间的距离。 */
    public val Spacing: Dp = 12.dp

    /** 任务名与状态之间的距离。 */
    public val DetailSpacing: Dp = 4.dp

    /** 创建任务卡片的配色。没有传入的颜色取自当前主题。 */
    @Composable
    public fun colors(
        container: Color = MasudDefaults.groupedContainer(),
        title: Color = MasudTheme.colorScheme.onSurface,
        detail: Color = MasudTheme.colorScheme.onSurfaceVariant,
        progress: Color = MasudTheme.colorScheme.primary,
        track: Color = progress.copy(alpha = progress.alpha * MasudProgressDefaults.TrackAlpha),
    ): MasudTaskProgressCardColors = remember(container, title, detail, progress, track) {
        MasudTaskProgressCardColors(container, title, detail, progress, track)
    }
}
