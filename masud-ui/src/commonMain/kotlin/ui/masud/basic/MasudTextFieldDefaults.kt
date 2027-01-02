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
import ui.masud.shape.MasudRoundedRectangle
import ui.masud.theme.MasudDefaults
import ui.masud.theme.MasudTheme

/**
 * 输入框的颜色。
 *
 * @property container 底色。
 * @property content 输入文字的颜色。
 * @property placeholder 提示文字的颜色。
 * @property cursor 光标的颜色。
 * @property icon 图标的颜色。
 * @property error 错误说明的颜色。
 * @property errorContainer 有错误时的底色。
 * @property supporting 下方说明文字的颜色。
 */
@Immutable
public data class MasudTextFieldColors(
    val container: Color,
    val content: Color,
    val placeholder: Color,
    val cursor: Color,
    /** 行首图标、清除按钮、小眼睛 */
    val icon: Color,
    /** 出错时的说明文字和光标 */
    val error: Color,
    /** 出错时的底色 */
    val errorContainer: Color,
    /** 说明文字、字数 */
    val supporting: Color,
)

/** 输入框的形状、配色和内嵌控件尺寸。 */
public object MasudTextFieldDefaults {
    /** 单行输入框的高度，与 [MasudButton] 相同，两者可以直接并排。 */
    public val Height: Dp = MasudButtonDefaults.Height

    /** 输入框里行尾按钮离胶囊边的距离（上下右都是它），按钮和胶囊同心 */
    public val TrailingInset: Dp = 6.dp

    /** 输入框里的行尾按钮（发送键这类）的尺寸 = 高度 − 2 × [TrailingInset] */
    public val TrailingButtonSize: Dp = Height - TrailingInset * 2

    /** 行首放图标时图标离胶囊左边的距离 */
    public val LeadingIconInset: Dp = 14.dp

    /** 行首放按钮等控件时的左侧留白。控件高度应使用 [TrailingButtonSize]。 */
    public val LeadingControlInset: Dp = TrailingInset

    /** 文字离左右边的距离 */
    public val HorizontalPadding: Dp = 16.dp

    /** 默认形状：半径 = 单行高度的一半 */
    public val Shape: Shape = MasudRoundedRectangle(Height / 2)

    /** 创建输入框的配色。没有传入的颜色取自当前主题。 */
    @Composable
    public fun colors(
        container: Color = MasudDefaults.fill().copy(alpha = if (MasudTheme.colorScheme.isDark) 0.2f else 0.08f),
        content: Color = MasudTheme.colorScheme.onSurface,
        placeholder: Color = MasudTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
        cursor: Color = MasudTheme.colorScheme.primary,
        icon: Color = MasudTheme.colorScheme.onSurfaceVariant,
        error: Color = MasudTheme.colorScheme.error,
        errorContainer: Color = MasudTheme.colorScheme.error.copy(alpha = 0.12f),
        supporting: Color = MasudTheme.colorScheme.onSurfaceVariant,
    ): MasudTextFieldColors = remember(container, content, placeholder, cursor, icon, error, errorContainer, supporting) {
        MasudTextFieldColors(container, content, placeholder, cursor, icon, error, errorContainer, supporting)
    }
}

/** 列表表单行共用的标签尺寸。 */
public object MasudListTextFieldDefaults {
    /** 表单行标签的默认宽度，同一张卡片里使用相同的值可以让内容对齐。 */
    public val LabelWidth: Dp = 88.dp
}
