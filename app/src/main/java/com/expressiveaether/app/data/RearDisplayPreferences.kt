package com.expressiveaether.app.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * 背面ディスプレイの表示スタイル
 */
enum class RearDisplayStyle(val id: String) {
    AMBIENT_WEATHER("ambient_weather"),
    OLED_BLACK("oled_black"),
    WEATHER_CLOCK("weather_clock");

    fun label(language: AppLanguage): String = when (this) {
        AMBIENT_WEATHER -> when (language) {
            AppLanguage.JAPANESE -> "ライブ天候背景"
            AppLanguage.KOREAN -> "라이브 날씨 배경"
            AppLanguage.ENGLISH -> "Live Weather Sky"
            AppLanguage.HINDI -> "Live Weather Sky"
            AppLanguage.SIMPLIFIED_CHINESE -> "动态天气背景"
            AppLanguage.TRADITIONAL_CHINESE -> "動態天氣背景"
            AppLanguage.SPANISH -> "Cielo en vivo"
            AppLanguage.FRENCH -> "Ciel météo animé"
            AppLanguage.PORTUGUESE -> "Céu ao vivo"
            AppLanguage.RUSSIAN -> "Живое небо"
            AppLanguage.VIETNAMESE -> "Bầu trời sống động"
        }
        OLED_BLACK -> when (language) {
            AppLanguage.JAPANESE -> "ピュアブラック (OLED省電力)"
            AppLanguage.KOREAN -> "퓨어 블랙 (OLED 절전)"
            AppLanguage.ENGLISH -> "Pure Black (OLED)"
            AppLanguage.HINDI -> "Pure Black (OLED)"
            AppLanguage.SIMPLIFIED_CHINESE -> "纯黑省电 (OLED)"
            AppLanguage.TRADITIONAL_CHINESE -> "純黑省電 (OLED)"
            AppLanguage.SPANISH -> "Negro puro (OLED)"
            AppLanguage.FRENCH -> "Noir pur (OLED)"
            AppLanguage.PORTUGUESE -> "Preto puro (OLED)"
            AppLanguage.RUSSIAN -> "Чисто чёрный (OLED)"
            AppLanguage.VIETNAMESE -> "Đen thuần (Tiết kiệm OLED)"
        }
        WEATHER_CLOCK -> when (language) {
            AppLanguage.JAPANESE -> "デスク時計フォーカス"
            AppLanguage.KOREAN -> "데스크 시계 포커스"
            AppLanguage.ENGLISH -> "Desk Clock Focus"
            AppLanguage.HINDI -> "Desk Clock Focus"
            AppLanguage.SIMPLIFIED_CHINESE -> "桌面时钟优先"
            AppLanguage.TRADITIONAL_CHINESE -> "桌面時鐘優先"
            AppLanguage.SPANISH -> "Reloj de escritorio"
            AppLanguage.FRENCH -> "Horloge de bureau"
            AppLanguage.PORTUGUESE -> "Relógio de mesa"
            AppLanguage.RUSSIAN -> "Настольные часы"
            AppLanguage.VIETNAMESE -> "Đồng hồ để bàn"
        }
    }

    companion object {
        fun fromId(id: String?): RearDisplayStyle =
            entries.firstOrNull { it.id == id } ?: AMBIENT_WEATHER
    }
}

/**
 * Xiaomi 17 Pro / 18 Pro Max 等の背面カメラ島カットアウト回避モード
 */
enum class RearCameraAvoidance(val id: String) {
    AUTO("auto"),
    AVOID_LEFT("avoid_left"),
    AVOID_RIGHT("avoid_right"),
    NONE("none");

    fun label(language: AppLanguage): String = when (this) {
        AUTO -> when (language) {
            AppLanguage.JAPANESE -> "自動 (OSカットアウト追従)"
            AppLanguage.KOREAN -> "자동 (OS 컷아웃 감지)"
            AppLanguage.ENGLISH -> "Auto (OS Cutout Insets)"
            AppLanguage.HINDI -> "Auto (OS Cutout Insets)"
            AppLanguage.SIMPLIFIED_CHINESE -> "自动 (跟随系统挖孔)"
            AppLanguage.TRADITIONAL_CHINESE -> "自動 (跟隨系統挖孔)"
            AppLanguage.SPANISH -> "Automático (Recorte OS)"
            AppLanguage.FRENCH -> "Auto (Découpe OS)"
            AppLanguage.PORTUGUESE -> "Automático (Recorte OS)"
            AppLanguage.RUSSIAN -> "Авто (вырез ОС)"
            AppLanguage.VIETNAMESE -> "Tự động (Theo khuyết camera)"
        }
        AVOID_LEFT -> when (language) {
            AppLanguage.JAPANESE -> "左カメラ回避 (Xiaomi 18 Pro Max推奨)"
            AppLanguage.KOREAN -> "왼쪽 카메라 회피 (Xiaomi 18 Pro Max 권장)"
            AppLanguage.ENGLISH -> "Avoid Left Cameras (Xiaomi 18 Pro Max)"
            AppLanguage.HINDI -> "Avoid Left Cameras (Xiaomi 18 Pro Max)"
            AppLanguage.SIMPLIFIED_CHINESE -> "避让左侧镜头 (Xiaomi 18 Pro Max 推荐)"
            AppLanguage.TRADITIONAL_CHINESE -> "避讓左側鏡頭 (Xiaomi 18 Pro Max 推薦)"
            AppLanguage.SPANISH -> "Evitar cámaras izq. (Xiaomi 18 Pro Max)"
            AppLanguage.FRENCH -> "Éviter caméras gauche (Xiaomi 18 Pro Max)"
            AppLanguage.PORTUGUESE -> "Evitar câmeras esq. (Xiaomi 18 Pro Max)"
            AppLanguage.RUSSIAN -> "Обход камер слева (Xiaomi 18 Pro Max)"
            AppLanguage.VIETNAMESE -> "Tránh camera trái (Xiaomi 18 Pro Max)"
        }
        AVOID_RIGHT -> when (language) {
            AppLanguage.JAPANESE -> "右カメラ回避"
            AppLanguage.KOREAN -> "오른쪽 카메라 회피"
            AppLanguage.ENGLISH -> "Avoid Right Cameras"
            AppLanguage.HINDI -> "Avoid Right Cameras"
            AppLanguage.SIMPLIFIED_CHINESE -> "避让右侧镜头"
            AppLanguage.TRADITIONAL_CHINESE -> "避讓右側鏡頭"
            AppLanguage.SPANISH -> "Evitar cámaras derechas"
            AppLanguage.FRENCH -> "Éviter caméras droite"
            AppLanguage.PORTUGUESE -> "Evitar câmeras direitas"
            AppLanguage.RUSSIAN -> "Обход камер справа"
            AppLanguage.VIETNAMESE -> "Tránh camera phải"
        }
        NONE -> when (language) {
            AppLanguage.JAPANESE -> "全面表示 (回避なし)"
            AppLanguage.KOREAN -> "전체 화면 (회피 없음)"
            AppLanguage.ENGLISH -> "Full Bleed (None)"
            AppLanguage.HINDI -> "Full Bleed (None)"
            AppLanguage.SIMPLIFIED_CHINESE -> "全屏铺满 (不避让)"
            AppLanguage.TRADITIONAL_CHINESE -> "全螢幕鋪滿 (不避讓)"
            AppLanguage.SPANISH -> "Pantalla completa"
            AppLanguage.FRENCH -> "Plein écran"
            AppLanguage.PORTUGUESE -> "Tela cheia"
            AppLanguage.RUSSIAN -> "На весь экран"
            AppLanguage.VIETNAMESE -> "Toàn màn hình"
        }
    }

    companion object {
        fun fromId(id: String?): RearCameraAvoidance =
            entries.firstOrNull { it.id == id } ?: AUTO
    }
}

/**
 * 背面ディスプレイの初期表示ページ
 */
enum class RearDisplayStartPage(val id: String, val pageIndex: Int) {
    HERO("hero", 0),
    HOURLY("hourly", 1),
    METRICS("metrics", 2),
    CLOCK("clock", 3);

    fun label(language: AppLanguage): String = when (this) {
        HERO -> when (language) {
            AppLanguage.JAPANESE -> "現在の天気"
            AppLanguage.KOREAN -> "현재 날씨"
            AppLanguage.ENGLISH -> "Current Weather"
            AppLanguage.HINDI -> "Current Weather"
            AppLanguage.SIMPLIFIED_CHINESE -> "当前天气"
            AppLanguage.TRADITIONAL_CHINESE -> "當前天氣"
            AppLanguage.SPANISH -> "Clima actual"
            AppLanguage.FRENCH -> "Météo actuelle"
            AppLanguage.PORTUGUESE -> "Clima atual"
            AppLanguage.RUSSIAN -> "Текущая погода"
            AppLanguage.VIETNAMESE -> "Thời tiết hiện tại"
        }
        HOURLY -> when (language) {
            AppLanguage.JAPANESE -> "時間別予報"
            AppLanguage.KOREAN -> "시간별 예보"
            AppLanguage.ENGLISH -> "Hourly Forecast"
            AppLanguage.HINDI -> "Hourly Forecast"
            AppLanguage.SIMPLIFIED_CHINESE -> "逐小时预报"
            AppLanguage.TRADITIONAL_CHINESE -> "逐小時預報"
            AppLanguage.SPANISH -> "Por horas"
            AppLanguage.FRENCH -> "Par heure"
            AppLanguage.PORTUGUESE -> "Por hora"
            AppLanguage.RUSSIAN -> "По часам"
            AppLanguage.VIETNAMESE -> "Theo giờ"
        }
        METRICS -> when (language) {
            AppLanguage.JAPANESE -> "風・湿度・UV"
            AppLanguage.KOREAN -> "바람·습도·자외선"
            AppLanguage.ENGLISH -> "Wind, Humidity & UV"
            AppLanguage.HINDI -> "Wind, Humidity & UV"
            AppLanguage.SIMPLIFIED_CHINESE -> "风速·湿度·紫外线"
            AppLanguage.TRADITIONAL_CHINESE -> "風速·濕度·紫外線"
            AppLanguage.SPANISH -> "Viento, humedad y UV"
            AppLanguage.FRENCH -> "Vent, humidité et UV"
            AppLanguage.PORTUGUESE -> "Vento, umidade e UV"
            AppLanguage.RUSSIAN -> "Ветер, влажность и УФ"
            AppLanguage.VIETNAMESE -> "Gió, độ ẩm & UV"
        }
        CLOCK -> when (language) {
            AppLanguage.JAPANESE -> "時計＆天気"
            AppLanguage.KOREAN -> "시계 및 날씨"
            AppLanguage.ENGLISH -> "Clock & Weather"
            AppLanguage.HINDI -> "Clock & Weather"
            AppLanguage.SIMPLIFIED_CHINESE -> "时钟与天气"
            AppLanguage.TRADITIONAL_CHINESE -> "時鐘與天氣"
            AppLanguage.SPANISH -> "Reloj y clima"
            AppLanguage.FRENCH -> "Horloge et météo"
            AppLanguage.PORTUGUESE -> "Relógio e clima"
            AppLanguage.RUSSIAN -> "Часы и погода"
            AppLanguage.VIETNAMESE -> "Đồng hồ & Thời tiết"
        }
    }

    companion object {
        fun fromId(id: String?): RearDisplayStartPage =
            entries.firstOrNull { it.id == id } ?: HERO
    }
}

data class RearDisplayConfig(
    val style: RearDisplayStyle = RearDisplayStyle.AMBIENT_WEATHER,
    val cameraAvoidance: RearCameraAvoidance = RearCameraAvoidance.AUTO,
    val startPage: RearDisplayStartPage = RearDisplayStartPage.HERO,
    val burnInShiftEnabled: Boolean = true,
    val keepScreenOn: Boolean = true,
    val autoCompactOnRearDisplay: Boolean = true,
    val shizukuAutoRecoverFromAod: Boolean = true,
    val shizukuProximityGuard: Boolean = true,
    val shizukuIntervalSeconds: Int = 8,
    val shizukuRearDpi: Int = 0,         // 0 = OS標準, 240..440 = Shizuku DPI 強制指定
    val shizukuRearRotation: Int = -1    // -1 = 自動, 0/1/2/3 = 0°/90°/180°/270° 固定
)

object RearDisplayPreferences {
    private const val PREFS_NAME = "expressive_weather_prefs"
    private const val KEY_STYLE = "rear_display_style"
    private const val KEY_CAMERA_AVOIDANCE = "rear_display_camera_avoidance"
    private const val KEY_START_PAGE = "rear_display_start_page"
    private const val KEY_BURN_IN_SHIFT = "rear_display_burn_in_shift"
    private const val KEY_KEEP_SCREEN_ON = "rear_display_keep_screen_on"
    private const val KEY_AUTO_COMPACT = "rear_display_auto_compact"
    private const val KEY_SHIZUKU_AUTO_RECOVER = "rear_display_shizuku_auto_recover"
    private const val KEY_SHIZUKU_PROXIMITY_GUARD = "rear_display_shizuku_proximity_guard"
    private const val KEY_SHIZUKU_INTERVAL_SEC = "rear_display_shizuku_interval_sec"
    private const val KEY_SHIZUKU_REAR_DPI = "rear_display_shizuku_rear_dpi"
    private const val KEY_SHIZUKU_REAR_ROTATION = "rear_display_shizuku_rear_rotation"

    private val _configFlow = MutableStateFlow(RearDisplayConfig())
    val configFlow: StateFlow<RearDisplayConfig> = _configFlow.asStateFlow()

    fun load(context: Context): RearDisplayConfig {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val rawDpi = prefs.getInt(KEY_SHIZUKU_REAR_DPI, 0)
        val rawRot = prefs.getInt(KEY_SHIZUKU_REAR_ROTATION, -1)
        val cfg = RearDisplayConfig(
            style = RearDisplayStyle.fromId(prefs.getString(KEY_STYLE, null)),
            cameraAvoidance = RearCameraAvoidance.fromId(prefs.getString(KEY_CAMERA_AVOIDANCE, null)),
            startPage = RearDisplayStartPage.fromId(prefs.getString(KEY_START_PAGE, null)),
            burnInShiftEnabled = prefs.getBoolean(KEY_BURN_IN_SHIFT, true),
            keepScreenOn = prefs.getBoolean(KEY_KEEP_SCREEN_ON, true),
            autoCompactOnRearDisplay = prefs.getBoolean(KEY_AUTO_COMPACT, true),
            shizukuAutoRecoverFromAod = prefs.getBoolean(KEY_SHIZUKU_AUTO_RECOVER, true),
            shizukuProximityGuard = prefs.getBoolean(KEY_SHIZUKU_PROXIMITY_GUARD, true),
            shizukuIntervalSeconds = prefs.getInt(KEY_SHIZUKU_INTERVAL_SEC, 8).coerceIn(5, 30),
            shizukuRearDpi = if (rawDpi == 0) 0 else rawDpi.coerceIn(160, 560),
            shizukuRearRotation = if (rawRot in 0..3) rawRot else -1
        )
        _configFlow.value = cfg
        return cfg
    }

    fun update(context: Context, transform: (RearDisplayConfig) -> RearDisplayConfig): RearDisplayConfig {
        val current = load(context)
        val updated = transform(current)
        val safeDpi = if (updated.shizukuRearDpi == 0) 0 else updated.shizukuRearDpi.coerceIn(160, 560)
        val safeRot = if (updated.shizukuRearRotation in 0..3) updated.shizukuRearRotation else -1
        val normalized = updated.copy(
            shizukuIntervalSeconds = updated.shizukuIntervalSeconds.coerceIn(5, 30),
            shizukuRearDpi = safeDpi,
            shizukuRearRotation = safeRot
        )
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putString(KEY_STYLE, normalized.style.id)
            .putString(KEY_CAMERA_AVOIDANCE, normalized.cameraAvoidance.id)
            .putString(KEY_START_PAGE, normalized.startPage.id)
            .putBoolean(KEY_BURN_IN_SHIFT, normalized.burnInShiftEnabled)
            .putBoolean(KEY_KEEP_SCREEN_ON, normalized.keepScreenOn)
            .putBoolean(KEY_AUTO_COMPACT, normalized.autoCompactOnRearDisplay)
            .putBoolean(KEY_SHIZUKU_AUTO_RECOVER, normalized.shizukuAutoRecoverFromAod)
            .putBoolean(KEY_SHIZUKU_PROXIMITY_GUARD, normalized.shizukuProximityGuard)
            .putInt(KEY_SHIZUKU_INTERVAL_SEC, normalized.shizukuIntervalSeconds)
            .putInt(KEY_SHIZUKU_REAR_DPI, normalized.shizukuRearDpi)
            .putInt(KEY_SHIZUKU_REAR_ROTATION, normalized.shizukuRearRotation)
            .apply()
        _configFlow.value = normalized
        return normalized
    }
}
