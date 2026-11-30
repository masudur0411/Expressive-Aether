package io.github.nemynew.expressiveweather.wearsync

import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.roundToInt

data class WearMoonInfo(
    val phaseFraction: Float, // 0.0 = 新月, 0.5 = 満月
    val ageDays: Float,
    val illuminationPercent: Int,
    val phaseName: String
)

/**
 * スマホ版 MoonPhaseCalculator と整合する天文月相計算（全 10 言語・スタンドアロン対応）。
 */
object WearMoonPhaseCalculator {
    private const val SYNODIC_MONTH = 29.53058867
    // 基準新月: 2000-01-06 18:14 UTC (Unix sec = 947182440)
    private const val REF_NEW_MOON_MS = 947_182_440_000L

    fun calculate(nowMillis: Long = System.currentTimeMillis(), languageCode: String = "ja"): WearMoonInfo {
        val elapsedDays = (nowMillis - REF_NEW_MOON_MS) / 86_400_000.0
        val cycles = elapsedDays / SYNODIC_MONTH
        val frac = (cycles - floor(cycles)).toFloat().coerceIn(0f, 0.9999f)
        val age = (frac * SYNODIC_MONTH).toFloat()
        val illum = (((1.0 - cos(2.0 * PI * frac)) * 0.5) * 100.0).roundToInt().coerceIn(0, 100)
        val lang = WearLocalization.normalizeLanguageCode(languageCode)
        val name = phaseName(frac, lang)
        return WearMoonInfo(
            phaseFraction = frac,
            ageDays = age,
            illuminationPercent = illum,
            phaseName = name
        )
    }

    fun formatAge(ageDays: Float, languageCode: String): String {
        val v = String.format(Locale.US, "%.1f", ageDays)
        return when (WearLocalization.normalizeLanguageCode(languageCode)) {
            "ja" -> "月齢 $v"
            "ko" -> "월령 $v"
            "zh-Hans" -> "月龄 $v"
            "zh-Hant" -> "月齡 $v"
            "es" -> "Edad ${v}d"
            "fr" -> "Âge ${v}j"
            "pt" -> "Idade ${v}d"
            "ru" -> "Возр. ${v}д"
            "vi" -> "${v} ngày"
            else -> "Age ${v}d"
        }
    }

    private fun phaseName(f: Float, lang: String): String {
        val stage = when {
            f < 0.03f || f >= 0.97f -> 0
            f < 0.22f -> 1
            f < 0.28f -> 2
            f < 0.47f -> 3
            f < 0.53f -> 4
            f < 0.72f -> 5
            f < 0.78f -> 6
            else -> 7
        }
        return when (lang) {
            "ja" -> listOf("新月", "三日月", "上弦の月", "満ちゆく月", "満月", "欠けゆく月", "下弦の月", "有明月")[stage]
            "ko" -> listOf("삭", "초승달", "상현달", "차는 달", "보름달", "기는 달", "하현달", "그믐달")[stage]
            "zh-Hans" -> listOf("新月", "蛾眉月", "上弦月", "盈凸月", "满月", "亏凸月", "下弦月", "残月")[stage]
            "zh-Hant" -> listOf("新月", "眉月", "上弦月", "盈凸月", "滿月", "虧凸月", "下弦月", "殘月")[stage]
            "es" -> listOf("L. nueva", "Creciente", "C. crec.", "Gibosa", "L. llena", "Menguante", "C. meng.", "Balsámica")[stage]
            "fr" -> listOf("N. lune", "Croissant", "P. quart.", "Gibbeuse", "P. lune", "Décroiss.", "D. quart.", "Balsam.")[stage]
            "pt" -> listOf("L. nova", "Crescente", "Q. cresc.", "Gibosa", "L. cheia", "Minguante", "Q. ming.", "Balsâm.")[stage]
            "ru" -> listOf("Новолун.", "Растущая", "1-я четв.", "Прибыв.", "Полнолун.", "Убывающ.", "Посл. ч.", "Старая")[stage]
            "vi" -> listOf("Trăng mới", "Lưỡi liềm", "Bán ng.1", "Trăng non", "Trăng tròn", "Trăng khuyết", "Bán ng.2", "Cuối tháng")[stage]
            else -> listOf("New Moon", "Waxing", "First Qtr", "Gibbous", "Full Moon", "Waning", "Last Qtr", "Crescent")[stage]
        }
    }
}
