// Copyright 2026, masud-ui contributors
// SPDX-License-Identifier: Apache-2.0

@file:Suppress("ktlint:compose:compositionlocal-allowlist")

package ui.masud.theme

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.LocalIndication
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.ProvidableCompositionLocal
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import ui.masud.basic.LocalMasudHostControls
import ui.masud.basic.MasudHostControls
import ui.masud.effect.glow.masudPressIndication

/**
 * Masud 的主题，所有组件都要放在它里面。通常在应用根部使用一次。
 *
 * ```kotlin
 * val controller = remember { ThemeController(ColorSchemeMode.MonetSystem) }
 * MasudTheme(controller) { App() }
 * ```
 *
 * @param controller 控制深浅色、主题色和对比度。
 * @param textStyles 文字样式。
 * @param shapes 圆角规格。
 * @param motionScheme 动画。
 * @param systemBarAppearance 是否根据深浅色调整系统状态栏和导航栏的图标颜色。
 * @param pureBlackDark 深色时背景是否使用纯黑，默认使用 [controller] 的设置。
 * @param materials 栏、菜单和面板使用玻璃还是纯色。整套玻璃用 [masudGlassMaterials] 创建。
 * @param shadows 各种浮层的阴影。
 * @param content 应用内容。
 */
@Composable
public fun MasudTheme(
    controller: ThemeController = remember { ThemeController() },
    textStyles: MasudTextStyles = defaultTextStyles(),
    shapes: MasudShapes = defaultShapes(),
    motionScheme: MasudMotionScheme = defaultMotionScheme(),
    systemBarAppearance: Boolean = true,
    pureBlackDark: Boolean = controller.pureBlackDark,
    materials: MasudMaterials = LocalMasudMaterials.current,
    shadows: MasudShadows = LocalMasudShadows.current,
    content: @Composable () -> Unit,
) {
    CompositionLocalProvider(LocalMasudTonalSurfaces provides (controller.tonalSurfaces || LocalMasudTonalSurfaces.current)) {
        MasudTheme(
            colors = animateMasudColorScheme(controller.currentColorScheme().withPureBlackDark(pureBlackDark)),
            textStyles = textStyles,
            shapes = shapes,
            motionScheme = motionScheme,
            systemBarAppearance = systemBarAppearance,
            pureBlackDark = false,
            materials = materials,
            shadows = shadows,
            content = content,
        )
    }
}

@Deprecated("Binary compatibility bridge", level = DeprecationLevel.HIDDEN)
@Composable
public fun MasudTheme(
    controller: ThemeController = remember { ThemeController() },
    textStyles: MasudTextStyles = defaultTextStyles(),
    shapes: MasudShapes = defaultShapes(),
    motionScheme: MasudMotionScheme = defaultMotionScheme(),
    systemBarAppearance: Boolean = true,
    materials: MasudMaterials = LocalMasudMaterials.current,
    shadows: MasudShadows = LocalMasudShadows.current,
    content: @Composable () -> Unit,
) {
    MasudTheme(
        controller = controller,
        textStyles = textStyles,
        shapes = shapes,
        motionScheme = motionScheme,
        systemBarAppearance = systemBarAppearance,
        pureBlackDark = controller.pureBlackDark,
        materials = materials,
        shadows = shadows,
        content = content,
    )
}

/**
 * 主题色变化时，让所有颜色平滑过渡。`MasudTheme` 已经自带，只有自己管理配色时才需要。
 *
 * @param target 目标配色。
 * @param animate 是否播放动画。为 `false` 时立即切换。
 */
@Composable
public fun animateMasudColorScheme(target: MasudColorScheme, animate: Boolean = true): MasudColorScheme {
    val state = remember { SchemeTransition(target) }
    LaunchedEffect(target, animate) {
        if (target == state.to && (!animate || !state.progress.isRunning)) return@LaunchedEffect
        if (!animate) {
            state.from = target
            state.to = target
            state.progress.snapTo(1f)
            return@LaunchedEffect
        }
        state.from = state.current()
        state.to = target
        state.progress.snapTo(0f)
        state.progress.animateTo(1f, tween(ColorTransitionMillis, easing = FastOutSlowInEasing))
    }
    return if (animate) state.current() else target
}

@Stable
private class SchemeTransition(initial: MasudColorScheme) {
    var from by mutableStateOf(initial)
    var to by mutableStateOf(initial)
    val progress = Animatable(1f)
    private val interpolator = ColorSchemeInterpolator()

    fun current(): MasudColorScheme = interpolator.at(from, to, progress.value)
}

private const val ColorTransitionMillis = 420

/**
 * 直接使用一套配色的主题，适合已经有自己的配色，或用 [lightColorScheme] 生成配色的应用。
 * 需要跟随系统壁纸和深浅色时，用接收 [ThemeController] 的重载。
 *
 * @param colors 使用的配色。
 * @param textStyles 文字样式。
 * @param shapes 圆角规格。
 * @param motionScheme 动画。
 * @param systemBarAppearance 是否根据深浅色调整系统状态栏和导航栏的图标颜色。
 * @param pureBlackDark 深色时背景是否使用纯黑。
 * @param materials 栏、菜单和面板使用玻璃还是纯色。整套玻璃用 [masudGlassMaterials] 创建。
 * @param shadows 各种浮层的阴影。
 * @param content 应用内容。
 */
@Composable
public fun MasudTheme(
    colors: MasudColorScheme,
    textStyles: MasudTextStyles = defaultTextStyles(),
    shapes: MasudShapes = defaultShapes(),
    motionScheme: MasudMotionScheme = defaultMotionScheme(),
    systemBarAppearance: Boolean = true,
    pureBlackDark: Boolean = false,
    materials: MasudMaterials = LocalMasudMaterials.current,
    shadows: MasudShadows = LocalMasudShadows.current,
    content: @Composable () -> Unit,
) {
    val resolvedColors = if (pureBlackDark) colors.withPureBlackDark(true) else colors
    MasudWideGamutWindowEffect()
    MasudGraphicsWindowEffect()
    if (systemBarAppearance) MasudSystemBarsEffect(resolvedColors.isDark)
    MasudHostTheme(
        colors = resolvedColors,
        textStyles = textStyles,
        shapes = shapes,
        motionScheme = motionScheme,
        materials = materials,
        shadows = shadows,
        content = content,
    )
}

@Deprecated("Binary compatibility bridge", level = DeprecationLevel.HIDDEN)
@Composable
public fun MasudTheme(
    colors: MasudColorScheme,
    textStyles: MasudTextStyles = defaultTextStyles(),
    shapes: MasudShapes = defaultShapes(),
    motionScheme: MasudMotionScheme = defaultMotionScheme(),
    systemBarAppearance: Boolean = true,
    materials: MasudMaterials = LocalMasudMaterials.current,
    shadows: MasudShadows = LocalMasudShadows.current,
    content: @Composable () -> Unit,
) {
    MasudTheme(
        colors = colors,
        textStyles = textStyles,
        shapes = shapes,
        motionScheme = motionScheme,
        systemBarAppearance = systemBarAppearance,
        pureBlackDark = false,
        materials = materials,
        shadows = shadows,
        content = content,
    )
}

/**
 * 在使用其他主题的应用里，让一部分界面使用 Masud 组件。窗口、系统栏和导航仍由原来的应用管理。
 * 使用 Material 3 的应用，直接用 `masud-material3` 模块的 `MasudMaterialTheme`。
 *
 * @param colors 使用的配色。
 * @param textStyles 文字样式。
 * @param shapes 圆角规格。
 * @param motionScheme 动画。
 * @param materials 栏、菜单和面板使用玻璃还是纯色。
 * @param shadows 各种浮层的阴影，默认没有阴影。
 * @param controls 用原应用的控件代替 Masud 的部分控件。传 `null` 时使用 Masud 的控件。
 * @param contentColor 文字和图标的默认颜色。
 * @param textStyle 默认文字样式。
 * @param content 使用 Masud 组件的界面。
 */
@Composable
public fun MasudHostTheme(
    colors: MasudColorScheme,
    textStyles: MasudTextStyles,
    shapes: MasudShapes,
    motionScheme: MasudMotionScheme = defaultMotionScheme(),
    materials: MasudMaterials = MasudMaterials(scrollEdge = null),
    shadows: MasudShadows = MasudShadows.None,
    controls: MasudHostControls? = null,
    contentColor: Color = colors.onSurface,
    textStyle: TextStyle = textStyles.bodyLarge,
    content: @Composable () -> Unit,
) {
    MasudRendererEffect()
    // 宿主接管控件时沿用宿主自己的按压反馈，只有 Masud 控件才换成 Masud 的。
    val defaultIndication = if (controls == null) {
        masudPressIndication(
            shape = shapes.small,
            overlay = colors.onSurface.copy(alpha = if (colors.isDark) 0.10f else 0.07f),
        )
    } else {
        LocalIndication.current
    }
    CompositionLocalProvider(
        LocalMasudHostControls provides controls,
        LocalMasudColorScheme provides colors,
        LocalMasudTextStyles provides textStyles,
        LocalMasudShapes provides shapes,
        LocalMasudMotionScheme provides motionScheme,
        LocalMasudMaterials provides materials,
        LocalMasudShadows provides shadows,
        LocalIndication provides defaultIndication,
        LocalContentColor provides contentColor,
        LocalTextStyle provides textStyle,
        content = content,
    )
}

/** 读取当前主题令牌。 */
public object MasudTheme {
    /** 当前主题的语义色板，随明暗模式和主题色变化。 */
    public val colorScheme: MasudColorScheme
        @Composable @ReadOnlyComposable
        get() = LocalMasudColorScheme.current

    /** 当前主题的文字样式，包含各级标题、正文和辅助文字。 */
    public val textStyles: MasudTextStyles
        @Composable @ReadOnlyComposable
        get() = LocalMasudTextStyles.current

    /** 当前主题的圆角形状，按容器尺寸分档。 */
    public val shapes: MasudShapes
        @Composable @ReadOnlyComposable
        get() = LocalMasudShapes.current

    /** 当前主题的空间动画、显影动画和菜单动效。 */
    public val motionScheme: MasudMotionScheme
        @Composable @ReadOnlyComposable
        get() = LocalMasudMotionScheme.current

    /** 当前界面的栏、菜单和面板使用的材质。 */
    public val materials: MasudMaterials
        @Composable @ReadOnlyComposable
        get() = LocalMasudMaterials.current

    /** 当前主题用于不同浮起高度的阴影参数。 */
    public val shadows: MasudShadows
        @Composable @ReadOnlyComposable
        get() = LocalMasudShadows.current
}

private val DefaultLightColorScheme by lazy(LazyThreadSafetyMode.PUBLICATION) { lightColorScheme() }

internal val LocalMasudColorScheme = compositionLocalOf { DefaultLightColorScheme }
internal val LocalMasudTextStyles = staticCompositionLocalOf { defaultTextStyles() }
internal val LocalMasudShapes = staticCompositionLocalOf { defaultShapes() }
internal val LocalMasudMotionScheme = staticCompositionLocalOf { defaultMotionScheme() }

/** 子树内文字和图标共享的默认前景色。 */
public val LocalContentColor: ProvidableCompositionLocal<Color> = compositionLocalOf { Color.Black }

/** 子树内文字默认继承的样式。 */
public val LocalTextStyle: ProvidableCompositionLocal<TextStyle> = compositionLocalOf { TextStyle.Default }
