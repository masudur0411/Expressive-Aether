package io.github.nemynew.expressiveweather.ui.dream

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.NearMe
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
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
import io.github.nemynew.expressiveweather.data.DreamConfig
import io.github.nemynew.expressiveweather.data.DreamDisplayStyle
import io.github.nemynew.expressiveweather.data.LocalAppStrings
import io.github.nemynew.expressiveweather.data.PrecipitationAnalyzer
import io.github.nemynew.expressiveweather.data.RainStatus
import io.github.nemynew.expressiveweather.data.TemperatureUnit
import io.github.nemynew.expressiveweather.data.WeatherCondition
import io.github.nemynew.expressiveweather.data.WeatherData
import io.github.nemynew.expressiveweather.data.WindSpeedUnit
import io.github.nemynew.expressiveweather.data.getLocalizedLabel
import io.github.nemynew.expressiveweather.data.localizedName
import io.github.nemynew.expressiveweather.theme.GoogleSansFlex
import io.github.nemynew.expressiveweather.theme.GoogleSansFlexHeroTemp
import io.github.nemynew.expressiveweather.theme.LocalDarkTheme
import io.github.nemynew.expressiveweather.theme.ThemePreset
import io.github.nemynew.expressiveweather.theme.WeatherAtmosphereTheme
import io.github.nemynew.expressiveweather.theme.getAtmosphereTheme
import io.github.nemynew.expressiveweather.ui.components.BentoCardType
import io.github.nemynew.expressiveweather.ui.components.HourlyForecastSection
import io.github.nemynew.expressiveweather.ui.components.LocalSnowScrollOffsetProvider
import io.github.nemynew.expressiveweather.ui.components.PrecipitationNowcastCard
import io.github.nemynew.expressiveweather.ui.components.WeatherAtmosphereCanvas
import io.github.nemynew.expressiveweather.ui.components.WeatherBentoGrid
import io.github.nemynew.expressiveweather.ui.components.WeatherIconHelper
import io.github.nemynew.expressiveweather.ui.components.WeeklyForecastSection
import io.github.nemynew.expressiveweather.ui.components.frostedGlassEffect
import io.github.nemynew.expressiveweather.ui.components.getFrostedCardColor
import io.github.nemynew.expressiveweather.ui.util.LocalDeviceTiltState
import io.github.nemynew.expressiveweather.ui.util.rememberDeviceTiltState
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

internal data class DreamPixelShift(val xDp: Float, val yDp: Float)

internal fun computeDreamPixelShift(step: Int): DreamPixelShift {
    return when (Math.floorMod(step, 8)) {
        0 -> DreamPixelShift(0f, 0f)
        1 -> DreamPixelShift(4f, 2f)
        2 -> DreamPixelShift(6f, -2f)
        3 -> DreamPixelShift(2f, -4f)
        4 -> DreamPixelShift(0f, -2f)
        5 -> DreamPixelShift(-4f, -3f)
        6 -> DreamPixelShift(-6f, 2f)
        else -> DreamPixelShift(-2f, 4f)
    }
}

internal fun isDreamWideLayout(widthDp: Float, heightDp: Float): Boolean {
    if (widthDp <= 0f || heightDp <= 0f) return false
    return widthDp >= 600f || widthDp > heightDp * 1.15f
}

private val DreamSkyTextShadow = Shadow(
    color = Color.Black.copy(alpha = 0.26f),
    offset = Offset(0f, 2f),
    blurRadius = 8f
)

/**
 * Android DayDream（スクリーンセーバー / 充電スタンド / Pixel Tablet ハブモード）専用 UI。
 * メイン画面 (MainScreen.kt) と完全同一の空色・大気ぼかし・Haze 光学フロストガラスに加え、
 * 本物の HourlyForecastSection / WeeklyForecastSection / PrecipitationNowcastCard /
 * WeatherBentoGrid（全 Material 3 Expressive Bento タイル）をそのまま描画する。
 */
@Composable
fun WeatherDreamScreen(
    weather: WeatherData?,
    language: AppLanguage,
    temperatureUnit: TemperatureUnit,
    windSpeedUnit: WindSpeedUnit,
    config: DreamConfig,
    isFrostedGlassEnabled: Boolean = true,
    themePreset: ThemePreset = ThemePreset.WEATHER,
    bentoCardOrder: List<BentoCardType> = BentoCardType.DEFAULT_ORDER,
    hiddenBentoCards: Set<BentoCardType> = emptySet(),
    isColorfulShapesEnabled: Boolean = true,
    canSwitchCity: Boolean = false,
    onNextCity: (() -> Unit)? = null,
    onRefresh: (() -> Unit)? = null,
    onExitDream: (() -> Unit)? = null,
    isPreviewMode: Boolean = false,
    modifier: Modifier = Modifier
) {
    // リアルタイム時計（毎秒更新）
    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            nowMillis = System.currentTimeMillis()
            delay(1000L)
        }
    }

    // OLED 焼き付き防止の滑らかなピクセルシフト（60秒ごとに ±6dp ドリフト）
    var shiftStep by remember { mutableIntStateOf(0) }
    LaunchedEffect(config.burnInShiftEnabled, isPreviewMode) {
        if (!config.burnInShiftEnabled || isPreviewMode) {
            shiftStep = 0
            return@LaunchedEffect
        }
        while (true) {
            delay(60_000L)
            shiftStep = (shiftStep + 1) % 8
        }
    }
    val shiftTarget = remember(shiftStep) { computeDreamPixelShift(shiftStep) }
    val offsetX: Dp by animateDpAsState(
        targetValue = shiftTarget.xDp.dp,
        animationSpec = tween(durationMillis = 1800),
        label = "dreamShiftX"
    )
    val offsetY: Dp by animateDpAsState(
        targetValue = shiftTarget.yDp.dp,
        animationSpec = tween(durationMillis = 1800),
        label = "dreamShiftY"
    )

    val condition = weather?.condition ?: WeatherCondition.CLEAR
    val isDay = weather?.isDay ?: true
    val isPureBlack = config.style == DreamDisplayStyle.OLED_BLACK
    val isNightDimmed = config.style == DreamDisplayStyle.NIGHT_DIM && !isDay
    val colorScheme = MaterialTheme.colorScheme
    val isDarkTheme = LocalDarkTheme.current || isNightDimmed || isPureBlack
    val atmosphere = getAtmosphereTheme(condition, colorScheme, isDay = isDay)
    val tiltState = rememberDeviceTiltState()
    val backgroundHazeState = remember { HazeState() }
    val bottomMistHazeState = remember { HazeState() }
    val hasCrispAtmosphere = condition.isPrecipitating
    val scrollState = rememberScrollState()

    val visibleBentoOrder = remember(bentoCardOrder, hiddenBentoCards) {
        bentoCardOrder.filterNot { it in hiddenBentoCards }
    }

    CompositionLocalProvider(
        LocalDeviceTiltState provides tiltState,
        LocalSnowScrollOffsetProvider provides remember(scrollState) {
            { scrollState.value.toFloat() }
        }
    ) {
        BoxWithConstraints(
            modifier = modifier
                .fillMaxSize()
                .background(if (isPureBlack) Color.Black else atmosphere.topSkyColor)
        ) {
            val isWide = isDreamWideLayout(maxWidth.value, maxHeight.value)
            val isCompactPreview = maxWidth < 360.dp || maxHeight < 260.dp

            // 1 + 2. 背景 + メイン画面と完全同一のヒーロー＆カード群（下部モヤ時計用の hazeSource にまとめる）
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .hazeSource(bottomMistHazeState)
            ) {
                // 1. MainScreen.kt と完全同一の背景レイヤーをカード用 hazeSource に指定
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .hazeSource(backgroundHazeState)
                ) {
                    if (isPureBlack) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Color.Black)
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(atmosphere.skyGradient)
                        )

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

                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    when {
                                        isNightDimmed -> Color.Black.copy(alpha = 0.54f)
                                        !isDay -> Color.Black.copy(alpha = 0.32f)
                                        else -> Color.White.copy(alpha = 0.05f)
                                    }
                                )
                        )
                    }
                }

                // 2. メイン画面と完全同一のヒーロー＆カード＆Bentoタイル群（OLED 焼き付き防止ドリフト付き）
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .then(if (isPreviewMode) Modifier else Modifier.displayCutoutPadding())
                        .offset(x = offsetX, y = offsetY)
                ) {
                    AnimatedContent(
                        targetState = weather,
                        transitionSpec = { fadeIn(tween(450)) togetherWith fadeOut(tween(350)) },
                        label = "dreamMainMirrorTransition",
                        modifier = Modifier.fillMaxSize()
                    ) { activeWeather ->
                        val horizontalPad = if (isWide && !isCompactPreview) 28.dp else 16.dp
                        val portraitBottomClearance = if (isCompactPreview) 60.dp else 108.dp
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(scrollState)
                                .padding(horizontal = horizontalPad)
                                .padding(
                                    top = if (isCompactPreview) 8.dp else if (isWide) 18.dp else 28.dp,
                                    bottom = if (isWide) 32.dp else portraitBottomClearance
                                ),
                            verticalArrangement = Arrangement.spacedBy(if (isCompactPreview) 10.dp else 16.dp)
                        ) {
                            // 上部：メイン画面と完全同一のヒーローヘッダー（縦型は時計を下部モヤへ移動したため純粋な天気ヒーロー）
                            DreamMainMatchedHeroHeader(
                                weather = activeWeather,
                                nowMillis = nowMillis,
                                language = language,
                                temperatureUnit = temperatureUnit,
                                atmosphere = atmosphere,
                                showSeconds = config.showSeconds,
                                isWide = isWide,
                                isCompact = isCompactPreview,
                                isNightDimmed = isNightDimmed,
                                isPureBlack = isPureBlack
                            )

                            if (activeWeather != null) {
                                // 降雨予測・接近カウントダウン（メイン画面と同一）
                                val rawNowcast = activeWeather.precipitationNowcast
                                val isRainWeather = PrecipitationAnalyzer.isRainWeather(activeWeather)
                                val activeNowcast = if (rawNowcast != null && rawNowcast.status != RainStatus.DRY) {
                                    rawNowcast
                                } else if (isRainWeather) {
                                    PrecipitationAnalyzer.createFallbackRainNowcast(activeWeather)
                                } else {
                                    rawNowcast
                                }
                                if (activeNowcast != null && activeNowcast.status != RainStatus.DRY) {
                                    PrecipitationNowcastCard(
                                        nowcast = activeNowcast,
                                        isDark = atmosphere.isDark,
                                        condition = condition,
                                        hazeState = if (isPureBlack) null else backgroundHazeState,
                                        isFrostedGlassEnabled = isFrostedGlassEnabled && !isPureBlack,
                                        isTestOverride = false,
                                        onCardClick = {},
                                        onRadarClick = {},
                                        onCycleTestMode = {}
                                    )
                                }

                                // パネル 1：メイン画面と完全同一の「時間別予報」カード
                                if (config.showHourlyCard && activeWeather.hourlyForecast.isNotEmpty()) {
                                    HourlyForecastSection(
                                        hourlyList = activeWeather.hourlyForecast,
                                        selectedHour = null,
                                        temperatureUnit = temperatureUnit,
                                        atmosphere = atmosphere,
                                        onHourSelected = {},
                                        onCardClick = null,
                                        condition = condition,
                                        isFrostedGlassEnabled = isFrostedGlassEnabled && !isPureBlack,
                                        hazeState = if (isPureBlack) null else backgroundHazeState
                                    )
                                }

                                // パネル 2：メイン画面と完全同一の「7日間週間予報」カード
                                if (config.showWeeklyCardOnLargeScreen && activeWeather.dailyForecast.isNotEmpty()) {
                                    WeeklyForecastSection(
                                        dailyList = activeWeather.dailyForecast,
                                        temperatureUnit = temperatureUnit,
                                        atmosphere = atmosphere,
                                        onDayClick = {},
                                        condition = condition,
                                        isFrostedGlassEnabled = isFrostedGlassEnabled && !isPureBlack,
                                        hazeState = if (isPureBlack) null else backgroundHazeState,
                                        isColorful = isColorfulShapesEnabled
                                    )
                                }

                                // パネル 3：メイン画面と完全同一の「WeatherBentoGrid」（全有機シェイプ Bento タイル）
                                if (config.showMetricsCard && visibleBentoOrder.isNotEmpty()) {
                                    WeatherBentoGrid(
                                        weather = activeWeather,
                                        atmosphere = atmosphere,
                                        cardOrder = visibleBentoOrder,
                                        onOrderChange = {},
                                        onCardClick = {},
                                        condition = condition,
                                        isFrostedGlassEnabled = isFrostedGlassEnabled && !isPureBlack,
                                        hazeState = if (isPureBlack) null else backgroundHazeState,
                                        isColorful = isColorfulShapesEnabled,
                                        windSpeedUnit = windSpeedUnit,
                                        temperatureUnit = temperatureUnit
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 3. 縦型専用：メイン画面の地名選択・設定バー＆ナビゲーションバーが無い下部中央に
            // モヤのないクリーンなフローティング時計ピルを配置
            if (!isWide) {
                DreamBottomClockPill(
                    nowMillis = nowMillis,
                    language = language,
                    showSeconds = config.showSeconds,
                    hazeState = if (isPureBlack) null else bottomMistHazeState,
                    isFrostedGlassEnabled = isFrostedGlassEnabled && !isPureBlack,
                    isCompact = isCompactPreview,
                    isDarkTheme = isDarkTheme,
                    isPureBlack = isPureBlack,
                    shiftX = offsetX,
                    shiftY = offsetY,
                    modifier = Modifier.align(Alignment.BottomCenter)
                )
            }

            // 4. インタラクティブ操作モード時の控えめな右上アクションピル
            if (config.interactiveMode && !isPreviewMode) {
                Row(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .displayCutoutPadding()
                        .offset(x = offsetX, y = offsetY)
                        .padding(top = 12.dp, end = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (canSwitchCity && onNextCity != null) {
                        DreamActionIconButton(
                            icon = Icons.Rounded.SwapHoriz,
                            hazeState = if (isPureBlack) null else backgroundHazeState,
                            isFrosted = isFrostedGlassEnabled && !isPureBlack,
                            isPureBlack = isPureBlack,
                            isDarkTheme = isDarkTheme,
                            onClick = onNextCity
                        )
                    }
                    if (onRefresh != null) {
                        DreamActionIconButton(
                            icon = Icons.Rounded.Refresh,
                            hazeState = if (isPureBlack) null else backgroundHazeState,
                            isFrosted = isFrostedGlassEnabled && !isPureBlack,
                            isPureBlack = isPureBlack,
                            isDarkTheme = isDarkTheme,
                            onClick = onRefresh
                        )
                    }
                    if (onExitDream != null) {
                        DreamActionIconButton(
                            icon = Icons.Rounded.Close,
                            hazeState = if (isPureBlack) null else backgroundHazeState,
                            isFrosted = isFrostedGlassEnabled && !isPureBlack,
                            isPureBlack = isPureBlack,
                            isDarkTheme = isDarkTheme,
                            onClick = onExitDream
                        )
                    }
                }
            }
        }
    }
}

/**
 * メイン画面の TabletWeatherHeader / MorphingWeatherHeader と完全統一されたヒーローヘッダー。
 * 都市名・天気状態・体感/最高最低・巨大気温・天気アイコンに加え、DayDream 用のライブ時計を表示。
 */
@Composable
private fun DreamMainMatchedHeroHeader(
    weather: WeatherData?,
    nowMillis: Long,
    language: AppLanguage,
    temperatureUnit: TemperatureUnit,
    atmosphere: WeatherAtmosphereTheme,
    showSeconds: Boolean,
    isWide: Boolean,
    isCompact: Boolean,
    isNightDimmed: Boolean,
    isPureBlack: Boolean
) {
    val strings = LocalAppStrings.current
    val dateObj = remember(nowMillis / 1000L) { Date(nowMillis) }
    val clockPattern = if (showSeconds) "HH:mm:ss" else "HH:mm"
    val clockText = remember(dateObj, clockPattern) {
        SimpleDateFormat(clockPattern, Locale.getDefault()).format(dateObj)
    }
    val dateText = remember(dateObj, language) {
        SimpleDateFormat("M/d (EEE)", Locale.getDefault()).format(dateObj)
    }

    val primaryColor = if (isNightDimmed || isPureBlack) Color.White.copy(alpha = 0.90f) else atmosphere.skyTextColorPrimary
    val secondaryColor = if (isNightDimmed || isPureBlack) Color.White.copy(alpha = 0.68f) else atmosphere.skyTextColorSecondary

    if (weather == null) {
        if (isWide) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = dateText,
                    fontFamily = GoogleSansFlex,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    color = secondaryColor,
                    style = TextStyle(shadow = DreamSkyTextShadow)
                )
                Text(
                    text = clockText,
                    fontFamily = GoogleSansFlexHeroTemp,
                    fontWeight = FontWeight.Black,
                    fontSize = 64.sp,
                    color = primaryColor,
                    style = TextStyle(shadow = DreamSkyTextShadow, fontFeatureSettings = "tnum")
                )
            }
        }
        return
    }

    val cityName = weather.city.localizedName(language)
    val conditionName = weather.condition.getLocalizedLabel(language)
    val currentTemp = temperatureUnit.convert(weather.currentTempC)
    val feelsLike = temperatureUnit.convert(weather.feelsLikeC)
    val maxTemp = temperatureUnit.convert(weather.maxTempC)
    val minTemp = temperatureUnit.convert(weather.minTempC)
    val iconTint = WeatherIconHelper.getConditionIconTint(weather.condition)

    if (isWide) {
        // タブレット / 横向き：メイン画面 TabletWeatherHeader と完全同配置 + 左上にライブ時計
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = if (isCompact) 4.dp else 10.dp, bottom = if (isCompact) 4.dp else 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = clockText,
                        fontFamily = GoogleSansFlexHeroTemp,
                        fontWeight = FontWeight.Black,
                        fontSize = if (isCompact) 18.sp else 28.sp,
                        color = primaryColor,
                        style = TextStyle(shadow = DreamSkyTextShadow, fontFeatureSettings = "tnum")
                    )
                    Text(
                        text = dateText,
                        fontFamily = GoogleSansFlex,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = if (isCompact) 12.sp else 16.sp,
                        color = secondaryColor,
                        style = TextStyle(shadow = DreamSkyTextShadow)
                    )
                }
                Text(
                    text = cityName,
                    fontFamily = GoogleSansFlex,
                    fontWeight = FontWeight.Bold,
                    fontSize = if (isCompact) 22.sp else 36.sp,
                    color = primaryColor,
                    style = TextStyle(shadow = DreamSkyTextShadow),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = conditionName,
                    fontFamily = GoogleSansFlex,
                    fontWeight = FontWeight.Medium,
                    fontSize = if (isCompact) 13.sp else 20.sp,
                    color = secondaryColor,
                    style = TextStyle(shadow = DreamSkyTextShadow),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.padding(horizontal = if (isCompact) 10.dp else 20.dp)
            ) {
                Text(
                    text = strings.feelsLike(feelsLike),
                    fontFamily = GoogleSansFlex,
                    fontWeight = FontWeight.Medium,
                    fontSize = if (isCompact) 12.sp else 16.sp,
                    color = secondaryColor,
                    style = TextStyle(shadow = DreamSkyTextShadow)
                )
                Text(
                    text = "$maxTemp° / $minTemp°",
                    fontFamily = GoogleSansFlex,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = if (isCompact) 12.sp else 16.sp,
                    color = primaryColor,
                    style = TextStyle(shadow = DreamSkyTextShadow)
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(if (isCompact) 8.dp else 14.dp)
            ) {
                Text(
                    text = "$currentTemp°",
                    fontFamily = GoogleSansFlexHeroTemp,
                    fontWeight = FontWeight.Black,
                    fontSize = if (isCompact) 48.sp else 82.sp,
                    lineHeight = if (isCompact) 50.sp else 84.sp,
                    color = primaryColor,
                    style = TextStyle(shadow = DreamSkyTextShadow)
                )
                Icon(
                    painter = painterResource(WeatherIconHelper.getConditionDrawable(weather.condition, weather.isDay)),
                    contentDescription = conditionName,
                    tint = iconTint,
                    modifier = Modifier.size(if (isCompact) 38.dp else 64.dp)
                )
            }
        }
    } else {
        // 縦向きスマホ：メイン画面 MorphingWeatherHeader と完全同一の純粋な天気ヒーロー（時計は下部モヤへ移動）
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = if (isCompact) 4.dp else 10.dp, bottom = if (isCompact) 4.dp else 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(if (isCompact) 2.dp else 4.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(if (isCompact) 3.dp else 5.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.NearMe,
                    contentDescription = null,
                    tint = primaryColor,
                    modifier = Modifier.size(if (isCompact) 13.dp else 18.dp)
                )
                Text(
                    text = cityName,
                    fontFamily = GoogleSansFlex,
                    fontWeight = FontWeight.Bold,
                    fontSize = if (isCompact) 18.sp else 28.sp,
                    color = primaryColor,
                    style = TextStyle(shadow = DreamSkyTextShadow),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text = conditionName,
                fontFamily = GoogleSansFlex,
                fontWeight = FontWeight.SemiBold,
                fontSize = if (isCompact) 12.sp else 18.sp,
                color = primaryColor.copy(alpha = 0.94f),
                style = TextStyle(shadow = DreamSkyTextShadow),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "$currentTemp°",
                fontFamily = GoogleSansFlexHeroTemp,
                fontWeight = FontWeight.Black,
                fontSize = if (isCompact) 58.sp else 102.sp,
                lineHeight = if (isCompact) 60.sp else 104.sp,
                color = primaryColor,
                style = TextStyle(shadow = DreamSkyTextShadow)
            )
            Text(
                text = strings.feelsLike(feelsLike),
                fontFamily = GoogleSansFlex,
                fontWeight = FontWeight.Medium,
                fontSize = if (isCompact) 11.sp else 16.sp,
                color = primaryColor.copy(alpha = 0.92f),
                style = TextStyle(shadow = DreamSkyTextShadow)
            )
            Text(
                text = "${strings.high(maxTemp)}  ${strings.low(minTemp)}",
                fontFamily = GoogleSansFlex,
                fontWeight = FontWeight.SemiBold,
                fontSize = if (isCompact) 11.sp else 16.sp,
                color = primaryColor.copy(alpha = 0.94f),
                style = TextStyle(shadow = DreamSkyTextShadow)
            )
        }
    }
}

/**
 * 縦型スクリーンセーバー下部のクリーンなフローティング時計ピル。
 * 背景のモヤ・発光演出は使わず、メイン画面下部のフローティングツールバーと同じ
 * Material 3 Expressive カプセル表現でナビゲーションバー非表示の下端にすっきり配置する。
 */
@Composable
private fun DreamBottomClockPill(
    nowMillis: Long,
    language: AppLanguage,
    showSeconds: Boolean,
    hazeState: HazeState?,
    isFrostedGlassEnabled: Boolean,
    isCompact: Boolean,
    isDarkTheme: Boolean,
    isPureBlack: Boolean,
    shiftX: Dp,
    shiftY: Dp,
    modifier: Modifier = Modifier
) {
    val colorScheme = MaterialTheme.colorScheme
    val dateObj = remember(nowMillis / 1000L) { Date(nowMillis) }
    val clockPattern = if (showSeconds) "HH:mm:ss" else "HH:mm"
    val clockText = remember(dateObj, clockPattern) {
        SimpleDateFormat(clockPattern, Locale.getDefault()).format(dateObj)
    }
    val dateText = remember(dateObj, language) {
        SimpleDateFormat("M/d (EEE)", Locale.getDefault()).format(dateObj)
    }

    val containerColor = if (isPureBlack) {
        Color(0xFF101216)
    } else {
        getFrostedCardColor(
            isFrosted = isFrostedGlassEnabled,
            isDark = isDarkTheme,
            colorScheme = colorScheme
        )
    }
    val borderColor = if (isPureBlack) {
        Color.White.copy(alpha = 0.14f)
    } else if (isDarkTheme) {
        Color.White.copy(alpha = 0.18f)
    } else {
        Color.White.copy(alpha = 0.55f)
    }
    val primaryTextColor = if (isPureBlack) Color.White.copy(alpha = 0.94f) else colorScheme.onSurface
    val secondaryTextColor = if (isPureBlack) Color.White.copy(alpha = 0.68f) else colorScheme.onSurfaceVariant

    val clockFontSize = when {
        isCompact && showSeconds -> 16.sp
        isCompact -> 20.sp
        showSeconds -> 30.sp
        else -> 36.sp
    }

    Box(
        modifier = modifier
            .offset(x = shiftX, y = shiftY * 0.65f)
            .padding(bottom = if (isCompact) 8.dp else 18.dp, start = 20.dp, end = 20.dp)
            .frostedGlassEffect(
                hazeState = if (isFrostedGlassEnabled) hazeState else null,
                isFrosted = isFrostedGlassEnabled,
                blurRadius = if (isCompact) 14.dp else 22.dp,
                shape = CircleShape
            )
            .clip(CircleShape)
            .background(containerColor, CircleShape)
            .border(1.dp, borderColor, CircleShape)
            .padding(
                horizontal = if (isCompact) 14.dp else 26.dp,
                vertical = if (isCompact) 6.dp else 11.dp
            ),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(if (isCompact) 8.dp else 14.dp)
        ) {
            Text(
                text = clockText,
                fontFamily = GoogleSansFlexHeroTemp,
                fontWeight = FontWeight.Black,
                fontSize = clockFontSize,
                lineHeight = clockFontSize,
                letterSpacing = (-0.8).sp,
                color = primaryTextColor,
                style = TextStyle(fontFeatureSettings = "tnum"),
                maxLines = 1
            )
            Text(
                text = dateText,
                fontFamily = GoogleSansFlex,
                fontWeight = FontWeight.SemiBold,
                fontSize = if (isCompact) 10.sp else 15.sp,
                color = secondaryTextColor,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun DreamActionIconButton(
    icon: ImageVector,
    hazeState: HazeState?,
    isFrosted: Boolean,
    isPureBlack: Boolean,
    isDarkTheme: Boolean,
    onClick: () -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    val bgColor = if (isPureBlack) {
        Color(0xFF14161B)
    } else {
        getFrostedCardColor(isFrosted = isFrosted, isDark = isDarkTheme, colorScheme = colorScheme)
    }
    Box(
        modifier = Modifier
            .size(38.dp)
            .frostedGlassEffect(
                hazeState = if (isFrosted) hazeState else null,
                isFrosted = isFrosted,
                blurRadius = 18.dp,
                shape = CircleShape
            )
            .clip(CircleShape)
            .background(bgColor, CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (isPureBlack) Color.White else colorScheme.onSurface,
            modifier = Modifier.size(20.dp)
        )
    }
}
