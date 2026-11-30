package com.expressiveaether.app.data

import androidx.compose.runtime.staticCompositionLocalOf

enum class AppLanguage(val code: String, val displayName: String) {
    JAPANESE("ja", "日本語"),
    KOREAN("ko", "한국어"),
    SIMPLIFIED_CHINESE("zh-CN", "简体中文"),
    TRADITIONAL_CHINESE("zh-TW", "繁體中文"),
    ENGLISH("en", "English"),
    SPANISH("es", "Español"),
    FRENCH("fr", "Français"),
    PORTUGUESE("pt", "Português"),
    RUSSIAN("ru", "Русский"),
    VIETNAMESE("vi", "Tiếng Việt"),
    HINDI("hi", "हिन्दी");

    val strings: AppStrings
        get() = when (this) {
            JAPANESE -> JapaneseStrings
            KOREAN -> KoreanStrings
            SIMPLIFIED_CHINESE -> SimplifiedChineseStrings
            TRADITIONAL_CHINESE -> TraditionalChineseStrings
            ENGLISH -> EnglishStrings
            SPANISH -> SpanishStrings
            FRENCH -> FrenchStrings
            PORTUGUESE -> PortugueseStrings
            RUSSIAN -> RussianStrings
            VIETNAMESE -> VietnameseStrings
            HINDI -> HindiStrings
        }

    val locale: java.util.Locale
        get() = when (this) {
            JAPANESE -> java.util.Locale.JAPAN
            KOREAN -> java.util.Locale.KOREA
            SIMPLIFIED_CHINESE -> java.util.Locale.SIMPLIFIED_CHINESE
            TRADITIONAL_CHINESE -> java.util.Locale.TRADITIONAL_CHINESE
            ENGLISH -> java.util.Locale.US
            SPANISH -> java.util.Locale.forLanguageTag("es-ES")
            FRENCH -> java.util.Locale.FRANCE
            PORTUGUESE -> java.util.Locale.forLanguageTag("pt-BR")
            RUSSIAN -> java.util.Locale.forLanguageTag("ru-RU")
            VIETNAMESE -> java.util.Locale.forLanguageTag("vi-VN")
            HINDI -> java.util.Locale.forLanguageTag("hi-IN")
        }

    val composeLocale: androidx.compose.ui.text.intl.Locale
        get() = androidx.compose.ui.text.intl.Locale(this.code)

    val composeLocaleList: androidx.compose.ui.text.intl.LocaleList
        get() = androidx.compose.ui.text.intl.LocaleList(this.composeLocale)


    companion object {
        fun fromCode(code: String): AppLanguage {
            return entries.firstOrNull {
                it.code.equals(code, ignoreCase = true) ||
                (code.startsWith("zh-Hans", ignoreCase = true) && it == SIMPLIFIED_CHINESE) ||
                (code.startsWith("zh-Hant", ignoreCase = true) && it == TRADITIONAL_CHINESE) ||
                (code.equals("zh", ignoreCase = true) && it == SIMPLIFIED_CHINESE) ||
                (code.startsWith("zh-CN", ignoreCase = true) && it == SIMPLIFIED_CHINESE) ||
                (code.startsWith("zh-SG", ignoreCase = true) && it == SIMPLIFIED_CHINESE) ||
                (code.startsWith("zh-TW", ignoreCase = true) && it == TRADITIONAL_CHINESE) ||
                (code.startsWith("zh-HK", ignoreCase = true) && it == TRADITIONAL_CHINESE) ||
                (code.startsWith("zh-MO", ignoreCase = true) && it == TRADITIONAL_CHINESE) ||
                (code.startsWith("ja", ignoreCase = true) && it == JAPANESE) ||
                (code.startsWith("ko", ignoreCase = true) && it == KOREAN) ||
                (code.startsWith("en", ignoreCase = true) && it == ENGLISH) ||
                (code.startsWith("es", ignoreCase = true) && it == SPANISH) ||
                (code.startsWith("fr", ignoreCase = true) && it == FRENCH) ||
                (code.startsWith("pt", ignoreCase = true) && it == PORTUGUESE) ||
                (code.startsWith("ru", ignoreCase = true) && it == RUSSIAN) ||
                (code.startsWith("vi", ignoreCase = true) && it == VIETNAMESE) ||
                (code.startsWith("hi", ignoreCase = true) && it == HINDI)
            } ?: JAPANESE
        }
    }
}

data class AppStrings(
    val appName: String,
    // ツールバー・地名選択
    val selectLocation: String,
    val currentLocation: String,
    val currentLocationWithCity: (String) -> String,
    val savedLocations: String,
    val savedCities: String = savedLocations,
    val addLocation: String = "地名を追加",
    val currentlyViewing: String = "現在表示中",
    val noSavedLocations: String,
    val recentSearches: String,
    val searchCityPlaceholder: String,
    val searchingCities: String,
    val noCitiesFound: String,
    val close: String,
    val cancel: String,
    val removeSaved: String,
    val selected: String,

    // ヘッダー・メイン
    val feelsLike: (Int) -> String,
    val high: (Int) -> String,
    val low: (Int) -> String,
    val updated: (String) -> String,
    val justNow: String,
    val minutesAgo: (Int) -> String,
    val hoursAgo: (Int) -> String,
    val daysAgo: (Int) -> String,
    val cachedDataBadge: (String) -> String,
    val weatherDataSource: String,
    val lastUpdatedRelative: (time: String, relative: String) -> String,
    val cachedDataRelative: (time: String, relative: String) -> String,
    val pullToRefreshHint: String,
    val hourlyForecast: String,
    val tapForDetails: String,
    val now: String,
    val sevenDayForecast: String,
    val today: String,
    val tomorrow: String,

    // ベントグリッド タイル名
    val wind: String,
    val uvIndex: String,
    val airQuality: String,
    val humidity: String,
    val sun: String,
    val moonPhase: String,
    val pressure: String,
    val visibility: String,
    val precipitation: String,
    val dailyPrecipitationSum: String = "降水量",
    val todayTotalPrecip: String = "24時間合計",
    val feelsLikeCard: String,

    // ベントグリッド 詳細
    val windGusts: (Double) -> String,
    val uvDailyMax: (Int) -> String,
    val uvAdvice: String,
    val uvLevelLow: String,
    val uvLevelModerate: String,
    val uvLevelHigh: String,
    val uvLevelVeryHigh: String,
    val uvLevelExtreme: String,

    val aqiLevelGood: String,
    val aqiLevelModerate: String,
    val aqiLevelSensitive: String,
    val aqiLevelUnhealthy: String,
    val aqiLevelHazardous: String,

    val humidityDry: String,
    val humidityComfortable: String,
    val humidityHumid: String,
    val dewPoint: (Int) -> String,

    val sunrise: String,
    val sunset: String,
    val daylightDuration: (String) -> String,

    val pressureLow: String,
    val pressureNormal: String,
    val pressureHigh: String,

    val visibilityClear: String,
    val visibilityGood: String,
    val visibilityMisty: String,
    val visibilityFoggy: String,
    val visibilityExcellent: String,
    val visibilityModerate: String,
    val visibilityPoor: String,

    val maxPrecipChance: (Int) -> String,
    val noPrecipitation: String,
    val rainPrecip: String,
    val snowPrecip: String,

    val tempDiff: (Int) -> String,
    val tempSame: String,
    val feelsHot: String,
    val feelsWarm: String,
    val feelsComfortable: String,
    val feelsCool: String,
    val feelsCold: String,
    val feelsChilly: String,

    // 風詳細画面
    val windDetailsTitle: String,
    val windSpeedAndDirection: String,
    val windDirectionLabel: String,
    val windSpeedLabel: String,
    val windGustsLabel: String,
    val windGustsMultiplier: (Double) -> String,
    val hourlyWindTitle: String,
    val dailyWindTitle: String,
    val beaufortScaleTitle: String,
    val beaufortScaleLevel: (Int) -> String,
    val lifeInsightsTitle: String,
    val laundryTitle: String,
    val umbrellaTitle: String,
    val cyclingTitle: String,
    val outdoorTitle: String,
    val peakWindNotice: (String, Double) -> String,
    val dominantWind: String,
    val maxWind: String,
    val maxGusts: String,

    // 今日の天気詳細画面
    val todayWeatherTitle: String,
    val todayOverview: String,
    val interactive24hChartTitle: String,
    val interactive24hChartSubtitle: String,
    val touchScrubberGuide: String,
    val precipitationAndProbability: String,
    val daypartsTitle: String,
    val morningTitle: String,
    val afternoonTitle: String,
    val eveningTitle: String,
    val overnightTitle: String,
    val lifestyleAdvisorTitle: String,
    val clothingTitle: String,
    val clothingTip: (Int) -> String,
    val umbrellaAdviceTitle: String,
    val umbrellaTip: (Int, Double) -> String,
    val laundryAdviceTitle: String,
    val laundryTip: (Int, Int) -> String,
    val uvAdviceTitle: String,
    val uvTip: (Int) -> String,
    val ventilationAdviceTitle: String,
    val ventilationTip: (Int, Int) -> String,
    val detailedMetricsTitle: String,
    val dewPointLabel: String,
    val sunScheduleTitle: String,
    val sunRemaining: (String) -> String,
    val daylightLabel: String,

    // 設定
    val settingsTitle: String,
    val settingsSubtitle: String,
    val tempUnitTitle: String,
    val tempUnitSubtitle: (String, Boolean) -> String,
    val windSpeedUnitTitle: String,
    val windSpeedUnitSubtitle: (String) -> String,
    val windSpeedMatchLanguage: String,
    val refreshTitle: String,
    val refreshSubtitle: (Boolean) -> String,
    val resetLocationTitle: String,
    val resetLocationSubtitle: String,
    val languageTitle: String,
    val languageSubtitle: String,
    val changeLanguageTitle: String = "言語を変更",
    val currentLanguageSection: String = "現在の言語",
    val availableLanguagesSection: String = "設定可能な言語",
    val weatherThemeTitle: String,
    val weatherThemeSubtitle: (Boolean) -> String,
    val themePresetTitle: String,
    val themePresetSubtitle: (String, Boolean) -> String,
    val themePresetDialogTitle: String,
    val themePresetDialogSubtitle: String,
    val appearanceTitle: String,
    val appearanceSubtitle: String,
    val generalSettingsTitle: String,
    val generalSettingsSubtitle: String,
    val dataSourcesTitle: String,
    val dataSourcesSubtitle: String,
    val dataSourcesSectionTitle: String,
    val dataAndSyncTitle: String,
    val aboutTitle: String,
    val syncNowTitle: String,
    val syncNowSubtitle: String,
    val clearCacheConfirmMessage: String,
    val dataSourcesOpenMeteoDesc: String,
    val dataSourcesFutureNotice: String,
    val sourceActiveBadge: String,
    val sourceComingSoonBadge: String,
    val sourceJmaTitle: String,
    val sourceJmaDesc: String,
    val sourceEcmwfTitle: String,
    val sourceEcmwfDesc: String,
    val sourceNoaaTitle: String,
    val sourceNoaaDesc: String,
    val appVersionTitle: String,
    val appVersionValue: String,
    val debugSettingsTitle: String,
    val debugSettingsSubtitle: String,
    val debugSimulationTitle: String,
    val debugSimulationSubtitle: String,
    val backgroundPreviewTitle: String,
    val backgroundPreviewSubtitle: String,
    val debugResetPreview: String,
    val clearCacheTitle: String,
    val clearCacheSubtitle: String,
    val clearCacheSuccess: String,
    val forceRefreshTitle: String,
    val forceRefreshSubtitle: String,
    val systemDiagnosticsTitle: String,
    val tabAll: String,
    val tabAppearance: String,
    val tabGeneral: String,
    val tabSources: String,
    val tabDebug: String,

    // 読み込み中・エラー
    val loadingWeather: String,
    val loadingLocation: String,
    val errorOccurred: String,
    val retry: String
)

val JapaneseStrings = AppStrings(
    appName = "Expressive Aether",
    selectLocation = "地名の選択",
    currentLocation = "現在地",
    currentLocationWithCity = { city -> "現在地 ($city)" },
    savedLocations = "登録した地名",
    addLocation = "地名を追加",
    currentlyViewing = "現在表示中",
    noSavedLocations = "登録された地名はありません",
    recentSearches = "最近検索した項目",
    searchCityPlaceholder = "都市名を入力...",
    searchingCities = "都市を検索中...",
    noCitiesFound = "該当する都市が見つかりません",
    close = "閉じる",
    cancel = "キャンセル",
    removeSaved = "登録解除",
    selected = "選択中",

    feelsLike = { temp -> "体感 $temp°" },
    high = { temp -> "最高 $temp°" },
    low = { temp -> "最低 $temp°" },
    updated = { time -> "更新: $time" },
    justNow = "たった今",
    minutesAgo = { mins -> "${mins}分前" },
    hoursAgo = { hours -> "${hours}時間前" },
    daysAgo = { days -> "${days}日前" },
    cachedDataBadge = { relative -> "キャッシュ: $relative" },
    weatherDataSource = "気象データ提供元: Open-Meteo",
    lastUpdatedRelative = { time, relative -> "更新: $time（$relative）" },
    cachedDataRelative = { time, relative -> "キャッシュ: $time（$relative）" },
    pullToRefreshHint = "タップして更新",
    hourlyForecast = "時間ごとの天気",
    tapForDetails = "タップして詳細",
    now = "現在",
    sevenDayForecast = "7日間の週間予報",
    today = "今日",
    tomorrow = "明日",

    wind = "風",
    uvIndex = "紫外線 (UV)",
    airQuality = "空気質",
    humidity = "湿度",
    sun = "太陽",
    moonPhase = "月の満ち欠け",
    pressure = "気圧",
    visibility = "視程",
    precipitation = "降水量",
    dailyPrecipitationSum = "降水量",
    todayTotalPrecip = "24時間合計",
    feelsLikeCard = "体感温度",

    windGusts = { gusts -> String.format(java.util.Locale.US, "突風: %.1f m/s", gusts) },
    uvDailyMax = { max -> "本日最大 UV $max" },
    uvAdvice = "日傘やUVクリーム推奨",
    uvLevelLow = "低い",
    uvLevelModerate = "普通",
    uvLevelHigh = "強い",
    uvLevelVeryHigh = "非常に強い",
    uvLevelExtreme = "極端に強い",

    aqiLevelGood = "良い",
    aqiLevelModerate = "普通",
    aqiLevelSensitive = "敏感な人に影響",
    aqiLevelUnhealthy = "健康に悪い",
    aqiLevelHazardous = "極めて悪い",

    humidityDry = "乾燥",
    humidityComfortable = "快適",
    humidityHumid = "多湿",
    dewPoint = { dp -> "露点 $dp°C" },

    sunrise = "日の出",
    sunset = "日の入り",
    daylightDuration = { duration -> "日照時間 $duration" },

    pressureLow = "低気圧",
    pressureNormal = "標準気圧",
    pressureHigh = "高気圧",

    visibilityClear = "明瞭",
    visibilityGood = "普通",
    visibilityMisty = "靄",
    visibilityFoggy = "霧",
    visibilityExcellent = "見通し良好",
    visibilityModerate = "視界良好",
    visibilityPoor = "視界不良",

    maxPrecipChance = { prob -> "最大確率 $prob%" },
    noPrecipitation = "現在降水なし",
    rainPrecip = "雨",
    snowPrecip = "降雪",

    tempDiff = { diff -> if (diff >= 0) "気温比 +$diff°" else "気温比 $diff°" },
    tempSame = "気温と同じ",
    feelsHot = "暑い",
    feelsWarm = "暖かい",
    feelsComfortable = "快適",
    feelsCool = "涼しい",
    feelsCold = "寒い",
    feelsChilly = "肌寒く感じる",

    windDetailsTitle = "風の詳細",
    windSpeedAndDirection = "風速と風向",
    windDirectionLabel = "風向",
    windSpeedLabel = "平均風速",
    windGustsLabel = "最大瞬間風速 (突風)",
    windGustsMultiplier = { mult -> "平均の %.1f 倍".format(mult) },
    hourlyWindTitle = "24時間の風予報",
    dailyWindTitle = "7日間の週間風予報",
    beaufortScaleTitle = "風力階級",
    beaufortScaleLevel = { lvl -> "風力 $lvl" },
    lifeInsightsTitle = "生活・行動への影響",
    laundryTitle = "洗濯物",
    umbrellaTitle = "傘の使用",
    cyclingTitle = "自転車・二輪",
    outdoorTitle = "換気・アウトドア",
    peakWindNotice = { time, spd -> "$time 頃に最大突風 %.1f m/s を予想".format(spd) },
    dominantWind = "卓越風向",
    maxWind = "最大風速",
    maxGusts = "最大突風",

    // 今日の天気詳細画面
    todayWeatherTitle = "今日の詳細天気",
    todayOverview = "本日の空模様と推移",
    interactive24hChartTitle = "タイムライン",
    interactive24hChartSubtitle = "グラフをなぞって詳細を確認",
    touchScrubberGuide = "タップまたはドラッグで時間帯ごとの詳細値を表示",
    precipitationAndProbability = "降水確率・降水量",
    daypartsTitle = "時間帯ごとのステージ分析",
    morningTitle = "朝（6:00 - 12:00）",
    afternoonTitle = "昼（12:00 - 18:00）",
    eveningTitle = "夕方〜夜（18:00 - 24:00）",
    overnightTitle = "深夜〜早朝（0:00 - 6:00）",
    lifestyleAdvisorTitle = "生活指数",
    clothingTitle = "服装指数",
    clothingTip = { temp ->
        when {
            temp >= 26 -> "半袖で涼しく過ごせます。通気性の良い服装を推奨"
            temp >= 20 -> "長袖シャツやカットソーが最適。羽織るものがあると安心"
            temp >= 15 -> "セーターやカーディガン、薄手の上着がおすすめ"
            temp >= 10 -> "ジャケットやトレンチコートなどの上着が必要です"
            else -> "冬物コートやマフラーでしっかり防寒対策を"
        }
    },
    umbrellaAdviceTitle = "傘指数",
    umbrellaTip = { prob, mm ->
        when {
            prob >= 60 || mm >= 2.0 -> "しっかりした雨具や長傘を持ってお出かけください"
            prob >= 30 || mm > 0.0 -> "折りたたみ傘をバッグに入れておくと安心です"
            else -> "傘の心配は不要です。身軽にお出かけできます"
        }
    },
    laundryAdviceTitle = "お洗濯指数",
    laundryTip = { humidity, rainProb ->
        when {
            rainProb >= 40 -> "雨の心配があるため部屋干しを強く推奨します"
            humidity <= 50 -> "速乾！絶好の洗濯日和。厚手の衣類も気持ちよく乾きます"
            humidity <= 70 -> "外干し可能。午後の急な天候変化にはご注意ください"
            else -> "湿度が高めです。部屋干しまたは乾燥機の併用がおすすめ"
        }
    },
    uvAdviceTitle = "紫外線指数",
    uvTip = { uv ->
        when {
            uv >= 8 -> "極めて強い紫外線。日傘、サングラス、日焼け止めが必須です"
            uv >= 6 -> "紫外線が強めです。日陰を利用し日焼け対策をしっかりと"
            uv >= 3 -> "中程度の日差し。長時間の外出時はUV対策を推奨"
            else -> "紫外線は穏やかです。特別な対策は不要です"
        }
    },
    ventilationAdviceTitle = "換気・快適指数",
    ventilationTip = { humidity, aqi ->
        when {
            aqi > 100 -> "大気環境に注意。短時間の換気にとどめることを推奨します"
            humidity in 40..60 -> "快適な空気感。心地よい外気を取り入れる絶好のタイミング"
            humidity > 70 -> "外気の湿度が高めです。換気後のエアコン除湿が効果的"
            else -> "空気がやや乾燥しています。加湿器の活用を検討してください"
        }
    },
    detailedMetricsTitle = "詳細情報",
    dewPointLabel = "露点温度",
    sunScheduleTitle = "日の出・日の入り",
    sunRemaining = { remain -> "日没まであと $remain" },
    daylightLabel = "昼の長さ",

    settingsTitle = "設定",
    settingsSubtitle = "環境設定とシステム調整",
    tempUnitTitle = "温度単位",
    tempUnitSubtitle = { symbol, isC -> "現在: $symbol (${if (isC) "摂氏" else "華氏"})" },
    windSpeedUnitTitle = "風速の単位",
    windSpeedUnitSubtitle = { unit -> "現在: $unit" },
    windSpeedMatchLanguage = "言語に合わせる",
    refreshTitle = "気象データを更新",
    refreshSubtitle = { isRef -> if (isRef) "最新データを受信中..." else "現在の観測情報と予報を同期" },
    resetLocationTitle = "現在地に戻す",
    resetLocationSubtitle = "GPS現在地またはデフォルト都市に設定",
    languageTitle = "言語設定",
    languageSubtitle = "アプリの表示言語を切り替え",
    changeLanguageTitle = "言語を変更",
    currentLanguageSection = "現在の言語",
    availableLanguagesSection = "設定可能な言語",
    weatherThemeTitle = "天気に連動したテーマカラー",
    weatherThemeSubtitle = { enabled -> if (enabled) "現在の天候に合わせてアプリ全体の色調を自動調整中" else "標準のテーマカラーを使用中" },
    themePresetTitle = "テーマカラー・プリセット",
    themePresetSubtitle = { name, isAdaptive -> if (isAdaptive) "天候に合わせて自動変化中 ($name)" else "$name に固定中" },
    themePresetDialogTitle = "テーマカラーの選択",
    themePresetDialogSubtitle = "好みのカラーを選択して固定、または天候連動に設定できます",
    appearanceTitle = "外観設定",
    appearanceSubtitle = "テーマカラー設定",
    generalSettingsTitle = "一般設定",
    generalSettingsSubtitle = "言語、単位設定（温度・風速）",
    dataSourcesTitle = "情報ソース設定",
    dataSourcesSubtitle = "気象データ提供元の確認と将来のソース切り替え",
    dataSourcesSectionTitle = "気象データ提供元",
    dataAndSyncTitle = "気象データと同期",
    aboutTitle = "アプリ情報",
    syncNowTitle = "気象データを今すぐ更新",
    syncNowSubtitle = "最新の観測値と予報データを即時取得します",
    clearCacheConfirmMessage = "保存されているオフライン気象データを消去します。次回の更新時に最新データを再取得します。",
    dataSourcesOpenMeteoDesc = "気象庁 (JMA) ＆ Open-Meteo\n日本国内の気象情報は気象庁公式データ（全国約1,300地点のアメダス実測値・気象台発表の天気予報・概況解説）を直接取得しています。日本国外の地点は全球対応のOpen-Meteo APIを使用しています。",
    dataSourcesFutureNotice = "国内地点は気象庁公式サーバーから10分毎のアメダス観測確定値および気象台発表の公式予報を直接取得しています。",
    sourceActiveBadge = "使用中",
    sourceComingSoonBadge = "近日対応",
    sourceJmaTitle = "気象庁 (JMA)",
    sourceJmaDesc = "日本国内の局地予報・高解像度降水ナウキャスト・メソ数値予報モデル (MSM)。",
    sourceEcmwfTitle = "ECMWF (欧州中期気象予報センター)",
    sourceEcmwfDesc = "世界最高峰の全球数値予報モデル (IFS)。中期予測精度に優れます。",
    sourceNoaaTitle = "NOAA GFS (米国海洋大気庁)",
    sourceNoaaDesc = "米国気象局運用の全球気象予報システム。",
    appVersionTitle = "バージョン",
    appVersionValue = "1.0 (Expressive Edition)",
    debugSettingsTitle = "デバッグ設定",
    debugSettingsSubtitle = "天候アニメーションシミュレーション、キャッシュ管理",
    debugSimulationTitle = "天候アニメーションシミュレーション",
    debugSimulationSubtitle = "各天候の背景グラデーション、雲、降水、雷などのアニメーションをテスト表示",
    backgroundPreviewTitle = "天候アニメーションシミュレーション",
    backgroundPreviewSubtitle = "各天候の背景グラデーション、雲、降水、雷などのアニメーションをテスト表示",
    debugResetPreview = "実際の天候に戻す",
    clearCacheTitle = "キャッシュを消去",
    clearCacheSubtitle = "保存されたオフライン気象データと一時キャッシュをクリア",
    clearCacheSuccess = "キャッシュを消去しました",
    forceRefreshTitle = "強制再同期",
    forceRefreshSubtitle = "APIサーバーから最新データを直接再取得",
    systemDiagnosticsTitle = "システム診断情報",
    tabAll = "すべて",
    tabAppearance = "外観",
    tabGeneral = "一般",
    tabSources = "情報ソース",
    tabDebug = "デバッグ",

    loadingWeather = "気象データを取得中...",
    loadingLocation = "現在地を測位中...",
    errorOccurred = "エラーが発生しました",
    retry = "再試行"
)

val EnglishStrings = AppStrings(
    appName = "Expressive Aether",
    selectLocation = "Select Location",
    currentLocation = "Current Location",
    currentLocationWithCity = { city -> "Current Location ($city)" },
    savedLocations = "Saved Locations",
    addLocation = "Add Location",
    currentlyViewing = "Currently Viewing",
    noSavedLocations = "No saved locations",
    recentSearches = "Recent Searches",
    searchCityPlaceholder = "Search cities...",
    searchingCities = "Searching cities...",
    noCitiesFound = "No cities found",
    close = "Close",
    cancel = "Cancel",
    removeSaved = "Remove",
    selected = "Selected",

    feelsLike = { temp -> "Feels like $temp°" },
    high = { temp -> "H: $temp°" },
    low = { temp -> "L: $temp°" },
    updated = { time -> "Updated: $time" },
    justNow = "Just now",
    minutesAgo = { mins -> "${mins}m ago" },
    hoursAgo = { hours -> "${hours}h ago" },
    daysAgo = { days -> "${days}d ago" },
    cachedDataBadge = { relative -> "Cached: $relative" },
    weatherDataSource = "Weather data by Open-Meteo",
    lastUpdatedRelative = { time, relative -> "Updated: $time ($relative)" },
    cachedDataRelative = { time, relative -> "Cached: $time ($relative)" },
    pullToRefreshHint = "Tap to refresh",
    hourlyForecast = "Hourly Forecast",
    tapForDetails = "Tap for details",
    now = "Now",
    sevenDayForecast = "7-Day Forecast",
    today = "Today",
    tomorrow = "Tomorrow",

    wind = "Wind",
    uvIndex = "UV Index",
    airQuality = "Air Quality",
    humidity = "Humidity",
    sun = "Sun",
    moonPhase = "Moon Phase",
    pressure = "Pressure",
    visibility = "Visibility",
    precipitation = "Precipitation",
    dailyPrecipitationSum = "Daily Rainfall",
    todayTotalPrecip = "24h Total",
    feelsLikeCard = "Feels Like",

    windGusts = { gusts -> String.format(java.util.Locale.US, "Gusts: %.1f m/s", gusts) },
    uvDailyMax = { max -> "Daily Max UV $max" },
    uvAdvice = "Sunscreen recommended",
    uvLevelLow = "Low",
    uvLevelModerate = "Moderate",
    uvLevelHigh = "High",
    uvLevelVeryHigh = "Very High",
    uvLevelExtreme = "Extreme",

    aqiLevelGood = "Good",
    aqiLevelModerate = "Moderate",
    aqiLevelSensitive = "Sensitive",
    aqiLevelUnhealthy = "Unhealthy",
    aqiLevelHazardous = "Hazardous",

    humidityDry = "Dry",
    humidityComfortable = "Comfortable",
    humidityHumid = "Humid",
    dewPoint = { dp -> "Dew point $dp°C" },

    sunrise = "Sunrise",
    sunset = "Sunset",
    daylightDuration = { duration -> "Daylight $duration" },

    pressureLow = "Low",
    pressureNormal = "Normal",
    pressureHigh = "High",

    visibilityClear = "Clear",
    visibilityGood = "Good",
    visibilityMisty = "Misty",
    visibilityFoggy = "Foggy",
    visibilityExcellent = "Clear View",
    visibilityModerate = "Good Visibility",
    visibilityPoor = "Poor Visibility",

    maxPrecipChance = { prob -> "Max chance $prob%" },
    noPrecipitation = "No precipitation",
    rainPrecip = "Rain",
    snowPrecip = "Snow",

    tempDiff = { diff -> if (diff >= 0) "+$diff° vs temp" else "$diff° vs temp" },
    tempSame = "Same as temp",
    feelsHot = "Hot",
    feelsWarm = "Warm",
    feelsComfortable = "Comfortable",
    feelsCool = "Cool",
    feelsCold = "Cold",
    feelsChilly = "Feels chilly",

    windDetailsTitle = "Wind Details",
    windSpeedAndDirection = "Speed & Direction",
    windDirectionLabel = "Direction",
    windSpeedLabel = "Average Wind",
    windGustsLabel = "Peak Wind Gusts",
    windGustsMultiplier = { mult -> "%.1fx avg speed".format(mult) },
    hourlyWindTitle = "24-Hour Wind Forecast",
    dailyWindTitle = "7-Day Wind Forecast",
    beaufortScaleTitle = "Beaufort Wind Scale",
    beaufortScaleLevel = { lvl -> "Force $lvl" },
    lifeInsightsTitle = "Living & Activity Insights",
    laundryTitle = "Laundry",
    umbrellaTitle = "Umbrella",
    cyclingTitle = "Cycling",
    outdoorTitle = "Outdoor & Windows",
    peakWindNotice = { time, spd -> "Peak gusts of %.1f m/s around $time".format(spd) },
    dominantWind = "Dominant Wind",
    maxWind = "Max Wind",
    maxGusts = "Max Gusts",

    // 今日の天気詳細画面
    todayWeatherTitle = "Today's Weather Details",
    todayOverview = "Today's Conditions & Outlook",
    interactive24hChartTitle = "Timeline",
    interactive24hChartSubtitle = "Scrub the chart to explore details",
    touchScrubberGuide = "Tap or drag along the timeline for hourly values",
    precipitationAndProbability = "Precipitation & Probability",
    daypartsTitle = "Dayparts Breakdown",
    morningTitle = "Morning (6:00 - 12:00)",
    afternoonTitle = "Afternoon (12:00 - 18:00)",
    eveningTitle = "Evening (18:00 - 24:00)",
    overnightTitle = "Overnight (0:00 - 6:00)",
    lifestyleAdvisorTitle = "Life Indices",
    clothingTitle = "Clothing Index",
    clothingTip = { temp ->
        when {
            temp >= 26 -> "Short sleeves recommended. Wear light, breathable clothing"
            temp >= 20 -> "Long-sleeve shirt or light top is ideal. Keep a layer handy"
            temp >= 15 -> "Sweater, cardigan, or a light jacket recommended"
            temp >= 10 -> "A jacket or trench coat is needed for comfort"
            else -> "Heavy coat, scarf, and warm layers strongly advised"
        }
    },
    umbrellaAdviceTitle = "Umbrella Index",
    umbrellaTip = { prob, mm ->
        when {
            prob >= 60 || mm >= 2.0 -> "Sturdy umbrella or rain gear essential today"
            prob >= 30 || mm > 0.0 -> "Keep a compact folding umbrella in your bag"
            else -> "No umbrella needed today. Travel light"
        }
    },
    laundryAdviceTitle = "Laundry Index",
    laundryTip = { humidity, rainProb ->
        when {
            rainProb >= 40 -> "Indoor drying strongly recommended due to rain risk"
            humidity <= 50 -> "Fast dry! Perfect laundry weather for heavy clothes"
            humidity <= 70 -> "Outdoor drying okay. Watch out for sudden afternoon clouds"
            else -> "High humidity. Indoor drying or machine dryer recommended"
        }
    },
    uvAdviceTitle = "UV Index",
    uvTip = { uv ->
        when {
            uv >= 8 -> "Very high UV! Sunscreen, sunglasses, and hat essential"
            uv >= 6 -> "High UV rays. Seek shade during midday and apply sunscreen"
            uv >= 3 -> "Moderate sunlight. UV protection advised for long outdoor stays"
            else -> "Low UV levels. No special precautions required"
        }
    },
    ventilationAdviceTitle = "Comfort & Ventilation",
    ventilationTip = { humidity, aqi ->
        when {
            aqi > 100 -> "Air quality alert. Keep window ventilation brief"
            humidity in 40..60 -> "Crisp and fresh air! Ideal time to air out rooms"
            humidity > 70 -> "Outdoor air is muggy. Dehumidifier/AC recommended after airing"
            else -> "Air is somewhat dry. Consider using a humidifier indoors"
        }
    },
    detailedMetricsTitle = "Details",
    dewPointLabel = "Dew Point",
    sunScheduleTitle = "Sun Schedule",
    sunRemaining = { remain -> "$remain until sunset" },
    daylightLabel = "Daylight",

    settingsTitle = "Settings",
    settingsSubtitle = "Preferences & System Configuration",
    tempUnitTitle = "Temperature Unit",
    tempUnitSubtitle = { symbol, isC -> "Current: $symbol (${if (isC) "Celsius" else "Fahrenheit"})" },
    windSpeedUnitTitle = "Wind Speed Unit",
    windSpeedUnitSubtitle = { unit -> "Current: $unit" },
    windSpeedMatchLanguage = "Match Language",
    refreshTitle = "Refresh Weather Data",
    refreshSubtitle = { isRef -> if (isRef) "Receiving latest data..." else "Sync current observations & forecast" },
    resetLocationTitle = "Back to Current Location",
    resetLocationSubtitle = "Use GPS location or default city",
    languageTitle = "Language",
    languageSubtitle = "Switch display language",
    changeLanguageTitle = "Change language",
    currentLanguageSection = "Current language",
    availableLanguagesSection = "Available languages",
    weatherThemeTitle = "Weather-Adaptive Theme",
    weatherThemeSubtitle = { enabled -> if (enabled) "App theme dynamically matches current weather" else "Using default system theme colors" },
    themePresetTitle = "Theme Color & Preset",
    themePresetSubtitle = { name, isAdaptive -> if (isAdaptive) "Adapting to weather ($name)" else "Fixed to $name" },
    themePresetDialogTitle = "Select Theme Color",
    themePresetDialogSubtitle = "Choose a preset color to fix, or enable weather-adaptive colors",
    appearanceTitle = "Appearance",
    appearanceSubtitle = "Theme color settings",
    generalSettingsTitle = "General Settings",
    generalSettingsSubtitle = "Language and unit preferences (Temp & Wind)",
    dataSourcesTitle = "Data Sources",
    dataSourcesSubtitle = "Weather forecast data providers & future source switching",
    dataSourcesSectionTitle = "Weather Data Provider",
    dataAndSyncTitle = "Weather Data & Sync",
    aboutTitle = "App Info",
    syncNowTitle = "Sync Weather Data",
    syncNowSubtitle = "Fetch latest observations & forecast",
    clearCacheConfirmMessage = "Cached weather data will be deleted. Fresh data will be retrieved upon next refresh.",
    dataSourcesOpenMeteoDesc = "Japan Meteorological Agency (JMA) & Open-Meteo\nDomestic weather is directly retrieved from JMA official data (AMeDAS observation stations nationwide, official regional forecasts & overviews). Overseas locations use the Open-Meteo global API.",
    dataSourcesFutureNotice = "Domestic weather data is automatically retrieved from official JMA endpoints, with global locations seamlessly powered by Open-Meteo.",
    sourceActiveBadge = "Active",
    sourceComingSoonBadge = "Coming Soon",
    sourceJmaTitle = "Japan Meteorological Agency (JMA)",
    sourceJmaDesc = "Japanese regional high-resolution radar and mesoscale numerical forecast model (MSM).",
    sourceEcmwfTitle = "ECMWF Integrated Forecast System",
    sourceEcmwfDesc = "World-leading global medium-range numerical weather prediction model.",
    sourceNoaaTitle = "NOAA GFS (Global Forecast System)",
    sourceNoaaDesc = "Global operational weather model from the US National Weather Service.",
    appVersionTitle = "Version",
    appVersionValue = "1.0 (Expressive Edition)",
    debugSettingsTitle = "Debug Settings",
    debugSettingsSubtitle = "Atmosphere animation preview and cache tools",
    debugSimulationTitle = "Atmosphere Simulation",
    debugSimulationSubtitle = "Test background animations, clouds, rain, thunder, snow, and fog",
    backgroundPreviewTitle = "Atmosphere Simulation",
    backgroundPreviewSubtitle = "Test background animations, clouds, rain, thunder, snow, and fog",
    debugResetPreview = "Reset to actual weather",
    clearCacheTitle = "Clear App Cache",
    clearCacheSubtitle = "Clear cached weather data and local room database",
    clearCacheSuccess = "Cache cleared successfully",
    forceRefreshTitle = "Force Re-sync",
    forceRefreshSubtitle = "Directly fetch newest data from remote server",
    systemDiagnosticsTitle = "System Diagnostics",
    tabAll = "All",
    tabAppearance = "Appearance",
    tabGeneral = "General",
    tabSources = "Sources",
    tabDebug = "Debug",

    loadingWeather = "Fetching weather data...",
    loadingLocation = "Locating your position...",
    errorOccurred = "An error occurred",
    retry = "Retry"
)

val HindiStrings = AppStrings(
    appName = "Expressive Aether",
    selectLocation = "स्थान चुनें",
    currentLocation = "वर्तमान स्थान",
    currentLocationWithCity = { city -> "वर्तमान स्थान ($city)" },
    savedLocations = "सहेजे गए स्थान",
    addLocation = "स्थान जोड़ें",
    currentlyViewing = "अभी देख रहे हैं",
    noSavedLocations = "कोई सहेजा गया स्थान नहीं",
    recentSearches = "हाल की खोजें",
    searchCityPlaceholder = "शहर खोजें...",
    searchingCities = "शहर खोजे जा रहे हैं...",
    noCitiesFound = "कोई शहर नहीं मिला",
    close = "बंद करें",
    cancel = "रद्द करें",
    removeSaved = "हटाएँ",
    selected = "चुना गया",

    feelsLike = { temp -> "महसूस होता है $temp°" },
    high = { temp -> "उच्च: $temp°" },
    low = { temp -> "न्यून: $temp°" },
    updated = { time -> "अपडेट: $time" },
    justNow = "अभी-अभी",
    minutesAgo = { mins -> "${mins} मिनट पहले" },
    hoursAgo = { hours -> "${hours} घंटे पहले" },
    daysAgo = { days -> "${days} दिन पहले" },
    cachedDataBadge = { relative -> "कैश: $relative" },
    weatherDataSource = "मौसम डेटा: Open-Meteo",
    lastUpdatedRelative = { time, relative -> "अपडेट: $time ($relative)" },
    cachedDataRelative = { time, relative -> "कैश: $time ($relative)" },
    pullToRefreshHint = "रीफ़्रेश करने के लिए टैप करें",
    hourlyForecast = "घंटेवार पूर्वानुमान",
    tapForDetails = "विवरण के लिए टैप करें",
    now = "अभी",
    sevenDayForecast = "7-दिन का पूर्वानुमान",
    today = "आज",
    tomorrow = "कल",

    wind = "हवा",
    uvIndex = "UV सूचकांक",
    airQuality = "वायु गुणवत्ता",
    humidity = "नमी",
    sun = "सूरज",
    moonPhase = "चंद्र कला",
    pressure = "दबाव",
    visibility = "दृश्यता",
    precipitation = "वर्षा",
    dailyPrecipitationSum = "दैनिक वर्षा",
    todayTotalPrecip = "24 घंटे कुल",
    feelsLikeCard = "महसूस होता है",

    windGusts = { gusts -> String.format(java.util.Locale.US, "झोंके: %.1f m/s", gusts) },
    uvDailyMax = { max -> "दैनिक अधिकतम UV $max" },
    uvAdvice = "सनस्क्रीन लगाने की सलाह दी जाती है",
    uvLevelLow = "कम",
    uvLevelModerate = "मध्यम",
    uvLevelHigh = "अधिक",
    uvLevelVeryHigh = "बहुत अधिक",
    uvLevelExtreme = "अत्यधिक",

    aqiLevelGood = "अच्छी",
    aqiLevelModerate = "मध्यम",
    aqiLevelSensitive = "संवेदनशील",
    aqiLevelUnhealthy = "अस्वास्थ्यकर",
    aqiLevelHazardous = "खतरनाक",

    humidityDry = "शुष्क",
    humidityComfortable = "आरामदायक",
    humidityHumid = "नम",
    dewPoint = { dp -> "ओस बिंदु $dp°C" },

    sunrise = "सूर्योदय",
    sunset = "सूर्यास्त",
    daylightDuration = { duration -> "दिन की रोशनी $duration" },

    pressureLow = "कम",
    pressureNormal = "सामान्य",
    pressureHigh = "अधिक",

    visibilityClear = "साफ़",
    visibilityGood = "अच्छी",
    visibilityMisty = "धुंधली",
    visibilityFoggy = "कोहरा",
    visibilityExcellent = "बिल्कुल साफ़ दृश्य",
    visibilityModerate = "अच्छी दृश्यता",
    visibilityPoor = "कम दृश्यता",

    maxPrecipChance = { prob -> "अधिकतम संभावना $prob%" },
    noPrecipitation = "कोई वर्षा नहीं",
    rainPrecip = "बारिश",
    snowPrecip = "बर्फ़",

    tempDiff = { diff -> if (diff >= 0) "+$diff° तापमान से" else "$diff° तापमान से" },
    tempSame = "तापमान के बराबर",
    feelsHot = "गर्म",
    feelsWarm = "हल्की गर्मी",
    feelsComfortable = "आरामदायक",
    feelsCool = "ठंडक",
    feelsCold = "ठंडा",
    feelsChilly = "ठिठुरन भरा",

    windDetailsTitle = "हवा का विवरण",
    windSpeedAndDirection = "गति और दिशा",
    windDirectionLabel = "दिशा",
    windSpeedLabel = "औसत हवा",
    windGustsLabel = "अधिकतम झोंके",
    windGustsMultiplier = { mult -> "औसत गति का %.1fx".format(mult) },
    hourlyWindTitle = "24-घंटे का हवा पूर्वानुमान",
    dailyWindTitle = "7-दिन का हवा पूर्वानुमान",
    beaufortScaleTitle = "ब्यूफ़ोर्ट हवा पैमाना",
    beaufortScaleLevel = { lvl -> "स्तर $lvl" },
    lifeInsightsTitle = "जीवन और गतिविधि सुझाव",
    laundryTitle = "कपड़े धोना",
    umbrellaTitle = "छाता",
    cyclingTitle = "साइकिलिंग",
    outdoorTitle = "बाहर और खिड़कियाँ",
    peakWindNotice = { time, spd -> "$time के आसपास %.1f m/s तक के तेज़ झोंके".format(spd) },
    dominantWind = "प्रमुख हवा",
    maxWind = "अधिकतम हवा",
    maxGusts = "अधिकतम झोंके",

    todayWeatherTitle = "आज के मौसम का विवरण",
    todayOverview = "आज की स्थिति और नज़रिया",
    interactive24hChartTitle = "समयरेखा",
    interactive24hChartSubtitle = "विवरण देखने के लिए चार्ट पर उंगली घुमाएँ",
    touchScrubberGuide = "घंटेवार मान के लिए समयरेखा पर टैप या खींचें",
    precipitationAndProbability = "वर्षा और संभावना",
    daypartsTitle = "दिन के हिस्सों का विवरण",
    morningTitle = "सुबह (6:00 - 12:00)",
    afternoonTitle = "दोपहर (12:00 - 18:00)",
    eveningTitle = "शाम (18:00 - 24:00)",
    overnightTitle = "रात (0:00 - 6:00)",
    lifestyleAdvisorTitle = "जीवन सूचकांक",
    clothingTitle = "कपड़ों का सूचकांक",
    clothingTip = { temp ->
        when {
            temp >= 26 -> "आधी बाँह के कपड़े पहनें। हल्के, हवादार कपड़े पहनें"
            temp >= 20 -> "पूरी बाँह की कमीज़ या हल्का ऊपरी कपड़ा ठीक रहेगा। एक परत साथ रखें"
            temp >= 15 -> "स्वेटर, कार्डिगन या हल्की जैकेट पहनने की सलाह है"
            temp >= 10 -> "आराम के लिए जैकेट या ट्रेंच कोट ज़रूरी है"
            else -> "मोटा कोट, स्कार्फ़ और गर्म परतें ज़रूर पहनें"
        }
    },
    umbrellaAdviceTitle = "छाते का सूचकांक",
    umbrellaTip = { prob, mm ->
        when {
            prob >= 60 || mm >= 2.0 -> "आज मज़बूत छाता या रेन-गीयर ज़रूरी है"
            prob >= 30 || mm > 0.0 -> "बैग में छोटा तह होने वाला छाता रखें"
            else -> "आज छाते की ज़रूरत नहीं। हल्के होकर निकलें"
        }
    },
    laundryAdviceTitle = "कपड़े धोने का सूचकांक",
    laundryTip = { humidity, rainProb ->
        when {
            rainProb >= 40 -> "बारिश के ख़तरे के कारण कपड़े अंदर सुखाने की सलाह है"
            humidity <= 50 -> "तेज़ सूखेगा! भारी कपड़ों के लिए बेहतरीन मौसम"
            humidity <= 70 -> "बाहर सुखाना ठीक है। दोपहर के अचानक बादलों से सावधान रहें"
            else -> "नमी ज़्यादा है। अंदर सुखाएँ या ड्रायर का उपयोग करें"
        }
    },
    uvAdviceTitle = "UV सूचकांक",
    uvTip = { uv ->
        when {
            uv >= 8 -> "UV बहुत अधिक! सनस्क्रीन, धूप का चश्मा और टोपी ज़रूरी है"
            uv >= 6 -> "तेज़ UV किरणें। दोपहर में छाँव खोजें और सनस्क्रीन लगाएँ"
            uv >= 3 -> "मध्यम धूप। लंबे समय बाहर रहें तो UV सुरक्षा अपनाएँ"
            else -> "UV कम है। कोई ख़ास सावधानी ज़रूरी नहीं"
        }
    },
    ventilationAdviceTitle = "आराम और हवा का आना-जाना",
    ventilationTip = { humidity, aqi ->
        when {
            aqi > 100 -> "वायु गुणवत्ता चेतावनी। खिड़कियाँ थोड़ी देर ही खोलें"
            humidity in 40..60 -> "ताज़ा और साफ़ हवा! कमरे में हवा करने का बेहतरीन समय"
            humidity > 70 -> "बाहर की हवा उमस भरी है। हवा करने के बाद डीह्यूमिडिफ़ायर/AC चलाएँ"
            else -> "हवा कुछ शुष्क है। घर के अंदर ह्यूमिडिफ़ायर का उपयोग सोचें"
        }
    },
    detailedMetricsTitle = "विवरण",
    dewPointLabel = "ओस बिंदु",
    sunScheduleTitle = "सूरज का कार्यक्रम",
    sunRemaining = { remain -> "सूर्यास्त में $remain बाकी" },
    daylightLabel = "दिन की रोशनी",

    settingsTitle = "सेटिंग",
    settingsSubtitle = "पसंद और सिस्टम कॉन्फ़िगरेशन",
    tempUnitTitle = "तापमान इकाई",
    tempUnitSubtitle = { symbol, isC -> "अभी: $symbol (${if (isC) "सेल्सियस" else "फ़ारेनहाइट"})" },
    windSpeedUnitTitle = "हवा की गति इकाई",
    windSpeedUnitSubtitle = { unit -> "अभी: $unit" },
    windSpeedMatchLanguage = "भाषा के अनुसार",
    refreshTitle = "मौसम डेटा रीफ़्रेश करें",
    refreshSubtitle = { isRef -> if (isRef) "ताज़ा डेटा लिया जा रहा है..." else "मौजूदा अवलोकन और पूर्वानुमान सिंक करें" },
    resetLocationTitle = "वर्तमान स्थान पर वापस",
    resetLocationSubtitle = "GPS स्थान या डिफ़ॉल्ट शहर का उपयोग करें",
    languageTitle = "भाषा",
    languageSubtitle = "प्रदर्शन भाषा बदलें",
    changeLanguageTitle = "भाषा बदलें",
    currentLanguageSection = "वर्तमान भाषा",
    availableLanguagesSection = "उपलब्ध भाषाएँ",
    weatherThemeTitle = "मौसम-अनुकूल थीम",
    weatherThemeSubtitle = { enabled -> if (enabled) "ऐप की थीम मौजूदा मौसम के अनुसार बदलती है" else "डिफ़ॉल्ट सिस्टम थीम रंगों का उपयोग हो रहा है" },
    themePresetTitle = "थीम रंग और प्रीसेट",
    themePresetSubtitle = { name, isAdaptive -> if (isAdaptive) "मौसम के अनुसार ढल रहा है ($name)" else "$name पर स्थिर" },
    themePresetDialogTitle = "थीम रंग चुनें",
    themePresetDialogSubtitle = "कोई प्रीसेट रंग स्थिर करने के लिए चुनें, या मौसम-अनुकूल रंग चालू करें",
    appearanceTitle = "दिखावट",
    appearanceSubtitle = "थीम रंग सेटिंग",
    generalSettingsTitle = "सामान्य सेटिंग",
    generalSettingsSubtitle = "भाषा और इकाई पसंद (तापमान और हवा)",
    dataSourcesTitle = "डेटा स्रोत",
    dataSourcesSubtitle = "मौसम पूर्वानुमान डेटा प्रदाता और भविष्य के स्रोत विकल्प",
    dataSourcesSectionTitle = "मौसम डेटा प्रदाता",
    dataAndSyncTitle = "मौसम डेटा और सिंक",
    aboutTitle = "ऐप जानकारी",
    syncNowTitle = "मौसम डेटा सिंक करें",
    syncNowSubtitle = "ताज़ा अवलोकन और पूर्वानुमान लाएँ",
    clearCacheConfirmMessage = "कैश किया गया मौसम डेटा मिट जाएगा। अगले रीफ़्रेश पर ताज़ा डेटा लिया जाएगा।",
    dataSourcesOpenMeteoDesc = "जापान मौसम विज्ञान एजेंसी (JMA) और Open-Meteo\nघरेलू मौसम सीधे JMA के आधिकारिक डेटा से लिया जाता है (पूरे देश के AMeDAS अवलोकन केंद्र, आधिकारिक क्षेत्रीय पूर्वानुमान और सारांश)। विदेशी स्थानों के लिए Open-Meteo वैश्विक API का उपयोग होता है।",
    dataSourcesFutureNotice = "घरेलू मौसम डेटा अपने आप आधिकारिक JMA स्रोतों से लिया जाता है, और वैश्विक स्थान Open-Meteo से चलते हैं।",
    sourceActiveBadge = "सक्रिय",
    sourceComingSoonBadge = "जल्द आ रहा है",
    sourceJmaTitle = "जापान मौसम विज्ञान एजेंसी (JMA)",
    sourceJmaDesc = "जापानी क्षेत्रीय उच्च-रिज़ॉल्यूशन रडार और मेसोस्केल संख्यात्मक पूर्वानुमान मॉडल (MSM)।",
    sourceEcmwfTitle = "ECMWF एकीकृत पूर्वानुमान प्रणाली",
    sourceEcmwfDesc = "विश्व-अग्रणी वैश्विक मध्यम-अवधि संख्यात्मक मौसम पूर्वानुमान मॉडल।",
    sourceNoaaTitle = "NOAA GFS (वैश्विक पूर्वानुमान प्रणाली)",
    sourceNoaaDesc = "अमेरिकी राष्ट्रीय मौसम सेवा का वैश्विक परिचालन मौसम मॉडल।",
    appVersionTitle = "संस्करण",
    appVersionValue = "1.0 (Expressive Edition)",
    debugSettingsTitle = "डीबग सेटिंग",
    debugSettingsSubtitle = "वातावरण एनिमेशन पूर्वावलोकन और कैश उपकरण",
    debugSimulationTitle = "वातावरण सिमुलेशन",
    debugSimulationSubtitle = "पृष्ठभूमि एनिमेशन, बादल, बारिश, गरज, बर्फ़ और कोहरा आज़माएँ",
    backgroundPreviewTitle = "वातावरण सिमुलेशन",
    backgroundPreviewSubtitle = "पृष्ठभूमि एनिमेशन, बादल, बारिश, गरज, बर्फ़ और कोहरा आज़माएँ",
    debugResetPreview = "असली मौसम पर वापस",
    clearCacheTitle = "ऐप कैश साफ़ करें",
    clearCacheSubtitle = "कैश किया मौसम डेटा और स्थानीय डेटाबेस साफ़ करें",
    clearCacheSuccess = "कैश सफलतापूर्वक साफ़ हो गया",
    forceRefreshTitle = "ज़बरदस्ती फिर से सिंक करें",
    forceRefreshSubtitle = "रिमोट सर्वर से सीधे सबसे नया डेटा लाएँ",
    systemDiagnosticsTitle = "सिस्टम निदान",
    tabAll = "सभी",
    tabAppearance = "दिखावट",
    tabGeneral = "सामान्य",
    tabSources = "स्रोत",
    tabDebug = "डीबग",

    loadingWeather = "मौसम डेटा लाया जा रहा है...",
    loadingLocation = "आपका स्थान खोजा जा रहा है...",
    errorOccurred = "एक त्रुटि हुई",
    retry = "फिर कोशिश करें"
)

val SimplifiedChineseStrings = AppStrings(
    appName = "Expressive Aether",
    selectLocation = "选择地点",
    currentLocation = "当前位置",
    currentLocationWithCity = { city -> "当前位置 ($city)" },
    savedLocations = "已保存的地点",
    savedCities = "已保存的城市",
    addLocation = "添加地点",
    currentlyViewing = "当前查看",
    noSavedLocations = "暂无已保存的地点",
    recentSearches = "最近搜索",
    searchCityPlaceholder = "输入城市名称...",
    searchingCities = "正在搜索城市...",
    noCitiesFound = "未找到匹配的城市",
    close = "关闭",
    cancel = "取消",
    removeSaved = "删除",
    selected = "已选择",

    feelsLike = { temp -> "体感 $temp°" },
    high = { temp -> "最高: $temp°" },
    low = { temp -> "最低: $temp°" },
    updated = { time -> "更新于: $time" },
    justNow = "刚刚更新",
    minutesAgo = { mins -> "${mins}分钟前" },
    hoursAgo = { hours -> "${hours}小时前" },
    daysAgo = { days -> "${days}天前" },
    cachedDataBadge = { relative -> "缓存: $relative" },
    weatherDataSource = "气象数据来源: Open-Meteo & 日本气象厅",
    lastUpdatedRelative = { time, relative -> "更新: $time ($relative)" },
    cachedDataRelative = { time, relative -> "缓存: $time ($relative)" },
    pullToRefreshHint = "点击刷新天气数据",
    hourlyForecast = "逐小时预报",
    tapForDetails = "点击查看详情",
    now = "现在",
    sevenDayForecast = "7天天气预报",
    today = "今天",
    tomorrow = "明天",

    wind = "风况",
    uvIndex = "紫外线指数",
    airQuality = "空气质量",
    humidity = "相对湿度",
    sun = "日出日落",
    moonPhase = "月相",
    pressure = "气压",
    visibility = "能见度",
    precipitation = "降水量",
    dailyPrecipitationSum = "本日总降水量",
    todayTotalPrecip = "24小时累计",
    feelsLikeCard = "体感温度",

    windGusts = { gusts -> String.format(java.util.Locale.US, "阵风: %.1f m/s", gusts) },
    uvDailyMax = { max -> "今日最高紫外线: $max" },
    uvAdvice = "建议涂抹防晒霜",
    uvLevelLow = "较弱",
    uvLevelModerate = "中等",
    uvLevelHigh = "较强",
    uvLevelVeryHigh = "很强",
    uvLevelExtreme = "极强",

    aqiLevelGood = "优",
    aqiLevelModerate = "良",
    aqiLevelSensitive = "轻度污染",
    aqiLevelUnhealthy = "中度污染",
    aqiLevelHazardous = "严重污染",

    humidityDry = "干燥",
    humidityComfortable = "舒适",
    humidityHumid = "潮湿",
    dewPoint = { dp -> "露点温度 $dp°C" },

    sunrise = "日出",
    sunset = "日落",
    daylightDuration = { duration -> "日照时长 $duration" },

    pressureLow = "低压",
    pressureNormal = "正常",
    pressureHigh = "高压",

    visibilityClear = "极佳",
    visibilityGood = "良好",
    visibilityMisty = "薄雾",
    visibilityFoggy = "有雾",
    visibilityExcellent = "视野开阔",
    visibilityModerate = "能见度良好",
    visibilityPoor = "能见度较差",

    maxPrecipChance = { prob -> "最大降水概率 $prob%" },
    noPrecipitation = "无降水",
    rainPrecip = "雨",
    snowPrecip = "雪",

    tempDiff = { diff -> if (diff >= 0) "较气温高 +$diff°" else "较气温低 $diff°" },
    tempSame = "与气温一致",
    feelsHot = "炎热",
    feelsWarm = "温暖",
    feelsComfortable = "舒适",
    feelsCool = "凉爽",
    feelsCold = "寒冷",
    feelsChilly = "稍有凉意",

    windDetailsTitle = "风况详情",
    windSpeedAndDirection = "风速与风向",
    windDirectionLabel = "风向",
    windSpeedLabel = "平均风速",
    windGustsLabel = "最大阵风",
    windGustsMultiplier = { mult -> "相当于平均风速的 %.1f 倍".format(mult) },
    hourlyWindTitle = "24小时风况预报",
    dailyWindTitle = "7天风力趋势",
    beaufortScaleTitle = "蒲福风级",
    beaufortScaleLevel = { lvl -> "$lvl 级风" },
    lifeInsightsTitle = "生活指数与出行建议",
    laundryTitle = "晾晒指数",
    umbrellaTitle = "雨伞指数",
    cyclingTitle = "骑行指数",
    outdoorTitle = "户外与开窗",
    peakWindNotice = { time, spd -> "$time 前后预计出现最大阵风 %.1f m/s".format(spd) },
    dominantWind = "主导风向",
    maxWind = "最大风速",
    maxGusts = "最大阵风",

    todayWeatherTitle = "今日天气详情",
    todayOverview = "今日概况与天气走势",
    interactive24hChartTitle = "时间轴",
    interactive24hChartSubtitle = "滑动图表查看逐小时详情",
    touchScrubberGuide = "点击或拖动时间轴查看小时数值",
    precipitationAndProbability = "降水与降水概率",
    daypartsTitle = "时段分析",
    morningTitle = "上午 (6:00 - 12:00)",
    afternoonTitle = "下午 (12:00 - 18:00)",
    eveningTitle = "傍晚 (18:00 - 24:00)",
    overnightTitle = "深夜 (0:00 - 6:00)",
    lifestyleAdvisorTitle = "生活指数建议",
    clothingTitle = "穿衣指数",
    clothingTip = { temp ->
        when {
            temp >= 26 -> "短袖、轻薄衣物，注意透气排汗"
            temp >= 20 -> "长袖衬衫、T恤搭配薄开衫"
            temp >= 15 -> "建议穿针织衫、薄夹克或风衣"
            temp >= 10 -> "建议穿大衣、夹克并适度添衣"
            else -> "羽绒服、厚棉衣，做好防寒保暖"
        }
    },
    umbrellaAdviceTitle = "雨伞指数",
    umbrellaTip = { prob, mm ->
        when {
            prob >= 60 || mm >= 2.0 -> "降雨明显，外出请务必携带雨具"
            prob >= 30 || mm > 0.0 -> "有降雨可能，随身携带折叠伞备用"
            else -> "天气晴好，无需带伞"
        }
    },
    laundryAdviceTitle = "晾晒指数",
    laundryTip = { humidity, rainProb ->
        when {
            rainProb >= 40 -> "有降雨风险，建议在室内晾晒"
            humidity <= 50 -> "干燥通风，非常适宜晾晒大件衣物"
            humidity <= 70 -> "适宜室外晾晒，午后注意天气变化"
            else -> "空气湿度较高，建议使用干衣机或室内除湿"
        }
    },
    uvAdviceTitle = "紫外线防护",
    uvTip = { uv ->
        when {
            uv >= 8 -> "紫外线极强！外出请涂防晒霜、戴遮阳帽"
            uv >= 6 -> "紫外线较强，中午前后请尽量在阴凉处活动"
            uv >= 3 -> "紫外线中等，长时间户外活动请涂抹防晒"
            else -> "紫外线较弱，无需特殊防护"
        }
    },
    ventilationAdviceTitle = "开窗通风与舒适度",
    ventilationTip = { humidity, aqi ->
        when {
            aqi > 100 -> "空气质量较差，建议减少开窗时间并开启净化器"
            humidity in 40..60 -> "空气清新舒适，非常适宜开窗通风"
            humidity > 70 -> "室外潮湿闷热，通风后建议开启除湿或空调"
            else -> "室内空气偏干燥，可适当使用加湿器"
        }
    },
    detailedMetricsTitle = "详细气象指标",
    dewPointLabel = "露点",
    sunScheduleTitle = "日出日落时刻",
    sunRemaining = { remain -> "距离日落还有 $remain" },
    daylightLabel = "日照时长",

    settingsTitle = "设置",
    settingsSubtitle = "个性化偏好与系统配置",
    tempUnitTitle = "温度单位",
    tempUnitSubtitle = { symbol, isC -> "当前: $symbol (${if (isC) "摄氏度" else "华氏度"})" },
    windSpeedUnitTitle = "风速单位",
    windSpeedUnitSubtitle = { unit -> "当前: $unit" },
    windSpeedMatchLanguage = "跟随语言设定",
    refreshTitle = "刷新天气数据",
    refreshSubtitle = { isRef -> if (isRef) "正在获取最新数据..." else "立即同步最新实况与预报" },
    resetLocationTitle = "返回当前位置",
    resetLocationSubtitle = "使用 GPS 定位或默认城市",
    languageTitle = "语言 / Language",
    languageSubtitle = "切换应用显示语言",
    changeLanguageTitle = "更改语言",
    currentLanguageSection = "当前语言",
    availableLanguagesSection = "可设置的语言",
    weatherThemeTitle = "天气自适应主题",
    weatherThemeSubtitle = { enabled -> if (enabled) "应用界面主题颜色将随实时天气动态变化" else "使用系统默认配色" },
    themePresetTitle = "主题配色预设",
    themePresetSubtitle = { name, isAdaptive -> if (isAdaptive) "天气自适应 ($name)" else "固定颜色: $name" },
    themePresetDialogTitle = "选择主题配色",
    themePresetDialogSubtitle = "选择固定主题配色，或开启天气自适应颜色",
    appearanceTitle = "外观与主题",
    appearanceSubtitle = "主题颜色与视觉样式",
    generalSettingsTitle = "通用设置",
    generalSettingsSubtitle = "语言与单位偏好（温度、风速）",
    dataSourcesTitle = "数据源",
    dataSourcesSubtitle = "气象预测提供方与多数据源支持",
    dataSourcesSectionTitle = "气象数据提供方",
    dataAndSyncTitle = "数据与同步",
    aboutTitle = "应用信息",
    syncNowTitle = "同步天气数据",
    syncNowSubtitle = "获取最新观测与预报数据",
    clearCacheConfirmMessage = "本地缓存的天气与定位数据将被清除，下次刷新时将从网络重新获取。",
    dataSourcesOpenMeteoDesc = "日本气象厅 (JMA) & Open-Meteo\n日本国内天气直接获取自日本气象厅官方接口（全国 AMeDAS 观测站与区域预报）。海外地点通过 Open-Meteo 全球高精度气象 API 提供。",
    dataSourcesFutureNotice = "国内数据自动对接日本气象厅官方接口，海外地点由 Open-Meteo 提供无缝高精度全球支持。",
    sourceActiveBadge = "使用中",
    sourceComingSoonBadge = "敬请期待",
    sourceJmaTitle = "日本气象厅 (JMA)",
    sourceJmaDesc = "日本国内超高分辨率降水雷达与 MSM 中尺度数值天气预报模型。",
    sourceEcmwfTitle = "欧洲中期天气预报中心 (ECMWF)",
    sourceEcmwfDesc = "全球领先的中期数值天气预报模型。",
    sourceNoaaTitle = "美国国家海洋和大气管理局 (NOAA GFS)",
    sourceNoaaDesc = "由美国国家气象局运营的全球天气预报系统。",
    appVersionTitle = "版本信息",
    appVersionValue = "1.0 (Expressive Edition)",
    debugSettingsTitle = "调试与模拟",
    debugSettingsSubtitle = "天气氛围动效预览与缓存管理工具",
    debugSimulationTitle = "天气氛围模拟",
    debugSimulationSubtitle = "测试背景动效、云层、降雨、雷暴、降雪及雾景",
    backgroundPreviewTitle = "天气氛围模拟",
    backgroundPreviewSubtitle = "测试背景动效、云层、降雨、雷暴、降雪及雾景",
    debugResetPreview = "重置为真实天气",
    clearCacheTitle = "清除应用缓存",
    clearCacheSubtitle = "清除本地缓存的天气数据与数据库",
    clearCacheSuccess = "缓存已成功清除",
    forceRefreshTitle = "强制重新同步",
    forceRefreshSubtitle = "直接从远程服务器获取最新实况",
    systemDiagnosticsTitle = "系统诊断",
    tabAll = "全部",
    tabAppearance = "外观",
    tabGeneral = "通用",
    tabSources = "数据源",
    tabDebug = "调试",

    loadingWeather = "正在获取天气数据...",
    loadingLocation = "正在定位当前位置...",
    errorOccurred = "获取天气信息失败",
    retry = "重试"
)

val TraditionalChineseStrings = AppStrings(
    appName = "Expressive Aether",
    selectLocation = "選擇地點",
    currentLocation = "目前位置",
    currentLocationWithCity = { city -> "目前位置 ($city)" },
    savedLocations = "已儲存的地點",
    savedCities = "已儲存的城市",
    addLocation = "新增地點",
    currentlyViewing = "目前查看",
    noSavedLocations = "暫無已儲存的地點",
    recentSearches = "最近搜尋",
    searchCityPlaceholder = "輸入城市名稱...",
    searchingCities = "正在搜尋城市...",
    noCitiesFound = "未找到相符的城市",
    close = "關閉",
    cancel = "取消",
    removeSaved = "刪除",
    selected = "已選擇",

    feelsLike = { temp -> "體感 $temp°" },
    high = { temp -> "最高: $temp°" },
    low = { temp -> "最低: $temp°" },
    updated = { time -> "更新於: $time" },
    justNow = "剛剛更新",
    minutesAgo = { mins -> "${mins}分鐘前" },
    hoursAgo = { hours -> "${hours}小時前" },
    daysAgo = { days -> "${days}天前" },
    cachedDataBadge = { relative -> "快取: $relative" },
    weatherDataSource = "氣象資料來源: Open-Meteo & 日本氣象廳",
    lastUpdatedRelative = { time, relative -> "更新: $time ($relative)" },
    cachedDataRelative = { time, relative -> "快取: $time ($relative)" },
    pullToRefreshHint = "輕觸更新天氣資訊",
    hourlyForecast = "逐小時預報",
    tapForDetails = "輕觸查看詳情",
    now = "現在",
    sevenDayForecast = "7天天氣預報",
    today = "今天",
    tomorrow = "明天",

    wind = "風況",
    uvIndex = "紫外線指數",
    airQuality = "空氣品質",
    humidity = "相對濕度",
    sun = "日出日落",
    moonPhase = "月相",
    pressure = "氣壓",
    visibility = "能見度",
    precipitation = "降水量",
    dailyPrecipitationSum = "本日總降水量",
    todayTotalPrecip = "24小時累計",
    feelsLikeCard = "體感溫度",

    windGusts = { gusts -> String.format(java.util.Locale.US, "陣風: %.1f m/s", gusts) },
    uvDailyMax = { max -> "今日最高紫外線: $max" },
    uvAdvice = "建議塗抹防曬乳",
    uvLevelLow = "微弱",
    uvLevelModerate = "中等",
    uvLevelHigh = "偏強",
    uvLevelVeryHigh = "強烈",
    uvLevelExtreme = "極強",

    aqiLevelGood = "優",
    aqiLevelModerate = "普通",
    aqiLevelSensitive = "對敏感族群不良",
    aqiLevelUnhealthy = "不良",
    aqiLevelHazardous = "非常不良",

    humidityDry = "乾燥",
    humidityComfortable = "舒適",
    humidityHumid = "潮濕",
    dewPoint = { dp -> "露點溫度 $dp°C" },

    sunrise = "日出",
    sunset = "日落",
    daylightDuration = { duration -> "日照時長 $duration" },

    pressureLow = "低壓",
    pressureNormal = "正常",
    pressureHigh = "高壓",

    visibilityClear = "極佳",
    visibilityGood = "良好",
    visibilityMisty = "薄霧",
    visibilityFoggy = "有霧",
    visibilityExcellent = "視野開闊",
    visibilityModerate = "能見度尚可",
    visibilityPoor = "能見度較差",

    maxPrecipChance = { prob -> "最高降雨機率 $prob%" },
    noPrecipitation = "無降水",
    rainPrecip = "雨",
    snowPrecip = "雪",

    tempDiff = { diff -> if (diff >= 0) "較氣溫高 +$diff°" else "較氣溫低 $diff°" },
    tempSame = "與氣溫相同",
    feelsHot = "炎熱",
    feelsWarm = "溫暖",
    feelsComfortable = "舒適",
    feelsCool = "涼爽",
    feelsCold = "寒冷",
    feelsChilly = "稍有涼意",

    windDetailsTitle = "風況詳情",
    windSpeedAndDirection = "風速與風向",
    windDirectionLabel = "風向",
    windSpeedLabel = "平均風速",
    windGustsLabel = "最大陣風",
    windGustsMultiplier = { mult -> "相當於平均風速的 %.1f 倍".format(mult) },
    hourlyWindTitle = "24小時風況預報",
    dailyWindTitle = "7天風力趨勢",
    beaufortScaleTitle = "蒲福風級",
    beaufortScaleLevel = { lvl -> "$lvl 級風" },
    lifeInsightsTitle = "生活指數與外出建議",
    laundryTitle = "曬衣指數",
    umbrellaTitle = "雨傘指數",
    cyclingTitle = "騎乘指數",
    outdoorTitle = "戶外與開窗",
    peakWindNotice = { time, spd -> "$time 前後預估出現最大陣風 %.1f m/s".format(spd) },
    dominantWind = "主導風向",
    maxWind = "最大風速",
    maxGusts = "最大陣風",

    todayWeatherTitle = "今日天氣詳情",
    todayOverview = "今日概況與天氣走勢",
    interactive24hChartTitle = "時間軸",
    interactive24hChartSubtitle = "滑動圖表探索每小時詳情",
    touchScrubberGuide = "輕觸或拖動時間軸查看小時數值",
    precipitationAndProbability = "降水與降水機率",
    daypartsTitle = "時段分析",
    morningTitle = "上午 (6:00 - 12:00)",
    afternoonTitle = "下午 (12:00 - 18:00)",
    eveningTitle = "傍晚 (18:00 - 24:00)",
    overnightTitle = "深夜 (0:00 - 6:00)",
    lifestyleAdvisorTitle = "生活指數建議",
    clothingTitle = "穿衣指數",
    clothingTip = { temp ->
        when {
            temp >= 26 -> "短袖、透氣清涼衣物"
            temp >= 20 -> "長袖襯衫、薄長袖配薄外套"
            temp >= 15 -> "建議穿著毛衣、薄夾克或風衣"
            temp >= 10 -> "建議搭配大衣、外套並適度保暖"
            else -> "羽絨外套、厚大衣，做好禦寒保暖"
        }
    },
    umbrellaAdviceTitle = "雨傘指數",
    umbrellaTip = { prob, mm ->
        when {
            prob >= 60 || mm >= 2.0 -> "降雨明顯，外出請務必攜帶雨具"
            prob >= 30 || mm > 0.0 -> "有降雨可能，建議攜帶折疊傘備用"
            else -> "天氣晴朗，無需攜帶雨具"
        }
    },
    laundryAdviceTitle = "曬衣指數",
    laundryTip = { humidity, rainProb ->
        when {
            rainProb >= 40 -> "有降雨風險，建議在室內晾乾"
            humidity <= 50 -> "乾燥通風，非常適合曬乾大件衣物"
            humidity <= 70 -> "適合戶外晾曬，午後留意天氣變化"
            else -> "空氣濕度較高，建議使用乾衣機或室內除濕"
        }
    },
    uvAdviceTitle = "紫外線防護",
    uvTip = { uv ->
        when {
            uv >= 8 -> "紫外線極強！外出請塗抹防曬乳、配戴墨鏡與遮陽帽"
            uv >= 6 -> "紫外線偏強，中午前後盡量在陰涼處活動"
            uv >= 3 -> "紫外線中等，長時間戶外活動請做好防曬"
            else -> "紫外線較弱，無需特別防護"
        }
    },
    ventilationAdviceTitle = "開窗通風與舒適度",
    ventilationTip = { humidity, aqi ->
        when {
            aqi > 100 -> "空氣品質不佳，建議減少開窗並開啟空氣清淨機"
            humidity in 40..60 -> "空氣清新舒適，非常適合開窗通風"
            humidity > 70 -> "室外潮濕悶熱，通風後建議開啟除濕或空調"
            else -> "室內空氣偏乾燥，可適度使用加濕器"
        }
    },
    detailedMetricsTitle = "詳細氣象指標",
    dewPointLabel = "露點",
    sunScheduleTitle = "日出日落時刻",
    sunRemaining = { remain -> "距離日落還有 $remain" },
    daylightLabel = "日照時長",

    settingsTitle = "設定",
    settingsSubtitle = "個人化偏好與系統設定",
    tempUnitTitle = "溫度單位",
    tempUnitSubtitle = { symbol, isC -> "目前: $symbol (${if (isC) "攝氏度" else "華氏度"})" },
    windSpeedUnitTitle = "風速單位",
    windSpeedUnitSubtitle = { unit -> "目前: $unit" },
    windSpeedMatchLanguage = "跟隨語言設定",
    refreshTitle = "更新天氣資訊",
    refreshSubtitle = { isRef -> if (isRef) "正在取得最新資訊..." else "立即同步最新實況與預報" },
    resetLocationTitle = "回到目前位置",
    resetLocationSubtitle = "使用 GPS 定位或預設城市",
    languageTitle = "語言 / Language",
    languageSubtitle = "切換應用程式顯示語言",
    changeLanguageTitle = "變更語言",
    currentLanguageSection = "目前語言",
    availableLanguagesSection = "可設定的語言",
    weatherThemeTitle = "天氣自適應主題",
    weatherThemeSubtitle = { enabled -> if (enabled) "應用程式主題顏色將隨即時天氣動態變換" else "使用系統預設配色" },
    themePresetTitle = "主題配色預設",
    themePresetSubtitle = { name, isAdaptive -> if (isAdaptive) "天氣自適應 ($name)" else "固定配色: $name" },
    themePresetDialogTitle = "選擇主題配色",
    themePresetDialogSubtitle = "選擇固定主題配色，或開啟天氣自適應色彩",
    appearanceTitle = "外觀與主題",
    appearanceSubtitle = "主題顏色與視覺風格",
    generalSettingsTitle = "一般設定",
    generalSettingsSubtitle = "語言與單位設定（溫度、風速）",
    dataSourcesTitle = "資料來源",
    dataSourcesSubtitle = "氣象預報提供商與多資料來源支援",
    dataSourcesSectionTitle = "氣象資料提供商",
    dataAndSyncTitle = "資料與同步",
    aboutTitle = "應用資訊",
    syncNowTitle = "同步天氣資訊",
    syncNowSubtitle = "取得最新觀測與預報資料",
    clearCacheConfirmMessage = "本地快取的天氣與定位資料將被清除，下次更新時將從網路重新擷取。",
    dataSourcesOpenMeteoDesc = "日本氣象廳 (JMA) & Open-Meteo\n日本境內天氣直接擷取自日本氣象廳官方介面（全國 AMeDAS 觀測站與區域預報）。海外地點透過 Open-Meteo 全球高精度氣象 API 提供。",
    dataSourcesFutureNotice = "國內資料自動對接日本氣象廳官方介面，海外地點由 Open-Meteo 提供無縫高精度全球支援。",
    sourceActiveBadge = "使用中",
    sourceComingSoonBadge = "敬請期待",
    sourceJmaTitle = "日本氣象廳 (JMA)",
    sourceJmaDesc = "日本國內超高解析度降雨雷達與 MSM 中尺度數值天氣預報模型。",
    sourceEcmwfTitle = "歐洲中期天氣預報中心 (ECMWF)",
    sourceEcmwfDesc = "全球領先的中期數值天氣預報模型。",
    sourceNoaaTitle = "美國國家海洋暨大氣總署 (NOAA GFS)",
    sourceNoaaDesc = "由美國國家氣象局營運的全球天氣預報系統。",
    appVersionTitle = "版本資訊",
    appVersionValue = "1.0 (Expressive Edition)",
    debugSettingsTitle = "偵錯與模擬",
    debugSettingsSubtitle = "天氣氛圍動態預覽與快取管理工具",
    debugSimulationTitle = "天氣氛圍模擬",
    debugSimulationSubtitle = "測試背景動態、雲層、降雨、雷雨、降雪及霧景",
    backgroundPreviewTitle = "天氣氛圍模擬",
    backgroundPreviewSubtitle = "測試背景動態、雲層、降雨、雷雨、降雪及霧景",
    debugResetPreview = "重設為真實天氣",
    clearCacheTitle = "清除應用程式快取",
    clearCacheSubtitle = "清除本地快取的天氣資料與資料庫",
    clearCacheSuccess = "快取已成功清除",
    forceRefreshTitle = "強制重新同步",
    forceRefreshSubtitle = "直接從遠端伺服器取得最新實況",
    systemDiagnosticsTitle = "系統診斷",
    tabAll = "全部",
    tabAppearance = "外觀",
    tabGeneral = "一般",
    tabSources = "資料來源",
    tabDebug = "偵錯",

    loadingWeather = "正在取得天氣資料...",
    loadingLocation = "正在定位目前位置...",
    errorOccurred = "取得天氣資訊失敗",
    retry = "重試"
)

val KoreanStrings = AppStrings(
    appName = "Expressive Aether",
    selectLocation = "지역 선택",
    currentLocation = "현재 위치",
    currentLocationWithCity = { city -> "현재 위치 ($city)" },
    savedLocations = "저장된 지역",
    savedCities = "저장된 도시",
    addLocation = "지역 추가",
    currentlyViewing = "현재 보는 중",
    noSavedLocations = "저장된 지역이 없습니다",
    recentSearches = "최근 검색",
    searchCityPlaceholder = "도시 이름 입력...",
    searchingCities = "도시 검색 중...",
    noCitiesFound = "검색 결과가 없습니다",
    close = "닫기",
    cancel = "취소",
    removeSaved = "삭제",
    selected = "선택됨",

    feelsLike = { temp -> "체감 $temp°" },
    high = { temp -> "최고 $temp°" },
    low = { temp -> "최저 $temp°" },
    updated = { time -> "업데이트: $time" },
    justNow = "방금 전",
    minutesAgo = { mins -> "${mins}분 전" },
    hoursAgo = { hours -> "${hours}시간 전" },
    daysAgo = { days -> "${days}일 전" },
    cachedDataBadge = { relative -> "캐시: $relative" },
    weatherDataSource = "기상 데이터 제공: Open-Meteo",
    lastUpdatedRelative = { time, relative -> "업데이트: $time ($relative)" },
    cachedDataRelative = { time, relative -> "캐시: $time ($relative)" },
    pullToRefreshHint = "탭하여 새로고침",
    hourlyForecast = "시간별 날씨",
    tapForDetails = "탭하여 자세히 보기",
    now = "현재",
    sevenDayForecast = "7일 주간 예보",
    today = "오늘",
    tomorrow = "내일",

    wind = "바람",
    uvIndex = "자외선 (UV)",
    airQuality = "대기질",
    humidity = "습도",
    sun = "일출·일몰",
    moonPhase = "달의 위상",
    pressure = "기압",
    visibility = "가시거리",
    precipitation = "강수량",
    dailyPrecipitationSum = "일 강수량",
    todayTotalPrecip = "24시간 합계",
    feelsLikeCard = "체감 온도",

    windGusts = { gusts -> String.format(java.util.Locale.US, "돌풍: %.1f m/s", gusts) },
    uvDailyMax = { max -> "오늘 최고 UV $max" },
    uvAdvice = "자외선 차단제 권장",
    uvLevelLow = "낮음",
    uvLevelModerate = "보통",
    uvLevelHigh = "높음",
    uvLevelVeryHigh = "매우 높음",
    uvLevelExtreme = "위험",

    aqiLevelGood = "좋음",
    aqiLevelModerate = "보통",
    aqiLevelSensitive = "민감군 주의",
    aqiLevelUnhealthy = "나쁨",
    aqiLevelHazardous = "매우 나쁨",

    humidityDry = "건조",
    humidityComfortable = "쾌적",
    humidityHumid = "습함",
    dewPoint = { dp -> "이슬점 $dp°C" },

    sunrise = "일출",
    sunset = "일몰",
    daylightDuration = { duration -> "낮 길이 $duration" },

    pressureLow = "저기압",
    pressureNormal = "표준 기압",
    pressureHigh = "고기압",

    visibilityClear = "매우 맑음",
    visibilityGood = "보통",
    visibilityMisty = "박무",
    visibilityFoggy = "안개",
    visibilityExcellent = "시야 매우 좋음",
    visibilityModerate = "시야 양호",
    visibilityPoor = "시야 불량",

    maxPrecipChance = { prob -> "최대 확률 $prob%" },
    noPrecipitation = "현재 강수 없음",
    rainPrecip = "비",
    snowPrecip = "눈",

    tempDiff = { diff -> if (diff >= 0) "기온 대비 +$diff°" else "기온 대비 $diff°" },
    tempSame = "실제 기온과 동일",
    feelsHot = "더움",
    feelsWarm = "따뜻함",
    feelsComfortable = "쾌적함",
    feelsCool = "선선함",
    feelsCold = "추움",
    feelsChilly = "쌀쌀함",

    windDetailsTitle = "바람 상세",
    windSpeedAndDirection = "풍속 및 풍향",
    windDirectionLabel = "풍향",
    windSpeedLabel = "평균 풍속",
    windGustsLabel = "최대 순간풍속 (돌풍)",
    windGustsMultiplier = { mult -> "평균의 %.1f배".format(mult) },
    hourlyWindTitle = "24시간 바람 예보",
    dailyWindTitle = "7일 주간 바람 예보",
    beaufortScaleTitle = "보퍼트 풍력 계급",
    beaufortScaleLevel = { lvl -> "풍력 $lvl" },
    lifeInsightsTitle = "생활·활동 영향",
    laundryTitle = "빨래",
    umbrellaTitle = "우산 사용",
    cyclingTitle = "자전거·이륜차",
    outdoorTitle = "환기·야외활동",
    peakWindNotice = { time, spd -> "$time 무렵 최대 돌풍 %.1f m/s 예상".format(spd) },
    dominantWind = "주풍향",
    maxWind = "최대 풍속",
    maxGusts = "최대 돌풍",

    todayWeatherTitle = "오늘의 상세 날씨",
    todayOverview = "오늘의 하늘과 기상 변화",
    interactive24hChartTitle = "타임라인",
    interactive24hChartSubtitle = "그래프를 문질러 상세 수치를 확인하세요",
    touchScrubberGuide = "탭하거나 드래그하여 시간대별 상세 수치를 확인하세요",
    precipitationAndProbability = "강수확률·강수량",
    daypartsTitle = "시간대별 분석",
    morningTitle = "아침 (6:00 - 12:00)",
    afternoonTitle = "오후 (12:00 - 18:00)",
    eveningTitle = "저녁~밤 (18:00 - 24:00)",
    overnightTitle = "심야~새벽 (0:00 - 6:00)",
    lifestyleAdvisorTitle = "생활 지수",
    clothingTitle = "옷차림 지수",
    clothingTip = { temp ->
        when {
            temp >= 26 -> "반팔이 시원합니다. 통풍이 잘되는 가벼운 옷을 권장합니다"
            temp >= 20 -> "긴팔 셔츠나 얇은 상의가 적당합니다. 가벼운 겉옷을 챙기면 좋아요"
            temp >= 15 -> "니트, 가디건 또는 얇은 재킷을 추천합니다"
            temp >= 10 -> "재킷이나 트렌치코트 등 겉옷이 필요합니다"
            else -> "겨울 코트와 목도리 등으로 따뜻하게 보온하세요"
        }
    },
    umbrellaAdviceTitle = "우산 지수",
    umbrellaTip = { prob, mm ->
        when {
            prob >= 60 || mm >= 2.0 -> "튼튼한 장우산이나 우비를 꼭 챙겨 외출하세요"
            prob >= 30 || mm > 0.0 -> "접이식 우산을 가방에 챙겨두면 안심됩니다"
            else -> "우산이 필요 없는 날씨입니다. 가볍게 외출하세요"
        }
    },
    laundryAdviceTitle = "빨래 지수",
    laundryTip = { humidity, rainProb ->
        when {
            rainProb >= 40 -> "비 소식이 있어 실내 건조를 강력히 권장합니다"
            humidity <= 50 -> "쾌속 건조! 두꺼운 빨래도 잘 마르는 최고의 빨래 날씨입니다"
            humidity <= 70 -> "야외 건조가 가능합니다. 오후의 갑작스러운 날씨 변화에 유의하세요"
            else -> "습도가 높습니다. 실내 건조나 건조기 사용을 권장합니다"
        }
    },
    uvAdviceTitle = "자외선 지수",
    uvTip = { uv ->
        when {
            uv >= 8 -> "자외선이 매우 강합니다. 양산, 선글라스, 자외선 차단제가 필수입니다"
            uv >= 6 -> "자외선이 강한 편입니다. 그늘을 이용하고 자외선 차단에 신경 쓰세요"
            uv >= 3 -> "보통 수준의 햇볕입니다. 장시간 외출 시 자외선 차단을 권장합니다"
            else -> "자외선이 약합니다. 별도의 차단이 필요하지 않습니다"
        }
    },
    ventilationAdviceTitle = "환기·쾌적 지수",
    ventilationTip = { humidity, aqi ->
        when {
            aqi > 100 -> "대기질에 유의하세요. 환기는 짧게 하는 것을 권장합니다"
            humidity in 40..60 -> "쾌적한 공기입니다. 창문을 열어 환기하기 좋은 타이밍입니다"
            humidity > 70 -> "바깥 습도가 높습니다. 환기 후 제습이나 에어컨 사용이 효과적입니다"
            else -> "공기가 다소 건조합니다. 실내 가습기 활용을 고려해 보세요"
        }
    },
    detailedMetricsTitle = "상세 정보",
    dewPointLabel = "이슬점 온도",
    sunScheduleTitle = "일출·일몰",
    sunRemaining = { remain -> "일몰까지 $remain 남음" },
    daylightLabel = "낮의 길이",

    settingsTitle = "설정",
    settingsSubtitle = "환경 설정 및 시스템 구성",
    tempUnitTitle = "온도 단위",
    tempUnitSubtitle = { symbol, isC -> "현재: $symbol (${if (isC) "섭씨" else "화씨"})" },
    windSpeedUnitTitle = "풍속 단위",
    windSpeedUnitSubtitle = { unit -> "현재: $unit" },
    windSpeedMatchLanguage = "언어에 맞춤",
    refreshTitle = "날씨 데이터 새로고침",
    refreshSubtitle = { isRef -> if (isRef) "최신 데이터를 불러오는 중..." else "현재 관측 정보와 예보 동기화" },
    resetLocationTitle = "현재 위치로 돌아가기",
    resetLocationSubtitle = "GPS 현재 위치 또는 기본 도시로 설정",
    languageTitle = "언어 설정",
    languageSubtitle = "앱 표시 언어 전환",
    changeLanguageTitle = "언어 변경",
    currentLanguageSection = "현재 언어",
    availableLanguagesSection = "설정 가능한 언어",
    weatherThemeTitle = "날씨 연동 테마 색상",
    weatherThemeSubtitle = { enabled -> if (enabled) "현재 날씨에 맞춰 앱 전체 색상을 자동 조절 중" else "기본 테마 색상 사용 중" },
    themePresetTitle = "테마 색상 프리셋",
    themePresetSubtitle = { name, isAdaptive -> if (isAdaptive) "날씨에 따라 자동 변화 중 ($name)" else "$name 색상으로 고정됨" },
    themePresetDialogTitle = "테마 색상 선택",
    themePresetDialogSubtitle = "원하는 색상으로 고정하거나 날씨 연동 색상을 설정할 수 있습니다",
    appearanceTitle = "화면 설정",
    appearanceSubtitle = "테마 색상 설정",
    generalSettingsTitle = "일반 설정",
    generalSettingsSubtitle = "언어 및 단위 설정 (온도·풍속)",
    dataSourcesTitle = "데이터 출처",
    dataSourcesSubtitle = "기상 데이터 제공처 확인 및 소스 전환",
    dataSourcesSectionTitle = "기상 데이터 제공처",
    dataAndSyncTitle = "날씨 데이터 및 동기화",
    aboutTitle = "앱 정보",
    syncNowTitle = "지금 날씨 데이터 동기화",
    syncNowSubtitle = "최신 관측값과 예보 데이터를 즉시 가져옵니다",
    clearCacheConfirmMessage = "저장된 오프라인 날씨 데이터를 삭제합니다. 다음 새로고침 시 최신 데이터를 다시 가져옵니다.",
    dataSourcesOpenMeteoDesc = "일본 기상청 (JMA) & Open-Meteo\n일본 지역 기상 정보는 일본 기상청 공식 데이터를 직접 가져오며, 한국을 포함한 전 세계 지역은 글로벌 Open-Meteo API를 사용합니다.",
    dataSourcesFutureNotice = "일본 지역은 JMA 공식 엔드포인트에서, 한국 및 전 세계 지역은 Open-Meteo에서 최신 기상 데이터를 자동으로 가져옵니다.",
    sourceActiveBadge = "사용 중",
    sourceComingSoonBadge = "지원 예정",
    sourceJmaTitle = "일본 기상청 (JMA)",
    sourceJmaDesc = "일본 국지 예보, 고해상도 강수 나우캐스트 및 중규모 수치예보모델 (MSM).",
    sourceEcmwfTitle = "ECMWF (유럽중기예보센터)",
    sourceEcmwfDesc = "세계 최고 수준의 글로벌 중기 수치예보모델 (IFS).",
    sourceNoaaTitle = "NOAA GFS (미국 해양대기청)",
    sourceNoaaDesc = "미국 기상청이 운영하는 글로벌 수치예보 시스템.",
    appVersionTitle = "버전",
    appVersionValue = "1.0 (Expressive Edition)",
    debugSettingsTitle = "디버그 설정",
    debugSettingsSubtitle = "날씨 애니메이션 시뮬레이션 및 캐시 관리",
    debugSimulationTitle = "날씨 애니메이션 시뮬레이션",
    debugSimulationSubtitle = "각 날씨의 배경 그라데이션, 구름, 강수, 번개 애니메이션 미리보기",
    backgroundPreviewTitle = "날씨 애니메이션 시뮬레이션",
    backgroundPreviewSubtitle = "각 날씨의 배경 그라데이션, 구름, 강수, 번개 애니메이션 미리보기",
    debugResetPreview = "실제 날씨로 복원",
    clearCacheTitle = "캐시 삭제",
    clearCacheSubtitle = "저장된 오프라인 날씨 데이터와 임시 캐시 삭제",
    clearCacheSuccess = "캐시를 삭제했습니다",
    forceRefreshTitle = "강제 재동기화",
    forceRefreshSubtitle = "API 서버에서 최신 데이터를 직접 다시 가져옵니다",
    systemDiagnosticsTitle = "시스템 진단 정보",
    tabAll = "전체",
    tabAppearance = "화면",
    tabGeneral = "일반",
    tabSources = "출처",
    tabDebug = "디버그",

    loadingWeather = "날씨 데이터를 불러오는 중...",
    loadingLocation = "현재 위치를 확인하는 중...",
    errorOccurred = "오류가 발생했습니다",
    retry = "다시 시도"
)

val SpanishStrings = AppStrings(
    appName = "Expressive Aether",
    selectLocation = "Seleccionar ubicación",
    currentLocation = "Ubicación actual",
    currentLocationWithCity = { city -> "Ubicación actual ($city)" },
    savedLocations = "Ubicaciones guardadas",
    savedCities = "Ciudades guardadas",
    addLocation = "Añadir ubicación",
    currentlyViewing = "Viendo ahora",
    noSavedLocations = "No hay ubicaciones guardadas",
    recentSearches = "Búsquedas recientes",
    searchCityPlaceholder = "Buscar ciudad...",
    searchingCities = "Buscando ciudades...",
    noCitiesFound = "No se encontraron ciudades",
    close = "Cerrar",
    cancel = "Cancelar",
    removeSaved = "Eliminar",
    selected = "Seleccionado",

    feelsLike = { temp -> "Sensación $temp°" },
    high = { temp -> "Máx: $temp°" },
    low = { temp -> "Mín: $temp°" },
    updated = { time -> "Actualizado: $time" },
    justNow = "Ahora mismo",
    minutesAgo = { mins -> "Hace ${mins} min" },
    hoursAgo = { hours -> "Hace ${hours} h" },
    daysAgo = { days -> "Hace ${days} d" },
    cachedDataBadge = { relative -> "Caché: $relative" },
    weatherDataSource = "Datos meteorológicos de Open-Meteo",
    lastUpdatedRelative = { time, relative -> "Actualizado: $time ($relative)" },
    cachedDataRelative = { time, relative -> "Caché: $time ($relative)" },
    pullToRefreshHint = "Toca para actualizar",
    hourlyForecast = "Pronóstico por horas",
    tapForDetails = "Toca para ver detalles",
    now = "Ahora",
    sevenDayForecast = "Pronóstico de 7 días",
    today = "Hoy",
    tomorrow = "Mañana",

    wind = "Viento",
    uvIndex = "Índice UV",
    airQuality = "Calidad del aire",
    humidity = "Humedad",
    sun = "Sol",
    moonPhase = "Fase lunar",
    pressure = "Presión",
    visibility = "Visibilidad",
    precipitation = "Precipitación",
    dailyPrecipitationSum = "Precipitación diaria",
    todayTotalPrecip = "Total 24 h",
    feelsLikeCard = "Sensación térmica",

    windGusts = { gusts -> String.format(java.util.Locale.US, "Ráfagas: %.1f m/s", gusts) },
    uvDailyMax = { max -> "UV máx. hoy: $max" },
    uvAdvice = "Se recomienda protector solar",
    uvLevelLow = "Bajo",
    uvLevelModerate = "Moderado",
    uvLevelHigh = "Alto",
    uvLevelVeryHigh = "Muy alto",
    uvLevelExtreme = "Extremo",

    aqiLevelGood = "Buena",
    aqiLevelModerate = "Moderada",
    aqiLevelSensitive = "Grupos sensibles",
    aqiLevelUnhealthy = "Mala",
    aqiLevelHazardous = "Peligrosa",

    humidityDry = "Seco",
    humidityComfortable = "Agradable",
    humidityHumid = "Húmedo",
    dewPoint = { dp -> "Punto de rocío $dp°C" },

    sunrise = "Amanecer",
    sunset = "Atardecer",
    daylightDuration = { duration -> "Luz solar $duration" },

    pressureLow = "Baja",
    pressureNormal = "Normal",
    pressureHigh = "Alta",

    visibilityClear = "Despejada",
    visibilityGood = "Buena",
    visibilityMisty = "Bruma",
    visibilityFoggy = "Niebla",
    visibilityExcellent = "Visibilidad excelente",
    visibilityModerate = "Visibilidad moderada",
    visibilityPoor = "Visibilidad reducida",

    maxPrecipChance = { prob -> "Prob. máx. $prob%" },
    noPrecipitation = "Sin precipitaciones",
    rainPrecip = "Lluvia",
    snowPrecip = "Nieve",

    tempDiff = { diff -> if (diff >= 0) "+$diff° vs temp." else "$diff° vs temp." },
    tempSame = "Igual que la temperatura",
    feelsHot = "Caluroso",
    feelsWarm = "Cálido",
    feelsComfortable = "Agradable",
    feelsCool = "Fresco",
    feelsCold = "Frío",
    feelsChilly = "Algo fresco",

    windDetailsTitle = "Detalles del viento",
    windSpeedAndDirection = "Velocidad y dirección",
    windDirectionLabel = "Dirección",
    windSpeedLabel = "Viento medio",
    windGustsLabel = "Ráfagas máximas",
    windGustsMultiplier = { mult -> "%.1fx velocidad media".format(mult) },
    hourlyWindTitle = "Viento en las próximas 24 h",
    dailyWindTitle = "Pronóstico de viento (7 días)",
    beaufortScaleTitle = "Escala de Beaufort",
    beaufortScaleLevel = { lvl -> "Fuerza $lvl" },
    lifeInsightsTitle = "Impacto en actividades diarias",
    laundryTitle = "Colada",
    umbrellaTitle = "Paraguas",
    cyclingTitle = "Ciclismo",
    outdoorTitle = "Exterior y ventanas",
    peakWindNotice = { time, spd -> "Ráfagas máximas de %.1f m/s hacia las $time".format(spd) },
    dominantWind = "Viento dominante",
    maxWind = "Viento máx.",
    maxGusts = "Ráfagas máx.",

    todayWeatherTitle = "Detalles del tiempo de hoy",
    todayOverview = "Resumen y evolución de hoy",
    interactive24hChartTitle = "Línea temporal",
    interactive24hChartSubtitle = "Desliza sobre el gráfico para ver detalles",
    touchScrubberGuide = "Toca o arrastra la línea temporal para ver valores por hora",
    precipitationAndProbability = "Precipitación y probabilidad",
    daypartsTitle = "Por franjas horarias",
    morningTitle = "Mañana (6:00 - 12:00)",
    afternoonTitle = "Tarde (12:00 - 18:00)",
    eveningTitle = "Noche (18:00 - 24:00)",
    overnightTitle = "Madrugada (0:00 - 6:00)",
    lifestyleAdvisorTitle = "Índices diarios",
    clothingTitle = "Vestimenta",
    clothingTip = { temp ->
        when {
            temp >= 26 -> "Manga corta recomendada. Usa ropa ligera y transpirable"
            temp >= 20 -> "Camisa de manga larga o prenda ligera. Lleva algo por si refresca"
            temp >= 15 -> "Se recomienda jersey, cárdigan o chaqueta ligera"
            temp >= 10 -> "Necesitarás chaqueta o gabardina para ir cómodo"
            else -> "Abrigo grueso, bufanda y capas cálidas muy recomendables"
        }
    },
    umbrellaAdviceTitle = "Paraguas",
    umbrellaTip = { prob, mm ->
        when {
            prob >= 60 || mm >= 2.0 -> "Lleva un paraguas resistente o impermeable hoy"
            prob >= 30 || mm > 0.0 -> "Conviene llevar un paraguas plegable en el bolso"
            else -> "No hace falta paraguas hoy. Sal ligero"
        }
    },
    laundryAdviceTitle = "Colada",
    laundryTip = { humidity, rainProb ->
        when {
            rainProb >= 40 -> "Se recomienda secar en interior por riesgo de lluvia"
            humidity <= 50 -> "¡Secado rápido! Tiempo ideal incluso para prendas gruesas"
            humidity <= 70 -> "Se puede tender fuera. Atento a cambios por la tarde"
            else -> "Humedad alta. Mejor secar en interior o usar secadora"
        }
    },
    uvAdviceTitle = "Protección UV",
    uvTip = { uv ->
        when {
            uv >= 8 -> "¡Índice UV muy alto! Protector solar, gafas de sol y gorra esenciales"
            uv >= 6 -> "Radiación UV alta. Busca sombra al mediodía y usa protector solar"
            uv >= 3 -> "Radiación moderada. Protege tu piel si pasas tiempo al aire libre"
            else -> "Nivel UV bajo. No se requieren medidas especiales"
        }
    },
    ventilationAdviceTitle = "Ventilación y confort",
    ventilationTip = { humidity, aqi ->
        when {
            aqi > 100 -> "Calidad del aire desfavorable. Ventila solo brevemente"
            humidity in 40..60 -> "¡Aire fresco y agradable! Momento ideal para ventilar"
            humidity > 70 -> "Ambiente exterior húmedo. Usa deshumidificador o aire acondicionado tras ventilar"
            else -> "Aire algo seco. Considera usar un humidificador en interiores"
        }
    },
    detailedMetricsTitle = "Métricas detalladas",
    dewPointLabel = "Punto de rocío",
    sunScheduleTitle = "Horario solar",
    sunRemaining = { remain -> "$remain hasta el atardecer" },
    daylightLabel = "Horas de luz",

    settingsTitle = "Ajustes",
    settingsSubtitle = "Preferencias y configuración del sistema",
    tempUnitTitle = "Unidad de temperatura",
    tempUnitSubtitle = { symbol, isC -> "Actual: $symbol (${if (isC) "Celsius" else "Fahrenheit"})" },
    windSpeedUnitTitle = "Unidad de velocidad del viento",
    windSpeedUnitSubtitle = { unit -> "Actual: $unit" },
    windSpeedMatchLanguage = "Según el idioma",
    refreshTitle = "Actualizar datos meteorológicos",
    refreshSubtitle = { isRef -> if (isRef) "Recibiendo datos recientes..." else "Sincronizar observaciones y pronóstico" },
    resetLocationTitle = "Volver a la ubicación actual",
    resetLocationSubtitle = "Usar ubicación GPS o ciudad predeterminada",
    languageTitle = "Idioma",
    languageSubtitle = "Cambiar idioma de la aplicación",
    changeLanguageTitle = "Cambiar idioma",
    currentLanguageSection = "Idioma actual",
    availableLanguagesSection = "Idiomas disponibles",
    weatherThemeTitle = "Tema adaptable al tiempo",
    weatherThemeSubtitle = { enabled -> if (enabled) "Los colores se ajustan automáticamente al tiempo actual" else "Usando colores predeterminados del sistema" },
    themePresetTitle = "Color y preajuste del tema",
    themePresetSubtitle = { name, isAdaptive -> if (isAdaptive) "Adaptado al tiempo ($name)" else "Fijo en $name" },
    themePresetDialogTitle = "Seleccionar color del tema",
    themePresetDialogSubtitle = "Elige un color fijo o activa el modo adaptable al tiempo",
    appearanceTitle = "Apariencia",
    appearanceSubtitle = "Ajustes de colores del tema",
    generalSettingsTitle = "Ajustes generales",
    generalSettingsSubtitle = "Idioma y unidades (temperatura y viento)",
    dataSourcesTitle = "Fuentes de datos",
    dataSourcesSubtitle = "Proveedores de datos meteorológicos y fuentes futuras",
    dataSourcesSectionTitle = "Proveedor de datos meteorológicos",
    dataAndSyncTitle = "Datos meteorológicos y sincronización",
    aboutTitle = "Información de la app",
    syncNowTitle = "Sincronizar datos ahora",
    syncNowSubtitle = "Obtener las últimas observaciones y pronósticos",
    clearCacheConfirmMessage = "Se eliminarán los datos meteorológicos en caché. Se obtendrán datos nuevos en la próxima actualización.",
    dataSourcesOpenMeteoDesc = "Agencia Meteorológica de Japón (JMA) y Open-Meteo\nLos datos en Japón provienen directamente de la JMA (estaciones AMeDAS y pronósticos oficiales). Las ubicaciones internacionales utilizan la API global de Open-Meteo.",
    dataSourcesFutureNotice = "Los datos de Japón se obtienen automáticamente de la JMA, y el resto del mundo se cubre con Open-Meteo.",
    sourceActiveBadge = "Activo",
    sourceComingSoonBadge = "Próximamente",
    sourceJmaTitle = "Agencia Meteorológica de Japón (JMA)",
    sourceJmaDesc = "Radar regional de alta resolución y modelo numérico de mesoescala (MSM) en Japón.",
    sourceEcmwfTitle = "ECMWF (Centro Europeo de Previsiones)",
    sourceEcmwfDesc = "Modelo numérico global de predicción a medio plazo (IFS) líder en el mundo.",
    sourceNoaaTitle = "NOAA GFS (Sistema Global de Pronóstico)",
    sourceNoaaDesc = "Modelo meteorológico global operado por el Servicio Meteorológico Nacional de EE. UU.",
    appVersionTitle = "Versión",
    appVersionValue = "1.0 (Expressive Edition)",
    debugSettingsTitle = "Ajustes de depuración",
    debugSettingsSubtitle = "Simulación de animaciones climáticas y gestión de caché",
    debugSimulationTitle = "Simulación atmosférica",
    debugSimulationSubtitle = "Probar animaciones de fondo, nubes, lluvia, tormenta, nieve y niebla",
    backgroundPreviewTitle = "Simulación atmosférica",
    backgroundPreviewSubtitle = "Probar animaciones de fondo, nubes, lluvia, tormenta, nieve y niebla",
    debugResetPreview = "Restablecer al tiempo real",
    clearCacheTitle = "Borrar caché",
    clearCacheSubtitle = "Eliminar datos meteorológicos en caché y base de datos local",
    clearCacheSuccess = "Caché borrada correctamente",
    forceRefreshTitle = "Forzar resincronización",
    forceRefreshSubtitle = "Obtener los datos más recientes directamente del servidor",
    systemDiagnosticsTitle = "Diagnóstico del sistema",
    tabAll = "Todo",
    tabAppearance = "Apariencia",
    tabGeneral = "General",
    tabSources = "Fuentes",
    tabDebug = "Depuración",

    loadingWeather = "Obteniendo datos meteorológicos...",
    loadingLocation = "Obteniendo tu ubicación...",
    errorOccurred = "Se produjo un error",
    retry = "Reintentar"
)

val FrenchStrings = AppStrings(
    appName = "Expressive Aether",
    selectLocation = "Choisir un lieu",
    currentLocation = "Position actuelle",
    currentLocationWithCity = { city -> "Position actuelle ($city)" },
    savedLocations = "Lieux enregistrés",
    savedCities = "Villes enregistrées",
    addLocation = "Ajouter un lieu",
    currentlyViewing = "Affiché actuellement",
    noSavedLocations = "Aucun lieu enregistré",
    recentSearches = "Recherches récentes",
    searchCityPlaceholder = "Rechercher une ville...",
    searchingCities = "Recherche de villes...",
    noCitiesFound = "Aucune ville trouvée",
    close = "Fermer",
    cancel = "Annuler",
    removeSaved = "Supprimer",
    selected = "Sélectionné",

    feelsLike = { temp -> "Ressenti $temp°" },
    high = { temp -> "Max : $temp°" },
    low = { temp -> "Min : $temp°" },
    updated = { time -> "Mis à jour : $time" },
    justNow = "À l'instant",
    minutesAgo = { mins -> "Il y a ${mins} min" },
    hoursAgo = { hours -> "Il y a ${hours} h" },
    daysAgo = { days -> "Il y a ${days} j" },
    cachedDataBadge = { relative -> "Cache : $relative" },
    weatherDataSource = "Données météo par Open-Meteo",
    lastUpdatedRelative = { time, relative -> "Mis à jour : $time ($relative)" },
    cachedDataRelative = { time, relative -> "Cache : $time ($relative)" },
    pullToRefreshHint = "Appuyer pour actualiser",
    hourlyForecast = "Prévisions heure par heure",
    tapForDetails = "Appuyer pour les détails",
    now = "Maintenant",
    sevenDayForecast = "Prévisions sur 7 jours",
    today = "Aujourd'hui",
    tomorrow = "Demain",

    wind = "Vent",
    uvIndex = "Indice UV",
    airQuality = "Qualité de l'air",
    humidity = "Humidité",
    sun = "Soleil",
    moonPhase = "Phase lunaire",
    pressure = "Pression",
    visibility = "Visibilité",
    precipitation = "Précipitations",
    dailyPrecipitationSum = "Cumul journalier",
    todayTotalPrecip = "Total 24 h",
    feelsLikeCard = "Ressenti",

    windGusts = { gusts -> String.format(java.util.Locale.US, "Rafales : %.1f m/s", gusts) },
    uvDailyMax = { max -> "UV max. du jour : $max" },
    uvAdvice = "Crème solaire recommandée",
    uvLevelLow = "Faible",
    uvLevelModerate = "Modéré",
    uvLevelHigh = "Élevé",
    uvLevelVeryHigh = "Très élevé",
    uvLevelExtreme = "Extrême",

    aqiLevelGood = "Bonne",
    aqiLevelModerate = "Moyenne",
    aqiLevelSensitive = "Sensible",
    aqiLevelUnhealthy = "Mauvaise",
    aqiLevelHazardous = "Dangereuse",

    humidityDry = "Sec",
    humidityComfortable = "Agréable",
    humidityHumid = "Humide",
    dewPoint = { dp -> "Point de rosée $dp°C" },

    sunrise = "Lever du soleil",
    sunset = "Coucher du soleil",
    daylightDuration = { duration -> "Ensoleillement $duration" },

    pressureLow = "Basse",
    pressureNormal = "Normale",
    pressureHigh = "Élevée",

    visibilityClear = "Dégagée",
    visibilityGood = "Bonne",
    visibilityMisty = "Brumeux",
    visibilityFoggy = "Brouillard",
    visibilityExcellent = "Excellente visibilité",
    visibilityModerate = "Visibilité moyenne",
    visibilityPoor = "Visibilité réduite",

    maxPrecipChance = { prob -> "Risque max. $prob%" },
    noPrecipitation = "Aucune précipitation",
    rainPrecip = "Pluie",
    snowPrecip = "Neige",

    tempDiff = { diff -> if (diff >= 0) "+$diff° vs temp." else "$diff° vs temp." },
    tempSame = "Identique à la température",
    feelsHot = "Chaud",
    feelsWarm = "Doux",
    feelsComfortable = "Agréable",
    feelsCool = "Frais",
    feelsCold = "Froid",
    feelsChilly = "Un peu frais",

    windDetailsTitle = "Détails du vent",
    windSpeedAndDirection = "Vitesse et direction",
    windDirectionLabel = "Direction",
    windSpeedLabel = "Vent moyen",
    windGustsLabel = "Rafales maximales",
    windGustsMultiplier = { mult -> "%.1fx vent moyen".format(mult) },
    hourlyWindTitle = "Vent sur 24 heures",
    dailyWindTitle = "Prévisions de vent (7 jours)",
    beaufortScaleTitle = "Échelle de Beaufort",
    beaufortScaleLevel = { lvl -> "Force $lvl" },
    lifeInsightsTitle = "Conseils quotidiens",
    laundryTitle = "Linge",
    umbrellaTitle = "Parapluie",
    cyclingTitle = "Vélo",
    outdoorTitle = "Extérieur et fenêtres",
    peakWindNotice = { time, spd -> "Rafales max. de %.1f m/s vers $time".format(spd) },
    dominantWind = "Vent dominant",
    maxWind = "Vent max.",
    maxGusts = "Rafales max.",

    todayWeatherTitle = "Détails météo du jour",
    todayOverview = "Conditions et tendances du jour",
    interactive24hChartTitle = "Chronologie",
    interactive24hChartSubtitle = "Faites glisser sur le graphique pour explorer",
    touchScrubberGuide = "Touchez ou glissez pour voir les valeurs heure par heure",
    precipitationAndProbability = "Précipitations et probabilité",
    daypartsTitle = "Par moment de la journée",
    morningTitle = "Matin (6:00 - 12:00)",
    afternoonTitle = "Après-midi (12:00 - 18:00)",
    eveningTitle = "Soirée (18:00 - 24:00)",
    overnightTitle = "Nuit (0:00 - 6:00)",
    lifestyleAdvisorTitle = "Indices de vie",
    clothingTitle = "Tenue conseillée",
    clothingTip = { temp ->
        when {
            temp >= 26 -> "Manches courtes recommandées. Privilégiez des vêtements légers"
            temp >= 20 -> "Chemise ou haut léger idéal. Gardez une petite veste à portée"
            temp >= 15 -> "Pull, gilet ou veste légère recommandé"
            temp >= 10 -> "Une veste ou un imperméable est conseillé"
            else -> "Manteau chaud, écharpe et couches épaisses fortement conseillés"
        }
    },
    umbrellaAdviceTitle = "Parapluie",
    umbrellaTip = { prob, mm ->
        when {
            prob >= 60 || mm >= 2.0 -> "Emportez un parapluie solide ou un imperméable aujourd'hui"
            prob >= 30 || mm > 0.0 -> "Glissez un parapluie pliant dans votre sac par précaution"
            else -> "Pas besoin de parapluie aujourd'hui"
        }
    },
    laundryAdviceTitle = "Séchage du linge",
    laundryTip = { humidity, rainProb ->
        when {
            rainProb >= 40 -> "Séchage en intérieur vivement conseillé en raison du risque de pluie"
            humidity <= 50 -> "Séchage rapide ! Temps idéal même pour le linge épais"
            humidity <= 70 -> "Séchage extérieur possible. Surveillez l'évolution cet après-midi"
            else -> "Air humide. Privilégiez le séchage en intérieur ou le sèche-linge"
        }
    },
    uvAdviceTitle = "Protection UV",
    uvTip = { uv ->
        when {
            uv >= 8 -> "Indice UV très élevé ! Crème solaire, lunettes et chapeau indispensables"
            uv >= 6 -> "Indice UV élevé. Restez à l'ombre à midi et appliquez de la crème solaire"
            uv >= 3 -> "Ensoleillement modéré. Protection UV conseillée en cas d'exposition prolongée"
            else -> "Indice UV faible. Aucune précaution particulière requise"
        }
    },
    ventilationAdviceTitle = "Aération et confort",
    ventilationTip = { humidity, aqi ->
        when {
            aqi > 100 -> "Qualité de l'air dégradée. Limitez la durée d'aération"
            humidity in 40..60 -> "Air frais et agréable ! Moment idéal pour aérer"
            humidity > 70 -> "Air extérieur humide. Déshumidificateur ou climatisation conseillé après aération"
            else -> "Air un peu sec. Pensez à utiliser un humidificateur à l'intérieur"
        }
    },
    detailedMetricsTitle = "Détails",
    dewPointLabel = "Point de rosée",
    sunScheduleTitle = "Course du soleil",
    sunRemaining = { remain -> "$remain avant le coucher du soleil" },
    daylightLabel = "Durée du jour",

    settingsTitle = "Paramètres",
    settingsSubtitle = "Préférences et configuration du système",
    tempUnitTitle = "Unité de température",
    tempUnitSubtitle = { symbol, isC -> "Actuel : $symbol (${if (isC) "Celsius" else "Fahrenheit"})" },
    windSpeedUnitTitle = "Unité de vitesse du vent",
    windSpeedUnitSubtitle = { unit -> "Actuel : $unit" },
    windSpeedMatchLanguage = "Selon la langue",
    refreshTitle = "Actualiser les données météo",
    refreshSubtitle = { isRef -> if (isRef) "Récupération des données..." else "Synchroniser les observations et prévisions" },
    resetLocationTitle = "Revenir à la position actuelle",
    resetLocationSubtitle = "Utiliser la position GPS ou la ville par défaut",
    languageTitle = "Langue",
    languageSubtitle = "Changer la langue d'affichage",
    changeLanguageTitle = "Changer la langue",
    currentLanguageSection = "Langue actuelle",
    availableLanguagesSection = "Langues disponibles",
    weatherThemeTitle = "Thème adapté à la météo",
    weatherThemeSubtitle = { enabled -> if (enabled) "Les couleurs s'adaptent dynamiquement à la météo" else "Couleurs par défaut du système" },
    themePresetTitle = "Couleur et thème prédéfini",
    themePresetSubtitle = { name, isAdaptive -> if (isAdaptive) "Adapté à la météo ($name)" else "Fixé sur $name" },
    themePresetDialogTitle = "Choisir la couleur du thème",
    themePresetDialogSubtitle = "Fixez une couleur ou activez l'adaptation automatique à la météo",
    appearanceTitle = "Apparence",
    appearanceSubtitle = "Paramètres de couleurs du thème",
    generalSettingsTitle = "Paramètres généraux",
    generalSettingsSubtitle = "Langue et unités (température et vent)",
    dataSourcesTitle = "Sources de données",
    dataSourcesSubtitle = "Fournisseurs météo et futures sources",
    dataSourcesSectionTitle = "Fournisseur de données météo",
    dataAndSyncTitle = "Données météo et synchronisation",
    aboutTitle = "À propos",
    syncNowTitle = "Synchroniser maintenant",
    syncNowSubtitle = "Récupérer les dernières observations et prévisions",
    clearCacheConfirmMessage = "Les données météo en cache seront supprimées. De nouvelles données seront chargées à la prochaine actualisation.",
    dataSourcesOpenMeteoDesc = "Agence météorologique du Japon (JMA) et Open-Meteo\nLes données au Japon proviennent directement de la JMA (stations AMeDAS et prévisions officielles). Les lieux hors Japon utilisent l'API mondiale Open-Meteo.",
    dataSourcesFutureNotice = "Les données japonaises proviennent directement de la JMA, et le reste du monde est couvert par Open-Meteo.",
    sourceActiveBadge = "Actif",
    sourceComingSoonBadge = "Bientôt",
    sourceJmaTitle = "Agence météorologique du Japon (JMA)",
    sourceJmaDesc = "Radar régional haute résolution et modèle numérique méso-échelle (MSM) pour le Japon.",
    sourceEcmwfTitle = "ECMWF (Centre européen de prévisions)",
    sourceEcmwfDesc = "Modèle numérique mondial de prévision à moyen terme (IFS) de référence.",
    sourceNoaaTitle = "NOAA GFS (Global Forecast System)",
    sourceNoaaDesc = "Modèle météorologique mondial opéré par le National Weather Service américain.",
    appVersionTitle = "Version",
    appVersionValue = "1.0 (Expressive Edition)",
    debugSettingsTitle = "Paramètres de débogage",
    debugSettingsSubtitle = "Simulation d'animations météo et gestion du cache",
    debugSimulationTitle = "Simulation atmosphérique",
    debugSimulationSubtitle = "Tester les animations d'arrière-plan, nuages, pluie, orage, neige et brouillard",
    backgroundPreviewTitle = "Simulation atmosphérique",
    backgroundPreviewSubtitle = "Tester les animations d'arrière-plan, nuages, pluie, orage, neige et brouillard",
    debugResetPreview = "Revenir à la météo réelle",
    clearCacheTitle = "Vider le cache",
    clearCacheSubtitle = "Supprimer les données météo en cache et la base locale",
    clearCacheSuccess = "Cache vidé avec succès",
    forceRefreshTitle = "Forcer la resynchronisation",
    forceRefreshSubtitle = "Récupérer directement les données les plus récentes du serveur",
    systemDiagnosticsTitle = "Diagnostics système",
    tabAll = "Tout",
    tabAppearance = "Apparence",
    tabGeneral = "Général",
    tabSources = "Sources",
    tabDebug = "Débogage",

    loadingWeather = "Chargement des données météo...",
    loadingLocation = "Localisation en cours...",
    errorOccurred = "Une erreur est survenue",
    retry = "Réessayer"
)

val PortugueseStrings = AppStrings(
    appName = "Expressive Aether",
    selectLocation = "Selecionar local",
    currentLocation = "Localização atual",
    currentLocationWithCity = { city -> "Localização atual ($city)" },
    savedLocations = "Locais salvos",
    savedCities = "Cidades salvas",
    addLocation = "Adicionar local",
    currentlyViewing = "Visualizando agora",
    noSavedLocations = "Nenhum local salvo",
    recentSearches = "Pesquisas recentes",
    searchCityPlaceholder = "Buscar cidade...",
    searchingCities = "Buscando cidades...",
    noCitiesFound = "Nenhuma cidade encontrada",
    close = "Fechar",
    cancel = "Cancelar",
    removeSaved = "Remover",
    selected = "Selecionado",

    feelsLike = { temp -> "Sensação $temp°" },
    high = { temp -> "Máx: $temp°" },
    low = { temp -> "Mín: $temp°" },
    updated = { time -> "Atualizado: $time" },
    justNow = "Agora mesmo",
    minutesAgo = { mins -> "Há ${mins} min" },
    hoursAgo = { hours -> "Há ${hours} h" },
    daysAgo = { days -> "Há ${days} d" },
    cachedDataBadge = { relative -> "Cache: $relative" },
    weatherDataSource = "Dados meteorológicos por Open-Meteo",
    lastUpdatedRelative = { time, relative -> "Atualizado: $time ($relative)" },
    cachedDataRelative = { time, relative -> "Cache: $time ($relative)" },
    pullToRefreshHint = "Toque para atualizar",
    hourlyForecast = "Previsão por hora",
    tapForDetails = "Toque para detalhes",
    now = "Agora",
    sevenDayForecast = "Previsão para 7 dias",
    today = "Hoje",
    tomorrow = "Amanhã",

    wind = "Vento",
    uvIndex = "Índice UV",
    airQuality = "Qualidade do ar",
    humidity = "Umidade",
    sun = "Sol",
    moonPhase = "Fase da lua",
    pressure = "Pressão",
    visibility = "Visibilidade",
    precipitation = "Precipitação",
    dailyPrecipitationSum = "Chuva do dia",
    todayTotalPrecip = "Total 24 h",
    feelsLikeCard = "Sensação térmica",

    windGusts = { gusts -> String.format(java.util.Locale.US, "Rajadas: %.1f m/s", gusts) },
    uvDailyMax = { max -> "UV máx. hoje: $max" },
    uvAdvice = "Protetor solar recomendado",
    uvLevelLow = "Baixo",
    uvLevelModerate = "Moderado",
    uvLevelHigh = "Alto",
    uvLevelVeryHigh = "Muito alto",
    uvLevelExtreme = "Extremo",

    aqiLevelGood = "Boa",
    aqiLevelModerate = "Moderada",
    aqiLevelSensitive = "Grupos sensíveis",
    aqiLevelUnhealthy = "Ruim",
    aqiLevelHazardous = "Perigosa",

    humidityDry = "Seco",
    humidityComfortable = "Agradável",
    humidityHumid = "Úmido",
    dewPoint = { dp -> "Ponto de orvalho $dp°C" },

    sunrise = "Nascer do sol",
    sunset = "Pôr do sol",
    daylightDuration = { duration -> "Luz do dia $duration" },

    pressureLow = "Baixa",
    pressureNormal = "Normal",
    pressureHigh = "Alta",

    visibilityClear = "Limpa",
    visibilityGood = "Boa",
    visibilityMisty = "Névoa",
    visibilityFoggy = "Neblina",
    visibilityExcellent = "Visibilidade excelente",
    visibilityModerate = "Visibilidade moderada",
    visibilityPoor = "Visibilidade reduzida",

    maxPrecipChance = { prob -> "Chance máx. $prob%" },
    noPrecipitation = "Sem precipitação",
    rainPrecip = "Chuva",
    snowPrecip = "Neve",

    tempDiff = { diff -> if (diff >= 0) "+$diff° vs temp." else "$diff° vs temp." },
    tempSame = "Igual à temperatura",
    feelsHot = "Quente",
    feelsWarm = "Ameno",
    feelsComfortable = "Agradável",
    feelsCool = "Fresco",
    feelsCold = "Frio",
    feelsChilly = "Friozinho",

    windDetailsTitle = "Detalhes do vento",
    windSpeedAndDirection = "Velocidade e direção",
    windDirectionLabel = "Direção",
    windSpeedLabel = "Vento médio",
    windGustsLabel = "Rajadas máximas",
    windGustsMultiplier = { mult -> "%.1fx vento médio".format(mult) },
    hourlyWindTitle = "Vento nas próximas 24 h",
    dailyWindTitle = "Previsão de vento (7 dias)",
    beaufortScaleTitle = "Escala Beaufort",
    beaufortScaleLevel = { lvl -> "Força $lvl" },
    lifeInsightsTitle = "Impacto no dia a dia",
    laundryTitle = "Roupas no varal",
    umbrellaTitle = "Guarda-chuva",
    cyclingTitle = "Ciclismo",
    outdoorTitle = "Ar livre e janelas",
    peakWindNotice = { time, spd -> "Rajadas máximas de %.1f m/s por volta das $time".format(spd) },
    dominantWind = "Vento predominante",
    maxWind = "Vento máx.",
    maxGusts = "Rajadas máx.",

    todayWeatherTitle = "Detalhes do clima de hoje",
    todayOverview = "Condições e panorama de hoje",
    interactive24hChartTitle = "Linha do tempo",
    interactive24hChartSubtitle = "Deslize no gráfico para ver detalhes",
    touchScrubberGuide = "Toque ou arraste na linha do tempo para valores por hora",
    precipitationAndProbability = "Precipitação e probabilidade",
    daypartsTitle = "Por período do dia",
    morningTitle = "Manhã (6:00 - 12:00)",
    afternoonTitle = "Tarde (12:00 - 18:00)",
    eveningTitle = "Noite (18:00 - 24:00)",
    overnightTitle = "Madrugada (0:00 - 6:00)",
    lifestyleAdvisorTitle = "Índices do dia",
    clothingTitle = "Vestuário",
    clothingTip = { temp ->
        when {
            temp >= 26 -> "Roupas leves e frescas recomendadas para o calor"
            temp >= 20 -> "Camisa de manga longa ou blusa leve. Leve um agasalho fino"
            temp >= 15 -> "Suéter, cardigã ou jaqueta leve recomendados"
            temp >= 10 -> "Uma jaqueta ou casaco é necessário para ficar confortável"
            else -> "Casaco pesado, cachecol e camadas quentes muito recomendados"
        }
    },
    umbrellaAdviceTitle = "Guarda-chuva",
    umbrellaTip = { prob, mm ->
        when {
            prob >= 60 || mm >= 2.0 -> "Leve um guarda-chuva resistente ou capa de chuva hoje"
            prob >= 30 || mm > 0.0 -> "Vale deixar um guarda-chuva dobrável na bolsa"
            else -> "Não precisa de guarda-chuva hoje. Aproveite o dia"
        }
    },
    laundryAdviceTitle = "Varal",
    laundryTip = { humidity, rainProb ->
        when {
            rainProb >= 40 -> "Recomendado secar em local coberto devido ao risco de chuva"
            humidity <= 50 -> "Secagem rápida! Clima perfeito até para roupas pesadas"
            humidity <= 70 -> "Pode secar ao ar livre. Fique atento a mudanças à tarde"
            else -> "Umidade alta. Prefira secar em ambiente interno ou na secadora"
        }
    },
    uvAdviceTitle = "Proteção UV",
    uvTip = { uv ->
        when {
            uv >= 8 -> "Índice UV muito alto! Protetor solar, óculos escuros e chapéu essenciais"
            uv >= 6 -> "Radiação UV alta. Procure sombra ao meio-dia e use protetor solar"
            uv >= 3 -> "Sol moderado. Proteção UV recomendada em exposições prolongadas"
            else -> "Índice UV baixo. Sem necessidade de cuidados especiais"
        }
    },
    ventilationAdviceTitle = "Ventilação e conforto",
    ventilationTip = { humidity, aqi ->
        when {
            aqi > 100 -> "Atenção à qualidade do ar. Mantenha a ventilação breve"
            humidity in 40..60 -> "Ar fresco e agradável! Ótimo momento para arejar a casa"
            humidity > 70 -> "Ar externo abafado. Use desumidificador ou ar-condicionado após ventilar"
            else -> "Ar um pouco seco. Considere usar um umidificador em ambientes internos"
        }
    },
    detailedMetricsTitle = "Detalhes",
    dewPointLabel = "Ponto de orvalho",
    sunScheduleTitle = "Horário do sol",
    sunRemaining = { remain -> "$remain até o pôr do sol" },
    daylightLabel = "Duração do dia",

    settingsTitle = "Configurações",
    settingsSubtitle = "Preferências e configuração do sistema",
    tempUnitTitle = "Unidade de temperatura",
    tempUnitSubtitle = { symbol, isC -> "Atual: $symbol (${if (isC) "Celsius" else "Fahrenheit"})" },
    windSpeedUnitTitle = "Unidade de velocidade do vento",
    windSpeedUnitSubtitle = { unit -> "Atual: $unit" },
    windSpeedMatchLanguage = "Seguir o idioma",
    refreshTitle = "Atualizar dados do clima",
    refreshSubtitle = { isRef -> if (isRef) "Recebendo dados mais recentes..." else "Sincronizar observações e previsão" },
    resetLocationTitle = "Voltar à localização atual",
    resetLocationSubtitle = "Usar localização GPS ou cidade padrão",
    languageTitle = "Idioma",
    languageSubtitle = "Alterar o idioma do aplicativo",
    changeLanguageTitle = "Alterar idioma",
    currentLanguageSection = "Idioma atual",
    availableLanguagesSection = "Idiomas disponíveis",
    weatherThemeTitle = "Tema adaptável ao clima",
    weatherThemeSubtitle = { enabled -> if (enabled) "As cores do app se adaptam ao clima atual" else "Usando as cores padrão do sistema" },
    themePresetTitle = "Cor e tema predefinido",
    themePresetSubtitle = { name, isAdaptive -> if (isAdaptive) "Adaptando ao clima ($name)" else "Fixado em $name" },
    themePresetDialogTitle = "Escolher cor do tema",
    themePresetDialogSubtitle = "Escolha uma cor fixa ou ative o modo adaptável ao clima",
    appearanceTitle = "Aparência",
    appearanceSubtitle = "Configurações de cor do tema",
    generalSettingsTitle = "Configurações gerais",
    generalSettingsSubtitle = "Idioma e unidades (temperatura e vento)",
    dataSourcesTitle = "Fontes de dados",
    dataSourcesSubtitle = "Provedores de previsão e futuras fontes",
    dataSourcesSectionTitle = "Provedor de dados meteorológicos",
    dataAndSyncTitle = "Dados do clima e sincronização",
    aboutTitle = "Sobre o app",
    syncNowTitle = "Sincronizar agora",
    syncNowSubtitle = "Buscar observações e previsões mais recentes",
    clearCacheConfirmMessage = "Os dados meteorológicos em cache serão apagados. Dados novos serão baixados na próxima atualização.",
    dataSourcesOpenMeteoDesc = "Agência Meteorológica do Japão (JMA) e Open-Meteo\nOs dados no Japão vêm diretamente da JMA (estações AMeDAS e previsões oficiais). Locais fora do Japão utilizam a API global Open-Meteo.",
    dataSourcesFutureNotice = "Os dados no Japão vêm automaticamente da JMA, e locais no mundo todo são atendidos pelo Open-Meteo.",
    sourceActiveBadge = "Ativo",
    sourceComingSoonBadge = "Em breve",
    sourceJmaTitle = "Agência Meteorológica do Japão (JMA)",
    sourceJmaDesc = "Radar regional de alta resolução e modelo numérico de mesoescala (MSM) no Japão.",
    sourceEcmwfTitle = "ECMWF (Centro Europeu de Previsões)",
    sourceEcmwfDesc = "Modelo numérico global de previsão de médio prazo (IFS) líder mundial.",
    sourceNoaaTitle = "NOAA GFS (Global Forecast System)",
    sourceNoaaDesc = "Modelo meteorológico global operado pelo Serviço Meteorológico Nacional dos EUA.",
    appVersionTitle = "Versão",
    appVersionValue = "1.0 (Expressive Edition)",
    debugSettingsTitle = "Configurações de depuração",
    debugSettingsSubtitle = "Simulação de animações climáticas e ferramentas de cache",
    debugSimulationTitle = "Simulação atmosférica",
    debugSimulationSubtitle = "Testar animações de fundo, nuvens, chuva, tempestade, neve e neblina",
    backgroundPreviewTitle = "Simulação atmosférica",
    backgroundPreviewSubtitle = "Testar animações de fundo, nuvens, chuva, tempestade, neve e neblina",
    debugResetPreview = "Voltar ao clima real",
    clearCacheTitle = "Limpar cache",
    clearCacheSubtitle = "Apagar dados meteorológicos em cache e banco de dados local",
    clearCacheSuccess = "Cache limpo com sucesso",
    forceRefreshTitle = "Forçar ressincronização",
    forceRefreshSubtitle = "Buscar dados mais recentes diretamente do servidor",
    systemDiagnosticsTitle = "Diagnóstico do sistema",
    tabAll = "Tudo",
    tabAppearance = "Aparência",
    tabGeneral = "Geral",
    tabSources = "Fontes",
    tabDebug = "Depuração",

    loadingWeather = "Carregando dados do clima...",
    loadingLocation = "Obtendo sua localização...",
    errorOccurred = "Ocorreu um erro",
    retry = "Tentar novamente"
)

val RussianStrings = AppStrings(
    appName = "Expressive Aether",
    selectLocation = "Выбрать место",
    currentLocation = "Текущее местоположение",
    currentLocationWithCity = { city -> "Текущее местоположение ($city)" },
    savedLocations = "Сохранённые места",
    savedCities = "Сохранённые города",
    addLocation = "Добавить место",
    currentlyViewing = "Сейчас открыто",
    noSavedLocations = "Нет сохранённых мест",
    recentSearches = "Недавние поиски",
    searchCityPlaceholder = "Поиск города...",
    searchingCities = "Поиск городов...",
    noCitiesFound = "Города не найдены",
    close = "Закрыть",
    cancel = "Отмена",
    removeSaved = "Удалить",
    selected = "Выбрано",

    feelsLike = { temp -> "Ощущается $temp°" },
    high = { temp -> "Макс: $temp°" },
    low = { temp -> "Мин: $temp°" },
    updated = { time -> "Обновлено: $time" },
    justNow = "Только что",
    minutesAgo = { mins -> "$mins мин назад" },
    hoursAgo = { hours -> "$hours ч назад" },
    daysAgo = { days -> "$days дн. назад" },
    cachedDataBadge = { relative -> "Кэш: $relative" },
    weatherDataSource = "Данные о погоде: Open-Meteo",
    lastUpdatedRelative = { time, relative -> "Обновлено: $time ($relative)" },
    cachedDataRelative = { time, relative -> "Кэш: $time ($relative)" },
    pullToRefreshHint = "Нажмите для обновления",
    hourlyForecast = "Почасовой прогноз",
    tapForDetails = "Подробнее",
    now = "Сейчас",
    sevenDayForecast = "Прогноз на 7 дней",
    today = "Сегодня",
    tomorrow = "Завтра",

    wind = "Ветер",
    uvIndex = "УФ-индекс",
    airQuality = "Качество воздуха",
    humidity = "Влажность",
    sun = "Солнце",
    moonPhase = "Фаза Луны",
    pressure = "Давление",
    visibility = "Видимость",
    precipitation = "Осадки",
    dailyPrecipitationSum = "Осадки за сутки",
    todayTotalPrecip = "Всего за 24 ч",
    feelsLikeCard = "Ощущается",

    windGusts = { gusts -> String.format(java.util.Locale.US, "Порывы: %.1f м/с", gusts) },
    uvDailyMax = { max -> "Макс. УФ сегодня: $max" },
    uvAdvice = "Рекомендуется защита от солнца",
    uvLevelLow = "Низкий",
    uvLevelModerate = "Умеренный",
    uvLevelHigh = "Высокий",
    uvLevelVeryHigh = "Очень высокий",
    uvLevelExtreme = "Экстремальный",

    aqiLevelGood = "Хорошее",
    aqiLevelModerate = "Умеренное",
    aqiLevelSensitive = "Для чувствительных",
    aqiLevelUnhealthy = "Вредное",
    aqiLevelHazardous = "Опасное",

    humidityDry = "Сухо",
    humidityComfortable = "Комфортно",
    humidityHumid = "Влажно",
    dewPoint = { dp -> "Точка росы $dp°C" },

    sunrise = "Восход",
    sunset = "Закат",
    daylightDuration = { duration -> "Световой день $duration" },

    pressureLow = "Низкое",
    pressureNormal = "Нормальное",
    pressureHigh = "Высокое",

    visibilityClear = "Ясная",
    visibilityGood = "Хорошая",
    visibilityMisty = "Дымка",
    visibilityFoggy = "Туман",
    visibilityExcellent = "Отличная видимость",
    visibilityModerate = "Умеренная видимость",
    visibilityPoor = "Плохая видимость",

    maxPrecipChance = { prob -> "Макс. вер. $prob%" },
    noPrecipitation = "Без осадков",
    rainPrecip = "Дождь",
    snowPrecip = "Снег",

    tempDiff = { diff -> if (diff >= 0) "+$diff° к темп." else "$diff° к темп." },
    tempSame = "Как фактическая",
    feelsHot = "Жарко",
    feelsWarm = "Тепло",
    feelsComfortable = "Комфортно",
    feelsCool = "Прохладно",
    feelsCold = "Холодно",
    feelsChilly = "Свежо",

    windDetailsTitle = "Подробнее о ветре",
    windSpeedAndDirection = "Скорость и направление",
    windDirectionLabel = "Направление",
    windSpeedLabel = "Средний ветер",
    windGustsLabel = "Макс. порывы",
    windGustsMultiplier = { mult -> "%.1fx от среднего".format(mult) },
    hourlyWindTitle = "Ветер на 24 часа",
    dailyWindTitle = "Прогноз ветра на 7 дней",
    beaufortScaleTitle = "Шкала Бофорта",
    beaufortScaleLevel = { lvl -> "Балл $lvl" },
    lifeInsightsTitle = "Влияние на повседневность",
    laundryTitle = "Сушка белья",
    umbrellaTitle = "Зонт",
    cyclingTitle = "Велосипед",
    outdoorTitle = "Прогулки и окна",
    peakWindNotice = { time, spd -> "Порывы до %.1f м/с около $time".format(spd) },
    dominantWind = "Преобладающий ветер",
    maxWind = "Макс. ветер",
    maxGusts = "Макс. порывы",

    todayWeatherTitle = "Погода на сегодня",
    todayOverview = "Текущие условия и обзор дня",
    interactive24hChartTitle = "График по часам",
    interactive24hChartSubtitle = "Проведите по графику для деталей",
    touchScrubberGuide = "Коснитесь или проведите по графику для почасовых данных",
    precipitationAndProbability = "Осадки и вероятность",
    daypartsTitle = "По времени суток",
    morningTitle = "Утро (6:00 - 12:00)",
    afternoonTitle = "День (12:00 - 18:00)",
    eveningTitle = "Вечер (18:00 - 24:00)",
    overnightTitle = "Ночь (0:00 - 6:00)",
    lifestyleAdvisorTitle = "Индексы комфорта",
    clothingTitle = "Одежда",
    clothingTip = { temp ->
        when {
            temp >= 26 -> "В жару подойдёт лёгкая дышащая одежда"
            temp >= 20 -> "Рубашка с длинным рукавом или лёгкая кофта; прихватите накидку"
            temp >= 15 -> "Подойдёт свитер, кардиган или лёгкая куртка"
            temp >= 10 -> "Для комфорта понадобится куртка или пальто"
            else -> "Рекомендуется тёплое пальто, шарф и многослойная одежда"
        }
    },
    umbrellaAdviceTitle = "Зонт",
    umbrellaTip = { prob, mm ->
        when {
            prob >= 60 || mm >= 2.0 -> "Возьмите сегодня крепкий зонт или дождевик"
            prob >= 30 || mm > 0.0 -> "На всякий случай положите в сумку складной зонт"
            else -> "Зонт сегодня не понадобится. Хорошего дня"
        }
    },
    laundryAdviceTitle = "Сушка белья",
    laundryTip = { humidity, rainProb ->
        when {
            rainProb >= 40 -> "Из-за риска дождя лучше сушить бельё в помещении"
            humidity <= 50 -> "Быстро высохнет! Отличная погода даже для плотных вещей"
            humidity <= 70 -> "Можно сушить на улице, но следите за погодой во второй половине дня"
            else -> "Высокая влажность. Лучше сушить дома или в сушильной машине"
        }
    },
    uvAdviceTitle = "Защита от УФ",
    uvTip = { uv ->
        when {
            uv >= 8 -> "Очень высокий УФ! Обязательны солнцезащитный крем, очки и головной убор"
            uv >= 6 -> "Высокий УФ. Держитесь в тени днём и используйте солнцезащитный крем"
            uv >= 3 -> "Умеренное солнце. При долгом пребывании на улице нужна защита от УФ"
            else -> "Низкий УФ-индекс. Особые меры защиты не требуются"
        }
    },
    ventilationAdviceTitle = "Проветривание и комфорт",
    ventilationTip = { humidity, aqi ->
        when {
            aqi > 100 -> "Качество воздуха снижено. Проветривайте недолго"
            humidity in 40..60 -> "Свежий и комфортный воздух! Отличное время для проветривания"
            humidity > 70 -> "На улице душно и влажно. После проветривания используйте осушитель или кондиционер"
            else -> "Воздух немного суховат. В помещении стоит включить увлажнитель"
        }
    },
    detailedMetricsTitle = "Подробные показатели",
    dewPointLabel = "Точка росы",
    sunScheduleTitle = "Солнце",
    sunRemaining = { remain -> "$remain до заката" },
    daylightLabel = "Световой день",

    settingsTitle = "Настройки",
    settingsSubtitle = "Параметры и системные настройки",
    tempUnitTitle = "Единица температуры",
    tempUnitSubtitle = { symbol, isC -> "Сейчас: $symbol (${if (isC) "Цельсий" else "Фаренгейт"})" },
    windSpeedUnitTitle = "Единица скорости ветра",
    windSpeedUnitSubtitle = { unit -> "Сейчас: $unit" },
    windSpeedMatchLanguage = "По языку",
    refreshTitle = "Обновить данные о погоде",
    refreshSubtitle = { isRef -> if (isRef) "Получение актуальных данных..." else "Синхронизировать наблюдения и прогноз" },
    resetLocationTitle = "Вернуться к текущему месту",
    resetLocationSubtitle = "Использовать GPS или город по умолчанию",
    languageTitle = "Язык",
    languageSubtitle = "Изменить язык приложения",
    changeLanguageTitle = "Сменить язык",
    currentLanguageSection = "Текущий язык",
    availableLanguagesSection = "Доступные языки",
    weatherThemeTitle = "Адаптивная тема погоды",
    weatherThemeSubtitle = { enabled -> if (enabled) "Цвета приложения подстраиваются под текущую погоду" else "Используются системные цвета" },
    themePresetTitle = "Цвет и пресет темы",
    themePresetSubtitle = { name, isAdaptive -> if (isAdaptive) "Подстраивается под погоду ($name)" else "Зафиксировано: $name" },
    themePresetDialogTitle = "Выбор цвета темы",
    themePresetDialogSubtitle = "Выберите фиксированный цвет или адаптивный режим погоды",
    appearanceTitle = "Оформление",
    appearanceSubtitle = "Настройки цвета и темы",
    generalSettingsTitle = "Основные настройки",
    generalSettingsSubtitle = "Язык и единицы (температура и ветер)",
    dataSourcesTitle = "Источники данных",
    dataSourcesSubtitle = "Поставщики прогнозов и дополнительные источники",
    dataSourcesSectionTitle = "Поставщик данных о погоде",
    dataAndSyncTitle = "Данные и синхронизация",
    aboutTitle = "О приложении",
    syncNowTitle = "Синхронизировать сейчас",
    syncNowSubtitle = "Загрузить свежие наблюдения и прогноз",
    clearCacheConfirmMessage = "Кэшированные данные о погоде будут удалены. Новые данные загрузятся при следующем обновлении.",
    dataSourcesOpenMeteoDesc = "Японское метеорологическое агентство (JMA) и Open-Meteo\nВ Японии данные поступают напрямую от JMA (станции AMeDAS и официальные прогнозы). Для остальных стран мира используется глобальный API Open-Meteo.",
    dataSourcesFutureNotice = "Для Японии автоматически используется JMA, а для остальных стран мира — Open-Meteo.",
    sourceActiveBadge = "Активно",
    sourceComingSoonBadge = "Скоро",
    sourceJmaTitle = "Японское метеорологическое агентство (JMA)",
    sourceJmaDesc = "Региональный радар высокого разрешения и мезомасштабная численная модель (MSM) в Японии.",
    sourceEcmwfTitle = "ECMWF (Европейский центр прогнозов)",
    sourceEcmwfDesc = "Ведущая глобальная численная модель среднесрочных прогнозов погоды (IFS).",
    sourceNoaaTitle = "NOAA GFS (Global Forecast System)",
    sourceNoaaDesc = "Глобальная модель прогноза погоды Национальной метеослужбы США.",
    appVersionTitle = "Версия",
    appVersionValue = "1.0 (Expressive Edition)",
    debugSettingsTitle = "Настройки отладки",
    debugSettingsSubtitle = "Симуляция погодных анимаций и инструменты кэша",
    debugSimulationTitle = "Атмосферная симуляция",
    debugSimulationSubtitle = "Проверка анимаций фона, облаков, дождя, грозы, снега и тумана",
    backgroundPreviewTitle = "Атмосферная симуляция",
    backgroundPreviewSubtitle = "Проверка анимаций фона, облаков, дождя, грозы, снега и тумана",
    debugResetPreview = "Вернуться к реальной погоде",
    clearCacheTitle = "Очистить кэш",
    clearCacheSubtitle = "Удалить кэшированные данные о погоде и локальную базу",
    clearCacheSuccess = "Кэш успешно очищен",
    forceRefreshTitle = "Принудительная синхронизация",
    forceRefreshSubtitle = "Загрузить свежие данные напрямую с сервера",
    systemDiagnosticsTitle = "Диагностика системы",
    tabAll = "Все",
    tabAppearance = "Оформление",
    tabGeneral = "Основные",
    tabSources = "Источники",
    tabDebug = "Отладка",

    loadingWeather = "Загрузка данных о погоде...",
    loadingLocation = "Определение местоположения...",
    errorOccurred = "Произошла ошибка",
    retry = "Повторить"
)

val VietnameseStrings = AppStrings(
    appName = "Expressive Aether",
    selectLocation = "Chọn địa điểm",
    currentLocation = "Vị trí hiện tại",
    currentLocationWithCity = { city -> "Vị trí hiện tại ($city)" },
    savedLocations = "Địa điểm đã lưu",
    savedCities = "Thành phố đã lưu",
    addLocation = "Thêm địa điểm",
    currentlyViewing = "Đang xem",
    noSavedLocations = "Chưa có địa điểm nào được lưu",
    recentSearches = "Tìm kiếm gần đây",
    searchCityPlaceholder = "Tìm kiếm thành phố...",
    searchingCities = "Đang tìm thành phố...",
    noCitiesFound = "Không tìm thấy thành phố nào",
    close = "Đóng",
    cancel = "Hủy",
    removeSaved = "Xóa",
    selected = "Đã chọn",

    feelsLike = { temp -> "Cảm giác như $temp°" },
    high = { temp -> "Cao: $temp°" },
    low = { temp -> "Thấp: $temp°" },
    updated = { time -> "Cập nhật: $time" },
    justNow = "Vừa xong",
    minutesAgo = { mins -> "$mins phút trước" },
    hoursAgo = { hours -> "$hours giờ trước" },
    daysAgo = { days -> "$days ngày trước" },
    cachedDataBadge = { relative -> "Bộ nhớ đệm: $relative" },
    weatherDataSource = "Dữ liệu thời tiết: Open-Meteo",
    lastUpdatedRelative = { time, relative -> "Cập nhật: $time ($relative)" },
    cachedDataRelative = { time, relative -> "Bộ nhớ đệm: $time ($relative)" },
    pullToRefreshHint = "Nhấn để làm mới",
    hourlyForecast = "Dự báo theo giờ",
    tapForDetails = "Xem chi tiết",
    now = "Hiện tại",
    sevenDayForecast = "Dự báo 7 ngày",
    today = "Hôm nay",
    tomorrow = "Ngày mai",

    wind = "Gió",
    uvIndex = "Chỉ số UV",
    airQuality = "Chất lượng không khí",
    humidity = "Độ ẩm",
    sun = "Mặt trời",
    moonPhase = "Chu kỳ Mặt trăng",
    pressure = "Áp suất",
    visibility = "Tầm nhìn",
    precipitation = "Lượng mưa",
    dailyPrecipitationSum = "Lượng mưa trong ngày",
    todayTotalPrecip = "Tổng 24 giờ",
    feelsLikeCard = "Cảm giác như",

    windGusts = { gusts -> String.format(java.util.Locale.US, "Gió giật: %.1f km/h", gusts) },
    uvDailyMax = { max -> "UV cao nhất hôm nay: $max" },
    uvAdvice = "Nên dùng biện pháp chống nắng",
    uvLevelLow = "Thấp",
    uvLevelModerate = "Trung bình",
    uvLevelHigh = "Cao",
    uvLevelVeryHigh = "Rất cao",
    uvLevelExtreme = "Cực cao",

    aqiLevelGood = "Tốt",
    aqiLevelModerate = "Trung bình",
    aqiLevelSensitive = "Kém (Nhạy cảm)",
    aqiLevelUnhealthy = "Không tốt",
    aqiLevelHazardous = "Nguy hại",

    humidityDry = "Khô",
    humidityComfortable = "Dễ chịu",
    humidityHumid = "Ẩm ướt",
    dewPoint = { dp -> "Điểm sương $dp°C" },

    sunrise = "Bình minh",
    sunset = "Hoàng hôn",
    daylightDuration = { duration -> "Thời lượng ban ngày $duration" },

    pressureLow = "Thấp",
    pressureNormal = "Bình thường",
    pressureHigh = "Cao",

    visibilityClear = "Rõ ràng",
    visibilityGood = "Tốt",
    visibilityMisty = "Sương nhẹ",
    visibilityFoggy = "Sương mù",
    visibilityExcellent = "Tầm nhìn rất tốt",
    visibilityModerate = "Tầm nhìn trung bình",
    visibilityPoor = "Tầm nhìn kém",

    maxPrecipChance = { prob -> "Khả năng mưa tối đa $prob%" },
    noPrecipitation = "Không có mưa",
    rainPrecip = "Mưa",
    snowPrecip = "Tuyết",

    tempDiff = { diff -> if (diff >= 0) "+$diff° so với thực tế" else "$diff° so với thực tế" },
    tempSame = "Giống nhiệt độ thực tế",
    feelsHot = "Nóng",
    feelsWarm = "Ấm áp",
    feelsComfortable = "Dễ chịu",
    feelsCool = "Mát mẻ",
    feelsCold = "Lạnh",
    feelsChilly = "Se lạnh",

    windDetailsTitle = "Chi tiết về gió",
    windSpeedAndDirection = "Tốc độ và hướng gió",
    windDirectionLabel = "Hướng gió",
    windSpeedLabel = "Gió trung bình",
    windGustsLabel = "Gió giật tối đa",
    windGustsMultiplier = { mult -> "%.1fx gió trung bình".format(mult) },
    hourlyWindTitle = "Gió trong 24 giờ",
    dailyWindTitle = "Dự báo gió 7 ngày",
    beaufortScaleTitle = "Thang sức gió Beaufort",
    beaufortScaleLevel = { lvl -> "Cấp $lvl" },
    lifeInsightsTitle = "Ảnh hưởng đến sinh hoạt",
    laundryTitle = "Phơi đồ",
    umbrellaTitle = "Ô / Dù",
    cyclingTitle = "Đi xe đạp",
    outdoorTitle = "Hoạt động ngoài trời",
    peakWindNotice = { time, spd -> "Gió giật tới %.1f km/h vào khoảng $time".format(spd) },
    dominantWind = "Hướng gió chủ đạo",
    maxWind = "Gió tối đa",
    maxGusts = "Gió giật tối đa",

    todayWeatherTitle = "Thời tiết hôm nay",
    todayOverview = "Tổng quan thời tiết trong ngày",
    interactive24hChartTitle = "Biểu đồ theo giờ",
    interactive24hChartSubtitle = "Chạm hoặc vuốt để xem chi tiết",
    touchScrubberGuide = "Chạm hoặc kéo trên biểu đồ để xem chi tiết từng giờ",
    precipitationAndProbability = "Lượng mưa và xác suất mưa",
    daypartsTitle = "Theo buổi trong ngày",
    morningTitle = "Sáng (6:00 - 12:00)",
    afternoonTitle = "Chiều (12:00 - 18:00)",
    eveningTitle = "Tối (18:00 - 24:00)",
    overnightTitle = "Đêm (0:00 - 6:00)",
    lifestyleAdvisorTitle = "Gợi ý sinh hoạt",
    clothingTitle = "Trang phục",
    clothingTip = { temp ->
        when {
            temp >= 26 -> "Trời nóng, nên mặc quần áo nhẹ và thoáng mát"
            temp >= 20 -> "Áo dài tay mỏng hoặc áo sơ mi; có thể mang theo áo khoác nhẹ"
            temp >= 15 -> "Phù hợp với áo len mỏng, áo cardigan hoặc áo khoác nhẹ"
            temp >= 10 -> "Nên mặc áo khoác dày hoặc áo măng tô để giữ ấm"
            else -> "Trời rất lạnh, nên mặc nhiều lớp, áo khoác ấm và khăn choàng"
        }
    },
    umbrellaAdviceTitle = "Ô / Dù",
    umbrellaTip = { prob, mm ->
        when {
            prob >= 60 || mm >= 2.0 -> "Nên mang theo ô chắc chắn hoặc áo mưa hôm nay"
            prob >= 30 || mm > 0.0 -> "Nên bỏ sẵn một chiếc ô gấp trong túi đề phòng mưa"
            else -> "Hôm nay không cần mang ô. Chúc bạn một ngày tốt lành"
        }
    },
    laundryAdviceTitle = "Phơi đồ",
    laundryTip = { humidity, rainProb ->
        when {
            rainProb >= 40 -> "Có khả năng mưa, nên phơi quần áo trong nhà"
            humidity <= 50 -> "Quần áo sẽ khô nhanh! Thời tiết lý tưởng để phơi cả đồ dày"
            humidity <= 70 -> "Có thể phơi ngoài trời nhưng hãy để ý thời tiết buổi chiều"
            else -> "Độ ẩm cao, nên phơi trong nhà hoặc dùng máy sấy"
        }
    },
    uvAdviceTitle = "Chống tia UV",
    uvTip = { uv ->
        when {
            uv >= 8 -> "Tia UV rất cao! Nên bôi kem chống nắng, đeo kính râm và đội mũ"
            uv >= 6 -> "Tia UV cao. Hạn chế ra nắng giữa trưa và dùng kem chống nắng"
            uv >= 3 -> "Tia UV trung bình. Nên chống nắng nếu ở ngoài trời lâu"
            else -> "Chỉ số UV thấp. Không cần biện pháp chống nắng đặc biệt"
        }
    },
    ventilationAdviceTitle = "Thông gió & Không khí",
    ventilationTip = { humidity, aqi ->
        when {
            aqi > 100 -> "Chất lượng không khí kém. Chỉ nên mở cửa thông gió ngắn"
            humidity in 40..60 -> "Không khí trong lành, dễ chịu! Thời điểm tuyệt vời để mở cửa thông gió"
            humidity > 70 -> "Ngoài trời khá ẩm. Nên dùng máy hút ẩm hoặc điều hòa sau khi thông gió"
            else -> "Không khí hơi khô. Có thể bật máy tạo ẩm trong phòng"
        }
    },
    detailedMetricsTitle = "Chỉ số chi tiết",
    dewPointLabel = "Điểm sương",
    sunScheduleTitle = "Mặt trời",
    sunRemaining = { remain -> "Còn $remain đến hoàng hôn" },
    daylightLabel = "Thời lượng ban ngày",

    settingsTitle = "Cài đặt",
    settingsSubtitle = "Tùy chỉnh hiển thị và hệ thống",
    tempUnitTitle = "Đơn vị nhiệt độ",
    tempUnitSubtitle = { symbol, isC -> "Hiện tại: $symbol (${if (isC) "Độ C" else "Độ F"})" },
    windSpeedUnitTitle = "Đơn vị tốc độ gió",
    windSpeedUnitSubtitle = { unit -> "Hiện tại: $unit" },
    windSpeedMatchLanguage = "Theo ngôn ngữ",
    refreshTitle = "Cập nhật dữ liệu thời tiết",
    refreshSubtitle = { isRef -> if (isRef) "Đang tải dữ liệu mới nhất..." else "Đồng bộ quan trắc và dự báo mới nhất" },
    resetLocationTitle = "Quay lại vị trí hiện tại",
    resetLocationSubtitle = "Sử dụng GPS hoặc thành phố mặc định",
    languageTitle = "Ngôn ngữ",
    languageSubtitle = "Thay đổi ngôn ngữ hiển thị",
    changeLanguageTitle = "Đổi ngôn ngữ",
    currentLanguageSection = "Ngôn ngữ hiện tại",
    availableLanguagesSection = "Ngôn ngữ khả dụng",
    weatherThemeTitle = "Chủ đề thích ứng thời tiết",
    weatherThemeSubtitle = { enabled -> if (enabled) "Màu sắc ứng dụng thay đổi theo thời tiết hiện tại" else "Sử dụng màu sắc của hệ thống" },
    themePresetTitle = "Màu sắc & Giao diện",
    themePresetSubtitle = { name, isAdaptive -> if (isAdaptive) "Tự động theo thời tiết ($name)" else "Cố định: $name" },
    themePresetDialogTitle = "Chọn màu chủ đề",
    themePresetDialogSubtitle = "Chọn màu cố định hoặc chế độ thích ứng thời tiết",
    appearanceTitle = "Giao diện",
    appearanceSubtitle = "Màu sắc, hiệu ứng kính và hiển thị",
    generalSettingsTitle = "Cài đặt chung",
    generalSettingsSubtitle = "Ngôn ngữ và đơn vị (nhiệt độ & gió)",
    dataSourcesTitle = "Nguồn dữ liệu",
    dataSourcesSubtitle = "Nhà cung cấp dự báo và nguồn bổ sung",
    dataSourcesSectionTitle = "Nhà cung cấp dữ liệu thời tiết",
    dataAndSyncTitle = "Dữ liệu & Đồng bộ",
    aboutTitle = "Thông tin ứng dụng",
    syncNowTitle = "Đồng bộ ngay",
    syncNowSubtitle = "Tải quan trắc và dự báo mới nhất",
    clearCacheConfirmMessage = "Dữ liệu thời tiết trong bộ nhớ đệm sẽ bị xóa và tải lại vào lần làm mới tiếp theo.",
    dataSourcesOpenMeteoDesc = "Cơ quan Khí tượng Nhật Bản (JMA) & Open-Meteo\nTại Nhật Bản sử dụng trực tiếp dữ liệu JMA (trạm AMeDAS và dự báo chính thức). Các khu vực khác trên toàn cầu sử dụng API Open-Meteo.",
    dataSourcesFutureNotice = "Tự động sử dụng JMA tại Nhật Bản và Open-Meteo cho các khu vực khác trên toàn thế giới.",
    sourceActiveBadge = "Đang dùng",
    sourceComingSoonBadge = "Sắp ra mắt",
    sourceJmaTitle = "Cơ quan Khí tượng Nhật Bản (JMA)",
    sourceJmaDesc = "Radar mưa độ phân giải cao và mô hình dự báo số quy mô vừa (MSM) tại Nhật Bản.",
    sourceEcmwfTitle = "ECMWF (Trung tâm Dự báo Châu Âu)",
    sourceEcmwfDesc = "Mô hình dự báo thời tiết số toàn cầu tầm trung hàng đầu thế giới (IFS).",
    sourceNoaaTitle = "NOAA GFS (Global Forecast System)",
    sourceNoaaDesc = "Mô hình dự báo thời tiết toàn cầu của Cơ quan Thời tiết Quốc gia Hoa Kỳ.",
    appVersionTitle = "Phiên bản",
    appVersionValue = "1.0 (Expressive Edition)",
    debugSettingsTitle = "Cài đặt gỡ lỗi",
    debugSettingsSubtitle = "Mô phỏng hiệu ứng thời tiết và công cụ bộ nhớ đệm",
    debugSimulationTitle = "Mô phỏng bầu khí quyển",
    debugSimulationSubtitle = "Kiểm tra hiệu ứng nền, mây, mưa, giông, tuyết và sương mù",
    backgroundPreviewTitle = "Mô phỏng bầu khí quyển",
    backgroundPreviewSubtitle = "Kiểm tra hiệu ứng nền, mây, mưa, giông, tuyết và sương mù",
    debugResetPreview = "Quay lại thời tiết thực tế",
    clearCacheTitle = "Xóa bộ nhớ đệm",
    clearCacheSubtitle = "Xóa dữ liệu thời tiết đã lưu và cơ sở dữ liệu cục bộ",
    clearCacheSuccess = "Đã xóa bộ nhớ đệm thành công",
    forceRefreshTitle = "Buộc đồng bộ lại",
    forceRefreshSubtitle = "Tải dữ liệu mới trực tiếp từ máy chủ",
    systemDiagnosticsTitle = "Chẩn đoán hệ thống",
    tabAll = "Tất cả",
    tabAppearance = "Giao diện",
    tabGeneral = "Chung",
    tabSources = "Nguồn",
    tabDebug = "Gỡ lỗi",

    loadingWeather = "Đang tải dữ liệu thời tiết...",
    loadingLocation = "Đang xác định vị trí...",
    errorOccurred = "Đã xảy ra lỗi",
    retry = "Thử lại"
)

val LocalAppStrings = staticCompositionLocalOf { JapaneseStrings }
val LocalAppLanguage = staticCompositionLocalOf { AppLanguage.JAPANESE }

/**
 * 風向き方位の多言語（日本語・韓国語・英語・簡体字中国語・繁体字中国語）変換
 */
fun getLocalizedWindDirection(direction: String, language: AppLanguage): String {
    return when (language) {
        AppLanguage.JAPANESE -> direction
        AppLanguage.KOREAN -> when (direction) {
            "北" -> "북"
            "北北東" -> "북북동"
            "北東" -> "북동"
            "東北東" -> "동북동"
            "東" -> "동"
            "東南東" -> "동남동"
            "南東" -> "남동"
            "南南東" -> "남남동"
            "南" -> "남"
            "南南西" -> "남남서"
            "南西" -> "남서"
            "西南西" -> "서남서"
            "西" -> "서"
            "西北西" -> "서북서"
            "北西" -> "북서"
            "北北西" -> "북북서"
            else -> direction
        }
        AppLanguage.SIMPLIFIED_CHINESE -> when (direction) {
            "北" -> "北"
            "北北東" -> "东北偏北"
            "北東" -> "东北"
            "東北東" -> "东北偏东"
            "東" -> "东"
            "東南東" -> "东南偏东"
            "南東" -> "东南"
            "南南東" -> "东南偏南"
            "南" -> "南"
            "南南西" -> "西南偏南"
            "南西" -> "西南"
            "西南西" -> "西南偏西"
            "西" -> "西"
            "西北西" -> "西北偏西"
            "北西" -> "西北"
            "北北西" -> "西北偏北"
            else -> direction
        }
        AppLanguage.TRADITIONAL_CHINESE -> when (direction) {
            "北" -> "北"
            "北北東" -> "東北偏北"
            "北東" -> "東北"
            "東北東" -> "東北偏東"
            "東" -> "東"
            "東南東" -> "東南偏東"
            "南東" -> "東南"
            "南南東" -> "東南偏南"
            "南" -> "南"
            "南南西" -> "西南偏南"
            "南西" -> "西南"
            "西南西" -> "西南偏西"
            "西" -> "西"
            "西北西" -> "西北偏西"
            "北西" -> "西北"
            "北北西" -> "西北偏北"
            else -> direction
        }
        AppLanguage.ENGLISH -> when (direction) {
            "北" -> "N"
            "北北東" -> "NNE"
            "北東" -> "NE"
            "東北東" -> "ENE"
            "東" -> "E"
            "東南東" -> "ESE"
            "南東" -> "SE"
            "南南東" -> "SSE"
            "南" -> "S"
            "南南西" -> "SSW"
            "南西" -> "SW"
            "西南西" -> "WSW"
            "西" -> "W"
            "西北西" -> "WNW"
            "北西" -> "NW"
            "北北西" -> "NNW"
            else -> direction
        }
        AppLanguage.HINDI -> when (direction) {
            "北" -> "N"
            "北北東" -> "NNE"
            "北東" -> "NE"
            "東北東" -> "ENE"
            "東" -> "E"
            "東南東" -> "ESE"
            "南東" -> "SE"
            "南南東" -> "SSE"
            "南" -> "S"
            "南南西" -> "SSW"
            "南西" -> "SW"
            "西南西" -> "WSW"
            "西" -> "W"
            "西北西" -> "WNW"
            "北西" -> "NW"
            "北北西" -> "NNW"
            else -> direction
        }
        AppLanguage.SPANISH, AppLanguage.FRENCH, AppLanguage.PORTUGUESE -> when (direction) {
            "北" -> "N"
            "北北東" -> "NNE"
            "北東" -> "NE"
            "東北東" -> "ENE"
            "東" -> "E"
            "東南東" -> "ESE"
            "南東" -> "SE"
            "南南東" -> "SSE"
            "南" -> "S"
            "南南西" -> "SSO"
            "南西" -> "SO"
            "西南西" -> "OSO"
            "西" -> "O"
            "西北西" -> "ONO"
            "北西" -> "NO"
            "北北西" -> "NNO"
            else -> direction
        }
        AppLanguage.RUSSIAN -> when (direction) {
            "北" -> "С"
            "北北東" -> "ССВ"
            "北東" -> "СВ"
            "東北東" -> "ВСВ"
            "東" -> "В"
            "東南東" -> "ВЮВ"
            "南東" -> "ЮВ"
            "南南東" -> "ЮЮВ"
            "南" -> "Ю"
            "南南西" -> "ЮЮЗ"
            "南西" -> "ЮЗ"
            "西南西" -> "ЗЮЗ"
            "西" -> "З"
            "西北西" -> "ЗСЗ"
            "北西" -> "СЗ"
            "北北西" -> "ССЗ"
            else -> direction
        }
        AppLanguage.VIETNAMESE -> when (direction) {
            "北" -> "B"
            "北北東" -> "BĐB"
            "北東" -> "ĐB"
            "東北東" -> "ĐĐB"
            "東" -> "Đ"
            "東南東" -> "ĐĐN"
            "南東" -> "ĐN"
            "南南東" -> "NĐN"
            "南" -> "N"
            "南南西" -> "NTN"
            "南西" -> "TN"
            "西南西" -> "TTN"
            "西" -> "T"
            "西北西" -> "TTB"
            "北西" -> "TB"
            "北北西" -> "BTB"
            else -> direction
        }
    }
}

/**
 * 角度（0〜360度）から16方位の多言語風向文字列を取得
 */
fun getLocalizedWindDirection(degree: Float, language: AppLanguage): String {
    val directionsJa = listOf(
        "北", "北北東", "北東", "東北東",
        "東", "東南東", "南東", "南南東",
        "南", "南南西", "南西", "西南西",
        "西", "西北西", "北西", "北北西"
    )
    val normalized = (degree % 360f + 360f) % 360f
    val index = (((normalized + 11.25f) % 360f) / 22.5f).toInt().coerceIn(0, 15)
    return getLocalizedWindDirection(directionsJa[index], language)
}

/**
 * 曜日の多言語双方向変換
 */
fun getLocalizedDayLabel(dayLabel: String, language: AppLanguage): String {
    val trimmed = dayLabel.trim().removeSuffix(".")
    val dayKey = when {
        trimmed.equals("Today", ignoreCase = true) || trimmed == "今日" || trimmed == "今天" || trimmed == "오늘" || trimmed.equals("Hoy", ignoreCase = true) || trimmed.equals("Aujourd'hui", ignoreCase = true) || trimmed.equals("Hoje", ignoreCase = true) || trimmed.equals("Сегодня", ignoreCase = true) || trimmed.equals("Hôm nay", ignoreCase = true) || trimmed.equals("Hom nay", ignoreCase = true) -> "TODAY"
        trimmed.equals("Tomorrow", ignoreCase = true) || trimmed == "明日" || trimmed == "明天" || trimmed == "내일" || trimmed.equals("Mañana", ignoreCase = true) || trimmed.equals("Manana", ignoreCase = true) || trimmed.equals("Demain", ignoreCase = true) || trimmed.equals("Amanhã", ignoreCase = true) || trimmed.equals("Amanha", ignoreCase = true) || trimmed.equals("Завтра", ignoreCase = true) || trimmed.equals("Ngày mai", ignoreCase = true) || trimmed.equals("Ngay mai", ignoreCase = true) -> "TOMORROW"
        trimmed.startsWith("Mon", ignoreCase = true) || trimmed.startsWith("月") || trimmed == "周一" || trimmed == "週一" || trimmed == "星期一" || trimmed == "禮拜一" || trimmed == "월" || trimmed == "월요일" || trimmed.startsWith("Lun", ignoreCase = true) || trimmed.startsWith("Seg", ignoreCase = true) || trimmed.equals("Пн", ignoreCase = true) || trimmed.startsWith("Пон", ignoreCase = true) || trimmed.equals("T2", ignoreCase = true) || trimmed.equals("Th 2", ignoreCase = true) || trimmed.equals("Thứ 2", ignoreCase = true) || trimmed.equals("Thứ hai", ignoreCase = true) -> "MON"
        trimmed.startsWith("Tue", ignoreCase = true) || trimmed.startsWith("火") || trimmed == "周二" || trimmed == "週二" || trimmed == "星期二" || trimmed == "禮拜二" || trimmed == "화" || trimmed == "화요일" || trimmed.startsWith("Mar", ignoreCase = true) || trimmed.startsWith("Ter", ignoreCase = true) || trimmed.equals("Вт", ignoreCase = true) || trimmed.startsWith("Вто", ignoreCase = true) || trimmed.equals("T3", ignoreCase = true) || trimmed.equals("Th 3", ignoreCase = true) || trimmed.equals("Thứ 3", ignoreCase = true) || trimmed.equals("Thứ ba", ignoreCase = true) -> "TUE"
        trimmed.startsWith("Wed", ignoreCase = true) || trimmed.startsWith("水") || trimmed == "周三" || trimmed == "週三" || trimmed == "星期三" || trimmed == "禮拜三" || trimmed == "수" || trimmed == "수요일" || trimmed.startsWith("Mié", ignoreCase = true) || trimmed.startsWith("Mie", ignoreCase = true) || trimmed.startsWith("Mer", ignoreCase = true) || trimmed.startsWith("Qua", ignoreCase = true) || trimmed.equals("Ср", ignoreCase = true) || trimmed.startsWith("Сре", ignoreCase = true) || trimmed.equals("T4", ignoreCase = true) || trimmed.equals("Th 4", ignoreCase = true) || trimmed.equals("Thứ 4", ignoreCase = true) || trimmed.equals("Thứ tư", ignoreCase = true) -> "WED"
        trimmed.startsWith("Thu", ignoreCase = true) || trimmed.startsWith("木") || trimmed == "周四" || trimmed == "週四" || trimmed == "星期四" || trimmed == "禮拜四" || trimmed == "목" || trimmed == "목요일" || trimmed.startsWith("Jue", ignoreCase = true) || trimmed.startsWith("Jeu", ignoreCase = true) || trimmed.startsWith("Qui", ignoreCase = true) || trimmed.equals("Чт", ignoreCase = true) || trimmed.startsWith("Чет", ignoreCase = true) || trimmed.equals("T5", ignoreCase = true) || trimmed.equals("Th 5", ignoreCase = true) || trimmed.equals("Thứ 5", ignoreCase = true) || trimmed.equals("Thứ năm", ignoreCase = true) -> "THU"
        trimmed.startsWith("Fri", ignoreCase = true) || trimmed.startsWith("金") || trimmed == "周五" || trimmed == "週五" || trimmed == "星期五" || trimmed == "禮拜五" || trimmed == "금" || trimmed == "금요일" || trimmed.startsWith("Vie", ignoreCase = true) || trimmed.startsWith("Ven", ignoreCase = true) || trimmed.startsWith("Sex", ignoreCase = true) || trimmed.equals("Пт", ignoreCase = true) || trimmed.startsWith("Пят", ignoreCase = true) || trimmed.equals("T6", ignoreCase = true) || trimmed.equals("Th 6", ignoreCase = true) || trimmed.equals("Thứ 6", ignoreCase = true) || trimmed.equals("Thứ sáu", ignoreCase = true) -> "FRI"
        trimmed.startsWith("Sat", ignoreCase = true) || trimmed.startsWith("土") || trimmed == "周六" || trimmed == "週六" || trimmed == "星期六" || trimmed == "禮拜六" || trimmed == "토" || trimmed == "토요일" || trimmed.startsWith("Sáb", ignoreCase = true) || trimmed.startsWith("Sab", ignoreCase = true) || trimmed.startsWith("Sam", ignoreCase = true) || trimmed.equals("Сб", ignoreCase = true) || trimmed.startsWith("Суб", ignoreCase = true) || trimmed.equals("T7", ignoreCase = true) || trimmed.equals("Th 7", ignoreCase = true) || trimmed.equals("Thứ 7", ignoreCase = true) || trimmed.equals("Thứ bảy", ignoreCase = true) -> "SAT"
        trimmed.startsWith("Sun", ignoreCase = true) || trimmed.startsWith("日") || trimmed == "周日" || trimmed == "週日" || trimmed == "星期日" || trimmed == "星期天" || trimmed == "周天" || trimmed == "週天" || trimmed == "禮拜天" || trimmed == "禮拜日" || trimmed == "일" || trimmed == "일요일" || trimmed.startsWith("Dom", ignoreCase = true) || trimmed.startsWith("Dim", ignoreCase = true) || trimmed.equals("Вс", ignoreCase = true) || trimmed.startsWith("Вос", ignoreCase = true) || trimmed.equals("CN", ignoreCase = true) || trimmed.equals("Chủ nhật", ignoreCase = true) -> "SUN"
        else -> null
    }

    if (dayKey == null) return dayLabel

    return when (language) {
        AppLanguage.JAPANESE -> when (dayKey) {
            "TODAY" -> "今日"
            "TOMORROW" -> "明日"
            "MON" -> "月"
            "TUE" -> "火"
            "WED" -> "水"
            "THU" -> "木"
            "FRI" -> "金"
            "SAT" -> "土"
            "SUN" -> "日"
            else -> dayLabel
        }
        AppLanguage.KOREAN -> when (dayKey) {
            "TODAY" -> "오늘"
            "TOMORROW" -> "내일"
            "MON" -> "월"
            "TUE" -> "화"
            "WED" -> "수"
            "THU" -> "목"
            "FRI" -> "금"
            "SAT" -> "토"
            "SUN" -> "일"
            else -> dayLabel
        }
        AppLanguage.SIMPLIFIED_CHINESE -> when (dayKey) {
            "TODAY" -> "今天"
            "TOMORROW" -> "明天"
            "MON" -> "周一"
            "TUE" -> "周二"
            "WED" -> "周三"
            "THU" -> "周四"
            "FRI" -> "周五"
            "SAT" -> "周六"
            "SUN" -> "周日"
            else -> dayLabel
        }
        AppLanguage.TRADITIONAL_CHINESE -> when (dayKey) {
            "TODAY" -> "今天"
            "TOMORROW" -> "明天"
            "MON" -> "週一"
            "TUE" -> "週二"
            "WED" -> "週三"
            "THU" -> "週四"
            "FRI" -> "週五"
            "SAT" -> "週六"
            "SUN" -> "週日"
            else -> dayLabel
        }
        AppLanguage.ENGLISH -> when (dayKey) {
            "TODAY" -> "Today"
            "TOMORROW" -> "Tomorrow"
            "MON" -> "Mon"
            "TUE" -> "Tue"
            "WED" -> "Wed"
            "THU" -> "Thu"
            "FRI" -> "Fri"
            "SAT" -> "Sat"
            "SUN" -> "Sun"
            else -> dayLabel
        }
        AppLanguage.HINDI -> when (dayKey) {
            "TODAY" -> "Today"
            "TOMORROW" -> "Tomorrow"
            "MON" -> "Mon"
            "TUE" -> "Tue"
            "WED" -> "Wed"
            "THU" -> "Thu"
            "FRI" -> "Fri"
            "SAT" -> "Sat"
            "SUN" -> "Sun"
            else -> dayLabel
        }
        AppLanguage.SPANISH -> when (dayKey) {
            "TODAY" -> "Hoy"
            "TOMORROW" -> "Mañana"
            "MON" -> "Lun"
            "TUE" -> "Mar"
            "WED" -> "Mié"
            "THU" -> "Jue"
            "FRI" -> "Vie"
            "SAT" -> "Sáb"
            "SUN" -> "Dom"
            else -> dayLabel
        }
        AppLanguage.FRENCH -> when (dayKey) {
            "TODAY" -> "Aujourd'hui"
            "TOMORROW" -> "Demain"
            "MON" -> "Lun"
            "TUE" -> "Mar"
            "WED" -> "Mer"
            "THU" -> "Jeu"
            "FRI" -> "Ven"
            "SAT" -> "Sam"
            "SUN" -> "Dim"
            else -> dayLabel
        }
        AppLanguage.PORTUGUESE -> when (dayKey) {
            "TODAY" -> "Hoje"
            "TOMORROW" -> "Amanhã"
            "MON" -> "Seg"
            "TUE" -> "Ter"
            "WED" -> "Qua"
            "THU" -> "Qui"
            "FRI" -> "Sex"
            "SAT" -> "Sáb"
            "SUN" -> "Dom"
            else -> dayLabel
        }
        AppLanguage.RUSSIAN -> when (dayKey) {
            "TODAY" -> "Сегодня"
            "TOMORROW" -> "Завтра"
            "MON" -> "Пн"
            "TUE" -> "Вт"
            "WED" -> "Ср"
            "THU" -> "Чт"
            "FRI" -> "Пт"
            "SAT" -> "Сб"
            "SUN" -> "Вс"
            else -> dayLabel
        }
        AppLanguage.VIETNAMESE -> when (dayKey) {
            "TODAY" -> "Hôm nay"
            "TOMORROW" -> "Ngày mai"
            "MON" -> "T2"
            "TUE" -> "T3"
            "WED" -> "T4"
            "THU" -> "T5"
            "FRI" -> "T6"
            "SAT" -> "T7"
            "SUN" -> "CN"
            else -> dayLabel
        }
    }
}

/**
 * 24時間予報などのタイムライン時間ラベル（「現在」「Now」「现在」等）の多言語変換
 */
fun getLocalizedTimeLabel(timeLabel: String, language: AppLanguage): String {
    val trimmed = timeLabel.trim()
    if (trimmed == "現在" || trimmed.equals("now", ignoreCase = true) || trimmed == "现在" || trimmed == "현재" || trimmed.equals("ahora", ignoreCase = true) || trimmed.equals("maintenant", ignoreCase = true) || trimmed.equals("agora", ignoreCase = true) || trimmed.equals("сейчас", ignoreCase = true) || trimmed.equals("hiện tại", ignoreCase = true) || trimmed.equals("hien tai", ignoreCase = true)) {
        return when (language) {
            AppLanguage.JAPANESE -> "現在"
            AppLanguage.KOREAN -> "현재"
            AppLanguage.SIMPLIFIED_CHINESE -> "现在"
            AppLanguage.TRADITIONAL_CHINESE -> "現在"
            AppLanguage.ENGLISH -> "Now"
            AppLanguage.HINDI -> "Now"
            AppLanguage.SPANISH -> "Ahora"
            AppLanguage.FRENCH -> "Maintenant"
            AppLanguage.PORTUGUESE -> "Agora"
            AppLanguage.RUSSIAN -> "Сейчас"
            AppLanguage.VIETNAMESE -> "Hiện tại"
        }
    }
    return timeLabel
}


fun WeatherCondition.getLocalizedLabel(language: AppLanguage): String {
    return when (language) {
        AppLanguage.JAPANESE -> label
        AppLanguage.KOREAN -> when (this) {
            WeatherCondition.CLEAR -> "맑음"
            WeatherCondition.FEW_CLOUDS -> "구름 조금"
            WeatherCondition.CLOUDY -> "흐림"
            WeatherCondition.RAIN -> "비"
            WeatherCondition.HEAVY_RAIN -> "강한 비"
            WeatherCondition.THUNDERSTORM -> "뇌우"
            WeatherCondition.SNOW -> "눈"
            WeatherCondition.FOG -> "안개"
        }
        AppLanguage.SIMPLIFIED_CHINESE -> when (this) {
            WeatherCondition.CLEAR -> "晴"
            WeatherCondition.FEW_CLOUDS -> "多云"
            WeatherCondition.CLOUDY -> "阴"
            WeatherCondition.RAIN -> "雨"
            WeatherCondition.HEAVY_RAIN -> "大雨"
            WeatherCondition.THUNDERSTORM -> "雷阵雨"
            WeatherCondition.SNOW -> "雪"
            WeatherCondition.FOG -> "雾"
        }
        AppLanguage.TRADITIONAL_CHINESE -> when (this) {
            WeatherCondition.CLEAR -> "晴"
            WeatherCondition.FEW_CLOUDS -> "多雲"
            WeatherCondition.CLOUDY -> "陰"
            WeatherCondition.RAIN -> "雨"
            WeatherCondition.HEAVY_RAIN -> "大雨"
            WeatherCondition.THUNDERSTORM -> "雷陣雨"
            WeatherCondition.SNOW -> "雪"
            WeatherCondition.FOG -> "霧"
        }
        AppLanguage.ENGLISH -> englishLabel
        AppLanguage.HINDI -> englishLabel
        AppLanguage.SPANISH -> when (this) {
            WeatherCondition.CLEAR -> "Despejado"
            WeatherCondition.FEW_CLOUDS -> "Parcialmente nublado"
            WeatherCondition.CLOUDY -> "Nublado"
            WeatherCondition.RAIN -> "Lluvia"
            WeatherCondition.HEAVY_RAIN -> "Lluvia intensa"
            WeatherCondition.THUNDERSTORM -> "Tormenta"
            WeatherCondition.SNOW -> "Nieve"
            WeatherCondition.FOG -> "Niebla"
        }
        AppLanguage.FRENCH -> when (this) {
            WeatherCondition.CLEAR -> "Dégagé"
            WeatherCondition.FEW_CLOUDS -> "Peu nuageux"
            WeatherCondition.CLOUDY -> "Nuageux"
            WeatherCondition.RAIN -> "Pluie"
            WeatherCondition.HEAVY_RAIN -> "Pluie forte"
            WeatherCondition.THUNDERSTORM -> "Orage"
            WeatherCondition.SNOW -> "Neige"
            WeatherCondition.FOG -> "Brouillard"
        }
        AppLanguage.PORTUGUESE -> when (this) {
            WeatherCondition.CLEAR -> "Céu limpo"
            WeatherCondition.FEW_CLOUDS -> "Parcialmente nublado"
            WeatherCondition.CLOUDY -> "Nublado"
            WeatherCondition.RAIN -> "Chuva"
            WeatherCondition.HEAVY_RAIN -> "Chuva forte"
            WeatherCondition.THUNDERSTORM -> "Tempestade"
            WeatherCondition.SNOW -> "Neve"
            WeatherCondition.FOG -> "Neblina"
        }
        AppLanguage.RUSSIAN -> when (this) {
            WeatherCondition.CLEAR -> "Ясно"
            WeatherCondition.FEW_CLOUDS -> "Переменная облачность"
            WeatherCondition.CLOUDY -> "Облачно"
            WeatherCondition.RAIN -> "Дождь"
            WeatherCondition.HEAVY_RAIN -> "Сильный дождь"
            WeatherCondition.THUNDERSTORM -> "Гроза"
            WeatherCondition.SNOW -> "Снег"
            WeatherCondition.FOG -> "Туман"
        }
        AppLanguage.VIETNAMESE -> when (this) {
            WeatherCondition.CLEAR -> "Quang đãng"
            WeatherCondition.FEW_CLOUDS -> "Ít mây"
            WeatherCondition.CLOUDY -> "Nhiều mây"
            WeatherCondition.RAIN -> "Mưa"
            WeatherCondition.HEAVY_RAIN -> "Mưa to"
            WeatherCondition.THUNDERSTORM -> "Giông bão"
            WeatherCondition.SNOW -> "Tuyết"
            WeatherCondition.FOG -> "Sương mù"
        }
    }
}

fun WeatherCondition.getLocalizedTagline(language: AppLanguage): String {
    return when (language) {
        AppLanguage.JAPANESE -> tagline
        AppLanguage.KOREAN -> when (this) {
            WeatherCondition.CLEAR -> "화창하고 맑은 하늘이 이어집니다"
            WeatherCondition.FEW_CLOUDS -> "부드러운 구름 사이로 햇살이 비칩니다"
            WeatherCondition.CLOUDY -> "구름이 많고 차분한 하늘입니다"
            WeatherCondition.RAIN -> "비가 내리고 있습니다. 외출 시 우산을 챙기세요"
            WeatherCondition.HEAVY_RAIN -> "강한 비가 내리고 있습니다. 이동 시 안전에 유의하세요"
            WeatherCondition.THUNDERSTORM -> "대기가 불안정합니다. 천둥·번개와 돌풍에 주의하세요"
            WeatherCondition.SNOW -> "눈이 내리고 있습니다. 따뜻하게 입고 미끄럼에 주의하세요"
            WeatherCondition.FOG -> "안개로 시야가 흐립니다. 운전 및 보행 시 주의하세요"
        }
        AppLanguage.SIMPLIFIED_CHINESE -> when (this) {
            WeatherCondition.CLEAR -> "晴空万里，阳光明媚"
            WeatherCondition.FEW_CLOUDS -> "柔和的云层间透出阳光"
            WeatherCondition.CLOUDY -> "厚云密布，气候宜人"
            WeatherCondition.RAIN -> "细雨绵绵，外出请携带雨具"
            WeatherCondition.HEAVY_RAIN -> "降雨明显，出行请注意安全"
            WeatherCondition.THUNDERSTORM -> "对流活跃，注意防范雷击与大风"
            WeatherCondition.SNOW -> "雪花飘落，注意防寒保暖"
            WeatherCondition.FOG -> "能见度较低，注意交通安全"
        }
        AppLanguage.TRADITIONAL_CHINESE -> when (this) {
            WeatherCondition.CLEAR -> "晴空萬里，陽光明媚"
            WeatherCondition.FEW_CLOUDS -> "柔和的雲層間透出陽光"
            WeatherCondition.CLOUDY -> "厚雲密佈，氣候宜人"
            WeatherCondition.RAIN -> "細雨綿綿，外出請攜帶雨具"
            WeatherCondition.HEAVY_RAIN -> "降雨劇烈，行路請注意安全"
            WeatherCondition.THUNDERSTORM -> "對流旺盛，注意防範雷擊與強風"
            WeatherCondition.SNOW -> "雪花飄落，注意防寒保暖"
            WeatherCondition.FOG -> "能見度較低，注意交通安全"
        }
        AppLanguage.ENGLISH -> when (this) {
            WeatherCondition.CLEAR -> "Clear skies and pleasant sunshine throughout the day"
            WeatherCondition.FEW_CLOUDS -> "Gentle rays of sunlight filtering through soft clouds"
            WeatherCondition.CLOUDY -> "Overcast skies with calm and mild weather ahead"
            WeatherCondition.RAIN -> "Gentle rain is falling across the area. Don't forget your umbrella"
            WeatherCondition.HEAVY_RAIN -> "Heavy rain is falling. Watch your step and travel safely"
            WeatherCondition.THUNDERSTORM -> "Unstable atmosphere. Watch out for sudden lightning and gusts"
            WeatherCondition.SNOW -> "Snow is falling gently. Bundle up and stay warm"
            WeatherCondition.FOG -> "Misty conditions with reduced visibility. Drive carefully"
        }
        AppLanguage.HINDI -> when (this) {
            WeatherCondition.CLEAR -> "Clear skies and pleasant sunshine throughout the day"
            WeatherCondition.FEW_CLOUDS -> "Gentle rays of sunlight filtering through soft clouds"
            WeatherCondition.CLOUDY -> "Overcast skies with calm and mild weather ahead"
            WeatherCondition.RAIN -> "Gentle rain is falling across the area. Don't forget your umbrella"
            WeatherCondition.HEAVY_RAIN -> "Heavy rain is falling. Watch your step and travel safely"
            WeatherCondition.THUNDERSTORM -> "Unstable atmosphere. Watch out for sudden lightning and gusts"
            WeatherCondition.SNOW -> "Snow is falling gently. Bundle up and stay warm"
            WeatherCondition.FOG -> "Misty conditions with reduced visibility. Drive carefully"
        }
        AppLanguage.SPANISH -> when (this) {
            WeatherCondition.CLEAR -> "Cielo despejado y sol agradable durante todo el día"
            WeatherCondition.FEW_CLOUDS -> "Suaves rayos de sol asoman entre nubes dispersas"
            WeatherCondition.CLOUDY -> "Cielo nublado con ambiente tranquilo y templado"
            WeatherCondition.RAIN -> "Llueve suavemente en la zona. No olvides el paraguas"
            WeatherCondition.HEAVY_RAIN -> "Llueve con intensidad. Extrema la precaución al desplazarte"
            WeatherCondition.THUNDERSTORM -> "Atmósfera inestable. Atención a rayos y ráfagas de viento"
            WeatherCondition.SNOW -> "Cae nieve suavemente. Abrígate bien y ten cuidado al caminar"
            WeatherCondition.FOG -> "Niebla con visibilidad reducida. Conduce con precaución"
        }
        AppLanguage.FRENCH -> when (this) {
            WeatherCondition.CLEAR -> "Ciel dégagé et beau soleil tout au long de la journée"
            WeatherCondition.FEW_CLOUDS -> "Doux rayons de soleil à travers quelques nuages"
            WeatherCondition.CLOUDY -> "Ciel couvert avec un temps calme et doux"
            WeatherCondition.RAIN -> "Pluie fine sur le secteur. N'oubliez pas votre parapluie"
            WeatherCondition.HEAVY_RAIN -> "Pluie soutenue. Soyez prudent lors de vos déplacements"
            WeatherCondition.THUNDERSTORM -> "Temps instable. Attention aux éclairs et aux rafales"
            WeatherCondition.SNOW -> "Chutes de neige légères. Couvrez-vous bien et soyez prudent"
            WeatherCondition.FOG -> "Brouillard réduisant la visibilité. Conduisez prudemment"
        }
        AppLanguage.PORTUGUESE -> when (this) {
            WeatherCondition.CLEAR -> "Céu limpo e sol agradável ao longo do dia"
            WeatherCondition.FEW_CLOUDS -> "Raios suaves de sol entre nuvens esparsas"
            WeatherCondition.CLOUDY -> "Céu nublado com clima calmo e ameno"
            WeatherCondition.RAIN -> "Chuva leve na região. Não esqueça o guarda-chuva"
            WeatherCondition.HEAVY_RAIN -> "Chuva forte no momento. Redobre a atenção ao se deslocar"
            WeatherCondition.THUNDERSTORM -> "Tempo instável. Atenção para raios e rajadas de vento"
            WeatherCondition.SNOW -> "Neve caindo suavemente. Agasalhe-se bem e tenha cuidado"
            WeatherCondition.FOG -> "Neblina com visibilidade reduzida. Dirija com atenção"
        }
        AppLanguage.RUSSIAN -> when (this) {
            WeatherCondition.CLEAR -> "Ясное небо и приятное солнце в течение всего дня"
            WeatherCondition.FEW_CLOUDS -> "Мягкие лучи солнца пробиваются сквозь лёгкие облака"
            WeatherCondition.CLOUDY -> "Пасмурное небо, спокойная и умеренная погода"
            WeatherCondition.RAIN -> "Идёт дождь. Не забудьте взять с собой зонт"
            WeatherCondition.HEAVY_RAIN -> "Идёт сильный дождь. Будьте осторожны в пути"
            WeatherCondition.THUNDERSTORM -> "Неустойчивая погода. Остерегайтесь грозы и порывов ветра"
            WeatherCondition.SNOW -> "Идёт снег. Одевайтесь теплее и будьте осторожны на дорогах"
            WeatherCondition.FOG -> "Туман и сниженная видимость. Будьте внимательны за рулём"
        }
        AppLanguage.VIETNAMESE -> when (this) {
            WeatherCondition.CLEAR -> "Trời quang mây tạnh, nắng đẹp dễ chịu suốt cả ngày"
            WeatherCondition.FEW_CLOUDS -> "Ánh nắng dịu nhẹ xen kẽ qua những đám mây mỏng"
            WeatherCondition.CLOUDY -> "Trời nhiều mây, thời tiết dịu mát và ổn định"
            WeatherCondition.RAIN -> "Đang có mưa. Đừng quên mang theo ô khi ra ngoài"
            WeatherCondition.HEAVY_RAIN -> "Đang có mưa to. Hãy cẩn thận khi di chuyển"
            WeatherCondition.THUNDERSTORM -> "Thời tiết bất ổn. Đề phòng sấm sét và gió giật mạnh"
            WeatherCondition.SNOW -> "Đang có tuyết rơi. Hãy giữ ấm và cẩn thận trơn trượt"
            WeatherCondition.FOG -> "Sương mù làm giảm tầm nhìn. Hãy lái xe cẩn thận"
        }
    }
}

/**
 * 主要都市の中国語辞書（簡体字・繁体字）
 */
object ChineseCityDictionary {
    private val jaToZhSimp = mapOf(
        "東京都" to "东京",
        "東京" to "东京",
        "大阪市" to "大阪",
        "大阪" to "大阪",
        "横浜市" to "横滨",
        "横浜" to "横滨",
        "名古屋市" to "名古屋",
        "名古屋" to "名古屋",
        "札幌市" to "札幌",
        "札幌" to "札幌",
        "福岡市" to "福冈",
        "福岡" to "福冈",
        "神戸市" to "神户",
        "神戸" to "神户",
        "京都市" to "京都",
        "京都" to "京都",
        "さいたま市" to "埼玉",
        "さいたま" to "埼玉",
        "埼玉" to "埼玉",
        "広島市" to "广岛",
        "広島" to "广岛",
        "仙台市" to "仙台",
        "仙台" to "仙台",
        "千葉市" to "千叶",
        "千葉" to "千叶",
        "北九州市" to "北九州",
        "川崎市" to "川崎",
        "静岡市" to "静冈",
        "静岡" to "静冈",
        "浜松市" to "滨松",
        "那覇市" to "那霸",
        "那覇" to "那霸",
        "沖縄" to "冲绳",
        "金沢市" to "金泽",
        "金沢" to "金泽",
        "長崎市" to "长崎",
        "長崎" to "长崎",
        "熊本市" to "熊本",
        "熊本" to "熊本",
        "鹿児島市" to "鹿儿岛",
        "鹿児島" to "鹿儿岛",
        "千代田区" to "千代田区",
        "新宿区" to "新宿区",
        "渋谷区" to "涩谷区",
        "港区" to "港区",
        "中央区" to "中央区",
        "勝浦市" to "胜浦市",
        "勝浦" to "胜浦"
    )

    private val enToZhSimp = mapOf(
        "Tokyo" to "东京",
        "Osaka" to "大阪",
        "Kyoto" to "京都",
        "Yokohama" to "横滨",
        "Nagoya" to "名古屋",
        "Sapporo" to "札幌",
        "Fukuoka" to "福冈",
        "Kobe" to "神户",
        "Hiroshima" to "广岛",
        "Sendai" to "仙台",
        "Chiba" to "千叶",
        "Naha" to "那霸",
        "Okinawa" to "冲绳",
        "Beijing" to "北京",
        "Shanghai" to "上海",
        "Guangzhou" to "广州",
        "Shenzhen" to "深圳",
        "Hong Kong" to "香港",
        "Taipei" to "台北",
        "Seoul" to "首尔",
        "London" to "伦敦",
        "Paris" to "巴黎",
        "New York" to "纽约",
        "Los Angeles" to "洛杉矶",
        "Singapore" to "新加坡",
        "Sydney" to "悉尼"
    )

    private val jaToZhTrad = mapOf(
        "東京都" to "東京",
        "東京" to "東京",
        "大阪市" to "大阪",
        "大阪" to "大阪",
        "横浜市" to "橫濱",
        "横浜" to "橫濱",
        "名古屋市" to "名古屋",
        "名古屋" to "名古屋",
        "札幌市" to "札幌",
        "札幌" to "札幌",
        "福岡市" to "福岡",
        "福岡" to "福岡",
        "神戸市" to "神戶",
        "神戸" to "神戶",
        "京都市" to "京都",
        "京都" to "京都",
        "さいたま市" to "埼玉",
        "さいたま" to "埼玉",
        "埼玉" to "埼玉",
        "広島市" to "廣島",
        "広島" to "廣島",
        "仙台市" to "仙台",
        "仙台" to "仙台",
        "千葉市" to "千葉",
        "千葉" to "千葉",
        "北九州市" to "北九州",
        "川崎市" to "川崎",
        "静岡市" to "靜岡",
        "静岡" to "靜岡",
        "浜松市" to "濱松",
        "那覇市" to "那霸",
        "那覇" to "那霸",
        "沖縄" to "沖繩",
        "金沢市" to "金澤",
        "金沢" to "金澤",
        "長崎市" to "長崎",
        "長崎" to "長崎",
        "熊本市" to "熊本",
        "熊本" to "熊本",
        "鹿児島市" to "鹿兒島",
        "鹿児島" to "鹿兒島",
        "千代田区" to "千代田區",
        "新宿区" to "新宿區",
        "渋谷区" to "澀谷區",
        "港区" to "港區",
        "中央区" to "中央區",
        "勝浦市" to "勝浦市",
        "勝浦" to "勝浦"
    )

    private val enToZhTrad = mapOf(
        "Tokyo" to "東京",
        "Osaka" to "大阪",
        "Kyoto" to "京都",
        "Yokohama" to "橫濱",
        "Nagoya" to "名古屋",
        "Sapporo" to "札幌",
        "Fukuoka" to "福岡",
        "Kobe" to "神戶",
        "Hiroshima" to "廣島",
        "Sendai" to "仙台",
        "Chiba" to "千葉",
        "Naha" to "那霸",
        "Okinawa" to "沖繩",
        "Beijing" to "北京",
        "Shanghai" to "上海",
        "Guangzhou" to "廣州",
        "Shenzhen" to "深圳",
        "Hong Kong" to "香港",
        "Taipei" to "臺北",
        "Seoul" to "首爾",
        "London" to "倫敦",
        "Paris" to "巴黎",
        "New York" to "紐約",
        "Los Angeles" to "洛杉磯",
        "Singapore" to "新加坡",
        "Sydney" to "雪梨"
    )

    fun translateToSimplified(nameJa: String, nameEn: String): String {
        return jaToZhSimp[nameJa]
            ?: enToZhSimp[nameEn]
            ?: jaToZhSimp[nameJa.removeSuffix("市").removeSuffix("区").removeSuffix("町").removeSuffix("村")]
            ?: if (nameJa.isNotBlank()) nameJa else nameEn
    }

    fun translateToTraditional(nameJa: String, nameEn: String): String {
        return jaToZhTrad[nameJa]
            ?: enToZhTrad[nameEn]
            ?: jaToZhTrad[nameJa.removeSuffix("市").removeSuffix("区").removeSuffix("町").removeSuffix("村")]
            ?: if (nameJa.isNotBlank()) nameJa else nameEn
    }
}

/**
 * 主要都市の韓国語辞書
 */
object KoreanCityDictionary {
    private val jaToKo = mapOf(
        "東京都" to "도쿄",
        "東京" to "도쿄",
        "大阪市" to "오사카",
        "大阪" to "오사카",
        "横浜市" to "요코하마",
        "横浜" to "요코하마",
        "名古屋市" to "나고야",
        "名古屋" to "나고야",
        "札幌市" to "삿포로",
        "札幌" to "삿포로",
        "福岡市" to "후쿠오카",
        "福岡" to "후쿠오카",
        "神戸市" to "고베",
        "神戸" to "고베",
        "京都市" to "교토",
        "京都" to "교토",
        "さいたま市" to "사이타마",
        "さいたま" to "사이타마",
        "埼玉" to "사이타마",
        "広島市" to "히로시마",
        "広島" to "히로시마",
        "仙台市" to "센다이",
        "仙台" to "센다이",
        "千葉市" to "지바",
        "千葉" to "지바",
        "北九州市" to "기타큐슈",
        "川崎市" to "가와사키",
        "静岡市" to "시즈오카",
        "静岡" to "시즈오카",
        "浜松市" to "하마마쓰",
        "那覇市" to "나하",
        "那覇" to "나하",
        "沖縄" to "오키나와",
        "金沢市" to "가나자와",
        "金沢" to "가나자와",
        "長崎市" to "나가사키",
        "長崎" to "나가사키",
        "熊本市" to "구마모토",
        "熊本" to "구마모토",
        "鹿児島市" to "가고시마",
        "鹿児島" to "가고시마",
        "千代田区" to "치요다구",
        "新宿区" to "신주쿠구",
        "渋谷区" to "시부야구",
        "港区" to "미나토구",
        "中央区" to "주오구",
        "勝浦市" to "가쓰우라",
        "勝浦" to "가쓰우라",
        "ソウル" to "서울",
        "釜山" to "부산",
        "仁川" to "인천",
        "大邱" to "대구",
        "大田" to "대전",
        "光州" to "광주",
        "蔚山" to "울산",
        "済州" to "제주",
        "水原" to "수원",
        "世宗" to "세종"
    )

    private val enToKo = mapOf(
        "Tokyo" to "도쿄",
        "Osaka" to "오사카",
        "Kyoto" to "교토",
        "Yokohama" to "요코하마",
        "Nagoya" to "나고야",
        "Sapporo" to "삿포로",
        "Fukuoka" to "후쿠오카",
        "Kobe" to "고베",
        "Saitama" to "사이타마",
        "Hiroshima" to "히로시마",
        "Sendai" to "센다이",
        "Chiba" to "지바",
        "Naha" to "나하",
        "Okinawa" to "오키나와",
        "Kanazawa" to "가나자와",
        "Nagasaki" to "나가사키",
        "Kumamoto" to "구마모토",
        "Kagoshima" to "가고시마",
        "Seoul" to "서울",
        "Busan" to "부산",
        "Incheon" to "인천",
        "Daegu" to "대구",
        "Daejeon" to "대전",
        "Gwangju" to "광주",
        "Ulsan" to "울산",
        "Suwon" to "수원",
        "Jeju" to "제주",
        "Jeju City" to "제주시",
        "Sejong" to "세종",
        "Seongnam" to "성남",
        "Goyang" to "고양",
        "Yongin" to "용인",
        "Changwon" to "창원",
        "Cheongju" to "청주",
        "Jeonju" to "전주",
        "Cheonan" to "천안",
        "Chuncheon" to "춘천",
        "Gangneung" to "강릉",
        "Pohang" to "포항",
        "Gyeongju" to "경주",
        "Yeosu" to "여수",
        "Beijing" to "베이징",
        "Shanghai" to "상하이",
        "Guangzhou" to "광저우",
        "Shenzhen" to "선전",
        "Hong Kong" to "홍콩",
        "Taipei" to "타이베이",
        "London" to "런던",
        "Paris" to "파리",
        "Berlin" to "베를린",
        "Rome" to "로마",
        "Madrid" to "마드리드",
        "New York" to "뉴욕",
        "Los Angeles" to "로스앤젤레스",
        "San Francisco" to "샌프란시스코",
        "Chicago" to "시카고",
        "Seattle" to "시애틀",
        "Honolulu" to "호놀룰루",
        "Singapore" to "싱가포르",
        "Bangkok" to "방콕",
        "Sydney" to "시드니",
        "Melbourne" to "멜버른",
        "Toronto" to "토론토",
        "Vancouver" to "밴쿠버",
        "Dubai" to "두바이"
    )

    private fun containsHangul(text: String): Boolean {
        return text.any { ch -> ch in '\uAC00'..'\uD7A3' || ch in '\u1100'..'\u11FF' || ch in '\u3130'..'\u318F' }
    }

    fun translateToKorean(nameJa: String, nameEn: String): String {
        if (containsHangul(nameJa)) return nameJa
        if (containsHangul(nameEn)) return nameEn
        return jaToKo[nameJa]
            ?: enToKo[nameEn]
            ?: jaToKo[nameJa.removeSuffix("市").removeSuffix("区").removeSuffix("町").removeSuffix("村")]
            ?: if (nameEn.isNotBlank()) nameEn else nameJa
    }
}

/**
 * 主要都市のスペイン語・フランス語・ポルトガル語辞書
 */
object EuropeanCityDictionary {
    private val enToEs = mapOf(
        "Tokyo" to "Tokio",
        "Kyoto" to "Kioto",
        "New York" to "Nueva York",
        "Los Angeles" to "Los Ángeles",
        "Philadelphia" to "Filadelfia",
        "New Orleans" to "Nueva Orleans",
        "Mexico City" to "Ciudad de México",
        "London" to "Londres",
        "Edinburgh" to "Edimburgo",
        "Dublin" to "Dublín",
        "Paris" to "París",
        "Marseille" to "Marsella",
        "Nice" to "Niza",
        "Bordeaux" to "Burdeos",
        "Strasbourg" to "Estrasburgo",
        "Berlin" to "Berlín",
        "Munich" to "Múnich",
        "Frankfurt" to "Fráncfort",
        "Cologne" to "Colonia",
        "Hamburg" to "Hamburgo",
        "Rome" to "Roma",
        "Milan" to "Milán",
        "Florence" to "Florencia",
        "Venice" to "Venecia",
        "Naples" to "Nápoles",
        "Turin" to "Turín",
        "Seville" to "Sevilla",
        "Lisbon" to "Lisboa",
        "Porto" to "Oporto",
        "Brussels" to "Bruselas",
        "Antwerp" to "Amberes",
        "Amsterdam" to "Ámsterdam",
        "Zurich" to "Zúrich",
        "Geneva" to "Ginebra",
        "Vienna" to "Viena",
        "Prague" to "Praga",
        "Warsaw" to "Varsovia",
        "Copenhagen" to "Copenhague",
        "Stockholm" to "Estocolmo",
        "Athens" to "Atenas",
        "Moscow" to "Moscú",
        "Saint Petersburg" to "San Petersburgo",
        "Istanbul" to "Estambul",
        "Cairo" to "El Cairo",
        "Beijing" to "Pekín",
        "Shanghai" to "Shanghái",
        "Taipei" to "Taipéi",
        "Seoul" to "Seúl",
        "Singapore" to "Singapur",
        "Sydney" to "Sídney",
        "Dubai" to "Dubái",
        "Sao Paulo" to "São Paulo"
    )

    private val jaToEs = mapOf(
        "東京都" to "Tokio",
        "東京" to "Tokio",
        "京都市" to "Kioto",
        "京都" to "Kioto",
        "大阪市" to "Osaka",
        "大阪" to "Osaka",
        "横浜市" to "Yokohama",
        "横浜" to "Yokohama",
        "名古屋市" to "Nagoya",
        "名古屋" to "Nagoya",
        "札幌市" to "Sapporo",
        "札幌" to "Sapporo",
        "福岡市" to "Fukuoka",
        "福岡" to "Fukuoka",
        "神戸市" to "Kobe",
        "神戸" to "Kobe",
        "広島市" to "Hiroshima",
        "広島" to "Hiroshima",
        "仙台市" to "Sendai",
        "仙台" to "Sendai",
        "那覇市" to "Naha",
        "那覇" to "Naha",
        "沖縄" to "Okinawa"
    )

    private val enToFr = mapOf(
        "Tokyo" to "Tokyo",
        "Kyoto" to "Kyoto",
        "New York" to "New York",
        "Philadelphia" to "Philadelphie",
        "New Orleans" to "La Nouvelle-Orléans",
        "Montreal" to "Montréal",
        "Quebec" to "Québec",
        "Mexico City" to "Mexico",
        "London" to "Londres",
        "Edinburgh" to "Édimbourg",
        "Paris" to "Paris",
        "Frankfurt" to "Francfort",
        "Hamburg" to "Hambourg",
        "Rome" to "Rome",
        "Venice" to "Venise",
        "Naples" to "Naples",
        "Seville" to "Séville",
        "Barcelona" to "Barcelone",
        "Lisbon" to "Lisbonne",
        "Brussels" to "Bruxelles",
        "Antwerp" to "Anvers",
        "Geneva" to "Genève",
        "Vienna" to "Vienne",
        "Warsaw" to "Varsovie",
        "Copenhagen" to "Copenhague",
        "Athens" to "Athènes",
        "Moscow" to "Moscou",
        "Saint Petersburg" to "Saint-Pétersbourg",
        "Cairo" to "Le Caire",
        "Beijing" to "Pékin",
        "Seoul" to "Séoul",
        "Singapore" to "Singapour",
        "Dubai" to "Dubaï",
        "Sao Paulo" to "São Paulo"
    )

    private val jaToFr = mapOf(
        "東京都" to "Tokyo",
        "東京" to "Tokyo",
        "京都市" to "Kyoto",
        "京都" to "Kyoto",
        "大阪市" to "Osaka",
        "大阪" to "Osaka",
        "横浜市" to "Yokohama",
        "横浜" to "Yokohama",
        "名古屋市" to "Nagoya",
        "名古屋" to "Nagoya",
        "札幌市" to "Sapporo",
        "札幌" to "Sapporo",
        "福岡市" to "Fukuoka",
        "福岡" to "Fukuoka",
        "神戸市" to "Kobe",
        "神戸" to "Kobe",
        "広島市" to "Hiroshima",
        "広島" to "Hiroshima",
        "仙台市" to "Sendai",
        "仙台" to "Sendai",
        "那覇市" to "Naha",
        "那覇" to "Naha",
        "沖縄" to "Okinawa"
    )

    private val enToPt = mapOf(
        "Tokyo" to "Tóquio",
        "Kyoto" to "Quioto",
        "New York" to "Nova York",
        "Philadelphia" to "Filadélfia",
        "New Orleans" to "Nova Orleans",
        "Mexico City" to "Cidade do México",
        "Sao Paulo" to "São Paulo",
        "Brasilia" to "Brasília",
        "London" to "Londres",
        "Edinburgh" to "Edimburgo",
        "Paris" to "Paris",
        "Marseille" to "Marselha",
        "Bordeaux" to "Bordéus",
        "Strasbourg" to "Estrasburgo",
        "Berlin" to "Berlim",
        "Munich" to "Munique",
        "Cologne" to "Colônia",
        "Hamburg" to "Hamburgo",
        "Rome" to "Roma",
        "Milan" to "Milão",
        "Florence" to "Florença",
        "Venice" to "Veneza",
        "Naples" to "Nápoles",
        "Turin" to "Turim",
        "Seville" to "Sevilha",
        "Lisbon" to "Lisboa",
        "Brussels" to "Bruxelas",
        "Antwerp" to "Antuérpia",
        "Amsterdam" to "Amsterdã",
        "Zurich" to "Zurique",
        "Geneva" to "Genebra",
        "Vienna" to "Viena",
        "Prague" to "Praga",
        "Warsaw" to "Varsóvia",
        "Copenhagen" to "Copenhague",
        "Stockholm" to "Estocolmo",
        "Athens" to "Atenas",
        "Moscow" to "Moscou",
        "Saint Petersburg" to "São Petersburgo",
        "Istanbul" to "Istambul",
        "Beijing" to "Pequim",
        "Shanghai" to "Xangai",
        "Taipei" to "Taipé",
        "Seoul" to "Seul",
        "Singapore" to "Singapura"
    )

    private val jaToPt = mapOf(
        "東京都" to "Tóquio",
        "東京" to "Tóquio",
        "京都市" to "Quioto",
        "京都" to "Quioto",
        "大阪市" to "Osaka",
        "大阪" to "Osaka",
        "横浜市" to "Yokohama",
        "横浜" to "Yokohama",
        "名古屋市" to "Nagoya",
        "名古屋" to "Nagoya",
        "札幌市" to "Sapporo",
        "札幌" to "Sapporo",
        "福岡市" to "Fukuoka",
        "福岡" to "Fukuoka",
        "神戸市" to "Kobe",
        "神戸" to "Kobe",
        "広島市" to "Hiroshima",
        "広島" to "Hiroshima",
        "仙台市" to "Sendai",
        "仙台" to "Sendai",
        "那覇市" to "Naha",
        "那覇" to "Naha",
        "沖縄" to "Okinawa"
    )

    private fun isLatinScript(text: String): Boolean {
        return text.isNotBlank() && text.none { ch ->
            ch in '\u3040'..'\u30FF' || // Hiragana & Katakana
            ch in '\u4E00'..'\u9FFF' || // CJK Unified Ideographs
            ch in '\uAC00'..'\uD7A3' || // Hangul Syllables
            ch in '\u1100'..'\u11FF' ||
            ch in '\u3130'..'\u318F'
        }
    }

    private fun translate(
        nameJa: String,
        nameEn: String,
        enMap: Map<String, String>,
        jaMap: Map<String, String>
    ): String {
        return enMap[nameEn]
            ?: jaMap[nameJa]
            ?: jaMap[nameJa.removeSuffix("市").removeSuffix("区").removeSuffix("町").removeSuffix("村")]
            ?: when {
                isLatinScript(nameJa) -> nameJa
                nameEn.isNotBlank() -> nameEn
                else -> nameJa
            }
    }

    fun translateToSpanish(nameJa: String, nameEn: String): String =
        translate(nameJa, nameEn, enToEs, jaToEs)

    fun translateToFrench(nameJa: String, nameEn: String): String =
        translate(nameJa, nameEn, enToFr, jaToFr)

    fun translateToPortuguese(nameJa: String, nameEn: String): String =
        translate(nameJa, nameEn, enToPt, jaToPt)
}

/**
 * 主要都市のロシア語辞書
 */
object RussianCityDictionary {
    private val jaToRu = mapOf(
        "東京都" to "Токио",
        "東京" to "Токио",
        "大阪市" to "Осака",
        "大阪" to "Осака",
        "横浜市" to "Иокогама",
        "横浜" to "Иокогама",
        "名古屋市" to "Нагоя",
        "名古屋" to "Нагоя",
        "札幌市" to "Саппоро",
        "札幌" to "Саппоро",
        "福岡市" to "Фукуока",
        "福岡" to "Фукуока",
        "神戸市" to "Кобе",
        "神戸" to "Кобе",
        "京都市" to "Киото",
        "京都" to "Киото",
        "さいたま市" to "Сайтама",
        "さいたま" to "Сайтама",
        "埼玉" to "Сайтама",
        "広島市" to "Хиросима",
        "広島" to "Хиросима",
        "仙台市" to "Сэндай",
        "仙台" to "Сэндай",
        "千葉市" to "Тиба",
        "千葉" to "Тиба",
        "那覇市" to "Наха",
        "那覇" to "Наха",
        "沖縄" to "Окинава",
        "金沢市" to "Канадзава",
        "金沢" to "Канадзава",
        "長崎市" to "Нагасаки",
        "長崎" to "Нагасаки",
        "熊本市" to "Кумамото",
        "熊本" to "Кумамото",
        "鹿児島市" to "Кагосима",
        "鹿児島" to "Кагосима",
        "千代田区" to "Тиёда",
        "新宿区" to "Синдзюку",
        "渋谷区" to "Сибуя",
        "港区" to "Минато",
        "中央区" to "Тюо",
        "モスクワ" to "Москва",
        "サンクトペテルブルク" to "Санкт-Петербург",
        "ウラジオストク" to "Владивосток",
        "ノヴォシビルスク" to "Новосибирск",
        "エカテリンブルク" to "Екатеринбург",
        "カザン" to "Казань",
        "ソチ" to "Сочи"
    )

    private val enToRu = mapOf(
        "Tokyo" to "Токио",
        "Osaka" to "Осака",
        "Kyoto" to "Киото",
        "Yokohama" to "Иокогама",
        "Nagoya" to "Нагоя",
        "Sapporo" to "Саппоро",
        "Fukuoka" to "Фукуока",
        "Kobe" to "Кобе",
        "Saitama" to "Сайтама",
        "Hiroshima" to "Хиросима",
        "Sendai" to "Сэндай",
        "Chiba" to "Тиба",
        "Naha" to "Наха",
        "Okinawa" to "Окинава",
        "Moscow" to "Москва",
        "Saint Petersburg" to "Санкт-Петербург",
        "Novosibirsk" to "Новосибирск",
        "Yekaterinburg" to "Екатеринбург",
        "Kazan" to "Казань",
        "Nizhny Novgorod" to "Нижний Новгород",
        "Vladivostok" to "Владивосток",
        "Sochi" to "Сочи",
        "Kaliningrad" to "Калининград",
        "Krasnoyarsk" to "Красноярск",
        "Samara" to "Самара",
        "Rostov-on-Don" to "Ростов-на-Дону",
        "Ufa" to "Уфа",
        "Omsk" to "Омск",
        "Chelyabinsk" to "Челябинск",
        "Krasnodar" to "Краснодар",
        "Irkutsk" to "Иркутск",
        "Khabarovsk" to "Хабаровск",
        "London" to "Лондон",
        "Paris" to "Париж",
        "Berlin" to "Берлин",
        "Munich" to "Мюнхен",
        "Rome" to "Рим",
        "Milan" to "Милан",
        "Madrid" to "Мадрид",
        "Barcelona" to "Барселона",
        "Lisbon" to "Лиссабон",
        "Amsterdam" to "Амстердам",
        "Brussels" to "Брюссель",
        "Vienna" to "Вена",
        "Prague" to "Прага",
        "Warsaw" to "Варшава",
        "Stockholm" to "Стокгольм",
        "Helsinki" to "Хельсинки",
        "Athens" to "Афины",
        "Istanbul" to "Стамбул",
        "New York" to "Нью-Йорк",
        "Los Angeles" to "Лос-Анджелес",
        "San Francisco" to "Сан-Франциско",
        "Chicago" to "Чикаго",
        "Miami" to "Майами",
        "Seattle" to "Сиэтл",
        "Toronto" to "Торонто",
        "Vancouver" to "Ванкувер",
        "Beijing" to "Пекин",
        "Shanghai" to "Шанхай",
        "Hong Kong" to "Гонконг",
        "Taipei" to "Тайбэй",
        "Seoul" to "Сеул",
        "Busan" to "Пусан",
        "Singapore" to "Сингапур",
        "Bangkok" to "Бангкок",
        "Dubai" to "Дубай",
        "Sydney" to "Сидней",
        "Melbourne" to "Мельбурн",
        "Cairo" to "Каир",
        "Mexico City" to "Мехико",
        "Sao Paulo" to "Сан-Паулу"
    )

    private fun containsCyrillic(text: String): Boolean =
        text.any { ch -> ch in '\u0400'..'\u04FF' }

    fun translateToRussian(nameJa: String, nameEn: String): String {
        if (containsCyrillic(nameJa)) return nameJa
        if (containsCyrillic(nameEn)) return nameEn
        return jaToRu[nameJa]
            ?: enToRu[nameEn]
            ?: jaToRu[nameJa.removeSuffix("市").removeSuffix("区").removeSuffix("町").removeSuffix("村")]
            ?: if (nameEn.isNotBlank()) nameEn else nameJa
    }
}

/**
 * 主要都市のベトナム語辞書
 */
object VietnameseCityDictionary {
    private val jaToVi = mapOf(
        "東京都" to "Tokyo",
        "東京" to "Tokyo",
        "大阪市" to "Osaka",
        "大阪" to "Osaka",
        "京都市" to "Kyoto",
        "京都" to "Kyoto",
        "横浜市" to "Yokohama",
        "横浜" to "Yokohama",
        "名古屋市" to "Nagoya",
        "名古屋" to "Nagoya",
        "札幌市" to "Sapporo",
        "札幌" to "Sapporo",
        "福岡市" to "Fukuoka",
        "福岡" to "Fukuoka",
        "神戸市" to "Kobe",
        "神戸" to "Kobe",
        "広島市" to "Hiroshima",
        "広島" to "Hiroshima",
        "仙台市" to "Sendai",
        "仙台" to "Sendai",
        "那覇市" to "Naha",
        "那覇" to "Naha",
        "沖縄" to "Okinawa",
        "ハノイ" to "Hà Nội",
        "ホーチミン" to "TP. Hồ Chí Minh",
        "ホーチミン市" to "TP. Hồ Chí Minh",
        "ダナン" to "Đà Nẵng",
        "ハイフォン" to "Hải Phòng",
        "カントー" to "Cần Thơ",
        "フエ" to "Huế",
        "ニャチャン" to "Nha Trang",
        "ダラット" to "Đà Lạt",
        "ブンタウ" to "Vũng Tàu",
        "フーコック" to "Phú Quốc"
    )

    private val enToVi = mapOf(
        "Hanoi" to "Hà Nội",
        "Ho Chi Minh City" to "TP. Hồ Chí Minh",
        "Saigon" to "TP. Hồ Chí Minh",
        "Da Nang" to "Đà Nẵng",
        "Hai Phong" to "Hải Phòng",
        "Haiphong" to "Hải Phòng",
        "Can Tho" to "Cần Thơ",
        "Hue" to "Huế",
        "Nha Trang" to "Nha Trang",
        "Da Lat" to "Đà Lạt",
        "Dalat" to "Đà Lạt",
        "Vung Tau" to "Vũng Tàu",
        "Phu Quoc" to "Phú Quốc",
        "Beijing" to "Bắc Kinh",
        "Shanghai" to "Thượng Hải",
        "Guangzhou" to "Quảng Châu",
        "Shenzhen" to "Thâm Quyến",
        "Hong Kong" to "Hồng Kông",
        "Taipei" to "Đài Bắc",
        "London" to "Luân Đôn",
        "Moscow" to "Mát-xcơ-va",
        "Saint Petersburg" to "Xanh Pê-téc-bua",
        "Rome" to "Rô-ma",
        "Athens" to "A-ten"
    )

    private fun isVietnameseOrLatin(text: String): Boolean {
        return text.isNotBlank() && text.none { ch ->
            ch in '\u3040'..'\u30FF' ||
            ch in '\u4E00'..'\u9FFF' ||
            ch in '\uAC00'..'\uD7A3' ||
            ch in '\u0400'..'\u04FF'
        }
    }

    fun translateToVietnamese(nameJa: String, nameEn: String): String {
        return enToVi[nameEn]
            ?: jaToVi[nameJa]
            ?: jaToVi[nameJa.removeSuffix("市").removeSuffix("区").removeSuffix("町").removeSuffix("村")]
            ?: when {
                isVietnameseOrLatin(nameJa) -> nameJa
                nameEn.isNotBlank() -> nameEn
                else -> nameJa
            }
    }
}

fun City.localizedName(language: AppLanguage): String {
    return when (language) {
        AppLanguage.JAPANESE -> name
        AppLanguage.KOREAN -> KoreanCityDictionary.translateToKorean(name, nameEn)
        AppLanguage.SIMPLIFIED_CHINESE -> ChineseCityDictionary.translateToSimplified(name, nameEn)
        AppLanguage.TRADITIONAL_CHINESE -> ChineseCityDictionary.translateToTraditional(name, nameEn)
        AppLanguage.ENGLISH -> if (nameEn.isNotBlank()) nameEn else name
        AppLanguage.HINDI -> if (nameEn.isNotBlank()) nameEn else name
        AppLanguage.SPANISH -> EuropeanCityDictionary.translateToSpanish(name, nameEn)
        AppLanguage.FRENCH -> EuropeanCityDictionary.translateToFrench(name, nameEn)
        AppLanguage.PORTUGUESE -> EuropeanCityDictionary.translateToPortuguese(name, nameEn)
        AppLanguage.RUSSIAN -> RussianCityDictionary.translateToRussian(name, nameEn)
        AppLanguage.VIETNAMESE -> VietnameseCityDictionary.translateToVietnamese(name, nameEn)
    }
}

fun AppLanguage.getDisplayNameIn(language: AppLanguage): String = when (this) {
    AppLanguage.JAPANESE -> when (language) {
        AppLanguage.JAPANESE -> "日本語"
        AppLanguage.KOREAN -> "일본어"
        AppLanguage.ENGLISH -> "Japanese"
        AppLanguage.HINDI -> "Japanese"
        AppLanguage.SIMPLIFIED_CHINESE -> "日语"
        AppLanguage.TRADITIONAL_CHINESE -> "日語"
        AppLanguage.SPANISH -> "Japonés"
        AppLanguage.FRENCH -> "Japonais"
        AppLanguage.PORTUGUESE -> "Japonês"
        AppLanguage.RUSSIAN -> "Японский"
        AppLanguage.VIETNAMESE -> "Tiếng Nhật"
    }
    AppLanguage.KOREAN -> when (language) {
        AppLanguage.JAPANESE -> "韓国語"
        AppLanguage.KOREAN -> "한국어"
        AppLanguage.ENGLISH -> "Korean"
        AppLanguage.HINDI -> "Korean"
        AppLanguage.SIMPLIFIED_CHINESE -> "韩语"
        AppLanguage.TRADITIONAL_CHINESE -> "韓語"
        AppLanguage.SPANISH -> "Coreano"
        AppLanguage.FRENCH -> "Coréen"
        AppLanguage.PORTUGUESE -> "Coreano"
        AppLanguage.RUSSIAN -> "Корейский"
        AppLanguage.VIETNAMESE -> "Tiếng Hàn"
    }
    AppLanguage.ENGLISH -> when (language) {
        AppLanguage.JAPANESE -> "English"
        AppLanguage.KOREAN -> "영어 (English)"
        AppLanguage.ENGLISH -> "English"
        AppLanguage.HINDI -> "English"
        AppLanguage.SIMPLIFIED_CHINESE -> "英语 (English)"
        AppLanguage.TRADITIONAL_CHINESE -> "英語 (English)"
        AppLanguage.SPANISH -> "Inglés"
        AppLanguage.FRENCH -> "Anglais"
        AppLanguage.PORTUGUESE -> "Inglês"
        AppLanguage.RUSSIAN -> "Английский"
        AppLanguage.VIETNAMESE -> "Tiếng Anh"
    }
    AppLanguage.HINDI -> when (language) {
        AppLanguage.JAPANESE -> "ヒンディー語"
        AppLanguage.KOREAN -> "힌디어"
        AppLanguage.ENGLISH -> "Hindi"
        AppLanguage.HINDI -> "हिन्दी"
        AppLanguage.SIMPLIFIED_CHINESE -> "印地语"
        AppLanguage.TRADITIONAL_CHINESE -> "印地語"
        AppLanguage.SPANISH -> "Hindi"
        AppLanguage.FRENCH -> "Hindi"
        AppLanguage.PORTUGUESE -> "Hindi"
        AppLanguage.RUSSIAN -> "Хинди"
        AppLanguage.VIETNAMESE -> "Tiếng Hindi"
    }
    AppLanguage.SIMPLIFIED_CHINESE -> when (language) {
        AppLanguage.JAPANESE -> "中国語 (簡体字)"
        AppLanguage.KOREAN -> "중국어 (간체)"
        AppLanguage.ENGLISH -> "Chinese (Simplified)"
        AppLanguage.HINDI -> "Chinese (Simplified)"
        AppLanguage.SIMPLIFIED_CHINESE -> "简体中文"
        AppLanguage.TRADITIONAL_CHINESE -> "簡體中文"
        AppLanguage.SPANISH -> "Chino (simplificado)"
        AppLanguage.FRENCH -> "Chinois (simplifié)"
        AppLanguage.PORTUGUESE -> "Chinês (simplificado)"
        AppLanguage.RUSSIAN -> "Китайский (упрощённый)"
        AppLanguage.VIETNAMESE -> "Tiếng Trung (Giản thể)"
    }
    AppLanguage.TRADITIONAL_CHINESE -> when (language) {
        AppLanguage.JAPANESE -> "中国語 (繁体字)"
        AppLanguage.KOREAN -> "중국어 (번체)"
        AppLanguage.ENGLISH -> "Chinese (Traditional)"
        AppLanguage.HINDI -> "Chinese (Traditional)"
        AppLanguage.SIMPLIFIED_CHINESE -> "繁体中文"
        AppLanguage.TRADITIONAL_CHINESE -> "繁體中文"
        AppLanguage.SPANISH -> "Chino (tradicional)"
        AppLanguage.FRENCH -> "Chinois (traditionnel)"
        AppLanguage.PORTUGUESE -> "Chinês (tradicional)"
        AppLanguage.RUSSIAN -> "Китайский (традиционный)"
        AppLanguage.VIETNAMESE -> "Tiếng Trung (Phồn thể)"
    }
    AppLanguage.SPANISH -> when (language) {
        AppLanguage.JAPANESE -> "スペイン語"
        AppLanguage.KOREAN -> "스페인어"
        AppLanguage.ENGLISH -> "Spanish"
        AppLanguage.HINDI -> "Spanish"
        AppLanguage.SIMPLIFIED_CHINESE -> "西班牙语"
        AppLanguage.TRADITIONAL_CHINESE -> "西班牙語"
        AppLanguage.SPANISH -> "Español"
        AppLanguage.FRENCH -> "Espagnol"
        AppLanguage.PORTUGUESE -> "Espanhol"
        AppLanguage.RUSSIAN -> "Испанский"
        AppLanguage.VIETNAMESE -> "Tiếng Tây Ban Nha"
    }
    AppLanguage.FRENCH -> when (language) {
        AppLanguage.JAPANESE -> "フランス語"
        AppLanguage.KOREAN -> "프랑스어"
        AppLanguage.ENGLISH -> "French"
        AppLanguage.HINDI -> "French"
        AppLanguage.SIMPLIFIED_CHINESE -> "法语"
        AppLanguage.TRADITIONAL_CHINESE -> "法語"
        AppLanguage.SPANISH -> "Francés"
        AppLanguage.FRENCH -> "Français"
        AppLanguage.PORTUGUESE -> "Francês"
        AppLanguage.RUSSIAN -> "Французский"
        AppLanguage.VIETNAMESE -> "Tiếng Pháp"
    }
    AppLanguage.PORTUGUESE -> when (language) {
        AppLanguage.JAPANESE -> "ポルトガル語"
        AppLanguage.KOREAN -> "포르투갈어"
        AppLanguage.ENGLISH -> "Portuguese"
        AppLanguage.HINDI -> "Portuguese"
        AppLanguage.SIMPLIFIED_CHINESE -> "葡萄牙语"
        AppLanguage.TRADITIONAL_CHINESE -> "葡萄牙語"
        AppLanguage.SPANISH -> "Portugués"
        AppLanguage.FRENCH -> "Portugais"
        AppLanguage.PORTUGUESE -> "Português"
        AppLanguage.RUSSIAN -> "Португальский"
        AppLanguage.VIETNAMESE -> "Tiếng Bồ Đào Nha"
    }
    AppLanguage.RUSSIAN -> when (language) {
        AppLanguage.JAPANESE -> "ロシア語"
        AppLanguage.KOREAN -> "러시아어"
        AppLanguage.ENGLISH -> "Russian"
        AppLanguage.HINDI -> "Russian"
        AppLanguage.SIMPLIFIED_CHINESE -> "俄语"
        AppLanguage.TRADITIONAL_CHINESE -> "俄語"
        AppLanguage.SPANISH -> "Ruso"
        AppLanguage.FRENCH -> "Russe"
        AppLanguage.PORTUGUESE -> "Russo"
        AppLanguage.RUSSIAN -> "Русский"
        AppLanguage.VIETNAMESE -> "Tiếng Nga"
    }
    AppLanguage.VIETNAMESE -> when (language) {
        AppLanguage.JAPANESE -> "ベトナム語"
        AppLanguage.KOREAN -> "베트남어"
        AppLanguage.ENGLISH -> "Vietnamese"
        AppLanguage.HINDI -> "Vietnamese"
        AppLanguage.SIMPLIFIED_CHINESE -> "越南语"
        AppLanguage.TRADITIONAL_CHINESE -> "越南語"
        AppLanguage.SPANISH -> "Vietnamita"
        AppLanguage.FRENCH -> "Vietnamien"
        AppLanguage.PORTUGUESE -> "Vietnamita"
        AppLanguage.RUSSIAN -> "Вьетнамский"
        AppLanguage.VIETNAMESE -> "Tiếng Việt"
    }
}

