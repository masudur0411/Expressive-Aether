package io.github.nemynew.expressiveweather.wearsync

import java.util.Locale

/**
 * Wear OS タイル・コンプリケーション・コンパニオンアプリ共通の全 10 言語ローカライズ。
 * スマホ版 AppLanguage (ja / ko / zh-CN / zh-TW / en / es / fr / pt / ru / vi) と 100% 一致。
 */
object WearLocalization {

    val SUPPORTED_LANGUAGES: List<String> = listOf(
        "ja", "ko", "zh-Hans", "zh-Hant", "en", "es", "fr", "pt", "ru", "vi"
    )

    fun deviceLanguageCode(locale: Locale = Locale.getDefault()): String =
        normalizeLanguageCode(locale.toLanguageTag())

    fun normalizeLanguageCode(raw: String?): String {
        val code = raw?.trim()?.replace('_', '-').orEmpty()
        val lower = code.lowercase(Locale.ROOT)
        return when {
            lower.startsWith("ja") -> "ja"
            lower.startsWith("ko") -> "ko"
            lower.startsWith("zh-hant") ||
                lower == "zh-tw" ||
                lower == "zh-hk" ||
                lower == "zh-mo" ||
                lower.contains("-tw") ||
                lower.contains("-hk") ||
                lower.contains("-mo") -> "zh-Hant"
            lower.startsWith("zh") -> "zh-Hans"
            lower.startsWith("es") -> "es"
            lower.startsWith("fr") -> "fr"
            lower.startsWith("pt") -> "pt"
            lower.startsWith("ru") -> "ru"
            lower.startsWith("vi") -> "vi"
            else -> "en"
        }
    }

    fun conditionLabel(condition: WearConditionCode, lang: String): String {
        val l = normalizeLanguageCode(lang)
        return when (condition) {
            WearConditionCode.CLEAR -> when (l) {
                "ja" -> "快晴"; "ko" -> "맑음"; "zh-Hans" -> "晴朗"; "zh-Hant" -> "晴朗"
                "es" -> "Despejado"; "fr" -> "Dégagé"; "pt" -> "Limpo"; "ru" -> "Ясно"; "vi" -> "Quang đãng"
                else -> "Clear"
            }
            WearConditionCode.FEW_CLOUDS -> when (l) {
                "ja" -> "晴れ時々曇り"; "ko" -> "구름 조금"; "zh-Hans" -> "多云"; "zh-Hant" -> "多雲"
                "es" -> "Nuboso"; "fr" -> "Peu nuageux"; "pt" -> "Parcial"; "ru" -> "Облачно"; "vi" -> "Ít mây"
                else -> "Partly Cloudy"
            }
            WearConditionCode.CLOUDY -> when (l) {
                "ja" -> "曇り"; "ko" -> "흐림"; "zh-Hans" -> "阴天"; "zh-Hant" -> "陰天"
                "es" -> "Cubierto"; "fr" -> "Couvert"; "pt" -> "Nublado"; "ru" -> "Пасмурно"; "vi" -> "Nhiều mây"
                else -> "Cloudy"
            }
            WearConditionCode.RAIN -> when (l) {
                "ja" -> "雨"; "ko" -> "비"; "zh-Hans" -> "降雨"; "zh-Hant" -> "降雨"
                "es" -> "Lluvia"; "fr" -> "Pluie"; "pt" -> "Chuva"; "ru" -> "Дождь"; "vi" -> "Mưa"
                else -> "Rain"
            }
            WearConditionCode.HEAVY_RAIN -> when (l) {
                "ja" -> "強い雨"; "ko" -> "강한 비"; "zh-Hans" -> "大雨"; "zh-Hant" -> "大雨"
                "es" -> "Lluvia fuerte"; "fr" -> "Forte pluie"; "pt" -> "Chuva forte"; "ru" -> "Ливень"; "vi" -> "Mưa to"
                else -> "Heavy Rain"
            }
            WearConditionCode.THUNDERSTORM -> when (l) {
                "ja" -> "雷雨"; "ko" -> "뇌우"; "zh-Hans" -> "雷雨"; "zh-Hant" -> "雷雨"
                "es" -> "Tormenta"; "fr" -> "Orage"; "pt" -> "Tempestade"; "ru" -> "Гроза"; "vi" -> "Dông"
                else -> "Storm"
            }
            WearConditionCode.SNOW -> when (l) {
                "ja" -> "雪"; "ko" -> "눈"; "zh-Hans" -> "降雪"; "zh-Hant" -> "降雪"
                "es" -> "Nieve"; "fr" -> "Neige"; "pt" -> "Neve"; "ru" -> "Снег"; "vi" -> "Tuyết"
                else -> "Snow"
            }
            WearConditionCode.FOG -> when (l) {
                "ja" -> "霧"; "ko" -> "안개"; "zh-Hans" -> "雾"; "zh-Hant" -> "霧"
                "es" -> "Niebla"; "fr" -> "Brouillard"; "pt" -> "Nevoeiro"; "ru" -> "Туман"; "vi" -> "Sương mù"
                else -> "Fog"
            }
        }
    }

    fun nowLabel(lang: String): String = when (normalizeLanguageCode(lang)) {
        "ja" -> "現在"; "ko" -> "현재"; "zh-Hans" -> "现在"; "zh-Hant" -> "現在"
        "es" -> "Ahora"; "fr" -> "Maint."; "pt" -> "Agora"; "ru" -> "Сейчас"; "vi" -> "Nay"
        else -> "Now"
    }

    fun todayLabel(lang: String): String = when (normalizeLanguageCode(lang)) {
        "ja" -> "今日"; "ko" -> "오늘"; "zh-Hans" -> "今天"; "zh-Hant" -> "今天"
        "es" -> "Hoy"; "fr" -> "Auj."; "pt" -> "Hoje"; "ru" -> "Сег."; "vi" -> "H.nay"
        else -> "Today"
    }

    fun currentLocationLabel(lang: String): String = when (normalizeLanguageCode(lang)) {
        "ja" -> "現在地"; "ko" -> "현재 위치"; "zh-Hans" -> "当前位置"; "zh-Hant" -> "目前位置"
        "es" -> "Ubicación"; "fr" -> "Position"; "pt" -> "Local"; "ru" -> "Текущее"; "vi" -> "Vị trí"
        else -> "Current"
    }

    fun defaultCityLabel(lang: String): String = when (normalizeLanguageCode(lang)) {
        "ja" -> "東京"; "ko" -> "도쿄"; "zh-Hans" -> "东京"; "zh-Hant" -> "東京"
        "es" -> "Tokio"; "fr" -> "Tokyo"; "pt" -> "Tóquio"; "ru" -> "Токио"; "vi" -> "Tokyo"
        else -> "Tokyo"
    }

    fun defaultCountryLabel(lang: String): String = when (normalizeLanguageCode(lang)) {
        "ja" -> "日本"; "ko" -> "일본"; "zh-Hans" -> "日本"; "zh-Hant" -> "日本"
        "es" -> "Japón"; "fr" -> "Japon"; "pt" -> "Japão"; "ru" -> "Япония"; "vi" -> "Nhật Bản"
        else -> "Japan"
    }

    fun openDetailsLabel(lang: String): String = when (normalizeLanguageCode(lang)) {
        "ja" -> "詳細を見る"; "ko" -> "자세히"; "zh-Hans" -> "查看详情"; "zh-Hant" -> "查看詳情"
        "es" -> "Detalles"; "fr" -> "Détails"; "pt" -> "Detalhes"; "ru" -> "Подробнее"; "vi" -> "Chi tiết"
        else -> "Details"
    }

    fun refreshLabel(lang: String): String = when (normalizeLanguageCode(lang)) {
        "ja" -> "更新"; "ko" -> "새로고침"; "zh-Hans" -> "刷新"; "zh-Hant" -> "重新整理"
        "es" -> "Actualizar"; "fr" -> "Actualiser"; "pt" -> "Atualizar"; "ru" -> "Обновить"; "vi" -> "Làm mới"
        else -> "Refresh"
    }

    fun precipTitle(lang: String): String = when (normalizeLanguageCode(lang)) {
        "ja" -> "降水ミニグラフ"; "ko" -> "강수 미니 그래프"; "zh-Hans" -> "降水趋势"; "zh-Hant" -> "降水趨勢"
        "es" -> "Lluvia 60m"; "fr" -> "Pluie 60m"; "pt" -> "Chuva 60m"; "ru" -> "Осадки 60м"; "vi" -> "Mưa 60p"
        else -> "Rain 60m"
    }

    fun noRainNextHour(lang: String): String = when (normalizeLanguageCode(lang)) {
        "ja" -> "60分間 降雨なし"; "ko" -> "60분간 강수 없음"; "zh-Hans" -> "60分钟内无雨"; "zh-Hant" -> "60分鐘內無雨"
        "es" -> "Sin lluvia (60m)"; "fr" -> "Pas de pluie (60m)"; "pt" -> "Sem chuva (60m)"; "ru" -> "Без осадков"; "vi" -> "Không mưa (60p)"
        else -> "No rain next 60m"
    }

    fun rainInMinutes(minutes: Int, lang: String): String = when (normalizeLanguageCode(lang)) {
        "ja" -> "あと${minutes}分で雨"
        "ko" -> "${minutes}분 후 비"
        "zh-Hans" -> "${minutes}分钟后下雨"
        "zh-Hant" -> "${minutes}分鐘後下雨"
        "es" -> "Lluvia en ${minutes}m"
        "fr" -> "Pluie dans ${minutes}m"
        "pt" -> "Chuva em ${minutes}m"
        "ru" -> "Дождь через ${minutes}м"
        "vi" -> "Mưa sau ${minutes}p"
        else -> "Rain in ${minutes}m"
    }

    fun rainShortBadge(minutes: Int?, isRaining: Boolean, maxProb: Int, lang: String): String {
        val l = normalizeLanguageCode(lang)
        return when {
            isRaining -> when (l) {
                "ja" -> "降雨中"; "ko" -> "비"; "zh-Hans", "zh-Hant" -> "降雨"
                "es" -> "Lluvia"; "fr" -> "Pluie"; "pt" -> "Chuva"; "ru" -> "Дождь"; "vi" -> "Mưa"
                else -> "Rain"
            }
            minutes != null && minutes in 1..60 -> when (l) {
                "ja" -> "雨${minutes}分"; "ko" -> "비${minutes}분"; "zh-Hans", "zh-Hant" -> "${minutes}分"
                "ru" -> "${minutes}м"; "vi" -> "${minutes}p"
                else -> "${minutes}m"
            }
            else -> "$maxProb%"
        }
    }

    fun feelsLikeShort(lang: String): String = when (normalizeLanguageCode(lang)) {
        "ja" -> "体感"; "ko" -> "체감"; "zh-Hans" -> "体感"; "zh-Hant" -> "體感"
        "es" -> "Sens."; "fr" -> "Ress."; "pt" -> "Sens."; "ru" -> "Ощущ."; "vi" -> "Cảm giác"
        else -> "Feels"
    }

    fun aqiCategory(usAqi: Int, lang: String): String {
        val l = normalizeLanguageCode(lang)
        return when {
            usAqi <= 50 -> when (l) {
                "ja" -> "良好"; "ko" -> "좋음"; "zh-Hans", "zh-Hant" -> "良好"
                "es" -> "Buena"; "fr" -> "Bon"; "pt" -> "Bom"; "ru" -> "Хорошо"; "vi" -> "Tốt"
                else -> "Good"
            }
            usAqi <= 100 -> when (l) {
                "ja" -> "普通"; "ko" -> "보통"; "zh-Hans", "zh-Hant" -> "中等"
                "es" -> "Moderada"; "fr" -> "Modéré"; "pt" -> "Moderado"; "ru" -> "Умеренно"; "vi" -> "Trung bình"
                else -> "Moderate"
            }
            usAqi <= 150 -> when (l) {
                "ja" -> "やや悪い"; "ko" -> "민감군 주의"; "zh-Hans" -> "轻度污染"; "zh-Hant" -> "敏感注意"
                "es" -> "Sensible"; "fr" -> "Sensible"; "pt" -> "Sensível"; "ru" -> "Вредно*"; "vi" -> "Nhạy cảm"
                else -> "Sensitive"
            }
            usAqi <= 200 -> when (l) {
                "ja" -> "悪い"; "ko" -> "나쁨"; "zh-Hans" -> "中度污染"; "zh-Hant" -> "不健康"
                "es" -> "Mala"; "fr" -> "Mauvais"; "pt" -> "Ruim"; "ru" -> "Вредно"; "vi" -> "Kém"
                else -> "Unhealthy"
            }
            usAqi <= 300 -> when (l) {
                "ja" -> "非常に悪い"; "ko" -> "매우 나쁨"; "zh-Hans" -> "重度污染"; "zh-Hant" -> "非常不良"
                "es" -> "Muy mala"; "fr" -> "Très mauv."; "pt" -> "Muito ruim"; "ru" -> "Опасно"; "vi" -> "Rất kém"
                else -> "Very Bad"
            }
            else -> when (l) {
                "ja" -> "危険"; "ko" -> "위험"; "zh-Hans" -> "严重污染"; "zh-Hant" -> "危險"
                "es" -> "Peligrosa"; "fr" -> "Dangereux"; "pt" -> "Perigoso"; "ru" -> "Критично"; "vi" -> "Nguy hại"
                else -> "Hazardous"
            }
        }
    }

    fun uvCategory(uv: Int, lang: String): String {
        val l = normalizeLanguageCode(lang)
        return when {
            uv <= 2 -> when (l) {
                "ja" -> "弱い"; "ko" -> "낮음"; "zh-Hans", "zh-Hant" -> "弱"
                "es" -> "Bajo"; "fr" -> "Faible"; "pt" -> "Baixo"; "ru" -> "Низкий"; "vi" -> "Thấp"
                else -> "Low"
            }
            uv <= 5 -> when (l) {
                "ja" -> "中程度"; "ko" -> "보통"; "zh-Hans", "zh-Hant" -> "中等"
                "es" -> "Moderado"; "fr" -> "Modéré"; "pt" -> "Moderado"; "ru" -> "Средний"; "vi" -> "Trung bình"
                else -> "Moderate"
            }
            uv <= 7 -> when (l) {
                "ja" -> "強い"; "ko" -> "높음"; "zh-Hans" -> "强"; "zh-Hant" -> "強"
                "es" -> "Alto"; "fr" -> "Élevé"; "pt" -> "Alto"; "ru" -> "Высокий"; "vi" -> "Cao"
                else -> "High"
            }
            uv <= 10 -> when (l) {
                "ja" -> "非常に強い"; "ko" -> "매우 높음"; "zh-Hans" -> "很强"; "zh-Hant" -> "甚強"
                "es" -> "Muy alto"; "fr" -> "Très élevé"; "pt" -> "Muito alto"; "ru" -> "Очень выс."; "vi" -> "Rất cao"
                else -> "Very High"
            }
            else -> when (l) {
                "ja" -> "極端に強い"; "ko" -> "위험"; "zh-Hans" -> "极强"; "zh-Hant" -> "極強"
                "es" -> "Extremo"; "fr" -> "Extrême"; "pt" -> "Extremo"; "ru" -> "Экстрем."; "vi" -> "Cực độ"
                else -> "Extreme"
            }
        }
    }

    fun humidityLabel(lang: String): String = when (normalizeLanguageCode(lang)) {
        "ja" -> "湿度"; "ko" -> "습도"; "zh-Hans" -> "湿度"; "zh-Hant" -> "濕度"
        "es" -> "Humedad"; "fr" -> "Humidité"; "pt" -> "Umidade"; "ru" -> "Влажность"; "vi" -> "Độ ẩm"
        else -> "Humidity"
    }

    fun windLabel(lang: String): String = when (normalizeLanguageCode(lang)) {
        "ja" -> "風"; "ko" -> "바람"; "zh-Hans" -> "风速"; "zh-Hant" -> "風速"
        "es" -> "Viento"; "fr" -> "Vent"; "pt" -> "Vento"; "ru" -> "Ветер"; "vi" -> "Gió"
        else -> "Wind"
    }

    fun cardinalDirection(deg: Float, lang: String): String {
        val norm = ((deg % 360f) + 360f) % 360f
        val idx = ((norm + 22.5f) / 45f).toInt() % 8
        return when (normalizeLanguageCode(lang)) {
            "ja" -> listOf("北", "北東", "東", "南東", "南", "南西", "西", "北西")[idx]
            "ko" -> listOf("북", "북동", "동", "남동", "남", "남서", "서", "북서")[idx]
            "zh-Hans" -> listOf("北", "东北", "东", "东南", "南", "西南", "西", "西北")[idx]
            "zh-Hant" -> listOf("北", "東北", "東", "東南", "南", "西南", "西", "西北")[idx]
            "es", "pt" -> listOf("N", "NE", "E", "SE", "S", "SO", "O", "NO")[idx]
            "fr" -> listOf("N", "NE", "E", "SE", "S", "SO", "O", "NO")[idx]
            "ru" -> listOf("С", "СВ", "В", "ЮВ", "Ю", "ЮЗ", "З", "СЗ")[idx]
            "vi" -> listOf("B", "ĐB", "Đ", "ĐN", "N", "TN", "T", "TB")[idx]
            else -> listOf("N", "NE", "E", "SE", "S", "SW", "W", "NW")[idx]
        }
    }

    fun pressureLabel(lang: String): String = when (normalizeLanguageCode(lang)) {
        "ja" -> "気圧"; "ko" -> "기압"; "zh-Hans" -> "气压"; "zh-Hant" -> "氣壓"
        "es" -> "Presión"; "fr" -> "Pression"; "pt" -> "Pressão"; "ru" -> "Давление"; "vi" -> "Áp suất"
        else -> "Pressure"
    }

    fun hourlyTitle(lang: String): String = when (normalizeLanguageCode(lang)) {
        "ja" -> "時間別・週間予報"; "ko" -> "시간별·주간 예보"; "zh-Hans" -> "逐小时与周预报"; "zh-Hant" -> "逐小時與週預報"
        "es" -> "Por hora y semana"; "fr" -> "Heures et jours"; "pt" -> "Hora e semana"; "ru" -> "По часам и дням"; "vi" -> "Theo giờ & ngày"
        else -> "Hourly & Daily"
    }

    fun environmentTitle(lang: String): String = when (normalizeLanguageCode(lang)) {
        "ja" -> "空気質・UV"; "ko" -> "대기질·UV"; "zh-Hans" -> "空气质量与UV"; "zh-Hant" -> "空氣品質與UV"
        "es" -> "Aire y UV"; "fr" -> "Air et UV"; "pt" -> "Ar e UV"; "ru" -> "Воздух и УФ"; "vi" -> "Không khí & UV"
        else -> "Air & UV"
    }

    fun syncedFromPhoneLabel(lang: String): String = when (normalizeLanguageCode(lang)) {
        "ja" -> "スマホ連携中"; "ko" -> "폰 연동됨"; "zh-Hans" -> "手机已同步"; "zh-Hant" -> "手機已同步"
        "es" -> "Sinc. móvil"; "fr" -> "Sync. mobile"; "pt" -> "Sinc. celular"; "ru" -> "С телефона"; "vi" -> "Đồng bộ ĐT"
        else -> "Phone Synced"
    }

    fun standaloneLabel(lang: String): String = when (normalizeLanguageCode(lang)) {
        "ja" -> "ウォッチ単独取得"; "ko" -> "워치 단독 수신"; "zh-Hans" -> "手表独立获取"; "zh-Hant" -> "手錶獨立取得"
        "es" -> "Solo reloj"; "fr" -> "Montre seule"; "pt" -> "Relógio solo"; "ru" -> "Часы автономно"; "vi" -> "Đồng hồ độc lập"
        else -> "Watch Standalone"
    }

    fun visibilityLabel(lang: String): String = when (normalizeLanguageCode(lang)) {
        "ja" -> "視程"; "ko" -> "가시거리"; "zh-Hans" -> "能见度"; "zh-Hant" -> "能見度"
        "es" -> "Visibilidad"; "fr" -> "Visibilité"; "pt" -> "Visibilidade"; "ru" -> "Видимость"; "vi" -> "Tầm nhìn"
        else -> "Visibility"
    }

    fun visibilityQuality(km: Double, lang: String): String {
        val l = normalizeLanguageCode(lang)
        return when {
            km >= 10.0 -> when (l) {
                "ja" -> "見通し良好"; "ko" -> "매우 맑음"; "zh-Hans" -> "视野极佳"; "zh-Hant" -> "視野極佳"
                "es" -> "Despejado"; "fr" -> "Claire"; "pt" -> "Ótima"; "ru" -> "Ясно"; "vi" -> "Rất rõ"
                else -> "Clear"
            }
            km >= 5.0 -> when (l) {
                "ja" -> "良好"; "ko" -> "좋음"; "zh-Hans", "zh-Hant" -> "良好"
                "es" -> "Buena"; "fr" -> "Bonne"; "pt" -> "Boa"; "ru" -> "Хорошая"; "vi" -> "Tốt"
                else -> "Good"
            }
            km >= 2.0 -> when (l) {
                "ja" -> "やや霞み"; "ko" -> "약간 흐림"; "zh-Hans" -> "轻度雾霾"; "zh-Hant" -> "略微朦朧"
                "es" -> "Bruma"; "fr" -> "Brumeux"; "pt" -> "Neblina"; "ru" -> "Дымка"; "vi" -> "Mờ nhẹ"
                else -> "Hazy"
            }
            else -> when (l) {
                "ja" -> "視界不良"; "ko" -> "시야 불량"; "zh-Hans" -> "视野不佳"; "zh-Hant" -> "視野不佳"
                "es" -> "Baja"; "fr" -> "Faible"; "pt" -> "Baixa"; "ru" -> "Плохая"; "vi" -> "Kém"
                else -> "Poor"
            }
        }
    }

    fun sunLabel(lang: String): String = when (normalizeLanguageCode(lang)) {
        "ja" -> "太陽"; "ko" -> "태양"; "zh-Hans" -> "日出日落"; "zh-Hant" -> "日出日落"
        "es" -> "Sol"; "fr" -> "Soleil"; "pt" -> "Sol"; "ru" -> "Солнце"; "vi" -> "Mặt trời"
        else -> "Sun"
    }

    fun moonLabel(lang: String): String = when (normalizeLanguageCode(lang)) {
        "ja" -> "月の満ち欠け"; "ko" -> "달의 위상"; "zh-Hans" -> "月相"; "zh-Hant" -> "月相"
        "es" -> "Luna"; "fr" -> "Lune"; "pt" -> "Lua"; "ru" -> "Луна"; "vi" -> "Mặt trăng"
        else -> "Moon"
    }

    fun dewPointShort(lang: String): String = when (normalizeLanguageCode(lang)) {
        "ja" -> "露点"; "ko" -> "이슬점"; "zh-Hans" -> "露点"; "zh-Hant" -> "露點"
        "es" -> "Rocío"; "fr" -> "Rosée"; "pt" -> "Orvalho"; "ru" -> "Роса"; "vi" -> "Sương"
        else -> "Dew"
    }

    fun bentoTilesTitle(lang: String): String = when (normalizeLanguageCode(lang)) {
        "ja" -> "詳細タイル"; "ko" -> "상세 타일"; "zh-Hans" -> "详细卡片"; "zh-Hant" -> "詳細卡片"
        "es" -> "Detalles"; "fr" -> "Tuiles météo"; "pt" -> "Detalhes"; "ru" -> "Детали"; "vi" -> "Chi tiết"
        else -> "Weather Tiles"
    }

    fun windHumidityTitle(lang: String): String = when (normalizeLanguageCode(lang)) {
        "ja" -> "風・湿度・体感"; "ko" -> "바람·습도·체감"; "zh-Hans" -> "风速·湿度·体感"; "zh-Hant" -> "風速·濕度·體感"
        "es" -> "Viento y hum."; "fr" -> "Vent et hum."; "pt" -> "Vento e umid."; "ru" -> "Ветер и влажн."; "vi" -> "Gió & độ ẩm"
        else -> "Wind & Humidity"
    }

    fun sunMoonTitle(lang: String): String = when (normalizeLanguageCode(lang)) {
        "ja" -> "太陽・月相"; "ko" -> "태양·달"; "zh-Hans" -> "太阳与月相"; "zh-Hant" -> "太陽與月相"
        "es" -> "Sol y luna"; "fr" -> "Soleil et lune"; "pt" -> "Sol e lua"; "ru" -> "Солнце и луна"; "vi" -> "Mặt trời & trăng"
        else -> "Sun & Moon"
    }

    fun pressureVisTitle(lang: String): String = when (normalizeLanguageCode(lang)) {
        "ja" -> "気圧・視程"; "ko" -> "기압·가시거리"; "zh-Hans" -> "气压与能见度"; "zh-Hant" -> "氣壓與能見度"
        "es" -> "Presión y vis."; "fr" -> "Pression et vis."; "pt" -> "Pressão e vis."; "ru" -> "Давл. и видим."; "vi" -> "Áp suất & tầm nhìn"
        else -> "Pressure & Vis"
    }
}
