// Copyright 2026, masud-ui contributors
// SPDX-License-Identifier: Apache-2.0

package ui.masud.picker

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.text
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.constrainHeight
import androidx.compose.ui.unit.constrainWidth
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.text.DateFormat
import java.text.SimpleDateFormat
import kotlin.math.roundToInt
import ui.masud.basic.MasudAlign
import ui.masud.basic.MasudButton
import ui.masud.basic.MasudButtonStyle
import ui.masud.basic.MasudDropdownDefaults
import ui.masud.basic.MasudPopoverButton
import ui.masud.basic.Text
import ui.masud.basic.opaqueButtonColor
import ui.masud.effect.content.MasudBlurCrossfade
import ui.masud.effect.content.MasudBlurTransitions
import ui.masud.theme.MasudDefaults
import ui.masud.theme.MasudTheme
import ui.masud.utils.MasudString
import ui.masud.utils.stringResource

/** [MasudDateRangeField] 的默认值。颜色与 [MasudDateField] 共用 [MasudDateFieldDefaults.colors]。 */
public object MasudDateRangeFieldDefaults {
    /**
     * 按系统语言显示一段日期的默认格式，例如「12月24日 – 12月28日」和 `Dec 24 – 28`。
     *
     * 今年的日期不显示年份，两端同在另一年时年份只写一次。起止是同一天时只显示一个日期。
     */
    @Composable
    public fun formatter(): (MasudDate, MasudDate) -> String {
        val locale = currentLocale()
        return remember(locale) {
            val medium = DateFormat.getDateInstance(DateFormat.MEDIUM, locale) as? SimpleDateFormat
            dateRangeFormatter(medium?.toPattern() ?: "y/M/d", locale, MasudDate.today().year)
        }
    }
}

/**
 * 显示一段日期的小按钮，点击后弹出月历，依次点选起点和终点。适合入住和离开、请假、出行这类日期，常放在列表行尾。
 * 只选一天用 [MasudDateField]，需要一直显示月历时用 [MasudCalendar]。
 *
 * 选好两端才会调用 [onRangeChange]。只选了起点时弹层保持打开，这时关闭会放弃这次选择，保留原来的日期。
 * 第二次点的日期更早时自动对调，两次点同一天表示只有这一天。
 *
 * ```kotlin
 * var checkIn by remember { mutableStateOf<MasudDate?>(null) }
 * var checkOut by remember { mutableStateOf<MasudDate?>(null) }
 *
 * MasudDateRangeField(
 *     start = checkIn,
 *     end = checkOut,
 *     onRangeChange = { start, end ->
 *         checkIn = start
 *         checkOut = end
 *     },
 *     min = MasudDate.today(),
 *     placeholder = "选择日期",
 *     endPlaceholder = "离开",
 * )
 * ```
 *
 * @param start 当前起点。[start] 和 [end] 有一个为 `null` 就算还没有选择。
 * @param end 当前终点，包含这一天。
 * @param onRangeChange 选好两端后调用，起点不会晚于终点。
 * @param min 最早可以选择的日期。
 * @param max 最晚可以选择的日期。
 * @param placeholder 还没有选择时显示的文字。
 * @param endPlaceholder 选了起点、还没选终点时，显示在终点位置的文字，宜短，例如「离开」。
 * @param onClear 点「清除」时调用，在这里把 [start] 和 [end] 设为 `null`。传 `null` 时不显示「清除」。
 * @param format 把起点和终点转成显示的文字。两端相同时应只返回一个日期。
 */
@Composable
public fun MasudDateRangeField(
    start: MasudDate?,
    end: MasudDate?,
    onRangeChange: (start: MasudDate, end: MasudDate) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    min: MasudDate = MasudDate(1900, 1, 1),
    max: MasudDate = MasudDate(2100, 12, 31),
    placeholder: String = "–",
    endPlaceholder: String = "…",
    onClear: (() -> Unit)? = null,
    format: (MasudDate, MasudDate) -> String = MasudDateRangeFieldDefaults.formatter(),
    colors: MasudDateFieldColors = MasudDateFieldDefaults.colors(),
) {
    var open by remember { mutableStateOf(false) }
    // 点了起点、还没点终点。只留在组件里，关闭就丢掉
    var pending by remember { mutableStateOf<MasudDate?>(null) }
    val hasValue = start != null && end != null
    val label = remember(start, end, pending, placeholder, endPlaceholder, format) {
        val from = pending
        when {
            from != null -> RangeLabel(format(from, from).substringBefore(DateRangeSeparator), endPlaceholder, endIsHint = true)
            start == null || end == null -> RangeLabel(placeholder, startIsHint = true)
            else -> RangeLabel.of(format(minOf(start, end), maxOf(start, end)))
        }
    }
    val selection = when {
        pending != null -> MasudDateSelection.Range(pending, null)
        start == null || end == null -> MasudDateSelection.Range(null, null)
        else -> MasudDateSelection.Range(minOf(start, end), maxOf(start, end))
    }
    // 收起途中月历停在最后的样子，不在缩回去的面板里再播一次选中动画
    val lastOpen = remember { SelectionHolder(selection) }
    if (open) lastOpen.value = selection
    val shown = lastOpen.value
    val textLimit = remember { mutableIntStateOf(Constraints.Infinity) }

    // 外观、尺寸和弹出方式与 MasudDateField 相同
    val chip = opaqueButtonColor(colors.container, MasudDefaults.groupedContainer())
    MasudPopoverButton(
        expanded = open,
        onExpandedChange = {
            open = it
            pending = null
        },
        popover = {
            MasudCalendar(
                selection = shown,
                onSelectionChange = { next ->
                    val from = pending
                    if (open && next is MasudDateSelection.Range && next.start != null) {
                        when {
                            from == null -> pending = next.start

                            else -> {
                                // 点在起点之前时月历会换成新的起点，这里把它和原来的起点对调成一段
                                val other = next.end ?: next.start
                                pending = null
                                onRangeChange(minOf(from, other), maxOf(from, other))
                            }
                        }
                    }
                },
                min = min,
                max = max,
                modifier = Modifier.fillMaxWidth(),
            )
            if (onClear != null) {
                MasudButton(
                    onClick = {
                        open = false
                        pending = null
                        if (hasValue) onClear()
                    },
                    enabled = shown.start != null,
                    style = MasudButtonStyle.Text,
                    // 文字和月历标题在同一条左边线上
                    contentPadding = PaddingValues(horizontal = 8.dp),
                    minHeight = 44.dp,
                ) {
                    Text(stringResource(MasudString.Clear))
                }
            }
        },
        modifier = modifier
            .semantics { text = AnnotatedString(label.spoken) }
            .layout { measurable, constraints ->
                val inset = (FieldHorizontalPadding * 2).roundToPx()
                textLimit.intValue =
                    if (constraints.hasBoundedWidth) (constraints.maxWidth - inset).coerceAtLeast(0) else Constraints.Infinity
                val placeable = measurable.measure(constraints)
                layout(placeable.width, placeable.height) { placeable.place(0, 0) }
            },
        enabled = enabled,
        width = 344.dp,
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
        colors = MasudDropdownDefaults.dropdownColors(buttonColor = chip, buttonContentColor = colors.content),
        behavior = MasudDropdownDefaults.behavior(align = MasudAlign.End),
        buttonPadding = MasudDateFieldDefaults.ContentPadding,
        buttonMinHeight = 34.dp,
    ) {
        RangeText(label, open, { textLimit.intValue }, colors)
    }
}

/** 胶囊里的文字，拆成起点和终点。只有变了的那一段播放过渡 */
@Immutable
private data class RangeLabel(val start: String, val end: String = "", val startIsHint: Boolean = false, val endIsHint: Boolean = false) {
    val spoken: String get() = if (end.isEmpty()) start else start + DateRangeSeparator + end

    companion object {
        /** 自定义格式里没有连接号时，整段文字一起过渡 */
        fun of(text: String): RangeLabel = RangeLabel(text.substringBefore(DateRangeSeparator), text.substringAfter(DateRangeSeparator, ""))
    }
}

private class SelectionHolder(var value: MasudDateSelection.Range)

@Immutable
private data class RangePart(val text: String, val hint: Boolean)

/**
 * 起点、连接号、终点排成一行。[limit] 是按钮自己能用的宽度：弹层打开时按钮由浮层重画一份，
 * 那一份拿到的是上一帧的按钮宽度，照它排版会在变宽途中闪出省略号。
 * 放不下时整行一起缩小，缩到 [MinTextScale] 仍放不下才省略末尾。
 */
@Composable
private fun RangeText(label: RangeLabel, open: Boolean, limit: () -> Int, colors: MasudDateFieldColors) {
    val hint = MasudTheme.colorScheme.onSurfaceVariant
    val content = animateColorAsState(if (open) colors.activeContent else colors.content, label = "chip")
    val startHint = animateColorAsState(if (open) colors.activeContent else hint, label = "placeholder")
    val gap = with(LocalDensity.current) { SeparatorGap.toDp() }
    Layout(
        // 读屏文字由按钮给出
        modifier = Modifier.clearAndSetSemantics { },
        content = {
            RangeSlot(RangePart(label.start, label.startIsHint)) { if (it.hint) startHint.value else content.value }
            RangeSlot(RangePart(if (label.end.isEmpty()) "" else "–", false), gap) { content.value }
            RangeSlot(RangePart(label.end, label.endIsHint)) { if (it.hint) hint else content.value }
        },
    ) { measurables, constraints ->
        val bound = limit()
        var room = if (bound == Constraints.Infinity) bound else (bound / MinTextScale).toInt()
        val placeables = measurables.map { measurable ->
            measurable.measure(Constraints(maxWidth = room)).also {
                if (room != Constraints.Infinity) room = (room - it.width).coerceAtLeast(0)
            }
        }
        val natural = placeables.sumOf { it.width }
        val scale = if (natural > bound) bound.toFloat() / natural else 1f
        val width = constraints.constrainWidth((natural * scale).roundToInt())
        val height = constraints.constrainHeight(placeables.maxOf { it.height })
        val origin = TransformOrigin(if (layoutDirection == LayoutDirection.Rtl) 1f else 0f, 0.5f)
        layout(width, height) {
            var x = 0
            placeables.forEach { placeable ->
                val y = (height - placeable.height) / 2
                if (scale == 1f) {
                    placeable.placeRelative(x, y)
                } else {
                    placeable.placeRelativeWithLayer((x * scale).roundToInt(), y) {
                        scaleX = scale
                        scaleY = scale
                        transformOrigin = origin
                    }
                }
                x += placeable.width
            }
        }
    }
}

@Composable
private fun RangeSlot(part: RangePart, gap: Dp = 0.dp, color: (RangePart) -> Color) {
    val style = MasudTheme.textStyles.body
    MasudBlurCrossfade(part, transition = MasudBlurTransitions.Replace, contentAlignment = Alignment.CenterStart) { value ->
        if (value.text.isNotEmpty()) {
            BasicText(
                value.text,
                Modifier.padding(horizontal = gap),
                style = style,
                color = { color(value) },
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

private val FieldHorizontalPadding = 12.dp

/** 连接号两边各约一个空格宽 */
private val SeparatorGap = 4.sp
private const val MinTextScale = 0.8f
