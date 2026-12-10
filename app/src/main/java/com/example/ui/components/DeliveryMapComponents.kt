package com.example.ui.components

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Color as AndroidColor
import android.view.MotionEvent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Navigation
import androidx.compose.material.icons.filled.ZoomOutMap
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.ui.theme.BgSkySoft
import com.example.ui.theme.BorderSky
import com.example.ui.theme.CyanDark
import com.example.ui.theme.CyanPrimary
import com.example.ui.theme.EmeraldBg
import com.example.ui.theme.EmeraldOk
import com.example.ui.theme.IndigoNavy
import com.example.ui.theme.RoseBg
import com.example.ui.theme.RoseError
import com.example.ui.theme.Slate600
import com.example.util.DEFAULT_PLANT_LAT
import com.example.util.DEFAULT_PLANT_LNG
import com.example.util.LocationAndRouteUtils
import com.example.util.RouteResult
import kotlinx.coroutines.launch
import org.osmdroid.config.Configuration
import org.osmdroid.events.MapEventsReceiver
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.BoundingBox
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.MapEventsOverlay
import org.osmdroid.views.overlay.Marker
import org.osmdroid.views.overlay.Polyline
import java.io.File

private fun ensureOsmdroidConfigured(context: Context) {
    val cfg = Configuration.getInstance()
    val base = File(context.cacheDir, "osmdroid").apply { mkdirs() }
    val tiles = File(base, "tiles").apply { mkdirs() }
    cfg.osmdroidBasePath = base
    cfg.osmdroidTileCache = tiles
    cfg.userAgentValue = context.packageName
}

@SuppressLint("ClickableViewAccessibility")
private fun MapView.enableScrollPassthrough() {
    setOnTouchListener { v, event ->
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN, MotionEvent.ACTION_MOVE -> {
                v.parent?.requestDisallowInterceptTouchEvent(true)
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                v.parent?.requestDisallowInterceptTouchEvent(false)
            }
        }
        false
    }
}

@Composable
fun rememberLifecycleManagedMapView(): MapView {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val mapView = remember {
        ensureOsmdroidConfigured(context)
        MapView(context).apply {
            setTileSource(TileSourceFactory.MAPNIK)
            setMultiTouchControls(true)
            enableScrollPassthrough()
            controller.setZoom(16.0)
        }
    }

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
    return mapView
}

@Composable
fun LocationPickerMapDialog(
    initialLat: Double?,
    initialLng: Double?,
    title: String = "Seleccionar Ubicación en el Mapa",
    onDismiss: () -> Unit,
    onConfirm: (lat: Double, lng: Double) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val mapView = rememberLifecycleManagedMapView()

    var selectedPoint by remember {
        mutableStateOf(
            GeoPoint(initialLat ?: DEFAULT_PLANT_LAT, initialLng ?: DEFAULT_PLANT_LNG)
        )
    }
    var fetchingGps by remember { mutableStateOf(false) }
    var gpsStatusMsg by remember { mutableStateOf<String?>(null) }

    fun requestCurrentGps() {
        scope.launch {
            fetchingGps = true
            gpsStatusMsg = null
            val coords = LocationAndRouteUtils.getCurrentDeviceLocation(context)
            fetchingGps = false
            if (coords != null) {
                val p = GeoPoint(coords.first, coords.second)
                selectedPoint = p
                mapView.controller.animateTo(p)
                mapView.controller.setZoom(17.5)
                gpsStatusMsg = "Ubicación GPS tomada correctamente"
            } else {
                gpsStatusMsg = "No se pudo obtener señal GPS. Toque el mapa para fijar el punto."
            }
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        val granted = grants[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) {
            requestCurrentGps()
        } else {
            gpsStatusMsg = "Permiso de ubicación denegado. Puede tocar el mapa manualmente."
        }
    }

    LaunchedEffect(Unit) {
        if (initialLat == null && initialLng == null && LocationAndRouteUtils.hasLocationPermission(context)) {
            requestCurrentGps()
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title, color = IndigoNavy, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Toque cualquier punto del mapa o use su GPS para marcar dónde entregar el pedido.",
                    style = MaterialTheme.typography.bodySmall,
                    color = Slate600
                )

                OutlinedButton(
                    onClick = {
                        if (LocationAndRouteUtils.hasLocationPermission(context)) {
                            requestCurrentGps()
                        } else {
                            permissionLauncher.launch(
                                arrayOf(
                                    Manifest.permission.ACCESS_FINE_LOCATION,
                                    Manifest.permission.ACCESS_COARSE_LOCATION
                                )
                            )
                        }
                    },
                    enabled = !fetchingGps,
                    modifier = Modifier.fillMaxWidth().testTag("picker_use_gps_button")
                ) {
                    if (fetchingGps) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                    } else {
                        Icon(Icons.Default.MyLocation, contentDescription = null, tint = CyanPrimary)
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Usar mi ubicación GPS actual", color = IndigoNavy, fontWeight = FontWeight.SemiBold)
                }

                gpsStatusMsg?.let { msg ->
                    Text(
                        text = msg,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (msg.contains("correctamente")) EmeraldOk else Slate600
                    )
                }

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, BorderSky),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(300.dp)
                ) {
                    AndroidView(
                        factory = { mapView },
                        modifier = Modifier.fillMaxSize(),
                        update = { view ->
                            view.overlays.clear()
                            view.overlays.add(
                                MapEventsOverlay(object : MapEventsReceiver {
                                    override fun singleTapConfirmedHelper(p: GeoPoint?): Boolean {
                                        if (p != null) {
                                            selectedPoint = p
                                        }
                                        return true
                                    }

                                    override fun longPressHelper(p: GeoPoint?): Boolean = false
                                })
                            )
                            val marker = Marker(view).apply {
                                position = selectedPoint
                                setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                                setTitle("Punto de Entrega")
                                snippet = LocationAndRouteUtils.formatCoords(selectedPoint.latitude, selectedPoint.longitude)
                            }
                            view.overlays.add(marker)
                            view.controller.setCenter(selectedPoint)
                            view.invalidate()
                        }
                    )
                }

                Text(
                    text = "Pin seleccionado: ${LocationAndRouteUtils.formatCoords(selectedPoint.latitude, selectedPoint.longitude)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = CyanDark,
                    fontWeight = FontWeight.SemiBold
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(selectedPoint.latitude, selectedPoint.longitude) },
                colors = ButtonDefaults.buttonColors(containerColor = CyanPrimary),
                modifier = Modifier.testTag("picker_confirm_location_button")
            ) {
                Text("Confirmar Ubicación")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancelar")
            }
        }
    )
}

@Composable
fun DriverRouteMapCard(
    customerName: String,
    address: String,
    phone: String,
    destLat: Double?,
    destLng: Double?,
    driverLat: Double?,
    driverLng: Double?,
    onRequestDriverGps: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var showFullMap by remember { mutableStateOf(false) }

    if (destLat == null || destLng == null) {
        Surface(
            modifier = modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            color = RoseBg.copy(alpha = 0.5f),
            border = BorderStroke(1.dp, RoseError.copy(alpha = 0.3f))
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.LocationOn, contentDescription = null, tint = RoseError, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Este cliente aún no fijó coordenadas GPS.",
                        style = MaterialTheme.typography.labelLarge,
                        color = RoseError
                    )
                }
                Text(
                    text = "Guíese por la dirección escrita: $address",
                    style = MaterialTheme.typography.bodySmall,
                    color = Slate600
                )
            }
        }
        return
    }

    val originLat = driverLat ?: DEFAULT_PLANT_LAT
    val originLng = driverLng ?: DEFAULT_PLANT_LNG
    val usingDeviceGps = driverLat != null && driverLng != null

    var routeResult by remember(originLat, originLng, destLat, destLng) {
        mutableStateOf<RouteResult?>(null)
    }

    LaunchedEffect(originLat, originLng, destLat, destLng) {
        routeResult = LocationAndRouteUtils.fetchRoadRoute(originLat, originLng, destLat, destLng)
    }

    val mapView = rememberLifecycleManagedMapView()

    if (showFullMap) {
        FullscreenRouteMapDialog(
            customerName = customerName,
            address = address,
            destLat = destLat,
            destLng = destLng,
            originLat = originLat,
            originLng = originLng,
            usingDeviceGps = usingDeviceGps,
            routeResult = routeResult,
            onRequestDriverGps = onRequestDriverGps,
            onDismiss = { showFullMap = false }
        )
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = BgSkySoft,
            border = BorderStroke(1.dp, BorderSky),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Default.Navigation, contentDescription = null, tint = CyanPrimary, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Column {
                            Text(
                                text = if (usingDeviceGps) "Ruta desde tu ubicación actual" else "Ruta desde Planta (activa tu GPS)",
                                style = MaterialTheme.typography.labelLarge,
                                color = IndigoNavy,
                                fontWeight = FontWeight.Bold
                            )
                            routeResult?.let { r ->
                                Text(
                                    text = "${LocationAndRouteUtils.formatDistance(r.distanceMeters)} · ~${LocationAndRouteUtils.formatDuration(r.durationSeconds)}${if (r.isRoadRoute) " por vía" else " línea recta"}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = EmeraldOk,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                    Surface(
                        onClick = { showFullMap = true },
                        shape = RoundedCornerShape(8.dp),
                        color = Color.White,
                        border = BorderStroke(1.dp, BorderSky)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.ZoomOutMap, contentDescription = "Ampliar mapa", tint = CyanDark, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Ampliar", style = MaterialTheme.typography.labelSmall, color = IndigoNavy, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(210.dp)
                        .clip(RoundedCornerShape(12.dp))
                ) {
                    AndroidView(
                        factory = { mapView },
                        modifier = Modifier.fillMaxSize(),
                        update = { view ->
                            renderRouteOnMap(
                                view = view,
                                originLat = originLat,
                                originLng = originLng,
                                usingDeviceGps = usingDeviceGps,
                                destLat = destLat,
                                destLng = destLng,
                                customerName = customerName,
                                address = address,
                                routeResult = routeResult
                            )
                        }
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onRequestDriverGps,
                        modifier = Modifier.weight(1f).testTag("driver_refresh_gps_btn")
                    ) {
                        Icon(Icons.Default.MyLocation, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Mi GPS")
                    }
                    Button(
                        onClick = {
                            LocationAndRouteUtils.launchExternalGpsRoute(
                                context = context,
                                destLat = destLat,
                                destLng = destLng,
                                customerName = customerName,
                                address = address
                            )
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = CyanPrimary),
                        modifier = Modifier.weight(1.6f).testTag("driver_start_route_btn")
                    ) {
                        Icon(Icons.Default.Navigation, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Iniciar Ruta GPS", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun FullscreenRouteMapDialog(
    customerName: String,
    address: String,
    destLat: Double,
    destLng: Double,
    originLat: Double,
    originLng: Double,
    usingDeviceGps: Boolean,
    routeResult: RouteResult?,
    onRequestDriverGps: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val mapView = rememberLifecycleManagedMapView()

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .padding(12.dp),
            shape = RoundedCornerShape(20.dp),
            color = Color.White
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Ruta hacia $customerName", style = MaterialTheme.typography.titleMedium, color = IndigoNavy, fontWeight = FontWeight.Bold)
                        Text(address, style = MaterialTheme.typography.bodySmall, color = Slate600)
                    }
                    TextButton(onClick = onDismiss) {
                        Text("Cerrar")
                    }
                }

                routeResult?.let { r ->
                    Surface(shape = RoundedCornerShape(10.dp), color = EmeraldBg) {
                        Text(
                            text = "Distancia: ${LocationAndRouteUtils.formatDistance(r.distanceMeters)} · Tiempo est.: ${LocationAndRouteUtils.formatDuration(r.durationSeconds)}",
                            style = MaterialTheme.typography.labelMedium,
                            color = EmeraldOk,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                ) {
                    AndroidView(
                        factory = { mapView },
                        modifier = Modifier.fillMaxSize(),
                        update = { view ->
                            renderRouteOnMap(
                                view = view,
                                originLat = originLat,
                                originLng = originLng,
                                usingDeviceGps = usingDeviceGps,
                                destLat = destLat,
                                destLng = destLng,
                                customerName = customerName,
                                address = address,
                                routeResult = routeResult
                            )
                        }
                    )
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = onRequestDriverGps, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Default.MyLocation, contentDescription = null)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Mi GPS")
                    }
                    Button(
                        onClick = {
                            LocationAndRouteUtils.launchExternalGpsRoute(
                                context = context,
                                destLat = destLat,
                                destLng = destLng,
                                customerName = customerName,
                                address = address
                            )
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = CyanPrimary),
                        modifier = Modifier.weight(1.5f)
                    ) {
                        Icon(Icons.Default.Navigation, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Abrir Navegación Turno a Turno", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

private fun renderRouteOnMap(
    view: MapView,
    originLat: Double,
    originLng: Double,
    usingDeviceGps: Boolean,
    destLat: Double,
    destLng: Double,
    customerName: String,
    address: String,
    routeResult: RouteResult?
) {
    view.overlays.clear()

    val originPoint = GeoPoint(originLat, originLng)
    val destPoint = GeoPoint(destLat, destLng)

    val polyPoints = routeResult?.points ?: listOf(originPoint, destPoint)
    val polyline = Polyline(view).apply {
        setPoints(polyPoints)
        outlinePaint.color = AndroidColor.parseColor("#0095D9")
        outlinePaint.strokeWidth = 10f
    }
    view.overlays.add(polyline)

    val originMarker = Marker(view).apply {
        position = originPoint
        setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
        title = if (usingDeviceGps) "Mi Ubicación (Domiciliario)" else "Planta Agua Cristalina"
    }
    val destMarker = Marker(view).apply {
        position = destPoint
        setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
        title = "Entrega: $customerName"
        snippet = address
    }
    view.overlays.add(originMarker)
    view.overlays.add(destMarker)
    destMarker.showInfoWindow()

    val allPts = (polyPoints + originPoint + destPoint)
    val minLat = allPts.minOf { it.latitude }
    val maxLat = allPts.maxOf { it.latitude }
    val minLng = allPts.minOf { it.longitude }
    val maxLng = allPts.maxOf { it.longitude }

    if ((maxLat - minLat) < 0.0005 && (maxLng - minLng) < 0.0005) {
        view.controller.setCenter(destPoint)
        view.controller.setZoom(16.5)
    } else {
        val padLat = (maxLat - minLat) * 0.25 + 0.001
        val padLng = (maxLng - minLng) * 0.25 + 0.001
        val box = BoundingBox(maxLat + padLat, maxLng + padLng, minLat - padLat, minLng - padLng)
        view.post {
            runCatching { view.zoomToBoundingBox(box, false, 48) }
        }
    }
    view.invalidate()
}
