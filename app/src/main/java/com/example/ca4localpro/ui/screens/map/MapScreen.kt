package com.example.ca4localpro.ui.screens.map

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ca4localpro.data.local.LocationData
import com.example.ca4localpro.data.local.LocationUtils
import com.example.ca4localpro.data.model.ServiceProvider
import com.example.ca4localpro.ui.components.LocalProButton
import com.example.ca4localpro.viewmodel.HomeViewModel
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.maps.android.compose.*

@Composable
fun MapScreen(
    homeViewModel: HomeViewModel,
    onProviderClick: (String) -> Unit,
    onBackClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val providers by homeViewModel.nearbyProviders.collectAsState()
    val currentAddress by homeViewModel.currentAddress.collectAsState()

    var customerLocation by remember {
        mutableStateOf(LocationUtils.DEFAULT_LOCATION)
    }

    var selectedProvider by remember { mutableStateOf<ServiceProvider?>(null) }
    var showAddressDialog by remember { mutableStateOf(false) }
    var manualAddressInput by remember { mutableStateOf(currentAddress) }

    androidx.activity.compose.BackHandler {
        if (showAddressDialog) {
            showAddressDialog = false
        } else if (selectedProvider != null) {
            selectedProvider = null
        } else {
            onBackClick?.invoke()
        }
    }

    val cameraPositionState = rememberCameraPositionState {
        position = CameraPosition.fromLatLngZoom(
            LatLng(customerLocation.latitude, customerLocation.longitude),
            13f
        )
    }

    if (showAddressDialog) {
        AlertDialog(
            onDismissRequest = { showAddressDialog = false },
            title = { Text("Select Service Address", fontWeight = FontWeight.Bold) },
            text = {
                Column {
                    Text("Enter or select address manually:", style = MaterialTheme.typography.bodyMedium)
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = manualAddressInput,
                        onValueChange = { manualAddressInput = it },
                        label = { Text("Address") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    homeViewModel.currentAddress.value = manualAddressInput
                    showAddressDialog = false
                }) {
                    Text("Save Address")
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddressDialog = false }) { Text("Cancel") }
            }
        )
    }

    Surface(
        modifier = modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            // Google Map View
            GoogleMap(
                modifier = Modifier.fillMaxSize(),
                cameraPositionState = cameraPositionState,
                uiSettings = MapUiSettings(
                    zoomControlsEnabled = false,
                    myLocationButtonEnabled = false
                )
            ) {
                // Customer Marker
                Marker(
                    state = MarkerState(position = LatLng(customerLocation.latitude, customerLocation.longitude)),
                    title = "Your Location",
                    snippet = currentAddress
                )

                // Provider Markers
                providers.forEach { provider ->
                    val dist = LocationUtils.calculateDistanceKm(
                        customerLocation.latitude, customerLocation.longitude,
                        provider.latitude, provider.longitude
                    )
                    Marker(
                        state = MarkerState(position = LatLng(provider.latitude, provider.longitude)),
                        title = provider.name,
                        snippet = "${provider.categoryName} • ${dist} km away",
                        onClick = {
                            selectedProvider = provider
                            true
                        }
                    )
                }
            }

            // Top Address Bar
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
                    .align(Alignment.TopCenter),
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                shadowElevation = 6.dp
            ) {
                Row(
                    modifier = Modifier
                        .padding(12.dp)
                        .fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (onBackClick != null) {
                        IconButton(onClick = onBackClick) {
                            Icon(Icons.Default.ArrowBack, contentDescription = "Back")
                        }
                        Spacer(modifier = Modifier.width(4.dp))
                    }
                    Icon(Icons.Default.LocationOn, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(modifier = Modifier.width(8.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Service Location", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(currentAddress, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, maxLines = 1)
                    }
                    IconButton(onClick = { showAddressDialog = true }) {
                        Icon(Icons.Default.Edit, contentDescription = "Change Address")
                    }
                }
            }

            // Bottom Selected Provider Card
            if (selectedProvider != null) {
                val p = selectedProvider!!
                val dist = LocationUtils.calculateDistanceKm(
                    customerLocation.latitude, customerLocation.longitude,
                    p.latitude, p.longitude
                )

                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp)
                        .align(Alignment.BottomCenter),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(p.name, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                                Text("${p.categoryName} • $dist km away", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            IconButton(onClick = { selectedProvider = null }) {
                                Icon(Icons.Default.Close, contentDescription = "Close")
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("★ ${p.rating} (${p.reviewCount} reviews)", style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Bold)
                            Text("Starts ₹${p.startingPrice.toInt()}", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        LocalProButton(
                            text = "View Details & Book",
                            onClick = {
                                onProviderClick(p.id)
                            }
                        )
                    }
                }
            }
        }
    }
}
