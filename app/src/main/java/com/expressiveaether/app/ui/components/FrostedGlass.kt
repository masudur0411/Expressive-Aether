package com.expressiveaether.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.hazeEffect
import dev.chrisbanes.haze.materials.ExperimentalHazeMaterialsApi
import dev.chrisbanes.haze.materials.HazeMaterials

/**
 * タイル・カード・フローティングボタンのフロスト不透明度 (0.40f 〜 0.95f)
 */
val LocalFrostedGlassOpacity = compositionLocalOf { 0.72f }

/**
 * Expressive Aether (lag fix): true while the main weather list is scrolling.
 * Heavy full-screen work (Haze blur, background animation clocks, Lottie)
 * pauses while this is true and resumes the moment scrolling stops.
 */
val LocalScrollInProgress = compositionLocalOf { false }

/**
 * フロストすりガラスの透過配色を取得。
 * テーマカラー（primary / surfaceTint）を美しくブレンドし、
 * フロストぼかしが有効な状態でも選択中のテーマカラーが鮮やかに反映されるようにする。
 */
@Composable
fun getFrostedCardColor(
    isFrosted: Boolean,
    isDark: Boolean,
    colorScheme: ColorScheme,
    frostedAlpha: Float? = null
): Color {
    val themeColor = colorScheme.primary
    val surfaceColor = if (isDark) colorScheme.surfaceContainerHigh else colorScheme.surfaceContainer
    return if (isFrosted) {
        val baseOpacity = LocalFrostedGlassOpacity.current.coerceIn(0.40f, 0.95f)
        val resolvedAlpha = (frostedAlpha ?: if (isDark) (baseOpacity - 0.04f) else baseOpacity).coerceIn(0.36f, 0.96f)
        // テーマカラーをブレンドした上質なすりガラス半透明（視認性と透過感のバランスを維持）
        val tintFactor = if (isDark) 0.14f else 0.10f
        val r = surfaceColor.red * (1f - tintFactor) + themeColor.red * tintFactor
        val g = surfaceColor.green * (1f - tintFactor) + themeColor.green * tintFactor
        val b = surfaceColor.blue * (1f - tintFactor) + themeColor.blue * tintFactor
        Color(r, g, b, resolvedAlpha)
    } else {
        val tintFactor = if (isDark) 0.08f else 0.06f
        val r = surfaceColor.red * (1f - tintFactor) + themeColor.red * tintFactor
        val g = surfaceColor.green * (1f - tintFactor) + themeColor.green * tintFactor
        val b = surfaceColor.blue * (1f - tintFactor) + themeColor.blue * tintFactor
        Color(r, g, b, 1.0f)
    }
}

/**
 * フロストすりガラスのボーダー（ユーザー要望により枠線は完全撤廃）
 */
fun getFrostedCardBorder(isFrosted: Boolean, isDark: Boolean): BorderStroke? = null

/**
 * 詳細画面カード用の半透明フロストサーフェス色を取得。
 * テーマカラーをほのかにブレンドしつつ、背後の天候グラデーションや大気パーティクルが
 * 透けて見える透過度（白浮きを抑えた上質なすりガラス質感）を維持する。
 */
@Composable
fun getDetailCardColor(
    isDark: Boolean = com.expressiveaether.app.theme.LocalDarkTheme.current,
    colorScheme: ColorScheme = MaterialTheme.colorScheme,
    alpha: Float? = null
): Color {
    val baseOpacity = LocalFrostedGlassOpacity.current.coerceIn(0.40f, 0.95f)
    val resolvedAlpha = alpha ?: if (isDark) (baseOpacity - 0.02f).coerceIn(0.38f, 0.95f) else (baseOpacity + 0.02f).coerceIn(0.42f, 0.96f)
    return getFrostedCardColor(
        isFrosted = true,
        isDark = isDark,
        colorScheme = colorScheme,
        frostedAlpha = resolvedAlpha
    )
}

/**
 * Hazeによる実時間背景光学ぼかし効果を適用する Modifier
 * ウルトラシン材質をベースに光学ぼかしとほのかなテーマカラーティントを重ね、
 * 背後の空・雲・パーティクルが透明感を持って透けるすりガラス表現を実現する。
 */
@OptIn(ExperimentalHazeMaterialsApi::class)
@Composable
fun Modifier.frostedGlassEffect(
    hazeState: HazeState?,
    isFrosted: Boolean,
    tintColor: Color = MaterialTheme.colorScheme.primary,
    blurRadius: Dp = 14.dp,
    shape: Shape? = null
): Modifier {
    if (!isFrosted || hazeState == null) return this
    // Lag fix: while the list scrolls, real-time blur is the most expensive
    // thing on screen — every card re-blurs the moving background on every
    // frame. Cards keep their translucent tint colour; the blur quietly
    // returns the moment scrolling stops.
    if (LocalScrollInProgress.current) {
        return if (shape != null) this.clip(shape) else this
    }
    val isDark = com.expressiveaether.app.theme.LocalDarkTheme.current
    val base = if (shape != null) this.clip(shape) else this
    return base.then(
        Modifier.hazeEffect(
            state = hazeState,
            style = HazeMaterials.ultraThin().copy(
                blurRadius = blurRadius,
                tints = listOf(
                    HazeTint(
                        color = tintColor.copy(alpha = if (isDark) 0.12f else 0.06f)
                    )
                )
            )
        )
    )
}

/**
 * 水平スクロールコンテナの左右見切れ部分を滑らかにフェードアウトする Modifier
 */
fun Modifier.horizontalScrollFade(
    scrollState: ScrollState,
    fadeWidth: Dp = 20.dp
): Modifier = this.then(
    Modifier
        .graphicsLayer {
            val needsFade = scrollState.maxValue > 0 && (scrollState.value > 0 || scrollState.value < scrollState.maxValue)
            compositingStrategy = if (needsFade) CompositingStrategy.Offscreen else CompositingStrategy.Auto
        }
        .drawWithContent {
            drawContent()
            if (scrollState.maxValue <= 0) return@drawWithContent
            val fadeWidthPx = fadeWidth.toPx()
            val width = size.width
            if (width <= 0f) return@drawWithContent

            val leftAlpha = if (scrollState.value > 0) 0f else 1f
            val rightAlpha = if (scrollState.value < scrollState.maxValue) 0f else 1f

            if (leftAlpha == 0f || rightAlpha == 0f) {
                val leftFadeFraction = (fadeWidthPx / width).coerceIn(0f, 0.45f)
                val rightFadeFraction = (1f - fadeWidthPx / width).coerceIn(0.55f, 1f)

                drawRect(
                    brush = Brush.horizontalGradient(
                        0.0f to Color.Black.copy(alpha = leftAlpha),
                        leftFadeFraction to Color.Black,
                        rightFadeFraction to Color.Black,
                        1.0f to Color.Black.copy(alpha = rightAlpha)
                    ),
                    blendMode = BlendMode.DstIn
                )
            }
        }
)
