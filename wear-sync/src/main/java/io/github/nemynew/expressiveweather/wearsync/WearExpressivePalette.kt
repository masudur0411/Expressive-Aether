package io.github.nemynew.expressiveweather.wearsync

/**
 * Material 3 Expressive の天候連動カラー＆空グラデーションパレット
 * （スマホ版 Color.kt の getAtmosphereTheme と統一された昼夜・天候別スカイカラー）。
 */
data class WearExpressiveColorTokens(
    val primary: Int,
    val onPrimary: Int,
    val primaryContainer: Int,
    val onPrimaryContainer: Int,
    val secondary: Int,
    val secondaryContainer: Int,
    val onSecondaryContainer: Int,
    val tertiary: Int,
    val surfaceContainer: Int,
    val surfaceContainerHigh: Int,
    val onSurface: Int,
    val onSurfaceVariant: Int,
    val outline: Int,
    val background: Int,
    val skyColors: List<Int>,
    val skyGlowColor: Int,
    val glassCardBg: Int,
    val glassCardHighBg: Int
)

object WearExpressivePalette {

    fun forWeather(condition: WearConditionCode, isDay: Boolean): WearExpressiveColorTokens {
        return if (!isDay) {
            // ===== 夜間（月・星・ディープナイトスカイ）=====
            when (condition) {
                WearConditionCode.CLEAR -> WearExpressiveColorTokens(
                    primary = 0xFFB5D6FF.toInt(),
                    onPrimary = 0xFF0A2444.toInt(),
                    primaryContainer = 0xFF1D3E66.toInt(),
                    onPrimaryContainer = 0xFFE3F0FF.toInt(),
                    secondary = 0xFFFFE08A.toInt(),
                    secondaryContainer = 0xFF23324D.toInt(),
                    onSecondaryContainer = 0xFFEDF4FF.toInt(),
                    tertiary = 0xFFD9C2FF.toInt(),
                    surfaceContainer = 0xFF102036.toInt(),
                    surfaceContainerHigh = 0xFF182D4A.toInt(),
                    onSurface = 0xFFFFFFFF.toInt(),
                    onSurfaceVariant = 0xFFD0E0F5.toInt(),
                    outline = 0xFF4F6B8F.toInt(),
                    background = 0xFF040A12.toInt(),
                    skyColors = listOf(0xFF132840.toInt(), 0xFF0D1C2E.toInt(), 0xFF08121E.toInt(), 0xFF040A12.toInt()),
                    skyGlowColor = 0x4480B8FF.toInt(),
                    glassCardBg = 0x80FFFFFF.toInt(),
                    glassCardHighBg = 0x99FFFFFF.toInt()
                )
                WearConditionCode.FEW_CLOUDS -> WearExpressiveColorTokens(
                    primary = 0xFFB8D4FF.toInt(),
                    onPrimary = 0xFF0C2442.toInt(),
                    primaryContainer = 0xFF1E395B.toInt(),
                    onPrimaryContainer = 0xFFE3EEFF.toInt(),
                    secondary = 0xFFD6E4FF.toInt(),
                    secondaryContainer = 0xFF223047.toInt(),
                    onSecondaryContainer = 0xFFECF3FF.toInt(),
                    tertiary = 0xFFE0C3FF.toInt(),
                    surfaceContainer = 0xFF111F33.toInt(),
                    surfaceContainerHigh = 0xFF1A2C47.toInt(),
                    onSurface = 0xFFFFFFFF.toInt(),
                    onSurfaceVariant = 0xFFCCDCF2.toInt(),
                    outline = 0xFF4E6685.toInt(),
                    background = 0xFF050C14.toInt(),
                    skyColors = listOf(0xFF14263D.toInt(), 0xFF0E1C2E.toInt(), 0xFF091320.toInt(), 0xFF050C14.toInt()),
                    skyGlowColor = 0x3D90C2FF.toInt(),
                    glassCardBg = 0x80FFFFFF.toInt(),
                    glassCardHighBg = 0x99FFFFFF.toInt()
                )
                WearConditionCode.CLOUDY -> WearExpressiveColorTokens(
                    primary = 0xFFC5D5E2.toInt(),
                    onPrimary = 0xFF1B2733.toInt(),
                    primaryContainer = 0xFF2D3C4B.toInt(),
                    onPrimaryContainer = 0xFFE8F1F8.toInt(),
                    secondary = 0xFFB0C4D4.toInt(),
                    secondaryContainer = 0xFF24303B.toInt(),
                    onSecondaryContainer = 0xFFE2ECF4.toInt(),
                    tertiary = 0xFFA3D1C6.toInt(),
                    surfaceContainer = 0xFF1B242E.toInt(),
                    surfaceContainerHigh = 0xFF25313E.toInt(),
                    onSurface = 0xFFFFFFFF.toInt(),
                    onSurfaceVariant = 0xFFC5D2DE.toInt(),
                    outline = 0xFF556575.toInt(),
                    background = 0xFF090C10.toInt(),
                    skyColors = listOf(0xFF1A222B.toInt(), 0xFF141A22.toInt(), 0xFF0E1318.toInt(), 0xFF090C10.toInt()),
                    skyGlowColor = 0x309DB3C7.toInt(),
                    glassCardBg = 0x80FFFFFF.toInt(),
                    glassCardHighBg = 0x99FFFFFF.toInt()
                )
                WearConditionCode.RAIN, WearConditionCode.HEAVY_RAIN -> WearExpressiveColorTokens(
                    primary = 0xFF7FD6FF.toInt(),
                    onPrimary = 0xFF00324A.toInt(),
                    primaryContainer = 0xFF0F4461.toInt(),
                    onPrimaryContainer = 0xFFD4F1FF.toInt(),
                    secondary = 0xFF9CD9F7.toInt(),
                    secondaryContainer = 0xFF183042.toInt(),
                    onSecondaryContainer = 0xFFDDF3FF.toInt(),
                    tertiary = 0xFF5EEAD4.toInt(),
                    surfaceContainer = 0xFF11202E.toInt(),
                    surfaceContainerHigh = 0xFF192E40.toInt(),
                    onSurface = 0xFFFFFFFF.toInt(),
                    onSurfaceVariant = 0xFFC0D9EB.toInt(),
                    outline = 0xFF476A82.toInt(),
                    background = 0xFF04080D.toInt(),
                    skyColors = listOf(0xFF121D28.toInt(), 0xFF0D161F.toInt(), 0xFF080F16.toInt(), 0xFF04080D.toInt()),
                    skyGlowColor = 0x384FC3F7.toInt(),
                    glassCardBg = 0x80FFFFFF.toInt(),
                    glassCardHighBg = 0x99FFFFFF.toInt()
                )
                WearConditionCode.THUNDERSTORM -> WearExpressiveColorTokens(
                    primary = 0xFFD8C2FF.toInt(),
                    onPrimary = 0xFF2F175E.toInt(),
                    primaryContainer = 0xFF492F80.toInt(),
                    onPrimaryContainer = 0xFFF0E5FF.toInt(),
                    secondary = 0xFFFFD666.toInt(),
                    secondaryContainer = 0xFF31224F.toInt(),
                    onSecondaryContainer = 0xFFF2E8FF.toInt(),
                    tertiary = 0xFFFFB74D.toInt(),
                    surfaceContainer = 0xFF1A122E.toInt(),
                    surfaceContainerHigh = 0xFF261B42.toInt(),
                    onSurface = 0xFFFFFFFF.toInt(),
                    onSurfaceVariant = 0xFFD2C4EB.toInt(),
                    outline = 0xFF634E8C.toInt(),
                    background = 0xFF05030A.toInt(),
                    skyColors = listOf(0xFF151026.toInt(), 0xFF0F0B1C.toInt(), 0xFF0A0713.toInt(), 0xFF05030A.toInt()),
                    skyGlowColor = 0x44B388FF.toInt(),
                    glassCardBg = 0x80FFFFFF.toInt(),
                    glassCardHighBg = 0x99FFFFFF.toInt()
                )
                WearConditionCode.SNOW -> WearExpressiveColorTokens(
                    primary = 0xFFC4EEFF.toInt(),
                    onPrimary = 0xFF073245.toInt(),
                    primaryContainer = 0xFF1F4D63.toInt(),
                    onPrimaryContainer = 0xFFE6F8FF.toInt(),
                    secondary = 0xFFD9EEFF.toInt(),
                    secondaryContainer = 0xFF203647.toInt(),
                    onSecondaryContainer = 0xFFECF7FF.toInt(),
                    tertiary = 0xFF93C5FD.toInt(),
                    surfaceContainer = 0xFF152533.toInt(),
                    surfaceContainerHigh = 0xFF1F3547.toInt(),
                    onSurface = 0xFFFFFFFF.toInt(),
                    onSurfaceVariant = 0xFFC7DCEB.toInt(),
                    outline = 0xFF53758F.toInt(),
                    background = 0xFF050A10.toInt(),
                    skyColors = listOf(0xFF13202C.toInt(), 0xFF0E1822.toInt(), 0xFF091119.toInt(), 0xFF050A10.toInt()),
                    skyGlowColor = 0x3D9ED8FF.toInt(),
                    glassCardBg = 0x80FFFFFF.toInt(),
                    glassCardHighBg = 0x99FFFFFF.toInt()
                )
                WearConditionCode.FOG -> WearExpressiveColorTokens(
                    primary = 0xFFC2D4DC.toInt(),
                    onPrimary = 0xFF182830.toInt(),
                    primaryContainer = 0xFF2B3F4A.toInt(),
                    onPrimaryContainer = 0xFFE5F0F5.toInt(),
                    secondary = 0xFFB6C9D1.toInt(),
                    secondaryContainer = 0xFF23323B.toInt(),
                    onSecondaryContainer = 0xFFE0ECF2.toInt(),
                    tertiary = 0xFFA6D4C2.toInt(),
                    surfaceContainer = 0xFF1A242B.toInt(),
                    surfaceContainerHigh = 0xFF24323B.toInt(),
                    onSurface = 0xFFFFFFFF.toInt(),
                    onSurfaceVariant = 0xFFC3D1D9.toInt(),
                    outline = 0xFF566B78.toInt(),
                    background = 0xFF06090B.toInt(),
                    skyColors = listOf(0xFF161E24.toInt(), 0xFF10171B.toInt(), 0xFF0B1013.toInt(), 0xFF06090B.toInt()),
                    skyGlowColor = 0x33A4BBC7.toInt(),
                    glassCardBg = 0x80FFFFFF.toInt(),
                    glassCardHighBg = 0x99FFFFFF.toInt()
                )
            }
        } else {
            // ===== 昼間（スマホ版 Color.kt の鮮やかな青空・曇り・雨・雷雨・雪・霧スカイ）=====
            when (condition) {
                WearConditionCode.CLEAR -> WearExpressiveColorTokens(
                    primary = 0xFFFFFFFF.toInt(),
                    onPrimary = 0xFF004B75.toInt(),
                    primaryContainer = 0xFF0F6CA6.toInt(),
                    onPrimaryContainer = 0xFFFFFFFF.toInt(),
                    secondary = 0xFFFFE58F.toInt(),
                    secondaryContainer = 0xFF1A5A8C.toInt(),
                    onSecondaryContainer = 0xFFFFFFFF.toInt(),
                    tertiary = 0xFFFFD180.toInt(),
                    surfaceContainer = 0xFF1A5E91.toInt(),
                    surfaceContainerHigh = 0xFF154E7A.toInt(),
                    onSurface = 0xFFFFFFFF.toInt(),
                    onSurfaceVariant = 0xFFE3F2FF.toInt(),
                    outline = 0xFF8CC8F5.toInt(),
                    background = 0xFF2881C0.toInt(),
                    skyColors = listOf(0xFF5CAAE6.toInt(), 0xFF3892D0.toInt(), 0xFF2881C0.toInt(), 0xFF2E88C8.toInt()),
                    skyGlowColor = 0x66FFF4B8.toInt(),
                    glassCardBg = 0x99FFFFFF.toInt(),
                    glassCardHighBg = 0xB3FFFFFF.toInt()
                )
                WearConditionCode.FEW_CLOUDS -> WearExpressiveColorTokens(
                    primary = 0xFFFFFFFF.toInt(),
                    onPrimary = 0xFF0A4973.toInt(),
                    primaryContainer = 0xFF1A6BA1.toInt(),
                    onPrimaryContainer = 0xFFFFFFFF.toInt(),
                    secondary = 0xFFFFE699.toInt(),
                    secondaryContainer = 0xFF1F5885.toInt(),
                    onSecondaryContainer = 0xFFFFFFFF.toInt(),
                    tertiary = 0xFFFFCC80.toInt(),
                    surfaceContainer = 0xFF1E5D8C.toInt(),
                    surfaceContainerHigh = 0xFF184D75.toInt(),
                    onSurface = 0xFFFFFFFF.toInt(),
                    onSurfaceVariant = 0xFFE2F1FC.toInt(),
                    outline = 0xFF8EC5EB.toInt(),
                    background = 0xFF2D7EBA.toInt(),
                    skyColors = listOf(0xFF56A4E2.toInt(), 0xFF3B8DC8.toInt(), 0xFF2D7EBA.toInt(), 0xFF3486C2.toInt()),
                    skyGlowColor = 0x52FFF5CC.toInt(),
                    glassCardBg = 0x99FFFFFF.toInt(),
                    glassCardHighBg = 0xB3FFFFFF.toInt()
                )
                WearConditionCode.CLOUDY -> WearExpressiveColorTokens(
                    primary = 0xFFFFFFFF.toInt(),
                    onPrimary = 0xFF2A3B4C.toInt(),
                    primaryContainer = 0xFF4E6275.toInt(),
                    onPrimaryContainer = 0xFFFFFFFF.toInt(),
                    secondary = 0xFFDCE7F2.toInt(),
                    secondaryContainer = 0xFF425466.toInt(),
                    onSecondaryContainer = 0xFFFFFFFF.toInt(),
                    tertiary = 0xFFB7E0D3.toInt(),
                    surfaceContainer = 0xFF455769.toInt(),
                    surfaceContainerHigh = 0xFF374757.toInt(),
                    onSurface = 0xFFFFFFFF.toInt(),
                    onSurfaceVariant = 0xFFE5EEF5.toInt(),
                    outline = 0xFFA2B5C7.toInt(),
                    background = 0xFF7B8E9F.toInt(),
                    skyColors = listOf(0xFF7B8E9F.toInt(), 0xFF8FA2B3.toInt(), 0xFFA5B6C6.toInt(), 0xFFBDCCD8.toInt()),
                    skyGlowColor = 0x40E2ECF5.toInt(),
                    glassCardBg = 0x99FFFFFF.toInt(),
                    glassCardHighBg = 0xB3FFFFFF.toInt()
                )
                WearConditionCode.RAIN, WearConditionCode.HEAVY_RAIN -> WearExpressiveColorTokens(
                    primary = 0xFFE0F4FF.toInt(),
                    onPrimary = 0xFF12324A.toInt(),
                    primaryContainer = 0xFF2D4F6B.toInt(),
                    onPrimaryContainer = 0xFFFFFFFF.toInt(),
                    secondary = 0xFF9BE0FF.toInt(),
                    secondaryContainer = 0xFF274259.toInt(),
                    onSecondaryContainer = 0xFFEAF7FF.toInt(),
                    tertiary = 0xFF7CE8D8.toInt(),
                    surfaceContainer = 0xFF2D4459.toInt(),
                    surfaceContainerHigh = 0xFF223647.toInt(),
                    onSurface = 0xFFFFFFFF.toInt(),
                    onSurfaceVariant = 0xFFD6E6F2.toInt(),
                    outline = 0xFF7C9CB5.toInt(),
                    background = 0xFF50687E.toInt(),
                    skyColors = listOf(0xFF50687E.toInt(), 0xFF647C92.toInt(), 0xFF7A91A6.toInt(), 0xFF96ABC0.toInt()),
                    skyGlowColor = 0x3A8CD4FF.toInt(),
                    glassCardBg = 0x99FFFFFF.toInt(),
                    glassCardHighBg = 0xB3FFFFFF.toInt()
                )
                WearConditionCode.THUNDERSTORM -> WearExpressiveColorTokens(
                    primary = 0xFFE7DAFF.toInt(),
                    onPrimary = 0xFF28194D.toInt(),
                    primaryContainer = 0xFF4A3678.toInt(),
                    onPrimaryContainer = 0xFFFFFFFF.toInt(),
                    secondary = 0xFFFFD86B.toInt(),
                    secondaryContainer = 0xFF372859.toInt(),
                    onSecondaryContainer = 0xFFF3ECFF.toInt(),
                    tertiary = 0xFFFFB74D.toInt(),
                    surfaceContainer = 0xFF2E234A.toInt(),
                    surfaceContainerHigh = 0xFF231A3B.toInt(),
                    onSurface = 0xFFFFFFFF.toInt(),
                    onSurfaceVariant = 0xFFDFD4F5.toInt(),
                    outline = 0xFF8872B3.toInt(),
                    background = 0xFF2E294E.toInt(),
                    skyColors = listOf(0xFF1E1B38.toInt(), 0xFF2E294E.toInt(), 0xFF453966.toInt(), 0xFF5E497C.toInt()),
                    skyGlowColor = 0x4DD1B3FF.toInt(),
                    glassCardBg = 0x8CFFFFFF.toInt(),
                    glassCardHighBg = 0xA8FFFFFF.toInt()
                )
                WearConditionCode.SNOW -> WearExpressiveColorTokens(
                    primary = 0xFFFFFFFF.toInt(),
                    onPrimary = 0xFF1A4361.toInt(),
                    primaryContainer = 0xFF437196.toInt(),
                    onPrimaryContainer = 0xFFFFFFFF.toInt(),
                    secondary = 0xFFE3F4FF.toInt(),
                    secondaryContainer = 0xFF375F80.toInt(),
                    onSecondaryContainer = 0xFFFFFFFF.toInt(),
                    tertiary = 0xFFB8E2FF.toInt(),
                    surfaceContainer = 0xFF3E678A.toInt(),
                    surfaceContainerHigh = 0xFF315573.toInt(),
                    onSurface = 0xFFFFFFFF.toInt(),
                    onSurfaceVariant = 0xFFE8F4FC.toInt(),
                    outline = 0xFFA3C7E0.toInt(),
                    background = 0xFF789DBB.toInt(),
                    skyColors = listOf(0xFF789DBB.toInt(), 0xFF90B1CC.toInt(), 0xFFAEC8DD.toInt(), 0xFFCDE0EE.toInt()),
                    skyGlowColor = 0x52FFFFFF.toInt(),
                    glassCardBg = 0x99FFFFFF.toInt(),
                    glassCardHighBg = 0xB3FFFFFF.toInt()
                )
                WearConditionCode.FOG -> WearExpressiveColorTokens(
                    primary = 0xFFFFFFFF.toInt(),
                    onPrimary = 0xFF2B3B45.toInt(),
                    primaryContainer = 0xFF546672.toInt(),
                    onPrimaryContainer = 0xFFFFFFFF.toInt(),
                    secondary = 0xFFE0EAEE.toInt(),
                    secondaryContainer = 0xFF465762.toInt(),
                    onSecondaryContainer = 0xFFFFFFFF.toInt(),
                    tertiary = 0xFFC5E3DA.toInt(),
                    surfaceContainer = 0xFF4D5E69.toInt(),
                    surfaceContainerHigh = 0xFF3E4D57.toInt(),
                    onSurface = 0xFFFFFFFF.toInt(),
                    onSurfaceVariant = 0xFFE8F0F5.toInt(),
                    outline = 0xFFAABBC4.toInt(),
                    background = 0xFF8896A0.toInt(),
                    skyColors = listOf(0xFF8896A0.toInt(), 0xFF9EACB6.toInt(), 0xFFB5C2CB.toInt(), 0xFFD0DCE3.toInt()),
                    skyGlowColor = 0x44EAF2F5.toInt(),
                    glassCardBg = 0x99FFFFFF.toInt(),
                    glassCardHighBg = 0xB3FFFFFF.toInt()
                )
            }
        }
    }

    /**
     * 降水強度 (mm/h) に応じた高コントラストな M3 Expressive バーカラー。
     */
    fun precipitationBarColor(mmPerHour: Double): Int = when {
        mmPerHour <= 0.05 -> 0x66FFFFFF.toInt()   // 降雨なしベースドット（空背景上で綺麗に浮く白半透明）
        mmPerHour < 1.0 -> 0xFF93E2FF.toInt()     // 霧雨・弱い雨
        mmPerHour < 4.0 -> 0xFF38BDF8.toInt()     // 弱い雨
        mmPerHour < 10.0 -> 0xFF3B82F6.toInt()    // やや強い雨
        mmPerHour < 20.0 -> 0xFFFACC15.toInt()    // 強い雨
        mmPerHour < 35.0 -> 0xFFFB923C.toInt()    // 激しい雨
        else -> 0xFFF43F5E.toInt()                // 猛烈な雨
    }

    /**
     * US AQI (0..500) に応じた標準カテゴリカラー。
     */
    fun aqiColor(usAqi: Int): Int = when {
        usAqi <= 50 -> 0xFF4ADE80.toInt()
        usAqi <= 100 -> 0xFFFACC15.toInt()
        usAqi <= 150 -> 0xFFFB923C.toInt()
        usAqi <= 200 -> 0xFFF87171.toInt()
        usAqi <= 300 -> 0xFFC084FC.toInt()
        else -> 0xFFE11D48.toInt()
    }

    /**
     * UV 指数 (0..11+) に応じたカラー。
     */
    fun uvColor(uvIndex: Int): Int = when {
        uvIndex <= 2 -> 0xFF4ADE80.toInt()
        uvIndex <= 5 -> 0xFFFACC15.toInt()
        uvIndex <= 7 -> 0xFFFB923C.toInt()
        uvIndex <= 10 -> 0xFFF87171.toInt()
        else -> 0xFFC084FC.toInt()
    }
}
