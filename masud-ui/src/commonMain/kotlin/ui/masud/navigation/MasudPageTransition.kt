// Copyright 2026, masud-ui contributors
// SPDX-License-Identifier: Apache-2.0

package ui.masud.navigation

import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.RenderEffect
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import kotlin.math.ln
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt
import ui.masud.anim.MasudMotionTokens
import ui.masud.anim.MasudSprings
import ui.masud.theme.MasudGraphics
import ui.masud.utils.lerp
import ui.masud.utils.needsGlBlur
import ui.masud.utils.smoothstep
import ui.masud.utils.supportsBlur

/**
 * 页面打开和返回的动画。在 [MasudNavHost] 里设置默认值，或在 [MasudNavigator.push] 时单独指定。
 * 默认使用 [IosPush]，返回时按相反方向播放。
 */
public enum class MasudPageTransition {
    /** 旧页面向下移动并消失，新页面从上方落下，移动距离很短，适合桌面端。 */
    DesktopVertical,

    /** 新页面从侧面推入，旧页面略微后退并变暗，适合逐级打开的页面。默认使用这一种。 */
    IosPush,

    /** 新页面像卡片一样从底部升起，顶部露出旧页面，适合可以随时关闭的临时任务。 */
    IosModal,

    /** 新页面从底部升起并盖住整个屏幕，适合需要专心完成的任务。 */
    IosCover,

    /** 从卡片展开成页面，需要搭配 [masudNavSource]。没有指定卡片时，新页面放大出现。 */
    IosZoom,

    /** 新页面从侧面推入，旧页面缩小成卡片退到后面，层次比 [IosPush] 更明显。 */
    MasudDepthPush,

    /** 从卡片轻快地展开成页面，搭配 [masudNavSource] 使用。没有指定卡片时，新页面从下方抬起。 */
    MasudCardLift,

    /** 新页面从底部推入，旧页面同时上移。可以向下拖动返回。 */
    MasudBottomPush,

    /** 旧页面变模糊，新页面逐渐变清晰，适合没有上下级关系的页面。设备不支持模糊时改为淡入淡出。 */
    MasudBlurFade,

    /** 两个页面沿水平方向短距离移动并淡入淡出，适合有前后顺序的步骤。 */
    MaterialSharedAxisX,

    /** 两个页面沿竖直方向短距离移动并淡入淡出。 */
    MaterialSharedAxisY,

    /** 新页面放大出现，旧页面放大消失，适合进入下一级内容。 */
    MaterialSharedAxisZ,

    /** 旧页面先消失，新页面再出现，适合关系不大的页面，例如切换标签。 */
    MaterialFadeThrough,

    /** 从卡片平稳地展开成页面，没有回弹，搭配 [masudNavSource] 使用。没有指定卡片时，从屏幕中间展开。 */
    MaterialContainerTransform,

    /** 新页面略微放大并淡入，旧页面保持不动。 */
    MaterialFade,
    ;

    /** 库里提供的页面动画。 */
    public companion object {
        /**
         * 当前运行平台的默认无源页面转场：Android 与 Desktop 均为 [IosPush]（桌面端默认不附加回退圆角）。
         */
        public val PlatformDefault: MasudPageTransition
            get() = platformDefaultPageTransition()
    }
}

/** 该转场在提供 `from = sourceKey` 时是否启用 `masudNavSource` 连续容器变形管线。 */
internal val MasudPageTransition.supportsSourceMorph: Boolean
    get() = this == MasudPageTransition.IosZoom ||
        this == MasudPageTransition.MaterialContainerTransform ||
        this == MasudPageTransition.MasudCardLift

/** 该转场是否启用共享顶栏控件原位分裂/汇合变形（适用于全幅整页切换的 [IosPush] 与 [DesktopVertical]；底部升起模态不接管父页顶栏）。 */
internal val MasudPageTransition.usesSharedTopBar: Boolean
    get() = this == MasudPageTransition.IosPush || this == MasudPageTransition.DesktopVertical

/** 该转场在完全打开静止（`progress == 1f`）后是否完全遮挡底层页面（[MasudPageTransition.IosModal] 顶部留出堆叠边，不隐藏底层）。 */
internal val MasudPageTransition.hidesUnderlyingAtRest: Boolean
    get() = this != MasudPageTransition.IosModal

/** 该转场在转场进行中是否需要在底层页面上方绘制独立压暗遮罩层。 */
internal val MasudPageTransition.usesUnderScrimOverlay: Boolean
    get() = when (this) {
        MasudPageTransition.IosPush,
        MasudPageTransition.IosModal,
        MasudPageTransition.IosCover,
        MasudPageTransition.MasudDepthPush,
        MasudPageTransition.MasudCardLift,
        MasudPageTransition.MasudBottomPush,
        -> true

        MasudPageTransition.DesktopVertical,
        MasudPageTransition.IosZoom,
        MasudPageTransition.MasudBlurFade,
        MasudPageTransition.MaterialSharedAxisX,
        MasudPageTransition.MaterialSharedAxisY,
        MasudPageTransition.MaterialSharedAxisZ,
        MasudPageTransition.MaterialFadeThrough,
        MasudPageTransition.MaterialContainerTransform,
        MasudPageTransition.MaterialFade,
        -> false
    }

/** 该转场在无源模式下是否将底层页面向纵深缩小退让（宿主需在缩退卡片四周铺设柔和纵深衬底，避免亮色闪纯黑或暗色闪亮边）。 */
internal val MasudPageTransition.recessesUnderlyingInDepth: Boolean
    get() = this == MasudPageTransition.IosModal ||
        this == MasudPageTransition.MasudDepthPush ||
        this == MasudPageTransition.MasudCardLift ||
        this == MasudPageTransition.MasudBottomPush

/** 该转场是否支持在页面未消费的纵向向下拖动中直接跟手收起（用于自底部升起的模态、全屏覆盖与底部上推页）。 */
internal val MasudPageTransition.supportsDownwardSwipeDismiss: Boolean
    get() = this == MasudPageTransition.IosModal ||
        this == MasudPageTransition.IosCover ||
        this == MasudPageTransition.MasudBottomPush

internal fun MasudPageTransition.enterSpring(spec: MasudNavSpec): AnimationSpec<Float> = when (this) {
    MasudPageTransition.IosPush,
    MasudPageTransition.DesktopVertical,
    MasudPageTransition.MasudDepthPush,
    MasudPageTransition.MasudBottomPush,
    MasudPageTransition.MasudBlurFade,
    -> spec.push

    MasudPageTransition.MasudCardLift -> MasudMotionTokens.Present

    MasudPageTransition.IosModal -> DesktopModalEnterSpring

    MasudPageTransition.IosCover -> CoverSpring

    MasudPageTransition.IosZoom -> ZoomNoSourceSpring

    MasudPageTransition.MaterialSharedAxisX,
    MasudPageTransition.MaterialSharedAxisY,
    MasudPageTransition.MaterialSharedAxisZ,
    MasudPageTransition.MaterialFadeThrough,
    -> MaterialSharedAxisSpring

    MasudPageTransition.MaterialContainerTransform -> MaterialContainerSpring

    MasudPageTransition.MaterialFade -> MaterialFadeEnterSpec
}

internal fun MasudPageTransition.exitSpring(spec: MasudNavSpec): AnimationSpec<Float> = when (this) {
    MasudPageTransition.IosPush,
    MasudPageTransition.DesktopVertical,
    MasudPageTransition.MasudDepthPush,
    MasudPageTransition.MasudCardLift,
    MasudPageTransition.MasudBottomPush,
    MasudPageTransition.MasudBlurFade,
    -> spec.push

    MasudPageTransition.IosModal -> DesktopModalExitSpring

    MasudPageTransition.IosCover -> CoverSpring

    MasudPageTransition.IosZoom -> ZoomNoSourceSpring

    MasudPageTransition.MaterialSharedAxisX,
    MasudPageTransition.MaterialSharedAxisY,
    MasudPageTransition.MaterialSharedAxisZ,
    MasudPageTransition.MaterialFadeThrough,
    -> MaterialSharedAxisSpring

    MasudPageTransition.MaterialContainerTransform -> MaterialContainerSpring

    MasudPageTransition.MaterialFade -> MaterialFadeExitSpec
}

/** `MaterialContainerTransform` 带 `masudNavSource` 时统一使用的无回弹临界阻尼容器弹簧（约 450–480ms）。 */
internal val MaterialContainerMorphSpring: AnimationSpec<Float> =
    MasudSprings.smooth(480, visibilityThreshold = 0.0002f)

private val DesktopModalEnterSpring: AnimationSpec<Float> =
    MasudSprings.smooth(420, visibilityThreshold = 0.0005f)
private val DesktopModalExitSpring: AnimationSpec<Float> =
    MasudSprings.smooth(360, visibilityThreshold = 0.0005f)
private val CoverSpring: AnimationSpec<Float> =
    MasudSprings.smooth(400, visibilityThreshold = 0.0005f)
private val ZoomNoSourceSpring: AnimationSpec<Float> =
    MasudSprings.smooth(400, visibilityThreshold = 0.0005f)
private val MaterialSharedAxisSpring: AnimationSpec<Float> =
    MasudSprings.smooth(460, visibilityThreshold = 0.0005f)
private val MaterialContainerSpring: AnimationSpec<Float> =
    MasudSprings.smooth(480, visibilityThreshold = 0.0005f)
private val MaterialFadeEnterSpec: AnimationSpec<Float> =
    tween(durationMillis = 200, easing = LinearEasing)
private val MaterialFadeExitSpec: AnimationSpec<Float> =
    tween(durationMillis = 80, easing = LinearEasing)

internal val ModalTopRestGap = 24.dp
internal val ModalTopCornerRadius = 22.dp
internal val MaterialSharedAxisDistance = 36.dp
internal val MaterialContainerFallbackCorner = 28.dp
internal val MasudCardLiftCorner = 28.dp
internal val MasudCardLiftOffset = 56.dp
internal val MasudPushMovingCorner = 26.dp
internal val DesktopVerticalShift = 24.dp
internal const val MasudDepthUnderShift = 0.12f
internal const val MasudBottomUnderShift = 0.22f

/**
 * 零分配页面图层变换缓冲：由被覆盖底层页、前景活动页、G2 圆角遮罩与独立压暗层共用同一套几何计算，消除多处重复公式。
 */
internal class NavSlideTransformBuf {
    var tx: Float = 0f
    var ty: Float = 0f
    var scale: Float = 1f
    var origin: TransformOrigin = TransformOrigin.Center
    var alpha: Float = 1f
    var contentAlpha: Float = 1f
    var contentScale: Float = 1f
    var blurPx: Float = 0f
    var clipRect: Rect = Rect.Zero
    var hasCustomClipRect: Boolean = false
    var tl: Float = 0f
    var tr: Float = 0f
    var br: Float = 0f
    var bl: Float = 0f

    fun reset(fullSize: Size) {
        tx = 0f
        ty = 0f
        scale = 1f
        origin = TransformOrigin.Center
        alpha = 1f
        contentAlpha = 1f
        contentScale = 1f
        blurPx = 0f
        clipRect = Rect(Offset.Zero, fullSize)
        hasCustomClipRect = false
        tl = 0f
        tr = 0f
        br = 0f
        bl = 0f
    }

    val hasRoundedCorners: Boolean
        get() = maxOf(tl, tr, br, bl) > 0.5f

    fun setUniformCorners(radius: Float) {
        tl = radius
        tr = radius
        br = radius
        bl = radius
    }

    fun setCorners(topLeft: Float, topRight: Float, bottomRight: Float, bottomLeft: Float) {
        tl = topLeft
        tr = topRight
        br = bottomRight
        bl = bottomLeft
    }
}

/** 计算被上层无源页面 [aboveTr] 覆盖时（覆盖进度 [rawCover] ∈ 0..1），底层页面的几何变换、透明度、模糊与圆角。 */
internal fun computeUnderSlideTransform(
    aboveTr: MasudPageTransition,
    rawCover: Float,
    aboveReverse: Boolean = false,
    size: Size,
    isRtl: Boolean,
    density: Density,
    out: NavSlideTransformBuf,
) {
    out.reset(size)
    val cover = rawCover.coerceIn(0f, 1f)
    if (cover <= 0f) return
    val dir = if (isRtl) 1f else -1f

    when (aboveTr) {
        MasudPageTransition.DesktopVertical -> {
            // 桌面纵向共享轴：外层保持 0,0 直角整窗与 1.0x 尺寸，旧页在前 ~35% 先行淡出（正文微移由内层承接，顶栏保持原位静止）
            out.alpha = underSequentialAlpha(cover, aboveReverse)
        }

        MasudPageTransition.IosPush -> {
            out.tx = -SlideUnderShift * size.width * cover
        }

        MasudPageTransition.IosModal -> {
            out.scale = lerp(1f, 0.94f, cover)
            out.origin = TransformOrigin(0.5f, 0f)
            out.ty = with(density) { 10.dp.toPx() } * cover
            out.setUniformCorners(with(density) { 16.dp.toPx() } * cover)
        }

        MasudPageTransition.IosCover,
        MasudPageTransition.MaterialContainerTransform,
        MasudPageTransition.MaterialFade,
        -> Unit

        MasudPageTransition.IosZoom -> {
            out.scale = lerp(1f, 1.06f, underSequentialShift(cover, aboveReverse))
            out.alpha = underSequentialAlpha(cover, aboveReverse)
        }

        MasudPageTransition.MasudDepthPush -> {
            out.tx = dir * MasudDepthUnderShift * size.width * cover
            out.scale = lerp(1f, 0.93f, cover)
            out.setUniformCorners(with(density) { 22.dp.toPx() } * smoothstep(0f, 0.35f, cover))
        }

        MasudPageTransition.MasudCardLift -> {
            out.scale = lerp(1f, 0.95f, cover)
            out.ty = with(density) { 8.dp.toPx() } * cover
            out.setUniformCorners(with(density) { 18.dp.toPx() } * smoothstep(0f, 0.35f, cover))
        }

        MasudPageTransition.MasudBottomPush -> {
            out.ty = -MasudBottomUnderShift * size.height * cover
            out.scale = lerp(1f, 0.96f, cover)
            out.setUniformCorners(with(density) { 18.dp.toPx() } * smoothstep(0f, 0.35f, cover))
        }

        MasudPageTransition.MasudBlurFade -> {
            // 底层全程保持 1.0x 满幅不透明托底并做边缘钳位光学散焦模糊，杜绝缩放露边与闪灰闪黑
            out.blurPx = with(density) { 14.dp.toPx() } * smoothstep(0f, 0.78f, cover)
        }

        MasudPageTransition.MaterialSharedAxisX -> {
            val dist = with(density) { MaterialSharedAxisDistance.toPx() }
            out.tx = dir * dist * smoothstep(0f, 0.56f, cover)
            // 在恒定页面背景画布上旧页前段先行退让淡出，避免两页清晰文字在中段重叠产生重影
            out.alpha = 1f - smoothstep(0.05f, 0.48f, cover)
        }

        MasudPageTransition.MaterialSharedAxisY -> {
            val dist = with(density) { MaterialSharedAxisDistance.toPx() }
            out.ty = -dist * smoothstep(0f, 0.56f, cover)
            out.alpha = 1f - smoothstep(0.05f, 0.48f, cover)
        }

        MasudPageTransition.MaterialSharedAxisZ -> {
            out.scale = lerp(1f, 1.08f, smoothstep(0f, 0.56f, cover))
            out.alpha = 1f - smoothstep(0.05f, 0.48f, cover)
        }

        MasudPageTransition.MaterialFadeThrough -> {
            // 先出后入：前段在恒定主题分组背景画布上先行微敛淡出净空，与后段上层舒展淡入平滑交接
            out.scale = lerp(1f, 0.96f, smoothstep(0.04f, 0.48f, cover))
            out.alpha = 1f - smoothstep(0.04f, 0.48f, cover)
        }
    }
}

/** 计算前景无源页面自身按预设 [selfTr] 在进度 [rawProgress]（允许微回弹如 1.01f）下的几何变换、透明度、模糊与圆角。 */
internal fun computeOverSlideTransform(
    selfTr: MasudPageTransition,
    rawProgress: Float,
    selfReverse: Boolean = false,
    size: Size,
    activeCorners: MasudScreenCorners,
    fallbackCornerPx: Float,
    isRtl: Boolean,
    density: Density,
    out: NavSlideTransformBuf,
) {
    out.reset(size)
    val p = rawProgress.coerceIn(0f, 1f)
    val dir = if (isRtl) -1f else 1f
    val c = activeCorners

    fun lerpToScreenCorners(startRadius: Float, frac: Float) {
        if (frac >= 0.999f) {
            out.setCorners(c.topLeft, c.topRight, c.bottomRight, c.bottomLeft)
        } else {
            out.setCorners(
                lerp(startRadius, c.topLeft, frac),
                lerp(startRadius, c.topRight, frac),
                lerp(startRadius, c.bottomRight, frac),
                lerp(startRadius, c.bottomLeft, frac),
            )
        }
    }

    when (selfTr) {
        MasudPageTransition.DesktopVertical -> {
            out.alpha = topSequentialAlpha(p, selfReverse)
            if (c != MasudScreenCorners.None) {
                out.setCorners(c.topLeft, c.topRight, c.bottomRight, c.bottomLeft)
            }
        }

        MasudPageTransition.IosPush -> {
            out.tx = size.width * (1f - p)
            fun resolve(raw: Float): Float = if (raw > 0.5f) raw else fallbackCornerPx
            if (p < 0.999f) {
                out.setCorners(resolve(c.topLeft), resolve(c.topRight), resolve(c.bottomRight), resolve(c.bottomLeft))
            } else if (c != MasudScreenCorners.None) {
                out.setCorners(c.topLeft, c.topRight, c.bottomRight, c.bottomLeft)
            }
        }

        MasudPageTransition.IosModal -> {
            val topGap = min(with(density) { ModalTopRestGap.toPx() }, size.height * 0.08f)
            out.ty = lerp(size.height, topGap, p)
            val topR = with(density) { ModalTopCornerRadius.toPx() }
            out.setCorners(topR, topR, c.bottomRight, c.bottomLeft)
        }

        MasudPageTransition.IosCover -> {
            out.ty = size.height * (1f - p)
            if (c != MasudScreenCorners.None) {
                out.setCorners(c.topLeft, c.topRight, c.bottomRight, c.bottomLeft)
            }
        }

        MasudPageTransition.IosZoom -> {
            val rem = topSequentialShift(p, selfReverse)
            out.scale = lerp(1f, 0.90f, rem)
            out.alpha = topSequentialAlpha(p, selfReverse)
            val r0 = with(density) { 20.dp.toPx() }
            out.setCorners(
                lerp(c.topLeft, r0, rem),
                lerp(c.topRight, r0, rem),
                lerp(c.bottomRight, r0, rem),
                lerp(c.bottomLeft, r0, rem),
            )
        }

        MasudPageTransition.MasudDepthPush -> {
            out.tx = dir * size.width * (1f - p)
            val r0 = with(density) { MasudPushMovingCorner.toPx() }
            lerpToScreenCorners(r0, smoothstep(0.72f, 1f, p))
        }

        MasudPageTransition.MasudCardLift -> {
            out.scale = lerp(0.92f, 1f, p)
            out.ty = with(density) { MasudCardLiftOffset.toPx() } * (1f - p)
            out.alpha = smoothstep(0f, 0.12f, p)
            lerpToScreenCorners(with(density) { MasudCardLiftCorner.toPx() }, smoothstep(0.45f, 1f, p))
        }

        MasudPageTransition.MasudBottomPush -> {
            out.ty = size.height * (1f - p)
            val topR0 = with(density) { MasudPushMovingCorner.toPx() }
            val settle = smoothstep(0.76f, 1f, p)
            out.setCorners(
                lerp(topR0, c.topLeft, settle),
                lerp(topR0, c.topRight, settle),
                c.bottomRight,
                c.bottomLeft,
            )
        }

        MasudPageTransition.MasudBlurFade -> {
            out.scale = lerp(1.025f, 1f, p)
            out.alpha = smoothstep(0.06f, 0.88f, p)
            out.blurPx = if (p >= 0.995f) 0f else with(density) { 12.dp.toPx() } * (1f - smoothstep(0.14f, 0.92f, p))
            if (c != MasudScreenCorners.None) {
                out.setCorners(c.topLeft, c.topRight, c.bottomRight, c.bottomLeft)
            }
        }

        MasudPageTransition.MaterialSharedAxisX -> {
            val dist = with(density) { MaterialSharedAxisDistance.toPx() }
            out.tx = dir * dist * (1f - smoothstep(0.32f, 1f, p))
            out.alpha = smoothstep(0.38f, 0.95f, p)
        }

        MasudPageTransition.MaterialSharedAxisY -> {
            val dist = with(density) { MaterialSharedAxisDistance.toPx() }
            out.ty = dist * (1f - smoothstep(0.32f, 1f, p))
            out.alpha = smoothstep(0.38f, 0.95f, p)
        }

        MasudPageTransition.MaterialSharedAxisZ -> {
            out.scale = lerp(0.90f, 1f, smoothstep(0.32f, 1f, p))
            out.alpha = smoothstep(0.38f, 0.95f, p)
        }

        MasudPageTransition.MaterialFadeThrough -> {
            out.scale = lerp(0.92f, 1f, smoothstep(0.38f, 1f, p))
            out.alpha = smoothstep(0.40f, 0.96f, p)
        }

        MasudPageTransition.MaterialContainerTransform -> {
            out.scale = lerp(0.86f, 1f, p)
            out.ty = with(density) { 24.dp.toPx() } * (1f - p)
            out.alpha = smoothstep(0f, 0.14f, p)
            lerpToScreenCorners(with(density) { MaterialContainerFallbackCorner.toPx() }, smoothstep(0.30f, 1f, p))
        }

        MasudPageTransition.MaterialFade -> {
            // M3 Fade：顶层全幅实色背景先快速不透明遮蔽旧页，内容随后自 0.80x 放大并在前约 150ms（p <= 0.75）线性到 1，彻底消除两页文字重影
            out.alpha = (p / 0.34f).coerceIn(0f, 1f)
            out.contentAlpha = ((p - 0.32f) / 0.43f).coerceIn(0f, 1f)
            val scalePhase = ((p - 0.24f) / 0.76f).coerceIn(0f, 1f)
            val easedScale = 1f - (1f - scalePhase) * (1f - scalePhase)
            out.contentScale = lerp(0.80f, 1f, easedScale)
        }
    }
}

private const val ClampBlurStepRatio = 1.4f
private val LnClampBlurStep = ln(ClampBlurStepRatio)
private const val MaxClampBlurLevel = 11
private val PageClampBlurCache = arrayOfNulls<RenderEffect>(MaxClampBlurLevel + 1)

/** 页面级边缘钳位（[TileMode.Clamp]）分档模糊缓存：防止全屏模糊在窗口四边产生半透明黑框，且同档零重复分配。 */
internal fun masudPageClampBlur(blurPx: Float): RenderEffect? {
    if (blurPx <= 0.6f || needsGlBlur || !MasudGraphics.blur || !supportsBlur) return null
    val scaled = blurPx * MasudGraphics.blurScale
    if (!scaled.isFinite() || scaled < 0.75f) return null
    val level = (ln(scaled) / LnClampBlurStep).roundToInt().coerceIn(0, MaxClampBlurLevel)
    return PageClampBlurCache[level] ?: run {
        val radius = ClampBlurStepRatio.pow(level)
        BlurEffect(radius, radius, TileMode.Clamp).also { PageClampBlurCache[level] = it }
    }
}
