package com.expressiveaether.app.ui.screens

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import com.expressiveaether.app.data.WeatherBackgroundUpdateManager
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import androidx.activity.compose.BackHandler
import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.ui.graphics.graphicsLayer
import kotlinx.coroutines.CancellationException
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.expressiveaether.app.BuildConfig
import com.expressiveaether.app.data.*
import com.expressiveaether.app.theme.AccentColorMode
import com.expressiveaether.app.theme.ExpressiveWeatherTheme
import com.expressiveaether.app.theme.LocalDarkTheme
import com.expressiveaether.app.theme.MaterialYouHarmonizer
import com.expressiveaether.app.theme.ThemeMode
import com.expressiveaether.app.theme.ThemePreset
import com.expressiveaether.app.ui.components.AppUpdateFlow
import com.expressiveaether.app.ui.components.BentoCardType
import com.expressiveaether.app.ui.components.MoonPhaseDisc
import com.expressiveaether.app.ui.haptics.ExpressiveHapticPattern
import com.expressiveaether.app.ui.haptics.LocalExpressiveHaptics
import kotlinx.coroutines.launch

private enum class SettingsPaneCategory(val sectionKey: String) {
    GENERAL(SettingsDataHolder.SECTION_GENERAL),
    APPEARANCE(SettingsDataHolder.SECTION_APPEARANCE),
    SOURCES(SettingsDataHolder.SECTION_SOURCES),
    APP_INFO("app_info"),
    DEBUG(SettingsDataHolder.SECTION_DEBUG)
}

/**
 * 完全に一から再設計した本格 Material 3 Expressive (M3E) 仕様の設定画面。
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    weather: WeatherData?,
    language: AppLanguage,
    temperatureUnit: TemperatureUnit,
    windSpeedUnit: WindSpeedUnit = WindSpeedUnit.FOLLOW_LANGUAGE,
    weatherUpdateInterval: WeatherUpdateInterval = WeatherUpdateInterval.DEFAULT,
    weatherAdaptiveThemeEnabled: Boolean = true,
    themePreset: ThemePreset = ThemePreset.WEATHER,
    themeMode: ThemeMode = ThemeMode.WEATHER,
    isFrostedGlassEnabled: Boolean = true,
    frostedGlassOpacity: Float = 0.72f,
    hiddenBentoCards: Set<BentoCardType> = emptySet(),
    isHomeHourlyVisible: Boolean = true,
    isHomeWeeklyVisible: Boolean = true,
    isHomeRadarVisible: Boolean = true,
    accentColorMode: AccentColorMode = AccentColorMode.CLASSIC_VIVID,
    isColorfulShapesEnabled: Boolean = accentColorMode.isColorful,
    hapticIntensity: HapticIntensity = HapticIntensity.STANDARD,
    isWeatherHapticsEnabled: Boolean = true,
    isRadarDebugZoomEnabled: Boolean = false,
    isRadarDebugSourceEnabled: Boolean = true,
    isShowAllJapanRadarLayersEnabled: Boolean = false,
    isWindRadarEnabled: Boolean = true,
    isAmbientSoundEnabled: Boolean = false,
    isAqiMapEnabled: Boolean = true,
    isAiWeatherSummaryEnabled: Boolean = false,
    isLiveAlertNotificationEnabled: Boolean = true,
    alertNotificationThreshold: AlertNotificationThreshold = AlertNotificationThreshold.DEFAULT,
    isMorningBriefingEnabled: Boolean = false,
    morningBriefingTimeMinutes: Int = 7 * 60,
    isKikikuruTestEnabled: Boolean = false,
    isNwsTestEnabled: Boolean = false,
    isGdacsTestEnabled: Boolean = false,
    isGdacsAlertsEnabled: Boolean = false,
    isWmoAlertsEnabled: Boolean = true,
    isWmoAlwaysEnabled: Boolean = false,
    isWmoTestEnabled: Boolean = false,
    isMeteoAlarmAlertsEnabled: Boolean = true,
    isMeteoAlarmTestEnabled: Boolean = false,
    precipitationDemoStatus: RainStatus? = null,
    initialSection: String = SettingsDataHolder.SECTION_ALL,
    onToggleWeatherAdaptiveTheme: () -> Unit,
    onSelectThemePreset: (ThemePreset) -> Unit = {},
    onSelectThemeMode: (ThemeMode) -> Unit = {},
    onToggleFrostedGlass: (Boolean) -> Unit = {},
    onChangeFrostedGlassOpacity: (Float) -> Unit = {},
    onToggleBentoCardVisibility: (BentoCardType) -> Unit = {},
    onToggleHomeHourly: (Boolean) -> Unit = {},
    onToggleHomeWeekly: (Boolean) -> Unit = {},
    onToggleHomeRadar: (Boolean) -> Unit = {},
    onSelectAccentColorMode: (AccentColorMode) -> Unit = {},
    onToggleColorfulShapes: (Boolean) -> Unit = {},
    onSelectHapticIntensity: (HapticIntensity) -> Unit = {},
    onToggleWeatherHaptics: (Boolean) -> Unit = {},
    onToggleRadarDebugZoom: (Boolean) -> Unit = {},
    onToggleRadarDebugSource: (Boolean) -> Unit = {},
    onToggleShowAllJapanRadarLayers: (Boolean) -> Unit = {},
    onToggleWindRadar: (Boolean) -> Unit = {},
    onToggleAmbientSound: (Boolean) -> Unit = {},
    onToggleAqiMap: (Boolean) -> Unit = {},
    onToggleAiWeatherSummary: (Boolean) -> Unit = {},
    onToggleLiveAlertNotification: (Boolean) -> Unit = {},
    onSelectAlertNotificationThreshold: (AlertNotificationThreshold) -> Unit = {},
    onToggleMorningBriefing: (Boolean) -> Unit = {},
    onSelectMorningBriefingTime: (Int) -> Unit = {},
    onToggleKikikuruTest: (Boolean) -> Unit = {},
    onToggleNwsTest: (Boolean) -> Unit = {},
    onToggleGdacsTest: (Boolean) -> Unit = {},
    onToggleGdacsAlerts: (Boolean) -> Unit = {},
    onToggleWmoAlerts: (Boolean) -> Unit = {},
    onToggleWmoAlways: (Boolean) -> Unit = {},
    onToggleWmoTest: (Boolean) -> Unit = {},
    onToggleMeteoAlarmAlerts: (Boolean) -> Unit = {},
    onToggleMeteoAlarmTest: (Boolean) -> Unit = {},
    onCyclePrecipitationDemo: () -> Unit = {},
    onClearPrecipitationDemo: () -> Unit = {},
    onToggleTemperatureUnit: () -> Unit,
    onSelectWindSpeedUnit: (WindSpeedUnit) -> Unit = {},
    onSelectWeatherUpdateInterval: (WeatherUpdateInterval) -> Unit = {},
    onSelectLanguage: (AppLanguage) -> Unit,
    onSelectPreviewCondition: ((WeatherCondition?, Boolean?) -> Unit)? = null,
    onClearCache: (() -> Unit)? = null,
    onForceRefresh: (() -> Unit)? = null,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var currentHapticIntensity by remember(hapticIntensity) { mutableStateOf(hapticIntensity) }
    var currentWeatherHaptics by remember(isWeatherHapticsEnabled) { mutableStateOf(isWeatherHapticsEnabled) }
    var currentPreset by remember(themePreset) { mutableStateOf(themePreset) }
    var currentThemeMode by remember(themeMode) { mutableStateOf(themeMode) }
    var currentRadarDebugZoom by remember(isRadarDebugZoomEnabled) { mutableStateOf(isRadarDebugZoomEnabled) }
    var currentRadarDebugSource by remember(isRadarDebugSourceEnabled) { mutableStateOf(isRadarDebugSourceEnabled) }
    var currentShowAllJapanRadarLayers by remember(isShowAllJapanRadarLayersEnabled) { mutableStateOf(isShowAllJapanRadarLayersEnabled) }
    var currentLiveAlertNotification by remember(isLiveAlertNotificationEnabled) { mutableStateOf(isLiveAlertNotificationEnabled) }
    var currentThreshold by remember(alertNotificationThreshold) { mutableStateOf(alertNotificationThreshold) }
    var currentMorningBriefing by remember(isMorningBriefingEnabled) { mutableStateOf(isMorningBriefingEnabled) }
    var currentBriefingTimeMinutes by remember(morningBriefingTimeMinutes) { mutableStateOf(morningBriefingTimeMinutes) }
    val briefingTimeLabel = remember(currentBriefingTimeMinutes) {
        val cal = java.util.Calendar.getInstance().apply {
            set(java.util.Calendar.HOUR_OF_DAY, currentBriefingTimeMinutes / 60)
            set(java.util.Calendar.MINUTE, currentBriefingTimeMinutes % 60)
        }
        java.text.DateFormat.getTimeInstance(java.text.DateFormat.SHORT).format(cal.time)
    }
    var currentKikikuruTest by remember(isKikikuruTestEnabled) { mutableStateOf(isKikikuruTestEnabled) }
    var currentNwsTest by remember(isNwsTestEnabled) { mutableStateOf(isNwsTestEnabled) }
    var currentGdacsTest by remember(isGdacsTestEnabled) { mutableStateOf(isGdacsTestEnabled) }
    var currentGdacsAlerts by remember(isGdacsAlertsEnabled) { mutableStateOf(isGdacsAlertsEnabled) }
    var currentWmoAlerts by remember(isWmoAlertsEnabled) { mutableStateOf(isWmoAlertsEnabled) }
    var currentWmoAlways by remember(isWmoAlwaysEnabled) { mutableStateOf(isWmoAlwaysEnabled) }
    var currentWmoTest by remember(isWmoTestEnabled) { mutableStateOf(isWmoTestEnabled) }
    var currentMeteoAlarmAlerts by remember(isMeteoAlarmAlertsEnabled) { mutableStateOf(isMeteoAlarmAlertsEnabled) }
    var currentMeteoAlarmTest by remember(isMeteoAlarmTestEnabled) { mutableStateOf(isMeteoAlarmTestEnabled) }
    val isSystemDark = isSystemInDarkTheme()
    val isDark = ThemeMode.resolveIsDark(
        themeMode = currentThemeMode,
        isDay = weather?.isDay ?: true,
        isSystemDark = isSystemDark
    )
    val condition = weather?.condition ?: WeatherCondition.CLEAR

    var currentAdaptiveTheme by remember(currentPreset) { mutableStateOf(currentPreset == ThemePreset.WEATHER) }
    var currentFrostedGlass by remember(isFrostedGlassEnabled) { mutableStateOf(isFrostedGlassEnabled) }
    var currentFrostedOpacity by remember(frostedGlassOpacity) { mutableFloatStateOf(frostedGlassOpacity) }
    var currentHiddenBentoCards by remember(hiddenBentoCards) { mutableStateOf(hiddenBentoCards) }
    var currentHomeHourlyVisible by remember(isHomeHourlyVisible) { mutableStateOf(isHomeHourlyVisible) }
    var currentHomeWeeklyVisible by remember(isHomeWeeklyVisible) { mutableStateOf(isHomeWeeklyVisible) }
    var currentHomeRadarVisible by remember(isHomeRadarVisible) { mutableStateOf(isHomeRadarVisible) }
    var currentAccentColorMode by remember(accentColorMode) { mutableStateOf(accentColorMode) }
    var currentColorfulShapes by remember(isColorfulShapesEnabled) { mutableStateOf(isColorfulShapesEnabled) }
    var currentUnit by remember(temperatureUnit) { mutableStateOf(temperatureUnit) }
    var currentWindUnit by remember(windSpeedUnit) { mutableStateOf(windSpeedUnit) }
    var currentWeatherUpdateInterval by remember(weatherUpdateInterval) { mutableStateOf(weatherUpdateInterval) }
    var currentLang by remember(language) { mutableStateOf(language) }

    var showTempUnitDialog by rememberSaveable { mutableStateOf(false) }
    var showWindUnitDialog by rememberSaveable { mutableStateOf(false) }
    var showWeatherUpdateIntervalDialog by rememberSaveable { mutableStateOf(false) }
    var showThresholdDialog by rememberSaveable { mutableStateOf(false) }
    var showBriefingTimePicker by rememberSaveable { mutableStateOf(false) }
    var showDataProviderDialog by rememberSaveable { mutableStateOf(false) }
    var showDataSourcesDialog by rememberSaveable { mutableStateOf(false) }
    var showLicenseDialog by rememberSaveable { mutableStateOf(false) }
    var showClearCacheDialog by rememberSaveable { mutableStateOf(false) }
    var showSimulationDialog by rememberSaveable { mutableStateOf(false) }
    var showMoonSimulationDialog by rememberSaveable { mutableStateOf(false) }
    var showHapticIntensityDialog by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        MoonPhaseSimulator.ensureLoaded(context)
    }
    val simulatedMoonPhase by MoonPhaseSimulator.overridePhaseFraction.collectAsState()
    val simulatedMoonSouthern by MoonPhaseSimulator.overrideSouthernHemisphere.collectAsState()
    var showBgLocationDisclosureDialog by rememberSaveable { mutableStateOf(false) }
    val isDirectSubPageLaunch = initialSection == SettingsDataHolder.SECTION_LANGUAGE ||
        initialSection == "language" ||
        initialSection == "app_info" ||
        initialSection == "experimental"
    var currentSubPage by rememberSaveable(initialSection) {
        mutableStateOf<String?>(
            when (initialSection) {
                SettingsDataHolder.SECTION_LANGUAGE, "language" -> "language"
                "app_info" -> "app_info"
                "experimental" -> "experimental"
                else -> null
            }
        )
    }
    val handleSubPageBack: () -> Unit = {
        if (isDirectSubPageLaunch) {
            onBack()
        } else {
            currentSubPage = null
        }
    }
    val prefs = remember(context) {
        context.getSharedPreferences("expressive_weather_prefs", android.content.Context.MODE_PRIVATE)
    }
    var isDebugUnlocked by remember {
        mutableStateOf(prefs.getBoolean("debug_settings_unlocked", false))
    }
    DisposableEffect(Unit) {
        val listener = android.content.SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
            if (key == "debug_settings_unlocked") {
                isDebugUnlocked = prefs.getBoolean("debug_settings_unlocked", false)
            }
        }
        prefs.registerOnSharedPreferenceChangeListener(listener)
        onDispose {
            prefs.unregisterOnSharedPreferenceChangeListener(listener)
        }
    }

    // バックグラウンド位置情報とバッテリー最適化状態の動的監視
    val lifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    var hasBgLocation by remember { mutableStateOf(false) }
    var isBatteryIgnored by remember { mutableStateOf(false) }

    val refreshPermissionStates = remember(context) {
        {
            val provider = CurrentLocationProvider(context)
            hasBgLocation = provider.hasBackgroundLocationPermission()
            isBatteryIgnored = provider.isBatteryOptimizationIgnored()
        }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
            if (event == androidx.lifecycle.Lifecycle.Event.ON_RESUME) {
                refreshPermissionStates()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        refreshPermissionStates()
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    // アプリ情報（アプリ名、バージョン名、ビルド番号、アプリアイコン）の動的取得
    val packageInfo = remember(context) {
        try {
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
                context.packageManager.getPackageInfo(
                    context.packageName,
                    android.content.pm.PackageManager.PackageInfoFlags.of(0)
                )
            } else {
                @Suppress("DEPRECATION")
                context.packageManager.getPackageInfo(context.packageName, 0)
            }
        } catch (e: Exception) {
            null
        }
    }

    val appName = currentLang.strings.appName

    val versionName = remember(packageInfo) {
        packageInfo?.versionName ?: "0.1.1"
    }

    val versionCode = remember(packageInfo) {
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.P) {
            packageInfo?.longVersionCode?.toString() ?: "1"
        } else {
            @Suppress("DEPRECATION")
            packageInfo?.versionCode?.toString() ?: "1"
        }
    }

    val appIconBitmap: ImageBitmap? = remember(context) {
        try {
            val drawable = context.packageManager.getApplicationIcon(context.packageName)
            val width = drawable.intrinsicWidth.takeIf { it > 0 } ?: 144
            val height = drawable.intrinsicHeight.takeIf { it > 0 } ?: 144
            val bitmap = android.graphics.Bitmap.createBitmap(
                width,
                height,
                android.graphics.Bitmap.Config.ARGB_8888
            )
            val canvas = android.graphics.Canvas(bitmap)
            drawable.setBounds(0, 0, canvas.width, canvas.height)
            drawable.draw(canvas)
            bitmap.asImageBitmap()
        } catch (e: Exception) {
            null
        }
    }

    val radarRepo = remember { RadarRepository.getInstance(context) }
    var currentRadarSourceMode by remember { mutableStateOf(radarRepo.getSourceMode()) }
    var showRadarSourceDialog by remember { mutableStateOf(false) }

    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior(rememberTopAppBarState())

    ExpressiveWeatherTheme(
        darkTheme = isDark,
        weatherCondition = if (currentPreset == ThemePreset.WEATHER) condition else null,
        weatherAdaptiveColor = currentPreset == ThemePreset.WEATHER,
        themePreset = currentPreset,
        accentColorMode = currentAccentColorMode,
        language = currentLang
    ) {
        val expressHaptics = LocalExpressiveHaptics.current
        CompositionLocalProvider(
            LocalAppLanguage provides currentLang,
            LocalAppStrings provides currentLang.strings
        ) {
            val strings = LocalAppStrings.current
            val colorScheme = MaterialTheme.colorScheme

            // 各カテゴリの中身を共通セクションブロックとして定義し、スマホ1ペインとタブレット2ペインで共有
            val renderAppearanceSection: @Composable () -> Unit = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                        // --- テーマカラー ---
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = when (currentLang) {
                                    AppLanguage.JAPANESE -> "テーマカラー"
                                    AppLanguage.KOREAN -> "테마 색상"
                                    AppLanguage.SIMPLIFIED_CHINESE -> "主题配色"
                                    AppLanguage.TRADITIONAL_CHINESE -> "主題配色"
                                    AppLanguage.ENGLISH -> "Theme Color"
                                    AppLanguage.SPANISH -> "Color del tema"
                                    AppLanguage.FRENCH -> "Couleur du thème"
                                    AppLanguage.PORTUGUESE -> "Cor do tema"
                                    AppLanguage.RUSSIAN -> "Цвет темы"
                                    AppLanguage.VIETNAMESE -> "Màu chủ đề"
                                },
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = colorScheme.primary,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )

                            Android15CardGroup {
                                // 1. 【1番上】デバイスのテーマカラーに追従（デフォルトでオン）
                                Android15SettingsCard(
                                    title = when (currentLang) {
                                        AppLanguage.JAPANESE -> "デバイスのテーマカラーに追従"
                                        AppLanguage.KOREAN -> "기기 테마 색상 따르기"
                                        AppLanguage.SIMPLIFIED_CHINESE -> "跟随系统动态取色"
                                        AppLanguage.TRADITIONAL_CHINESE -> "跟隨系統動態取色"
                                        AppLanguage.ENGLISH -> "Follow Device Theme Color"
                                        AppLanguage.SPANISH -> "Seguir el color del dispositivo"
                                        AppLanguage.FRENCH -> "Suivre la couleur de l'appareil"
                                        AppLanguage.PORTUGUESE -> "Seguir cor do tema do dispositivo"
                                        AppLanguage.RUSSIAN -> "Цвет темы устройства"
                                        AppLanguage.VIETNAMESE -> "Theo màu chủ đề thiết bị"
                                    },
                                    subtitle = if (currentPreset == ThemePreset.SYSTEM) {
                                        when (currentLang) {
                                            AppLanguage.JAPANESE -> "端末の壁紙とMaterial Youの配色に連動中"
                                            AppLanguage.KOREAN -> "기기 배경화면과 Material You 색상에 연동 중"
                                            AppLanguage.SIMPLIFIED_CHINESE -> "已联动设备壁纸与 Material You 动态调色盘"
                                            AppLanguage.TRADITIONAL_CHINESE -> "已聯動設備桌布與 Material You 動態調色盤"
                                            AppLanguage.ENGLISH -> "Matches device wallpaper via Material You"
                                            AppLanguage.SPANISH -> "Sincronizado con el fondo mediante Material You"
                                            AppLanguage.FRENCH -> "Assorti au fond d'écran via Material You"
                                            AppLanguage.PORTUGUESE -> "Sincronizado com o papel de parede via Material You"
                                            AppLanguage.RUSSIAN -> "Подстраивается под обои через Material You"
                                            AppLanguage.VIETNAMESE -> "Đồng bộ với hình nền qua Material You"
                                        }
                                    } else {
                                        when (currentLang) {
                                            AppLanguage.JAPANESE -> "オフ (カスタム配色または天気連動を使用)"
                                            AppLanguage.KOREAN -> "꺼짐 (사용자 지정 색상 또는 날씨 연동 사용)"
                                            AppLanguage.SIMPLIFIED_CHINESE -> "已关闭 (使用自定义配色或天气联动)"
                                            AppLanguage.TRADITIONAL_CHINESE -> "已關閉 (使用自訂配色或天氣聯動)"
                                            AppLanguage.ENGLISH -> "Off (Using custom or weather adaptive color)"
                                            AppLanguage.SPANISH -> "Desactivado (usando color personalizado o del clima)"
                                            AppLanguage.FRENCH -> "Désactivé (couleur personnalisée ou météo)"
                                            AppLanguage.PORTUGUESE -> "Desativado (usando cor personalizada ou do clima)"
                                            AppLanguage.RUSSIAN -> "Выкл. (используется свой или погодный цвет)"
                                            AppLanguage.VIETNAMESE -> "Tắt (đang dùng màu tùy chỉnh hoặc theo thời tiết)"
                                        }
                                    },
                                    icon = Icons.Rounded.Palette,
                                    iconBackgroundColor = if (currentPreset == ThemePreset.SYSTEM) colorScheme.primaryContainer else colorScheme.surfaceContainerHighest,
                                    iconTintColor = if (currentPreset == ThemePreset.SYSTEM) colorScheme.onPrimaryContainer else colorScheme.onSurfaceVariant,
                                    position = ConnectedCardPosition.Top,
                                    trailing = {
                                        Switch(
                                            checked = currentPreset == ThemePreset.SYSTEM,
                                            onCheckedChange = { checked ->
                                                expressHaptics.toggle(checked)
                                                if (checked) {
                                                    currentPreset = ThemePreset.SYSTEM
                                                    currentAdaptiveTheme = false
                                                    onSelectThemePreset(ThemePreset.SYSTEM)
                                                } else {
                                                    currentPreset = ThemePreset.WEATHER
                                                    currentAdaptiveTheme = true
                                                    onSelectThemePreset(ThemePreset.WEATHER)
                                                }
                                            }
                                        )
                                    },
                                    onClick = {
                                        val nextSystem = currentPreset != ThemePreset.SYSTEM
                                        expressHaptics.toggle(nextSystem)
                                        if (nextSystem) {
                                            currentPreset = ThemePreset.SYSTEM
                                            currentAdaptiveTheme = false
                                            onSelectThemePreset(ThemePreset.SYSTEM)
                                        } else {
                                            currentPreset = ThemePreset.WEATHER
                                            currentAdaptiveTheme = true
                                            onSelectThemePreset(ThemePreset.WEATHER)
                                        }
                                    }
                                )

                                // 2. 天気連動トグルカード
                                Android15SettingsCard(
                                    title = when (currentLang) {
                                        AppLanguage.JAPANESE -> "天気連動"
                                        AppLanguage.KOREAN -> "날씨 연동"
                                        AppLanguage.SIMPLIFIED_CHINESE -> "天气动态联动"
                                        AppLanguage.TRADITIONAL_CHINESE -> "天氣動態聯動"
                                        AppLanguage.ENGLISH -> "Weather Adaptive"
                                        AppLanguage.SPANISH -> "Adaptado al clima"
                                        AppLanguage.FRENCH -> "Adapté à la météo"
                                        AppLanguage.PORTUGUESE -> "Adaptável ao clima"
                                        AppLanguage.RUSSIAN -> "Адаптация к погоде"
                                        AppLanguage.VIETNAMESE -> "Thích ứng theo thời tiết"
                                    },
                                    subtitle = if (currentPreset == ThemePreset.WEATHER) {
                                        when (currentLang) {
                                            AppLanguage.JAPANESE -> "天候に合わせて自動で色が変化"
                                            AppLanguage.KOREAN -> "날씨에 따라 색상이 자동으로 변경됩니다"
                                            AppLanguage.SIMPLIFIED_CHINESE -> "根据实时天气自动调整色彩"
                                            AppLanguage.TRADITIONAL_CHINESE -> "根據即時天氣自動調整色彩"
                                            AppLanguage.ENGLISH -> "Dynamic colors adapt to weather"
                                            AppLanguage.SPANISH -> "Los colores dinámicos se adaptan al clima"
                                            AppLanguage.FRENCH -> "Les couleurs s'adaptent à la météo"
                                            AppLanguage.PORTUGUESE -> "Cores dinâmicas se adaptam ao clima"
                                            AppLanguage.RUSSIAN -> "Динамические цвета меняются с погодой"
                                            AppLanguage.VIETNAMESE -> "Màu sắc tự động thay đổi theo thời tiết"
                                        }
                                    } else if (currentPreset == ThemePreset.SYSTEM) {
                                        when (currentLang) {
                                            AppLanguage.JAPANESE -> "オフ (デバイスのテーマカラーを使用中)"
                                            AppLanguage.KOREAN -> "꺼짐 (기기 테마 색상 사용 중)"
                                            AppLanguage.SIMPLIFIED_CHINESE -> "已关闭 (正在使用系统主题色彩)"
                                            AppLanguage.TRADITIONAL_CHINESE -> "已關閉 (正在使用系統主題色彩)"
                                            AppLanguage.ENGLISH -> "Off (Device theme color active)"
                                            AppLanguage.SPANISH -> "Desactivado (color del dispositivo activo)"
                                            AppLanguage.FRENCH -> "Désactivé (couleur de l'appareil active)"
                                            AppLanguage.PORTUGUESE -> "Desativado (cor do dispositivo ativa)"
                                            AppLanguage.RUSSIAN -> "Выкл. (активен цвет устройства)"
                                            AppLanguage.VIETNAMESE -> "Tắt (đang dùng màu chủ đề thiết bị)"
                                        }
                                    } else {
                                        when (currentLang) {
                                            AppLanguage.JAPANESE -> "固定カラー: ${currentPreset.displayName(currentLang)}"
                                            AppLanguage.KOREAN -> "고정 색상: ${currentPreset.displayName(currentLang)}"
                                            AppLanguage.SIMPLIFIED_CHINESE -> "固定配色: ${currentPreset.displayName(currentLang)}"
                                            AppLanguage.TRADITIONAL_CHINESE -> "固定配色: ${currentPreset.displayName(currentLang)}"
                                            AppLanguage.ENGLISH -> "Fixed: ${currentPreset.displayName(currentLang)}"
                                            AppLanguage.SPANISH -> "Fijo: ${currentPreset.displayName(currentLang)}"
                                            AppLanguage.FRENCH -> "Fixe : ${currentPreset.displayName(currentLang)}"
                                            AppLanguage.PORTUGUESE -> "Fixo: ${currentPreset.displayName(currentLang)}"
                                            AppLanguage.RUSSIAN -> "Фиксированный: ${currentPreset.displayName(currentLang)}"
                                            AppLanguage.VIETNAMESE -> "Cố định: ${currentPreset.displayName(currentLang)}"
                                        }
                                    },
                                    icon = Icons.Rounded.WbSunny,
                                    iconBackgroundColor = if (currentPreset == ThemePreset.WEATHER) colorScheme.primaryContainer else colorScheme.surfaceContainerHighest,
                                    iconTintColor = if (currentPreset == ThemePreset.WEATHER) colorScheme.onPrimaryContainer else colorScheme.onSurfaceVariant,
                                    position = ConnectedCardPosition.Bottom,
                                    trailing = {
                                        Switch(
                                            checked = currentPreset == ThemePreset.WEATHER,
                                            onCheckedChange = { checked ->
                                                expressHaptics.toggle(checked)
                                                if (checked) {
                                                    currentPreset = ThemePreset.WEATHER
                                                    currentAdaptiveTheme = true
                                                    onSelectThemePreset(ThemePreset.WEATHER)
                                                } else {
                                                    currentPreset = ThemePreset.SKY_OCEAN
                                                    currentAdaptiveTheme = false
                                                    onSelectThemePreset(ThemePreset.SKY_OCEAN)
                                                }
                                            }
                                        )
                                    },
                                    onClick = {
                                        val nextWeather = currentPreset != ThemePreset.WEATHER
                                        expressHaptics.toggle(nextWeather)
                                        if (nextWeather) {
                                            currentPreset = ThemePreset.WEATHER
                                            currentAdaptiveTheme = true
                                            onSelectThemePreset(ThemePreset.WEATHER)
                                        } else {
                                            currentPreset = ThemePreset.SKY_OCEAN
                                            currentAdaptiveTheme = false
                                            onSelectThemePreset(ThemePreset.SKY_OCEAN)
                                        }
                                    }
                                )
                            }

                            // デバイス連動・天気連動のどちらもオフの時のみ、横にスクロール可能なカラー選択画面がぬるっと展開
                            AnimatedVisibility(
                                visible = currentPreset != ThemePreset.SYSTEM && currentPreset != ThemePreset.WEATHER,
                                enter = expandVertically(
                                    animationSpec = tween(durationMillis = 280, easing = FastOutSlowInEasing)
                                ) + fadeIn(
                                    animationSpec = tween(durationMillis = 200)
                                ),
                                exit = shrinkVertically(
                                    animationSpec = tween(durationMillis = 240, easing = FastOutLinearInEasing)
                                ) + fadeOut(
                                    animationSpec = tween(durationMillis = 180)
                                )
                            ) {
                                ThemePresetHorizontalPicker(
                                    currentPreset = currentPreset,
                                    language = currentLang,
                                    onSelectPreset = { preset ->
                                        currentPreset = preset
                                        currentAdaptiveTheme = false
                                        onSelectThemePreset(preset)
                                    }
                                )
                            }
                        }

                        // --- ダークモード ---
                        DarkModeToggleSection(
                            currentThemeMode = currentThemeMode,
                            isDark = isDark,
                            language = currentLang,
                            onSelectThemeMode = { mode ->
                                currentThemeMode = mode
                                onSelectThemeMode(mode)
                            }
                        )

                        // --- 視覚効果 (フロスト背景効果・透明度スライダー・アクセントカラー 3モード) ---
                        VisualEffectsSettingsSection(
                            isFrostedGlassEnabled = currentFrostedGlass,
                            frostedGlassOpacity = currentFrostedOpacity,
                            currentAccentColorMode = currentAccentColorMode,
                            language = currentLang,
                            onToggleFrostedGlass = { checked ->
                                currentFrostedGlass = checked
                                onToggleFrostedGlass(checked)
                            },
                            onChangeFrostedGlassOpacity = { opacity ->
                                currentFrostedOpacity = opacity
                                onChangeFrostedGlassOpacity(opacity)
                            },
                            onSelectAccentColorMode = { mode ->
                                currentAccentColorMode = mode
                                currentColorfulShapes = mode.isColorful
                                onSelectAccentColorMode(mode)
                            }
                        )

                        // --- ホーム画面の表示項目 (#21) ---
                        HomeItemsVisibilitySection(
                            language = currentLang,
                            isHomeHourlyVisible = currentHomeHourlyVisible,
                            isHomeWeeklyVisible = currentHomeWeeklyVisible,
                            isHomeRadarVisible = currentHomeRadarVisible,
                            hiddenBentoCards = currentHiddenBentoCards,
                            onToggleHomeHourly = { visible ->
                                currentHomeHourlyVisible = visible
                                onToggleHomeHourly(visible)
                            },
                            onToggleHomeWeekly = { visible ->
                                currentHomeWeeklyVisible = visible
                                onToggleHomeWeekly(visible)
                            },
                            onToggleHomeRadar = { visible ->
                                currentHomeRadarVisible = visible
                                onToggleHomeRadar(visible)
                            },
                            onToggleBentoCard = { card ->
                                currentHiddenBentoCards = if (card in currentHiddenBentoCards) {
                                    currentHiddenBentoCards - card
                                } else {
                                    currentHiddenBentoCards + card
                                }
                                onToggleBentoCardVisibility(card)
                            }
                        )
                }
            }

            // ================= 2a. 試験的機能一覧サブ画面 (Experimental Features Sub-Page) =================
            val renderExperimentalSubScreen: @Composable (
                onBackSubPage: () -> Unit,
                embeddedInPane: Boolean
            ) -> Unit = { onBackSubPage, embeddedInPane ->
                ExperimentalFeaturesScreen(
                    weather = weather,
                    language = currentLang,
                    isWindRadarEnabled = isWindRadarEnabled,
                    isAmbientSoundEnabled = isAmbientSoundEnabled,
                    isAqiMapEnabled = isAqiMapEnabled,
                    isAiWeatherSummaryEnabled = isAiWeatherSummaryEnabled,
                    onToggleWindRadar = onToggleWindRadar,
                    onToggleAmbientSound = onToggleAmbientSound,
                    onToggleAqiMap = onToggleAqiMap,
                    onToggleAiWeatherSummary = onToggleAiWeatherSummary,
                    onBack = onBackSubPage,
                    embeddedInPane = embeddedInPane
                )
            }

            // ================= 2. 一般設定と単位 (General Preferences & Units) =================
            val renderGeneralSection: @Composable (
                onOpenLanguage: () -> Unit,
                onOpenExperimental: () -> Unit,
                onOpenAppInfo: () -> Unit,
                showAppInfoCard: Boolean
            ) -> Unit = { onOpenLanguage, onOpenExperimental, onOpenAppInfo, showAppInfoCard ->
                val expandChildEnter = expandVertically(
                    animationSpec = tween(durationMillis = 240, easing = FastOutSlowInEasing)
                ) + fadeIn(animationSpec = tween(durationMillis = 180))
                val collapseChildExit = shrinkVertically(
                    animationSpec = tween(durationMillis = 200, easing = FastOutLinearInEasing)
                ) + fadeOut(animationSpec = tween(durationMillis = 140))

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // --- 1. 言語と単位 ---
                    SettingsSectionGroup(
                        title = when (currentLang) {
                            AppLanguage.JAPANESE -> "言語と単位"
                            AppLanguage.KOREAN -> "언어 및 단위"
                            AppLanguage.SIMPLIFIED_CHINESE -> "语言与单位"
                            AppLanguage.TRADITIONAL_CHINESE -> "語言與單位"
                            AppLanguage.ENGLISH -> "Language & Units"
                            AppLanguage.SPANISH -> "Idioma y unidades"
                            AppLanguage.FRENCH -> "Langue et unités"
                            AppLanguage.PORTUGUESE -> "Idioma e unidades"
                            AppLanguage.RUSSIAN -> "Язык и единицы измерения"
                            AppLanguage.VIETNAMESE -> "Ngôn ngữ & Đơn vị"
                        }
                    ) {
                        // 1. 言語を変更
                        Android15SettingsCard(
                            title = strings.changeLanguageTitle,
                            subtitle = currentLang.displayName,
                            icon = Icons.Rounded.Translate,
                            iconBackgroundColor = colorScheme.primaryContainer,
                            iconTintColor = colorScheme.onPrimaryContainer,
                            position = ConnectedCardPosition.Top,
                            trailing = {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                    contentDescription = null,
                                    tint = colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                                )
                            },
                            onClick = onOpenLanguage
                        )

                        // 2. 気温の単位
                        Android15SettingsCard(
                            title = strings.tempUnitTitle,
                            subtitle = if (currentUnit == TemperatureUnit.CELSIUS) {
                                when (currentLang) {
                                    AppLanguage.JAPANESE -> "摂氏 (°C)"
                                    AppLanguage.KOREAN -> "섭씨 (°C)"
                                    AppLanguage.SIMPLIFIED_CHINESE -> "摄氏度 (°C)"
                                    AppLanguage.TRADITIONAL_CHINESE -> "攝氏度 (°C)"
                                    AppLanguage.ENGLISH -> "Celsius (°C)"
                                    AppLanguage.SPANISH -> "Celsius (°C)"
                                    AppLanguage.FRENCH -> "Celsius (°C)"
                                    AppLanguage.PORTUGUESE -> "Celsius (°C)"
                                    AppLanguage.RUSSIAN -> "Цельсий (°C)"
                                    AppLanguage.VIETNAMESE -> "Độ C (°C)"
                                }
                            } else {
                                when (currentLang) {
                                    AppLanguage.JAPANESE -> "華氏 (°F)"
                                    AppLanguage.KOREAN -> "화씨 (°F)"
                                    AppLanguage.SIMPLIFIED_CHINESE -> "华氏度 (°F)"
                                    AppLanguage.TRADITIONAL_CHINESE -> "華氏度 (°F)"
                                    AppLanguage.ENGLISH -> "Fahrenheit (°F)"
                                    AppLanguage.SPANISH -> "Fahrenheit (°F)"
                                    AppLanguage.FRENCH -> "Fahrenheit (°F)"
                                    AppLanguage.PORTUGUESE -> "Fahrenheit (°F)"
                                    AppLanguage.RUSSIAN -> "Фаренгейт (°F)"
                                    AppLanguage.VIETNAMESE -> "Độ F (°F)"
                                }
                            },
                            icon = Icons.Rounded.DeviceThermostat,
                            iconBackgroundColor = colorScheme.secondaryContainer,
                            iconTintColor = colorScheme.onSecondaryContainer,
                            position = ConnectedCardPosition.Middle,
                            onClick = { showTempUnitDialog = true }
                        )

                        // 3. 風速の単位
                        Android15SettingsCard(
                            title = strings.windSpeedUnitTitle,
                            subtitle = when (currentWindUnit) {
                                WindSpeedUnit.FOLLOW_LANGUAGE -> when (currentLang) {
                                    AppLanguage.JAPANESE -> "言語連動 (Auto)"
                                    AppLanguage.KOREAN -> "언어 설정 따름 (자동)"
                                    AppLanguage.SIMPLIFIED_CHINESE -> "跟随语言 (自动)"
                                    AppLanguage.TRADITIONAL_CHINESE -> "跟隨語言 (自動)"
                                    AppLanguage.ENGLISH -> "Auto (Follow Language)"
                                    AppLanguage.SPANISH -> "Automático (según idioma)"
                                    AppLanguage.FRENCH -> "Auto (selon la langue)"
                                    AppLanguage.PORTUGUESE -> "Automático (seguir idioma)"
                                    AppLanguage.RUSSIAN -> "Авто (по языку)"
                                    AppLanguage.VIETNAMESE -> "Tự động (theo ngôn ngữ)"
                                }
                                WindSpeedUnit.MS -> "m/s"
                                WindSpeedUnit.KMH -> "km/h"
                                WindSpeedUnit.MPH -> "mph"
                            },
                            icon = Icons.Rounded.Air,
                            iconBackgroundColor = colorScheme.tertiaryContainer,
                            iconTintColor = colorScheme.onTertiaryContainer,
                            position = ConnectedCardPosition.Bottom,
                            onClick = { showWindUnitDialog = true }
                        )
                    }

                    // --- 2. 自動更新と権限 ---
                    SettingsSectionGroup(
                        title = when (currentLang) {
                            AppLanguage.JAPANESE -> "自動更新と権限"
                            AppLanguage.KOREAN -> "자동 업데이트 및 권한"
                            AppLanguage.SIMPLIFIED_CHINESE -> "自动更新与权限"
                            AppLanguage.TRADITIONAL_CHINESE -> "自動更新與權限"
                            AppLanguage.ENGLISH -> "Auto-Update & Permissions"
                            AppLanguage.SPANISH -> "Actualización y permisos"
                            AppLanguage.FRENCH -> "Mises à jour et autorisations"
                            AppLanguage.PORTUGUESE -> "Atualização e permissões"
                            AppLanguage.RUSSIAN -> "Автообновление и разрешения"
                            AppLanguage.VIETNAMESE -> "Tự động cập nhật & Quyền"
                        }
                    ) {
                        // 4. 天気の自動更新頻度 (Weather Update Frequency)
                        val lastUpdateMs = remember { WeatherBackgroundUpdateManager.getInstance(context).getLastUpdateTime() }
                        val lastUpdateCity = remember { WeatherBackgroundUpdateManager.getInstance(context).getLastUpdateCity() }
                        val timeFormatter = remember { SimpleDateFormat("HH:mm", Locale.getDefault()) }
                        val lastSyncStr = if (lastUpdateMs > 0L) {
                            val timeStr = timeFormatter.format(Date(lastUpdateMs))
                            val cityPart = if (!lastUpdateCity.isNullOrBlank()) " ($lastUpdateCity)" else ""
                            when (currentLang) {
                                AppLanguage.JAPANESE -> " • 前回同期: $timeStr$cityPart"
                                AppLanguage.KOREAN -> " • 마지막 동기화: $timeStr$cityPart"
                                AppLanguage.SIMPLIFIED_CHINESE -> " • 上次同步: $timeStr$cityPart"
                                AppLanguage.TRADITIONAL_CHINESE -> " • 上次同步: $timeStr$cityPart"
                                AppLanguage.ENGLISH -> " • Last sync: $timeStr$cityPart"
                                AppLanguage.SPANISH -> " • Última sinc.: $timeStr$cityPart"
                                AppLanguage.FRENCH -> " • Dernière synchro : $timeStr$cityPart"
                                AppLanguage.PORTUGUESE -> " • Última sinc.: $timeStr$cityPart"
                                AppLanguage.RUSSIAN -> " • Посл. синхр.: $timeStr$cityPart"
                                AppLanguage.VIETNAMESE -> " • Đồng bộ gần nhất: $timeStr$cityPart"
                            }
                        } else ""

                        Android15SettingsCard(
                            title = when (currentLang) {
                                AppLanguage.JAPANESE -> "天気の自動更新頻度"
                                AppLanguage.KOREAN -> "날씨 자동 업데이트 주기"
                                AppLanguage.SIMPLIFIED_CHINESE -> "天气自动刷新频率"
                                AppLanguage.TRADITIONAL_CHINESE -> "天氣自動重新整理頻率"
                                AppLanguage.ENGLISH -> "Weather Update Frequency"
                                AppLanguage.SPANISH -> "Frecuencia de actualización"
                                AppLanguage.FRENCH -> "Fréquence de mise à jour"
                                AppLanguage.PORTUGUESE -> "Frequência de atualização"
                                AppLanguage.RUSSIAN -> "Частота обновления"
                                AppLanguage.VIETNAMESE -> "Tần suất cập nhật thời tiết"
                            },
                            subtitle = "${currentWeatherUpdateInterval.getLabel(currentLang)}$lastSyncStr・" + when (currentLang) {
                                AppLanguage.JAPANESE -> "現在地の天気とウィジェットをバックグラウンドで自動同期"
                                AppLanguage.KOREAN -> "백그라운드에서 현재 위치 날씨와 위젯을 자동 동기화"
                                AppLanguage.SIMPLIFIED_CHINESE -> "在后台自动同步当前位置天气与桌面微件"
                                AppLanguage.TRADITIONAL_CHINESE -> "在後台自動同步目前位置天氣與桌面小工具"
                                AppLanguage.ENGLISH -> "Automatically syncs current location weather and widgets in background"
                                AppLanguage.SPANISH -> "Sincroniza automáticamente el clima actual y los widgets en segundo plano"
                                AppLanguage.FRENCH -> "Synchronise automatiquement la météo actuelle et les widgets en arrière-plan"
                                AppLanguage.PORTUGUESE -> "Sincroniza automaticamente o clima atual e os widgets em segundo plano"
                                AppLanguage.RUSSIAN -> "Автоматически обновляет погоду и виджеты в фоне"
                                AppLanguage.VIETNAMESE -> "Tự động đồng bộ thời tiết vị trí hiện tại và tiện ích trong nền"
                            },
                            icon = Icons.Rounded.Update,
                            iconBackgroundColor = colorScheme.primaryContainer,
                            iconTintColor = colorScheme.onPrimaryContainer,
                            position = ConnectedCardPosition.Top,
                            trailing = {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                    contentDescription = null,
                                    tint = colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                                    modifier = Modifier.size(20.dp)
                                )
                            },
                            onClick = { showWeatherUpdateIntervalDialog = true }
                        )

                        // 5. 位置情報の常時取得（常に許可）
                        Android15SettingsCard(
                            title = when (currentLang) {
                                AppLanguage.JAPANESE -> "位置情報の常時取得（常に許可）"
                                AppLanguage.KOREAN -> "백그라운드 위치 접근 (항상 허용)"
                                AppLanguage.SIMPLIFIED_CHINESE -> "后台位置信息（始终允许）"
                                AppLanguage.TRADITIONAL_CHINESE -> "後台位置資訊（始終允許）"
                                AppLanguage.ENGLISH -> "Background Location (Always Allow)"
                                AppLanguage.SPANISH -> "Ubicación en segundo plano (Siempre)"
                                AppLanguage.FRENCH -> "Position en arrière-plan (Toujours)"
                                AppLanguage.PORTUGUESE -> "Localização em segundo plano (Sempre)"
                                AppLanguage.RUSSIAN -> "Геолокация в фоне (Всегда)"
                                AppLanguage.VIETNAMESE -> "Vị trí trong nền (Luôn cho phép)"
                            },
                            subtitle = when (currentLang) {
                                AppLanguage.JAPANESE -> if (hasBgLocation) "バックグラウンドで移動先の警報をリアルタイム監視中" else "バックグラウンド監視には「常に許可」が必要です。タップして設定"
                                AppLanguage.KOREAN -> if (hasBgLocation) "백그라운드에서 이동 위치의 경보를 실시간 모니터링 중" else "백그라운드 모니터링에는 '항상 허용'이 필요합니다. 탭하여 설정"
                                AppLanguage.SIMPLIFIED_CHINESE -> if (hasBgLocation) "在后台实时监测移动目的地的预警" else "需要「始终允许」位置信息以在后台监测预警。点击设置"
                                AppLanguage.TRADITIONAL_CHINESE -> if (hasBgLocation) "在後台即時監測移動目的地的預警" else "需要「始終允許」位置資訊以在後台監測預警。點擊設定"
                                AppLanguage.ENGLISH -> if (hasBgLocation) "Monitoring current location alerts in background" else "Requires 'Allow all the time' for background monitoring. Tap to configure"
                                AppLanguage.SPANISH -> if (hasBgLocation) "Monitoreando alertas de ubicación en segundo plano" else "Requiere «Permitir siempre» para monitoreo en segundo plano. Toca para configurar"
                                AppLanguage.FRENCH -> if (hasBgLocation) "Surveillance des alertes de position en arrière-plan" else "Nécessite « Toujours autoriser » en arrière-plan. Appuyez pour configurer"
                                AppLanguage.PORTUGUESE -> if (hasBgLocation) "Monitorando alertas da localização em segundo plano" else "Requer «Permitir sempre» para monitoramento em segundo plano. Toque para configurar"
                                AppLanguage.RUSSIAN -> if (hasBgLocation) "Отслеживание оповещений для текущего места в фоне" else "Требуется «Разрешать всегда» для фонового мониторинга. Нажмите для настройки"
                                AppLanguage.VIETNAMESE -> if (hasBgLocation) "Đang theo dõi cảnh báo theo vị trí hiện tại trong nền" else "Cần quyền «Luôn cho phép» để theo dõi trong nền. Chạm để cài đặt"
                            },
                            icon = Icons.Rounded.LocationOn,
                            iconBackgroundColor = if (hasBgLocation) colorScheme.primaryContainer else colorScheme.tertiaryContainer,
                            iconTintColor = if (hasBgLocation) colorScheme.onPrimaryContainer else colorScheme.onTertiaryContainer,
                            position = ConnectedCardPosition.Middle,
                            trailing = {
                                if (hasBgLocation) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = Icons.Rounded.CheckCircle,
                                            contentDescription = null,
                                            tint = Color(0xFF388E3C),
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = when (currentLang) {
                                                AppLanguage.JAPANESE -> "常に許可"
                                                AppLanguage.KOREAN -> "항상 허용"
                                                AppLanguage.SIMPLIFIED_CHINESE -> "已始终允许"
                                                AppLanguage.TRADITIONAL_CHINESE -> "已始終允許"
                                                AppLanguage.ENGLISH -> "Always"
                                                AppLanguage.SPANISH -> "Siempre"
                                                AppLanguage.FRENCH -> "Toujours"
                                                AppLanguage.PORTUGUESE -> "Sempre"
                                                AppLanguage.RUSSIAN -> "Всегда"
                                                AppLanguage.VIETNAMESE -> "Luôn bật"
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = Color(0xFF388E3C)
                                        )
                                    }
                                } else {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = when (currentLang) {
                                                AppLanguage.JAPANESE -> "設定する"
                                                AppLanguage.KOREAN -> "설정하기"
                                                AppLanguage.SIMPLIFIED_CHINESE -> "前往设置"
                                                AppLanguage.TRADITIONAL_CHINESE -> "前往設定"
                                                AppLanguage.ENGLISH -> "Configure"
                                                AppLanguage.SPANISH -> "Configurar"
                                                AppLanguage.FRENCH -> "Configurer"
                                                AppLanguage.PORTUGUESE -> "Configurar"
                                                AppLanguage.RUSSIAN -> "Настроить"
                                                AppLanguage.VIETNAMESE -> "Cài đặt"
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = colorScheme.primary
                                        )
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                            contentDescription = null,
                                            tint = colorScheme.primary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            },
                            onClick = {
                                if (hasBgLocation) {
                                    CurrentLocationProvider.openAppLocationSettings(context)
                                } else {
                                    showBgLocationDisclosureDialog = true
                                }
                            }
                        )

                        // 6. バッテリー設定ガイド（バックグラウンド監視）
                        val allowDirectBatteryExemption = BuildConfig.ALLOW_BATTERY_OPTIMIZATION_REQUEST_DIALOG
                        Android15SettingsCard(
                            title = when (currentLang) {
                                AppLanguage.JAPANESE -> if (allowDirectBatteryExemption) "バッテリー制限の解除" else "バッテリー設定（任意）"
                                AppLanguage.KOREAN -> if (allowDirectBatteryExemption) "배터리 최적화 해제" else "배터리 설정 (선택)"
                                AppLanguage.SIMPLIFIED_CHINESE -> if (allowDirectBatteryExemption) "解除电池优化限制" else "电池设置（可选）"
                                AppLanguage.TRADITIONAL_CHINESE -> if (allowDirectBatteryExemption) "解除電池最佳化限制" else "電池設定（可選）"
                                AppLanguage.ENGLISH -> if (allowDirectBatteryExemption) "Battery Optimization Exemption" else "Battery Settings (Optional)"
                                AppLanguage.SPANISH -> if (allowDirectBatteryExemption) "Exención de optimización de batería" else "Ajustes de batería (Opcional)"
                                AppLanguage.FRENCH -> if (allowDirectBatteryExemption) "Exemption d'optimisation batterie" else "Paramètres de batterie (Optionnel)"
                                AppLanguage.PORTUGUESE -> if (allowDirectBatteryExemption) "Isenção de otimização de bateria" else "Configurações de bateria (Opcional)"
                                AppLanguage.RUSSIAN -> if (allowDirectBatteryExemption) "Исключение оптимизации батареи" else "Настройки батареи (Необязательно)"
                                AppLanguage.VIETNAMESE -> if (allowDirectBatteryExemption) "Tắt tối ưu hóa pin" else "Cài đặt pin (Tùy chọn)"
                            },
                            subtitle = when (currentLang) {
                                AppLanguage.JAPANESE -> if (isBatteryIgnored) "制限なし（バックグラウンド監視が停止されません）" else "Androidのアプリ設定からバックグラウンド動作を確認できます"
                                AppLanguage.KOREAN -> if (isBatteryIgnored) "제한 없음 (백그라운드 모니터링이 중단되지 않습니다)" else "Android 앱 설정에서 백그라운드 배터리 설정을 확인할 수 있습니다"
                                AppLanguage.SIMPLIFIED_CHINESE -> if (isBatteryIgnored) "无限制（后台监测不会被系统中断）" else "可在 Android 应用设置中检查后台电池策略"
                                AppLanguage.TRADITIONAL_CHINESE -> if (isBatteryIgnored) "無限制（後台監測不會被系統中斷）" else "可在 Android 應用程式設定中檢查後台電池策略"
                                AppLanguage.ENGLISH -> if (isBatteryIgnored) "Unrestricted (Background monitoring won't be killed)" else "Open Android app settings to review background battery preferences"
                                AppLanguage.SPANISH -> if (isBatteryIgnored) "Sin restricciones (el monitoreo en segundo plano no se detendrá)" else "Abre los ajustes de Android para revisar el uso de batería en segundo plano"
                                AppLanguage.FRENCH -> if (isBatteryIgnored) "Sans restriction (la surveillance en arrière-plan reste active)" else "Ouvrez les paramètres Android pour vérifier la batterie en arrière-plan"
                                AppLanguage.PORTUGUESE -> if (isBatteryIgnored) "Sem restrições (o monitoramento em segundo plano não será interrompido)" else "Abra as configurações do Android para revisar a bateria em segundo plano"
                                AppLanguage.RUSSIAN -> if (isBatteryIgnored) "Без ограничений (фоновый мониторинг не будет остановлен)" else "Откройте настройки Android для проверки работы батареи в фоне"
                                AppLanguage.VIETNAMESE -> if (isBatteryIgnored) "Không hạn chế (theo dõi trong nền sẽ không bị ngắt)" else "Mở cài đặt ứng dụng Android để kiểm tra tùy chọn pin trong nền"
                            },
                            icon = Icons.Rounded.BatteryChargingFull,
                            iconBackgroundColor = when {
                                isBatteryIgnored -> colorScheme.primaryContainer
                                allowDirectBatteryExemption -> colorScheme.errorContainer.copy(alpha = 0.5f)
                                else -> colorScheme.surfaceContainerHighest
                            },
                            iconTintColor = when {
                                isBatteryIgnored -> colorScheme.onPrimaryContainer
                                allowDirectBatteryExemption -> colorScheme.onErrorContainer
                                else -> colorScheme.onSurfaceVariant
                            },
                            position = ConnectedCardPosition.Bottom,
                            trailing = {
                                if (isBatteryIgnored) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = Icons.Rounded.CheckCircle,
                                            contentDescription = null,
                                            tint = Color(0xFF388E3C),
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = when (currentLang) {
                                                AppLanguage.JAPANESE -> "制限なし"
                                                AppLanguage.KOREAN -> "제한 없음"
                                                AppLanguage.SIMPLIFIED_CHINESE -> "无限制"
                                                AppLanguage.TRADITIONAL_CHINESE -> "無限制"
                                                AppLanguage.ENGLISH -> "Unrestricted"
                                                AppLanguage.SPANISH -> "Sin restricciones"
                                                AppLanguage.FRENCH -> "Sans restriction"
                                                AppLanguage.PORTUGUESE -> "Sem restrições"
                                                AppLanguage.RUSSIAN -> "Без ограничений"
                                                AppLanguage.VIETNAMESE -> "Không hạn chế"
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = Color(0xFF388E3C)
                                        )
                                    }
                                } else {
                                    val actionTint = if (allowDirectBatteryExemption) colorScheme.error else colorScheme.primary
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = if (allowDirectBatteryExemption) {
                                                when (currentLang) {
                                                    AppLanguage.JAPANESE -> "解除する"
                                                    AppLanguage.KOREAN -> "제한 해제"
                                                    AppLanguage.SIMPLIFIED_CHINESE -> "解除限制"
                                                    AppLanguage.TRADITIONAL_CHINESE -> "解除限制"
                                                    AppLanguage.ENGLISH -> "Disable"
                                                    AppLanguage.SPANISH -> "Desactivar"
                                                    AppLanguage.FRENCH -> "Désactiver"
                                                    AppLanguage.PORTUGUESE -> "Desativar"
                                                    AppLanguage.RUSSIAN -> "Отключить"
                                                    AppLanguage.VIETNAMESE -> "Tắt giới hạn"
                                                }
                                            } else {
                                                when (currentLang) {
                                                    AppLanguage.JAPANESE -> "設定を開く"
                                                    AppLanguage.KOREAN -> "설정 열기"
                                                    AppLanguage.SIMPLIFIED_CHINESE -> "打开设置"
                                                    AppLanguage.TRADITIONAL_CHINESE -> "開啟設定"
                                                    AppLanguage.ENGLISH -> "Open"
                                                    AppLanguage.SPANISH -> "Abrir"
                                                    AppLanguage.FRENCH -> "Ouvrir"
                                                    AppLanguage.PORTUGUESE -> "Abrir"
                                                    AppLanguage.RUSSIAN -> "Открыть"
                                                    AppLanguage.VIETNAMESE -> "Mở"
                                                }
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = actionTint
                                        )
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                            contentDescription = null,
                                            tint = actionTint,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            },
                            onClick = {
                                CurrentLocationProvider.requestIgnoreBatteryOptimizations(context)
                            }
                        )
                    }

                    // --- 3. 警報と通知 ---
                    SettingsSectionGroup(
                        title = when (currentLang) {
                            AppLanguage.JAPANESE -> "警報と通知"
                            AppLanguage.KOREAN -> "경보 및 알림"
                            AppLanguage.SIMPLIFIED_CHINESE -> "预警与通知"
                            AppLanguage.TRADITIONAL_CHINESE -> "預警與通知"
                            AppLanguage.ENGLISH -> "Alerts & Notifications"
                            AppLanguage.SPANISH -> "Alertas y notificaciones"
                            AppLanguage.FRENCH -> "Alertes et notifications"
                            AppLanguage.PORTUGUESE -> "Alertas e notificações"
                            AppLanguage.RUSSIAN -> "Оповещения и уведомления"
                            AppLanguage.VIETNAMESE -> "Cảnh báo & Thông báo"
                        }
                    ) {
                        // 7. 警戒レベル・キキクルLive Updates通知（自動監視周期の案内も統合）
                        Android15SettingsCard(
                            title = when (currentLang) {
                                AppLanguage.JAPANESE -> "警戒レベル・キキクル通知"
                                AppLanguage.KOREAN -> "재난 경보 실시간 알림"
                                AppLanguage.SIMPLIFIED_CHINESE -> "灾害预警实时动态通知"
                                AppLanguage.TRADITIONAL_CHINESE -> "災害預警即時動態通知"
                                AppLanguage.ENGLISH -> "Disaster Alert Live Updates"
                                AppLanguage.SPANISH -> "Alertas de desastres en vivo"
                                AppLanguage.FRENCH -> "Alertes catastrophe en direct"
                                AppLanguage.PORTUGUESE -> "Alertas de desastres ao vivo"
                                AppLanguage.RUSSIAN -> "Оповещения о бедствиях в реальном времени"
                                AppLanguage.VIETNAMESE -> "Cập nhật trực tiếp cảnh báo thiên tai"
                            },
                            subtitle = when (currentLang) {
                                AppLanguage.JAPANESE -> if (currentLiveAlertNotification) "発表時に常駐通知で表示・現在地を自動監視（平常時10分／警戒時3分）" else "通知は現在オフです"
                                AppLanguage.KOREAN -> if (currentLiveAlertNotification) "특보 발효 시 실시간 알림 표시 · 현재 위치 자동 모니터링 (평시 10분 / 경계 시 3분)" else "알림이 현재 꺼져 있습니다"
                                AppLanguage.SIMPLIFIED_CHINESE -> if (currentLiveAlertNotification) "发布时以常驻通知实时展示・自动监测当前位置（平时10分／警戒时3分）" else "通知当前已关闭"
                                AppLanguage.TRADITIONAL_CHINESE -> if (currentLiveAlertNotification) "發布時以常駐通知即時展示・自動監測目前位置（平時10分／警戒時3分）" else "通知目前已關閉"
                                AppLanguage.ENGLISH -> if (currentLiveAlertNotification) "Ongoing live updates • Auto-monitors current location (10m / 3m on alert)" else "Notifications currently disabled"
                                AppLanguage.SPANISH -> if (currentLiveAlertNotification) "Avisos en vivo • Monitoreo de ubicación actual (10 min / 3 min en alerta)" else "Notificaciones desactivadas actualmente"
                                AppLanguage.FRENCH -> if (currentLiveAlertNotification) "Alertes en direct • Surveillance de la position (10 min / 3 min en alerte)" else "Notifications actuellement désactivées"
                                AppLanguage.PORTUGUESE -> if (currentLiveAlertNotification) "Alertas ao vivo • Monitora local atual (10 min / 3 min em alerta)" else "Notificações desativadas no momento"
                                AppLanguage.RUSSIAN -> if (currentLiveAlertNotification) "Активные оповещения • Мониторинг локации (10 мин / 3 мин при тревоге)" else "Уведомления сейчас отключены"
                                AppLanguage.VIETNAMESE -> if (currentLiveAlertNotification) "Thông báo trực tiếp • Tự động theo dõi vị trí (10 phút / 3 phút khi có cảnh báo)" else "Thông báo hiện đang tắt"
                            },
                            icon = Icons.Rounded.NotificationsActive,
                            iconBackgroundColor = if (currentLiveAlertNotification) colorScheme.errorContainer else colorScheme.surfaceContainerHighest,
                            iconTintColor = if (currentLiveAlertNotification) colorScheme.onErrorContainer else colorScheme.onSurfaceVariant,
                            position = if (currentLiveAlertNotification) ConnectedCardPosition.Top else ConnectedCardPosition.Single,
                            trailing = {
                                Switch(
                                    checked = currentLiveAlertNotification,
                                    onCheckedChange = { checked ->
                                        expressHaptics.toggle(checked)
                                        currentLiveAlertNotification = checked
                                        onToggleLiveAlertNotification(checked)
                                        if (checked && currentThreshold == AlertNotificationThreshold.OFF) {
                                            currentThreshold = AlertNotificationThreshold.DEFAULT
                                            onSelectAlertNotificationThreshold(AlertNotificationThreshold.DEFAULT)
                                        }
                                    }
                                )
                            },
                            onClick = {
                                val next = !currentLiveAlertNotification
                                expressHaptics.toggle(next)
                                currentLiveAlertNotification = next
                                onToggleLiveAlertNotification(next)
                                if (next && currentThreshold == AlertNotificationThreshold.OFF) {
                                    currentThreshold = AlertNotificationThreshold.DEFAULT
                                    onSelectAlertNotificationThreshold(AlertNotificationThreshold.DEFAULT)
                                }
                            }
                        )

                        // 8. 通知する警戒重要度（通知ON時のみ展開）
                        AnimatedVisibility(
                            visible = currentLiveAlertNotification,
                            enter = expandChildEnter,
                            exit = collapseChildExit
                        ) {
                            Android15SettingsCard(
                                title = when (currentLang) {
                                    AppLanguage.JAPANESE -> "通知する警戒重要度"
                                    AppLanguage.KOREAN -> "경보 알림 중요도"
                                    AppLanguage.SIMPLIFIED_CHINESE -> "预警通知重要度"
                                    AppLanguage.TRADITIONAL_CHINESE -> "預警通知重要度"
                                    AppLanguage.ENGLISH -> "Alert Notification Level"
                                    AppLanguage.SPANISH -> "Nivel de notificación de alertas"
                                    AppLanguage.FRENCH -> "Niveau de notification d'alerte"
                                    AppLanguage.PORTUGUESE -> "Nível de notificação de alertas"
                                    AppLanguage.RUSSIAN -> "Уровень уведомлений об угрозах"
                                    AppLanguage.VIETNAMESE -> "Mức độ thông báo cảnh báo"
                                },
                                subtitle = when (currentThreshold) {
                                    AlertNotificationThreshold.ADVISORY_AND_ABOVE -> when (currentLang) {
                                        AppLanguage.JAPANESE -> "注意報以上（レベル2以上で通知）"
                                        AppLanguage.KOREAN -> "주의보 이상 (레벨 2 이상 알림)"
                                        AppLanguage.SIMPLIFIED_CHINESE -> "注意报以上 (2级以上通知)"
                                        AppLanguage.TRADITIONAL_CHINESE -> "注意報以上 (2級以上通知)"
                                        AppLanguage.ENGLISH -> "Advisory & Above (Level 2+)"
                                        AppLanguage.SPANISH -> "Aviso y superior (Nivel 2+)"
                                        AppLanguage.FRENCH -> "Avis et supérieur (Niveau 2+)"
                                        AppLanguage.PORTUGUESE -> "Aviso e superior (Nível 2+)"
                                        AppLanguage.RUSSIAN -> "Оповещения и выше (Уровень 2+)"
                                        AppLanguage.VIETNAMESE -> "Lưu ý trở lên (Cấp 2+)"
                                    }
                                    AlertNotificationThreshold.WARNING_AND_ABOVE -> when (currentLang) {
                                        AppLanguage.JAPANESE -> "警報以上（レベル3以上で通知）"
                                        AppLanguage.KOREAN -> "경보 이상 (레벨 3 이상 알림)"
                                        AppLanguage.SIMPLIFIED_CHINESE -> "警报以上 (3级以上通知)"
                                        AppLanguage.TRADITIONAL_CHINESE -> "警報以上 (3級以上通知)"
                                        AppLanguage.ENGLISH -> "Warning & Above (Level 3+)"
                                        AppLanguage.SPANISH -> "Alerta y superior (Nivel 3+)"
                                        AppLanguage.FRENCH -> "Alerte et supérieure (Niveau 3+)"
                                        AppLanguage.PORTUGUESE -> "Alerta e superior (Nível 3+)"
                                        AppLanguage.RUSSIAN -> "Предупреждения и выше (Уровень 3+)"
                                        AppLanguage.VIETNAMESE -> "Cảnh báo trở lên (Cấp 3+)"
                                    }
                                    AlertNotificationThreshold.EMERGENCY_ONLY -> when (currentLang) {
                                        AppLanguage.JAPANESE -> "特別警報・危険のみ（レベル4以上で通知）"
                                        AppLanguage.KOREAN -> "긴급·위험만 (레벨 4 이상 알림)"
                                        AppLanguage.SIMPLIFIED_CHINESE -> "仅特别警报/危险 (4级以上通知)"
                                        AppLanguage.TRADITIONAL_CHINESE -> "僅特別警報/危險 (4級以上通知)"
                                        AppLanguage.ENGLISH -> "Emergency Only (Level 4+)"
                                        AppLanguage.SPANISH -> "Solo emergencias (Nivel 4+)"
                                        AppLanguage.FRENCH -> "Urgences uniquement (Niveau 4+)"
                                        AppLanguage.PORTUGUESE -> "Apenas emergências (Nível 4+)"
                                        AppLanguage.RUSSIAN -> "Только экстренные (Уровень 4+)"
                                        AppLanguage.VIETNAMESE -> "Chỉ khẩn cấp (Cấp 4+)"
                                    }
                                    AlertNotificationThreshold.OFF -> when (currentLang) {
                                        AppLanguage.JAPANESE -> "通知オフ"
                                        AppLanguage.KOREAN -> "알림 끄기"
                                        AppLanguage.SIMPLIFIED_CHINESE -> "关闭通知"
                                        AppLanguage.TRADITIONAL_CHINESE -> "關閉通知"
                                        AppLanguage.ENGLISH -> "Off"
                                        AppLanguage.SPANISH -> "Desactivado"
                                        AppLanguage.FRENCH -> "Désactivé"
                                        AppLanguage.PORTUGUESE -> "Desativado"
                                        AppLanguage.RUSSIAN -> "Выкл."
                                        AppLanguage.VIETNAMESE -> "Tắt"
                                    }
                                },
                                icon = Icons.Rounded.NotificationImportant,
                                iconBackgroundColor = colorScheme.errorContainer.copy(alpha = 0.7f),
                                iconTintColor = colorScheme.onErrorContainer,
                                position = ConnectedCardPosition.Bottom,
                                trailing = {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                        contentDescription = null,
                                        tint = colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                                        modifier = Modifier.size(20.dp)
                                    )
                                },
                                onClick = { showThresholdDialog = true }
                            )
                        }

                        // 8b. 朝の天気ブリーフィング (Morning Briefing)
                        Android15SettingsCard(
                            title = when (currentLang) {
                                AppLanguage.JAPANESE -> "朝の天気ブリーフィング"
                                AppLanguage.KOREAN -> "아침 날씨 브리핑"
                                AppLanguage.SIMPLIFIED_CHINESE -> "晨间天气简报"
                                AppLanguage.TRADITIONAL_CHINESE -> "晨間天氣簡報"
                                AppLanguage.ENGLISH -> "Morning Briefing"
                                AppLanguage.SPANISH -> "Resumen matutino del tiempo"
                                AppLanguage.FRENCH -> "Briefing météo du matin"
                                AppLanguage.PORTUGUESE -> "Resumo matinal do tempo"
                                AppLanguage.RUSSIAN -> "Утренняя сводка погоды"
                                AppLanguage.VIETNAMESE -> "Bản tin thời tiết buổi sáng"
                            },
                            subtitle = if (currentMorningBriefing) {
                                when (currentLang) {
                                    AppLanguage.JAPANESE -> "毎日 $briefingTimeLabel に天気のまとめを通知"
                                    AppLanguage.KOREAN -> "매일 $briefingTimeLabel 에 날씨 요약 알림"
                                    AppLanguage.SIMPLIFIED_CHINESE -> "每天 $briefingTimeLabel 发送天气摘要"
                                    AppLanguage.TRADITIONAL_CHINESE -> "每天 $briefingTimeLabel 發送天氣摘要"
                                    AppLanguage.ENGLISH -> "Daily weather summary at $briefingTimeLabel"
                                    AppLanguage.SPANISH -> "Resumen diario a las $briefingTimeLabel"
                                    AppLanguage.FRENCH -> "Résumé quotidien à $briefingTimeLabel"
                                    AppLanguage.PORTUGUESE -> "Resumo diário às $briefingTimeLabel"
                                    AppLanguage.RUSSIAN -> "Ежедневная сводка в $briefingTimeLabel"
                                    AppLanguage.VIETNAMESE -> "Tóm tắt hàng ngày lúc $briefingTimeLabel"
                                }
                            } else {
                                when (currentLang) {
                                    AppLanguage.JAPANESE -> "通知オフ"
                                    AppLanguage.KOREAN -> "알림 끄기"
                                    AppLanguage.SIMPLIFIED_CHINESE -> "关闭通知"
                                    AppLanguage.TRADITIONAL_CHINESE -> "關閉通知"
                                    AppLanguage.ENGLISH -> "Off"
                                    AppLanguage.SPANISH -> "Desactivado"
                                    AppLanguage.FRENCH -> "Désactivé"
                                    AppLanguage.PORTUGUESE -> "Desativado"
                                    AppLanguage.RUSSIAN -> "Выкл."
                                    AppLanguage.VIETNAMESE -> "Tắt"
                                }
                            },
                            icon = Icons.Rounded.WbSunny,
                            iconBackgroundColor = if (currentMorningBriefing) colorScheme.primaryContainer else colorScheme.surfaceContainerHighest,
                            iconTintColor = if (currentMorningBriefing) colorScheme.onPrimaryContainer else colorScheme.onSurfaceVariant,
                            position = if (currentMorningBriefing) ConnectedCardPosition.Top else ConnectedCardPosition.Single,
                            trailing = {
                                Switch(
                                    checked = currentMorningBriefing,
                                    onCheckedChange = { checked ->
                                        expressHaptics.toggle(checked)
                                        currentMorningBriefing = checked
                                        onToggleMorningBriefing(checked)
                                    }
                                )
                            },
                            onClick = {
                                val next = !currentMorningBriefing
                                expressHaptics.toggle(next)
                                currentMorningBriefing = next
                                onToggleMorningBriefing(next)
                            }
                        )

                        // 8c. ブリーフィング時刻 (Morning Briefing time, ON時のみ展開)
                        AnimatedVisibility(
                            visible = currentMorningBriefing,
                            enter = expandChildEnter,
                            exit = collapseChildExit
                        ) {
                            Android15SettingsCard(
                                title = when (currentLang) {
                                    AppLanguage.JAPANESE -> "ブリーフィング時刻"
                                    AppLanguage.KOREAN -> "브리핑 시간"
                                    AppLanguage.SIMPLIFIED_CHINESE -> "简报时间"
                                    AppLanguage.TRADITIONAL_CHINESE -> "簡報時間"
                                    AppLanguage.ENGLISH -> "Briefing Time"
                                    AppLanguage.SPANISH -> "Hora del resumen"
                                    AppLanguage.FRENCH -> "Heure du briefing"
                                    AppLanguage.PORTUGUESE -> "Hora do resumo"
                                    AppLanguage.RUSSIAN -> "Время сводки"
                                    AppLanguage.VIETNAMESE -> "Giờ bản tin"
                                },
                                subtitle = briefingTimeLabel,
                                icon = Icons.Rounded.Schedule,
                                iconBackgroundColor = colorScheme.primaryContainer.copy(alpha = 0.7f),
                                iconTintColor = colorScheme.onPrimaryContainer,
                                position = ConnectedCardPosition.Bottom,
                                trailing = {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                        contentDescription = null,
                                        tint = colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                                        modifier = Modifier.size(20.dp)
                                    )
                                },
                                onClick = { showBriefingTimePicker = true }
                            )
                        }
                    }

                    // --- 4. ハプティクス ---
                    SettingsSectionGroup(
                        title = when (currentLang) {
                            AppLanguage.JAPANESE -> "ハプティクス（触覚フィードバック）"
                            AppLanguage.KOREAN -> "햅틱 (진동 피드백)"
                            AppLanguage.SIMPLIFIED_CHINESE -> "触觉反馈"
                            AppLanguage.TRADITIONAL_CHINESE -> "觸覺回饋"
                            AppLanguage.ENGLISH -> "Haptics"
                            AppLanguage.SPANISH -> "Háptica"
                            AppLanguage.FRENCH -> "Retour haptique"
                            AppLanguage.PORTUGUESE -> "Resposta tátil"
                            AppLanguage.RUSSIAN -> "Тактильный отклик"
                            AppLanguage.VIETNAMESE -> "Phản hồi xúc giác (Rung)"
                        }
                    ) {
                        // 9. ハプティクス強度
                        Android15SettingsCard(
                            title = when (currentLang) {
                                AppLanguage.JAPANESE -> "振動の強度"
                                AppLanguage.KOREAN -> "진동 강도"
                                AppLanguage.SIMPLIFIED_CHINESE -> "反馈强度"
                                AppLanguage.TRADITIONAL_CHINESE -> "回饋強度"
                                AppLanguage.ENGLISH -> "Haptics Intensity"
                                AppLanguage.SPANISH -> "Intensidad háptica"
                                AppLanguage.FRENCH -> "Intensité haptique"
                                AppLanguage.PORTUGUESE -> "Intensidade tátil"
                                AppLanguage.RUSSIAN -> "Интенсивность вибрации"
                                AppLanguage.VIETNAMESE -> "Cường độ rung"
                            },
                            subtitle = currentHapticIntensity.getLabel(currentLang),
                            icon = Icons.Rounded.Vibration,
                            iconBackgroundColor = if (currentHapticIntensity != HapticIntensity.OFF) colorScheme.primaryContainer else colorScheme.surfaceContainerHighest,
                            iconTintColor = if (currentHapticIntensity != HapticIntensity.OFF) colorScheme.onPrimaryContainer else colorScheme.onSurfaceVariant,
                            position = if (currentHapticIntensity != HapticIntensity.OFF) ConnectedCardPosition.Top else ConnectedCardPosition.Single,
                            trailing = {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                    contentDescription = null,
                                    tint = colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                                    modifier = Modifier.size(20.dp)
                                )
                            },
                            onClick = { showHapticIntensityDialog = true }
                        )

                        // 10. 天候連動ハプティクス（強度がOFF以外のときのみ展開）
                        AnimatedVisibility(
                            visible = currentHapticIntensity != HapticIntensity.OFF,
                            enter = expandChildEnter,
                            exit = collapseChildExit
                        ) {
                            Android15SettingsCard(
                                title = when (currentLang) {
                                    AppLanguage.JAPANESE -> "天候連動ハプティクス"
                                    AppLanguage.KOREAN -> "날씨 연동 햅틱"
                                    AppLanguage.SIMPLIFIED_CHINESE -> "天气特征触觉反馈"
                                    AppLanguage.TRADITIONAL_CHINESE -> "天氣特徵觸覺回饋"
                                    AppLanguage.ENGLISH -> "Weather-Reactive Haptics"
                                    AppLanguage.SPANISH -> "Háptica reactiva al clima"
                                    AppLanguage.FRENCH -> "Haptique réactive à la météo"
                                    AppLanguage.PORTUGUESE -> "Resposta tátil ao clima"
                                    AppLanguage.RUSSIAN -> "Погодная вибрация"
                                    AppLanguage.VIETNAMESE -> "Rung theo thời tiết"
                                },
                                subtitle = when (currentLang) {
                                    AppLanguage.JAPANESE -> "雨粒・雷鳴・降雪・突風など天候ごとの固有振動を再生"
                                    AppLanguage.KOREAN -> "빗방울·천둥·눈·돌풍 등 날씨별 고유 진동 피드백 재생"
                                    AppLanguage.SIMPLIFIED_CHINESE -> "切换城市或遭遇雷雨、降雪、强风时触发对应质感振动"
                                    AppLanguage.TRADITIONAL_CHINESE -> "切換城市或遭遇雷雨、降雪、強風時觸發對應質感震動"
                                    AppLanguage.ENGLISH -> "Play raindrop, thunder, snow & wind tactile signatures"
                                    AppLanguage.SPANISH -> "Reproduce vibraciones de lluvia, trueno, nieve y viento"
                                    AppLanguage.FRENCH -> "Joue des vibrations propres à la pluie, l'orage, la neige et le vent"
                                    AppLanguage.PORTUGUESE -> "Reproduz vibrações de chuva, trovão, neve e vento"
                                    AppLanguage.RUSSIAN -> "Воспроизводит тактильные эффекты дождя, грома, снега и ветра"
                                    AppLanguage.VIETNAMESE -> "Phát hiệu ứng rung đặc trưng cho mưa, sấm, tuyết và gió"
                                },
                                icon = Icons.Rounded.Thunderstorm,
                                iconBackgroundColor = if (currentWeatherHaptics) colorScheme.secondaryContainer else colorScheme.surfaceContainerHighest,
                                iconTintColor = if (currentWeatherHaptics) colorScheme.onSecondaryContainer else colorScheme.onSurfaceVariant,
                                position = ConnectedCardPosition.Middle,
                                trailing = {
                                    Switch(
                                        checked = currentWeatherHaptics,
                                        onCheckedChange = { checked ->
                                            currentWeatherHaptics = checked
                                            expressHaptics.controller?.weatherHapticsEnabled = checked
                                            expressHaptics.toggle(checked)
                                            onToggleWeatherHaptics(checked)
                                        }
                                    )
                                },
                                onClick = {
                                    val next = !currentWeatherHaptics
                                    currentWeatherHaptics = next
                                    expressHaptics.controller?.weatherHapticsEnabled = next
                                    expressHaptics.toggle(next)
                                    onToggleWeatherHaptics(next)
                                }
                            )
                        }

                        // 11. 振動の体験プレビュー (#12)
                        AnimatedVisibility(
                            visible = currentHapticIntensity != HapticIntensity.OFF,
                            enter = expandChildEnter,
                            exit = collapseChildExit
                        ) {
                            Surface(
                                shape = RoundedCornerShape(
                                    topStart = 4.dp,
                                    topEnd = 4.dp,
                                    bottomStart = 20.dp,
                                    bottomEnd = 20.dp
                                ),
                                color = colorScheme.surfaceContainerLow,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 14.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(40.dp)
                                                .clip(CircleShape)
                                                .background(colorScheme.tertiaryContainer),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.TouchApp,
                                                contentDescription = null,
                                                tint = colorScheme.onTertiaryContainer,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = when (currentLang) {
                                                    AppLanguage.JAPANESE -> "振動を体験"
                                                    AppLanguage.KOREAN -> "진동 체험하기"
                                                    AppLanguage.SIMPLIFIED_CHINESE -> "体验振动反馈"
                                                    AppLanguage.TRADITIONAL_CHINESE -> "體驗震動回饋"
                                                    AppLanguage.ENGLISH -> "Test Haptics"
                                                    AppLanguage.SPANISH -> "Probar vibración"
                                                    AppLanguage.FRENCH -> "Tester les vibrations"
                                                    AppLanguage.PORTUGUESE -> "Testar vibração"
                                                    AppLanguage.RUSSIAN -> "Проверить вибрацию"
                                                    AppLanguage.VIETNAMESE -> "Trải nghiệm rung"
                                                },
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.SemiBold,
                                                color = colorScheme.onSurface
                                            )
                                            Text(
                                                text = when (currentLang) {
                                                    AppLanguage.JAPANESE -> "ボタンをタップして現在の強さの振動を確認できます"
                                                    AppLanguage.KOREAN -> "버튼을 탭해 현재 강도의 진동을 미리 체험할 수 있습니다"
                                                    AppLanguage.SIMPLIFIED_CHINESE -> "点击下方按钮试听当前强度的触觉反馈"
                                                    AppLanguage.TRADITIONAL_CHINESE -> "點擊下方按鈕體驗目前強度的觸覺回饋"
                                                    AppLanguage.ENGLISH -> "Tap a pattern to feel the current intensity"
                                                    AppLanguage.SPANISH -> "Toca un patrón para sentir la intensidad actual"
                                                    AppLanguage.FRENCH -> "Appuyez sur un motif pour tester l'intensité"
                                                    AppLanguage.PORTUGUESE -> "Toque em um padrão para sentir a intensidade"
                                                    AppLanguage.RUSSIAN -> "Нажмите на шаблон, чтобы оценить текущую силу"
                                                    AppLanguage.VIETNAMESE -> "Chạm vào một mẫu để cảm nhận cường độ rung hiện tại"
                                                },
                                                style = MaterialTheme.typography.bodySmall,
                                                color = colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }

                                    val testPatterns = listOf(
                                        ExpressiveHapticPattern.EXPRESSIVE_BOUNCE to when (currentLang) {
                                            AppLanguage.JAPANESE -> "タップ"
                                            AppLanguage.KOREAN -> "탭"
                                            AppLanguage.SIMPLIFIED_CHINESE -> "轻触"
                                            AppLanguage.TRADITIONAL_CHINESE -> "輕觸"
                                            AppLanguage.ENGLISH -> "Tap"
                                            AppLanguage.SPANISH -> "Toque"
                                            AppLanguage.FRENCH -> "Tap"
                                            AppLanguage.PORTUGUESE -> "Toque"
                                            AppLanguage.RUSSIAN -> "Нажатие"
                                            AppLanguage.VIETNAMESE -> "Chạm"
                                        },
                                        ExpressiveHapticPattern.SCRUB_TICK to when (currentLang) {
                                            AppLanguage.JAPANESE -> "目盛り"
                                            AppLanguage.KOREAN -> "눈금"
                                            AppLanguage.SIMPLIFIED_CHINESE -> "刻度"
                                            AppLanguage.TRADITIONAL_CHINESE -> "刻度"
                                            AppLanguage.ENGLISH -> "Tick"
                                            AppLanguage.SPANISH -> "Pulso"
                                            AppLanguage.FRENCH -> "Cran"
                                            AppLanguage.PORTUGUESE -> "Pulso"
                                            AppLanguage.RUSSIAN -> "Щелчок"
                                            AppLanguage.VIETNAMESE -> "Nấc"
                                        },
                                        ExpressiveHapticPattern.WEATHER_RAINDROP_PATTER to when (currentLang) {
                                            AppLanguage.JAPANESE -> "雨粒"
                                            AppLanguage.KOREAN -> "빗방울"
                                            AppLanguage.SIMPLIFIED_CHINESE -> "雨滴"
                                            AppLanguage.TRADITIONAL_CHINESE -> "雨滴"
                                            AppLanguage.ENGLISH -> "Rain"
                                            AppLanguage.SPANISH -> "Lluvia"
                                            AppLanguage.FRENCH -> "Pluie"
                                            AppLanguage.PORTUGUESE -> "Chuva"
                                            AppLanguage.RUSSIAN -> "Дождь"
                                            AppLanguage.VIETNAMESE -> "Mưa"
                                        },
                                        ExpressiveHapticPattern.WEATHER_THUNDER_RUMBLE to when (currentLang) {
                                            AppLanguage.JAPANESE -> "雷鳴"
                                            AppLanguage.KOREAN -> "천둥"
                                            AppLanguage.SIMPLIFIED_CHINESE -> "雷声"
                                            AppLanguage.TRADITIONAL_CHINESE -> "雷聲"
                                            AppLanguage.ENGLISH -> "Thunder"
                                            AppLanguage.SPANISH -> "Trueno"
                                            AppLanguage.FRENCH -> "Tonnerre"
                                            AppLanguage.PORTUGUESE -> "Trovão"
                                            AppLanguage.RUSSIAN -> "Гром"
                                            AppLanguage.VIETNAMESE -> "Sấm"
                                        }
                                    )

                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        testPatterns.forEach { (pattern, label) ->
                                            FilledTonalButton(
                                                onClick = {
                                                    expressHaptics.controller?.intensity = currentHapticIntensity
                                                    if (pattern.isWeatherPattern) {
                                                        val prev = expressHaptics.controller?.weatherHapticsEnabled ?: true
                                                        expressHaptics.controller?.weatherHapticsEnabled = true
                                                        expressHaptics.play(pattern)
                                                        expressHaptics.controller?.weatherHapticsEnabled = prev
                                                    } else {
                                                        expressHaptics.play(pattern)
                                                    }
                                                },
                                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                                                shape = RoundedCornerShape(14.dp)
                                            ) {
                                                Text(
                                                    text = label,
                                                    style = MaterialTheme.typography.labelMedium,
                                                    fontWeight = FontWeight.SemiBold,
                                                    maxLines = 1
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // --- 5. 試験的機能への入口（アプリ情報の1つ上に配置：タップで試験的機能一覧へ遷移） ---
                    SettingsSectionGroup(
                        title = when (currentLang) {
                            AppLanguage.JAPANESE -> "試験的機能"
                            AppLanguage.KOREAN -> "실험적 기능"
                            AppLanguage.SIMPLIFIED_CHINESE -> "实验性功能"
                            AppLanguage.TRADITIONAL_CHINESE -> "實驗性功能"
                            AppLanguage.ENGLISH -> "Experimental Features"
                            AppLanguage.SPANISH -> "Funciones experimentales"
                            AppLanguage.FRENCH -> "Fonctionnalités expérimentales"
                            AppLanguage.PORTUGUESE -> "Recursos experimentais"
                            AppLanguage.RUSSIAN -> "Экспериментальные функции"
                            AppLanguage.VIETNAMESE -> "Tính năng thử nghiệm"
                        }
                    ) {
                        Android15SettingsCard(
                            title = when (currentLang) {
                                AppLanguage.JAPANESE -> "試験的機能を試す"
                                AppLanguage.KOREAN -> "실험적 기능 체험하기"
                                AppLanguage.SIMPLIFIED_CHINESE -> "体验实验性功能"
                                AppLanguage.TRADITIONAL_CHINESE -> "體驗實驗性功能"
                                AppLanguage.ENGLISH -> "Try Experimental Features"
                                AppLanguage.SPANISH -> "Probar funciones experimentales"
                                AppLanguage.FRENCH -> "Essayer les fonctionnalités expérimentales"
                                AppLanguage.PORTUGUESE -> "Testar recursos experimentais"
                                AppLanguage.RUSSIAN -> "Попробовать экспериментальные функции"
                                AppLanguage.VIETNAMESE -> "Thử tính năng thử nghiệm"
                            },
                            subtitle = when (currentLang) {
                                AppLanguage.JAPANESE -> "背面ディスプレイ・スクリーンセーバー・風レーダー・空気質マップ・AI 天気サマリー"
                                AppLanguage.KOREAN -> "후면 디스플레이 · 화면 보호기 · 바람 레이더 · 대기질 지도 · AI 날씨 요약"
                                AppLanguage.SIMPLIFIED_CHINESE -> "背面副屏・屏保・风场雷达・空气质量地图・AI 天气摘要"
                                AppLanguage.TRADITIONAL_CHINESE -> "背面副螢幕・螢幕保護・風場雷達・空氣品質地圖・AI 天氣摘要"
                                AppLanguage.ENGLISH -> "Rear Display, Screen Saver, Wind Radar, AQI Map & AI Summary"
                                AppLanguage.SPANISH -> "Pantalla trasera, protector, viento, mapa ICA y resumen IA"
                                AppLanguage.FRENCH -> "Écran arrière, économiseur, vents, carte IQA et résumé IA"
                                AppLanguage.PORTUGUESE -> "Tela traseira, protetor, vento, mapa IQA e resumo IA"
                                AppLanguage.RUSSIAN -> "Задний экран, заставка, ветер, карта AQI и ИИ-сводка"
                                AppLanguage.VIETNAMESE -> "Màn hình sau, bảo vệ màn hình, gió, bản đồ AQI & tóm tắt AI"
                            },
                            icon = Icons.Rounded.Science,
                            iconBackgroundColor = colorScheme.tertiaryContainer,
                            iconTintColor = colorScheme.onTertiaryContainer,
                            position = ConnectedCardPosition.Single,
                            trailing = {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                    contentDescription = null,
                                    tint = colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                                )
                            },
                            onClick = {
                                expressHaptics.play(ExpressiveHapticPattern.SOFT_TAP)
                                onOpenExperimental()
                            }
                        )
                    }

                    // --- 6. その他（スマホ1ペイン時のみ表示。2ペイン時は左ペインに独立表示） ---
                    if (showAppInfoCard) {
                        SettingsSectionGroup(
                            title = when (currentLang) {
                                AppLanguage.JAPANESE -> "このアプリについて"
                                AppLanguage.KOREAN -> "앱 정보"
                                AppLanguage.SIMPLIFIED_CHINESE -> "关于应用"
                                AppLanguage.TRADITIONAL_CHINESE -> "關於應用"
                                AppLanguage.ENGLISH -> "About"
                                AppLanguage.SPANISH -> "Acerca de"
                                AppLanguage.FRENCH -> "À propos"
                                AppLanguage.PORTUGUESE -> "Sobre"
                                AppLanguage.RUSSIAN -> "О приложении"
                                AppLanguage.VIETNAMESE -> "Giới thiệu"
                            }
                        ) {
                            Android15SettingsCard(
                                title = strings.aboutTitle,
                                subtitle = "Expressive Aether • Ver $versionName",
                                leadingContent = {
                                    if (appIconBitmap != null) {
                                        Box(
                                            modifier = Modifier.size(40.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Image(
                                                bitmap = appIconBitmap,
                                                contentDescription = "Expressive Aether",
                                                modifier = Modifier.size(40.dp)
                                            )
                                        }
                                    } else {
                                        Box(
                                            modifier = Modifier
                                                .size(40.dp)
                                                .clip(CircleShape)
                                                .background(colorScheme.primaryContainer),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Info,
                                                contentDescription = null,
                                                tint = colorScheme.onPrimaryContainer,
                                                modifier = Modifier.size(22.dp)
                                            )
                                        }
                                    }
                                },
                                position = ConnectedCardPosition.Single,
                                trailing = {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                        contentDescription = null,
                                        tint = colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                                        modifier = Modifier.size(20.dp)
                                    )
                                },
                                onClick = onOpenAppInfo
                            )
                        }
                    }
                }
            }

            // ================= 3. 情報ソースとデータ管理 (Data & Storage) =================
            val renderSourcesSection: @Composable () -> Unit = {
                val expandChildEnter = expandVertically(
                    animationSpec = tween(durationMillis = 240, easing = FastOutSlowInEasing)
                ) + fadeIn(animationSpec = tween(durationMillis = 180))
                val collapseChildExit = shrinkVertically(
                    animationSpec = tween(durationMillis = 200, easing = FastOutLinearInEasing)
                ) + fadeOut(animationSpec = tween(durationMillis = 140))

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // --- 1. 気象データとレーダー ---
                    SettingsSectionGroup(
                        title = when (currentLang) {
                            AppLanguage.JAPANESE -> "気象データとレーダー"
                            AppLanguage.KOREAN -> "기상 데이터 및 레이더"
                            AppLanguage.SIMPLIFIED_CHINESE -> "气象数据与雷达"
                            AppLanguage.TRADITIONAL_CHINESE -> "氣象資料與雷達"
                            AppLanguage.ENGLISH -> "Weather Data & Radar"
                            AppLanguage.SPANISH -> "Datos meteorológicos y radar"
                            AppLanguage.FRENCH -> "Données météo et radar"
                            AppLanguage.PORTUGUESE -> "Dados meteorológicos e radar"
                            AppLanguage.RUSSIAN -> "Погодные данные и радар"
                            AppLanguage.VIETNAMESE -> "Dữ liệu thời tiết & Radar"
                        }
                    ) {
                        // 1. 雨雲レーダー提供元
                        Android15SettingsCard(
                            title = when (currentLang) {
                                AppLanguage.JAPANESE -> "雨雲レーダー提供元"
                                AppLanguage.KOREAN -> "강수 레이더 제공처"
                                AppLanguage.SIMPLIFIED_CHINESE -> "降水雷达图源"
                                AppLanguage.TRADITIONAL_CHINESE -> "降雨雷達圖資來源"
                                AppLanguage.ENGLISH -> "Precipitation Radar Source"
                                AppLanguage.SPANISH -> "Fuente del radar de precipitaciones"
                                AppLanguage.FRENCH -> "Source du radar de précipitations"
                                AppLanguage.PORTUGUESE -> "Fonte do radar de precipitação"
                                AppLanguage.RUSSIAN -> "Источник радара осадков"
                                AppLanguage.VIETNAMESE -> "Nguồn radar mưa"
                            },
                            subtitle = currentRadarSourceMode.title(currentLang),
                            icon = Icons.Rounded.Radar,
                            iconBackgroundColor = colorScheme.primaryContainer,
                            iconTintColor = colorScheme.onPrimaryContainer,
                            position = ConnectedCardPosition.Top,
                            trailing = {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                    contentDescription = null,
                                    tint = colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                                    modifier = Modifier.size(20.dp)
                                )
                            },
                            onClick = { showRadarSourceDialog = true }
                        )

                        // 2. 気象データ提供元
                        Android15SettingsCard(
                            title = when (currentLang) {
                                AppLanguage.JAPANESE -> "気象データ提供元"
                                AppLanguage.KOREAN -> "기상 데이터 제공처"
                                AppLanguage.SIMPLIFIED_CHINESE -> "气象数据来源"
                                AppLanguage.TRADITIONAL_CHINESE -> "氣象資料來源"
                                AppLanguage.ENGLISH -> strings.dataSourcesTitle
                                AppLanguage.SPANISH -> strings.dataSourcesTitle
                                AppLanguage.FRENCH -> strings.dataSourcesTitle
                                AppLanguage.PORTUGUESE -> strings.dataSourcesTitle
                                AppLanguage.RUSSIAN -> strings.dataSourcesTitle
                                AppLanguage.VIETNAMESE -> strings.dataSourcesTitle
                            },
                            subtitle = when (currentLang) {
                                AppLanguage.JAPANESE -> "気象庁 (JMA) / Open-Meteo"
                                AppLanguage.KOREAN -> "일본 기상청 (JMA) / Open-Meteo (글로벌)"
                                AppLanguage.SIMPLIFIED_CHINESE -> "日本气象厅 (JMA) / Open-Meteo 全球预报"
                                AppLanguage.TRADITIONAL_CHINESE -> "日本氣象廳 (JMA) / Open-Meteo 全球預報"
                                AppLanguage.ENGLISH -> "JMA (Japan) & Open-Meteo (Global)"
                                AppLanguage.SPANISH -> "JMA (Japón) y Open-Meteo (Global)"
                                AppLanguage.FRENCH -> "JMA (Japon) et Open-Meteo (Mondial)"
                                AppLanguage.PORTUGUESE -> "JMA (Japão) e Open-Meteo (Global)"
                                AppLanguage.RUSSIAN -> "JMA (Япония) и Open-Meteo (Мир)"
                                AppLanguage.VIETNAMESE -> "JMA (Nhật Bản) & Open-Meteo (Toàn cầu)"
                            },
                            icon = Icons.Rounded.CloudQueue,
                            iconBackgroundColor = colorScheme.surfaceContainerHighest,
                            iconTintColor = colorScheme.onSurfaceVariant,
                            position = ConnectedCardPosition.Bottom,
                            trailing = {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                    contentDescription = null,
                                    tint = colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                                    modifier = Modifier.size(20.dp)
                                )
                            },
                            onClick = { showDataProviderDialog = true }
                        )
                    }

                    // --- 2. 世界の災害・気象警報 ---
                    SettingsSectionGroup(
                        title = when (currentLang) {
                            AppLanguage.JAPANESE -> "世界の災害・気象警報"
                            AppLanguage.KOREAN -> "글로벌 재난·기상 경보"
                            AppLanguage.SIMPLIFIED_CHINESE -> "全球灾害与气象预警"
                            AppLanguage.TRADITIONAL_CHINESE -> "全球災害與氣象警報"
                            AppLanguage.ENGLISH -> "Global Weather & Disaster Alerts"
                            AppLanguage.SPANISH -> "Alertas meteorológicas y de desastres"
                            AppLanguage.FRENCH -> "Alertes météo et catastrophes mondiales"
                            AppLanguage.PORTUGUESE -> "Alertas globais de clima e desastres"
                            AppLanguage.RUSSIAN -> "Глобальные метеооповещения и бедствия"
                            AppLanguage.VIETNAMESE -> "Cảnh báo thời tiết & thiên tai toàn cầu"
                        }
                    ) {
                        // 3. MeteoAlarm 欧州公式気象警報（欧州専用）
                        Android15SettingsCard(
                            title = when (currentLang) {
                                AppLanguage.JAPANESE -> "MeteoAlarm 欧州公式気象警報"
                                AppLanguage.KOREAN -> "MeteoAlarm 유럽 공식 기상특보"
                                AppLanguage.SIMPLIFIED_CHINESE -> "MeteoAlarm 欧洲官方气象预警"
                                AppLanguage.TRADITIONAL_CHINESE -> "MeteoAlarm 歐洲官方氣象警報"
                                AppLanguage.ENGLISH -> "MeteoAlarm Official European Alerts"
                                AppLanguage.SPANISH -> "Alertas oficiales europeas MeteoAlarm"
                                AppLanguage.FRENCH -> "Alertes européennes officielles MeteoAlarm"
                                AppLanguage.PORTUGUESE -> "Alertas oficiais europeus MeteoAlarm"
                                AppLanguage.RUSSIAN -> "Официальные оповещения Европы MeteoAlarm"
                                AppLanguage.VIETNAMESE -> "Cảnh báo châu Âu chính thức MeteoAlarm"
                            },
                            subtitle = when (currentLang) {
                                AppLanguage.JAPANESE -> "EUMETNET加盟の欧州39カ国の国立気象機関による公式警報（最優先取得）"
                                AppLanguage.KOREAN -> "EUMETNET 소속 유럽 39개국 기상청의 공식 기상특보(최우선 수신)"
                                AppLanguage.SIMPLIFIED_CHINESE -> "获取EUMETNET欧洲39国国家气象机构的官方预警（最优先）"
                                AppLanguage.TRADITIONAL_CHINESE -> "擷取EUMETNET歐洲39國國家氣象機構的官方警報（最優先）"
                                AppLanguage.ENGLISH -> "Official weather warnings from 39 European national met services (EUMETNET - highest priority)"
                                AppLanguage.SPANISH -> "Avisos oficiales de 39 servicios meteorológicos europeos (EUMETNET - máxima prioridad)"
                                AppLanguage.FRENCH -> "Alertes officielles de 39 services météo européens (EUMETNET - priorité maximale)"
                                AppLanguage.PORTUGUESE -> "Alertas oficiais de 39 serviços meteorológicos europeus (EUMETNET - prioridade máxima)"
                                AppLanguage.RUSSIAN -> "Официальные предупреждения 39 метеослужб Европы (EUMETNET — высший приоритет)"
                                AppLanguage.VIETNAMESE -> "Cảnh báo chính thức từ 39 cơ quan khí tượng châu Âu (EUMETNET - ưu tiên cao nhất)"
                            },
                            icon = Icons.Rounded.Warning,
                            iconBackgroundColor = if (currentMeteoAlarmAlerts) colorScheme.secondaryContainer else colorScheme.surfaceContainerHighest,
                            iconTintColor = if (currentMeteoAlarmAlerts) colorScheme.onSecondaryContainer else colorScheme.onSurfaceVariant,
                            position = ConnectedCardPosition.Top,
                            trailing = {
                                Switch(
                                    checked = currentMeteoAlarmAlerts,
                                    onCheckedChange = { checked ->
                                        expressHaptics.toggle(checked)
                                        currentMeteoAlarmAlerts = checked
                                        onToggleMeteoAlarmAlerts(checked)
                                    }
                                )
                            },
                            onClick = {
                                val next = !currentMeteoAlarmAlerts
                                expressHaptics.toggle(next)
                                currentMeteoAlarmAlerts = next
                                onToggleMeteoAlarmAlerts(next)
                            }
                        )

                        // 4. WMO公式気象警報（海外専用）
                        Android15SettingsCard(
                            title = when (currentLang) {
                                AppLanguage.JAPANESE -> "WMO公式気象警報（海外専用）"
                                AppLanguage.KOREAN -> "WMO 공식 기상특보 (해외 지역)"
                                AppLanguage.SIMPLIFIED_CHINESE -> "WMO官方气象预警（海外专用）"
                                AppLanguage.TRADITIONAL_CHINESE -> "WMO官方氣象預警（海外專用）"
                                AppLanguage.ENGLISH -> "WMO Official Alerts (International)"
                                AppLanguage.SPANISH -> "Alertas oficiales de la OMM (Internacional)"
                                AppLanguage.FRENCH -> "Alertes officielles de l'OMM (International)"
                                AppLanguage.PORTUGUESE -> "Alertas oficiais da OMM (Internacional)"
                                AppLanguage.RUSSIAN -> "Официальные оповещения ВМО (Международные)"
                                AppLanguage.VIETNAMESE -> "Cảnh báo chính thức WMO (Quốc tế)"
                            },
                            subtitle = when (currentLang) {
                                AppLanguage.JAPANESE -> "世界190カ国以上の国家気象警報を取得（日本・米国・MeteoAlarm対象国除く）"
                                AppLanguage.KOREAN -> "전 세계 190개국 이상의 공식 기상특보 수신(일본·미국·MeteoAlarm 대상국 제외)"
                                AppLanguage.SIMPLIFIED_CHINESE -> "获取全球190多个国家官方预警（日本/美国/MeteoAlarm覆盖国除外）"
                                AppLanguage.TRADITIONAL_CHINESE -> "擷取全球190多個國家官方預警（日本/美國/MeteoAlarm覆蓋國除外）"
                                AppLanguage.ENGLISH -> "Official weather alerts across 190+ countries (excl. JP, US & MeteoAlarm)"
                                AppLanguage.SPANISH -> "Alertas meteorológicas oficiales en más de 190 países (excl. JP, EE. UU. y MeteoAlarm)"
                                AppLanguage.FRENCH -> "Alertes météo officielles dans plus de 190 pays (hors JP, US et MeteoAlarm)"
                                AppLanguage.PORTUGUESE -> "Alertas meteorológicos oficiais em mais de 190 países (exceto JP, EUA e MeteoAlarm)"
                                AppLanguage.RUSSIAN -> "Официальные метеопредупреждения в 190+ странах (кроме JP, US и MeteoAlarm)"
                                AppLanguage.VIETNAMESE -> "Cảnh báo thời tiết chính thức trên 190+ quốc gia (trừ Nhật Bản, Hoa Kỳ & MeteoAlarm)"
                            },
                            icon = Icons.Rounded.Public,
                            iconBackgroundColor = if (currentWmoAlerts) colorScheme.primaryContainer else colorScheme.surfaceContainerHighest,
                            iconTintColor = if (currentWmoAlerts) colorScheme.onPrimaryContainer else colorScheme.onSurfaceVariant,
                            position = ConnectedCardPosition.Middle,
                            trailing = {
                                Switch(
                                    checked = currentWmoAlerts,
                                    onCheckedChange = { checked ->
                                        expressHaptics.toggle(checked)
                                        currentWmoAlerts = checked
                                        onToggleWmoAlerts(checked)
                                    }
                                )
                            },
                            onClick = {
                                val next = !currentWmoAlerts
                                expressHaptics.toggle(next)
                                currentWmoAlerts = next
                                onToggleWmoAlerts(next)
                            }
                        )

                        // 5. 常にWMOを有効化（WMO公式気象警報ON時のみ展開）
                        AnimatedVisibility(
                            visible = currentWmoAlerts,
                            enter = expandChildEnter,
                            exit = collapseChildExit
                        ) {
                            Android15SettingsCard(
                                title = when (currentLang) {
                                    AppLanguage.JAPANESE -> "日本・米国・MeteoAlarm対象国でも常にWMOを有効化"
                                    AppLanguage.KOREAN -> "일본·미국·MeteoAlarm 지역에서도 WMO 항상 사용"
                                    AppLanguage.SIMPLIFIED_CHINESE -> "日本/美国/MeteoAlarm覆盖国也始终启用WMO预警"
                                    AppLanguage.TRADITIONAL_CHINESE -> "日本/美國/MeteoAlarm覆蓋國也始終啟用WMO預警"
                                    AppLanguage.ENGLISH -> "Always Enable WMO (including JP, US & MeteoAlarm)"
                                    AppLanguage.SPANISH -> "Activar siempre OMM (incl. JP, EE. UU. y MeteoAlarm)"
                                    AppLanguage.FRENCH -> "Toujours activer l'OMM (y compris JP, US et MeteoAlarm)"
                                    AppLanguage.PORTUGUESE -> "Sempre ativar OMM (incl. JP, EUA e MeteoAlarm)"
                                    AppLanguage.RUSSIAN -> "Всегда включать ВМО (включая JP, US и MeteoAlarm)"
                                    AppLanguage.VIETNAMESE -> "Luôn bật WMO (gồm Nhật Bản, Hoa Kỳ & MeteoAlarm)"
                                },
                                subtitle = when (currentLang) {
                                    AppLanguage.JAPANESE -> "直接取得（気象庁/NWS/MeteoAlarm）に加えWMO警報も並行取得"
                                    AppLanguage.KOREAN -> "직접 수신(기상청/NWS/MeteoAlarm)과 함께 WMO 경보도 병행 수신"
                                    AppLanguage.SIMPLIFIED_CHINESE -> "在直接获取（气象厅/NWS/MeteoAlarm）的基础上同步获取WMO预警"
                                    AppLanguage.TRADITIONAL_CHINESE -> "在直接擷取（氣象廳/NWS/MeteoAlarm）的基礎上同步擷取WMO預警"
                                    AppLanguage.ENGLISH -> "Fetch WMO alerts in addition to JMA / NWS / MeteoAlarm direct data"
                                    AppLanguage.SPANISH -> "Obtiene alertas de la OMM además de los datos directos de JMA / NWS / MeteoAlarm"
                                    AppLanguage.FRENCH -> "Récupère les alertes OMM en plus des données directes JMA / NWS / MeteoAlarm"
                                    AppLanguage.PORTUGUESE -> "Obtém alertas da OMM além dos dados diretos da JMA / NWS / MeteoAlarm"
                                    AppLanguage.RUSSIAN -> "Получает оповещения ВМО дополнительно к данным JMA / NWS / MeteoAlarm"
                                    AppLanguage.VIETNAMESE -> "Lấy thêm cảnh báo WMO song song với dữ liệu trực tiếp JMA / NWS / MeteoAlarm"
                                },
                                icon = Icons.Rounded.Sync,
                                iconBackgroundColor = if (currentWmoAlways) colorScheme.secondaryContainer else colorScheme.surfaceContainerHighest,
                                iconTintColor = if (currentWmoAlways) colorScheme.onSecondaryContainer else colorScheme.onSurfaceVariant,
                                position = ConnectedCardPosition.Middle,
                                trailing = {
                                    Switch(
                                        checked = currentWmoAlways,
                                        onCheckedChange = { checked ->
                                            expressHaptics.toggle(checked)
                                            currentWmoAlways = checked
                                            onToggleWmoAlways(checked)
                                        }
                                    )
                                },
                                onClick = {
                                    val next = !currentWmoAlways
                                    expressHaptics.toggle(next)
                                    currentWmoAlways = next
                                    onToggleWmoAlways(next)
                                }
                            )
                        }

                        // 6. GDACS global alerts (opt-in; disabled by default)
                        Android15SettingsCard(
                            title = when (currentLang) {
                                AppLanguage.JAPANESE -> "GDACS 全球災害警報"
                                AppLanguage.KOREAN -> "GDACS 글로벌 재난 경보"
                                AppLanguage.SIMPLIFIED_CHINESE -> "GDACS 全球灾害预警"
                                AppLanguage.TRADITIONAL_CHINESE -> "GDACS 全球災害預警"
                                AppLanguage.ENGLISH -> "GDACS Global Disaster Alerts"
                                AppLanguage.SPANISH -> "Alertas globales de desastres GDACS"
                                AppLanguage.FRENCH -> "Alertes mondiales de catastrophes GDACS"
                                AppLanguage.PORTUGUESE -> "Alertas globais de desastres GDACS"
                                AppLanguage.RUSSIAN -> "Глобальные оповещения о бедствиях GDACS"
                                AppLanguage.VIETNAMESE -> "Cảnh báo thiên tai toàn cầu GDACS"
                            },
                            subtitle = when (currentLang) {
                                AppLanguage.JAPANESE -> "重大な全球災害警報を取得して表示"
                                AppLanguage.KOREAN -> "주요 글로벌 재난 경보를 수신하여 표시"
                                AppLanguage.SIMPLIFIED_CHINESE -> "获取并显示重大全球灾害预警"
                                AppLanguage.TRADITIONAL_CHINESE -> "擷取並顯示重大全球災害預警"
                                AppLanguage.ENGLISH -> "Fetch and display major global disaster alerts"
                                AppLanguage.SPANISH -> "Obtiene y muestra alertas globales de grandes desastres"
                                AppLanguage.FRENCH -> "Récupère et affiche les alertes mondiales majeures"
                                AppLanguage.PORTUGUESE -> "Obtém e exibe grandes alertas globais de desastres"
                                AppLanguage.RUSSIAN -> "Получает и отображает крупные глобальные оповещения о бедствиях"
                                AppLanguage.VIETNAMESE -> "Lấy và hiển thị các cảnh báo thiên tai lớn trên toàn cầu"
                            },
                            icon = Icons.Rounded.Public,
                            iconBackgroundColor = if (currentGdacsAlerts) colorScheme.tertiaryContainer else colorScheme.surfaceContainerHighest,
                            iconTintColor = if (currentGdacsAlerts) colorScheme.onTertiaryContainer else colorScheme.onSurfaceVariant,
                            position = ConnectedCardPosition.Bottom,
                            trailing = {
                                Switch(
                                    checked = currentGdacsAlerts,
                                    onCheckedChange = { checked ->
                                        expressHaptics.toggle(checked)
                                        currentGdacsAlerts = checked
                                        onToggleGdacsAlerts(checked)
                                    }
                                )
                            },
                            onClick = {
                                val next = !currentGdacsAlerts
                                expressHaptics.toggle(next)
                                currentGdacsAlerts = next
                                onToggleGdacsAlerts(next)
                            }
                        )
                    }

                    // --- 3. データ管理 ---
                    SettingsSectionGroup(
                        title = when (currentLang) {
                            AppLanguage.JAPANESE -> "データ管理"
                            AppLanguage.KOREAN -> "데이터 관리"
                            AppLanguage.SIMPLIFIED_CHINESE -> "数据管理"
                            AppLanguage.TRADITIONAL_CHINESE -> "資料管理"
                            AppLanguage.ENGLISH -> "Data Management"
                            AppLanguage.SPANISH -> "Gestión de datos"
                            AppLanguage.FRENCH -> "Gestion des données"
                            AppLanguage.PORTUGUESE -> "Gerenciamento de dados"
                            AppLanguage.RUSSIAN -> "Управление данными"
                            AppLanguage.VIETNAMESE -> "Quản lý dữ liệu"
                        }
                    ) {
                        // 7. 天候データを今すぐ更新
                        Android15SettingsCard(
                            title = when (currentLang) {
                                AppLanguage.JAPANESE -> "天候データを今すぐ更新"
                                AppLanguage.KOREAN -> "날씨 데이터 지금 업데이트"
                                AppLanguage.SIMPLIFIED_CHINESE -> "立即刷新天气数据"
                                AppLanguage.TRADITIONAL_CHINESE -> "立即重新整理天氣資料"
                                AppLanguage.ENGLISH -> "Refresh Weather Data"
                                AppLanguage.SPANISH -> "Actualizar datos del clima"
                                AppLanguage.FRENCH -> "Actualiser les données météo"
                                AppLanguage.PORTUGUESE -> "Atualizar dados do clima"
                                AppLanguage.RUSSIAN -> "Обновить данные о погоде"
                                AppLanguage.VIETNAMESE -> "Cập nhật dữ liệu thời tiết ngay"
                            },
                            subtitle = when (currentLang) {
                                AppLanguage.JAPANESE -> "最新の気象情報をネットワークから再取得"
                                AppLanguage.KOREAN -> "네트워크에서 최신 기상 정보를 다시 불러옵니다"
                                AppLanguage.SIMPLIFIED_CHINESE -> "从网络重新获取最新的气象信息"
                                AppLanguage.TRADITIONAL_CHINESE -> "從網路重新獲取最新的氣象資訊"
                                AppLanguage.ENGLISH -> "Fetch latest weather data from network"
                                AppLanguage.SPANISH -> "Obtiene los datos meteorológicos más recientes de la red"
                                AppLanguage.FRENCH -> "Télécharge les dernières données météo depuis le réseau"
                                AppLanguage.PORTUGUESE -> "Busca os dados meteorológicos mais recentes da rede"
                                AppLanguage.RUSSIAN -> "Загрузить актуальные данные из сети"
                                AppLanguage.VIETNAMESE -> "Tải dữ liệu thời tiết mới nhất từ mạng"
                            },
                            icon = Icons.Rounded.Refresh,
                            iconBackgroundColor = colorScheme.secondaryContainer,
                            iconTintColor = colorScheme.onSecondaryContainer,
                            position = ConnectedCardPosition.Top,
                            onClick = {
                                onForceRefresh?.invoke()
                                Toast.makeText(
                                    context,
                                    when (currentLang) {
                                        AppLanguage.JAPANESE -> "気象データを更新中..."
                                        AppLanguage.KOREAN -> "날씨 데이터를 업데이트하는 중..."
                                        AppLanguage.SIMPLIFIED_CHINESE -> "正在刷新天气数据..."
                                        AppLanguage.TRADITIONAL_CHINESE -> "正在重新整理天氣資料..."
                                        AppLanguage.ENGLISH -> "Refreshing weather data..."
                                        AppLanguage.SPANISH -> "Actualizando datos del clima..."
                                        AppLanguage.FRENCH -> "Actualisation des données météo..."
                                        AppLanguage.PORTUGUESE -> "Atualizando dados do clima..."
                                        AppLanguage.RUSSIAN -> "Обновление данных о погоде..."
                                        AppLanguage.VIETNAMESE -> "Đang cập nhật dữ liệu thời tiết..."
                                    },
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                        )

                        // 8. キャッシュの消去
                        Android15SettingsCard(
                            title = strings.clearCacheTitle,
                            subtitle = when (currentLang) {
                                AppLanguage.JAPANESE -> "一時保存されたキャッシュデータをクリア"
                                AppLanguage.KOREAN -> "임시 저장된 날씨 및 위치 캐시 데이터를 삭제합니다"
                                AppLanguage.SIMPLIFIED_CHINESE -> "清除本地临时缓存的天气与位置数据"
                                AppLanguage.TRADITIONAL_CHINESE -> "清除本機暫存的天氣與位置資料"
                                AppLanguage.ENGLISH -> "Clear cached weather and location data"
                                AppLanguage.SPANISH -> "Borra los datos en caché del clima y la ubicación"
                                AppLanguage.FRENCH -> "Efface les données météo et de position en cache"
                                AppLanguage.PORTUGUESE -> "Limpa os dados em cache de clima e localização"
                                AppLanguage.RUSSIAN -> "Очистить кэшированные данные о погоде и локациях"
                                AppLanguage.VIETNAMESE -> "Xóa dữ liệu thời tiết và vị trí đã lưu tạm"
                            },
                            icon = Icons.Rounded.DeleteSweep,
                            iconBackgroundColor = colorScheme.errorContainer.copy(alpha = 0.7f),
                            iconTintColor = colorScheme.onErrorContainer,
                            position = ConnectedCardPosition.Bottom,
                            onClick = { showClearCacheDialog = true }
                        )
                    }
                }
            }

            // ================= 4. デバッグ・シミュレーション (Debug & Simulation) =================
            val renderDebugSection: @Composable () -> Unit = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // --- 1. デバッグモード ---
                    SettingsSectionGroup(
                        title = when (currentLang) {
                            AppLanguage.JAPANESE -> "デバッグモード"
                            AppLanguage.SIMPLIFIED_CHINESE -> "调试模式"
                            AppLanguage.TRADITIONAL_CHINESE -> "偵錯模式"
                            AppLanguage.KOREAN -> "디버그 모드"
                            AppLanguage.ENGLISH -> "Debug Mode"
                            AppLanguage.SPANISH -> "Modo de depuración"
                            AppLanguage.FRENCH -> "Mode débogage"
                            AppLanguage.PORTUGUESE -> "Modo de depuração"
                            AppLanguage.RUSSIAN -> "Режим отладки"
                            AppLanguage.VIETNAMESE -> "Chế độ gỡ lỗi"
                        }
                    ) {
                        // 0. デバッグ設定の有効化状態（オフにすると非表示化）
                        Android15SettingsCard(
                            title = when (currentLang) {
                                AppLanguage.JAPANESE -> "デバッグ設定を有効化"
                                AppLanguage.SIMPLIFIED_CHINESE -> "启用调试设置"
                                AppLanguage.TRADITIONAL_CHINESE -> "啟用偵錯設定"
                                AppLanguage.KOREAN -> "디버그 설정 활성화"
                                AppLanguage.ENGLISH -> "Debug Settings Enabled"
                                AppLanguage.SPANISH -> "Ajustes de depuración activados"
                                AppLanguage.FRENCH -> "Paramètres de débogage activés"
                                AppLanguage.PORTUGUESE -> "Configurações de depuração ativadas"
                                AppLanguage.RUSSIAN -> "Настройки отладки включены"
                                AppLanguage.VIETNAMESE -> "Đã bật cài đặt gỡ lỗi"
                            },
                            subtitle = when (currentLang) {
                                AppLanguage.JAPANESE -> "オフにすると非表示に戻り、再有効化にはバージョン名の連続7回タップが必要です"
                                AppLanguage.SIMPLIFIED_CHINESE -> "关闭后将重新隐藏，再次启用需连续点击版本号7次"
                                AppLanguage.TRADITIONAL_CHINESE -> "關閉後將重新隱藏，再次啟用需連續點擊版本號7次"
                                AppLanguage.KOREAN -> "끄면 다시 숨겨지며, 재활성화하려면 버전명을 7회 연속 탭해야 합니다"
                                AppLanguage.ENGLISH -> "Turn off to hide debug settings until 7 rapid taps"
                                AppLanguage.SPANISH -> "Desactívalo para ocultarlos hasta pulsar 7 veces seguidas"
                                AppLanguage.FRENCH -> "Désactivez pour masquer jusqu'à 7 appuis rapides"
                                AppLanguage.PORTUGUESE -> "Desative para ocultar até tocar 7 vezes rapidamente"
                                AppLanguage.RUSSIAN -> "Отключите, чтобы скрыть до 7 быстрых нажатий"
                                AppLanguage.VIETNAMESE -> "Tắt để ẩn cài đặt gỡ lỗi cho đến khi chạm nhanh 7 lần vào tên phiên bản"
                            },
                            icon = Icons.Rounded.BugReport,
                            iconBackgroundColor = colorScheme.tertiaryContainer,
                            iconTintColor = colorScheme.onTertiaryContainer,
                            position = ConnectedCardPosition.Single,
                            trailing = {
                                Switch(
                                    checked = isDebugUnlocked,
                                    onCheckedChange = { checked ->
                                        expressHaptics.toggle(checked)
                                        if (!checked) {
                                            isDebugUnlocked = false
                                            onClearPrecipitationDemo()
                                            MoonPhaseSimulator.clear(context)
                                            prefs.edit().putBoolean("debug_settings_unlocked", false).apply()
                                            Toast.makeText(
                                                context,
                                                when (currentLang) {
                                                    AppLanguage.JAPANESE -> "デバッグ設定を非表示にしました"
                                                    AppLanguage.SIMPLIFIED_CHINESE -> "已隐藏调试设置"
                                                    AppLanguage.TRADITIONAL_CHINESE -> "已隱藏偵錯設定"
                                                    AppLanguage.KOREAN -> "디버그 설정을 숨겼습니다"
                                                    AppLanguage.ENGLISH -> "Debug settings hidden"
                                                    AppLanguage.SPANISH -> "Ajustes de depuración ocultos"
                                                    AppLanguage.FRENCH -> "Paramètres de débogage masqués"
                                                    AppLanguage.PORTUGUESE -> "Configurações de depuração ocultadas"
                                                    AppLanguage.RUSSIAN -> "Настройки отладки скрыты"
                                                    AppLanguage.VIETNAMESE -> "Đã ẩn cài đặt gỡ lỗi"
                                                },
                                                Toast.LENGTH_SHORT
                                            ).show()
                                        }
                                    }
                                )
                            },
                            onClick = {
                                isDebugUnlocked = false
                                onClearPrecipitationDemo()
                                MoonPhaseSimulator.clear(context)
                                prefs.edit().putBoolean("debug_settings_unlocked", false).apply()
                                Toast.makeText(
                                    context,
                                    when (currentLang) {
                                        AppLanguage.JAPANESE -> "デバッグ設定を非表示にしました"
                                        AppLanguage.SIMPLIFIED_CHINESE -> "已隐藏调试设置"
                                        AppLanguage.TRADITIONAL_CHINESE -> "已隱藏偵錯設定"
                                        AppLanguage.KOREAN -> "디버그 설정을 숨겼습니다"
                                        AppLanguage.ENGLISH -> "Debug settings hidden"
                                        AppLanguage.SPANISH -> "Ajustes de depuración ocultos"
                                        AppLanguage.FRENCH -> "Paramètres de débogage masqués"
                                        AppLanguage.PORTUGUESE -> "Configurações de depuração ocultadas"
                                        AppLanguage.RUSSIAN -> "Настройки отладки скрыты"
                                        AppLanguage.VIETNAMESE -> "Đã ẩn cài đặt gỡ lỗi"
                                    },
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                        )
                    }

                    // --- 2. シミュレーターとオンボーディング ---
                    SettingsSectionGroup(
                        title = when (currentLang) {
                            AppLanguage.JAPANESE -> "シミュレーター"
                            AppLanguage.SIMPLIFIED_CHINESE -> "模拟器与引导"
                            AppLanguage.TRADITIONAL_CHINESE -> "模擬器與導覽"
                            AppLanguage.KOREAN -> "시뮬레이터"
                            AppLanguage.ENGLISH -> "Simulators"
                            AppLanguage.SPANISH -> "Simuladores"
                            AppLanguage.FRENCH -> "Simulateurs"
                            AppLanguage.PORTUGUESE -> "Simuladores"
                            AppLanguage.RUSSIAN -> "Симуляторы"
                            AppLanguage.VIETNAMESE -> "Trình mô phỏng"
                        }
                    ) {
                        // 1. 天候シミュレーション
                        Android15SettingsCard(
                            title = strings.debugSimulationTitle,
                            subtitle = when (currentLang) {
                                AppLanguage.JAPANESE -> "雨・雪・雷雨などの天候エフェクトを手動テスト"
                                AppLanguage.SIMPLIFIED_CHINESE -> "手动预览雨、雪、雷暴等天气动画效果"
                                AppLanguage.TRADITIONAL_CHINESE -> "手動預覽雨、雪、雷雨等天氣動畫效果"
                                AppLanguage.KOREAN -> "비, 눈, 뇌우 등 날씨 애니메이션 효과를 수동 테스트"
                                AppLanguage.ENGLISH -> "Manually preview rain, snow, storm effects"
                                AppLanguage.SPANISH -> "Previsualiza manualmente efectos de lluvia, nieve y tormenta"
                                AppLanguage.FRENCH -> "Prévisualiser manuellement pluie, neige et orage"
                                AppLanguage.PORTUGUESE -> "Pré-visualize manualmente efeitos de chuva, neve e tempestade"
                                AppLanguage.RUSSIAN -> "Ручной предпросмотр эффектов дождя, снега и грозы"
                                AppLanguage.VIETNAMESE -> "Xem trước thủ công hiệu ứng mưa, tuyết và dông bão"
                            },
                            icon = Icons.Rounded.AutoFixHigh,
                            iconBackgroundColor = colorScheme.tertiaryContainer,
                            iconTintColor = colorScheme.onTertiaryContainer,
                            position = ConnectedCardPosition.Top,
                            trailing = {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                    contentDescription = null,
                                    tint = colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                                    modifier = Modifier.size(20.dp)
                                )
                            },
                            onClick = { showSimulationDialog = true }
                        )

                        // 2. 月の満ち欠けシミュレーター
                        val simulatedMoonInfo = remember(currentLang, simulatedMoonPhase) {
                            simulatedMoonPhase?.let { MoonPhaseCalculator.calculateForFraction(currentLang, it) }
                        }
                        Android15SettingsCard(
                            title = when (currentLang) {
                                AppLanguage.JAPANESE -> "月の満ち欠けシミュレーター"
                                AppLanguage.SIMPLIFIED_CHINESE -> "月相模拟器"
                                AppLanguage.TRADITIONAL_CHINESE -> "月相模擬器"
                                AppLanguage.KOREAN -> "달의 위상 시뮬레이터"
                                AppLanguage.ENGLISH -> "Moon Phase Simulator"
                                AppLanguage.SPANISH -> "Simulador de fases lunares"
                                AppLanguage.FRENCH -> "Simulateur de phases lunaires"
                                AppLanguage.PORTUGUESE -> "Simulador de fases da lua"
                                AppLanguage.RUSSIAN -> "Симулятор фаз Луны"
                                AppLanguage.VIETNAMESE -> "Mô phỏng tuần trăng"
                            },
                            subtitle = if (simulatedMoonInfo != null) {
                                when (currentLang) {
                                    AppLanguage.JAPANESE -> "シミュレーション中: ${simulatedMoonInfo.phaseName}（月齢 ${simulatedMoonInfo.ageDays} · ${simulatedMoonInfo.illumination}%）"
                                    AppLanguage.SIMPLIFIED_CHINESE -> "模拟中：${simulatedMoonInfo.phaseName}（月龄 ${simulatedMoonInfo.ageDays} · ${simulatedMoonInfo.illumination}%）"
                                    AppLanguage.TRADITIONAL_CHINESE -> "模擬中：${simulatedMoonInfo.phaseName}（月齡 ${simulatedMoonInfo.ageDays} · ${simulatedMoonInfo.illumination}%）"
                                    AppLanguage.KOREAN -> "시뮬레이션 중: ${simulatedMoonInfo.phaseName} (월령 ${simulatedMoonInfo.ageDays} · ${simulatedMoonInfo.illumination}%)"
                                    AppLanguage.ENGLISH -> "Simulating: ${simulatedMoonInfo.phaseName} (Age ${simulatedMoonInfo.ageDays}d · ${simulatedMoonInfo.illumination}%)"
                                    AppLanguage.SPANISH -> "Simulando: ${simulatedMoonInfo.phaseName} (Edad ${simulatedMoonInfo.ageDays}d · ${simulatedMoonInfo.illumination}%)"
                                    AppLanguage.FRENCH -> "Simulation : ${simulatedMoonInfo.phaseName} (Âge ${simulatedMoonInfo.ageDays} j · ${simulatedMoonInfo.illumination}%)"
                                    AppLanguage.PORTUGUESE -> "Simulando: ${simulatedMoonInfo.phaseName} (Idade ${simulatedMoonInfo.ageDays}d · ${simulatedMoonInfo.illumination}%)"
                                    AppLanguage.RUSSIAN -> "Симуляция: ${simulatedMoonInfo.phaseName} (Возраст ${simulatedMoonInfo.ageDays} дн. · ${simulatedMoonInfo.illumination}%)"
                                    AppLanguage.VIETNAMESE -> "Đang mô phỏng: ${simulatedMoonInfo.phaseName} (Tuổi trăng ${simulatedMoonInfo.ageDays} ngày · ${simulatedMoonInfo.illumination}%)"
                                }
                            } else {
                                when (currentLang) {
                                    AppLanguage.JAPANESE -> "新月・三日月・上弦・満月など全月相をリアルタイム検証"
                                    AppLanguage.SIMPLIFIED_CHINESE -> "实时预览新月、娥眉月、上弦月、满月等全部月相"
                                    AppLanguage.TRADITIONAL_CHINESE -> "即時預覽新月、眉月、上弦月、滿月等全部月相"
                                    AppLanguage.KOREAN -> "삭·초승달·상현달·보름달 등 모든 달의 위상을 실시간 테스트"
                                    AppLanguage.ENGLISH -> "Preview new, crescent, quarter, and full moon phases live"
                                    AppLanguage.SPANISH -> "Previsualiza luna nueva, creciente, cuarto y llena en tiempo real"
                                    AppLanguage.FRENCH -> "Prévisualiser nouvelle lune, croissant, quartier et pleine lune"
                                    AppLanguage.PORTUGUESE -> "Pré-visualize lua nova, crescente, quarto e cheia em tempo real"
                                    AppLanguage.RUSSIAN -> "Предпросмотр новолуния, четвертей и полнолуния в реальном времени"
                                    AppLanguage.VIETNAMESE -> "Xem trực tiếp các pha trăng non, trăng lưỡi liềm, bán nguyệt và trăng tròn"
                                }
                            },
                            icon = Icons.Rounded.NightsStay,
                            iconBackgroundColor = colorScheme.tertiaryContainer,
                            iconTintColor = colorScheme.onTertiaryContainer,
                            position = ConnectedCardPosition.Middle,
                            trailing = {
                                if (simulatedMoonInfo != null) {
                                    Box(
                                        modifier = Modifier
                                            .size(30.dp)
                                            .clip(CircleShape)
                                            .background(Color(0xFF3F51B5).copy(alpha = 0.22f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        MoonPhaseDisc(
                                            phaseFraction = simulatedMoonInfo.phaseFraction,
                                            isSouthernHemisphere = simulatedMoonSouthern == true,
                                            modifier = Modifier.size(24.dp)
                                        )
                                    }
                                } else {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                        contentDescription = null,
                                        tint = colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            },
                            onClick = { showMoonSimulationDialog = true }
                        )

                        // 3. 初期セットアップ画面を再表示
                        Android15SettingsCard(
                            title = when (currentLang) {
                                AppLanguage.JAPANESE -> "初期セットアップ画面を再表示"
                                AppLanguage.SIMPLIFIED_CHINESE -> "重新显示初始设置界面"
                                AppLanguage.TRADITIONAL_CHINESE -> "重新顯示初始設定介面"
                                AppLanguage.KOREAN -> "초기 설정 화면 다시 표시"
                                AppLanguage.ENGLISH -> "Reopen Setup Screen"
                                AppLanguage.SPANISH -> "Reabrir pantalla de configuración"
                                AppLanguage.FRENCH -> "Rouvrir l'écran de configuration"
                                AppLanguage.PORTUGUESE -> "Reabrir tela de configuração"
                                AppLanguage.RUSSIAN -> "Открыть экран первоначальной настройки"
                                AppLanguage.VIETNAMESE -> "Mở lại màn hình thiết lập ban đầu"
                            },
                            subtitle = when (currentLang) {
                                AppLanguage.JAPANESE -> "初回起動時の「ようこそ」画面と登録フローを体験"
                                AppLanguage.SIMPLIFIED_CHINESE -> "体验初次启动时的欢迎界面与城市设置"
                                AppLanguage.TRADITIONAL_CHINESE -> "體驗初次啟動時的歡迎介面與城市設定"
                                AppLanguage.KOREAN -> "첫 실행 시의 환영 화면과 위치 등록 흐름 체험"
                                AppLanguage.ENGLISH -> "Experience welcome onboarding and location setup"
                                AppLanguage.SPANISH -> "Prueba la pantalla de bienvenida y configuración de ubicación"
                                AppLanguage.FRENCH -> "Tester l'accueil initial et la configuration de position"
                                AppLanguage.PORTUGUESE -> "Experimente a tela de boas-vindas e configuração de local"
                                AppLanguage.RUSSIAN -> "Повторить экран приветствия и настройки местоположения"
                                AppLanguage.VIETNAMESE -> "Trải nghiệm lại màn hình chào mừng và thiết lập vị trí"
                            },
                            icon = Icons.Rounded.Celebration,
                            iconBackgroundColor = colorScheme.secondaryContainer,
                            iconTintColor = colorScheme.onSecondaryContainer,
                            position = ConnectedCardPosition.Bottom,
                            trailing = {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                    contentDescription = null,
                                    tint = colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                                    modifier = Modifier.size(20.dp)
                                )
                            },
                            onClick = {
                                val intent = android.content.Intent(context, SetupActivity::class.java)
                                context.startActivity(intent)
                            }
                        )
                    }

                    // --- 3. レーダー表示オプション ---
                    SettingsSectionGroup(
                        title = when (currentLang) {
                            AppLanguage.JAPANESE -> "レーダー表示オプション"
                            AppLanguage.SIMPLIFIED_CHINESE -> "雷达调试显示"
                            AppLanguage.TRADITIONAL_CHINESE -> "雷達偵錯顯示"
                            AppLanguage.KOREAN -> "레이더 표시 옵션"
                            AppLanguage.ENGLISH -> "Radar Debug Options"
                            AppLanguage.SPANISH -> "Opciones de depuración del radar"
                            AppLanguage.FRENCH -> "Options de débogage du radar"
                            AppLanguage.PORTUGUESE -> "Opções de depuração do radar"
                            AppLanguage.RUSSIAN -> "Отладка радара"
                            AppLanguage.VIETNAMESE -> "Tùy chọn gỡ lỗi radar"
                        }
                    ) {
                        // 4. 雨雲レーダー ズーム倍率表示
                        Android15SettingsCard(
                            title = when (currentLang) {
                                AppLanguage.JAPANESE -> "レーダー ズーム倍率表示"
                                AppLanguage.SIMPLIFIED_CHINESE -> "雷达缩放比例显示"
                                AppLanguage.TRADITIONAL_CHINESE -> "雷達縮放倍率顯示"
                                AppLanguage.KOREAN -> "레이더 줌 배율 표시"
                                AppLanguage.ENGLISH -> "Radar Zoom Level Indicator"
                                AppLanguage.SPANISH -> "Indicador de zoom del radar"
                                AppLanguage.FRENCH -> "Indicateur de zoom du radar"
                                AppLanguage.PORTUGUESE -> "Indicador de zoom do radar"
                                AppLanguage.RUSSIAN -> "Индикатор масштаба радара"
                                AppLanguage.VIETNAMESE -> "Hiển thị mức thu phóng radar"
                            },
                            subtitle = when (currentLang) {
                                AppLanguage.JAPANESE -> "雨雲レーダー上に現在のズーム倍率バッジを表示"
                                AppLanguage.SIMPLIFIED_CHINESE -> "在降水雷达地图上显示当前缩放级别角标"
                                AppLanguage.TRADITIONAL_CHINESE -> "在降雨雷達地圖上顯示當前縮放倍率角標"
                                AppLanguage.KOREAN -> "강수 레이더 지도 위에 현재 줌 배율 배지를 표시"
                                AppLanguage.ENGLISH -> "Show real-time zoom level badge on radar map"
                                AppLanguage.SPANISH -> "Muestra la insignia de nivel de zoom en el mapa del radar"
                                AppLanguage.FRENCH -> "Affiche le niveau de zoom en temps réel sur la carte radar"
                                AppLanguage.PORTUGUESE -> "Exibe o selo de nível de zoom em tempo real no mapa do radar"
                                AppLanguage.RUSSIAN -> "Показывает значок уровня масштаба на карте радара"
                                AppLanguage.VIETNAMESE -> "Hiển thị huy hiệu mức thu phóng trực tiếp trên bản đồ radar"
                            },
                            icon = Icons.Rounded.ZoomIn,
                            iconBackgroundColor = colorScheme.secondaryContainer,
                            iconTintColor = colorScheme.onSecondaryContainer,
                            position = ConnectedCardPosition.Top,
                            trailing = {
                                Switch(
                                    checked = currentRadarDebugZoom,
                                    onCheckedChange = { checked ->
                                        expressHaptics.toggle(checked)
                                        currentRadarDebugZoom = checked
                                        onToggleRadarDebugZoom(checked)
                                    }
                                )
                            },
                            onClick = {
                                val next = !currentRadarDebugZoom
                                expressHaptics.toggle(next)
                                currentRadarDebugZoom = next
                                onToggleRadarDebugZoom(next)
                            }
                        )

                        // 5. 雨雲レーダー 出典名表示
                        Android15SettingsCard(
                            title = when (currentLang) {
                                AppLanguage.JAPANESE -> "レーダー 出典クレジット表示"
                                AppLanguage.SIMPLIFIED_CHINESE -> "雷达图资来源角标"
                                AppLanguage.TRADITIONAL_CHINESE -> "雷達圖資來源標籤"
                                AppLanguage.KOREAN -> "레이더 출처 배지 표시"
                                AppLanguage.ENGLISH -> "Radar Source Credit Badge"
                                AppLanguage.SPANISH -> "Insignia de fuente del radar"
                                AppLanguage.FRENCH -> "Badge de source du radar"
                                AppLanguage.PORTUGUESE -> "Selo de fonte do radar"
                                AppLanguage.RUSSIAN -> "Значок источника радара"
                                AppLanguage.VIETNAMESE -> "Hiển thị nhãn nguồn radar"
                            },
                            subtitle = when (currentLang) {
                                AppLanguage.JAPANESE -> "メイン画面の雨雲レーダー右下に出典名を表示"
                                AppLanguage.SIMPLIFIED_CHINESE -> "在主屏雷达卡片右下方显示图资提供方信息"
                                AppLanguage.TRADITIONAL_CHINESE -> "在主螢幕雷達卡片右下方顯示圖資提供者資訊"
                                AppLanguage.KOREAN -> "메인 화면 레이더 카드 오른쪽 아래에 데이터 출처 표시"
                                AppLanguage.ENGLISH -> "Show source provider (JMA / NEXRAD / RainViewer) badge on main card"
                                AppLanguage.SPANISH -> "Muestra la fuente (JMA / NEXRAD / RainViewer) en la tarjeta principal"
                                AppLanguage.FRENCH -> "Affiche le fournisseur (JMA / NEXRAD / RainViewer) sur la carte principale"
                                AppLanguage.PORTUGUESE -> "Exibe o provedor (JMA / NEXRAD / RainViewer) no cartão principal"
                                AppLanguage.RUSSIAN -> "Показывает провайдера (JMA / NEXRAD / RainViewer) на главной карточке"
                                AppLanguage.VIETNAMESE -> "Hiển thị nhà cung cấp (JMA / NEXRAD / RainViewer) ở góc dưới phải thẻ radar"
                            },
                            icon = Icons.Rounded.Layers,
                            iconBackgroundColor = colorScheme.primaryContainer,
                            iconTintColor = colorScheme.onPrimaryContainer,
                            position = ConnectedCardPosition.Middle,
                            trailing = {
                                Switch(
                                    checked = currentRadarDebugSource,
                                    onCheckedChange = { checked ->
                                        expressHaptics.toggle(checked)
                                        currentRadarDebugSource = checked
                                        onToggleRadarDebugSource(checked)
                                    }
                                )
                            },
                            onClick = {
                                val next = !currentRadarDebugSource
                                expressHaptics.toggle(next)
                                currentRadarDebugSource = next
                                onToggleRadarDebugSource(next)
                            }
                        )

                        // 6. すべての日本向けマップを表示
                        Android15SettingsCard(
                            title = when (currentLang) {
                                AppLanguage.JAPANESE -> "すべての日本向けマップを表示"
                                AppLanguage.SIMPLIFIED_CHINESE -> "显示所有日本气象地图"
                                AppLanguage.TRADITIONAL_CHINESE -> "顯示所有日本氣象地圖"
                                AppLanguage.KOREAN -> "일본 기상청 전체 레이어 표시"
                                AppLanguage.ENGLISH -> "Show All Japan Radar Layers"
                                AppLanguage.SPANISH -> "Mostrar todas las capas de radar de Japón"
                                AppLanguage.FRENCH -> "Afficher toutes les couches radar du Japon"
                                AppLanguage.PORTUGUESE -> "Exibir todas as camadas de radar do Japão"
                                AppLanguage.RUSSIAN -> "Показать все слои радара Японии"
                                AppLanguage.VIETNAMESE -> "Hiển thị mọi lớp bản đồ radar Nhật Bản"
                            },
                            subtitle = when (currentLang) {
                                AppLanguage.JAPANESE -> "雨雲・雷・キキクル・雪以外の追加レイヤー（ひまわり・天気・今後の雨など）をレーダーに表示"
                                AppLanguage.SIMPLIFIED_CHINESE -> "在雷达中显示雨云・雷电・危险度・降雪以外的附加图层（向日葵卫星・天气预报等）"
                                AppLanguage.TRADITIONAL_CHINESE -> "在雷達中顯示雨雲・雷電・危險度・降雪以外的附加圖層（向日葵衛星・天氣預報等）"
                                AppLanguage.KOREAN -> "비구름·낙뢰·위험도·적설 외 추가 레이어(히마와리 위성, 날씨 분포 등)를 레이더에 표시"
                                AppLanguage.ENGLISH -> "Display additional layers (Himawari satellite, weather dist, expected rain, etc.) on radar"
                                AppLanguage.SPANISH -> "Muestra capas adicionales (satélite Himawari, clima, lluvia esperada, etc.) en el radar"
                                AppLanguage.FRENCH -> "Affiche les couches supplémentaires (satellite Himawari, météo, pluie prévue, etc.)"
                                AppLanguage.PORTUGUESE -> "Exibe camadas adicionais (satélite Himawari, clima, chuva prevista, etc.) no radar"
                                AppLanguage.RUSSIAN -> "Отображает дополнительные слои (спутник Himawari, погода, прогноз дождя и др.)"
                                AppLanguage.VIETNAMESE -> "Hiển thị thêm các lớp (vệ tinh Himawari, phân bố thời tiết, dự báo mưa...) trên radar"
                            },
                            icon = Icons.Rounded.Layers,
                            iconBackgroundColor = colorScheme.tertiaryContainer,
                            iconTintColor = colorScheme.onTertiaryContainer,
                            position = ConnectedCardPosition.Bottom,
                            trailing = {
                                Switch(
                                    checked = currentShowAllJapanRadarLayers,
                                    onCheckedChange = { checked ->
                                        expressHaptics.toggle(checked)
                                        currentShowAllJapanRadarLayers = checked
                                        onToggleShowAllJapanRadarLayers(checked)
                                    }
                                )
                            },
                            onClick = {
                                val next = !currentShowAllJapanRadarLayers
                                expressHaptics.toggle(next)
                                currentShowAllJapanRadarLayers = next
                                onToggleShowAllJapanRadarLayers(next)
                            }
                        )
                    }

                    // --- 4. 警報・通知テスト（リリースビルドでの誤発報防止のため DEBUG 限定） ---
                    if (BuildConfig.DEBUG) {
                        SettingsSectionGroup(
                            title = when (currentLang) {
                                AppLanguage.JAPANESE -> "警報・通知テスト"
                                AppLanguage.SIMPLIFIED_CHINESE -> "预警与通知测试"
                                AppLanguage.TRADITIONAL_CHINESE -> "預警與通知測試"
                                AppLanguage.KOREAN -> "경보 및 알림 테스트"
                                AppLanguage.ENGLISH -> "Alert & Notification Tests"
                                AppLanguage.SPANISH -> "Pruebas de alertas y notificaciones"
                                AppLanguage.FRENCH -> "Tests d'alertes et notifications"
                                AppLanguage.PORTUGUESE -> "Testes de alertas e notificações"
                                AppLanguage.RUSSIAN -> "Тестирование оповещений и уведомлений"
                                AppLanguage.VIETNAMESE -> "Kiểm tra cảnh báo & thông báo"
                            }
                        ) {
                            Android15SettingsCard(
                                title = when (currentLang) {
                                    AppLanguage.JAPANESE -> "キキクルをテストする"
                                    AppLanguage.SIMPLIFIED_CHINESE -> "测试危险度分布"
                                    AppLanguage.TRADITIONAL_CHINESE -> "測試危險度分佈"
                                    AppLanguage.KOREAN -> "키키쿠루(위험도 분포) 테스트"
                                    AppLanguage.ENGLISH -> "Test Kikikuru"
                                    AppLanguage.SPANISH -> "Probar Kikikuru"
                                    AppLanguage.FRENCH -> "Tester Kikikuru"
                                    AppLanguage.PORTUGUESE -> "Testar Kikikuru"
                                    AppLanguage.RUSSIAN -> "Тест Kikikuru"
                                    AppLanguage.VIETNAMESE -> "Kiểm tra Kikikuru"
                                },
                                subtitle = when (currentLang) {
                                    AppLanguage.JAPANESE -> "メイン画面にキキクル警戒レベルカードをテスト表示"
                                    AppLanguage.SIMPLIFIED_CHINESE -> "在主界面测试显示危险度分布预警卡片"
                                    AppLanguage.TRADITIONAL_CHINESE -> "在主畫面測試顯示危險度分佈預警卡片"
                                    AppLanguage.KOREAN -> "메인 화면에 키키쿠루 경계 단계 카드를 테스트 표시"
                                    AppLanguage.ENGLISH -> "Display Kikikuru alert card on main screen for testing"
                                    AppLanguage.SPANISH -> "Muestra una tarjeta de alerta Kikikuru de prueba en la pantalla principal"
                                    AppLanguage.FRENCH -> "Affiche une carte d'alerte Kikikuru de test sur l'écran principal"
                                    AppLanguage.PORTUGUESE -> "Exibe um cartão de alerta Kikikuru de teste na tela principal"
                                    AppLanguage.RUSSIAN -> "Показывает тестовую карточку Kikikuru на главном экране"
                                    AppLanguage.VIETNAMESE -> "Hiển thị thử thẻ mức độ nguy hiểm Kikikuru trên màn hình chính"
                                },
                                icon = Icons.Rounded.Warning,
                                iconBackgroundColor = colorScheme.errorContainer,
                                iconTintColor = colorScheme.onErrorContainer,
                                position = ConnectedCardPosition.Top,
                                trailing = {
                                    Switch(
                                        checked = currentKikikuruTest,
                                        onCheckedChange = null
                                    )
                                },
                                onClick = {
                                    val next = !currentKikikuruTest
                                    currentKikikuruTest = next
                                    SettingsDataHolder.isKikikuruTestEnabled = next
                                    onToggleKikikuruTest(next)
                                    if (next) {
                                        KikikuruNotificationManager.sendTestNotification(context, AlertLevel.LEVEL_2)
                                        Toast.makeText(
                                            context,
                                            when (currentLang) {
                                                AppLanguage.JAPANESE -> "キキクルテストをONにしました（メイン画面にカードを表示中）"
                                                AppLanguage.SIMPLIFIED_CHINESE -> "已开启危险度分布测试（主界面显示预警卡片）"
                                                AppLanguage.TRADITIONAL_CHINESE -> "已開啟危險度分佈測試（主畫面顯示預警卡片）"
                                                AppLanguage.KOREAN -> "키키쿠루 테스트를 켰습니다 (메인 화면에 카드 표시 중)"
                                                AppLanguage.ENGLISH -> "Kikikuru test enabled (showing card on main screen)"
                                                AppLanguage.SPANISH -> "Prueba de Kikikuru activada (tarjeta visible en inicio)"
                                                AppLanguage.FRENCH -> "Test Kikikuru activé (carte affichée sur l'accueil)"
                                                AppLanguage.PORTUGUESE -> "Teste Kikikuru ativado (exibindo cartão na tela inicial)"
                                                AppLanguage.RUSSIAN -> "Тест Kikikuru включён (карточка показана на главном экране)"
                                                AppLanguage.VIETNAMESE -> "Đã bật kiểm tra Kikikuru (đang hiển thị thẻ trên màn hình chính)"
                                            },
                                            Toast.LENGTH_SHORT
                                        ).show()
                                    } else {
                                        KikikuruNotificationManager.cancelAll(context)
                                        Toast.makeText(
                                            context,
                                            when (currentLang) {
                                                AppLanguage.JAPANESE -> "キキクルテストをOFFにしました"
                                                AppLanguage.SIMPLIFIED_CHINESE -> "已关闭危险度分布测试"
                                                AppLanguage.TRADITIONAL_CHINESE -> "已關閉危險度分佈測試"
                                                AppLanguage.KOREAN -> "키키쿠루 테스트를 껐습니다"
                                                AppLanguage.ENGLISH -> "Kikikuru test disabled"
                                                AppLanguage.SPANISH -> "Prueba de Kikikuru desactivada"
                                                AppLanguage.FRENCH -> "Test Kikikuru désactivé"
                                                AppLanguage.PORTUGUESE -> "Teste Kikikuru desativado"
                                                AppLanguage.RUSSIAN -> "Тест Kikikuru отключён"
                                                AppLanguage.VIETNAMESE -> "Đã tắt kiểm tra Kikikuru"
                                            },
                                            Toast.LENGTH_SHORT
                                        ).show()
                                    }
                                }
                            )

                            // NWS (米国気象局) 警報テスト
                            Android15SettingsCard(
                                title = when (currentLang) {
                                    AppLanguage.JAPANESE -> "NWS 米国気象警報テスト"
                                    AppLanguage.SIMPLIFIED_CHINESE -> "测试美国NWS气象预警"
                                    AppLanguage.TRADITIONAL_CHINESE -> "測試美國NWS氣象預警"
                                    AppLanguage.KOREAN -> "NWS 미국 기상 특보 테스트"
                                    AppLanguage.ENGLISH -> "Test NWS US Weather Alert"
                                    AppLanguage.SPANISH -> "Probar alerta meteorológica NWS (EE. UU.)"
                                    AppLanguage.FRENCH -> "Tester l'alerte météo NWS (États-Unis)"
                                    AppLanguage.PORTUGUESE -> "Testar alerta meteorológico NWS (EUA)"
                                    AppLanguage.RUSSIAN -> "Тест метеооповещений NWS (США)"
                                    AppLanguage.VIETNAMESE -> "Kiểm tra cảnh báo thời tiết NWS (Hoa Kỳ)"
                                },
                                subtitle = when (currentLang) {
                                    AppLanguage.JAPANESE -> "メイン画面に竜巻警報・鉄砲水注意報カードをテスト表示"
                                    AppLanguage.SIMPLIFIED_CHINESE -> "在主屏测试显示龙卷风警报与山洪预警卡片"
                                    AppLanguage.TRADITIONAL_CHINESE -> "在主螢幕測試顯示龍捲風警報與暴洪預警卡片"
                                    AppLanguage.KOREAN -> "메인 화면에 토네이도 경보 및 돌발 홍수 주의보 카드 테스트 표시"
                                    AppLanguage.ENGLISH -> "Display Tornado Warning & Flash Flood Watch on main screen"
                                    AppLanguage.SPANISH -> "Muestra aviso de tornado y vigilancia de inundaciones en la pantalla principal"
                                    AppLanguage.FRENCH -> "Affiche une alerte tornade et vigilance crue éclair sur l'écran principal"
                                    AppLanguage.PORTUGUESE -> "Exibe alerta de tornado e aviso de enchente na tela principal"
                                    AppLanguage.RUSSIAN -> "Показывает предупреждение о торнадо и паводке на главном экране"
                                    AppLanguage.VIETNAMESE -> "Hiển thị thử cảnh báo lốc xoáy và lũ quét trên màn hình chính"
                                },
                                icon = Icons.Rounded.CrisisAlert,
                                iconBackgroundColor = colorScheme.errorContainer,
                                iconTintColor = colorScheme.onErrorContainer,
                                position = ConnectedCardPosition.Middle,
                                trailing = {
                                    Switch(
                                        checked = currentNwsTest,
                                        onCheckedChange = null
                                    )
                                },
                                onClick = {
                                    val next = !currentNwsTest
                                    currentNwsTest = next
                                    SettingsDataHolder.isNwsTestEnabled = next
                                    onToggleNwsTest(next)
                                    Toast.makeText(
                                        context,
                                        when (currentLang) {
                                            AppLanguage.JAPANESE -> if (next) "NWSテスト警報をONにしました" else "NWSテスト警報をOFFにしました"
                                            AppLanguage.SIMPLIFIED_CHINESE -> if (next) "已开启NWS测试预警" else "已关闭NWS测试预警"
                                            AppLanguage.TRADITIONAL_CHINESE -> if (next) "已開啟NWS測試預警" else "已關閉NWS測試預警"
                                            AppLanguage.KOREAN -> if (next) "NWS 테스트 경보를 켰습니다" else "NWS 테스트 경보를 껐습니다"
                                            AppLanguage.ENGLISH -> if (next) "NWS test alerts enabled" else "NWS test alerts disabled"
                                            AppLanguage.SPANISH -> if (next) "Alertas de prueba NWS activadas" else "Alertas de prueba NWS desactivadas"
                                            AppLanguage.FRENCH -> if (next) "Alertes de test NWS activées" else "Alertes de test NWS désactivées"
                                            AppLanguage.PORTUGUESE -> if (next) "Alertas de teste NWS ativados" else "Alertas de teste NWS desativados"
                                            AppLanguage.RUSSIAN -> if (next) "Тестовые оповещения NWS включены" else "Тестовые оповещения NWS отключены"
                                            AppLanguage.VIETNAMESE -> if (next) "Đã bật cảnh báo thử nghiệm NWS" else "Đã tắt cảnh báo thử nghiệm NWS"
                                        },
                                        Toast.LENGTH_SHORT
                                    ).show()
                                }
                            )

                            // GDACS (全球自然災害警報) テスト
                            Android15SettingsCard(
                                title = when (currentLang) {
                                    AppLanguage.JAPANESE -> "GDACS 全球自然災害警報テスト"
                                    AppLanguage.SIMPLIFIED_CHINESE -> "测试GDACS全球灾害预警"
                                    AppLanguage.TRADITIONAL_CHINESE -> "測試GDACS全球災害預警"
                                    AppLanguage.KOREAN -> "GDACS 글로벌 재난 경보 테스트"
                                    AppLanguage.ENGLISH -> "Test GDACS Global Disaster Alert"
                                    AppLanguage.SPANISH -> "Probar alerta global GDACS"
                                    AppLanguage.FRENCH -> "Tester l'alerte mondiale GDACS"
                                    AppLanguage.PORTUGUESE -> "Testar alerta global GDACS"
                                    AppLanguage.RUSSIAN -> "Тест глобальных оповещений GDACS"
                                    AppLanguage.VIETNAMESE -> "Kiểm tra cảnh báo thiên tai toàn cầu GDACS"
                                },
                                subtitle = when (currentLang) {
                                    AppLanguage.JAPANESE -> "メイン画面にスーパータイフーン・大地震カードをテスト表示"
                                    AppLanguage.SIMPLIFIED_CHINESE -> "在主屏测试显示超级台风与重大地震警报卡片"
                                    AppLanguage.TRADITIONAL_CHINESE -> "在主螢幕測試顯示超級颱風與重大地震警報卡片"
                                    AppLanguage.KOREAN -> "메인 화면에 슈퍼 태풍 및 대형 지진 경보 카드 테스트 표시"
                                    AppLanguage.ENGLISH -> "Display Super Typhoon & Major Earthquake on main screen"
                                    AppLanguage.SPANISH -> "Muestra supertifón y terremoto mayor en la pantalla principal"
                                    AppLanguage.FRENCH -> "Affiche super typhon et séisme majeur sur l'écran principal"
                                    AppLanguage.PORTUGUESE -> "Exibe supertufão e grande terremoto na tela principal"
                                    AppLanguage.RUSSIAN -> "Показывает супертайфун и сильное землетрясение на главном экране"
                                    AppLanguage.VIETNAMESE -> "Hiển thị thử siêu bão và động đất lớn trên màn hình chính"
                                },
                                icon = Icons.Rounded.Public,
                                iconBackgroundColor = colorScheme.tertiaryContainer,
                                iconTintColor = colorScheme.onTertiaryContainer,
                                position = ConnectedCardPosition.Middle,
                                trailing = {
                                    Switch(
                                        checked = currentGdacsTest,
                                        onCheckedChange = null
                                    )
                                },
                                onClick = {
                                    val next = !currentGdacsTest
                                    currentGdacsTest = next
                                    SettingsDataHolder.isGdacsTestEnabled = next
                                    onToggleGdacsTest(next)
                                    Toast.makeText(
                                        context,
                                        when (currentLang) {
                                            AppLanguage.JAPANESE -> if (next) "GDACSテスト警報をONにしました" else "GDACSテスト警報をOFFにしました"
                                            AppLanguage.SIMPLIFIED_CHINESE -> if (next) "已开启GDACS测试预警" else "已关闭GDACS测试预警"
                                            AppLanguage.TRADITIONAL_CHINESE -> if (next) "已開啟GDACS測試預警" else "已關閉GDACS測試預警"
                                            AppLanguage.KOREAN -> if (next) "GDACS 테스트 경보를 켰습니다" else "GDACS 테스트 경보를 껐습니다"
                                            AppLanguage.ENGLISH -> if (next) "GDACS test alerts enabled" else "GDACS test alerts disabled"
                                            AppLanguage.SPANISH -> if (next) "Alertas de prueba GDACS activadas" else "Alertas de prueba GDACS desactivadas"
                                            AppLanguage.FRENCH -> if (next) "Alertes de test GDACS activées" else "Alertes de test GDACS désactivées"
                                            AppLanguage.PORTUGUESE -> if (next) "Alertas de teste GDACS ativados" else "Alertas de teste GDACS desativados"
                                            AppLanguage.RUSSIAN -> if (next) "Тестовые оповещения GDACS включены" else "Тестовые оповещения GDACS отключены"
                                            AppLanguage.VIETNAMESE -> if (next) "Đã bật cảnh báo thử nghiệm GDACS" else "Đã tắt cảnh báo thử nghiệm GDACS"
                                        },
                                        Toast.LENGTH_SHORT
                                    ).show()
                                }
                            )

                            // WMO (世界気象警報) テスト
                            Android15SettingsCard(
                                title = when (currentLang) {
                                    AppLanguage.JAPANESE -> "WMO 世界気象警報テスト"
                                    AppLanguage.SIMPLIFIED_CHINESE -> "测试WMO世界气象警报"
                                    AppLanguage.TRADITIONAL_CHINESE -> "測試WMO世界氣象警報"
                                    AppLanguage.KOREAN -> "WMO 세계 기상 경보 테스트"
                                    AppLanguage.ENGLISH -> "Test WMO Weather Alerts"
                                    AppLanguage.SPANISH -> "Probar alertas meteorológicas OMM"
                                    AppLanguage.FRENCH -> "Tester les alertes météo OMM"
                                    AppLanguage.PORTUGUESE -> "Testar alertas meteorológicos OMM"
                                    AppLanguage.RUSSIAN -> "Тест метеооповещений ВМО"
                                    AppLanguage.VIETNAMESE -> "Kiểm tra cảnh báo thời tiết WMO"
                                },
                                subtitle = when (currentLang) {
                                    AppLanguage.JAPANESE -> "特別警戒(赤)・警戒(橙)・注意(黄)のWMO警報カードをテスト表示"
                                    AppLanguage.SIMPLIFIED_CHINESE -> "在主屏测试显示特别警戒(红)/警戒(橙)/注意(黄)WMO预警"
                                    AppLanguage.TRADITIONAL_CHINESE -> "在主螢幕測試顯示特別警戒(紅)/警戒(橙)/注意(黃)WMO預警"
                                    AppLanguage.KOREAN -> "특별 경계(빨강)·경계(주황)·주의(노랑) WMO 경보 카드 테스트 표시"
                                    AppLanguage.ENGLISH -> "Display sample WMO alerts with Red, Orange, Yellow severity"
                                    AppLanguage.SPANISH -> "Muestra alertas de ejemplo OMM (rojo, naranja, amarillo)"
                                    AppLanguage.FRENCH -> "Affiche des exemples d'alertes OMM (rouge, orange, jaune)"
                                    AppLanguage.PORTUGUESE -> "Exibe alertas de exemplo da OMM (vermelho, laranja, amarelo)"
                                    AppLanguage.RUSSIAN -> "Показывает примеры оповещений ВМО (красный, оранжевый, жёлтый)"
                                    AppLanguage.VIETNAMESE -> "Hiển thị mẫu cảnh báo WMO mức Đỏ, Cam và Vàng"
                                },
                                icon = Icons.Rounded.Public,
                                iconBackgroundColor = colorScheme.primaryContainer,
                                iconTintColor = colorScheme.onPrimaryContainer,
                                position = ConnectedCardPosition.Middle,
                                trailing = {
                                    Switch(
                                        checked = currentWmoTest,
                                        onCheckedChange = null
                                    )
                                },
                                onClick = {
                                    val next = !currentWmoTest
                                    currentWmoTest = next
                                    SettingsDataHolder.isWmoTestEnabled = next
                                    onToggleWmoTest(next)
                                    Toast.makeText(
                                        context,
                                        when (currentLang) {
                                            AppLanguage.JAPANESE -> if (next) "WMOテスト警報をONにしました" else "WMOテスト警報をOFFにしました"
                                            AppLanguage.SIMPLIFIED_CHINESE -> if (next) "已开启WMO测试预警" else "已关闭WMO测试预警"
                                            AppLanguage.TRADITIONAL_CHINESE -> if (next) "已開啟WMO測試預警" else "已關閉WMO測試預警"
                                            AppLanguage.KOREAN -> if (next) "WMO 테스트 경보를 켰습니다" else "WMO 테스트 경보를 껐습니다"
                                            AppLanguage.ENGLISH -> if (next) "WMO test alerts enabled" else "WMO test alerts disabled"
                                            AppLanguage.SPANISH -> if (next) "Alertas de prueba OMM activadas" else "Alertas de prueba OMM desactivadas"
                                            AppLanguage.FRENCH -> if (next) "Alertes de test OMM activées" else "Alertes de test OMM désactivées"
                                            AppLanguage.PORTUGUESE -> if (next) "Alertas de teste OMM ativados" else "Alertas de teste OMM desativados"
                                            AppLanguage.RUSSIAN -> if (next) "Тестовые оповещения ВМО включены" else "Тестовые оповещения ВМО отключены"
                                            AppLanguage.VIETNAMESE -> if (next) "Đã bật cảnh báo thử nghiệm WMO" else "Đã tắt cảnh báo thử nghiệm WMO"
                                        },
                                        Toast.LENGTH_SHORT
                                    ).show()
                                }
                            )

                            // MeteoAlarm (欧州気象警報) テスト
                            Android15SettingsCard(
                                title = when (currentLang) {
                                    AppLanguage.JAPANESE -> "MeteoAlarm 欧州気象警報テスト"
                                    AppLanguage.SIMPLIFIED_CHINESE -> "测试MeteoAlarm欧洲气象预警"
                                    AppLanguage.TRADITIONAL_CHINESE -> "測試MeteoAlarm歐洲氣象警報"
                                    AppLanguage.KOREAN -> "MeteoAlarm 유럽 기상 경보 테스트"
                                    AppLanguage.ENGLISH -> "Test MeteoAlarm European Alerts"
                                    AppLanguage.SPANISH -> "Probar alertas europeas MeteoAlarm"
                                    AppLanguage.FRENCH -> "Tester les alertes européennes MeteoAlarm"
                                    AppLanguage.PORTUGUESE -> "Testar alertas europeus MeteoAlarm"
                                    AppLanguage.RUSSIAN -> "Тест европейских оповещений MeteoAlarm"
                                    AppLanguage.VIETNAMESE -> "Kiểm tra cảnh báo châu Âu MeteoAlarm"
                                },
                                subtitle = when (currentLang) {
                                    AppLanguage.JAPANESE -> "特別警戒(雪崩)・警戒(暴風)・注意(大雨)の欧州警報カードをテスト表示"
                                    AppLanguage.SIMPLIFIED_CHINESE -> "在主屏测试显示特别警戒(雪崩)/警戒(大风)/注意(暴雨)欧洲预警"
                                    AppLanguage.TRADITIONAL_CHINESE -> "在主螢幕測試顯示特別警戒(雪崩)/警戒(大風)/注意(暴雨)歐洲警報"
                                    AppLanguage.KOREAN -> "특별 경계(눈사태)·경계(강풍)·주의(호우) 유럽 경보 카드 테스트 표시"
                                    AppLanguage.ENGLISH -> "Display sample European alerts (Avalanche, Wind, Rain)"
                                    AppLanguage.SPANISH -> "Muestra alertas europeas de ejemplo (avalancha, viento, lluvia)"
                                    AppLanguage.FRENCH -> "Affiche des exemples d'alertes européennes (avalanche, vent, pluie)"
                                    AppLanguage.PORTUGUESE -> "Exibe alertas europeus de exemplo (avalanche, vento, chuva)"
                                    AppLanguage.RUSSIAN -> "Показывает примеры европейских оповещений (лавина, ветер, дождь)"
                                    AppLanguage.VIETNAMESE -> "Hiển thị mẫu cảnh báo châu Âu (Tuyết lở, Gió mạnh, Mưa lớn)"
                                },
                                icon = Icons.Rounded.Warning,
                                iconBackgroundColor = colorScheme.secondaryContainer,
                                iconTintColor = colorScheme.onSecondaryContainer,
                                position = ConnectedCardPosition.Middle,
                                trailing = {
                                    Switch(
                                        checked = currentMeteoAlarmTest,
                                        onCheckedChange = null
                                    )
                                },
                                onClick = {
                                    val next = !currentMeteoAlarmTest
                                    currentMeteoAlarmTest = next
                                    SettingsDataHolder.isMeteoAlarmTestEnabled = next
                                    onToggleMeteoAlarmTest(next)
                                    Toast.makeText(
                                        context,
                                        when (currentLang) {
                                            AppLanguage.JAPANESE -> if (next) "MeteoAlarmテスト警報をONにしました" else "MeteoAlarmテスト警報をOFFにしました"
                                            AppLanguage.SIMPLIFIED_CHINESE -> if (next) "已开启MeteoAlarm测试预警" else "已关闭MeteoAlarm测试预警"
                                            AppLanguage.TRADITIONAL_CHINESE -> if (next) "已開啟MeteoAlarm測試預警" else "已關閉MeteoAlarm測試預警"
                                            AppLanguage.KOREAN -> if (next) "MeteoAlarm 테스트 경보를 켰습니다" else "MeteoAlarm 테스트 경보를 껐습니다"
                                            AppLanguage.ENGLISH -> if (next) "MeteoAlarm test alerts enabled" else "MeteoAlarm test alerts disabled"
                                            AppLanguage.SPANISH -> if (next) "Alertas de prueba MeteoAlarm activadas" else "Alertas de prueba MeteoAlarm desactivadas"
                                            AppLanguage.FRENCH -> if (next) "Alertes de test MeteoAlarm activées" else "Alertes de test MeteoAlarm désactivées"
                                            AppLanguage.PORTUGUESE -> if (next) "Alertas de teste MeteoAlarm ativados" else "Alertas de teste MeteoAlarm desativados"
                                            AppLanguage.RUSSIAN -> if (next) "Тестовые оповещения MeteoAlarm включены" else "Тестовые оповещения MeteoAlarm отключены"
                                            AppLanguage.VIETNAMESE -> if (next) "Đã bật cảnh báo thử nghiệm MeteoAlarm" else "Đã tắt cảnh báo thử nghiệm MeteoAlarm"
                                        },
                                        Toast.LENGTH_SHORT
                                    ).show()
                                }
                            )

                            // 雨雲接近・降雨LiveUpdatesテスト
                            val demoStateLabel = when (precipitationDemoStatus) {
                                RainStatus.RAIN_EXPECTED_TONIGHT -> when (currentLang) {
                                    AppLanguage.JAPANESE -> "ON: 今夜の雨 (21時頃・80%)"
                                    AppLanguage.SIMPLIFIED_CHINESE -> "开启: 今夜有雨 (21:00・80%)"
                                    AppLanguage.TRADITIONAL_CHINESE -> "開啟: 今夜有雨 (21:00・80%)"
                                    AppLanguage.KOREAN -> "ON: 오늘 밤 비 (21시경·80%)"
                                    AppLanguage.ENGLISH -> "ON: Tonight's rain (21:00, 80%)"
                                    AppLanguage.SPANISH -> "ON: Lluvia esta noche (21:00, 80%)"
                                    AppLanguage.FRENCH -> "ON : Pluie ce soir (21h00, 80 %)"
                                    AppLanguage.PORTUGUESE -> "ON: Chuva hoje à noite (21:00, 80%)"
                                    AppLanguage.RUSSIAN -> "ВКЛ.: Дождь сегодня вечером (21:00, 80%)"
                                    AppLanguage.VIETNAMESE -> "BẬT: Mưa tối nay (21:00, 80%)"
                                }
                                RainStatus.RAIN_APPROACHING -> when (currentLang) {
                                    AppLanguage.JAPANESE -> "ON: 接近中 (あと20分)"
                                    AppLanguage.SIMPLIFIED_CHINESE -> "开启: 接近中 (20分钟后)"
                                    AppLanguage.TRADITIONAL_CHINESE -> "開啟: 接近中 (20分鐘後)"
                                    AppLanguage.KOREAN -> "ON: 접근 중 (20분 후)"
                                    AppLanguage.ENGLISH -> "ON: Approaching (20 min)"
                                    AppLanguage.SPANISH -> "ON: Acercándose (20 min)"
                                    AppLanguage.FRENCH -> "ON : En approche (20 min)"
                                    AppLanguage.PORTUGUESE -> "ON: Aproximando-se (20 min)"
                                    AppLanguage.RUSSIAN -> "ВКЛ.: Приближается (20 мин)"
                                    AppLanguage.VIETNAMESE -> "BẬT: Mưa sắp đến (20 phút)"
                                }
                                RainStatus.RAINING -> when (currentLang) {
                                    AppLanguage.JAPANESE -> "ON: 降雨中 (あと35分)"
                                    AppLanguage.SIMPLIFIED_CHINESE -> "开启: 降雨中 (剩35分钟)"
                                    AppLanguage.TRADITIONAL_CHINESE -> "開啟: 降雨中 (剩35分鐘)"
                                    AppLanguage.KOREAN -> "ON: 강수 중 (35분 남음)"
                                    AppLanguage.ENGLISH -> "ON: Raining (35 min)"
                                    AppLanguage.SPANISH -> "ON: Lloviendo (35 min)"
                                    AppLanguage.FRENCH -> "ON : Pluie en cours (35 min)"
                                    AppLanguage.PORTUGUESE -> "ON: Chovendo (35 min)"
                                    AppLanguage.RUSSIAN -> "ВКЛ.: Идёт дождь (35 мин)"
                                    AppLanguage.VIETNAMESE -> "BẬT: Đang mưa (còn 35 phút)"
                                }
                                else -> when (currentLang) {
                                    AppLanguage.JAPANESE -> "OFF (実データ表示)"
                                    AppLanguage.SIMPLIFIED_CHINESE -> "关闭 (实际数据)"
                                    AppLanguage.TRADITIONAL_CHINESE -> "關閉 (實際數據)"
                                    AppLanguage.KOREAN -> "OFF (실제 데이터)"
                                    AppLanguage.ENGLISH -> "OFF (Actual data)"
                                    AppLanguage.SPANISH -> "OFF (Datos reales)"
                                    AppLanguage.FRENCH -> "OFF (Données réelles)"
                                    AppLanguage.PORTUGUESE -> "OFF (Dados reais)"
                                    AppLanguage.RUSSIAN -> "ВЫКЛ. (Реальные данные)"
                                    AppLanguage.VIETNAMESE -> "TẮT (Dữ liệu thực)"
                                }
                            }
                            Android15SettingsCard(
                                title = when (currentLang) {
                                    AppLanguage.JAPANESE -> "雨雲LiveUpdates・カウントダウンテスト"
                                    AppLanguage.SIMPLIFIED_CHINESE -> "降雨实时动态与倒计时测试"
                                    AppLanguage.TRADITIONAL_CHINESE -> "降雨即時動態與倒數計時測試"
                                    AppLanguage.KOREAN -> "비구름 실시간 업데이트·카운트다운 테스트"
                                    AppLanguage.ENGLISH -> "Test Rain Live Updates Countdown"
                                    AppLanguage.SPANISH -> "Probar cuenta regresiva de lluvia en vivo"
                                    AppLanguage.FRENCH -> "Tester le compte à rebours pluie en direct"
                                    AppLanguage.PORTUGUESE -> "Testar contagem regressiva de chuva ao vivo"
                                    AppLanguage.RUSSIAN -> "Тест таймера дождя в реальном времени"
                                    AppLanguage.VIETNAMESE -> "Kiểm tra đếm ngược mưa trực tiếp"
                                },
                                subtitle = when (currentLang) {
                                    AppLanguage.JAPANESE -> "現在: $demoStateLabel / タップで切替 (今夜の雨 → 接近中 → 降雨中 → 実データ)"
                                    AppLanguage.SIMPLIFIED_CHINESE -> "当前: $demoStateLabel / 点击切换 (今夜有雨 → 接近中 → 降雨中 → 实际数据)"
                                    AppLanguage.TRADITIONAL_CHINESE -> "目前: $demoStateLabel / 點擊切換 (今夜有雨 → 接近中 → 降雨中 → 實際數據)"
                                    AppLanguage.KOREAN -> "현재: $demoStateLabel / 탭하여 전환 (오늘 밤 비 → 접근 중 → 강수 중 → 실제 데이터)"
                                    AppLanguage.ENGLISH -> "Current: $demoStateLabel / Tap to cycle"
                                    AppLanguage.SPANISH -> "Actual: $demoStateLabel / Toca para cambiar"
                                    AppLanguage.FRENCH -> "Actuel : $demoStateLabel / Appuyer pour changer"
                                    AppLanguage.PORTUGUESE -> "Atual: $demoStateLabel / Toque para alternar"
                                    AppLanguage.RUSSIAN -> "Текущий: $demoStateLabel / Нажмите для смены"
                                    AppLanguage.VIETNAMESE -> "Hiện tại: $demoStateLabel / Chạm để chuyển chế độ"
                                },
                                icon = Icons.Rounded.WaterDrop,
                                iconBackgroundColor = colorScheme.primaryContainer,
                                iconTintColor = colorScheme.onPrimaryContainer,
                                position = ConnectedCardPosition.Bottom,
                                trailing = {
                                    Switch(
                                        checked = precipitationDemoStatus != null,
                                        onCheckedChange = { checked ->
                                            expressHaptics.toggle(checked)
                                            if (checked) {
                                                onCyclePrecipitationDemo()
                                            } else {
                                                onClearPrecipitationDemo()
                                                Toast.makeText(
                                                    context,
                                                    when (currentLang) {
                                                        AppLanguage.JAPANESE -> "雨雲予測テストをOFFにしました（実データ表示）"
                                                        AppLanguage.SIMPLIFIED_CHINESE -> "已关闭降雨预测测试（显示实际数据）"
                                                        AppLanguage.TRADITIONAL_CHINESE -> "已關閉降雨預測測試（顯示實際數據）"
                                                        AppLanguage.KOREAN -> "비구름 예보 테스트를 껐습니다 (실제 데이터 표시)"
                                                        AppLanguage.ENGLISH -> "Rain nowcast test OFF (showing actual data)"
                                                        AppLanguage.SPANISH -> "Prueba de lluvia desactivada (datos reales)"
                                                        AppLanguage.FRENCH -> "Test de prévision pluie désactivé (données réelles)"
                                                        AppLanguage.PORTUGUESE -> "Teste de previsão de chuva desativado (dados reais)"
                                                        AppLanguage.RUSSIAN -> "Тест прогноза дождя выключен (реальные данные)"
                                                        AppLanguage.VIETNAMESE -> "Đã tắt kiểm tra dự báo mưa (hiển thị dữ liệu thực)"
                                                    },
                                                    Toast.LENGTH_SHORT
                                                ).show()
                                            }
                                        }
                                    )
                                },
                                onClick = {
                                    val nextStatus = when (precipitationDemoStatus) {
                                        null -> RainStatus.RAIN_EXPECTED_TONIGHT
                                        RainStatus.RAIN_EXPECTED_TONIGHT -> RainStatus.RAIN_APPROACHING
                                        RainStatus.RAIN_APPROACHING -> RainStatus.RAINING
                                        RainStatus.RAINING -> null
                                        else -> null
                                    }
                                    onCyclePrecipitationDemo()
                                    val toastMsg = when (nextStatus) {
                                        RainStatus.RAIN_EXPECTED_TONIGHT -> when (currentLang) {
                                            AppLanguage.JAPANESE -> "テスト表示: 今夜の雨 (21時頃・80%)"
                                            AppLanguage.SIMPLIFIED_CHINESE -> "测试预览: 今夜有雨 (21:00・80%)"
                                            AppLanguage.TRADITIONAL_CHINESE -> "測試預覽: 今夜有雨 (21:00・80%)"
                                            AppLanguage.KOREAN -> "테스트 미리보기: 오늘 밤 비 (21시경·80%)"
                                            AppLanguage.ENGLISH -> "Test preview: Tonight's rain (21:00, 80%)"
                                            AppLanguage.SPANISH -> "Vista previa: Lluvia esta noche (21:00, 80%)"
                                            AppLanguage.FRENCH -> "Aperçu test : Pluie ce soir (21h00, 80 %)"
                                            AppLanguage.PORTUGUESE -> "Prévia de teste: Chuva hoje à noite (21:00, 80%)"
                                            AppLanguage.RUSSIAN -> "Тест: Дождь сегодня вечером (21:00, 80%)"
                                            AppLanguage.VIETNAMESE -> "Xem thử: Mưa tối nay (21:00, 80%)"
                                        }
                                        RainStatus.RAIN_APPROACHING -> when (currentLang) {
                                            AppLanguage.JAPANESE -> "テスト表示: 雨雲接近中 (あと20分)"
                                            AppLanguage.SIMPLIFIED_CHINESE -> "测试预览: 降雨接近中 (20分钟后)"
                                            AppLanguage.TRADITIONAL_CHINESE -> "測試預覽: 降雨接近中 (20分鐘後)"
                                            AppLanguage.KOREAN -> "테스트 미리보기: 비구름 접근 중 (20분 후)"
                                            AppLanguage.ENGLISH -> "Test preview: Rain approaching (20 min)"
                                            AppLanguage.SPANISH -> "Vista previa: Lluvia acercándose (20 min)"
                                            AppLanguage.FRENCH -> "Aperçu test : Pluie en approche (20 min)"
                                            AppLanguage.PORTUGUESE -> "Prévia de teste: Chuva se aproximando (20 min)"
                                            AppLanguage.RUSSIAN -> "Тест: Приближается дождь (20 мин)"
                                            AppLanguage.VIETNAMESE -> "Xem thử: Mưa sắp đến (20 phút)"
                                        }
                                        RainStatus.RAINING -> when (currentLang) {
                                            AppLanguage.JAPANESE -> "テスト表示: 降雨中 (あと35分)"
                                            AppLanguage.SIMPLIFIED_CHINESE -> "测试预览: 降雨中 (剩35分钟)"
                                            AppLanguage.TRADITIONAL_CHINESE -> "測試預覽: 降雨中 (剩35分鐘)"
                                            AppLanguage.KOREAN -> "테스트 미리보기: 강수 중 (35분 남음)"
                                            AppLanguage.ENGLISH -> "Test preview: Raining (35 min)"
                                            AppLanguage.SPANISH -> "Vista previa: Lloviendo (35 min)"
                                            AppLanguage.FRENCH -> "Aperçu test : Pluie en cours (35 min)"
                                            AppLanguage.PORTUGUESE -> "Prévia de teste: Chovendo (35 min)"
                                            AppLanguage.RUSSIAN -> "Тест: Идёт дождь (35 мин)"
                                            AppLanguage.VIETNAMESE -> "Xem thử: Đang mưa (còn 35 phút)"
                                        }
                                        else -> when (currentLang) {
                                            AppLanguage.JAPANESE -> "雨雲予測テストをOFFにしました（実データ表示）"
                                            AppLanguage.SIMPLIFIED_CHINESE -> "已关闭降雨预测测试（显示实际数据）"
                                            AppLanguage.TRADITIONAL_CHINESE -> "已關閉降雨預測測試（顯示實際數據）"
                                            AppLanguage.KOREAN -> "비구름 예보 테스트를 껐습니다 (실제 데이터 표시)"
                                            AppLanguage.ENGLISH -> "Rain nowcast test OFF (showing actual data)"
                                            AppLanguage.SPANISH -> "Prueba de lluvia desactivada (datos reales)"
                                            AppLanguage.FRENCH -> "Test de prévision pluie désactivé (données réelles)"
                                            AppLanguage.PORTUGUESE -> "Teste de previsão de chuva desativado (dados reais)"
                                            AppLanguage.RUSSIAN -> "Тест прогноза дождя выключен (реальные данные)"
                                            AppLanguage.VIETNAMESE -> "Đã tắt kiểm tra dự báo mưa (hiển thị dữ liệu thực)"
                                        }
                                    }
                                    Toast.makeText(context, toastMsg, Toast.LENGTH_SHORT).show()
                                }
                            )
                        }
                    } // end if (BuildConfig.DEBUG)

                    // --- 5. UIプレビュー ---
                    SettingsSectionGroup(
                        title = when (currentLang) {
                            AppLanguage.JAPANESE -> "UIプレビュー"
                            AppLanguage.SIMPLIFIED_CHINESE -> "界面预览"
                            AppLanguage.TRADITIONAL_CHINESE -> "介面預覽"
                            AppLanguage.KOREAN -> "UI 미리보기"
                            AppLanguage.ENGLISH -> "UI Previews"
                            AppLanguage.SPANISH -> "Vistas previas de UI"
                            AppLanguage.FRENCH -> "Aperçus d'interface"
                            AppLanguage.PORTUGUESE -> "Prévias de UI"
                            AppLanguage.RUSSIAN -> "Предпросмотр интерфейса"
                            AppLanguage.VIETNAMESE -> "Xem trước giao diện"
                        }
                    ) {
                        var showCardsPreview by rememberSaveable { mutableStateOf(false) }
                        Android15SettingsCard(
                            title = when (currentLang) {
                                AppLanguage.JAPANESE -> "気象警報・警戒レベルカードUIプレビュー"
                                AppLanguage.SIMPLIFIED_CHINESE -> "气象预警与警戒等级卡片预览"
                                AppLanguage.TRADITIONAL_CHINESE -> "氣象預警與警戒等級卡片預覽"
                                AppLanguage.KOREAN -> "기상 특보·경계 단계 카드 UI 미리보기"
                                AppLanguage.ENGLISH -> "Alert & Warning Card UI Preview"
                                AppLanguage.SPANISH -> "Vista previa de tarjetas de alerta"
                                AppLanguage.FRENCH -> "Aperçu des cartes d'alerte météo"
                                AppLanguage.PORTUGUESE -> "Prévia dos cartões de alerta"
                                AppLanguage.RUSSIAN -> "Предпросмотр карточек оповещений"
                                AppLanguage.VIETNAMESE -> "Xem trước thẻ cảnh báo & mức độ nguy hiểm"
                            },
                            subtitle = if (showCardsPreview) {
                                when (currentLang) {
                                    AppLanguage.JAPANESE -> "タップして折りたたむ"
                                    AppLanguage.SIMPLIFIED_CHINESE -> "点击收起预览"
                                    AppLanguage.TRADITIONAL_CHINESE -> "點擊收合預覽"
                                    AppLanguage.KOREAN -> "탭하여 접기"
                                    AppLanguage.ENGLISH -> "Tap to collapse"
                                    AppLanguage.SPANISH -> "Toca para contraer"
                                    AppLanguage.FRENCH -> "Appuyez pour réduire"
                                    AppLanguage.PORTUGUESE -> "Toque para recolher"
                                    AppLanguage.RUSSIAN -> "Нажмите, чтобы свернуть"
                                    AppLanguage.VIETNAMESE -> "Chạm để thu gọn"
                                }
                            } else {
                                when (currentLang) {
                                    AppLanguage.JAPANESE -> "タップして全カードを表示"
                                    AppLanguage.SIMPLIFIED_CHINESE -> "点击展开全部预警卡片"
                                    AppLanguage.TRADITIONAL_CHINESE -> "點擊展開全部預警卡片"
                                    AppLanguage.KOREAN -> "탭하여 모든 카드 표시"
                                    AppLanguage.ENGLISH -> "Tap to preview all alert cards"
                                    AppLanguage.SPANISH -> "Toca para ver todas las tarjetas"
                                    AppLanguage.FRENCH -> "Appuyez pour afficher toutes les cartes"
                                    AppLanguage.PORTUGUESE -> "Toque para visualizar todos os cartões"
                                    AppLanguage.RUSSIAN -> "Нажмите для просмотра всех карточек"
                                    AppLanguage.VIETNAMESE -> "Chạm để xem tất cả thẻ cảnh báo"
                                }
                            },
                            icon = Icons.Rounded.NotificationsActive,
                            iconBackgroundColor = colorScheme.secondaryContainer,
                            iconTintColor = colorScheme.onSecondaryContainer,
                            position = ConnectedCardPosition.Single,
                            trailing = {
                                Icon(
                                    imageVector = if (showCardsPreview) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                    contentDescription = null,
                                    tint = colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                                    modifier = Modifier.size(22.dp)
                                )
                            },
                            onClick = { showCardsPreview = !showCardsPreview }
                        )

                        AnimatedVisibility(
                            visible = showCardsPreview,
                            enter = fadeIn() + expandVertically(),
                            exit = fadeOut() + shrinkVertically()
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 12.dp, bottom = 4.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                val previewTitle = when (currentLang) {
                                    AppLanguage.ENGLISH -> "◆ Kikikuru Alert Level Cards (12SidedShape)"
                                    AppLanguage.SIMPLIFIED_CHINESE -> "◆ 气象厅警戒等级卡片 (12SidedShape)"
                                    AppLanguage.TRADITIONAL_CHINESE -> "◆ 氣象廳警戒等級卡片 (12SidedShape)"
                                    AppLanguage.KOREAN -> "◆ 키키쿠루 경계 단계 카드 (12SidedShape)"
                                    AppLanguage.JAPANESE -> "◆ キキクル警戒レベルカード (12SidedShape)"
                                    AppLanguage.SPANISH -> "◆ Tarjetas de nivel de alerta Kikikuru (12SidedShape)"
                                    AppLanguage.FRENCH -> "◆ Cartes de niveau d'alerte Kikikuru (12SidedShape)"
                                    AppLanguage.PORTUGUESE -> "◆ Cartões de nível de alerta Kikikuru (12SidedShape)"
                                    AppLanguage.RUSSIAN -> "◆ Карточки уровней опасности Kikikuru (12SidedShape)"
                                    AppLanguage.VIETNAMESE -> "◆ Thẻ mức độ cảnh báo Kikikuru (12SidedShape)"
                                }
                                Text(
                                    text = previewTitle,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = colorScheme.onSurface
                                )
                                com.expressiveaether.app.ui.components.KikikuruAlertCard(
                                    alertLevel = AlertLevel.LEVEL_5,
                                    language = currentLang
                                )
                                com.expressiveaether.app.ui.components.KikikuruAlertCard(
                                    alertLevel = AlertLevel.LEVEL_4,
                                    language = currentLang
                                )
                                com.expressiveaether.app.ui.components.KikikuruAlertCard(
                                    alertLevel = AlertLevel.LEVEL_3,
                                    language = currentLang
                                )
                                com.expressiveaether.app.ui.components.KikikuruAlertCard(
                                    alertLevel = AlertLevel.LEVEL_2,
                                    language = currentLang
                                )

                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = when (currentLang) {
                                        AppLanguage.JAPANESE -> "◆ 気象警報・注意報カード"
                                        AppLanguage.SIMPLIFIED_CHINESE -> "◆ 气象警报与注意报卡片"
                                        AppLanguage.TRADITIONAL_CHINESE -> "◆ 氣象警報與注意報卡片"
                                        AppLanguage.KOREAN -> "◆ 기상 경보·주의보 카드"
                                        AppLanguage.ENGLISH -> "◆ Weather Warning & Advisory Cards"
                                        AppLanguage.SPANISH -> "◆ Tarjetas de alertas y avisos"
                                        AppLanguage.FRENCH -> "◆ Cartes d'alertes et vigilances"
                                        AppLanguage.PORTUGUESE -> "◆ Cartões de alertas e avisos"
                                        AppLanguage.RUSSIAN -> "◆ Карточки предупреждений и оповещений"
                                        AppLanguage.VIETNAMESE -> "◆ Thẻ cảnh báo & lưu ý thời tiết"
                                    },
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = colorScheme.onSurface
                                )
                                com.expressiveaether.app.ui.components.WeatherWarningCard(
                                    type = com.expressiveaether.app.ui.components.WeatherWarningType.WARNING,
                                    title = "大雨警報・洪水警報",
                                    description = "大雨および河川の増水・氾濫に警戒してください。"
                                )
                                com.expressiveaether.app.ui.components.WeatherWarningCard(
                                    type = com.expressiveaether.app.ui.components.WeatherWarningType.SPECIAL_WARNING,
                                    title = "Severe Weather Warning",
                                    description = "Flash flooding and dangerous conditions are expected."
                                )
                                com.expressiveaether.app.ui.components.WeatherWarningCard(
                                    type = com.expressiveaether.app.ui.components.WeatherWarningType.ADVISORY,
                                    title = "雷注意報・強風注意報",
                                    description = "急な強い雨や落雷、突風に注意してください。"
                                )
                            }
                        }
                    }
                }
            }

            var selectedCategoryName by rememberSaveable(initialSection) {
                mutableStateOf(
                    when (initialSection) {
                        SettingsDataHolder.SECTION_APPEARANCE -> SettingsPaneCategory.APPEARANCE.name
                        SettingsDataHolder.SECTION_SOURCES -> SettingsPaneCategory.SOURCES.name
                        "app_info" -> SettingsPaneCategory.APP_INFO.name
                        SettingsDataHolder.SECTION_DEBUG -> SettingsPaneCategory.DEBUG.name
                        else -> SettingsPaneCategory.GENERAL.name
                    }
                )
            }
            val selectedCategory = SettingsPaneCategory.entries
                .firstOrNull { it.name == selectedCategoryName }
                ?.takeIf { it != SettingsPaneCategory.DEBUG || isDebugUnlocked }
                ?: SettingsPaneCategory.GENERAL

            BoxWithConstraints(modifier = modifier.fillMaxSize()) {
                val isTwoPane = maxWidth >= 600.dp
                var predictiveBackProgress by remember { mutableFloatStateOf(0f) }
                var predictiveBackEdge by remember { mutableIntStateOf(0) }

                PredictiveBackHandler(
                    enabled = !isDirectSubPageLaunch && if (isTwoPane) (currentSubPage == "language" || currentSubPage == "experimental") else currentSubPage != null
                ) { progressFlow ->
                    try {
                        progressFlow.collect { event ->
                            predictiveBackProgress = event.progress
                            predictiveBackEdge = event.swipeEdge
                        }
                        predictiveBackProgress = 0f
                        handleSubPageBack()
                    } catch (_: CancellationException) {
                        predictiveBackProgress = 0f
                    }
                }

                if (isTwoPane) {
                    val visibleCategories = remember(isDebugUnlocked) {
                        buildList {
                            add(SettingsPaneCategory.GENERAL)
                            add(SettingsPaneCategory.APPEARANCE)
                            add(SettingsPaneCategory.SOURCES)
                            add(SettingsPaneCategory.APP_INFO)
                            if (isDebugUnlocked) add(SettingsPaneCategory.DEBUG)
                        }
                    }
                    val leftPaneWidth = (maxWidth * 0.34f).coerceIn(240.dp, 340.dp)
                    val leftScrollState = rememberScrollState()
                    val rightScrollState = rememberScrollState()

                    LaunchedEffect(selectedCategory.name) {
                        rightScrollState.scrollTo(0)
                    }

                    val categoryTitle: (SettingsPaneCategory) -> String = { category ->
                        when (category) {
                            SettingsPaneCategory.APPEARANCE -> strings.appearanceTitle
                            SettingsPaneCategory.GENERAL -> strings.generalSettingsTitle
                            SettingsPaneCategory.SOURCES -> strings.dataSourcesTitle
                            SettingsPaneCategory.APP_INFO -> strings.aboutTitle
                            SettingsPaneCategory.DEBUG -> strings.debugSettingsTitle
                        }
                    }
                    val categorySubtitle: (SettingsPaneCategory) -> String = { category ->
                        when (category) {
                            SettingsPaneCategory.APPEARANCE -> when (currentLang) {
                                AppLanguage.JAPANESE -> "テーマ・ガラス表現・図形"
                                AppLanguage.SIMPLIFIED_CHINESE -> "主题配色与视觉效果"
                                AppLanguage.TRADITIONAL_CHINESE -> "主題配色與視覺效果"
                                AppLanguage.KOREAN -> "테마·유리 효과·도형"
                                AppLanguage.ENGLISH -> "Theme, Glass & Shapes"
                                AppLanguage.SPANISH -> "Tema, cristal y formas"
                                AppLanguage.FRENCH -> "Thème, verre et formes"
                                AppLanguage.PORTUGUESE -> "Tema, vidro e formas"
                                AppLanguage.RUSSIAN -> "Тема, стекло и формы"
                                AppLanguage.VIETNAMESE -> "Chủ đề, kính mờ & hình khối"
                            }
                            SettingsPaneCategory.GENERAL -> "${currentLang.displayName} • ${if (currentUnit == TemperatureUnit.CELSIUS) "°C" else "°F"}"
                            SettingsPaneCategory.SOURCES -> when (currentLang) {
                                AppLanguage.JAPANESE -> "レーダー・世界の警報・キャッシュ"
                                AppLanguage.SIMPLIFIED_CHINESE -> "雷达・全球警报・缓存管理"
                                AppLanguage.TRADITIONAL_CHINESE -> "雷達・全球警報・快取管理"
                                AppLanguage.KOREAN -> "레이더·글로벌 경보·캐시"
                                AppLanguage.ENGLISH -> "Radar, Global Alerts & Cache"
                                AppLanguage.SPANISH -> "Radar, alertas globales y caché"
                                AppLanguage.FRENCH -> "Radar, alertes mondiales et cache"
                                AppLanguage.PORTUGUESE -> "Radar, alertas globais e cache"
                                AppLanguage.RUSSIAN -> "Радар, оповещения и кэш"
                                AppLanguage.VIETNAMESE -> "Radar, cảnh báo & bộ nhớ đệm"
                            }
                            SettingsPaneCategory.APP_INFO -> "Ver $versionName"
                            SettingsPaneCategory.DEBUG -> when (currentLang) {
                                AppLanguage.JAPANESE -> "シミュレーション・UI確認"
                                AppLanguage.SIMPLIFIED_CHINESE -> "模拟测试与界面预览"
                                AppLanguage.TRADITIONAL_CHINESE -> "模擬測試與介面預覽"
                                AppLanguage.KOREAN -> "시뮬레이션·UI 미리보기"
                                AppLanguage.ENGLISH -> "Simulation & Previews"
                                AppLanguage.SPANISH -> "Simulación y vistas previas"
                                AppLanguage.FRENCH -> "Simulation et aperçus"
                                AppLanguage.PORTUGUESE -> "Simulação e prévias"
                                AppLanguage.RUSSIAN -> "Симуляция и предпросмотр"
                                AppLanguage.VIETNAMESE -> "Mô phỏng & xem trước"
                            }
                        }
                    }
                    val categoryIcon: (SettingsPaneCategory) -> androidx.compose.ui.graphics.vector.ImageVector = { category ->
                        when (category) {
                            SettingsPaneCategory.APPEARANCE -> Icons.Rounded.Palette
                            SettingsPaneCategory.GENERAL -> Icons.Rounded.Tune
                            SettingsPaneCategory.SOURCES -> Icons.Rounded.Storage
                            SettingsPaneCategory.APP_INFO -> Icons.Rounded.Info
                            SettingsPaneCategory.DEBUG -> Icons.Rounded.BugReport
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(colorScheme.surfaceContainer)
                    ) {
                        // ================= 左ペイン（親カテゴリ一覧） =================
                        Column(
                            modifier = Modifier
                                .width(leftPaneWidth)
                                .fillMaxHeight()
                                .statusBarsPadding()
                                .navigationBarsPadding()
                                .padding(horizontal = 14.dp, vertical = 12.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                IconButton(
                                    onClick = onBack,
                                    modifier = Modifier.pressScaleEffect()
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                        contentDescription = strings.close,
                                        tint = colorScheme.onSurface
                                    )
                                }
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = strings.settingsTitle,
                                    style = MaterialTheme.typography.headlineSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            Spacer(modifier = Modifier.height(12.dp))

                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .verticalScroll(leftScrollState),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                visibleCategories.forEach { category ->
                                    val isSelected = category == selectedCategory
                                    Surface(
                                        onClick = {
                                            expressHaptics.play(ExpressiveHapticPattern.SOFT_TAP)
                                            selectedCategoryName = category.name
                                            currentSubPage = null
                                        },
                                        shape = RoundedCornerShape(22.dp),
                                        color = if (isSelected) colorScheme.primaryContainer else Color.Transparent,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 14.dp, vertical = 13.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(38.dp)
                                                    .clip(CircleShape)
                                                    .background(
                                                        if (isSelected) colorScheme.primary
                                                        else colorScheme.surfaceContainerHigh
                                                    ),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    imageVector = categoryIcon(category),
                                                    contentDescription = null,
                                                    tint = if (isSelected) colorScheme.onPrimary else colorScheme.onSurfaceVariant,
                                                    modifier = Modifier.size(20.dp)
                                                )
                                            }
                                            Spacer(modifier = Modifier.width(12.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = categoryTitle(category),
                                                    style = MaterialTheme.typography.titleMedium,
                                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                                                    color = if (isSelected) colorScheme.onPrimaryContainer else colorScheme.onSurface,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Spacer(modifier = Modifier.height(2.dp))
                                                Text(
                                                    text = categorySubtitle(category),
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = if (isSelected) colorScheme.onPrimaryContainer.copy(alpha = 0.8f) else colorScheme.onSurfaceVariant,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // ================= 右ペイン（選択カテゴリの詳細設定） =================
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .statusBarsPadding()
                                .navigationBarsPadding()
                                .padding(top = 12.dp, end = 16.dp, bottom = 16.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(28.dp),
                                color = colorScheme.surface,
                                tonalElevation = 1.dp,
                                modifier = Modifier.fillMaxSize()
                            ) {
                                val paneTargetKey = when {
                                    selectedCategory == SettingsPaneCategory.GENERAL && currentSubPage == "language" -> "sub:language"
                                    selectedCategory == SettingsPaneCategory.GENERAL && currentSubPage == "experimental" -> "sub:experimental"
                                    selectedCategory == SettingsPaneCategory.APP_INFO -> "cat:APP_INFO"
                                    else -> "cat:${selectedCategory.name}"
                                }
                                AnimatedContent(
                                    targetState = paneTargetKey,
                                    transitionSpec = {
                                        val enteringSub = targetState.startsWith("sub:") && !initialState.startsWith("sub:")
                                        val exitingSub = !targetState.startsWith("sub:") && initialState.startsWith("sub:")
                                        when {
                                            enteringSub -> (
                                                slideInHorizontally(
                                                    animationSpec = tween(280, easing = FastOutSlowInEasing)
                                                ) { it / 4 } + fadeIn(tween(220))
                                            ) togetherWith (
                                                slideOutHorizontally(
                                                    animationSpec = tween(240, easing = FastOutSlowInEasing)
                                                ) { -it / 8 } + fadeOut(tween(160))
                                            )
                                            exitingSub -> (
                                                slideInHorizontally(
                                                    animationSpec = tween(260, easing = FastOutSlowInEasing)
                                                ) { -it / 8 } + fadeIn(tween(200))
                                            ) togetherWith (
                                                slideOutHorizontally(
                                                    animationSpec = tween(260, easing = FastOutSlowInEasing)
                                                ) { it / 4 } + fadeOut(tween(180))
                                            )
                                            else -> fadeIn(tween(180)) togetherWith fadeOut(tween(140))
                                        }
                                    },
                                    label = "twoPaneContentTransition"
                                ) { targetKey ->
                                    val isSubTarget = targetKey.startsWith("sub:")
                                    val subBackScale = if (isSubTarget) 1f - 0.08f * predictiveBackProgress else 1f
                                    val subBackShiftDir = if (predictiveBackEdge == 1) -1f else 1f
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .graphicsLayer {
                                                scaleX = subBackScale
                                                scaleY = subBackScale
                                                translationX = if (isSubTarget) subBackShiftDir * 32.dp.toPx() * predictiveBackProgress else 0f
                                                alpha = if (isSubTarget) 1f - 0.14f * predictiveBackProgress else 1f
                                            }
                                    ) {
                                        if (targetKey == "sub:language") {
                                            LanguageSelectionScreen(
                                                currentLanguage = currentLang,
                                                onSelectLanguage = { newLang ->
                                                    currentLang = newLang
                                                    SettingsDataHolder.language = newLang
                                                    onSelectLanguage(newLang)
                                                },
                                                onBack = { currentSubPage = null },
                                                useWindowInsets = false
                                            )
                                        } else if (targetKey == "sub:experimental") {
                                            renderExperimentalSubScreen(
                                                { currentSubPage = null },
                                                true
                                            )
                                        } else if (targetKey == "cat:APP_INFO") {
                                            AppInfoScreen(
                                                versionName = versionName,
                                                versionCode = versionCode,
                                                appIconBitmap = appIconBitmap,
                                                language = currentLang,
                                                isDebugUnlocked = isDebugUnlocked,
                                                onUnlockDebug = {
                                                    isDebugUnlocked = true
                                                    prefs.edit().putBoolean("debug_settings_unlocked", true).apply()
                                                },
                                                onLockDebug = {
                                                    isDebugUnlocked = false
                                                    MoonPhaseSimulator.clear(context)
                                                    prefs.edit().putBoolean("debug_settings_unlocked", false).apply()
                                                },
                                                onBack = { selectedCategoryName = SettingsPaneCategory.GENERAL.name },
                                                embeddedInPane = true
                                            )
                                        } else {
                                            Column(modifier = Modifier.fillMaxSize()) {
                                                Row(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .padding(horizontal = 24.dp, vertical = 18.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = categoryIcon(selectedCategory),
                                                        contentDescription = null,
                                                        tint = colorScheme.primary,
                                                        modifier = Modifier.size(22.dp)
                                                    )
                                                    Text(
                                                        text = categoryTitle(selectedCategory),
                                                        style = MaterialTheme.typography.titleLarge,
                                                        fontWeight = FontWeight.Bold,
                                                        color = colorScheme.onSurface
                                                    )
                                                }
                                                HorizontalDivider(color = colorScheme.outlineVariant.copy(alpha = 0.45f))
                                                Column(
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .verticalScroll(rightScrollState)
                                                        .padding(horizontal = 20.dp, vertical = 16.dp),
                                                    verticalArrangement = Arrangement.spacedBy(16.dp)
                                                ) {
                                                    when (selectedCategory) {
                                                        SettingsPaneCategory.APPEARANCE -> renderAppearanceSection()
                                                        SettingsPaneCategory.GENERAL -> renderGeneralSection(
                                                            { currentSubPage = "language" },
                                                            { currentSubPage = "experimental" },
                                                            { selectedCategoryName = SettingsPaneCategory.APP_INFO.name },
                                                            false
                                                        )
                                                        SettingsPaneCategory.SOURCES -> renderSourcesSection()
                                                        SettingsPaneCategory.DEBUG -> if (isDebugUnlocked) renderDebugSection()
                                                        SettingsPaneCategory.APP_INFO -> Unit
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                } else {
                    // ================= スマホ / 折りたたみ閉時（従来の1ペイン表示） =================
                    if (currentSubPage == "app_info") {
                        AppInfoScreen(
                            versionName = versionName,
                            versionCode = versionCode,
                            appIconBitmap = appIconBitmap,
                            language = currentLang,
                            isDebugUnlocked = isDebugUnlocked,
                            onUnlockDebug = {
                                isDebugUnlocked = true
                                prefs.edit().putBoolean("debug_settings_unlocked", true).apply()
                            },
                            onLockDebug = {
                                isDebugUnlocked = false
                                MoonPhaseSimulator.clear(context)
                                prefs.edit().putBoolean("debug_settings_unlocked", false).apply()
                            },
                            onBack = handleSubPageBack
                        )
                    } else if (currentSubPage == "language") {
                        LanguageSelectionScreen(
                            currentLanguage = currentLang,
                            onSelectLanguage = { newLang ->
                                currentLang = newLang
                                SettingsDataHolder.language = newLang
                                onSelectLanguage(newLang)
                            },
                            onBack = handleSubPageBack
                        )
                    } else if (currentSubPage == "experimental") {
                        renderExperimentalSubScreen(handleSubPageBack, false)
                    } else {
                        val screenTitle = when {
                            initialSection == SettingsDataHolder.SECTION_APPEARANCE -> strings.appearanceTitle
                            initialSection == SettingsDataHolder.SECTION_GENERAL -> strings.generalSettingsTitle
                            initialSection == SettingsDataHolder.SECTION_SOURCES -> strings.dataSourcesTitle
                            initialSection == SettingsDataHolder.SECTION_DEBUG && isDebugUnlocked -> strings.debugSettingsTitle
                            else -> strings.settingsTitle
                        }

                        Scaffold(
                            modifier = Modifier
                                .fillMaxSize()
                                .nestedScroll(scrollBehavior.nestedScrollConnection),
                            topBar = {
                                LargeTopAppBar(
                                    title = {
                                        Text(
                                            text = screenTitle,
                                            style = MaterialTheme.typography.headlineMedium,
                                            fontWeight = FontWeight.Bold
                                        )
                                    },
                                    navigationIcon = {
                                        IconButton(
                                            onClick = onBack,
                                            modifier = Modifier.pressScaleEffect()
                                        ) {
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                                contentDescription = strings.close,
                                                tint = colorScheme.onSurface
                                            )
                                        }
                                    },
                                    colors = TopAppBarDefaults.topAppBarColors(
                                        containerColor = colorScheme.surface,
                                        scrolledContainerColor = colorScheme.surfaceContainer
                                    ),
                                    scrollBehavior = scrollBehavior
                                )
                            },
                            containerColor = colorScheme.surface
                        ) { innerPadding ->
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(top = innerPadding.calculateTopPadding())
                                    .verticalScroll(rememberScrollState())
                                    .padding(horizontal = 16.dp)
                                    .padding(top = 8.dp, bottom = innerPadding.calculateBottomPadding() + 24.dp),
                                verticalArrangement = Arrangement.spacedBy(16.dp)
                            ) {
                                if (initialSection == SettingsDataHolder.SECTION_GENERAL || initialSection == SettingsDataHolder.SECTION_ALL) {
                                    renderGeneralSection(
                                        {
                                            val intent = Intent(context, LanguageSelectionActivity::class.java)
                                            context.startActivity(intent)
                                        },
                                        {
                                            SettingsDataHolder.weatherData = weather
                                            val intent = Intent(context, ExperimentalFeaturesActivity::class.java)
                                            context.startActivity(intent)
                                        },
                                        {
                                            val intent = Intent(context, AppInfoActivity::class.java)
                                            context.startActivity(intent)
                                        },
                                        true
                                    )
                                }
                                if (initialSection == SettingsDataHolder.SECTION_APPEARANCE || initialSection == SettingsDataHolder.SECTION_ALL) {
                                    renderAppearanceSection()
                                }
                                if (initialSection == SettingsDataHolder.SECTION_SOURCES || initialSection == SettingsDataHolder.SECTION_ALL) {
                                    renderSourcesSection()
                                }
                                if (isDebugUnlocked && (initialSection == SettingsDataHolder.SECTION_DEBUG || initialSection == SettingsDataHolder.SECTION_ALL)) {
                                    renderDebugSection()
                                }
                            }
                        }
                    }
                }
            }

            // ================= ダイアログ群 =================
            // 1. 温度単位ダイアログ
            if (showTempUnitDialog) {
                val celsiusText = when (currentLang) {
                    AppLanguage.JAPANESE -> "摂氏 (°C)"
                    AppLanguage.SIMPLIFIED_CHINESE -> "摄氏度 (°C)"
                    AppLanguage.TRADITIONAL_CHINESE -> "攝氏度 (°C)"
                    AppLanguage.KOREAN -> "섭씨 (°C)"
                    AppLanguage.ENGLISH -> "Celsius (°C)"
                    AppLanguage.SPANISH -> "Celsius (°C)"
                    AppLanguage.FRENCH -> "Celsius (°C)"
                    AppLanguage.PORTUGUESE -> "Celsius (°C)"
                    AppLanguage.RUSSIAN -> "Цельсий (°C)"
                    AppLanguage.VIETNAMESE -> "Độ C (°C)"
                }
                val fahrenheitText = when (currentLang) {
                    AppLanguage.JAPANESE -> "華氏 (°F)"
                    AppLanguage.SIMPLIFIED_CHINESE -> "华氏度 (°F)"
                    AppLanguage.TRADITIONAL_CHINESE -> "華氏度 (°F)"
                    AppLanguage.KOREAN -> "화씨 (°F)"
                    AppLanguage.ENGLISH -> "Fahrenheit (°F)"
                    AppLanguage.SPANISH -> "Fahrenheit (°F)"
                    AppLanguage.FRENCH -> "Fahrenheit (°F)"
                    AppLanguage.PORTUGUESE -> "Fahrenheit (°F)"
                    AppLanguage.RUSSIAN -> "Фаренгейт (°F)"
                    AppLanguage.VIETNAMESE -> "Độ F (°F)"
                }
                SingleChoiceDialog(
                    title = strings.tempUnitTitle,
                    options = listOf(
                        TemperatureUnit.CELSIUS to celsiusText,
                        TemperatureUnit.FAHRENHEIT to fahrenheitText
                    ),
                    selectedOption = currentUnit,
                    onOptionSelected = {
                        val previousUnit = currentUnit
                        currentUnit = it
                        if (it != previousUnit) {
                            onToggleTemperatureUnit()
                        }
                    },
                    onDismiss = { showTempUnitDialog = false },
                    cancelText = strings.cancel
                )
            }

            // 3. 風速単位ダイアログ
            if (showWindUnitDialog) {
                val followText = when (currentLang) {
                    AppLanguage.JAPANESE -> "言語に合わせる (推奨)"
                    AppLanguage.SIMPLIFIED_CHINESE -> "跟随语言 (推荐)"
                    AppLanguage.TRADITIONAL_CHINESE -> "跟隨語言 (推薦)"
                    AppLanguage.KOREAN -> "언어 설정에 맞춤 (권장)"
                    AppLanguage.ENGLISH -> "Match Language (Recommended)"
                    AppLanguage.SPANISH -> "Seguir el idioma (Recomendado)"
                    AppLanguage.FRENCH -> "Selon la langue (Recommandé)"
                    AppLanguage.PORTUGUESE -> "Seguir idioma (Recomendado)"
                    AppLanguage.RUSSIAN -> "По языку (Рекомендуется)"
                    AppLanguage.VIETNAMESE -> "Theo ngôn ngữ (Khuyên dùng)"
                }
                val msText = when (currentLang) {
                    AppLanguage.JAPANESE -> "メートル毎秒 (m/s)"
                    AppLanguage.SIMPLIFIED_CHINESE -> "米/秒 (m/s)"
                    AppLanguage.TRADITIONAL_CHINESE -> "公尺/秒 (m/s)"
                    AppLanguage.KOREAN -> "초속 미터 (m/s)"
                    AppLanguage.ENGLISH -> "Meters per second (m/s)"
                    AppLanguage.SPANISH -> "Metros por segundo (m/s)"
                    AppLanguage.FRENCH -> "Mètres par seconde (m/s)"
                    AppLanguage.PORTUGUESE -> "Metros por segundo (m/s)"
                    AppLanguage.RUSSIAN -> "Метры в секунду (m/s)"
                    AppLanguage.VIETNAMESE -> "Mét trên giây (m/s)"
                }
                val kmhText = when (currentLang) {
                    AppLanguage.JAPANESE -> "キロメートル毎時 (km/h)"
                    AppLanguage.SIMPLIFIED_CHINESE -> "公里/小时 (km/h)"
                    AppLanguage.TRADITIONAL_CHINESE -> "公里/小時 (km/h)"
                    AppLanguage.KOREAN -> "시속 킬로미터 (km/h)"
                    AppLanguage.ENGLISH -> "Kilometers per hour (km/h)"
                    AppLanguage.SPANISH -> "Kilómetros por hora (km/h)"
                    AppLanguage.FRENCH -> "Kilomètres par heure (km/h)"
                    AppLanguage.PORTUGUESE -> "Quilômetros por hora (km/h)"
                    AppLanguage.RUSSIAN -> "Километры в час (km/h)"
                    AppLanguage.VIETNAMESE -> "Kilômét trên giờ (km/h)"
                }
                val mphText = when (currentLang) {
                    AppLanguage.JAPANESE -> "マイル毎時 (mph)"
                    AppLanguage.SIMPLIFIED_CHINESE -> "英里/小时 (mph)"
                    AppLanguage.TRADITIONAL_CHINESE -> "英里/小時 (mph)"
                    AppLanguage.KOREAN -> "시속 마일 (mph)"
                    AppLanguage.ENGLISH -> "Miles per hour (mph)"
                    AppLanguage.SPANISH -> "Millas por hora (mph)"
                    AppLanguage.FRENCH -> "Milles par heure (mph)"
                    AppLanguage.PORTUGUESE -> "Milhas por hora (mph)"
                    AppLanguage.RUSSIAN -> "Мили в час (mph)"
                    AppLanguage.VIETNAMESE -> "Dặm trên giờ (mph)"
                }
                SingleChoiceDialog(
                    title = strings.windSpeedUnitTitle,
                    options = listOf(
                        WindSpeedUnit.FOLLOW_LANGUAGE to followText,
                        WindSpeedUnit.MS to msText,
                        WindSpeedUnit.KMH to kmhText,
                        WindSpeedUnit.MPH to mphText
                    ),
                    selectedOption = currentWindUnit,
                    onOptionSelected = {
                        currentWindUnit = it
                        onSelectWindSpeedUnit(it)
                    },
                    onDismiss = { showWindUnitDialog = false },
                    cancelText = strings.cancel
                )
            }

            // 3b. ハプティクス強度ダイアログ
            if (showHapticIntensityDialog) {
                SingleChoiceDialog(
                    title = when (currentLang) {
                        AppLanguage.JAPANESE -> "ハプティクス強度"
                        AppLanguage.SIMPLIFIED_CHINESE -> "触觉反馈强度"
                        AppLanguage.TRADITIONAL_CHINESE -> "觸覺回饋強度"
                        AppLanguage.KOREAN -> "햅틱 강도"
                        AppLanguage.ENGLISH -> "Haptics Intensity"
                        AppLanguage.SPANISH -> "Intensidad háptica"
                        AppLanguage.FRENCH -> "Intensité haptique"
                        AppLanguage.PORTUGUESE -> "Intensidade tátil"
                        AppLanguage.RUSSIAN -> "Интенсивность вибрации"
                        AppLanguage.VIETNAMESE -> "Cường độ rung"
                    },
                    options = HapticIntensity.entries.map { it to it.getLabel(currentLang) },
                    selectedOption = currentHapticIntensity,
                    onOptionSelected = { selected ->
                        currentHapticIntensity = selected
                        expressHaptics.controller?.intensity = selected
                        onSelectHapticIntensity(selected)
                        if (selected != HapticIntensity.OFF) {
                            expressHaptics.play(ExpressiveHapticPattern.SWITCH_ON, bypassThrottle = true)
                        }
                    },
                    onDismiss = { showHapticIntensityDialog = false },
                    cancelText = strings.cancel
                )
            }

            // 3. 天気の自動更新頻度 選択ダイアログ
            if (showWeatherUpdateIntervalDialog) {
                SingleChoiceDialog(
                    title = when (currentLang) {
                        AppLanguage.JAPANESE -> "天気の自動更新頻度"
                        AppLanguage.SIMPLIFIED_CHINESE -> "天气自动刷新频率"
                        AppLanguage.TRADITIONAL_CHINESE -> "天氣自動重新整理頻率"
                        AppLanguage.KOREAN -> "날씨 자동 업데이트 주기"
                        AppLanguage.ENGLISH -> "Weather Update Frequency"
                        AppLanguage.SPANISH -> "Frecuencia de actualización"
                        AppLanguage.FRENCH -> "Fréquence de mise à jour"
                        AppLanguage.PORTUGUESE -> "Frequência de atualização"
                        AppLanguage.RUSSIAN -> "Частота обновления"
                        AppLanguage.VIETNAMESE -> "Tần suất cập nhật thời tiết"
                    },
                    options = WeatherUpdateInterval.entries.map { interval ->
                        interval to interval.getLabel(currentLang)
                    },
                    selectedOption = currentWeatherUpdateInterval,
                    onOptionSelected = {
                        currentWeatherUpdateInterval = it
                        onSelectWeatherUpdateInterval(it)
                        val msg = when (currentLang) {
                            AppLanguage.JAPANESE -> "天気の更新頻度を「${it.getLabel(currentLang)}」に設定しました"
                            AppLanguage.SIMPLIFIED_CHINESE -> "已将天气刷新频率设为「${it.getLabel(currentLang)}」"
                            AppLanguage.TRADITIONAL_CHINESE -> "已將天氣重新整理頻率設為「${it.getLabel(currentLang)}」"
                            AppLanguage.KOREAN -> "날씨 업데이트 주기를 '${it.getLabel(currentLang)}'(으)로 설정했습니다"
                            AppLanguage.ENGLISH -> "Weather update frequency set to \"${it.getLabel(currentLang)}\""
                            AppLanguage.SPANISH -> "Frecuencia de actualización establecida en «${it.getLabel(currentLang)}»"
                            AppLanguage.FRENCH -> "Fréquence de mise à jour réglée sur « ${it.getLabel(currentLang)} »"
                            AppLanguage.PORTUGUESE -> "Frequência de atualização definida para «${it.getLabel(currentLang)}»"
                            AppLanguage.RUSSIAN -> "Частота обновления: «${it.getLabel(currentLang)}»"
                            AppLanguage.VIETNAMESE -> "Đã đặt tần suất cập nhật thành «${it.getLabel(currentLang)}»"
                        }
                        Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                    },
                    onDismiss = { showWeatherUpdateIntervalDialog = false },
                    cancelText = strings.cancel
                )
            }

            // 警戒通知の重要度 選択ダイアログ
            if (showThresholdDialog) {
                val advisoryText = when (currentLang) {
                    AppLanguage.JAPANESE -> "注意報以上（レベル2以上）"
                    AppLanguage.SIMPLIFIED_CHINESE -> "注意报以上 (2级以上)"
                    AppLanguage.TRADITIONAL_CHINESE -> "注意報以上 (2級以上)"
                    AppLanguage.KOREAN -> "주의보 이상 (레벨 2 이상)"
                    AppLanguage.ENGLISH -> "Advisory & Above (Level 2+)"
                    AppLanguage.SPANISH -> "Aviso y superior (Nivel 2+)"
                    AppLanguage.FRENCH -> "Avis et supérieur (Niveau 2+)"
                    AppLanguage.PORTUGUESE -> "Aviso e superior (Nível 2+)"
                    AppLanguage.RUSSIAN -> "Оповещения и выше (Уровень 2+)"
                    AppLanguage.VIETNAMESE -> "Lưu ý trở lên (Cấp 2+)"
                }
                val warningText = when (currentLang) {
                    AppLanguage.JAPANESE -> "警報以上（レベル3以上）"
                    AppLanguage.SIMPLIFIED_CHINESE -> "警报以上 (3级以上)"
                    AppLanguage.TRADITIONAL_CHINESE -> "警報以上 (3級以上)"
                    AppLanguage.KOREAN -> "경보 이상 (레벨 3 이상)"
                    AppLanguage.ENGLISH -> "Warning & Above (Level 3+)"
                    AppLanguage.SPANISH -> "Alerta y superior (Nivel 3+)"
                    AppLanguage.FRENCH -> "Alerte et supérieure (Niveau 3+)"
                    AppLanguage.PORTUGUESE -> "Alerta e superior (Nível 3+)"
                    AppLanguage.RUSSIAN -> "Предупреждения и выше (Уровень 3+)"
                    AppLanguage.VIETNAMESE -> "Cảnh báo trở lên (Cấp 3+)"
                }
                val emergencyText = when (currentLang) {
                    AppLanguage.JAPANESE -> "特別警報・危険のみ（レベル4以上）"
                    AppLanguage.SIMPLIFIED_CHINESE -> "仅特别警报/危险 (4级以上)"
                    AppLanguage.TRADITIONAL_CHINESE -> "僅特別警報/危險 (4級以上)"
                    AppLanguage.KOREAN -> "특별 경보·위험만 (레벨 4 이상)"
                    AppLanguage.ENGLISH -> "Emergency Only (Level 4+)"
                    AppLanguage.SPANISH -> "Solo emergencias (Nivel 4+)"
                    AppLanguage.FRENCH -> "Urgences uniquement (Niveau 4+)"
                    AppLanguage.PORTUGUESE -> "Apenas emergências (Nível 4+)"
                    AppLanguage.RUSSIAN -> "Только экстренные (Уровень 4+)"
                    AppLanguage.VIETNAMESE -> "Chỉ khẩn cấp (Cấp 4+)"
                }
                val offText = when (currentLang) {
                    AppLanguage.JAPANESE -> "通知オフ"
                    AppLanguage.SIMPLIFIED_CHINESE -> "关闭通知"
                    AppLanguage.TRADITIONAL_CHINESE -> "關閉通知"
                    AppLanguage.KOREAN -> "알림 끄기"
                    AppLanguage.ENGLISH -> "Off"
                    AppLanguage.SPANISH -> "Desactivado"
                    AppLanguage.FRENCH -> "Désactivé"
                    AppLanguage.PORTUGUESE -> "Desativado"
                    AppLanguage.RUSSIAN -> "Выкл."
                    AppLanguage.VIETNAMESE -> "Tắt"
                }

                SingleChoiceDialog(
                    title = when (currentLang) {
                        AppLanguage.JAPANESE -> "通知する警戒重要度"
                        AppLanguage.SIMPLIFIED_CHINESE -> "预警通知重要度"
                        AppLanguage.TRADITIONAL_CHINESE -> "預警通知重要度"
                        AppLanguage.KOREAN -> "알림 받을 특보 중요도"
                        AppLanguage.ENGLISH -> "Alert Notification Level"
                        AppLanguage.SPANISH -> "Nivel de notificación de alertas"
                        AppLanguage.FRENCH -> "Niveau de notification d'alerte"
                        AppLanguage.PORTUGUESE -> "Nível de notificação de alertas"
                        AppLanguage.RUSSIAN -> "Уровень уведомлений об угрозах"
                        AppLanguage.VIETNAMESE -> "Mức độ thông báo cảnh báo"
                    },
                    options = listOf(
                        AlertNotificationThreshold.ADVISORY_AND_ABOVE to advisoryText,
                        AlertNotificationThreshold.WARNING_AND_ABOVE to warningText,
                        AlertNotificationThreshold.EMERGENCY_ONLY to emergencyText,
                        AlertNotificationThreshold.OFF to offText
                    ),
                    selectedOption = currentThreshold,
                    onOptionSelected = {
                        currentThreshold = it
                        onSelectAlertNotificationThreshold(it)
                        if (it == AlertNotificationThreshold.OFF) {
                            currentLiveAlertNotification = false
                            onToggleLiveAlertNotification(false)
                        } else {
                            if (!currentLiveAlertNotification) {
                                currentLiveAlertNotification = true
                                onToggleLiveAlertNotification(true)
                            }
                        }
                    },
                    onDismiss = { showThresholdDialog = false },
                    cancelText = strings.cancel
                )
            }

            // 3b. 朝のブリーフィング時刻ピッカー
            if (showBriefingTimePicker) {
                MorningBriefingTimePickerDialog(
                    initialMinutes = currentBriefingTimeMinutes,
                    title = when (currentLang) {
                        AppLanguage.JAPANESE -> "ブリーフィング時刻"
                        AppLanguage.KOREAN -> "브리핑 시간"
                        AppLanguage.SIMPLIFIED_CHINESE -> "简报时间"
                        AppLanguage.TRADITIONAL_CHINESE -> "簡報時間"
                        AppLanguage.ENGLISH -> "Briefing Time"
                        AppLanguage.SPANISH -> "Hora del resumen"
                        AppLanguage.FRENCH -> "Heure du briefing"
                        AppLanguage.PORTUGUESE -> "Hora do resumo"
                        AppLanguage.RUSSIAN -> "Время сводки"
                        AppLanguage.VIETNAMESE -> "Giờ bản tin"
                    },
                    cancelText = strings.cancel,
                    onConfirm = { minutes ->
                        currentBriefingTimeMinutes = minutes
                        onSelectMorningBriefingTime(minutes)
                        showBriefingTimePicker = false
                    },
                    onDismiss = { showBriefingTimePicker = false }
                )
            }

            // 4. データプロバイダーダイアログ
            if (showDataProviderDialog) {
                DataSourcesCreditsDialog(
                    language = currentLang,
                    onDismiss = { showDataProviderDialog = false }
                )
            }

            if (showDataSourcesDialog) {
                DataSourcesCreditsDialog(
                    language = currentLang,
                    onDismiss = { showDataSourcesDialog = false }
                )
            }

            if (showLicenseDialog) {
                OpenSourceLicenseDialog(
                    language = currentLang,
                    onDismiss = { showLicenseDialog = false }
                )
            }

            if (showBgLocationDisclosureDialog) {
                BackgroundLocationDisclosureDialog(
                    language = currentLang,
                    onConfirmProceed = {
                        showBgLocationDisclosureDialog = false
                        CurrentLocationProvider.openAppLocationSettings(context)
                    },
                    onDismiss = { showBgLocationDisclosureDialog = false }
                )
            }

            // 雨雲レーダー提供元 選択ダイアログ
            if (showRadarSourceDialog) {
                val radarSourceOptions = listOf(
                    RadarSourceMode.AUTO to RadarSourceMode.AUTO.title(currentLang),
                    RadarSourceMode.JMA to RadarSourceMode.JMA.title(currentLang),
                    RadarSourceMode.US_NEXRAD_HRRR to RadarSourceMode.US_NEXRAD_HRRR.title(currentLang),
                    RadarSourceMode.RAIN_VIEWER to RadarSourceMode.RAIN_VIEWER.title(currentLang)
                )
                SingleChoiceDialog(
                    title = when (currentLang) {
                        AppLanguage.JAPANESE -> "雨雲レーダー提供元"
                        AppLanguage.SIMPLIFIED_CHINESE -> "降水雷达图源"
                        AppLanguage.TRADITIONAL_CHINESE -> "降雨雷達圖資來源"
                        AppLanguage.KOREAN -> "강수 레이더 데이터 출처"
                        AppLanguage.ENGLISH -> "Precipitation Radar Source"
                        AppLanguage.SPANISH -> "Fuente del radar de precipitaciones"
                        AppLanguage.FRENCH -> "Source du radar de précipitations"
                        AppLanguage.PORTUGUESE -> "Fonte do radar de precipitação"
                        AppLanguage.RUSSIAN -> "Источник радара осадков"
                        AppLanguage.VIETNAMESE -> "Nguồn radar mưa"
                    },
                    options = radarSourceOptions,
                    selectedOption = currentRadarSourceMode,
                    onOptionSelected = { mode ->
                        currentRadarSourceMode = mode
                        radarRepo.setSourceMode(mode)
                        showRadarSourceDialog = false
                    },
                    onDismiss = { showRadarSourceDialog = false },
                    cancelText = strings.cancel
                )
            }

            // 5. キャッシュ消去確認ダイアログ
            if (showClearCacheDialog) {
                ClearCacheConfirmationDialog(
                    title = strings.clearCacheTitle,
                    message = strings.clearCacheConfirmMessage,
                    confirmText = when (currentLang) {
                        AppLanguage.JAPANESE -> "消去"
                        AppLanguage.SIMPLIFIED_CHINESE -> "清除"
                        AppLanguage.TRADITIONAL_CHINESE -> "清除"
                        AppLanguage.KOREAN -> "삭제"
                        AppLanguage.ENGLISH -> "Clear"
                        AppLanguage.SPANISH -> "Borrar"
                        AppLanguage.FRENCH -> "Effacer"
                        AppLanguage.PORTUGUESE -> "Limpar"
                        AppLanguage.RUSSIAN -> "Очистить"
                        AppLanguage.VIETNAMESE -> "Xóa"
                    },
                    cancelText = strings.cancel,
                    onConfirm = {
                        showClearCacheDialog = false
                        onClearCache?.invoke()
                        Toast.makeText(context, strings.clearCacheSuccess, Toast.LENGTH_SHORT).show()
                    },
                    onDismiss = { showClearCacheDialog = false }
                )
            }

            // 6. 天候シミュレーションダイアログ
            if (showSimulationDialog) {
                WeatherSimulationDialog(
                    language = currentLang,
                    onSelect = { cond, isD ->
                        onSelectPreviewCondition?.invoke(cond, isD)
                        showSimulationDialog = false
                    },
                    onDismiss = { showSimulationDialog = false },
                    cancelText = strings.cancel,
                    resetText = strings.debugResetPreview
                )
            }

            // 7. 月の満ち欠けシミュレーターダイアログ
            if (showMoonSimulationDialog) {
                MoonPhaseSimulationDialog(
                    language = currentLang,
                    onDismiss = { showMoonSimulationDialog = false },
                    closeText = strings.close
                )
            }
        }
    }
}

@Composable
private fun SettingsSectionGroup(
    title: String,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
        )
        Android15CardGroup(content = content)
    }
}

@Composable
private fun ThemePresetHorizontalPicker(
    currentPreset: ThemePreset,
    language: AppLanguage,
    onSelectPreset: (ThemePreset) -> Unit,
    modifier: Modifier = Modifier
) {
    val colorScheme = MaterialTheme.colorScheme
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
        color = colorScheme.surfaceContainer,
        tonalElevation = 0.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val fixedPresets = listOf(
                ThemePreset.SKY_OCEAN,
                ThemePreset.EMERALD_FOREST,
                ThemePreset.SUNSET_AMBER,
                ThemePreset.LAVENDER_TWILIGHT,
                ThemePreset.SAKURA_BLOSSOM,
                ThemePreset.MIDNIGHT_SLATE
            )
            fixedPresets.forEach { preset ->
                val isSelected = currentPreset == preset
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(preset.previewPrimary)
                        .then(
                            if (isSelected) {
                                Modifier.border(
                                    width = 3.dp,
                                    color = colorScheme.onSurface,
                                    shape = CircleShape
                                )
                            } else Modifier
                        )
                        .clickable { onSelectPreset(preset) },
                    contentAlignment = Alignment.Center
                ) {
                    if (isSelected) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = preset.displayName(language),
                            tint = Color.White,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DarkModeToggleSection(
    currentThemeMode: ThemeMode,
    isDark: Boolean,
    language: AppLanguage,
    onSelectThemeMode: (ThemeMode) -> Unit,
    modifier: Modifier = Modifier
) {
    val colorScheme = MaterialTheme.colorScheme

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        val expressHaptics = LocalExpressiveHaptics.current
        Text(
            text = when (language) {
                AppLanguage.JAPANESE -> "ダークモード"
                AppLanguage.SIMPLIFIED_CHINESE -> "深色模式"
                AppLanguage.TRADITIONAL_CHINESE -> "深色模式"
                AppLanguage.KOREAN -> "다크 모드"
                AppLanguage.ENGLISH -> "Dark Theme"
                AppLanguage.SPANISH -> "Tema oscuro"
                AppLanguage.FRENCH -> "Thème sombre"
                AppLanguage.PORTUGUESE -> "Tema escuro"
                AppLanguage.RUSSIAN -> "Тёмная тема"
                AppLanguage.VIETNAMESE -> "Chế độ tối"
            },
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = colorScheme.primary,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
        )

        Android15CardGroup {
            // 1. 天候に追従
            Android15SettingsCard(
                title = when (language) {
                    AppLanguage.JAPANESE -> "天候に追従"
                    AppLanguage.SIMPLIFIED_CHINESE -> "跟随天气 (昼夜)"
                    AppLanguage.TRADITIONAL_CHINESE -> "隨天氣變換 (晝夜)"
                    AppLanguage.KOREAN -> "날씨에 맞춤"
                    AppLanguage.ENGLISH -> "Follow Weather"
                    AppLanguage.SPANISH -> "Seguir el clima"
                    AppLanguage.FRENCH -> "Suivre la météo"
                    AppLanguage.PORTUGUESE -> "Seguir o clima"
                    AppLanguage.RUSSIAN -> "По погоде"
                    AppLanguage.VIETNAMESE -> "Theo thời tiết"
                },
                subtitle = when (language) {
                    AppLanguage.JAPANESE -> "日の出・日の入りの時間帯に連動"
                    AppLanguage.SIMPLIFIED_CHINESE -> "根据日出日落时间自动切换"
                    AppLanguage.TRADITIONAL_CHINESE -> "根據日出日落時間自動切換"
                    AppLanguage.KOREAN -> "일출·일몰 시간에 맞춰 자동 전환"
                    AppLanguage.ENGLISH -> "Adapts to sunrise and sunset"
                    AppLanguage.SPANISH -> "Se adapta al amanecer y atardecer"
                    AppLanguage.FRENCH -> "S'adapte au lever et coucher du soleil"
                    AppLanguage.PORTUGUESE -> "Adapta-se ao nascer e pôr do sol"
                    AppLanguage.RUSSIAN -> "Подстраивается под восход и закат"
                    AppLanguage.VIETNAMESE -> "Tự động theo giờ bình minh và hoàng hôn"
                },
                icon = Icons.Rounded.WbSunny,
                iconBackgroundColor = colorScheme.primaryContainer,
                iconTintColor = colorScheme.onPrimaryContainer,
                position = ConnectedCardPosition.Top,
                trailing = {
                    Switch(
                        checked = currentThemeMode == ThemeMode.WEATHER,
                        onCheckedChange = { checked ->
                            expressHaptics.toggle(checked)
                            val newMode = if (checked) ThemeMode.WEATHER else (if (isDark) ThemeMode.DARK else ThemeMode.LIGHT)
                            onSelectThemeMode(newMode)
                        }
                    )
                },
                onClick = {
                    val toWeather = currentThemeMode != ThemeMode.WEATHER
                    expressHaptics.toggle(toWeather)
                    val newMode = if (toWeather) ThemeMode.WEATHER else (if (isDark) ThemeMode.DARK else ThemeMode.LIGHT)
                    onSelectThemeMode(newMode)
                }
            )

            // 2. デバイスに追従
            Android15SettingsCard(
                title = when (language) {
                    AppLanguage.JAPANESE -> "デバイスに追従"
                    AppLanguage.SIMPLIFIED_CHINESE -> "跟随系统设置"
                    AppLanguage.TRADITIONAL_CHINESE -> "跟隨系統設定"
                    AppLanguage.KOREAN -> "시스템 설정에 맞춤"
                    AppLanguage.ENGLISH -> "Follow System"
                    AppLanguage.SPANISH -> "Seguir al sistema"
                    AppLanguage.FRENCH -> "Suivre le système"
                    AppLanguage.PORTUGUESE -> "Seguir o sistema"
                    AppLanguage.RUSSIAN -> "Как в системе"
                    AppLanguage.VIETNAMESE -> "Theo hệ thống"
                },
                subtitle = when (language) {
                    AppLanguage.JAPANESE -> "端末のダークモード設定に連動"
                    AppLanguage.SIMPLIFIED_CHINESE -> "与设备的深色模式开关保持同步"
                    AppLanguage.TRADITIONAL_CHINESE -> "與設備的深色模式開關保持同步"
                    AppLanguage.KOREAN -> "기기의 다크 모드 설정과 동기화"
                    AppLanguage.ENGLISH -> "Matches device system theme"
                    AppLanguage.SPANISH -> "Coincide con el tema del dispositivo"
                    AppLanguage.FRENCH -> "Correspond au thème système de l'appareil"
                    AppLanguage.PORTUGUESE -> "Combina com o tema do sistema do dispositivo"
                    AppLanguage.RUSSIAN -> "Соответствует системной теме устройства"
                    AppLanguage.VIETNAMESE -> "Đồng bộ với giao diện tối của thiết bị"
                },
                icon = Icons.Rounded.Smartphone,
                iconBackgroundColor = colorScheme.secondaryContainer,
                iconTintColor = colorScheme.onSecondaryContainer,
                position = ConnectedCardPosition.Middle,
                trailing = {
                    Switch(
                        checked = currentThemeMode == ThemeMode.SYSTEM,
                        onCheckedChange = { checked ->
                            expressHaptics.toggle(checked)
                            val newMode = if (checked) ThemeMode.SYSTEM else (if (isDark) ThemeMode.DARK else ThemeMode.LIGHT)
                            onSelectThemeMode(newMode)
                        }
                    )
                },
                onClick = {
                    val toSystem = currentThemeMode != ThemeMode.SYSTEM
                    expressHaptics.toggle(toSystem)
                    val newMode = if (toSystem) ThemeMode.SYSTEM else (if (isDark) ThemeMode.DARK else ThemeMode.LIGHT)
                    onSelectThemeMode(newMode)
                }
            )

            // 3. 常にダークモード（オフで常にライトモード）
            Android15SettingsCard(
                title = when (language) {
                    AppLanguage.JAPANESE -> "常にダークモード"
                    AppLanguage.SIMPLIFIED_CHINESE -> "始终深色模式"
                    AppLanguage.TRADITIONAL_CHINESE -> "始終深色模式"
                    AppLanguage.KOREAN -> "항상 다크 모드"
                    AppLanguage.ENGLISH -> "Always Dark Mode"
                    AppLanguage.SPANISH -> "Siempre modo oscuro"
                    AppLanguage.FRENCH -> "Toujours en mode sombre"
                    AppLanguage.PORTUGUESE -> "Sempre modo escuro"
                    AppLanguage.RUSSIAN -> "Всегда тёмная тема"
                    AppLanguage.VIETNAMESE -> "Luôn dùng chế độ tối"
                },
                subtitle = when (language) {
                    AppLanguage.JAPANESE -> "オフで常にライトモード"
                    AppLanguage.SIMPLIFIED_CHINESE -> "关闭时始终为浅色模式"
                    AppLanguage.TRADITIONAL_CHINESE -> "關閉時始終為淺色模式"
                    AppLanguage.KOREAN -> "끄면 항상 라이트 모드 적용"
                    AppLanguage.ENGLISH -> "Off for always light mode"
                    AppLanguage.SPANISH -> "Desactivado para siempre modo claro"
                    AppLanguage.FRENCH -> "Désactivé pour toujours en mode clair"
                    AppLanguage.PORTUGUESE -> "Desativado para sempre modo claro"
                    AppLanguage.RUSSIAN -> "Выкл. — всегда светлая тема"
                    AppLanguage.VIETNAMESE -> "Tắt để luôn dùng chế độ sáng"
                },
                icon = Icons.Rounded.DarkMode,
                iconBackgroundColor = colorScheme.tertiaryContainer,
                iconTintColor = colorScheme.onTertiaryContainer,
                position = ConnectedCardPosition.Bottom,
                trailing = {
                    Switch(
                        checked = currentThemeMode == ThemeMode.DARK,
                        onCheckedChange = { checked ->
                            expressHaptics.toggle(checked)
                            val newMode = if (checked) ThemeMode.DARK else ThemeMode.LIGHT
                            onSelectThemeMode(newMode)
                        }
                    )
                },
                onClick = {
                    val toDark = currentThemeMode != ThemeMode.DARK
                    expressHaptics.toggle(toDark)
                    val newMode = if (toDark) ThemeMode.DARK else ThemeMode.LIGHT
                    onSelectThemeMode(newMode)
                }
            )
        }
    }
}


@Composable
private fun VisualEffectsSettingsSection(
    isFrostedGlassEnabled: Boolean,
    frostedGlassOpacity: Float,
    currentAccentColorMode: AccentColorMode,
    language: AppLanguage,
    onToggleFrostedGlass: (Boolean) -> Unit,
    onChangeFrostedGlassOpacity: (Float) -> Unit,
    onSelectAccentColorMode: (AccentColorMode) -> Unit,
    modifier: Modifier = Modifier
) {
    val colorScheme = MaterialTheme.colorScheme
    val isDark = LocalDarkTheme.current
    val expressHaptics = LocalExpressiveHaptics.current

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 1. 視覚効果 (フロスト背景効果 & 透明度スライダー #26)
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = when (language) {
                    AppLanguage.JAPANESE -> "視覚効果"
                    AppLanguage.SIMPLIFIED_CHINESE -> "视觉特效"
                    AppLanguage.TRADITIONAL_CHINESE -> "視覺特效"
                    AppLanguage.KOREAN -> "시각 효과"
                    AppLanguage.ENGLISH -> "Visual Effects"
                    AppLanguage.SPANISH -> "Efectos visuales"
                    AppLanguage.FRENCH -> "Effets visuels"
                    AppLanguage.PORTUGUESE -> "Efeitos visuais"
                    AppLanguage.RUSSIAN -> "Визуальные эффекты"
                    AppLanguage.VIETNAMESE -> "Hiệu ứng hình ảnh"
                },
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = colorScheme.primary,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
            )

            Android15CardGroup {
                Android15SettingsCard(
                    title = when (language) {
                        AppLanguage.JAPANESE -> "フロスト背景効果"
                        AppLanguage.SIMPLIFIED_CHINESE -> "磨砂玻璃效果"
                        AppLanguage.TRADITIONAL_CHINESE -> "毛玻璃效果"
                        AppLanguage.KOREAN -> "프로스트 글래스 효과"
                        AppLanguage.ENGLISH -> "Frosted Glass Effect"
                        AppLanguage.SPANISH -> "Efecto de cristal esmerilado"
                        AppLanguage.FRENCH -> "Effet verre dépoli"
                        AppLanguage.PORTUGUESE -> "Efeito vidro fosco"
                        AppLanguage.RUSSIAN -> "Эффект матового стекла"
                        AppLanguage.VIETNAMESE -> "Hiệu ứng kính mờ"
                    },
                    subtitle = when (language) {
                        AppLanguage.JAPANESE -> "カードやタイルの背景に半透明すりガラスぼかしを適用"
                        AppLanguage.SIMPLIFIED_CHINESE -> "在卡片与功能磁贴背景应用半透明毛玻璃模糊"
                        AppLanguage.TRADITIONAL_CHINESE -> "在卡片與功能圖塊背景套用半透明毛玻璃模糊"
                        AppLanguage.KOREAN -> "카드와 타일 배경에 반투명 불투명 유리 블러 효과 적용"
                        AppLanguage.ENGLISH -> "Translucent optical blur on cards"
                        AppLanguage.SPANISH -> "Desenfoque óptico translúcido en las tarjetas"
                        AppLanguage.FRENCH -> "Flou optique translucide sur les cartes"
                        AppLanguage.PORTUGUESE -> "Desfoque óptico translúcido nos cartões"
                        AppLanguage.RUSSIAN -> "Полупрозрачное оптическое размытие карточек"
                        AppLanguage.VIETNAMESE -> "Làm mờ quang học bán trong suốt trên thẻ và ô"
                    },
                    icon = Icons.Rounded.BlurOn,
                    iconBackgroundColor = colorScheme.primaryContainer,
                    iconTintColor = colorScheme.onPrimaryContainer,
                    position = if (isFrostedGlassEnabled) ConnectedCardPosition.Top else ConnectedCardPosition.Single,
                    trailing = {
                        Switch(
                            checked = isFrostedGlassEnabled,
                            onCheckedChange = { checked ->
                                expressHaptics.toggle(checked)
                                onToggleFrostedGlass(checked)
                            }
                        )
                    },
                    onClick = {
                        val next = !isFrostedGlassEnabled
                        expressHaptics.toggle(next)
                        onToggleFrostedGlass(next)
                    }
                )

                AnimatedVisibility(visible = isFrostedGlassEnabled) {
                    var sliderValue by remember(frostedGlassOpacity) { mutableFloatStateOf(frostedGlassOpacity) }
                    val opacityPercent = (sliderValue * 100f).toInt()
                    Surface(
                        shape = RoundedCornerShape(
                            topStart = 4.dp,
                            topEnd = 4.dp,
                            bottomStart = 20.dp,
                            bottomEnd = 20.dp
                        ),
                        color = colorScheme.surfaceContainerLow,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = when (language) {
                                        AppLanguage.JAPANESE -> "タイル・ボタンの不透明度"
                                        AppLanguage.KOREAN -> "타일·버튼 불투명도"
                                        AppLanguage.SIMPLIFIED_CHINESE -> "磁贴与按钮不透明度"
                                        AppLanguage.TRADITIONAL_CHINESE -> "圖塊與按鈕不透明度"
                                        AppLanguage.ENGLISH -> "Tile & Button Opacity"
                                        AppLanguage.SPANISH -> "Opacidad de tarjetas y botones"
                                        AppLanguage.FRENCH -> "Opacité des tuiles et boutons"
                                        AppLanguage.PORTUGUESE -> "Opacidade de blocos e botões"
                                        AppLanguage.RUSSIAN -> "Непрозрачность плиток и кнопок"
                                        AppLanguage.VIETNAMESE -> "Độ mờ đục của ô & nút"
                                    },
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = colorScheme.onSurface
                                )
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = colorScheme.primaryContainer
                                ) {
                                    Text(
                                        text = "$opacityPercent%",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = colorScheme.onPrimaryContainer,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                            }

                            Slider(
                                value = sliderValue,
                                onValueChange = { v ->
                                    sliderValue = v
                                    onChangeFrostedGlassOpacity(v)
                                },
                                valueRange = 0.40f..0.95f,
                                steps = 10,
                                modifier = Modifier.fillMaxWidth()
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = when (language) {
                                        AppLanguage.JAPANESE -> "透け感強め (40%)"
                                        AppLanguage.KOREAN -> "더 투명 (40%)"
                                        AppLanguage.ENGLISH -> "More transparent (40%)"
                                        AppLanguage.RUSSIAN -> "Прозрачнее (40%)"
                                        AppLanguage.VIETNAMESE -> "Trong suốt hơn (40%)"
                                        else -> "40%"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = when (language) {
                                        AppLanguage.JAPANESE -> "くっきり (95%)"
                                        AppLanguage.KOREAN -> "더 선명 (95%)"
                                        AppLanguage.ENGLISH -> "More solid (95%)"
                                        AppLanguage.RUSSIAN -> "Плотнее (95%)"
                                        AppLanguage.VIETNAMESE -> "Rõ nét hơn (95%)"
                                        else -> "95%"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }

        // 2. アクセントカラー（3 モード選択：Material You カラフル / Material You テーマ統一 / クラシック カラフル）
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = when (language) {
                    AppLanguage.JAPANESE -> "アクセントカラー"
                    AppLanguage.SIMPLIFIED_CHINESE -> "强调色风格"
                    AppLanguage.TRADITIONAL_CHINESE -> "強調色風格"
                    AppLanguage.KOREAN -> "강조 색상 스타일"
                    AppLanguage.ENGLISH -> "Accent Color Style"
                    AppLanguage.SPANISH -> "Estilo de colores de acento"
                    AppLanguage.FRENCH -> "Style de couleurs d'accent"
                    AppLanguage.PORTUGUESE -> "Estilo de cores de destaque"
                    AppLanguage.RUSSIAN -> "Стиль акцентных цветов"
                    AppLanguage.VIETNAMESE -> "Kiểu màu nhấn"
                },
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = colorScheme.primary,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
            )

            Android15CardGroup {
                val modes = AccentColorMode.entries
                modes.forEachIndexed { index, mode ->
                    val isSelected = currentAccentColorMode == mode
                    val previewPalette = remember(colorScheme, isDark, mode) {
                        MaterialYouHarmonizer.buildPalette(colorScheme, isDark, mode)
                    }
                    val swatchColors = remember(previewPalette) {
                        listOf(
                            previewPalette.sun.accent,
                            previewPalette.aqi.accent,
                            previewPalette.humidity.accent,
                            previewPalette.feelsLike.accent
                        )
                    }
                    val position = when (index) {
                        0 -> ConnectedCardPosition.Top
                        modes.lastIndex -> ConnectedCardPosition.Bottom
                        else -> ConnectedCardPosition.Middle
                    }
                    val cardShape = when (position) {
                        ConnectedCardPosition.Single -> RoundedCornerShape(24.dp)
                        ConnectedCardPosition.Top -> RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp, bottomStart = 6.dp, bottomEnd = 6.dp)
                        ConnectedCardPosition.Middle -> RoundedCornerShape(6.dp)
                        ConnectedCardPosition.Bottom -> RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp, bottomStart = 24.dp, bottomEnd = 24.dp)
                    }

                    Surface(
                        shape = cardShape,
                        color = if (isSelected) {
                            colorScheme.secondaryContainer.copy(alpha = 0.55f)
                        } else {
                            colorScheme.surfaceContainerHigh
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(cardShape)
                            .clickable {
                                if (!isSelected) {
                                    expressHaptics.play(ExpressiveHapticPattern.SWITCH_ON)
                                    onSelectAccentColorMode(mode)
                                }
                            }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // 4色スウォッチプレビュー（2x2ドット）
                            Surface(
                                shape = CircleShape,
                                color = colorScheme.surfaceContainerHighest,
                                modifier = Modifier.size(40.dp)
                            ) {
                                Column(
                                    modifier = Modifier.fillMaxSize().padding(7.dp),
                                    verticalArrangement = Arrangement.spacedBy(3.dp, Alignment.CenterVertically),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                        Box(
                                            modifier = Modifier
                                                .size(11.dp)
                                                .clip(CircleShape)
                                                .background(swatchColors[0])
                                        )
                                        Box(
                                            modifier = Modifier
                                                .size(11.dp)
                                                .clip(CircleShape)
                                                .background(swatchColors[1])
                                        )
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                        Box(
                                            modifier = Modifier
                                                .size(11.dp)
                                                .clip(CircleShape)
                                                .background(swatchColors[2])
                                        )
                                        Box(
                                            modifier = Modifier
                                                .size(11.dp)
                                                .clip(CircleShape)
                                                .background(swatchColors[3])
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.width(14.dp))

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = mode.title(language),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                                    color = colorScheme.onSurface
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = mode.subtitle(language),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colorScheme.onSurfaceVariant
                                )
                            }

                            Spacer(modifier = Modifier.width(8.dp))

                            RadioButton(
                                selected = isSelected,
                                onClick = {
                                    if (!isSelected) {
                                        expressHaptics.play(ExpressiveHapticPattern.SWITCH_ON)
                                        onSelectAccentColorMode(mode)
                                    }
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HomeItemsVisibilitySection(
    language: AppLanguage,
    isHomeHourlyVisible: Boolean,
    isHomeWeeklyVisible: Boolean,
    isHomeRadarVisible: Boolean,
    hiddenBentoCards: Set<BentoCardType>,
    onToggleHomeHourly: (Boolean) -> Unit,
    onToggleHomeWeekly: (Boolean) -> Unit,
    onToggleHomeRadar: (Boolean) -> Unit,
    onToggleBentoCard: (BentoCardType) -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    val expressHaptics = LocalExpressiveHaptics.current
    val strings = language.strings

    val sectionTitle = when (language) {
        AppLanguage.JAPANESE -> "ホーム画面の表示項目"
        AppLanguage.KOREAN -> "홈 화면 표시 항목"
        AppLanguage.SIMPLIFIED_CHINESE -> "主屏幕显示项目"
        AppLanguage.TRADITIONAL_CHINESE -> "主畫面顯示項目"
        AppLanguage.ENGLISH -> "Home Screen Items"
        AppLanguage.SPANISH -> "Elementos de la pantalla principal"
        AppLanguage.FRENCH -> "Éléments de l'écran d'accueil"
        AppLanguage.PORTUGUESE -> "Itens da tela inicial"
        AppLanguage.RUSSIAN -> "Элементы главного экрана"
        AppLanguage.VIETNAMESE -> "Mục hiển thị trên màn hình chính"
    }
    val sectionSubtitle = when (language) {
        AppLanguage.JAPANESE -> "ホーム画面に表示するセクションと詳細タイルを選択できます"
        AppLanguage.KOREAN -> "홈 화면에 표시할 섹션과 상세 타일을 선택할 수 있습니다"
        AppLanguage.SIMPLIFIED_CHINESE -> "选择在主屏幕上显示的区块和详情磁贴"
        AppLanguage.TRADITIONAL_CHINESE -> "選擇在主畫面上顯示的區塊與詳情圖塊"
        AppLanguage.ENGLISH -> "Choose which forecast panels and detail tiles appear on Home"
        AppLanguage.SPANISH -> "Elige qué paneles de pronóstico y tarjetas mostrar en Inicio"
        AppLanguage.FRENCH -> "Choisissez les panneaux météo et tuiles affichés sur l'accueil"
        AppLanguage.PORTUGUESE -> "Escolha quais painéis e blocos de detalhes aparecem na tela inicial"
        AppLanguage.RUSSIAN -> "Выберите панели прогноза и плитки для главного экрана"
        AppLanguage.VIETNAMESE -> "Chọn các bảng dự báo và ô chi tiết hiển thị trên màn hình chính"
    }
    val mainSectionsHeader = when (language) {
        AppLanguage.JAPANESE -> "予報・レーダーパネル"
        AppLanguage.KOREAN -> "예보·레이더 패널"
        AppLanguage.SIMPLIFIED_CHINESE -> "预报与雷达面板"
        AppLanguage.TRADITIONAL_CHINESE -> "預報與雷達面板"
        AppLanguage.ENGLISH -> "Forecast & Radar Panels"
        AppLanguage.SPANISH -> "Paneles de pronóstico y radar"
        AppLanguage.FRENCH -> "Panneaux météo et radar"
        AppLanguage.PORTUGUESE -> "Painéis de previsão e radar"
        AppLanguage.RUSSIAN -> "Панели прогноза и радара"
        AppLanguage.VIETNAMESE -> "Bảng dự báo & Radar"
    }
    val detailTilesHeader = when (language) {
        AppLanguage.JAPANESE -> "詳細タイル"
        AppLanguage.KOREAN -> "상세 타일"
        AppLanguage.SIMPLIFIED_CHINESE -> "详情磁贴"
        AppLanguage.TRADITIONAL_CHINESE -> "詳情圖塊"
        AppLanguage.ENGLISH -> "Detail Tiles"
        AppLanguage.SPANISH -> "Tarjetas de detalle"
        AppLanguage.FRENCH -> "Tuiles de détail"
        AppLanguage.PORTUGUESE -> "Blocos de detalhes"
        AppLanguage.RUSSIAN -> "Плитки подробностей"
        AppLanguage.VIETNAMESE -> "Ô chi tiết"
    }
    val hourlyTitle = when (language) {
        AppLanguage.JAPANESE -> "時間別予報"
        AppLanguage.KOREAN -> "시간별 예보"
        AppLanguage.SIMPLIFIED_CHINESE -> "逐小时预报"
        AppLanguage.TRADITIONAL_CHINESE -> "逐時預報"
        AppLanguage.ENGLISH -> "Hourly Forecast"
        AppLanguage.SPANISH -> "Pronóstico por hora"
        AppLanguage.FRENCH -> "Prévisions horaires"
        AppLanguage.PORTUGUESE -> "Previsão por hora"
        AppLanguage.RUSSIAN -> "Почасовой прогноз"
        AppLanguage.VIETNAMESE -> "Dự báo theo giờ"
    }
    val weeklyTitle = when (language) {
        AppLanguage.JAPANESE -> "週間予報"
        AppLanguage.KOREAN -> "주간 예보"
        AppLanguage.SIMPLIFIED_CHINESE -> "每周预报"
        AppLanguage.TRADITIONAL_CHINESE -> "每週預報"
        AppLanguage.ENGLISH -> "7-Day Forecast"
        AppLanguage.SPANISH -> "Pronóstico de 7 días"
        AppLanguage.FRENCH -> "Prévisions sur 7 jours"
        AppLanguage.PORTUGUESE -> "Previsão de 7 dias"
        AppLanguage.RUSSIAN -> "Прогноз на 7 дней"
        AppLanguage.VIETNAMESE -> "Dự báo 7 ngày"
    }
    val radarTitle = when (language) {
        AppLanguage.JAPANESE -> "雨雲レーダー"
        AppLanguage.KOREAN -> "강수 레이더"
        AppLanguage.SIMPLIFIED_CHINESE -> "降水雷达"
        AppLanguage.TRADITIONAL_CHINESE -> "降雨雷達"
        AppLanguage.ENGLISH -> "Precipitation Radar"
        AppLanguage.SPANISH -> "Radar de lluvia"
        AppLanguage.FRENCH -> "Radar de pluie"
        AppLanguage.PORTUGUESE -> "Radar de chuva"
        AppLanguage.RUSSIAN -> "Радар осадков"
        AppLanguage.VIETNAMESE -> "Radar mưa"
    }

    @Composable
    fun VisibilityCheckboxRow(
        title: String,
        checked: Boolean,
        position: ConnectedCardPosition,
        onToggle: (Boolean) -> Unit
    ) {
        val cardShape = when (position) {
            ConnectedCardPosition.Single -> RoundedCornerShape(24.dp)
            ConnectedCardPosition.Top -> RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp, bottomStart = 6.dp, bottomEnd = 6.dp)
            ConnectedCardPosition.Middle -> RoundedCornerShape(6.dp)
            ConnectedCardPosition.Bottom -> RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp, bottomStart = 24.dp, bottomEnd = 24.dp)
        }
        Surface(
            shape = cardShape,
            color = colorScheme.surfaceContainerHigh,
            modifier = Modifier
                .fillMaxWidth()
                .clip(cardShape)
                .clickable {
                    val next = !checked
                    expressHaptics.play(
                        if (next) ExpressiveHapticPattern.SWITCH_ON else ExpressiveHapticPattern.SWITCH_OFF
                    )
                    onToggle(next)
                }
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Medium,
                    color = if (checked) colorScheme.onSurface else colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f)
                )
                Checkbox(
                    checked = checked,
                    onCheckedChange = { next ->
                        expressHaptics.play(
                            if (next) ExpressiveHapticPattern.SWITCH_ON else ExpressiveHapticPattern.SWITCH_OFF
                        )
                        onToggle(next)
                    }
                )
            }
        }
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Column(modifier = Modifier.padding(horizontal = 8.dp)) {
            Text(
                text = sectionTitle,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = colorScheme.primary
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = sectionSubtitle,
                style = MaterialTheme.typography.bodySmall,
                color = colorScheme.onSurfaceVariant
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = mainSectionsHeader,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 8.dp)
            )
            Android15CardGroup {
                VisibilityCheckboxRow(
                    title = hourlyTitle,
                    checked = isHomeHourlyVisible,
                    position = ConnectedCardPosition.Top,
                    onToggle = onToggleHomeHourly
                )
                VisibilityCheckboxRow(
                    title = weeklyTitle,
                    checked = isHomeWeeklyVisible,
                    position = ConnectedCardPosition.Middle,
                    onToggle = onToggleHomeWeekly
                )
                VisibilityCheckboxRow(
                    title = radarTitle,
                    checked = isHomeRadarVisible,
                    position = ConnectedCardPosition.Bottom,
                    onToggle = onToggleHomeRadar
                )
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = detailTilesHeader,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 8.dp)
            )
            Android15CardGroup {
                val cards = BentoCardType.DEFAULT_ORDER
                cards.forEachIndexed { index, card ->
                    val pos = when (index) {
                        0 -> ConnectedCardPosition.Top
                        cards.lastIndex -> ConnectedCardPosition.Bottom
                        else -> ConnectedCardPosition.Middle
                    }
                    VisibilityCheckboxRow(
                        title = card.getLocalizedTitle(strings),
                        checked = card !in hiddenBentoCards,
                        position = pos,
                        onToggle = { onToggleBentoCard(card) }
                    )
                }
            }
        }
    }
}

/**
 * 完全に別画面として表示される「アプリ情報」ページ
 * 余計なもの（パッケージ名やデザイン仕様など）は一切入れず、
 * アプリ名 (Expressive Aether)、ロゴ、バージョン名のみを表示
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppInfoScreen(
    versionName: String,
    versionCode: String = "",
    appIconBitmap: ImageBitmap?,
    language: AppLanguage,
    isDebugUnlocked: Boolean = false,
    onUnlockDebug: () -> Unit = {},
    onLockDebug: () -> Unit = {},
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    embeddedInPane: Boolean = false
) {
    val context = LocalContext.current
    val expressHaptics = LocalExpressiveHaptics.current
    var tapCount by remember { mutableIntStateOf(0) }
    var lastTapTimestamp by remember { mutableLongStateOf(0L) }
    var statusToast by remember { mutableStateOf<Toast?>(null) }
    var updateCheckSignal by remember { mutableIntStateOf(0) }
    var showDataSourcesDialog by remember { mutableStateOf(false) }
    var showLicenseDialog by remember { mutableStateOf(false) }
    var showPrivacyPolicyDialog by remember { mutableStateOf(false) }
    val colorScheme = MaterialTheme.colorScheme
    val scrollBehavior = TopAppBarDefaults.pinnedScrollBehavior()
    val strings = language.strings

    DisposableEffect(Unit) {
        onDispose {
            statusToast?.cancel()
        }
    }

    val appInfoTitle = when (language) {
        AppLanguage.JAPANESE -> "アプリ情報"
        AppLanguage.SIMPLIFIED_CHINESE -> "应用信息"
        AppLanguage.TRADITIONAL_CHINESE -> "應用資訊"
        AppLanguage.KOREAN -> "앱 정보"
        AppLanguage.ENGLISH -> "App Info"
        AppLanguage.SPANISH -> "Información de la app"
        AppLanguage.FRENCH -> "À propos de l'appli"
        AppLanguage.PORTUGUESE -> "Sobre o app"
        AppLanguage.RUSSIAN -> "О приложении"
        AppLanguage.VIETNAMESE -> "Thông tin ứng dụng"
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        contentWindowInsets = if (embeddedInPane) WindowInsets(0) else ScaffoldDefaults.contentWindowInsets,
        topBar = {
            if (embeddedInPane) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp, vertical = 18.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Info,
                            contentDescription = null,
                            tint = colorScheme.primary,
                            modifier = Modifier.size(22.dp)
                        )
                        Text(
                            text = appInfoTitle,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = colorScheme.onSurface
                        )
                    }
                    HorizontalDivider(color = colorScheme.outlineVariant.copy(alpha = 0.45f))
                }
            } else {
                TopAppBar(
                    title = {
                        Text(
                            text = appInfoTitle,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                    },
                    navigationIcon = {
                        IconButton(onClick = onBack) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = "Back",
                                tint = colorScheme.onSurface
                            )
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = colorScheme.surface,
                        scrolledContainerColor = colorScheme.surfaceContainer
                    ),
                    scrollBehavior = scrollBehavior
                )
            }
        },
        containerColor = colorScheme.surface
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = innerPadding.calculateTopPadding())
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp)
                .padding(top = 20.dp, bottom = innerPadding.calculateBottomPadding() + 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.height(28.dp))

            // 1. ロゴ (アプリアイコン)
            Box(
                modifier = Modifier.size(96.dp),
                contentAlignment = Alignment.Center
            ) {
                if (appIconBitmap != null) {
                    Image(
                        bitmap = appIconBitmap,
                        contentDescription = "Expressive Aether",
                        modifier = Modifier.size(96.dp)
                    )
                } else {
                    Icon(
                        imageVector = Icons.Rounded.WbSunny,
                        contentDescription = null,
                        tint = colorScheme.primary,
                        modifier = Modifier.size(64.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // 2. アプリ名
            Text(
                text = "Expressive Aether",
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontWeight = FontWeight.Bold
                ),
                color = colorScheme.onSurface,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(36.dp))

            // 3. バージョン名 & 4. ビルド番号 のカードグループ
            Android15CardGroup {
                Android15SettingsCard(
                    title = when (language) {
                        AppLanguage.JAPANESE -> "バージョン名"
                        AppLanguage.SIMPLIFIED_CHINESE -> "版本名称"
                        AppLanguage.TRADITIONAL_CHINESE -> "版本名稱"
                        AppLanguage.KOREAN -> "버전명"
                        AppLanguage.ENGLISH -> "Version Name"
                        AppLanguage.SPANISH -> "Versión"
                        AppLanguage.FRENCH -> "Version"
                        AppLanguage.PORTUGUESE -> "Versão"
                        AppLanguage.RUSSIAN -> "Версия"
                        AppLanguage.VIETNAMESE -> "Phiên bản"
                    },
                    subtitle = versionName,
                    icon = Icons.Rounded.Sell,
                    iconBackgroundColor = colorScheme.primaryContainer,
                    iconTintColor = colorScheme.onPrimaryContainer,
                    position = ConnectedCardPosition.Top,
                    trailing = {
                        ExpressiveValueBadge(versionName)
                    },
                    onClick = {
                        if (isDebugUnlocked) {
                            statusToast?.cancel()
                            statusToast = Toast.makeText(
                                context,
                                when (language) {
                                    AppLanguage.JAPANESE -> "デバッグ設定は既に有効です"
                                    AppLanguage.SIMPLIFIED_CHINESE -> "调试设置已处于启用状态"
                                    AppLanguage.TRADITIONAL_CHINESE -> "偵錯設定已處於啟用狀態"
                                    AppLanguage.KOREAN -> "디버그 설정이 이미 활성화되어 있습니다"
                                    AppLanguage.ENGLISH -> "Debug settings are already enabled"
                                    AppLanguage.SPANISH -> "Los ajustes de depuración ya están activados"
                                    AppLanguage.FRENCH -> "Les paramètres de débogage sont déjà activés"
                                    AppLanguage.PORTUGUESE -> "As configurações de depuração já estão ativadas"
                                    AppLanguage.RUSSIAN -> "Настройки отладки уже включены"
                                    AppLanguage.VIETNAMESE -> "Cài đặt gỡ lỗi đã được bật sẵn"
                                },
                                Toast.LENGTH_SHORT
                            ).apply { show() }
                        } else {
                            val now = System.currentTimeMillis()
                            // 連続タップ判定: 前回のタップから 500ms 以内なら連続、それを超えたら1回目にリセット
                            if (now - lastTapTimestamp > 500L) {
                                tapCount = 1
                            } else {
                                tapCount++
                            }
                            lastTapTimestamp = now

                            expressHaptics.play(ExpressiveHapticPattern.SCRUB_TICK, bypassThrottle = true)

                            if (tapCount >= 7) {
                                onUnlockDebug()
                                statusToast?.cancel()
                                statusToast = Toast.makeText(
                                    context,
                                    when (language) {
                                        AppLanguage.JAPANESE -> "デバッグ設定が有効になりました！"
                                        AppLanguage.SIMPLIFIED_CHINESE -> "已启用调试设置！"
                                        AppLanguage.TRADITIONAL_CHINESE -> "已啟用偵錯設定！"
                                        AppLanguage.KOREAN -> "디버그 설정이 활성화되었습니다!"
                                        AppLanguage.ENGLISH -> "Debug settings are now enabled!"
                                        AppLanguage.SPANISH -> "¡Ajustes de depuración activados!"
                                        AppLanguage.FRENCH -> "Paramètres de débogage activés !"
                                        AppLanguage.PORTUGUESE -> "Configurações de depuração ativadas!"
                                        AppLanguage.RUSSIAN -> "Настройки отладки включены!"
                                        AppLanguage.VIETNAMESE -> "Đã bật cài đặt gỡ lỗi!"
                                    },
                                    Toast.LENGTH_SHORT
                                ).apply { show() }
                                expressHaptics.play(ExpressiveHapticPattern.CELEBRATE_UNLOCK, bypassThrottle = true)
                                tapCount = 0
                                lastTapTimestamp = 0L
                            } else if (tapCount >= 3) {
                                val remaining = 7 - tapCount
                                statusToast?.cancel()
                                statusToast = Toast.makeText(
                                    context,
                                    when (language) {
                                        AppLanguage.JAPANESE -> "デバッグ設定が有効になるまであと ${remaining} 回タップしてください"
                                        AppLanguage.SIMPLIFIED_CHINESE -> "还需连续点击 ${remaining} 次即可开启调试设置"
                                        AppLanguage.TRADITIONAL_CHINESE -> "還需連續點擊 ${remaining} 次即可開啟偵錯設定"
                                        AppLanguage.KOREAN -> "디버그 설정을 활성화하려면 ${remaining}번 더 연속으로 탭하세요"
                                        AppLanguage.ENGLISH -> "Tap $remaining more times in rapid succession"
                                        AppLanguage.SPANISH -> "Toca $remaining veces más seguidas"
                                        AppLanguage.FRENCH -> "Appuyez encore $remaining fois rapidement"
                                        AppLanguage.PORTUGUESE -> "Toque mais $remaining vezes rapidamente"
                                        AppLanguage.RUSSIAN -> "Нажмите ещё $remaining раз(а) подряд"
                                        AppLanguage.VIETNAMESE -> "Chạm nhanh thêm $remaining lần nữa để bật cài đặt gỡ lỗi"
                                    },
                                    Toast.LENGTH_SHORT
                                ).apply { show() }
                            }
                        }
                    }
                )


                Android15SettingsCard(
                    title = when (language) {
                        AppLanguage.JAPANESE -> "データソースと帰属表記 (クレジット)"
                        AppLanguage.SIMPLIFIED_CHINESE -> "数据来源与致谢 (版权声明)"
                        AppLanguage.TRADITIONAL_CHINESE -> "資料來源與致謝 (版權聲明)"
                        AppLanguage.KOREAN -> "데이터 출처 및 크레딧"
                        AppLanguage.ENGLISH -> "Data Sources & Credits"
                        AppLanguage.SPANISH -> "Fuentes de datos y créditos"
                        AppLanguage.FRENCH -> "Sources de données et crédits"
                        AppLanguage.PORTUGUESE -> "Fontes de dados e créditos"
                        AppLanguage.RUSSIAN -> "Источники данных и авторы"
                        AppLanguage.VIETNAMESE -> "Nguồn dữ liệu & ghi nhận"
                    },
                    subtitle = when (language) {
                        AppLanguage.JAPANESE -> "気象庁、Open-Meteo、NOAA、MeteoAlarm、国土地理院 ほか"
                        AppLanguage.SIMPLIFIED_CHINESE -> "日本气象厅、Open-Meteo、NOAA、MeteoAlarm 等"
                        AppLanguage.TRADITIONAL_CHINESE -> "日本氣象廳、Open-Meteo、NOAA、MeteoAlarm 等"
                        AppLanguage.KOREAN -> "일본 기상청(JMA), Open-Meteo, NOAA, MeteoAlarm, 국토지리원 등"
                        AppLanguage.ENGLISH -> "JMA, Open-Meteo, NOAA, MeteoAlarm, GSI, etc."
                        AppLanguage.SPANISH -> "JMA, Open-Meteo, NOAA, MeteoAlarm, GSI, etc."
                        AppLanguage.FRENCH -> "JMA, Open-Meteo, NOAA, MeteoAlarm, GSI, etc."
                        AppLanguage.PORTUGUESE -> "JMA, Open-Meteo, NOAA, MeteoAlarm, GSI, etc."
                        AppLanguage.RUSSIAN -> "JMA, Open-Meteo, NOAA, MeteoAlarm, GSI и др."
                        AppLanguage.VIETNAMESE -> "JMA, Open-Meteo, NOAA, MeteoAlarm, GSI, v.v."
                    },
                    icon = Icons.Rounded.Public,
                    iconBackgroundColor = colorScheme.tertiaryContainer,
                    iconTintColor = colorScheme.onTertiaryContainer,
                    position = ConnectedCardPosition.Middle,
                    onClick = { showDataSourcesDialog = true }
                )

                Android15SettingsCard(
                    title = when (language) {
                        AppLanguage.JAPANESE -> "プライバシーポリシー"
                        AppLanguage.SIMPLIFIED_CHINESE -> "隐私政策"
                        AppLanguage.TRADITIONAL_CHINESE -> "隱私權政策"
                        AppLanguage.KOREAN -> "개인정보 처리방침"
                        AppLanguage.ENGLISH -> "Privacy Policy"
                        AppLanguage.SPANISH -> "Política de privacidad"
                        AppLanguage.FRENCH -> "Politique de confidentialité"
                        AppLanguage.PORTUGUESE -> "Política de privacidade"
                        AppLanguage.RUSSIAN -> "Политика конфиденциальности"
                        AppLanguage.VIETNAMESE -> "Chính sách quyền riêng tư"
                    },
                    subtitle = when (language) {
                        AppLanguage.JAPANESE -> "位置情報・データ送信先・端末内保存の取り扱い"
                        AppLanguage.SIMPLIFIED_CHINESE -> "位置信息、数据接口与本地存储说明"
                        AppLanguage.TRADITIONAL_CHINESE -> "位置資訊、資料介面與本機儲存說明"
                        AppLanguage.KOREAN -> "위치 정보, 데이터 전송 대상 및 기기 내 저장 안내"
                        AppLanguage.ENGLISH -> "How location, API requests, and on-device data are handled"
                        AppLanguage.SPANISH -> "Cómo se gestionan la ubicación, las API y los datos locales"
                        AppLanguage.FRENCH -> "Gestion de la position, des requêtes API et des données locales"
                        AppLanguage.PORTUGUESE -> "Como localização, solicitações de API e dados locais são tratados"
                        AppLanguage.RUSSIAN -> "Как обрабатываются геолокация, запросы API и локальные данные"
                        AppLanguage.VIETNAMESE -> "Cách xử lý vị trí, yêu cầu API và dữ liệu trên thiết bị"
                    },
                    icon = Icons.Rounded.PrivacyTip,
                    iconBackgroundColor = colorScheme.secondaryContainer,
                    iconTintColor = colorScheme.onSecondaryContainer,
                    position = ConnectedCardPosition.Middle,
                    onClick = { showPrivacyPolicyDialog = true }
                )

                Android15SettingsCard(
                    title = when (language) {
                        AppLanguage.JAPANESE -> "オープンソースライセンス"
                        AppLanguage.SIMPLIFIED_CHINESE -> "开源许可证"
                        AppLanguage.TRADITIONAL_CHINESE -> "開源許可證"
                        AppLanguage.KOREAN -> "오픈소스 라이선스"
                        AppLanguage.ENGLISH -> "Open Source License"
                        AppLanguage.SPANISH -> "Licencias de código abierto"
                        AppLanguage.FRENCH -> "Licences open source"
                        AppLanguage.PORTUGUESE -> "Licenças de código aberto"
                        AppLanguage.RUSSIAN -> "Лицензии открытого ПО"
                        AppLanguage.VIETNAMESE -> "Giấy phép mã nguồn mở"
                    },
                    subtitle = "Apache License 2.0 & Third-Party Notices",
                    icon = Icons.Rounded.Policy,
                    iconBackgroundColor = colorScheme.surfaceVariant,
                    iconTintColor = colorScheme.onSurfaceVariant,
                    position = ConnectedCardPosition.Middle,
                    onClick = { showLicenseDialog = true }
                )

                Android15SettingsCard(
                    title = "Check for updates",
                    subtitle = "Current version: $versionName",
                    icon = Icons.Rounded.Update,
                    iconBackgroundColor = colorScheme.primaryContainer,
                    iconTintColor = colorScheme.onPrimaryContainer,
                    position = ConnectedCardPosition.Bottom,
                    trailing = {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            contentDescription = null,
                            tint = colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                            modifier = Modifier.size(20.dp)
                        )
                    },
                    onClick = { updateCheckSignal++ }
                )
            }

            if (BuildConfig.ENABLE_EXTERNAL_DONATION_LINKS) {
                Spacer(modifier = Modifier.height(16.dp))

                // 開発者支援 (Buy Me a Coffee) カードグループ（GitHub 配信版のみ表示）
                Android15CardGroup {
                    Android15SettingsCard(
                        title = when (language) {
                            AppLanguage.JAPANESE -> "開発者を支援 (Buy Me a Coffee)"
                            AppLanguage.SIMPLIFIED_CHINESE -> "支持开发者 (Buy Me a Coffee)"
                            AppLanguage.TRADITIONAL_CHINESE -> "支持開發者 (Buy Me a Coffee)"
                            AppLanguage.KOREAN -> "개발자 후원하기 (Buy Me a Coffee)"
                            AppLanguage.ENGLISH -> "Support Developer (Buy Me a Coffee)"
                            AppLanguage.SPANISH -> "Apoyar al desarrollador (Buy Me a Coffee)"
                            AppLanguage.FRENCH -> "Soutenir le développeur (Buy Me a Coffee)"
                            AppLanguage.PORTUGUESE -> "Apoiar o desenvolvedor (Buy Me a Coffee)"
                            AppLanguage.RUSSIAN -> "Поддержать разработчика (Buy Me a Coffee)"
                            AppLanguage.VIETNAMESE -> "Ủng hộ nhà phát triển (Buy Me a Coffee)"
                        },
                        subtitle = when (language) {
                            AppLanguage.JAPANESE -> "buymeacoffee.com を開く"
                            AppLanguage.SIMPLIFIED_CHINESE -> "前往 buymeacoffee.com 请作者喝杯咖啡"
                            AppLanguage.TRADITIONAL_CHINESE -> "前往 buymeacoffee.com 請作者喝杯咖啡"
                            AppLanguage.KOREAN -> "buymeacoffee.com 열기"
                            AppLanguage.ENGLISH -> "Open buymeacoffee.com"
                            AppLanguage.SPANISH -> "Abrir buymeacoffee.com"
                            AppLanguage.FRENCH -> "Ouvrir buymeacoffee.com"
                            AppLanguage.PORTUGUESE -> "Abrir buymeacoffee.com"
                            AppLanguage.RUSSIAN -> "Открыть buymeacoffee.com"
                            AppLanguage.VIETNAMESE -> "Mở buymeacoffee.com"
                        },
                        icon = Icons.Rounded.LocalCafe,
                        iconBackgroundColor = colorScheme.secondaryContainer,
                        iconTintColor = colorScheme.onSecondaryContainer,
                        position = ConnectedCardPosition.Single,
                        trailing = {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                                contentDescription = null,
                                tint = colorScheme.onSurfaceVariant.copy(alpha = 0.65f),
                                modifier = Modifier.size(18.dp)
                            )
                        },
                        onClick = {
                            try {
                                val intent = Intent(
                                    Intent.ACTION_VIEW,
                                    Uri.parse("https://buymeacoffee.com")
                                )
                                context.startActivity(intent)
                            } catch (_: Exception) {
                                statusToast?.cancel()
                                statusToast = Toast.makeText(
                                    context,
                                    when (language) {
                                        AppLanguage.JAPANESE -> "ブラウザを開けませんでした"
                                        AppLanguage.SIMPLIFIED_CHINESE -> "无法打开浏览器"
                                        AppLanguage.TRADITIONAL_CHINESE -> "無法開啟瀏覽器"
                                        AppLanguage.KOREAN -> "브라우저를 열 수 없습니다"
                                        AppLanguage.ENGLISH -> "Could not open browser"
                                        AppLanguage.SPANISH -> "No se pudo abrir el navegador"
                                        AppLanguage.FRENCH -> "Impossible d'ouvrir le navigateur"
                                        AppLanguage.PORTUGUESE -> "Não foi possível abrir o navegador"
                                        AppLanguage.RUSSIAN -> "Не удалось открыть браузер"
                                        AppLanguage.VIETNAMESE -> "Không thể mở trình duyệt"
                                    },
                                    Toast.LENGTH_SHORT
                                ).apply { show() }
                            }
                        }
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // 気象庁および公的機関の非公式アプリ免責表示カード（常時表示）
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = colorScheme.surfaceContainerHigh.copy(alpha = 0.75f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Info,
                        contentDescription = null,
                        tint = colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = when (language) {
                            AppLanguage.JAPANESE -> "※本アプリは気象庁公式のアプリではありません。気象庁やNOAA等の公的機関が提供するオープンデータを活用して開発された非公式サードパーティ製アプリです。災害・緊急時は気象庁や自治体の公式発表をご確認ください。"
                            AppLanguage.SIMPLIFIED_CHINESE -> "※本应用非日本气象厅等官方机构的官方应用。系利用气象厅及NOAA等公共开放数据开发的第三方应用。灾害及紧急情况下请以官方权威发布为准。"
                            AppLanguage.TRADITIONAL_CHINESE -> "※本應用程式非日本氣象廳等官方機構的官方應用程式。係利用氣象廳及NOAA等公共開放資料開發的第三方應用程式。災害及緊急情況下請以官方權威發布為準。"
                            AppLanguage.KOREAN -> "※ 이 앱은 일본 기상청(JMA)이나 NOAA 등 공공 기관의 공식 앱이 아니며, 오픈 데이터를 활용해 개발된 비공식 서드파티 앱입니다. 재난 및 비상 상황에서는 기상청 및 지자체의 공식 발표를 확인해 주세요."
                            AppLanguage.ENGLISH -> "Note: This is an unofficial third-party application and is not affiliated with the Japan Meteorological Agency (JMA), NOAA, or any government entity. In emergencies, please consult official announcements."
                            AppLanguage.SPANISH -> "Nota: Esta es una aplicación no oficial de terceros y no está afiliada a la Agencia Meteorológica de Japón (JMA), NOAA ni a ninguna entidad gubernamental. En emergencias, consulte los avisos oficiales."
                            AppLanguage.FRENCH -> "Remarque : Ceci est une application tierce non officielle, sans affiliation avec l'Agence météorologique du Japon (JMA), la NOAA ou tout organisme public. En cas d'urgence, consultez les annonces officielles."
                            AppLanguage.PORTUGUESE -> "Nota: Este é um aplicativo não oficial de terceiros e não tem vínculo com a Agência Meteorológica do Japão (JMA), NOAA ou qualquer órgão governamental. Em emergências, consulte os comunicados oficiais."
                            AppLanguage.RUSSIAN -> "Примечание: это неофициальное стороннее приложение, не связанное с JMA, NOAA или какими-либо государственными органами. В чрезвычайных ситуациях обращайтесь к официальным сообщениям."
                            AppLanguage.VIETNAMESE -> "Lưu ý: Đây là ứng dụng bên thứ ba không chính thức và không liên kết với Cơ quan Khí tượng Nhật Bản (JMA), NOAA hay bất kỳ cơ quan chính phủ nào. Trong trường hợp khẩn cấp, vui lòng theo dõi thông báo chính thức."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = colorScheme.onSurfaceVariant,
                        fontSize = 11.sp,
                        lineHeight = 16.sp
                    )
                }
            }

            // デバッグ設定が有効な場合、無効化（非表示に戻す）カードを表示
            if (isDebugUnlocked) {
                Spacer(modifier = Modifier.height(16.dp))
                Android15CardGroup {
                    Android15SettingsCard(
                        title = when (language) {
                            AppLanguage.JAPANESE -> "デバッグ設定を無効化する"
                            AppLanguage.SIMPLIFIED_CHINESE -> "禁用调试设置"
                            AppLanguage.TRADITIONAL_CHINESE -> "停用偵錯設定"
                            AppLanguage.KOREAN -> "디버그 설정 비활성화"
                            AppLanguage.ENGLISH -> "Disable Debug Settings"
                            AppLanguage.SPANISH -> "Desactivar ajustes de depuración"
                            AppLanguage.FRENCH -> "Désactiver les paramètres de débogage"
                            AppLanguage.PORTUGUESE -> "Desativar configurações de depuração"
                            AppLanguage.RUSSIAN -> "Отключить настройки отладки"
                            AppLanguage.VIETNAMESE -> "Tắt cài đặt gỡ lỗi"
                        },
                        subtitle = when (language) {
                            AppLanguage.JAPANESE -> "タップするとデバッグ設定が非表示に戻ります"
                            AppLanguage.SIMPLIFIED_CHINESE -> "点击后调试设置将重新隐藏"
                            AppLanguage.TRADITIONAL_CHINESE -> "點擊後偵錯設定將重新隱藏"
                            AppLanguage.KOREAN -> "탭하면 디버그 설정이 다시 숨겨집니다"
                            AppLanguage.ENGLISH -> "Hides debug settings until enabled again"
                            AppLanguage.SPANISH -> "Oculta los ajustes de depuración hasta volver a activarlos"
                            AppLanguage.FRENCH -> "Masque les paramètres de débogage jusqu'à réactivation"
                            AppLanguage.PORTUGUESE -> "Oculta as configurações de depuração até serem ativadas novamente"
                            AppLanguage.RUSSIAN -> "Скрывает настройки отладки до повторного включения"
                            AppLanguage.VIETNAMESE -> "Ẩn cài đặt gỡ lỗi cho đến khi được bật lại"
                        },
                        icon = Icons.Rounded.BugReport,
                        iconBackgroundColor = colorScheme.errorContainer.copy(alpha = 0.5f),
                        iconTintColor = colorScheme.onErrorContainer,
                        position = ConnectedCardPosition.Single,
                        onClick = {
                            onLockDebug()
                            statusToast?.cancel()
                            statusToast = Toast.makeText(
                                context,
                                when (language) {
                                    AppLanguage.JAPANESE -> "デバッグ設定を無効化しました"
                                    AppLanguage.SIMPLIFIED_CHINESE -> "已禁用调试设置"
                                    AppLanguage.TRADITIONAL_CHINESE -> "已停用偵錯設定"
                                    AppLanguage.KOREAN -> "디버그 설정을 비활성화했습니다"
                                    AppLanguage.ENGLISH -> "Debug settings disabled"
                                    AppLanguage.SPANISH -> "Ajustes de depuración desactivados"
                                    AppLanguage.FRENCH -> "Paramètres de débogage désactivés"
                                    AppLanguage.PORTUGUESE -> "Configurações de depuração desativadas"
                                    AppLanguage.RUSSIAN -> "Настройки отладки отключены"
                                    AppLanguage.VIETNAMESE -> "Đã tắt cài đặt gỡ lỗi"
                                },
                                Toast.LENGTH_SHORT
                            ).apply { show() }
                        }
                    )
                }
            }
        }
    }

    if (showDataSourcesDialog) {
        DataSourcesCreditsDialog(
            language = language,
            onDismiss = { showDataSourcesDialog = false }
        )
    }

    if (showLicenseDialog) {
        OpenSourceLicenseDialog(
            language = language,
            onDismiss = { showLicenseDialog = false }
        )
    }

    if (showPrivacyPolicyDialog) {
        PrivacyPolicyDialog(
            language = language,
            onDismiss = { showPrivacyPolicyDialog = false }
        )
    }

    AppUpdateFlow(autoCheck = false, manualCheckSignal = updateCheckSignal)
}

/**
 * 試験的機能一覧画面（ExperimentalFeaturesScreen）
 * - スマホ1ペイン時は ExperimentalFeaturesActivity からネイティブ Activity 遷移＆予測型戻る対応で起動
 * - タブレット2ペイン時は右ペインに埋め込み表示（AnimatedContent + PredictiveBackHandler 対応）
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExperimentalFeaturesScreen(
    weather: WeatherData?,
    language: AppLanguage,
    isWindRadarEnabled: Boolean,
    isAmbientSoundEnabled: Boolean,
    isAqiMapEnabled: Boolean,
    isAiWeatherSummaryEnabled: Boolean,
    onToggleWindRadar: (Boolean) -> Unit,
    onToggleAmbientSound: (Boolean) -> Unit,
    onToggleAqiMap: (Boolean) -> Unit,
    onToggleAiWeatherSummary: (Boolean) -> Unit,
    onBack: () -> Unit,
    embeddedInPane: Boolean = false,
    modifier: Modifier = Modifier
) {
    val colorScheme = MaterialTheme.colorScheme
    val strings = language.strings
    val expressHaptics = LocalExpressiveHaptics.current
    val experimentalEntryContext = LocalContext.current

    val experimentalPageTitle = when (language) {
        AppLanguage.JAPANESE -> "試験的機能一覧"
        AppLanguage.KOREAN -> "실험적 기능 목록"
        AppLanguage.SIMPLIFIED_CHINESE -> "实验性功能列表"
        AppLanguage.TRADITIONAL_CHINESE -> "實驗性功能列表"
        AppLanguage.ENGLISH -> "Experimental Features"
        AppLanguage.SPANISH -> "Funciones experimentales"
        AppLanguage.FRENCH -> "Fonctionnalités expérimentales"
        AppLanguage.PORTUGUESE -> "Recursos experimentais"
        AppLanguage.RUSSIAN -> "Экспериментальные функции"
        AppLanguage.VIETNAMESE -> "Danh sách tính năng thử nghiệm"
    }
    val experimentalBannerText = when (language) {
        AppLanguage.JAPANESE -> "開発中の新しい機能を先行して試せます。試験的機能は正式版では実装されない可能性があります。また、端末や OS の環境によっては一部機能が利用できない場合があります。"
        AppLanguage.KOREAN -> "개발 중인 새로운 기능을 미리 체험할 수 있습니다. 실험적 기능은 정식 버전에 포함되지 않을 수 있으며, 기기나 OS 환경에 따라 일부 기능이 제한될 수 있습니다."
        AppLanguage.SIMPLIFIED_CHINESE -> "抢先体验开发中的新功能。实验性功能可能不会在正式版中实装，且受设备或系统环境限制，部分功能可能无法使用。"
        AppLanguage.TRADITIONAL_CHINESE -> "搶先體驗開發中的新功能。實驗性功能可能不會在正式版中實裝，且受裝置或系統環境限制，部分功能可能無法使用。"
        AppLanguage.ENGLISH -> "Preview upcoming features under active development. Experimental features may not be included in the official release, and availability may depend on your device or OS."
        AppLanguage.SPANISH -> "Prueba funciones en desarrollo antes de su lanzamiento. Es posible que estas funciones experimentales no se incluyan en la versión final y algunas dependen del dispositivo o del sistema."
        AppLanguage.FRENCH -> "Découvrez en avant-première les fonctionnalités en développement. Ces fonctionnalités expérimentales pourraient ne pas être intégrées à la version finale et dépendent parfois de l'appareil ou du système."
        AppLanguage.PORTUGUESE -> "Experimente novos recursos em desenvolvimento. Recursos experimentais podem não ser incluídos na versão final e alguns dependem do dispositivo ou do sistema."
        AppLanguage.RUSSIAN -> "Попробуйте новые функции в разработке. Экспериментальные функции могут не войти в финальную версию, а их доступность зависит от устройства и ОС."
        AppLanguage.VIETNAMESE -> "Trải nghiệm sớm các tính năng đang phát triển. Các tính năng thử nghiệm có thể không được đưa vào bản chính thức và tùy thuộc vào thiết bị hoặc hệ điều hành."
    }

    val experimentalBody: @Composable () -> Unit = {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = colorScheme.tertiaryContainer.copy(alpha = 0.45f),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(colorScheme.tertiaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Science,
                        contentDescription = null,
                        tint = colorScheme.onTertiaryContainer,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Text(
                    text = experimentalBannerText,
                    style = MaterialTheme.typography.bodySmall,
                    color = colorScheme.onSurfaceVariant,
                    lineHeight = 18.sp,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        SettingsSectionGroup(
            title = when (language) {
                AppLanguage.JAPANESE -> "利用可能な試験的機能"
                AppLanguage.KOREAN -> "사용 가능한 실험적 기능"
                AppLanguage.SIMPLIFIED_CHINESE -> "可用实验性功能"
                AppLanguage.TRADITIONAL_CHINESE -> "可用實驗性功能"
                AppLanguage.ENGLISH -> "Available Experiments"
                AppLanguage.SPANISH -> "Experimentos disponibles"
                AppLanguage.FRENCH -> "Expérimentations disponibles"
                AppLanguage.PORTUGUESE -> "Experimentos disponíveis"
                AppLanguage.RUSSIAN -> "Доступные функции"
                AppLanguage.VIETNAMESE -> "Tính năng thử nghiệm khả dụng"
            }
        ) {
            // 1. 背面ディスプレイ設定
            Android15SettingsCard(
                title = when (language) {
                    AppLanguage.JAPANESE -> "背面ディスプレイ設定"
                    AppLanguage.KOREAN -> "후면 디스플레이 설정"
                    AppLanguage.SIMPLIFIED_CHINESE -> "背面副屏设置"
                    AppLanguage.TRADITIONAL_CHINESE -> "背面副螢幕設定"
                    AppLanguage.ENGLISH -> "Rear Display Settings"
                    AppLanguage.SPANISH -> "Ajustes de pantalla trasera"
                    AppLanguage.FRENCH -> "Paramètres de l'écran arrière"
                    AppLanguage.PORTUGUESE -> "Configurações da tela traseira"
                    AppLanguage.RUSSIAN -> "Настройки заднего экрана"
                    AppLanguage.VIETNAMESE -> "Cài đặt màn hình sau"
                },
                subtitle = when (language) {
                    AppLanguage.JAPANESE -> "Xiaomi 18 Pro Max / 17 Pro 妙享背屏・Flip・Fold 最適化"
                    AppLanguage.KOREAN -> "Xiaomi 18 Pro Max / 17 Pro·Flip·Fold 최적화"
                    AppLanguage.SIMPLIFIED_CHINESE -> "适配 Xiaomi 18 Pro Max / 17 Pro 妙享背屏与折叠屏"
                    AppLanguage.TRADITIONAL_CHINESE -> "適配 Xiaomi 18 Pro Max / 17 Pro 妙享背屏與摺疊機"
                    AppLanguage.ENGLISH -> "Xiaomi 18 Pro Max / 17 Pro, Flip & Fold optimization"
                    AppLanguage.SPANISH -> "Optimizado para Xiaomi 18 Pro Max, Flip y Fold"
                    AppLanguage.FRENCH -> "Optimisé pour Xiaomi 18 Pro Max, Flip et Fold"
                    AppLanguage.PORTUGUESE -> "Otimizado para Xiaomi 18 Pro Max, Flip e Fold"
                    AppLanguage.RUSSIAN -> "Оптимизация для Xiaomi 18 Pro Max, Flip и Fold"
                    AppLanguage.VIETNAMESE -> "Tối ưu cho Xiaomi 18 Pro Max / 17 Pro, Flip & Fold"
                },
                icon = Icons.Rounded.DevicesOther,
                iconBackgroundColor = colorScheme.tertiaryContainer,
                iconTintColor = colorScheme.onTertiaryContainer,
                position = ConnectedCardPosition.Top,
                trailing = {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = null,
                        tint = colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                    )
                },
                onClick = {
                    SettingsDataHolder.weatherData = weather
                    experimentalEntryContext.startActivity(
                        Intent(
                            experimentalEntryContext,
                            com.expressiveaether.app.ui.rear.RearDisplaySettingsActivity::class.java
                        )
                    )
                }
            )

            // 2. スクリーンセーバー (DayDream)
            Android15SettingsCard(
                title = when (language) {
                    AppLanguage.JAPANESE -> "スクリーンセーバー (DayDream)"
                    AppLanguage.KOREAN -> "화면 보호기 (DayDream)"
                    AppLanguage.SIMPLIFIED_CHINESE -> "屏保模式 (DayDream)"
                    AppLanguage.TRADITIONAL_CHINESE -> "螢幕保護程式 (DayDream)"
                    AppLanguage.ENGLISH -> "Screen Saver (DayDream)"
                    AppLanguage.SPANISH -> "Protector de pantalla (DayDream)"
                    AppLanguage.FRENCH -> "Économiseur d'écran (DayDream)"
                    AppLanguage.PORTUGUESE -> "Protetor de tela (DayDream)"
                    AppLanguage.RUSSIAN -> "Заставка (DayDream)"
                    AppLanguage.VIETNAMESE -> "Bảo vệ màn hình (DayDream)"
                },
                subtitle = when (language) {
                    AppLanguage.JAPANESE -> "充電中・Pixel Tablet ハブモード用のメイン画面連動天気表示"
                    AppLanguage.KOREAN -> "충전 중·태블릿 거치 시 메인 화면 연동 라이브 날씨"
                    AppLanguage.SIMPLIFIED_CHINESE -> "充电与底座模式下显示与主屏一致的动态天气时钟"
                    AppLanguage.TRADITIONAL_CHINESE -> "充電與底座模式下顯示與主畫面一致的動態天氣時鐘"
                    AppLanguage.ENGLISH -> "Main-screen synced ambient weather for charging & Pixel Tablet"
                    AppLanguage.SPANISH -> "Clima ambiental sincronizado al cargar o en base"
                    AppLanguage.FRENCH -> "Météo ambiante synchronisée en charge et sur dock"
                    AppLanguage.PORTUGUESE -> "Clima ambiente sincronizado ao carregar ou no dock"
                    AppLanguage.RUSSIAN -> "Живая погода во время зарядки и на док-станции"
                    AppLanguage.VIETNAMESE -> "Thời tiết đồng bộ màn chính khi sạc và gắn đế"
                },
                icon = Icons.Rounded.Bedtime,
                iconBackgroundColor = colorScheme.secondaryContainer,
                iconTintColor = colorScheme.onSecondaryContainer,
                position = ConnectedCardPosition.Middle,
                trailing = {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = null,
                        tint = colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                    )
                },
                onClick = {
                    SettingsDataHolder.weatherData = weather
                    experimentalEntryContext.startActivity(
                        Intent(
                            experimentalEntryContext,
                            com.expressiveaether.app.ui.dream.DreamSettingsActivity::class.java
                        )
                    )
                }
            )

            // 3. 風レーダー
            Android15SettingsCard(
                title = when (language) {
                    AppLanguage.JAPANESE -> "風レーダー"
                    AppLanguage.KOREAN -> "바람 레이더"
                    AppLanguage.SIMPLIFIED_CHINESE -> "风场雷达"
                    AppLanguage.TRADITIONAL_CHINESE -> "風場雷達"
                    AppLanguage.ENGLISH -> "Wind Radar"
                    AppLanguage.SPANISH -> "Radar de viento"
                    AppLanguage.FRENCH -> "Radar des vents"
                    AppLanguage.PORTUGUESE -> "Radar de vento"
                    AppLanguage.RUSSIAN -> "Радар ветра"
                    AppLanguage.VIETNAMESE -> "Radar gió"
                },
                subtitle = when (language) {
                    AppLanguage.JAPANESE -> "レーダー画面に風向・風速アニメーションの切替メニューを表示"
                    AppLanguage.KOREAN -> "레이더 화면에 바람 흐름 애니메이션 레이어 표시"
                    AppLanguage.SIMPLIFIED_CHINESE -> "在雷达页面显示风向与风速流场动画图层"
                    AppLanguage.TRADITIONAL_CHINESE -> "在雷達頁面顯示風向與風速流場動畫圖層"
                    AppLanguage.ENGLISH -> "Show animated wind flow & speed layer in the radar screen"
                    AppLanguage.SPANISH -> "Mostrar capa animada de viento en la pantalla de radar"
                    AppLanguage.FRENCH -> "Afficher la couche animée des vents sur l'écran radar"
                    AppLanguage.PORTUGUESE -> "Exibir camada animada de vento na tela de radar"
                    AppLanguage.RUSSIAN -> "Показывать анимированный слой ветра на экране радара"
                    AppLanguage.VIETNAMESE -> "Hiển thị lớp gió động trên màn hình radar"
                },
                icon = Icons.Rounded.Air,
                iconBackgroundColor = colorScheme.primaryContainer,
                iconTintColor = colorScheme.onPrimaryContainer,
                position = ConnectedCardPosition.Middle,
                trailing = {
                    Switch(
                        checked = isWindRadarEnabled,
                        onCheckedChange = { enabled ->
                            expressHaptics.toggle(enabled)
                            onToggleWindRadar(enabled)
                        }
                    )
                },
                onClick = {
                    val next = !isWindRadarEnabled
                    expressHaptics.toggle(next)
                    onToggleWindRadar(next)
                }
            )

            // 3b. 天気サウンド (Expressive Aether: ambient weather sounds)
            Android15SettingsCard(
                title = when (language) {
                    AppLanguage.JAPANESE -> "天気サウンド"
                    AppLanguage.KOREAN -> "날씨 사운드"
                    AppLanguage.SIMPLIFIED_CHINESE -> "天气音效"
                    AppLanguage.TRADITIONAL_CHINESE -> "天氣音效"
                    AppLanguage.ENGLISH -> "Weather Sounds"
                    AppLanguage.SPANISH -> "Sonidos del clima"
                    AppLanguage.FRENCH -> "Sons météo"
                    AppLanguage.PORTUGUESE -> "Sons do clima"
                    AppLanguage.RUSSIAN -> "Звуки погоды"
                    AppLanguage.VIETNAMESE -> "Âm thanh thời tiết"
                },
                subtitle = when (language) {
                    AppLanguage.JAPANESE -> "現在の天気に合った音（雨・雷・風・雪・熱風）をバックグラウンドでも再生"
                    AppLanguage.KOREAN -> "현재 날씨에 맞는 소리(비·천둥·바람·눈·열풍)를 백그라운드에서도 재생"
                    AppLanguage.SIMPLIFIED_CHINESE -> "播放与当前天气相符的声音（雨、雷、风、雪、热风），后台也可播放"
                    AppLanguage.TRADITIONAL_CHINESE -> "播放與當前天氣相符的聲音（雨、雷、風、雪、熱風），背景也可播放"
                    AppLanguage.ENGLISH -> "Play the sound of the current weather — rain, thunder, wind, snow, hot wind — even in the background"
                    AppLanguage.SPANISH -> "Reproduce el sonido del clima actual (lluvia, truenos, viento, nieve, viento caliente) incluso en segundo plano"
                    AppLanguage.FRENCH -> "Joue le son de la météo actuelle (pluie, tonnerre, vent, neige, vent chaud) même en arrière-plan"
                    AppLanguage.PORTUGUESE -> "Toca o som do clima atual (chuva, trovão, vento, neve, vento quente) mesmo em segundo plano"
                    AppLanguage.RUSSIAN -> "Воспроизводит звук текущей погоды (дождь, гром, ветер, снег, горячий ветер) даже в фоне"
                    AppLanguage.VIETNAMESE -> "Phát âm thanh của thời tiết hiện tại (mưa, sấm, gió, tuyết, gió nóng) ngay cả khi chạy nền"
                },
                icon = Icons.Rounded.VolumeUp,
                iconBackgroundColor = colorScheme.primaryContainer,
                iconTintColor = colorScheme.onPrimaryContainer,
                position = ConnectedCardPosition.Middle,
                trailing = {
                    Switch(
                        checked = isAmbientSoundEnabled,
                        onCheckedChange = { enabled ->
                            expressHaptics.toggle(enabled)
                            onToggleAmbientSound(enabled)
                        }
                    )
                },
                onClick = {
                    val next = !isAmbientSoundEnabled
                    expressHaptics.toggle(next)
                    onToggleAmbientSound(next)
                }
            )

            // 4. 空気質マップ（デフォルト有効）
            Android15SettingsCard(
                title = when (language) {
                    AppLanguage.JAPANESE -> "空気質マップ"
                    AppLanguage.KOREAN -> "대기질 지도"
                    AppLanguage.SIMPLIFIED_CHINESE -> "空气质量地图"
                    AppLanguage.TRADITIONAL_CHINESE -> "空氣品質地圖"
                    AppLanguage.ENGLISH -> "Air Quality Map"
                    AppLanguage.SPANISH -> "Mapa de calidad del aire"
                    AppLanguage.FRENCH -> "Carte de qualité de l'air"
                    AppLanguage.PORTUGUESE -> "Mapa de qualidade do ar"
                    AppLanguage.RUSSIAN -> "Карта качества воздуха"
                    AppLanguage.VIETNAMESE -> "Bản đồ chất lượng không khí"
                },
                subtitle = when (language) {
                    AppLanguage.JAPANESE -> "レーダー画面・空気質詳細に US AQI (0〜500) ヒートマップを表示"
                    AppLanguage.KOREAN -> "레이더·대기질 화면에 US AQI (0~500) 히트맵 표시"
                    AppLanguage.SIMPLIFIED_CHINESE -> "在雷达与空气质量页面显示 US AQI (0〜500) 热力图"
                    AppLanguage.TRADITIONAL_CHINESE -> "在雷達與空氣品質頁面顯示 US AQI (0〜500) 熱力圖"
                    AppLanguage.ENGLISH -> "Show US AQI (0–500) heatmap in radar & air quality screens"
                    AppLanguage.SPANISH -> "Mostrar mapa de calor US AQI (0–500) en radar y calidad del aire"
                    AppLanguage.FRENCH -> "Afficher la carte thermique US AQI (0–500) sur le radar"
                    AppLanguage.PORTUGUESE -> "Exibir mapa de calor US AQI (0–500) no radar e qualidade do ar"
                    AppLanguage.RUSSIAN -> "Показывать тепловую карту US AQI (0–500) на радаре"
                    AppLanguage.VIETNAMESE -> "Hiển thị bản đồ nhiệt US AQI (0–500) trên màn hình radar"
                },
                icon = Icons.Rounded.Grain,
                iconBackgroundColor = colorScheme.secondaryContainer,
                iconTintColor = colorScheme.onSecondaryContainer,
                position = ConnectedCardPosition.Middle,
                trailing = {
                    Switch(
                        checked = isAqiMapEnabled,
                        onCheckedChange = { enabled ->
                            expressHaptics.toggle(enabled)
                            onToggleAqiMap(enabled)
                        }
                    )
                },
                onClick = {
                    val next = !isAqiMapEnabled
                    expressHaptics.toggle(next)
                    onToggleAqiMap(next)
                }
            )

            // 5. AI 天気サマリー (AICore / Gemini Nano)
            val aiCoreScope = rememberCoroutineScope()
            var aiCoreCompat by remember { mutableStateOf<AiCoreCompatibilityResult?>(null) }
            var isCheckingAiCore by remember { mutableStateOf(false) }
            var showAiCoreUnsupportedDialog by remember { mutableStateOf(false) }

            LaunchedEffect(experimentalEntryContext) {
                val result = AiCoreWeatherSummaryEngine.checkDeviceCompatibility(experimentalEntryContext)
                aiCoreCompat = result
                if (isAiWeatherSummaryEnabled && !result.support.isSupported) {
                    onToggleAiWeatherSummary(false)
                }
            }

            val handleAiSummaryToggle: (Boolean) -> Unit = { requestedEnabled ->
                if (!requestedEnabled) {
                    expressHaptics.toggle(false)
                    onToggleAiWeatherSummary(false)
                } else if (!isCheckingAiCore) {
                    aiCoreScope.launch {
                        isCheckingAiCore = true
                        val result = AiCoreWeatherSummaryEngine.checkDeviceCompatibility(experimentalEntryContext)
                        aiCoreCompat = result
                        isCheckingAiCore = false
                        if (result.support.isSupported) {
                            expressHaptics.toggle(true)
                            onToggleAiWeatherSummary(true)
                        } else {
                            expressHaptics.play(ExpressiveHapticPattern.ERROR_REJECT)
                            onToggleAiWeatherSummary(false)
                            showAiCoreUnsupportedDialog = true
                        }
                    }
                }
            }

            val aiCoreSupport = aiCoreCompat?.support ?: AiCoreDeviceSupport.CHECKING
            val aiCoreModelName = aiCoreCompat?.deviceModel ?: (android.os.Build.MODEL ?: "Android")
            val aiSummarySubtitle = when (aiCoreSupport) {
                AiCoreDeviceSupport.CHECKING -> when (language) {
                    AppLanguage.JAPANESE -> "対応機種を確認中..."
                    AppLanguage.KOREAN -> "지원 기기 확인 중..."
                    AppLanguage.SIMPLIFIED_CHINESE -> "正在检测设备兼容性..."
                    AppLanguage.TRADITIONAL_CHINESE -> "正在檢測裝置相容性..."
                    AppLanguage.ENGLISH -> "Checking AICore device compatibility..."
                    AppLanguage.SPANISH -> "Comprobando compatibilidad con AICore..."
                    AppLanguage.FRENCH -> "Vérification de la compatibilité AICore..."
                    AppLanguage.PORTUGUESE -> "Verificando compatibilidade com AICore..."
                    AppLanguage.RUSSIAN -> "Проверка совместимости с AICore..."
                    AppLanguage.VIETNAMESE -> "Đang kiểm tra tương thích AICore..."
                }
                AiCoreDeviceSupport.AVAILABLE -> when (language) {
                    AppLanguage.JAPANESE -> "対応機種・昨日〜明日の天気を端末内 AI で要約"
                    AppLanguage.KOREAN -> "지원 기기 · 어제~내일 날씨 온디바이스 AI 요약"
                    AppLanguage.SIMPLIFIED_CHINESE -> "支持机型 · 端侧 AI 总结昨日至明日天气"
                    AppLanguage.TRADITIONAL_CHINESE -> "支援機型 · 裝置端 AI 摘要昨日至明日天氣"
                    AppLanguage.ENGLISH -> "Supported device · On-device AI summary (yesterday–tomorrow)"
                    AppLanguage.SPANISH -> "Dispositivo compatible · Resumen IA local (ayer–mañana)"
                    AppLanguage.FRENCH -> "Appareil compatible · Résumé IA local (hier–demain)"
                    AppLanguage.PORTUGUESE -> "Dispositivo compatível · Resumo IA local (ontem–amanhã)"
                    AppLanguage.RUSSIAN -> "Поддерживается · ИИ-сводка за вчера–завтра"
                    AppLanguage.VIETNAMESE -> "Thiết bị tương thích · Tóm tắt AI hôm qua–ngày mai"
                }
                AiCoreDeviceSupport.DOWNLOADABLE -> when (language) {
                    AppLanguage.JAPANESE -> "対応機種・オン後にオンデバイス AI モデルをダウンロード可能"
                    AppLanguage.KOREAN -> "지원 기기 · 켠 후 온디바이스 AI 모델을 다운로드 가능"
                    AppLanguage.SIMPLIFIED_CHINESE -> "支持机型 · 开启后可下载端侧 AI 模型"
                    AppLanguage.TRADITIONAL_CHINESE -> "支援機型 · 開啟後可下載裝置端 AI 模型"
                    AppLanguage.ENGLISH -> "Supported device · Enable to download on-device AI model"
                    AppLanguage.SPANISH -> "Dispositivo compatible · Activa para descargar el modelo IA"
                    AppLanguage.FRENCH -> "Appareil compatible · Activez pour télécharger le modèle IA"
                    AppLanguage.PORTUGUESE -> "Dispositivo compatível · Ative para baixar o modelo de IA"
                    AppLanguage.RUSSIAN -> "Поддерживается · Включите для загрузки модели ИИ"
                    AppLanguage.VIETNAMESE -> "Thiết bị tương thích · Bật để tải mô hình AI"
                }
                AiCoreDeviceSupport.DOWNLOADING -> when (language) {
                    AppLanguage.JAPANESE -> "対応機種・オンデバイス AI モデルをダウンロード中..."
                    AppLanguage.KOREAN -> "지원 기기 · 온디바이스 AI 모델 다운로드 중..."
                    AppLanguage.SIMPLIFIED_CHINESE -> "支持机型 · 正在下载端侧 AI 模型..."
                    AppLanguage.TRADITIONAL_CHINESE -> "支援機型 · 正在下載裝置端 AI 模型..."
                    AppLanguage.ENGLISH -> "Supported device · Downloading on-device AI model..."
                    AppLanguage.SPANISH -> "Dispositivo compatible · Descargando modelo IA..."
                    AppLanguage.FRENCH -> "Appareil compatible · Téléchargement du modèle IA..."
                    AppLanguage.PORTUGUESE -> "Dispositivo compatível · Baixando modelo de IA..."
                    AppLanguage.RUSSIAN -> "Поддерживается · Загрузка модели ИИ..."
                    AppLanguage.VIETNAMESE -> "Thiết bị tương thích · Đang tải mô hình AI..."
                }
                AiCoreDeviceSupport.UNAVAILABLE -> when (language) {
                    AppLanguage.JAPANESE -> "非対応機種（$aiCoreModelName は Android AICore 非対応）"
                    AppLanguage.KOREAN -> "미지원 기기 ($aiCoreModelName 은 Android AICore 미지원)"
                    AppLanguage.SIMPLIFIED_CHINESE -> "不支持此机型（$aiCoreModelName 不支持 Android AICore）"
                    AppLanguage.TRADITIONAL_CHINESE -> "不支援此機型（$aiCoreModelName 不支援 Android AICore）"
                    AppLanguage.ENGLISH -> "Unsupported device ($aiCoreModelName does not support AICore)"
                    AppLanguage.SPANISH -> "No compatible ($aiCoreModelName no admite AICore)"
                    AppLanguage.FRENCH -> "Non compatible ($aiCoreModelName ne prend pas en charge AICore)"
                    AppLanguage.PORTUGUESE -> "Não compatível ($aiCoreModelName não suporta AICore)"
                    AppLanguage.RUSSIAN -> "Не поддерживается ($aiCoreModelName не поддерживает AICore)"
                    AppLanguage.VIETNAMESE -> "Không hỗ trợ ($aiCoreModelName không hỗ trợ AICore)"
                }
            }

            Android15SettingsCard(
                title = when (language) {
                    AppLanguage.JAPANESE -> "AI 天気サマリー (AICore)"
                    AppLanguage.KOREAN -> "AI 날씨 요약 (AICore)"
                    AppLanguage.SIMPLIFIED_CHINESE -> "AI 天气摘要 (AICore)"
                    AppLanguage.TRADITIONAL_CHINESE -> "AI 天氣摘要 (AICore)"
                    AppLanguage.ENGLISH -> "AI Weather Summary (AICore)"
                    AppLanguage.SPANISH -> "Resumen meteorológico IA (AICore)"
                    AppLanguage.FRENCH -> "Résumé météo IA (AICore)"
                    AppLanguage.PORTUGUESE -> "Resumo do tempo com IA (AICore)"
                    AppLanguage.RUSSIAN -> "ИИ-сводка погоды (AICore)"
                    AppLanguage.VIETNAMESE -> "Tóm tắt thời tiết AI (AICore)"
                },
                subtitle = aiSummarySubtitle,
                icon = Icons.Rounded.AutoAwesome,
                iconBackgroundColor = if (aiCoreSupport == AiCoreDeviceSupport.UNAVAILABLE) {
                    colorScheme.surfaceContainerHighest
                } else {
                    colorScheme.tertiaryContainer
                },
                iconTintColor = if (aiCoreSupport == AiCoreDeviceSupport.UNAVAILABLE) {
                    colorScheme.onSurfaceVariant
                } else {
                    colorScheme.onTertiaryContainer
                },
                position = ConnectedCardPosition.Bottom,
                trailing = {
                    if (isCheckingAiCore) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(22.dp),
                            strokeWidth = 2.5.dp
                        )
                    } else {
                        Switch(
                            checked = isAiWeatherSummaryEnabled && aiCoreSupport != AiCoreDeviceSupport.UNAVAILABLE,
                            onCheckedChange = { enabled ->
                                handleAiSummaryToggle(enabled)
                            }
                        )
                    }
                },
                onClick = {
                    handleAiSummaryToggle(!(isAiWeatherSummaryEnabled && aiCoreSupport != AiCoreDeviceSupport.UNAVAILABLE))
                }
            )

            if (showAiCoreUnsupportedDialog) {
                val hasPkg = aiCoreCompat?.hasAiCorePackage == true
                AlertDialog(
                    onDismissRequest = { showAiCoreUnsupportedDialog = false },
                    icon = {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = colorScheme.error
                        )
                    },
                    title = {
                        Text(
                            text = when (language) {
                                AppLanguage.JAPANESE -> "AICore 非対応機種"
                                AppLanguage.KOREAN -> "AICore 미지원 기기"
                                AppLanguage.SIMPLIFIED_CHINESE -> "不支持 AICore 的机型"
                                AppLanguage.TRADITIONAL_CHINESE -> "不支援 AICore 的機型"
                                AppLanguage.ENGLISH -> "AICore Not Supported"
                                AppLanguage.SPANISH -> "Dispositivo no compatible con AICore"
                                AppLanguage.FRENCH -> "AICore non pris en charge"
                                AppLanguage.PORTUGUESE -> "AICore não suportado"
                                AppLanguage.RUSSIAN -> "AICore не поддерживается"
                                AppLanguage.VIETNAMESE -> "Thiết bị không hỗ trợ AICore"
                            }
                        )
                    },
                    text = {
                        Text(
                            text = when (language) {
                                AppLanguage.JAPANESE -> if (hasPkg) {
                                    "お使いの端末（$aiCoreModelName）では Android AICore によるオンデバイス AI が利用できないため、この機能を有効にできません。\n\nPixel 9 / Galaxy S25 などの対応機種、または Google Play ストアで Android AICore を最新に更新した環境でご利用いただけます。"
                                } else {
                                    "お使いの端末（$aiCoreModelName）には Android AICore が搭載されていないため、AI 天気サマリー機能を有効にできません。\n\nAndroid AICore 対応機種でご利用いただけます。"
                                }
                                AppLanguage.KOREAN -> "현재 기기($aiCoreModelName)는 Android AICore를 지원하지 않아 AI 날씨 요약 기능을 켤 수 없습니다."
                                AppLanguage.SIMPLIFIED_CHINESE -> "当前设备（$aiCoreModelName）不支持 Android AICore，无法开启 AI 天气摘要功能。"
                                AppLanguage.TRADITIONAL_CHINESE -> "目前裝置（$aiCoreModelName）不支援 Android AICore，無法開啟 AI 天氣摘要功能。"
                                AppLanguage.ENGLISH -> if (hasPkg) {
                                    "Your device ($aiCoreModelName) does not support on-device AI via Android AICore, or Android AICore needs an update from Google Play."
                                } else {
                                    "Your device ($aiCoreModelName) does not have Android AICore available, so AI Weather Summary cannot be enabled."
                                }
                                AppLanguage.SPANISH -> "Tu dispositivo ($aiCoreModelName) no es compatible con Android AICore, por lo que no se puede activar el resumen IA."
                                AppLanguage.FRENCH -> "Votre appareil ($aiCoreModelName) ne prend pas en charge Android AICore ; le résumé météo IA ne peut pas être activé."
                                AppLanguage.PORTUGUESE -> "Seu dispositivo ($aiCoreModelName) não suporta Android AICore, portanto o resumo com IA não pode ser ativado."
                                AppLanguage.RUSSIAN -> "Устройство ($aiCoreModelName) не поддерживает Android AICore, поэтому ИИ-сводку нельзя включить."
                                AppLanguage.VIETNAMESE -> "Thiết bị của bạn ($aiCoreModelName) không hỗ trợ Android AICore, nên không thể bật tính năng tóm tắt thời tiết AI."
                            }
                        )
                    },
                    confirmButton = {
                        TextButton(onClick = { showAiCoreUnsupportedDialog = false }) {
                            Text(
                                text = when (language) {
                                    AppLanguage.JAPANESE -> "閉じる"
                                    AppLanguage.KOREAN -> "닫기"
                                    AppLanguage.SIMPLIFIED_CHINESE -> "关闭"
                                    AppLanguage.TRADITIONAL_CHINESE -> "關閉"
                                    AppLanguage.ENGLISH -> "OK"
                                    AppLanguage.SPANISH -> "Cerrar"
                                    AppLanguage.FRENCH -> "Fermer"
                                    AppLanguage.PORTUGUESE -> "Fechar"
                                    AppLanguage.RUSSIAN -> "Закрыть"
                                    AppLanguage.VIETNAMESE -> "Đóng"
                                }
                            )
                        }
                    }
                )
            }
        }
    }

    if (embeddedInPane) {
        Column(modifier = modifier.fillMaxSize()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.pressScaleEffect()
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = strings.close,
                        tint = colorScheme.onSurface
                    )
                }
                Icon(
                    imageVector = Icons.Rounded.Science,
                    contentDescription = null,
                    tint = colorScheme.primary,
                    modifier = Modifier.size(22.dp)
                )
                Text(
                    text = experimentalPageTitle,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = colorScheme.onSurface
                )
            }
            HorizontalDivider(color = colorScheme.outlineVariant.copy(alpha = 0.45f))
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                experimentalBody()
            }
        }
    } else {
        val experimentalScrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
        Scaffold(
            modifier = modifier
                .fillMaxSize()
                .nestedScroll(experimentalScrollBehavior.nestedScrollConnection),
            topBar = {
                LargeTopAppBar(
                    title = {
                        Text(
                            text = experimentalPageTitle,
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold
                        )
                    },
                    navigationIcon = {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier.pressScaleEffect()
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = strings.close,
                                tint = colorScheme.onSurface
                            )
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = colorScheme.surface,
                        scrolledContainerColor = colorScheme.surfaceContainer
                    ),
                    scrollBehavior = experimentalScrollBehavior
                )
            },
            containerColor = colorScheme.surface
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = innerPadding.calculateTopPadding())
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp)
                    .padding(top = 8.dp, bottom = innerPadding.calculateBottomPadding() + 24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                experimentalBody()
            }
        }
    }
}

/**
 * Expressive Aether: time picker for the Morning Briefing setting.
 * Follows the phone's 12/24-hour setting; returns minutes after midnight.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MorningBriefingTimePickerDialog(
    initialMinutes: Int,
    title: String,
    cancelText: String,
    onConfirm: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val timePickerState = rememberTimePickerState(
        initialHour = (initialMinutes / 60).coerceIn(0, 23),
        initialMinute = (initialMinutes % 60).coerceIn(0, 59),
        is24Hour = android.text.format.DateFormat.is24HourFormat(context)
    )
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                TimePicker(state = timePickerState)
            }
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(timePickerState.hour * 60 + timePickerState.minute) }) {
                Text("OK")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(cancelText)
            }
        }
    )
}

