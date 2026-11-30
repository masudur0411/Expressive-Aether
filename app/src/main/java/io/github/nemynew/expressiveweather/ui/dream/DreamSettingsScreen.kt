package io.github.nemynew.expressiveweather.ui.dream

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.activity.compose.BackHandler
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.StayCurrentLandscape
import androidx.compose.material.icons.rounded.StayCurrentPortrait
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LargeTopAppBar
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.nemynew.expressiveweather.data.AppLanguage
import io.github.nemynew.expressiveweather.data.DreamConfig
import io.github.nemynew.expressiveweather.data.DreamDisplayStyle
import io.github.nemynew.expressiveweather.data.TemperatureUnit
import io.github.nemynew.expressiveweather.data.WeatherCondition
import io.github.nemynew.expressiveweather.data.WeatherData
import io.github.nemynew.expressiveweather.data.WindSpeedUnit
import io.github.nemynew.expressiveweather.theme.AccentColorMode
import io.github.nemynew.expressiveweather.theme.ExpressiveWeatherTheme
import io.github.nemynew.expressiveweather.theme.GoogleSansFlex
import io.github.nemynew.expressiveweather.theme.ThemeMode
import io.github.nemynew.expressiveweather.theme.ThemePreset
import io.github.nemynew.expressiveweather.ui.components.BentoCardType

private data class DreamSimWeatherPreset(
    val id: String,
    val condition: WeatherCondition?,
    val isDayOverride: Boolean?
)

private val DREAM_SIM_PRESETS = listOf(
    DreamSimWeatherPreset("live", null, null),
    DreamSimWeatherPreset("clear", WeatherCondition.CLEAR, true),
    DreamSimWeatherPreset("cloudy", WeatherCondition.CLOUDY, true),
    DreamSimWeatherPreset("rain", WeatherCondition.RAIN, true),
    DreamSimWeatherPreset("thunder", WeatherCondition.THUNDERSTORM, true),
    DreamSimWeatherPreset("snow", WeatherCondition.SNOW, true),
    DreamSimWeatherPreset("night", WeatherCondition.CLEAR, false)
)

/**
 * Android DayDream（スクリーンセーバー / 充電スタンド / Pixel Tablet ハブモード）設定画面。
 * OS のスクリーンセーバー選択画面の ⚙️ ボタン・アプリ内「外観設定」の双方から開ける。
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun DreamSettingsScreen(
    weather: WeatherData?,
    language: AppLanguage,
    temperatureUnit: TemperatureUnit,
    windSpeedUnit: WindSpeedUnit,
    config: DreamConfig,
    isFrostedGlassEnabled: Boolean,
    themeMode: ThemeMode,
    themePreset: ThemePreset,
    accentColorMode: AccentColorMode,
    frostedGlassOpacity: Float,
    bentoCardOrder: List<BentoCardType> = BentoCardType.DEFAULT_ORDER,
    hiddenBentoCards: Set<BentoCardType> = emptySet(),
    onBack: () -> Unit,
    onOpenOsDreamSettings: () -> Unit,
    onUpdateConfig: ((DreamConfig) -> DreamConfig) -> Unit,
    modifier: Modifier = Modifier
) {
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    val colorScheme = MaterialTheme.colorScheme
    var previewLandscape by remember { mutableStateOf(true) }
    var selectedPresetId by remember { mutableStateOf("live") }
    var showFullScreenPreview by remember { mutableStateOf(false) }

    val selectedPreset = remember(selectedPresetId) {
        DREAM_SIM_PRESETS.firstOrNull { it.id == selectedPresetId } ?: DREAM_SIM_PRESETS.first()
    }
    val simulatedWeather = remember(weather, selectedPreset) {
        val base = weather ?: return@remember null
        if (selectedPreset.condition == null) {
            base
        } else {
            base.copy(
                condition = selectedPreset.condition,
                isDay = selectedPreset.isDayOverride ?: base.isDay
            )
        }
    }
    val simDark = ThemeMode.resolveIsDark(
        themeMode = themeMode,
        isDay = simulatedWeather?.isDay ?: true,
        isSystemDark = isSystemInDarkTheme()
    )

    val hostView = LocalView.current
    DisposableEffect(showFullScreenPreview, hostView) {
        val window = hostView.context.findDreamHostActivity()?.window
        if (showFullScreenPreview && window != null) {
            val controller = WindowCompat.getInsetsController(window, hostView)
            controller.systemBarsBehavior =
                WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            controller.hide(WindowInsetsCompat.Type.systemBars())
        }
        onDispose {
            if (showFullScreenPreview && window != null) {
                val controller = WindowCompat.getInsetsController(window, hostView)
                controller.show(WindowInsetsCompat.Type.systemBars())
            }
        }
    }

    if (showFullScreenPreview) {
        BackHandler { showFullScreenPreview = false }
        ExpressiveWeatherTheme(
            darkTheme = simDark,
            weatherCondition = simulatedWeather?.condition,
            weatherAdaptiveColor = themePreset == ThemePreset.WEATHER,
            themePreset = themePreset,
            accentColorMode = accentColorMode,
            frostedGlassOpacity = frostedGlassOpacity,
            language = language
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clickable { showFullScreenPreview = false }
            ) {
                WeatherDreamScreen(
                    weather = simulatedWeather,
                    language = language,
                    temperatureUnit = temperatureUnit,
                    windSpeedUnit = windSpeedUnit,
                    config = config,
                    isFrostedGlassEnabled = isFrostedGlassEnabled,
                    themePreset = themePreset,
                    bentoCardOrder = bentoCardOrder,
                    hiddenBentoCards = hiddenBentoCards,
                    isColorfulShapesEnabled = accentColorMode.isColorful,
                    onExitDream = { showFullScreenPreview = false },
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
        return
    }

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .nestedScroll(scrollBehavior.nestedScrollConnection),
        containerColor = colorScheme.surfaceContainerLowest,
        topBar = {
            LargeTopAppBar(
                title = {
                    Text(
                        text = dreamTitleText(language),
                        fontFamily = GoogleSansFlex,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = null
                        )
                    }
                },
                scrollBehavior = scrollBehavior,
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = colorScheme.surfaceContainerLowest,
                    scrolledContainerColor = colorScheme.surfaceContainer
                )
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // ================= 1. ライブプレビューカード =================
            Surface(
                shape = RoundedCornerShape(28.dp),
                color = colorScheme.surfaceContainerLow,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = dreamPreviewTitleText(language),
                                style = MaterialTheme.typography.titleSmall,
                                fontFamily = GoogleSansFlex,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Surface(
                            shape = CircleShape,
                            color = colorScheme.primaryContainer,
                            modifier = Modifier
                                .clip(CircleShape)
                                .clickable { previewLandscape = !previewLandscape }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = if (previewLandscape) Icons.Rounded.StayCurrentLandscape else Icons.Rounded.StayCurrentPortrait,
                                    contentDescription = null,
                                    tint = colorScheme.onPrimaryContainer,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = if (previewLandscape) dreamLandscapeChip(language) else dreamPortraitChip(language),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = colorScheme.onPrimaryContainer
                                )
                            }
                        }
                    }

                    // 端末フレーム内のライブスクリーンセーバープレビュー
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(24.dp))
                            .background(
                                Brush.linearGradient(
                                    listOf(Color(0xFF282B33), Color(0xFF14161C), Color(0xFF20242C))
                                )
                            )
                            .border(1.5.dp, Color(0xFF4B505E), RoundedCornerShape(24.dp))
                            .padding(8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .then(
                                    if (previewLandscape) {
                                        Modifier
                                            .fillMaxWidth()
                                            .aspectRatio(16f / 10f)
                                    } else {
                                        Modifier
                                            .fillMaxWidth(0.56f)
                                            .aspectRatio(9f / 16f)
                                    }
                                )
                                .clip(RoundedCornerShape(16.dp))
                                .background(Color.Black)
                        ) {
                            ExpressiveWeatherTheme(
                                darkTheme = simDark,
                                weatherCondition = simulatedWeather?.condition,
                                weatherAdaptiveColor = themePreset == ThemePreset.WEATHER,
                                themePreset = themePreset,
                                accentColorMode = accentColorMode,
                                frostedGlassOpacity = frostedGlassOpacity,
                                language = language
                            ) {
                                WeatherDreamScreen(
                                    weather = simulatedWeather,
                                    language = language,
                                    temperatureUnit = temperatureUnit,
                                    windSpeedUnit = windSpeedUnit,
                                    config = config,
                                    isFrostedGlassEnabled = isFrostedGlassEnabled,
                                    themePreset = themePreset,
                                    bentoCardOrder = bentoCardOrder,
                                    hiddenBentoCards = hiddenBentoCards,
                                    isColorfulShapesEnabled = accentColorMode.isColorful,
                                    isPreviewMode = true,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                        }
                    }

                    // 天候プレビューチップ
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        DREAM_SIM_PRESETS.forEach { preset ->
                            FilterChip(
                                selected = selectedPresetId == preset.id,
                                onClick = { selectedPresetId = preset.id },
                                label = {
                                    Text(
                                        text = dreamSimPresetLabel(preset.id, language),
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                }
                            )
                        }
                    }

                    // アクションボタン（OS スクリーンセーバー設定 + フルスクリーン実機確認）
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = onOpenOsDreamSettings,
                            modifier = Modifier.weight(1.25f),
                            shape = RoundedCornerShape(16.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                                contentDescription = null,
                                modifier = Modifier.size(17.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = dreamOpenOsSettingsBtnText(language),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        OutlinedButton(
                            onClick = { showFullScreenPreview = true },
                            modifier = Modifier.weight(0.95f),
                            shape = RoundedCornerShape(16.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Fullscreen,
                                contentDescription = null,
                                modifier = Modifier.size(17.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = dreamFullPreviewBtnText(language),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }

            // ================= 2. 表示スタイル =================
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = colorScheme.surfaceContainerLow,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Bedtime,
                            contentDescription = null,
                            tint = colorScheme.primary,
                            modifier = Modifier.size(22.dp)
                        )
                        Text(
                            text = dreamStyleHeaderText(language),
                            style = MaterialTheme.typography.titleMedium,
                            fontFamily = GoogleSansFlex,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        DreamDisplayStyle.entries.forEach { style ->
                            val selected = config.style == style
                            FilterChip(
                                selected = selected,
                                onClick = { onUpdateConfig { it.copy(style = style) } },
                                label = { Text(style.label(language)) },
                                leadingIcon = if (selected) {
                                    {
                                        Icon(
                                            imageVector = Icons.Rounded.Check,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                } else null,
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = colorScheme.primaryContainer,
                                    selectedLabelColor = colorScheme.onPrimaryContainer,
                                    selectedLeadingIconColor = colorScheme.onPrimaryContainer
                                )
                            )
                        }
                    }
                }
            }

            // ================= 3. 表示コンテンツ & 保護・動作設定 =================
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = colorScheme.surfaceContainerLow,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.padding(bottom = 8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Tune,
                            contentDescription = null,
                            tint = colorScheme.primary,
                            modifier = Modifier.size(22.dp)
                        )
                        Text(
                            text = dreamContentHeaderText(language),
                            style = MaterialTheme.typography.titleMedium,
                            fontFamily = GoogleSansFlex,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    DreamToggleRow(
                        title = dreamShowHourlyTitle(language),
                        subtitle = dreamShowHourlySub(language),
                        checked = config.showHourlyCard,
                        onCheckedChange = { checked -> onUpdateConfig { it.copy(showHourlyCard = checked) } }
                    )
                    HorizontalDivider(color = colorScheme.outlineVariant.copy(alpha = 0.4f))

                    DreamToggleRow(
                        title = dreamShowMetricsTitle(language),
                        subtitle = dreamShowMetricsSub(language),
                        checked = config.showMetricsCard,
                        onCheckedChange = { checked -> onUpdateConfig { it.copy(showMetricsCard = checked) } }
                    )
                    HorizontalDivider(color = colorScheme.outlineVariant.copy(alpha = 0.4f))

                    DreamToggleRow(
                        title = dreamShowWeeklyTitle(language),
                        subtitle = dreamShowWeeklySub(language),
                        checked = config.showWeeklyCardOnLargeScreen,
                        onCheckedChange = { checked -> onUpdateConfig { it.copy(showWeeklyCardOnLargeScreen = checked) } }
                    )
                    HorizontalDivider(color = colorScheme.outlineVariant.copy(alpha = 0.4f))

                    DreamToggleRow(
                        title = dreamShowSecondsTitle(language),
                        subtitle = dreamShowSecondsSub(language),
                        checked = config.showSeconds,
                        onCheckedChange = { checked -> onUpdateConfig { it.copy(showSeconds = checked) } }
                    )
                    HorizontalDivider(color = colorScheme.outlineVariant.copy(alpha = 0.4f))

                    DreamToggleRow(
                        title = dreamRotateCitiesTitle(language),
                        subtitle = dreamRotateCitiesSub(language),
                        checked = config.rotateSavedCities,
                        onCheckedChange = { checked -> onUpdateConfig { it.copy(rotateSavedCities = checked) } }
                    )
                    HorizontalDivider(color = colorScheme.outlineVariant.copy(alpha = 0.4f))

                    DreamToggleRow(
                        title = dreamBurnInTitle(language),
                        subtitle = dreamBurnInSub(language),
                        checked = config.burnInShiftEnabled,
                        onCheckedChange = { checked -> onUpdateConfig { it.copy(burnInShiftEnabled = checked) } }
                    )
                    HorizontalDivider(color = colorScheme.outlineVariant.copy(alpha = 0.4f))

                    DreamToggleRow(
                        title = dreamInteractiveTitle(language),
                        subtitle = dreamInteractiveSub(language),
                        checked = config.interactiveMode,
                        onCheckedChange = { checked -> onUpdateConfig { it.copy(interactiveMode = checked) } }
                    )
                }
            }

            // ================= 4. 有効化ガイド =================
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = colorScheme.secondaryContainer.copy(alpha = 0.55f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Info,
                        contentDescription = null,
                        tint = colorScheme.onSecondaryContainer,
                        modifier = Modifier
                            .padding(top = 2.dp)
                            .size(20.dp)
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = dreamGuideTitle(language),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = colorScheme.onSecondaryContainer
                        )
                        Text(
                            text = dreamGuideBody(language),
                            style = MaterialTheme.typography.bodySmall,
                            color = colorScheme.onSecondaryContainer.copy(alpha = 0.90f),
                            lineHeight = 18.sp
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

@Composable
private fun DreamToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

// ============================= 10 言語ローカライズ =============================

private fun dreamTitleText(lang: AppLanguage): String = when (lang) {
    AppLanguage.JAPANESE -> "スクリーンセーバー (DayDream)"
    AppLanguage.KOREAN -> "화면 보호기 (DayDream)"
    AppLanguage.ENGLISH -> "Screen Saver (DayDream)"
    AppLanguage.SIMPLIFIED_CHINESE -> "屏保 (DayDream)"
    AppLanguage.TRADITIONAL_CHINESE -> "螢幕保護程式 (DayDream)"
    AppLanguage.SPANISH -> "Protector de pantalla (DayDream)"
    AppLanguage.FRENCH -> "Économiseur d'écran (DayDream)"
    AppLanguage.PORTUGUESE -> "Protetor de tela (DayDream)"
    AppLanguage.RUSSIAN -> "Заставка (DayDream)"
    AppLanguage.VIETNAMESE -> "Trình bảo vệ màn hình (DayDream)"
}

private tailrec fun Context.findDreamHostActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findDreamHostActivity()
    else -> null
}

private fun dreamPreviewTitleText(lang: AppLanguage): String = when (lang) {
    AppLanguage.JAPANESE -> "ライブプレビュー（メイン画面連動）"
    AppLanguage.KOREAN -> "라이브 미리보기 (메인 화면 연동)"
    AppLanguage.ENGLISH -> "Live Preview (Synced with Main Screen)"
    AppLanguage.SIMPLIFIED_CHINESE -> "实时预览（与主屏外观同步）"
    AppLanguage.TRADITIONAL_CHINESE -> "即時預覽（與主畫面同步）"
    AppLanguage.SPANISH -> "Vista previa en vivo"
    AppLanguage.FRENCH -> "Aperçu en direct"
    AppLanguage.PORTUGUESE -> "Prévia ao vivo"
    AppLanguage.RUSSIAN -> "Живой предпросмотр"
    AppLanguage.VIETNAMESE -> "Xem trước trực tiếp"
}

private fun dreamLandscapeChip(lang: AppLanguage): String = when (lang) {
    AppLanguage.JAPANESE -> "横向き / タブレット"
    AppLanguage.KOREAN -> "가로 / 태블릿"
    AppLanguage.ENGLISH -> "Landscape / Tablet"
    AppLanguage.SIMPLIFIED_CHINESE -> "横屏 / 平板"
    AppLanguage.TRADITIONAL_CHINESE -> "橫向 / 平板"
    AppLanguage.SPANISH -> "Horizontal"
    AppLanguage.FRENCH -> "Paysage"
    AppLanguage.PORTUGUESE -> "Paisagem"
    AppLanguage.RUSSIAN -> "Альбомная"
    AppLanguage.VIETNAMESE -> "Ngang / Tablet"
}

private fun dreamPortraitChip(lang: AppLanguage): String = when (lang) {
    AppLanguage.JAPANESE -> "縦向きスマホ"
    AppLanguage.KOREAN -> "세로 휴대폰"
    AppLanguage.ENGLISH -> "Portrait Phone"
    AppLanguage.SIMPLIFIED_CHINESE -> "竖屏手机"
    AppLanguage.TRADITIONAL_CHINESE -> "直向手機"
    AppLanguage.SPANISH -> "Vertical"
    AppLanguage.FRENCH -> "Portrait"
    AppLanguage.PORTUGUESE -> "Retrato"
    AppLanguage.RUSSIAN -> "Портретная"
    AppLanguage.VIETNAMESE -> "Dọc"
}

private fun dreamOpenOsSettingsBtnText(lang: AppLanguage): String = when (lang) {
    AppLanguage.JAPANESE -> "OS設定で有効化"
    AppLanguage.KOREAN -> "OS 설정에서 활성화"
    AppLanguage.ENGLISH -> "Enable in OS Settings"
    AppLanguage.SIMPLIFIED_CHINESE -> "前往系统屏保设置"
    AppLanguage.TRADITIONAL_CHINESE -> "前往系統螢幕保護設定"
    AppLanguage.SPANISH -> "Activar en ajustes"
    AppLanguage.FRENCH -> "Activer dans les paramètres"
    AppLanguage.PORTUGUESE -> "Ativar nos ajustes"
    AppLanguage.RUSSIAN -> "Включить в настройках"
    AppLanguage.VIETNAMESE -> "Bật trong cài đặt OS"
}

private fun dreamFullPreviewBtnText(lang: AppLanguage): String = when (lang) {
    AppLanguage.JAPANESE -> "全画面で確認"
    AppLanguage.KOREAN -> "전체 화면"
    AppLanguage.ENGLISH -> "Full Screen"
    AppLanguage.SIMPLIFIED_CHINESE -> "全屏预览"
    AppLanguage.TRADITIONAL_CHINESE -> "全螢幕預覽"
    AppLanguage.SPANISH -> "Pantalla completa"
    AppLanguage.FRENCH -> "Plein écran"
    AppLanguage.PORTUGUESE -> "Tela cheia"
    AppLanguage.RUSSIAN -> "На весь экран"
    AppLanguage.VIETNAMESE -> "Toàn màn hình"
}

private fun dreamStyleHeaderText(lang: AppLanguage): String = when (lang) {
    AppLanguage.JAPANESE -> "表示スタイル"
    AppLanguage.KOREAN -> "표시 스타일"
    AppLanguage.ENGLISH -> "Display Style"
    AppLanguage.SIMPLIFIED_CHINESE -> "显示风格"
    AppLanguage.TRADITIONAL_CHINESE -> "顯示風格"
    AppLanguage.SPANISH -> "Estilo de visualización"
    AppLanguage.FRENCH -> "Style d'affichage"
    AppLanguage.PORTUGUESE -> "Estilo de exibição"
    AppLanguage.RUSSIAN -> "Стиль отображения"
    AppLanguage.VIETNAMESE -> "Kiểu hiển thị"
}

private fun dreamContentHeaderText(lang: AppLanguage): String = when (lang) {
    AppLanguage.JAPANESE -> "表示項目＆動作設定"
    AppLanguage.KOREAN -> "표시 항목 및 동작 설정"
    AppLanguage.ENGLISH -> "Content & Behavior"
    AppLanguage.SIMPLIFIED_CHINESE -> "显示内容与行为设置"
    AppLanguage.TRADITIONAL_CHINESE -> "顯示內容與行為設定"
    AppLanguage.SPANISH -> "Contenido y comportamiento"
    AppLanguage.FRENCH -> "Contenu et comportement"
    AppLanguage.PORTUGUESE -> "Conteúdo e comportamento"
    AppLanguage.RUSSIAN -> "Содержимое и поведение"
    AppLanguage.VIETNAMESE -> "Nội dung & Hành vi"
}

private fun dreamShowHourlyTitle(lang: AppLanguage): String = when (lang) {
    AppLanguage.JAPANESE -> "時間別予報カード"
    AppLanguage.KOREAN -> "시간별 예보 카드"
    AppLanguage.ENGLISH -> "Hourly Forecast Card"
    AppLanguage.SIMPLIFIED_CHINESE -> "逐小时预报卡片"
    AppLanguage.TRADITIONAL_CHINESE -> "逐小時預報卡片"
    AppLanguage.SPANISH -> "Tarjeta por horas"
    AppLanguage.FRENCH -> "Carte prévisions horaires"
    AppLanguage.PORTUGUESE -> "Cartão por hora"
    AppLanguage.RUSSIAN -> "Карточка почасового прогноза"
    AppLanguage.VIETNAMESE -> "Thẻ dự báo theo giờ"
}

private fun dreamShowHourlySub(lang: AppLanguage): String = when (lang) {
    AppLanguage.JAPANESE -> "直近 5〜6 時間の気温と降水確率をフロストガラスカードで表示します"
    AppLanguage.KOREAN -> "향후 5~6시간 기온과 강수 확률을 프로스트 카드로 표시합니다"
    AppLanguage.ENGLISH -> "Shows the next 5–6 hours of temperatures and rain chance in a frosted glass card"
    AppLanguage.SIMPLIFIED_CHINESE -> "以毛玻璃卡片显示未来 5～6 小时的气温与降水概率"
    AppLanguage.TRADITIONAL_CHINESE -> "以毛玻璃卡片顯示未來 5～6 小時的氣溫與降雨機率"
    AppLanguage.SPANISH -> "Muestra las próximas 5–6 horas en una tarjeta de vidrio esmerilado"
    AppLanguage.FRENCH -> "Affiche les 5 à 6 prochaines heures dans une carte verre dépoli"
    AppLanguage.PORTUGUESE -> "Exibe as próximas 5–6 horas em um cartão de vidro fosco"
    AppLanguage.RUSSIAN -> "Показывает прогноз на 5–6 часов в карточке из матового стекла"
    AppLanguage.VIETNAMESE -> "Hiển thị nhiệt độ và xác suất mưa 5–6 giờ tới dạng thẻ kính mờ"
}

private fun dreamShowMetricsTitle(lang: AppLanguage): String = when (lang) {
    AppLanguage.JAPANESE -> "Bento タイル（風・湿度・UV・気圧・月齢など）"
    AppLanguage.KOREAN -> "Bento 타일 (바람·습도·UV·기압·달 위상 등)"
    AppLanguage.ENGLISH -> "Weather Bento Tiles (Wind, UV, AQI, Moon, etc.)"
    AppLanguage.SIMPLIFIED_CHINESE -> "Bento 瓷砖（风速·湿度·紫外线·气压·月相等）"
    AppLanguage.TRADITIONAL_CHINESE -> "Bento 磚塊（風速·濕度·紫外線·氣壓·月相等）"
    AppLanguage.SPANISH -> "Mosaicos Bento (Viento, humedad, UV, luna, etc.)"
    AppLanguage.FRENCH -> "Tuiles Bento (Vent, humidité, UV, lune, etc.)"
    AppLanguage.PORTUGUESE -> "Blocos Bento (Vento, umidade, UV, lua, etc.)"
    AppLanguage.RUSSIAN -> "Плитки Bento (Ветер, влажность, УФ, луна и др.)"
    AppLanguage.VIETNAMESE -> "Các ô Bento (Gió, độ ẩm, UV, tuần trăng...)"
}

private fun dreamShowMetricsSub(lang: AppLanguage): String = when (lang) {
    AppLanguage.JAPANESE -> "メイン画面とまったく同じ Material 3 Expressive 有機シェイプの Bento タイル群を表示します"
    AppLanguage.KOREAN -> "메인 화면과 동일한 Material 3 Expressive Bento 타일 전체를 표시합니다"
    AppLanguage.ENGLISH -> "Displays the exact same Material 3 Expressive Bento tiles as the main screen"
    AppLanguage.SIMPLIFIED_CHINESE -> "以与主屏幕完全相同的 Material 3 Expressive 造型展示所有天气 Bento 瓷砖"
    AppLanguage.TRADITIONAL_CHINESE -> "以與主畫面完全相同的 Material 3 Expressive 造型顯示所有天氣 Bento 磚塊"
    AppLanguage.SPANISH -> "Muestra exactamente los mismos mosaicos Bento que la pantalla principal"
    AppLanguage.FRENCH -> "Affiche exactement les mêmes tuiles Bento Material 3 Expressive que l'écran principal"
    AppLanguage.PORTUGUESE -> "Exibe exatamente os mesmos blocos Bento da tela principal"
    AppLanguage.RUSSIAN -> "Показывает те же плитки Bento Material 3 Expressive, что и на главном экране"
    AppLanguage.VIETNAMESE -> "Hiển thị đầy đủ các ô Bento Material 3 Expressive giống hệt màn hình chính"
}

private fun dreamShowWeeklyTitle(lang: AppLanguage): String = when (lang) {
    AppLanguage.JAPANESE -> "7日間週間予報カード"
    AppLanguage.KOREAN -> "7일 주간 예보 카드"
    AppLanguage.ENGLISH -> "7-Day Weekly Forecast Card"
    AppLanguage.SIMPLIFIED_CHINESE -> "7天周预报卡片"
    AppLanguage.TRADITIONAL_CHINESE -> "7天週預報卡片"
    AppLanguage.SPANISH -> "Tarjeta de pronóstico 7 días"
    AppLanguage.FRENCH -> "Carte prévisions 7 jours"
    AppLanguage.PORTUGUESE -> "Cartão de previsão 7 dias"
    AppLanguage.RUSSIAN -> "Карточка прогноза на 7 дней"
    AppLanguage.VIETNAMESE -> "Thẻ dự báo 7 ngày"
}

private fun dreamShowWeeklySub(lang: AppLanguage): String = when (lang) {
    AppLanguage.JAPANESE -> "メイン画面と同じ最高/最低気温グラフ付きの7日間予報を表示します"
    AppLanguage.KOREAN -> "메인 화면과 동일한 7일 예보 카드를 표시합니다"
    AppLanguage.ENGLISH -> "Shows the exact same 7-day forecast card with temperature graph as the main screen"
    AppLanguage.SIMPLIFIED_CHINESE -> "显示与主屏幕完全相同的 7 天温度曲线预报卡片"
    AppLanguage.TRADITIONAL_CHINESE -> "顯示與主畫面完全相同的 7 天溫度曲線預報卡片"
    AppLanguage.SPANISH -> "Muestra la misma tarjeta de 7 días con gráfica que la pantalla principal"
    AppLanguage.FRENCH -> "Affiche la même carte sur 7 jours avec courbe de températures que l'écran principal"
    AppLanguage.PORTUGUESE -> "Exibe o mesmo cartão de 7 dias com gráfico de temperatura da tela principal"
    AppLanguage.RUSSIAN -> "Показывает ту же карточку на 7 дней с графиком температур, что и на главном экране"
    AppLanguage.VIETNAMESE -> "Hiển thị thẻ dự báo 7 ngày có biểu đồ nhiệt độ giống hệt màn hình chính"
}

private fun dreamShowSecondsTitle(lang: AppLanguage): String = when (lang) {
    AppLanguage.JAPANESE -> "時計に秒を表示"
    AppLanguage.KOREAN -> "시계에 초 표시"
    AppLanguage.ENGLISH -> "Show Seconds on Clock"
    AppLanguage.SIMPLIFIED_CHINESE -> "时钟显示秒数"
    AppLanguage.TRADITIONAL_CHINESE -> "時鐘顯示秒數"
    AppLanguage.SPANISH -> "Mostrar segundos en el reloj"
    AppLanguage.FRENCH -> "Afficher les secondes"
    AppLanguage.PORTUGUESE -> "Mostrar segundos no relógio"
    AppLanguage.RUSSIAN -> "Показывать секунды"
    AppLanguage.VIETNAMESE -> "Hiển thị giây trên đồng hồ"
}

private fun dreamShowSecondsSub(lang: AppLanguage): String = when (lang) {
    AppLanguage.JAPANESE -> "HH:mm:ss 形式で秒までリアルタイム表示します"
    AppLanguage.KOREAN -> "HH:mm:ss 형식으로 초까지 실시간 표시합니다"
    AppLanguage.ENGLISH -> "Displays live HH:mm:ss time format"
    AppLanguage.SIMPLIFIED_CHINESE -> "以 HH:mm:ss 格式实时显示秒针"
    AppLanguage.TRADITIONAL_CHINESE -> "以 HH:mm:ss 格式即時顯示秒數"
    AppLanguage.SPANISH -> "Muestra la hora en formato HH:mm:ss"
    AppLanguage.FRENCH -> "Affiche l'heure au format HH:mm:ss"
    AppLanguage.PORTUGUESE -> "Exibe a hora no formato HH:mm:ss"
    AppLanguage.RUSSIAN -> "Отображает время в формате ЧЧ:ММ:СС"
    AppLanguage.VIETNAMESE -> "Hiển thị đồng hồ định dạng HH:mm:ss"
}

private fun dreamRotateCitiesTitle(lang: AppLanguage): String = when (lang) {
    AppLanguage.JAPANESE -> "登録都市を自動ローテーション"
    AppLanguage.KOREAN -> "저장된 도시 자동 순환"
    AppLanguage.ENGLISH -> "Auto-Rotate Saved Cities"
    AppLanguage.SIMPLIFIED_CHINESE -> "自动轮播已保存城市"
    AppLanguage.TRADITIONAL_CHINESE -> "自動輪播已儲存城市"
    AppLanguage.SPANISH -> "Rotar ciudades guardadas"
    AppLanguage.FRENCH -> "Alterner les villes enregistrées"
    AppLanguage.PORTUGUESE -> "Alternar cidades salvas"
    AppLanguage.RUSSIAN -> "Автосмена сохранённых городов"
    AppLanguage.VIETNAMESE -> "Tự động xoay vòng thành phố đã lưu"
}

private fun dreamRotateCitiesSub(lang: AppLanguage): String = when (lang) {
    AppLanguage.JAPANESE -> "複数都市を登録している場合、30秒ごとにクロスフェードで切り替えます"
    AppLanguage.KOREAN -> "여러 도시가 저장되어 있으면 30초마다 부드럽게 전환합니다"
    AppLanguage.ENGLISH -> "Smoothly cycles through your saved cities every 30 seconds"
    AppLanguage.SIMPLIFIED_CHINESE -> "保存多个城市时，每 30 秒平滑淡入淡出切换各地天气"
    AppLanguage.TRADITIONAL_CHINESE -> "儲存多個城市時，每 30 秒平滑切換各地天氣"
    AppLanguage.SPANISH -> "Cambia suavemente entre tus ciudades guardadas cada 30 segundos"
    AppLanguage.FRENCH -> "Passe doucement d'une ville enregistrée à l'autre toutes les 30 s"
    AppLanguage.PORTUGUESE -> "Alterna suavemente entre as cidades salvas a cada 30 segundos"
    AppLanguage.RUSSIAN -> "Плавно переключает сохранённые города каждые 30 секунд"
    AppLanguage.VIETNAMESE -> "Chuyển mượt giữa các thành phố đã lưu mỗi 30 giây"
}

private fun dreamBurnInTitle(lang: AppLanguage): String = when (lang) {
    AppLanguage.JAPANESE -> "OLED 焼き付き防止ピクセルシフト"
    AppLanguage.KOREAN -> "OLED 번인 방지 픽셀 시프트"
    AppLanguage.ENGLISH -> "OLED Burn-in Pixel Shift"
    AppLanguage.SIMPLIFIED_CHINESE -> "OLED 防烧屏像素微移"
    AppLanguage.TRADITIONAL_CHINESE -> "OLED 防烙印像素微移"
    AppLanguage.SPANISH -> "Desplazamiento anti-quemado OLED"
    AppLanguage.FRENCH -> "Décalage anti-brûlure OLED"
    AppLanguage.PORTUGUESE -> "Deslocamento anti-burn-in OLED"
    AppLanguage.RUSSIAN -> "Сдвиг пикселей (защита OLED)"
    AppLanguage.VIETNAMESE -> "Dịch điểm ảnh chống lưu ảnh OLED"
}

private fun dreamBurnInSub(lang: AppLanguage): String = when (lang) {
    AppLanguage.JAPANESE -> "60秒ごとに画面全体を ±6dp ゆっくり移動させ長時間充電時の焼き付きを防ぎます"
    AppLanguage.KOREAN -> "60초마다 화면 전체를 ±6dp 천천히 이동해 장시간 충전 시 번인을 방지합니다"
    AppLanguage.ENGLISH -> "Gently drifts content by ±6dp every 60 seconds to prevent overnight OLED burn-in"
    AppLanguage.SIMPLIFIED_CHINESE -> "每 60 秒缓慢微移 ±6dp，防止整夜充电时 OLED 烧屏"
    AppLanguage.TRADITIONAL_CHINESE -> "每 60 秒緩慢微移 ±6dp，防止整夜充電時 OLED 烙印"
    AppLanguage.SPANISH -> "Desplaza suavemente ±6dp cada 60 s para proteger pantallas OLED"
    AppLanguage.FRENCH -> "Décale doucement de ±6dp toutes les 60 s pour protéger l'écran OLED"
    AppLanguage.PORTUGUESE -> "Desloca suavemente ±6dp a cada 60 s para proteger a tela OLED"
    AppLanguage.RUSSIAN -> "Плавно сдвигает контент на ±6dp каждые 60 с для защиты OLED"
    AppLanguage.VIETNAMESE -> "Nhẹ nhàng dịch ±6dp mỗi 60 giây để bảo vệ màn hình OLED khi sạc đêm"
}

private fun dreamInteractiveTitle(lang: AppLanguage): String = when (lang) {
    AppLanguage.JAPANESE -> "インタラクティブ操作モード"
    AppLanguage.KOREAN -> "인터랙티브 조작 모드"
    AppLanguage.ENGLISH -> "Interactive Controls Mode"
    AppLanguage.SIMPLIFIED_CHINESE -> "交互操作模式"
    AppLanguage.TRADITIONAL_CHINESE -> "互動操作模式"
    AppLanguage.SPANISH -> "Modo interactivo"
    AppLanguage.FRENCH -> "Mode interactif"
    AppLanguage.PORTUGUESE -> "Modo interativo"
    AppLanguage.RUSSIAN -> "Интерактивный режим"
    AppLanguage.VIETNAMESE -> "Chế độ tương tác"
}

private fun dreamInteractiveSub(lang: AppLanguage): String = when (lang) {
    AppLanguage.JAPANESE -> "OFF: 画面タップで即終了（OS標準）／ ON: 右上ボタンで都市切替・更新・終了が可能"
    AppLanguage.KOREAN -> "OFF: 탭하여 즉시 종료(OS 표준) / ON: 우측 상단 버튼으로 도시 전환·새로고침·종료"
    AppLanguage.ENGLISH -> "OFF: Any tap exits immediately (OS default) • ON: Shows top-right city switch, refresh & close controls"
    AppLanguage.SIMPLIFIED_CHINESE -> "关闭：轻触任意位置即退出（系统默认）／ 开启：右上角显示切换城市、刷新与退出按钮"
    AppLanguage.TRADITIONAL_CHINESE -> "關閉：輕觸任意位置即退出（系統預設）／ 開啟：右上角顯示切換城市、重新整理與退出按鈕"
    AppLanguage.SPANISH -> "OFF: Tocar cierra al instante • ON: Muestra botones para cambiar ciudad, actualizar y cerrar"
    AppLanguage.FRENCH -> "OFF : Un toucher quitte aussitôt • ON : Affiche les boutons ville, actualiser et fermer"
    AppLanguage.PORTUGUESE -> "OFF: Tocar encerra na hora • ON: Mostra botões de cidade, atualizar e fechar"
    AppLanguage.RUSSIAN -> "ВЫКЛ: касание сразу закрывает • ВКЛ: кнопки смены города, обновления и выхода"
    AppLanguage.VIETNAMESE -> "TẮT: Chạm để thoát ngay • BẬT: Hiện nút đổi thành phố, làm mới & đóng"
}

private fun dreamGuideTitle(lang: AppLanguage): String = when (lang) {
    AppLanguage.JAPANESE -> "スクリーンセーバーの有効化手順"
    AppLanguage.KOREAN -> "화면 보호기 설정 방법"
    AppLanguage.ENGLISH -> "How to Enable Screen Saver"
    AppLanguage.SIMPLIFIED_CHINESE -> "如何启用屏保"
    AppLanguage.TRADITIONAL_CHINESE -> "如何啟用螢幕保護程式"
    AppLanguage.SPANISH -> "Cómo activar el protector"
    AppLanguage.FRENCH -> "Comment activer l'économiseur"
    AppLanguage.PORTUGUESE -> "Como ativar o protetor de tela"
    AppLanguage.RUSSIAN -> "Как включить заставку"
    AppLanguage.VIETNAMESE -> "Cách bật trình bảo vệ màn hình"
}

private fun dreamGuideBody(lang: AppLanguage): String = when (lang) {
    AppLanguage.JAPANESE -> "上の「OS設定で有効化」をタップし、Android の「スクリーンセーバー」一覧から本アプリを選択してください。充電中・ドック接続中（Pixel Tablet ハブモード含む）にメイン画面と同じライブ天気画面が自動表示されます。"
    AppLanguage.KOREAN -> "위의 'OS 설정에서 활성화'를 눌러 Android 화면 보호기 목록에서 본 앱을 선택하면 충전·독 거치 시 라이브 날씨 화면이 자동 표시됩니다."
    AppLanguage.ENGLISH -> "Tap 'Enable in OS Settings' above and select Weather from Android's Screen Saver list. Works automatically while charging, docked, or in Pixel Tablet Hub Mode."
    AppLanguage.SIMPLIFIED_CHINESE -> "点击上方「前往系统屏保设置」并在列表中选择本应用，即可在充电或连接底座（含 Pixel Tablet 底座模式）时自动显示动态天气屏保。"
    AppLanguage.TRADITIONAL_CHINESE -> "點擊上方「前往系統螢幕保護設定」並選擇本應用，即可在充電或連接底座時自動顯示動態天氣屏保。"
    AppLanguage.SPANISH -> "Pulsa 'Activar en ajustes' y elige Weather en la lista de protectores de pantalla de Android para activarlo al cargar o en base."
    AppLanguage.FRENCH -> "Appuyez sur « Activer dans les paramètres » puis sélectionnez Weather dans la liste Android (compatible charge et mode Hub Pixel Tablet)."
    AppLanguage.PORTUGUESE -> "Toque em 'Ativar nos ajustes' e selecione Weather na lista de protetores de tela do Android para usar ao carregar ou no dock."
    AppLanguage.RUSSIAN -> "Нажмите «Включить в настройках» и выберите Weather в списке заставок Android для запуска во время зарядки или на док-станции."
    AppLanguage.VIETNAMESE -> "Nhấn 'Bật trong cài đặt OS' và chọn Weather trong danh sách trình bảo vệ màn hình Android khi sạc hoặc gắn đế."
}

private fun dreamSimPresetLabel(id: String, lang: AppLanguage): String = when (id) {
    "live" -> when (lang) {
        AppLanguage.JAPANESE -> "現在の天気"
        AppLanguage.KOREAN -> "현재 날씨"
        AppLanguage.SIMPLIFIED_CHINESE -> "当前天气"
        AppLanguage.TRADITIONAL_CHINESE -> "目前天氣"
        AppLanguage.ENGLISH -> "Live"
        AppLanguage.SPANISH -> "Actual"
        AppLanguage.FRENCH -> "Actuel"
        AppLanguage.PORTUGUESE -> "Atual"
        AppLanguage.RUSSIAN -> "Сейчас"
        AppLanguage.VIETNAMESE -> "Hiện tại"
    }
    "clear" -> when (lang) {
        AppLanguage.JAPANESE -> "快晴"
        AppLanguage.KOREAN -> "맑음"
        AppLanguage.SIMPLIFIED_CHINESE -> "晴天"
        AppLanguage.TRADITIONAL_CHINESE -> "晴天"
        AppLanguage.ENGLISH -> "Clear"
        AppLanguage.SPANISH -> "Despejado"
        AppLanguage.FRENCH -> "Clair"
        AppLanguage.PORTUGUESE -> "Limpo"
        AppLanguage.RUSSIAN -> "Ясно"
        AppLanguage.VIETNAMESE -> "Quang"
    }
    "cloudy" -> when (lang) {
        AppLanguage.JAPANESE -> "曇り"
        AppLanguage.KOREAN -> "흐림"
        AppLanguage.SIMPLIFIED_CHINESE -> "多云"
        AppLanguage.TRADITIONAL_CHINESE -> "陰天"
        AppLanguage.ENGLISH -> "Cloudy"
        AppLanguage.SPANISH -> "Nublado"
        AppLanguage.FRENCH -> "Nuageux"
        AppLanguage.PORTUGUESE -> "Nublado"
        AppLanguage.RUSSIAN -> "Облачно"
        AppLanguage.VIETNAMESE -> "Nhiều mây"
    }
    "rain" -> when (lang) {
        AppLanguage.JAPANESE -> "雨"
        AppLanguage.KOREAN -> "비"
        AppLanguage.SIMPLIFIED_CHINESE -> "下雨"
        AppLanguage.TRADITIONAL_CHINESE -> "下雨"
        AppLanguage.ENGLISH -> "Rain"
        AppLanguage.SPANISH -> "Lluvia"
        AppLanguage.FRENCH -> "Pluie"
        AppLanguage.PORTUGUESE -> "Chuva"
        AppLanguage.RUSSIAN -> "Дождь"
        AppLanguage.VIETNAMESE -> "Mưa"
    }
    "thunder" -> when (lang) {
        AppLanguage.JAPANESE -> "雷雨"
        AppLanguage.KOREAN -> "뇌우"
        AppLanguage.SIMPLIFIED_CHINESE -> "雷暴"
        AppLanguage.TRADITIONAL_CHINESE -> "雷雨"
        AppLanguage.ENGLISH -> "Storm"
        AppLanguage.SPANISH -> "Tormenta"
        AppLanguage.FRENCH -> "Orage"
        AppLanguage.PORTUGUESE -> "Tempestade"
        AppLanguage.RUSSIAN -> "Гроза"
        AppLanguage.VIETNAMESE -> "Giông"
    }
    "snow" -> when (lang) {
        AppLanguage.JAPANESE -> "雪"
        AppLanguage.KOREAN -> "눈"
        AppLanguage.SIMPLIFIED_CHINESE -> "下雪"
        AppLanguage.TRADITIONAL_CHINESE -> "下雪"
        AppLanguage.ENGLISH -> "Snow"
        AppLanguage.SPANISH -> "Nieve"
        AppLanguage.FRENCH -> "Neige"
        AppLanguage.PORTUGUESE -> "Neve"
        AppLanguage.RUSSIAN -> "Снег"
        AppLanguage.VIETNAMESE -> "Tuyết"
    }
    else -> when (lang) {
        AppLanguage.JAPANESE -> "夜空"
        AppLanguage.KOREAN -> "밤하늘"
        AppLanguage.SIMPLIFIED_CHINESE -> "夜晚"
        AppLanguage.TRADITIONAL_CHINESE -> "夜晚"
        AppLanguage.ENGLISH -> "Night"
        AppLanguage.SPANISH -> "Noche"
        AppLanguage.FRENCH -> "Nuit"
        AppLanguage.PORTUGUESE -> "Noite"
        AppLanguage.RUSSIAN -> "Ночь"
        AppLanguage.VIETNAMESE -> "Đêm"
    }
}
