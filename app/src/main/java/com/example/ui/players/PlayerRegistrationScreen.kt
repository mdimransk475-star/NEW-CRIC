package com.example.ui.players

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.PlayCircleOutline
import androidx.compose.material.icons.outlined.VideoLibrary
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import coil.compose.SubcomposeAsyncImage
import coil.request.ImageRequest
import com.example.data.CricSquadConstants
import com.example.data.ImageCompressionUtil
import com.example.data.MatchVideo
import com.example.data.MediaUrlValidator
import com.example.data.PlayerProfile
import com.example.data.UserProfile
import com.example.ui.components.HairlineDivider
import com.example.ui.components.LuxuryCard
import com.example.ui.components.LuxuryTopHeader
import com.example.ui.components.MultiSelectChipGroup
import com.example.ui.components.SingleSelectChipGroup
import com.example.ui.components.StatusPill
import com.example.ui.components.luxuryTextFieldColors
import com.example.ui.theme.CricSquadMetrics
import com.example.ui.theme.StatusAvailable
import com.example.ui.theme.StatusUnavailable
import kotlinx.coroutines.launch

@Composable
fun PlayerRegistrationScreen(
    userProfile: UserProfile,
    existingPlayer: PlayerProfile?,
    isBusy: Boolean,
    onBack: () -> Unit,
    onPreviewProfile: (() -> Unit)? = null,
    onSave: (
        fullName: String,
        photoUrl: String,
        photoBase64: String?,
        galleryPhotos: List<String>,
        matchVideos: List<MatchVideo>,
        age: Int,
        district: String,
        townVillage: String,
        phoneInput: String,
        whatsappInput: String,
        allowPhoneCall: Boolean,
        allowWhatsApp: Boolean,
        playingRole: String,
        designation: String,
        battingStyle: String,
        bowlingStyle: String,
        yearsExperience: Int,
        achievements: String,
        availabilityNotes: String,
        preferredFormats: List<String>,
        bookingCharge: Int,
        showBookingCharge: Boolean,
        availabilityStatus: String
    ) -> Unit
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var fullName by remember(existingPlayer) { mutableStateOf(existingPlayer?.fullName ?: userProfile.fullName) }
    var photoUrl by remember(existingPlayer) { mutableStateOf(existingPlayer?.photoUrl ?: "") }
    var photoBase64 by remember(existingPlayer) { mutableStateOf(existingPlayer?.photoBase64) }
    var isCompressing by remember { mutableStateOf(false) }

    val defaultPhone = remember(existingPlayer, userProfile) {
        val raw = existingPlayer?.publicPhone?.ifBlank { userProfile.phone } ?: userProfile.phone
        MediaUrlValidator.normalizePhoneWithIndiaDefault(raw).ifBlank { "+91" }
    }
    val defaultWhatsApp = remember(existingPlayer, userProfile) {
        val raw = existingPlayer?.publicWhatsApp?.ifBlank { userProfile.whatsapp } ?: userProfile.whatsapp
        MediaUrlValidator.normalizePhoneWithIndiaDefault(raw).ifBlank { "+91" }
    }

    var phoneInput by remember(existingPlayer) { mutableStateOf(defaultPhone) }
    var whatsappInput by remember(existingPlayer) { mutableStateOf(defaultWhatsApp) }
    var showContactPublicly by remember(existingPlayer) {
        mutableStateOf(
            existingPlayer?.let { it.allowPhoneCall || it.allowWhatsApp } ?: true
        )
    }

    var ageText by remember(existingPlayer) { mutableStateOf((existingPlayer?.age ?: 22).toString()) }
    var district by remember(existingPlayer) { mutableStateOf(existingPlayer?.district ?: userProfile.district) }
    var townVillage by remember(existingPlayer) { mutableStateOf(existingPlayer?.townVillage ?: userProfile.townVillage) }

    var playingRole by remember(existingPlayer) { mutableStateOf(existingPlayer?.playingRole ?: "All-Rounder") }
    var designation by remember(existingPlayer) { mutableStateOf(existingPlayer?.designation ?: "Senior Player") }
    var battingStyle by remember(existingPlayer) { mutableStateOf(existingPlayer?.battingStyle ?: "Right-hand Bat") }
    var bowlingStyle by remember(existingPlayer) { mutableStateOf(existingPlayer?.bowlingStyle ?: "Right-arm Medium") }
    var experienceText by remember(existingPlayer) { mutableStateOf((existingPlayer?.yearsExperience ?: 2).toString()) }
    var achievements by remember(existingPlayer) { mutableStateOf(existingPlayer?.achievements ?: "") }
    var availabilityNotes by remember(existingPlayer) { mutableStateOf(existingPlayer?.availabilityNotes ?: "") }
    var preferredFormats by remember(existingPlayer) {
        mutableStateOf((existingPlayer?.preferredFormats ?: listOf("Tennis Ball", "T20")).toSet())
    }
    var bookingChargeText by remember(existingPlayer) {
        mutableStateOf(if ((existingPlayer?.bookingCharge ?: 0) > 0) existingPlayer!!.bookingCharge.toString() else "")
    }
    var showBookingCharge by remember(existingPlayer) { mutableStateOf(existingPlayer?.showBookingCharge ?: false) }
    var availabilityStatus by remember(existingPlayer) { mutableStateOf(existingPlayer?.availabilityStatus ?: "Available") }

    val galleryUrls = remember(existingPlayer) {
        mutableStateListOf<String>().apply {
            val saved = existingPlayer?.galleryPhotos.orEmpty()
            if (saved.isNotEmpty()) addAll(saved) else add("")
        }
    }

    val matchVideoEntries = remember(existingPlayer) {
        mutableStateListOf<MatchVideo>().apply {
            val saved = existingPlayer?.matchVideos.orEmpty()
            if (saved.isNotEmpty()) addAll(saved) else add(MatchVideo())
        }
    }

    var localError by remember { mutableStateOf<String?>(null) }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                isCompressing = true
                val encoded = ImageCompressionUtil.compressUriToBase64(context, uri)
                if (encoded != null) {
                    photoBase64 = encoded
                } else {
                    localError = "Unable to process selected photo."
                }
                isCompressing = false
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        LuxuryTopHeader(
            title = if (existingPlayer == null) "Create Player Profile" else "Edit Player Profile",
            onBack = onBack,
            actions = {
                if (existingPlayer != null && onPreviewProfile != null) {
                    IconButton(
                        onClick = onPreviewProfile,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("player_form_preview_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Visibility,
                            contentDescription = "Preview Profile",
                            tint = MaterialTheme.colorScheme.onBackground
                        )
                    }
                }
            }
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Verification Status Banner
            if (existingPlayer != null) {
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
                            Text("Verification Status", style = MaterialTheme.typography.titleSmall)
                            StatusPill(label = existingPlayer.approvalStatus.replaceFirstChar { it.uppercase() })
                        }
                        if (existingPlayer.approvalStatus == "pending") {
                            Text(
                                "Your profile is under Admin review and will appear publicly on Find Players once verified.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else if (existingPlayer.approvalStatus == "rejected") {
                            Text(
                                "Reason: ${existingPlayer.rejectionReason.orEmpty().ifBlank { "Please update your details and save to resubmit." }}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
            }

            // 1. PROFILE PHOTO
            LuxuryCard {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        LuxuryStatusAvatar(
                            photoUrl = photoUrl,
                            photoBase64 = photoBase64,
                            playerName = fullName.ifBlank { "CS" },
                            availabilityStatus = availabilityStatus,
                            size = 68.dp
                        )
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text("Profile Photo", style = MaterialTheme.typography.titleSmall)
                            Text(
                                "Paste a direct image link for instant sync or choose a photo from your device.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    OutlinedTextField(
                        value = photoUrl,
                        onValueChange = { photoUrl = it; localError = null },
                        label = { Text("Profile Photo URL (https://...)") },
                        placeholder = { Text("https://example.com/photo.jpg") },
                        leadingIcon = { Icon(Icons.Outlined.Link, null, Modifier.size(18.dp)) },
                        trailingIcon = {
                            if (photoUrl.isNotBlank()) {
                                val ok = MediaUrlValidator.isValidHttpUrl(photoUrl)
                                Icon(
                                    imageVector = if (ok) Icons.Outlined.CheckCircle else Icons.Outlined.ErrorOutline,
                                    contentDescription = if (ok) "Valid URL" else "Invalid URL",
                                    tint = if (ok) StatusAvailable else StatusUnavailable,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(CricSquadMetrics.RadiusControl),
                        colors = luxuryTextFieldColors(),
                        modifier = Modifier.fillMaxWidth().testTag("player_photo_url_input")
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Or upload from device:",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        OutlinedButton(
                            onClick = {
                                photoPicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            enabled = !isCompressing,
                            shape = RoundedCornerShape(CricSquadMetrics.RadiusChip),
                            border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.testTag("player_pick_photo_button")
                        ) {
                            if (isCompressing) {
                                CircularProgressIndicator(Modifier.size(15.dp), strokeWidth = 2.dp)
                            } else {
                                Icon(Icons.Outlined.CameraAlt, null, modifier = Modifier.size(15.dp))
                            }
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (photoBase64 == null) "Choose Photo" else "Change Photo",
                                style = MaterialTheme.typography.labelMedium
                            )
                        }
                    }
                }
            }

            if (localError != null) {
                Surface(
                    shape = RoundedCornerShape(CricSquadMetrics.RadiusControl),
                    color = MaterialTheme.colorScheme.errorContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = localError!!,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            // 2. BASIC IDENTITY & LOCATION
            OutlinedTextField(
                value = fullName,
                onValueChange = { fullName = it; localError = null },
                label = { Text("Full Name *") },
                singleLine = true,
                shape = RoundedCornerShape(CricSquadMetrics.RadiusControl),
                colors = luxuryTextFieldColors(),
                modifier = Modifier.fillMaxWidth().testTag("player_name_input")
            )

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = ageText,
                    onValueChange = { ageText = it.filter { ch -> ch.isDigit() }.take(2) },
                    label = { Text("Age *") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    shape = RoundedCornerShape(CricSquadMetrics.RadiusControl),
                    colors = luxuryTextFieldColors(),
                    modifier = Modifier.weight(1f).testTag("player_age_input")
                )
                OutlinedTextField(
                    value = experienceText,
                    onValueChange = { experienceText = it.filter { ch -> ch.isDigit() }.take(2) },
                    label = { Text("Years Exp *") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    shape = RoundedCornerShape(CricSquadMetrics.RadiusControl),
                    colors = luxuryTextFieldColors(),
                    modifier = Modifier.weight(1f).testTag("player_experience_input")
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = district,
                    onValueChange = { district = it; localError = null },
                    label = { Text("District *") },
                    singleLine = true,
                    shape = RoundedCornerShape(CricSquadMetrics.RadiusControl),
                    colors = luxuryTextFieldColors(),
                    modifier = Modifier.weight(1f).testTag("player_district_input")
                )
                OutlinedTextField(
                    value = townVillage,
                    onValueChange = { townVillage = it; localError = null },
                    label = { Text("Town / Village *") },
                    singleLine = true,
                    shape = RoundedCornerShape(CricSquadMetrics.RadiusControl),
                    colors = luxuryTextFieldColors(),
                    modifier = Modifier.weight(1f).testTag("player_town_input")
                )
            }

            // 3. CONTACT PRIVACY & NUMBERS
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
                            Text("Show Contact Publicly", style = MaterialTheme.typography.titleSmall)
                            Text(
                                "Allow organizers to reach you on WhatsApp or Phone.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = showContactPublicly,
                            onCheckedChange = { showContactPublicly = it },
                            modifier = Modifier.testTag("toggle_show_contact_publicly")
                        )
                    }

                    OutlinedTextField(
                        value = whatsappInput,
                        onValueChange = { whatsappInput = it.filter { ch -> ch.isDigit() || ch == '+' || ch == ' ' }.take(18) },
                        label = { Text("WhatsApp Number (+91 default)") },
                        placeholder = { Text("+91 9876543210") },
                        leadingIcon = { Icon(Icons.Outlined.ChatBubbleOutline, null, Modifier.size(18.dp), tint = MaterialTheme.colorScheme.primary) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        singleLine = true,
                        shape = RoundedCornerShape(CricSquadMetrics.RadiusControl),
                        colors = luxuryTextFieldColors(),
                        modifier = Modifier.fillMaxWidth().testTag("player_whatsapp_input")
                    )

                    OutlinedTextField(
                        value = phoneInput,
                        onValueChange = { phoneInput = it.filter { ch -> ch.isDigit() || ch == '+' || ch == ' ' }.take(18) },
                        label = { Text("Phone Number (+91 default)") },
                        placeholder = { Text("+91 9876543210") },
                        leadingIcon = { Icon(Icons.Outlined.Call, null, Modifier.size(18.dp), tint = MaterialTheme.colorScheme.primary) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        singleLine = true,
                        shape = RoundedCornerShape(CricSquadMetrics.RadiusControl),
                        colors = luxuryTextFieldColors(),
                        modifier = Modifier.fillMaxWidth().testTag("player_phone_input")
                    )
                }
            }

            // 4. CRICKET SPECIALTY
            Text("Playing Role *", style = MaterialTheme.typography.titleSmall)
            SingleSelectChipGroup(CricSquadConstants.PLAYING_ROLES, playingRole) { playingRole = it }

            Text("Designation *", style = MaterialTheme.typography.titleSmall)
            SingleSelectChipGroup(CricSquadConstants.DESIGNATIONS, designation) { designation = it }

            Text("Batting Style *", style = MaterialTheme.typography.titleSmall)
            SingleSelectChipGroup(CricSquadConstants.BATTING_STYLES, battingStyle) { battingStyle = it }

            Text("Bowling Style *", style = MaterialTheme.typography.titleSmall)
            SingleSelectChipGroup(CricSquadConstants.BOWLING_STYLES, bowlingStyle) { bowlingStyle = it }

            Text("Preferred Match Formats *", style = MaterialTheme.typography.titleSmall)
            MultiSelectChipGroup(
                options = CricSquadConstants.MATCH_FORMATS,
                selected = preferredFormats,
                onToggle = { fmt ->
                    preferredFormats = if (fmt in preferredFormats && preferredFormats.size > 1) {
                        preferredFormats - fmt
                    } else {
                        preferredFormats + fmt
                    }
                }
            )

            OutlinedTextField(
                value = achievements,
                onValueChange = { achievements = it.take(1000) },
                label = { Text("Bio & Key Achievements") },
                placeholder = { Text("e.g. Highest 84* (38 balls), 3x District Cup Winner") },
                minLines = 3,
                shape = RoundedCornerShape(CricSquadMetrics.RadiusControl),
                colors = luxuryTextFieldColors(),
                modifier = Modifier.fillMaxWidth().testTag("player_achievements_input")
            )

            Text("Availability Status", style = MaterialTheme.typography.titleSmall)
            SingleSelectChipGroup(CricSquadConstants.AVAILABILITY_STATUSES, availabilityStatus) {
                availabilityStatus = it
            }

            OutlinedTextField(
                value = availabilityNotes,
                onValueChange = { availabilityNotes = it.take(240) },
                label = { Text("Availability & Travel Notes (Optional)") },
                placeholder = { Text("e.g. Available weekends & night tournaments") },
                singleLine = true,
                shape = RoundedCornerShape(CricSquadMetrics.RadiusControl),
                colors = luxuryTextFieldColors(),
                modifier = Modifier.fillMaxWidth().testTag("player_availability_notes_input")
            )

            // Match Fee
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
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Display Booking Fee", style = MaterialTheme.typography.titleSmall)
                            Text(
                                "Optional ₹ per match shown on your card.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(checked = showBookingCharge, onCheckedChange = { showBookingCharge = it })
                    }
                    if (showBookingCharge) {
                        OutlinedTextField(
                            value = bookingChargeText,
                            onValueChange = { bookingChargeText = it.filter { ch -> ch.isDigit() }.take(6) },
                            label = { Text("Match Fee (₹)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            shape = RoundedCornerShape(CricSquadMetrics.RadiusControl),
                            colors = luxuryTextFieldColors(),
                            modifier = Modifier.fillMaxWidth().testTag("player_charge_input")
                        )
                    }
                }
            }

            // 5. GALLERY PHOTO LINKS
            LuxuryCard {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Outlined.PhotoLibrary, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Gallery Photo Links", style = MaterialTheme.typography.titleSmall)
                            Text(
                                "Direct photo URLs for your 3x3 profile grid (up to 15).",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    galleryUrls.forEachIndexed { idx, urlVal ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            CloudPhotoTile(
                                photoUrl = urlVal,
                                contentDescription = "Gallery preview ${idx + 1}",
                                cornerRadius = 8.dp,
                                modifier = Modifier.size(48.dp)
                            )
                            OutlinedTextField(
                                value = urlVal,
                                onValueChange = { galleryUrls[idx] = it; localError = null },
                                label = { Text("Photo Link #${idx + 1}") },
                                placeholder = { Text("https://.../match-photo.jpg") },
                                singleLine = true,
                                shape = RoundedCornerShape(CricSquadMetrics.RadiusControl),
                                colors = luxuryTextFieldColors(),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("gallery_photo_url_$idx")
                            )
                            IconButton(
                                onClick = {
                                    if (galleryUrls.size > 1) {
                                        galleryUrls.removeAt(idx)
                                    } else {
                                        galleryUrls[0] = ""
                                    }
                                },
                                modifier = Modifier.testTag("gallery_photo_delete_$idx")
                            ) {
                                Icon(
                                    Icons.Outlined.DeleteOutline,
                                    contentDescription = "Remove photo link",
                                    tint = MaterialTheme.colorScheme.error
                                )
                            }
                        }
                    }

                    if (galleryUrls.size < 15) {
                        OutlinedButton(
                            onClick = { galleryUrls.add("") },
                            shape = RoundedCornerShape(CricSquadMetrics.RadiusChip),
                            border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("add_gallery_photo_button")
                        ) {
                            Icon(Icons.Outlined.Add, null, Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Add Photo Link", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }

            // 6. GAMEPLAY / MATCH VIDEO LINKS
            LuxuryCard {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Outlined.VideoLibrary, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Match Video Links", style = MaterialTheme.typography.titleSmall)
                            Text(
                                "Direct .mp4, Cloudinary, Archive.org, or YouTube links (up to 12).",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    matchVideoEntries.forEachIndexed { idx, video ->
                        val isFilled = video.url.isNotBlank()
                        val isValid = MediaUrlValidator.isValidHttpUrl(video.url)
                        val ytId = MediaUrlValidator.extractYouTubeId(video.url)
                        val badge = MediaUrlValidator.videoSourceBadge(video.url)

                        Surface(
                            shape = RoundedCornerShape(CricSquadMetrics.RadiusControl),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            border = BorderStroke(
                                0.5.dp,
                                when {
                                    !isFilled -> MaterialTheme.colorScheme.outlineVariant
                                    isValid -> MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
                                    else -> MaterialTheme.colorScheme.error.copy(alpha = 0.6f)
                                }
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(40.dp)
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                                                .border(0.5.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(8.dp)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            if (ytId != null) {
                                                SubcomposeAsyncImage(
                                                    model = ImageRequest.Builder(context)
                                                        .data(MediaUrlValidator.youtubeThumbnailUrl(ytId))
                                                        .crossfade(true)
                                                        .build(),
                                                    contentDescription = "YouTube preview",
                                                    contentScale = ContentScale.Crop,
                                                    modifier = Modifier.fillMaxSize(),
                                                    error = {
                                                        Icon(Icons.Outlined.PlayCircleOutline, null, tint = MaterialTheme.colorScheme.primary)
                                                    }
                                                )
                                            } else {
                                                Icon(
                                                    imageVector = Icons.Outlined.PlayCircleOutline,
                                                    contentDescription = null,
                                                    tint = if (isValid) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                        Column {
                                            Text("Match Clip #${idx + 1}", style = MaterialTheme.typography.labelLarge)
                                            if (isFilled) {
                                                Text(
                                                    text = if (isValid) "Ready • $badge" else "Enter valid https:// video link",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = if (isValid) StatusAvailable else StatusUnavailable
                                                )
                                            }
                                        }
                                    }
                                    IconButton(
                                        onClick = {
                                            if (matchVideoEntries.size > 1) {
                                                matchVideoEntries.removeAt(idx)
                                            } else {
                                                matchVideoEntries[0] = MatchVideo()
                                            }
                                        },
                                        modifier = Modifier.testTag("match_video_delete_$idx")
                                    ) {
                                        Icon(
                                            Icons.Outlined.DeleteOutline,
                                            contentDescription = "Remove video link",
                                            tint = MaterialTheme.colorScheme.error
                                        )
                                    }
                                }

                                OutlinedTextField(
                                    value = video.url,
                                    onValueChange = {
                                        matchVideoEntries[idx] = video.copy(url = it)
                                        localError = null
                                    },
                                    label = { Text("Video URL") },
                                    placeholder = { Text("https://.../clip.mp4 or https://youtu.be/...") },
                                    singleLine = true,
                                    shape = RoundedCornerShape(CricSquadMetrics.RadiusControl),
                                    colors = luxuryTextFieldColors(),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("match_video_url_$idx")
                                )

                                OutlinedTextField(
                                    value = video.title,
                                    onValueChange = {
                                        matchVideoEntries[idx] = video.copy(title = it.take(80))
                                    },
                                    label = { Text("Title (Optional)") },
                                    placeholder = { Text("e.g. Final Match 50* Runs") },
                                    singleLine = true,
                                    shape = RoundedCornerShape(CricSquadMetrics.RadiusControl),
                                    colors = luxuryTextFieldColors(),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("match_video_title_$idx")
                                )
                            }
                        }
                    }

                    if (matchVideoEntries.size < 12) {
                        OutlinedButton(
                            onClick = { matchVideoEntries.add(MatchVideo()) },
                            shape = RoundedCornerShape(CricSquadMetrics.RadiusChip),
                            border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("add_match_video_button")
                        ) {
                            Icon(Icons.Outlined.Add, null, Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Add Video Link", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }

            // SAVE CTA
            Button(
                onClick = {
                    val age = ageText.toIntOrNull() ?: 0
                    val exp = experienceText.toIntOrNull() ?: 0
                    val charge = bookingChargeText.toIntOrNull() ?: 0
                    val nonBlankPhotos = galleryUrls.map { it.trim() }.filter { it.isNotEmpty() }
                    val nonBlankVideos = matchVideoEntries
                        .map { it.copy(url = it.url.trim(), title = it.title.trim()) }
                        .filter { it.url.isNotEmpty() }

                    val badPhotoUrl = photoUrl.isNotBlank() && !MediaUrlValidator.isValidHttpUrl(photoUrl)
                    val badGallery = nonBlankPhotos.any { !MediaUrlValidator.isValidHttpUrl(it) }
                    val badVideo = nonBlankVideos.any { !MediaUrlValidator.isValidHttpUrl(it.url) }

                    when {
                        fullName.trim().length < 2 -> localError = "Enter your full name."
                        age !in 10..80 -> localError = "Age must be between 10 and 80."
                        district.trim().length < 2 || townVillage.trim().length < 2 ->
                            localError = "Enter both District and Town/Village."
                        badPhotoUrl -> localError = "Profile Photo URL must be a valid https:// or http:// link."
                        badGallery -> localError = "Every Gallery Photo Link must be a valid https:// or http:// URL."
                        badVideo -> localError = "Every Match Video Link must be a valid https:// or http:// URL."
                        else -> onSave(
                            fullName,
                            photoUrl.trim(),
                            photoBase64,
                            nonBlankPhotos,
                            nonBlankVideos,
                            age,
                            district,
                            townVillage,
                            phoneInput.trim(),
                            whatsappInput.trim(),
                            showContactPublicly,
                            showContactPublicly,
                            playingRole,
                            designation,
                            battingStyle,
                            bowlingStyle,
                            exp,
                            achievements,
                            availabilityNotes,
                            preferredFormats.toList(),
                            charge,
                            showBookingCharge,
                            availabilityStatus
                        )
                    }
                },
                enabled = !isBusy && !isCompressing,
                shape = RoundedCornerShape(CricSquadMetrics.RadiusControl),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(CricSquadMetrics.ButtonHeight)
                    .testTag("player_save_profile_button")
            ) {
                if (isBusy) {
                    CircularProgressIndicator(
                        Modifier.size(20.dp),
                        color = MaterialTheme.colorScheme.onPrimary,
                        strokeWidth = 2.dp
                    )
                } else {
                    Text(
                        text = if (existingPlayer == null) "Publish Player Profile" else "Save Changes",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}
