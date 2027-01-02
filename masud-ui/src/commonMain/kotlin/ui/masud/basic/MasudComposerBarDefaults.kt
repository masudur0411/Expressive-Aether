// Copyright 2026, masud-ui contributors
// SPDX-License-Identifier: Apache-2.0

package ui.masud.basic

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import ui.masud.anim.MasudMotionTokens
import ui.masud.effect.elastic.masudPressDeform
import ui.masud.effect.glass.LocalMasudBackdrop
import ui.masud.effect.glass.MasudBackdrop
import ui.masud.effect.glass.MasudGlassSurface
import ui.masud.effect.glow.MasudGlowSpec
import ui.masud.effect.glow.masudPressGlow
import ui.masud.effect.glow.rememberMasudGlowState
import ui.masud.theme.LocalContentColor
import ui.masud.theme.MasudDefaults
import ui.masud.theme.MasudGlass
import ui.masud.theme.MasudIcon
import ui.masud.theme.MasudTheme

/**
 * [MasudComposerBar] 的颜色。
 *
 * @property platterContainer 输入框的底色，使用玻璃外观时无效。
 * @property buttonContainer 左侧按钮的底色，使用玻璃外观时无效。
 * @property buttonContent 左侧按钮图标的颜色。
 * @property text 输入文字的颜色。
 * @property placeholder 提示文字的颜色。
 * @property cursor 光标的颜色。
 * @property sendContainer 可以发送时，发送按钮的底色。
 * @property sendContent 可以发送时，发送按钮图标的颜色。
 * @property disabledSendContainer 不能发送时，发送按钮的底色。
 * @property disabledSendContent 不能发送时，发送按钮图标的颜色。
 * @property bannerContainer 引用回复区域的底色。
 * @property divider 输入框内分隔线的颜色。
 * @property glow 按下时亮光的颜色。
 */
@Immutable
public data class MasudComposerBarColors(
    /** 输入框的底色。 */
    public val platterContainer: Color,
    /** 两侧按钮的底色。 */
    public val buttonContainer: Color,
    /** 两侧按钮图标的颜色。 */
    public val buttonContent: Color,
    /** 输入文字的颜色。 */
    public val text: Color,
    /** 提示文字的颜色。 */
    public val placeholder: Color,
    /** 光标的颜色。 */
    public val cursor: Color,
    /** 发送按钮的底色。 */
    public val sendContainer: Color,
    /** 发送图标的颜色。 */
    public val sendContent: Color,
    /** 不能发送时按钮的底色。 */
    public val disabledSendContainer: Color,
    /** 不能发送时图标的颜色。 */
    public val disabledSendContent: Color,
    /** 引用条的底色。 */
    public val bannerContainer: Color,
    /** 引用条与输入框之间分隔线的颜色。 */
    public val divider: Color,
    /** 按下时高光的颜色。 */
    public val glow: Color,
)

/** [MasudComposerBar] 的默认几何尺寸与主题配色令牌。 */
public object MasudComposerBarDefaults {
    /** 左右两侧圆形按钮的直径。 */
    public val ButtonSize: Dp = 38.dp

    /** 中心输入容器单行最小高度 */
    public val PlatterMinHeight: Dp = 42.dp

    /** 输入框的圆角半径。单行时为胶囊形，多行时为圆角矩形。 */
    public val PlatterCornerRadius: Dp = 21.dp

    /** 输入胶囊内嵌引用横幅的同心内缩距离 */
    public val BannerInset: Dp = 6.dp

    /** 输入坞整体左右留白 */
    public val HorizontalPadding: Dp = 12.dp

    /** 输入坞整体上下留白 */
    public val VerticalPadding: Dp = 8.dp

    /** 左侧按钮、输入胶囊与右侧动作按钮之间的水平间距 */
    public val ItemSpacing: Dp = 8.dp

    /** 创建输入栏的配色。没有传入的颜色取自当前主题。 */
    @Composable
    public fun colors(
        platterContainer: Color = MasudButtonDefaults.barColors().container,
        buttonContainer: Color = MasudButtonDefaults.barColors().container,
        buttonContent: Color = MasudTheme.colorScheme.onSurface,
        text: Color = MasudTheme.colorScheme.onSurface,
        placeholder: Color = MasudTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
        cursor: Color = MasudTheme.colorScheme.primary,
        sendContainer: Color = MasudTheme.colorScheme.primary,
        sendContent: Color = MasudTheme.colorScheme.onPrimary,
        disabledSendContainer: Color = MasudDefaults.fill(),
        disabledSendContent: Color = MasudTheme.colorScheme.onSurfaceVariant,
        bannerContainer: Color = MasudDefaults.fill().copy(alpha = if (MasudTheme.colorScheme.isDark) 0.22f else 0.10f),
        divider: Color = MasudTheme.colorScheme.outlineVariant.copy(alpha = 0.55f),
        glow: Color = Color.White.copy(alpha = if (MasudTheme.colorScheme.isDark) 0.18f else 0.28f),
    ): MasudComposerBarColors = remember(
        platterContainer,
        buttonContainer,
        buttonContent,
        text,
        placeholder,
        cursor,
        sendContainer,
        sendContent,
        disabledSendContainer,
        disabledSendContent,
        bannerContainer,
        divider,
        glow,
    ) {
        MasudComposerBarColors(
            platterContainer = platterContainer,
            buttonContainer = buttonContainer,
            buttonContent = buttonContent,
            text = text,
            placeholder = placeholder,
            cursor = cursor,
            sendContainer = sendContainer,
            sendContent = sendContent,
            disabledSendContainer = disabledSendContainer,
            disabledSendContent = disabledSendContent,
            bannerContainer = bannerContainer,
            divider = divider,
            glow = glow,
        )
    }
}

/**
 * 与 [MasudComposerBar] 默认按钮外观一致的圆形图标按钮，用于自定义 `leadingButton` 或 `secondaryAction`。
 *
 * @param onClick 点击时调用。
 * @param size 按钮直径。
 * @param backdrop 玻璃外观使用的背景内容，通常由外层页面自动提供。
 * @param content 图标，需要自己设置 `contentDescription`。
 */
@Suppress("ktlint:compose:content-slot-reused")
@Composable
public fun MasudComposerIconButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    size: Dp = MasudComposerBarDefaults.ButtonSize,
    backdrop: MasudBackdrop? = LocalMasudBackdrop.current,
    colors: MasudComposerBarColors = MasudComposerBarDefaults.colors(),
    content: @Composable () -> Unit,
) {
    val materials = MasudTheme.materials
    val glass = materials.controlGlass ?: materials.bar
    val interaction = remember { MutableInteractionSource() }
    val useGlass = glass != null && backdrop != null

    if (useGlass) {
        MasudGlassSurface(
            modifier = modifier
                .size(size)
                .then(if (enabled) Modifier.masudPressDeform() else Modifier)
                .semantics { role = Role.Button }
                .clickable(interaction, indication = null, enabled = enabled, onClick = onClick),
            material = glass,
            backdrop = backdrop,
            cornerRadius = null,
            interactionSource = interaction,
        ) {
            content()
        }
    } else {
        val glow = rememberMasudGlowState(remember(colors.glow) { MasudGlowSpec(colors.glow) })
        Box(
            modifier
                .size(size)
                .then(if (enabled) Modifier.masudPressDeform() else Modifier)
                .clip(CircleShape)
                .background(colors.buttonContainer, CircleShape)
                .then(if (enabled) Modifier.masudPressGlow(glow, CircleShape) else Modifier)
                .semantics { role = Role.Button }
                .clickable(interaction, indication = null, enabled = enabled, onClick = onClick),
            contentAlignment = Alignment.Center,
        ) {
            CompositionLocalProvider(LocalContentColor provides colors.buttonContent, content = content)
        }
    }
}

@Suppress("ktlint:compose:content-slot-reused") // 玻璃表面与纯色表面按材质配置二选一渲染，同一实例不会并存两份插槽
@Composable
internal fun ComposerPlatterSurface(
    glass: MasudGlass?,
    backdrop: MasudBackdrop?,
    colors: MasudComposerBarColors,
    shape: Shape,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.(useGlass: Boolean) -> Unit,
) {
    val useGlass = glass != null && backdrop != null
    if (useGlass) {
        MasudGlassSurface(
            modifier = modifier,
            material = glass,
            backdrop = backdrop,
            cornerRadius = MasudComposerBarDefaults.PlatterCornerRadius,
            contentAlignment = Alignment.CenterStart,
        ) { content(true) }
    } else {
        Box(
            modifier.background(colors.platterContainer, shape),
            contentAlignment = Alignment.CenterStart,
        ) { content(false) }
    }
}

@Composable
internal fun ComposerExpandButton(
    expanded: Boolean,
    enabled: Boolean,
    glass: MasudGlass?,
    backdrop: MasudBackdrop?,
    colors: MasudComposerBarColors,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val rotationState = animateFloatAsState(
        targetValue = if (expanded) 45f else 0f,
        animationSpec = MasudMotionTokens.Control,
        label = "composerExpandRotation",
    )
    val interaction = remember { MutableInteractionSource() }
    val useGlass = glass != null && backdrop != null
    val description = if (expanded) "收起附件面板" else "展开附件面板"

    if (useGlass) {
        MasudGlassSurface(
            modifier = modifier
                .size(MasudComposerBarDefaults.ButtonSize)
                .then(if (enabled) Modifier.masudPressDeform() else Modifier)
                .semantics {
                    role = Role.Button
                    contentDescription = description
                }
                .clickable(interaction, indication = null, enabled = enabled, onClick = onClick),
            material = glass,
            backdrop = backdrop,
            cornerRadius = null,
            interactionSource = interaction,
        ) {
            ComposerPlusGlyph(tint = LocalContentColor.current, rotation = { rotationState.value })
        }
    } else {
        val glow = rememberMasudGlowState(remember(colors.glow) { MasudGlowSpec(colors.glow) })
        Box(
            modifier
                .size(MasudComposerBarDefaults.ButtonSize)
                .then(if (enabled) Modifier.masudPressDeform() else Modifier)
                .clip(CircleShape)
                .background(colors.buttonContainer, CircleShape)
                .then(if (enabled) Modifier.masudPressGlow(glow, CircleShape) else Modifier)
                .semantics {
                    role = Role.Button
                    contentDescription = description
                }
                .clickable(interaction, indication = null, enabled = enabled, onClick = onClick),
            contentAlignment = Alignment.Center,
        ) {
            ComposerPlusGlyph(tint = colors.buttonContent, rotation = { rotationState.value })
        }
    }
}

@Composable
internal fun ComposerSendButton(
    active: Boolean,
    enabled: Boolean,
    container: Color,
    content: Color,
    glowColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val glow = rememberMasudGlowState(remember(glowColor) { MasudGlowSpec(glowColor) })
    Box(
        modifier
            .size(MasudComposerBarDefaults.ButtonSize)
            .then(if (enabled && active) Modifier.masudPressDeform() else Modifier)
            .clip(CircleShape)
            .background(container, CircleShape)
            .then(if (enabled && active) Modifier.masudPressGlow(glow, CircleShape) else Modifier)
            .semantics {
                role = Role.Button
                contentDescription = "发送"
            }
            .clickable(remember { MutableInteractionSource() }, indication = null, enabled = enabled && active, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        ComposerUpArrowGlyph(tint = content)
    }
}

@Composable
private fun ComposerPlusGlyph(tint: Color, rotation: () -> Float) {
    val tintState = rememberUpdatedState(tint)
    Spacer(
        Modifier
            .size(16.dp)
            .graphicsLayer { rotationZ = rotation() }
            .drawWithCache {
                val stroke = 1.85.dp.toPx()
                val cx = size.width / 2f
                val cy = size.height / 2f
                val arm = size.minDimension * (7f / 24f)
                onDrawBehind {
                    val c = tintState.value
                    drawLine(c, Offset(cx - arm, cy), Offset(cx + arm, cy), stroke, StrokeCap.Round)
                    drawLine(c, Offset(cx, cy - arm), Offset(cx, cy + arm), stroke, StrokeCap.Round)
                }
            },
    )
}

@Composable
private fun ComposerUpArrowGlyph(tint: Color) {
    MasudIcon("arrow-up", Modifier.size(18.dp), tint = tint) { slot ->
        val tintState = rememberUpdatedState(tint)
        Spacer(
            slot.drawWithCache {
                val strokeWidth = 2.dp.toPx()
                val cx = size.width / 2f
                val topY = size.height * (5f / 24f)
                val botY = size.height * (19f / 24f)
                val wingX = size.width * (7f / 24f)
                val wingY = size.height * 0.5f
                val head = Path().apply {
                    moveTo(cx - wingX, wingY)
                    lineTo(cx, topY)
                    lineTo(cx + wingX, wingY)
                }
                val stroke = Stroke(strokeWidth, cap = StrokeCap.Round, join = StrokeJoin.Round)
                onDrawBehind {
                    val c = tintState.value
                    drawLine(c, Offset(cx, botY), Offset(cx, topY + strokeWidth * 0.2f), strokeWidth, StrokeCap.Round)
                    drawPath(head, c, style = stroke)
                }
            },
        )
    }
}
