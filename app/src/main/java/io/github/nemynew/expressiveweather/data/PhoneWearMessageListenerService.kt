package io.github.nemynew.expressiveweather.data

import android.util.Log
import com.google.android.gms.wearable.MessageEvent
import com.google.android.gms.wearable.WearableListenerService
import io.github.nemynew.expressiveweather.wearsync.WearSyncPaths
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

/**
 * Wear OS からの即時更新リクエスト (/expressive_weather/request_refresh) を受信し、
 * 最新天気を再取得して DataClient へ即座にプッシュするリスナーサービス。
 */
class PhoneWearMessageListenerService : WearableListenerService() {
    private val serviceScope = CoroutineScope(Dispatchers.IO + SupervisorJob())

    override fun onMessageReceived(messageEvent: MessageEvent) {
        if (messageEvent.path == WearSyncPaths.PATH_REQUEST_REFRESH) {
            Log.d(TAG, "Received Wear refresh request from node=${messageEvent.sourceNodeId}")
            val appCtx = applicationContext
            serviceScope.launch {
                try {
                    val manager = WeatherBackgroundUpdateManager.getInstance(appCtx)
                    val refreshed = manager.performBackgroundWeatherUpdate(isForced = true)
                    if (!refreshed) {
                        WearWeatherSyncPublisher.publishFromCache(appCtx)
                    }
                } catch (e: Exception) {
                    Log.w(TAG, "Wear refresh request failed: ${e.message}")
                    WearWeatherSyncPublisher.publishFromCache(appCtx)
                }
            }
        }
    }

    override fun onDestroy() {
        serviceScope.cancel()
        super.onDestroy()
    }

    companion object {
        private const val TAG = "PhoneWearMsgListener"
    }
}
