// Copyright 2026, masud-ui contributors
// SPDX-License-Identifier: Apache-2.0

package ui.masud.overlay

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.movableContentOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import ui.masud.effect.glass.GlassMotion
import ui.masud.effect.glass.GlassSource
import ui.masud.effect.glass.GlassSources
import ui.masud.effect.glass.LocalGlassMotion
import ui.masud.effect.glass.LocalGlassSources
import ui.masud.effect.glass.LocalMasudBackdrop
import ui.masud.effect.glass.WindowBackdropDemand
import ui.masud.effect.glass.masudWindowBackdropSource
import ui.masud.effect.glass.overlayBackdropSource
import ui.masud.effect.glass.rememberMasudBackdrop
import ui.masud.effect.glass.rememberMasudCombinedBackdrop
import ui.masud.navigation.LocalMasudNavEntry
import ui.masud.utils.HostView

/**
 * [leaving]：前景开始离开（关闭动画一开始）就返回 true。从这一刻起新按下的手指整个手势都直接落到下面的页面上，
 * 浮层只管把收起动画画完，不再拦着等动画结束；已经按在浮层上的那一下（比如拖着面板往下甩）照常走完。
 * [needsBackdrop]：纯色浮层（如 Toast、纯色面板）传 false，避免唤醒底下页面的全屏背景离屏录制。
 */
@Composable
internal fun InWindowOverlay(leaving: () -> Boolean = { false }, needsBackdrop: Boolean = true, content: @Composable () -> Unit) {
    WindowSurface(leaving, needsBackdrop, nonModal = false) { content() }
}

/** 用 [content] 收到的 Modifier 标明提示本身，其他位置继续交给下面的页面。 */
@Composable
internal fun InWindowBanner(leaving: () -> Boolean, needsBackdrop: Boolean, content: @Composable (Modifier) -> Unit) {
    WindowSurface(leaving, needsBackdrop, nonModal = true, content)
}

@Composable
private fun WindowSurface(leaving: () -> Boolean, needsBackdrop: Boolean, nonModal: Boolean, content: @Composable (Modifier) -> Unit) {
    val source = if (needsBackdrop) overlayBackdropSource() else null
    val demand = source?.demand
    DisposableEffect(demand) {
        demand?.acquire()
        onDispose { demand?.release() }
    }
    PlatformWindowOverlay(leaving, source, nonModal, content)
}

@Composable
internal expect fun PlatformWindowOverlay(
    leaving: () -> Boolean,
    source: GlassSource?,
    nonModal: Boolean,
    content: @Composable (Modifier) -> Unit,
)

internal expect fun HostView.hasMasudOverlay(): Boolean

@Composable
internal fun OverlayContent(under: GlassSource?, motion: GlassMotion, content: @Composable () -> Unit) {
    // 背景源切换时，内容会移入或移出录制层，保留浮层内的输入和动画状态。
    val currentContent by rememberUpdatedState(content)
    val renderContent = remember { movableContentOf { currentContent() } }
    // 浮层保留导航器，但按钮和共享元素不能登记到原页面，也不能取样被盖住的顶栏。
    CompositionLocalProvider(
        LocalGlassMotion provides motion,
        LocalMasudNavEntry provides null,
        LocalMasudBackdrop provides null,
    ) {
        if (under == null) {
            CompositionLocalProvider(LocalGlassSources provides GlassSources()) {
                renderContent()
            }
        } else {
            // 懒分配 ownBackdrop：绝大多数浮层不会再叠第二层玻璃浮层，只有在嵌套浮层真正 acquire() 时才创建
            // LayerBackdrop / MasudCombinedBackdrop 与录制层，避免每次开浮层白建离屏背景对象。
            val ownDemand = remember { WindowBackdropDemand() }
            val ownBackdrop = if (ownDemand.hasReaders) rememberMasudBackdrop(Color.Transparent) else null
            val chain = if (ownBackdrop != null) {
                val own = ownBackdrop.layer
                val layer = rememberMasudCombinedBackdrop(under.layer, own)
                val face = rememberMasudCombinedBackdrop(under.face, own)
                remember(layer, face, ownDemand) { GlassSource(layer, face, ownDemand) }
            } else {
                remember(under, ownDemand) { GlassSource(under.layer, under.face, ownDemand) }
            }
            val sources = remember(under, chain) { GlassSources(overlay = under, window = chain, bar = null, page = null) }
            Box(Modifier.fillMaxSize().masudWindowBackdropSource(ownBackdrop, ownDemand.hasReaders)) {
                CompositionLocalProvider(LocalGlassSources provides sources) {
                    renderContent()
                }
            }
        }
    }
}
