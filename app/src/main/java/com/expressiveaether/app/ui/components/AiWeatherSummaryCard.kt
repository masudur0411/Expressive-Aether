package com.expressiveaether.app.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Checkroom
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.chrisbanes.haze.HazeState
import com.expressiveaether.app.data.AiCoreSummaryState
import com.expressiveaether.app.data.AiCoreWeatherSummaryEngine
import com.expressiveaether.app.data.AiSummarySource
import com.expressiveaether.app.data.AppLanguage
import com.expressiveaether.app.data.LocalAppLanguage
import com.expressiveaether.app.data.TemperatureUnit
import com.expressiveaether.app.data.WeatherCondition
import com.expressiveaether.app.data.WeatherData
import com.expressiveaether.app.data.WindSpeedUnit
import com.expressiveaether.app.theme.GoogleSansFlex
import com.expressiveaether.app.theme.WeatherAtmosphereTheme
import com.expressiveaether.app.ui.haptics.LocalExpressiveHaptics
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/**
 * Android AICore（Gemini Nano）によるオンデバイス天気サマリーカード。
 * メイン画面の HourlyForecastSection / PrecipitationNowcastCard と完全統一された
 * Material 3 Expressive フロストガラスカードとして描画する。
 */
@Composable
fun AiWeatherSummaryCard(
    weather: WeatherData,
    temperatureUnit: TemperatureUnit,
    windSpeedUnit: WindSpeedUnit,
    atmosphere: WeatherAtmosphereTheme,
    condition: WeatherCondition,
    isFrostedGlassEnabled: Boolean,
    hazeState: HazeState?,
    modifier: Modifier = Modifier
) {
    val language = LocalAppLanguage.current
    val colorScheme = MaterialTheme.colorScheme
    val expressHaptics = LocalExpressiveHaptics.current
    val scope = rememberCoroutineScope()

    val cacheKey = remember(weather, language, temperatureUnit, windSpeedUnit) {
        AiCoreWeatherSummaryEngine.buildCacheKey(weather, language, temperatureUnit, windSpeedUnit)
    }

    var regenerateTrigger by remember { mutableIntStateOf(0) }
    var summaryState by remember(cacheKey) {
        mutableStateOf<AiCoreSummaryState>(
            AiCoreWeatherSummaryEngine.getCachedReadyState(
                weather = weather,
                language = language,
                temperatureUnit = temperatureUnit,
                windSpeedUnit = windSpeedUnit
            ) ?: AiCoreSummaryState.Checking
        )
    }
    var downloadJob by remember { mutableStateOf<Job?>(null) }

    LaunchedEffect(cacheKey, regenerateTrigger) {
        downloadJob?.cancel()
        AiCoreWeatherSummaryEngine.observeSummaryGeneration(
            weather = weather,
            language = language,
            temperatureUnit = temperatureUnit,
            windSpeedUnit = windSpeedUnit,
            forceRefresh = regenerateTrigger > 0
        ).collect { state ->
            summaryState = state
        }
    }

    val cardShape = RoundedCornerShape(28.dp)
    val cardColor = getFrostedCardColor(
        isFrosted = isFrostedGlassEnabled,
        isDark = atmosphere.isDark,
        colorScheme = colorScheme
    )
    val cardBorder = getFrostedCardBorder(
        isFrosted = isFrostedGlassEnabled,
        isDark = atmosphere.isDark
    )

    Card(
        shape = cardShape,
        colors = CardDefaults.cardColors(containerColor = cardColor),
        border = cardBorder,
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        modifier = modifier
            .fillMaxWidth()
            .frostedGlassEffect(
                hazeState = hazeState,
                isFrosted = isFrostedGlassEnabled,
                shape = cardShape
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 15.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // ヘッダー行：Sparkle アイコン + タイトル + エンジンバッジ + 再生成ボタン
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    Text(
                        text = aiSummaryTitle(language),
                        style = MaterialTheme.typography.titleSmall,
                        fontFamily = GoogleSansFlex,
                        fontWeight = FontWeight.Bold,
                        color = colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                // 再生成ボタン
                val canRefresh = summaryState is AiCoreSummaryState.Ready || summaryState is AiCoreSummaryState.DownloadRequired
                if (canRefresh) {
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .clip(CircleShape)
                            .clickable {
                                expressHaptics.toggle(true)
                                regenerateTrigger++
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = aiRefreshDesc(language),
                            tint = colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(17.dp)
                        )
                    }
                }
            }

            // 本文エリア
            AnimatedContent(
                targetState = summaryState,
                transitionSpec = { fadeIn(tween(260)) togetherWith fadeOut(tween(180)) },
                label = "aiWeatherSummaryBody"
            ) { state ->
                when (state) {
                    AiCoreSummaryState.Idle,
                    AiCoreSummaryState.Checking,
                    AiCoreSummaryState.Generating -> {
                        AiSummaryLoadingShimmer(
                            label = if (state == AiCoreSummaryState.Generating) {
                                aiGeneratingText(language)
                            } else {
                                aiCheckingText(language)
                            }
                        )
                    }

                    is AiCoreSummaryState.DownloadRequired -> {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(
                                text = state.fallbackSummary,
                                style = MaterialTheme.typography.bodyMedium,
                                fontFamily = GoogleSansFlex,
                                color = colorScheme.onSurface.copy(alpha = 0.92f),
                                lineHeight = 21.sp
                            )
                            if (state.fallbackOutfit.isNotBlank()) {
                                AiOutfitSuggestionBanner(
                                    outfitText = state.fallbackOutfit,
                                    language = language
                                )
                            }
                            FilledTonalButton(
                                onClick = {
                                    expressHaptics.toggle(true)
                                    downloadJob?.cancel()
                                    downloadJob = scope.launch {
                                        AiCoreWeatherSummaryEngine.downloadModelAndGenerate(
                                            weather = weather,
                                            language = language,
                                            temperatureUnit = temperatureUnit,
                                            windSpeedUnit = windSpeedUnit
                                        ).collect { next ->
                                            summaryState = next
                                        }
                                    }
                                },
                                shape = CircleShape,
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                                colors = ButtonDefaults.filledTonalButtonColors(
                                    containerColor = colorScheme.primaryContainer,
                                    contentColor = colorScheme.onPrimaryContainer
                                )
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Download,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = aiDownloadModelText(language),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontFamily = GoogleSansFlex,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    is AiCoreSummaryState.Downloading -> {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = state.fallbackSummary,
                                style = MaterialTheme.typography.bodyMedium,
                                fontFamily = GoogleSansFlex,
                                color = colorScheme.onSurface.copy(alpha = 0.90f),
                                lineHeight = 21.sp
                            )
                            if (state.fallbackOutfit.isNotBlank()) {
                                AiOutfitSuggestionBanner(
                                    outfitText = state.fallbackOutfit,
                                    language = language
                                )
                            }
                            val mb = state.bytesDownloaded / (1024f * 1024f)
                            Text(
                                text = if (mb > 0.1f) {
                                    "${aiDownloadingText(language)} (${String.format(java.util.Locale.US, "%.1f", mb)} MB)"
                                } else {
                                    aiDownloadingText(language)
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = colorScheme.primary,
                                fontWeight = FontWeight.SemiBold
                            )
                            LinearProgressIndicator(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(4.dp)
                                    .clip(CircleShape),
                                color = colorScheme.primary,
                                trackColor = colorScheme.surfaceContainerHighest
                            )
                        }
                    }

                    is AiCoreSummaryState.Ready -> {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(
                                text = state.summary,
                                style = MaterialTheme.typography.bodyMedium,
                                fontFamily = GoogleSansFlex,
                                color = colorScheme.onSurface.copy(alpha = 0.93f),
                                lineHeight = 22.sp
                            )
                            if (state.outfitSuggestion.isNotBlank()) {
                                AiOutfitSuggestionBanner(
                                    outfitText = state.outfitSuggestion,
                                    language = language
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AiSummaryLoadingShimmer(label: String) {
    val colorScheme = MaterialTheme.colorScheme
    val transition = rememberInfiniteTransition(label = "aiSummaryShimmer")
    val alpha by transition.animateFloat(
        initialValue = 0.32f,
        targetValue = 0.72f,
        animationSpec = infiniteRepeatable(
            animation = tween(900, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "shimmerAlpha"
    )
    val barBrush = Brush.horizontalGradient(
        listOf(
            colorScheme.primaryContainer.copy(alpha = alpha),
            colorScheme.surfaceContainerHighest.copy(alpha = alpha * 0.8f)
        )
    )
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = colorScheme.onSurfaceVariant,
            fontFamily = GoogleSansFlex
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(12.dp)
                .clip(CircleShape)
                .background(barBrush)
        )
        Box(
            modifier = Modifier
                .fillMaxWidth(0.76f)
                .height(12.dp)
                .clip(CircleShape)
                .background(barBrush)
        )
    }
}

@Composable
private fun AiOutfitSuggestionBanner(
    outfitText: String,
    language: AppLanguage
) {
    val colorScheme = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = colorScheme.secondaryContainer.copy(alpha = 0.52f),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .padding(top = 1.dp)
                    .size(26.dp)
                    .clip(CircleShape)
                    .background(colorScheme.secondaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Checkroom,
                    contentDescription = aiOutfitTitle(language),
                    tint = colorScheme.onSecondaryContainer,
                    modifier = Modifier.size(15.dp)
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = aiOutfitTitle(language),
                    style = MaterialTheme.typography.labelSmall,
                    fontFamily = GoogleSansFlex,
                    fontWeight = FontWeight.Bold,
                    color = colorScheme.onSecondaryContainer,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = outfitText,
                    style = MaterialTheme.typography.bodySmall,
                    fontFamily = GoogleSansFlex,
                    color = colorScheme.onSurface.copy(alpha = 0.92f),
                    lineHeight = 19.sp
                )
            }
        }
    }
}

private fun aiOutfitTitle(lang: AppLanguage): String = when (lang) {
    AppLanguage.JAPANESE -> "おすすめの服装"
    AppLanguage.KOREAN -> "추천 옷차림"
    AppLanguage.SIMPLIFIED_CHINESE -> "穿搭建议"
    AppLanguage.TRADITIONAL_CHINESE -> "穿搭建議"
    AppLanguage.ENGLISH -> "Outfit Suggestion"
    AppLanguage.HINDI -> "Outfit Suggestion"
    AppLanguage.SPANISH -> "Ropa recomendada"
    AppLanguage.FRENCH -> "Tenue conseillée"
    AppLanguage.PORTUGUESE -> "Roupa sugerida"
    AppLanguage.RUSSIAN -> "Что надеть"
    AppLanguage.VIETNAMESE -> "Gợi ý trang phục"
}

private fun aiSummaryTitle(lang: AppLanguage): String = when (lang) {
    AppLanguage.JAPANESE -> "AI 天気サマリー"
    AppLanguage.KOREAN -> "AI 날씨 요약"
    AppLanguage.SIMPLIFIED_CHINESE -> "AI 天气摘要"
    AppLanguage.TRADITIONAL_CHINESE -> "AI 天氣摘要"
    AppLanguage.ENGLISH -> "AI Weather Summary"
    AppLanguage.HINDI -> "AI Weather Summary"
    AppLanguage.SPANISH -> "Resumen IA del clima"
    AppLanguage.FRENCH -> "Résumé météo IA"
    AppLanguage.PORTUGUESE -> "Resumo de clima por IA"
    AppLanguage.RUSSIAN -> "ИИ-сводка погоды"
    AppLanguage.VIETNAMESE -> "Tóm tắt thời tiết AI"
}

private fun aiGeneratingText(lang: AppLanguage): String = when (lang) {
    AppLanguage.JAPANESE -> "昨日・今日・明日の天気からサマリーを生成中…"
    AppLanguage.KOREAN -> "어제·오늘·내일 날씨 요약을 생성 중…"
    AppLanguage.SIMPLIFIED_CHINESE -> "正在汇总昨日、今日与明日天气…"
    AppLanguage.TRADITIONAL_CHINESE -> "正在彙整昨日、今日與明日天氣…"
    AppLanguage.ENGLISH -> "Summarizing yesterday, today & tomorrow…"
    AppLanguage.HINDI -> "Summarizing yesterday, today & tomorrow…"
    AppLanguage.SPANISH -> "Resumiendo ayer, hoy y mañana…"
    AppLanguage.FRENCH -> "Analyse d'hier, aujourd'hui et demain…"
    AppLanguage.PORTUGUESE -> "Resumindo ontem, hoje e amanhã…"
    AppLanguage.RUSSIAN -> "Анализ погоды за вчера, сегодня и завтра…"
    AppLanguage.VIETNAMESE -> "Đang tóm tắt thời tiết hôm qua, hôm nay và ngày mai…"
}

private fun aiCheckingText(lang: AppLanguage): String = when (lang) {
    AppLanguage.JAPANESE -> "オンデバイス AI を準備中…"
    AppLanguage.KOREAN -> "온디바이스 AI 준비 중…"
    AppLanguage.SIMPLIFIED_CHINESE -> "正在准备端侧 AI…"
    AppLanguage.TRADITIONAL_CHINESE -> "正在準備裝置端 AI…"
    AppLanguage.ENGLISH -> "Preparing on-device AI…"
    AppLanguage.HINDI -> "Preparing on-device AI…"
    AppLanguage.SPANISH -> "Preparando IA en el dispositivo…"
    AppLanguage.FRENCH -> "Préparation de l'IA sur l'appareil…"
    AppLanguage.PORTUGUESE -> "Preparando IA no dispositivo…"
    AppLanguage.RUSSIAN -> "Подготовка ИИ на устройстве…"
    AppLanguage.VIETNAMESE -> "Đang chuẩn bị AI trên thiết bị…"
}

private fun aiDownloadModelText(lang: AppLanguage): String = when (lang) {
    AppLanguage.JAPANESE -> "オンデバイス AI モデルをダウンロード"
    AppLanguage.KOREAN -> "온디바이스 AI 모델 다운로드"
    AppLanguage.SIMPLIFIED_CHINESE -> "下载端侧 AI 模型"
    AppLanguage.TRADITIONAL_CHINESE -> "下載裝置端 AI 模型"
    AppLanguage.ENGLISH -> "Download on-device AI model"
    AppLanguage.HINDI -> "Download on-device AI model"
    AppLanguage.SPANISH -> "Descargar modelo de IA local"
    AppLanguage.FRENCH -> "Télécharger le modèle IA local"
    AppLanguage.PORTUGUESE -> "Baixar modelo de IA local"
    AppLanguage.RUSSIAN -> "Загрузить локальную модель ИИ"
    AppLanguage.VIETNAMESE -> "Tải mô hình AI trên thiết bị"
}

private fun aiDownloadingText(lang: AppLanguage): String = when (lang) {
    AppLanguage.JAPANESE -> "オンデバイス AI モデルをダウンロード中"
    AppLanguage.KOREAN -> "온디바이스 AI 모델 다운로드 중"
    AppLanguage.SIMPLIFIED_CHINESE -> "正在下载端侧 AI 模型"
    AppLanguage.TRADITIONAL_CHINESE -> "正在下載裝置端 AI 模型"
    AppLanguage.ENGLISH -> "Downloading on-device AI model"
    AppLanguage.HINDI -> "Downloading on-device AI model"
    AppLanguage.SPANISH -> "Descargando modelo de IA local"
    AppLanguage.FRENCH -> "Téléchargement du modèle IA local"
    AppLanguage.PORTUGUESE -> "Baixando modelo de IA local"
    AppLanguage.RUSSIAN -> "Загрузка локальной модели ИИ"
    AppLanguage.VIETNAMESE -> "Đang tải mô hình AI trên thiết bị"
}

private fun aiRefreshDesc(lang: AppLanguage): String = when (lang) {
    AppLanguage.JAPANESE -> "サマリーを再生成"
    AppLanguage.KOREAN -> "요약 다시 생성"
    AppLanguage.SIMPLIFIED_CHINESE -> "重新生成摘要"
    AppLanguage.TRADITIONAL_CHINESE -> "重新產生摘要"
    AppLanguage.ENGLISH -> "Regenerate summary"
    AppLanguage.HINDI -> "Regenerate summary"
    AppLanguage.SPANISH -> "Regenerar resumen"
    AppLanguage.FRENCH -> "Régénérer le résumé"
    AppLanguage.PORTUGUESE -> "Gerar resumo novamente"
    AppLanguage.RUSSIAN -> "Обновить сводку"
    AppLanguage.VIETNAMESE -> "Tạo lại tóm tắt"
}
