package com.example.ca4localpro.ui.screens.provider

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ca4localpro.data.repository.Booking
import com.example.ca4localpro.data.repository.BookingStatus
import com.example.ca4localpro.data.repository.QuoteRequest
import com.example.ca4localpro.ui.theme.LocalProEmergencyRed
import com.example.ca4localpro.viewmodel.*

@Composable
fun ProviderDashboardScreen(
    viewModel: ProviderDashboardViewModel,
    bookingViewModel: BookingViewModel,
    emergencyViewModel: EmergencyViewModel = androidx.lifecycle.viewmodel.compose.viewModel(),
    quoteViewModel: QuoteViewModel = androidx.lifecycle.viewmodel.compose.viewModel(),
    onLogout: () -> Unit,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsState()
    val providerBookingsState by bookingViewModel.providerBookingsUiState.collectAsState()
    val availableEmergencyRequests by emergencyViewModel.requestsList.collectAsState()
    val openQuoteRequests by quoteViewModel.providerOpenRequests.collectAsState()

    var selectedQuoteToRespond by remember { mutableStateOf<QuoteRequest?>(null) }
    var quotePriceText by remember { mutableStateOf("499") }
    var quoteTimeText by remember { mutableStateOf("1 hour") }
    var quoteNoteText by remember { mutableStateOf("Verified local pro. Inspection included.") }

    Surface(
        modifier = modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        when (val state = uiState) {
            is ProviderDashboardUiState.Loading -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            }
            is ProviderDashboardUiState.Empty -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("Provider profile not found.")
                }
            }
            is ProviderDashboardUiState.Error -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("Error: ${state.message}", color = MaterialTheme.colorScheme.error)
                }
            }
            is ProviderDashboardUiState.Saving -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            }
            is ProviderDashboardUiState.Success -> {
                val provider = state.provider

                LaunchedEffect(provider.id) {
                    bookingViewModel.loadProviderBookings(provider.id)
                    emergencyViewModel.loadAvailableEmergencyRequests()
                    quoteViewModel.loadOpenQuoteRequests()
                }

                if (selectedQuoteToRespond != null) {
                    val qr = selectedQuoteToRespond!!
                    AlertDialog(
                        onDismissRequest = { selectedQuoteToRespond = null },
                        title = { Text("Submit Quotation for #${qr.id}") },
                        text = {
                            Column {
                                Text("Task: ${qr.categoryTitle}", fontWeight = FontWeight.Bold)
                                Text("Details: ${qr.description}")
                                Text("Address: ${qr.serviceAddress}")
                                Spacer(modifier = Modifier.height(10.dp))
                                OutlinedTextField(
                                    value = quotePriceText,
                                    onValueChange = { quotePriceText = it },
                                    label = { Text("Proposed Price (₹)") },
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                OutlinedTextField(
                                    value = quoteTimeText,
                                    onValueChange = { quoteTimeText = it },
                                    label = { Text("Estimated Completion Time") },
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                OutlinedTextField(
                                    value = quoteNoteText,
                                    onValueChange = { quoteNoteText = it },
                                    label = { Text("Provider Note to Customer") },
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        },
                        confirmButton = {
                            Button(onClick = {
                                val price = quotePriceText.toDoubleOrNull() ?: 499.0
                                quoteViewModel.submitProviderQuotation(
                                    requestId = qr.id,
                                    providerId = provider.id,
                                    providerName = provider.name,
                                    providerPhone = provider.phone,
                                    providerRating = provider.rating,
                                    isVerified = provider.isVerified,
                                    proposedPrice = price,
                                    estimatedCompletionTime = quoteTimeText,
                                    providerNote = quoteNoteText
                                )
                                selectedQuoteToRespond = null
                            }) {
                                Text("Submit Quote")
                            }
                        },
                        dismissButton = {
                            TextButton(onClick = { selectedQuoteToRespond = null }) { Text("Cancel") }
                        }
                    )
                }

                val allBookings = if (providerBookingsState is BookingListUiState.Success) {
                    (providerBookingsState as BookingListUiState.Success).bookings
                } else emptyList()

                val pendingRequests = allBookings.filter { it.status == BookingStatus.PENDING }
                val activeJobs = allBookings.filter { it.status == BookingStatus.ACCEPTED || it.status == BookingStatus.ON_THE_WAY || it.status == BookingStatus.IN_PROGRESS }
                val completedJobs = allBookings.filter { it.status == BookingStatus.COMPLETED }

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(20.dp)
                        .verticalScroll(rememberScrollState()),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Spacer(modifier = Modifier.height(16.dp))

                    Text(
                        text = "Provider Dashboard",
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(modifier = Modifier.height(24.dp))

                    // Profile Summary
                    var isEditing by remember { mutableStateOf(false) }

                    if (isEditing) {
                        var editName by remember { mutableStateOf(provider.name) }
                        var editDesc by remember { mutableStateOf(provider.bio) }
                        var editPhone by remember { mutableStateOf(provider.phone) }
                        var editExp by remember { mutableStateOf(provider.yearsExperience.toString()) }
                        var editAddress by remember { mutableStateOf(provider.locationAddress) }

                        OutlinedTextField(value = editName, onValueChange = { editName = it }, label = { Text("Business Name") }, modifier = Modifier.fillMaxWidth())
                        Spacer(modifier = Modifier.height(4.dp))
                        OutlinedTextField(value = editDesc, onValueChange = { editDesc = it }, label = { Text("Bio / Description") }, modifier = Modifier.fillMaxWidth())
                        Spacer(modifier = Modifier.height(4.dp))
                        OutlinedTextField(value = editPhone, onValueChange = { editPhone = it }, label = { Text("Phone") }, modifier = Modifier.fillMaxWidth())
                        Spacer(modifier = Modifier.height(4.dp))
                        OutlinedTextField(value = editExp, onValueChange = { editExp = it }, label = { Text("Experience (Years)") }, modifier = Modifier.fillMaxWidth())
                        Spacer(modifier = Modifier.height(4.dp))
                        OutlinedTextField(value = editAddress, onValueChange = { editAddress = it }, label = { Text("Location Address") }, modifier = Modifier.fillMaxWidth())
                        
                        Row(modifier = Modifier.padding(top = 8.dp)) {
                            OutlinedButton(onClick = { isEditing = false }) { Text("Cancel") }
                            Spacer(modifier = Modifier.width(8.dp))
                            Button(onClick = { 
                                viewModel.updateProfile(
                                    businessName = editName,
                                    description = editDesc,
                                    phone = editPhone,
                                    experienceYears = editExp.toIntOrNull() ?: provider.yearsExperience,
                                    serviceRadius = provider.distanceKm.toInt(),
                                    locationAddress = editAddress
                                )
                                isEditing = false
                            }) { Text("Save") }
                        }
                    } else {
                        Box(
                            modifier = Modifier
                                .size(80.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primaryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = provider.name.take(1),
                                style = MaterialTheme.typography.headlineLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        Text(
                            text = "Good morning, ${provider.name}",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        
                        TextButton(onClick = { isEditing = true }) {
                            Text("Edit Profile")
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // Availability Toggle
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text("Availability", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Text(if (provider.isEmergencyAvailable) "Online & Accepting Jobs" else "Offline", style = MaterialTheme.typography.bodyMedium)
                            }
                            Switch(
                                checked = provider.isEmergencyAvailable,
                                onCheckedChange = { isAvailable ->
                                    viewModel.updateAvailability(isAvailable)
                                }
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(20.dp))

                    // Overview Cards
                    Text(
                        text = "Today's Job Summary",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        OverviewCard(title = "Requests", value = "${pendingRequests.size}", modifier = Modifier.weight(1f))
                        OverviewCard(title = "Active", value = "${activeJobs.size}", modifier = Modifier.weight(1f))
                        OverviewCard(title = "Completed", value = "${completedJobs.size}", modifier = Modifier.weight(1f))
                    }

                    Spacer(modifier = Modifier.height(24.dp))

                    // Emergency Dispatches section
                    if (provider.isEmergencyAvailable) {
                        Text(
                            text = "Emergency Dispatches (${availableEmergencyRequests.size})",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = LocalProEmergencyRed,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(modifier = Modifier.height(8.dp))

                        if (availableEmergencyRequests.isEmpty()) {
                            Text("No open emergency dispatches right now.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        } else {
                            availableEmergencyRequests.forEach { emg ->
                                Card(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 4.dp),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)
                                ) {
                                    Column(modifier = Modifier.padding(12.dp)) {
                                        Text("EMERGENCY DISPATCH #${emg.id}", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.error)
                                        Text("Category: ${emg.categoryTitle}", fontWeight = FontWeight.Bold)
                                        Text("Customer: ${emg.customerName} (${emg.customerPhone})")
                                        Text("Address: ${emg.serviceAddress}")
                                        Text("Details: ${emg.problemDescription}")
                                        Spacer(modifier = Modifier.height(8.dp))
                                        Button(
                                            onClick = {
                                                emergencyViewModel.acceptEmergencyRequest(
                                                    requestId = emg.id,
                                                    providerId = provider.id,
                                                    providerName = provider.name,
                                                    providerPhone = provider.phone
                                                )
                                            },
                                            colors = ButtonDefaults.buttonColors(containerColor = LocalProEmergencyRed)
                                        ) {
                                            Text("Accept Emergency Dispatch 🚨")
                                        }
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(24.dp))
                    }

                    // Open Custom Quotes section
                    Text(
                        text = "Custom Quote Requests (${openQuoteRequests.size})",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(8.dp))

                    if (openQuoteRequests.isEmpty()) {
                        Text("No open custom quote requests.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    } else {
                        openQuoteRequests.forEach { qr ->
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text("CUSTOM QUOTE REQUEST #${qr.id}", fontWeight = FontWeight.Bold)
                                    Text("Service: ${qr.categoryTitle}", fontWeight = FontWeight.Bold)
                                    Text("Address: ${qr.serviceAddress}")
                                    Text("Details: ${qr.description}")
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Button(onClick = { selectedQuoteToRespond = qr }) {
                                        Text("Submit Quotation")
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(24.dp))

                    // Incoming Booking Requests
                    Text(
                        text = "Incoming Booking Requests (${pendingRequests.size})",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(8.dp))

                    if (pendingRequests.isEmpty()) {
                        Text("No pending job requests.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    } else {
                        pendingRequests.forEach { req ->
                            ProviderJobCard(
                                booking = req,
                                onAccept = { price ->
                                    bookingViewModel.updateStatus(
                                        bookingId = req.id,
                                        newStatus = BookingStatus.ACCEPTED,
                                        quotedPrice = price,
                                        providerId = provider.id
                                    )
                                },
                                onReject = { reason ->
                                    bookingViewModel.updateStatus(
                                        bookingId = req.id,
                                        newStatus = BookingStatus.REJECTED,
                                        reason = reason,
                                        providerId = provider.id
                                    )
                                },
                                onUpdateStatus = { nextStatus ->
                                    bookingViewModel.updateStatus(
                                        bookingId = req.id,
                                        newStatus = nextStatus,
                                        providerId = provider.id
                                    )
                                }
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(24.dp))

                    // Active Jobs Lifecycle
                    Text(
                        text = "Active Jobs (${activeJobs.size})",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(8.dp))

                    if (activeJobs.isEmpty()) {
                        Text("No active ongoing jobs.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    } else {
                        activeJobs.forEach { job ->
                            ProviderJobCard(
                                booking = job,
                                onAccept = { },
                                onReject = { },
                                onUpdateStatus = { nextStatus ->
                                    bookingViewModel.updateStatus(
                                        bookingId = job.id,
                                        newStatus = nextStatus,
                                        providerId = provider.id
                                    )
                                }
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(32.dp))

                    Button(
                        onClick = onLogout,
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.errorContainer, contentColor = MaterialTheme.colorScheme.error)
                    ) {
                        Text("Logout")
                    }
                    
                    Spacer(modifier = Modifier.height(20.dp))
                }
            }
        }
    }
}

@Composable
fun ProviderJobCard(
    booking: Booking,
    onAccept: (Double) -> Unit,
    onReject: (String) -> Unit,
    onUpdateStatus: (BookingStatus) -> Unit
) {
    var showAcceptDialog by remember { mutableStateOf(false) }
    var showRejectDialog by remember { mutableStateOf(false) }
    var priceText by remember { mutableStateOf((booking.quotedPrice ?: 299.0).toString()) }
    var rejectReasonText by remember { mutableStateOf("") }

    if (showAcceptDialog) {
        AlertDialog(
            onDismissRequest = { showAcceptDialog = false },
            title = { Text("Accept Booking Request #${booking.id}") },
            text = {
                Column {
                    Text("Service: ${booking.serviceName}")
                    Text("Customer: ${booking.customerName} (${booking.customerPhone})")
                    Text("Address: ${booking.serviceAddress}")
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = priceText,
                        onValueChange = { priceText = it },
                        label = { Text("Confirmed Quoted Price (₹)") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    val p = priceText.toDoubleOrNull() ?: booking.quotedPrice ?: 299.0
                    onAccept(p)
                    showAcceptDialog = false
                }) {
                    Text("Confirm Accept")
                }
            },
            dismissButton = {
                TextButton(onClick = { showAcceptDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showRejectDialog) {
        AlertDialog(
            onDismissRequest = { showRejectDialog = false },
            title = { Text("Reject Booking Request #${booking.id}") },
            text = {
                Column {
                    Text("Please specify optional rejection reason for the customer:")
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = rejectReasonText,
                        onValueChange = { rejectReasonText = it },
                        placeholder = { Text("e.g. Schedule fully booked at this time...") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onReject(if (rejectReasonText.isBlank()) "Provider unavailable" else rejectReasonText)
                        showRejectDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Confirm Reject")
                }
            },
            dismissButton = {
                TextButton(onClick = { showRejectDialog = false }) { Text("Cancel") }
            }
        )
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(text = "Order #${booking.id}", fontWeight = FontWeight.Bold)
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = MaterialTheme.colorScheme.primary
                ) {
                    Text(text = booking.status.displayName, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.padding(4.dp))
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            Text(text = booking.serviceName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text(text = "Customer: ${booking.customerName} (${booking.customerPhone})", style = MaterialTheme.typography.bodyMedium)
            Text(text = "Address: ${booking.serviceAddress}", style = MaterialTheme.typography.bodyMedium)
            Text(text = "Details: ${booking.description}", style = MaterialTheme.typography.bodySmall)

            Spacer(modifier = Modifier.height(10.dp))

            if (booking.status == BookingStatus.PENDING) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    OutlinedButton(onClick = { showRejectDialog = true }) {
                        Text("Reject", color = MaterialTheme.colorScheme.error)
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(onClick = { showAcceptDialog = true }) {
                        Text("Accept Request")
                    }
                }
            } else if (booking.status == BookingStatus.ACCEPTED) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    Button(onClick = { onUpdateStatus(BookingStatus.ON_THE_WAY) }) {
                        Text("Mark On The Way")
                    }
                }
            } else if (booking.status == BookingStatus.ON_THE_WAY) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    Button(onClick = { onUpdateStatus(BookingStatus.IN_PROGRESS) }) {
                        Text("Start Job (In Progress)")
                    }
                }
            } else if (booking.status == BookingStatus.IN_PROGRESS) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    Button(
                        onClick = { onUpdateStatus(BookingStatus.COMPLETED) },
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                    ) {
                        Text("Mark Completed ✓")
                    }
                }
            }
        }
    }
}

@Composable
fun OverviewCard(title: String, value: String, modifier: Modifier = Modifier) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.primaryContainer,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(text = value, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
            Text(text = title, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onPrimaryContainer)
        }
    }
}
