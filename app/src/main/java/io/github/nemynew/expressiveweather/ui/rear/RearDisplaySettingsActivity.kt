package io.github.nemynew.expressiveweather.ui.rear

import android.app.Presentation
import android.content.Context
import android.content.Intent
import android.hardware.display.DisplayManager
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.window.area.WindowAreaInfo
import androidx.window.area.WindowAreaSession
import androidx.window.area.WindowAreaSessionPresenter
import androidx.window.core.ExperimentalWindowApi
import kotlinx.coroutines.launch
import io.github.nemynew.expressiveweather.data.AppLanguage
import io.github.nemynew.expressiveweather.data.LocalAppLanguage
import io.github.nemynew.expressiveweather.data.LocalAppStrings
import io.github.nemynew.expressiveweather.data.RearDisplayPreferences
import io.github.nemynew.expressiveweather.data.WeatherData
import io.github.nemynew.expressiveweather.data.WeatherRepository
import io.github.nemynew.expressiveweather.data.local.WeatherDatabase
import io.github.nemynew.expressiveweather.theme.ExpressiveWeatherTheme
import io.github.nemynew.expressiveweather.theme.ThemeMode
import io.github.nemynew.expressiveweather.theme.ThemePreset
import io.github.nemynew.expressiveweather.ui.screens.SettingsDataHolder
import io.github.nemynew.expressiveweather.util.LocaleUtils

/**
 * 背面ディスプレイ設定・Xiaomi 18 Pro Max ライブシミュレーター・投影コントロール専用の独立 Activity。
 * Android 標準の画面遷移アニメーションと予測型戻るジェスチャーに対応。
 */
@OptIn(ExperimentalWindowApi::class)
class RearDisplaySettingsActivity : ComponentActivity() {

    private var activePresentation: Presentation? = null
    private var activeWindowAreaSession: WindowAreaSession? = null
    private var activeWindowAreaPresenter: WindowAreaSessionPresenter? = null

    private val isPresentationActiveState = mutableStateOf(false)
    private val isWindowAreaActiveState = mutableStateOf(false)
    private val secondaryDisplaysState = mutableStateOf<List<SecondaryDisplayInfo>>(emptyList())
    private val hyperOsEnvState = mutableStateOf(HyperOsEnvironmentInfo())
    private val statusBannerState = mutableStateOf<String?>(null)
    private val shizukuFeedbackState = mutableStateOf<String?>(null)
    private val isLaunchingShizukuState = mutableStateOf(false)

    private var displayListener: DisplayManager.DisplayListener? = null

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(LocaleUtils.applyLocaleToContext(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        LocaleUtils.applyLocaleToActivity(this)
        enableEdgeToEdge()

        val db = WeatherDatabase.getInstance(applicationContext)
        val weatherRepo = WeatherRepository(
            weatherDao = db.weatherDao(),
            savedCityDao = db.savedCityDao(),
            context = applicationContext
        )
        val initialLang = weatherRepo.getLanguage()
        val initialTempUnit = weatherRepo.getTemperatureUnit()
        val initialWindUnit = weatherRepo.getWindSpeedUnit()
        val initialThemeMode = weatherRepo.getThemeMode()
        val initialThemePreset = weatherRepo.getThemePreset()
        val initialAccentColorMode = weatherRepo.getAccentColorMode()
        val initialFrostedOpacity = weatherRepo.getFrostedGlassOpacity()
        val lastCity = weatherRepo.getLastSelectedCity()
        val initialWeather = SettingsDataHolder.weatherData
            ?: weatherRepo.getMemoryCachedWeatherOrNull(lastCity)

        RearDisplayPreferences.load(applicationContext)
        ShizukuRearBridge.attachListeners(applicationContext)
        secondaryDisplaysState.value = RearDisplayController.findSecondaryDisplays(this)
        hyperOsEnvState.value = HyperOsRearDiagnostics.inspectEnvironment(applicationContext)
        registerDisplayListener()

        setContent {
            val scope = rememberCoroutineScope()
            val config by RearDisplayPreferences.configFlow.collectAsState()
            val shizukuState by ShizukuRearBridge.state.collectAsState()
            val settingsVersion by WeatherRepository.settingsVersion.collectAsState()
            val isFrostedGlassEnabled = remember(settingsVersion) { weatherRepo.getFrostedGlassEnabled() }
            val frostedGlassOpacity = remember(settingsVersion) { weatherRepo.getFrostedGlassOpacity() }
            val themeMode = remember(settingsVersion) { weatherRepo.getThemeMode() }
            val themePreset = remember(settingsVersion) { weatherRepo.getThemePreset() }
            val accentColorMode = remember(settingsVersion) { weatherRepo.getAccentColorMode() }
            val windowAreaInfo by RearDisplayController.observeWindowAreaInfo()
                .collectAsState(initial = null)
            val windowAreaCapability = remember(windowAreaInfo) {
                RearDisplayController.inspectWindowAreaCapability(windowAreaInfo)
            }
            var weatherData by remember { mutableStateOf<WeatherData?>(initialWeather) }

            LaunchedEffect(lastCity) {
                if (weatherData == null) {
                    weatherData = weatherRepo.getCachedWeatherOrNull(lastCity)
                }
            }

            val isSystemDark = isSystemInDarkTheme()
            val isDark = ThemeMode.resolveIsDark(
                themeMode = themeMode,
                isDay = weatherData?.isDay ?: true,
                isSystemDark = isSystemDark
            )

            val secondaryDisplays by secondaryDisplaysState
            val hyperOsEnv by hyperOsEnvState
            val mergedDisplays = remember(secondaryDisplays, shizukuState.discoveredDisplays) {
                RearDisplayController.mergeSecondaryDisplays(
                    frameworkDisplays = secondaryDisplays,
                    shizukuDisplays = shizukuState.discoveredDisplays
                )
            }
            val isPresentationActive by isPresentationActiveState
            val isWindowAreaActive by isWindowAreaActiveState
            val statusBanner by statusBannerState
            val shizukuFeedback by shizukuFeedbackState
            val isLaunchingShizuku by isLaunchingShizukuState

            LaunchedEffect(shizukuState.isShizukuRunning, shizukuState.isPermissionGranted) {
                if (shizukuState.isShizukuRunning && shizukuState.isPermissionGranted) {
                    ShizukuRearBridge.discoverDisplaysPrivileged(applicationContext)
                }
            }

            ExpressiveWeatherTheme(
                darkTheme = isDark,
                weatherCondition = if (themePreset == ThemePreset.WEATHER) {
                    weatherData?.condition
                } else null,
                weatherAdaptiveColor = themePreset == ThemePreset.WEATHER,
                themePreset = themePreset,
                accentColorMode = accentColorMode,
                frostedGlassOpacity = frostedGlassOpacity,
                language = initialLang
            ) {
                CompositionLocalProvider(
                    LocalAppLanguage provides initialLang,
                    LocalAppStrings provides initialLang.strings
                ) {
                    RearDisplaySettingsScreen(
                        weather = weatherData,
                        language = initialLang,
                        temperatureUnit = initialTempUnit,
                        windSpeedUnit = initialWindUnit,
                        config = config,
                        isFrostedGlassEnabled = isFrostedGlassEnabled,
                        themeMode = themeMode,
                        themePreset = themePreset,
                        accentColorMode = accentColorMode,
                        frostedGlassOpacity = frostedGlassOpacity,
                        shizukuState = shizukuState,
                        hyperOsEnv = hyperOsEnv,
                        secondaryDisplays = mergedDisplays,
                        windowAreaCapability = windowAreaCapability,
                        isXiaomiDevice = hyperOsEnv.isXiaomiDevice,
                        isPresentationActive = isPresentationActive,
                        isWindowAreaActive = isWindowAreaActive,
                        statusBanner = statusBanner,
                        shizukuFeedback = shizukuFeedback,
                        isLaunchingShizuku = isLaunchingShizuku,
                        onBack = { finish() },
                        onRefreshDisplays = {
                            secondaryDisplaysState.value = RearDisplayController.findSecondaryDisplays(this)
                            hyperOsEnvState.value = HyperOsRearDiagnostics.inspectEnvironment(applicationContext)
                            ShizukuRearBridge.refreshState(applicationContext)
                            scope.launch {
                                val shizukuList = if (ShizukuRearBridge.state.value.isShizukuRunning &&
                                    ShizukuRearBridge.state.value.isPermissionGranted
                                ) {
                                    ShizukuRearBridge.discoverDisplaysPrivileged(applicationContext)
                                } else emptyList()
                                val total = RearDisplayController.mergeSecondaryDisplays(
                                    secondaryDisplaysState.value,
                                    shizukuList
                                ).size
                                statusBannerState.value = rescanBannerText(initialLang, total)
                            }
                        },
                        onLaunchOnSecondaryDisplay = { displayId ->
                            val ok = RearDisplayController.launchRearActivityOnDisplay(this, displayId)
                            statusBannerState.value = if (ok) {
                                launchSuccessText(initialLang, displayId)
                            } else {
                                launchFallbackText(initialLang)
                            }
                        },
                        onTogglePresentation = { displayId ->
                            if (activePresentation != null) {
                                dismissPresentation()
                                statusBannerState.value = presentationStoppedText(initialLang)
                            } else {
                                val pres = RearDisplayController.showPresentationOnDisplay(
                                    activity = this,
                                    displayId = displayId
                                ) {
                                    val liveCfg by RearDisplayPreferences.configFlow.collectAsState()
                                    val liveVer by WeatherRepository.settingsVersion.collectAsState()
                                    val liveFrosted = remember(liveVer) { weatherRepo.getFrostedGlassEnabled() }
                                    val liveOpacity = remember(liveVer) { weatherRepo.getFrostedGlassOpacity() }
                                    val liveThemeMode = remember(liveVer) { weatherRepo.getThemeMode() }
                                    val liveThemePreset = remember(liveVer) { weatherRepo.getThemePreset() }
                                    val liveAccent = remember(liveVer) { weatherRepo.getAccentColorMode() }
                                    val liveDark = ThemeMode.resolveIsDark(
                                        themeMode = liveThemeMode,
                                        isDay = weatherData?.isDay ?: true,
                                        isSystemDark = isSystemInDarkTheme()
                                    )
                                    ExpressiveWeatherTheme(
                                        darkTheme = liveDark,
                                        weatherCondition = weatherData?.condition,
                                        weatherAdaptiveColor = liveThemePreset == ThemePreset.WEATHER,
                                        themePreset = liveThemePreset,
                                        accentColorMode = liveAccent,
                                        frostedGlassOpacity = liveOpacity,
                                        language = initialLang
                                    ) {
                                        RearDisplayScreen(
                                            weather = weatherData,
                                            language = initialLang,
                                            temperatureUnit = initialTempUnit,
                                            windSpeedUnit = initialWindUnit,
                                            config = liveCfg,
                                            isFrostedGlassEnabled = liveFrosted,
                                            themePreset = liveThemePreset
                                        )
                                    }
                                }
                                activePresentation = pres
                                isPresentationActiveState.value = pres != null
                                statusBannerState.value = if (pres != null) {
                                    presentationStartedText(initialLang, displayId)
                                } else {
                                    launchFallbackText(initialLang)
                                }
                            }
                        },
                        onStartWindowAreaTransfer = {
                            val info = windowAreaInfo
                            if (info != null) {
                                RearDisplayController.startWindowAreaTransfer(
                                    activity = this,
                                    info = info,
                                    onStarted = { session ->
                                        activeWindowAreaSession = session
                                        isWindowAreaActiveState.value = true
                                    },
                                    onEnded = {
                                        activeWindowAreaSession = null
                                        isWindowAreaActiveState.value = false
                                    }
                                )
                            }
                        },
                        onToggleWindowAreaPresentation = {
                            if (activeWindowAreaPresenter != null) {
                                closeWindowArea()
                                statusBannerState.value = presentationStoppedText(initialLang)
                            } else {
                                val info: WindowAreaInfo? = windowAreaInfo
                                if (info != null) {
                                    RearDisplayController.startWindowAreaPresentation(
                                        activity = this,
                                        info = info,
                                        content = {
                                            val liveCfg by RearDisplayPreferences.configFlow.collectAsState()
                                            val liveVer by WeatherRepository.settingsVersion.collectAsState()
                                            val liveFrosted = remember(liveVer) { weatherRepo.getFrostedGlassEnabled() }
                                            val liveOpacity = remember(liveVer) { weatherRepo.getFrostedGlassOpacity() }
                                            val liveThemeMode = remember(liveVer) { weatherRepo.getThemeMode() }
                                            val liveThemePreset = remember(liveVer) { weatherRepo.getThemePreset() }
                                            val liveAccent = remember(liveVer) { weatherRepo.getAccentColorMode() }
                                            val liveDark = ThemeMode.resolveIsDark(
                                                themeMode = liveThemeMode,
                                                isDay = weatherData?.isDay ?: true,
                                                isSystemDark = isSystemInDarkTheme()
                                            )
                                            ExpressiveWeatherTheme(
                                                darkTheme = liveDark,
                                                weatherCondition = weatherData?.condition,
                                                weatherAdaptiveColor = liveThemePreset == ThemePreset.WEATHER,
                                                themePreset = liveThemePreset,
                                                accentColorMode = liveAccent,
                                                frostedGlassOpacity = liveOpacity,
                                                language = initialLang
                                            ) {
                                                RearDisplayScreen(
                                                    weather = weatherData,
                                                    language = initialLang,
                                                    temperatureUnit = initialTempUnit,
                                                    windSpeedUnit = initialWindUnit,
                                                    config = liveCfg,
                                                    isFrostedGlassEnabled = liveFrosted,
                                                    themePreset = liveThemePreset
                                                )
                                            }
                                        },
                                        onStarted = { presenter ->
                                            activeWindowAreaPresenter = presenter
                                            isWindowAreaActiveState.value = true
                                        },
                                        onEnded = {
                                            activeWindowAreaPresenter = null
                                            isWindowAreaActiveState.value = false
                                        }
                                    )
                                }
                            }
                        },
                        onLaunchFullScreenPreview = {
                            startActivity(Intent(this, RearDisplayActivity::class.java))
                        },
                        onRequestShizukuPermission = {
                            val outcome = ShizukuRearBridge.requestPermissionWithOutcome(applicationContext)
                            val feedback = when (outcome) {
                                ShizukuRequestOutcome.ALREADY_GRANTED -> shizukuAlreadyGrantedText(initialLang)
                                ShizukuRequestOutcome.DIALOG_REQUESTED -> shizukuDialogRequestedText(initialLang)
                                ShizukuRequestOutcome.NOT_RUNNING -> {
                                    ShizukuRearBridge.openShizukuManager(this)
                                    shizukuOpeningAppText(initialLang)
                                }
                                ShizukuRequestOutcome.NOT_INSTALLED -> {
                                    ShizukuRearBridge.openShizukuStore(this)
                                    shizukuNotInstalledText(initialLang)
                                }
                                ShizukuRequestOutcome.PRE_V11 -> shizukuPreV11Text(initialLang)
                                ShizukuRequestOutcome.FAILED -> shizukuNotReadyText(initialLang)
                            }
                            shizukuFeedbackState.value = feedback
                            statusBannerState.value = feedback
                            Toast.makeText(this, feedback, Toast.LENGTH_SHORT).show()
                        },
                        onRecheckShizuku = {
                            ShizukuRearBridge.refreshState(applicationContext)
                            val st = ShizukuRearBridge.state.value
                            val feedback = when {
                                st.isShizukuRunning && st.isPermissionGranted -> shizukuAlreadyGrantedText(initialLang)
                                st.isShizukuRunning -> shizukuRunningNeedPermText(initialLang)
                                st.isShizukuInstalled -> shizukuStoppedInAppText(initialLang)
                                else -> shizukuNotInstalledText(initialLang)
                            }
                            shizukuFeedbackState.value = feedback
                            Toast.makeText(this, feedback, Toast.LENGTH_SHORT).show()
                        },
                        onToggleShizukuKeepAlive = {
                            if (shizukuState.isKeepAliveRunning) {
                                ShizukuRearBridge.stopKeepAlive(applicationContext)
                                val msg = shizukuStoppedText(initialLang)
                                shizukuFeedbackState.value = msg
                                statusBannerState.value = msg
                                Toast.makeText(this, msg, Toast.LENGTH_SHORT).show()
                            } else {
                                val targetId = mergedDisplays.firstOrNull()?.displayId ?: 1
                                val started = ShizukuRearBridge.startKeepAlive(applicationContext, targetId)
                                val msg = if (started) {
                                    shizukuStartedText(initialLang, targetId)
                                } else {
                                    shizukuNotReadyText(initialLang)
                                }
                                shizukuFeedbackState.value = msg
                                statusBannerState.value = msg
                                Toast.makeText(this, msg, Toast.LENGTH_SHORT).show()
                            }
                        },
                        onLaunchShizukuPrivileged = {
                            if (!isLaunchingShizukuState.value) {
                                val targetId = mergedDisplays.firstOrNull()?.displayId ?: 1
                                scope.launch {
                                    isLaunchingShizukuState.value = true
                                    val outcome = ShizukuRearBridge.launchRearActivityWithOutcome(applicationContext, targetId)
                                    isLaunchingShizukuState.value = false
                                    val msg = when (outcome.status) {
                                        RearLaunchStatus.SUCCESS -> launchSuccessText(initialLang, targetId)
                                        RearLaunchStatus.BLOCKED_BY_HYPEROS_KEYGUARD -> hyperOsKeyguardBlockedText(initialLang)
                                        RearLaunchStatus.FAILED -> outcome.detail.ifBlank { shizukuNotReadyText(initialLang) }
                                    }
                                    shizukuFeedbackState.value = msg
                                    statusBannerState.value = msg
                                    Toast.makeText(this@RearDisplaySettingsActivity, msg, Toast.LENGTH_SHORT).show()
                                }
                            }
                        },
                        onApplyShizukuDpi = { dpi ->
                            RearDisplayPreferences.update(applicationContext) { it.copy(shizukuRearDpi = dpi) }
                            val targetId = mergedDisplays.firstOrNull()?.displayId ?: 1
                            if (shizukuState.isShizukuRunning && shizukuState.isPermissionGranted) {
                                scope.launch {
                                    val ok = ShizukuRearBridge.applyRearDisplayDpi(applicationContext, targetId, dpi)
                                    val msg = if (ok) {
                                        if (dpi <= 0) shizukuDpiResetText(initialLang, targetId)
                                        else shizukuDpiAppliedText(initialLang, targetId, dpi)
                                    } else shizukuNotReadyText(initialLang)
                                    shizukuFeedbackState.value = msg
                                    Toast.makeText(this@RearDisplaySettingsActivity, msg, Toast.LENGTH_SHORT).show()
                                }
                            }
                        },
                        onApplyShizukuRotation = { rotation ->
                            RearDisplayPreferences.update(applicationContext) { it.copy(shizukuRearRotation = rotation) }
                            val targetId = mergedDisplays.firstOrNull()?.displayId ?: 1
                            if (shizukuState.isShizukuRunning && shizukuState.isPermissionGranted) {
                                scope.launch {
                                    val ok = ShizukuRearBridge.applyRearDisplayRotation(applicationContext, targetId, rotation)
                                    val msg = if (ok) {
                                        if (rotation !in 0..3) shizukuRotAutoText(initialLang, targetId)
                                        else shizukuRotLockedText(initialLang, targetId, rotation * 90)
                                    } else shizukuNotReadyText(initialLang)
                                    shizukuFeedbackState.value = msg
                                    Toast.makeText(this@RearDisplaySettingsActivity, msg, Toast.LENGTH_SHORT).show()
                                }
                            }
                        },
                        onReturnToHyperOsHome = {
                            val targetId = mergedDisplays.firstOrNull()?.displayId ?: 1
                            scope.launch {
                                val ok = ShizukuRearBridge.returnToHyperOsSubScreenHome(applicationContext, targetId)
                                val msg = if (ok) shizukuReturnedHomeText(initialLang, targetId) else shizukuNotReadyText(initialLang)
                                shizukuFeedbackState.value = msg
                                statusBannerState.value = msg
                                Toast.makeText(this@RearDisplaySettingsActivity, msg, Toast.LENGTH_SHORT).show()
                            }
                        },
                        onOpenHyperOsAutostart = {
                            HyperOsRearDiagnostics.openHyperOsAutostartSettings(this)
                        },
                        onOpenHyperOsBattery = {
                            HyperOsRearDiagnostics.openHyperOsBatterySettings(this)
                        },
                        onToggleFrostedGlass = { enabled ->
                            weatherRepo.setFrostedGlassEnabled(enabled)
                        },
                        onUpdateConfig = { transform ->
                            RearDisplayPreferences.update(applicationContext, transform)
                        },
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
        }
    }

    private fun registerDisplayListener() {
        val dm = getSystemService(Context.DISPLAY_SERVICE) as? DisplayManager ?: return
        val listener = object : DisplayManager.DisplayListener {
            override fun onDisplayAdded(displayId: Int) {
                secondaryDisplaysState.value = RearDisplayController.findSecondaryDisplays(this@RearDisplaySettingsActivity)
            }

            override fun onDisplayRemoved(displayId: Int) {
                secondaryDisplaysState.value = RearDisplayController.findSecondaryDisplays(this@RearDisplaySettingsActivity)
                if (activePresentation?.display?.displayId == displayId) {
                    dismissPresentation()
                }
            }

            override fun onDisplayChanged(displayId: Int) {
                secondaryDisplaysState.value = RearDisplayController.findSecondaryDisplays(this@RearDisplaySettingsActivity)
            }
        }
        displayListener = listener
        dm.registerDisplayListener(listener, null)
    }

    private fun dismissPresentation() {
        try {
            activePresentation?.dismiss()
        } catch (_: Exception) {
        }
        activePresentation = null
        isPresentationActiveState.value = false
    }

    private fun closeWindowArea() {
        try {
            activeWindowAreaPresenter?.close()
        } catch (_: Exception) {
        }
        try {
            activeWindowAreaSession?.close()
        } catch (_: Exception) {
        }
        activeWindowAreaPresenter = null
        activeWindowAreaSession = null
        isWindowAreaActiveState.value = false
    }

    override fun onResume() {
        super.onResume()
        ShizukuRearBridge.refreshState(applicationContext)
        hyperOsEnvState.value = HyperOsRearDiagnostics.inspectEnvironment(applicationContext)
    }

    override fun onDestroy() {
        ShizukuRearBridge.detachListeners()
        val dm = getSystemService(Context.DISPLAY_SERVICE) as? DisplayManager
        displayListener?.let { dm?.unregisterDisplayListener(it) }
        displayListener = null
        dismissPresentation()
        closeWindowArea()
        super.onDestroy()
    }
}

private fun rescanBannerText(lang: AppLanguage, count: Int): String = when (lang) {
    AppLanguage.JAPANESE -> if (count > 0) "セカンダリ／背面ディスプレイを ${count} 台検出しました" else "セカンダリ／背面ディスプレイは見つかりませんでした"
    AppLanguage.KOREAN -> if (count > 0) "보조/후면 디스플레이 ${count}대를 감지했습니다" else "감지된 보조/후면 디스플레이가 없습니다"
    AppLanguage.ENGLISH -> if (count > 0) "Detected $count secondary / rear display(s)" else "No secondary or rear display detected"
    AppLanguage.SIMPLIFIED_CHINESE -> if (count > 0) "检测到 $count 个副屏/背屏" else "未检测到副屏或背屏"
    AppLanguage.TRADITIONAL_CHINESE -> if (count > 0) "偵測到 $count 個副螢幕/背屏" else "未偵測到副螢幕或背屏"
    AppLanguage.SPANISH -> if (count > 0) "Detectadas $count pantallas secundarias" else "No se detectaron pantallas secundarias"
    AppLanguage.FRENCH -> if (count > 0) "$count écran(s) secondaire(s) détecté(s)" else "Aucun écran secondaire détecté"
    AppLanguage.PORTUGUESE -> if (count > 0) "$count tela(s) secundária(s) detectada(s)" else "Nenhuma tela secundária detectada"
    AppLanguage.RUSSIAN -> if (count > 0) "Обнаружено доп. экранов: $count" else "Дополнительные экраны не найдены"
    AppLanguage.VIETNAMESE -> if (count > 0) "Đã phát hiện $count màn hình phụ" else "Không tìm thấy màn hình phụ"
}

private fun launchSuccessText(lang: AppLanguage, displayId: Int): String = when (lang) {
    AppLanguage.JAPANESE -> "ディスプレイ #$displayId で背面天気ダッシュボードを起動しました"
    AppLanguage.KOREAN -> "디스플레이 #$displayId 에서 후면 날씨 화면을 실행했습니다"
    AppLanguage.ENGLISH -> "Launched rear weather dashboard on Display #$displayId"
    AppLanguage.SIMPLIFIED_CHINESE -> "已在副屏 #$displayId 启动背屏天气看板"
    AppLanguage.TRADITIONAL_CHINESE -> "已在副螢幕 #$displayId 啟動背屏天氣看板"
    AppLanguage.SPANISH -> "Panel trasero iniciado en pantalla #$displayId"
    AppLanguage.FRENCH -> "Tableau météo lancé sur l'écran #$displayId"
    AppLanguage.PORTUGUESE -> "Painel traseiro iniciado na tela #$displayId"
    AppLanguage.RUSSIAN -> "Панель погоды запущена на экране #$displayId"
    AppLanguage.VIETNAMESE -> "Đã mở bảng thời tiết trên màn hình #$displayId"
}

private fun presentationStartedText(lang: AppLanguage, displayId: Int): String = when (lang) {
    AppLanguage.JAPANESE -> "ディスプレイ #$displayId へのデュアル投影を開始しました"
    AppLanguage.KOREAN -> "디스플레이 #$displayId 듀얼 투사를 시작했습니다"
    AppLanguage.ENGLISH -> "Dual-screen projection started on Display #$displayId"
    AppLanguage.SIMPLIFIED_CHINESE -> "已开启副屏 #$displayId 双屏同显"
    AppLanguage.TRADITIONAL_CHINESE -> "已開啟副螢幕 #$displayId 雙螢幕同顯"
    AppLanguage.SPANISH -> "Proyección dual iniciada en pantalla #$displayId"
    AppLanguage.FRENCH -> "Projection double écran démarrée sur #$displayId"
    AppLanguage.PORTUGUESE -> "Projeção dupla iniciada na tela #$displayId"
    AppLanguage.RUSSIAN -> "Двойной вывод запущен на экране #$displayId"
    AppLanguage.VIETNAMESE -> "Đã bắt đầu chiếu song song lên màn hình #$displayId"
}

private fun presentationStoppedText(lang: AppLanguage): String = when (lang) {
    AppLanguage.JAPANESE -> "デュアル投影を停止しました"
    AppLanguage.KOREAN -> "듀얼 투사를 중지했습니다"
    AppLanguage.ENGLISH -> "Dual-screen projection stopped"
    AppLanguage.SIMPLIFIED_CHINESE -> "已停止双屏投屏"
    AppLanguage.TRADITIONAL_CHINESE -> "已停止雙螢幕投影"
    AppLanguage.SPANISH -> "Proyección dual detenida"
    AppLanguage.FRENCH -> "Projection double écran arrêtée"
    AppLanguage.PORTUGUESE -> "Projeção dupla parada"
    AppLanguage.RUSSIAN -> "Двойной вывод остановлен"
    AppLanguage.VIETNAMESE -> "Đã dừng chiếu song song"
}

private fun launchFallbackText(lang: AppLanguage): String = when (lang) {
    AppLanguage.JAPANESE -> "OS 制限により背面画面へ直接送信できませんでした。クイック設定タイルまたは背面ピン留めをお試しください。"
    AppLanguage.KOREAN -> "OS 제한으로 후면 화면에 직접 전송할 수 없습니다. 빠른 설정 타일을 사용해 보세요."
    AppLanguage.ENGLISH -> "Blocked by OS policy for direct rear launch. Try the Quick Settings tile or rear screen pinning."
    AppLanguage.SIMPLIFIED_CHINESE -> "受系统策略限制未能直接投送，请尝试快捷开关或系统背屏固定功能。"
    AppLanguage.TRADITIONAL_CHINESE -> "受系統策略限制未能直接投送，請嘗試快速設定圖塊或背屏固定功能。"
    AppLanguage.SPANISH -> "Bloqueado por la política del sistema. Prueba el ajuste rápido."
    AppLanguage.FRENCH -> "Bloqué par le système. Essayez la tuile Paramètres rapides."
    AppLanguage.PORTUGUESE -> "Bloqueado pelo sistema. Tente o bloco nas Configurações Rápidas."
    AppLanguage.RUSSIAN -> "Ограничено системой. Попробуйте плитку быстрых настроек."
    AppLanguage.VIETNAMESE -> "Bị hệ thống giới hạn. Hãy thử ô Cài đặt nhanh."
}

private fun shizukuNotReadyText(lang: AppLanguage): String = when (lang) {
    AppLanguage.JAPANESE -> "Shizuku が起動していないか権限が未許可です。Shizuku アプリを起動して許可してください。"
    AppLanguage.KOREAN -> "Shizuku가 실행 중이 아니거나 권한이 없습니다. Shizuku 앱을 먼저 실행해 주세요."
    AppLanguage.ENGLISH -> "Shizuku is not running or permission is not granted. Start Shizuku first."
    AppLanguage.SIMPLIFIED_CHINESE -> "Shizuku 未运行或未授权，请先启动 Shizuku 并授予权限。"
    AppLanguage.TRADITIONAL_CHINESE -> "Shizuku 未運作或未授權，請先啟動 Shizuku 並授予權限。"
    AppLanguage.SPANISH -> "Shizuku no está activo o falta permiso. Inicia Shizuku primero."
    AppLanguage.FRENCH -> "Shizuku n'est pas actif ou l'autorisation manque."
    AppLanguage.PORTUGUESE -> "Shizuku não está em execução ou sem permissão."
    AppLanguage.RUSSIAN -> "Shizuku не запущен или нет разрешения."
    AppLanguage.VIETNAMESE -> "Shizuku chưa chạy hoặc chưa được cấp quyền."
}

private fun shizukuStartedText(lang: AppLanguage, displayId: Int): String = when (lang) {
    AppLanguage.JAPANESE -> "Shizuku 背面永続化を開始しました (ディスプレイ #$displayId を保護中)"
    AppLanguage.KOREAN -> "Shizuku 후면 유지가 시작되었습니다 (디스플레이 #$displayId)"
    AppLanguage.ENGLISH -> "Shizuku rear keep-alive started for Display #$displayId"
    AppLanguage.SIMPLIFIED_CHINESE -> "已启动 Shizuku 背屏永驻保活（保护副屏 #$displayId）"
    AppLanguage.TRADITIONAL_CHINESE -> "已啟動 Shizuku 背屏永駐保活（保護副螢幕 #$displayId）"
    AppLanguage.SPANISH -> "Persistencia Shizuku iniciada en pantalla #$displayId"
    AppLanguage.FRENCH -> "Maintien Shizuku démarré pour l'écran #$displayId"
    AppLanguage.PORTUGUESE -> "Persistência Shizuku iniciada na tela #$displayId"
    AppLanguage.RUSSIAN -> "Удержание Shizuku запущено для экрана #$displayId"
    AppLanguage.VIETNAMESE -> "Đã bật duy trì Shizuku cho màn hình #$displayId"
}

private fun shizukuStoppedText(lang: AppLanguage): String = when (lang) {
    AppLanguage.JAPANESE -> "Shizuku 背面永続化を停止しました"
    AppLanguage.KOREAN -> "Shizuku 후면 유지를 중지했습니다"
    AppLanguage.ENGLISH -> "Shizuku rear keep-alive stopped"
    AppLanguage.SIMPLIFIED_CHINESE -> "已停止 Shizuku 背屏永驻保活"
    AppLanguage.TRADITIONAL_CHINESE -> "已停止 Shizuku 背屏永駐保活"
    AppLanguage.SPANISH -> "Persistencia Shizuku detenida"
    AppLanguage.FRENCH -> "Maintien Shizuku arrêté"
    AppLanguage.PORTUGUESE -> "Persistência Shizuku parada"
    AppLanguage.RUSSIAN -> "Удержание Shizuku остановлено"
    AppLanguage.VIETNAMESE -> "Đã dừng duy trì Shizuku"
}

private fun shizukuAlreadyGrantedText(lang: AppLanguage): String = when (lang) {
    AppLanguage.JAPANESE -> "Shizuku 接続済み・権限は許可されています"
    AppLanguage.KOREAN -> "Shizuku 연결됨 · 권한이 허용되었습니다"
    AppLanguage.ENGLISH -> "Shizuku connected & permission granted"
    AppLanguage.SIMPLIFIED_CHINESE -> "Shizuku 已连接且已授权"
    AppLanguage.TRADITIONAL_CHINESE -> "Shizuku 已連線且已授權"
    AppLanguage.SPANISH -> "Shizuku conectado y con permiso"
    AppLanguage.FRENCH -> "Shizuku connecté et autorisé"
    AppLanguage.PORTUGUESE -> "Shizuku conectado e autorizado"
    AppLanguage.RUSSIAN -> "Shizuku подключён, доступ разрешён"
    AppLanguage.VIETNAMESE -> "Shizuku đã kết nối và được cấp quyền"
}

private fun shizukuDialogRequestedText(lang: AppLanguage): String = when (lang) {
    AppLanguage.JAPANESE -> "Shizuku の権限確認ダイアログを表示しています"
    AppLanguage.KOREAN -> "Shizuku 권한 요청 창을 표시합니다"
    AppLanguage.ENGLISH -> "Requesting Shizuku permission..."
    AppLanguage.SIMPLIFIED_CHINESE -> "正在请求 Shizuku 权限..."
    AppLanguage.TRADITIONAL_CHINESE -> "正在請求 Shizuku 權限..."
    AppLanguage.SPANISH -> "Solicitando permiso de Shizuku..."
    AppLanguage.FRENCH -> "Demande d'autorisation Shizuku..."
    AppLanguage.PORTUGUESE -> "Solicitando permissão do Shizuku..."
    AppLanguage.RUSSIAN -> "Запрос разрешения Shizuku..."
    AppLanguage.VIETNAMESE -> "Đang yêu cầu quyền Shizuku..."
}

private fun shizukuOpeningAppText(lang: AppLanguage): String = when (lang) {
    AppLanguage.JAPANESE -> "Shizuku サービスが停止中です。Shizuku アプリを開いて開始してから戻ってください。"
    AppLanguage.KOREAN -> "Shizuku 서비스가 중지됨. Shizuku 앱을 열어 시작한 뒤 돌아와 주세요."
    AppLanguage.ENGLISH -> "Shizuku service is stopped. Opening Shizuku app—start the service and return."
    AppLanguage.SIMPLIFIED_CHINESE -> "Shizuku 服务未运行。正在打开 Shizuku 应用，请启动服务后返回。"
    AppLanguage.TRADITIONAL_CHINESE -> "Shizuku 服務未運作。正在開啟 Shizuku 應用，請啟動服務後返回。"
    AppLanguage.SPANISH -> "Servicio Shizuku detenido. Abriendo Shizuku para iniciarlo."
    AppLanguage.FRENCH -> "Service Shizuku arrêté. Ouverture de l'application Shizuku."
    AppLanguage.PORTUGUESE -> "Serviço Shizuku parado. Abrindo o app Shizuku."
    AppLanguage.RUSSIAN -> "Служба Shizuku остановлена. Открываем Shizuku."
    AppLanguage.VIETNAMESE -> "Dịch vụ Shizuku đang tắt. Đang mở ứng dụng Shizuku."
}

private fun shizukuStoppedInAppText(lang: AppLanguage): String = when (lang) {
    AppLanguage.JAPANESE -> "Shizuku はインストール済みですがサービスが停止中です。Shizuku アプリで開始してください。"
    AppLanguage.KOREAN -> "Shizuku가 설치되어 있으나 실행 중이 아닙니다. Shizuku 앱에서 시작하세요."
    AppLanguage.ENGLISH -> "Shizuku is installed but not running. Start the service in the Shizuku app."
    AppLanguage.SIMPLIFIED_CHINESE -> "已安装 Shizuku，但服务尚未启动。请在 Shizuku 中开启。"
    AppLanguage.TRADITIONAL_CHINESE -> "已安裝 Shizuku，但服務尚未啟動。請在 Shizuku 中開啟。"
    AppLanguage.SPANISH -> "Shizuku está instalado pero detenido."
    AppLanguage.FRENCH -> "Shizuku est installé mais arrêté."
    AppLanguage.PORTUGUESE -> "Shizuku instalado, mas parado."
    AppLanguage.RUSSIAN -> "Shizuku установлен, но служба не запущена."
    AppLanguage.VIETNAMESE -> "Shizuku đã cài nhưng chưa chạy."
}

private fun shizukuRunningNeedPermText(lang: AppLanguage): String = when (lang) {
    AppLanguage.JAPANESE -> "Shizuku 稼働中を検出しました。「Shizuku 権限を許可」をタップしてください。"
    AppLanguage.KOREAN -> "Shizuku 실행 감지됨. 'Shizuku 권한 허용'을 눌러주세요."
    AppLanguage.ENGLISH -> "Shizuku is running! Tap 'Grant Shizuku Permission'."
    AppLanguage.SIMPLIFIED_CHINESE -> "已检测到 Shizuku 正在运行，请点击「授予 Shizuku 权限」。"
    AppLanguage.TRADITIONAL_CHINESE -> "已偵測到 Shizuku 正在執行，請點擊「授予 Shizuku 權限」。"
    AppLanguage.SPANISH -> "Shizuku activo. Pulsa 'Conceder permiso Shizuku'."
    AppLanguage.FRENCH -> "Shizuku actif. Appuyez sur « Autoriser Shizuku »."
    AppLanguage.PORTUGUESE -> "Shizuku ativo. Toque em 'Conceder permissão Shizuku'."
    AppLanguage.RUSSIAN -> "Shizuku запущен. Нажмите «Разрешить доступ Shizuku»."
    AppLanguage.VIETNAMESE -> "Shizuku đang chạy. Hãy nhấn 'Cấp quyền Shizuku'."
}

private fun shizukuNotInstalledText(lang: AppLanguage): String = when (lang) {
    AppLanguage.JAPANESE -> "Shizuku アプリが未インストールです。入手ページを開きます。"
    AppLanguage.KOREAN -> "Shizuku 앱이 설치되어 있지 않습니다. 다운로드 페이지를 엽니다."
    AppLanguage.ENGLISH -> "Shizuku app is not installed. Opening download page."
    AppLanguage.SIMPLIFIED_CHINESE -> "未安装 Shizuku 应用，正在打开获取页面。"
    AppLanguage.TRADITIONAL_CHINESE -> "未安裝 Shizuku 應用，正在開啟取得頁面。"
    AppLanguage.SPANISH -> "Shizuku no está instalado. Abriendo descarga."
    AppLanguage.FRENCH -> "Shizuku n'est pas installé. Ouverture du téléchargement."
    AppLanguage.PORTUGUESE -> "Shizuku não está instalado. Abrindo página de download."
    AppLanguage.RUSSIAN -> "Приложение Shizuku не установлено."
    AppLanguage.VIETNAMESE -> "Chưa cài đặt ứng dụng Shizuku."
}

private fun shizukuPreV11Text(lang: AppLanguage): String = when (lang) {
    AppLanguage.JAPANESE -> "Shizuku のバージョンが古いため対応していません（v11 以上に更新してください）。"
    AppLanguage.KOREAN -> "Shizuku 버전이 너무 오래되었습니다 (v11 이상 필요)."
    AppLanguage.ENGLISH -> "Shizuku version is too old (v11+ required)."
    AppLanguage.SIMPLIFIED_CHINESE -> "Shizuku 版本过旧，请更新至 v11 或更高版本。"
    AppLanguage.TRADITIONAL_CHINESE -> "Shizuku 版本過舊，請更新至 v11 或更高版本。"
    AppLanguage.SPANISH -> "Versión de Shizuku demasiado antigua (requiere v11+)."
    AppLanguage.FRENCH -> "Version de Shizuku trop ancienne (v11+ requise)."
    AppLanguage.PORTUGUESE -> "Versão do Shizuku muito antiga (v11+ necessária)."
    AppLanguage.RUSSIAN -> "Версия Shizuku устарела (требуется v11+)."
    AppLanguage.VIETNAMESE -> "Phiên bản Shizuku quá cũ (cần v11+)."
}

private fun hyperOsKeyguardBlockedText(lang: AppLanguage): String = when (lang) {
    AppLanguage.JAPANESE -> "HyperOS のロック画面制限 (SECONDARY_DISPLAY_WHITE_PACKAGE) を検知しました。画面ロック解除と同時に背面へ自動復帰します。"
    AppLanguage.KOREAN -> "HyperOS 잠금화면 제한을 감지했습니다. 잠금 해제 시 후면 화면으로 자동 복귀합니다."
    AppLanguage.ENGLISH -> "HyperOS lockscreen policy blocked rear launch while locked. Will auto-recover immediately upon unlock."
    AppLanguage.SIMPLIFIED_CHINESE -> "检测到 HyperOS 锁屏白名单限制，解锁屏幕后将自动恢复背屏显示。"
    AppLanguage.TRADITIONAL_CHINESE -> "偵測到 HyperOS 鎖屏白名單限制，解鎖螢幕後將自動恢復背屏顯示。"
    AppLanguage.SPANISH -> "La política de pantalla bloqueada de HyperOS bloqueó el inicio. Se recuperará al desbloquear."
    AppLanguage.FRENCH -> "La politique de verrouillage HyperOS bloque le lancement. Reprise auto au déverrouillage."
    AppLanguage.PORTUGUESE -> "Política de bloqueio do HyperOS impediu o início. Recuperação automática ao desbloquear."
    AppLanguage.RUSSIAN -> "Политика экрана блокировки HyperOS заблокировала запуск. Автовозврат после разблокировки."
    AppLanguage.VIETNAMESE -> "Chính sách màn hình khóa HyperOS đã chặn khởi chạy. Sẽ tự khôi phục khi mở khóa."
}

private fun shizukuDpiAppliedText(lang: AppLanguage, displayId: Int, dpi: Int): String = when (lang) {
    AppLanguage.JAPANESE -> "ディスプレイ #$displayId の DPI を $dpi に設定しました"
    AppLanguage.ENGLISH -> "Display #$displayId DPI set to $dpi"
    AppLanguage.SIMPLIFIED_CHINESE -> "已将副屏 #$displayId DPI 设为 $dpi"
    else -> "Display #$displayId DPI: $dpi"
}

private fun shizukuDpiResetText(lang: AppLanguage, displayId: Int): String = when (lang) {
    AppLanguage.JAPANESE -> "ディスプレイ #$displayId の DPI を OS 標準に戻しました"
    AppLanguage.ENGLISH -> "Display #$displayId DPI reset to OS default"
    AppLanguage.SIMPLIFIED_CHINESE -> "已恢复副屏 #$displayId 默认 DPI"
    else -> "Display #$displayId DPI reset"
}

private fun shizukuRotLockedText(lang: AppLanguage, displayId: Int, deg: Int): String = when (lang) {
    AppLanguage.JAPANESE -> "ディスプレイ #$displayId の回転を ${deg}° に固定しました"
    AppLanguage.ENGLISH -> "Display #$displayId rotation locked to ${deg}°"
    AppLanguage.SIMPLIFIED_CHINESE -> "已将副屏 #$displayId 旋转锁定为 ${deg}°"
    else -> "Display #$displayId rotation: ${deg}°"
}

private fun shizukuRotAutoText(lang: AppLanguage, displayId: Int): String = when (lang) {
    AppLanguage.JAPANESE -> "ディスプレイ #$displayId の回転固定を解除しました（自動）"
    AppLanguage.ENGLISH -> "Display #$displayId rotation set to Auto"
    AppLanguage.SIMPLIFIED_CHINESE -> "已恢复副屏 #$displayId 自动旋转"
    else -> "Display #$displayId rotation: Auto"
}

private fun shizukuReturnedHomeText(lang: AppLanguage, displayId: Int): String = when (lang) {
    AppLanguage.JAPANESE -> "ディスプレイ #$displayId を HyperOS 妙享背屏ホームへ戻しました"
    AppLanguage.ENGLISH -> "Returned Display #$displayId to HyperOS Rear Home"
    AppLanguage.SIMPLIFIED_CHINESE -> "已将副屏 #$displayId 切回 HyperOS 妙享背屏主页"
    else -> "Returned Display #$displayId to Rear Home"
}
