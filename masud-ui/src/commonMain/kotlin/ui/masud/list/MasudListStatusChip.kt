// Copyright 2026, masud-ui contributors
// SPDX-License-Identifier: Apache-2.0

package ui.masud.list

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import ui.masud.basic.Text
import ui.masud.shape.MasudCapsule
import ui.masud.shape.masudConcentricOutline
import ui.masud.theme.MasudTheme

/**
 * 列表行里的状态标签，例如「置顶」。放在 [MasudListRow] 的 `status` 里。
 * 只显示状态，不能点击。未读数量用 [MasudBadge]。
 *
 * @param text 状态文字。
 * @param icon 文字前的小图标，参数是应使用的颜色。
 * @param containerColor 底色。
 * @param contentColor 文字和图标的颜色。
 */
@Composable
public fun MasudListStatusChip(
    text: String,
    modifier: Modifier = Modifier,
    icon: (@Composable (tint: Color) -> Unit)? = null,
    containerColor: Color = MasudTheme.colorScheme.primary,
    contentColor: Color = MasudTheme.colorScheme.onPrimary,
) {
    val footnote = MasudTheme.textStyles.footnote
    val chipTextStyle = remember(footnote) { footnote.copy(fontWeight = FontWeight.SemiBold) }
    Row(
        modifier.masudConcentricOutline().background(containerColor, MasudCapsule).padding(horizontal = 8.dp, vertical = 3.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) Box(Modifier.size(14.dp), contentAlignment = Alignment.Center) { icon(contentColor) }
        Text(
            text,
            modifier = Modifier.weight(1f, fill = false),
            style = chipTextStyle,
            color = contentColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
