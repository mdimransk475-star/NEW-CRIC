package com.example.ui.players

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.GridOn
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Cake
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.DynamicFeed
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Event
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.VideoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.FollowRecord
import com.example.data.MatchVideo
import com.example.data.MediaUrlValidator
import com.example.data.PlayerProfile
import com.example.data.Post
import com.example.data.PostComment
import com.example.data.UserSummary
import com.example.data.buildCricSquadHandle
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.HairlineDivider
import com.example.ui.components.LuxuryTopHeader
import com.example.ui.components.formatInr
import com.example.ui.social.FollowersFollowingDialog
import com.example.ui.social.PostCommentsDialog
import com.example.ui.social.SocialPostCard
import com.example.ui.theme.CricSquadMetrics
import kotlinx.coroutines.flow.Flow

@Composable
fun PlayerProfileScreen(
    player: PlayerProfile,
    currentUserId: String,
    isSelf: Boolean,
    isBusy: Boolean,
    authorSummary: UserSummary?,
    authorPosts: List<Post>,
    isFollowing: Boolean,
    myFollowingIds: Set<String>,
    followersFlow: Flow<List<FollowRecord>>,
    followingFlow: Flow<List<FollowRecord>>,
    observeIsPostLiked: (String) -> Flow<Boolean>,
    observePostComments: (String) -> Flow<List<PostComment>>,
    onBack: () -> Unit,
    onEditOwnProfile: () -> Unit,
    onToggleFollow: () -> Unit,
    onToggleFollowPerson: (uid: String, name: String, username: String, photoBase64: String?) -> Unit,
    onOpenOtherProfile: (String) -> Unit,
    onOpenCreatePost: () -> Unit,
    onOpenCreateStory: () -> Unit,
    onTogglePostLike: (Post) -> Unit,
    onAddPostComment: (Post, String, () -> Unit) -> Unit,
    onDeletePostComment: (Post, String) -> Unit,
    onDeletePost: (String) -> Unit,
    onReportPost: (Post) -> Unit,
    onCreateBooking: (
        player: PlayerProfile,
        matchDate: String,
        matchTime: String,
        venueLocation: String,
        matchFormat: String,
        offeredFee: Int,
        matchNotes: String,
        onSuccess: () -> Unit
    ) -> Unit,
    onReportPlayer: (player: PlayerProfile, subject: String, details: String) -> Unit
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    val handle = remember(player.fullName, player.userId, authorSummary?.username) {
        authorSummary?.username?.takeIf { it.isNotBlank() }
            ?: buildCricSquadHandle(player.fullName, player.userId)
    }

    val followersList by followersFlow.collectAsStateWithLifecycle(initialValue = emptyList())
    val followingList by followingFlow.collectAsStateWithLifecycle(initialValue = emptyList())
    val followersCount = maxOf(followersList.size, authorSummary?.followersCount ?: 0)
    val followingCount = maxOf(followingList.size, authorSummary?.followingCount ?: 0)

    val galleryPhotos = remember(player.galleryPhotos) { player.validGalleryPhotos }
    val matchVideos = remember(player.matchVideos, authorPosts) {
        val postVideos = authorPosts
            .filter { it.postType == "video" && MediaUrlValidator.isValidHttpUrl(it.mediaUrl) }
            .map {
                MatchVideo(
                    url = it.mediaUrl,
                    title = it.caption.ifBlank { "${player.fullName}'s Video" },
                    duration = "Post"
                )
            }
        (player.validMatchVideos + postVideos).distinctBy { it.url }
    }

    val canWhatsApp = player.allowWhatsApp && player.publicWhatsApp.isNotBlank()
    val canCall = player.allowPhoneCall && player.publicPhone.isNotBlank()

    var activeTab by remember { mutableIntStateOf(0) }
    var lightboxIndex by remember { mutableStateOf<Int?>(null) }
    var activeVideo by remember { mutableStateOf<MatchVideo?>(null) }
    var showBookDialog by remember { mutableStateOf(false) }
    var showReportDialog by remember { mutableStateOf(false) }
    var showFollowListType by remember { mutableStateOf<Boolean?>(null) } // true=Followers, false=Following
    var commentTargetPost by remember { mutableStateOf<Post?>(null) }

    fun openWhatsApp() {
        if (!canWhatsApp) return
        val waDigits = MediaUrlValidator.toWhatsAppDigits(player.publicWhatsApp)
        if (waDigits.isBlank()) return
        val msg = "Hi ${player.fullName}, I found your verified ${player.playingRole} profile on CricSquad and would like to connect for an upcoming match."
        val url = "https://wa.me/$waDigits?text=${Uri.encode(msg)}"
        runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }
    }

    fun openPhoneDialer() {
        if (!canCall) return
        val cleanTel = MediaUrlValidator.normalizePhoneWithIndiaDefault(player.publicPhone)
        if (cleanTel.isBlank()) return
        runCatching { context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:$cleanTel"))) }
    }

    fun shareProfile() {
        val shareText = buildString {
            append("${player.fullName} ($handle) — ${player.playingRole} • ${player.designation}\n")
            append("Location: ${player.townVillage}, ${player.district} • ${player.yearsExperience} Yrs Exp\n")
            append("Style: ${player.battingStyle} | ${player.bowlingStyle}\n")
            append("Book on CricSquad: https://cricsquad.app/?player=${player.userId}")
        }
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "${player.fullName} | CricSquad")
            putExtra(Intent.EXTRA_TEXT, shareText)
        }
        runCatching { context.startActivity(Intent.createChooser(intent, "Share ${player.fullName}")) }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        LuxuryTopHeader(
            title = handle,
            onBack = onBack,
            backTestTag = "ig_profile_back_button",
            actions = {
                if (player.approvalStatus == "approved") {
                    Icon(
                        imageVector = Icons.Filled.Verified,
                        contentDescription = "Verified Player",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                }
                if (!isSelf) {
                    IconButton(
                        onClick = { showReportDialog = true },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("ig_profile_report_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Flag,
                            contentDescription = "Report profile",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                IconButton(
                    onClick = { shareProfile() },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("ig_profile_share_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Share,
                        contentDescription = "Share profile",
                        tint = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 28.dp)
        ) {
            // 1. Instagram-style Header (Avatar + Real Posts / Followers / Following)
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    LuxuryStatusAvatar(
                        photoUrl = player.resolvedPhotoUrl,
                        photoBase64 = player.photoBase64,
                        playerName = player.fullName,
                        availabilityStatus = player.availabilityStatus,
                        size = 82.dp
                    )
                    Spacer(Modifier.width(16.dp))
                    Row(
                        modifier = Modifier.weight(1f),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ProfileStatColumn(
                            value = authorPosts.size.toString(),
                            label = "Posts",
                            testTag = "profile_stat_posts",
                            onClick = { activeTab = 0 }
                        )
                        ProfileStatColumn(
                            value = followersCount.toString(),
                            label = "Followers",
                            testTag = "profile_stat_followers",
                            onClick = { showFollowListType = true }
                        )
                        ProfileStatColumn(
                            value = followingCount.toString(),
                            label = "Following",
                            testTag = "profile_stat_following",
                            onClick = { showFollowListType = false }
                        )
                    }
                }
            }

            // 2. Bio & Location Summary (clean, zero duplicated contact numbers)
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = player.fullName,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onBackground,
                            fontWeight = FontWeight.SemiBold
                        )
                        if (player.approvalStatus == "approved") {
                            Icon(
                                imageVector = Icons.Filled.Verified,
                                contentDescription = "Verified",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                    }
                    Text(
                        text = "${player.playingRole} • ${player.designation} • ${player.yearsExperience} yrs exp",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Medium
                    )
                    if (player.achievements.isNotBlank()) {
                        Text(
                            text = player.achievements,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(top = 2.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Outlined.LocationOn,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = "${player.townVillage}, ${player.district}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Outlined.Cake,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = "${player.age} yrs",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // 3. Profile Actions Section (Clean single-tier controls)
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (!isSelf) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = onToggleFollow,
                                enabled = !isBusy,
                                shape = RoundedCornerShape(CricSquadMetrics.RadiusChip),
                                colors = if (isFollowing) {
                                    ButtonDefaults.buttonColors(
                                        containerColor = MaterialTheme.colorScheme.surfaceContainer,
                                        contentColor = MaterialTheme.colorScheme.onSurface
                                    )
                                } else {
                                    ButtonDefaults.buttonColors(
                                        containerColor = MaterialTheme.colorScheme.primary,
                                        contentColor = MaterialTheme.colorScheme.onPrimary
                                    )
                                },
                                border = if (isFollowing) BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant) else null,
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(40.dp)
                                    .testTag("ig_profile_follow_cta")
                            ) {
                                Text(
                                    text = if (isFollowing) "Following" else "Follow",
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }

                            OutlinedButton(
                                onClick = { showBookDialog = true },
                                shape = RoundedCornerShape(CricSquadMetrics.RadiusChip),
                                border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.7f)),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                                    contentColor = MaterialTheme.colorScheme.onSurface
                                ),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(40.dp)
                                    .testTag("ig_profile_book_cta")
                            ) {
                                Icon(Icons.Outlined.Event, null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Book", style = MaterialTheme.typography.labelLarge)
                            }
                        }

                        if (canWhatsApp || canCall) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                if (canWhatsApp) {
                                    OutlinedButton(
                                        onClick = { openWhatsApp() },
                                        shape = RoundedCornerShape(CricSquadMetrics.RadiusChip),
                                        border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant),
                                        colors = ButtonDefaults.outlinedButtonColors(
                                            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                                            contentColor = MaterialTheme.colorScheme.onSurface
                                        ),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(38.dp)
                                            .testTag("ig_profile_whatsapp_cta")
                                    ) {
                                        Icon(Icons.Outlined.ChatBubbleOutline, null, Modifier.size(15.dp))
                                        Spacer(Modifier.width(5.dp))
                                        Text(
                                            text = "WhatsApp • ${MediaUrlValidator.formatDisplayPhone(player.publicWhatsApp)}",
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            style = MaterialTheme.typography.labelSmall
                                        )
                                    }
                                }
                                if (canCall) {
                                    OutlinedButton(
                                        onClick = { openPhoneDialer() },
                                        shape = RoundedCornerShape(CricSquadMetrics.RadiusChip),
                                        border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant),
                                        colors = ButtonDefaults.outlinedButtonColors(
                                            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                                            contentColor = MaterialTheme.colorScheme.onSurface
                                        ),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(38.dp)
                                            .testTag("ig_profile_call_cta")
                                    ) {
                                        Icon(Icons.Outlined.Call, null, Modifier.size(15.dp))
                                        Spacer(Modifier.width(5.dp))
                                        Text(
                                            text = "Call • ${MediaUrlValidator.formatDisplayPhone(player.publicPhone)}",
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            style = MaterialTheme.typography.labelSmall
                                        )
                                    }
                                }
                            }
                        } else {
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant),
                                shape = RoundedCornerShape(CricSquadMetrics.RadiusChip)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Lock,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = "Direct contact hidden — send a match booking request above",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = onEditOwnProfile,
                                shape = RoundedCornerShape(CricSquadMetrics.RadiusChip),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                                modifier = Modifier
                                    .weight(1.2f)
                                    .height(40.dp)
                                    .testTag("ig_profile_edit_cta")
                            ) {
                                Icon(Icons.Outlined.Edit, null, modifier = Modifier.size(15.dp))
                                Spacer(Modifier.width(5.dp))
                                Text("Edit Profile", style = MaterialTheme.typography.labelMedium, maxLines = 1)
                            }
                            OutlinedButton(
                                onClick = onOpenCreatePost,
                                shape = RoundedCornerShape(CricSquadMetrics.RadiusChip),
                                border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                                modifier = Modifier
                                    .weight(0.9f)
                                    .height(40.dp)
                                    .testTag("ig_profile_new_post_cta")
                            ) {
                                Icon(Icons.Outlined.Add, null, Modifier.size(15.dp))
                                Spacer(Modifier.width(3.dp))
                                Text("Post", style = MaterialTheme.typography.labelMedium, maxLines = 1)
                            }
                            OutlinedButton(
                                onClick = onOpenCreateStory,
                                shape = RoundedCornerShape(CricSquadMetrics.RadiusChip),
                                border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                                modifier = Modifier
                                    .weight(0.9f)
                                    .height(40.dp)
                                    .testTag("ig_profile_new_story_cta")
                            ) {
                                Icon(Icons.Outlined.Add, null, Modifier.size(15.dp))
                                Spacer(Modifier.width(3.dp))
                                Text("Story", style = MaterialTheme.typography.labelMedium, maxLines = 1)
                            }
                        }
                    }
                }
            }

            // 4. Cricket Highlights Strip
            item {
                CricketHighlightsRow(player = player)
            }

            // 5. Organized 4-Tab Bar (Posts, Photos, Videos, Cricket Info)
            item {
                Column(modifier = Modifier.fillMaxWidth()) {
                    HairlineDivider()
                    Row(modifier = Modifier.fillMaxWidth()) {
                        ProfileContentTabButton(
                            icon = Icons.Outlined.DynamicFeed,
                            label = "Posts",
                            selected = activeTab == 0,
                            onClick = { activeTab = 0 },
                            modifier = Modifier.weight(1f).testTag("ig_tab_posts")
                        )
                        ProfileContentTabButton(
                            icon = Icons.Filled.GridOn,
                            label = "Photos",
                            selected = activeTab == 1,
                            onClick = { activeTab = 1 },
                            modifier = Modifier.weight(1f).testTag("ig_tab_photos")
                        )
                        ProfileContentTabButton(
                            icon = Icons.Outlined.VideoLibrary,
                            label = "Videos",
                            selected = activeTab == 2,
                            onClick = { activeTab = 2 },
                            modifier = Modifier.weight(1f).testTag("ig_tab_videos")
                        )
                        ProfileContentTabButton(
                            icon = Icons.Outlined.Info,
                            label = "Cricket",
                            selected = activeTab == 3,
                            onClick = { activeTab = 3 },
                            modifier = Modifier.weight(1f).testTag("ig_tab_info")
                        )
                    }
                    HairlineDivider()
                }
                Spacer(Modifier.height(6.dp))
            }

            // 6. Active Tab Body
            when (activeTab) {
                0 -> {
                    if (authorPosts.isEmpty()) {
                        item {
                            Box(modifier = Modifier.padding(16.dp)) {
                                EmptyStateCard(
                                    icon = Icons.Outlined.DynamicFeed,
                                    title = "No Posts Yet",
                                    message = if (isSelf) {
                                        "Share match updates, batting clips, or tournament photos with your followers."
                                    } else {
                                        "${player.fullName} hasn't shared any posts yet."
                                    },
                                    actionLabel = if (isSelf) "Create Post" else null,
                                    onAction = if (isSelf) onOpenCreatePost else null
                                )
                            }
                        }
                    } else {
                        items(authorPosts, key = { it.id }) { post ->
                            Box(modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)) {
                                SocialPostCard(
                                    post = post,
                                    currentUserId = currentUserId,
                                    isFollowingAuthor = isFollowing,
                                    isLikedFlow = observeIsPostLiked(post.id),
                                    onOpenAuthorProfile = {},
                                    onToggleFollow = onToggleFollow,
                                    onToggleLike = { onTogglePostLike(post) },
                                    onOpenComments = { commentTargetPost = post },
                                    onDeletePost = if (isSelf) {
                                        { onDeletePost(post.id) }
                                    } else null,
                                    onReportPost = if (!isSelf) {
                                        { onReportPost(post) }
                                    } else null
                                )
                            }
                        }
                    }
                }

                1 -> {
                    if (galleryPhotos.isEmpty()) {
                        item {
                            Box(modifier = Modifier.padding(16.dp)) {
                                EmptyStateCard(
                                    icon = Icons.Outlined.PhotoLibrary,
                                    title = "No Gallery Photos Yet",
                                    message = if (isSelf) {
                                        "Add match photo links in Edit Profile or upload photo posts."
                                    } else {
                                        "${player.fullName} hasn't added gallery photos yet."
                                    },
                                    actionLabel = if (isSelf) "Add Photo Links" else null,
                                    onAction = if (isSelf) onEditOwnProfile else null
                                )
                            }
                        }
                    } else {
                        val photoRows = galleryPhotos.chunked(3)
                        items(photoRows.size) { rowIdx ->
                            val rowUrls = photoRows[rowIdx]
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 2.dp),
                                horizontalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                rowUrls.forEachIndexed { colIdx, url ->
                                    val absoluteIndex = rowIdx * 3 + colIdx
                                    CloudPhotoTile(
                                        photoUrl = url,
                                        contentDescription = "${player.fullName} photo ${absoluteIndex + 1}",
                                        cornerRadius = 0.dp,
                                        onClick = { lightboxIndex = absoluteIndex },
                                        modifier = Modifier
                                            .weight(1f)
                                            .aspectRatio(1f)
                                            .testTag("ig_photo_tile_$absoluteIndex")
                                    )
                                }
                                repeat(3 - rowUrls.size) {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }

                2 -> {
                    if (matchVideos.isEmpty()) {
                        item {
                            Box(modifier = Modifier.padding(16.dp)) {
                                EmptyStateCard(
                                    icon = Icons.Outlined.VideoLibrary,
                                    title = "No Match Videos Yet",
                                    message = if (isSelf) {
                                        "Share match reels via video links or upload video posts."
                                    } else {
                                        "${player.fullName} hasn't added match videos yet."
                                    },
                                    actionLabel = if (isSelf) "Add Video Links" else null,
                                    onAction = if (isSelf) onEditOwnProfile else null
                                )
                            }
                        }
                    } else {
                        val videoRows = matchVideos.chunked(2)
                        items(videoRows.size) { rowIdx ->
                            val rowVideos = videoRows[rowIdx]
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 5.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                rowVideos.forEachIndexed { colIdx, vid ->
                                    val absoluteIdx = rowIdx * 2 + colIdx
                                    MatchVideoReelCard(
                                        video = vid,
                                        onClick = { activeVideo = vid },
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("ig_video_reel_$absoluteIdx")
                                    )
                                }
                                if (rowVideos.size == 1) {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }

                else -> {
                    item {
                        SeparatedPlayerAndCricketDetails(player = player, handle = handle)
                    }
                }
            }
        }
    }

    lightboxIndex?.let { startIdx ->
        FullScreenPhotoLightbox(
            photos = galleryPhotos,
            initialIndex = startIdx,
            playerName = player.fullName,
            onDismiss = { lightboxIndex = null }
        )
    }

    activeVideo?.let { video ->
        FullScreenVideoPlayerModal(
            video = video,
            playerName = player.fullName,
            onDismiss = { activeVideo = null }
        )
    }

    if (showBookDialog) {
        BookPlayerDialog(
            player = player,
            isBusy = isBusy,
            onDismiss = { showBookDialog = false },
            onSubmit = { date, time, venue, format, fee, notes ->
                onCreateBooking(player, date, time, venue, format, fee, notes) {
                    showBookDialog = false
                }
            }
        )
    }

    if (showReportDialog) {
        ReportPlayerDialog(
            player = player,
            isBusy = isBusy,
            onDismiss = { showReportDialog = false },
            onSubmit = { subject, details ->
                onReportPlayer(player, subject, details)
                showReportDialog = false
            }
        )
    }

    showFollowListType?.let { isFollowers ->
        FollowersFollowingDialog(
            title = if (isFollowers) "Followers" else "Following",
            isFollowersList = isFollowers,
            recordsFlow = if (isFollowers) followersFlow else followingFlow,
            currentUserId = currentUserId,
            myFollowingIds = myFollowingIds,
            onToggleFollow = onToggleFollowPerson,
            onOpenProfile = onOpenOtherProfile,
            onDismiss = { showFollowListType = null }
        )
    }

    commentTargetPost?.let { post ->
        val latestPost = authorPosts.find { it.id == post.id } ?: post
        PostCommentsDialog(
            post = latestPost,
            currentUserId = currentUserId,
            commentsFlow = observePostComments(post.id),
            isBusy = isBusy,
            onAddComment = { text, onDone -> onAddPostComment(latestPost, text, onDone) },
            onDeleteComment = { commentId -> onDeletePostComment(latestPost, commentId) },
            onDismiss = { commentTargetPost = null }
        )
    }
}
