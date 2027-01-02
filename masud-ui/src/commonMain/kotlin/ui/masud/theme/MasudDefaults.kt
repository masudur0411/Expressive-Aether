// Copyright 2026, masud-ui contributors
// SPDX-License-Identifier: Apache-2.0

@file:Suppress("ktlint:compose:compositionlocal-allowlist") // LocalMasudSheetGlass：面板告诉页面底色要透明，主题级

package ui.masud.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ProvidableCompositionLocal
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.isSpecified
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** 各组件共用的几个数值，统一在这里，免得每个组件各写一个差不多的数 */
public object MasudDefaults {
    /** 可用宽度达到 600dp 时，标签骨架默认改用侧栏。 */
    public val MediumWidth: Dp = 600.dp

    /** 可用宽度达到 840dp 时，列表和详情默认并排。 */
    public val ExpandedWidth: Dp = 840.dp

    /** 标题骨架的正文宽度上限，包含两侧页边距。可用 [LocalMasudContentMaxWidth] 覆盖。 */
    public val ContentMaxWidth: Dp = 640.dp

    /** 按容器扣除安全区后的 [width] 分档。 */
    public fun widthClass(width: Dp): MasudWidthClass = when {
        width >= ExpandedWidth -> MasudWidthClass.Expanded
        width >= MediumWidth -> MasudWidthClass.Medium
        else -> MasudWidthClass.Compact
    }

    /** 窗口减去左右安全区后的宽度。 */
    @Composable
    public fun availableWidth(): Dp = safeWindowWidth()

    /** 当前窗口宽度属于窄、中等还是宽，用来选择布局。 */
    @Composable
    public fun widthClass(): MasudWidthClass = widthClass(availableWidth())

    /** 窗口高度是否较小，例如手机横屏。此时应避免大标题。弹出键盘不会影响结果。 */
    @Composable
    public fun isCompactHeight(): Boolean = compactWindowHeight()

    /** 页面正文到屏幕左右边缘的距离，顶栏按钮和卡片都按它对齐。 */
    public val PageHorizontalPadding: Dp = 16.dp

    /** 页面相邻区块之间的标准纵向间距（28dp） */
    public val SectionSpacing: Dp = 28.dp

    /** 无卡片主操作舞台与周边区块的宽松呼吸间距（36dp） */
    public val StageSpacing: Dp = 36.dp

    /** 开关圆钮的颜色。 */
    @Composable
    @ReadOnlyComposable
    public fun controlThumb(): Color = LocalMasudControlPalette.current?.thumb ?: Color.White

    /** 滑块圆钮的颜色。 */
    @Composable
    @ReadOnlyComposable
    public fun sliderThumb(): Color = LocalMasudControlPalette.current?.sliderThumb ?: Color.White

    /** 开关关闭时和滑块未填充部分的颜色。 */
    @Composable
    @ReadOnlyComposable
    public fun controlTrack(): Color = LocalMasudControlPalette.current?.inactiveTrack?.takeIf { it != Color.Unspecified } ?: fill()

    /** 开关打开时的底色。 */
    @Composable
    @ReadOnlyComposable
    public fun switchTrack(): Color =
        LocalMasudControlPalette.current?.switchTrack?.takeIf { it != Color.Unspecified } ?: MasudTheme.colorScheme.primary

    /** 标签栏、菜单等选中项的底色。 */
    @Composable
    @ReadOnlyComposable
    public fun selectedIndicator(): Color = MasudTheme.colorScheme.secondaryContainer

    /**
     * 标签栏、菜单等选中项的文字和图标颜色。
     *
     * @param glass 是否显示在玻璃上。
     */
    @Composable
    @ReadOnlyComposable
    public fun selectedContent(glass: Boolean = false): Color = LocalMasudControlPalette.current?.tabSelected?.takeIf { it.isSpecified }
        ?: MasudTheme.colorScheme.run { if (glass) primary else onSecondaryContainer }

    /** 禁用状态的透明度（文字、图标、控件统一用它） */
    public const val DisabledAlpha: Float = 0.4f

    /** 对话框、面板等弹出时，盖在页面上的半透明颜色。 */
    @Composable
    @ReadOnlyComposable
    public fun scrim(): Color = Color.Black.copy(alpha = if (MasudTheme.colorScheme.isDark) 0.5f else 0.3f)

    /** 浅色模式下最亮的表面：默认是白色，打开 [LocalMasudTonalSurfaces] 后带一点主题色。 */
    @Composable
    @ReadOnlyComposable
    internal fun brightContainer(): Color =
        MasudTheme.colorScheme.run { if (LocalMasudTonalSurfaces.current) surfaceBright else surfaceContainerLowest }

    /** 菜单、对话框、底栏、顶栏按钮等浮在内容上的表面。 */
    @Composable
    @ReadOnlyComposable
    internal fun floatingContainer(): Color = MasudTheme.colorScheme.run { if (isDark) surfaceContainerHigh else brightContainer() }

    /** 分组标题的颜色。打开 [LocalMasudTonalSurfaces] 时，浅色模式用主题色；应用自己指定的 [color] 不受影响。 */
    @Composable
    @ReadOnlyComposable
    internal fun sectionHeader(color: Color = MasudTheme.colorScheme.onSurfaceVariant): Color = MasudTheme.colorScheme.run {
        if (LocalMasudTonalSurfaces.current && !isDark && color == onSurfaceVariant) primary else color
    }

    /** 页面底色，与 [groupedContainer] 的卡片搭配。浅色时为浅灰，卡片为白色；打开 [LocalMasudTonalSurfaces] 后，两者都带主题色调。 */
    @Composable
    @ReadOnlyComposable
    public fun groupedBackground(): Color = MasudTheme.colorScheme.run {
        if (LocalMasudSheetGlass.current) {
            Color.Transparent
        } else if (LocalMasudElevated.current) {
            if (isDark) surfaceContainerLow else surfaceContainer
        } else {
            if (isDark) background else surfaceContainer
        }
    }

    /** 底部面板的底色。面板使用玻璃时返回透明，由面板自己绘制。 */
    @Composable
    @ReadOnlyComposable
    public fun sheetBackground(): Color = MasudTheme.colorScheme.run {
        if (LocalMasudSheetGlass.current) {
            Color.Transparent
        } else if (isDark) {
            surfaceContainerLow
        } else {
            surfaceContainer
        }
    }

    /** 控件的半透明底色，例如搜索框和分段选择。放在白色卡片或灰色背景上都能看清。 */
    @Composable
    @ReadOnlyComposable
    public fun fill(): Color = LocalMasudControlPalette.current?.fill?.takeIf { it != Color.Unspecified }
        ?: MasudTheme.colorScheme.onSurface.copy(alpha = if (MasudTheme.colorScheme.isDark) 0.24f else 0.12f)

    /**
     * 把半透明的 [fill] 叠成一块不透明的底色。搜索框、分段选择器这类控件常悬浮在滚动内容上，
     * 底色半透明会透出后面的文字；玻璃面板里的卡片色是半透明的，也不能拿来当底。
     */
    @Composable
    @ReadOnlyComposable
    internal fun solidFill(fill: Color = fill()): Color =
        fill.compositeOver(if (MasudTheme.colorScheme.isDark) solidGroupedContainer() else MasudTheme.colorScheme.surfaceContainer)

    /** 不受玻璃面板影响的卡片底色，给会浮在内容上面的小件用。 */
    @Composable
    @ReadOnlyComposable
    internal fun solidGroupedContainer(): Color = MasudTheme.colorScheme.run {
        when {
            !isDark -> brightContainer()
            LocalMasudElevated.current -> surfaceContainerHigh
            else -> surfaceContainer
        }
    }

    /** 卡片底色，与 [groupedBackground] 的页面搭配。 */
    @Composable
    @ReadOnlyComposable
    public fun groupedContainer(): Color = MasudTheme.colorScheme.run {
        if (LocalMasudSheetGlass.current) {
            // 玻璃面板里卡片半透明，透出面板的玻璃
            floatingContainer().copy(alpha = if (isDark) 0.45f else 0.55f)
        } else if (isDark) {
            if (LocalMasudElevated.current) surfaceContainerHigh else surfaceContainer
        } else {
            brightContainer()
        }
    }
}

/** 当前内容是否在面板等浮起的界面里。为 `true` 时，深色背景和卡片会更亮一些，避免与下面的页面混在一起。 */
public val LocalMasudElevated: ProvidableCompositionLocal<Boolean> = staticCompositionLocalOf { false }

/**
 * 浅色模式下是否用 Material 3 的带色表面代替白色。打开后，页面底色带主题色调，列表、卡片、菜单、
 * 对话框和底栏使用更亮的一档，分组标题使用主题色。深色模式不受影响。默认关闭。
 *
 * 用 [ThemeController] 管理配色时，设置 [ThemeController.tonalSurfaces] 即可。自己传入配色时，在主题外面提供：
 *
 * ```kotlin
 * CompositionLocalProvider(LocalMasudTonalSurfaces provides true) {
 *     MasudTheme(colors = colors) { App() }
 * }
 * ```
 */
public val LocalMasudTonalSurfaces: ProvidableCompositionLocal<Boolean> = staticCompositionLocalOf { false }

/** 在玻璃面板里面（[ui.masud.basic.MasudSheet]）：页面底色读出来是透明的，见 [MasudDefaults.sheetBackground] */
internal val LocalMasudSheetGlass: ProvidableCompositionLocal<Boolean> = staticCompositionLocalOf { false }
