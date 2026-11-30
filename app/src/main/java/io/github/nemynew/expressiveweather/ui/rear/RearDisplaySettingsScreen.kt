package io.github.nemynew.expressiveweather.ui.rear

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CastConnected
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DevicesOther
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.PhonelinkSetup
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Screenshot
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.StopCircle
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.nemynew.expressiveweather.data.AppLanguage
import io.github.nemynew.expressiveweather.data.RearCameraAvoidance
import io.github.nemynew.expressiveweather.data.RearDisplayConfig
import io.github.nemynew.expressiveweather.data.RearDisplayStartPage
import io.github.nemynew.expressiveweather.data.RearDisplayStyle
import io.github.nemynew.expressiveweather.data.TemperatureUnit
import io.github.nemynew.expressiveweather.data.WeatherCondition
import io.github.nemynew.expressiveweather.data.WeatherData
import io.github.nemynew.expressiveweather.data.WindSpeedUnit
import io.github.nemynew.expressiveweather.theme.AccentColorMode
import io.github.nemynew.expressiveweather.theme.ExpressiveWeatherTheme
import io.github.nemynew.expressiveweather.theme.GoogleSansFlex
import io.github.nemynew.expressiveweather.theme.ThemeMode
import io.github.nemynew.expressiveweather.theme.ThemePreset

/**
 * Xiaomi 18 Pro Max (912×596 / 妙享背屏)・Xiaomi 17 Pro・MIX Flip・Galaxy Z Flip 等の
 * 背面ディスプレイ専用設定＆インタラクティブ実機シミュレーター画面。
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun RearDisplaySettingsScreen(
    weather: WeatherData?,
    language: AppLanguage,
    temperatureUnit: TemperatureUnit,
    windSpeedUnit: WindSpeedUnit,
    config: RearDisplayConfig,
    isFrostedGlassEnabled: Boolean = true,
    themeMode: ThemeMode = ThemeMode.WEATHER,
    themePreset: ThemePreset = ThemePreset.WEATHER,
    accentColorMode: AccentColorMode = AccentColorMode.CLASSIC_VIVID,
    frostedGlassOpacity: Float = 0.72f,
    shizukuState: ShizukuRearState = ShizukuRearState(),
    hyperOsEnv: HyperOsEnvironmentInfo = HyperOsEnvironmentInfo(),
    secondaryDisplays: List<SecondaryDisplayInfo>,
    windowAreaCapability: WindowAreaRearCapability,
    isXiaomiDevice: Boolean,
    isPresentationActive: Boolean,
    isWindowAreaActive: Boolean,
    statusBanner: String?,
    shizukuFeedback: String? = null,
    isLaunchingShizuku: Boolean = false,
    onBack: () -> Unit,
    onRefreshDisplays: () -> Unit,
    onLaunchOnSecondaryDisplay: (Int) -> Unit,
    onTogglePresentation: (Int) -> Unit,
    onStartWindowAreaTransfer: () -> Unit,
    onToggleWindowAreaPresentation: () -> Unit,
    onLaunchFullScreenPreview: () -> Unit,
    onRequestShizukuPermission: () -> Unit = {},
    onRecheckShizuku: () -> Unit = {},
    onToggleShizukuKeepAlive: () -> Unit = {},
    onLaunchShizukuPrivileged: () -> Unit = {},
    onApplyShizukuDpi: (Int) -> Unit = {},
    onApplyShizukuRotation: (Int) -> Unit = {},
    onReturnToHyperOsHome: () -> Unit = {},
    onOpenHyperOsAutostart: () -> Unit = {},
    onOpenHyperOsBattery: () -> Unit = {},
    onToggleFrostedGlass: (Boolean) -> Unit = {},
    onUpdateConfig: ((RearDisplayConfig) -> RearDisplayConfig) -> Unit,
    modifier: Modifier = Modifier
) {
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    val colorScheme = MaterialTheme.colorScheme
    var showLeicaLensOverlay by remember { mutableStateOf(true) }

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .nestedScroll(scrollBehavior.nestedScrollConnection),
        containerColor = colorScheme.surfaceContainerLowest,
        topBar = {
            LargeTopAppBar(
                title = {
                    Text(
                        text = rearTitleText(language),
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
                actions = {
                    IconButton(onClick = onRefreshDisplays) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = rearRefreshText(language)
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
            // ================= 1. Xiaomi 18 Pro Max インタラクティブ背面シミュレーター =================
            XiaomiRearSimulatorCard(
                weather = weather,
                language = language,
                temperatureUnit = temperatureUnit,
                windSpeedUnit = windSpeedUnit,
                config = config,
                isFrostedGlassEnabled = isFrostedGlassEnabled,
                themeMode = themeMode,
                themePreset = themePreset,
                accentColorMode = accentColorMode,
                frostedGlassOpacity = frostedGlassOpacity,
                showLeicaLensOverlay = showLeicaLensOverlay,
                onToggleLeicaLens = { showLeicaLensOverlay = !showLeicaLensOverlay }
            )

            // ステータス通知バナー（起動結果など）
            if (!statusBanner.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = colorScheme.tertiaryContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CastConnected,
                            contentDescription = null,
                            tint = colorScheme.onTertiaryContainer,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = statusBanner,
                            style = MaterialTheme.typography.bodyMedium,
                            color = colorScheme.onTertiaryContainer,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }

            // ================= 2. 背面ディスプレイ接続ステータス & 起動アクション =================
            HardwareDetectionCard(
                language = language,
                secondaryDisplays = secondaryDisplays,
                windowAreaCapability = windowAreaCapability,
                isXiaomiDevice = isXiaomiDevice,
                isPresentationActive = isPresentationActive,
                isWindowAreaActive = isWindowAreaActive,
                onRefreshDisplays = onRefreshDisplays,
                onLaunchOnSecondaryDisplay = onLaunchOnSecondaryDisplay,
                onTogglePresentation = onTogglePresentation,
                onStartWindowAreaTransfer = onStartWindowAreaTransfer,
                onToggleWindowAreaPresentation = onToggleWindowAreaPresentation,
                onLaunchFullScreenPreview = onLaunchFullScreenPreview
            )

            // ================= 2.5. Shizuku 背面永続化＆HyperOS 制御エンジン =================
            if (shizukuState.isSupportedInBuild) {
                ShizukuPersistenceCard(
                    language = language,
                    shizukuState = shizukuState,
                    config = config,
                    feedbackMessage = shizukuFeedback,
                    isLaunchingPrivileged = isLaunchingShizuku,
                    onRequestPermission = onRequestShizukuPermission,
                    onRecheck = onRecheckShizuku,
                    onToggleKeepAlive = onToggleShizukuKeepAlive,
                    onLaunchPrivileged = onLaunchShizukuPrivileged,
                    onApplyDpi = onApplyShizukuDpi,
                    onApplyRotation = onApplyShizukuRotation,
                    onReturnToHyperOsHome = onReturnToHyperOsHome,
                    onUpdateConfig = onUpdateConfig
                )
            }

            // ================= 2.6. Xiaomi HyperOS 診断・バックグラウンド最適化 =================
            HyperOsDiagnosticsCard(
                language = language,
                env = hyperOsEnv,
                shizukuState = shizukuState,
                onOpenAutostart = onOpenHyperOsAutostart,
                onOpenBattery = onOpenHyperOsBattery
            )

            // ================= 3. 表示スタイル & カメラ島カットアウト回避 =================
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = colorScheme.surfaceContainerLow,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Tune,
                            contentDescription = null,
                            tint = colorScheme.primary,
                            modifier = Modifier.size(22.dp)
                        )
                        Text(
                            text = rearAppearanceHeaderText(language),
                            style = MaterialTheme.typography.titleMedium,
                            fontFamily = GoogleSansFlex,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    // スタイル選択
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = rearStyleTitleText(language),
                            style = MaterialTheme.typography.labelLarge,
                            color = colorScheme.onSurfaceVariant,
                            fontWeight = FontWeight.SemiBold
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            RearDisplayStyle.entries.forEach { style ->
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

                    HorizontalDivider(color = colorScheme.outlineVariant.copy(alpha = 0.5f))

                    // カメラ島カットアウト回避
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = rearCameraAvoidanceTitleText(language),
                            style = MaterialTheme.typography.labelLarge,
                            color = colorScheme.onSurfaceVariant,
                            fontWeight = FontWeight.SemiBold
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            RearCameraAvoidance.entries.forEach { mode ->
                                val selected = config.cameraAvoidance == mode
                                FilterChip(
                                    selected = selected,
                                    onClick = { onUpdateConfig { it.copy(cameraAvoidance = mode) } },
                                    label = { Text(mode.label(language)) },
                                    leadingIcon = if (selected) {
                                        {
                                            Icon(
                                                imageVector = Icons.Rounded.Check,
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    } else null
                                )
                            }
                        }
                    }

                    HorizontalDivider(color = colorScheme.outlineVariant.copy(alpha = 0.5f))

                    // 初期表示ページ
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = rearStartPageTitleText(language),
                            style = MaterialTheme.typography.labelLarge,
                            color = colorScheme.onSurfaceVariant,
                            fontWeight = FontWeight.SemiBold
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            RearDisplayStartPage.entries.forEach { page ->
                                val selected = config.startPage == page
                                FilterChip(
                                    selected = selected,
                                    onClick = { onUpdateConfig { it.copy(startPage = page) } },
                                    label = { Text(page.label(language)) },
                                    leadingIcon = if (selected) {
                                        {
                                            Icon(
                                                imageVector = Icons.Rounded.Check,
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    } else null
                                )
                            }
                        }
                    }
                }
            }

            // ================= 4. OLED 保護 & 自動アダプテーション設定 =================
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = colorScheme.surfaceContainerLow,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp)) {
                    RearToggleRow(
                        title = rearFrostedTitleText(language),
                        subtitle = rearFrostedSubtitleText(language),
                        checked = isFrostedGlassEnabled,
                        onCheckedChange = onToggleFrostedGlass
                    )
                    HorizontalDivider(color = colorScheme.outlineVariant.copy(alpha = 0.45f))
                    RearToggleRow(
                        title = rearAutoCompactTitleText(language),
                        subtitle = rearAutoCompactSubtitleText(language),
                        checked = config.autoCompactOnRearDisplay,
                        onCheckedChange = { checked ->
                            onUpdateConfig { it.copy(autoCompactOnRearDisplay = checked) }
                        }
                    )
                    HorizontalDivider(color = colorScheme.outlineVariant.copy(alpha = 0.45f))
                    RearToggleRow(
                        title = rearBurnInTitleText(language),
                        subtitle = rearBurnInSubtitleText(language),
                        checked = config.burnInShiftEnabled,
                        onCheckedChange = { checked ->
                            onUpdateConfig { it.copy(burnInShiftEnabled = checked) }
                        }
                    )
                    HorizontalDivider(color = colorScheme.outlineVariant.copy(alpha = 0.45f))
                    RearToggleRow(
                        title = rearKeepOnTitleText(language),
                        subtitle = rearKeepOnSubtitleText(language),
                        checked = config.keepScreenOn,
                        onCheckedChange = { checked ->
                            onUpdateConfig { it.copy(keepScreenOn = checked) }
                        }
                    )
                }
            }

            // ================= 5. HyperOS / 各種折りたたみ端末ガイド =================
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
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = rearCompatibilityTitleText(language),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = colorScheme.onSecondaryContainer
                        )
                        Text(
                            text = rearCompatibilityBodyText(language),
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

/**
 * Xiaomi 18 Pro Max (912×596 / ~1.53:1) の背面「妙享背屏」＋ Leica デュアルレンズ島を
 * そのまま操作可能な形で再現するライブハードウェアシミュレーター。
 */
private data class RearSimWeatherPreset(
    val id: String,
    val condition: WeatherCondition?,
    val isDayOverride: Boolean?
)

private val REAR_SIM_PRESETS = listOf(
    RearSimWeatherPreset("live", null, null),
    RearSimWeatherPreset("clear", WeatherCondition.CLEAR, true),
    RearSimWeatherPreset("cloudy", WeatherCondition.CLOUDY, true),
    RearSimWeatherPreset("rain", WeatherCondition.RAIN, true),
    RearSimWeatherPreset("thunder", WeatherCondition.THUNDERSTORM, true),
    RearSimWeatherPreset("snow", WeatherCondition.SNOW, true),
    RearSimWeatherPreset("fog", WeatherCondition.FOG, true),
    RearSimWeatherPreset("night", WeatherCondition.CLEAR, false)
)

@Composable
private fun XiaomiRearSimulatorCard(
    weather: WeatherData?,
    language: AppLanguage,
    temperatureUnit: TemperatureUnit,
    windSpeedUnit: WindSpeedUnit,
    config: RearDisplayConfig,
    isFrostedGlassEnabled: Boolean,
    themeMode: ThemeMode,
    themePreset: ThemePreset,
    accentColorMode: AccentColorMode,
    frostedGlassOpacity: Float,
    showLeicaLensOverlay: Boolean,
    onToggleLeicaLens: () -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    var selectedPresetId by remember { mutableStateOf("live") }
    val selectedPreset = remember(selectedPresetId) {
        REAR_SIM_PRESETS.firstOrNull { it.id == selectedPresetId } ?: REAR_SIM_PRESETS.first()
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
    // シミュレーター上で AUTO 選択時は Xiaomi 18 Pro Max の左カメラ島カットアウトを疑似再現
    val effectivePreviewConfig = remember(config, showLeicaLensOverlay) {
        if (config.cameraAvoidance == RearCameraAvoidance.AUTO && showLeicaLensOverlay) {
            config.copy(cameraAvoidance = RearCameraAvoidance.AVOID_LEFT)
        } else {
            config
        }
    }
    val lensOnRight = config.cameraAvoidance == RearCameraAvoidance.AVOID_RIGHT

    Surface(
        shape = RoundedCornerShape(28.dp),
        color = colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // ヘッダー + レンズ表示トグル
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = rearSimulatorTitleText(language),
                            style = MaterialTheme.typography.titleSmall,
                            fontFamily = GoogleSansFlex,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Text(
                        text = rearSimulatorSubtitleText(language),
                        style = MaterialTheme.typography.labelSmall,
                        color = colorScheme.onSurfaceVariant
                    )
                }

                Surface(
                    shape = CircleShape,
                    color = if (showLeicaLensOverlay) colorScheme.primaryContainer else colorScheme.surfaceContainerHigh,
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable(onClick = onToggleLeicaLens)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = if (showLeicaLensOverlay) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff,
                            contentDescription = null,
                            tint = if (showLeicaLensOverlay) colorScheme.onPrimaryContainer else colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = rearLensChipText(language),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = if (showLeicaLensOverlay) colorScheme.onPrimaryContainer else colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Xiaomi 18 Pro Max チタンカメラバー外枠 + 912×596 AMOLED パネル
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(26.dp))
                    .background(
                        Brush.linearGradient(
                            colors = listOf(Color(0xFF282B33), Color(0xFF121418), Color(0xFF1F222A))
                        )
                    )
                    .border(
                        width = 1.5.dp,
                        brush = Brush.linearGradient(
                            colors = listOf(Color(0xFF5A6070), Color(0xFF22252C), Color(0xFF474C5A))
                        ),
                        shape = RoundedCornerShape(26.dp)
                    )
                    .padding(10.dp)
            ) {
                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(912f / 596f)
                        .clip(RoundedCornerShape(18.dp))
                        .background(Color.Black)
                ) {
                    val panelW = maxWidth
                    val panelH = maxHeight

                    // ライブスワイプ可能な本物の RearDisplayScreen（メイン画面と完全同一の天候テーマを適用）
                    ExpressiveWeatherTheme(
                        darkTheme = simDark,
                        weatherCondition = simulatedWeather?.condition,
                        weatherAdaptiveColor = themePreset == ThemePreset.WEATHER,
                        themePreset = themePreset,
                        accentColorMode = accentColorMode,
                        frostedGlassOpacity = frostedGlassOpacity,
                        language = language
                    ) {
                        RearDisplayScreen(
                            weather = simulatedWeather,
                            language = language,
                            temperatureUnit = temperatureUnit,
                            windSpeedUnit = windSpeedUnit,
                            config = effectivePreviewConfig,
                            isFrostedGlassEnabled = isFrostedGlassEnabled,
                            themePreset = themePreset,
                            isPreviewMode = true,
                            modifier = Modifier.fillMaxSize()
                        )
                    }

                    // Leica デュアルカメラ島オーバーレイ（Xiaomi 17/18 Pro Max 実機レイアウト再現）
                    if (showLeicaLensOverlay && config.cameraAvoidance != RearCameraAvoidance.NONE) {
                        val lensDiameter = (panelH * 0.34f).coerceIn(48.dp, 74.dp)
                        val islandWidth = (panelW * 0.25f).coerceIn(58.dp, 98.dp)
                        Column(
                            modifier = Modifier
                                .align(if (lensOnRight) Alignment.CenterEnd else Alignment.CenterStart)
                                .fillMaxHeight()
                                .width(islandWidth)
                                .padding(vertical = 10.dp),
                            verticalArrangement = Arrangement.SpaceEvenly,
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            LeicaCameraLens(size = lensDiameter)
                            // デュアル LED フラッシュ + レーザーAF ドット
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFFFFF3D6).copy(alpha = 0.85f))
                                    .border(1.dp, Color(0xFF525660), CircleShape)
                            )
                            LeicaCameraLens(size = lensDiameter)
                        }
                    }
                }
            }

            // 天候プレビュー切替ストリップ（晴れ・曇り・雨・雷雨・雪・霧・夜をリアルタイム確認）
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                REAR_SIM_PRESETS.forEach { preset ->
                    FilterChip(
                        selected = selectedPresetId == preset.id,
                        onClick = { selectedPresetId = preset.id },
                        label = {
                            Text(
                                text = rearSimPresetLabel(preset.id, language),
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                    )
                }
            }
        }
    }
}

private fun rearSimPresetLabel(id: String, lang: AppLanguage): String = when (id) {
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
    "fog" -> when (lang) {
        AppLanguage.JAPANESE -> "霧"
        AppLanguage.KOREAN -> "안개"
        AppLanguage.SIMPLIFIED_CHINESE -> "雾"
        AppLanguage.TRADITIONAL_CHINESE -> "霧"
        AppLanguage.ENGLISH -> "Fog"
        AppLanguage.SPANISH -> "Niebla"
        AppLanguage.FRENCH -> "Brouillard"
        AppLanguage.PORTUGUESE -> "Névoa"
        AppLanguage.RUSSIAN -> "Туман"
        AppLanguage.VIETNAMESE -> "Sương mù"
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

@Composable
private fun LeicaCameraLens(size: androidx.compose.ui.unit.Dp) {
    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(
                Brush.radialGradient(
                    colors = listOf(Color(0xFF1A1E28), Color(0xFF07080B), Color(0xFF2B2F3B))
                )
            )
            .border(2.dp, Color(0xFF4A4F5C), CircleShape),
        contentAlignment = Alignment.Center
    ) {
        // インナー光学ガラス
        Box(
            modifier = Modifier
                .size(size * 0.62f)
                .clip(CircleShape)
                .background(
                    Brush.linearGradient(
                        colors = listOf(Color(0xFF10203A), Color(0xFF06070B), Color(0xFF28163A))
                    )
                )
                .border(1.dp, Color(0xFF333845), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            // 光学コーティング反射ハイライト
            Box(
                modifier = Modifier
                    .size(size * 0.22f)
                    .clip(CircleShape)
                    .background(Color(0xFF6EC6FF).copy(alpha = 0.28f))
            )
        }
    }
}

@Composable
private fun HardwareDetectionCard(
    language: AppLanguage,
    secondaryDisplays: List<SecondaryDisplayInfo>,
    windowAreaCapability: WindowAreaRearCapability,
    isXiaomiDevice: Boolean,
    isPresentationActive: Boolean,
    isWindowAreaActive: Boolean,
    onRefreshDisplays: () -> Unit,
    onLaunchOnSecondaryDisplay: (Int) -> Unit,
    onTogglePresentation: (Int) -> Unit,
    onStartWindowAreaTransfer: () -> Unit,
    onToggleWindowAreaPresentation: () -> Unit,
    onLaunchFullScreenPreview: () -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    val primaryRear = secondaryDisplays.firstOrNull()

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
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DevicesOther,
                        contentDescription = null,
                        tint = colorScheme.primary,
                        modifier = Modifier.size(22.dp)
                    )
                    Text(
                        text = rearHardwareHeaderText(language),
                        style = MaterialTheme.typography.titleMedium,
                        fontFamily = GoogleSansFlex,
                        fontWeight = FontWeight.Bold
                    )
                }

                if (isXiaomiDevice) {
                    Surface(
                        shape = CircleShape,
                        color = colorScheme.primaryContainer
                    ) {
                        Text(
                            text = "HyperOS Ready",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            // 検出されたセカンダリディスプレイ一覧
            if (secondaryDisplays.isEmpty()) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = colorScheme.surfaceContainerHigh,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PhonelinkSetup,
                            contentDescription = null,
                            tint = colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = rearNoDisplayFoundTitleText(language),
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = colorScheme.onSurface
                            )
                            Text(
                                text = rearNoDisplayFoundSubText(language),
                                style = MaterialTheme.typography.bodySmall,
                                color = colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else {
                secondaryDisplays.forEach { disp ->
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = colorScheme.primaryContainer.copy(alpha = 0.45f),
                        border = BorderStroke(1.dp, colorScheme.primary.copy(alpha = 0.25f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = disp.name,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = colorScheme.onSurface
                                )
                                Text(
                                    text = "ID #${disp.displayId} • ${disp.resolutionLabel} • ${disp.refreshRateHz.toInt()}Hz",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colorScheme.onSurfaceVariant
                                )
                            }
                            if (disp.isLikelyRearDisplay) {
                                Surface(
                                    shape = CircleShape,
                                    color = colorScheme.primary
                                ) {
                                    Text(
                                        text = "REAR",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = colorScheme.onPrimary,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // アクションボタン群
            if (primaryRear != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = { onLaunchOnSecondaryDisplay(primaryRear.displayId) },
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Screenshot,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = rearLaunchActivityBtnText(language),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    FilledTonalButton(
                        onClick = { onTogglePresentation(primaryRear.displayId) },
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp)
                    ) {
                        Icon(
                            imageVector = if (isPresentationActive) Icons.Rounded.StopCircle else Icons.Rounded.CastConnected,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (isPresentationActive) rearStopProjectionBtnText(language) else rearDualProjectBtnText(language),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // Jetpack WindowAreaController 対応端末（Fold / Flip / Android 14+ リアディスプレイ公式API）
            if (windowAreaCapability.canTransferToRear || windowAreaCapability.canPresentOnRear) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (windowAreaCapability.canTransferToRear) {
                        Button(
                            onClick = onStartWindowAreaTransfer,
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.buttonColors(containerColor = colorScheme.tertiary)
                        ) {
                            Text(
                                text = rearWindowAreaTransferBtnText(language),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    if (windowAreaCapability.canPresentOnRear) {
                        FilledTonalButton(
                            onClick = onToggleWindowAreaPresentation,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = if (isWindowAreaActive) rearStopProjectionBtnText(language) else rearWindowAreaPresentBtnText(language),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            // どの端末でもすぐ試せるフルスクリーン背面モードプレビュー
            OutlinedButton(
                onClick = onLaunchFullScreenPreview,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Fullscreen,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = rearFullScreenPreviewBtnText(language),
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ShizukuPersistenceCard(
    language: AppLanguage,
    shizukuState: ShizukuRearState,
    config: RearDisplayConfig,
    feedbackMessage: String?,
    isLaunchingPrivileged: Boolean,
    onRequestPermission: () -> Unit,
    onRecheck: () -> Unit,
    onToggleKeepAlive: () -> Unit,
    onLaunchPrivileged: () -> Unit,
    onApplyDpi: (Int) -> Unit,
    onApplyRotation: (Int) -> Unit,
    onReturnToHyperOsHome: () -> Unit,
    onUpdateConfig: ((RearDisplayConfig) -> RearDisplayConfig) -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    val isReady = shizukuState.isShizukuRunning && shizukuState.isPermissionGranted
    val badgeBg = when {
        shizukuState.isKeepAliveRunning -> colorScheme.primary
        isReady -> colorScheme.tertiaryContainer
        shizukuState.isShizukuRunning -> colorScheme.secondaryContainer
        else -> colorScheme.surfaceContainerHighest
    }
    val badgeFg = when {
        shizukuState.isKeepAliveRunning -> colorScheme.onPrimary
        isReady -> colorScheme.onTertiaryContainer
        shizukuState.isShizukuRunning -> colorScheme.onSecondaryContainer
        else -> colorScheme.onSurfaceVariant
    }

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = colorScheme.surfaceContainerLow,
        border = if (shizukuState.isKeepAliveRunning) {
            BorderStroke(1.5.dp, colorScheme.primary.copy(alpha = 0.55f))
        } else null,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Bolt,
                        contentDescription = null,
                        tint = colorScheme.primary,
                        modifier = Modifier.size(22.dp)
                    )
                    Column {
                        Text(
                            text = shizukuCardTitleText(language),
                            style = MaterialTheme.typography.titleMedium,
                            fontFamily = GoogleSansFlex,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Optional • No Root",
                            style = MaterialTheme.typography.labelSmall,
                            color = colorScheme.onSurfaceVariant
                        )
                    }
                }
                Surface(shape = CircleShape, color = badgeBg) {
                    Text(
                        text = when {
                            shizukuState.isKeepAliveRunning && shizukuState.isProximityPaused -> shizukuBadgePausedText(language)
                            shizukuState.isKeepAliveRunning -> shizukuBadgeActiveText(language)
                            isReady -> shizukuBadgeReadyText(language)
                            shizukuState.isShizukuRunning -> shizukuBadgeNeedPermText(language)
                            else -> shizukuBadgeOfflineText(language)
                        },
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = badgeFg,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            Text(
                text = shizukuCardDescText(language),
                style = MaterialTheme.typography.bodySmall,
                color = colorScheme.onSurfaceVariant,
                lineHeight = 18.sp
            )

            // 稼働中テレメトリ
            if (shizukuState.isKeepAliveRunning) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = colorScheme.primaryContainer.copy(alpha = 0.45f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Shield,
                                contentDescription = null,
                                tint = colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "Display #${shizukuState.activeTargetDisplayId} • Pulse ${shizukuState.pulseCount} • AOD復帰 ${shizukuState.recoveryCount}",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = colorScheme.onSurface
                            )
                        }
                    }
                }
            }

            // インラインフィードバック表示（スクロール位置に関わらずタップ結果を即座に可視化）
            val visibleNote = feedbackMessage?.takeIf { it.isNotBlank() }
                ?: shizukuState.lastStatusNote?.takeIf { it.isNotBlank() }
            if (visibleNote != null) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = colorScheme.secondaryContainer.copy(alpha = 0.65f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = visibleNote,
                        style = MaterialTheme.typography.bodySmall,
                        color = colorScheme.onSecondaryContainer,
                        fontWeight = FontWeight.Medium,
                        lineHeight = 18.sp,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                    )
                }
            }

            // メイン操作ボタン
            if (!isReady) {
                if (shizukuState.isShizukuRunning) {
                    Button(
                        onClick = onRequestPermission,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Bolt,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = shizukuGrantBtnText(language),
                            fontWeight = FontWeight.Bold
                        )
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = onRequestPermission,
                            modifier = Modifier.weight(1.45f),
                            shape = RoundedCornerShape(16.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Bolt,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (shizukuState.isShizukuInstalled) {
                                    shizukuOpenAppBtnText(language)
                                } else {
                                    shizukuInstallBtnText(language)
                                },
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        FilledTonalButton(
                            onClick = onRecheck,
                            modifier = Modifier.weight(0.75f),
                            shape = RoundedCornerShape(16.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 12.dp)
                        ) {
                            Text(
                                text = shizukuRecheckBtnText(language),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = onToggleKeepAlive,
                        modifier = Modifier.weight(1.2f),
                        colors = if (shizukuState.isKeepAliveRunning) {
                            ButtonDefaults.buttonColors(
                                containerColor = colorScheme.errorContainer,
                                contentColor = colorScheme.onErrorContainer
                            )
                        } else {
                            ButtonDefaults.buttonColors()
                        },
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp)
                    ) {
                        Icon(
                            imageVector = if (shizukuState.isKeepAliveRunning) Icons.Rounded.StopCircle else Icons.Rounded.Bolt,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (shizukuState.isKeepAliveRunning) {
                                shizukuStopBtnText(language)
                            } else {
                                shizukuStartBtnText(language)
                            },
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    FilledTonalButton(
                        onClick = onLaunchPrivileged,
                        enabled = !isLaunchingPrivileged,
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 12.dp)
                    ) {
                        if (isLaunchingPrivileged) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp
                            )
                        } else {
                            Text(
                                text = shizukuForceLaunchBtnText(language),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            HorizontalDivider(color = colorScheme.outlineVariant.copy(alpha = 0.45f))

            RearToggleRow(
                title = shizukuAutoRecoverTitleText(language),
                subtitle = shizukuAutoRecoverSubText(language),
                checked = config.shizukuAutoRecoverFromAod,
                onCheckedChange = { checked ->
                    onUpdateConfig { it.copy(shizukuAutoRecoverFromAod = checked) }
                }
            )
            HorizontalDivider(color = colorScheme.outlineVariant.copy(alpha = 0.35f))
            RearToggleRow(
                title = shizukuProximityTitleText(language),
                subtitle = shizukuProximitySubText(language),
                checked = config.shizukuProximityGuard,
                onCheckedChange = { checked ->
                    onUpdateConfig { it.copy(shizukuProximityGuard = checked) }
                }
            )

            // キープアライブ間隔選択
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = shizukuIntervalLabelText(language),
                    style = MaterialTheme.typography.labelLarge,
                    color = colorScheme.onSurfaceVariant,
                    fontWeight = FontWeight.SemiBold
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(5, 8, 15).forEach { sec ->
                        FilterChip(
                            selected = config.shizukuIntervalSeconds == sec,
                            onClick = { onUpdateConfig { it.copy(shizukuIntervalSeconds = sec) } },
                            label = { Text("${sec}s") }
                        )
                    }
                }
            }

            // HyperOS 妙享背屏向け Shizuku 高度な表示制御（DPI・回転・純正ホーム復帰）
            if (isReady) {
                HorizontalDivider(color = colorScheme.outlineVariant.copy(alpha = 0.45f))

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = hyperOsDpiLabelText(language),
                        style = MaterialTheme.typography.labelLarge,
                        color = colorScheme.onSurfaceVariant,
                        fontWeight = FontWeight.SemiBold
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(0, 240, 280, 320, 360, 400).forEach { dpi ->
                            FilterChip(
                                selected = config.shizukuRearDpi == dpi,
                                onClick = { onApplyDpi(dpi) },
                                label = {
                                    Text(if (dpi == 0) hyperOsDefaultChipText(language) else "${dpi}")
                                }
                            )
                        }
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = hyperOsRotationLabelText(language),
                        style = MaterialTheme.typography.labelLarge,
                        color = colorScheme.onSurfaceVariant,
                        fontWeight = FontWeight.SemiBold
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(-1, 0, 1, 2, 3).forEach { rot ->
                            FilterChip(
                                selected = config.shizukuRearRotation == rot,
                                onClick = { onApplyRotation(rot) },
                                label = {
                                    Text(if (rot == -1) hyperOsAutoChipText(language) else "${rot * 90}°")
                                }
                            )
                        }
                    }
                }

                OutlinedButton(
                    onClick = onReturnToHyperOsHome,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text(
                        text = hyperOsReturnHomeBtnText(language),
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun HyperOsDiagnosticsCard(
    language: AppLanguage,
    env: HyperOsEnvironmentInfo,
    shizukuState: ShizukuRearState,
    onOpenAutostart: () -> Unit,
    onOpenBattery: () -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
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
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Shield,
                        contentDescription = null,
                        tint = colorScheme.primary,
                        modifier = Modifier.size(22.dp)
                    )
                    Column {
                        Text(
                            text = hyperOsDiagTitleText(language),
                            style = MaterialTheme.typography.titleMedium,
                            fontFamily = GoogleSansFlex,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = env.displayOsLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = colorScheme.onSurfaceVariant
                        )
                    }
                }
                Surface(
                    shape = CircleShape,
                    color = if (env.hasSubScreenCenter) colorScheme.primaryContainer else colorScheme.surfaceContainerHighest
                ) {
                    Text(
                        text = if (env.hasSubScreenCenter) "SubScreenCenter" else "Standard",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (env.hasSubScreenCenter) colorScheme.onPrimaryContainer else colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            // ステータス概要チップ群
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = hyperOsDiagSummaryText(language, env, shizukuState),
                    style = MaterialTheme.typography.bodySmall,
                    color = colorScheme.onSurfaceVariant,
                    lineHeight = 18.sp
                )
                if (env.isHyperOs3OrNewer || shizukuState.lastBlockedByKeyguard) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = colorScheme.tertiaryContainer.copy(alpha = 0.55f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = hyperOs3PolicyHintText(language),
                            style = MaterialTheme.typography.bodySmall,
                            color = colorScheme.onTertiaryContainer,
                            lineHeight = 17.sp,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }
                }
            }

            // HyperOS バックグラウンド維持 1タップ設定ボタン
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilledTonalButton(
                    onClick = onOpenAutostart,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp)
                ) {
                    Text(
                        text = hyperOsAutostartBtnText(language),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                FilledTonalButton(
                    onClick = onOpenBattery,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp)
                ) {
                    Text(
                        text = if (env.isIgnoringBatteryOptimizations) {
                            hyperOsBatteryOkBtnText(language)
                        } else {
                            hyperOsBatteryBtnText(language)
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}

private fun hyperOsDpiLabelText(lang: AppLanguage): String = when (lang) {
    AppLanguage.JAPANESE -> "背面ディスプレイ DPI (Shizuku)"
    AppLanguage.KOREAN -> "후면 디스플레이 DPI (Shizuku)"
    AppLanguage.ENGLISH -> "Rear Display DPI (Shizuku)"
    AppLanguage.SIMPLIFIED_CHINESE -> "背屏 DPI 缩放 (Shizuku)"
    AppLanguage.TRADITIONAL_CHINESE -> "背屏 DPI 縮放 (Shizuku)"
    AppLanguage.SPANISH -> "DPI pantalla trasera (Shizuku)"
    AppLanguage.FRENCH -> "DPI écran arrière (Shizuku)"
    AppLanguage.PORTUGUESE -> "DPI tela traseira (Shizuku)"
    AppLanguage.RUSSIAN -> "DPI заднего экрана (Shizuku)"
    AppLanguage.VIETNAMESE -> "DPI màn hình phụ (Shizuku)"
}

private fun hyperOsRotationLabelText(lang: AppLanguage): String = when (lang) {
    AppLanguage.JAPANESE -> "背面ディスプレイ 回転固定 (Shizuku)"
    AppLanguage.KOREAN -> "후면 화면 회전 고정 (Shizuku)"
    AppLanguage.ENGLISH -> "Rear Rotation Lock (Shizuku)"
    AppLanguage.SIMPLIFIED_CHINESE -> "背屏旋转锁定 (Shizuku)"
    AppLanguage.TRADITIONAL_CHINESE -> "背屏旋轉鎖定 (Shizuku)"
    AppLanguage.SPANISH -> "Rotación trasera (Shizuku)"
    AppLanguage.FRENCH -> "Rotation arrière (Shizuku)"
    AppLanguage.PORTUGUESE -> "Rotação traseira (Shizuku)"
    AppLanguage.RUSSIAN -> "Поворот экрана (Shizuku)"
    AppLanguage.VIETNAMESE -> "Khóa xoay màn phụ (Shizuku)"
}

private fun hyperOsDefaultChipText(lang: AppLanguage): String = when (lang) {
    AppLanguage.JAPANESE -> "標準"
    AppLanguage.KOREAN -> "기본"
    AppLanguage.SIMPLIFIED_CHINESE, AppLanguage.TRADITIONAL_CHINESE -> "默认"
    else -> "Default"
}

private fun hyperOsAutoChipText(lang: AppLanguage): String = when (lang) {
    AppLanguage.JAPANESE -> "自動"
    AppLanguage.KOREAN -> "자동"
    AppLanguage.SIMPLIFIED_CHINESE -> "自动"
    AppLanguage.TRADITIONAL_CHINESE -> "自動"
    else -> "Auto"
}

private fun hyperOsReturnHomeBtnText(lang: AppLanguage): String = when (lang) {
    AppLanguage.JAPANESE -> "HyperOS 妙享背屏ホームへ戻す"
    AppLanguage.KOREAN -> "HyperOS 기본 후면 홈으로 복귀"
    AppLanguage.ENGLISH -> "Return to HyperOS Rear Home"
    AppLanguage.SIMPLIFIED_CHINESE -> "切回 HyperOS 妙享背屏主页"
    AppLanguage.TRADITIONAL_CHINESE -> "切回 HyperOS 妙享背屏主頁"
    AppLanguage.SPANISH -> "Volver al inicio trasero HyperOS"
    AppLanguage.FRENCH -> "Revenir à l'accueil arrière HyperOS"
    AppLanguage.PORTUGUESE -> "Voltar ao início traseiro HyperOS"
    AppLanguage.RUSSIAN -> "Вернуться на главный экран HyperOS"
    AppLanguage.VIETNAMESE -> "Quay lại màn hình chính phụ HyperOS"
}

private fun hyperOsDiagTitleText(lang: AppLanguage): String = when (lang) {
    AppLanguage.JAPANESE -> "Xiaomi HyperOS 最適化・診断"
    AppLanguage.KOREAN -> "Xiaomi HyperOS 최적화 및 진단"
    AppLanguage.ENGLISH -> "Xiaomi HyperOS Diagnostics"
    AppLanguage.SIMPLIFIED_CHINESE -> "Xiaomi HyperOS 背屏诊断与保活"
    AppLanguage.TRADITIONAL_CHINESE -> "Xiaomi HyperOS 背屏診斷與保活"
    AppLanguage.SPANISH -> "Diagnóstico Xiaomi HyperOS"
    AppLanguage.FRENCH -> "Diagnostic Xiaomi HyperOS"
    AppLanguage.PORTUGUESE -> "Diagnóstico Xiaomi HyperOS"
    AppLanguage.RUSSIAN -> "Диагностика Xiaomi HyperOS"
    AppLanguage.VIETNAMESE -> "Chẩn đoán Xiaomi HyperOS"
}

private fun hyperOsDiagSummaryText(
    lang: AppLanguage,
    env: HyperOsEnvironmentInfo,
    shizukuState: ShizukuRearState
): String {
    val subStatus = if (env.hasSubScreenCenter) "検出済み" else "未検出"
    val battStatus = if (env.isIgnoringBatteryOptimizations) "制限なし" else "最適化中（解除推奨）"
    val power = shizukuState.targetDisplayPowerState?.let { " • 電源:$it" } ?: ""
    return when (lang) {
        AppLanguage.JAPANESE ->
            "SubScreenCenter: $subStatus • バッテリー: $battStatus$power\nHyperOS のバックグラウンド強制終了を防ぐため、本アプリと Shizuku の両方を「自動起動 ON」「バッテリー制限なし」「履歴でロック」に設定してください。"
        AppLanguage.SIMPLIFIED_CHINESE ->
            "SubScreenCenter: ${if (env.hasSubScreenCenter) "已检测" else "未检测"} • 电池策略: ${if (env.isIgnoringBatteryOptimizations) "无限制" else "受限(建议放行)"}$power\n为防止 HyperOS 后台杀进程，请将本应用和 Shizuku 均设为「自启动」「无限制」并在后台加锁。"
        else ->
            "SubScreenCenter: ${if (env.hasSubScreenCenter) "Detected" else "Not found"} • Battery: ${if (env.isIgnoringBatteryOptimizations) "Unrestricted" else "Optimized"}$power\nEnable Autostart, set Battery to No Restrictions, and lock both this app and Shizuku in Recents on HyperOS."
    }
}

private fun hyperOs3PolicyHintText(lang: AppLanguage): String = when (lang) {
    AppLanguage.JAPANESE ->
        "HyperOS 3 仕様: ロック画面中はシステムホワイトリスト (SECONDARY_DISPLAY_WHITE_PACKAGE) により外部アプリの背面起動が一時制限されます。本アプリの Shizuku 永続化は画面ロック解除 (ACTION_USER_PRESENT) を検知した瞬間に自動で背面へ復帰します。"
    AppLanguage.SIMPLIFIED_CHINESE ->
        "HyperOS 3 机制说明：锁屏状态下系统白名单 (SECONDARY_DISPLAY_WHITE_PACKAGE) 会限制第三方应用在副屏启动。本应用会在检测到屏幕解锁瞬间自动恢复背屏显示。"
    else ->
        "HyperOS 3 Policy: While locked, SECONDARY_DISPLAY_WHITE_PACKAGE restricts third-party launches on Display #1. Keep-Alive automatically recovers the rear display immediately upon unlock (ACTION_USER_PRESENT)."
}

private fun hyperOsAutostartBtnText(lang: AppLanguage): String = when (lang) {
    AppLanguage.JAPANESE -> "自動起動を許可"
    AppLanguage.KOREAN -> "자동 시작 허용"
    AppLanguage.SIMPLIFIED_CHINESE -> "允许自启动"
    AppLanguage.TRADITIONAL_CHINESE -> "允許自啟動"
    else -> "Autostart"
}

private fun hyperOsBatteryBtnText(lang: AppLanguage): String = when (lang) {
    AppLanguage.JAPANESE -> "省電力制限を解除"
    AppLanguage.KOREAN -> "배터리 제한 해제"
    AppLanguage.SIMPLIFIED_CHINESE -> "关闭省电限制"
    AppLanguage.TRADITIONAL_CHINESE -> "關閉省電限制"
    else -> "Battery: No Limit"
}

private fun hyperOsBatteryOkBtnText(lang: AppLanguage): String = when (lang) {
    AppLanguage.JAPANESE -> "省電力: 制限なし ✓"
    AppLanguage.KOREAN -> "배터리: 제한 없음 ✓"
    AppLanguage.SIMPLIFIED_CHINESE -> "省电: 无限制 ✓"
    AppLanguage.TRADITIONAL_CHINESE -> "省電: 無限制 ✓"
    else -> "Unrestricted ✓"
}

@Composable
private fun RearToggleRow(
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

// ============================= 10 言語ローカライズ関数 =============================

private fun shizukuCardTitleText(lang: AppLanguage): String = when (lang) {
    AppLanguage.JAPANESE -> "Shizuku 背面永続化エンジン"
    AppLanguage.KOREAN -> "Shizuku 후면 영구 유지 엔진"
    AppLanguage.ENGLISH -> "Shizuku Rear Persistence Engine"
    AppLanguage.SIMPLIFIED_CHINESE -> "Shizuku 背屏永驻保活引擎"
    AppLanguage.TRADITIONAL_CHINESE -> "Shizuku 背屏永駐保活引擎"
    AppLanguage.SPANISH -> "Motor de persistencia Shizuku"
    AppLanguage.FRENCH -> "Moteur de persistance Shizuku"
    AppLanguage.PORTUGUESE -> "Motor de persistência Shizuku"
    AppLanguage.RUSSIAN -> "Движок удержания Shizuku"
    AppLanguage.VIETNAMESE -> "Động cơ duy trì Shizuku"
}

private fun shizukuCardDescText(lang: AppLanguage): String = when (lang) {
    AppLanguage.JAPANESE -> "Root 不要の Shizuku 権限で背面ディスプレイの無操作タイマーを定期リセットし、OS 標準 AOD (SubScreenCenter) への自動切替を防ぎます。"
    AppLanguage.KOREAN -> "Root 없이 Shizuku 권한으로 후면 화면 타임아웃을 주기적으로 리셋하고 OS AOD 자동 전환을 방지합니다."
    AppLanguage.ENGLISH -> "Uses rootless Shizuku privileges to reset the rear screen idle timer and recover from HyperOS default AOD takeovers."
    AppLanguage.SIMPLIFIED_CHINESE -> "通过免 Root 的 Shizuku 权限定期刷新背屏活跃计时，并在系统默认 AOD 抢占时自动拉回天气界面。"
    AppLanguage.TRADITIONAL_CHINESE -> "透過免 Root 的 Shizuku 權限定期刷新背屏活躍計時，並在系統預設 AOD 搶佔時自動恢復天氣介面。"
    AppLanguage.SPANISH -> "Usa Shizuku sin root para evitar el tiempo de espera trasero y recuperar la pantalla si el AOD del sistema interviene."
    AppLanguage.FRENCH -> "Utilise Shizuku sans root pour réinitialiser la veille arrière et récupérer l'affichage face à l'AOD système."
    AppLanguage.PORTUGUESE -> "Usa Shizuku sem root para manter a tela traseira ativa e recuperar contra o AOD padrão do sistema."
    AppLanguage.RUSSIAN -> "Использует Shizuku без root для сброса таймера заднего экрана и возврата после системного AOD."
    AppLanguage.VIETNAMESE -> "Dùng Shizuku không cần root để giữ màn hình sau luôn bật và tự khôi phục khi AOD hệ thống chiếm quyền."
}

private fun shizukuBadgeActiveText(lang: AppLanguage): String = when (lang) {
    AppLanguage.JAPANESE -> "稼働中"
    AppLanguage.KOREAN -> "실행 중"
    AppLanguage.ENGLISH -> "ACTIVE"
    AppLanguage.SIMPLIFIED_CHINESE -> "保活中"
    AppLanguage.TRADITIONAL_CHINESE -> "運作中"
    AppLanguage.SPANISH -> "ACTIVO"
    AppLanguage.FRENCH -> "ACTIF"
    AppLanguage.PORTUGUESE -> "ATIVO"
    AppLanguage.RUSSIAN -> "АКТИВЕН"
    AppLanguage.VIETNAMESE -> "ĐANG CHẠY"
}

private fun shizukuBadgePausedText(lang: AppLanguage): String = when (lang) {
    AppLanguage.JAPANESE -> "近接休止中"
    AppLanguage.KOREAN -> "근접 일시중지"
    AppLanguage.ENGLISH -> "PAUSED"
    AppLanguage.SIMPLIFIED_CHINESE -> "遮挡休眠"
    AppLanguage.TRADITIONAL_CHINESE -> "遮擋休眠"
    AppLanguage.SPANISH -> "PAUSADO"
    AppLanguage.FRENCH -> "EN PAUSE"
    AppLanguage.PORTUGUESE -> "PAUSADO"
    AppLanguage.RUSSIAN -> "ПАУЗА"
    AppLanguage.VIETNAMESE -> "TẠM DỪNG"
}

private fun shizukuBadgeReadyText(lang: AppLanguage): String = when (lang) {
    AppLanguage.JAPANESE -> "接続済み"
    AppLanguage.KOREAN -> "연결됨"
    AppLanguage.ENGLISH -> "READY"
    AppLanguage.SIMPLIFIED_CHINESE -> "已就绪"
    AppLanguage.TRADITIONAL_CHINESE -> "已就緒"
    AppLanguage.SPANISH -> "LISTO"
    AppLanguage.FRENCH -> "PRÊT"
    AppLanguage.PORTUGUESE -> "PRONTO"
    AppLanguage.RUSSIAN -> "ГОТОВ"
    AppLanguage.VIETNAMESE -> "SẴN SÀNG"
}

private fun shizukuBadgeNeedPermText(lang: AppLanguage): String = when (lang) {
    AppLanguage.JAPANESE -> "要許可"
    AppLanguage.KOREAN -> "권한 필요"
    AppLanguage.ENGLISH -> "ALLOW"
    AppLanguage.SIMPLIFIED_CHINESE -> "待授权"
    AppLanguage.TRADITIONAL_CHINESE -> "待授權"
    AppLanguage.SPANISH -> "PERMISO"
    AppLanguage.FRENCH -> "AUTORISER"
    AppLanguage.PORTUGUESE -> "PERMITIR"
    AppLanguage.RUSSIAN -> "НУЖЕН ДОСТУП"
    AppLanguage.VIETNAMESE -> "CẦN QUYỀN"
}

private fun shizukuBadgeOfflineText(lang: AppLanguage): String = when (lang) {
    AppLanguage.JAPANESE -> "未起動"
    AppLanguage.KOREAN -> "미실행"
    AppLanguage.ENGLISH -> "OFFLINE"
    AppLanguage.SIMPLIFIED_CHINESE -> "未运行"
    AppLanguage.TRADITIONAL_CHINESE -> "未運作"
    AppLanguage.SPANISH -> "INACTIVO"
    AppLanguage.FRENCH -> "HORS LIGNE"
    AppLanguage.PORTUGUESE -> "OFFLINE"
    AppLanguage.RUSSIAN -> "НЕ ЗАПУЩЕН"
    AppLanguage.VIETNAMESE -> "NGOẠI TUYẾN"
}

private fun shizukuGrantBtnText(lang: AppLanguage): String = when (lang) {
    AppLanguage.JAPANESE -> "Shizuku 権限を許可"
    AppLanguage.KOREAN -> "Shizuku 권한 허용"
    AppLanguage.ENGLISH -> "Grant Shizuku Permission"
    AppLanguage.SIMPLIFIED_CHINESE -> "授予 Shizuku 权限"
    AppLanguage.TRADITIONAL_CHINESE -> "授予 Shizuku 權限"
    AppLanguage.SPANISH -> "Conceder permiso Shizuku"
    AppLanguage.FRENCH -> "Autoriser Shizuku"
    AppLanguage.PORTUGUESE -> "Conceder permissão Shizuku"
    AppLanguage.RUSSIAN -> "Разрешить доступ Shizuku"
    AppLanguage.VIETNAMESE -> "Cấp quyền Shizuku"
}

private fun shizukuOpenAppBtnText(lang: AppLanguage): String = when (lang) {
    AppLanguage.JAPANESE -> "Shizuku アプリを開く"
    AppLanguage.KOREAN -> "Shizuku 앱 열기"
    AppLanguage.ENGLISH -> "Open Shizuku App"
    AppLanguage.SIMPLIFIED_CHINESE -> "打开 Shizuku 应用"
    AppLanguage.TRADITIONAL_CHINESE -> "開啟 Shizuku 應用"
    AppLanguage.SPANISH -> "Abrir Shizuku"
    AppLanguage.FRENCH -> "Ouvrir Shizuku"
    AppLanguage.PORTUGUESE -> "Abrir Shizuku"
    AppLanguage.RUSSIAN -> "Открыть Shizuku"
    AppLanguage.VIETNAMESE -> "Mở ứng dụng Shizuku"
}

private fun shizukuInstallBtnText(lang: AppLanguage): String = when (lang) {
    AppLanguage.JAPANESE -> "Shizuku を入手"
    AppLanguage.KOREAN -> "Shizuku 설치"
    AppLanguage.ENGLISH -> "Get Shizuku"
    AppLanguage.SIMPLIFIED_CHINESE -> "获取 Shizuku"
    AppLanguage.TRADITIONAL_CHINESE -> "取得 Shizuku"
    AppLanguage.SPANISH -> "Obtener Shizuku"
    AppLanguage.FRENCH -> "Obtenir Shizuku"
    AppLanguage.PORTUGUESE -> "Obter Shizuku"
    AppLanguage.RUSSIAN -> "Установить Shizuku"
    AppLanguage.VIETNAMESE -> "Tải Shizuku"
}

private fun shizukuRecheckBtnText(lang: AppLanguage): String = when (lang) {
    AppLanguage.JAPANESE -> "再確認"
    AppLanguage.KOREAN -> "재확인"
    AppLanguage.ENGLISH -> "Recheck"
    AppLanguage.SIMPLIFIED_CHINESE -> "重新检测"
    AppLanguage.TRADITIONAL_CHINESE -> "重新偵測"
    AppLanguage.SPANISH -> "Revisar"
    AppLanguage.FRENCH -> "Vérifier"
    AppLanguage.PORTUGUESE -> "Verificar"
    AppLanguage.RUSSIAN -> "Проверить"
    AppLanguage.VIETNAMESE -> "Kiểm tra"
}

private fun shizukuStartBtnText(lang: AppLanguage): String = when (lang) {
    AppLanguage.JAPANESE -> "永続化を開始"
    AppLanguage.KOREAN -> "영구 유지 시작"
    AppLanguage.ENGLISH -> "Start Keep-Alive"
    AppLanguage.SIMPLIFIED_CHINESE -> "开启背屏永驻"
    AppLanguage.TRADITIONAL_CHINESE -> "開啟背屏永駐"
    AppLanguage.SPANISH -> "Iniciar persistencia"
    AppLanguage.FRENCH -> "Démarrer maintien"
    AppLanguage.PORTUGUESE -> "Iniciar persistência"
    AppLanguage.RUSSIAN -> "Запустить"
    AppLanguage.VIETNAMESE -> "Bắt đầu duy trì"
}

private fun shizukuStopBtnText(lang: AppLanguage): String = when (lang) {
    AppLanguage.JAPANESE -> "永続化を停止"
    AppLanguage.KOREAN -> "영구 유지 중지"
    AppLanguage.ENGLISH -> "Stop Keep-Alive"
    AppLanguage.SIMPLIFIED_CHINESE -> "停止背屏永驻"
    AppLanguage.TRADITIONAL_CHINESE -> "停止背屏永駐"
    AppLanguage.SPANISH -> "Detener"
    AppLanguage.FRENCH -> "Arrêter"
    AppLanguage.PORTUGUESE -> "Parar"
    AppLanguage.RUSSIAN -> "Остановить"
    AppLanguage.VIETNAMESE -> "Dừng duy trì"
}

private fun shizukuForceLaunchBtnText(lang: AppLanguage): String = when (lang) {
    AppLanguage.JAPANESE -> "強制背面起動"
    AppLanguage.KOREAN -> "강제 후면 실행"
    AppLanguage.ENGLISH -> "Force Launch"
    AppLanguage.SIMPLIFIED_CHINESE -> "强制投送背屏"
    AppLanguage.TRADITIONAL_CHINESE -> "強制投送背屏"
    AppLanguage.SPANISH -> "Forzar inicio"
    AppLanguage.FRENCH -> "Forcer lancement"
    AppLanguage.PORTUGUESE -> "Forçar início"
    AppLanguage.RUSSIAN -> "Запуск на заднем"
    AppLanguage.VIETNAMESE -> "Ép mở sau"
}

private fun shizukuAutoRecoverTitleText(lang: AppLanguage): String = when (lang) {
    AppLanguage.JAPANESE -> "OS AOD 割り込み時の自動復帰"
    AppLanguage.KOREAN -> "OS AOD 전환 시 자동 복귀"
    AppLanguage.ENGLISH -> "Auto-Recover from OS AOD Takeover"
    AppLanguage.SIMPLIFIED_CHINESE -> "系统 AOD 抢占时自动拉回"
    AppLanguage.TRADITIONAL_CHINESE -> "系統 AOD 搶佔時自動拉回"
    AppLanguage.SPANISH -> "Recuperación automática ante AOD"
    AppLanguage.FRENCH -> "Récupération auto face à l'AOD"
    AppLanguage.PORTUGUESE -> "Recuperação automática contra AOD"
    AppLanguage.RUSSIAN -> "Автовозврат после системного AOD"
    AppLanguage.VIETNAMESE -> "Tự khôi phục khi AOD chiếm màn hình"
}

private fun shizukuAutoRecoverSubText(lang: AppLanguage): String = when (lang) {
    AppLanguage.JAPANESE -> "HyperOS 標準の背面 AOD が前面を奪った瞬間に天気ダッシュボードを自動で復帰させます"
    AppLanguage.KOREAN -> "HyperOS 기본 후면 AOD가 화면을 덮으면 즉시 날씨 화면으로 복귀합니다"
    AppLanguage.ENGLISH -> "Restores the weather dashboard automatically if HyperOS SubScreenCenter/AOD takes focus"
    AppLanguage.SIMPLIFIED_CHINESE -> "检测到澎湃 OS 妙享背屏/AOD 抢占前台时自动重新置顶本应用"
    AppLanguage.TRADITIONAL_CHINESE -> "偵測到澎湃 OS 妙享背屏/AOD 搶佔前景時自動重新置頂本應用"
    AppLanguage.SPANISH -> "Restaura automáticamente el panel si HyperOS AOD toma el control"
    AppLanguage.FRENCH -> "Restaure automatiquement la météo si l'AOD HyperOS reprend le dessus"
    AppLanguage.PORTUGUESE -> "Restaura o painel automaticamente se o AOD do HyperOS assumir o foco"
    AppLanguage.RUSSIAN -> "Автоматически возвращает панель погоды, если HyperOS AOD перехватил фокус"
    AppLanguage.VIETNAMESE -> "Tự khôi phục bảng thời tiết nếu HyperOS AOD chiếm quyền hiển thị"
}

private fun shizukuProximityTitleText(lang: AppLanguage): String = when (lang) {
    AppLanguage.JAPANESE -> "近接センサー自動休止（ポケット保護）"
    AppLanguage.KOREAN -> "근접 센서 자동 일시중지"
    AppLanguage.ENGLISH -> "Proximity Sensor Auto-Pause"
    AppLanguage.SIMPLIFIED_CHINESE -> "接近传感器遮挡自动休眠"
    AppLanguage.TRADITIONAL_CHINESE -> "接近感應器遮擋自動休眠"
    AppLanguage.SPANISH -> "Pausa automática por proximidad"
    AppLanguage.FRENCH -> "Pause auto par capteur de proximité"
    AppLanguage.PORTUGUESE -> "Pausa automática por proximidade"
    AppLanguage.RUSSIAN -> "Автопауза по датчику приближения"
    AppLanguage.VIETNAMESE -> "Tạm dừng theo cảm biến tiệm cận"
}

private fun shizukuProximitySubText(lang: AppLanguage): String = when (lang) {
    AppLanguage.JAPANESE -> "ポケット収納・伏せ置き中はキープアライブを一時停止して電池消費と OLED 焼き付きを防ぎます"
    AppLanguage.KOREAN -> "주머니나 엎어둔 상태에서는 유지를 일시 중지해 배터리와 OLED를 보호합니다"
    AppLanguage.ENGLISH -> "Pauses keep-alive while face-down or in a pocket to protect battery and OLED, resuming automatically"
    AppLanguage.SIMPLIFIED_CHINESE -> "放入兜里或遮挡时暂停保活并自然息屏，拿出后自动唤醒恢复"
    AppLanguage.TRADITIONAL_CHINESE -> "放入口袋或遮擋時暫停保活並自然息屏，取出後自動喚醒恢復"
    AppLanguage.SPANISH -> "Pausa la persistencia en el bolsillo para ahorrar batería y proteger el OLED"
    AppLanguage.FRENCH -> "Met en pause en poche pour préserver la batterie et l'écran OLED"
    AppLanguage.PORTUGUESE -> "Pausa no bolso ou virado para baixo para proteger bateria e OLED"
    AppLanguage.RUSSIAN -> "Приостанавливает удержание в кармане для защиты батареи и OLED"
    AppLanguage.VIETNAMESE -> "Tạm dừng khi để trong túi hoặc úp máy để tiết kiệm pin và bảo vệ OLED"
}

private fun shizukuIntervalLabelText(lang: AppLanguage): String = when (lang) {
    AppLanguage.JAPANESE -> "維持パルス間隔"
    AppLanguage.KOREAN -> "유지 펄스 간격"
    AppLanguage.ENGLISH -> "Keep-Alive Interval"
    AppLanguage.SIMPLIFIED_CHINESE -> "保活刷新间隔"
    AppLanguage.TRADITIONAL_CHINESE -> "保活刷新間隔"
    AppLanguage.SPANISH -> "Intervalo de pulso"
    AppLanguage.FRENCH -> "Intervalle maintien"
    AppLanguage.PORTUGUESE -> "Intervalo de pulso"
    AppLanguage.RUSSIAN -> "Интервал импульса"
    AppLanguage.VIETNAMESE -> "Chu kỳ duy trì"
}

private fun rearTitleText(lang: AppLanguage): String = when (lang) {
    AppLanguage.JAPANESE -> "背面ディスプレイ"
    AppLanguage.KOREAN -> "후면 디스플레이"
    AppLanguage.ENGLISH -> "Rear Display"
    AppLanguage.SIMPLIFIED_CHINESE -> "背面副屏"
    AppLanguage.TRADITIONAL_CHINESE -> "背面副螢幕"
    AppLanguage.SPANISH -> "Pantalla trasera"
    AppLanguage.FRENCH -> "Écran arrière"
    AppLanguage.PORTUGUESE -> "Tela traseira"
    AppLanguage.RUSSIAN -> "Задний экран"
    AppLanguage.VIETNAMESE -> "Màn hình phụ sau"
}

private fun rearRefreshText(lang: AppLanguage): String = when (lang) {
    AppLanguage.JAPANESE -> "ディスプレイを再検出"
    AppLanguage.KOREAN -> "디스플레이 다시 검색"
    AppLanguage.ENGLISH -> "Rescan displays"
    AppLanguage.SIMPLIFIED_CHINESE -> "重新检测副屏"
    AppLanguage.TRADITIONAL_CHINESE -> "重新偵測副螢幕"
    AppLanguage.SPANISH -> "Volver a detectar"
    AppLanguage.FRENCH -> "Rechercher les écrans"
    AppLanguage.PORTUGUESE -> "Redetectar telas"
    AppLanguage.RUSSIAN -> "Обновить экраны"
    AppLanguage.VIETNAMESE -> "Quét lại màn hình"
}

private fun rearSimulatorTitleText(lang: AppLanguage): String = when (lang) {
    AppLanguage.JAPANESE -> "Xiaomi 18 Pro Max ライブシミュレーター"
    AppLanguage.KOREAN -> "Xiaomi 18 Pro Max 라이브 시뮬레이터"
    AppLanguage.ENGLISH -> "Xiaomi 18 Pro Max Live Simulator"
    AppLanguage.SIMPLIFIED_CHINESE -> "Xiaomi 18 Pro Max 妙享背屏实时预览"
    AppLanguage.TRADITIONAL_CHINESE -> "Xiaomi 18 Pro Max 妙享背屏即時預覽"
    AppLanguage.SPANISH -> "Simulador en vivo Xiaomi 18 Pro Max"
    AppLanguage.FRENCH -> "Simulateur Xiaomi 18 Pro Max"
    AppLanguage.PORTUGUESE -> "Simulador Xiaomi 18 Pro Max"
    AppLanguage.RUSSIAN -> "Симулятор Xiaomi 18 Pro Max"
    AppLanguage.VIETNAMESE -> "Mô phỏng Xiaomi 18 Pro Max"
}

private fun rearSimulatorSubtitleText(lang: AppLanguage): String = when (lang) {
    AppLanguage.JAPANESE -> "912×596 AMOLED • 左右にスワイプして4ページ操作可能"
    AppLanguage.KOREAN -> "912×596 AMOLED • 좌우 스와이프로 4페이지 조작"
    AppLanguage.ENGLISH -> "912×596 AMOLED • Swipe horizontally across 4 live pages"
    AppLanguage.SIMPLIFIED_CHINESE -> "912×596 AMOLED • 左右滑动体验 4 页实时卡片"
    AppLanguage.TRADITIONAL_CHINESE -> "912×596 AMOLED • 左右滑動體驗 4 頁即時卡片"
    AppLanguage.SPANISH -> "912×596 AMOLED • Desliza entre 4 páginas en vivo"
    AppLanguage.FRENCH -> "912×596 AMOLED • Balayez sur 4 pages en direct"
    AppLanguage.PORTUGUESE -> "912×596 AMOLED • Deslize por 4 páginas ao vivo"
    AppLanguage.RUSSIAN -> "912×596 AMOLED • Листайте 4 живые страницы"
    AppLanguage.VIETNAMESE -> "912×596 AMOLED • Vuốt ngang qua 4 trang trực tiếp"
}

private fun rearLensChipText(lang: AppLanguage): String = when (lang) {
    AppLanguage.JAPANESE -> "レンズ表示"
    AppLanguage.KOREAN -> "렌즈 표시"
    AppLanguage.ENGLISH -> "Lenses"
    AppLanguage.SIMPLIFIED_CHINESE -> "镜头遮挡"
    AppLanguage.TRADITIONAL_CHINESE -> "鏡頭遮擋"
    AppLanguage.SPANISH -> "Lentes"
    AppLanguage.FRENCH -> "Objectifs"
    AppLanguage.PORTUGUESE -> "Lentes"
    AppLanguage.RUSSIAN -> "Камеры"
    AppLanguage.VIETNAMESE -> "Ống kính"
}

private fun rearHardwareHeaderText(lang: AppLanguage): String = when (lang) {
    AppLanguage.JAPANESE -> "背面ディスプレイ検出＆投影"
    AppLanguage.KOREAN -> "후면 디스플레이 감지 및 출력"
    AppLanguage.ENGLISH -> "Rear Display Detection & Output"
    AppLanguage.SIMPLIFIED_CHINESE -> "副屏硬件检测与投屏"
    AppLanguage.TRADITIONAL_CHINESE -> "副螢幕硬體偵測與投影"
    AppLanguage.SPANISH -> "Detección y salida trasera"
    AppLanguage.FRENCH -> "Détection et affichage arrière"
    AppLanguage.PORTUGUESE -> "Detecção e saída traseira"
    AppLanguage.RUSSIAN -> "Обнаружение и вывод на экран"
    AppLanguage.VIETNAMESE -> "Phát hiện & Hiển thị màn hình sau"
}

private fun rearNoDisplayFoundTitleText(lang: AppLanguage): String = when (lang) {
    AppLanguage.JAPANESE -> "現在アクティブな背面／サブ画面は未検出です"
    AppLanguage.KOREAN -> "활성화된 후면/보조 화면이 감지되지 않았습니다"
    AppLanguage.ENGLISH -> "No active rear or secondary display detected"
    AppLanguage.SIMPLIFIED_CHINESE -> "暂未检测到处于活动状态的背屏/副屏"
    AppLanguage.TRADITIONAL_CHINESE -> "暫未偵測到使用中的背屏/副螢幕"
    AppLanguage.SPANISH -> "No se detectó pantalla trasera activa"
    AppLanguage.FRENCH -> "Aucun écran arrière actif détecté"
    AppLanguage.PORTUGUESE -> "Nenhuma tela traseira ativa detectada"
    AppLanguage.RUSSIAN -> "Активный задний экран не обнаружен"
    AppLanguage.VIETNAMESE -> "Chưa phát hiện màn hình phụ đang bật"
}

private fun rearNoDisplayFoundSubText(lang: AppLanguage): String = when (lang) {
    AppLanguage.JAPANESE -> "Xiaomi 18 Pro Max / 17 Pro・折りたたみ端末で背面画面を有効化するか、下のプレビューで確認できます。"
    AppLanguage.KOREAN -> "Xiaomi 18 Pro Max / 17 Pro 또는 폴더블 기기에서 후면 화면을 켜거나 아래 미리보기로 확인하세요."
    AppLanguage.ENGLISH -> "Enable the rear/cover screen on Xiaomi 18 Pro Max, 17 Pro, or foldables, or try the full-screen preview below."
    AppLanguage.SIMPLIFIED_CHINESE -> "在 Xiaomi 18 Pro Max / 17 Pro 或折叠屏上开启背屏后会自动出现，也可点击下方全屏预览体验。"
    AppLanguage.TRADITIONAL_CHINESE -> "在 Xiaomi 18 Pro Max / 17 Pro 或摺疊機開啟背屏後會自動出現，亦可點擊下方全螢幕預覽。"
    AppLanguage.SPANISH -> "Activa la pantalla trasera en Xiaomi 18 Pro Max / 17 Pro o plegables, o usa la vista previa abajo."
    AppLanguage.FRENCH -> "Activez l'écran arrière sur Xiaomi 18 Pro Max / 17 Pro ou pliables, ou lancez l'aperçu ci-dessous."
    AppLanguage.PORTUGUESE -> "Ative a tela traseira no Xiaomi 18 Pro Max / 17 Pro ou dobráveis, ou use a prévia abaixo."
    AppLanguage.RUSSIAN -> "Включите задний экран на Xiaomi 18 Pro Max / 17 Pro или складных устройствах, либо откройте предпросмотр."
    AppLanguage.VIETNAMESE -> "Bật màn hình sau trên Xiaomi 18 Pro Max / 17 Pro hoặc máy gập, hoặc thử xem trước toàn màn hình bên dưới."
}

private fun rearLaunchActivityBtnText(lang: AppLanguage): String = when (lang) {
    AppLanguage.JAPANESE -> "背面画面で起動"
    AppLanguage.KOREAN -> "후면 화면에서 실행"
    AppLanguage.ENGLISH -> "Open on Rear"
    AppLanguage.SIMPLIFIED_CHINESE -> "在背屏启动"
    AppLanguage.TRADITIONAL_CHINESE -> "在背屏啟動"
    AppLanguage.SPANISH -> "Abrir atrás"
    AppLanguage.FRENCH -> "Ouvrir arrière"
    AppLanguage.PORTUGUESE -> "Abrir atrás"
    AppLanguage.RUSSIAN -> "Открыть сзади"
    AppLanguage.VIETNAMESE -> "Mở màn hình sau"
}

private fun rearDualProjectBtnText(lang: AppLanguage): String = when (lang) {
    AppLanguage.JAPANESE -> "デュアル投影"
    AppLanguage.KOREAN -> "듀얼 투사"
    AppLanguage.ENGLISH -> "Dual Present"
    AppLanguage.SIMPLIFIED_CHINESE -> "双屏同显"
    AppLanguage.TRADITIONAL_CHINESE -> "雙螢幕同顯"
    AppLanguage.SPANISH -> "Proyección dual"
    AppLanguage.FRENCH -> "Double écran"
    AppLanguage.PORTUGUESE -> "Projeção dupla"
    AppLanguage.RUSSIAN -> "Двойной вывод"
    AppLanguage.VIETNAMESE -> "Chiếu song song"
}

private fun rearStopProjectionBtnText(lang: AppLanguage): String = when (lang) {
    AppLanguage.JAPANESE -> "投影を停止"
    AppLanguage.KOREAN -> "투사 중지"
    AppLanguage.ENGLISH -> "Stop Output"
    AppLanguage.SIMPLIFIED_CHINESE -> "停止投屏"
    AppLanguage.TRADITIONAL_CHINESE -> "停止投影"
    AppLanguage.SPANISH -> "Detener salida"
    AppLanguage.FRENCH -> "Arrêter l'écran"
    AppLanguage.PORTUGUESE -> "Parar saída"
    AppLanguage.RUSSIAN -> "Остановить"
    AppLanguage.VIETNAMESE -> "Dừng chiếu"
}

private fun rearWindowAreaTransferBtnText(lang: AppLanguage): String = when (lang) {
    AppLanguage.JAPANESE -> "公式リアモード転送"
    AppLanguage.KOREAN -> "공식 후면 모드 전송"
    AppLanguage.ENGLISH -> "Rear Mode Transfer"
    AppLanguage.SIMPLIFIED_CHINESE -> "官方后屏模式切换"
    AppLanguage.TRADITIONAL_CHINESE -> "官方後屏模式切換"
    AppLanguage.SPANISH -> "Transferir atrás"
    AppLanguage.FRENCH -> "Mode écran arrière"
    AppLanguage.PORTUGUESE -> "Modo tela traseira"
    AppLanguage.RUSSIAN -> "Перенос на задний"
    AppLanguage.VIETNAMESE -> "Chuyển màn sau"
}

private fun rearWindowAreaPresentBtnText(lang: AppLanguage): String = when (lang) {
    AppLanguage.JAPANESE -> "公式デュアル表示"
    AppLanguage.KOREAN -> "공식 듀얼 표시"
    AppLanguage.ENGLISH -> "Dual Display API"
    AppLanguage.SIMPLIFIED_CHINESE -> "官方双屏显示"
    AppLanguage.TRADITIONAL_CHINESE -> "官方雙螢幕顯示"
    AppLanguage.SPANISH -> "Pantalla dual API"
    AppLanguage.FRENCH -> "API Double écran"
    AppLanguage.PORTUGUESE -> "API Tela dupla"
    AppLanguage.RUSSIAN -> "Двойной экран API"
    AppLanguage.VIETNAMESE -> "API Màn hình kép"
}

private fun rearFullScreenPreviewBtnText(lang: AppLanguage): String = when (lang) {
    AppLanguage.JAPANESE -> "フルスクリーン背面モードを起動 (デスク時計にも最適)"
    AppLanguage.KOREAN -> "전체 화면 후면 모드 실행 (데스크 시계 겸용)"
    AppLanguage.ENGLISH -> "Launch Full-Screen Rear Mode (Also Great as Desk Clock)"
    AppLanguage.SIMPLIFIED_CHINESE -> "全屏启动背屏模式（也可作桌面天气时钟）"
    AppLanguage.TRADITIONAL_CHINESE -> "全螢幕啟動背屏模式（也可作桌面天氣時鐘）"
    AppLanguage.SPANISH -> "Abrir modo trasero a pantalla completa"
    AppLanguage.FRENCH -> "Lancer le mode arrière plein écran"
    AppLanguage.PORTUGUESE -> "Abrir modo traseiro em tela cheia"
    AppLanguage.RUSSIAN -> "Запустить полноэкранный режим"
    AppLanguage.VIETNAMESE -> "Mở chế độ màn hình sau toàn màn hình"
}

private fun rearAppearanceHeaderText(lang: AppLanguage): String = when (lang) {
    AppLanguage.JAPANESE -> "レイアウト＆表示スタイル"
    AppLanguage.KOREAN -> "레이아웃 및 표시 스타일"
    AppLanguage.ENGLISH -> "Layout & Display Style"
    AppLanguage.SIMPLIFIED_CHINESE -> "布局与显示风格"
    AppLanguage.TRADITIONAL_CHINESE -> "版面與顯示風格"
    AppLanguage.SPANISH -> "Diseño y estilo"
    AppLanguage.FRENCH -> "Mise en page et style"
    AppLanguage.PORTUGUESE -> "Layout e estilo"
    AppLanguage.RUSSIAN -> "Макет и стиль"
    AppLanguage.VIETNAMESE -> "Bố cục & Phong cách"
}

private fun rearStyleTitleText(lang: AppLanguage): String = when (lang) {
    AppLanguage.JAPANESE -> "背景テーマ"
    AppLanguage.KOREAN -> "배경 테마"
    AppLanguage.ENGLISH -> "Background Style"
    AppLanguage.SIMPLIFIED_CHINESE -> "背景风格"
    AppLanguage.TRADITIONAL_CHINESE -> "背景風格"
    AppLanguage.SPANISH -> "Estilo de fondo"
    AppLanguage.FRENCH -> "Style d'arrière-plan"
    AppLanguage.PORTUGUESE -> "Estilo de fundo"
    AppLanguage.RUSSIAN -> "Стиль фона"
    AppLanguage.VIETNAMESE -> "Kiểu nền"
}

private fun rearCameraAvoidanceTitleText(lang: AppLanguage): String = when (lang) {
    AppLanguage.JAPANESE -> "背面カメラ島カットアウト回避"
    AppLanguage.KOREAN -> "후면 카메라 아일랜드 컷아웃 회피"
    AppLanguage.ENGLISH -> "Camera Island Cutout Avoidance"
    AppLanguage.SIMPLIFIED_CHINESE -> "背面镜头岛挖孔避让"
    AppLanguage.TRADITIONAL_CHINESE -> "背面鏡頭島挖孔避讓"
    AppLanguage.SPANISH -> "Evitar módulo de cámaras"
    AppLanguage.FRENCH -> "Évitement du module photo"
    AppLanguage.PORTUGUESE -> "Evitar ilha de câmeras"
    AppLanguage.RUSSIAN -> "Обход блока камер"
    AppLanguage.VIETNAMESE -> "Tránh cụm camera sau"
}

private fun rearStartPageTitleText(lang: AppLanguage): String = when (lang) {
    AppLanguage.JAPANESE -> "初期表示ページ"
    AppLanguage.KOREAN -> "기본 시작 페이지"
    AppLanguage.ENGLISH -> "Default Start Page"
    AppLanguage.SIMPLIFIED_CHINESE -> "默认启动页面"
    AppLanguage.TRADITIONAL_CHINESE -> "預設啟動頁面"
    AppLanguage.SPANISH -> "Página inicial"
    AppLanguage.FRENCH -> "Page de démarrage"
    AppLanguage.PORTUGUESE -> "Página inicial"
    AppLanguage.RUSSIAN -> "Стартовая страница"
    AppLanguage.VIETNAMESE -> "Trang bắt đầu"
}

private fun rearFrostedTitleText(lang: AppLanguage): String = when (lang) {
    AppLanguage.JAPANESE -> "フロスト背景ぼかし"
    AppLanguage.KOREAN -> "프로스트 배경 블러"
    AppLanguage.ENGLISH -> "Frosted Glass Blur"
    AppLanguage.SIMPLIFIED_CHINESE -> "毛玻璃背景模糊"
    AppLanguage.TRADITIONAL_CHINESE -> "毛玻璃背景模糊"
    AppLanguage.SPANISH -> "Desenfoque de vidrio esmerilado"
    AppLanguage.FRENCH -> "Flou verre dépoli"
    AppLanguage.PORTUGUESE -> "Desfoque de vidro fosco"
    AppLanguage.RUSSIAN -> "Размытие матового стекла"
    AppLanguage.VIETNAMESE -> "Làm mờ kính mờ"
}

private fun rearFrostedSubtitleText(lang: AppLanguage): String = when (lang) {
    AppLanguage.JAPANESE -> "背後の空・雲をカード越しにリアルタイム光学ぼかしします（アプリ全体のフロスト設定と連動）"
    AppLanguage.KOREAN -> "카드 뒤의 하늘과 구름을 실시간으로 부드럽게 블러 처리합니다"
    AppLanguage.ENGLISH -> "Applies real-time optical frosted blur to rear cards & pills (synced with app frosted setting)"
    AppLanguage.SIMPLIFIED_CHINESE -> "实时对背屏卡片与胶囊后的天空和云层应用光学毛玻璃模糊（与应用外观设置同步）"
    AppLanguage.TRADITIONAL_CHINESE -> "即時對背屏卡片與膠囊後的天空與雲層套用光學毛玻璃模糊（與外觀設定同步）"
    AppLanguage.SPANISH -> "Aplica desenfoque óptico en tiempo real a las tarjetas y píldoras traseras"
    AppLanguage.FRENCH -> "Applique un flou optique en temps réel aux cartes et pilules de l'écran arrière"
    AppLanguage.PORTUGUESE -> "Aplica desfoque óptico em tempo real aos cartões da tela traseira"
    AppLanguage.RUSSIAN -> "Применяет оптическое размытие в реальном времени к карточкам на заднем экране"
    AppLanguage.VIETNAMESE -> "Áp dụng hiệu ứng làm mờ quang học thời gian thực cho các thẻ trên màn hình sau"
}

private fun rearAutoCompactTitleText(lang: AppLanguage): String = when (lang) {
    AppLanguage.JAPANESE -> "背面・カバー画面起動時の自動最適化"
    AppLanguage.KOREAN -> "후면·커버 화면 실행 시 자동 최적화"
    AppLanguage.ENGLISH -> "Auto-Compact UI on Rear / Cover Screen"
    AppLanguage.SIMPLIFIED_CHINESE -> "背屏/外屏启动时自动切换紧凑界面"
    AppLanguage.TRADITIONAL_CHINESE -> "背屏/外螢幕啟動時自動切換精簡介面"
    AppLanguage.SPANISH -> "Interfaz compacta automática en pantalla trasera"
    AppLanguage.FRENCH -> "Interface compacte auto sur écran arrière"
    AppLanguage.PORTUGUESE -> "Interface compacta automática na tela traseira"
    AppLanguage.RUSSIAN -> "Авто-компактный режим на заднем экране"
    AppLanguage.VIETNAMESE -> "Tự động thu gọn trên màn hình sau"
}

private fun rearAutoCompactSubtitleText(lang: AppLanguage): String = when (lang) {
    AppLanguage.JAPANESE -> "Xiaomi 妙享背屏や MIX Flip・Z Flip カバー画面で本アプリを開くと自動的に専用4ページUIに切り替えます"
    AppLanguage.KOREAN -> "Xiaomi 후면 화면이나 MIX Flip·Z Flip 커버 화면에서 앱을 열면 자동으로 전용 4페이지 UI로 전환합니다"
    AppLanguage.ENGLISH -> "Automatically switches to the 4-page rear weather UI whenever opened on a rear or cover display"
    AppLanguage.SIMPLIFIED_CHINESE -> "在小米妙享背屏、MIX Flip 或 Z Flip 外屏打开本应用时自动切换至 4 页专属卡片"
    AppLanguage.TRADITIONAL_CHINESE -> "在小米妙享背屏、MIX Flip 或 Z Flip 外螢幕開啟本應用時自動切換至 4 頁專屬卡片"
    AppLanguage.SPANISH -> "Cambia automáticamente a la interfaz de 4 páginas al abrirse en una pantalla trasera o cubierta"
    AppLanguage.FRENCH -> "Bascule automatiquement vers l'interface 4 pages lorsqu'elle est ouverte sur un écran arrière"
    AppLanguage.PORTUGUESE -> "Alterna automaticamente para a interface de 4 páginas ao abrir na tela traseira ou externa"
    AppLanguage.RUSSIAN -> "Автоматически открывает 4-страничный интерфейс при запуске на заднем или внешнем экране"
    AppLanguage.VIETNAMESE -> "Tự động chuyển sang giao diện 4 trang chuyên dụng khi mở trên màn hình sau hoặc màn hình ngoài"
}

private fun rearBurnInTitleText(lang: AppLanguage): String = when (lang) {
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

private fun rearBurnInSubtitleText(lang: AppLanguage): String = when (lang) {
    AppLanguage.JAPANESE -> "45秒ごとに表示位置を ±2dp ゆっくり移動させ背面 AMOLED を保護します"
    AppLanguage.KOREAN -> "45초마다 표시 위치를 ±2dp 천천히 이동해 후면 AMOLED를 보호합니다"
    AppLanguage.ENGLISH -> "Gently shifts content by ±2dp every 45s to protect the rear AMOLED panel"
    AppLanguage.SIMPLIFIED_CHINESE -> "每 45 秒微移 ±2dp，有效保护背面 AMOLED 屏幕"
    AppLanguage.TRADITIONAL_CHINESE -> "每 45 秒微移 ±2dp，有效保護背面 AMOLED 螢幕"
    AppLanguage.SPANISH -> "Desplaza suavemente ±2dp cada 45s para proteger el panel AMOLED"
    AppLanguage.FRENCH -> "Décale doucement de ±2dp toutes les 45s pour protéger l'AMOLED"
    AppLanguage.PORTUGUESE -> "Desloca suavemente ±2dp a cada 45s para proteger o painel AMOLED"
    AppLanguage.RUSSIAN -> "Плавно сдвигает элементы на ±2dp каждые 45с для защиты AMOLED"
    AppLanguage.VIETNAMESE -> "Nhẹ nhàng dịch ±2dp mỗi 45 giây để bảo vệ tấm nền AMOLED"
}

private fun rearKeepOnTitleText(lang: AppLanguage): String = when (lang) {
    AppLanguage.JAPANESE -> "背面画面の常時点灯"
    AppLanguage.KOREAN -> "후면 화면 항상 켜기"
    AppLanguage.ENGLISH -> "Keep Rear Screen Awake"
    AppLanguage.SIMPLIFIED_CHINESE -> "背屏保持常亮"
    AppLanguage.TRADITIONAL_CHINESE -> "背屏保持恆亮"
    AppLanguage.SPANISH -> "Mantener pantalla trasera encendida"
    AppLanguage.FRENCH -> "Garder l'écran arrière allumé"
    AppLanguage.PORTUGUESE -> "Manter tela traseira acesa"
    AppLanguage.RUSSIAN -> "Не выключать задний экран"
    AppLanguage.VIETNAMESE -> "Giữ màn hình sau luôn sáng"
}

private fun rearKeepOnSubtitleText(lang: AppLanguage): String = when (lang) {
    AppLanguage.JAPANESE -> "背面ディスプレイ専用画面を開いている間スリープを防止します（バッテリー消費に注意）"
    AppLanguage.KOREAN -> "후면 디스플레이 전용 화면이 열려 있는 동안 절전을 방지합니다"
    AppLanguage.ENGLISH -> "Prevents screen timeout while the rear display dashboard is active"
    AppLanguage.SIMPLIFIED_CHINESE -> "打开背屏天气界面期间防止自动息屏（注意电量消耗）"
    AppLanguage.TRADITIONAL_CHINESE -> "開啟背屏天氣介面期間防止自動休眠（注意電量消耗）"
    AppLanguage.SPANISH -> "Evita que se apague la pantalla mientras el panel trasero está activo"
    AppLanguage.FRENCH -> "Empêche la mise en veille tant que le panneau arrière est actif"
    AppLanguage.PORTUGUESE -> "Impede o bloqueio de tela enquanto o painel traseiro estiver ativo"
    AppLanguage.RUSSIAN -> "Предотвращает выключение экрана при активной задней панели"
    AppLanguage.VIETNAMESE -> "Ngăn tắt màn hình khi bảng thời tiết phụ đang hiển thị"
}

private fun rearCompatibilityTitleText(lang: AppLanguage): String = when (lang) {
    AppLanguage.JAPANESE -> "Xiaomi HyperOS・折りたたみ端末での使いかた"
    AppLanguage.KOREAN -> "Xiaomi HyperOS 및 폴더블 기기 안내"
    AppLanguage.ENGLISH -> "Xiaomi HyperOS & Foldable Compatibility"
    AppLanguage.SIMPLIFIED_CHINESE -> "Xiaomi 澎湃 OS 与折叠屏使用说明"
    AppLanguage.TRADITIONAL_CHINESE -> "Xiaomi 澎湃 OS 與摺疊機使用說明"
    AppLanguage.SPANISH -> "Compatibilidad con Xiaomi HyperOS y plegables"
    AppLanguage.FRENCH -> "Compatibilité Xiaomi HyperOS et pliables"
    AppLanguage.PORTUGUESE -> "Compatibilidade Xiaomi HyperOS e dobráveis"
    AppLanguage.RUSSIAN -> "Совместимость с Xiaomi HyperOS и складными"
    AppLanguage.VIETNAMESE -> "Tương thích Xiaomi HyperOS & máy gập"
}

private fun rearCompatibilityBodyText(lang: AppLanguage): String = when (lang) {
    AppLanguage.JAPANESE -> "• HyperOS 背面ポリシー (miui.rear.policy=1) 宣言済み。クイック設定タイル「背面天気」からもワンタップ起動可能です。\n• Galaxy Z Flip のカバー画面 (Flex Window) 用ウィジェット宣言および Jetpack WindowAreaController にも対応しています。\n• なお Xiaomi HyperOS の OS 仕様により、端末ロック中の背面表示はシステムホワイトリストに制限される場合があります（ロック解除状態・ピン留め・クイック設定タイル経由で最適に動作します）。"
    AppLanguage.KOREAN -> "• HyperOS 후면 정책(miui.rear.policy=1)이 선언되어 있으며 빠른 설정 타일에서도 원탭 실행할 수 있습니다.\n• Galaxy Z Flip 커버 화면 위젯 및 Jetpack WindowAreaController 공식 API도 지원합니다.\n• HyperOS OS 정책상 잠금 화면 중 후면 표시는 시스템 화이트리스트에 따라 제한될 수 있습니다."
    AppLanguage.ENGLISH -> "• Declares Xiaomi HyperOS rear policy (miui.rear.policy=1) and includes a Quick Settings tile for one-tap rear launch.\n• Also supports Android Jetpack WindowAreaController and Samsung Galaxy Z Flip Flex Window cover widgets.\n• Note: HyperOS restricts third-party apps on the rear screen while the device is locked (Keyguard whitelist); works best when unlocked, pinned, or triggered from Quick Settings."
    AppLanguage.SIMPLIFIED_CHINESE -> "• 已声明小米澎湃 OS 背屏策略 (miui.rear.policy=1)，并支持通知栏快捷开关一键投送至背屏。\n• 同时兼容 Android 官方 Jetpack WindowAreaController 与 Galaxy Z Flip 外屏小组件。\n• 注：受澎湃 OS 锁屏系统白名单限制，锁屏状态下的第三方背屏常驻可能受限；解锁状态下、背屏固定或快捷开关调用均可完整运行。"
    AppLanguage.TRADITIONAL_CHINESE -> "• 已宣告小米澎湃 OS 背屏策略 (miui.rear.policy=1)，並支援快速設定圖塊一鍵投送至背屏。\n• 同時支援 Android 官方 Jetpack WindowAreaController 與 Galaxy Z Flip 外螢幕小工具。\n• 註：受澎湃 OS 鎖屏系統白名單限制，鎖定狀態下可能受限；解鎖狀態或快速設定呼叫均可正常運行。"
    AppLanguage.SPANISH -> "• Declara la política trasera de Xiaomi HyperOS (miui.rear.policy=1) e incluye un ajuste rápido.\n• Compatible con Jetpack WindowAreaController y widgets de cubierta Galaxy Z Flip.\n• Nota: HyperOS puede limitar apps de terceros en la pantalla trasera mientras el teléfono está bloqueado."
    AppLanguage.FRENCH -> "• Déclare la politique arrière Xiaomi HyperOS (miui.rear.policy=1) et inclut une tuile Paramètres rapides.\n• Compatible avec Jetpack WindowAreaController et les widgets Flex Window Galaxy Z Flip.\n• Note : HyperOS peut restreindre les apps tierces sur l'écran arrière lorsque l'appareil est verrouillé."
    AppLanguage.PORTUGUESE -> "• Declara a política traseira Xiaomi HyperOS (miui.rear.policy=1) e inclui bloco nas Configurações Rápidas.\n• Compatível com Jetpack WindowAreaController e widgets da tela externa Galaxy Z Flip.\n• Nota: O HyperOS pode restringir apps de terceiros na tela traseira enquanto o aparelho estiver bloqueado."
    AppLanguage.RUSSIAN -> "• Объявлена политика заднего экрана Xiaomi HyperOS (miui.rear.policy=1) и добавлена плитка быстрых настроек.\n• Также поддерживаются Jetpack WindowAreaController и виджеты внешнего экрана Galaxy Z Flip.\n• Примечание: HyperOS может ограничивать сторонние приложения на заднем экране при заблокированном телефоне."
    AppLanguage.VIETNAMESE -> "• Đã khai báo chính sách màn hình sau Xiaomi HyperOS (miui.rear.policy=1) và hỗ trợ ô Cài đặt nhanh.\n• Tương thích Jetpack WindowAreaController và widget màn hình phụ Galaxy Z Flip.\n• Lưu ý: HyperOS có thể giới hạn ứng dụng bên thứ ba trên màn hình sau khi máy đang khóa."
}
