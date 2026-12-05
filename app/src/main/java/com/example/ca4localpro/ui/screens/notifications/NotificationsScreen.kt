package com.example.ca4localpro.ui.screens.notifications

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ca4localpro.data.repository.NotificationItem
import com.example.ca4localpro.ui.theme.LocalProEmergencyRed
import com.example.ca4localpro.viewmodel.AuthViewModel
import com.example.ca4localpro.viewmodel.NotificationUiState
import com.example.ca4localpro.viewmodel.NotificationViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotificationsScreen(
    viewModel: NotificationViewModel,
    authViewModel: AuthViewModel,
    onNavigateRoute: (String) -> Unit,
    onBackClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val currentUser by authViewModel.currentUser.collectAsState()
    val uiState by viewModel.uiState.collectAsState()
    val preferences by viewModel.preferences.collectAsState()

    var selectedFilterCategory by remember { mutableStateOf("ALL") }
    var showPreferencesSheet by remember { mutableStateOf(false) }

    androidx.activity.compose.BackHandler {
        if (showPreferencesSheet) {
            showPreferencesSheet = false
        } else {
            onBackClick?.invoke()
        }
    }

    LaunchedEffect(currentUser?.id) {
        val userId = currentUser?.id ?: ""
        viewModel.loadNotifications(userId)
        viewModel.loadPreferences(userId)
        viewModel.registerFcmToken(userId)
    }

    if (showPreferencesSheet) {
        ModalBottomSheet(
            onDismissRequest = { showPreferencesSheet = false },
            sheetState = rememberModalBottomSheetState()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp)
            ) {
                Text(
                    text = "Notification Preferences ⚙️",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(16.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("Booking & Job Updates", fontWeight = FontWeight.Bold)
                        Text("Notifications for accepted/updated bookings", style = MaterialTheme.typography.bodySmall)
                    }
                    Switch(
                        checked = preferences.bookingUpdates,
                        onCheckedChange = {
                            val userId = currentUser?.id ?: ""
                            viewModel.updatePreferences(userId, preferences.copy(bookingUpdates = it))
                        }
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("Emergency Alerts 🚨", fontWeight = FontWeight.Bold)
                        Text("Urgent emergency dispatches and responses", style = MaterialTheme.typography.bodySmall)
                    }
                    Switch(
                        checked = preferences.emergencyAlerts,
                        onCheckedChange = {
                            val userId = currentUser?.id ?: ""
                            viewModel.updatePreferences(userId, preferences.copy(emergencyAlerts = it))
                        }
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("Custom Quotations 📝", fontWeight = FontWeight.Bold)
                        Text("Estimates submitted by local service pros", style = MaterialTheme.typography.bodySmall)
                    }
                    Switch(
                        checked = preferences.customQuotes,
                        onCheckedChange = {
                            val userId = currentUser?.id ?: ""
                            viewModel.updatePreferences(userId, preferences.copy(customQuotes = it))
                        }
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("Payment Receipts 💳", fontWeight = FontWeight.Bold)
                        Text("Verified transaction updates and refunds", style = MaterialTheme.typography.bodySmall)
                    }
                    Switch(
                        checked = preferences.paymentUpdates,
                        onCheckedChange = {
                            val userId = currentUser?.id ?: ""
                            viewModel.updatePreferences(userId, preferences.copy(paymentUpdates = it))
                        }
                    )
                }

                Spacer(modifier = Modifier.height(24.dp))

                Button(
                    onClick = { showPreferencesSheet = false },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Save Preferences")
                }
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }

    Surface(
        modifier = modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(start = 16.dp, end = 16.dp, top = 8.dp)
        ) {
            // Header
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(bottom = 12.dp)
            ) {
                if (onBackClick != null) {
                    IconButton(onClick = onBackClick) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back"
                        )
                    }
                    Spacer(modifier = Modifier.width(4.dp))
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Notifications & Alerts",
                        style = MaterialTheme.typography.headlineLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "Real-time updates regarding bookings, quotes & payments",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = { showPreferencesSheet = true }) {
                    Icon(Icons.Default.Settings, contentDescription = "Preferences")
                }
            }

            // Action Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(
                        selected = selectedFilterCategory == "ALL",
                        onClick = { selectedFilterCategory = "ALL" },
                        label = { Text("All") }
                    )
                    FilterChip(
                        selected = selectedFilterCategory == "BOOKING",
                        onClick = { selectedFilterCategory = "BOOKING" },
                        label = { Text("Bookings") }
                    )
                    FilterChip(
                        selected = selectedFilterCategory == "EMERGENCY",
                        onClick = { selectedFilterCategory = "EMERGENCY" },
                        label = { Text("Emergency") }
                    )
                }

                TextButton(onClick = {
                    val userId = currentUser?.id ?: ""
                    viewModel.markAllAsRead(userId)
                }) {
                    Text("Mark All Read")
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            when (val state = uiState) {
                is NotificationUiState.Loading -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }

                is NotificationUiState.Error -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text(state.message, color = MaterialTheme.colorScheme.error)
                    }
                }

                is NotificationUiState.Empty -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(Icons.Default.NotificationsNone, contentDescription = null, modifier = Modifier.size(56.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(state.message, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }

                is NotificationUiState.Success -> {
                    val filteredList = if (selectedFilterCategory == "ALL") {
                        state.notifications
                    } else {
                        state.notifications.filter { it.category == selectedFilterCategory }
                    }

                    if (filteredList.isEmpty()) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text("No notifications in this category.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    } else {
                        LazyColumn(
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            contentPadding = PaddingValues(bottom = 28.dp),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            items(filteredList, key = { it.id }) { notif ->
                                NotificationCard(
                                    item = notif,
                                    onClick = {
                                        val userId = currentUser?.id ?: ""
                                        viewModel.markAsRead(notif.id, userId)
                                        onNavigateRoute(notif.targetRoute)
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun NotificationCard(
    item: NotificationItem,
    onClick: () -> Unit
) {
    val iconVector = when (item.category) {
        "EMERGENCY" -> Icons.Default.FlashOn
        "QUOTE" -> Icons.Default.Description
        "PAYMENT" -> Icons.Default.Payment
        else -> Icons.Default.Schedule
    }

    val iconColor = when (item.category) {
        "EMERGENCY" -> LocalProEmergencyRed
        "QUOTE" -> MaterialTheme.colorScheme.secondary
        "PAYMENT" -> MaterialTheme.colorScheme.primary
        else -> MaterialTheme.colorScheme.primary
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() },
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (!item.isRead) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f) else MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surfaceVariant),
                contentAlignment = Alignment.Center
            ) {
                Icon(imageVector = iconVector, contentDescription = null, tint = iconColor, modifier = Modifier.size(20.dp))
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(item.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(item.createdAt, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Spacer(modifier = Modifier.height(2.dp))
                Text(item.message, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (!item.isRead) {
                Spacer(modifier = Modifier.width(8.dp))
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary)
                )
            }
        }
    }
}
