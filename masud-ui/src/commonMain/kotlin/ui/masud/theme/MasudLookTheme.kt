// Copyright 2026, masud-ui contributors
// SPDX-License-Identifier: Apache-2.0

package ui.masud.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import ui.masud.basic.LocalMasudControlStyle
import ui.masud.effect.content.MasudThemeRevealState
import ui.masud.effect.content.ThemeRevealBox
import ui.masud.effect.content.rememberMasudThemeRevealState
import ui.masud.list.LocalMasudSegmentedLists

/**
 * 使用一整套外观的主题，放在应用根部。换一套外观只需要改 [look]，页面代码不用动：
 *
 * ```kotlin
 * var look by remember { mutableStateOf(MasudLooks.Masud) }
 *
 * MasudTheme(look = look) {
 *     MasudButton(onClick = { look = MasudLooks.Ios }) { Text("换成 iOS") }
 * }
 * ```
 *
 * 应用开着时更换 [look]，整个画面会从旧外观淡入新外观，页面和滚动位置保持不变。只换颜色时，颜色逐渐变化。
 * 想让新外观从手指处展开，把 [transition] 保存下来，在 `transition.reveal { look = … }` 里修改。
 *
 * 只给一部分界面换外观时用 [MasudLookScope]。
 *
 * @param look 使用哪套外观，现成的在 [MasudLooks]。
 * @param isDark 是否为深色，默认跟随系统。
 * @param shapes 圆角规格。
 * @param motionScheme 动画。
 * @param systemBarAppearance 是否根据深浅色调整系统状态栏和导航栏的图标颜色。
 * @param materials 栏、菜单和面板的材质，默认由 [look] 决定。需要给菜单、面板分别指定玻璃时才传。
 * @param shadows 各种浮层的阴影。
 * @param transition 更换外观时的过渡。
 * @param content 应用内容。
 */
@Composable
public fun MasudTheme(
    look: MasudLook,
    isDark: Boolean = isSystemInDarkTheme(),
    shapes: MasudShapes = defaultShapes(),
    motionScheme: MasudMotionScheme = defaultMotionScheme(),
    systemBarAppearance: Boolean = true,
    materials: MasudMaterials = look.materials,
    shadows: MasudShadows = LocalMasudShadows.current,
    transition: MasudThemeRevealState = rememberMasudThemeRevealState(),
    content: @Composable () -> Unit,
) {
    val target = AppliedLook(look, materials)
    var shown by remember { mutableStateOf(target) }
    // 已经要求过渡、还在截旧画面。截好以后由过渡来换，这之前一直显示旧的
    var waiting by remember { mutableStateOf(false) }
    val latest by rememberUpdatedState(target)
    val immediate = target.differsOnlyInColors(shown) || (transition.isRevealing && !waiting)
    val applied = if (immediate) target else shown
    SideEffect { if (immediate && shown != target) shown = target }
    LaunchedEffect(target) {
        if (target.differsOnlyInColors(shown)) return@LaunchedEffect
        waiting = true
        transition.crossfade {
            waiting = false
            shown = latest
        }
    }

    ThemeRevealBox(transition, propagateMinConstraints = true) {
        val current = applied.look
        val colors = animateMasudColorScheme(
            current.colors.colorScheme(isDark, current.pureBlackDark),
            animate = !transition.isRevealing,
        )
        ProvideLook(current, isDark) {
            MasudTheme(
                colors = colors,
                textStyles = current.textStyles ?: defaultTextStyles(),
                shapes = shapes,
                motionScheme = motionScheme,
                systemBarAppearance = systemBarAppearance,
                materials = applied.materials,
                shadows = shadows,
                content = content,
            )
        }
    }
}

/**
 * 只给一部分界面换外观，例如在设置页里预览另一套外观，或者让某一块固定使用一种样式。
 * 圆角、动画和阴影沿用外面的主题。
 *
 * ```kotlin
 * MasudLookScope(MasudLooks.Ios) { SettingsPreview() }
 * ```
 *
 * @param look 这部分界面使用的外观。
 * @param isDark 是否为深色，默认与外面的主题相同。
 * @param content 界面内容。
 */
@Composable
public fun MasudLookScope(look: MasudLook, isDark: Boolean = MasudTheme.colorScheme.isDark, content: @Composable () -> Unit) {
    val colors = look.colors.colorScheme(isDark, look.pureBlackDark)
    ProvideLook(look, isDark) {
        MasudHostTheme(
            colors = colors,
            textStyles = look.textStyles ?: defaultTextStyles(),
            shapes = MasudTheme.shapes,
            motionScheme = MasudTheme.motionScheme,
            materials = look.materials,
            shadows = MasudTheme.shadows,
            content = content,
        )
    }
}

/** 正在使用的外观，和 `MasudTheme` 单独指定的材质。 */
private data class AppliedLook(val look: MasudLook, val materials: MasudMaterials) {
    fun differsOnlyInColors(other: AppliedLook): Boolean = materials == other.materials && look.differsOnlyInColors(other.look)
}

/** 提供外观里不属于 [MasudTheme] 参数的部分。 */
@Composable
private fun ProvideLook(look: MasudLook, isDark: Boolean, content: @Composable () -> Unit) {
    val colors = look.colors
    val values = remember(look, isDark) {
        listOf(
            LocalMasudControlPalette provides colors.controlPalette(isDark),
            LocalMasudTonalSurfaces provides colors.tonalSurfaces,
            LocalMasudSegmentedLists provides (look.lists == MasudListStyle.Separate),
            LocalMasudControlStyle provides look.controls,
        ) + colors.providedValues(isDark, look.pureBlackDark)
    }
    CompositionLocalProvider(*values.toTypedArray(), content = content)
}
