package com.example.ca4localpro.ui.screens.provider

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import com.example.ca4localpro.data.model.ServiceItem
import com.example.ca4localpro.ui.components.LocalProButton
import com.example.ca4localpro.ui.theme.*
import com.example.ca4localpro.viewmodel.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProviderDetailsScreen(
    providerViewModel: ProviderViewModel,
    bookingViewModel: BookingViewModel,
    authViewModel: AuthViewModel,
    reviewViewModel: ReviewViewModel = androidx.lifecycle.viewmodel.compose.viewModel(),
    aiViewModel: AiViewModel = androidx.lifecycle.viewmodel.compose.viewModel(),
    providerId: String,
    onBackClick: () -> Unit,
    onBookClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val provider by providerViewModel.selectedProvider.collectAsState()
    val currentUser by authViewModel.currentUser.collectAsState()
    val createBookingState by bookingViewModel.createBookingUiState.collectAsState()
    val providerReviews by reviewViewModel.providerReviews.collectAsState()
    val ratingSummary by reviewViewModel.ratingSummary.collectAsState()
    val aiReviewSummary by aiViewModel.aiReviewSummary.collectAsState()

    var showBookingSheet by remember { mutableStateOf(false) }
    var selectedService by remember { mutableStateOf<ServiceItem?>(null) }
    var problemDescription by remember { mutableStateOf("") }
    var contactPhone by remember(currentUser) { mutableStateOf(currentUser?.phone ?: "") }
    var serviceAddress by remember(currentUser) { mutableStateOf(currentUser?.primaryAddress ?: "42 Park Street, Connaught Place") }
    var selectedDateSlot by remember { mutableStateOf("Today") }
    var selectedTimeSlot by remember { mutableStateOf("4:00 PM") }

    androidx.activity.compose.BackHandler {
        if (showBookingSheet) {
            showBookingSheet = false
            bookingViewModel.resetCreateState()
        } else {
            onBackClick()
        }
    }

    LaunchedEffect(providerId) {
        providerViewModel.selectProviderById(providerId)
        reviewViewModel.loadProviderReviews(providerId)
    }

    LaunchedEffect(providerReviews) {
        if (providerReviews.isNotEmpty()) {
            aiViewModel.loadAiReviewSummary(providerId, providerReviews)
        }
    }

    val currentProvider = provider

    if (currentProvider == null) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            CircularProgressIndicator()
        }
        return
    }

    if (showBookingSheet) {
        ModalBottomSheet(
            onDismissRequest = {
                showBookingSheet = false
                bookingViewModel.resetCreateState()
            },
            sheetState = rememberModalBottomSheetState()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                Text(
                    text = "Request Booking",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Pro: ${currentProvider.name}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(modifier = Modifier.height(14.dp))

                if (createBookingState is CreateBookingUiState.Error) {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 12.dp),
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.errorContainer
                    ) {
                        Text(
                            text = (createBookingState as CreateBookingUiState.Error).message,
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }

                // Select Service
                if (currentProvider.servicesOffered.isNotEmpty()) {
                    Text(text = "Select Service Offered", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(6.dp))
                    currentProvider.servicesOffered.forEach { s ->
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 3.dp)
                                .clickable { selectedService = s },
                            colors = CardDefaults.cardColors(
                                containerColor = if (selectedService?.id == s.id) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant
                            )
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                RadioButton(selected = selectedService?.id == s.id, onClick = { selectedService = s })
                                Spacer(modifier = Modifier.width(6.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(s.title, fontWeight = FontWeight.Bold)
                                    Text("₹${s.price.toInt()} • ${s.durationText}", style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                }

                // Problem Description
                OutlinedTextField(
                    value = problemDescription,
                    onValueChange = { problemDescription = it },
                    label = { Text("Problem Description / Instructions") },
                    placeholder = { Text("e.g. Kitchen sink pipe leaking from joint...") },
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(8.dp))

                OutlinedTextField(
                    value = contactPhone,
                    onValueChange = { contactPhone = it },
                    label = { Text("Contact Phone") },
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(8.dp))

                OutlinedTextField(
                    value = serviceAddress,
                    onValueChange = { serviceAddress = it },
                    label = { Text("Service Address") },
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(12.dp))

                // Time Slots
                Text(text = "Preferred Date & Time", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    val dates = listOf("Today", "Tomorrow", "Day After")
                    dates.forEach { d ->
                        FilterChip(
                            selected = selectedDateSlot == d,
                            onClick = { selectedDateSlot = d },
                            label = { Text(d) }
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    val times = listOf("10:00 AM", "2:00 PM", "4:00 PM", "6:00 PM")
                    times.forEach { t ->
                        FilterChip(
                            selected = selectedTimeSlot == t,
                            onClick = { selectedTimeSlot = t },
                            label = { Text(t) }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                val estPrice = selectedService?.price ?: currentProvider.startingPrice

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(text = "Estimated Price", style = MaterialTheme.typography.bodyMedium)
                            Text(text = "₹${estPrice.toInt()}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(text = "Visiting & Inspection Fee", style = MaterialTheme.typography.bodyMedium)
                            Text(text = "FREE", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                LocalProButton(
                    text = "Submit Booking Request",
                    isLoading = createBookingState is CreateBookingUiState.Submitting,
                    onClick = {
                        val userId = currentUser?.id ?: "guest_${System.currentTimeMillis()}"
                        val userName = currentUser?.name ?: "Guest Customer"
                        val serviceTitle = selectedService?.title ?: (currentProvider.categoryName + " Service")

                        bookingViewModel.createBooking(
                            customerId = userId,
                            customerName = userName,
                            customerPhone = contactPhone,
                            providerId = currentProvider.id,
                            providerName = currentProvider.name,
                            providerPhone = currentProvider.phone,
                            serviceId = selectedService?.id,
                            serviceName = serviceTitle,
                            description = if (problemDescription.isBlank()) "Standard $serviceTitle requested." else problemDescription,
                            serviceAddress = serviceAddress,
                            preferredDate = selectedDateSlot,
                            preferredTime = selectedTimeSlot,
                            estimatedPrice = estPrice
                        )
                    }
                )

                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }

    if (createBookingState is CreateBookingUiState.Success) {
        val createdBooking = (createBookingState as CreateBookingUiState.Success).booking
        AlertDialog(
            onDismissRequest = {
                bookingViewModel.resetCreateState()
                showBookingSheet = false
                onBackClick()
            },
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.CheckCircle,
                        contentDescription = null,
                        tint = LocalProVerifiedBlue,
                        modifier = Modifier.size(28.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(text = "Booking Request Sent! 🎉", fontWeight = FontWeight.Bold)
                }
            },
            text = {
                Column {
                    Text(text = "Order #${createdBooking.id} submitted successfully.", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyLarge)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(text = "Pro: ${createdBooking.providerName}")
                    Text(text = "Service: ${createdBooking.serviceName}")
                    Text(text = "Scheduled: ${createdBooking.preferredDate} at ${createdBooking.preferredTime}")
                    Text(text = "Estimated Price: ₹${createdBooking.quotedPrice?.toInt() ?: 0}")
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(text = "Status: PENDING (Waiting for provider confirmation)", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        bookingViewModel.resetCreateState()
                        showBookingSheet = false
                        onBackClick()
                    }
                ) {
                    Text(text = "Done")
                }
            }
        )
    }

    Scaffold(
        bottomBar = {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 8.dp
            ) {
                Row(
                    modifier = Modifier
                        .padding(16.dp)
                        .fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Starting From",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "₹${currentProvider.startingPrice.toInt()}",
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    LocalProButton(
                        text = "Book Service",
                        onClick = {
                            if (onBookClick != null) {
                                onBookClick()
                            } else {
                                showBookingSheet = true
                            }
                        },
                        modifier = Modifier.weight(1.2f),
                        icon = Icons.Default.CalendarToday
                    )
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
        ) {
            // Header Image / Hero Area
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(200.dp)
                    .background(MaterialTheme.colorScheme.primaryContainer)
            ) {
                IconButton(
                    onClick = onBackClick,
                    modifier = Modifier
                        .padding(16.dp)
                        .align(Alignment.TopStart)
                        .background(MaterialTheme.colorScheme.surface, CircleShape)
                ) {
                    Icon(
                        imageVector = Icons.Default.ArrowBack,
                        contentDescription = "Back",
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }

                Box(
                    modifier = Modifier
                        .size(88.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary)
                        .align(Alignment.Center),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = currentProvider.name.take(1),
                        style = MaterialTheme.typography.headlineLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                }
            }

            Column(modifier = Modifier.padding(20.dp)) {
                // Name & Verified Badge
                Row(
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = currentProvider.name,
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.weight(1f)
                    )
                    if (currentProvider.isVerified) {
                        Spacer(modifier = Modifier.width(6.dp))
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = LocalProVerifiedContainer
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.CheckCircle,
                                    contentDescription = "Verified",
                                    tint = LocalProVerifiedBlue,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "Verified Pro",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = LocalProVerifiedBlue
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = currentProvider.categoryName + " • " + currentProvider.yearsExperience + " years experience",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(modifier = Modifier.height(12.dp))

                // Stats Cards
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Card(
                        modifier = Modifier.weight(1f),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.Star,
                                    contentDescription = null,
                                    tint = LocalProAmberSecondary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "${if (ratingSummary.reviewCount > 0) ratingSummary.averageRating else currentProvider.rating}",
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Text(
                                text = "${ratingSummary.reviewCount} Reviews",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Card(
                        modifier = Modifier.weight(1f),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.LocationOn,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "${currentProvider.distanceKm} km",
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Text(
                                text = "Distance",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Card(
                        modifier = Modifier.weight(1f),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                imageVector = Icons.Default.Phone,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = if (currentProvider.isEmergencyAvailable) "Available" else "Offline",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                // Bio
                Text(
                    text = "About Professional",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = currentProvider.bio,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(modifier = Modifier.height(20.dp))

                // Services & Pricing Catalog
                Text(
                    text = "Services Offered",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(8.dp))

                currentProvider.servicesOffered.forEach { service ->
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 8.dp)
                            .clickable {
                                selectedService = service
                                showBookingSheet = true
                            },
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .padding(12.dp)
                                .fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = service.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = service.description + " • " + service.durationText,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                text = "₹${service.price.toInt()}",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                // AI Review Summary Card
                if (aiReviewSummary != null) {
                    val summary = aiReviewSummary!!
                    Card(
                        modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp),
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f))
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("AI Review Summary 🤖", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(summary.summaryText, style = MaterialTheme.typography.bodyMedium)
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                summary.keyPositives.forEach { pos ->
                                    Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surface) {
                                        Text("✓ $pos", style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp), fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }
                }

                // Customer Reviews & Distribution
                Text(
                    text = "Customer Ratings & Reviews ★",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(8.dp))

                // Star Rating Breakdown
                Card(
                    modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("${if (ratingSummary.reviewCount > 0) ratingSummary.averageRating else currentProvider.rating}", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("★ (${ratingSummary.reviewCount} Verified Reviews)", style = MaterialTheme.typography.titleMedium, color = LocalProAmberSecondary, fontWeight = FontWeight.Bold)
                        }
                        Spacer(modifier = Modifier.height(8.dp))

                        (5 downTo 1).forEach { star ->
                            val count = ratingSummary.starDistribution[star] ?: 0
                            val total = if (ratingSummary.reviewCount == 0) 1 else ratingSummary.reviewCount
                            val fraction = (count.toFloat() / total.toFloat()).coerceIn(0f, 1f)

                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 2.dp)) {
                                Text("$star ★", style = MaterialTheme.typography.labelSmall, modifier = Modifier.width(28.dp))
                                LinearProgressIndicator(
                                    progress = { fraction },
                                    modifier = Modifier.weight(1f).height(6.dp).clip(CircleShape),
                                    color = LocalProAmberSecondary
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("$count", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }

                if (providerReviews.isEmpty()) {
                    Text("No customer reviews yet. Be the first to book and review!", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else {
                    providerReviews.forEach { review ->
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 8.dp),
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = review.customerName,
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold
                                        )
                                        if (review.isVerifiedBooking) {
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Icon(
                                                imageVector = Icons.Default.Verified,
                                                contentDescription = "Verified Booking",
                                                tint = LocalProVerifiedBlue,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                    Text(
                                        text = "${review.rating} ★",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = LocalProAmberSecondary
                                    )
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = review.comment,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = review.createdAt,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(32.dp))
            }
        }
    }
}
