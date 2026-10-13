package com.barkosku.app.screen

import android.content.res.Configuration
import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.location.LocationManagerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.barkosku.app.BuildConfig
import com.barkosku.app.data.GeocodingRepository
import com.barkosku.app.data.ResolvedLocation
import com.barkosku.app.ui.theme.BarkoskuTheme
import com.barkosku.app.ui.theme.BluePrimary
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.tasks.CancellationTokenSource
import com.google.android.libraries.places.api.Places
import com.google.android.libraries.places.api.model.AutocompletePrediction
import com.google.android.libraries.places.api.model.Place
import com.google.android.libraries.places.api.net.FetchPlaceRequest
import com.google.android.libraries.places.api.net.FindAutocompletePredictionsRequest
import com.google.android.libraries.places.api.net.PlacesClient
import com.google.maps.android.compose.GoogleMap
import com.google.maps.android.compose.rememberCameraPositionState
import kotlinx.coroutines.launch

private val DEFAULT_LATLNG = LatLng(-6.2088, 106.8456)

@Composable
fun LocationPickerScreen(
    onNavigateBack: () -> Unit,
    onLocationPicked: (ResolvedLocation, latitude: Double, longitude: Double) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    if (!Places.isInitialized()) {
        Places.initialize(context.applicationContext, BuildConfig.MAPS_API_KEY)
    }
    val placesClient = remember { Places.createClient(context) }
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

    LaunchedEffect(Unit) {
        if (!hasLocationPermission) {
            locationPermissionLauncher.launch(Manifest.permission.ACCESS_FINE_LOCATION)
        }
    }

    val locationManager = remember { context.getSystemService(Context.LOCATION_SERVICE) as LocationManager }
    var isLocationServiceEnabled by remember { mutableStateOf(LocationManagerCompat.isLocationEnabled(locationManager)) }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                isLocationServiceEnabled = LocationManagerCompat.isLocationEnabled(locationManager)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val cameraPositionState = rememberCameraPositionState {
        position = CameraPosition.fromLatLngZoom(DEFAULT_LATLNG, 15f)
    }

    var myLocation by remember { mutableStateOf<Location?>(null) }
    var hasCenteredOnUserLocation by remember { mutableStateOf(false) }

    fun centerOnUserLocation(location: Location) {
        myLocation = location
        if (!hasCenteredOnUserLocation) {
            hasCenteredOnUserLocation = true
            scope.launch {
                cameraPositionState.animate(
                    CameraUpdateFactory.newLatLngZoom(LatLng(location.latitude, location.longitude), 15f)
                )
            }
        }
    }

    LaunchedEffect(hasLocationPermission, isLocationServiceEnabled) {
        if (hasLocationPermission && isLocationServiceEnabled) {
            fusedLocationClient.lastLocation.addOnSuccessListener { cached ->
                if (cached != null) {
                    centerOnUserLocation(cached)
                } else {
                    fusedLocationClient.getCurrentLocation(
                        Priority.PRIORITY_BALANCED_POWER_ACCURACY,
                        CancellationTokenSource().token
                    ).addOnSuccessListener { fresh -> fresh?.let { centerOnUserLocation(it) } }
                }
            }
        }
    }

    var resolvedLocation by remember { mutableStateOf<ResolvedLocation?>(null) }
    var isResolving by remember { mutableStateOf(false) }

    LaunchedEffect(cameraPositionState.position.target, cameraPositionState.isMoving) {
        if (!cameraPositionState.isMoving) {
            resolvedLocation = null
            isResolving = true
            val target = cameraPositionState.position.target
            resolvedLocation = GeocodingRepository.reverseGeocode(target.latitude, target.longitude)
            isResolving = false
        } else {
            resolvedLocation = null
        }
    }

    var searchQuery by remember { mutableStateOf("") }
    var predictions by remember { mutableStateOf<List<AutocompletePrediction>>(emptyList()) }
    LaunchedEffect(searchQuery) {
        if (searchQuery.isBlank()) {
            predictions = emptyList()
        } else {
            val request = FindAutocompletePredictionsRequest.builder()
                .setQuery(searchQuery)
                .setCountries("ID")
                .build()
            placesClient.findAutocompletePredictions(request)
                .addOnSuccessListener { response -> predictions = response.autocompletePredictions }
                .addOnFailureListener { predictions = emptyList() }
        }
    }

    fun selectPrediction(prediction: AutocompletePrediction) {
        searchQuery = prediction.getPrimaryText(null).toString()
        predictions = emptyList()
        val request = FetchPlaceRequest.builder(
            prediction.placeId,
            listOf(Place.Field.LAT_LNG)
        ).build()
        placesClient.fetchPlace(request).addOnSuccessListener { response ->
            val latLng = response.place.latLng ?: return@addOnSuccessListener
            scope.launch { cameraPositionState.animate(CameraUpdateFactory.newLatLngZoom(latLng, 16f)) }
        }
    }

    val distanceKm = remember(myLocation, resolvedLocation) {
        val loc = myLocation
        val target = cameraPositionState.position.target
        if (loc == null || resolvedLocation == null) null
        else {
            val results = FloatArray(1)
            Location.distanceBetween(loc.latitude, loc.longitude, target.latitude, target.longitude, results)
            results[0] / 1000f
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        GoogleMap(
            modifier = Modifier.fillMaxSize(),
            cameraPositionState = cameraPositionState,
        )

        Icon(
            imageVector = Icons.Default.LocationOn,
            contentDescription = null,
            tint = Color.Red,
            modifier = Modifier
                .align(Alignment.Center)
                .padding(bottom = 32.dp)
                .size(40.dp)
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(16.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surface,
                    shadowElevation = 4.dp,
                    modifier = Modifier.size(40.dp)
                ) {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Kembali")
                    }
                }
                Spacer(Modifier.width(8.dp))
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Cari Lokasi") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = BluePrimary) },
                    singleLine = true,
                    shape = MaterialTheme.shapes.medium,
                    colors = OutlinedTextFieldDefaults.colors(
                        unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                        focusedContainerColor = MaterialTheme.colorScheme.surface,
                    ),
                    modifier = Modifier.weight(1f)
                )
            }

            if (predictions.isNotEmpty()) {
                Card(modifier = Modifier.fillMaxWidth().padding(top = 8.dp)) {
                    LazyColumn {
                        items(predictions) { prediction ->
                            Text(
                                text = prediction.getFullText(null).toString(),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { selectPrediction(prediction) }
                                    .padding(horizontal = 16.dp, vertical = 12.dp)
                            )
                        }
                    }
                }
            }

            if (hasLocationPermission && !isLocationServiceEnabled) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp)
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(
                            text = "Lokasi (GPS) di ponselmu sedang mati, jadi peta belum bisa menampilkan lokasimu saat ini.",
                            style = MaterialTheme.typography.bodySmall
                        )
                        TextButton(
                            onClick = { context.startActivity(Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS)) },
                            modifier = Modifier.align(Alignment.End)
                        ) {
                            Text("Aktifkan Lokasi")
                        }
                    }
                }
            }
        }

        FloatingActionButton(
            onClick = {
                when {
                    !hasLocationPermission ->
                        locationPermissionLauncher.launch(Manifest.permission.ACCESS_FINE_LOCATION)

                    !isLocationServiceEnabled ->
                        context.startActivity(Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS))

                    else -> myLocation?.let {
                        scope.launch {
                            cameraPositionState.animate(
                                CameraUpdateFactory.newLatLngZoom(LatLng(it.latitude, it.longitude), 16f)
                            )
                        }
                    }
                }
            },
            containerColor = MaterialTheme.colorScheme.surface,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = if (resolvedLocation != null) 180.dp else 24.dp)
        ) {
            Icon(Icons.Default.MyLocation, contentDescription = "Lokasi saya", tint = BluePrimary)
        }

        if (isResolving || resolvedLocation == null) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 24.dp)
                    .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(24.dp))
                    .padding(horizontal = 20.dp, vertical = 12.dp)
            ) {
                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                Spacer(Modifier.width(8.dp))
                Text("Mencari Lokasi")
            }
        } else {
            val location = resolvedLocation!!
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp),
                shadowElevation = 8.dp,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.LocationOn, contentDescription = null, tint = BluePrimary)
                        Spacer(Modifier.width(8.dp))
                        Column {
                            Text(
                                text = location.formattedAddress,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            val subtitle = listOfNotNull(location.kabupatenKota?.name, location.provinsi?.name)
                                .joinToString(", ")
                            if (subtitle.isNotEmpty()) {
                                Text(
                                    text = subtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                    distanceKm?.let {
                        Text(
                            text = "${"%.1f".format(it)} km",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }
                    Button(
                        onClick = {
                            val target = cameraPositionState.position.target
                            onLocationPicked(location, target.latitude, target.longitude)
                        },
                        shape = MaterialTheme.shapes.small,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 12.dp)
                    ) {
                        Text("Pilih Lokasi Ini")
                    }
                }
            }
        }
    }
}

@Preview(showBackground = true, showSystemUi = true)
@Preview(showBackground = true, showSystemUi = true, uiMode = Configuration.UI_MODE_NIGHT_YES, name = "Dark Mode")
@Composable
fun LocationPickerScreen2() {
    BarkoskuTheme {
        LocationPickerScreen(onNavigateBack = {}, onLocationPicked = { _, _, _ -> })
    }
}
