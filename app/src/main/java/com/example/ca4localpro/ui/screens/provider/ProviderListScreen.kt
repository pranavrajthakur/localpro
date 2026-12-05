package com.example.ca4localpro.ui.screens.provider

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ca4localpro.data.repository.SortOption
import com.example.ca4localpro.ui.components.ProviderCard
import com.example.ca4localpro.ui.components.SearchBarCard
import com.example.ca4localpro.viewmodel.ProviderListUiState
import com.example.ca4localpro.viewmodel.ProviderViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProviderListScreen(
    viewModel: ProviderViewModel,
    initialCategory: String?,
    initialQuery: String?,
    onProviderClick: (String) -> Unit,
    onBackClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsState()
    val searchQuery by viewModel.searchQuery.collectAsState()
    val minRatingFilter by viewModel.minRatingFilter.collectAsState()
    val availableOnlyFilter by viewModel.availableOnlyFilter.collectAsState()
    val currentSortOption by viewModel.sortOption.collectAsState()

    var showSortMenu by remember { mutableStateOf(false) }
    var showFilterSheet by remember { mutableStateOf(false) }

    LaunchedEffect(initialCategory, initialQuery) {
        if (!initialCategory.isNullOrEmpty()) {
            viewModel.filterByCategory(initialCategory)
        } else if (!initialQuery.isNullOrEmpty()) {
            viewModel.search(initialQuery)
        } else {
            viewModel.loadProviders()
        }
    }

    if (showFilterSheet) {
        ModalBottomSheet(
            onDismissRequest = { showFilterSheet = false },
            sheetState = rememberModalBottomSheetState()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp)
            ) {
                Text(
                    text = "Filter & Sort Professionals",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(16.dp))

                // Sort Options
                Text(text = "Sort By", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(8.dp))
                SortOption.entries.forEach { option ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                viewModel.setSortOption(option)
                            }
                            .padding(vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = option == currentSortOption,
                            onClick = { viewModel.setSortOption(option) }
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(text = option.displayName, style = MaterialTheme.typography.bodyLarge)
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Minimum Rating Filter
                Text(text = "Rating Filter", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = minRatingFilter == null,
                        onClick = { viewModel.setRatingFilter(null) },
                        label = { Text("Any Rating") }
                    )
                    FilterChip(
                        selected = minRatingFilter == 4.0f,
                        onClick = { viewModel.setRatingFilter(if (minRatingFilter == 4.0f) null else 4.0f) },
                        label = { Text("★ 4.0+") }
                    )
                    FilterChip(
                        selected = minRatingFilter == 4.5f,
                        onClick = { viewModel.setRatingFilter(if (minRatingFilter == 4.5f) null else 4.5f) },
                        label = { Text("★ 4.5+") }
                    )
                }

                Spacer(modifier = Modifier.height(24.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    OutlinedButton(onClick = {
                        viewModel.clearFilters()
                        showFilterSheet = false
                    }) {
                        Text("Reset All")
                    }
                    Button(onClick = { showFilterSheet = false }) {
                        Text("Apply Filters")
                    }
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
                            imageVector = Icons.Default.ArrowBack,
                            contentDescription = "Back"
                        )
                    }
                    Spacer(modifier = Modifier.width(4.dp))
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (!initialCategory.isNullOrEmpty()) "Local ${initialCategory.replaceFirstChar { it.uppercase() }} Pros" else "Verified Professionals",
                        style = MaterialTheme.typography.headlineLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    val resultCount = when (val state = uiState) {
                        is ProviderListUiState.Success -> state.providers.size
                        else -> 0
                    }
                    Text(
                        text = "$resultCount verified professionals near you",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Search Bar
            SearchBarCard(
                query = searchQuery,
                onQueryChange = { viewModel.search(it) },
                onSearch = { },
                placeholder = "Search by provider name, service or bio..."
            )

            Spacer(modifier = Modifier.height(10.dp))

            // Filter Chips Bar
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(bottom = 12.dp)
            ) {
                item {
                    AssistChip(
                        onClick = { showFilterSheet = true },
                        label = { Text("Filter & Sort") },
                        leadingIcon = { Icon(Icons.Default.FilterList, contentDescription = null, modifier = Modifier.size(18.dp)) },
                        colors = AssistChipDefaults.assistChipColors(
                            containerColor = MaterialTheme.colorScheme.primaryContainer
                        )
                    )
                }

                item {
                    FilterChip(
                        selected = availableOnlyFilter,
                        onClick = { viewModel.setAvailableOnly(!availableOnlyFilter) },
                        label = { Text("Available Now") },
                        leadingIcon = {
                            if (availableOnlyFilter) {
                                Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                            }
                        }
                    )
                }

                item {
                    FilterChip(
                        selected = minRatingFilter == 4.0f,
                        onClick = { viewModel.setRatingFilter(if (minRatingFilter == 4.0f) null else 4.0f) },
                        label = { Text("★ 4.0+") }
                    )
                }

                item {
                    Box {
                        FilterChip(
                            selected = false,
                            onClick = { showSortMenu = true },
                            label = { Text("Sort: ${currentSortOption.displayName}") },
                            trailingIcon = { Icon(Icons.Default.ArrowDropDown, contentDescription = null) }
                        )

                        DropdownMenu(
                            expanded = showSortMenu,
                            onDismissRequest = { showSortMenu = false }
                        ) {
                            SortOption.entries.forEach { option ->
                                DropdownMenuItem(
                                    text = { Text(option.displayName) },
                                    onClick = {
                                        viewModel.setSortOption(option)
                                        showSortMenu = false
                                    }
                                )
                            }
                        }
                    }
                }

                if (searchQuery.isNotBlank() || minRatingFilter != null || availableOnlyFilter) {
                    item {
                        TextButton(onClick = { viewModel.clearFilters() }) {
                            Text("Clear All")
                        }
                    }
                }
            }

            // Body States
            when (val state = uiState) {
                is ProviderListUiState.Loading -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(32.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            CircularProgressIndicator()
                            Spacer(modifier = Modifier.height(12.dp))
                            Text("Finding verified professionals...", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }

                is ProviderListUiState.Error -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)
                        ) {
                            Column(
                                modifier = Modifier.padding(20.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text("Unable to load professionals", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.Bold)
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(state.message, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onErrorContainer)
                                Spacer(modifier = Modifier.height(12.dp))
                                Button(onClick = { viewModel.loadProviders() }) {
                                    Text("Retry")
                                }
                            }
                        }
                    }
                }

                is ProviderListUiState.Empty -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(32.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(Icons.Default.SearchOff, contentDescription = null, modifier = Modifier.size(56.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = state.message,
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                fontWeight = FontWeight.Medium
                            )
                            Spacer(modifier = Modifier.height(16.dp))
                            OutlinedButton(onClick = { viewModel.clearFilters() }) {
                                Text("Reset Filters")
                            }
                        }
                    }
                }

                is ProviderListUiState.Success -> {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        contentPadding = PaddingValues(bottom = 28.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(state.providers, key = { it.id }) { provider ->
                            ProviderCard(
                                provider = provider,
                                onClick = { onProviderClick(provider.id) }
                            )
                        }
                    }
                }
            }
        }
    }
}
