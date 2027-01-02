// Copyright 2026, masud-ui contributors
// SPDX-License-Identifier: Apache-2.0

package ui.masud.basic

import androidx.compose.ui.unit.Dp
import ui.masud.list.MasudListDefaults
import ui.masud.shape.MasudRoundedRectangle

/** [MasudSuggestionField] 的候选列表尺寸。 */
public object MasudSuggestionFieldDefaults {
    /** 默认最多同时露出四行单行候选。 */
    public val MaxHeight: Dp = MasudListDefaults.RowMinHeight * 4

    /** 列表与输入框之间的间距。 */
    public val Gap: Dp = MasudListDefaults.FooterGap

    internal val Shape = MasudRoundedRectangle(MasudListDefaults.SectionCorner)
}
