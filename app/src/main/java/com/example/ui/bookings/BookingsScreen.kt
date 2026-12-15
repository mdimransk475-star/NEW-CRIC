package com.example.ui.bookings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DoneAll
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.Booking
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.HairlineDivider
import com.example.ui.components.LuxuryCard
import com.example.ui.components.LuxuryTopHeader
import com.example.ui.components.StatusPill
import com.example.ui.components.formatInr
import com.example.ui.theme.CricSquadMetrics

@Composable
fun BookingsScreen(
    currentUserId: String,
    allMyBookings: List<Booking>,
    isBusy: Boolean,
    onUpdateBookingStatus: (Booking, String) -> Unit,
    onFindPlayers: () -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    val outgoing = remember(allMyBookings, currentUserId) {
        allMyBookings.filter { it.requesterId == currentUserId }
    }
    val incoming = remember(allMyBookings, currentUserId) {
        allMyBookings.filter { it.playerId == currentUserId }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        LuxuryTopHeader(
            title = "Match Bookings",
            subtitle = "Manage outgoing requests & player invites"
        )

        TabRow(
            selectedTabIndex = selectedTab,
            containerColor = MaterialTheme.colorScheme.background,
            contentColor = MaterialTheme.colorScheme.onBackground,
            indicator = { tabPositions ->
                if (selectedTab < tabPositions.size) {
                    TabRowDefaults.SecondaryIndicator(
                        modifier = Modifier.tabIndicatorOffset(tabPositions[selectedTab]),
                        height = 1.5.dp,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }
            },
            divider = { HairlineDivider() }
        ) {
            Tab(
                selected = selectedTab == 0,
                onClick = { selectedTab = 0 },
                selectedContentColor = MaterialTheme.colorScheme.onBackground,
                unselectedContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                text = {
                    Text(
                        "My Bookings (${outgoing.size})",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = if (selectedTab == 0) FontWeight.SemiBold else FontWeight.Normal
                    )
                },
                modifier = Modifier.testTag("bookings_tab_outgoing")
            )
            Tab(
                selected = selectedTab == 1,
                onClick = { selectedTab = 1 },
                selectedContentColor = MaterialTheme.colorScheme.onBackground,
                unselectedContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                text = {
                    Text(
                        "Player Requests (${incoming.size})",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = if (selectedTab == 1) FontWeight.SemiBold else FontWeight.Normal
                    )
                },
                modifier = Modifier.testTag("bookings_tab_incoming")
            )
        }

        val visibleList = if (selectedTab == 0) outgoing else incoming
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (visibleList.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Outlined.CalendarMonth,
                        title = if (selectedTab == 0) "No Outgoing Bookings Yet" else "No Incoming Requests Yet",
                        message = if (selectedTab == 0) {
                            "Scout verified players and send a match request for your next fixture."
                        } else {
                            "Once your player profile is approved, team captains can book you here."
                        },
                        actionLabel = if (selectedTab == 0) "Find Players" else null,
                        onAction = if (selectedTab == 0) onFindPlayers else null
                    )
                }
            } else {
                items(visibleList, key = { it.id }) { booking ->
                    BookingCard(
                        booking = booking,
                        isIncoming = selectedTab == 1,
                        isBusy = isBusy,
                        onUpdateStatus = { newStatus -> onUpdateBookingStatus(booking, newStatus) }
                    )
                }
            }
        }
    }
}

@Composable
private fun BookingCard(
    booking: Booking,
    isIncoming: Boolean,
    isBusy: Boolean,
    onUpdateStatus: (String) -> Unit
) {
    LuxuryCard(
        modifier = Modifier.testTag("booking_card_${booking.id}")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isIncoming) "From: ${booking.requesterName}" else booking.playerName,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "${booking.matchFormat} • ${booking.playerRole}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                StatusPill(label = booking.status)
            }

            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.CalendarMonth, null, Modifier.size(14.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.width(5.dp))
                    Text(booking.matchDate, style = MaterialTheme.typography.bodySmall)
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.Schedule, null, Modifier.size(14.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.width(5.dp))
                    Text(booking.matchTime, style = MaterialTheme.typography.bodySmall)
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Outlined.LocationOn, null, Modifier.size(14.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.width(5.dp))
                Text(
                    text = booking.venueLocation,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            HairlineDivider()

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Offered Fee: ${formatInr(booking.offeredFee)}",
                    style = MaterialTheme.typography.titleSmall.copy(fontFeatureSettings = "tnum"),
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (isIncoming && booking.requesterPhone.isNotBlank()) {
                    Text(
                        text = booking.requesterPhone,
                        style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (booking.matchNotes.isNotBlank()) {
                Text(
                    text = "Notes: ${booking.matchNotes}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (!isIncoming && booking.status == "Pending") {
                OutlinedButton(
                    onClick = { onUpdateStatus("Cancelled") },
                    enabled = !isBusy,
                    shape = RoundedCornerShape(CricSquadMetrics.RadiusChip),
                    border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(40.dp)
                        .testTag("booking_cancel_${booking.id}")
                ) {
                    Icon(Icons.Outlined.Close, null, Modifier.size(15.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Cancel Request", style = MaterialTheme.typography.labelMedium)
                }
            }

            if (isIncoming && booking.status == "Pending") {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = { onUpdateStatus("Rejected") },
                        enabled = !isBusy,
                        shape = RoundedCornerShape(CricSquadMetrics.RadiusChip),
                        border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier
                            .weight(1f)
                            .height(40.dp)
                            .testTag("booking_reject_${booking.id}")
                    ) {
                        Icon(Icons.Outlined.Close, null, Modifier.size(15.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Decline", style = MaterialTheme.typography.labelMedium)
                    }
                    Button(
                        onClick = { onUpdateStatus("Accepted") },
                        enabled = !isBusy,
                        shape = RoundedCornerShape(CricSquadMetrics.RadiusChip),
                        modifier = Modifier
                            .weight(1f)
                            .height(40.dp)
                            .testTag("booking_accept_${booking.id}")
                    ) {
                        Icon(Icons.Outlined.Check, null, Modifier.size(15.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Accept", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }

            if (isIncoming && booking.status == "Accepted") {
                Button(
                    onClick = { onUpdateStatus("Completed") },
                    enabled = !isBusy,
                    shape = RoundedCornerShape(CricSquadMetrics.RadiusChip),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(42.dp)
                        .testTag("booking_complete_${booking.id}")
                ) {
                    Icon(Icons.Outlined.DoneAll, null, Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Mark Completed", style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}
