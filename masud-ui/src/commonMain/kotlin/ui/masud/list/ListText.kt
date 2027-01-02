// Copyright 2026, masud-ui contributors
// SPDX-License-Identifier: Apache-2.0

package ui.masud.list

import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import ui.masud.basic.MasudMeasuredText
import ui.masud.effect.content.MasudBlurCrossfade

/** Shared single/multi-line ellipsis text for standard list rows (which own their vertical insets). */
@Composable
internal fun ListText(text: String, color: Color, style: TextStyle, modifier: Modifier = Modifier, maxLines: Int = 1) {
    MasudMeasuredText(
        text,
        modifier,
        color = color,
        style = style,
        maxLines = maxLines,
        overflow = TextOverflow.Ellipsis,
    )
}

@Composable
internal fun ListBlurText(
    text: String,
    color: Color,
    style: TextStyle,
    modifier: Modifier = Modifier,
    alignment: Alignment = Alignment.CenterEnd,
) {
    MasudBlurCrossfade(text, modifier, contentAlignment = alignment) {
        ListText(it, color = color, style = style)
    }
}
