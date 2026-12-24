package com.example.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Air
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.CitySearchResult
import com.example.data.WeatherState
import com.example.ui.components.ClydeCard
import com.example.ui.theme.LocalClydeColors
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WeatherLocationModal(
    weather: WeatherState,
    results: List<CitySearchResult>,
    onSearch: (String) -> Unit,
    onSelectCity: (CitySearchResult) -> Unit,
    onDismiss: () -> Unit
) {
    val ext = LocalClydeColors.current
    var query by remember { mutableStateOf("") }

    ModalBottomSheet(onDismissRequest = onDismiss, shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp)) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 22.dp).padding(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Weather & Location", style = MaterialTheme.typography.headlineMedium)

            ClydeCard(cornerRadius = 24.dp, contentPadding = 16.dp) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column {
                        Text(weather.city, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                        Text(weather.error ?: weather.condition, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Rounded.WbSunny, null, tint = ext.accent, modifier = Modifier.size(28.dp))
                        Text(
                            text = if (weather.tempC != null) "${weather.tempC.roundToInt()}°C" else "--°",
                            style = MaterialTheme.typography.displayMedium
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(18.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Icon(Icons.Rounded.WaterDrop, null, tint = ext.accent, modifier = Modifier.size(16.dp))
                        Text("${weather.humidity}% humidity", style = MaterialTheme.typography.labelMedium)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Icon(Icons.Rounded.Air, null, tint = ext.accent, modifier = Modifier.size(16.dp))
                        Text("${weather.windKmh.roundToInt()} km/h", style = MaterialTheme.typography.labelMedium)
                    }
                }
            }

            OutlinedTextField(
                value = query,
                onValueChange = {
                    query = it
                    onSearch(it)
                },
                label = { Text("Search city or town...") },
                leadingIcon = { Icon(Icons.Rounded.LocationOn, null) },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            )

            LazyColumn(modifier = Modifier.heightIn(max = 200.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                items(results) { r ->
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = ext.mutedPill,
                        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).clickable {
                            onSelectCity(r)
                            onDismiss()
                        }
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(r.name, style = MaterialTheme.typography.titleMedium)
                            Text(listOfNotNull(r.admin1, r.country).joinToString(", "), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
    }
}
