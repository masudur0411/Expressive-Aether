package com.expressiveaether.app.ui.components

import android.content.ComponentCallbacks2
import android.content.res.Configuration
import android.graphics.Color as AndroidColor
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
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
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.expressiveaether.app.data.WatchMapData
import com.expressiveaether.app.data.WatchMapOverlay
import org.maplibre.android.MapLibre
import org.maplibre.android.camera.CameraUpdateFactory
import org.maplibre.android.geometry.LatLngBounds
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.maps.MapView
import org.maplibre.android.maps.Style
import org.maplibre.android.style.expressions.Expression
import org.maplibre.android.style.layers.CircleLayer
import org.maplibre.android.style.layers.LineLayer
import org.maplibre.android.style.layers.Property
import org.maplibre.android.style.layers.PropertyFactory
import org.maplibre.android.style.layers.SymbolLayer
import org.maplibre.android.style.sources.GeoJsonSource

/**
 * Shared real map for the Cyclone Watch and Flood Watch detail screens.
 *
 * Two user-switchable base styles, both keyless and free:
 *  - STREET: the OpenFreeMap "liberty" style (OpenStreetMap vector data).
 *  - SATELLITE: a style built in code with a single Esri World Imagery
 *    raster layer over a plain background.
 * Google tiles are never used.
 *
 * The overlay (points + polylines from [WatchMapData]) is re-added after
 * every style load, because switching styles discards all sources/layers.
 * The camera is fitted to the overlay bounds once, on first load. If the
 * style fails to load, [onError] is invoked so the caller can fall back
 * (the Cyclone screen falls back to its Canvas track plot).
 */

internal const val STREET_STYLE_URL = "https://tiles.openfreemap.org/styles/liberty"
internal const val STREET_ATTRIBUTION = "© OpenStreetMap contributors · OpenFreeMap"
internal const val SATELLITE_ATTRIBUTION = "Esri, Maxar, Earthstar Geographics"

/**
 * Hard ceiling for every map in the app: no base or overlay tile source
 * serves data beyond z18 (Esri World Imagery ends there and serves
 * "Map data not yet available" placeholders past it). Set on the map
 * itself, so it survives Street/Satellite style reloads.
 */
internal const val MAP_MAX_ZOOM_PREFERENCE = 18.0

/** Esri World Imagery as a hand-built style; glyphs come from OpenFreeMap
 *  (same host/fonts as the street style) so point labels render here too. */
internal val SATELLITE_STYLE_JSON = """
{
  "version": 8,
  "name": "Satellite",
  "glyphs": "https://tiles.openfreemap.org/fonts/{fontstack}/{range}.pbf",
  "sources": {
    "esri-world-imagery": {
      "type": "raster",
      "tiles": ["https://server.arcgisonline.com/ArcGIS/rest/services/World_Imagery/MapServer/tile/{z}/{y}/{x}"],
      "tileSize": 256,
      "maxzoom": 18,
      "attribution": "Esri, Maxar, Earthstar Geographics"
    }
  },
  "layers": [
    {
      "id": "watch-background",
      "type": "background",
      "paint": { "background-color": "#0B1D2A" }
    },
    {
      "id": "esri-world-imagery",
      "type": "raster",
      "source": "esri-world-imagery"
    }
  ]
}
""".trimIndent()

enum class WatchMapMode {
    STREET,
    SATELLITE
}

/** Mutable holder so async MapLibre callbacks can share state safely. */
private class WatchMapHolder {
    var map: MapLibreMap? = null
    var styleReady: Boolean = false
    var cameraFitted: Boolean = false
    var errorReported: Boolean = false
}

@Composable
fun WatchMap(
    overlay: WatchMapOverlay,
    modifier: Modifier = Modifier,
    onError: () -> Unit = {}
) {
    val context = LocalContext.current
    val onErrorState = rememberUpdatedState(onError)
    val overlayState = rememberUpdatedState(overlay)
    val holder = remember { WatchMapHolder() }
    var mode by remember { mutableStateOf(WatchMapMode.STREET) }
    val cameraPaddingPx = with(LocalDensity.current) { 44.dp.roundToPx() }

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
                    isCompassEnabled = false
                    isRotateGesturesEnabled = false
                    isTiltGesturesEnabled = false
                    // The detail screens scroll vertically; keep the map from
                    // trapping vertical drags. Pinch / double-tap zoom stays on.
                    isScrollGesturesEnabled = false
                }
            }
            // Map-level cap (survives style reloads): no tile source in this
            // app serves data past z18.
            runCatching { map.setMaxZoomPreference(MAP_MAX_ZOOM_PREFERENCE) }
            applyWatchStyle(map, holder, mode, overlayState.value, cameraPaddingPx)
        }
    }

    // Re-apply the style when the user toggles Street/Satellite.
    LaunchedEffect(mode) {
        val map = holder.map ?: return@LaunchedEffect
        if (holder.styleReady) {
            applyWatchStyle(map, holder, mode, overlayState.value, cameraPaddingPx)
        }
    }

    // Rebuild the style (simplest correct refresh) if the dataset changes.
    LaunchedEffect(overlay) {
        val map = holder.map ?: return@LaunchedEffect
        if (holder.styleReady) {
            applyWatchStyle(map, holder, mode, overlay, cameraPaddingPx)
        }
    }

    Box(modifier = modifier) {
        AndroidView(
            factory = { mapView },
            modifier = Modifier.matchParentSize()
        )

        // Street / Satellite toggle.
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

        // Attribution caption for the active base layer.
        Text(
            text = if (mode == WatchMapMode.STREET) STREET_ATTRIBUTION else SATELLITE_ATTRIBUTION,
            fontSize = 10.sp,
            color = Color.White,
            modifier = Modifier
                .align(Alignment.BottomStart)
                .background(
                    color = Color.Black.copy(alpha = 0.45f),
                    shape = RoundedCornerShape(topEnd = 8.dp)
                )
                .padding(horizontal = 7.dp, vertical = 3.dp)
        )
    }
}

@Composable
internal fun WatchModeChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(50),
        color = if (selected) MaterialTheme.colorScheme.primary else Color.Transparent,
        contentColor = if (selected) MaterialTheme.colorScheme.onPrimary else Color.White,
        modifier = Modifier.clickable(onClick = onClick)
    ) {
        Text(
            text = label,
            fontSize = 12.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
        )
    }
}

/** Loads the base style for [mode], then (re)adds the overlay on top. */
private fun applyWatchStyle(
    map: MapLibreMap,
    holder: WatchMapHolder,
    mode: WatchMapMode,
    overlay: WatchMapOverlay,
    cameraPaddingPx: Int
) {
    val builder = when (mode) {
        WatchMapMode.STREET -> Style.Builder().fromUri(STREET_STYLE_URL)
        WatchMapMode.SATELLITE -> Style.Builder().fromJson(SATELLITE_STYLE_JSON)
    }
    holder.styleReady = false
    runCatching {
        map.setStyle(builder) { style ->
            holder.styleReady = true
            runCatching { addOverlayToStyle(style, overlay) }
            if (!holder.cameraFitted) {
                holder.cameraFitted = true
                fitCameraToOverlay(map, overlay, cameraPaddingPx)
            }
        }
    }
}

/**
 * Adds the overlay sources and layers to a freshly loaded style:
 * polylines first (grouped by dashed flag and colour), then point circles
 * (grouped by colour and role), then one symbol layer for all labels.
 */
private fun addOverlayToStyle(style: Style, overlay: WatchMapOverlay) {
    // Lines — solid, then dashed, each colour group as its own source/layer.
    listOf(false, true).forEach { dashed ->
        val groups = overlay.lines
            .filter { it.dashed == dashed && it.coords.size >= 2 }
            .groupBy { it.colorHex }
        groups.entries.forEachIndexed { index, (colorHex, lines) ->
            val kind = if (dashed) "dashed" else "solid"
            val sourceId = "watch-lines-$kind-$index"
            style.addSource(GeoJsonSource(sourceId, WatchMapData.linesGeoJson(lines, dashed)))
            val layer = LineLayer("watch-lines-$kind-$index-layer", sourceId).withProperties(
                PropertyFactory.lineColor(colorHex),
                PropertyFactory.lineWidth(3.2f),
                PropertyFactory.lineCap(Property.LINE_CAP_ROUND),
                PropertyFactory.lineJoin(Property.LINE_JOIN_ROUND),
                PropertyFactory.lineOpacity(0.95f)
            )
            if (dashed) {
                layer.withProperties(PropertyFactory.lineDasharray(arrayOf(2.2f, 2.0f)))
            }
            style.addLayer(layer)
        }
    }

    // Points — one source/layer per (colour, role) group so colours and
    // radii stay literal (no data-driven expressions to go wrong).
    val pointGroups = overlay.points.groupBy { it.colorHex to it.role }
    pointGroups.entries.forEachIndexed { index, (key, points) ->
        val (colorHex, _) = key
        val sourceId = "watch-points-$index"
        style.addSource(GeoJsonSource(sourceId, WatchMapData.pointsGeoJson(points)))
        style.addLayer(
            CircleLayer("watch-points-$index-layer", sourceId).withProperties(
                PropertyFactory.circleColor(colorHex),
                PropertyFactory.circleRadius(points.first().radius.toFloat()),
                PropertyFactory.circleStrokeColor(AndroidColor.WHITE),
                PropertyFactory.circleStrokeWidth(1.6f),
                PropertyFactory.circleOpacity(0.95f)
            )
        )
    }

    // Labels — a single symbol layer over all points.
    if (overlay.points.isNotEmpty()) {
        style.addSource(GeoJsonSource("watch-labels", WatchMapData.pointsGeoJson(overlay.points)))
        style.addLayer(
            SymbolLayer("watch-labels-layer", "watch-labels").withProperties(
                PropertyFactory.textField(Expression.get("name")),
                PropertyFactory.textFont(arrayOf("Noto Sans Regular")),
                PropertyFactory.textSize(11.5f),
                PropertyFactory.textColor(AndroidColor.parseColor("#1A1A1A")),
                PropertyFactory.textHaloColor(AndroidColor.WHITE),
                PropertyFactory.textHaloWidth(1.4f),
                PropertyFactory.textOffset(arrayOf(0f, 1.5f)),
                PropertyFactory.textAnchor(Property.TEXT_ANCHOR_TOP),
                PropertyFactory.textMaxWidth(8f)
            )
        )
    }
}

/** Fits the camera around the overlay bounds (first load only). */
private fun fitCameraToOverlay(map: MapLibreMap, overlay: WatchMapOverlay, paddingPx: Int) {
    val bounds = WatchMapData.boundsFor(overlay.points) ?: return
    runCatching {
        val latLngBounds = LatLngBounds.from(bounds.north, bounds.east, bounds.south, bounds.west)
        map.moveCamera(CameraUpdateFactory.newLatLngBounds(latLngBounds, paddingPx))
    }
}
