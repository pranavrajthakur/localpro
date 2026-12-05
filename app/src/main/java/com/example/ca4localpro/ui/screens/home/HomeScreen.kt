package com.example.ca4localpro.ui.screens.home

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ca4localpro.ui.components.*
import com.example.ca4localpro.ui.theme.LocalProEmergencyContainer
import com.example.ca4localpro.ui.theme.LocalProEmergencyRed
import com.example.ca4localpro.viewmodel.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    viewModel: HomeViewModel,
    authViewModel: AuthViewModel = androidx.lifecycle.viewmodel.compose.viewModel(),
    emergencyViewModel: EmergencyViewModel = androidx.lifecycle.viewmodel.compose.viewModel(),
    quoteViewModel: QuoteViewModel = androidx.lifecycle.viewmodel.compose.viewModel(),
    aiViewModel: AiViewModel = androidx.lifecycle.viewmodel.compose.viewModel(),
    onCategoryClick: (String) -> Unit,
    onProviderClick: (String) -> Unit,
    onSeeAllCategoriesClick: () -> Unit,
    onSeeAllProvidersClick: () -> Unit,
    onEmergencyClick: () -> Unit,
    onMyBookingsClick: () -> Unit,
    onProfileClick: () -> Unit,
    onMapClick: (() -> Unit)? = null,
    onNotificationClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val categories by viewModel.categories.collectAsState()
    val nearbyProviders by viewModel.nearbyProviders.collectAsState()
    val currentAddress by viewModel.currentAddress.collectAsState()
    val searchQuery by viewModel.searchQuery.collectAsState()
    val currentUser by authViewModel.currentUser.collectAsState()

    val emergencyState by emergencyViewModel.uiState.collectAsState()
    val quoteState by quoteViewModel.uiState.collectAsState()
    val aiSearchState by aiViewModel.searchUiState.collectAsState()
    val aiRecommendedPros by aiViewModel.aiRecommendedProviders.collectAsState()

    var showLocationSheet by remember { mutableStateOf(false) }
    var showQuoteDialog by remember { mutableStateOf(false) }
    var showEmergencyDialog by remember { mutableStateOf(false) }

    androidx.activity.compose.BackHandler(enabled = showLocationSheet || showEmergencyDialog || showQuoteDialog) {
        showLocationSheet = false
        showEmergencyDialog = false
        showQuoteDialog = false
        emergencyViewModel.resetState()
        quoteViewModel.resetState()
    }

    // Emergency form fields
    var emergencyCategory by remember { mutableStateOf("plumbing") }
    var emergencyCategoryTitle by remember { mutableStateOf("Emergency Plumbing") }
    var emergencyDescription by remember { mutableStateOf("") }
    var emergencyPhone by remember(currentUser) { mutableStateOf(currentUser?.phone ?: "") }
    var emergencyAddress by remember(currentAddress) { mutableStateOf(currentAddress) }

    // Quote form fields
    var quoteCategory by remember { mutableStateOf("plumbing") }
    var quoteCategoryTitle by remember { mutableStateOf("Plumbing") }
    var quoteDescription by remember { mutableStateOf("") }
    var quotePhone by remember(currentUser) { mutableStateOf(currentUser?.phone ?: "") }
    var quoteAddress by remember(currentAddress) { mutableStateOf(currentAddress) }
    var quoteDate by remember { mutableStateOf("Tomorrow") }
    var quoteTime by remember { mutableStateOf("10:00 AM") }

    val presetAddresses = listOf(
        "42 Park Street, Connaught Place",
        "Sector 14, Metro Area",
        "Green Park Avenue, Block C",
        "Civil Lines, Near City Center"
    )

    if (showLocationSheet) {
        ModalBottomSheet(
            onDismissRequest = { showLocationSheet = false },
            sheetState = rememberModalBottomSheetState()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp)
            ) {
                Text(
                    text = "Select Service Location",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(12.dp))

                presetAddresses.forEach { addr ->
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                            .clickable {
                                viewModel.currentAddress.value = addr
                                showLocationSheet = false
                            },
                        colors = CardDefaults.cardColors(
                            containerColor = if (addr == currentAddress) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant
                        )
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.LocationOn,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                text = addr,
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = if (addr == currentAddress) FontWeight.Bold else FontWeight.Normal,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }

    if (showEmergencyDialog) {
        AlertDialog(
            onDismissRequest = {
                showEmergencyDialog = false
                emergencyViewModel.resetState()
            },
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.FlashOn, contentDescription = null, tint = LocalProEmergencyRed)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Emergency Service Dispatch 🚨", fontWeight = FontWeight.Bold)
                }
            },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    if (emergencyState is EmergencyUiState.Error) {
                        Text(
                            text = (emergencyState as EmergencyUiState.Error).message,
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                    }

                    Text("Select Emergency Service", fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(6.dp))

                    val emgCategories = listOf(
                        "plumbing" to "Emergency Plumbing",
                        "electrical" to "Electrical Breakdown",
                        "ac_repair" to "AC Water Leak / Failure",
                        "mechanic" to "Roadside Vehicle Breakdown"
                    )

                    emgCategories.forEach { (catId, catTitle) ->
                        FilterChip(
                            selected = emergencyCategory == catId,
                            onClick = {
                                emergencyCategory = catId
                                emergencyCategoryTitle = catTitle
                            },
                            label = { Text(catTitle) },
                            modifier = Modifier.padding(vertical = 2.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    OutlinedTextField(
                        value = emergencyDescription,
                        onValueChange = { emergencyDescription = it },
                        label = { Text("Problem Details") },
                        placeholder = { Text("e.g. Major water pipe leakage under kitchen sink...") },
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    OutlinedTextField(
                        value = emergencyPhone,
                        onValueChange = { emergencyPhone = it },
                        label = { Text("Emergency Contact Number") },
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    OutlinedTextField(
                        value = emergencyAddress,
                        onValueChange = { emergencyAddress = it },
                        label = { Text("Service Location") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val userId = currentUser?.id ?: "guest_${System.currentTimeMillis()}"
                        val userName = currentUser?.name ?: "Customer"

                        emergencyViewModel.createEmergencyRequest(
                            customerId = userId,
                            customerName = userName,
                            customerPhone = emergencyPhone,
                            categoryId = emergencyCategory,
                            categoryTitle = emergencyCategoryTitle,
                            problemDescription = emergencyDescription,
                            serviceAddress = emergencyAddress
                        )
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = LocalProEmergencyRed)
                ) {
                    Text(if (emergencyState is EmergencyUiState.Submitting) "Dispatching..." else "Dispatch Emergency Pro")
                }
            },
            dismissButton = {
                TextButton(onClick = {
                    showEmergencyDialog = false
                    emergencyViewModel.resetState()
                }) {
                    Text("Cancel")
                }
            }
        )
    }

    if (emergencyState is EmergencyUiState.Success) {
        val req = (emergencyState as EmergencyUiState.Success).request
        AlertDialog(
            onDismissRequest = {
                emergencyViewModel.resetState()
                showEmergencyDialog = false
            },
            title = {
                Text("Emergency Request Dispatched! 🚨", fontWeight = FontWeight.Bold)
            },
            text = {
                Column {
                    Text("Request #${req.id} created.", fontWeight = FontWeight.Bold)
                    Text("Category: ${req.categoryTitle}")
                    Text("Address: ${req.serviceAddress}")
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("Status: SEARCHING NEARBY VERIFIED PROS...", style = MaterialTheme.typography.labelLarge, color = LocalProEmergencyRed)
                }
            },
            confirmButton = {
                Button(onClick = {
                    emergencyViewModel.resetState()
                    showEmergencyDialog = false
                }) {
                    Text("Done")
                }
            }
        )
    }

    if (showQuoteDialog) {
        AlertDialog(
            onDismissRequest = {
                showQuoteDialog = false
                quoteViewModel.resetState()
            },
            title = {
                Text(text = "Request Custom Quote 📝", fontWeight = FontWeight.Bold)
            },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    if (quoteState is QuoteUiState.Error) {
                        Text(
                            text = (quoteState as QuoteUiState.Error).message,
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                    }

                    Text("Select Service Category", fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(4.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(categories, key = { it.id }) { cat ->
                            FilterChip(
                                selected = quoteCategory == cat.id,
                                onClick = {
                                    quoteCategory = cat.id
                                    quoteCategoryTitle = cat.title
                                },
                                label = { Text(cat.title) }
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    OutlinedTextField(
                        value = quoteDescription,
                        onValueChange = { quoteDescription = it },
                        label = { Text("Task Description / Requirements") },
                        placeholder = { Text("e.g. Need complete bathroom wall tile waterproofing and pipe fitting...") },
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    OutlinedTextField(
                        value = quotePhone,
                        onValueChange = { quotePhone = it },
                        label = { Text("Contact Number") },
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    OutlinedTextField(
                        value = quoteAddress,
                        onValueChange = { quoteAddress = it },
                        label = { Text("Service Location") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val userId = currentUser?.id ?: "guest_${System.currentTimeMillis()}"
                        val userName = currentUser?.name ?: "Customer"

                        quoteViewModel.createQuoteRequest(
                            customerId = userId,
                            customerName = userName,
                            customerPhone = quotePhone,
                            categoryId = quoteCategory,
                            categoryTitle = quoteCategoryTitle,
                            description = quoteDescription,
                            serviceAddress = quoteAddress,
                            preferredDate = quoteDate,
                            preferredTime = quoteTime
                        )
                    }
                ) {
                    Text(if (quoteState is QuoteUiState.Submitting) "Submitting..." else "Submit Request")
                }
            },
            dismissButton = {
                TextButton(onClick = {
                    showQuoteDialog = false
                    quoteViewModel.resetState()
                }) {
                    Text(text = "Cancel")
                }
            }
        )
    }

    if (quoteState is QuoteUiState.Success) {
        val req = (quoteState as QuoteUiState.Success).request
        AlertDialog(
            onDismissRequest = {
                quoteViewModel.resetState()
                showQuoteDialog = false
            },
            title = {
                Text("Quote Request Created! 📝", fontWeight = FontWeight.Bold)
            },
            text = {
                Column {
                    Text("Request #${req.id} created.", fontWeight = FontWeight.Bold)
                    Text("Service: ${req.categoryTitle}")
                    Text("Address: ${req.serviceAddress}")
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("Multiple local verified pros will review and submit quotations.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary)
                }
            },
            confirmButton = {
                Button(onClick = {
                    quoteViewModel.resetState()
                    showQuoteDialog = false
                }) {
                    Text("Done")
                }
            }
        )
    }

    Surface(
        modifier = modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 1. Compact Top Bar: Location & Profile Avatar
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    LocationHeader(
                        currentAddress = currentAddress,
                        onAddressClick = { showLocationSheet = true },
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    IconButton(
                        onClick = { if (onMapClick != null) onMapClick() },
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.secondaryContainer)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Map,
                            contentDescription = "Map View",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    IconButton(
                        onClick = { if (onNotificationClick != null) onNotificationClick() },
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.tertiaryContainer)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Notifications,
                            contentDescription = "Notifications",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    IconButton(
                        onClick = onProfileClick,
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primaryContainer)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Person,
                            contentDescription = "Profile",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            // 2. Main Search Area with AI Smart Assistant Trigger
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "What do you need help with?",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.primaryContainer,
                                modifier = Modifier.clickable {
                                    aiViewModel.analyzeNaturalLanguageSearch(searchQuery)
                                }
                            ) {
                                Row(modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("AI Search 🤖", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Describe your problem naturally in plain English",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        SearchBarCard(
                            query = searchQuery,
                            onQueryChange = {
                                viewModel.searchQuery.value = it
                                if (it.length > 3) {
                                    aiViewModel.analyzeNaturalLanguageSearch(it)
                                } else if (it.isEmpty()) {
                                    aiViewModel.resetState()
                                }
                            },
                            onSearch = { onSeeAllProvidersClick() },
                            placeholder = "e.g. My AC is leaking or sink pipe burst..."
                        )
                    }
                }
            }

            // 2b. AI Assistant Results Card
            if (aiSearchState !is AiSearchUiState.Idle) {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f))
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("AI Assistant Analysis 🤖", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Spacer(modifier = Modifier.weight(1f))
                                IconButton(onClick = { aiViewModel.resetState() }) {
                                    Icon(Icons.Default.Close, contentDescription = "Close AI")
                                }
                            }

                            when (val state = aiSearchState) {
                                is AiSearchUiState.Idle -> { }
                                is AiSearchUiState.Analyzing -> {
                                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 8.dp)) {
                                        CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text("Analyzing problem and matching verified pros...", style = MaterialTheme.typography.bodyMedium)
                                    }
                                }

                                is AiSearchUiState.ClarificationNeeded -> {
                                    Text(state.message, color = MaterialTheme.colorScheme.onSecondaryContainer, style = MaterialTheme.typography.bodyMedium)
                                }

                                is AiSearchUiState.Error -> {
                                    Text(state.message, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
                                }

                                is AiSearchUiState.IntentResolved -> {
                                    val intent = state.intent
                                    Text("Matched Service: ${intent.categoryTitle}", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                                    Text("Problem: ${intent.problemSummary}", style = MaterialTheme.typography.bodyMedium)

                                    if (intent.safetyAdvice != null) {
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Surface(shape = RoundedCornerShape(8.dp), color = LocalProEmergencyContainer) {
                                            Text(intent.safetyAdvice, modifier = Modifier.padding(8.dp), color = LocalProEmergencyRed, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                                        }
                                    }

                                    if (aiRecommendedPros.isNotEmpty()) {
                                        Spacer(modifier = Modifier.height(10.dp))
                                        Text("Top AI Recommended Pros (${aiRecommendedPros.size}):", fontWeight = FontWeight.Bold)
                                        Spacer(modifier = Modifier.height(6.dp))
                                        aiRecommendedPros.take(2).forEach { pro ->
                                            Card(
                                                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp).clickable { onProviderClick(pro.id) },
                                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                                            ) {
                                                Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                                                    Column(modifier = Modifier.weight(1f)) {
                                                        Text(pro.name, fontWeight = FontWeight.Bold)
                                                        Text("★ ${pro.rating} • ${pro.categoryName} • ${pro.distanceKm} km away", style = MaterialTheme.typography.bodySmall)
                                                    }
                                                    Text("Starts ₹${pro.startingPrice.toInt()}", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 3. Compact Quick Actions Bar
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Emergency Button
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .clickable { showEmergencyDialog = true },
                        shape = RoundedCornerShape(12.dp),
                        color = LocalProEmergencyContainer
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.FlashOn,
                                contentDescription = null,
                                tint = LocalProEmergencyRed,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Emergency",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = LocalProEmergencyRed,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    // Custom Quote Button
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .clickable { showQuoteDialog = true },
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Description,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Get Quote",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    // My Bookings Button
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .clickable { onMyBookingsClick() },
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Schedule,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Bookings",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            // 4. Popular Services Grid / Carousel
            item {
                Column {
                    SectionHeader(
                        title = "Popular Services",
                        actionText = "See All",
                        onActionClick = onSeeAllCategoriesClick
                    )

                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        contentPadding = PaddingValues(vertical = 4.dp)
                    ) {
                        items(categories, key = { it.id }) { category ->
                            ServiceCategoryCard(
                                category = category,
                                onClick = { onCategoryClick(category.id) }
                            )
                        }
                    }
                }
            }

            // 5. Nearby Professionals
            item {
                SectionHeader(
                    title = "Nearby Professionals",
                    actionText = "View All",
                    onActionClick = onSeeAllProvidersClick
                )
            }

            items(nearbyProviders.take(4), key = { "nearby_${it.id}" }) { provider ->
                ProviderCard(
                    provider = provider,
                    onClick = { onProviderClick(provider.id) }
                )
            }
        }
    }
}
