// Copyright 2026, masud-ui contributors
// SPDX-License-Identifier: Apache-2.0

@file:Suppress("ktlint:compose:compositionlocal-allowlist") // The toolbar resolves its nearest menu host within the navigation page.

package ui.masud.basic

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.currentCompositionLocalContext
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import ui.masud.basic.platform.currentMenuHostKey
import ui.masud.effect.glass.GlassMotion
import ui.masud.effect.glass.GlassRole
import ui.masud.effect.glass.GlassSource
import ui.masud.effect.glass.LocalGlassMotion
import ui.masud.effect.glass.LocalGlassSources
import ui.masud.effect.glass.LocalMasudBackdrop
import ui.masud.effect.glass.glassOn
import ui.masud.effect.glass.masudBackdropSource
import ui.masud.effect.glass.overlayBackdropSource
import ui.masud.effect.glass.rememberMasudBackdrop
import ui.masud.navigation.LocalMasudNavEntry
import ui.masud.navigation.MasudNavEntry
import ui.masud.overlay.InWindowOverlay
import ui.masud.theme.MasudTheme

private class PageMenuSlot(val hostKey: Any, val entry: MasudNavEntry?, val backdrop: GlassSource?) {
    val panels = mutableStateListOf<@Composable () -> Unit>()
    var fallbackReaders by mutableIntStateOf(0)
        private set

    fun acquireFallback() {
        fallbackReaders++
    }

    fun releaseFallback() {
        fallbackReaders--
    }
}

private val LocalPageMenuSlot = staticCompositionLocalOf<PageMenuSlot?> { null }

/**
 * 让页面里打开的菜单跟随所在页面。切换页面时，菜单会和原页面一起移走，不会留在新页面上。
 * 每个页面放一个，包住标题和滚动内容。
 *
 * @param content 整个页面的内容。
 */
@Composable
public fun MasudPageMenuHost(modifier: Modifier = Modifier, content: @Composable BoxScope.() -> Unit) {
    val hostKey = currentMenuHostKey()
    val entry = LocalMasudNavEntry.current
    val backdrop = if (glassOn(GlassRole.Menu)) rememberMasudBackdrop(MasudTheme.colorScheme.background) else null
    val slot = remember(hostKey, entry, backdrop) { PageMenuSlot(hostKey, entry, backdrop?.source) }
    CompositionLocalProvider(LocalPageMenuSlot provides slot) {
        Box(modifier.fillMaxSize()) {
            // Only the page content belongs in the menu's sampling layer.
            val activeBackdrop = backdrop.takeIf { slot.fallbackReaders > 0 }
            Box(Modifier.fillMaxSize().masudBackdropSource(activeBackdrop), content = content)
            slot.panels.forEach { panel -> key(panel) { panel() } }
        }
    }
}

@Composable
private fun pageMenuSlot(trigger: MasudTrigger): PageMenuSlot? {
    val slot = LocalPageMenuSlot.current ?: return null
    return slot.takeIf { trigger == MasudTrigger.Press && it.hostKey === currentMenuHostKey() && it.entry === LocalMasudNavEntry.current }
}

@Composable
internal fun menuBackdropSource(trigger: MasudTrigger): GlassSource? {
    val slot = pageMenuSlot(trigger) ?: return overlayBackdropSource()
    val sources = LocalGlassSources.current
    return LocalMasudBackdrop.current?.source ?: sources.page?.source ?: sources.bar ?: slot.backdrop
}

@Composable
internal fun PageOrWindowMenuOverlay(
    trigger: MasudTrigger,
    canUsePage: Boolean,
    leaving: () -> Boolean,
    content: @Composable (interactive: Boolean) -> Unit,
) {
    val slot = if (canUsePage) pageMenuSlot(trigger) else null
    if (slot == null) {
        val needsBackdrop = glassOn(GlassRole.Menu) || glassOn(GlassRole.Control)
        InWindowOverlay(leaving, needsBackdrop = needsBackdrop) { content(true) }
        return
    }
    val locals by rememberUpdatedState(currentCompositionLocalContext)
    val menu by rememberUpdatedState(content)
    val isLeaving by rememberUpdatedState(leaving)
    // Resolve the page behind the trigger before moving the menu to its overlay slot.
    val sources = LocalGlassSources.current
    val below = menuBackdropSource(trigger)
    val overlaySources by rememberUpdatedState(remember(sources, below) { sources.copy(overlay = below, bar = null, page = null) })
    val panel: @Composable () -> Unit = remember {
        {
            CompositionLocalProvider(locals) {
                CompositionLocalProvider(
                    LocalGlassMotion provides remember { GlassMotion() },
                    LocalGlassSources provides overlaySources,
                    LocalMasudBackdrop provides null,
                    LocalMasudNavEntry provides null,
                    LocalPageMenuSlot provides null,
                ) { menu(!isLeaving()) }
            }
        }
    }
    val usesFallback = below != null && below === slot.backdrop
    DisposableEffect(slot, usesFallback) {
        if (usesFallback) slot.acquireFallback()
        onDispose { if (usesFallback) slot.releaseFallback() }
    }
    DisposableEffect(slot) {
        slot.panels.add(panel)
        onDispose { slot.panels.remove(panel) }
    }
}
