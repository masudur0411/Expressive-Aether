// Copyright 2026, masud-ui contributors
// SPDX-License-Identifier: Apache-2.0

@file:Suppress("ktlint:compose:param-order-check") // 保留已有公开签名 onItemClick 默认值在 modifier 前

package ui.masud.basic

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.semantics.onLongClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.toSize
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import ui.masud.anim.MasudMotion
import ui.masud.anim.MasudMotionTokens
import ui.masud.anim.MasudMotions
import ui.masud.basic.menu.AnchorTracker
import ui.masud.basic.menu.Overlay
import ui.masud.basic.menu.rememberMasudEngine
import ui.masud.gesture.isSecondaryClickDown
import ui.masud.gesture.openOnSecondaryClick
import ui.masud.theme.MasudDefaults
import ui.masud.theme.MasudTheme
import ui.masud.utils.LocalView
import ui.masud.utils.MasudString
import ui.masud.utils.stringResource
import ui.masud.utils.windowOriginOnScreen

// 内容故意组合两次：原位一份、浮层里预览一份（见上面的说明）
/**
 * 长按 [content] 或用鼠标右键点击它时弹出操作菜单，适合照片、消息、链接这类内容本身就是操作对象的场景。
 * 点击按钮弹出菜单时用 [MasudDropdown]，对选中文字的操作用 [MasudEditMenu]。
 *
 * 打开后内容会浮起，背后的页面变模糊。提供 [preview] 时，浮起的是更大的预览。
 *
 * 鼠标右键按下就打开，不用等长按；Android 外接鼠标同样有效。这次右键不会再传给 [content]，
 * 所以内容自己的点击和右键菜单都不会触发。菜单互相嵌套时，右键只打开最里面的一个。
 *
 * 长按和右键都不容易被发现，重要的操作还应在别处提供入口。
 *
 * @param items 菜单项。
 * @param onItemClick 选中一项时调用，参数是它在 [items] 里的序号。
 * @param enabled 为 `false` 时长按和右键都不打开菜单，[content] 自己的点击仍然有效。[items] 为空时也一样。
 * @param shape 内容浮起时的轮廓，应与 [content] 自身的形状一致。
 * @param cornerRadius 菜单的圆角半径。
 * @param behavior 对齐方式和震动等设置。
 * @param physics 弹出和拖动时的变形程度。
 * @param motion 打开和关闭的动画。
 * @param menuWidth 菜单宽度。
 * @param blurBackdrop 打开时是否模糊背后的页面。
 * @param previewCornerRadius 预览的圆角半径。
 * @param onPreviewClick 点击预览时调用，通常用来打开完整内容。
 * @param preview 打开菜单后显示的预览。传 `null` 时直接浮起 [content]。
 * @param accessory 显示在内容上方的附加控件，例如表情回应。参数用来关闭菜单。
 * @param content 可以长按或右键点击的内容。
 */
@Suppress("ktlint:compose:content-slot-reused")
@Composable
public fun MasudContextMenu(
    items: List<MasudItem>,
    onItemClick: (Int) -> Unit = {},
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shape: Shape = MasudTheme.shapes.extraLarge,
    cornerRadius: Dp = 28.dp,
    colors: MasudDropdownColors = MasudDropdownDefaults.dropdownColors(),
    behavior: MasudDropdownBehavior = MasudDropdownDefaults.behavior(),
    physics: MasudDropdownPhysics = MasudDropdownDefaults.physics(),
    motion: MasudMotion = MasudTheme.motionScheme.menu,
    menuWidth: Dp = MasudDropdownDefaults.MenuWidth,
    blurBackdrop: Boolean = true,
    previewCornerRadius: Dp = 24.dp,
    onPreviewClick: (() -> Unit)? = null,
    preview: (@Composable () -> Unit)? = null,
    accessory: (@Composable (close: () -> Unit) -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    val moreActions = stringResource(MasudString.MoreActions)
    val view = LocalView.current
    // 卡片位置平时不进可观察状态（转场里每帧都变），菜单打开期间才跟踪
    val anchor = remember { AnchorTracker() }
    var expanded by remember { mutableStateOf(false) }
    var screenW by remember { mutableFloatStateOf(0f) }
    // 卡片在屏幕右半边就让菜单靠右对齐
    val alignEnd = screenW > 0f && anchor.observed().center.x > screenW / 2f
    val liquid = liquidMenu()
    val dark = MasudTheme.colorScheme.isDark
    val onSurface = MasudTheme.colorScheme.onSurface
    val style = remember(colors, behavior, physics, menuWidth, alignEnd, cornerRadius, liquid, dark, onSurface) {
        masudStyle(
            // 卡片就是「按钮」：它自己画内容，按钮底色透明；投影、融球颈按卡片的圆角算
            colors.copy(buttonColor = Color.Transparent),
            behavior.copy(openMode = MasudOpenMode.Detach, align = if (alignEnd) MasudAlign.End else MasudAlign.Start),
            physics,
            menuWidth,
        ).copy(buttonCornerRadius = cornerRadius).let { if (liquid) it.liquid(cover = false, dark, onSurface) else it }
    }
    val menuMotion = liquidMotion(liquid, motion)
    // 带富预览或回应条时走分离式预览舞台（卡片抬起、菜单贴着它展开）；否则菜单以水滴从卡片原位长出
    val stage = preview != null || accessory != null
    val engine = rememberMasudEngine(
        expanded = expanded,
        onExpandedChange = { expanded = it },
        items = items,
        onItemClick = onItemClick,
        style = style,
        motion = menuMotion,
        dismissDelayMillis = behavior.dismissDelayMillis,
        anchorSize = { anchor.rect.size },
        morph = !stage,
        // 0.3.0 长按菜单：卡片留在原位（随按压缩放），面板走留原位水滴托盘从卡片边长出
        keepAnchorInPlace = !stage,
        allowSubmenuPanel = true,
    )
    val scope = rememberCoroutineScope()
    val hold = remember { Animatable(1f) }
    val currentItems by rememberUpdatedState(items)
    val currentStage by rememberUpdatedState(stage)

    Box(
        modifier
            .onGloballyPositioned {
                anchor.update(Rect(it.positionInWindow() + view.windowOriginOnScreen(), it.size.toSize()))
                screenW = view.rootView.width.toFloat()
            }
            .graphicsLayer {
                // 菜单打开后卡片由浮层接手画（原地藏起来）；按住时慢慢缩小一点
                alpha = if (engine.overlayReady && engine.commitTick == null) 0f else 1f
                scaleX = hold.value
                scaleY = hold.value
            }
            .semantics {
                // 不可用或没有菜单项时不对外宣告长按动作
                if (enabled && items.isNotEmpty()) {
                    onLongClick(label = moreActions) {
                        if (enabled && currentItems.isNotEmpty()) engine.callbacks.open(true)
                        true
                    }
                }
            }
            .then(
                if (enabled && items.isNotEmpty()) {
                    Modifier.openOnSecondaryClick(
                        isExpanded = { engine.callbacks.isExpanded() },
                        onOpen = { engine.callbacks.open(true) },
                    ).pointerInput(items.size) {
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                            if (engine.callbacks.isExpanded()) return@awaitEachGesture
                            // Android 的 awaitFirstDown 不分左右键，右键已由 openOnSecondaryClick 处理，这里不再按住缩小
                            if (currentEvent.isSecondaryClickDown()) return@awaitEachGesture
                            val slop = viewConfiguration.touchSlop
                            var shrink: Job? = scope.launch {
                                hold.animateTo(HoldScale, tween(viewConfiguration.longPressTimeoutMillis.toInt()))
                            }
                            // 按满时长才算长按；中途松手或滑动都算放弃（交给内容自己的点击 / 外面的滚动）
                            val cancelled = withTimeoutOrNull(viewConfiguration.longPressTimeoutMillis) {
                                while (true) {
                                    val e = awaitPointerEvent(PointerEventPass.Initial)
                                    val c = e.changes.firstOrNull { it.id == down.id }
                                    val gone = c == null || !c.pressed || c.isConsumed
                                    if (gone || (c.position - down.position).getDistance() > slop) break
                                }
                            }
                            shrink?.cancel()
                            shrink = null
                            if (cancelled != null) {
                                scope.launch { hold.animateTo(1f, MasudMotions.responseSpring(0.3f, 0.7f)) }
                                return@awaitEachGesture
                            }
                            // 打开：浮层里的卡片从按住时缩小的大小接着弹回（不跳）
                            scope.launch {
                                engine.press.snapTo(hold.value)
                                // 预览舞台要等浮层首帧排好才接手，在那之前原位卡片保持按住时的缩小，不先弹回再被换掉
                                if (currentStage) snapshotFlow { engine.overlayReady || !expanded }.first { it }
                                hold.snapTo(1f)
                                engine.press.animateTo(1f, MasudMotionTokens.PressRelease)
                            }
                            engine.callbacks.open(true)
                            val origin = anchor.rect.topLeft
                            val controller = engine.controller
                            var moved = false
                            // 打开后这一下手势归菜单（和下拉菜单按住滑选同一套）：Initial 阶段就吃掉，内容收不到松手
                            while (true) {
                                val e = awaitPointerEvent(PointerEventPass.Initial)
                                val c = e.changes.firstOrNull { it.id == down.id } ?: break
                                for (ch in e.changes) ch.consume()
                                val p = origin + c.position
                                controller.touchOnScreen = p
                                if (!moved && (c.position - down.position).getDistance() > slop) {
                                    moved = true
                                    controller.autoScroll = true
                                }
                                if (moved) controller.track(p)
                                if (!c.pressed) break
                            }
                            val h = controller.hover
                            controller.autoScroll = false
                            controller.pointer = null
                            if (moved && h >= 0) engine.callbacks.select(h) else controller.hover = -1
                        }
                    }
                } else {
                    Modifier
                },
            ),
    ) { content() }

    anchor.tracking = expanded || engine.overlayVisible
    engine.Overlay(
        anchorOnScreen = { anchor.observed() },
        trigger = MasudTrigger.LongPress,
        items = items,
        selectedIndex = -1,
        motion = menuMotion,
        anchorShape = shape,
        anchorPadding = PaddingValues(0.dp),
        scrim = MasudDefaults.scrim(),
        matchAnchorWidth = false,
        allowSubmenuPanel = true,
        detach = stage,
        blurBackdrop = blurBackdrop,
        previewCornerRadius = previewCornerRadius,
        onPreviewClick = onPreviewClick,
        preview = preview,
        accessory = accessory?.let { a -> { a { expanded = false } } },
        contentPadding = PaddingValues(start = 6.dp, end = 6.dp, top = 4.dp, bottom = 10.dp),
    ) { content() }
}

/**
 * 不带预览参数的长按菜单，仅为已编译的旧代码保留。新代码使用带 `preview` 和 `blurBackdrop` 参数的重载，不传这些参数时效果相同。
 *
 * @param items 菜单项。
 * @param onItemClick 选中一项时调用，参数是它在 [items] 里的序号。
 * @param shape 内容浮起时的轮廓。
 * @param cornerRadius 菜单的圆角半径。
 * @param behavior 对齐方式和震动等设置。
 * @param physics 弹出和拖动时的变形程度。
 * @param motion 打开和关闭的动画。
 * @param menuWidth 菜单宽度。
 * @param accessory 显示在内容上方的附加控件。参数用来关闭菜单。
 * @param content 可以长按的内容。
 */
@Deprecated("Binary compatibility bridge", level = DeprecationLevel.HIDDEN)
@Composable
public fun MasudContextMenu(
    items: List<MasudItem>,
    onItemClick: (Int) -> Unit = {},
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shape: Shape = MasudTheme.shapes.extraLarge,
    cornerRadius: Dp = 28.dp,
    colors: MasudDropdownColors = MasudDropdownDefaults.dropdownColors(),
    behavior: MasudDropdownBehavior = MasudDropdownDefaults.behavior(),
    physics: MasudDropdownPhysics = MasudDropdownDefaults.physics(),
    motion: MasudMotion = MasudTheme.motionScheme.menu,
    menuWidth: Dp = MasudDropdownDefaults.MenuWidth,
    accessory: (@Composable (close: () -> Unit) -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    MasudContextMenu(
        items = items,
        onItemClick = onItemClick,
        modifier = modifier,
        enabled = enabled,
        shape = shape,
        cornerRadius = cornerRadius,
        colors = colors,
        behavior = behavior,
        physics = physics,
        motion = motion,
        menuWidth = menuWidth,
        blurBackdrop = true,
        previewCornerRadius = 24.dp,
        onPreviewClick = null,
        preview = null,
        accessory = accessory,
        content = content,
    )
}

/** 按住时内容缩到多少 */
private const val HoldScale = 0.95f
