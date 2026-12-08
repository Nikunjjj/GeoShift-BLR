package com.example.ui.components

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.data.model.BroadcastState
import com.example.data.model.GeoPointInfo
import com.example.data.model.MapLayerType
import com.example.data.model.SimulationMode
import com.example.ui.CameraMoveRequest
import com.example.ui.theme.LocalGeoShiftColors
import org.osmdroid.config.Configuration
import org.osmdroid.events.MapEventsReceiver
import org.osmdroid.tileprovider.tilesource.OnlineTileSourceBase
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.GeoPoint
import org.osmdroid.util.MapTileIndex
import org.osmdroid.views.CustomZoomButtonsController
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.MapEventsOverlay
import org.osmdroid.views.overlay.Marker
import java.io.File

/**
 * Zero-API-key Esri World Imagery satellite tile source for crisp Bengaluru aerial views.
 */
private val EsriWorldImageryTileSource = object : OnlineTileSourceBase(
    "EsriWorldImagery",
    1,
    19,
    256,
    ".jpg",
    arrayOf("https://server.arcgisonline.com/ArcGIS/rest/services/World_Imagery/MapServer/tile/"),
) {
    override fun getTileURLString(pMapTileIndex: Long): String {
        val zoom = MapTileIndex.getZoom(pMapTileIndex)
        val x = MapTileIndex.getX(pMapTileIndex)
        val y = MapTileIndex.getY(pMapTileIndex)
        return "$baseUrl$zoom/$y/$x"
    }
}

@Composable
fun BengaluruMapView(
    activeMode: SimulationMode,
    mapLayer: MapLayerType,
    selectedPin: GeoPointInfo,
    liveGpsLocation: GeoPointInfo?,
    broadcastState: BroadcastState,
    cameraMoveRequest: CameraMoveRequest?,
    onCameraMoveConsumed: () -> Unit,
    onMapTapped: (latitude: Double, longitude: Double) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val semanticColors = LocalGeoShiftColors.current

    // Configure OSMDroid user agent & cache directory once
    remember(context) {
        val config = Configuration.getInstance()
        config.userAgentValue = context.packageName
        val cacheBase = File(context.cacheDir, "osmdroid")
        config.osmdroidBasePath = cacheBase
        config.osmdroidTileCache = File(cacheBase, "tiles")
        true
    }

    val mapView = remember(context) {
        MapView(context).apply {
            setTileSource(TileSourceFactory.MAPNIK)
            setMultiTouchControls(true)
            zoomController.setVisibility(CustomZoomButtonsController.Visibility.NEVER)
            minZoomLevel = 4.0
            maxZoomLevel = 19.5
            isHorizontalMapRepetitionEnabled = false
            isVerticalMapRepetitionEnabled = false
            controller.setZoom(GeoPointInfo.DEFAULT_ZOOM)
            controller.setCenter(
                GeoPoint(GeoPointInfo.BENGALURU_CENTER_LAT, GeoPointInfo.BENGALURU_CENTER_LNG)
            )
        }
    }

    val emeraldArgb = semanticColors.teleportedDot.toArgb()
    val cobaltArgb = semanticColors.lockedDot.toArgb()

    val pinMarker = remember(mapView) {
        Marker(mapView).apply {
            setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
            setInfoWindow(null)
        }
    }

    val activeBroadcastMarker = remember(mapView) {
        Marker(mapView).apply {
            setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
            setInfoWindow(null)
        }
    }

    // Lifecycle management for MapView
    DisposableEffect(lifecycleOwner, mapView) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> mapView.onResume()
                Lifecycle.Event.ON_PAUSE -> mapView.onPause()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            mapView.onDetach()
        }
    }

    // Respond to explicit camera animation requests (preset, search, recenter, live GPS fix)
    LaunchedEffect(cameraMoveRequest?.requestId) {
        cameraMoveRequest?.let { req ->
            mapView.controller.animateTo(
                GeoPoint(req.latitude, req.longitude),
                req.zoom,
                450L,
            )
            onCameraMoveConsumed()
        }
    }

    AndroidView(
        factory = {
            mapView.overlays.clear()
            mapView.overlays.add(
                MapEventsOverlay(object : MapEventsReceiver {
                    override fun singleTapConfirmedHelper(p: GeoPoint?): Boolean {
                        if (p != null) {
                            onMapTapped(p.latitude, p.longitude)
                        }
                        return true
                    }

                    override fun longPressHelper(p: GeoPoint?): Boolean {
                        if (p != null) {
                            onMapTapped(p.latitude, p.longitude)
                        }
                        return true
                    }
                })
            )
            mapView.overlays.add(activeBroadcastMarker)
            mapView.overlays.add(pinMarker)
            mapView
        },
        update = { view ->
            // 1. Switch Standard / Satellite tile layer seamlessly
            val targetTileSource = when (mapLayer) {
                MapLayerType.STANDARD -> TileSourceFactory.MAPNIK
                MapLayerType.SATELLITE -> EsriWorldImageryTileSource
            }
            if (view.tileProvider.tileSource.name() != targetTileSource.name()) {
                view.setTileSource(targetTileSource)
            }

            // 2. Render active broadcast pulse ring when Teleport or Lock is live
            val activeTarget = broadcastState.activeTarget
            if (activeTarget != null) {
                val ringColor = if (broadcastState is BroadcastState.Locked) cobaltArgb else emeraldArgb
                activeBroadcastMarker.position = GeoPoint(activeTarget.latitude, activeTarget.longitude)
                activeBroadcastMarker.icon = createPulseRingDrawable(context, ringColor)
                activeBroadcastMarker.isEnabled = true
                if (!view.overlays.contains(activeBroadcastMarker)) {
                    view.overlays.add(1, activeBroadcastMarker)
                }
            } else {
                view.overlays.remove(activeBroadcastMarker)
            }

            // 3. Render primary selection pin (Mode 1 selected pin OR Mode 2 live GPS position)
            val displayPoint = when (activeMode) {
                SimulationMode.PIN_AND_TELEPORT -> selectedPin
                SimulationMode.LOCK_LIVE_LOCATION -> liveGpsLocation ?: broadcastState.activeTarget
            }
            if (displayPoint != null) {
                val pinColor = when (activeMode) {
                    SimulationMode.PIN_AND_TELEPORT -> emeraldArgb
                    SimulationMode.LOCK_LIVE_LOCATION -> cobaltArgb
                }
                pinMarker.position = GeoPoint(displayPoint.latitude, displayPoint.longitude)
                pinMarker.title = displayPoint.title
                pinMarker.icon = createPrecisionPinDrawable(context, pinColor)
                if (!view.overlays.contains(pinMarker)) {
                    view.overlays.add(pinMarker)
                }
            } else {
                view.overlays.remove(pinMarker)
            }

            view.invalidate()
        },
        modifier = modifier.testTag("bengaluru_osm_map"),
    )
}

/**
 * Draws a crisp, high-contrast vector precision pin with white center ring and drop shadow.
 */
private fun createPrecisionPinDrawable(context: Context, fillColorArgb: Int): Drawable {
    val density = context.resources.displayMetrics.density
    val widthPx = (44f * density).toInt().coerceAtLeast(44)
    val heightPx = (54f * density).toInt().coerceAtLeast(54)

    val bitmap = Bitmap.createBitmap(widthPx, heightPx, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)

    val cx = widthPx / 2f
    val headCy = widthPx * 0.42f
    val headRadius = widthPx * 0.34f
    val tipY = heightPx - (2f * density)

    // Soft ground shadow
    val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0x45000000
        style = Paint.Style.FILL
    }
    canvas.drawOval(
        cx - headRadius * 0.55f,
        tipY - (4f * density),
        cx + headRadius * 0.55f,
        tipY + (1.5f * density),
        shadowPaint,
    )

    // Pin teardrop silhouette
    val path = Path().apply {
        moveTo(cx, tipY)
        cubicTo(
            cx - headRadius * 1.15f,
            headCy + headRadius * 0.72f,
            cx - headRadius,
            headCy - headRadius * 0.25f,
            cx - headRadius,
            headCy,
        )
        arcTo(
            cx - headRadius,
            headCy - headRadius,
            cx + headRadius,
            headCy + headRadius,
            180f,
            180f,
            false,
        )
        cubicTo(
            cx + headRadius,
            headCy - headRadius * 0.25f,
            cx + headRadius * 1.15f,
            headCy + headRadius * 0.72f,
            cx,
            tipY,
        )
        close()
    }

    val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFFFFFFFF.toInt()
        style = Paint.Style.STROKE
        strokeWidth = 2.5f * density
    }
    val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = fillColorArgb
        style = Paint.Style.FILL
    }
    canvas.drawPath(path, fillPaint)
    canvas.drawPath(path, strokePaint)

    // White inner reticle ring
    val innerWhite = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFFFFFFFF.toInt()
        style = Paint.Style.FILL
    }
    canvas.drawCircle(cx, headCy, headRadius * 0.45f, innerWhite)

    // Center colored precision dot
    canvas.drawCircle(cx, headCy, headRadius * 0.21f, fillPaint)

    return BitmapDrawable(context.resources, bitmap)
}

/**
 * Draws a translucent telemetry accuracy halo underneath an active broadcasted coordinate.
 */
private fun createPulseRingDrawable(context: Context, ringColorArgb: Int): Drawable {
    val density = context.resources.displayMetrics.density
    val sizePx = (72f * density).toInt().coerceAtLeast(72)
    val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    val center = sizePx / 2f

    val haloPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = (ringColorArgb and 0x00FFFFFF) or 0x33000000
        style = Paint.Style.FILL
    }
    val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = (ringColorArgb and 0x00FFFFFF) or 0xAA000000.toInt()
        style = Paint.Style.STROKE
        strokeWidth = 2f * density
    }

    canvas.drawCircle(center, center, center * 0.88f, haloPaint)
    canvas.drawCircle(center, center, center * 0.88f, borderPaint)

    return BitmapDrawable(context.resources, bitmap)
}
