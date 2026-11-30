package com.expressiveaether.app.ui.screens

import android.annotation.SuppressLint
import android.net.Uri
import android.os.Bundle
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView

/**
 * Expressive Aether's own keyless radar screen.
 *
 * The upstream radar detail screen is built on the Google Maps SDK, which stays
 * blank without a Maps API key. This screen renders the same RainViewer radar
 * data over OpenStreetMap tiles in a WebView (Leaflet), so it works with no
 * API key and no billing account.
 */
class AetherRadarActivity : ComponentActivity() {

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val lat = intent.getDoubleExtra(EXTRA_LAT, 24.6337)
        val lon = intent.getDoubleExtra(EXTRA_LON, 87.8460)
        val name = intent.getStringExtra(EXTRA_NAME)?.takeIf { it.isNotBlank() } ?: "Pakur"
        val url = "file:///android_asset/radar.html?lat=$lat&lon=$lon&name=${Uri.encode(name)}"

        setContent {
            AndroidView(
                modifier = Modifier.fillMaxSize(),
                factory = { ctx ->
                    WebView(ctx).apply {
                        settings.javaScriptEnabled = true
                        settings.domStorageEnabled = true
                        webViewClient = WebViewClient()
                        loadUrl(url)
                    }
                }
            )
        }
    }

    companion object {
        const val EXTRA_LAT = "aether_lat"
        const val EXTRA_LON = "aether_lon"
        const val EXTRA_NAME = "aether_name"
    }
}
