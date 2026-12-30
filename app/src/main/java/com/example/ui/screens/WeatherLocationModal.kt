package com.example.ui.screens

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
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.CitySearchResult
import com.example.data.WeatherState
import com.example.ui.components.ClydeCard
import com.example.ui.components.ClydeFloatingSheet
import com.example.ui.icons.SolarIcons
import com.example.ui.theme.LocalClydeColors
import com.example.ui.theme.neuInset
import kotlin.math.roundToInt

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
                    Column {
                        Text(weather.city, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(2.dp))
                        Text(weather.error ?: weather.condition, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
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

            OutlinedTextField(
                value = query,
                onValueChange = {
                    query = it
                    onSearch(it)
                },
                label = { Text("Search city or town...") },
                leadingIcon = { Icon(SolarIcons.Location, null, modifier = Modifier.size(19.dp)) },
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
