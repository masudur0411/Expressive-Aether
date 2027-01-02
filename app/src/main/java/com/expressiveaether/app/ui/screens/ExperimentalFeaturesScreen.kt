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
import ui.masud.basic.MasudSlider
import ui.masud.basic.MasudSwitch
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
                    MasudSwitch(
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
                    MasudSwitch(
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
                    MasudSwitch(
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
                        MasudSwitch(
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
