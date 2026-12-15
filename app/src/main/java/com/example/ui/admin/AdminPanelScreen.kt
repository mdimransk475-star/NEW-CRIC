package com.example.ui.admin

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.Announcement
import com.example.data.Booking
import com.example.data.Order
import com.example.data.PlayerProfile
import com.example.data.Post
import com.example.data.Product
import com.example.data.Referral
import com.example.data.Story
import com.example.data.SupportReport
import com.example.data.UserProfile
import com.example.data.WithdrawalRequest
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.HairlineDivider
import com.example.ui.components.KpiMetricCard
import com.example.ui.components.LuxuryCard
import com.example.ui.components.LuxuryTopHeader
import com.example.ui.components.PlayerAvatarImage
import com.example.ui.components.SectionHeader
import com.example.ui.components.SingleSelectChipGroup
import com.example.ui.components.StatusPill
import com.example.ui.components.formatInr
import com.example.ui.components.luxuryTextFieldColors
import com.example.ui.theme.CricSquadMetrics
import com.example.ui.theme.StatusAvailable
import com.example.ui.theme.StatusBusy
import com.example.ui.theme.StatusInfo
import com.example.ui.theme.StatusUnavailable

@Composable
fun AdminPanelScreen(
    users: List<UserProfile>,
    players: List<PlayerProfile>,
    posts: List<Post>,
    stories: List<Story>,
    bookings: List<Booking>,
    referrals: List<Referral>,
    withdrawals: List<WithdrawalRequest>,
    products: List<Product>,
    orders: List<Order>,
    announcements: List<Announcement>,
    reports: List<SupportReport>,
    isBusy: Boolean,
    onBack: () -> Unit,
    onReviewPlayer: (PlayerProfile, Boolean, String) -> Unit,
    onDeletePlayer: (String) -> Unit,
    onDeletePost: (String) -> Unit,
    onDeleteStory: (String) -> Unit,
    onUpdateUser: (String, String, Boolean) -> Unit,
    onDeleteUserAccount: (String) -> Unit,
    onUpdateBookingStatus: (Booking, String) -> Unit,
    onProcessWithdrawal: (WithdrawalRequest, Boolean, String, String) -> Unit,
    onSaveProduct: (
        existingId: String?,
        name: String,
        category: String,
        description: String,
        specs: String,
        regularPrice: Int,
        discountedPrice: Int,
        stock: Int,
        photosBase64: List<String>,
        active: Boolean,
        onSuccess: () -> Unit
    ) -> Unit,
    onDeleteProduct: (String) -> Unit,
    onUpdateOrderStatus: (Order, String, String) -> Unit,
    onPublishAnnouncement: (String, String, String, () -> Unit) -> Unit,
    onDeleteAnnouncement: (String) -> Unit,
    onResolveReport: (SupportReport, String, String) -> Unit
) {
    BackHandler(onBack = onBack)

    val modules = listOf(
        "Overview", "Players", "Social", "Users", "Bookings",
        "Payouts", "Store", "Orders", "Notices", "Reports"
    )
    var selectedModule by remember { mutableStateOf("Overview") }
    var userSearch by remember { mutableStateOf("") }

    var rejectPlayerTarget by remember { mutableStateOf<PlayerProfile?>(null) }
    var deleteUserTarget by remember { mutableStateOf<UserProfile?>(null) }
    var withdrawalDialogTarget by remember { mutableStateOf<Pair<WithdrawalRequest, Boolean>?>(null) }

    val pendingPlayers = players.count { it.approvalStatus == "pending" }
    val approvedPlayers = players.count { it.approvalStatus == "approved" }
    val storeRevenue = orders.filter { it.status != "Cancelled" }.sumOf { it.totalAmount }
    val pendingWithdrawalsSum = withdrawals.filter { it.status == "Pending" }.sumOf { it.amount }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        LuxuryTopHeader(
            title = "Admin Console",
            subtitle = "Moderation, commerce & payouts",
            onBack = onBack
        )

        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(modules) { mod ->
                val isSelected = selectedModule == mod
                FilterChip(
                    selected = isSelected,
                    onClick = { selectedModule = mod },
                    label = {
                        Text(
                            text = mod,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium
                        )
                    },
                    shape = RoundedCornerShape(CricSquadMetrics.RadiusChip),
                    colors = FilterChipDefaults.filterChipColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                        labelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                        selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                    ),
                    border = FilterChipDefaults.filterChipBorder(
                        enabled = true,
                        selected = isSelected,
                        borderColor = MaterialTheme.colorScheme.outlineVariant,
                        selectedBorderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.5f),
                        borderWidth = 0.5.dp,
                        selectedBorderWidth = 1.dp
                    ),
                    modifier = Modifier.testTag("admin_tab_${mod.lowercase()}")
                )
            }
        }
        HairlineDivider()

        when (selectedModule) {
            "Overview" -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        SectionHeader(
                            title = "Executive Overview",
                            subtitle = "Live platform metrics"
                        )
                        Spacer(Modifier.height(10.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                KpiMetricCard("Total Users", users.size.toString(), MaterialTheme.colorScheme.primary, Modifier.weight(1f))
                                KpiMetricCard("Pending Players", pendingPlayers.toString(), StatusBusy, Modifier.weight(1f))
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                KpiMetricCard("Approved Players", approvedPlayers.toString(), StatusAvailable, Modifier.weight(1f))
                                KpiMetricCard("Total Bookings", bookings.size.toString(), StatusInfo, Modifier.weight(1f))
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                KpiMetricCard("Store Revenue", formatInr(storeRevenue), MaterialTheme.colorScheme.secondary, Modifier.weight(1f))
                                KpiMetricCard("Pending Payouts", formatInr(pendingWithdrawalsSum), StatusUnavailable, Modifier.weight(1f))
                            }
                        }
                    }
                    item {
                        Spacer(Modifier.height(4.dp))
                        SectionHeader(
                            title = "Pending Player Approvals",
                            subtitle = "$pendingPlayers awaiting review"
                        )
                    }
                    val pendingList = players.filter { it.approvalStatus == "pending" }
                    if (pendingList.isEmpty()) {
                        item {
                            EmptyStateCard(
                                icon = Icons.Outlined.VerifiedUser,
                                title = "All Player Reviews Complete",
                                message = "No pending player profiles waiting for verification."
                            )
                        }
                    } else {
                        items(pendingList, key = { it.id }) { player ->
                            AdminPlayerCard(
                                player = player,
                                isBusy = isBusy,
                                onApprove = { onReviewPlayer(player, true, "") },
                                onReject = { rejectPlayerTarget = player },
                                onDelete = { onDeletePlayer(player.userId) }
                            )
                        }
                    }
                }
            }

            "Players" -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (players.isEmpty()) {
                        item {
                            EmptyStateCard(
                                icon = Icons.Outlined.VerifiedUser,
                                title = "No Player Profiles Registered",
                                message = "Player submissions will appear here for approval."
                            )
                        }
                    } else {
                        items(players, key = { it.id }) { player ->
                            AdminPlayerCard(
                                player = player,
                                isBusy = isBusy,
                                onApprove = { onReviewPlayer(player, true, "") },
                                onReject = { rejectPlayerTarget = player },
                                onDelete = { onDeletePlayer(player.userId) }
                            )
                        }
                    }
                }
            }

            "Social" -> AdminSocialModerationModule(
                posts = posts,
                stories = stories,
                isBusy = isBusy,
                onDeletePost = onDeletePost,
                onDeleteStory = onDeleteStory
            )

            "Users" -> {
                val filteredUsers = remember(users, userSearch) {
                    if (userSearch.isBlank()) users
                    else users.filter {
                        it.fullName.contains(userSearch, ignoreCase = true) ||
                            it.email.contains(userSearch, ignoreCase = true) ||
                            it.phone.contains(userSearch, ignoreCase = true)
                    }
                }
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item {
                        OutlinedTextField(
                            value = userSearch,
                            onValueChange = { userSearch = it },
                            placeholder = { Text("Search users by name, email, phone...") },
                            leadingIcon = { Icon(Icons.Outlined.Search, null, Modifier.size(18.dp)) },
                            singleLine = true,
                            shape = RoundedCornerShape(CricSquadMetrics.RadiusControl),
                            colors = luxuryTextFieldColors(),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    items(filteredUsers, key = { it.id }) { user ->
                        LuxuryCard {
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
                                            text = user.fullName,
                                            style = MaterialTheme.typography.titleSmall,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "${user.email} • ${user.phone}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Spacer(Modifier.width(8.dp))
                                    StatusPill(
                                        label = if (user.suspended) "Suspended" else user.role.replaceFirstChar { it.uppercase() }
                                    )
                                }
                                SingleSelectChipGroup(
                                    options = listOf("customer", "player", "admin"),
                                    selected = user.role,
                                    onSelect = { newRole -> onUpdateUser(user.uid, newRole, user.suspended) }
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    OutlinedButton(
                                        onClick = { onUpdateUser(user.uid, user.role, !user.suspended) },
                                        enabled = !isBusy,
                                        shape = RoundedCornerShape(CricSquadMetrics.RadiusControl),
                                        border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outline),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(CricSquadMetrics.CompactButtonHeight)
                                    ) {
                                        Text(if (user.suspended) "Activate" else "Suspend")
                                    }
                                    OutlinedButton(
                                        onClick = { deleteUserTarget = user },
                                        enabled = !isBusy && user.role != "admin",
                                        shape = RoundedCornerShape(CricSquadMetrics.RadiusControl),
                                        border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.6f)),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(CricSquadMetrics.CompactButtonHeight)
                                            .testTag("admin_delete_user_${user.uid}")
                                    ) {
                                        Text(
                                            text = "Delete Account",
                                            color = MaterialTheme.colorScheme.error
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            "Bookings" -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (bookings.isEmpty()) {
                        item {
                            EmptyStateCard(
                                icon = Icons.Outlined.VerifiedUser,
                                title = "No Platform Bookings",
                                message = "All team-to-player match requests will appear here for oversight."
                            )
                        }
                    } else {
                        items(bookings, key = { it.id }) { b ->
                            LuxuryCard {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "${b.requesterName} → ${b.playerName}",
                                            style = MaterialTheme.typography.titleSmall,
                                            modifier = Modifier.weight(1f),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Spacer(Modifier.width(8.dp))
                                        StatusPill(label = b.status)
                                    }
                                    Text(
                                        text = "${b.matchDate} ${b.matchTime} • ${b.venueLocation} (${b.matchFormat})",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = "Offered: ${formatInr(b.offeredFee)}",
                                        style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    SingleSelectChipGroup(
                                        options = listOf("Pending", "Accepted", "Rejected", "Completed", "Cancelled"),
                                        selected = b.status,
                                        onSelect = { st -> if (st != b.status) onUpdateBookingStatus(b, st) }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            "Payouts" -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        SectionHeader(
                            title = "Withdrawal Requests",
                            subtitle = "${withdrawals.size} total requests"
                        )
                    }
                    if (withdrawals.isEmpty()) {
                        item {
                            EmptyStateCard(
                                icon = Icons.Outlined.VerifiedUser,
                                title = "No Withdrawal Requests",
                                message = "User UPI and Bank payout requests will appear here."
                            )
                        }
                    } else {
                        items(withdrawals, key = { it.id }) { w ->
                            LuxuryCard {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "${w.userName} • ${formatInr(w.amount)}",
                                            style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                                            modifier = Modifier.weight(1f)
                                        )
                                        StatusPill(label = w.status)
                                    }
                                    Text(
                                        text = if (w.method == "UPI") {
                                            "UPI: ${w.upiId.orEmpty()}"
                                        } else {
                                            "Bank: ${w.bankAccountName} • ${w.bankAccountNumber} • ${w.bankIfsc}"
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    if (w.status == "Pending") {
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            OutlinedButton(
                                                onClick = { withdrawalDialogTarget = w to false },
                                                enabled = !isBusy,
                                                shape = RoundedCornerShape(CricSquadMetrics.RadiusControl),
                                                border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outline),
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .height(CricSquadMetrics.CompactButtonHeight)
                                            ) { Text("Reject & Refund") }
                                            Button(
                                                onClick = { withdrawalDialogTarget = w to true },
                                                enabled = !isBusy,
                                                shape = RoundedCornerShape(CricSquadMetrics.RadiusControl),
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .height(CricSquadMetrics.CompactButtonHeight)
                                            ) { Text("Approve Payout") }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    item {
                        Spacer(Modifier.height(4.dp))
                        SectionHeader(
                            title = "Referral Audit Chain",
                            subtitle = "${referrals.size} recorded referrals"
                        )
                    }
                    items(referrals, key = { it.id }) { r ->
                        LuxuryCard {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${r.referredUserName} (${r.referralCode})",
                                        style = MaterialTheme.typography.titleSmall
                                    )
                                    Text(
                                        text = "Reward Credited: ${if (r.rewardCredited) "Yes (+₹100)" else "No"}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                StatusPill(label = r.status)
                            }
                        }
                    }
                }
            }

            "Store" -> AdminStoreInventoryModule(products, isBusy, onSaveProduct, onDeleteProduct)
            "Orders" -> AdminOrdersDeliveryModule(orders, isBusy, onUpdateOrderStatus)
            "Notices" -> AdminAnnouncementsModule(announcements, isBusy, onPublishAnnouncement, onDeleteAnnouncement)
            "Reports" -> AdminReportsModule(reports, isBusy, onResolveReport)
        }
    }

    // Reject Player Reason Dialog
    rejectPlayerTarget?.let { target ->
        var reason by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { rejectPlayerTarget = null },
            shape = RoundedCornerShape(CricSquadMetrics.RadiusSheet),
            title = { Text("Reject ${target.fullName}?", style = MaterialTheme.typography.headlineSmall) },
            text = {
                OutlinedTextField(
                    value = reason,
                    onValueChange = { reason = it },
                    label = { Text("Rejection reason for player") },
                    minLines = 2,
                    shape = RoundedCornerShape(CricSquadMetrics.RadiusControl),
                    colors = luxuryTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onReviewPlayer(target, false, reason)
                        rejectPlayerTarget = null
                    },
                    enabled = !isBusy,
                    shape = RoundedCornerShape(CricSquadMetrics.RadiusControl)
                ) { Text("Confirm Reject") }
            },
            dismissButton = {
                TextButton(onClick = { rejectPlayerTarget = null }) { Text("Cancel") }
            }
        )
    }

    // Approve / Reject Withdrawal Dialog
    withdrawalDialogTarget?.let { (req, approve) ->
        var payoutRef by remember { mutableStateOf("") }
        var note by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { withdrawalDialogTarget = null },
            shape = RoundedCornerShape(CricSquadMetrics.RadiusSheet),
            title = {
                Text(
                    text = if (approve) "Approve ${formatInr(req.amount)} Payout" else "Reject & Refund ${formatInr(req.amount)}",
                    style = MaterialTheme.typography.headlineSmall
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (approve) {
                        OutlinedTextField(
                            value = payoutRef,
                            onValueChange = { payoutRef = it },
                            label = { Text("Payout UTR / Reference ID *") },
                            singleLine = true,
                            shape = RoundedCornerShape(CricSquadMetrics.RadiusControl),
                            colors = luxuryTextFieldColors(),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    OutlinedTextField(
                        value = note,
                        onValueChange = { note = it },
                        label = { Text("Admin Note") },
                        singleLine = true,
                        shape = RoundedCornerShape(CricSquadMetrics.RadiusControl),
                        colors = luxuryTextFieldColors(),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onProcessWithdrawal(req, approve, payoutRef, note)
                        withdrawalDialogTarget = null
                    },
                    enabled = !isBusy && (!approve || payoutRef.trim().length >= 3),
                    shape = RoundedCornerShape(CricSquadMetrics.RadiusControl)
                ) { Text(if (approve) "Approve & Log" else "Reject & Refund") }
            },
            dismissButton = {
                TextButton(onClick = { withdrawalDialogTarget = null }) { Text("Cancel") }
            }
        )
    }

    deleteUserTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { deleteUserTarget = null },
            shape = RoundedCornerShape(CricSquadMetrics.RadiusSheet),
            title = { Text("Delete Fake Account?", style = MaterialTheme.typography.headlineSmall) },
            text = {
                Text(
                    text = "Remove ${target.fullName} (${target.email}) and their player/profile listings from CricSquad? This cannot be undone.",
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteUserAccount(target.uid)
                        deleteUserTarget = null
                    },
                    enabled = !isBusy,
                    shape = RoundedCornerShape(CricSquadMetrics.RadiusControl)
                ) { Text("Delete Account") }
            },
            dismissButton = {
                TextButton(onClick = { deleteUserTarget = null }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun AdminPlayerCard(
    player: PlayerProfile,
    isBusy: Boolean,
    onApprove: () -> Unit,
    onReject: () -> Unit,
    onDelete: () -> Unit
) {
    LuxuryCard {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                PlayerAvatarImage(
                    photoUrl = player.resolvedPhotoUrl,
                    photoBase64 = player.photoBase64,
                    contentDescription = player.fullName,
                    fallbackText = player.fullName,
                    shape = CircleShape,
                    modifier = Modifier.size(48.dp)
                )
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(player.fullName, style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = "${player.playingRole} • ${player.designation} • ${player.yearsExperience}y exp",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "${player.townVillage}, ${player.district} • ${player.validGalleryPhotos.size} photos • ${player.validMatchVideos.size} videos",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(Modifier.width(8.dp))
                StatusPill(label = player.approvalStatus.replaceFirstChar { it.uppercase() })
            }

            if (player.achievements.isNotBlank()) {
                Text(
                    text = player.achievements,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            HairlineDivider()

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (player.approvalStatus != "approved") {
                    Button(
                        onClick = onApprove,
                        enabled = !isBusy,
                        shape = RoundedCornerShape(CricSquadMetrics.RadiusControl),
                        modifier = Modifier
                            .weight(1f)
                            .height(CricSquadMetrics.CompactButtonHeight)
                            .testTag("admin_approve_player_${player.userId}")
                    ) {
                        Icon(Icons.Outlined.Check, null, Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Approve (+₹100 Ref)", style = MaterialTheme.typography.labelLarge)
                    }
                }
                if (player.approvalStatus != "rejected") {
                    OutlinedButton(
                        onClick = onReject,
                        enabled = !isBusy,
                        shape = RoundedCornerShape(CricSquadMetrics.RadiusControl),
                        border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier
                            .weight(1f)
                            .height(CricSquadMetrics.CompactButtonHeight)
                    ) {
                        Icon(Icons.Outlined.Close, null, Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Reject", style = MaterialTheme.typography.labelLarge)
                    }
                }
                IconButton(
                    onClick = onDelete,
                    enabled = !isBusy,
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Delete,
                        contentDescription = "Delete listing",
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}
