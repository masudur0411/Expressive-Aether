package io.github.nemynew.expressiveweather.wearsync

/**
 * スマホ (:app) と Wear OS (:wear) 間で共通使用する Wearable Data Layer のパス・キー定数。
 */
object WearSyncPaths {
    const val PATH_WEATHER_SNAPSHOT = "/expressive_weather/snapshot"
    const val KEY_PAYLOAD_JSON = "payload_json"
    const val KEY_UPDATED_AT_MS = "updated_at_ms"

    const val PATH_REQUEST_REFRESH = "/expressive_weather/request_refresh"

    const val CAPABILITY_PHONE_APP = "expressive_weather_phone"
    const val CAPABILITY_WEAR_APP = "expressive_weather_wear"
}
