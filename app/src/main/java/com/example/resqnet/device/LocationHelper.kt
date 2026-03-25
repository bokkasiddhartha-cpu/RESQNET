package com.example.resqnet.device

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import android.os.Build
import androidx.core.content.ContextCompat

data class LatLon(val lat: Double, val lon: Double)

fun getLastKnownLatLon(context: Context): LatLon? {
    val fineGranted = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
    val coarseGranted = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
    if (!fineGranted && !coarseGranted) return null

    val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: return null
    val providers = listOf(LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER)
        .filter { lm.isProviderEnabled(it) }

    var best: Location? = null
    for (p in providers) {
        runCatching {
            val loc = lm.getLastKnownLocation(p)
            if (loc != null && (best == null || loc.time > best!!.time)) best = loc
        }
    }
    return best?.let { LatLon(lat = it.latitude, lon = it.longitude) }
}

