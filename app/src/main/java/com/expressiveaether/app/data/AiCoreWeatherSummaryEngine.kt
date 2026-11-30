package com.expressiveaether.app.data

import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import com.google.mlkit.genai.common.DownloadStatus
import com.google.mlkit.genai.common.FeatureStatus
import com.google.mlkit.genai.prompt.Generation
import com.google.mlkit.genai.prompt.TextPart
import com.google.mlkit.genai.prompt.generateContentRequest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.math.abs

enum class AiSummarySource {
    AICORE_GEMINI_NANO,
    ON_DEVICE_FALLBACK
}

/**
 * 端末が Android AICore（Gemini Nano / ML Kit GenAI Prompt API）に対応しているかの判定結果。
 */
enum class AiCoreDeviceSupport {
    CHECKING,
    AVAILABLE,
    DOWNLOADABLE,
    DOWNLOADING,
    UNAVAILABLE;

    val isSupported: Boolean
        get() = this == AVAILABLE || this == DOWNLOADABLE || this == DOWNLOADING
}

data class AiCoreCompatibilityResult(
    val support: AiCoreDeviceSupport,
    val hasAiCorePackage: Boolean,
    val deviceModel: String = Build.MODEL ?: "Android"
)

sealed interface AiCoreSummaryState {
    data object Idle : AiCoreSummaryState
    data object Checking : AiCoreSummaryState
    data object Generating : AiCoreSummaryState
    data class DownloadRequired(
        val fallbackSummary: String,
        val fallbackOutfit: String = ""
    ) : AiCoreSummaryState
    data class Downloading(
        val bytesDownloaded: Long,
        val fallbackSummary: String,
        val fallbackOutfit: String = ""
    ) : AiCoreSummaryState
    data class Ready(
        val summary: String,
        val source: AiSummarySource,
        val generatedAtMillis: Long = System.currentTimeMillis(),
        val outfitSuggestion: String = ""
    ) : AiCoreSummaryState
}

/**
 * Android AICore（Gemini Nano / ML Kit GenAI Prompt API）を使用して
 * オンデバイスで天気サマリーを生成するエンジン。
 *
 * - AICore 対応端末（Pixel 8/9/10・Galaxy S24/S25/S26 等）では完全オンデバイスの
 *   Gemini Nano 推論を実行（プライバシー保護・API課金ゼロ・オフライン動作）。
 * - Gemini Nano モデル未ダウンロード時はアプリ内からそのままダウンロード可能。
 * - AICore 非対応端末やエミュレータ、API 24〜25 では高品質なオンデバイス要約へ自動フォールバック。
 */
object AiCoreWeatherSummaryEngine {
    private const val TAG = "AiCoreWeatherSummary"
    private const val CACHE_TTL_MS = 30 * 60 * 1000L
    private const val MAX_CACHE_ENTRIES = 16
    private const val INFERENCE_TIMEOUT_MS = 18_000L

    private data class CachedSummary(
        val summary: String,
        val outfitSuggestion: String,
        val source: AiSummarySource,
        val createdAtMillis: Long
    )

    internal data class ParsedAiWeatherAdvice(
        val summary: String,
        val outfitSuggestion: String
    )

    private val cacheLock = Any()
    private val summaryCache = object : LinkedHashMap<String, CachedSummary>(20, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, CachedSummary>?): Boolean {
            return size > MAX_CACHE_ENTRIES
        }
    }

    internal fun buildCacheKey(
        weather: WeatherData,
        language: AppLanguage,
        temperatureUnit: TemperatureUnit,
        windSpeedUnit: WindSpeedUnit
    ): String {
        val rainTag = weather.precipitationNowcast?.status?.name ?: "NONE"
        val alertTag = weather.jmaWarnings.size + weather.globalAlerts.size
        val nextRainProb = weather.hourlyForecast.take(6).maxOfOrNull { it.precipProb } ?: 0
        val yTag = weather.yesterdayWeather?.let { "${it.condition.name}:${it.maxTempC}/${it.minTempC}" } ?: "NO_Y"
        val tTag = weather.dailyForecast.getOrNull(1)?.let { "${it.condition.name}:${it.maxTempC}/${it.minTempC}:${it.precipProb}" } ?: "NO_T"
        return "${weather.city.id}|${language.code}|${temperatureUnit.name}|${windSpeedUnit.id}|" +
            "${weather.condition.name}|${weather.currentTempC}|${weather.maxTempC}|${weather.minTempC}|" +
            "${weather.isDay}|$rainTag|$nextRainProb|$alertTag|$yTag|$tTag"
    }

    fun getCachedReadyState(
        weather: WeatherData,
        language: AppLanguage,
        temperatureUnit: TemperatureUnit,
        windSpeedUnit: WindSpeedUnit
    ): AiCoreSummaryState.Ready? {
        val key = buildCacheKey(weather, language, temperatureUnit, windSpeedUnit)
        val now = System.currentTimeMillis()
        synchronized(cacheLock) {
            val hit = summaryCache[key] ?: return null
            if (now - hit.createdAtMillis > CACHE_TTL_MS) {
                summaryCache.remove(key)
                return null
            }
            return AiCoreSummaryState.Ready(
                summary = hit.summary,
                source = hit.source,
                generatedAtMillis = hit.createdAtMillis,
                outfitSuggestion = hit.outfitSuggestion
            )
        }
    }

    fun clearCache() {
        synchronized(cacheLock) {
            summaryCache.clear()
        }
    }

    internal fun mapFeatureStatus(status: Int): AiCoreDeviceSupport = when (status) {
        FeatureStatus.AVAILABLE -> AiCoreDeviceSupport.AVAILABLE
        FeatureStatus.DOWNLOADABLE -> AiCoreDeviceSupport.DOWNLOADABLE
        FeatureStatus.DOWNLOADING -> AiCoreDeviceSupport.DOWNLOADING
        else -> AiCoreDeviceSupport.UNAVAILABLE
    }

    fun hasAiCorePackage(context: Context): Boolean {
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                context.packageManager.getPackageInfo(
                    "com.google.android.aicore",
                    PackageManager.PackageInfoFlags.of(0)
                )
            } else {
                @Suppress("DEPRECATION")
                context.packageManager.getPackageInfo("com.google.android.aicore", 0)
            }
            true
        } catch (_: Throwable) {
            false
        }
    }

    /**
     * 実行中の端末が Android AICore（Gemini Nano Prompt API）の適用機種かを実測判定する。
     */
    suspend fun checkDeviceCompatibility(context: Context): AiCoreCompatibilityResult = withContext(Dispatchers.IO) {
        val modelName = Build.MODEL?.takeIf { it.isNotBlank() } ?: "Android"
        val hasPkg = hasAiCorePackage(context)
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) {
            return@withContext AiCoreCompatibilityResult(
                support = AiCoreDeviceSupport.UNAVAILABLE,
                hasAiCorePackage = hasPkg,
                deviceModel = modelName
            )
        }
        val status = try {
            val client = Generation.getClient()
            withTimeoutOrNull(10_000L) { client.checkStatus() } ?: FeatureStatus.UNAVAILABLE
        } catch (t: Throwable) {
            Log.w(TAG, "AICore compatibility check failed: ${t.javaClass.name}: ${t.message}", t)
            FeatureStatus.UNAVAILABLE
        }
        AiCoreCompatibilityResult(
            support = mapFeatureStatus(status),
            hasAiCorePackage = hasPkg,
            deviceModel = modelName
        )
    }

    /**
     * 天気サマリー生成フロー（チェック → 必要なら AICore Gemini Nano 推論 → 結果をキャッシュ返却）。
     */
    fun observeSummaryGeneration(
        weather: WeatherData,
        language: AppLanguage,
        temperatureUnit: TemperatureUnit,
        windSpeedUnit: WindSpeedUnit,
        forceRefresh: Boolean = false
    ): Flow<AiCoreSummaryState> = flow {
        val cacheKey = buildCacheKey(weather, language, temperatureUnit, windSpeedUnit)
        if (!forceRefresh) {
            getCachedReadyState(weather, language, temperatureUnit, windSpeedUnit)?.let { cached ->
                emit(cached)
                return@flow
            }
        }

        val fallback = buildOnDeviceFallbackSummary(weather, language, temperatureUnit, windSpeedUnit)
        val fallbackOutfit = buildOnDeviceOutfitSuggestion(weather, language)

        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) {
            cacheAndEmitFallback(cacheKey, fallback, fallbackOutfit) { emit(it) }
            return@flow
        }

        emit(AiCoreSummaryState.Checking)

        val model = try {
            Generation.getClient()
        } catch (t: Throwable) {
            Log.w(TAG, "AICore client unavailable: ${t.javaClass.name}: ${t.message}", t)
            cacheAndEmitFallback(cacheKey, fallback, fallbackOutfit) { emit(it) }
            return@flow
        }

        val status = try {
            withTimeoutOrNull(10_000L) { model.checkStatus() } ?: FeatureStatus.UNAVAILABLE
        } catch (t: Throwable) {
            Log.w(TAG, "AICore checkStatus failed: ${t.javaClass.name}: ${t.message}", t)
            FeatureStatus.UNAVAILABLE
        }

        when (status) {
            FeatureStatus.AVAILABLE -> {
                emit(AiCoreSummaryState.Generating)
                val prompt = buildWeatherPrompt(weather, language, temperatureUnit, windSpeedUnit)
                val parsed = runGeminiNanoInference(model, prompt, fallbackOutfit)
                if (parsed != null) {
                    val ready = AiCoreSummaryState.Ready(
                        summary = parsed.summary,
                        source = AiSummarySource.AICORE_GEMINI_NANO,
                        outfitSuggestion = parsed.outfitSuggestion
                    )
                    putCache(cacheKey, ready)
                    emit(ready)
                } else {
                    cacheAndEmitFallback(cacheKey, fallback, fallbackOutfit) { emit(it) }
                }
            }
            FeatureStatus.DOWNLOADABLE -> {
                emit(AiCoreSummaryState.DownloadRequired(fallbackSummary = fallback, fallbackOutfit = fallbackOutfit))
            }
            FeatureStatus.DOWNLOADING -> {
                emit(AiCoreSummaryState.Downloading(bytesDownloaded = 0L, fallbackSummary = fallback, fallbackOutfit = fallbackOutfit))
            }
            else -> {
                cacheAndEmitFallback(cacheKey, fallback, fallbackOutfit) { emit(it) }
            }
        }
    }.flowOn(Dispatchers.IO)

    /**
     * AICore Gemini Nano モデルを端末へダウンロードし、完了後にそのまま天気サマリー＆服装サジェストを生成する。
     */
    fun downloadModelAndGenerate(
        weather: WeatherData,
        language: AppLanguage,
        temperatureUnit: TemperatureUnit,
        windSpeedUnit: WindSpeedUnit
    ): Flow<AiCoreSummaryState> = flow {
        val cacheKey = buildCacheKey(weather, language, temperatureUnit, windSpeedUnit)
        val fallback = buildOnDeviceFallbackSummary(weather, language, temperatureUnit, windSpeedUnit)
        val fallbackOutfit = buildOnDeviceOutfitSuggestion(weather, language)

        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) {
            cacheAndEmitFallback(cacheKey, fallback, fallbackOutfit) { emit(it) }
            return@flow
        }

        val model = try {
            Generation.getClient()
        } catch (t: Throwable) {
            Log.w(TAG, "AICore client unavailable for download: ${t.message}")
            cacheAndEmitFallback(cacheKey, fallback, fallbackOutfit) { emit(it) }
            return@flow
        }

        var completed = false
        try {
            emit(AiCoreSummaryState.Downloading(bytesDownloaded = 0L, fallbackSummary = fallback, fallbackOutfit = fallbackOutfit))
            model.download().collect { dl ->
                when (dl) {
                    is DownloadStatus.DownloadStarted -> {
                        emit(AiCoreSummaryState.Downloading(bytesDownloaded = 0L, fallbackSummary = fallback, fallbackOutfit = fallbackOutfit))
                    }
                    is DownloadStatus.DownloadProgress -> {
                        emit(
                            AiCoreSummaryState.Downloading(
                                bytesDownloaded = dl.totalBytesDownloaded,
                                fallbackSummary = fallback,
                                fallbackOutfit = fallbackOutfit
                            )
                        )
                    }
                    DownloadStatus.DownloadCompleted -> {
                        completed = true
                    }
                    is DownloadStatus.DownloadFailed -> {
                        Log.w(TAG, "AICore download failed: ${dl.e.message}")
                    }
                }
            }
        } catch (t: Throwable) {
            Log.w(TAG, "AICore download exception: ${t.message}")
        }

        if (completed) {
            emit(AiCoreSummaryState.Generating)
            val prompt = buildWeatherPrompt(weather, language, temperatureUnit, windSpeedUnit)
            val parsed = runGeminiNanoInference(model, prompt, fallbackOutfit)
            if (parsed != null) {
                val ready = AiCoreSummaryState.Ready(
                    summary = parsed.summary,
                    source = AiSummarySource.AICORE_GEMINI_NANO,
                    outfitSuggestion = parsed.outfitSuggestion
                )
                putCache(cacheKey, ready)
                emit(ready)
                return@flow
            }
        }
        cacheAndEmitFallback(cacheKey, fallback, fallbackOutfit) { emit(it) }
    }.flowOn(Dispatchers.IO)

    private suspend fun runGeminiNanoInference(
        model: com.google.mlkit.genai.prompt.GenerativeModel,
        prompt: String,
        fallbackOutfit: String
    ): ParsedAiWeatherAdvice? = withContext(Dispatchers.IO) {
        try {
            val request = generateContentRequest(TextPart(prompt)) {
                temperature = 0.25f
                topK = 24
                maxOutputTokens = 320
            }
            val response = withTimeoutOrNull(INFERENCE_TIMEOUT_MS) {
                model.generateContent(request)
            } ?: return@withContext null
            val raw = response.candidates.firstOrNull()?.text ?: return@withContext null
            parseSummaryAndOutfit(raw, fallbackOutfit)
        } catch (t: Throwable) {
            Log.w(TAG, "Gemini Nano generateContent failed: ${t.message}")
            null
        }
    }

    private suspend inline fun cacheAndEmitFallback(
        key: String,
        fallback: String,
        fallbackOutfit: String,
        emitFn: (AiCoreSummaryState) -> Unit
    ) {
        val ready = AiCoreSummaryState.Ready(
            summary = fallback,
            source = AiSummarySource.ON_DEVICE_FALLBACK,
            outfitSuggestion = fallbackOutfit
        )
        putCache(key, ready)
        emitFn(ready)
    }

    private fun putCache(key: String, ready: AiCoreSummaryState.Ready) {
        synchronized(cacheLock) {
            summaryCache[key] = CachedSummary(
                summary = ready.summary,
                outfitSuggestion = ready.outfitSuggestion,
                source = ready.source,
                createdAtMillis = ready.generatedAtMillis
            )
        }
    }

    /**
     * オンデバイス AI 向けのコンパクトかつ数値根拠厳守のプロンプトを構築する。
     * 昨日・今日（現在＋時間帯推移＋降水ナウキャスト＋警報）・明日の3日間の変化と寒暖差を明示し、
     * 気象予報士のような的確で実用的なサマリーを生成させる。
     */
    internal fun buildWeatherPrompt(
        weather: WeatherData,
        language: AppLanguage,
        temperatureUnit: TemperatureUnit,
        windSpeedUnit: WindSpeedUnit
    ): String {
        val unitSym = temperatureUnit.symbol
        val cur = temperatureUnit.convert(weather.currentTempC)
        val feels = temperatureUnit.convert(weather.feelsLikeC)
        val hi = temperatureUnit.convert(weather.maxTempC)
        val lo = temperatureUnit.convert(weather.minTempC)
        val windStr = windSpeedUnit.format(weather.windSpeedKmH, language)
        val gustStr = windSpeedUnit.format(weather.windGustsKmH, language)
        val city = weather.city.localizedName(language)
        val cond = weather.condition.getLocalizedLabel(language)

        // 今後の時間帯推移（最大12時間から3時間おきの要点を抽出）
        val upcoming12h = weather.hourlyForecast.take(12)
        val maxRainProb = upcoming12h.maxOfOrNull { it.precipProb } ?: weather.precipitationProbabilityMax
        val firstRainHour = upcoming12h.firstOrNull { it.precipProb >= 40 }?.timeLabel
        val firstClearAfterRain = if (weather.condition.isPrecipitating || weather.precipitationNowcast?.status == RainStatus.RAINING) {
            upcoming12h.drop(1).firstOrNull { !it.condition.isPrecipitating && it.precipProb < 35 }?.timeLabel
        } else null

        val timelineSample = upcoming12h
            .filterIndexed { idx, _ -> idx == 0 || idx == 3 || idx == 6 || idx == 9 }
            .joinToString(" -> ") { h ->
                val ht = temperatureUnit.convert(h.tempC)
                "${h.timeLabel} ${h.condition.getLocalizedLabel(language)} ${ht}${unitSym}(${h.precipProb}%)"
            }

        val nowcastLine = weather.precipitationNowcast?.let { nc ->
            if (nc.status != RainStatus.DRY) {
                val hl = nc.localizedHeadline(language)
                val target = nc.localizedTargetTimeLabel(language)
                if (!target.isNullOrBlank()) "$hl ($target)" else hl
            } else null
        }

        val rainInfo = when {
            nowcastLine != null -> nowcastLine
            firstClearAfterRain != null -> "Raining now, likely easing/clearing around $firstClearAfterRain"
            weather.condition.isPrecipitating -> "Currently raining (today total ${String.format(java.util.Locale.US, "%.1f", weather.precipitationSumMm)}mm)"
            firstRainHour != null -> "Rain likely around $firstRainHour (max $maxRainProb%)"
            maxRainProb >= 30 -> "Max rain chance $maxRainProb% in next 12h"
            else -> "Low rain risk ($maxRainProb%)"
        }

        val yesterday = weather.yesterdayWeather
        val tomorrow = weather.dailyForecast.getOrNull(1)
        val unitDeltaSuffix = if (temperatureUnit == TemperatureUnit.FAHRENHEIT) "°F" else "°C"

        fun formatDelta(diffConverted: Int): String = when {
            diffConverted > 0 -> "+$diffConverted$unitDeltaSuffix warmer"
            diffConverted < 0 -> "$diffConverted$unitDeltaSuffix cooler"
            else -> "same"
        }

        val alerts = (weather.jmaWarnings + weather.globalAlerts.map { it.getLocalizedTitle(language) }).take(2).joinToString(", ")
        val targetLangName = when (language) {
            AppLanguage.JAPANESE -> "Japanese"
            AppLanguage.KOREAN -> "Korean"
            AppLanguage.ENGLISH -> "English"
            AppLanguage.HINDI -> "English"
            AppLanguage.SIMPLIFIED_CHINESE -> "Simplified Chinese"
            AppLanguage.TRADITIONAL_CHINESE -> "Traditional Chinese"
            AppLanguage.SPANISH -> "Spanish"
            AppLanguage.FRENCH -> "French"
            AppLanguage.PORTUGUESE -> "Portuguese"
            AppLanguage.RUSSIAN -> "Russian"
            AppLanguage.VIETNAMESE -> "Vietnamese"
        }

        return buildString {
            append("You are an expert local meteorologist and personal stylist. Write a smart, natural weather briefing AND a specific outfit suggestion in ")
            append(targetLangName)
            append(" using ONLY the verified facts below.\n")
            append("Output format (EXACTLY two lines, plain text only, no markdown, no bullets, no emojis):\n")
            append("SUMMARY: <2-to-3 sentences covering today's flow, comparison with yesterday if noticeable, and tomorrow's shift>\n")
            append("OUTFIT: <1 concise practical sentence recommending specific layers/clothes and accessories (umbrella, windbreaker, sun protection, boots) matching feels-like temp and temp swing>\n")
            append("Location: ").append(city).append('\n')

            if (yesterday != null) {
                val yHi = temperatureUnit.convert(yesterday.maxTempC)
                val yLo = temperatureUnit.convert(yesterday.minTempC)
                val diffHi = hi - yHi
                val diffLo = lo - yLo
                append("YESTERDAY: ").append(yesterday.condition.getLocalizedLabel(language))
                append(", High/Low ").append(yHi).append(unitSym).append('/').append(yLo).append(unitSym)
                if (yesterday.precipitationSumMm >= 0.5) {
                    append(", Rain ").append(String.format(java.util.Locale.US, "%.1f", yesterday.precipitationSumMm)).append("mm")
                }
                append(" | Today vs Yesterday: High ").append(formatDelta(diffHi))
                append(", Low ").append(formatDelta(diffLo)).append('\n')
            }

            append("TODAY: Now ").append(cond).append(if (weather.isDay) " (Day)" else " (Night)")
            append(", ").append(cur).append(unitSym)
            append(" (Feels ").append(feels).append(unitSym).append(")")
            append(", High/Low ").append(hi).append(unitSym).append('/').append(lo).append(unitSym)
            append(", Humidity ").append(weather.humidity).append("%")
            append(", Wind ").append(windStr)
            if (weather.windGustsKmH >= 30.0) {
                append(" (gusts ").append(gustStr).append(")")
            }
            if (weather.isDay && weather.uvIndex >= 3) {
                append(", UV ").append(weather.uvIndex)
            }
            if (weather.airQuality.isAvailable && weather.airQuality.usAqi >= 101) {
                append(", AQI ").append(weather.airQuality.usAqi)
            }
            append('\n')
            append("TODAY RAIN & FLOW: ").append(rainInfo)
            if (timelineSample.isNotBlank()) {
                append(" | Timeline: ").append(timelineSample)
            }
            append('\n')

            if (tomorrow != null) {
                val tHi = temperatureUnit.convert(tomorrow.maxTempC)
                val tLo = temperatureUnit.convert(tomorrow.minTempC)
                val diffHi = tHi - hi
                val diffLo = tLo - lo
                append("TOMORROW: ").append(tomorrow.condition.getLocalizedLabel(language))
                append(", High/Low ").append(tHi).append(unitSym).append('/').append(tLo).append(unitSym)
                append(", Rain prob ").append(tomorrow.precipProb).append("%")
                if (tomorrow.precipitationSumMm >= 0.5) {
                    append(" (").append(String.format(java.util.Locale.US, "%.1f", tomorrow.precipitationSumMm)).append("mm)")
                }
                append(" | Tomorrow vs Today: High ").append(formatDelta(diffHi))
                append(", Low ").append(formatDelta(diffLo)).append('\n')
            }

            if (alerts.isNotBlank()) {
                append("ALERTS: ").append(alerts).append('\n')
            }
            val swingConverted = abs(hi - lo)
            append("OUTFIT SIGNALS: Feels ").append(feels).append(unitSym)
            append(", Daily swing ").append(swingConverted).append(unitDeltaSuffix)
            append(", Rain risk ").append(maxRainProb).append("%")
            append(", Wind ").append(windStr)
            if (weather.isDay) {
                append(", UV ").append(weather.uvIndex)
            }
            append('\n')
        }
    }

    /**
     * Gemini Nano の 2 行出力（SUMMARY: / OUTFIT:）を安全に分離・整形する。
     * OUTFIT 行が省略された場合はオンデバイス服装サジェストを自動補完する。
     */
    internal fun parseSummaryAndOutfit(raw: String, fallbackOutfit: String): ParsedAiWeatherAdvice? {
        val normalized = raw
            .replace(Regex("```[\\s\\S]*?```"), "")
            .replace("\r\n", "\n")
            .trim()
        if (normalized.length < 8) return null

        val outfitRegex = Regex("(?im)^\\s*(?:[-*•]\\s*)?(?:\\*\\*)?OUTFIT(?:\\*\\*)?\\s*[:：]\\s*(.+)$")
        val summaryPrefixRegex = Regex("(?i)^\\s*(?:[-*•]\\s*)?(?:\\*\\*)?SUMMARY(?:\\*\\*)?\\s*[:：]\\s*")

        val outfitMatch = outfitRegex.find(normalized)
        val rawOutfit = outfitMatch?.groupValues?.getOrNull(1)?.let { sanitizeSummaryText(it, maxLen = 180) }
        val rawSummaryBody = if (outfitMatch != null) {
            normalized.removeRange(outfitMatch.range).trim()
        } else {
            normalized
        }.replace(summaryPrefixRegex, "")

        val cleanSummary = sanitizeSummaryText(rawSummaryBody) ?: return null
        val cleanOutfit = rawOutfit?.takeIf { it.length >= 6 } ?: fallbackOutfit
        return ParsedAiWeatherAdvice(
            summary = cleanSummary,
            outfitSuggestion = cleanOutfit
        )
    }

    /**
     * LLM 出力から余計なマークダウン記号・箇条書き・過剰な改行を除去して整形する。
     */
    internal fun sanitizeSummaryText(raw: String, maxLen: Int = 380): String? {
        val cleaned = raw
            .replace(Regex("```[\\s\\S]*?```"), "")
            .replace("**", "")
            .replace("__", "")
            .replace(Regex("^#+\\s*", RegexOption.MULTILINE), "")
            .replace(Regex("^[-*•]\\s*", RegexOption.MULTILINE), "")
            .replace(Regex("\\s+"), " ")
            .trim()
        if (cleaned.length < 8) return null
        return if (cleaned.length > maxLen) cleaned.take(maxLen - 3).trimEnd() + "…" else cleaned
    }

    /**
     * 体感温度・一日の寒暖差・降水・雪・強風・紫外線から具体的な服装＆持ち物を提案する（全 10 言語対応）。
     */
    internal fun buildOnDeviceOutfitSuggestion(
        weather: WeatherData,
        language: AppLanguage
    ): String {
        val feelsC = weather.feelsLikeC
        val swingC = abs(weather.maxTempC - weather.minTempC)
        val upcoming6h = weather.hourlyForecast.take(6)
        val maxRainProb = upcoming6h.maxOfOrNull { it.precipProb } ?: weather.precipitationProbabilityMax
        val isSnow = weather.condition == WeatherCondition.SNOW
        val needUmbrella = !isSnow && (
            weather.condition.isPrecipitating ||
                weather.precipitationNowcast?.status == RainStatus.RAINING ||
                weather.precipitationNowcast?.status == RainStatus.RAIN_APPROACHING ||
                maxRainProb >= 45
            )
        val isWindy = weather.windSpeedKmH >= 28.0
        val isHighUv = weather.isDay && weather.uvIndex >= 6
        val bigSwing = swingC >= 9

        // 7 段階の体感温度バンド (0: 極寒 <=5, 1: 寒い 6..11, 2: 肌寒い 12..16, 3: 快適 17..21, 4: 暖かい 22..26, 5: 暑い 27..30, 6: 猛暑 >=31)
        val band = when {
            feelsC <= 5 -> 0
            feelsC <= 11 -> 1
            feelsC <= 16 -> 2
            feelsC <= 21 -> 3
            feelsC <= 26 -> 4
            feelsC <= 30 -> 5
            else -> 6
        }

        return when (language) {
            AppLanguage.JAPANESE -> {
                val base = when (band) {
                    0 -> "ダウンコートや厚手コートにニット＋マフラー・手袋のしっかり防寒"
                    1 -> "冬用コートや中綿ジャケットにニット・スウェットの重ね着"
                    2 -> "トレンチコートやライトアウターに長袖ニット・パーカー"
                    3 -> "薄手のジャケットやカーディガン＋長袖シャツの重ね着"
                    4 -> "半袖または薄手の長袖シャツ（念のため軽い羽織りを1枚）"
                    5 -> "通気性の良い半袖Tシャツやリネンシャツなど涼しい服装"
                    else -> "速乾素材の軽装・半袖＋こまめな水分補給"
                }
                val extras = buildList {
                    if (isSnow) add("滑りにくい防水ブーツ")
                    if (needUmbrella) add("傘と撥水アウター")
                    if (isWindy) add("風を通さないウインドブレーカー")
                    if (isHighUv) add("帽子や日焼け止め")
                    if (bigSwing && band in 2..4) add("朝晩の冷え込みに備えた羽織り")
                }
                if (extras.isEmpty()) "${base}がおすすめです。" else "${base}に、${extras.joinToString("・")}を合わせると安心です。"
            }
            AppLanguage.KOREAN -> {
                val base = when (band) {
                    0 -> "패딩·두꺼운 코트와 목도리·장갑으로 철저한 방한"
                    1 -> "겨울 코트나 자켓에 니트 레이어드"
                    2 -> "트렌치코트·가벼운 아우터에 긴팔 니트나 맨투맨"
                    3 -> "얇은 가디건·자켓에 긴팔 셔츠"
                    4 -> "반팔 또는 얇은 긴팔 셔츠와 가벼운 겉옷"
                    5 -> "통기성 좋은 반팔·린넨 등 시원한 복장"
                    else -> "매우 가벼운 통풍 소재 반팔 차림"
                }
                val extras = buildList {
                    if (isSnow) add("방수 부츠")
                    if (needUmbrella) add("우산·방수 겉옷")
                    if (isWindy) add("바람막이")
                    if (isHighUv) add("모자·선크림")
                    if (bigSwing && band in 2..4) add("일교차 대비 겉옷")
                }
                if (extras.isEmpty()) "${base}을 추천해요." else "${base}에 ${extras.joinToString(", ")}를 챙기세요."
            }
            AppLanguage.SIMPLIFIED_CHINESE -> {
                val base = when (band) {
                    0 -> "羽绒服或厚大衣配围巾手套保暖"
                    1 -> "冬季外套搭配毛衣叠穿"
                    2 -> "风衣或薄外套搭配长袖针织衫"
                    3 -> "轻薄开衫或夹克配长袖衬衫"
                    4 -> "短袖或薄长袖，可备一件轻薄外搭"
                    5 -> "透气短袖或亚麻等清爽夏装"
                    else -> "轻薄速干短袖并注意防暑补水"
                }
                val extras = buildList {
                    if (isSnow) add("防滑防水靴")
                    if (needUmbrella) add("雨伞和防水外套")
                    if (isWindy) add("防风外套")
                    if (isHighUv) add("遮阳帽与防晒霜")
                    if (bigSwing && band in 2..4) add("早晚加衣")
                }
                if (extras.isEmpty()) "建议穿${base}。" else "建议${base}，并备好${extras.joinToString("、")}。"
            }
            AppLanguage.TRADITIONAL_CHINESE -> {
                val base = when (band) {
                    0 -> "羽絨外套或厚大衣搭配圍巾手套保暖"
                    1 -> "冬季外套搭配毛衣洋蔥式穿搭"
                    2 -> "風衣或薄外套搭配長袖針織衫"
                    3 -> "輕薄開襟衫或夾克配長袖襯衫"
                    4 -> "短袖或薄長袖，可備一件輕薄外搭"
                    5 -> "透氣短袖或亞麻等清爽夏裝"
                    else -> "輕薄速乾短袖並留意防暑補水"
                }
                val extras = buildList {
                    if (isSnow) add("防滑防水靴")
                    if (needUmbrella) add("雨傘與防潑水外套")
                    if (isWindy) add("防風外套")
                    if (isHighUv) add("遮陽帽與防曬乳")
                    if (bigSwing && band in 2..4) add("早晚保暖外搭")
                }
                if (extras.isEmpty()) "建議穿${base}。" else "建議${base}，並備妥${extras.joinToString("、")}。"
            }
            AppLanguage.SPANISH -> {
                val base = when (band) {
                    0 -> "Abrigo grueso, bufanda y guantes"
                    1 -> "Abrigo o chaqueta cálida con suéter"
                    2 -> "Chaqueta ligera o gabardina con manga larga"
                    3 -> "Cárdigan ligero o sobrecamisa en capas"
                    4 -> "Camiseta de manga corta o camisa ligera"
                    5 -> "Ropa fresca y transpirable de algodón o lino"
                    else -> "Ropa muy ligera y transpirable"
                }
                val extras = buildList {
                    if (isSnow) add("botas impermeables")
                    if (needUmbrella) add("paraguas e impermeable")
                    if (isWindy) add("cortavientos")
                    if (isHighUv) add("gafas de sol y protector solar")
                    if (bigSwing && band in 2..4) add("una capa extra para la noche")
                }
                if (extras.isEmpty()) "$base." else "$base; añade ${extras.joinToString(", ")}."
            }
            AppLanguage.FRENCH -> {
                val base = when (band) {
                    0 -> "Doudoune ou manteau épais, écharpe et gants"
                    1 -> "Manteau chaud et pull en superposition"
                    2 -> "Veste légère ou trench avec haut à manches longues"
                    3 -> "Cardigan ou veste fine sur une chemise"
                    4 -> "T-shirt ou chemise légère avec petite veste"
                    5 -> "Tenue légère et respirante en coton ou lin"
                    else -> "Vêtements très légers et respirants"
                }
                val extras = buildList {
                    if (isSnow) add("bottes imperméables")
                    if (needUmbrella) add("parapluie et veste déperlante")
                    if (isWindy) add("coupe-vent")
                    if (isHighUv) add("lunettes de soleil et crème solaire")
                    if (bigSwing && band in 2..4) add("une couche pour le soir")
                }
                if (extras.isEmpty()) "$base." else "$base, avec ${extras.joinToString(", ")}."
            }
            AppLanguage.PORTUGUESE -> {
                val base = when (band) {
                    0 -> "Casaco pesado, cachecol e luvas"
                    1 -> "Casaco quente com malha ou suéter"
                    2 -> "Jaqueta leve com manga longa"
                    3 -> "Cardigã ou casaco fino em camadas"
                    4 -> "Camiseta ou camisa leve"
                    5 -> "Roupas frescas e respiráveis"
                    else -> "Roupas bem leves e frescas"
                }
                val extras = buildList {
                    if (isSnow) add("botas impermeáveis")
                    if (needUmbrella) add("guarda-chuva e capa leve")
                    if (isWindy) add("corta-vento")
                    if (isHighUv) add("óculos escuros e protetor solar")
                    if (bigSwing && band in 2..4) add("uma camada extra à noite")
                }
                if (extras.isEmpty()) "$base." else "$base; leve ${extras.joinToString(", ")}."
            }
            AppLanguage.RUSSIAN -> {
                val base = when (band) {
                    0 -> "Тёплый пуховик, шарф и перчатки"
                    1 -> "Зимняя куртка или пальто со свитером"
                    2 -> "Лёгкое пальто или куртка с длинным рукавом"
                    3 -> "Кардиган или лёгкая куртка поверх рубашки"
                    4 -> "Футболка или лёгкая рубашка"
                    5 -> "Лёгкая дышащая одежда из хлопка или льна"
                    else -> "Максимально лёгкая одежда и вода с собой"
                }
                val extras = buildList {
                    if (isSnow) add("непромокаемую обувь")
                    if (needUmbrella) add("зонт и дождевик")
                    if (isWindy) add("ветровку")
                    if (isHighUv) add("очки и крем от солнца")
                    if (bigSwing && band in 2..4) add("кофту на вечер")
                }
                if (extras.isEmpty()) "$base." else "$base; возьмите ${extras.joinToString(", ")}."
            }
            AppLanguage.VIETNAMESE -> {
                val base = when (band) {
                    0 -> "Áo phao dày, khăn choàng và găng tay giữ ấm"
                    1 -> "Áo khoác ấm kết hợp áo len"
                    2 -> "Áo khoác nhẹ cùng áo dài tay"
                    3 -> "Áo cardigan mỏng hoặc áo khoác nhẹ dễ cởi"
                    4 -> "Áo thun hoặc sơ mi mỏng thoáng mát"
                    5 -> "Trang phục ngắn tay thoáng khí"
                    else -> "Đồ mỏng nhẹ thấm hút mồ hôi và uống đủ nước"
                }
                val extras = buildList {
                    if (isSnow) add("giày chống trượt chống nước")
                    if (needUmbrella) add("ô và áo khoác chống nước")
                    if (isWindy) add("áo gió")
                    if (isHighUv) add("mũ và kem chống nắng")
                    if (bigSwing && band in 2..4) add("áo khoác mỏng cho sáng tối")
                }
                if (extras.isEmpty()) "$base." else "$base; mang thêm ${extras.joinToString(", ")}."
            }
            AppLanguage.ENGLISH -> {
                val base = when (band) {
                    0 -> "Heavy coat or puffer jacket with scarf and gloves"
                    1 -> "Warm winter coat layered over a sweater"
                    2 -> "Light jacket or trench over a long-sleeve top"
                    3 -> "Light cardigan or overshirt for easy layering"
                    4 -> "Short sleeves or a breathable long-sleeve shirt"
                    5 -> "Cool, breathable cotton or linen short sleeves"
                    else -> "Ultra-light, moisture-wicking clothes and plenty of water"
                }
                val extras = buildList {
                    if (isSnow) add("waterproof boots")
                    if (needUmbrella) add("an umbrella & water-repellent layer")
                    if (isWindy) add("a windbreaker")
                    if (isHighUv) add("sunglasses & sunscreen")
                    if (bigSwing && band in 2..4) add("an extra layer for cool mornings/evenings")
                }
                if (extras.isEmpty()) "$base." else "$base, plus ${extras.joinToString(", ")}."
            }
            AppLanguage.HINDI -> {
                val base = when (band) {
                    0 -> "Heavy coat or puffer jacket with scarf and gloves"
                    1 -> "Warm winter coat layered over a sweater"
                    2 -> "Light jacket or trench over a long-sleeve top"
                    3 -> "Light cardigan or overshirt for easy layering"
                    4 -> "Short sleeves or a breathable long-sleeve shirt"
                    5 -> "Cool, breathable cotton or linen short sleeves"
                    else -> "Ultra-light, moisture-wicking clothes and plenty of water"
                }
                val extras = buildList {
                    if (isSnow) add("waterproof boots")
                    if (needUmbrella) add("an umbrella & water-repellent layer")
                    if (isWindy) add("a windbreaker")
                    if (isHighUv) add("sunglasses & sunscreen")
                    if (bigSwing && band in 2..4) add("an extra layer for cool mornings/evenings")
                }
                if (extras.isEmpty()) "$base." else "$base, plus ${extras.joinToString(", ")}."
            }
        }
    }

    /**
     * AICore 非対応端末・オフライン・未ダウンロード時でも即座に表示できる
     * 実用的なオンデバイス天気サマリー（全10言語対応）。
     */
    internal fun buildOnDeviceFallbackSummary(
        weather: WeatherData,
        language: AppLanguage,
        temperatureUnit: TemperatureUnit,
        windSpeedUnit: WindSpeedUnit
    ): String {
        val unitSym = temperatureUnit.symbol
        val cur = temperatureUnit.convert(weather.currentTempC)
        val hi = temperatureUnit.convert(weather.maxTempC)
        val lo = temperatureUnit.convert(weather.minTempC)
        val swingC = abs(weather.maxTempC - weather.minTempC)
        val city = weather.city.localizedName(language)
        val cond = weather.condition.getLocalizedLabel(language)
        val upcoming6h = weather.hourlyForecast.take(6)
        val maxRainProb = upcoming6h.maxOfOrNull { it.precipProb } ?: weather.precipitationProbabilityMax
        val firstRainHour = upcoming6h.firstOrNull { it.precipProb >= 45 }?.timeLabel
        val isRainingNow = weather.condition.isPrecipitating || weather.precipitationNowcast?.status == RainStatus.RAINING
        val isRainSoon = weather.precipitationNowcast?.status == RainStatus.RAIN_APPROACHING || firstRainHour != null
        val isWindy = weather.windSpeedKmH >= 28.0
        val isHighUv = weather.isDay && weather.uvIndex >= 6
        val isCold = weather.currentTempC <= 8
        val isHot = weather.currentTempC >= 29
        val windFormatted = windSpeedUnit.format(weather.windSpeedKmH, language)

        val yesterday = weather.yesterdayWeather
        val tomorrow = weather.dailyForecast.getOrNull(1)
        val diffFromYesterdayC = yesterday?.let { weather.maxTempC - it.maxTempC }

        return when (language) {
            AppLanguage.JAPANESE -> {
                val yesterdayNote = when {
                    diffFromYesterdayC != null && diffFromYesterdayC <= -4 -> "昨日より最高気温が${abs(diffFromYesterdayC)}°C低く肌寒い体感です。"
                    diffFromYesterdayC != null && diffFromYesterdayC >= 4 -> "昨日より最高気温が${diffFromYesterdayC}°C高く暖かさが増しています。"
                    yesterday != null && !yesterday.condition.isPrecipitating && isRainingNow -> "昨日の${yesterday.condition.getLocalizedLabel(language)}から一転して雨模様となっています。"
                    else -> ""
                }
                val s1 = "${city}は現在${cond}で${cur}${unitSym}（最高${hi}${unitSym}・最低${lo}${unitSym}）。$yesterdayNote"
                val s2 = when {
                    isRainingNow -> "外出時は雨具と足元の防水対策があると安心です。"
                    firstRainHour != null -> "${firstRainHour}頃から降水確率が高まる見込み（最大${maxRainProb}%）なので、折りたたみ傘の携帯がおすすめです。"
                    isRainSoon -> "まもなく雨雲が近づく予想のため、お出かけの際は傘をお持ちください。"
                    isWindy -> "風がやや強め（${windFormatted}）のため、羽織れる上着があると快適に過ごせます。"
                    isHighUv -> "紫外線が強め（UV指数 ${weather.uvIndex}）なので、日焼け止めや帽子などで対策しておくと安心です。"
                    isHot -> "気温が高く蒸し暑くなりやすいため、こまめな水分補給と涼しい服装を心がけてください。"
                    isCold -> "空気がひんやりとしているため、暖かいアウターや防寒小物があると快適に過ごせます。"
                    swingC >= 9 -> "一日の寒暖差が大きい予想のため、脱ぎ着しやすい重ね着で体温調節すると安心です。"
                    else -> "この先も大きな崩れはなく過ごしやすい見込みです。"
                }
                val s3 = if (tomorrow != null) {
                    val tHi = temperatureUnit.convert(tomorrow.maxTempC)
                    val tLo = temperatureUnit.convert(tomorrow.minTempC)
                    val tCond = tomorrow.condition.getLocalizedLabel(language)
                    "明日は${tCond}で最高${tHi}${unitSym}・最低${tLo}${unitSym}の予報です。"
                } else ""
                "$s1$s2$s3"
            }
            AppLanguage.KOREAN -> {
                val s1 = "${city}은(는) 현재 ${cond}, ${cur}${unitSym}(최고 ${hi}${unitSym} / 최저 ${lo}${unitSym})입니다."
                val s2 = when {
                    isRainingNow -> " 비나 눈이 이어지고 있으니 외출 시 우산을 챙겨 주세요."
                    firstRainHour != null -> " ${firstRainHour}경부터 강수 확률(${maxRainProb}%)이 높아지므로 접이식 우산을 준비하면 좋습니다."
                    isWindy -> " 바람(${windFormatted})이 다소 강하니 겉옷을 챙기면 쾌적합니다."
                    isHighUv -> " 자외선(UV ${weather.uvIndex})이 강하므로 자외선 차단제를 바르는 것이 좋습니다."
                    swingC >= 9 -> " 일교차가 크므로 겹쳐 입기 좋은 옷차림을 권장합니다."
                    else -> " 당분간 큰 비 소식 없이 대체로 무난한 날씨가 이어지겠습니다."
                }
                "$s1$s2"
            }
            AppLanguage.SIMPLIFIED_CHINESE -> {
                val s1 = "${city}当前${cond}，气温${cur}${unitSym}（最高${hi}${unitSym}，最低${lo}${unitSym}）。"
                val s2 = when {
                    isRainingNow -> "目前仍有降水，外出请携带雨具并注意防滑。"
                    firstRainHour != null -> "预计${firstRainHour}前后降水概率升至${maxRainProb}%，建议随身备好雨伞。"
                    isWindy -> "风力较明显（${windFormatted}），建议搭配防风外套。"
                    isHighUv -> "紫外线较强（UV ${weather.uvIndex}），请注意防晒。"
                    swingC >= 9 -> "昼夜温差较大，建议采用方便增减的叠穿方式。"
                    else -> "未来数小时天气总体平稳，适合正常出行。"
                }
                "$s1$s2"
            }
            AppLanguage.TRADITIONAL_CHINESE -> {
                val s1 = "${city}目前${cond}，氣溫${cur}${unitSym}（最高${hi}${unitSym}，最低${lo}${unitSym}）。"
                val s2 = when {
                    isRainingNow -> "目前仍有降雨，外出請攜帶雨具並注意安全。"
                    firstRainHour != null -> "預計${firstRainHour}前後降雨機率升至${maxRainProb}%，建議隨身備妥雨傘。"
                    isWindy -> "風勢較明顯（${windFormatted}），建議搭配防風外套。"
                    isHighUv -> "紫外線偏強（UV ${weather.uvIndex}），外出請留意防曬。"
                    swingC >= 9 -> "日夜溫差較大，建議採洋蔥式穿搭以便調整。"
                    else -> "未來數小時天氣大致穩定，適合日常外出。"
                }
                "$s1$s2"
            }
            AppLanguage.SPANISH -> {
                val s1 = "En $city hay $cond con $cur$unitSym (máx. $hi$unitSym / mín. $lo$unitSym)."
                val s2 = when {
                    isRainingNow || isRainSoon -> " Conviene llevar paraguas por la probabilidad de lluvia ($maxRainProb%)."
                    isWindy -> " Sopla viento notable ($windFormatted); una chaqueta ligera será útil."
                    isHighUv -> " El índice UV es alto (${weather.uvIndex}), usa protección solar."
                    swingC >= 9 -> " Habrá gran amplitud térmica, viste en capas."
                    else -> " Se esperan condiciones mayormente tranquilas durante las próximas horas."
                }
                "$s1$s2"
            }
            AppLanguage.FRENCH -> {
                val s1 = "À $city, le temps est $cond avec $cur$unitSym (max $hi$unitSym / min $lo$unitSym)."
                val s2 = when {
                    isRainingNow || isRainSoon -> " Prévoyez un parapluie avec un risque de pluie de $maxRainProb%."
                    isWindy -> " Le vent est sensible ($windFormatted), pensez à une veste."
                    isHighUv -> " L'indice UV est élevé (${weather.uvIndex}), protégez-vous du soleil."
                    swingC >= 9 -> " L'écart de température est marqué, privilégiez plusieurs couches."
                    else -> " Les conditions restent globalement calmes pour les prochaines heures."
                }
                "$s1$s2"
            }
            AppLanguage.PORTUGUESE -> {
                val s1 = "Em $city está $cond com $cur$unitSym (máx. $hi$unitSym / mín. $lo$unitSym)."
                val s2 = when {
                    isRainingNow || isRainSoon -> " Vale levar guarda-chuva pela chance de chuva ($maxRainProb%)."
                    isWindy -> " Vento moderado a forte ($windFormatted); um casaco leve ajuda."
                    isHighUv -> " Índice UV elevado (${weather.uvIndex}), use protetor solar."
                    swingC >= 9 -> " Grande variação térmica hoje, vista-se em camadas."
                    else -> " Tempo estável e agradável nas próximas horas."
                }
                "$s1$s2"
            }
            AppLanguage.RUSSIAN -> {
                val s1 = "В $city сейчас $cond, $cur$unitSym (макс. $hi$unitSym / мин. $lo$unitSym)."
                val s2 = when {
                    isRainingNow || isRainSoon -> " Возьмите зонт: вероятность осадков достигает $maxRainProb%."
                    isWindy -> " Заметный ветер ($windFormatted) — пригодится ветровка."
                    isHighUv -> " Высокий УФ-индекс (${weather.uvIndex}), используйте защиту от солнца."
                    swingC >= 9 -> " Ожидается заметный перепад температур, одевайтесь слоями."
                    else -> " В ближайшие часы сохранится спокойная погода."
                }
                "$s1$s2"
            }
            AppLanguage.VIETNAMESE -> {
                val s1 = "Tại $city hiện $cond, $cur$unitSym (cao nhất $hi$unitSym / thấp nhất $lo$unitSym)."
                val s2 = when {
                    isRainingNow || isRainSoon -> " Nên mang theo ô vì khả năng mưa lên tới $maxRainProb%."
                    isWindy -> " Gió khá mạnh ($windFormatted), nên mặc thêm áo khoác nhẹ."
                    isHighUv -> " Chỉ số UV cao (${weather.uvIndex}), hãy che chắn nắng khi ra ngoài."
                    swingC >= 9 -> " Biên độ nhiệt trong ngày lớn, nên mặc trang phục dễ điều chỉnh."
                    else -> " Thời tiết những giờ tới khá ổn định và dễ chịu."
                }
                "$s1$s2"
            }
            AppLanguage.ENGLISH -> {
                val s1 = "$city is currently $cond at $cur$unitSym (high $hi$unitSym, low $lo$unitSym)."
                val s2 = when {
                    isRainingNow -> " Rain is ongoing, so keep an umbrella and waterproof footwear handy."
                    firstRainHour != null -> " Rain chances climb to $maxRainProb% around $firstRainHour, so packing a compact umbrella is a smart move."
                    isRainSoon -> " Showers are approaching soon, so bring an umbrella if you head out."
                    isWindy -> " Breezy winds ($windFormatted) are picking up, making a light windbreaker helpful."
                    isHighUv -> " UV levels are elevated (UV ${weather.uvIndex}), so sunglasses and sunscreen are recommended."
                    isHot -> " It feels warm out there—stay hydrated and wear breathable layers."
                    isCold -> " Crisp, chilly air calls for a warm jacket when stepping outside."
                    swingC >= 9 -> " Expect a wide temperature swing today, so dressing in easy layers works best."
                    else -> " Conditions look calm and steady over the next several hours."
                }
                "$s1$s2"
            }
            AppLanguage.HINDI -> {
                val s1 = "$city is currently $cond at $cur$unitSym (high $hi$unitSym, low $lo$unitSym)."
                val s2 = when {
                    isRainingNow -> " Rain is ongoing, so keep an umbrella and waterproof footwear handy."
                    firstRainHour != null -> " Rain chances climb to $maxRainProb% around $firstRainHour, so packing a compact umbrella is a smart move."
                    isRainSoon -> " Showers are approaching soon, so bring an umbrella if you head out."
                    isWindy -> " Breezy winds ($windFormatted) are picking up, making a light windbreaker helpful."
                    isHighUv -> " UV levels are elevated (UV ${weather.uvIndex}), so sunglasses and sunscreen are recommended."
                    isHot -> " It feels warm out there—stay hydrated and wear breathable layers."
                    isCold -> " Crisp, chilly air calls for a warm jacket when stepping outside."
                    swingC >= 9 -> " Expect a wide temperature swing today, so dressing in easy layers works best."
                    else -> " Conditions look calm and steady over the next several hours."
                }
                "$s1$s2"
            }
        }
    }
}
