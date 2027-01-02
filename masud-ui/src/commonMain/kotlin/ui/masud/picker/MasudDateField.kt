// Copyright 2026, masud-ui contributors
// SPDX-License-Identifier: Apache-2.0

package ui.masud.picker

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import java.text.DateFormat
import java.util.Calendar
import java.util.Locale
import ui.masud.basic.MasudAlign
import ui.masud.basic.MasudDropdownDefaults
import ui.masud.basic.MasudPopoverButton
import ui.masud.basic.opaqueButtonColor
import ui.masud.effect.content.MasudBlurCrossfade
import ui.masud.effect.content.MasudBlurTransitions
import ui.masud.theme.MasudDefaults
import ui.masud.theme.MasudTheme

/**
 * [MasudDateField] 和 [MasudTimeField] 的颜色。
 *
 * @property container 底色。
 * @property content 文字颜色。
 * @property activeContent 面板打开时的文字颜色。
 */
@Immutable
public data class MasudDateFieldColors(
    val container: Color,
    val content: Color,
    /** 弹出层打开时胶囊里的文字颜色 */
    val activeContent: Color,
)

/** 紧凑日期 / 时间胶囊的默认值 */
public object MasudDateFieldDefaults {
    /** 创建日期和时间按钮的配色。没有传入的颜色取自当前主题。 */
    @Composable
    public fun colors(
        container: Color = MasudDefaults.fill(),
        content: Color = MasudTheme.colorScheme.onSurface,
        activeContent: Color = MasudTheme.colorScheme.primary,
    ): MasudDateFieldColors = remember(container, content, activeContent) { MasudDateFieldColors(container, content, activeContent) }

    /** 文字到按钮边缘的距离。 */
    public val ContentPadding: PaddingValues = PaddingValues(horizontal = 12.dp, vertical = 6.dp)

    /** 按系统语言显示日期的默认格式。 */
    @Composable
    public fun dateFormatter(): (MasudDate) -> String {
        val locale = currentLocale()
        return remember(locale) {
            val f = DateFormat.getDateInstance(DateFormat.MEDIUM, locale)
            val cal = Calendar.getInstance(locale)
            return@remember { d: MasudDate ->
                cal.clear()
                cal.set(d.year, d.month - 1, d.day)
                f.format(cal.time)
            }
        }
    }

    /** 按系统的 12 或 24 小时设置显示时间的默认格式。 */
    @Composable
    public fun timeFormatter(): (MasudTime) -> String {
        val formatter = currentTimeFormatter()
        return remember(formatter) {
            val f = formatter
            val cal = Calendar.getInstance()
            return@remember { t: MasudTime ->
                cal.clear()
                cal.set(2000, 0, 1, t.hour, t.minute, 0)
                f.format(cal.time)
            }
        }
    }
}

/**
 * 显示日期的小按钮，点击后弹出月历。适合放在列表行尾，或与 [MasudTimeField] 并排。
 * 需要一直显示月历时用 [MasudCalendar]。
 *
 * @param date 当前日期。
 * @param onDateChange 选择日期后调用。
 * @param min 最早可以选择的日期。
 * @param max 最晚可以选择的日期。
 * @param format 把日期转成显示的文字。
 */
@Composable
public fun MasudDateField(
    date: MasudDate,
    onDateChange: (MasudDate) -> Unit,
    modifier: Modifier = Modifier,
    min: MasudDate = MasudDate(1900, 1, 1),
    max: MasudDate = MasudDate(2100, 12, 31),
    format: (MasudDate) -> String = MasudDateFieldDefaults.dateFormatter(),
    colors: MasudDateFieldColors = MasudDateFieldDefaults.colors(),
) {
    var open by remember { mutableStateOf(false) }
    val text = remember(date, format) { format(date) }
    FieldButton(text, open, {
        open = it
    }, colors, modifier = modifier, width = 344.dp, contentPadding = DatePopoverPadding) {
        MasudCalendar(
            selection = MasudDateSelection.Single(date),
            onSelectionChange = { s -> (s as? MasudDateSelection.Single)?.date?.let(onDateChange) },
            min = min,
            max = max,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

/**
 * 显示时间的小按钮，点击后弹出时间滚轮。需要一直显示滚轮时用 [MasudTimePicker]。
 *
 * @param time 当前时间。
 * @param onTimeChange 时间变化时调用。
 * @param minuteInterval 分钟的间隔，例如 `5` 只显示 00、05、10。
 * @param format 把时间转成显示的文字。
 */
@Composable
public fun MasudTimeField(
    time: MasudTime,
    onTimeChange: (MasudTime) -> Unit,
    modifier: Modifier = Modifier,
    minuteInterval: Int = 1,
    format: (MasudTime) -> String = MasudDateFieldDefaults.timeFormatter(),
    colors: MasudDateFieldColors = MasudDateFieldDefaults.colors(),
) {
    var open by remember { mutableStateOf(false) }
    val text = remember(time, format) { format(time) }
    FieldButton(text, open, { open = it }, colors, modifier = modifier, width = 260.dp, contentPadding = TimePopoverPadding) {
        MasudTimePicker(time, onTimeChange, Modifier.fillMaxWidth(), minuteInterval = minuteInterval)
    }
}

@Composable
private fun FieldButton(
    text: String,
    open: Boolean,
    onOpenChange: (Boolean) -> Unit,
    colors: MasudDateFieldColors,
    width: Dp,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
    popover: @Composable ColumnScope.() -> Unit,
) {
    val colorState = animateColorAsState(if (open) colors.activeContent else colors.content, label = "chip")
    // 胶囊在列表卡片里：半透明的灰先合成到卡片底色上，融色引擎拿到的是不透明色（见 opaqueButtonColor）
    val chip = opaqueButtonColor(colors.container, MasudDefaults.groupedContainer())
    val bodyStyle = MasudTheme.textStyles.body
    MasudPopoverButton(
        expanded = open,
        onExpandedChange = onOpenChange,
        popover = popover,
        modifier = modifier,
        width = width,
        contentPadding = contentPadding,
        colors = MasudDropdownDefaults.dropdownColors(buttonColor = chip, buttonContentColor = colors.content),
        behavior = MasudDropdownDefaults.behavior(align = MasudAlign.End),
        buttonPadding = MasudDateFieldDefaults.ContentPadding,
        buttonMinHeight = 34.dp,
    ) {
        MasudBlurCrossfade(text, transition = MasudBlurTransitions.Replace, contentAlignment = Alignment.CenterStart) { value ->
            BasicText(
                value,
                style = bodyStyle,
                color = { colorState.value },
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

private val DatePopoverPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
private val TimePopoverPadding = PaddingValues(12.dp)
