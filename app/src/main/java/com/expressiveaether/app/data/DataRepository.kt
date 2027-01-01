package com.expressiveaether.app.data

import android.content.Context
import android.content.SharedPreferences
import android.util.Log
import androidx.room.withTransaction
import com.expressiveaether.app.BuildConfig
import com.expressiveaether.app.data.local.LocationKeyNormalizer
import com.expressiveaether.app.data.local.SavedCityDao
import com.expressiveaether.app.data.local.SavedCityEntity
import com.expressiveaether.app.data.local.WeatherCacheEntity
import com.expressiveaether.app.data.local.WeatherDao
import com.expressiveaether.app.data.local.WeatherDatabase
import com.expressiveaether.app.theme.ThemeMode
import com.expressiveaether.app.theme.AccentColorMode
import com.expressiveaether.app.theme.ThemePreset
import com.expressiveaether.app.ui.components.BentoCardType
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.SimpleTimeZone
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.roundToInt
import kotlinx.serialization.encodeToString

/**
 * 天気データ取得状態を表す Result クラス
 */
sealed interface WeatherStreamResult {
    data object Loading : WeatherStreamResult
    data class Success(val data: WeatherData, val isStale: Boolean, val isFromCache: Boolean = false) : WeatherStreamResult
    data class Error(val message: String, val cachedData: WeatherData? = null) : WeatherStreamResult
}

class WeatherRepository(
    private var weatherDao: WeatherDao? = null,
    private var savedCityDao: SavedCityDao? = null,
    context: Context? = null
) {
    val context: Context? = context?.applicationContext

    private val prefs: SharedPreferences? by lazy {
        this.context?.getSharedPreferences("expressive_weather_prefs", Context.MODE_PRIVATE)
    }
    private val fallbackPrefs = ConcurrentHashMap<String, Any>()

    private fun getPrefString(key: String, default: String? = null): String? {
        val p = prefs
        return if (p != null) p.getString(key, default) else (fallbackPrefs[key] as? String ?: default)
    }

    private fun putPrefString(key: String, value: String) {
        val p = prefs
        if (p != null) {
            p.edit().putString(key, value).apply()
        } else {
            fallbackPrefs[key] = value
        }
    }

    private fun getPrefBoolean(key: String, default: Boolean): Boolean {
        val p = prefs
        return if (p != null) p.getBoolean(key, default) else (fallbackPrefs[key] as? Boolean ?: default)
    }

    private fun putPrefBoolean(key: String, value: Boolean) {
        val p = prefs
        if (p != null) {
            p.edit().putBoolean(key, value).apply()
        } else {
            fallbackPrefs[key] = value
        }
    }

    private fun getPrefInt(key: String, default: Int): Int {
        val p = prefs
        return if (p != null) p.getInt(key, default) else (fallbackPrefs[key] as? Int ?: default)
    }

    private fun putPrefInt(key: String, value: Int) {
        val p = prefs
        if (p != null) {
            p.edit().putInt(key, value).apply()
        } else {
            fallbackPrefs[key] = value
        }
    }

    init {
        val appCtx = this.context
        if (appCtx != null) {
            val db = try {
                com.expressiveaether.app.data.local.WeatherDatabase.getInstance(appCtx)
            } catch (e: Exception) {
                Log.w("WeatherRepository", "Could not get WeatherDatabase instance: ${e.message}")
                null
            }
            if (weatherDao == null && db != null) {
                weatherDao = db.weatherDao()
            }
            if (savedCityDao == null && db != null) {
                savedCityDao = db.savedCityDao()
            }
        }
    }

    val defaultCity: City = City("pakur", "पाकुड़", "Pakur", "भारत", 24.6337, 87.8460, isFavorite = true)

    fun getLastSelectedCity(): City {
        val json = getPrefString("last_selected_city_json", null)
        if (json != null) {
            try {
                return WeatherJsonSerializer.json.decodeFromString<City>(json)
            } catch (_: Exception) {}
        }
        return defaultCity
    }

    fun setLastSelectedCity(city: City) {
        try {
            val json = WeatherJsonSerializer.json.encodeToString(city)
            putPrefString("last_selected_city_json", json)
        } catch (_: Exception) {}
    }

    fun getLastResolvedLocationCity(): City? {
        val json = getPrefString(KEY_LAST_RESOLVED_LOCATION_CITY, null) ?: return null
        return try {
            WeatherJsonSerializer.json.decodeFromString<City>(json)
        } catch (_: Exception) {
            null
        }
    }

    fun setLastResolvedLocationCity(city: City) {
        try {
            val json = WeatherJsonSerializer.json.encodeToString(city)
            putPrefString(KEY_LAST_RESOLVED_LOCATION_CITY, json)
        } catch (_: Exception) {}
    }

    /**
     * バックグラウンド更新や初期起動時にGPSが一時取得できない場合の最適な現在地フォールバックを返す。
     * 直近の実測GPS解決都市 → ユーザーが最後に選択した非デフォルト都市 → null の順に解決する。
     */
    fun resolveFallbackCurrentCityOrNull(): City? {
        getLastResolvedLocationCity()?.let { return it }
        val lastSelected = getLastSelectedCity()
        if (lastSelected.id != defaultCity.id) {
            return lastSelected
        }
        return null
    }

    fun resolveFallbackCurrentCity(): City {
        return resolveFallbackCurrentCityOrNull() ?: defaultCity
    }

    /**
     * 通知（雨雲接近・気象警報）の対象として許可された都市のみを解決する。
     * - 位置情報権限あり: 実測GPS現在地（または直近のGPS解決都市）
     * - 位置情報権限なし / GPS未取得時: ユーザーが「登録した地名 (savedCities)」に含まれている都市のみ
     * - 未登録の検索プレビュー都市やフォールバック東京は null を返し、誤通知を防止する。
     */
    suspend fun resolveNotificationTargetCityOrNull(
        hasLocationPermission: Boolean,
        liveGpsCity: City? = null
    ): City? {
        if (hasLocationPermission) {
            if (liveGpsCity != null) return liveGpsCity
            getLastResolvedLocationCity()?.let { return it }
        }
        val savedCities = getAllSavedCities()
        if (savedCities.isEmpty()) return null
        val lastSelected = getLastSelectedCity()
        val matchedLast = savedCities.firstOrNull { saved ->
            isSameCityForNotification(saved, lastSelected)
        }
        return matchedLast ?: savedCities.firstOrNull()
    }

    suspend fun getAllSavedCities(): List<City> = withContext(Dispatchers.IO) {
        val dao = savedCityDao
        if (dao != null) {
            dao.getAllSavedCitiesOnce().map { it.toCity() }
        } else {
            memorySavedCities.values.toList()
        }
    }

    companion object {
        internal fun isSameCityForNotification(a: City, b: City): Boolean {
            if (a.id.isNotBlank() && a.id == b.id && a.id != "current") return true
            return LocationKeyNormalizer.normalize(a.latitude, a.longitude) ==
                LocationKeyNormalizer.normalize(b.latitude, b.longitude)
        }

        /**
         * 指定された都市が通知（雨雲接近・気象警報）の対象として適格かを判定する。
         * 実測GPS現在地、またはユーザーが明示的に登録した都市 (`savedCities`) のみ true を返す。
         */
        internal fun isCityEligibleForNotifications(
            city: City,
            hasLocationPermission: Boolean,
            resolvedGpsCity: City?,
            savedCities: List<City>
        ): Boolean {
            if (hasLocationPermission && resolvedGpsCity != null && isSameCityForNotification(city, resolvedGpsCity)) {
                return true
            }
            return savedCities.any { saved -> isSameCityForNotification(saved, city) }
        }

        // キャッシュ有効期間：30分（30分以内ならフレッシュとみなし裏での再取得は行わない）
        const val CACHE_STALE_DURATION_MS = 30 * 60 * 1000L
        // キャッシュ保持上限期間：7日（7日以上経過した不要レコードをクリーンアップ）
        const val CACHE_CLEANUP_THRESHOLD_MS = 7 * 24 * 60 * 60 * 1000L

        private val sharedScope = CoroutineScope(Dispatchers.IO + SupervisorJob())
        private val sharedMemoryCache = ConcurrentHashMap<String, WeatherData>()
        private val sharedActiveFetches = ConcurrentHashMap<String, Job>()
        private val recentSearchLock = Any()
        private val cityOpMutex = Mutex()

        @Volatile
        private var lastCleanupAtMillis: Long = 0L

        private val _settingsVersion = MutableStateFlow(0L)
        val settingsVersion: StateFlow<Long> = _settingsVersion.asStateFlow()

        private val _forceRefreshVersion = MutableStateFlow(0L)
        val forceRefreshVersion: StateFlow<Long> = _forceRefreshVersion.asStateFlow()

        private val _externalCitySelection = MutableStateFlow<Pair<Long, City>?>(null)
        val externalCitySelection: StateFlow<Pair<Long, City>?> = _externalCitySelection.asStateFlow()

        val previewConditionOverride = MutableStateFlow<Pair<WeatherCondition?, Boolean?>?>(null)

        const val EXTRA_CITY_JSON = "extra_city_json"
        const val EXTRA_INITIAL_DAY = "extra_initial_day"
        const val EXTRA_INITIAL_HOUR = "extra_initial_hour"

        fun notifySettingsChanged() {
            _settingsVersion.value = _settingsVersion.value + 1L
        }

        fun requestForceRefresh() {
            _forceRefreshVersion.value = _forceRefreshVersion.value + 1L
        }

        fun notifyExternalCitySelected(city: City) {
            val nextVersion = (_externalCitySelection.value?.first ?: 0L) + 1L
            _externalCitySelection.value = nextVersion to city
        }

        fun encodeCityJson(city: City?): String? {
            if (city == null) return null
            return try {
                WeatherJsonSerializer.json.encodeToString(city)
            } catch (_: Exception) {
                null
            }
        }

        fun decodeCityJsonOrDefault(cityJson: String?, repo: WeatherRepository): City {
            if (!cityJson.isNullOrBlank()) {
                try {
                    return WeatherJsonSerializer.json.decodeFromString<City>(cityJson)
                } catch (_: Exception) {}
            }
            return repo.getLastSelectedCity()
        }

        fun getAlertNotificationThreshold(context: Context): AlertNotificationThreshold {
            val prefs = context.applicationContext.getSharedPreferences("expressive_weather_prefs", Context.MODE_PRIVATE)
            val id = prefs.getString("alert_notification_threshold", null)
            return AlertNotificationThreshold.fromId(id)
        }

        fun isLiveAlertNotificationEnabled(context: Context): Boolean {
            val prefs = context.applicationContext.getSharedPreferences("expressive_weather_prefs", Context.MODE_PRIVATE)
            return prefs.getBoolean("live_alert_notification_enabled", true)
        }

        private const val KEY_LAST_RESOLVED_LOCATION_CITY = "last_resolved_location_city_json"

        fun getLastResolvedLocationCity(context: Context): City? {
            val prefs = context.applicationContext.getSharedPreferences("expressive_weather_prefs", Context.MODE_PRIVATE)
            val json = prefs.getString(KEY_LAST_RESOLVED_LOCATION_CITY, null) ?: return null
            return try {
                WeatherJsonSerializer.json.decodeFromString<City>(json)
            } catch (_: Exception) {
                null
            }
        }

        fun setLastResolvedLocationCity(context: Context, city: City) {
            try {
                val json = WeatherJsonSerializer.json.encodeToString(city)
                context.applicationContext.getSharedPreferences("expressive_weather_prefs", Context.MODE_PRIVATE)
                    .edit()
                    .putString(KEY_LAST_RESOLVED_LOCATION_CITY, json)
                    .apply()
            } catch (_: Exception) {}
        }

        fun resolveTestCityName(context: Context, fallback: String = "千代田区"): String {
            val resolved = getLastResolvedLocationCity(context)?.name?.takeIf { it.isNotBlank() }
            if (resolved != null) return resolved
            val prefs = context.applicationContext.getSharedPreferences("expressive_weather_prefs", Context.MODE_PRIVATE)
            val lastSelectedJson = prefs.getString("last_selected_city_json", null)
            if (lastSelectedJson != null) {
                try {
                    val lastSelected = WeatherJsonSerializer.json.decodeFromString<City>(lastSelectedJson)
                    if (lastSelected.id != "tokyo" && lastSelected.name.isNotBlank()) {
                        return lastSelected.name
                    }
                } catch (_: Exception) {}
            }
            return fallback
        }

        fun getWeatherUpdateInterval(context: Context): WeatherUpdateInterval {
            val prefs = context.applicationContext.getSharedPreferences("expressive_weather_prefs", Context.MODE_PRIVATE)
            val minutes = prefs.getInt("weather_update_interval_minutes", WeatherUpdateInterval.DEFAULT.minutes)
            return WeatherUpdateInterval.fromMinutes(minutes)
        }

        fun setWeatherUpdateInterval(context: Context, interval: WeatherUpdateInterval) {
            context.applicationContext.getSharedPreferences("expressive_weather_prefs", Context.MODE_PRIVATE)
                .edit()
                .putInt("weather_update_interval_minutes", interval.minutes)
                .apply()
            notifySettingsChanged()
        }

        fun isSetupCompleted(context: Context): Boolean {
            val prefs = context.applicationContext.getSharedPreferences("expressive_weather_prefs", Context.MODE_PRIVATE)
            return prefs.getBoolean("setup_completed", false)
        }

        fun setSetupCompleted(context: Context, completed: Boolean) {
            val prefs = context.applicationContext.getSharedPreferences("expressive_weather_prefs", Context.MODE_PRIVATE)
            val editor = prefs.edit().putBoolean("setup_completed", completed)
            if (!prefs.contains("theme_mode")) {
                editor.putString("theme_mode", ThemeMode.WEATHER.id)
            }
            editor.apply()
            notifySettingsChanged()
        }
    }

    private val memoryCache = sharedMemoryCache
    private val memorySavedCities = ConcurrentHashMap<String, City>()
    private val _fallbackSavedCitiesFlow = MutableStateFlow<List<City>>(emptyList())
    private val repositoryScope = sharedScope
    private val activeFetches = sharedActiveFetches

    fun getTemperatureUnit(): TemperatureUnit {
        val name = getPrefString("temperature_unit", TemperatureUnit.CELSIUS.name)
        return try {
            if (name != null) TemperatureUnit.valueOf(name) else TemperatureUnit.CELSIUS
        } catch (_: Exception) {
            TemperatureUnit.CELSIUS
        }
    }

    fun setTemperatureUnit(unit: TemperatureUnit) {
        putPrefString("temperature_unit", unit.name)
        notifySettingsChanged()
    }

    fun getBentoCardOrder(): List<BentoCardType> {
        val raw = getPrefString("bento_card_order", null) ?: return BentoCardType.DEFAULT_ORDER
        val parsed = raw.split(",").mapNotNull { name ->
            runCatching { BentoCardType.valueOf(name) }.getOrNull()
        }
        val missing = BentoCardType.DEFAULT_ORDER.filterNot { it in parsed }
        return if (parsed.isEmpty()) BentoCardType.DEFAULT_ORDER else (parsed + missing).distinct()
    }

    fun setBentoCardOrder(order: List<BentoCardType>) {
        val encoded = order.joinToString(",") { it.name }
        putPrefString("bento_card_order", encoded)
        notifySettingsChanged()
    }

    fun getHiddenBentoCards(): Set<BentoCardType> {
        val raw = getPrefString("hidden_bento_cards", null) ?: return emptySet()
        if (raw.isBlank()) return emptySet()
        return raw.split(",").mapNotNull { name ->
            runCatching { BentoCardType.valueOf(name) }.getOrNull()
        }.toSet()
    }

    fun setHiddenBentoCards(hidden: Set<BentoCardType>) {
        val encoded = hidden.joinToString(",") { it.name }
        putPrefString("hidden_bento_cards", encoded)
        notifySettingsChanged()
    }

    fun isHomeHourlyVisible(): Boolean = getPrefBoolean("home_show_hourly", true)
    fun setHomeHourlyVisible(visible: Boolean) {
        putPrefBoolean("home_show_hourly", visible)
        notifySettingsChanged()
    }

    fun isHomeWeeklyVisible(): Boolean = getPrefBoolean("home_show_weekly", true)
    fun setHomeWeeklyVisible(visible: Boolean) {
        putPrefBoolean("home_show_weekly", visible)
        notifySettingsChanged()
    }

    fun isHomeRadarVisible(): Boolean = getPrefBoolean("home_show_radar", true)
    fun setHomeRadarVisible(visible: Boolean) {
        putPrefBoolean("home_show_radar", visible)
        notifySettingsChanged()
    }

    fun isAmbientSoundEnabled(): Boolean = getPrefBoolean("ambient_sound_enabled", false)

    fun setAmbientSoundEnabled(enabled: Boolean) {
        putPrefBoolean("ambient_sound_enabled", enabled)
        notifySettingsChanged()
    }

    fun isMorningBriefingEnabled(): Boolean = getPrefBoolean("morning_briefing_enabled", false)

    fun setMorningBriefingEnabled(enabled: Boolean) {
        putPrefBoolean("morning_briefing_enabled", enabled)
        notifySettingsChanged()
    }

    /** Minutes after midnight (local time) for the daily morning briefing. */
    fun getMorningBriefingTimeMinutes(): Int = getPrefInt("morning_briefing_time_minutes", 7 * 60)

    fun setMorningBriefingTimeMinutes(minutes: Int) {
        putPrefInt("morning_briefing_time_minutes", minutes.coerceIn(0, 1439))
        notifySettingsChanged()
    }

    fun getThemePreset(): ThemePreset {
        val savedId = getPrefString("theme_preset", null)
        if (savedId != null) {
            return ThemePreset.fromId(savedId)
        }
        val adaptive = getPrefBoolean("weather_adaptive_theme_enabled", true)
        return if (adaptive) ThemePreset.WEATHER else ThemePreset.SYSTEM
    }

    fun setThemePreset(preset: ThemePreset) {
        val p = prefs
        if (p != null) {
            p.edit()
                .putString("theme_preset", preset.id)
                .putBoolean("weather_adaptive_theme_enabled", preset == ThemePreset.WEATHER)
                .apply()
        } else {
            fallbackPrefs["theme_preset"] = preset.id
            fallbackPrefs["weather_adaptive_theme_enabled"] = (preset == ThemePreset.WEATHER)
        }
        notifySettingsChanged()
    }

    fun isWeatherAdaptiveThemeEnabled(): Boolean {
        return getThemePreset() == ThemePreset.WEATHER
    }

    fun setThemeMode(mode: ThemeMode) {
        putPrefString("theme_mode", mode.id)
        notifySettingsChanged()
    }

    fun getThemeMode(): ThemeMode {
        val id = getPrefString("theme_mode", ThemeMode.WEATHER.id)
        return ThemeMode.fromId(id)
    }

    fun setWeatherAdaptiveThemeEnabled(enabled: Boolean) {
        setThemePreset(if (enabled) ThemePreset.WEATHER else ThemePreset.SKY_OCEAN)
    }

    fun getWindSpeedUnit(): WindSpeedUnit {
        val name = getPrefString("wind_speed_unit", WindSpeedUnit.FOLLOW_LANGUAGE.name)
        return try {
            if (name != null) WindSpeedUnit.valueOf(name) else WindSpeedUnit.FOLLOW_LANGUAGE
        } catch (_: Exception) {
            WindSpeedUnit.FOLLOW_LANGUAGE
        }
    }

    fun setWindSpeedUnit(unit: WindSpeedUnit) {
        putPrefString("wind_speed_unit", unit.name)
        notifySettingsChanged()
    }

    fun getHapticIntensity(): HapticIntensity {
        val id = getPrefString("haptic_intensity", HapticIntensity.STANDARD.id)
        return HapticIntensity.fromId(id)
    }

    fun setHapticIntensity(intensity: HapticIntensity) {
        putPrefString("haptic_intensity", intensity.id)
        notifySettingsChanged()
    }

    fun isWeatherHapticsEnabled(): Boolean {
        return getPrefBoolean("weather_haptics_enabled", true)
    }

    fun setWeatherHapticsEnabled(enabled: Boolean) {
        putPrefBoolean("weather_haptics_enabled", enabled)
        notifySettingsChanged()
    }

    fun getFrostedGlassEnabled(): Boolean {
        return getPrefBoolean("frosted_glass_enabled", true)
    }

    fun setFrostedGlassEnabled(enabled: Boolean) {
        putPrefBoolean("frosted_glass_enabled", enabled)
        notifySettingsChanged()
    }

    fun getFrostedGlassOpacity(): Float {
        val raw = getPrefString("frosted_glass_opacity", null)?.toFloatOrNull()
        return (raw ?: 0.72f).coerceIn(0.40f, 0.95f)
    }

    fun setFrostedGlassOpacity(opacity: Float) {
        val clamped = opacity.coerceIn(0.40f, 0.95f)
        putPrefString("frosted_glass_opacity", String.format(Locale.US, "%.2f", clamped))
        notifySettingsChanged()
    }

    fun getAccentColorMode(): AccentColorMode {
        val savedId = getPrefString("accent_color_mode", null)
        AccentColorMode.fromId(savedId)?.let { return it }
        val legacyColorful = getPrefBoolean("colorful_shapes_enabled", true)
        return if (legacyColorful) AccentColorMode.CLASSIC_VIVID else AccentColorMode.MATERIAL_YOU_TONAL
    }

    fun setAccentColorMode(mode: AccentColorMode) {
        putPrefString("accent_color_mode", mode.id)
        putPrefBoolean("colorful_shapes_enabled", mode.isColorful)
        notifySettingsChanged()
    }

    fun getColorfulShapesEnabled(): Boolean {
        return getAccentColorMode().isColorful
    }

    fun setColorfulShapesEnabled(enabled: Boolean) {
        setAccentColorMode(
            if (enabled) AccentColorMode.CLASSIC_VIVID else AccentColorMode.MATERIAL_YOU_TONAL
        )
    }

    fun getRadarDebugZoomEnabled(): Boolean {
        return getPrefBoolean("radar_debug_zoom_enabled", false)
    }

    fun setRadarDebugZoomEnabled(enabled: Boolean) {
        putPrefBoolean("radar_debug_zoom_enabled", enabled)
        notifySettingsChanged()
    }

    fun getRadarDebugSourceEnabled(): Boolean {
        return getPrefBoolean("radar_debug_source_enabled", true)
    }

    fun setRadarDebugSourceEnabled(enabled: Boolean) {
        putPrefBoolean("radar_debug_source_enabled", enabled)
        notifySettingsChanged()
    }

    fun getShowAllJapanRadarLayers(): Boolean {
        return getPrefBoolean("radar_debug_show_all_japan_layers", false)
    }

    fun setShowAllJapanRadarLayers(enabled: Boolean) {
        putPrefBoolean("radar_debug_show_all_japan_layers", enabled)
        notifySettingsChanged()
    }

    fun getWindRadarEnabled(): Boolean {
        return getPrefBoolean("experimental_wind_radar_enabled", true)
    }

    fun setWindRadarEnabled(enabled: Boolean) {
        putPrefBoolean("experimental_wind_radar_enabled", enabled)
        notifySettingsChanged()
    }

    fun getAqiMapEnabled(): Boolean {
        return getPrefBoolean("experimental_aqi_map_enabled", true)
    }

    fun setAqiMapEnabled(enabled: Boolean) {
        putPrefBoolean("experimental_aqi_map_enabled", enabled)
        notifySettingsChanged()
    }

    fun getAiWeatherSummaryEnabled(): Boolean {
        return getPrefBoolean("experimental_ai_weather_summary_enabled", false)
    }

    fun setAiWeatherSummaryEnabled(enabled: Boolean) {
        putPrefBoolean("experimental_ai_weather_summary_enabled", enabled)
        notifySettingsChanged()
    }

    fun getGdacsAlertsEnabled(): Boolean {
        return getPrefBoolean("gdacs_alerts_enabled", false)
    }

    fun setGdacsAlertsEnabled(enabled: Boolean) {
        putPrefBoolean("gdacs_alerts_enabled", enabled)
        notifySettingsChanged()
    }

    // Expressive Aether: NDMA SACHET (India) alerts are ON by default — they are
    // India's primary severe-weather warning channel.
    fun getSachetAlertsEnabled(): Boolean {
        return getPrefBoolean("sachet_alerts_enabled", true)
    }

    fun setSachetAlertsEnabled(enabled: Boolean) {
        putPrefBoolean("sachet_alerts_enabled", enabled)
        notifySettingsChanged()
    }

    fun getWmoAlertsEnabled(): Boolean {
        return getPrefBoolean("wmo_alerts_enabled", true)
    }

    fun setWmoAlertsEnabled(enabled: Boolean) {
        putPrefBoolean("wmo_alerts_enabled", enabled)
        notifySettingsChanged()
    }

    fun getMeteoAlarmAlertsEnabled(): Boolean {
        return getPrefBoolean("meteoalarm_alerts_enabled", true)
    }

    fun setMeteoAlarmAlertsEnabled(enabled: Boolean) {
        putPrefBoolean("meteoalarm_alerts_enabled", enabled)
        notifySettingsChanged()
    }

    fun isWmoAlwaysEnabled(): Boolean {
        return getPrefBoolean("wmo_always_enabled", false)
    }

    fun setWmoAlwaysEnabled(enabled: Boolean) {
        putPrefBoolean("wmo_always_enabled", enabled)
        notifySettingsChanged()
    }

    fun isLiveAlertNotificationEnabled(): Boolean {
        return getPrefBoolean("live_alert_notification_enabled", true)
    }

    fun setLiveAlertNotificationEnabled(enabled: Boolean) {
        putPrefBoolean("live_alert_notification_enabled", enabled)
        if (enabled) {
            context?.let {
                PrecipitationLiveNotificationManager.clearDismissalSuppression(it)
                KikikuruNotificationManager.clearDismissalSuppression(it)
            }
        }
        notifySettingsChanged()
    }

    fun getWeatherUpdateInterval(): WeatherUpdateInterval {
        val ctx = context
        if (ctx != null) return Companion.getWeatherUpdateInterval(ctx)
        val minutes = getPrefInt("weather_update_interval_minutes", WeatherUpdateInterval.DEFAULT.minutes)
        return WeatherUpdateInterval.fromMinutes(minutes)
    }

    fun setWeatherUpdateInterval(interval: WeatherUpdateInterval) {
        val ctx = context
        if (ctx != null) {
            Companion.setWeatherUpdateInterval(ctx, interval)
        } else {
            putPrefInt("weather_update_interval_minutes", interval.minutes)
            notifySettingsChanged()
        }
    }

    fun isSetupCompleted(): Boolean {
        val ctx = context
        if (ctx != null) return Companion.isSetupCompleted(ctx)
        return getPrefBoolean("setup_completed", false)
    }

    fun setSetupCompleted(completed: Boolean) {
        val ctx = context
        if (ctx != null) {
            Companion.setSetupCompleted(ctx, completed)
        } else {
            putPrefBoolean("setup_completed", completed)
            notifySettingsChanged()
        }
    }

    fun getAlertNotificationThreshold(): AlertNotificationThreshold {
        val id = getPrefString("alert_notification_threshold", null)
        return AlertNotificationThreshold.fromId(id)
    }

    fun setAlertNotificationThreshold(threshold: AlertNotificationThreshold) {
        putPrefString("alert_notification_threshold", threshold.id)
        notifySettingsChanged()
    }

    fun getKikikuruTestEnabled(): Boolean {
        return getPrefBoolean("kikikuru_test_enabled", false)
    }

    fun setKikikuruTestEnabled(enabled: Boolean) {
        putPrefBoolean("kikikuru_test_enabled", enabled)
        notifySettingsChanged()
    }

    fun getNwsTestEnabled(): Boolean {
        return getPrefBoolean("nws_test_enabled", false)
    }

    fun setNwsTestEnabled(enabled: Boolean) {
        putPrefBoolean("nws_test_enabled", enabled)
        notifySettingsChanged()
    }

    fun getGdacsTestEnabled(): Boolean {
        return getPrefBoolean("gdacs_test_enabled", false)
    }

    fun setGdacsTestEnabled(enabled: Boolean) {
        putPrefBoolean("gdacs_test_enabled", enabled)
        notifySettingsChanged()
    }

    fun getWmoTestEnabled(): Boolean {
        return getPrefBoolean("wmo_test_enabled", false)
    }

    fun setWmoTestEnabled(enabled: Boolean) {
        putPrefBoolean("wmo_test_enabled", enabled)
        notifySettingsChanged()
    }

    fun getMeteoAlarmTestEnabled(): Boolean {
        return getPrefBoolean("meteoalarm_test_enabled", false)
    }

    fun setMeteoAlarmTestEnabled(enabled: Boolean) {
        putPrefBoolean("meteoalarm_test_enabled", enabled)
        notifySettingsChanged()
    }

    fun getMemoryCachedWeatherOrNull(city: City): WeatherData? {
        val locationKey = LocationKeyNormalizer.normalize(city.latitude, city.longitude)
        return memoryCache[locationKey]?.copy(city = city)
    }

    suspend fun getCachedWeatherOrNull(city: City): WeatherData? = withContext(Dispatchers.IO) {
        getMemoryCachedWeatherOrNull(city)?.let { return@withContext it }
        val locationKey = LocationKeyNormalizer.normalize(city.latitude, city.longitude)
        val cachedEntity = try {
            weatherDao?.getWeatherOnce(locationKey)
        } catch (_: Exception) {
            null
        } ?: return@withContext null
        try {
            val deserialized = WeatherJsonSerializer.deserialize(cachedEntity.weatherDataJson)?.copy(
                city = city,
                fetchedAtMillis = cachedEntity.fetchedAt
            )
            if (deserialized != null) {
                memoryCache[locationKey] = deserialized
            }
            deserialized
        } catch (_: Exception) {
            null
        }
    }

    fun getLanguage(): AppLanguage {
        val code = getPrefString("app_language", null)
        if (code != null) {
            return AppLanguage.fromCode(code)
        }
        val systemLocale = Locale.getDefault()
        return AppLanguage.fromCode(systemLocale.toLanguageTag())
    }

    fun setLanguage(language: AppLanguage) {
        putPrefString("app_language", language.code)
        notifySettingsChanged()
    }

    suspend fun clearCache() = withContext(Dispatchers.IO) {
        memoryCache.clear()
        weatherDao?.deleteAll()
    }

    /**
     * 登録都市（お気に入り都市）のリアルタイム監視ストリーム
     */
    fun getSavedCitiesStream(): Flow<List<City>> {
        val dao = savedCityDao
        return if (dao != null) {
            dao.getAllSavedCitiesStream().map { list -> list.map { it.toCity() } }
        } else {
            _fallbackSavedCitiesFlow
        }
    }

    private suspend fun <T> withCityTransaction(block: suspend () -> T): T {
        return cityOpMutex.withLock {
            val ctx = context
            if (ctx != null) {
                WeatherDatabase.getInstance(ctx).withTransaction { block() }
            } else {
                block()
            }
        }
    }

    /**
     * 都市の登録（Roomデータベースへの永続化）
     */
    suspend fun saveCity(city: City) = withContext(Dispatchers.IO) {
        val dao = savedCityDao
        if (dao != null) {
            withCityTransaction {
                val entity = SavedCityEntity.fromCity(city)
                val existing = dao.findMatchingCity(entity.id, entity.latitude, entity.longitude)
                val merged = if (existing != null) {
                    entity.copy(id = existing.id, savedAt = existing.savedAt)
                } else {
                    entity
                }
                dao.insertOrUpdate(merged)
            }
        } else {
            val key = SavedCityEntity.canonicalId(city)
            memorySavedCities[key] = city
            _fallbackSavedCitiesFlow.value = memorySavedCities.values.toList()
        }
    }

    suspend fun removeSavedCity(city: City) = withContext(Dispatchers.IO) {
        val dao = savedCityDao
        if (dao != null) {
            withCityTransaction {
                dao.deleteCity(SavedCityEntity.canonicalId(city), city.latitude, city.longitude)
            }
        } else {
            val key = SavedCityEntity.canonicalId(city)
            memorySavedCities.remove(key)
            _fallbackSavedCitiesFlow.value = memorySavedCities.values.toList()
        }
    }

    suspend fun toggleSaveCity(city: City) = withContext(Dispatchers.IO) {
        val dao = savedCityDao
        if (dao != null) {
            withCityTransaction {
                val entity = SavedCityEntity.fromCity(city)
                val existing = dao.findMatchingCity(entity.id, entity.latitude, entity.longitude)
                if (existing != null) {
                    dao.deleteCityById(existing.id)
                } else {
                    dao.insertOrUpdate(entity)
                }
            }
        } else {
            val key = SavedCityEntity.canonicalId(city)
            if (memorySavedCities.containsKey(key)) {
                memorySavedCities.remove(key)
            } else {
                memorySavedCities[key] = city
            }
            _fallbackSavedCitiesFlow.value = memorySavedCities.values.toList()
        }
    }

    /**
     * Cache-First Stale-While-Revalidate 天気データストリーム
     *
     * 1. 座標を正規化（約1.1kmメッシュ）し、一意キーを作成。
     * 2. Room から該当キーのデータを即座に emit（アプリ起動時・都市切替時の体感待ち時間ゼロ）。
     * 3. キャッシュが存在しない、または取得から30分以上経過（stale）している場合、裏でAPI通信を実行。
     * 4. 通信成功時: Room に保存。Roomの Flow が自律的に最新データを画面へ通知。
     * 5. 通信失敗時: ログを記録するのみとし、既存キャッシュを維持して画面崩壊を防止。キャッシュ皆無時のみエラーemit。
     */
    fun getWeatherStream(latitude: Double, longitude: Double, city: City? = null): Flow<WeatherStreamResult> = flow {
        val locationKey = LocationKeyNormalizer.normalize(latitude, longitude)
        val resolvedCity = city ?: City(
            id = "loc_${locationKey}",
            name = "現在地",
            nameEn = "Current Location",
            country = "",
            latitude = latitude,
            longitude = longitude
        )

        // 定期的に古いキャッシュ（7日超）を非同期クリーンアップ
        cleanupOldCacheAsync()

        val dao = weatherDao
        if (dao == null) {
            val memCached = memoryCache[locationKey]
            if (memCached != null) {
                emit(WeatherStreamResult.Success(memCached, isStale = false, isFromCache = true))
            } else {
                emit(WeatherStreamResult.Loading)
            }
            try {
                val fresh = fetchAndSave(resolvedCity, locationKey)
                emit(WeatherStreamResult.Success(fresh, isStale = false, isFromCache = false))
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (memCached != null) {
                    emit(WeatherStreamResult.Success(memCached, isStale = true, isFromCache = true))
                } else {
                    emit(WeatherStreamResult.Error(e.localizedMessage ?: "Network error"))
                }
            }
            return@flow
        }

        // 1. まずRoomから一度直接取得して即座に画面へ供給
        val initialEntity = dao.getWeatherOnce(locationKey)
        val now = System.currentTimeMillis()
        var hasValidCache = false
        var lastEmittedFetchedAt: Long? = null

        if (initialEntity != null) {
            val cachedWeather = withContext(Dispatchers.Default) {
                WeatherJsonSerializer.deserialize(initialEntity.weatherDataJson)
            }
            if (cachedWeather != null) {
                hasValidCache = true
                lastEmittedFetchedAt = initialEntity.fetchedAt
                val isStale = (now - initialEntity.fetchedAt) > CACHE_STALE_DURATION_MS || needsHumidityForecastRefresh(cachedWeather)
                val enrichedWeather = enrichWeatherData(cachedWeather, initialEntity.fetchedAt, resolvedCity)
                memoryCache[locationKey] = enrichedWeather
                emit(WeatherStreamResult.Success(enrichedWeather, isStale = isStale, isFromCache = true))

                if (isStale) {
                    revalidateCacheAsync(resolvedCity, locationKey)
                }
            }
        }

        if (!hasValidCache) {
            emit(WeatherStreamResult.Loading)
            try {
                val freshData = fetchAndSave(resolvedCity, locationKey)
                lastEmittedFetchedAt = freshData.fetchedAtMillis
                emit(WeatherStreamResult.Success(freshData, isStale = false, isFromCache = false))
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (BuildConfig.DEBUG) {
                    Log.e("WeatherRepository", "Initial fetch failed for $locationKey", e)
                } else {
                    Log.e("WeatherRepository", "Initial weather fetch failed: ${e.message}")
                }
                emit(WeatherStreamResult.Error(e.localizedMessage ?: "Could not fetch weather data"))
            }
        }

        // 2. Room の Flow を購読し、DB更新（初回 emit と同一時刻はスキップして重複 emit を防止）
        dao.getWeatherStream(locationKey)
            .filterNotNull()
            .collect { entity ->
                if (lastEmittedFetchedAt != null && entity.fetchedAt == lastEmittedFetchedAt) {
                    return@collect
                }
                val weather = withContext(Dispatchers.Default) {
                    WeatherJsonSerializer.deserialize(entity.weatherDataJson)
                }
                if (weather != null) {
                    lastEmittedFetchedAt = entity.fetchedAt
                    val age = System.currentTimeMillis() - entity.fetchedAt
                    val isStale = age > CACHE_STALE_DURATION_MS
                    val isFromCache = age > 30_000L
                    val enrichedWeather = enrichWeatherData(weather, entity.fetchedAt, resolvedCity)
                    memoryCache[locationKey] = enrichedWeather
                    emit(WeatherStreamResult.Success(enrichedWeather, isStale = isStale, isFromCache = isFromCache))
                }
            }
    }

    /**
     * City オブジェクトを受け取るオーバーロード
     */
    fun getWeatherStream(city: City): Flow<WeatherStreamResult> {
        return getWeatherStream(city.latitude, city.longitude, city)
    }

    /**
     * 手動更新用（Pull-to-Refresh等）
     * 有効期限を無視して強制的にAPI通信を実行し、Room DBを更新します。
     */
    suspend fun refresh(latitude: Double, longitude: Double, city: City? = null): WeatherData = withContext(Dispatchers.IO) {
        val locationKey = LocationKeyNormalizer.normalize(latitude, longitude)
        val resolvedCity = city ?: City(
            id = "loc_${locationKey}",
            name = "現在地",
            nameEn = "Current Location",
            country = "",
            latitude = latitude,
            longitude = longitude
        )
        fetchAndSave(resolvedCity, locationKey)
    }

    suspend fun refresh(city: City): WeatherData = refresh(city.latitude, city.longitude, city)

    /**
     * 既存コード互換用の同期取得メソッド
     */
    suspend fun getWeatherData(city: City): WeatherData = withContext(Dispatchers.IO) {
        val locationKey = LocationKeyNormalizer.normalize(city.latitude, city.longitude)
        // まずキャッシュを確認
        val cachedEntity = weatherDao?.getWeatherOnce(locationKey)
        if (cachedEntity != null) {
            val cached = WeatherJsonSerializer.deserialize(cachedEntity.weatherDataJson)
            val isFresh = cached != null && (System.currentTimeMillis() - cachedEntity.fetchedAt) <= CACHE_STALE_DURATION_MS && !needsHumidityForecastRefresh(cached)
            if (cached != null && isFresh) {
                return@withContext enrichWeatherData(cached, cachedEntity.fetchedAt, city)
            }
        }
        // キャッシュがないか期限切れならfetch
        try {
            fetchAndSave(city, locationKey)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            // 通信失敗時は古いキャッシュがあればそれを返す
            if (cachedEntity != null) {
                val cached = WeatherJsonSerializer.deserialize(cachedEntity.weatherDataJson)
                if (cached != null) return@withContext enrichWeatherData(cached, cachedEntity.fetchedAt, city)
            }
            throw e
        }
    }

    private fun enrichWeatherData(weather: WeatherData, fetchedAtMillis: Long, city: City): WeatherData {
        val isJapanLoc = isLocationOrCountryInJapan(city.country, city.latitude, city.longitude)
        val isUSLoc = isLocationOrCountryInUnitedStates(city.country, city.latitude, city.longitude)
        val isEuropeLoc = isLocationOrCountryInEurope(city.country, city.latitude, city.longitude)
        val resolvedSource = if (weather.dataSourceName.isNotBlank() && !weather.dataSourceName.contains("Open-Meteo ＆ NOAA") && (!isJapanLoc || !weather.dataSourceName.contains("Open-Meteo"))) {
            weather.dataSourceName
        } else {
            when {
                isJapanLoc -> "Data source: Japan Meteorological Agency (JMA)"
                isUSLoc -> "Data source: NOAA / National Weather Service (NWS)"
                isEuropeLoc -> "Data source: ECMWF & RainViewer"
                else -> "Data source: Open-Meteo & NOAA & RainViewer"
            }
        }
        val enrichedNowcast = weather.precipitationNowcast?.let { nowcast ->
            val updated = if (nowcast.localizedHeadlines.isEmpty()) {
                val languages = AppLanguage.entries
                val headlines = languages.associate { lang ->
                    lang.code to (PrecipitationNowcastTranslator.translateHeadline(nowcast.headline, lang) ?: nowcast.headline)
                }
                val subTexts = languages.associate { lang ->
                    lang.code to (PrecipitationNowcastTranslator.translateSubText(nowcast.subText, lang) ?: nowcast.subText)
                }
                val timeLabels = languages.associate { lang ->
                    lang.code to (nowcast.targetTimeLabel?.let { PrecipitationNowcastTranslator.translateTimeLabel(it, lang) } ?: (nowcast.targetTimeLabel ?: ""))
                }
                nowcast.copy(
                    localizedHeadlines = headlines,
                    localizedSubTexts = subTexts,
                    localizedTargetTimeLabels = timeLabels
                )
            } else {
                nowcast
            }
            if (isJapanLoc && !updated.isJapan) {
                updated.copy(isJapan = true, dataSourceName = "Japan Meteorological Agency (JMA)")
            } else if (isUSLoc && !updated.isUS) {
                updated.copy(isUS = true, dataSourceName = "NOAA / National Weather Service (NWS)")
            } else if (isEuropeLoc && !updated.isEurope) {
                updated.copy(isEurope = true, dataSourceName = "ECMWF / national weather services")
            } else {
                updated
            }
        }
        val gdacsEnabled = getGdacsAlertsEnabled()
        val wmoEnabled = getWmoAlertsEnabled()
        val meteoEnabled = getMeteoAlarmAlertsEnabled()
        val sachetEnabled = getSachetAlertsEnabled()
        val isWmoExcluded = WmoAlertRepository.isCityExcludedFromWmo(city, isWmoAlwaysEnabled())
        val filteredAlerts = weather.globalAlerts
            .filter { gdacsEnabled || it.source != AlertSource.GDACS }
            .filter { (wmoEnabled && !isWmoExcluded) || it.source != AlertSource.WMO }
            .filter { meteoEnabled || it.source != AlertSource.METEOALARM }
            .filter { sachetEnabled || it.source != AlertSource.SACHET }
        return weather.copy(
            city = city,
            fetchedAtMillis = fetchedAtMillis,
            dataSourceName = resolvedSource,
            globalAlerts = filteredAlerts,
            precipitationNowcast = enrichedNowcast ?: weather.precipitationNowcast
        )
    }

    /**
     * バックグラウンドで非同期にAPI再検証を行い、Roomを更新
     */
    private fun revalidateCacheAsync(city: City, locationKey: String) {
        synchronized(activeFetches) {
            if (activeFetches[locationKey]?.isActive == true) return
            lateinit var job: Job
            job = repositoryScope.launch(start = kotlinx.coroutines.CoroutineStart.LAZY) {
                try {
                    if (BuildConfig.DEBUG) {
                        Log.d("WeatherRepository", "Revalidating stale weather for $locationKey (${city.name})")
                    }
                    fetchAndSave(city, locationKey)
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    Log.w("WeatherRepository", "Background revalidation failed: ${e.message}")
                } finally {
                    activeFetches.remove(locationKey, job)
                }
            }
            activeFetches[locationKey] = job
            job.start()
        }
    }

    /**
     * API通信を実行し、結果をRoom DBに保存
     */
    private suspend fun fetchAndSave(city: City, locationKey: String): WeatherData = withContext(Dispatchers.IO) {
        val inJapan = isLocationOrCountryInJapan(city.country, city.latitude, city.longitude)
        val freshData = if (inJapan) {
            try {
                fetchJmaWeatherData(city)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w("WeatherRepository", "JMA fetch failed, falling back to Open-Meteo: ${e.message}")
                fetchOpenMeteoWeatherData(city)
            }
        } else {
            fetchOpenMeteoWeatherData(city)
        }

        // Room DB に保存
        val nowMillis = System.currentTimeMillis()
        val sourceFilteredData = filterDisabledGlobalAlerts(freshData, city).copy(fetchedAtMillis = nowMillis)
        val jsonString = WeatherJsonSerializer.serialize(sourceFilteredData)
        weatherDao?.insertOrUpdate(
            WeatherCacheEntity(
                locationKey = locationKey,
                latitude = city.latitude,
                longitude = city.longitude,
                fetchedAt = nowMillis,
                weatherDataJson = jsonString
            )
        )
        memoryCache[locationKey] = sourceFilteredData
        sourceFilteredData
    }

    private fun needsHumidityForecastRefresh(weather: WeatherData): Boolean =
        weather.dailyForecast.any { it.humidityAvg != null && it.humidityAvgSource == null }

    private fun filterDisabledGlobalAlerts(weather: WeatherData, city: City? = null): WeatherData {
        val gdacsEnabled = getGdacsAlertsEnabled()
        val wmoEnabled = getWmoAlertsEnabled()
        val meteoEnabled = getMeteoAlarmAlertsEnabled()
        val isWmoExcluded = city != null && WmoAlertRepository.isCityExcludedFromWmo(city, isWmoAlwaysEnabled())
        val filtered = weather.globalAlerts
            .filter { gdacsEnabled || it.source != AlertSource.GDACS }
            .filter { (wmoEnabled && !isWmoExcluded) || it.source != AlertSource.WMO }
            .filter { meteoEnabled || it.source != AlertSource.METEOALARM }
        return weather.copy(globalAlerts = filtered)
    }

    /**
     * 気象庁（JMA）公式APIから直接データを取得して WeatherData を生成
     */
    private suspend fun fetchJmaWeatherData(city: City): WeatherData = coroutineScope {
        val areaInfo = JmaAreaResolver.resolve(city.latitude, city.longitude, city.name, city.country)

        val forecastDeferred = async { JmaWeatherRepository.fetchForecast(areaInfo.officeCode) }
        val overviewDeferred = async { JmaWeatherRepository.fetchOverview(areaInfo.officeCode) }
        val warningsDeferred = async { JmaWeatherRepository.fetchWarnings(areaInfo.officeCode) }
        val aqiDeferred = async { fetchAirQuality(city) }

        val amedasDeferred = async {
            try {
                val latestTimeStr = JmaWeatherRepository.fetchAmedasLatestTime()
                val cleanTime = latestTimeStr.replace("-", "").replace(":", "").replace("T", "")
                val ymd = cleanTime.take(8)
                val hourInt = cleanTime.substring(8, 10).toIntOrNull() ?: 12
                val blockHourInt = (hourInt / 3) * 3
                val blockHourStr = String.format(Locale.US, "%02d", blockHourInt)
                JmaWeatherRepository.fetchAmedasPoint(areaInfo.stationCode, ymd, blockHourStr)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (BuildConfig.DEBUG) {
                    Log.w("WeatherRepository", "AMeDAS point fetch failed for station ${areaInfo.stationCode}: ${e.message}")
                }
                null
            }
        }
        val highResDeferred = async {
            try {
                fetchWeatherForecast(city)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w("WeatherRepository", "Supplementary high-res forecast fetch failed: ${e.message}")
                null
            }
        }

        val gdacsDeferred: kotlinx.coroutines.Deferred<List<GlobalAlertItem>>? = if (getGdacsAlertsEnabled()) async {
            try {
                GdacsAlertRepository.fetchAlertsForCity(city)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                emptyList()
            }
        } else null

        // 日本国内でも「常にWMOをオンにする」が有効な場合のみWMOも並行取得
        val wmoDeferred: kotlinx.coroutines.Deferred<List<GlobalAlertItem>>? = if (isWmoAlwaysEnabled() && getWmoAlertsEnabled()) async {
            try {
                WmoAlertRepository.fetchAlertsForCity(city, alwaysEnabled = true)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                emptyList()
            }
        } else null

        val hrpnsSeriesDeferred = async {
            try {
                JmaPointTileSampler.sampleHrpnsTimeline(city.latitude, city.longitude)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w("WeatherRepository", "JMA hrpns tile sampling failed: ${e.message}")
                null
            }
        }
        val kikikuruRiskDeferred = async {
            try {
                JmaPointTileSampler.sampleKikikuruRisk(city.latitude, city.longitude)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w("WeatherRepository", "JMA kikikuru tile sampling failed: ${e.message}")
                null
            }
        }

        val forecastArray = forecastDeferred.await()
        val overviewJson = overviewDeferred.await()
        val warningsJson = warningsDeferred.await()
        val aqiJson = aqiDeferred.await()
        val amedasJson = amedasDeferred.await()
        val highResJson = highResDeferred.await()
        val hrpnsSeries = hrpnsSeriesDeferred.await()
        val kikikuruRisk = kikikuruRiskDeferred.await()
        val gdacsAlerts = gdacsDeferred?.await().orEmpty()
        val wmoAlerts = wmoDeferred?.await().orEmpty()

        val parsed = JmaWeatherParser.parse(
            city = city,
            forecastArray = forecastArray,
            amedasJson = amedasJson,
            overviewJson = overviewJson,
            warningJson = warningsJson,
            supplementaryAqiJson = aqiJson,
            supplementaryHighResJson = highResJson,
            jmaMinutelySeries = hrpnsSeries?.points,
            kikikuruRisk = kikikuruRisk
        )
        val combinedAlerts = (gdacsAlerts + wmoAlerts).distinctBy { it.id }
        parsed.copy(globalAlerts = combinedAlerts)
    }

    /**
     * 海外都市用: Open-Meteo API から全球気象データを取得
     * - 米国都市なら NOAA/NWS API から直接取得（方式維持）
     * - 日本・米国以外の世界各国なら WMO (世界気象機関) SWIC 3.0 公式CAPから取得
     * - ただし「常にWMOをオンにする」が有効な場合は米国でもWMOを並行取得
     */
    private suspend fun fetchOpenMeteoWeatherData(city: City): WeatherData = coroutineScope {
        val weatherDeferred = async { fetchWeatherForecast(city) }
        val aqiDeferred = async { fetchAirQuality(city) }
        val isUs = NwsAlertRepository.isUnitedStates(city)
        val isMeteoAlarm = MeteoAlarmRepository.isSupported(city)

        // 1. 米国気象局 (NWS) - 米国都市用直接取得
        val nwsAlertsDeferred = async {
            try {
                if (isUs) {
                    NwsAlertRepository.fetchActiveAlerts(city)
                } else emptyList()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w("WeatherRepository", "NWS alert fetch failed: ${e.message}")
                emptyList()
            }
        }

        // 2. 欧州気象警報ネットワーク (MeteoAlarm / EUMETNET) - サポート全域直接取得（最優先）
        val meteoAlarmAlertsDeferred: kotlinx.coroutines.Deferred<List<GlobalAlertItem>>? = if (isMeteoAlarm && getMeteoAlarmAlertsEnabled()) async {
            try {
                MeteoAlarmRepository.fetchAlertsForCity(city)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w("WeatherRepository", "MeteoAlarm alert fetch failed: ${e.message}")
                emptyList()
            }
        } else null

        // 3. 全球災害警報 (GDACS)
        val gdacsAlertsDeferred: kotlinx.coroutines.Deferred<List<GlobalAlertItem>>? = if (getGdacsAlertsEnabled()) async {
            try {
                GdacsAlertRepository.fetchAlertsForCity(city)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w("WeatherRepository", "GDACS alert fetch failed: ${e.message}")
                emptyList()
            }
        } else null

        // 4. 世界気象機関 (WMO) - 日本・米国・MeteoAlarm対象国以外の海外地域専用（「常にオン」時は並行取得）
        val shouldFetchWmo = getWmoAlertsEnabled() && ((!isUs && !isMeteoAlarm) || isWmoAlwaysEnabled())
        val wmoAlertsDeferred: kotlinx.coroutines.Deferred<List<GlobalAlertItem>>? = if (shouldFetchWmo) async {
            try {
                WmoAlertRepository.fetchAlertsForCity(city, alwaysEnabled = isWmoAlwaysEnabled())
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w("WeatherRepository", "WMO alert fetch failed: ${e.message}")
                emptyList()
            }
        } else null

        // 5. Expressive Aether: NDMA SACHET (IMD / India) disaster alerts — India only
        val sachetAlertsDeferred: kotlinx.coroutines.Deferred<List<GlobalAlertItem>>? =
            if (getSachetAlertsEnabled() && SachetAlertRepository.isIndia(city)) async {
                try {
                    SachetAlertRepository.fetchAlertsForCity(city)
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    Log.w("WeatherRepository", "SACHET alert fetch failed: ${e.message}")
                    emptyList()
                }
            } else null

        val (weatherJson, aqiJson) = Pair(weatherDeferred.await(), aqiDeferred.await())
        val nwsAlerts = nwsAlertsDeferred.await()
        val meteoAlarmAlerts = meteoAlarmAlertsDeferred?.await().orEmpty()
        val gdacsAlerts = gdacsAlertsDeferred?.await().orEmpty()
        val wmoAlerts = wmoAlertsDeferred?.await().orEmpty()
        val sachetAlerts = sachetAlertsDeferred?.await().orEmpty()
        val combinedAlerts = (nwsAlerts + meteoAlarmAlerts + gdacsAlerts + wmoAlerts + sachetAlerts).distinctBy { it.id }

        val parsed = parseWeatherData(city, weatherJson, aqiJson)
        val gdacsSource = if (getGdacsAlertsEnabled()) " & GDACS" else ""
        val wmoSource = if (wmoAlerts.isNotEmpty() || shouldFetchWmo) " & WMO" else ""
        val sachetSource = if (sachetAlerts.isNotEmpty()) " & SACHET (IMD/NDMA)" else ""
        val source = if (isUs) {
            "Data source: Open-Meteo & NOAA/NWS & RainViewer$gdacsSource$wmoSource"
        } else if (isMeteoAlarm) {
            "Data source: Open-Meteo & MeteoAlarm & RainViewer$gdacsSource$wmoSource"
        } else {
            "Data source: Open-Meteo & RainViewer$wmoSource$gdacsSource$sachetSource"
        }
        parsed.copy(
            dataSourceName = source,
            globalAlerts = combinedAlerts
        )
    }

    /**
     * 7日以上前の古いキャッシュレコードを非同期でクリーンアップ
     */
    private fun cleanupOldCacheAsync() {
        val dao = weatherDao ?: return
        val now = System.currentTimeMillis()
        if (now - lastCleanupAtMillis < 6 * 3600 * 1000L) return
        lastCleanupAtMillis = now
        repositoryScope.launch {
            try {
                val threshold = now - CACHE_CLEANUP_THRESHOLD_MS
                dao.deleteOlderThan(threshold)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w("WeatherRepository", "Cache cleanup error: ${e.message}")
            }
        }
    }

    suspend fun searchCities(
        query: String,
        language: AppLanguage = AppLanguage.JAPANESE
    ): List<City> = withContext(Dispatchers.IO) {
        val trimmed = query.trim()
        if (trimmed.isBlank()) return@withContext emptyList()
        try {
            CitySearchEngine.search(trimmed, language, context)
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            emptyList()
        }
    }

    suspend fun searchCitiesPhoton(
        query: String,
        language: AppLanguage = AppLanguage.JAPANESE,
        lat: Double? = null,
        lon: Double? = null
    ): List<City> = withContext(Dispatchers.IO) {
        val trimmed = query.trim()
        if (trimmed.isBlank()) return@withContext emptyList()
        try {
            val langCode = when (language) {
                AppLanguage.JAPANESE -> "ja"
                AppLanguage.KOREAN -> "default"
                AppLanguage.ENGLISH -> "en"
                AppLanguage.SIMPLIFIED_CHINESE -> "default"
                AppLanguage.TRADITIONAL_CHINESE -> "default"
                AppLanguage.SPANISH -> "default"
                AppLanguage.FRENCH -> "fr"
                AppLanguage.PORTUGUESE -> "default"
                AppLanguage.RUSSIAN -> "default"
                AppLanguage.VIETNAMESE -> "default"
            }
            val photonResults = PhotonGeocodingService.search(
                query = trimmed,
                lang = langCode,
                lat = lat,
                lon = lon
            )
            if (photonResults.isNotEmpty()) {
                return@withContext photonResults
            }
            CitySearchEngine.search(trimmed, language, context)
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            emptyList()
        }
    }

    @Suppress("UNCHECKED_CAST")
    fun getRecentSearches(): List<City> {
        val p = prefs ?: return (fallbackPrefs["recent_searches_list"] as? List<City>) ?: emptyList()
        val jsonStr = p.getString("recent_searches_json", null) ?: return emptyList()
        return try {
            val jsonArray = org.json.JSONArray(jsonStr)
            val list = mutableListOf<City>()
            for (i in 0 until jsonArray.length()) {
                val obj = jsonArray.optJSONObject(i) ?: continue
                val lat = obj.optFiniteDouble("latitude") ?: continue
                val lon = obj.optFiniteDouble("longitude") ?: continue
                list.add(
                    City(
                        id = obj.optNonNullString("id"),
                        name = obj.optNonNullString("name"),
                        nameEn = obj.optNonNullString("nameEn"),
                        country = obj.optNonNullString("country"),
                        latitude = lat,
                        longitude = lon
                    )
                )
            }
            list
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun addRecentSearch(city: City) {
        val p = prefs
        synchronized(recentSearchLock) {
            val current = getRecentSearches().filterNot {
                it.id == city.id ||
                        (it.latitude == city.latitude && it.longitude == city.longitude) ||
                        (it.name == city.name && it.country == city.country)
            }
            val updated = (listOf(city) + current).take(6)
            if (p == null) {
                fallbackPrefs["recent_searches_list"] = updated
                return
            }
            try {
                val jsonArray = org.json.JSONArray()
                for (c in updated) {
                    val obj = JSONObject().apply {
                        put("id", c.id)
                        put("name", c.name)
                        put("nameEn", c.nameEn)
                        put("country", c.country)
                        put("latitude", c.latitude)
                        put("longitude", c.longitude)
                    }
                    jsonArray.put(obj)
                }
                p.edit().putString("recent_searches_json", jsonArray.toString()).apply()
            } catch (_: Exception) {}
        }
    }

    /**
     * Selects the highest-accuracy Open-Meteo NWP model for the target region:
     * - Japan: JMA MSM/GSM (`jma_seamless`)
     * - Europe: DWD ICON (`icon_seamless`)
     * - North America / US: NOAA GFS + HRRR (`gfs_seamless`)
     * - India / Rest of World: ECMWF IFS 0.25° (`ecmwf_ifs025`)
     */
    internal fun preferredOpenMeteoModel(city: City): String {
        val lat = city.latitude
        val lon = city.longitude
        return when {
            lat in 24.0..46.0 && lon in 122.0..154.0 -> "jma_seamless"
            lat in 35.0..72.0 && lon in -15.0..40.0 -> "icon_seamless"
            lat in 24.0..50.0 && lon in -125.0..-66.0 -> "gfs_seamless"
            else -> "ecmwf_ifs025"
        }
    }

    private fun buildForecastUrl(latitudes: String, longitudes: String, model: String? = null): String {
        val modelParam = if (!model.isNullOrBlank()) "&models=$model" else ""
        return "https://api.open-meteo.com/v1/forecast?" +
                "latitude=$latitudes&longitude=$longitudes" +
                "&current=temperature_2m,relative_humidity_2m,apparent_temperature,is_day,precipitation,rain,showers,snowfall,weather_code,surface_pressure,wind_speed_10m,wind_direction_10m,wind_gusts_10m" +
                "&minutely_15=precipitation,weather_code" +
                "&hourly=temperature_2m,relative_humidity_2m,dew_point_2m,apparent_temperature,precipitation_probability,precipitation,weather_code,surface_pressure,visibility,wind_speed_10m,wind_direction_10m,wind_gusts_10m,uv_index,is_day" +
                "&daily=weather_code,temperature_2m_max,temperature_2m_min,apparent_temperature_max,apparent_temperature_min,sunrise,sunset,daylight_duration,sunshine_duration,uv_index_max,precipitation_sum,precipitation_probability_max,wind_speed_10m_max,wind_gusts_10m_max,wind_direction_10m_dominant" +
                "$modelParam&timezone=auto&forecast_days=7&past_days=1"
    }

    private suspend fun fetchWeatherForecast(city: City): JSONObject {
        val model = preferredOpenMeteoModel(city)
        val latStr = city.latitude.toString()
        val lonStr = city.longitude.toString()
        return try {
            val primary = httpGetJson(buildForecastUrl(latStr, lonStr, model))
            if (primary.has("current") && primary.has("hourly") && primary.has("daily")) {
                primary
            } else {
                httpGetJson(buildForecastUrl(latStr, lonStr, null))
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            httpGetJson(buildForecastUrl(latStr, lonStr, null))
        }
    }

    /**
     * Fetches forecasts for multiple saved cities in a single Open-Meteo batch HTTP call
     * (reduces network overhead, battery usage, and rate-limit pressure).
     */
    suspend fun fetchWeatherForecastBatch(cities: List<City>): Map<String, WeatherData> = withContext(Dispatchers.IO) {
        if (cities.isEmpty()) return@withContext emptyMap()
        if (cities.size == 1) {
            val single = cities.first()
            return@withContext try {
                val json = fetchWeatherForecast(single)
                val parsed = parseWeatherData(single, json, null)
                mapOf(LocationKeyNormalizer.normalize(single.latitude, single.longitude) to parsed)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                emptyMap()
            }
        }
        val latitudes = cities.joinToString(",") { it.latitude.toString() }
        val longitudes = cities.joinToString(",") { it.longitude.toString() }
        val urlStr = buildForecastUrl(latitudes, longitudes, null)
        return@withContext try {
            val raw = AppHttpClient.getText(
                url = urlStr,
                headers = mapOf("Accept" to "application/json"),
                timeoutMs = 15_000L
            )
            val trimmed = raw.trim()
            val results = mutableMapOf<String, WeatherData>()
            if (trimmed.startsWith("[")) {
                val arr = org.json.JSONArray(trimmed)
                val count = minOf(arr.length(), cities.size)
                for (i in 0 until count) {
                    val obj = arr.optJSONObject(i) ?: continue
                    if (obj.has("current") && obj.has("hourly") && obj.has("daily")) {
                        val city = cities[i]
                        results[LocationKeyNormalizer.normalize(city.latitude, city.longitude)] = parseWeatherData(city, obj, null)
                    }
                }
            }
            results
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            emptyMap()
        }
    }

    private suspend fun fetchAirQuality(city: City): JSONObject? {
        return try {
            val urlStr = "https://air-quality-api.open-meteo.com/v1/air-quality?" +
                    "latitude=${city.latitude}&longitude=${city.longitude}" +
                    "&current=european_aqi,us_aqi,pm10,pm2_5,carbon_monoxide,nitrogen_dioxide,sulphur_dioxide,ozone" +
                    "&timezone=auto"
            httpGetJson(urlStr)
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            null
        }
    }

    private suspend fun httpGetJson(urlString: String): JSONObject {
        val response = AppHttpClient.getText(
            url = urlString,
            headers = mapOf("Accept" to "application/json"),
            timeoutMs = 15_000L
        )
        return JSONObject(response)
    }

    private fun parseWeatherData(city: City, weatherJson: JSONObject, aqiJson: JSONObject?): WeatherData {
        val current = weatherJson.getJSONObject("current")
        val daily = weatherJson.getJSONObject("daily")
        val hourly = weatherJson.getJSONObject("hourly")
        val utcOffsetSeconds = weatherJson.optInt("utc_offset_seconds", 0)
        val cityTimeZone = SimpleTimeZone(utcOffsetSeconds * 1000, "CityTZ")

        val currentTemp = current.optDouble("temperature_2m", 0.0).takeIf { it.isFinite() }?.roundToInt() ?: 0
        val feelsLike = current.optDouble("apparent_temperature", currentTemp.toDouble()).takeIf { it.isFinite() }?.roundToInt() ?: currentTemp
        val isDay = current.optInt("is_day", 1) == 1
        val humidity = current.optInt("relative_humidity_2m", 50).coerceIn(0, 100)
        val weatherCode = current.optInt("weather_code", 0)
        val windSpeed = current.optDouble("wind_speed_10m", 0.0).takeIf { it.isFinite() } ?: 0.0
        val windDegree = current.optDouble("wind_direction_10m", 0.0).takeIf { it.isFinite() }?.toFloat() ?: 0f
        val windGusts = current.optDouble("wind_gusts_10m", windSpeed * 1.35).takeIf { it.isFinite() } ?: (windSpeed * 1.35)
        val pressure = current.optDouble("surface_pressure", 1013.0).takeIf { it.isFinite() }?.roundToInt() ?: 1013
        val precipMm = current.optDouble("precipitation", 0.0).takeIf { it.isFinite() } ?: 0.0

        val condition = mapWmoCode(weatherCode, isDay)

        // Daily Arrays (past_days=1 により先頭に昨日の日付が入るため、日付一致で今日のインデックスを特定)
        val dailyTimeList = daily.optJSONArray("time")
        val dailyMaxList = daily.getJSONArray("temperature_2m_max")
        val dailyMinList = daily.getJSONArray("temperature_2m_min")
        val dailyCodeList = daily.getJSONArray("weather_code")
        val dailyPrecipList = daily.optJSONArray("precipitation_probability_max")
        val dailyPrecipSumList = daily.optJSONArray("precipitation_sum")
        val dailyWindMaxList = daily.optJSONArray("wind_speed_10m_max")
        val dailyWindGustsMaxList = daily.optJSONArray("wind_gusts_10m_max")
        val dailyWindDirDominantList = daily.optJSONArray("wind_direction_10m_dominant")
        val sunriseList = daily.getJSONArray("sunrise")
        val sunsetList = daily.getJSONArray("sunset")
        val uvMaxList = daily.optJSONArray("uv_index_max")
        val daylightList = daily.optJSONArray("daylight_duration")

        val todayDateIso = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { timeZone = cityTimeZone }.format(Date())
        val todayDailyIdx = if (dailyTimeList != null) {
            (0 until dailyTimeList.length()).firstOrNull { dailyTimeList.optString(it).startsWith(todayDateIso) }
                ?: if (dailyMaxList.length() >= 8) 1 else 0
        } else {
            if (dailyMaxList.length() >= 8) 1 else 0
        }

        val yesterdayWeather: YesterdayWeatherSummary? = if (todayDailyIdx > 0) {
            val yIdx = todayDailyIdx - 1
            val yMax = dailyMaxList.optDouble(yIdx, Double.NaN).takeIf { it.isFinite() }?.roundToInt()
            val yMin = dailyMinList.optDouble(yIdx, Double.NaN).takeIf { it.isFinite() }?.roundToInt()
            val yCode = dailyCodeList.optInt(yIdx, -1)
            if (yMax != null && yMin != null && yCode >= 0) {
                YesterdayWeatherSummary(
                    condition = mapWmoCode(yCode, true),
                    maxTempC = yMax,
                    minTempC = yMin,
                    precipitationSumMm = dailyPrecipSumList?.optDouble(yIdx, 0.0)?.takeIf { it.isFinite() } ?: 0.0,
                    windSpeedMaxKmH = dailyWindMaxList?.optDouble(yIdx, 0.0)?.takeIf { it.isFinite() } ?: 0.0
                )
            } else null
        } else null

        val maxTemp = dailyMaxList.optDouble(todayDailyIdx, currentTemp.toDouble()).takeIf { it.isFinite() }?.roundToInt() ?: currentTemp
        val minTemp = dailyMinList.optDouble(todayDailyIdx, currentTemp.toDouble()).takeIf { it.isFinite() }?.roundToInt() ?: currentTemp
        val todayUvMaxFallback = uvMaxList?.optDouble(todayDailyIdx, Double.NaN)?.takeIf { it.isFinite() }?.coerceAtLeast(0.0)
        val precipSumToday = dailyPrecipSumList?.optDouble(todayDailyIdx, 0.0)?.takeIf { it.isFinite() } ?: 0.0
        val precipProbToday = dailyPrecipList?.optInt(todayDailyIdx, 0) ?: 0

        val sunriseIso = sunriseList.optString(todayDailyIdx, "")
        val sunsetIso = sunsetList.optString(todayDailyIdx, "")
        val sunriseTime = formatTimeFromIso(sunriseIso)
        val sunsetTime = formatTimeFromIso(sunsetIso)
        val daylightSeconds = daylightList?.optDouble(todayDailyIdx, 43200.0)?.takeIf { it.isFinite() }?.toLong() ?: 43200L
        val daylightHoursStr = formatDaylightDuration(daylightSeconds)

        // Parse Hourly
        val hourlyTimes = hourly.getJSONArray("time")
        val hourlyTemps = hourly.getJSONArray("temperature_2m")
        val hourlyCodes = hourly.getJSONArray("weather_code")
        val hourlyPrecips = hourly.optJSONArray("precipitation_probability")
        val hourlyHumidities = hourly.optJSONArray("relative_humidity_2m")
        val hourlyWinds = hourly.optJSONArray("wind_speed_10m")
        val hourlyGusts = hourly.optJSONArray("wind_gusts_10m")
        val hourlyWindDirs = hourly.optJSONArray("wind_direction_10m")
        val hourlyDewPoints = hourly.optJSONArray("dew_point_2m")
        val hourlyVisibilities = hourly.optJSONArray("visibility")
        val hourlyPrecipMms = hourly.optJSONArray("precipitation")
        val hourlyUvIndices = hourly.optJSONArray("uv_index")
        val hourlyIsDays = hourly.optJSONArray("is_day")

        val currentHourIndex = findCurrentHourIndex(hourlyTimes, cityTimeZone)
        val currentHourlyUv = hourlyUvIndices?.optDouble(currentHourIndex, Double.NaN)
            ?.takeIf { it.isFinite() }
            ?.coerceAtLeast(0.0)
        val uvIndex = when {
            currentHourlyUv != null -> currentHourlyUv.roundToInt()
            !isDay -> 0
            todayUvMaxFallback != null -> todayUvMaxFallback.roundToInt()
            else -> 0
        }
        val hourlyForecast = mutableListOf<HourlyForecast>()
        val hourlyWindList = mutableListOf<HourlyWindItem>()
        val maxHourCount = 24.coerceAtMost((hourlyTimes.length() - currentHourIndex).coerceAtLeast(0))

        val currentDewPoint = hourlyDewPoints?.optDouble(currentHourIndex, currentTemp - 4.0)?.takeIf { it.isFinite() }?.roundToInt() ?: (currentTemp - 4)
        val currentVisibilityMeters = hourlyVisibilities?.optDouble(currentHourIndex, 10000.0)?.takeIf { it.isFinite() } ?: 10000.0
        val visibilityKm = (currentVisibilityMeters / 1000.0).coerceAtLeast(0.1)

        var peakWindGust = windGusts
        var peakWindTime = if (hourlyTimes.length() > currentHourIndex) formatHourLabel(hourlyTimes.optString(currentHourIndex, "")) else "現在"

        for (i in 0 until maxHourCount) {
            val idx = currentHourIndex + i
            val timeIso = hourlyTimes.optString(idx, "")
            val hourLabel = if (i == 0) "現在" else formatHourLabel(timeIso)
            val hTemp = hourlyTemps.optDouble(idx, currentTemp.toDouble()).takeIf { it.isFinite() }?.roundToInt() ?: currentTemp
            val hCode = hourlyCodes.optInt(idx, weatherCode)
            val hPrecip = hourlyPrecips?.optInt(idx, 0) ?: 0
            val hHum = hourlyHumidities?.optInt(idx, humidity)?.takeIf { it in 0..100 } ?: humidity
            val hWind = hourlyWinds?.optDouble(idx, windSpeed)?.takeIf { it.isFinite() } ?: windSpeed
            val hGust = hourlyGusts?.optDouble(idx, hWind * 1.35)?.takeIf { it.isFinite() } ?: (hWind * 1.35)
            val hWindDir = hourlyWindDirs?.optDouble(idx, windDegree.toDouble())?.takeIf { it.isFinite() }?.toFloat() ?: windDegree
            val hDew = hourlyDewPoints?.optDouble(idx, (hTemp - 3).toDouble())?.takeIf { it.isFinite() }?.roundToInt() ?: (hTemp - 3)
            val hIsDay = (hourlyIsDays?.optInt(idx, if (parseHourInt(timeIso) in 6..18) 1 else 0) ?: 1) == 1
            val hPrecipMm = hourlyPrecipMms?.optDouble(idx, 0.0)?.takeIf { it.isFinite() } ?: 0.0
            val hUv = hourlyUvIndices?.optDouble(idx, Double.NaN)?.takeIf { it.isFinite() }?.coerceAtLeast(0.0)

            if (hGust > peakWindGust) {
                peakWindGust = hGust
                peakWindTime = hourLabel
            }

            hourlyForecast.add(
                HourlyForecast(
                    timeLabel = hourLabel,
                    hour = parseHourInt(timeIso),
                    tempC = hTemp,
                    condition = mapWmoCode(hCode, hIsDay),
                    precipProb = hPrecip,
                    humidity = hHum,
                    windSpeedKmH = hWind,
                    dewPointC = hDew,
                    isDay = hIsDay,
                    precipitationMm = hPrecipMm,
                    uvIndex = hUv
                )
            )

            hourlyWindList.add(
                HourlyWindItem(
                    timeLabel = hourLabel,
                    hour = parseHourInt(timeIso),
                    windSpeedKmH = hWind,
                    windGustsKmH = hGust,
                    windDegree = hWindDir
                )
            )
        }

        // Parse 7-Day Forecast (todayDailyIdx から 7 日分)
        val dailyForecast = mutableListOf<DailyForecast>()
        val dailyWindList = mutableListOf<DailyWindItem>()
        val dayCount = 7.coerceAtMost((dailyMaxList.length() - todayDailyIdx).coerceAtLeast(0))
        val dayOfWeekFormatter = SimpleDateFormat("E", Locale.JAPANESE).apply { timeZone = cityTimeZone }
        val dailyIsoDateParser = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { timeZone = cityTimeZone }

        // DST 切替日（23時間/25時間日）でのインデックスずれを防ぐため日付プレフィックスでグループ化
        val hourlyIndicesByDate = HashMap<String, MutableList<Int>>()
        for (hIdx in 0 until hourlyTimes.length()) {
            val datePrefix = hourlyTimes.optString(hIdx, "").take(10)
            if (datePrefix.length == 10) {
                hourlyIndicesByDate.getOrPut(datePrefix) { mutableListOf() }.add(hIdx)
            }
        }

        for (offset in 0 until dayCount) {
            val i = todayDailyIdx + offset
            val dMax = dailyMaxList.optDouble(i, currentTemp.toDouble()).takeIf { it.isFinite() }?.roundToInt() ?: currentTemp
            val dMin = dailyMinList.optDouble(i, currentTemp.toDouble()).takeIf { it.isFinite() }?.roundToInt() ?: currentTemp
            val dCode = dailyCodeList.optInt(i, weatherCode)
            val dPrecip = dailyPrecipList?.optInt(i, 0) ?: 0
            val dUv = uvMaxList?.optDouble(i, Double.NaN)?.takeIf { it.isFinite() }?.coerceAtLeast(0.0) ?: 0.0
            val dPrecipSum = dailyPrecipSumList?.optDouble(i, 0.0)?.takeIf { it.isFinite() } ?: 0.0
            val dWindMax = dailyWindMaxList?.optDouble(i, 12.0)?.takeIf { it.isFinite() } ?: 12.0
            val dWindGustMax = dailyWindGustsMaxList?.optDouble(i, dWindMax * 1.35)?.takeIf { it.isFinite() } ?: (dWindMax * 1.35)
            val dWindDir = dailyWindDirDominantList?.optDouble(i, windDegree.toDouble())?.takeIf { it.isFinite() }?.toFloat() ?: windDegree

            val dateIso = dailyTimeList?.optString(i, "") ?: ""
            val dLabel = when (offset) {
                0 -> "今日"
                1 -> "明日"
                else -> {
                    val parsedDate = try { dailyIsoDateParser.parse(dateIso) } catch (_: Exception) { null }
                    if (parsedDate != null) {
                        dayOfWeekFormatter.format(parsedDate)
                    } else {
                        val fallbackCal = Calendar.getInstance(cityTimeZone).apply { add(Calendar.DAY_OF_YEAR, offset) }
                        dayOfWeekFormatter.format(fallbackCal.time)
                    }
                }
            }

            // Real date from time array
            val dateLabel = formatMonthDay(dateIso)

            val dSunriseIso = sunriseList.optString(i, "")
            val dSunsetIso = sunsetList.optString(i, "")
            val dSunriseTime = if (dSunriseIso.isNotBlank()) formatTimeFromIso(dSunriseIso) else "06:00"
            val dSunsetTime = if (dSunsetIso.isNotBlank()) formatTimeFromIso(dSunsetIso) else "18:00"
            val dDaylightSec = daylightList?.optDouble(i, 43200.0)?.toLong() ?: 43200L
            val dDaylightStr = formatDaylightDuration(dDaylightSec)

            // その日 (0:00 - 23:00) の時間予報を日付ベースで抽出（DST 23h/25h にも対応）
            val dayHourlyList = mutableListOf<HourlyForecast>()
            val matchedIndices = if (dateIso.length >= 10) hourlyIndicesByDate[dateIso.take(10)] else null
            val targetIndices: List<Int> = if (!matchedIndices.isNullOrEmpty()) {
                matchedIndices
            } else {
                val dayStartIdx = i * 24
                (dayStartIdx until (dayStartIdx + 24).coerceAtMost(hourlyTimes.length())).toList()
            }
            var sumHumidity = 0
            var countHumidity = 0
            for (hIdx in targetIndices) {
                if (hIdx < hourlyTimes.length()) {
                    val hTimeIso = hourlyTimes.getString(hIdx)
                    val hHour = parseHourInt(hTimeIso)
                    val hLabel = String.format(Locale.JAPANESE, "%d:00", hHour)
                    val hT = hourlyTemps.optDouble(hIdx, ((dMax + dMin) / 2.0)).takeIf { it.isFinite() }?.roundToInt() ?: ((dMax + dMin) / 2)
                    val hC = hourlyCodes.optInt(hIdx, dCode)
                    val hP = hourlyPrecips?.optInt(hIdx, dPrecip) ?: dPrecip
                    val rawHumidity = hourlyHumidities?.optInt(hIdx, -1) ?: -1
                    val hHum = rawHumidity.takeIf { it in 0..100 } ?: 60
                    val hW = hourlyWinds?.optDouble(hIdx, dWindMax * 0.7)?.takeIf { it.isFinite() } ?: (dWindMax * 0.7)
                    val hDew = hourlyDewPoints?.optDouble(hIdx, (hT - 4).toDouble())?.takeIf { it.isFinite() }?.roundToInt() ?: (hT - 4)
                    val hIsDay = hourlyIsDays?.optInt(hIdx, if (hHour in 6..18) 1 else 0) == 1
                    val hPmm = hourlyPrecipMms?.optDouble(hIdx, 0.0)?.takeIf { it.isFinite() } ?: 0.0

                    if (rawHumidity in 0..100) {
                        sumHumidity += rawHumidity
                        countHumidity++
                    }

                    dayHourlyList.add(
                        HourlyForecast(
                            timeLabel = hLabel,
                            hour = hHour,
                            tempC = hT,
                            condition = mapWmoCode(hC, hIsDay),
                            precipProb = hP,
                            humidity = hHum,
                            windSpeedKmH = hW,
                            dewPointC = hDew,
                            isDay = hIsDay,
                            precipitationMm = hPmm
                        )
                    )
                }
            }
            dailyForecast.add(
                DailyForecast(
                    dayLabel = dLabel,
                    dateLabel = dateLabel,
                    condition = mapWmoCode(dCode, true),
                    minTempC = dMin,
                    maxTempC = dMax,
                    precipProb = dPrecip,
                    uvMax = dUv,
                    precipitationSumMm = dPrecipSum,
                    windSpeedMaxKmH = dWindMax,
                    hourlyForecast = dayHourlyList,
                    sunrise = dSunriseTime,
                    sunset = dSunsetTime,
                    daylightHours = dDaylightStr,
                    humidityAvg = if (countHumidity > 0) (sumHumidity.toDouble() / countHumidity).roundToInt() else null,
                    humidityAvgSource = if (countHumidity > 0) "Open-Meteo" else null,
                    pressureHpa = pressure
                )
            )

            dailyWindList.add(
                DailyWindItem(
                    dayLabel = dLabel,
                    dateLabel = dateLabel,
                    windSpeedMaxKmH = dWindMax,
                    windGustsMaxKmH = dWindGustMax,
                    dominantWindDegree = dWindDir
                )
            )
        }

        // Parse Real Air Quality
        val airQuality = parseAirQuality(aqiJson)

        val currentTimeFmt = SimpleDateFormat("HH:mm", Locale.JAPANESE).format(Date())

        val specificName = getSpecificWeatherName(weatherCode)

        val windDetails = WindDetails(
            windSpeedKmH = windSpeed,
            windGustsKmH = windGusts,
            windDegree = windDegree,
            windDirectionText = getWindDirectionText(windDegree),
            beaufortScale = BeaufortScale.fromSpeedMs(windSpeed / 3.6),
            hourlyWind = hourlyWindList,
            dailyWind = dailyWindList,
            peakWindTime = peakWindTime,
            peakWindSpeedKmH = peakWindGust
        )

        val minutelyObj = weatherJson.optJSONObject("minutely_15")
        val minutelyTimes = minutelyObj?.optJSONArray("time")?.let { arr ->
            (0 until arr.length()).map { arr.getString(it) }
        }
        val minutelyPrecips = minutelyObj?.optJSONArray("precipitation")?.let { arr ->
            (0 until arr.length()).map { arr.optDouble(it, 0.0) }
        }
        val minutelyCodes = minutelyObj?.optJSONArray("weather_code")?.let { arr ->
            (0 until arr.length()).map { arr.optInt(it, 0) }
        }

        val isUs = isLocationOrCountryInUnitedStates(city.country, city.latitude, city.longitude)

        val precipitationNowcast = PrecipitationAnalyzer.analyze(
            currentPrecipMm = precipMm,
            currentCondition = condition,
            minutelyTimes = minutelyTimes,
            minutelyPrecips = minutelyPrecips,
            minutelyCodes = minutelyCodes,
            hourlyForecast = hourlyForecast,
            country = city.country,
            latitude = city.latitude,
            longitude = city.longitude,
            conditionName = specificName,
            timeZone = cityTimeZone
        )

        return WeatherData(
            city = city,
            currentTempC = currentTemp,
            feelsLikeC = feelsLike,
            minTempC = minTemp,
            maxTempC = maxTemp,
            condition = condition,
            conditionSummary = condition.tagline,
            conditionName = specificName,
            humidity = humidity,
            uvIndex = uvIndex,
            uvLabel = getUvLabel(uvIndex),
            windSpeedKmH = windSpeed,
            windDirection = getWindDirectionText(windDegree),
            windDegree = windDegree,
            pressureHpa = pressure,
            visibilityKm = String.format(Locale.US, "%.1f", visibilityKm).toDoubleOrNull() ?: visibilityKm,
            airQuality = airQuality,
            sunSchedule = SunSchedule(
                sunrise = sunriseTime,
                sunset = sunsetTime,
                dayProgress = calculateDayProgress(sunriseTime, sunsetTime, cityTimeZone),
                daylightHours = daylightHoursStr
            ),
            hourlyForecast = hourlyForecast,
            dailyForecast = dailyForecast,
            lastUpdatedTime = currentTimeFmt,
            isDay = isDay,
            dewPointC = currentDewPoint,
            windGustsKmH = windGusts,
            precipitationMm = precipMm,
            precipitationSumMm = precipSumToday,
            precipitationProbabilityMax = precipProbToday,
            windDetails = windDetails,
            dataSourceName = if (isUs) "Data source: NOAA & Open-Meteo" else "Data source: Open-Meteo",
            precipitationNowcast = precipitationNowcast,
            utcOffsetSeconds = utcOffsetSeconds,
            yesterdayWeather = yesterdayWeather
        )
    }

    private fun parseAirQuality(aqiJson: JSONObject?): AirQuality {
        val current = aqiJson?.optJSONObject("current")
        if (current == null) {
            return AirQuality(
                aqi = 0,
                levelLabel = "--",
                pm25 = 0.0,
                pm10 = 0.0,
                advice = "",
                usAqi = 0,
                europeanAqi = 0,
                isAvailable = false
            )
        }
        val usAqi = current.optInt("us_aqi", 0)
        val eAqi = current.optInt("european_aqi", 0)
        val pm25 = current.optFiniteDouble("pm2_5") ?: 0.0
        val pm10 = current.optFiniteDouble("pm10") ?: 0.0
        val ozone = current.optFiniteDouble("ozone")
        val no2 = current.optFiniteDouble("nitrogen_dioxide")

        val (label, advice) = when {
            usAqi <= 50 -> "Good" to "The air is clean and clear. Ideal for outdoor activities and ventilation."
            usAqi <= 100 -> "Moderate" to "Air quality is good. Even sensitive people should feel comfortable."
            usAqi <= 150 -> "Unhealthy for Sensitive Groups" to "People with respiratory sensitivity should avoid prolonged strenuous exercise outdoors."
            usAqi <= 200 -> "Unhealthy" to "Air quality is poor overall. Wearing a mask is recommended."
            else -> "Very Unhealthy" to "Avoid going outdoors, keep windows closed and use an air purifier if available."
        }

        return AirQuality(
            aqi = usAqi,
            levelLabel = label,
            pm25 = pm25,
            pm10 = pm10,
            advice = advice,
            usAqi = usAqi,
            europeanAqi = eAqi,
            isAvailable = true,
            ozone = ozone,
            nitrogenDioxide = no2
        )
    }

    fun getSpecificWeatherName(code: Int): String {
        return when (code) {
            0 -> "快晴"
            1 -> "晴れ"
            2 -> "晴れ時々曇り"
            3 -> "くもり"
            45, 48 -> "霧"
            51 -> "弱い霧雨"
            53 -> "霧雨"
            55 -> "強い霧雨"
            56, 57 -> "着氷性の霧雨"
            61 -> "小雨"
            63 -> "本降りの雨"
            65 -> "大雨"
            66, 67 -> "みぞれ・雨"
            71 -> "小雪"
            73 -> "雪"
            75 -> "大雪"
            77 -> "雪あられ"
            80 -> "にわか雨"
            81, 82 -> "激しい雨"
            85, 86 -> "にわか雪"
            95 -> "雷雨"
            96, 99 -> "雷雨（雹）"
            else -> "晴れ"
        }
    }

    private fun mapWmoCode(code: Int, isDay: Boolean = true): WeatherCondition {
        return when (code) {
            0 -> WeatherCondition.CLEAR
            1, 2 -> WeatherCondition.FEW_CLOUDS
            3 -> WeatherCondition.CLOUDY
            45, 48 -> WeatherCondition.FOG
            51, 53, 55, 56, 57, 61, 63, 66, 80, 81 -> WeatherCondition.RAIN
            65, 67, 82 -> WeatherCondition.HEAVY_RAIN
            71, 73, 75, 77, 85, 86 -> WeatherCondition.SNOW
            95, 96, 99 -> WeatherCondition.THUNDERSTORM
            else -> WeatherCondition.FEW_CLOUDS
        }
    }

    private fun findCurrentHourIndex(times: org.json.JSONArray, cityTimeZone: java.util.TimeZone): Int {
        val nowIsoHour = SimpleDateFormat("yyyy-MM-dd'T'HH", Locale.US).apply {
            timeZone = cityTimeZone
        }.format(Date())
        for (i in 0 until times.length()) {
            val t = times.optString(i, "")
            if (t.startsWith(nowIsoHour)) return i
        }
        return 0
    }

    private fun formatTimeFromIso(iso: String): String {
        return try {
            iso.substringAfter("T").take(5)
        } catch (e: Exception) {
            "05:30"
        }
    }

    private fun formatHourLabel(iso: String): String {
        return try {
            iso.substringAfter("T").take(2) + ":00"
        } catch (e: Exception) {
            "12:00"
        }
    }

    private fun formatMonthDay(iso: String): String {
        return try {
            val parts = iso.split("-")
            "${parts[1].toInt()}/${parts[2].toInt()}"
        } catch (_: Exception) {
            SimpleDateFormat("M/d", Locale.US).format(Date())
        }
    }

    private fun parseHourInt(iso: String): Int {
        return try {
            iso.substringAfter("T").take(2).toInt()
        } catch (e: Exception) {
            12
        }
    }

    private fun formatDaylightDuration(seconds: Long): String {
        val hours = seconds / 3600
        val mins = (seconds % 3600) / 60
        return "${hours}h ${mins}m"
    }

    private fun getUvLabel(uv: Int): String {
        return when {
            uv <= 2 -> "Low"
            uv <= 5 -> "Moderate"
            uv <= 7 -> "High"
            uv <= 10 -> "Very High"
            else -> "Extreme"
        }
    }

    private fun getWindDirectionText(degree: Float): String {
        val directions = listOf("N", "NNE", "NE", "ENE", "E", "ESE", "SE", "SSE", "S", "SSW", "SW", "WSW", "W", "WNW", "NW", "NNW")
        val normalized = if (degree.isFinite()) ((degree % 360f) + 360f) % 360f else 0f
        val index = (((normalized + 11.25f) % 360f) / 22.5f).toInt()
        return directions[index % directions.size]
    }

    private fun calculateDayProgress(sunrise: String, sunset: String, cityTimeZone: java.util.TimeZone): Float {
        return try {
            val nowCal = Calendar.getInstance(cityTimeZone)
            val nowMins = nowCal.get(Calendar.HOUR_OF_DAY) * 60 + nowCal.get(Calendar.MINUTE)
            val riseParts = sunrise.split(":").map { it.toInt() }
            val riseMins = riseParts[0] * 60 + riseParts[1]
            val setParts = sunset.split(":").map { it.toInt() }
            val setMins = setParts[0] * 60 + setParts[1]

            if (setMins <= riseMins) return 0.5f
            if (nowMins <= riseMins) return 0.0f
            if (nowMins >= setMins) return 1.0f
            ((nowMins - riseMins).toFloat() / (setMins - riseMins).toFloat()).coerceIn(0.0f, 1.0f)
        } catch (_: Exception) {
            0.5f
        }
    }
}
