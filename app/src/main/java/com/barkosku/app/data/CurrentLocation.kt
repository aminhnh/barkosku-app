package com.barkosku.app.data

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.core.content.ContextCompat
import androidx.core.location.LocationManagerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource

class LocationRequestState(
    val location: Location?,
    val hasPermission: Boolean,
    val locationEnabled: Boolean,
    val requestLocation: () -> Unit,
)

private const val LOCATION_CACHE_PREFS = "location_cache"
private const val KEY_LAST_LAT = "last_lat"
private const val KEY_LAST_LNG = "last_lng"

private object LastKnownLocation {
    fun read(context: Context): Pair<Double, Double>? {
        val prefs = context.getSharedPreferences(LOCATION_CACHE_PREFS, Context.MODE_PRIVATE)
        val lat = prefs.getString(KEY_LAST_LAT, null)?.toDoubleOrNull()
        val lng = prefs.getString(KEY_LAST_LNG, null)?.toDoubleOrNull()
        return if (lat != null && lng != null) lat to lng else null
    }

    fun save(context: Context, latitude: Double, longitude: Double) {
        context.getSharedPreferences(LOCATION_CACHE_PREFS, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_LAST_LAT, latitude.toString())
            .putString(KEY_LAST_LNG, longitude.toString())
            .apply()
    }
}

@Composable
fun rememberLastKnownLocation(): Pair<Double, Double>? {
    val context = LocalContext.current
    return remember { LastKnownLocation.read(context) }
}

private fun isLocationServiceEnabled(context: Context): Boolean {
    val locationManager = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
    return LocationManagerCompat.isLocationEnabled(locationManager)
}

@SuppressLint("MissingPermission")
private fun FusedLocationProviderClient.fetchLocation(onResult: (Location?) -> Unit) {
    lastLocation.addOnSuccessListener { cached ->
        if (cached != null) {
            onResult(cached)
        } else {
            getCurrentLocation(Priority.PRIORITY_BALANCED_POWER_ACCURACY, CancellationTokenSource().token)
                .addOnSuccessListener { fresh -> onResult(fresh) }
        }
    }
}

@Composable
fun rememberCurrentLocation(): LocationRequestState {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val fusedLocationClient = remember { LocationServices.getFusedLocationProviderClient(context) }

    var hasLocationPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    val locationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted -> hasLocationPermission = granted }

    val location = remember { mutableStateOf<Location?>(null) }
    var locationEnabled by remember { mutableStateOf(isLocationServiceEnabled(context)) }

    fun onLocationResult(loc: Location?) {
        location.value = loc
        if (loc != null) LastKnownLocation.save(context, loc.latitude, loc.longitude)
    }

    LaunchedEffect(Unit) {
        if (!hasLocationPermission) {
            locationPermissionLauncher.launch(Manifest.permission.ACCESS_FINE_LOCATION)
        }
    }

    LaunchedEffect(hasLocationPermission) {
        if (hasLocationPermission) {
            fusedLocationClient.fetchLocation(::onLocationResult)
        }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) ==
                    PackageManager.PERMISSION_GRANTED
                hasLocationPermission = granted
                locationEnabled = isLocationServiceEnabled(context)
                if (granted) {
                    fusedLocationClient.fetchLocation(::onLocationResult)
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    fun requestLocation() {
        if (!hasLocationPermission) {
            locationPermissionLauncher.launch(Manifest.permission.ACCESS_FINE_LOCATION)
            return
        }
        if (!isLocationServiceEnabled(context)) {
            context.startActivity(Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS))
            return
        }
        fusedLocationClient.fetchLocation(::onLocationResult)
    }

    return LocationRequestState(
        location = location.value,
        hasPermission = hasLocationPermission,
        locationEnabled = locationEnabled,
        requestLocation = ::requestLocation,
    )
}
