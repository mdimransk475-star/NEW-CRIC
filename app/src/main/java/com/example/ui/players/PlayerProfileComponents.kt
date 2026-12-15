package com.example.ui.players

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CurrencyRupee
import androidx.compose.material.icons.outlined.RadioButtonChecked
import androidx.compose.material.icons.outlined.SportsBaseball
import androidx.compose.material.icons.outlined.SportsCricket
import androidx.compose.material.icons.outlined.Stadium
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.PlayerProfile
import com.example.ui.components.HairlineDivider
import com.example.ui.components.LuxuryCard
import com.example.ui.components.StatusPill
import com.example.ui.components.formatInr

@Composable
fun ProfileStatColumn(
    value: String,
    label: String,
    testTag: String,
    onClick: (() -> Unit)? = null
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = 10.dp, vertical = 6.dp)
            .testTag(testTag)
    ) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge.copy(fontFeatureSettings = "tnum"),
            color = MaterialTheme.colorScheme.onBackground,
            fontWeight = FontWeight.SemiBold
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

private data class CricketHighlightBadge(
    val title: String,
    val value: String,
    val icon: ImageVector
)

@Composable
fun CricketHighlightsRow(player: PlayerProfile) {
    val shortFormats = remember(player.preferredFormats) {
        player.preferredFormats.take(2).joinToString(", ") { it.replace(" Ball", "") }
            .ifBlank { "All Formats" }
    }
    val shortBowling = remember(player.bowlingStyle) {
        player.bowlingStyle
            .replace("Right-arm ", "RA ")
            .replace("Left-arm ", "LA ")
            .replace("Medium", "Med")
    }
    val highlights = buildList {
        add(CricketHighlightBadge("Role", player.playingRole, Icons.Outlined.SportsCricket))
        add(CricketHighlightBadge("Bat", player.battingStyle.replace("-hand Bat", ""), Icons.Outlined.SportsCricket))
        add(CricketHighlightBadge("Bowl", shortBowling, Icons.Outlined.SportsBaseball))
        add(CricketHighlightBadge("Formats", shortFormats, Icons.Outlined.Stadium))
        add(CricketHighlightBadge("Exp", "${player.yearsExperience} yrs", Icons.Outlined.RadioButtonChecked))
        if (player.showBookingCharge && player.bookingCharge > 0) {
            add(CricketHighlightBadge("Fee", formatInr(player.bookingCharge), Icons.Outlined.CurrencyRupee))
        }
    }

    LazyRow(
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier.padding(bottom = 14.dp)
    ) {
        items(highlights) { badge ->
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.width(66.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(52.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surfaceContainerLow)
                        .border(0.5.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = badge.icon,
                        contentDescription = badge.title,
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(Modifier.height(5.dp))
                Text(
                    text = badge.title,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = badge.value,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@Composable
fun SeparatedPlayerAndCricketDetails(
    player: PlayerProfile,
    handle: String
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Section 1: Player Information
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
                        text = "Player Information",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    StatusPill(label = player.availabilityStatus)
                }
                HairlineDivider()
                ProfileInfoRow("Full Name", player.fullName)
                ProfileInfoRow("Username", handle)
                ProfileInfoRow("District", player.district)
                ProfileInfoRow("Town / Village", player.townVillage)
                ProfileInfoRow("Age", "${player.age} years")
                ProfileInfoRow(
                    label = "Verification",
                    value = if (player.approvalStatus == "approved") "Verified Player" else player.approvalStatus.replaceFirstChar { it.uppercase() }
                )
                ProfileInfoRow(
                    label = "Direct Contact",
                    value = when {
                        player.allowWhatsApp && player.allowPhoneCall -> "WhatsApp & Call Enabled"
                        player.allowWhatsApp -> "WhatsApp Enabled"
                        player.allowPhoneCall -> "Phone Call Enabled"
                        else -> "Private (In-App Booking Only)"
                    }
                )
            }
        }

        // Section 2: Cricket Details
        LuxuryCard {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Cricket Details",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                HairlineDivider()
                ProfileInfoRow("Playing Role", player.playingRole)
                ProfileInfoRow("Designation", player.designation)
                ProfileInfoRow("Batting Style", player.battingStyle)
                ProfileInfoRow("Bowling Style", player.bowlingStyle)
                ProfileInfoRow("Playing Experience", "${player.yearsExperience} years")
                ProfileInfoRow(
                    label = "Preferred Formats",
                    value = player.preferredFormats.joinToString(", ").ifBlank { "All Formats" }
                )
                ProfileInfoRow(
                    label = "Match Fee",
                    value = if (player.showBookingCharge && player.bookingCharge > 0) {
                        "${formatInr(player.bookingCharge)} / match"
                    } else {
                        "Negotiable on request"
                    }
                )
                if (player.availabilityNotes.isNotBlank()) {
                    ProfileInfoRow("Availability Notes", player.availabilityNotes)
                }
                if (player.achievements.isNotBlank()) {
                    ProfileInfoRow("Achievements", player.achievements)
                }
            }
        }
    }
}

@Composable
private fun ProfileInfoRow(
    label: String,
    value: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.width(124.dp)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurface,
            fontWeight = FontWeight.Medium,
            textAlign = TextAlign.End,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
fun ProfileContentTabButton(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val activeColor = if (selected) {
        MaterialTheme.colorScheme.onBackground
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }
    Column(
        modifier = modifier
            .clickable(onClick = onClick)
            .padding(top = 11.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = activeColor,
            modifier = Modifier.size(18.dp)
        )
        Spacer(Modifier.height(3.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = activeColor,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(Modifier.height(8.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.5.dp)
                .background(
                    if (selected) MaterialTheme.colorScheme.onBackground
                    else Color.Transparent
                )
        )
    }
}
