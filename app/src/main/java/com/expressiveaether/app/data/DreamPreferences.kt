package com.expressiveaether.app.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Android DayDream（スクリーンセーバー）の表示スタイル
 */
enum class DreamDisplayStyle(val id: String) {
    LIVE_WEATHER("live_weather"),
    NIGHT_DIM("night_dim"),
    OLED_BLACK("oled_black");

    fun label(language: AppLanguage): String = when (this) {
        LIVE_WEATHER -> when (language) {
            AppLanguage.JAPANESE -> "ライブ天候（メイン画面連動）"
            AppLanguage.KOREAN -> "라이브 날씨 (메인 화면 연동)"
            AppLanguage.ENGLISH -> "Live Weather (Main Screen)"
            AppLanguage.HINDI -> "Live Weather (Main Screen)"
            AppLanguage.SIMPLIFIED_CHINESE -> "动态天气（与主屏一致）"
            AppLanguage.TRADITIONAL_CHINESE -> "動態天氣（與主畫面一致）"
            AppLanguage.SPANISH -> "Clima en vivo (Pantalla principal)"
            AppLanguage.FRENCH -> "Météo en direct (Écran principal)"
            AppLanguage.PORTUGUESE -> "Clima ao vivo (Tela principal)"
            AppLanguage.RUSSIAN -> "Живая погода (как на главном)"
            AppLanguage.VIETNAMESE -> "Thời tiết sống động (như màn chính)"
        }
        NIGHT_DIM -> when (language) {
            AppLanguage.JAPANESE -> "ナイトディム（夜間自動減光）"
            AppLanguage.KOREAN -> "나이트 딤 (야간 자동 감광)"
            AppLanguage.ENGLISH -> "Night Dim (Bedside Friendly)"
            AppLanguage.HINDI -> "Night Dim (Bedside Friendly)"
            AppLanguage.SIMPLIFIED_CHINESE -> "夜间柔光（床头模式）"
            AppLanguage.TRADITIONAL_CHINESE -> "夜間柔光（床頭模式）"
            AppLanguage.SPANISH -> "Atenuación nocturna"
            AppLanguage.FRENCH -> "Mode nuit tamisé"
            AppLanguage.PORTUGUESE -> "Modo noturno suave"
            AppLanguage.RUSSIAN -> "Ночное затемнение"
            AppLanguage.VIETNAMESE -> "Giảm sáng ban đêm"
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
            AppLanguage.VIETNAMESE -> "Đen thuần (OLED)"
        }
    }

    companion object {
        fun fromId(id: String?): DreamDisplayStyle =
            entries.firstOrNull { it.id == id } ?: LIVE_WEATHER
    }
}

data class DreamConfig(
    val style: DreamDisplayStyle = DreamDisplayStyle.LIVE_WEATHER,
    val showHourlyCard: Boolean = true,
    val showMetricsCard: Boolean = true,
    val showWeeklyCardOnLargeScreen: Boolean = true,
    val showSeconds: Boolean = false,
    val burnInShiftEnabled: Boolean = true,
    val rotateSavedCities: Boolean = false,
    val interactiveMode: Boolean = false
)

object DreamPreferences {
    private const val PREFS_NAME = "expressive_weather_prefs"
    private const val KEY_STYLE = "dream_display_style"
    private const val KEY_SHOW_HOURLY = "dream_show_hourly"
    private const val KEY_SHOW_METRICS = "dream_show_metrics"
    private const val KEY_SHOW_WEEKLY = "dream_show_weekly"
    private const val KEY_SHOW_SECONDS = "dream_show_seconds"
    private const val KEY_BURN_IN_SHIFT = "dream_burn_in_shift"
    private const val KEY_ROTATE_CITIES = "dream_rotate_cities"
    private const val KEY_INTERACTIVE = "dream_interactive_mode"

    private val _configFlow = MutableStateFlow(DreamConfig())
    val configFlow: StateFlow<DreamConfig> = _configFlow.asStateFlow()

    fun load(context: Context): DreamConfig {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val cfg = DreamConfig(
            style = DreamDisplayStyle.fromId(prefs.getString(KEY_STYLE, null)),
            showHourlyCard = prefs.getBoolean(KEY_SHOW_HOURLY, true),
            showMetricsCard = prefs.getBoolean(KEY_SHOW_METRICS, true),
            showWeeklyCardOnLargeScreen = prefs.getBoolean(KEY_SHOW_WEEKLY, true),
            showSeconds = prefs.getBoolean(KEY_SHOW_SECONDS, false),
            burnInShiftEnabled = prefs.getBoolean(KEY_BURN_IN_SHIFT, true),
            rotateSavedCities = prefs.getBoolean(KEY_ROTATE_CITIES, false),
            interactiveMode = prefs.getBoolean(KEY_INTERACTIVE, false)
        )
        _configFlow.value = cfg
        return cfg
    }

    fun update(context: Context, transform: (DreamConfig) -> DreamConfig): DreamConfig {
        val current = load(context)
        val updated = transform(current)
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putString(KEY_STYLE, updated.style.id)
            .putBoolean(KEY_SHOW_HOURLY, updated.showHourlyCard)
            .putBoolean(KEY_SHOW_METRICS, updated.showMetricsCard)
            .putBoolean(KEY_SHOW_WEEKLY, updated.showWeeklyCardOnLargeScreen)
            .putBoolean(KEY_SHOW_SECONDS, updated.showSeconds)
            .putBoolean(KEY_BURN_IN_SHIFT, updated.burnInShiftEnabled)
            .putBoolean(KEY_ROTATE_CITIES, updated.rotateSavedCities)
            .putBoolean(KEY_INTERACTIVE, updated.interactiveMode)
            .apply()
        _configFlow.value = updated
        return updated
    }
}
