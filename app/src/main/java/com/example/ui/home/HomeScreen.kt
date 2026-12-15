package com.example.ui.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Campaign
import androidx.compose.material.icons.outlined.CardGiftcard
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DynamicFeed
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.PersonAdd
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.SportsBaseball
import androidx.compose.material.icons.outlined.SportsCricket
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.Announcement
import com.example.data.PlayerProfile
import com.example.data.Post
import com.example.data.Product
import com.example.data.Story
import com.example.data.UserProfile
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.HairlineDivider
import com.example.ui.components.LuxuryCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.components.formatTimestamp
import com.example.ui.components.luxuryTextFieldColors
import com.example.ui.social.AuthorStoryGroup
import com.example.ui.social.SocialPostCard
import com.example.ui.social.StoriesStripRow
import com.example.ui.theme.CricSquadMetrics
import com.example.ui.theme.JetBrainsMonoFontFamily
import kotlinx.coroutines.flow.Flow

@Composable
fun HomeScreen(
    userProfile: UserProfile?,
    currentUserPhotoBase64: String?,
    hasPlayerProfile: Boolean,
    approvedPlayers: List<PlayerProfile>,
    activeProducts: List<Product>,
    announcements: List<Announcement>,
    stories: List<Story>,
    posts: List<Post>,
    myFollowingIds: Set<String>,
    unreadNotificationsCount: Int,
    observeIsPostLiked: (String) -> Flow<Boolean>,
    onNavigateFindPlayers: (search: String, location: String, role: String?) -> Unit,
    onOpenPlayerRegister: () -> Unit,
    onSelectPlayer: (PlayerProfile) -> Unit,
    onOpenUserById: (String) -> Unit,
    onToggleFollowAuthor: (Post) -> Unit,
    onTogglePostLike: (Post) -> Unit,
    onOpenPostComments: (Post) -> Unit,
    onDeletePost: (String) -> Unit,
    onReportPost: (Post) -> Unit,
    onOpenCreatePost: () -> Unit,
    onOpenCreateStory: () -> Unit,
    onOpenStoryGroup: (AuthorStoryGroup) -> Unit,
    onNavigateStore: () -> Unit,
    onSelectProduct: (Product) -> Unit,
    onOpenReferralHub: () -> Unit,
    onOpenNotifications: () -> Unit,
    onCopiedReferral: (String) -> Unit
) {
    val clipboard = LocalClipboardManager.current
    var quickName by remember { mutableStateOf("") }
    var quickLocation by remember { mutableStateOf("") }
    var feedFilter by remember { mutableStateOf("All") }

    val uid = userProfile?.uid.orEmpty()
    val filteredPosts = remember(posts, feedFilter, myFollowingIds, uid) {
        if (feedFilter == "Following") {
            posts.filter { it.authorId in myFollowingIds || it.authorId == uid }
        } else {
            posts
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Editorial Top Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                Image(
                    painter = painterResource(id = R.drawable.ic_cricsquad_mark_1797344745086),
                    contentDescription = "CricSquad logo",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(32.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .border(0.5.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(8.dp))
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        text = "CricSquad",
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "Welcome, ${userProfile?.fullName?.substringBefore(" ") ?: "Captain"}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                OutlinedButton(
                    onClick = onOpenCreatePost,
                    shape = RoundedCornerShape(CricSquadMetrics.RadiusChip),
                    border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                    modifier = Modifier
                        .height(34.dp)
                        .testTag("home_create_post_btn")
                ) {
                    Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Post", style = MaterialTheme.typography.labelMedium)
                }
                Spacer(Modifier.width(4.dp))
                IconButton(
                    onClick = onOpenNotifications,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("home_notifications_button")
                ) {
                    BadgedBox(
                        badge = {
                            if (unreadNotificationsCount > 0) {
                                Badge(
                                    containerColor = MaterialTheme.colorScheme.primary,
                                    contentColor = MaterialTheme.colorScheme.onPrimary
                                ) {
                                    Text(unreadNotificationsCount.coerceAtMost(99).toString())
                                }
                            }
                        }
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Notifications,
                            contentDescription = "Notifications",
                            tint = MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }
        }
        HairlineDivider()

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            // 1. 24-Hour Status / Stories Strip
            item {
                Column(modifier = Modifier.fillMaxWidth()) {
                    StoriesStripRow(
                        currentUser = userProfile,
                        currentUserPhotoBase64 = currentUserPhotoBase64,
                        stories = stories,
                        onAddStoryClick = onOpenCreateStory,
                        onOpenAuthorStories = onOpenStoryGroup
                    )
                    HairlineDivider()
                }
            }

            // 2. Editorial Hero Showcase
            item {
                Box(
                    modifier = Modifier
                        .padding(horizontal = 16.dp)
                        .fillMaxWidth()
                        .height(186.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .border(0.5.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(14.dp))
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_hero_stadium_1797344744062),
                        contentDescription = "CricSquad stadium",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.horizontalGradient(
                                    colors = listOf(
                                        Color(0xE60B0E11),
                                        Color(0xBA0B0E11),
                                        Color(0x550B0E11)
                                    )
                                )
                            )
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(18.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "VERIFIED CRICKET NETWORK",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFFA7B3C2)
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = "Build your match XI today.",
                                style = MaterialTheme.typography.headlineLarge,
                                color = Color.White
                            )
                            Text(
                                text = "Scout verified local players, follow cricketers & share match updates.",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFFD0D7DF),
                                maxLines = 2
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(
                                onClick = { onNavigateFindPlayers("", "", null) },
                                shape = RoundedCornerShape(CricSquadMetrics.RadiusControl),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.primary,
                                    contentColor = Color.White
                                ),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp),
                                modifier = Modifier
                                    .height(42.dp)
                                    .testTag("hero_find_players_button")
                            ) {
                                Icon(Icons.Outlined.Search, null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Find Players", style = MaterialTheme.typography.labelLarge)
                            }
                            OutlinedButton(
                                onClick = onOpenPlayerRegister,
                                shape = RoundedCornerShape(CricSquadMetrics.RadiusControl),
                                border = BorderStroke(0.5.dp, Color.White.copy(alpha = 0.45f)),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    containerColor = Color(0x33000000),
                                    contentColor = Color.White
                                ),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp),
                                modifier = Modifier
                                    .height(42.dp)
                                    .testTag("hero_register_player_button")
                            ) {
                                Icon(Icons.Outlined.PersonAdd, null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (hasPlayerProfile) "My Card" else "Register",
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }
                        }
                    }
                }
            }

            // 3. Cricket Community Feed
            item {
                Column(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    SectionHeader(
                        title = "Community Feed",
                        subtitle = "Match updates, photos & clips from players",
                        actionLabel = "+ New Post",
                        onAction = onOpenCreatePost
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("All" to "All Posts", "Following" to "Following").forEach { (key, label) ->
                            val selected = feedFilter == key
                            FilterChip(
                                selected = selected,
                                onClick = { feedFilter = key },
                                label = {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                                    )
                                },
                                shape = RoundedCornerShape(CricSquadMetrics.RadiusChip),
                                colors = FilterChipDefaults.filterChipColors(
                                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer
                                ),
                                border = FilterChipDefaults.filterChipBorder(
                                    enabled = true,
                                    selected = selected,
                                    borderColor = MaterialTheme.colorScheme.outlineVariant,
                                    selectedBorderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.5f),
                                    borderWidth = 0.5.dp
                                ),
                                modifier = Modifier.testTag("feed_filter_${key.lowercase()}")
                            )
                        }
                    }
                }
            }

            if (filteredPosts.isEmpty()) {
                item {
                    Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                        EmptyStateCard(
                            icon = Icons.Outlined.DynamicFeed,
                            title = if (feedFilter == "Following") "No Posts From Followed Players" else "No Posts Yet",
                            message = if (feedFilter == "Following") {
                                "Follow cricket players across the network to see their updates here."
                            } else {
                                "Be the first cricketer to share a match update, photo, or video clip."
                            },
                            actionLabel = "Create Post",
                            onAction = onOpenCreatePost
                        )
                    }
                }
            } else {
                items(filteredPosts.take(25), key = { it.id }) { post ->
                    Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                        SocialPostCard(
                            post = post,
                            currentUserId = uid,
                            isFollowingAuthor = post.authorId in myFollowingIds,
                            isLikedFlow = observeIsPostLiked(post.id),
                            onOpenAuthorProfile = onOpenUserById,
                            onToggleFollow = { onToggleFollowAuthor(post) },
                            onToggleLike = { onTogglePostLike(post) },
                            onOpenComments = { onOpenPostComments(post) },
                            onDeletePost = if (post.authorId == uid) {
                                { onDeletePost(post.id) }
                            } else null,
                            onReportPost = if (post.authorId != uid) {
                                { onReportPost(post) }
                            } else null
                        )
                    }
                }
            }

            // 4. Quick Player Search
            item {
                Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                    LuxuryCard {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "Quick Scout",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(
                                    value = quickName,
                                    onValueChange = { quickName = it },
                                    placeholder = { Text("Player name", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                    leadingIcon = { Icon(Icons.Outlined.Search, null, modifier = Modifier.size(18.dp)) },
                                    singleLine = true,
                                    shape = RoundedCornerShape(CricSquadMetrics.RadiusControl),
                                    colors = luxuryTextFieldColors(),
                                    modifier = Modifier.weight(1f).testTag("home_quick_search_input")
                                )
                                OutlinedTextField(
                                    value = quickLocation,
                                    onValueChange = { quickLocation = it },
                                    placeholder = { Text("District / Town", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                    leadingIcon = { Icon(Icons.Outlined.LocationOn, null, modifier = Modifier.size(18.dp)) },
                                    singleLine = true,
                                    shape = RoundedCornerShape(CricSquadMetrics.RadiusControl),
                                    colors = luxuryTextFieldColors(),
                                    modifier = Modifier.weight(1f).testTag("home_quick_location_input")
                                )
                            }
                            Button(
                                onClick = { onNavigateFindPlayers(quickName, quickLocation, null) },
                                shape = RoundedCornerShape(CricSquadMetrics.RadiusControl),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(46.dp)
                                    .testTag("home_quick_search_button")
                            ) {
                                Text("Search Verified Players", style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }
                }
            }

            // 5. Playing Roles Grid
            item {
                Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                    SectionHeader(title = "Scout by Role", subtitle = "Specialists ready for match day")
                    Spacer(modifier = Modifier.height(10.dp))
                    val roleItems = listOf(
                        Triple("Batsman", "Top & Middle Order", Icons.Outlined.SportsCricket),
                        Triple("Bowler", "Pace & Spin", Icons.Outlined.SportsBaseball),
                        Triple("All-Rounder", "Bat + Bowl", Icons.Outlined.StarOutline),
                        Triple("Wicketkeeper", "Gloves & Finisher", Icons.Outlined.Shield)
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        roleItems.chunked(2).forEach { rowRoles ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                rowRoles.forEach { (role, subtitle, icon) ->
                                    val count = approvedPlayers.count { it.playingRole == role }
                                    RoleCard(
                                        role = role,
                                        subtitle = "$count live • $subtitle",
                                        icon = icon,
                                        onClick = { onNavigateFindPlayers("", "", role) },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 6. Featured Approved Players
            item {
                Column {
                    Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                        SectionHeader(
                            title = "Featured Players",
                            subtitle = "Verified by CricSquad",
                            actionLabel = "View All",
                            onAction = { onNavigateFindPlayers("", "", null) }
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    if (approvedPlayers.isEmpty()) {
                        Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                            EmptyStateCard(
                                icon = Icons.Outlined.SportsCricket,
                                title = "No Approved Players Yet",
                                message = "Be among the first cricketers to list your profile and receive booking requests.",
                                actionLabel = if (hasPlayerProfile) "Manage Profile" else "Register as Player",
                                onAction = onOpenPlayerRegister
                            )
                        }
                    } else {
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            items(approvedPlayers.take(8), key = { it.id }) { player ->
                                FeaturedPlayerCard(player = player, onClick = { onSelectPlayer(player) })
                            }
                        }
                    }
                }
            }

            // 7. Cricket Equipment Store Highlights
            item {
                Column {
                    Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                        SectionHeader(
                            title = "Equipment Store",
                            subtitle = "Match-grade gear delivered locally",
                            actionLabel = "Open Store",
                            onAction = onNavigateStore
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Box(
                        modifier = Modifier
                            .padding(horizontal = 16.dp)
                            .fillMaxWidth()
                            .height(118.dp)
                            .clip(RoundedCornerShape(CricSquadMetrics.RadiusCard))
                            .border(0.5.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(CricSquadMetrics.RadiusCard))
                            .clickable(onClick = onNavigateStore)
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.img_store_gear_1797344745568),
                            contentDescription = "Cricket equipment banner",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.horizontalGradient(
                                        listOf(Color(0xE00B0E11), Color(0x660B0E11))
                                    )
                                )
                                .padding(16.dp)
                        ) {
                            Column(
                                modifier = Modifier.align(Alignment.CenterStart),
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Text(
                                    text = "PRO CRICKET GEAR",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color(0xFFA7B3C2)
                                )
                                Text(
                                    text = "Bats, Balls, Gloves & Kits",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = Color.White
                                )
                                Text(
                                    text = "COD & UPI Checkout • Live Tracking",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color(0xFFD0D7DF)
                                )
                            }
                        }
                    }
                    if (activeProducts.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(10.dp))
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            items(activeProducts.take(6), key = { it.id }) { product ->
                                StoreHighlightCard(product = product, onClick = { onSelectProduct(product) })
                            }
                        }
                    }
                }
            }

            // 8. Referral Invite Card
            item {
                val code = userProfile?.referralCode.orEmpty().ifBlank { "CSQ-PENDING" }
                val inviteLink = "https://cricsquad.app/?ref=$code"
                Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                    LuxuryCard(containerColor = MaterialTheme.colorScheme.surfaceContainerLow) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(MaterialTheme.colorScheme.primaryContainer),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.CardGiftcard,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Refer & Earn ₹100",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "Credited when your invited cricketer is verified.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            Surface(
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                shape = RoundedCornerShape(CricSquadMetrics.RadiusControl),
                                border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(start = 12.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "INVITE CODE",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            text = code,
                                            style = MaterialTheme.typography.titleMedium.copy(
                                                fontFamily = JetBrainsMonoFontFamily
                                            ),
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                    Button(
                                        onClick = {
                                            clipboard.setText(AnnotatedString(inviteLink))
                                            onCopiedReferral("Copied invite link: $inviteLink")
                                        },
                                        shape = RoundedCornerShape(8.dp),
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                                        modifier = Modifier
                                            .height(38.dp)
                                            .testTag("home_copy_referral_button")
                                    ) {
                                        Icon(Icons.Outlined.ContentCopy, null, modifier = Modifier.size(15.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Copy", style = MaterialTheme.typography.labelMedium)
                                    }
                                }
                            }

                            TextButton(
                                onClick = onOpenReferralHub,
                                contentPadding = PaddingValues(0.dp),
                                modifier = Modifier.align(Alignment.Start)
                            ) {
                                Text(
                                    text = "Open Referral Dashboard & Wallet",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Spacer(Modifier.width(4.dp))
                                Icon(
                                    imageVector = Icons.AutoMirrored.Outlined.ArrowForward,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                        }
                    }
                }
            }

            // 9. Announcements Feed
            item {
                Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                    SectionHeader(
                        title = "Announcements",
                        subtitle = "Tournaments & platform notices"
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    if (announcements.isEmpty()) {
                        EmptyStateCard(
                            icon = Icons.Outlined.Campaign,
                            title = "No Active Announcements",
                            message = "Tournament notices and official platform updates will appear here."
                        )
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            announcements.take(5).forEach { ann ->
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
                                            StatusPill(label = ann.priority)
                                            Text(
                                                text = formatTimestamp(ann.createdAt),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Text(
                                            text = ann.title,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = ann.body,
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

            item { Spacer(modifier = Modifier.height(8.dp)) }
        }
    }
}
