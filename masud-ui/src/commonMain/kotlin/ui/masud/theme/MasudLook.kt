// Copyright 2026, masud-ui contributors
// SPDX-License-Identifier: Apache-2.0

package ui.masud.theme

import androidx.compose.runtime.Immutable
import ui.masud.basic.MasudControlStyle

/**
 * 一整套外观：配色、文字、列表、控件、玻璃和顶栏。交给 [MasudTheme] 后，整个应用一起换。
 *
 * 现成的整套外观在 [MasudLooks]。想在某一套上改几项，用 [customize]：
 *
 * ```kotlin
 * val look = MasudLooks.Masud.customize {
 *     lists = MasudListStyle.Separate
 *     glass = MasudGlassDefaults.Regular
 * }
 * MasudTheme(look = look) { App() }
 * ```
 *
 * 每一项都可以单独改，互不影响。内容相同的两套外观相等。
 */
@Immutable
public class MasudLook internal constructor(
    /** 配色，连同开关、分隔线等控件的专用颜色。 */
    public val colors: MasudLookColors,
    /** 深色时背景是否使用纯黑。`null` 表示由 [colors] 决定。 */
    public val pureBlackDark: Boolean?,
    /** 文字样式。`null` 表示使用默认样式。 */
    public val textStyles: MasudTextStyles?,
    /** 列表样式。 */
    public val lists: MasudListStyle,
    /** 开关、滑块和勾选框的外观。`null` 表示使用 Masud 自己的。 */
    public val controls: MasudControlStyle?,
    /** 栏、菜单、对话框和面板使用的玻璃。`null` 表示不用玻璃。 */
    public val glass: MasudGlass?,
    /** 内容滚到顶栏后面时的样式。`null` 表示没有效果。 */
    public val topBar: MasudTopBarStyle?,
) {
    /** 由 [glass] 和 [topBar] 得到的材质。 */
    public val materials: MasudMaterials = run {
        val edge = topBar?.let { MasudScrollEdge.of(it) }
        if (glass == null) MasudMaterials(scrollEdge = edge) else masudGlassMaterials(glass, scrollEdge = edge)
    }

    /**
     * 以这套外观为基础改几项，返回新的一套。没有写的项保持不变。
     *
     * @param block 在这里修改需要的项。
     */
    public fun customize(block: MasudLookBuilder.() -> Unit): MasudLook = MasudLookBuilder(this).apply(block).build()

    /** 除了颜色以外是否都相同。只换颜色时逐帧渐变即可，不需要整页过渡。 */
    internal fun differsOnlyInColors(other: MasudLook): Boolean = textStyles == other.textStyles &&
        lists == other.lists &&
        controls == other.controls &&
        materials == other.materials

    override fun equals(other: Any?): Boolean = this === other ||
        (other is MasudLook && colors == other.colors && pureBlackDark == other.pureBlackDark && differsOnlyInColors(other))

    override fun hashCode(): Int {
        var result = colors.hashCode()
        result = 31 * result + pureBlackDark.hashCode()
        result = 31 * result + textStyles.hashCode()
        result = 31 * result + lists.hashCode()
        result = 31 * result + controls.hashCode()
        return 31 * result + materials.hashCode()
    }
}

/**
 * [MasudLook.customize] 里可以修改的项，初始值来自原来的外观。
 *
 * @property colors 配色，例如 [MasudLookColors.Wallpaper] 从壁纸取色，[MasudLookColors.seed] 使用应用的主题色。
 * @property pureBlackDark 深色时背景是否使用纯黑。`null` 表示由 [colors] 决定。
 * @property textStyles 文字样式。`null` 表示使用默认样式。
 * @property lists 列表是一整张卡片，还是每行分开。
 * @property controls 开关、滑块和勾选框的外观。`null` 表示使用 Masud 自己的。
 * @property glass 栏、菜单、对话框和面板使用的玻璃。`null` 表示不用玻璃。
 * @property topBar 内容滚到顶栏后面时的样式。`null` 表示没有效果。
 */
public class MasudLookBuilder internal constructor(look: MasudLook) {
    public var colors: MasudLookColors = look.colors
    public var pureBlackDark: Boolean? = look.pureBlackDark
    public var textStyles: MasudTextStyles? = look.textStyles
    public var lists: MasudListStyle = look.lists
    public var controls: MasudControlStyle? = look.controls
    public var glass: MasudGlass? = look.glass
    public var topBar: MasudTopBarStyle? = look.topBar

    internal fun build(): MasudLook = MasudLook(colors, pureBlackDark, textStyles, lists, controls, glass, topBar)
}

/** 列表的样式：[Grouped] 是一整张卡片，行与行之间用细线分隔；[Separate] 每行单独成块，行更高，图标更大。 */
public enum class MasudListStyle { Grouped, Separate }

/**
 * 现成的整套外观。核心库只带 [Masud]，其余的在各自的模块里，加上依赖就会出现在这里：
 *
 * - `MasudLooks.Ios`：`masud-ios`，iOS 系统颜色和液态玻璃。
 * - `MasudLooks.Material`：`masud-m3`，Material 3 的配色、列表和控件。
 * - `MasudLooks.Nothing`：`masud-nothing`，黑白灰配红色。
 */
public object MasudLooks {
    /** 默认外观：从壁纸取色，白色卡片列表，没有玻璃。与直接使用 `MasudTheme { }` 相同。 */
    public val Masud: MasudLook = MasudLook(
        colors = MasudLookColors.Wallpaper,
        pureBlackDark = null,
        textStyles = null,
        lists = MasudListStyle.Grouped,
        controls = null,
        glass = null,
        topBar = MasudTopBarStyle.Frosted,
    )
}
