// Copyright 2026, masud-ui contributors
// SPDX-License-Identifier: Apache-2.0

package ui.masud.basic

import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.collections.immutable.ImmutableList
import ui.masud.theme.MasudDefaults
import ui.masud.theme.MasudTheme
import ui.masud.utils.MasudHapticProfile

// ───────────────────────── 公开 API ─────────────────────────

/**
 * 菜单里的一项，用于 [MasudDropdown]、[MasudIconDropdown] 和 [MasudContextMenu]。
 * 设置 [submenu] 后，点击会展开下一级菜单，而不是关闭菜单。
 */
@Immutable
public class MasudItem(
    /** 菜单项文字。 */
    public val label: String,
    /** 是否使用警示色，用于删除等操作。 */
    public val destructive: Boolean = false,
    /** 图标。参数是当前文字颜色，把它用作图标颜色。 */
    public val icon: (@Composable (tint: Color) -> Unit)? = null,
    /** 是否在这一项上方显示分隔线，用来分组。第一项设置后没有效果。 */
    public val divider: Boolean = false,
    /** 下一级菜单。里面的项通过各自的 [onClick] 响应，不会触发菜单的 `onItemClick`。 */
    public val submenu: ImmutableList<MasudItem>? = null,
    /** 是否显示对勾。下一级菜单里用它标出当前选项。 */
    public val checked: Boolean = false,
    /** 选中时执行的操作。在第一级菜单里，它先于 `onItemClick` 执行。 */
    public val onClick: (() -> Unit)? = null,
    /** 点击后展开的自定义内容，例如一排颜色。参数用来关闭整个菜单。目前只有 [MasudContextMenu] 支持。 */
    public val panel: (@Composable ColumnScope.(close: () -> Unit) -> Unit)? = null,
) {
    /** 选中后不关菜单、弹出二级菜单或自定义面板 */
    internal val opensLevel: Boolean get() = submenu != null || panel != null

    /** 二级菜单顶上的父项返回行（库自己生成，保留父项内容并带旋转箭头） */
    internal var back: Boolean = false
        private set

    /** 内部启用态（供 MasudConfirmationDialogBox 禁用操作项使用，不改变公开二进制签名） */
    internal var itemEnabled: Boolean = true

    internal companion object {
        fun backTo(parent: String): MasudItem = MasudItem(parent).also { it.back = true }

        fun submenuHeader(parent: MasudItem): MasudItem = MasudItem(
            label = parent.label,
            destructive = parent.destructive,
            icon = parent.icon,
        ).also { it.back = true }
    }
}

/** 菜单与按钮的哪一侧对齐，按阅读方向区分起始、居中和末尾。 */
public enum class MasudAlign { Start, Center, End }

/** 菜单打开时与按钮的关系。`Detach` 从按钮旁边弹出，按钮留在原处；`Cover` 由按钮本身展开成菜单。 */
public enum class MasudOpenMode { Detach, Cover }

/** 怎样打开菜单。`Press` 按下就打开，`LongPress` 需要长按或用鼠标右键点击。没有设置轻点操作时，`LongPress` 轻点也会打开。 */
public enum class MasudTrigger { Press, LongPress }

/** 按下按钮时的反应。`Grow` 放大并发亮，`Shrink` 缩小。 */
public enum class MasudPressStyle { Grow, Shrink }

/** 菜单项的排列方式。`Material` 的图标在左、对勾在右，选中项有底色；`Ios` 的对勾在左、图标在右，选中项没有底色。 */
public enum class MasudItemLayout { Material, Ios }

/**
 * 菜单和它的按钮使用的颜色。
 *
 * @property buttonColor 按钮底色。
 * @property buttonContentColor 按钮文字和图标的颜色。
 * @property panelColor 菜单底色。
 * @property panelContentColor 菜单文字和图标的颜色。
 * @property selectedColor 选中项的底色。
 * @property selectedContentColor 选中项的文字颜色。
 * @property highlightColor 手指所在项的底色。
 * @property destructiveColor 危险操作的文字颜色。
 * @property shadowColor 菜单阴影的颜色。
 * @property glowColor 按下按钮时高光的颜色。
 */
@Immutable
public data class MasudDropdownColors(
    val buttonColor: Color,
    val buttonContentColor: Color,
    val panelColor: Color,
    val panelContentColor: Color,
    val selectedColor: Color,
    val selectedContentColor: Color,
    /** 手指滑过时的高亮（MD3 pressed state layer） */
    val highlightColor: Color,
    val destructiveColor: Color,
    val shadowColor: Color,
    /** 按压发光的颜色（带 alpha） */
    val glowColor: Color,
)

/**
 * 菜单的打开方式和交互设置。
 *
 * @property openMode 菜单从按钮旁边弹出，还是由按钮展开而成。
 * @property trigger 按下打开还是长按打开。
 * @property pressStyle 按下按钮时放大还是缩小。
 * @property itemLayout 菜单项里图标和对勾的位置。
 * @property hapticProfile 打开和选择时的震动方式。
 * @property align 菜单与按钮哪一侧对齐。
 * @property dismissDelayMillis 选中一项后等多久再关闭，让用户看到选中的效果。
 * @property liquidCover 使用玻璃外观时，是否由按钮直接展开成菜单。
 */
@Immutable
public data class MasudDropdownBehavior(
    val openMode: MasudOpenMode = MasudOpenMode.Detach,
    val trigger: MasudTrigger = MasudTrigger.Press,
    val pressStyle: MasudPressStyle = MasudPressStyle.Grow,
    val itemLayout: MasudItemLayout = MasudItemLayout.Material,
    val hapticProfile: MasudHapticProfile = MasudHapticProfile.IosLike,
    val align: MasudAlign = MasudAlign.Start,
    /** 选中后等多久再收起（让选中块滑过去） */
    val dismissDelayMillis: Long = 150,
    /**
     * 玻璃菜单（iOS 27 样式）时按钮是否直接变形成菜单（包裹）。默认 true：不管 [openMode] 都包裹；
     * false：照 [openMode] 开，Detach 时玻璃面板在按钮外面长出来、按钮留在原处（选择列表行尾胶囊用，和纯色时一致）
     */
    val liquidCover: Boolean = true,
)

/**
 * 菜单弹出和被拖动时的变形程度。
 *
 * @property fuseRadius 按钮和菜单连接处的圆滑程度。
 * @property g2Smoothing 圆角的平滑程度，范围 `0f` 到 `1f`。
 * @property gel 弹出时拉伸晃动的程度。`0f` 表示不变形。
 * @property squash 拉伸时另一个方向收窄的程度。
 * @property rubberMax 手指拖出菜单时，菜单最多被拉长多远。
 */
@Immutable
public data class MasudDropdownPhysics(
    /** 融球半径，越大颈越粗越黏（只在分离模式有意义） */
    val fuseRadius: Dp = 28.dp,
    /** G2 平滑度：0 普通圆角，>0 连续曲率 */
    val g2Smoothing: Float = 1f,
    /** 果冻感：按展开速度沿展开方向拉长、横向收窄，0 = 关 */
    val gel: Float = 0.6f,
    /** 菜单展开途中按钮鼓起的量 */
    val squash: Float = 0.04f,
    /** 手指拖出面板时，面板最多被拉过去多少 */
    val rubberMax: Dp = 72.dp,
)

/** 文字和图标下拉菜单共用的尺寸、配色和展开行为。 */
public object MasudDropdownDefaults {
    /** 文字按钮弹出的菜单首选宽度。 */
    public val MenuWidth: Dp = 232.dp

    /** 图标按钮弹出的菜单首选宽度。 */
    public val IconMenuWidth: Dp = 220.dp

    /** 标准菜单项的行高。 */
    public val ItemHeight: Dp = 52.dp

    /** 菜单面板边缘到选项区域的内边距。 */
    public val PanelPadding: Dp = 8.dp

    /** 菜单的默认圆角半径。 */
    public val PanelCornerRadius: Dp = 20.dp

    /** 给大值 = 胶囊 / 圆 */
    public val ButtonCornerRadius: Dp = 10_000.dp

    /** 文字触发按钮的最小高度。 */
    public val ButtonMinHeight: Dp = 48.dp

    /** 圆形图标触发按钮的直径。 */
    public val IconButtonSize: Dp = 48.dp

    /** 文字触发按钮的内容内边距，起始侧比末端多留 2 dp。 */
    public val ButtonPadding: PaddingValues = PaddingValues(start = 20.dp, end = 18.dp)

    /** 分离模式下按钮和面板的间距 */
    public val Gap: Dp = 8.dp

    /** 面板离屏幕边缘至少这么远 */
    public val ScreenMargin: Dp = 12.dp

    /** 创建带文字按钮的菜单配色。没有传入的颜色取自当前主题。 */
    @Composable
    public fun dropdownColors(
        buttonColor: Color = MasudTheme.colorScheme.secondaryContainer,
        buttonContentColor: Color = MasudTheme.colorScheme.onSecondaryContainer,
        panelColor: Color = MasudDefaults.floatingContainer(),
        panelContentColor: Color = MasudTheme.colorScheme.onSurface,
        selectedColor: Color = MasudDefaults.selectedIndicator(),
        selectedContentColor: Color = MasudDefaults.selectedContent(),
        highlightColor: Color = MasudTheme.colorScheme.onSurface.copy(alpha = if (MasudTheme.colorScheme.isDark) 0.12f else 0.08f),
        destructiveColor: Color = MasudTheme.colorScheme.error,
        shadowColor: Color = MasudTheme.colorScheme.shadow,
        glowColor: Color = Color.White.copy(alpha = if (MasudTheme.colorScheme.isDark) 0.14f else 0.3f),
    ): MasudDropdownColors = remember(
        buttonColor,
        buttonContentColor,
        panelColor,
        panelContentColor,
        selectedColor,
        selectedContentColor,
        highlightColor,
        destructiveColor,
        shadowColor,
        glowColor,
    ) {
        MasudDropdownColors(
            buttonColor = buttonColor,
            buttonContentColor = buttonContentColor,
            panelColor = panelColor,
            panelContentColor = panelContentColor,
            selectedColor = selectedColor,
            selectedContentColor = selectedContentColor,
            highlightColor = highlightColor,
            destructiveColor = destructiveColor,
            shadowColor = shadowColor,
            glowColor = glowColor,
        )
    }

    /** 创建图标按钮的菜单配色。按钮和菜单默认同色，展开时看起来是一个整体。 */
    @Composable
    public fun iconDropdownColors(
        buttonColor: Color = iconMenuContainerColor(),
        buttonContentColor: Color = MasudTheme.colorScheme.onSurface,
        panelColor: Color = iconMenuContainerColor(),
    ): MasudDropdownColors = dropdownColors(
        buttonColor = buttonColor,
        buttonContentColor = buttonContentColor,
        panelColor = panelColor,
    )

    @Composable
    private fun iconMenuContainerColor(): Color =
        if (MasudTheme.colorScheme.isDark) MasudTheme.colorScheme.surfaceContainerHighest else MasudDefaults.brightContainer()

    /** 创建菜单的交互设置。每一项的含义见 [MasudDropdownBehavior]。 */
    public fun behavior(
        openMode: MasudOpenMode = MasudOpenMode.Detach,
        trigger: MasudTrigger = MasudTrigger.Press,
        pressStyle: MasudPressStyle = MasudPressStyle.Grow,
        itemLayout: MasudItemLayout = MasudItemLayout.Material,
        hapticProfile: MasudHapticProfile = MasudHapticProfile.IosLike,
        align: MasudAlign = MasudAlign.Start,
        dismissDelayMillis: Long = 150,
        liquidCover: Boolean = true,
    ): MasudDropdownBehavior =
        MasudDropdownBehavior(openMode, trigger, pressStyle, itemLayout, hapticProfile, align, dismissDelayMillis, liquidCover)

    /**
     * 创建图标按钮的菜单设置，默认从按钮原位展开并靠右对齐。其他设置见 [MasudDropdownBehavior]。
     *
     * @param openMode 从按钮原位展开，还是显示在按钮旁边。
     * @param align 菜单与按钮哪一侧对齐。
     */
    public fun iconBehavior(openMode: MasudOpenMode = MasudOpenMode.Cover, align: MasudAlign = MasudAlign.End): MasudDropdownBehavior =
        MasudDropdownBehavior(openMode = openMode, align = align)

    /** 创建菜单的变形设置。每一项的含义见 [MasudDropdownPhysics]。 */
    public fun physics(
        fuseRadius: Dp = 28.dp,
        g2Smoothing: Float = 1f,
        gel: Float = 0.6f,
        squash: Float = 0.04f,
        rubberMax: Dp = 72.dp,
    ): MasudDropdownPhysics = MasudDropdownPhysics(fuseRadius, g2Smoothing, gel, squash, rubberMax)
}
