package com.example.ca4localpro.ui.screens.bookings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ca4localpro.data.repository.Booking
import com.example.ca4localpro.data.repository.BookingStatus
import com.example.ca4localpro.data.repository.QuoteRequest
import com.example.ca4localpro.ui.theme.LocalProAmberSecondary
import com.example.ca4localpro.ui.theme.LocalProTealContainer
import com.example.ca4localpro.viewmodel.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BookingsScreen(
    bookingViewModel: BookingViewModel,
    authViewModel: AuthViewModel,
    emergencyViewModel: EmergencyViewModel = androidx.lifecycle.viewmodel.compose.viewModel(),
    quoteViewModel: QuoteViewModel = androidx.lifecycle.viewmodel.compose.viewModel(),
    paymentViewModel: PaymentViewModel = androidx.lifecycle.viewmodel.compose.viewModel(),
    reviewViewModel: ReviewViewModel = androidx.lifecycle.viewmodel.compose.viewModel(),
    onProviderClick: (String) -> Unit = {},
    onBackClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val currentUser by authViewModel.currentUser.collectAsState()
    val bookingsState by bookingViewModel.customerBookingsUiState.collectAsState()
    val emergencyRequests by emergencyViewModel.requestsList.collectAsState()
    val quoteRequests by quoteViewModel.customerQuoteRequests.collectAsState()
    val quotationsForSelectedReq by quoteViewModel.quotationsForRequest.collectAsState()
    val paymentState by paymentViewModel.uiState.collectAsState()
    val submitReviewState by reviewViewModel.submitState.collectAsState()

    var selectedTab by remember { mutableStateOf(0) }
    var selectedBookingDetails by remember { mutableStateOf<Booking?>(null) }
    var selectedQuoteRequest by remember { mutableStateOf<QuoteRequest?>(null) }

    var showReviewModal by remember { mutableStateOf(false) }
    var reviewRating by remember { mutableStateOf(5.0f) }
    var reviewCommentText by remember { mutableStateOf("") }

    androidx.activity.compose.BackHandler(enabled = showReviewModal || selectedBookingDetails != null || selectedQuoteRequest != null) {
        showReviewModal = false
        selectedBookingDetails = null
        selectedQuoteRequest = null
        reviewViewModel.resetSubmitState()
        paymentViewModel.resetState()
    }

    LaunchedEffect(currentUser?.id) {
        val userId = currentUser?.id ?: ""
        bookingViewModel.loadCustomerBookings(userId)
        emergencyViewModel.loadCustomerEmergencyRequests(userId)
        quoteViewModel.loadCustomerQuoteRequests(userId)
        paymentViewModel.loadCustomerPayments(userId)
    }

    if (showReviewModal && selectedBookingDetails != null) {
        val b = selectedBookingDetails!!
        AlertDialog(
            onDismissRequest = {
                showReviewModal = false
                reviewViewModel.resetSubmitState()
            },
            title = { Text("Rate & Review Pro ★", fontWeight = FontWeight.Bold) },
            text = {
                Column {
                    Text("Service Pro: ${b.providerName}", fontWeight = FontWeight.Bold)
                    Text("Job: ${b.serviceName}")
                    Spacer(modifier = Modifier.height(10.dp))

                    if (submitReviewState is SubmitReviewUiState.Error) {
                        Text((submitReviewState as SubmitReviewUiState.Error).message, color = MaterialTheme.colorScheme.error)
                        Spacer(modifier = Modifier.height(6.dp))
                    }

                    Text("Select Rating:", fontWeight = FontWeight.Bold)
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        (1..5).forEach { star ->
                            IconButton(onClick = { reviewRating = star.toFloat() }) {
                                Icon(
                                    imageVector = Icons.Default.Star,
                                    contentDescription = "$star stars",
                                    tint = if (star <= reviewRating) LocalProAmberSecondary else MaterialTheme.colorScheme.surfaceVariant
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    OutlinedTextField(
                        value = reviewCommentText,
                        onValueChange = { reviewCommentText = it },
                        label = { Text("Written Review / Experience") },
                        placeholder = { Text("Describe the quality, timeliness and professionalism...") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        reviewViewModel.submitReview(
                            bookingId = b.id,
                            customerId = b.customerId,
                            customerName = b.customerName,
                            providerId = b.providerId,
                            rating = reviewRating,
                            comment = reviewCommentText
                        )
                    },
                    enabled = submitReviewState !is SubmitReviewUiState.Submitting
                ) {
                    Text(if (submitReviewState is SubmitReviewUiState.Submitting) "Submitting..." else "Submit Review")
                }
            },
            dismissButton = {
                TextButton(onClick = {
                    showReviewModal = false
                    reviewViewModel.resetSubmitState()
                }) {
                    Text("Cancel")
                }
            }
        )
    }

    if (submitReviewState is SubmitReviewUiState.Success) {
        AlertDialog(
            onDismissRequest = {
                reviewViewModel.resetSubmitState()
                showReviewModal = false
                selectedBookingDetails = null
            },
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.CheckCircle, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Review Published! 🎉", fontWeight = FontWeight.Bold)
                }
            },
            text = {
                Text("Thank you! Your verified booking review and star rating have been published to the provider's profile.")
            },
            confirmButton = {
                Button(onClick = {
                    reviewViewModel.resetSubmitState()
                    showReviewModal = false
                    selectedBookingDetails = null
                }) {
                    Text("Done")
                }
            }
        )
    }

    if (selectedBookingDetails != null && !showReviewModal) {
        val b = selectedBookingDetails!!
        val price = b.quotedPrice ?: 299.0

        AlertDialog(
            onDismissRequest = {
                selectedBookingDetails = null
                paymentViewModel.resetState()
            },
            title = {
                Text(text = "Booking Details #${b.id}", fontWeight = FontWeight.Bold)
            },
            text = {
                Column {
                    Text(text = "Provider: ${b.providerName}", fontWeight = FontWeight.Bold)
                    Text(text = "Service: ${b.serviceName}")
                    Text(text = "Scheduled: ${b.preferredDate} at ${b.preferredTime}")
                    Text(text = "Address: ${b.serviceAddress}")
                    Text(text = "Issue: ${b.description}")
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(text = "Status: ${b.status.displayName}", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                    Text(text = "Confirmed Price: ₹${price.toInt()}", fontWeight = FontWeight.Bold)

                    if (paymentState is PaymentUiState.Error) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text((paymentState as PaymentUiState.Error).message, color = MaterialTheme.colorScheme.error)
                    }

                    if (b.rejectionReason != null) {
                        Text(text = "Rejection Reason: ${b.rejectionReason}", color = MaterialTheme.colorScheme.error)
                    }
                    if (b.cancellationReason != null) {
                        Text(text = "Cancellation Reason: ${b.cancellationReason}", color = MaterialTheme.colorScheme.error)
                    }
                }
            },
            confirmButton = {
                Column {
                    if (b.status == BookingStatus.COMPLETED) {
                        Button(
                            onClick = { showReviewModal = true },
                            colors = ButtonDefaults.buttonColors(containerColor = LocalProAmberSecondary),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Default.Star, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Rate & Review Service ★")
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                    }

                    if (b.status == BookingStatus.ACCEPTED || b.status == BookingStatus.COMPLETED) {
                        Button(
                            onClick = {
                                paymentViewModel.initiatePaymentOrder(
                                    bookingId = b.id,
                                    customerId = b.customerId,
                                    providerId = b.providerId,
                                    amountRupees = price
                                )
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Default.Payment, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Pay Now via Razorpay (₹${price.toInt()})")
                        }
                    }

                    if (b.status == BookingStatus.PENDING || b.status == BookingStatus.ACCEPTED) {
                        TextButton(
                            onClick = {
                                val userId = currentUser?.id ?: ""
                                bookingViewModel.cancelBooking(b.id, reason = "Cancelled by customer", customerId = userId)
                                selectedBookingDetails = null
                            },
                            colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Cancel Booking")
                        }
                    }
                }
            },
            dismissButton = {
                Button(onClick = {
                    selectedBookingDetails = null
                    paymentViewModel.resetState()
                }) {
                    Text("Close")
                }
            }
        )
    }

    if (paymentState is PaymentUiState.CheckoutReady) {
        val orderInfo = (paymentState as PaymentUiState.CheckoutReady).orderInfo
        AlertDialog(
            onDismissRequest = { paymentViewModel.resetState() },
            title = { Text("Razorpay Secure Checkout 💳", fontWeight = FontWeight.Bold) },
            text = {
                Column {
                    Text("Order ID: ${orderInfo.orderId}")
                    Text("Amount: ₹${(orderInfo.amountPaise / 100)}")
                    Text("Merchant: LocalPro Marketplace")
                    Spacer(modifier = Modifier.height(10.dp))
                    Text("Select Test Payment Method:", fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(6.dp))
                    Card(modifier = Modifier.fillMaxWidth().clickable {
                        paymentViewModel.verifyPayment(
                            bookingId = orderInfo.bookingId,
                            razorpayOrderId = orderInfo.orderId,
                            razorpayPaymentId = "pay_${(100000..999999).random()}",
                            razorpaySignature = "sig_valid_test",
                            amountRupees = (orderInfo.amountPaise / 100).toDouble(),
                            customerId = currentUser?.id ?: ""
                        )
                    }) {
                        Text("▶ UPI / GPay / PhonePe (Instant Test Success)", modifier = Modifier.padding(12.dp), fontWeight = FontWeight.Bold)
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Card(modifier = Modifier.fillMaxWidth().clickable {
                        paymentViewModel.verifyPayment(
                            bookingId = orderInfo.bookingId,
                            razorpayOrderId = orderInfo.orderId,
                            razorpayPaymentId = "pay_${(100000..999999).random()}",
                            razorpaySignature = "sig_valid_test",
                            amountRupees = (orderInfo.amountPaise / 100).toDouble(),
                            customerId = currentUser?.id ?: ""
                        )
                    }) {
                        Text("▶ Credit / Debit Card (Instant Test Success)", modifier = Modifier.padding(12.dp), fontWeight = FontWeight.Bold)
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    paymentViewModel.recordFailure(orderInfo.bookingId, orderInfo.orderId, 0, "User cancelled Razorpay checkout")
                }) {
                    Text("Cancel Checkout", color = MaterialTheme.colorScheme.error)
                }
            }
        )
    }

    if (paymentState is PaymentUiState.Success) {
        val record = (paymentState as PaymentUiState.Success).paymentRecord
        AlertDialog(
            onDismissRequest = {
                paymentViewModel.resetState()
                selectedBookingDetails = null
            },
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.CheckCircle, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Payment Verified & Confirmed! 🎉", fontWeight = FontWeight.Bold)
                }
            },
            text = {
                Column {
                    Text("Transaction ID: ${record.id}", fontWeight = FontWeight.Bold)
                    Text("Razorpay Pay ID: ${record.razorpayPaymentId}")
                    Text("Amount Paid: ₹${record.amountRupees.toInt()}")
                    Text("Status: VERIFIED & RECORDED", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                }
            },
            confirmButton = {
                Button(onClick = {
                    paymentViewModel.resetState()
                    selectedBookingDetails = null
                }) {
                    Text("Done")
                }
            }
        )
    }

    if (selectedQuoteRequest != null) {
        val qr = selectedQuoteRequest!!
        LaunchedEffect(qr.id) {
            quoteViewModel.loadQuotationsForRequest(qr.id)
        }

        AlertDialog(
            onDismissRequest = { selectedQuoteRequest = null },
            title = {
                Text("Received Quotations for #${qr.id}", fontWeight = FontWeight.Bold)
            },
            text = {
                Column {
                    Text("Task: ${qr.categoryTitle}", fontWeight = FontWeight.Bold)
                    Text("Details: ${qr.description}")
                    Spacer(modifier = Modifier.height(10.dp))
                    Text("Quotations (${quotationsForSelectedReq.size}):", fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(6.dp))

                    if (quotationsForSelectedReq.isEmpty()) {
                        Text("Waiting for local verified pros to submit quotes...", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    } else {
                        quotationsForSelectedReq.forEach { q ->
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                            ) {
                                Column(modifier = Modifier.padding(10.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(q.providerName, fontWeight = FontWeight.Bold)
                                        Text("₹${q.proposedPrice.toInt()}", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                                    }
                                    Text("Est Time: ${q.estimatedCompletionTime} • ★ ${q.providerRating}", style = MaterialTheme.typography.bodySmall)
                                    Text("Note: ${q.providerNote}", style = MaterialTheme.typography.bodySmall)
                                    Spacer(modifier = Modifier.height(6.dp))

                                    if (qr.status == com.example.ca4localpro.data.repository.QuoteRequestStatus.OPEN) {
                                        Button(
                                            onClick = {
                                                quoteViewModel.acceptQuotation(qr, q) {
                                                    selectedQuoteRequest = null
                                                    selectedTab = 0
                                                }
                                            },
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Text("Accept Quote & Book (₹${q.proposedPrice.toInt()})")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = { selectedQuoteRequest = null }) {
                    Text("Close")
                }
            }
        )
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
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(bottom = 12.dp)
            ) {
                if (onBackClick != null) {
                    IconButton(onClick = onBackClick) {
                        Icon(
                            imageVector = Icons.Default.ArrowBack,
                            contentDescription = "Back to Home"
                        )
                    }
                    Spacer(modifier = Modifier.width(4.dp))
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "My Activity",
                        style = MaterialTheme.typography.headlineLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "Manage your bookings, emergency dispatches & quotes",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            TabRow(
                selectedTabIndex = selectedTab,
                modifier = Modifier.fillMaxWidth(),
                containerColor = MaterialTheme.colorScheme.surfaceVariant
            ) {
                Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("Bookings") })
                Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("Emergency") })
                Tab(selected = selectedTab == 2, onClick = { selectedTab = 2 }, text = { Text("Quotes") })
            }

            Spacer(modifier = Modifier.height(12.dp))

            when (selectedTab) {
                0 -> {
                    when (val state = bookingsState) {
                        is BookingListUiState.Loading -> {
                            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
                        }
                        is BookingListUiState.Error -> {
                            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { Text(state.message, color = MaterialTheme.colorScheme.error) }
                        }
                        is BookingListUiState.Empty -> {
                            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { Text(state.message, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                        }
                        is BookingListUiState.Success -> {
                            LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp), contentPadding = PaddingValues(bottom = 28.dp), modifier = Modifier.fillMaxSize()) {
                                items(state.bookings, key = { it.id }) { booking ->
                                    BookingCard(booking = booking, onClick = { selectedBookingDetails = booking })
                                }
                            }
                        }
                    }
                }

                1 -> {
                    if (emergencyRequests.isEmpty()) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text("No active emergency requests.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    } else {
                        LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp), contentPadding = PaddingValues(bottom = 28.dp), modifier = Modifier.fillMaxSize()) {
                            items(emergencyRequests, key = { it.id }) { req ->
                                Card(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(14.dp),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                                ) {
                                    Column(modifier = Modifier.padding(14.dp)) {
                                        Text("EMERGENCY #${req.id}", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.error)
                                        Text("Category: ${req.categoryTitle}", fontWeight = FontWeight.Bold)
                                        Text("Address: ${req.serviceAddress}")
                                        Text("Status: ${req.status.displayName}", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                                        if (req.assignedProviderName != null) {
                                            Text("Assigned Pro: ${req.assignedProviderName} (${req.assignedProviderPhone})")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                2 -> {
                    if (quoteRequests.isEmpty()) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text("No custom quote requests submitted.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    } else {
                        LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp), contentPadding = PaddingValues(bottom = 28.dp), modifier = Modifier.fillMaxSize()) {
                            items(quoteRequests, key = { it.id }) { qr ->
                                Card(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { selectedQuoteRequest = qr },
                                    shape = RoundedCornerShape(14.dp),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                                ) {
                                    Column(modifier = Modifier.padding(14.dp)) {
                                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                            Text("QUOTE REQUEST #${qr.id}", fontWeight = FontWeight.Bold)
                                            Surface(shape = RoundedCornerShape(6.dp), color = MaterialTheme.colorScheme.primaryContainer) {
                                                Text("${qr.quotationsCount} Quotes Received", style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(4.dp))
                                            }
                                        }
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(qr.categoryTitle, fontWeight = FontWeight.Bold)
                                        Text("Details: ${qr.description}")
                                        Text("Status: ${qr.status.displayName}", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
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

@Composable
fun BookingCard(
    booking: Booking,
    onClick: () -> Unit
) {
    val statusColor = when (booking.status) {
        BookingStatus.PENDING -> MaterialTheme.colorScheme.secondary
        BookingStatus.ACCEPTED -> MaterialTheme.colorScheme.primary
        BookingStatus.ON_THE_WAY, BookingStatus.IN_PROGRESS -> MaterialTheme.colorScheme.tertiary
        BookingStatus.COMPLETED -> MaterialTheme.colorScheme.primary
        BookingStatus.REJECTED, BookingStatus.CANCELLED -> MaterialTheme.colorScheme.error
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() },
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (booking.status == BookingStatus.ACCEPTED) LocalProTealContainer else MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = statusColor
                ) {
                    Text(
                        text = booking.status.displayName.uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onPrimary,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
                Text(
                    text = "Order #${booking.id}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = booking.providerName,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = booking.serviceName,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Schedule,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "${booking.preferredDate} • ${booking.preferredTime}",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                Text(
                    text = "₹${booking.quotedPrice?.toInt() ?: 0}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}
