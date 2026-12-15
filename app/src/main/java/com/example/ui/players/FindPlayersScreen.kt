package com.example.ui.players

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.SportsCricket
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.VideoLibrary
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.CricSquadConstants
import com.example.data.PlayerProfile
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.HairlineDivider
import com.example.ui.components.LuxuryCard
import com.example.ui.components.LuxuryTopHeader
import com.example.ui.components.SingleSelectChipGroup
import com.example.ui.components.StatusPill
import com.example.ui.components.formatInr
import com.example.ui.components.luxuryTextFieldColors
import com.example.ui.theme.CricSquadMetrics

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FindPlayersScreen(
    approvedPlayers: List<PlayerProfile>,
    initialSearch: String,
    initialLocation: String,
    initialRole: String?,
    onSelectPlayer: (PlayerProfile) -> Unit,
    onOpenPlayerRegister: () -> Unit
) {
    var searchName by remember(initialSearch) { mutableStateOf(initialSearch) }
    var locationFilter by remember(initialLocation) { mutableStateOf(initialLocation) }
    var selectedRole by remember(initialRole) { mutableStateOf(initialRole) }
    var selectedDesignation by remember { mutableStateOf<String?>(null) }
    var selectedAvailability by remember { mutableStateOf<String?>(null) }
    var minExperience by remember { mutableFloatStateOf(0f) }
    var showFilters by remember { mutableStateOf(false) }

    val filteredPlayers = remember(
        approvedPlayers, searchName, locationFilter, selectedRole,
        selectedDesignation, selectedAvailability, minExperience
    ) {
        approvedPlayers.filter { p ->
            val matchName = searchName.isBlank() || p.fullName.contains(searchName.trim(), ignoreCase = true)
            val matchLoc = locationFilter.isBlank() ||
                p.district.contains(locationFilter.trim(), ignoreCase = true) ||
                p.townVillage.contains(locationFilter.trim(), ignoreCase = true)
            val matchRole = selectedRole == null || p.playingRole == selectedRole
            val matchDesig = selectedDesignation == null || p.designation == selectedDesignation
            val matchAvail = selectedAvailability == null || p.availabilityStatus == selectedAvailability
            val matchExp = p.yearsExperience >= minExperience.toInt()
            matchName && matchLoc && matchRole && matchDesig && matchAvail && matchExp
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        LuxuryTopHeader(
            title = "Find Players",
            subtitle = "${filteredPlayers.size} verified player${if (filteredPlayers.size == 1) "" else "s"}",
            actions = {
                OutlinedButton(
                    onClick = { showFilters = !showFilters },
                    shape = RoundedCornerShape(CricSquadMetrics.RadiusChip),
                    border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                    modifier = Modifier
                        .height(38.dp)
                        .padding(end = 8.dp)
                        .testTag("find_players_filter_toggle")
                ) {
                    Icon(Icons.Outlined.Tune, null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (showFilters) "Hide" else "Filters",
                        style = MaterialTheme.typography.labelMedium
                    )
                }
            }
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = searchName,
                    onValueChange = { searchName = it },
                    placeholder = { Text("Search name", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    leadingIcon = { Icon(Icons.Outlined.Search, null, modifier = Modifier.size(18.dp)) },
                    singleLine = true,
                    shape = RoundedCornerShape(CricSquadMetrics.RadiusControl),
                    colors = luxuryTextFieldColors(),
                    modifier = Modifier.weight(1f).testTag("find_players_search_input")
                )
                OutlinedTextField(
                    value = locationFilter,
                    onValueChange = { locationFilter = it },
                    placeholder = { Text("District / Town", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    leadingIcon = { Icon(Icons.Outlined.LocationOn, null, modifier = Modifier.size(18.dp)) },
                    singleLine = true,
                    shape = RoundedCornerShape(CricSquadMetrics.RadiusControl),
                    colors = luxuryTextFieldColors(),
                    modifier = Modifier.weight(1f).testTag("find_players_location_input")
                )
            }

            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    LuxuryRoleFilterChip(
                        label = "All Roles",
                        selected = selectedRole == null,
                        onClick = { selectedRole = null }
                    )
                }
                items(CricSquadConstants.PLAYING_ROLES) { role ->
                    LuxuryRoleFilterChip(
                        label = role,
                        selected = selectedRole == role,
                        onClick = { selectedRole = if (selectedRole == role) null else role }
                    )
                }
            }

            AnimatedVisibility(visible = showFilters) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    HairlineDivider()
                    Text("Designation", style = MaterialTheme.typography.labelLarge)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        LuxuryRoleFilterChip("Any", selectedDesignation == null) { selectedDesignation = null }
                        CricSquadConstants.DESIGNATIONS.forEach { d ->
                            LuxuryRoleFilterChip(d, selectedDesignation == d) {
                                selectedDesignation = if (selectedDesignation == d) null else d
                            }
                        }
                    }

                    Text("Availability", style = MaterialTheme.typography.labelLarge)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        LuxuryRoleFilterChip("Any", selectedAvailability == null) { selectedAvailability = null }
                        CricSquadConstants.AVAILABILITY_STATUSES.forEach { st ->
                            LuxuryRoleFilterChip(st, selectedAvailability == st) {
                                selectedAvailability = if (selectedAvailability == st) null else st
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Min Experience: ${minExperience.toInt()} years",
                            style = MaterialTheme.typography.labelLarge
                        )
                        TextButton(onClick = {
                            searchName = ""
                            locationFilter = ""
                            selectedRole = null
                            selectedDesignation = null
                            selectedAvailability = null
                            minExperience = 0f
                        }) { Text("Reset All") }
                    }
                    Slider(
                        value = minExperience,
                        onValueChange = { minExperience = it },
                        valueRange = 0f..20f,
                        steps = 19
                    )
                }
            }
        }

        HairlineDivider()

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (filteredPlayers.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Outlined.SportsCricket,
                        title = if (approvedPlayers.isEmpty()) "No Verified Players Yet" else "No Matching Players",
                        message = if (approvedPlayers.isEmpty()) {
                            "Once cricketers register and get verified by an Admin, they will appear here."
                        } else {
                            "Try widening your location, role, or experience filters."
                        },
                        actionLabel = if (approvedPlayers.isEmpty()) "Register as Player" else "Clear Filters",
                        onAction = {
                            if (approvedPlayers.isEmpty()) {
                                onOpenPlayerRegister()
                            } else {
                                searchName = ""
                                locationFilter = ""
                                selectedRole = null
                                selectedDesignation = null
                                selectedAvailability = null
                                minExperience = 0f
                            }
                        }
                    )
                }
            } else {
                items(filteredPlayers, key = { it.id }) { player ->
                    PlayerListingCard(
                        player = player,
                        onClick = { onSelectPlayer(player) }
                    )
                }
            }
        }
    }
}

@Composable
private fun LuxuryRoleFilterChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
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
            selected = selected,
            borderColor = MaterialTheme.colorScheme.outlineVariant,
            selectedBorderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.5f),
            borderWidth = 0.5.dp,
            selectedBorderWidth = 1.dp
        )
    )
}

@Composable
private fun PlayerListingCard(
    player: PlayerProfile,
    onClick: () -> Unit
) {
    val photoCount = remember(player.galleryPhotos) { player.validGalleryPhotos.size }
    val videoCount = remember(player.matchVideos) { player.validMatchVideos.size }

    LuxuryCard(
        modifier = Modifier
            .clickable(onClick = onClick)
            .testTag("player_card_${player.userId}")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                LuxuryStatusAvatar(
                    photoUrl = player.resolvedPhotoUrl,
                    photoBase64 = player.photoBase64,
                    playerName = player.fullName,
                    availabilityStatus = player.availabilityStatus,
                    size = 52.dp
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = player.fullName,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Icon(
                            imageVector = Icons.Filled.Verified,
                            contentDescription = "Verified Player",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                    Text(
                        text = "${player.playingRole} • ${player.designation}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Medium
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Outlined.LocationOn,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(13.dp)
                        )
                        Spacer(modifier = Modifier.width(3.dp))
                        Text(
                            text = "${player.townVillage}, ${player.district}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                StatusPill(label = player.availabilityStatus)
            }

            HairlineDivider()

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "${player.yearsExperience} yrs • ${player.battingStyle.replace("-hand Bat", "")}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (photoCount > 0) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Outlined.PhotoLibrary,
                                null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(13.dp)
                            )
                            Spacer(Modifier.width(3.dp))
                            Text(
                                text = "$photoCount",
                                style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    if (videoCount > 0) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Outlined.VideoLibrary,
                                null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(13.dp)
                            )
                            Spacer(Modifier.width(3.dp))
                            Text(
                                text = "$videoCount",
                                style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
                if (player.showBookingCharge && player.bookingCharge > 0) {
                    Text(
                        text = "${formatInr(player.bookingCharge)} / match",
                        style = MaterialTheme.typography.titleSmall.copy(fontFeatureSettings = "tnum"),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }
}

@Composable
internal fun BookPlayerDialog(
    player: PlayerProfile,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSubmit: (
        matchDate: String,
        matchTime: String,
        venueLocation: String,
        matchFormat: String,
        offeredFee: Int,
        matchNotes: String
    ) -> Unit
) {
    var matchDate by remember { mutableStateOf("") }
    var matchTime by remember { mutableStateOf("") }
    var venueLocation by remember { mutableStateOf("") }
    var matchFormat by remember { mutableStateOf(player.preferredFormats.firstOrNull() ?: "T20") }
    var offeredFee by remember { mutableStateOf(if (player.bookingCharge > 0) player.bookingCharge.toString() else "500") }
    var matchNotes by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = RoundedCornerShape(CricSquadMetrics.RadiusSheet),
        title = { Text("Book ${player.fullName}", style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (error != null) {
                    Text(error!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
                OutlinedTextField(
                    value = matchDate,
                    onValueChange = { matchDate = it; error = null },
                    label = { Text("Match Date (e.g. 24 Dec 2026) *") },
                    singleLine = true,
                    shape = RoundedCornerShape(CricSquadMetrics.RadiusControl),
                    colors = luxuryTextFieldColors(),
                    modifier = Modifier.fillMaxWidth().testTag("booking_date_input")
                )
                OutlinedTextField(
                    value = matchTime,
                    onValueChange = { matchTime = it; error = null },
                    label = { Text("Match Time (e.g. 07:30 AM) *") },
                    singleLine = true,
                    shape = RoundedCornerShape(CricSquadMetrics.RadiusControl),
                    colors = luxuryTextFieldColors(),
                    modifier = Modifier.fillMaxWidth().testTag("booking_time_input")
                )
                OutlinedTextField(
                    value = venueLocation,
                    onValueChange = { venueLocation = it; error = null },
                    label = { Text("Ground / Venue Location *") },
                    singleLine = true,
                    shape = RoundedCornerShape(CricSquadMetrics.RadiusControl),
                    colors = luxuryTextFieldColors(),
                    modifier = Modifier.fillMaxWidth().testTag("booking_venue_input")
                )
                Text("Match Format", style = MaterialTheme.typography.labelLarge)
                SingleSelectChipGroup(
                    options = CricSquadConstants.MATCH_FORMATS,
                    selected = matchFormat,
                    onSelect = { matchFormat = it }
                )
                OutlinedTextField(
                    value = offeredFee,
                    onValueChange = { offeredFee = it.filter { ch -> ch.isDigit() }.take(6) },
                    label = { Text("Offered Match Fee (₹)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    shape = RoundedCornerShape(CricSquadMetrics.RadiusControl),
                    colors = luxuryTextFieldColors(),
                    modifier = Modifier.fillMaxWidth().testTag("booking_fee_input")
                )
                OutlinedTextField(
                    value = matchNotes,
                    onValueChange = { matchNotes = it.take(500) },
                    label = { Text("Match Notes") },
                    minLines = 2,
                    shape = RoundedCornerShape(CricSquadMetrics.RadiusControl),
                    colors = luxuryTextFieldColors(),
                    modifier = Modifier.fillMaxWidth().testTag("booking_notes_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (matchDate.trim().length < 4 || matchTime.trim().length < 2 || venueLocation.trim().length < 2) {
                        error = "Please enter match date, time, and ground location."
                    } else {
                        onSubmit(
                            matchDate,
                            matchTime,
                            venueLocation,
                            matchFormat,
                            offeredFee.toIntOrNull() ?: 0,
                            matchNotes
                        )
                    }
                },
                enabled = !isBusy,
                shape = RoundedCornerShape(CricSquadMetrics.RadiusControl),
                modifier = Modifier.testTag("booking_confirm_button")
            ) {
                Text("Send Request")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
internal fun ReportPlayerDialog(
    player: PlayerProfile,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSubmit: (subject: String, details: String) -> Unit
) {
    var subject by remember { mutableStateOf("Issue with player listing: ${player.fullName}") }
    var details by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = RoundedCornerShape(CricSquadMetrics.RadiusSheet),
        title = { Text("Report Player Listing", style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = subject,
                    onValueChange = { subject = it },
                    label = { Text("Subject") },
                    singleLine = true,
                    shape = RoundedCornerShape(CricSquadMetrics.RadiusControl),
                    colors = luxuryTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = details,
                    onValueChange = { details = it },
                    label = { Text("Describe the concern") },
                    minLines = 3,
                    shape = RoundedCornerShape(CricSquadMetrics.RadiusControl),
                    colors = luxuryTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSubmit(subject, details) },
                enabled = !isBusy && details.trim().length >= 5,
                shape = RoundedCornerShape(CricSquadMetrics.RadiusControl)
            ) { Text("Submit Report") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
