package com.example.util

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.net.Uri
import android.os.Build
import android.os.CancellationSignal
import android.os.Looper
import androidx.core.content.ContextCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import org.json.JSONObject
import org.osmdroid.util.GeoPoint
import java.net.HttpURLConnection
import java.net.URL
import kotlin.coroutines.resume
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

const val DEFAULT_PLANT_LAT = 0.6675
const val DEFAULT_PLANT_LNG = -76.8725

data class RouteResult(
    val points: List<GeoPoint>,
    val distanceMeters: Double,
    val durationSeconds: Double,
    val isRoadRoute: Boolean
)

object LocationAndRouteUtils {

    fun hasLocationPermission(context: Context): Boolean {
        val fine = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
        val coarse = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
        return fine || coarse
    }

    @SuppressLint("MissingPermission")
    suspend fun getCurrentDeviceLocation(context: Context): Pair<Double, Double>? {
        if (!hasLocationPermission(context)) return null
        val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: return null

        val providers = listOf(
            LocationManager.GPS_PROVIDER,
            LocationManager.NETWORK_PROVIDER,
            LocationManager.PASSIVE_PROVIDER
        ).filter { runCatching { lm.isProviderEnabled(it) }.getOrDefault(false) }

        val bestLastKnown: Location? = providers
            .mapNotNull { runCatching { lm.getLastKnownLocation(it) }.getOrNull() }
            .maxByOrNull { it.time }

        if (bestLastKnown != null && (System.currentTimeMillis() - bestLastKnown.time) < 120_000L) {
            return bestLastKnown.latitude to bestLastKnown.longitude
        }

        val activeProvider = when {
            providers.contains(LocationManager.GPS_PROVIDER) -> LocationManager.GPS_PROVIDER
            providers.contains(LocationManager.NETWORK_PROVIDER) -> LocationManager.NETWORK_PROVIDER
            else -> null
        }

        val fresh: Location? = if (activeProvider != null) {
            withTimeoutOrNull(6500L) {
                suspendCancellableCoroutine { cont ->
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                        val signal = CancellationSignal()
                        cont.invokeOnCancellation { signal.cancel() }
                        runCatching {
                            lm.getCurrentLocation(
                                activeProvider,
                                signal,
                                ContextCompat.getMainExecutor(context)
                            ) { loc ->
                                if (cont.isActive) cont.resume(loc)
                            }
                        }.onFailure {
                            if (cont.isActive) cont.resume(null)
                        }
                    } else {
                        val listener = object : LocationListener {
                            override fun onLocationChanged(location: Location) {
                                runCatching { lm.removeUpdates(this) }
                                if (cont.isActive) cont.resume(location)
                            }
                        }
                        cont.invokeOnCancellation { runCatching { lm.removeUpdates(listener) } }
                        runCatching {
                            @Suppress("DEPRECATION")
                            lm.requestSingleUpdate(activeProvider, listener, Looper.getMainLooper())
                        }.onFailure {
                            if (cont.isActive) cont.resume(null)
                        }
                    }
                }
            }
        } else null

        val chosen = fresh ?: bestLastKnown
        return chosen?.let { it.latitude to it.longitude }
    }

    fun haversineMeters(lat1: Double, lng1: Double, lat2: Double, lng2: Double): Double {
        val r = 6_371_000.0
        val dLat = Math.toRadians(lat2 - lat1)
        val dLng = Math.toRadians(lng2 - lng1)
        val a = sin(dLat / 2) * sin(dLat / 2) +
            cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) *
            sin(dLng / 2) * sin(dLng / 2)
        val c = 2 * atan2(sqrt(a), sqrt(1 - a))
        return r * c
    }

    suspend fun fetchRoadRoute(
        originLat: Double,
        originLng: Double,
        destLat: Double,
        destLng: Double
    ): RouteResult = withContext(Dispatchers.IO) {
        val fallbackDist = haversineMeters(originLat, originLng, destLat, destLng)
        val fallbackDuration = (fallbackDist / 8.33).coerceAtLeast(60.0)
        val fallback = RouteResult(
            points = listOf(GeoPoint(originLat, originLng), GeoPoint(destLat, destLng)),
            distanceMeters = fallbackDist,
            durationSeconds = fallbackDuration,
            isRoadRoute = false
        )

        runCatching {
            val urlStr = "https://router.project-osrm.org/route/v1/driving/$originLng,$originLat;$destLng,$destLat?overview=full&geometries=geojson"
            val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
                connectTimeout = 4500
                readTimeout = 4500
                requestMethod = "GET"
                setRequestProperty("Accept", "application/json")
            }
            if (conn.responseCode !in 200..299) {
                conn.disconnect()
                return@withContext fallback
            }
            val body = conn.inputStream.bufferedReader().use { it.readText() }
            conn.disconnect()

            val json = JSONObject(body)
            val routes = json.optJSONArray("routes") ?: return@withContext fallback
            if (routes.length() == 0) return@withContext fallback
            val route = routes.getJSONObject(0)
            val dist = route.optDouble("distance", fallbackDist)
            val dur = route.optDouble("duration", fallbackDuration)
            val coords = route.getJSONObject("geometry").getJSONArray("coordinates")
            val pts = ArrayList<GeoPoint>(coords.length())
            for (i in 0 until coords.length()) {
                val c = coords.getJSONArray(i)
                val lon = c.getDouble(0)
                val lat = c.getDouble(1)
                pts.add(GeoPoint(lat, lon))
            }
            if (pts.size < 2) return@withContext fallback
            RouteResult(
                points = pts,
                distanceMeters = dist,
                durationSeconds = dur,
                isRoadRoute = true
            )
        }.getOrDefault(fallback)
    }

    fun formatDistance(meters: Double): String {
        return if (meters < 1000.0) {
            "${meters.roundToInt()} m"
        } else {
            val km = (meters / 100.0).roundToInt() / 10.0
            "$km km"
        }
    }

    fun formatDuration(seconds: Double): String {
        val mins = (seconds / 60.0).roundToInt().coerceAtLeast(1)
        return if (mins < 60) "$mins min" else "${mins / 60} h ${mins % 60} min"
    }

    fun formatCoords(lat: Double, lng: Double): String =
        "${(lat * 100000).roundToInt() / 100000.0}, ${(lng * 100000).roundToInt() / 100000.0}"

    fun launchExternalGpsRoute(
        context: Context,
        destLat: Double,
        destLng: Double,
        customerName: String,
        address: String
    ) {
        val navIntent = Intent(
            Intent.ACTION_VIEW,
            Uri.parse("google.navigation:q=$destLat,$destLng&mode=d")
        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

        if (navIntent.resolveActivity(context.packageManager) != null) {
            context.startActivity(navIntent)
            return
        }

        val label = Uri.encode("$customerName - $address")
        val geoIntent = Intent(
            Intent.ACTION_VIEW,
            Uri.parse("geo:$destLat,$destLng?q=$destLat,$destLng($label)")
        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

        if (geoIntent.resolveActivity(context.packageManager) != null) {
            context.startActivity(geoIntent)
            return
        }

        val webIntent = Intent(
            Intent.ACTION_VIEW,
            Uri.parse("https://www.openstreetmap.org/directions?to=$destLat%2C$destLng")
        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { context.startActivity(webIntent) }
    }

    fun launchDialCustomer(context: Context, phone: String) {
        val clean = phone.replace(Regex("[^0-9+]"), "")
        if (clean.isBlank()) return
        val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$clean"))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { context.startActivity(intent) }
    }
}
