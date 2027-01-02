package com.example.ui.screens

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.data.CitySearchResult
import com.example.data.WeatherState
import com.example.ui.components.ClydeCard
import com.example.ui.components.ClydeFloatingSheet
import com.example.ui.components.ClydePillButton
import com.example.ui.icons.SolarIcons
import com.example.ui.theme.LocalClydeColors
import com.example.ui.theme.neuInset
import com.example.util.WeatherService
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlin.math.roundToInt

@Composable
fun WeatherLocationModal(
    weather: WeatherState,
    results: List<CitySearchResult>,
    onSearch: (String) -> Unit,
    onSelectCity: (CitySearchResult) -> Unit,
    onUseCurrentLocation: (lat: Double, lon: Double, city: String) -> Unit,
    onDismiss: () -> Unit
) {
    val ext = LocalClydeColors.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var query by remember { mutableStateOf("") }
    var locating by remember { mutableStateOf(false) }
    var locationStatus by remember { mutableStateOf<String?>(null) }

    fun fetchAndApplyCurrentLocation() {
        locating = true
        locationStatus = null
        scope.launch {
            val loc = getBestDeviceLocation(context)
            if (loc != null) {
                val city = WeatherService.reverseGeocode(loc.latitude, loc.longitude)
                onUseCurrentLocation(loc.latitude, loc.longitude, city)
                locating = false
                onDismiss()
            } else {
                locating = false
                locationStatus = "Could not detect current location. Check GPS or search a city below."
            }
        }
    }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        val granted = grants[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) {
            fetchAndApplyCurrentLocation()
        } else {
            locationStatus = "Location permission denied. You can still search for your city below."
        }
    }

    fun requestCurrentLocation() {
        val hasFine = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
        val hasCoarse = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
        if (hasFine || hasCoarse) {
            fetchAndApplyCurrentLocation()
        } else {
            locationPermissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                )
            )
        }
    }

    ClydeFloatingSheet(onDismiss = onDismiss) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 22.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text("Weather & Location", style = MaterialTheme.typography.headlineMedium)

            ClydeCard(cornerRadius = 28.dp, contentPadding = 22.dp) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(weather.city, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = when {
                                weather.loading -> "Updating forecast..."
                                weather.error != null -> weather.error
                                else -> weather.condition
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        if (weather.loading) {
                            CircularProgressIndicator(
                                color = ext.accent,
                                strokeWidth = 2.5.dp,
                                modifier = Modifier.size(22.dp)
                            )
                        } else {
                            Icon(
                                imageVector = when {
                                    weather.weatherCode >= 61 -> SolarIcons.Rain
                                    weather.weatherCode >= 1 -> SolarIcons.Cloud
                                    else -> SolarIcons.Sun
                                },
                                contentDescription = null,
                                tint = ext.accent,
                                modifier = Modifier.size(30.dp)
                            )
                        }
                        Text(
                            text = if (weather.tempC != null) "${weather.tempC.roundToInt()}°C" else "--°",
                            style = MaterialTheme.typography.displayMedium
                        )
                    }
                }
                Spacer(Modifier.height(14.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                    Text("${weather.humidity}% humidity", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("${weather.windKmh.roundToInt()} km/h wind", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            ClydePillButton(
                text = if (locating) "Detecting location..." else "Use Current Location",
                leadingIcon = SolarIcons.Location,
                enabled = !locating,
                onClick = { requestCurrentLocation() },
                modifier = Modifier.fillMaxWidth()
            )
            if (locationStatus != null) {
                Text(
                    text = locationStatus.orEmpty(),
                    style = MaterialTheme.typography.labelSmall,
                    color = ext.danger
                )
            }

            OutlinedTextField(
                value = query,
                onValueChange = {
                    query = it
                    onSearch(it)
                },
                label = { Text("Search city or town...") },
                leadingIcon = { Icon(SolarIcons.Search, null, modifier = Modifier.size(19.dp)) },
                singleLine = true,
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.fillMaxWidth()
            )

            LazyColumn(modifier = Modifier.heightIn(max = 220.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items(results) { r ->
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .neuInset(cornerRadius = 18.dp, offset = 2.dp, blur = 5.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .clickable {
                                onSelectCity(r)
                                onDismiss()
                            }
                            .padding(14.dp)
                    ) {
                        Column {
                            Text(r.name, style = MaterialTheme.typography.titleMedium)
                            Text(listOfNotNull(r.admin1, r.country).joinToString(", "), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
    }
}

@SuppressLint("MissingPermission")
private suspend fun getBestDeviceLocation(context: Context): Location? {
    val fused = LocationServices.getFusedLocationProviderClient(context)
    try {
        val cts = CancellationTokenSource()
        val current = fused.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, cts.token).await()
        if (current != null) return current
    } catch (_: Exception) { }

    try {
        val ctsBalanced = CancellationTokenSource()
        val balanced = fused.getCurrentLocation(Priority.PRIORITY_BALANCED_POWER_ACCURACY, ctsBalanced.token).await()
        if (balanced != null) return balanced
    } catch (_: Exception) { }

    try {
        val last = fused.lastLocation.await()
        if (last != null) return last
    } catch (_: Exception) { }

    return try {
        val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: return null
        val providers = listOf(LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER, LocationManager.PASSIVE_PROVIDER)
        providers.mapNotNull { p ->
            try { lm.getLastKnownLocation(p) } catch (_: Exception) { null }
        }.maxByOrNull { it.time }
    } catch (_: Exception) {
        null
    }
}
