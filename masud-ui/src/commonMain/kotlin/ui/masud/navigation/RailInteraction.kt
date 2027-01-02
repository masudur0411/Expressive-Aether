// Copyright 2026, masud-ui contributors
// SPDX-License-Identifier: Apache-2.0

package ui.masud.navigation

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.movableContentOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.min
import kotlin.math.roundToInt
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import ui.masud.basic.GlassTabState
import ui.masud.basic.LensGrowX
import ui.masud.basic.LensGrowY
import ui.masud.basic.MasudTabBarColors
import ui.masud.basic.TabBarState
import ui.masud.basic.TabDragHandoffSpan
import ui.masud.basic.TabDragSlop
import ui.masud.basic.TabDragTracker
import ui.masud.basic.lensStretchScaleX
import ui.masud.basic.lensStretchScaleY
import ui.masud.basic.tabLens
import ui.masud.effect.glass.GlassFill
import ui.masud.effect.glass.GlassSurface
import ui.masud.effect.glass.LocalMasudGlassDark
import ui.masud.effect.glow.MasudGlowDefaults
import ui.masud.effect.glow.MasudGlowState
import ui.masud.effect.shadow.drawMasudShadow
import ui.masud.shape.G2PathCache
import ui.masud.shape.MasudCapsule
import ui.masud.shape.MasudRoundedRectangle
import ui.masud.theme.LocalContentColor
import ui.masud.theme.MasudTheme
import ui.masud.utils.MasudHaptics

/** 只接管拖选与单条目按压辉光。轻点、键盘和无障碍点击都由各项的 selectable 处理。 */
internal fun Modifier.railGestures(
    solid: TabBarState?,
    lens: GlassTabState?,
    scroll: ScrollState,
    count: Int,
    step: Float,
    haptics: MasudHaptics,
    indexAt: (Float) -> Float,
    selected: () -> Int,
    onSelect: (Int) -> Unit,
    totalContentHeightPx: Float = Float.POSITIVE_INFINITY,
    glow: MasudGlowState? = null,
    glowScope: CoroutineScope? = null,
    indicatorSize: () -> Size = { Size.Zero },
): Modifier = pointerInput(solid, lens, scroll, count, step, haptics, totalContentHeightPx, glow, glowScope) {
    val tracker = TabDragTracker(TabDragSlop.toPx(), TabDragHandoffSpan.toPx())
    awaitEachGesture {
        val down = awaitFirstDown(pass = PointerEventPass.Initial)
        val localDownY = down.position.y + scroll.value.toFloat()
        if (localDownY < 0f || localDownY > totalContentHeightPx) return@awaitEachGesture
        val start = tracker.onDown(down.position.y, count, indexAt)
        val scrollable = scroll.canScrollBackward || scroll.canScrollForward
        if (scrollable && (start != selected() || scroll.isScrollInProgress)) return@awaitEachGesture
        solid?.apply {
            finger = start.toFloat()
            held = true
        }
        lens?.press(start.toFloat(), down.position.y)
        val activeGlow = if (glow != null && glowScope != null) glow else null
        if (activeGlow != null && glowScope != null) {
            val glowRadius = MasudGlowDefaults.radius(indicatorSize(), this)
            glowScope.launch { activeGlow.press(down.position, glowRadius) }
        }
        var tick = start
        var target: Int? = null
        var releaseTarget: Int? = null
        try {
            while (true) {
                val change = awaitPointerEvent(PointerEventPass.Initial).changes.firstOrNull { it.id == down.id } ?: break
                if (change.isConsumed) break
                if (!change.pressed) {
                    if (tracker.dragging) {
                        target = tracker.currentIndex.roundToInt().coerceIn(0, count - 1)
                        releaseTarget = target
                        change.consume()
                    } else if (
                        start in 0 until count &&
                        change.position.x in 0f..size.width.toFloat() &&
                        change.position.y in 0f..size.height.toFloat() &&
                        indexAt(change.position.y).roundToInt().coerceIn(0, count - 1) == start
                    ) {
                        // 轻点在原按下项内正常松开：不消费事件以交由 selectable 触发 onClick，同时锁定释放目标防止指示器往旧项回抽
                        releaseTarget = start
                    }
                    break
                }
                val y = change.position.y
                activeGlow?.moveTo(change.position)
                if (tracker.onMove(y, indexAt)) {
                    solid?.finger = tracker.currentIndex
                    lens?.drag(tracker.currentIndex, tracker.effectiveDragDx(y), y)
                    val next = tracker.currentIndex.roundToInt().coerceIn(0, count - 1)
                    if (lens != null && next != tick) {
                        tick = next
                        haptics.tick()
                    }
                }
                if (tracker.dragging) change.consume()
            }
        } finally {
            solid?.release(releaseTarget)
            lens?.release((releaseTarget ?: selected()).toFloat())
            if (activeGlow != null && glowScope != null) {
                activeGlow.markReleased()
                glowScope.launch { activeGlow.release() }
            }
        }
        if (tracker.dragging && target != null) onSelect(target)
    }
}

@Composable
internal fun BoxScope.RailSurface(
    floatingProgress: Float,
    floatingCornerRadius: Dp,
    fill: GlassFill?,
    colors: MasudTabBarColors,
    hairlineColor: Color,
    content: @Composable BoxScope.(MasudTabBarColors) -> Unit,
) {
    // 在外观设置里切换玻璃或贴边/悬浮时，保留同一棵组合树、图标变形状态和进行中的文字过渡。
    val currentContent by rememberUpdatedState(content)
    val cells = remember {
        movableContentOf<BoxScope, MasudTabBarColors> { scope, palette -> currentContent(scope, palette) }
    }
    if (fill == null) {
        val dark = MasudTheme.colorScheme.isDark
        val shadows = MasudTheme.shadows
        val containerPath = remember { G2PathCache() }
        Box(
            Modifier
                .matchParentSize()
                .then(
                    if (floatingProgress > 0.001f) {
                        Modifier.drawBehind {
                            val fp = floatingProgress.coerceIn(0f, 1f)
                            val rect = Rect(0f, 0f, size.width, size.height)
                            val radius = min(floatingCornerRadius.toPx(), min(size.width, size.height) * 0.5f)
                            val containerAlpha = (colors.container.alpha * fp).coerceIn(0f, 1f)
                            val shadow = shadows.raised.resolve(this, dark, visibility = fp)
                            drawMasudShadow(
                                rect = rect,
                                cornerRadius = radius,
                                shadow = shadow,
                                color = colors.shadow,
                                opaqueInterior = containerAlpha >= 0.999f,
                            )
                            if (containerAlpha > 0.001f) {
                                val path = containerPath.get(rect, radius, 1f)
                                drawPath(path, colors.container.copy(alpha = 1f), alpha = containerAlpha)
                            }
                        }
                    } else {
                        Modifier
                    },
                ),
        ) {
            cells(this, colors)
        }
        return
    }
    val fp = floatingProgress.coerceIn(0f, 1f)
    val cornerRadius = floatingCornerRadius * fp
    GlassSurface(
        fill = fill,
        cornerRadius = cornerRadius,
        glow = null,
        modifier = Modifier
            .matchParentSize()
            .then(
                if (fp < 0.999f) {
                    Modifier.drawWithContent {
                        drawContent()
                        val stroke = 1f
                        val x = size.width - stroke * 0.5f
                        drawLine(
                            color = hairlineColor.copy(alpha = hairlineColor.alpha * (1f - fp)),
                            start = Offset(x, 0f),
                            end = Offset(x, size.height),
                            strokeWidth = stroke,
                        )
                    }
                } else {
                    Modifier
                },
            ),
    ) {
        val adaptive = fill.material.adaptive
        val foreground = LocalContentColor.current
        Box(Modifier.fillMaxSize()) {
            cells(this, if (adaptive) colors.copy(content = foreground) else colors)
        }
    }
}

@Composable
internal fun BoxScope.RailGlassLens(
    floatingProgress: Float,
    clipShape: Shape,
    fill: GlassFill?,
    lens: GlassTabState?,
    solidSelected: Boolean,
    colors: MasudTabBarColors,
    indicatorWidthPx: Float,
    indicatorHeightPx: Float,
    indicatorTopOffsetPx: Float,
    indicatorCornerRadiusPx: Float,
    showLens: Boolean,
    top: (Float) -> Float,
) {
    if (fill == null || lens == null || !showLens) return
    val dark = LocalMasudGlassDark.current
    val density = LocalDensity.current
    val indicatorWidth = with(density) { indicatorWidthPx.toDp() }
    val indicatorHeight = with(density) { indicatorHeightPx.toDp() }
    val indicatorCorner = with(density) { indicatorCornerRadiusPx.toDp() }
    val lensShape = remember(indicatorCorner) { MasudRoundedRectangle(indicatorCorner) }
    val effectiveClip = if (floatingProgress > 0.01f) clipShape else RectangleShape
    Box(
        Modifier
            .matchParentSize()
            .clip(effectiveClip),
    ) {
        val safeHeightDp = indicatorHeight.value.coerceAtLeast(1f)
        Box(
            Modifier
                .align(Alignment.TopCenter)
                .size(indicatorWidth, indicatorHeight)
                .graphicsLayer { translationY = top(lens.value) + indicatorTopOffsetPx }
                .tabLens(
                    glassBackdrop = fill.source.layer,
                    glass = fill.material,
                    pressProgress = { lens.pressProgress },
                    indicatorColor = {
                        when {
                            !solidSelected -> Color.Transparent
                            fill.material.adaptive -> Color.Black.copy(alpha = if (dark) 0.3f else 0.1f)
                            else -> colors.indicator
                        }
                    },
                    stretchX = { lensStretchScaleY(lens.stretch) * (1f + 2f * LensGrowX.value / safeHeightDp * lens.growProgress) },
                    stretchY = { lensStretchScaleX(lens.stretch) * (1f + 2f * LensGrowY.value / safeHeightDp * lens.growProgress) },
                    shape = { lensShape },
                ),
        )
    }
}
