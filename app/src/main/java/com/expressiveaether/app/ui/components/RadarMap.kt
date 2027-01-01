package com.expressiveaether.app.ui.components

import android.content.ComponentCallbacks2
import android.content.res.Configuration
import android.graphics.Color as AndroidColor
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.expressiveaether.app.data.City
import com.expressiveaether.app.data.RadarFrameTimeline
import com.expressiveaether.app.data.WatchMapData
import com.expressiveaether.app.data.WatchMapPoint
import com.expressiveaether.app.data.WatchMapPointRole
import org.maplibre.android.MapLibre
import org.maplibre.android.camera.CameraUpdateFactory
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.maps.MapView
import org.maplibre.android.maps.Style
import org.maplibre.android.style.expressions.Expression
import org.maplibre.android.style.layers.CircleLayer
import org.maplibre.android.style.layers.Property
import org.maplibre.android.style.layers.PropertyFactory
import org.maplibre.android.style.layers.RasterLayer
import org.maplibre.android.style.layers.SymbolLayer
import org.maplibre.android.style.sources.GeoJsonSource
import org.maplibre.android.style.sources.RasterSource
import org.maplibre.android.style.sources.TileSet

/**
 * Full-screen Weather Radar map (restored radar, rebuilt on MapLibre —
 * the 2026-11-30 WebView/Leaflet radar is NOT revived).
 *
 * Base layers are the same keyless pair as [WatchMap]: OpenFreeMap
 * "liberty" street style, or Esri World Imagery satellite, switchable
 * with the Street | Satellite chips. The RainViewer radar frame is a
 * raster layer above the base style; MapLibre's RasterSource has no
 * tile-swap API, so a frame change removes and re-adds the source/layer
 * (new tiles cross-fade via raster-fade-duration). The city marker sits
 * above the radar layer. All map gestures stay enabled — this map fills
 * its own screen, unlike the embedded detail maps.
 *
 * If the base style fails to load, [onError] fires so the caller can
 * surface a retry row; the map area itself never crashes the screen.
 */

private const val RADAR_SOURCE_ID = "radar-source"
private const val RADAR_LAYER_ID = "radar-layer"
private const val CITY_SOURCE_ID = "radar-city-source"
private const val CITY_CIRCLE_LAYER_ID = "radar-city-circle"
private const val CITY_LABEL_LAYER_ID = "radar-city-label"
private const val CITY_COLOR_HEX = "#2979FF"
private const val RADAR_OPACITY = 0.75f
private const val RADAR_FADE_MS = 250f
private const val INITIAL_ZOOM = 7.5

/**
 * RainViewer publishes radar tiles only up to z12; past that its server
 * returns grey "Zoom Level Not Supported" tiles. Capping the source makes
 * MapLibre stretch (overzoom) the z12 tiles at higher zooms instead.
 */
private const val RADAR_SOURCE_MAX_ZOOM = 12f

/** Mutable holder so async MapLibre callbacks can share state safely. */
private class RadarMapHolder {
    var map: MapLibreMap? = null
    var styleReady: Boolean = false
    var cameraMoved: Boolean = false
    var errorReported: Boolean = false
}

@Composable
fun RadarMap(
    city: City,
    cityLabel: String,
    frameTileUrl: String?,
    modifier: Modifier = Modifier,
    onError: () -> Unit = {}
) {
    val context = LocalContext.current
    val onErrorState = rememberUpdatedState(onError)
    val frameUrlState = rememberUpdatedState(frameTileUrl)
    val holder = remember { RadarMapHolder() }
    var mode by remember { mutableStateOf(WatchMapMode.STREET) }

    val mapView = remember {
        runCatching {
            if (!MapLibre.hasInstance()) {
                MapLibre.getInstance(context.applicationContext)
            }
            MapView(context).apply { onCreate(null) }
        }.getOrNull()
    }

    if (mapView == null) {
        LaunchedEffect(Unit) { onErrorState.value() }
        return
    }

    // MapView lifecycle, driven by the host lifecycle.
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, mapView) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> mapView.onStart()
                Lifecycle.Event.ON_RESUME -> mapView.onResume()
                Lifecycle.Event.ON_PAUSE -> mapView.onPause()
                Lifecycle.Event.ON_STOP -> mapView.onStop()
                Lifecycle.Event.ON_DESTROY -> mapView.onDestroy()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            runCatching { mapView.onDestroy() }
        }
    }

    // Forward low-memory warnings to the map.
    DisposableEffect(context, mapView) {
        val callbacks = object : ComponentCallbacks2 {
            override fun onLowMemory() {
                mapView.onLowMemory()
            }

            override fun onTrimMemory(level: Int) {
                if (level >= ComponentCallbacks2.TRIM_MEMORY_RUNNING_CRITICAL) {
                    mapView.onLowMemory()
                }
            }

            override fun onConfigurationChanged(newConfig: Configuration) = Unit
        }
        context.registerComponentCallbacks(callbacks)
        onDispose { context.unregisterComponentCallbacks(callbacks) }
    }

    // Initial map setup + style load.
    LaunchedEffect(mapView) {
        mapView.addOnDidFailLoadingMapListener {
            if (!holder.errorReported) {
                holder.errorReported = true
                onErrorState.value()
            }
        }
        mapView.getMapAsync { map ->
            holder.map = map
            runCatching {
                map.uiSettings.apply {
                    isAttributionEnabled = false // attribution is shown as our own caption
                    isLogoEnabled = false
                }
            }
            // Map-level cap (survives style reloads): no tile source in this
            // app serves data past z18.
            runCatching { map.setMaxZoomPreference(MAP_MAX_ZOOM_PREFERENCE) }
            applyRadarStyle(map, holder, mode, city, cityLabel, frameUrlState.value)
        }
    }

    // Re-apply the style when the user toggles Street/Satellite.
    LaunchedEffect(mode) {
        val map = holder.map ?: return@LaunchedEffect
        if (holder.styleReady) {
            applyRadarStyle(map, holder, mode, city, cityLabel, frameUrlState.value)
        }
    }

    // Swap the radar frame when the animation/scrub position changes.
    LaunchedEffect(frameTileUrl) {
        val map = holder.map ?: return@LaunchedEffect
        if (holder.styleReady) {
            val style = runCatching { map.style }.getOrNull() ?: return@LaunchedEffect
            runCatching { setRadarFrame(style, frameTileUrl) }
        }
    }

    Box(modifier = modifier) {
        AndroidView(
            factory = { mapView },
            modifier = Modifier.matchParentSize()
        )

        // Street / Satellite toggle (same chips as WatchMap).
        Row(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(10.dp)
                .background(
                    color = Color.Black.copy(alpha = 0.45f),
                    shape = RoundedCornerShape(50)
                )
                .padding(3.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            WatchModeChip(
                label = "Street",
                selected = mode == WatchMapMode.STREET,
                onClick = { mode = WatchMapMode.STREET }
            )
            WatchModeChip(
                label = "Satellite",
                selected = mode == WatchMapMode.SATELLITE,
                onClick = { mode = WatchMapMode.SATELLITE }
            )
        }

        // Attribution: radar provider + the active base layer's credit.
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .background(
                    color = Color.Black.copy(alpha = 0.45f),
                    shape = RoundedCornerShape(topEnd = 8.dp)
                )
                .padding(horizontal = 7.dp, vertical = 3.dp)
        ) {
            Text(
                text = "Radar: RainViewer",
                fontSize = 10.sp,
                color = Color.White
            )
            Text(
                text = if (mode == WatchMapMode.STREET) STREET_ATTRIBUTION else SATELLITE_ATTRIBUTION,
                fontSize = 10.sp,
                color = Color.White
            )
        }
    }
}

/** Loads the base style for [mode], then adds radar + city marker on top. */
private fun applyRadarStyle(
    map: MapLibreMap,
    holder: RadarMapHolder,
    mode: WatchMapMode,
    city: City,
    cityLabel: String,
    frameTileUrl: String?
) {
    val builder = when (mode) {
        WatchMapMode.STREET -> Style.Builder().fromUri(STREET_STYLE_URL)
        WatchMapMode.SATELLITE -> Style.Builder().fromJson(SATELLITE_STYLE_JSON)
    }
    holder.styleReady = false
    runCatching {
        map.setStyle(builder) { style ->
            holder.styleReady = true
            runCatching { setRadarFrame(style, frameTileUrl) }
            runCatching { addCityMarker(style, city, cityLabel) }
            if (!holder.cameraMoved) {
                holder.cameraMoved = true
                runCatching {
                    map.moveCamera(
                        CameraUpdateFactory.newLatLngZoom(
                            LatLng(city.latitude, city.longitude),
                            INITIAL_ZOOM
                        )
                    )
                }
            }
        }
    }
}

/**
 * (Re)creates the radar raster source/layer for [tileUrl]; a null URL
 * removes the overlay. The layer is kept below the city marker layers.
 */
private fun setRadarFrame(style: Style, tileUrl: String?) {
    if (style.getLayer(RADAR_LAYER_ID) != null) {
        style.removeLayer(RADAR_LAYER_ID)
    }
    if (style.getSource(RADAR_SOURCE_ID) != null) {
        style.removeSource(RADAR_SOURCE_ID)
    }
    if (tileUrl == null) return
    val effectiveMaxZoom = if (tileUrl.contains("rainviewer.com", ignoreCase = true)) {
        minOf(RADAR_SOURCE_MAX_ZOOM, 7f)
    } else {
        RADAR_SOURCE_MAX_ZOOM
    }
    val tileSet = TileSet("2.2.0", tileUrl).apply {
        maxZoom = effectiveMaxZoom
    }
    style.addSource(
        RasterSource(
            RADAR_SOURCE_ID,
            tileSet,
            RadarFrameTimeline.TILE_SIZE
        )
    )
    val layer = RasterLayer(RADAR_LAYER_ID, RADAR_SOURCE_ID).withProperties(
        PropertyFactory.rasterOpacity(RADAR_OPACITY),
        PropertyFactory.rasterFadeDuration(RADAR_FADE_MS)
    )
    if (style.getLayer(CITY_CIRCLE_LAYER_ID) != null) {
        style.addLayerBelow(layer, CITY_CIRCLE_LAYER_ID)
    } else {
        style.addLayer(layer)
    }
}

/** City marker: a blue circle plus the city name label, above the radar. */
private fun addCityMarker(style: Style, city: City, cityLabel: String) {
    val point = WatchMapPoint(
        lat = city.latitude,
        lon = city.longitude,
        label = cityLabel,
        colorHex = CITY_COLOR_HEX,
        role = WatchMapPointRole.CITY
    )
    style.addSource(GeoJsonSource(CITY_SOURCE_ID, WatchMapData.pointsGeoJson(listOf(point))))
    style.addLayer(
        CircleLayer(CITY_CIRCLE_LAYER_ID, CITY_SOURCE_ID).withProperties(
            PropertyFactory.circleColor(CITY_COLOR_HEX),
            PropertyFactory.circleRadius(point.radius.toFloat()),
            PropertyFactory.circleStrokeColor(AndroidColor.WHITE),
            PropertyFactory.circleStrokeWidth(2f),
            PropertyFactory.circleOpacity(0.95f)
        )
    )
    style.addLayer(
        SymbolLayer(CITY_LABEL_LAYER_ID, CITY_SOURCE_ID).withProperties(
            PropertyFactory.textField(Expression.get("name")),
            PropertyFactory.textFont(arrayOf("Noto Sans Regular")),
            PropertyFactory.textSize(12.5f),
            PropertyFactory.textColor(AndroidColor.parseColor("#1A1A1A")),
            PropertyFactory.textHaloColor(AndroidColor.WHITE),
            PropertyFactory.textHaloWidth(1.6f),
            PropertyFactory.textOffset(arrayOf(0f, 1.6f)),
            PropertyFactory.textAnchor(Property.TEXT_ANCHOR_TOP),
            PropertyFactory.textMaxWidth(10f)
        )
    )
}
