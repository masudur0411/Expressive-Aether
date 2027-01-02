// Copyright 2026, masud-ui contributors
// SPDX-License-Identifier: Apache-2.0

package ui.masud.basic

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.collections.immutable.persistentListOf
import ui.masud.basic.parts.MasudGlyphs
import ui.masud.effect.content.MasudBlurVisibility
import ui.masud.shape.MasudRoundedRectangle
import ui.masud.theme.LocalContentColor
import ui.masud.theme.MasudDefaults
import ui.masud.theme.MasudTheme
import ui.masud.utils.MasudString
import ui.masud.utils.stringResource

/**
 * 页面里的功能提示卡，用来介绍一个新功能，用户可以关闭。
 * 提示针对某个按钮时，用 [MasudTipPopover] 直接指向它。
 *
 * 是否显示由调用方决定。用户关闭后应记下来，避免再次出现。
 *
 * @param title 提示标题。
 * @param visible 是否显示。
 * @param onDismiss 点击关闭按钮时调用。
 * @param message 补充说明。
 * @param icon 左侧图标。
 */
@Composable
public fun MasudTipCard(
    title: String,
    visible: Boolean,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    message: String? = null,
    icon: (@Composable () -> Unit)? = null,
) {
    MasudBlurVisibility(visible, modifier.fillMaxWidth()) {
        Box(
            Modifier
                .fillMaxWidth()
                .background(MasudDefaults.groupedContainer(), TipShape),
        ) {
            TipBody(title, message, icon, onDismiss, TipCardPadding)
        }
    }
}

/**
 * 自带功能提示的图标按钮，提示会从按钮处展开。适合介绍新功能，或在长按、鼠标右键点击时说明按钮的作用。
 * 只需要一句简短说明时用 [MasudTooltip]。
 *
 * @param title 提示标题。
 * @param visible 提示是否显示。
 * @param onVisibleChange 需要显示或关闭提示时调用，把新值写回 [visible]。
 * @param message 补充说明。
 * @param icon 提示里的图标。
 * @param onClick 轻点按钮时执行的操作，此时长按或用鼠标右键点击才显示提示。传 `null` 时轻点就显示提示。
 * @param align 提示与按钮哪一侧对齐。
 * @param size 按钮直径。
 * @param buttonContent 按钮图标，需要自己设置 `contentDescription`。
 */
@Composable
public fun MasudTipPopover(
    title: String,
    visible: Boolean,
    onVisibleChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    message: String? = null,
    icon: (@Composable () -> Unit)? = null,
    onClick: (() -> Unit)? = null,
    enabled: Boolean = true,
    colors: MasudDropdownColors = MasudDropdownDefaults.iconDropdownColors(),
    align: MasudAlign = MasudAlign.Start,
    size: Dp = MasudDropdownDefaults.IconButtonSize,
    buttonContent: @Composable () -> Unit,
) {
    val trigger = if (onClick != null) MasudTrigger.LongPress else MasudTrigger.Press
    val behavior = remember(trigger, align) { MasudDropdownBehavior(trigger = trigger, align = align) }
    DropdownCore(
        expanded = visible,
        onExpandedChange = onVisibleChange,
        items = persistentListOf(),
        onItemClick = {},
        modifier = modifier,
        enabled = enabled,
        selectedIndex = -1,
        colors = colors,
        behavior = behavior,
        physics = MasudDropdownDefaults.physics(),
        motion = MasudTheme.motionScheme.menu,
        menuWidth = MasudPopoverDefaults.Width,
        buttonPadding = ZeroPadding,
        buttonMinWidth = size,
        buttonMinHeight = size,
        onClick = onClick,
        content = { TipBody(title, message, icon, { onVisibleChange(false) }, ZeroPadding) },
        contentPadding = TipPopoverPadding,
        panelCornerRadius = MasudPopoverDefaults.CornerRadius,
    ) { buttonContent() }
}

@Composable
private fun TipBody(title: String, message: String?, icon: (@Composable () -> Unit)?, onDismiss: () -> Unit, padding: PaddingValues) {
    val bodyStyle = MasudTheme.textStyles.body
    val titleStyle = remember(bodyStyle) { bodyStyle.copy(fontWeight = FontWeight.SemiBold) }
    Row(Modifier.fillMaxWidth().padding(padding), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        if (icon != null) {
            CompositionLocalProvider(LocalContentColor provides MasudTheme.colorScheme.primary) {
                Box(Modifier.size(32.dp), contentAlignment = Alignment.Center) { icon() }
            }
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, style = titleStyle, color = MasudTheme.colorScheme.onSurface)
            if (message != null) {
                Text(message, style = MasudTheme.textStyles.subhead, color = MasudTheme.colorScheme.onSurfaceVariant)
            }
        }
        val dismissLabel = stringResource(MasudString.DismissTip)
        MasudIconButton(
            onClick = onDismiss,
            modifier = Modifier.semantics { contentDescription = dismissLabel },
            style = MasudButtonStyle.Text,
            size = 28.dp,
        ) { MasudGlyphs.Close(MasudTheme.colorScheme.onSurfaceVariant, size = 11.dp) }
    }
}

private val TipCorner = 22.dp
private val TipShape = MasudRoundedRectangle(TipCorner)
private val TipCardPadding = PaddingValues(16.dp)
private val ZeroPadding = PaddingValues(0.dp)
private val TipPopoverPadding = PaddingValues(MasudPopoverDefaults.ContentPadding)
