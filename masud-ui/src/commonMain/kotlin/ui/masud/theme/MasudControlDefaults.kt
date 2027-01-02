// Copyright 2026, masud-ui contributors
// SPDX-License-Identifier: Apache-2.0

package ui.masud.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver

/**
 * 自己制作控件时使用的一组状态颜色。同时禁用和选中时，使用禁用的颜色。
 *
 * @property container 平时的底色。
 * @property content 平时文字和图标的颜色。
 * @property selectedContainer 选中时的底色。
 * @property selectedContent 选中时文字和图标的颜色。
 * @property disabledContainer 禁用时的底色。
 * @property disabledContent 禁用时文字和图标的颜色。
 * @property pressedOverlay 按下时叠加在底色上的半透明颜色。
 */
@Immutable
public data class MasudControlColors(
    /** 平时的底色。 */
    public val container: Color,
    /** 常态文字和图标颜色。 */
    public val content: Color,
    /** 选中时的底色。 */
    public val selectedContainer: Color,
    /** 选中文字和图标颜色。 */
    public val selectedContent: Color,
    /** 禁用时的底色。 */
    public val disabledContainer: Color,
    /** 禁用文字和图标颜色。 */
    public val disabledContent: Color,
    /** 按压时覆盖在底色上的颜色。 */
    public val pressedOverlay: Color,
) {
    /**
     * 返回某个状态下的底色。
     *
     * @param enabled 是否可用。
     * @param selected 是否选中。
     * @param pressed 是否按下。已经使用 `masudPressIndication` 时保持 `false`，否则会重复变暗。
     */
    public fun containerColor(enabled: Boolean = true, selected: Boolean = false, pressed: Boolean = false): Color {
        if (!enabled) return disabledContainer
        val base = if (selected) selectedContainer else container
        return if (pressed) pressedOverlay.compositeOver(base) else base
    }

    /** 返回与底色配对的文字和图标颜色。 */
    public fun contentColor(enabled: Boolean = true, selected: Boolean = false): Color = when {
        !enabled -> disabledContent
        selected -> selectedContent
        else -> content
    }
}

/** 手写控件可共用的主题默认值。 */
public object MasudControlDefaults {
    /** 创建控件的状态颜色。没有传入的颜色取自当前主题。 */
    @Composable
    public fun colors(
        container: Color = MasudDefaults.groupedContainer(),
        content: Color = MasudTheme.colorScheme.onSurface,
        selectedContainer: Color = MasudTheme.colorScheme.primaryContainer,
        selectedContent: Color = MasudTheme.colorScheme.onPrimaryContainer,
        disabledContainer: Color = MasudTheme.colorScheme.onSurface.copy(alpha = 0.12f),
        disabledContent: Color = MasudTheme.colorScheme.onSurface.copy(alpha = 0.38f),
        pressedOverlay: Color = MasudTheme.colorScheme.onSurface.copy(alpha = 0.10f),
    ): MasudControlColors = remember(
        container,
        content,
        selectedContainer,
        selectedContent,
        disabledContainer,
        disabledContent,
        pressedOverlay,
    ) {
        MasudControlColors(container, content, selectedContainer, selectedContent, disabledContainer, disabledContent, pressedOverlay)
    }
}
