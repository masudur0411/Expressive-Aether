package io.github.nemynew.expressiveweather.ui.rear

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Air
import androidx.compose.material.icons.rounded.Navigation
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Thermostat
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource
import io.github.nemynew.expressiveweather.data.AppLanguage
import io.github.nemynew.expressiveweather.data.RearCameraAvoidance
import io.github.nemynew.expressiveweather.data.RearDisplayConfig
import io.github.nemynew.expressiveweather.data.RearDisplayStartPage
import io.github.nemynew.expressiveweather.data.RearDisplayStyle
import io.github.nemynew.expressiveweather.data.TemperatureUnit
import io.github.nemynew.expressiveweather.data.WeatherCondition
import io.github.nemynew.expressiveweather.data.WeatherData
import io.github.nemynew.expressiveweather.data.WindSpeedUnit
import io.github.nemynew.expressiveweather.data.getLocalizedLabel
import io.github.nemynew.expressiveweather.data.getLocalizedWindDirection
import io.github.nemynew.expressiveweather.data.localizedName
import io.github.nemynew.expressiveweather.data.windFlowRotationDegrees
import io.github.nemynew.expressiveweather.theme.GoogleSansFlex
import io.github.nemynew.expressiveweather.theme.LocalDarkTheme
import io.github.nemynew.expressiveweather.theme.ThemePreset
import io.github.nemynew.expressiveweather.theme.getAtmosphereTheme
import io.github.nemynew.expressiveweather.ui.components.WeatherAtmosphereCanvas
import io.github.nemynew.expressiveweather.ui.components.WeatherIconHelper
import io.github.nemynew.expressiveweather.ui.components.frostedGlassEffect
import io.github.nemynew.expressiveweather.ui.components.getFrostedCardColor
import io.github.nemynew.expressiveweather.ui.components.m3eBouncyClick
import io.github.nemynew.expressiveweather.ui.util.rememberDeviceTiltState
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Xiaomi 18 Pro Max (912×596 / 妙享背屏)・Xiaomi 17 Pro (904×572)・
 * MIX Flip・Galaxy Z Flip 等の背面ディスプレイ専用 Expressive 天気ダッシュボード。
 *
 * - 4 ページのスワイプ対応マイクロカード（現在天気 / 時間別予報 / 風・湿度・UV / OLED デスク時計）
 * - Xiaomi 背面デュアルカメラ島のカットアウト回避（自動 Insets + 左右カメラ回避プリセット）
 * - OLED 焼き付き防止ピクセルシフト＆ピュアブラック省電力モード対応
 */
@Composable
fun RearDisplayScreen(
    weather: WeatherData?,
    language: AppLanguage,
    temperatureUnit: TemperatureUnit,
    windSpeedUnit: WindSpeedUnit,
    config: RearDisplayConfig,
    isFrostedGlassEnabled: Boolean = true,
    themePreset: ThemePreset = ThemePreset.WEATHER,
    onRefresh: (() -> Unit)? = null,
    isPreviewMode: Boolean = false,
    modifier: Modifier = Modifier
) {
    val effectiveInitialPage = remember(config.style, config.startPage) {
        if (config.style == RearDisplayStyle.WEATHER_CLOCK && config.startPage == RearDisplayStartPage.HERO) {
            RearDisplayStartPage.CLOCK.pageIndex
        } else {
            config.startPage.pageIndex
        }
    }
    val pagerState = rememberPagerState(
        initialPage = effectiveInitialPage,
        pageCount = { 4 }
    )

    LaunchedEffect(effectiveInitialPage) {
        if (pagerState.currentPage != effectiveInitialPage) {
            pagerState.animateScrollToPage(effectiveInitialPage)
        }
    }

    // リアルタイム時計（毎秒更新）
    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            nowMillis = System.currentTimeMillis()
            delay(1000L)
        }
    }

    // OLED 焼き付き防止の微小ピクセルシフト（45秒ごとに ±2dp ゆっくり移動）
    var shiftStep by remember { mutableIntStateOf(0) }
    LaunchedEffect(config.burnInShiftEnabled, isPreviewMode) {
        if (!config.burnInShiftEnabled || isPreviewMode) {
            shiftStep = 0
            return@LaunchedEffect
        }
        while (true) {
            delay(45_000L)
            shiftStep = (shiftStep + 1) % 8
        }
    }
    val burnInOffsetX: Dp by animateDpAsState(
        targetValue = when (shiftStep) {
            1, 2 -> 2.dp
            5, 6 -> (-2).dp
            else -> 0.dp
        },
        animationSpec = tween(durationMillis = 1200),
        label = "rearBurnInX"
    )
    val burnInOffsetY: Dp by animateDpAsState(
        targetValue = when (shiftStep) {
            2, 3 -> 1.5.dp
            6, 7 -> (-1.5).dp
            else -> 0.dp
        },
        animationSpec = tween(durationMillis = 1200),
        label = "rearBurnInY"
    )

    val isPureBlack = config.style == RearDisplayStyle.OLED_BLACK
    val condition = weather?.condition ?: WeatherCondition.CLEAR
    val isDay = weather?.isDay ?: true
    val colorScheme = MaterialTheme.colorScheme
    val isDarkTheme = LocalDarkTheme.current
    val atmosphere = getAtmosphereTheme(condition, colorScheme, isDay = isDay)
    val tiltState = rememberDeviceTiltState()
    val rearHazeState = remember { HazeState() }
    val hasCrispAtmosphere = condition.isPrecipitating

    // カード内の文字色：ピュアブラック時は白、通常時はメイン画面と同じ Material 3 colorScheme に追従
    val cardTextPrimary = if (isPureBlack) Color.White else colorScheme.onSurface
    val cardTextSecondary = if (isPureBlack) Color.White.copy(alpha = 0.78f) else colorScheme.onSurfaceVariant
    val skyTextPrimary = atmosphere.skyTextColorPrimary
    val skyTextSecondary = atmosphere.skyTextColorSecondary

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(if (isPureBlack) Color.Black else atmosphere.topSkyColor)
    ) {
        val totalW = maxWidth
        val totalH = maxHeight
        val isUltraCompact = totalH < 200.dp || totalW < 260.dp

        // 1. メイン画面 (MainScreen.kt) と完全同一の空色グラデーション・天候大気・ぼかしレイヤーを hazeSource に指定
        Box(
            modifier = Modifier
                .fillMaxSize()
                .hazeSource(rearHazeState)
        ) {
            if (isPureBlack) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black)
                )
            } else {
                // メイン画面と完全同一の空グラデーション（晴れ・曇り・雨・雷雨・雪・霧・昼夜すべて自動対応）
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(atmosphere.skyGradient)
                )

                // 固定テーマカラー選択時はメイン画面と同じ調和オーバーレイ
                if (themePreset != ThemePreset.WEATHER) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    listOf(
                                        colorScheme.primary.copy(alpha = 0.08f),
                                        colorScheme.surfaceTint.copy(alpha = 0.04f),
                                        Color.Transparent
                                    )
                                )
                            )
                    )
                }

                // ライブ天候パーティクル（晴れ・曇り・霧は 26dp 光学ぼかし、雨・雪はシャープ描画）
                WeatherAtmosphereCanvas(
                    condition = condition,
                    atmosphere = atmosphere,
                    tiltState = tiltState,
                    windSpeedKmH = weather?.windSpeedKmH ?: 0.0,
                    precipitationMm = weather?.precipitationMm ?: 0.0,
                    modifier = Modifier
                        .fillMaxSize()
                        .then(
                            if (hasCrispAtmosphere) Modifier
                            else Modifier.blur(26.dp, edgeTreatment = BlurredEdgeTreatment.Unbounded)
                        )
                )

                // メイン画面と同一の昼夜光拡散・減光レイヤー
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            if (!isDay) {
                                Color.Black.copy(alpha = 0.32f)
                            } else {
                                Color.White.copy(alpha = 0.05f)
                            }
                        )
                )
            }
        }

        // 2. カメラ島カットアウト回避パディングの適用
        val leftReserve = if (config.cameraAvoidance == RearCameraAvoidance.AVOID_LEFT) {
            (totalW * 0.28f).coerceIn(56.dp, 124.dp)
        } else 0.dp
        val rightReserve = if (config.cameraAvoidance == RearCameraAvoidance.AVOID_RIGHT) {
            (totalW * 0.28f).coerceIn(56.dp, 124.dp)
        } else 0.dp

        val safeModifier = Modifier
            .fillMaxSize()
            .then(
                if (config.cameraAvoidance == RearCameraAvoidance.AUTO && !isPreviewMode) {
                    Modifier.displayCutoutPadding()
                } else Modifier
            )
            .padding(start = leftReserve, end = rightReserve)
            .offset(x = burnInOffsetX, y = burnInOffsetY)

        Box(modifier = safeModifier) {
            val contentW = totalW - leftReserve - rightReserve
            val isNarrow = contentW < 245.dp

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = if (isNarrow) 10.dp else 14.dp, vertical = if (isUltraCompact) 8.dp else 10.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                // メイン 4 ページスワイプ領域
                HorizontalPager(
                    state = pagerState,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                ) { page ->
                    when (page) {
                        0 -> RearHeroWeatherPage(
                            weather = weather,
                            language = language,
                            temperatureUnit = temperatureUnit,
                            nowMillis = nowMillis,
                            isNarrow = isNarrow,
                            isUltraCompact = isUltraCompact,
                            hazeState = rearHazeState,
                            isFrosted = isFrostedGlassEnabled,
                            isPureBlack = isPureBlack,
                            isDarkTheme = isDarkTheme,
                            skyTextPrimary = skyTextPrimary,
                            skyTextSecondary = skyTextSecondary,
                            cardTextPrimary = cardTextPrimary,
                            onRefresh = onRefresh
                        )
                        1 -> RearHourlyStripPage(
                            weather = weather,
                            language = language,
                            temperatureUnit = temperatureUnit,
                            isNarrow = isNarrow,
                            hazeState = rearHazeState,
                            isFrosted = isFrostedGlassEnabled,
                            isPureBlack = isPureBlack,
                            isDarkTheme = isDarkTheme,
                            skyTextPrimary = skyTextPrimary,
                            cardTextPrimary = cardTextPrimary,
                            cardTextSecondary = cardTextSecondary
                        )
                        2 -> RearCompactBentoPage(
                            weather = weather,
                            language = language,
                            temperatureUnit = temperatureUnit,
                            windSpeedUnit = windSpeedUnit,
                            isNarrow = isNarrow,
                            hazeState = rearHazeState,
                            isFrosted = isFrostedGlassEnabled,
                            isPureBlack = isPureBlack,
                            isDarkTheme = isDarkTheme,
                            cardTextPrimary = cardTextPrimary,
                            cardTextSecondary = cardTextSecondary
                        )
                        else -> RearDeskClockPage(
                            weather = weather,
                            language = language,
                            temperatureUnit = temperatureUnit,
                            nowMillis = nowMillis,
                            isNarrow = isNarrow,
                            hazeState = rearHazeState,
                            isFrosted = isFrostedGlassEnabled,
                            isPureBlack = isPureBlack,
                            isDarkTheme = isDarkTheme,
                            skyTextPrimary = skyTextPrimary,
                            skyTextSecondary = skyTextSecondary,
                            cardTextPrimary = cardTextPrimary
                        )
                    }
                }

                // 下部ページインジケーター（超スリムピル）
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    repeat(4) { idx ->
                        val active = pagerState.currentPage == idx
                        val dotColor by animateColorAsState(
                            targetValue = if (active) Color.White else Color.White.copy(alpha = 0.34f),
                            animationSpec = tween(220),
                            label = "rearDotColor"
                        )
                        val dotWidth by animateDpAsState(
                            targetValue = if (active) 16.dp else 5.dp,
                            animationSpec = tween(220),
                            label = "rearDotWidth"
                        )
                        Box(
                            modifier = Modifier
                                .padding(horizontal = 3.dp)
                                .height(4.5.dp)
                                .width(dotWidth)
                                .clip(CircleShape)
                                .background(dotColor)
                        )
                    }
                }
            }
        }
    }
}

/**
 * メイン画面 (FrostedGlass.kt) と同じ光学フロストガラス材質を使う背面カード／ピル。
 * - ピュアブラックモード時：#14161B の OLED 省電力カード
 * - 通常モード時：メイン画面と完全同一の getFrostedCardColor + frostedGlassEffect (Haze) を適用
 */
@Composable
private fun RearGlassSurface(
    shape: Shape,
    hazeState: HazeState?,
    isFrosted: Boolean,
    isPureBlack: Boolean,
    isDarkTheme: Boolean,
    customContainerColor: Color? = null,
    blurRadius: Dp = 18.dp,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    val useOpticalBlur = isFrosted && !isPureBlack && hazeState != null
    val containerColor = when {
        isPureBlack -> customContainerColor ?: Color(0xFF14161B)
        customContainerColor != null -> customContainerColor
        else -> getFrostedCardColor(
            isFrosted = isFrosted,
            isDark = isDarkTheme,
            colorScheme = colorScheme
        )
    }

    Box(
        modifier = modifier
            .frostedGlassEffect(
                hazeState = if (useOpticalBlur) hazeState else null,
                isFrosted = useOpticalBlur,
                blurRadius = blurRadius,
                shape = shape
            )
            .clip(shape)
            .background(containerColor, shape)
    ) {
        content()
    }
}

private val RearSkyTextShadow = Shadow(
    color = Color.Black.copy(alpha = 0.24f),
    offset = Offset(0f, 1.5f),
    blurRadius = 6f
)

@Composable
private fun RearHeroWeatherPage(
    weather: WeatherData?,
    language: AppLanguage,
    temperatureUnit: TemperatureUnit,
    nowMillis: Long,
    isNarrow: Boolean,
    isUltraCompact: Boolean,
    hazeState: HazeState?,
    isFrosted: Boolean,
    isPureBlack: Boolean,
    isDarkTheme: Boolean,
    skyTextPrimary: Color,
    skyTextSecondary: Color,
    cardTextPrimary: Color,
    onRefresh: (() -> Unit)?
) {
    val timeText = remember(nowMillis / 1000L) {
        SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(nowMillis))
    }

    if (weather == null) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text(
                text = "--°",
                fontFamily = GoogleSansFlex,
                fontWeight = FontWeight.Black,
                fontSize = 44.sp,
                color = Color.White
            )
        }
        return
    }

    val temp = temperatureUnit.convert(weather.currentTempC)
    val maxT = temperatureUnit.convert(weather.maxTempC)
    val minT = temperatureUnit.convert(weather.minTempC)
    val condLabel = weather.condition.getLocalizedLabel(language)
    val cityLabel = weather.city.localizedName(language)

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        // 上段：都市名 + 時刻ピル + 更新ボタン
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = cityLabel,
                fontFamily = GoogleSansFlex,
                fontWeight = FontWeight.Bold,
                fontSize = if (isNarrow) 13.sp else 15.sp,
                color = skyTextPrimary,
                style = TextStyle(shadow = RearSkyTextShadow),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                RearGlassSurface(
                    shape = CircleShape,
                    hazeState = hazeState,
                    isFrosted = isFrosted,
                    isPureBlack = isPureBlack,
                    isDarkTheme = isDarkTheme,
                    blurRadius = 18.dp
                ) {
                    Text(
                        text = timeText,
                        fontFamily = GoogleSansFlex,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.5.sp,
                        color = cardTextPrimary,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.5.dp)
                    )
                }
                if (onRefresh != null) {
                    RearGlassSurface(
                        shape = CircleShape,
                        hazeState = hazeState,
                        isFrosted = isFrosted,
                        isPureBlack = isPureBlack,
                        isDarkTheme = isDarkTheme,
                        blurRadius = 18.dp,
                        modifier = Modifier
                            .size(24.dp)
                            .m3eBouncyClick(scaleDown = 0.85f) { onRefresh() }
                    ) {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = null,
                                tint = cardTextPrimary,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                }
            }
        }

        // 中段：巨大な Expressive 気温 + 天気アイコン
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.Bottom
            ) {
                Text(
                    text = "$temp°",
                    fontFamily = GoogleSansFlex,
                    fontWeight = FontWeight.Black,
                    fontSize = when {
                        isNarrow -> 46.sp
                        isUltraCompact -> 52.sp
                        else -> 64.sp
                    },
                    lineHeight = when {
                        isNarrow -> 48.sp
                        isUltraCompact -> 54.sp
                        else -> 66.sp
                    },
                    color = skyTextPrimary,
                    style = TextStyle(shadow = RearSkyTextShadow)
                )
            }

            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Icon(
                    painter = painterResource(WeatherIconHelper.getConditionDrawable(weather.condition, weather.isDay)),
                    contentDescription = condLabel,
                    tint = rearConditionIconTint(weather.condition, weather.isDay),
                    modifier = Modifier.size(if (isNarrow) 38.dp else 46.dp)
                )
                Text(
                    text = condLabel,
                    fontFamily = GoogleSansFlex,
                    fontWeight = FontWeight.Bold,
                    fontSize = if (isNarrow) 11.sp else 13.sp,
                    color = skyTextSecondary,
                    style = TextStyle(shadow = RearSkyTextShadow),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        // 下段：最高/最低気温 + 降水確率ピル
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            RearGlassSurface(
                shape = CircleShape,
                hazeState = hazeState,
                isFrosted = isFrosted,
                isPureBlack = isPureBlack,
                isDarkTheme = isDarkTheme,
                blurRadius = 18.dp
            ) {
                Text(
                    text = "↑$maxT°  ↓$minT°",
                    fontFamily = GoogleSansFlex,
                    fontWeight = FontWeight.Bold,
                    fontSize = if (isNarrow) 11.sp else 12.sp,
                    color = cardTextPrimary,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }

            val precipProb = weather.hourlyForecast.firstOrNull()?.precipProb ?: weather.precipitationProbabilityMax
            val isHighPrecip = precipProb >= 50
            RearGlassSurface(
                shape = CircleShape,
                hazeState = hazeState,
                isFrosted = isFrosted,
                isPureBlack = isPureBlack,
                isDarkTheme = isDarkTheme,
                customContainerColor = if (isHighPrecip) MaterialTheme.colorScheme.primaryContainer else null,
                blurRadius = 18.dp
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.WaterDrop,
                        contentDescription = null,
                        tint = if (isHighPrecip) MaterialTheme.colorScheme.onPrimaryContainer else Color(0xFF0284C7),
                        modifier = Modifier.size(12.dp)
                    )
                    Text(
                        text = "$precipProb%",
                        fontFamily = GoogleSansFlex,
                        fontWeight = FontWeight.Bold,
                        fontSize = if (isNarrow) 11.sp else 12.sp,
                        color = if (isHighPrecip) MaterialTheme.colorScheme.onPrimaryContainer else cardTextPrimary
                    )
                }
            }
        }
    }
}

@Composable
private fun RearHourlyStripPage(
    weather: WeatherData?,
    language: AppLanguage,
    temperatureUnit: TemperatureUnit,
    isNarrow: Boolean,
    hazeState: HazeState?,
    isFrosted: Boolean,
    isPureBlack: Boolean,
    isDarkTheme: Boolean,
    skyTextPrimary: Color,
    cardTextPrimary: Color,
    cardTextSecondary: Color
) {
    val items = weather?.hourlyForecast?.take(if (isNarrow) 4 else 5).orEmpty()
    val header = RearDisplayStartPage.HOURLY.label(language)
    val colorScheme = MaterialTheme.colorScheme

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = header,
            fontFamily = GoogleSansFlex,
            fontWeight = FontWeight.Bold,
            fontSize = 12.5.sp,
            color = skyTextPrimary,
            style = TextStyle(shadow = RearSkyTextShadow),
            maxLines = 1
        )
        Spacer(modifier = Modifier.height(6.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            items.forEachIndexed { idx, item ->
                val isCurrent = idx == 0
                val currentContainer = when {
                    isCurrent && isPureBlack -> Color(0xFF202530)
                    isCurrent -> colorScheme.primaryContainer.copy(alpha = if (isFrosted) 0.78f else 0.96f)
                    else -> null
                }
                val itemTextPrimary = if (isCurrent && !isPureBlack) colorScheme.onPrimaryContainer else cardTextPrimary
                val itemTextSecondary = if (isCurrent && !isPureBlack) colorScheme.onPrimaryContainer.copy(alpha = 0.78f) else cardTextSecondary
                val itemIconTint = if (isPureBlack) {
                    rearConditionIconTint(item.condition, item.isDay)
                } else {
                    WeatherIconHelper.getConditionIconTint(item.condition)
                }
                RearGlassSurface(
                    shape = RoundedCornerShape(16.dp),
                    hazeState = hazeState,
                    isFrosted = isFrosted,
                    isPureBlack = isPureBlack,
                    isDarkTheme = isDarkTheme,
                    customContainerColor = currentContainer,
                    blurRadius = 18.dp,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(vertical = 8.dp, horizontal = 4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = if (idx == 0) {
                                when (language) {
                                    AppLanguage.JAPANESE -> "今"
                                    AppLanguage.KOREAN -> "지금"
                                    AppLanguage.ENGLISH -> "Now"
                                    AppLanguage.SIMPLIFIED_CHINESE -> "现在"
                                    AppLanguage.TRADITIONAL_CHINESE -> "現在"
                                    AppLanguage.SPANISH -> "Ahora"
                                    AppLanguage.FRENCH -> "Maint."
                                    AppLanguage.PORTUGUESE -> "Agora"
                                    AppLanguage.RUSSIAN -> "Сейч."
                                    AppLanguage.VIETNAMESE -> "Nay"
                                }
                            } else {
                                item.timeLabel.take(5)
                            },
                            fontFamily = GoogleSansFlex,
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.5.sp,
                            color = itemTextSecondary,
                            maxLines = 1
                        )
                        Icon(
                            painter = painterResource(WeatherIconHelper.getConditionDrawable(item.condition, item.isDay)),
                            contentDescription = null,
                            tint = itemIconTint,
                            modifier = Modifier.size(22.dp)
                        )
                        Text(
                            text = "${temperatureUnit.convert(item.tempC)}°",
                            fontFamily = GoogleSansFlex,
                            fontWeight = FontWeight.Black,
                            fontSize = 14.sp,
                            color = itemTextPrimary
                        )
                        Text(
                            text = "${item.precipProb}%",
                            fontFamily = GoogleSansFlex,
                            fontWeight = FontWeight.Bold,
                            fontSize = 9.5.sp,
                            color = if (isDarkTheme || isPureBlack) Color(0xFF7DD3FC) else Color(0xFF0277BD)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RearCompactBentoPage(
    weather: WeatherData?,
    language: AppLanguage,
    temperatureUnit: TemperatureUnit,
    windSpeedUnit: WindSpeedUnit,
    isNarrow: Boolean,
    hazeState: HazeState?,
    isFrosted: Boolean,
    isPureBlack: Boolean,
    isDarkTheme: Boolean,
    cardTextPrimary: Color,
    cardTextSecondary: Color
) {
    if (weather == null) return
    val windText = windSpeedUnit.formatCompact(weather.windSpeedKmH, language)
    val windDir = getLocalizedWindDirection(weather.windDegree, language)
    val feelsText = "${temperatureUnit.convert(weather.feelsLikeC)}°"

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            // 風タイル（風向矢印付き）
            RearGlassSurface(
                shape = RoundedCornerShape(16.dp),
                hazeState = hazeState,
                isFrosted = isFrosted,
                isPureBlack = isPureBlack,
                isDarkTheme = isDarkTheme,
                blurRadius = 18.dp,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Air,
                            contentDescription = null,
                            tint = if (isDarkTheme || isPureBlack) Color(0xFF7DD3FC) else Color(0xFF0284C7),
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = windDir,
                            fontFamily = GoogleSansFlex,
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.5.sp,
                            color = cardTextSecondary,
                            maxLines = 1
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Navigation,
                            contentDescription = null,
                            tint = cardTextPrimary,
                            modifier = Modifier
                                .size(15.dp)
                                .rotate(windFlowRotationDegrees(weather.windDegree))
                        )
                        Text(
                            text = windText,
                            fontFamily = GoogleSansFlex,
                            fontWeight = FontWeight.Black,
                            fontSize = if (isNarrow) 14.sp else 16.sp,
                            color = cardTextPrimary,
                            maxLines = 1
                        )
                    }
                }
            }

            // 湿度タイル
            RearMiniMetricTile(
                icon = Icons.Rounded.WaterDrop,
                iconTint = if (isDarkTheme || isPureBlack) Color(0xFF38BDF8) else Color(0xFF0284C7),
                label = when (language) {
                    AppLanguage.JAPANESE -> "湿度"
                    AppLanguage.KOREAN -> "습도"
                    AppLanguage.ENGLISH -> "Humidity"
                    AppLanguage.SIMPLIFIED_CHINESE -> "湿度"
                    AppLanguage.TRADITIONAL_CHINESE -> "濕度"
                    AppLanguage.SPANISH -> "Humedad"
                    AppLanguage.FRENCH -> "Humidité"
                    AppLanguage.PORTUGUESE -> "Umidade"
                    AppLanguage.RUSSIAN -> "Влажность"
                    AppLanguage.VIETNAMESE -> "Độ ẩm"
                },
                value = "${weather.humidity}%",
                isNarrow = isNarrow,
                hazeState = hazeState,
                isFrosted = isFrosted,
                isPureBlack = isPureBlack,
                isDarkTheme = isDarkTheme,
                cardTextPrimary = cardTextPrimary,
                cardTextSecondary = cardTextSecondary,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            // 体感温度
            RearMiniMetricTile(
                icon = Icons.Rounded.Thermostat,
                iconTint = if (isDarkTheme || isPureBlack) Color(0xFFFBBF24) else Color(0xFFD97706),
                label = when (language) {
                    AppLanguage.JAPANESE -> "体感"
                    AppLanguage.KOREAN -> "체감"
                    AppLanguage.ENGLISH -> "Feels like"
                    AppLanguage.SIMPLIFIED_CHINESE -> "体感"
                    AppLanguage.TRADITIONAL_CHINESE -> "體感"
                    AppLanguage.SPANISH -> "Sensación"
                    AppLanguage.FRENCH -> "Ressenti"
                    AppLanguage.PORTUGUESE -> "Sensação"
                    AppLanguage.RUSSIAN -> "Ощущается"
                    AppLanguage.VIETNAMESE -> "Cảm giác"
                },
                value = feelsText,
                isNarrow = isNarrow,
                hazeState = hazeState,
                isFrosted = isFrosted,
                isPureBlack = isPureBlack,
                isDarkTheme = isDarkTheme,
                cardTextPrimary = cardTextPrimary,
                cardTextSecondary = cardTextSecondary,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            )

            // UV 指数
            RearMiniMetricTile(
                icon = Icons.Rounded.WbSunny,
                iconTint = if (isDarkTheme || isPureBlack) Color(0xFFF97316) else Color(0xFFEA580C),
                label = "UV",
                value = "${weather.uvIndex}",
                isNarrow = isNarrow,
                hazeState = hazeState,
                isFrosted = isFrosted,
                isPureBlack = isPureBlack,
                isDarkTheme = isDarkTheme,
                cardTextPrimary = cardTextPrimary,
                cardTextSecondary = cardTextSecondary,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            )
        }
    }
}

@Composable
private fun RearMiniMetricTile(
    icon: ImageVector,
    iconTint: Color,
    label: String,
    value: String,
    isNarrow: Boolean,
    hazeState: HazeState?,
    isFrosted: Boolean,
    isPureBlack: Boolean,
    isDarkTheme: Boolean,
    cardTextPrimary: Color,
    cardTextSecondary: Color,
    modifier: Modifier = Modifier
) {
    RearGlassSurface(
        shape = RoundedCornerShape(16.dp),
        hazeState = hazeState,
        isFrosted = isFrosted,
        isPureBlack = isPureBlack,
        isDarkTheme = isDarkTheme,
        blurRadius = 18.dp,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(13.dp)
                )
                Text(
                    text = label,
                    fontFamily = GoogleSansFlex,
                    fontWeight = FontWeight.Bold,
                    fontSize = 10.5.sp,
                    color = cardTextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text = value,
                fontFamily = GoogleSansFlex,
                fontWeight = FontWeight.Black,
                fontSize = if (isNarrow) 15.sp else 18.sp,
                color = cardTextPrimary,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun RearDeskClockPage(
    weather: WeatherData?,
    language: AppLanguage,
    temperatureUnit: TemperatureUnit,
    nowMillis: Long,
    isNarrow: Boolean,
    hazeState: HazeState?,
    isFrosted: Boolean,
    isPureBlack: Boolean,
    isDarkTheme: Boolean,
    skyTextPrimary: Color,
    skyTextSecondary: Color,
    cardTextPrimary: Color
) {
    val dateObj = remember(nowMillis / 1000L) { Date(nowMillis) }
    val clockText = remember(dateObj) {
        SimpleDateFormat("HH:mm", Locale.getDefault()).format(dateObj)
    }
    val dateText = remember(dateObj, language) {
        SimpleDateFormat("M/d (EEE)", Locale.getDefault()).format(dateObj)
    }

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = dateText,
            fontFamily = GoogleSansFlex,
            fontWeight = FontWeight.Bold,
            fontSize = 12.sp,
            color = skyTextSecondary,
            style = TextStyle(shadow = RearSkyTextShadow)
        )
        Text(
            text = clockText,
            fontFamily = GoogleSansFlex,
            fontWeight = FontWeight.Black,
            fontSize = if (isNarrow) 48.sp else 62.sp,
            lineHeight = if (isNarrow) 52.sp else 66.sp,
            color = skyTextPrimary,
            style = TextStyle(shadow = RearSkyTextShadow)
        )
        if (weather != null) {
            Spacer(modifier = Modifier.height(6.dp))
            RearGlassSurface(
                shape = CircleShape,
                hazeState = hazeState,
                isFrosted = isFrosted,
                isPureBlack = isPureBlack,
                isDarkTheme = isDarkTheme,
                blurRadius = 18.dp
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                ) {
                    Icon(
                        painter = painterResource(WeatherIconHelper.getConditionDrawable(weather.condition, weather.isDay)),
                        contentDescription = null,
                        tint = if (isPureBlack) {
                            rearConditionIconTint(weather.condition, weather.isDay)
                        } else {
                            WeatherIconHelper.getConditionIconTint(weather.condition)
                        },
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "${temperatureUnit.convert(weather.currentTempC)}°  •  ${weather.city.localizedName(language)}",
                        fontFamily = GoogleSansFlex,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        color = cardTextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

private fun rearConditionIconTint(condition: WeatherCondition, isDay: Boolean): Color {
    return when (condition) {
        WeatherCondition.CLEAR -> if (isDay) Color(0xFFFFD54F) else Color(0xFFE0F2FE)
        WeatherCondition.FEW_CLOUDS -> if (isDay) Color(0xFFFFE57F) else Color(0xFFDBEAFE)
        WeatherCondition.CLOUDY, WeatherCondition.FOG -> Color(0xFFF1F5F9)
        WeatherCondition.RAIN, WeatherCondition.HEAVY_RAIN -> Color(0xFF7DD3FC)
        WeatherCondition.THUNDERSTORM -> Color(0xFFFCD34D)
        WeatherCondition.SNOW -> Color(0xFFE0F2FE)
    }
}
