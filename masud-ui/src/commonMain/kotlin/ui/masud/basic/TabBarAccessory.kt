// Copyright 2026, masud-ui contributors
// SPDX-License-Identifier: Apache-2.0

package ui.masud.basic

import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.toRect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import ui.masud.effect.content.MasudBlurCrossfade
import ui.masud.effect.elastic.masudPressDeform
import ui.masud.effect.glow.MasudGlowState
import ui.masud.effect.glow.masudPressGlow
import ui.masud.effect.glow.rememberMasudGlowState
import ui.masud.effect.metaball.MasudMetaballShadow
import ui.masud.effect.shadow.drawMasudShadow
import ui.masud.shape.G2PathCache
import ui.masud.shape.MasudCapsule
import ui.masud.theme.LocalContentColor
import ui.masud.theme.MasudTheme
import ui.masud.utils.MasudString
import ui.masud.utils.smoothstep
import ui.masud.utils.stringResource

/** 胶囊底板：柔和投影 + 底色（形状每帧按当前大小取，圆角永远是短边一半） */
private fun Modifier.capsulePlate(path: G2PathCache, color: Color, shadow: Color, resolvedShadow: MasudMetaballShadow): Modifier =
    drawBehind {
        val rect = size.toRect()
        val radius = size.minDimension / 2f
        val p = path.get(rect, radius, 1f)
        drawMasudShadow(rect, radius, resolvedShadow, shadow, opaqueInterior = color.alpha >= 1f)
        drawPath(p, color)
    }

/** 纯色标签栏的胶囊底板：柔和投影 + 底色 */
@Composable
internal fun solidPlate(colors: MasudTabBarColors, dark: Boolean): TabBarPlate {
    val path = remember { G2PathCache() }
    val level = MasudTheme.shadows.raised
    val density = LocalDensity.current
    val resolvedShadow = remember(level, density, dark) { level.resolve(density, dark) }
    return remember(path, colors.container, colors.shadow, resolvedShadow) {
        TabBarPlate(Modifier.capsulePlate(path, colors.container, colors.shadow, resolvedShadow))
    }
}

/**
 * 附件条、搜索框的底板：纯色标签栏是 [modifier] 画的投影 + 底色；玻璃标签栏是 [under] 画在内容下面的一块玻璃
 * （玻璃的外阴影、亮边在胶囊外面，不能和内容一起被胶囊裁掉）
 */
internal class TabBarPlate(val modifier: Modifier = Modifier, val under: (@Composable BoxScope.() -> Unit)? = null)

/** 标签栏上方的附件条；收起时挪到小圆右边同一行（位置由 [rect] 给），内容按 [inline] 模糊替换成紧凑版 */
@Composable
internal fun TabBarAccessory(
    rect: () -> Rect,
    alpha: () -> Float,
    inline: Boolean,
    blocked: Boolean,
    colors: MasudTabBarColors,
    plate: TabBarPlate,
    content: @Composable (inline: Boolean) -> Unit,
) {
    val glow = rememberMasudGlowState()
    val currentAlpha by rememberUpdatedState(alpha)
    val translucent by remember { derivedStateOf { currentAlpha() < 0.999f } }
    Box(
        Modifier
            .placedAt(rect)
            .then(if (translucent) Modifier.graphicsLayer { this.alpha = currentAlpha() } else Modifier)
            .masudPressDeform()
            .then(plate.modifier),
    ) {
        plate.under?.invoke(this)
        AccessoryContent(blocked, colors, glow, inline, content)
    }
}

@Composable
private fun BoxScope.AccessoryContent(
    blocked: Boolean,
    colors: MasudTabBarColors,
    glow: MasudGlowState,
    inline: Boolean,
    content: @Composable (inline: Boolean) -> Unit,
) {
    Box(
        Modifier
            .matchParentSize()
            .masudPressGlow(glow, MasudCapsule)
            // 搜索时附件条淡出，期间不响应点击
            .then(
                if (blocked) {
                    Modifier.pointerInput(Unit) {
                        awaitEachGesture { awaitFirstDown(pass = PointerEventPass.Initial).consume() }
                    }
                } else {
                    Modifier
                },
            )
            .clip(CircleShape),
        contentAlignment = Alignment.CenterStart,
    ) {
        CompositionLocalProvider(LocalContentColor provides colors.selectedContent) {
            MasudBlurCrossfade(inline, Modifier.fillMaxSize(), contentAlignment = Alignment.CenterStart) { content(it) }
        }
    }
}

/** 标签栏右边的搜索圆钮：点开后（位置由 [rect] 给）展开成搜索框，输入框随 [progress] 淡入并自动聚焦 */
@Composable
internal fun TabBarSearchField(
    search: MasudTabBarSearch,
    rect: () -> Rect,
    progress: () -> Float,
    height: Dp,
    colors: MasudTabBarColors,
    plate: TabBarPlate,
) {
    val glow = rememberMasudGlowState()
    val requester = remember { FocusRequester() }
    val focus = LocalFocusManager.current
    // 只在从搜索中退出时清焦点（第一次组合不动别处的焦点）
    val wasActive = remember { booleanArrayOf(search.active) }
    LaunchedEffect(search.active) {
        if (search.active) {
            requester.requestFocus()
        } else if (wasActive[0]) {
            focus.clearFocus()
        }
        wasActive[0] = search.active
    }
    Box(Modifier.placedAt(rect).masudPressDeform().then(plate.modifier)) {
        plate.under?.invoke(this)
        SearchContent(search, progress, height, colors, glow, requester)
    }
}

@Composable
private fun BoxScope.SearchContent(
    search: MasudTabBarSearch,
    progress: () -> Float,
    height: Dp,
    colors: MasudTabBarColors,
    glow: MasudGlowState,
    requester: FocusRequester,
) {
    val cs = MasudTheme.colorScheme
    val placeholder = search.customPlaceholder ?: stringResource(MasudString.Search)
    val currentSearch by rememberUpdatedState(search)
    val currentProgress by rememberUpdatedState(progress)
    val showInput by remember(search.active) { derivedStateOf { search.active || currentProgress() > 0.01f } }
    val fadingInput by remember { derivedStateOf { currentProgress() < 0.999f } }
    Box(
        Modifier
            .matchParentSize()
            .masudPressGlow(glow, MasudCapsule)
            .clip(CircleShape)
            .clickable(remember { MutableInteractionSource() }, indication = null) {
                if (currentSearch.active) {
                    requester.requestFocus()
                } else {
                    currentSearch.onActiveChange(true)
                }
            }
            .semantics { contentDescription = placeholder },
        contentAlignment = Alignment.CenterStart,
    ) {
        // 放大镜所在的格子和圆钮一样大：没展开时它就在圆心，展开后留在左端（和胶囊圆头同心）
        Row(Modifier.wrapContentWidth(Alignment.Start, unbounded = true).fillMaxHeight(), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(height), contentAlignment = Alignment.Center) {
                val icon = search.icon
                if (icon != null) icon(colors.content) else MagnifierGlyph(colors.content, glyphSize = 22.dp)
            }
        }
        if (showInput) {
            val bodyLarge = MasudTheme.textStyles.bodyLarge
            val inputStyle = remember(bodyLarge, cs.onSurface) { bodyLarge.copy(color = cs.onSurface) }
            val cursorBrush = remember(cs.primary) { SolidColor(cs.primary) }
            val keyboardActions = remember { KeyboardActions(onSearch = { currentSearch.onSearch(currentSearch.query) }) }
            Box(
                Modifier
                    .fillMaxSize()
                    .padding(start = height - 8.dp, end = 20.dp)
                    .then(
                        if (fadingInput) {
                            Modifier.graphicsLayer { alpha = smoothstep(0.35f, 1f, currentProgress()) }
                        } else {
                            Modifier
                        },
                    ),
                contentAlignment = Alignment.CenterStart,
            ) {
                if (search.query.isEmpty()) {
                    Text(
                        placeholder,
                        style = bodyLarge,
                        color = colors.content,
                        maxLines = 1,
                    )
                }
                BasicTextField(
                    value = search.query,
                    onValueChange = search.onQueryChange,
                    enabled = search.active,
                    singleLine = true,
                    textStyle = inputStyle,
                    cursorBrush = cursorBrush,
                    keyboardOptions = TabBarSearchKeyboardOptions,
                    keyboardActions = keyboardActions,
                    modifier = Modifier.fillMaxWidth().focusRequester(requester),
                )
            }
        }
    }
}

private val TabBarSearchKeyboardOptions = KeyboardOptions(imeAction = ImeAction.Search)
