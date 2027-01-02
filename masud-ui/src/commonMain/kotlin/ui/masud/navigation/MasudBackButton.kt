// Copyright 2026, masud-ui contributors
// SPDX-License-Identifier: Apache-2.0

package ui.masud.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import kotlinx.collections.immutable.toImmutableList
import ui.masud.basic.BarFlex
import ui.masud.basic.LocalBarControlGlass
import ui.masud.basic.LocalBarFlex
import ui.masud.basic.MasudAlign
import ui.masud.basic.MasudBarIconButton
import ui.masud.basic.MasudButtonColors
import ui.masud.basic.MasudButtonDefaults
import ui.masud.basic.MasudDropdownBehavior
import ui.masud.basic.MasudDropdownDefaults
import ui.masud.basic.MasudIconDropdown
import ui.masud.basic.MasudItem
import ui.masud.basic.MasudOpenMode
import ui.masud.basic.MasudTrigger
import ui.masud.basic.barGlass
import ui.masud.theme.LocalContentColor
import ui.masud.theme.MasudIcon
import ui.masud.utils.MasudString
import ui.masud.utils.stringResource

/**
 * 顶栏左侧的返回按钮，点击返回上一页。没有上一页时，按系统返回键处理，例如关闭当前界面。
 *
 * @param history 把路由转换成页面名称。设置后，长按按钮或用鼠标右键点击它，可以选择返回到更早的页面。
 * @param onClick 点击时执行的操作。传 `null` 时返回上一页。
 */
@Composable
public fun MasudBackButton(
    modifier: Modifier = Modifier,
    colors: MasudButtonColors = MasudButtonDefaults.barColors(),
    history: ((route: String) -> String)? = null,
    onClick: (() -> Unit)? = null,
) {
    if (LocalMasudWindowHandlesBack.current && LocalMasudNavSurface.current == null && onClick == null) {
        return
    }
    val nav = MasudNavigator.current
    val currentHistory by rememberUpdatedState(history)
    val hasHistory by remember(nav, history != null) {
        derivedStateOf {
            if (history == null || nav == null) return@derivedStateOf false
            var open = 0
            val entries = nav.entries
            for (i in 0 until entries.size) {
                if (!entries[i].closing && ++open > 1) return@derivedStateOf true
            }
            false
        }
    }
    val chevron: @Composable () -> Unit = remember {
        {
            val color = LocalContentColor.current
            MasudIcon("chevron-left", Modifier.size(22.dp), tint = color) { slot ->
                Spacer(
                    slot.drawWithCache {
                        val p = Path().apply {
                            // 「‹」按 Lucide `chevron-left` 90° 对称折角绘制，并按视觉重心微向尖端平移约 1dp
                            moveTo(size.width * 0.58f, size.height * 0.22f)
                            lineTo(size.width * 0.30f, size.height * 0.5f)
                            lineTo(size.width * 0.58f, size.height * 0.78f)
                        }
                        val stroke = Stroke(2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                        onDrawBehind {
                            drawPath(p, color, style = stroke)
                        }
                    },
                )
            }
        }
    }
    val hostBack = rememberHostBackAction()
    val currentOnClick by rememberUpdatedState(onClick)
    val back: () -> Unit = remember(nav, hostBack) {
        {
            val cb = currentOnClick
            when {
                cb != null -> cb()

                nav?.pop() == true -> Unit

                else -> {
                    hostBack()
                }
            }
        }
    }
    // 一层层往里推时返回按钮留在原位，不跟着页面滑（见 MasudNavBarItem.kt）
    val backLabel = stringResource(MasudString.Back)
    if (!hasHistory || nav == null) {
        MasudBarIconButton(
            onClick = back,
            modifier = modifier.semantics { contentDescription = backLabel },
            colors = colors,
            navId = BackBarItemId,
            contentKey = BackBarItemId,
            content = chevron,
        )
        return
    }
    // 最近的一页在最上面；用 derivedStateOf 隔离 nav.entries / closing 变化，无关栈转场不触发重组
    val earlierRoutes by remember(nav) {
        derivedStateOf {
            val entries = nav.entries
            val out = ArrayList<String>((entries.size - 1).coerceAtLeast(0))
            var skippedTop = false
            for (i in entries.size - 1 downTo 0) {
                val e = entries[i]
                if (e.closing) continue
                if (!skippedTop) {
                    skippedTop = true
                } else {
                    out += e.route
                }
            }
            out
        }
    }
    val items = remember(earlierRoutes, currentHistory) {
        val mapper = currentHistory ?: return@remember emptyList<MasudItem>().toImmutableList()
        earlierRoutes.map { MasudItem(mapper(it)) }.toImmutableList()
    }
    var open by remember { mutableStateOf(false) }
    val glass = barGlass(colors)
    val flex = remember { BarFlex() }
    // 和不带历史时的 MasudBarIconButton 一样，按钮本身画成栏的玻璃，并把按压形变交给共享顶栏
    CompositionLocalProvider(LocalBarControlGlass provides glass, LocalBarFlex provides flex) {
        MasudIconDropdown(
            expanded = open,
            onExpandedChange = { open = it },
            items = items,
            onItemClick = { i -> nav.popTo(earlierRoutes.size - 1 - i) },
            modifier = modifier
                .navBarShape(BackBarItemId, colors.container, glass = glass)
                .semantics { contentDescription = backLabel },
            colors = MasudDropdownDefaults.iconDropdownColors(buttonColor = colors.container, buttonContentColor = colors.content),
            behavior = MasudDropdownBehavior(openMode = MasudOpenMode.Cover, trigger = MasudTrigger.LongPress, align = MasudAlign.Start),
            size = MasudButtonDefaults.BarItemSize,
            onClick = back,
            icon = {
                Box(Modifier.masudNavBarItem(BackBarItemId, contentKey = BackBarItemId), contentAlignment = Alignment.Center) { chevron() }
            },
        )
    }
}
