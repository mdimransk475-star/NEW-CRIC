package com.example.ui.profile

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.HelpOutline
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.SportsCricket
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.AppNotification
import com.example.data.PlayerProfile
import com.example.data.SupportReport
import com.example.data.UserProfile
import com.example.data.Wallet
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.HairlineDivider
import com.example.ui.components.LuxuryCard
import com.example.ui.components.LuxuryTopHeader
import com.example.ui.components.PlayerAvatarImage
import com.example.ui.components.SectionHeader
import com.example.ui.components.SingleSelectChipGroup
import com.example.ui.components.StatusPill
import com.example.ui.components.formatInr
import com.example.ui.components.formatTimestamp
import com.example.ui.components.luxuryTextFieldColors
import com.example.ui.theme.CricSquadMetrics

@Composable
fun ProfileHubScreen(
    userProfile: UserProfile?,
    myPlayer: PlayerProfile?,
    wallet: Wallet?,
    isAdmin: Boolean,
    unreadNotificationsCount: Int,
    ordersCount: Int,
    bookingsCount: Int,
    myReports: List<SupportReport>,
    darkMode: Boolean,
    isBusy: Boolean,
    onToggleDarkMode: (Boolean) -> Unit,
    onEditAccount: (
        fullName: String,
        phone: String,
        whatsapp: String,
        district: String,
        townVillage: String,
        onSuccess: () -> Unit
    ) -> Unit,
    onOpenPlayerProfile: () -> Unit,
    onPreviewMyPlayerProfile: () -> Unit,
    onOpenBookingsTab: () -> Unit,
    onOpenOrders: () -> Unit,
    onOpenWallet: () -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenAdminPanel: () -> Unit,
    onSubmitSupportTicket: (targetType: String, subject: String, details: String, onSuccess: () -> Unit) -> Unit,
    onSignOut: () -> Unit
) {
    var showEditAccountDialog by remember { mutableStateOf(false) }
    var showSupportDialog by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        LuxuryTopHeader(
            title = "Profile",
            subtitle = userProfile?.email?.ifBlank { null }
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Profile Identity Card
            item {
                LuxuryCard {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            PlayerAvatarImage(
                                photoUrl = myPlayer?.resolvedPhotoUrl,
                                photoBase64 = myPlayer?.photoBase64 ?: userProfile?.photoBase64,
                                contentDescription = "User avatar",
                                fallbackText = userProfile?.fullName?.ifBlank { "CS" } ?: "CS",
                                shape = CircleShape,
                                modifier = Modifier.size(60.dp)
                            )
                            Spacer(Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = userProfile?.fullName?.ifBlank { "CricSquad Member" } ?: "Loading...",
                                    style = MaterialTheme.typography.titleLarge,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = userProfile?.email.orEmpty(),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(Modifier.height(6.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    val roleLabel = when {
                                        isAdmin -> "Admin"
                                        userProfile?.role == "player" -> "Player"
                                        else -> "Member"
                                    }
                                    StatusPill(
                                        label = roleLabel,
                                        color = if (isAdmin) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary
                                    )
                                    if (myPlayer != null) {
                                        StatusPill(
                                            label = "Listing: ${myPlayer.approvalStatus.replaceFirstChar { it.uppercase() }}"
                                        )
                                    }
                                }
                            }
                            IconButton(
                                onClick = { showEditAccountDialog = true },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("profile_edit_account_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Edit,
                                    contentDescription = "Edit account",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }

                        if (userProfile != null) {
                            HairlineDivider()
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${userProfile.townVillage}, ${userProfile.district}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "Phone ${userProfile.phone}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        text = "INVITE CODE",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = userProfile.referralCode,
                                        style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Admin Command Center (Admin-only)
            if (isAdmin) {
                item {
                    LuxuryCard(
                        containerColor = MaterialTheme.colorScheme.surfaceContainer,
                        modifier = Modifier
                            .clickable(onClick = onOpenAdminPanel)
                            .testTag("profile_admin_panel_button")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(RoundedCornerShape(CricSquadMetrics.RadiusControl))
                                    .background(MaterialTheme.colorScheme.primaryContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.AdminPanelSettings,
                                    contentDescription = "Admin Panel",
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Admin Console",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = "Player verification, payouts, store inventory & orders",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }

            // Grouped Account & Activity Rows (Apple/Instagram Settings precision)
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "CRICKET & ACTIVITY",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 4.dp)
                    )
                    LuxuryCard {
                        ProfileHubRow(
                            icon = Icons.Outlined.SportsCricket,
                            title = if (myPlayer == null) "Register as Cricket Player" else "Edit Player Profile & Media",
                            subtitle = if (myPlayer == null) {
                                "Create your verified player profile & receive match requests"
                            } else {
                                "${myPlayer.playingRole} • ${myPlayer.validGalleryPhotos.size} photos • ${myPlayer.validMatchVideos.size} videos"
                            },
                            onClick = onOpenPlayerProfile,
                            tag = "profile_player_listing_row"
                        )
                        if (myPlayer != null) {
                            HairlineDivider(modifier = Modifier.padding(start = 60.dp))
                            ProfileHubRow(
                                icon = Icons.Outlined.Visibility,
                                title = "Preview Public Player Profile",
                                subtitle = "View your gallery, match reels & booking details",
                                onClick = onPreviewMyPlayerProfile,
                                tag = "profile_preview_player_row"
                            )
                        }
                        HairlineDivider(modifier = Modifier.padding(start = 60.dp))
                        ProfileHubRow(
                            icon = Icons.Outlined.CalendarMonth,
                            title = "Match Bookings",
                            subtitle = "$bookingsCount total match request${if (bookingsCount == 1) "" else "s"}",
                            onClick = onOpenBookingsTab,
                            tag = "profile_bookings_row"
                        )
                        HairlineDivider(modifier = Modifier.padding(start = 60.dp))
                        ProfileHubRow(
                            icon = Icons.Outlined.ReceiptLong,
                            title = "Store Orders",
                            subtitle = "$ordersCount equipment order${if (ordersCount == 1) "" else "s"}",
                            onClick = onOpenOrders,
                            tag = "profile_orders_row"
                        )
                        HairlineDivider(modifier = Modifier.padding(start = 60.dp))
                        ProfileHubRow(
                            icon = Icons.Outlined.AccountBalanceWallet,
                            title = "Refer & Earn ₹100 • Wallet",
                            subtitle = "Withdraw via UPI or bank transfer",
                            trailingText = formatInr(wallet?.balance ?: 0),
                            onClick = onOpenWallet,
                            tag = "profile_wallet_row"
                        )
                        HairlineDivider(modifier = Modifier.padding(start = 60.dp))
                        ProfileHubRow(
                            icon = Icons.Outlined.Notifications,
                            title = "Notifications",
                            subtitle = if (unreadNotificationsCount > 0) "$unreadNotificationsCount unread" else "All caught up",
                            trailingText = if (unreadNotificationsCount > 0) unreadNotificationsCount.toString() else null,
                            onClick = onOpenNotifications,
                            tag = "profile_notifications_row"
                        )
                    }
                }
            }

            // Preferences & Support Group
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "PREFERENCES & SUPPORT",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 4.dp)
                    )
                    LuxuryCard {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(RoundedCornerShape(CricSquadMetrics.RadiusChip))
                                    .background(MaterialTheme.colorScheme.surfaceContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.DarkMode,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Dark Theme", style = MaterialTheme.typography.titleSmall)
                                Text(
                                    text = if (darkMode) "Charcoal stadium mode active" else "Light neutral mode active",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = darkMode,
                                onCheckedChange = onToggleDarkMode,
                                modifier = Modifier.testTag("profile_theme_switch")
                            )
                        }
                        HairlineDivider(modifier = Modifier.padding(start = 60.dp))
                        ProfileHubRow(
                            icon = Icons.Outlined.HelpOutline,
                            title = "Help & Support",
                            subtitle = "Submit a ticket or report an issue (${myReports.size})",
                            onClick = { showSupportDialog = true },
                            tag = "profile_support_row"
                        )
                    }
                }
            }

            if (myReports.isNotEmpty()) {
                item {
                    SectionHeader(title = "Recent Support Tickets")
                }
                items(myReports.take(3), key = { it.id }) { rep ->
                    LuxuryCard {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = rep.subject,
                                    style = MaterialTheme.typography.titleSmall,
                                    modifier = Modifier.weight(1f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(Modifier.width(8.dp))
                                StatusPill(label = rep.status)
                            }
                            if (!rep.adminResponse.isNullOrBlank()) {
                                Text(
                                    text = "Response: ${rep.adminResponse}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }

            // Sign Out
            item {
                OutlinedButton(
                    onClick = onSignOut,
                    shape = RoundedCornerShape(CricSquadMetrics.RadiusControl),
                    border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(CricSquadMetrics.ButtonHeight)
                        .testTag("profile_sign_out_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.Logout,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text("Sign Out", style = MaterialTheme.typography.labelLarge)
                }
            }

            item { Spacer(Modifier.height(12.dp)) }
        }
    }

    // Edit Account Dialog
    if (showEditAccountDialog && userProfile != null) {
        var name by remember { mutableStateOf(userProfile.fullName) }
        var phone by remember { mutableStateOf(userProfile.phone) }
        var whatsapp by remember { mutableStateOf(userProfile.whatsapp) }
        var district by remember { mutableStateOf(userProfile.district) }
        var town by remember { mutableStateOf(userProfile.townVillage) }
        var err by remember { mutableStateOf<String?>(null) }

        AlertDialog(
            onDismissRequest = { showEditAccountDialog = false },
            shape = RoundedCornerShape(CricSquadMetrics.RadiusSheet),
            title = { Text("Edit Account Details", style = MaterialTheme.typography.headlineSmall) },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (err != null) {
                        Text(err!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                    }
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it; err = null },
                        label = { Text("Full Name") },
                        singleLine = true,
                        shape = RoundedCornerShape(CricSquadMetrics.RadiusControl),
                        colors = luxuryTextFieldColors(),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = phone,
                        onValueChange = { phone = it.filter { ch -> ch.isDigit() }.take(12); err = null },
                        label = { Text("Phone Number") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        singleLine = true,
                        shape = RoundedCornerShape(CricSquadMetrics.RadiusControl),
                        colors = luxuryTextFieldColors(),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = whatsapp,
                        onValueChange = { whatsapp = it.filter { ch -> ch.isDigit() }.take(12); err = null },
                        label = { Text("WhatsApp Number") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        singleLine = true,
                        shape = RoundedCornerShape(CricSquadMetrics.RadiusControl),
                        colors = luxuryTextFieldColors(),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = district,
                        onValueChange = { district = it; err = null },
                        label = { Text("District") },
                        singleLine = true,
                        shape = RoundedCornerShape(CricSquadMetrics.RadiusControl),
                        colors = luxuryTextFieldColors(),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = town,
                        onValueChange = { town = it; err = null },
                        label = { Text("Town / Village") },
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
                        if (name.trim().length < 2 || phone.length < 10 || whatsapp.length < 10) {
                            err = "Enter valid name and 10-digit phone & WhatsApp numbers."
                        } else {
                            onEditAccount(name, phone, whatsapp, district, town) {
                                showEditAccountDialog = false
                            }
                        }
                    },
                    enabled = !isBusy,
                    shape = RoundedCornerShape(CricSquadMetrics.RadiusControl)
                ) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showEditAccountDialog = false }) { Text("Cancel") }
            }
        )
    }

    // Help & Support Ticket Dialog
    if (showSupportDialog) {
        var targetType by remember { mutableStateOf("Support") }
        var subject by remember { mutableStateOf("") }
        var details by remember { mutableStateOf("") }
        var err by remember { mutableStateOf<String?>(null) }

        AlertDialog(
            onDismissRequest = { showSupportDialog = false },
            shape = RoundedCornerShape(CricSquadMetrics.RadiusSheet),
            title = { Text("Help & Support", style = MaterialTheme.typography.headlineSmall) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (err != null) {
                        Text(err!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                    }
                    SingleSelectChipGroup(listOf("Support", "Player", "User"), targetType) { targetType = it }
                    OutlinedTextField(
                        value = subject,
                        onValueChange = { subject = it; err = null },
                        label = { Text("Subject *") },
                        singleLine = true,
                        shape = RoundedCornerShape(CricSquadMetrics.RadiusControl),
                        colors = luxuryTextFieldColors(),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = details,
                        onValueChange = { details = it; err = null },
                        label = { Text("Details *") },
                        minLines = 3,
                        shape = RoundedCornerShape(CricSquadMetrics.RadiusControl),
                        colors = luxuryTextFieldColors(),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (subject.trim().length < 3 || details.trim().length < 5) {
                            err = "Please enter subject and details."
                        } else {
                            onSubmitSupportTicket(targetType, subject, details) { showSupportDialog = false }
                        }
                    },
                    enabled = !isBusy,
                    shape = RoundedCornerShape(CricSquadMetrics.RadiusControl)
                ) { Text("Submit") }
            },
            dismissButton = {
                TextButton(onClick = { showSupportDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun ProfileHubRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    trailingText: String? = null,
    onClick: () -> Unit,
    tag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp)
            .testTag(tag),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(RoundedCornerShape(CricSquadMetrics.RadiusChip))
                .background(MaterialTheme.colorScheme.surfaceContainer),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(18.dp)
            )
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (trailingText != null) {
            Spacer(Modifier.width(8.dp))
            Text(
                text = trailingText,
                style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                color = MaterialTheme.colorScheme.primary
            )
        }
        Spacer(Modifier.width(4.dp))
        Icon(
            imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(18.dp)
        )
    }
}

@Composable
fun NotificationsScreen(
    notifications: List<AppNotification>,
    onBack: () -> Unit,
    onMarkRead: (String) -> Unit
) {
    BackHandler(onBack = onBack)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        LuxuryTopHeader(
            title = "Notifications",
            subtitle = if (notifications.any { !it.read }) {
                "${notifications.count { !it.read }} unread"
            } else {
                "Activity & alerts"
            },
            onBack = onBack
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (notifications.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Outlined.Notifications,
                        title = "No Notifications Yet",
                        message = "Player approvals, match bookings, ₹100 referral credits, and order updates appear here."
                    )
                }
            } else {
                items(notifications, key = { it.id }) { notif ->
                    LuxuryCard(
                        containerColor = if (!notif.read) {
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.22f)
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerLow
                        },
                        borderColor = if (!notif.read) {
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
                        } else {
                            MaterialTheme.colorScheme.outlineVariant
                        },
                        modifier = Modifier.clickable { if (!notif.read) onMarkRead(notif.id) }
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    if (!notif.read) {
                                        Box(
                                            modifier = Modifier
                                                .size(6.dp)
                                                .clip(CircleShape)
                                                .background(MaterialTheme.colorScheme.primary)
                                        )
                                    }
                                    StatusPill(label = notif.category.replaceFirstChar { it.uppercase() })
                                }
                                Text(
                                    text = formatTimestamp(notif.createdAt),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                text = notif.title,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = if (!notif.read) FontWeight.SemiBold else FontWeight.Medium
                            )
                            Text(
                                text = notif.message,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}
