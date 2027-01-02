// Copyright 2026, masud-ui contributors
// SPDX-License-Identifier: Apache-2.0

package ui.masud.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ProvidedValue
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color

/**
 * [MasudLook] 使用的配色。配色总是成组更换：页面颜色和开关、分隔线等控件的专用颜色一起变，不会混用两套。
 *
 * 一般直接用现成的：[Wallpaper]、[wallpaper]、[seed] 和 [custom]，或者其他外观模块提供的配色。
 * 只有制作新的外观模块时才需要自己实现。实现类应当是单例或数据类，这样相同的配色才会相等。
 */
@Immutable
public interface MasudLookColors {
    /** 浅色时，列表和卡片是否用带主题色调的底色代替白色，见 [LocalMasudTonalSurfaces]。 */
    public val tonalSurfaces: Boolean get() = false

    /**
     * 返回指定深浅的配色。
     *
     * @param isDark 是否为深色。
     * @param pureBlackDark 深色时背景是否使用纯黑。`null` 表示使用这套配色自己的默认值。
     */
    @Composable
    public fun colorScheme(isDark: Boolean, pureBlackDark: Boolean?): MasudColorScheme

    /**
     * 返回控件的专用颜色。`null` 表示从 [colorScheme] 里取。
     *
     * @param isDark 是否为深色。
     */
    public fun controlPalette(isDark: Boolean): MasudControlPalette? = null

    /**
     * 这套配色需要额外提供给页面的值，例如 `masud-ios` 的系统颜色表。
     *
     * @param isDark 是否为深色。
     * @param pureBlackDark 深色时背景是否使用纯黑。`null` 表示使用这套配色自己的默认值。
     */
    public fun providedValues(isDark: Boolean, pureBlackDark: Boolean?): List<ProvidedValue<*>> = emptyList()

    /** 现成的配色。 */
    public companion object {
        /** 从 Android 12 及以上的系统壁纸取色，取不到时使用 [DefaultKeyColor]。 */
        public val Wallpaper: MasudLookColors = wallpaper()

        /**
         * 从系统壁纸取色，并调整取色方式。
         *
         * @param fallback 系统不提供壁纸颜色时使用的主题色。
         * @param paletteStyle 由主题色生成配色的方式。
         * @param contrastLevel 对比度，`0.0` 为默认，`1.0` 最高。
         * @param tonalSurfaces 浅色时，列表和卡片是否用带主题色调的底色代替白色。
         */
        public fun wallpaper(
            fallback: Color = DefaultKeyColor,
            paletteStyle: PaletteStyle = PaletteStyle.TonalSpot,
            contrastLevel: Double = 0.0,
            tonalSurfaces: Boolean = false,
        ): MasudLookColors = GeneratedLookColors(fallback, true, paletteStyle, contrastLevel, tonalSurfaces)

        /**
         * 由应用自己的主题色生成配色，不受壁纸影响。
         *
         * @param color 主题色。
         * @param paletteStyle 由主题色生成配色的方式。
         * @param contrastLevel 对比度，`0.0` 为默认，`1.0` 最高。
         * @param tonalSurfaces 浅色时，列表和卡片是否用带主题色调的底色代替白色。
         */
        public fun seed(
            color: Color,
            paletteStyle: PaletteStyle = PaletteStyle.TonalSpot,
            contrastLevel: Double = 0.0,
            tonalSurfaces: Boolean = false,
        ): MasudLookColors = GeneratedLookColors(color, false, paletteStyle, contrastLevel, tonalSurfaces)

        /**
         * 直接使用已经做好的两套配色。
         *
         * @param light 浅色时使用。
         * @param dark 深色时使用。
         */
        public fun custom(light: MasudColorScheme, dark: MasudColorScheme): MasudLookColors = CustomLookColors(light, dark)
    }
}

private data class GeneratedLookColors(
    private val key: Color,
    private val wallpaper: Boolean,
    private val paletteStyle: PaletteStyle,
    private val contrastLevel: Double,
    override val tonalSurfaces: Boolean,
) : MasudLookColors {
    @Composable
    override fun colorScheme(isDark: Boolean, pureBlackDark: Boolean?): MasudColorScheme {
        val seed = (if (wallpaper) systemSeedColor() else null) ?: key
        return remember(this, seed, isDark, pureBlackDark) {
            generateColorScheme(seed, isDark, paletteStyle, contrastLevel, tonalSurfaces).withPureBlackDark(pureBlackDark == true)
        }
    }
}

private data class CustomLookColors(private val light: MasudColorScheme, private val dark: MasudColorScheme) : MasudLookColors {
    @Composable
    override fun colorScheme(isDark: Boolean, pureBlackDark: Boolean?): MasudColorScheme =
        remember(this, isDark, pureBlackDark) { (if (isDark) dark else light).withPureBlackDark(pureBlackDark == true) }
}
