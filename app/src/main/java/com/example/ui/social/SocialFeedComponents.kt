package com.example.ui.social

import android.content.Intent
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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.PeopleOutline
import androidx.compose.material.icons.outlined.PlayCircleOutline
import androidx.compose.material.icons.outlined.Send
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.FollowRecord
import com.example.data.MatchVideo
import com.example.data.MediaUrlValidator
import com.example.data.Post
import com.example.data.PostComment
import com.example.data.Story
import com.example.data.UserProfile
import com.example.ui.components.Base64PhotoBox
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.HairlineDivider
import com.example.ui.components.LuxuryCard
import com.example.ui.components.PlayerAvatarImage
import com.example.ui.components.formatTimestamp
import com.example.ui.components.luxuryTextFieldColors
import com.example.ui.players.CloudPhotoTile
import com.example.ui.players.FullScreenPhotoLightbox
import com.example.ui.players.FullScreenVideoPlayerModal
import com.example.ui.theme.CricSquadMetrics
import kotlinx.coroutines.flow.Flow

data class AuthorStoryGroup(
    val authorId: String,
    val authorName: String,
    val authorPhotoUrl: String,
    val authorPhotoBase64: String?,
    val authorVerified: Boolean,
    val stories: List<Story>
)

@Composable
fun StoriesStripRow(
    currentUser: UserProfile?,
    currentUserPhotoBase64: String?,
    stories: List<Story>,
    onAddStoryClick: () -> Unit,
    onOpenAuthorStories: (AuthorStoryGroup) -> Unit
) {
    val uid = currentUser?.uid.orEmpty()
    val grouped = remember(stories, uid) {
        stories.groupBy { it.authorId }
            .map { (authorId, list) ->
                val first = list.first()
                AuthorStoryGroup(
                    authorId = authorId,
                    authorName = first.authorName,
                    authorPhotoUrl = first.authorPhotoUrl,
                    authorPhotoBase64 = first.authorPhotoBase64,
                    authorVerified = first.authorVerified,
                    stories = list.sortedBy { it.createdAt?.seconds ?: 0L }
                )
            }
            .sortedWith(compareByDescending<AuthorStoryGroup> { it.authorId == uid }.thenByDescending { it.stories.maxOfOrNull { s -> s.createdAt?.seconds ?: 0L } ?: 0L })
    }

    val myStoryGroup = grouped.find { it.authorId == uid }
    val othersGroups = grouped.filter { it.authorId != uid }

    LazyRow(
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .width(68.dp)
                    .clickable {
                        if (myStoryGroup != null) {
                            onOpenAuthorStories(myStoryGroup)
                        } else {
                            onAddStoryClick()
                        }
                    }
                    .testTag("story_my_status_ring")
            ) {
                Box(modifier = Modifier.size(62.dp)) {
                    val ringModifier = if (myStoryGroup != null) {
                        Modifier
                            .fillMaxSize()
                            .clip(CircleShape)
                            .border(2.dp, MaterialTheme.colorScheme.primary, CircleShape)
                            .padding(3.dp)
                    } else {
                        Modifier
                            .fillMaxSize()
                            .clip(CircleShape)
                            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape)
                            .padding(3.dp)
                    }
                    Box(modifier = ringModifier) {
                        PlayerAvatarImage(
                            photoUrl = null,
                            photoBase64 = currentUserPhotoBase64 ?: currentUser?.photoBase64,
                            contentDescription = "Your status",
                            fallbackText = currentUser?.fullName?.ifBlank { "ME" } ?: "ME",
                            shape = CircleShape,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .size(22.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.background)
                            .padding(2.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary)
                            .clickable(onClick = onAddStoryClick)
                            .testTag("story_add_plus_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Add,
                            contentDescription = "Add status",
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(13.dp)
                        )
                    }
                }
                Spacer(Modifier.height(5.dp))
                Text(
                    text = if (myStoryGroup != null) "Your Story" else "Add Status",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        items(othersGroups, key = { it.authorId }) { group ->
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .width(68.dp)
                    .clickable { onOpenAuthorStories(group) }
                    .testTag("story_ring_${group.authorId}")
            ) {
                Box(
                    modifier = Modifier
                        .size(62.dp)
                        .clip(CircleShape)
                        .border(2.dp, MaterialTheme.colorScheme.primary, CircleShape)
                        .padding(3.dp)
                ) {
                    PlayerAvatarImage(
                        photoUrl = group.authorPhotoUrl,
                        photoBase64 = group.authorPhotoBase64,
                        contentDescription = "${group.authorName} status",
                        fallbackText = group.authorName,
                        shape = CircleShape,
                        modifier = Modifier.fillMaxSize()
                    )
                }
                Spacer(Modifier.height(5.dp))
                Text(
                    text = group.authorName.substringBefore(" "),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun SocialPostCard(
    post: Post,
    currentUserId: String,
    isFollowingAuthor: Boolean,
    isLikedFlow: Flow<Boolean>,
    onOpenAuthorProfile: (String) -> Unit,
    onToggleFollow: () -> Unit,
    onToggleLike: () -> Unit,
    onOpenComments: () -> Unit,
    onDeletePost: (() -> Unit)? = null,
    onReportPost: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val isSelf = post.authorId == currentUserId
    val isLiked by isLikedFlow.collectAsStateWithLifecycle(initialValue = false)

    var showFullPhoto by remember { mutableStateOf(false) }
    var activeVideo by remember { mutableStateOf<MatchVideo?>(null) }

    LuxuryCard(
        modifier = Modifier.testTag("post_card_${post.id}")
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .clickable { onOpenAuthorProfile(post.authorId) },
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    PlayerAvatarImage(
                        photoUrl = post.authorPhotoUrl,
                        photoBase64 = post.authorPhotoBase64,
                        contentDescription = post.authorName,
                        fallbackText = post.authorName,
                        shape = CircleShape,
                        modifier = Modifier.size(40.dp)
                    )
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = post.authorName,
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            if (post.authorVerified) {
                                Spacer(Modifier.width(4.dp))
                                Icon(
                                    imageVector = Icons.Filled.Verified,
                                    contentDescription = "Verified",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }
                        Text(
                            text = "${post.authorRole.ifBlank { "Member" }} • ${formatTimestamp(post.createdAt)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                if (!isSelf) {
                    OutlinedButton(
                        onClick = onToggleFollow,
                        shape = RoundedCornerShape(CricSquadMetrics.RadiusChip),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                        border = BorderStroke(
                            0.5.dp,
                            if (isFollowingAuthor) MaterialTheme.colorScheme.outlineVariant else MaterialTheme.colorScheme.primary
                        ),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = if (isFollowingAuthor) MaterialTheme.colorScheme.surfaceContainer else Color.Transparent,
                            contentColor = if (isFollowingAuthor) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.primary
                        ),
                        modifier = Modifier
                            .height(34.dp)
                            .testTag("post_follow_btn_${post.id}")
                    ) {
                        Text(
                            text = if (isFollowingAuthor) "Following" else "Follow",
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                }

                if (isSelf && onDeletePost != null) {
                    IconButton(
                        onClick = onDeletePost,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("post_delete_btn_${post.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.DeleteOutline,
                            contentDescription = "Delete post",
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                } else if (!isSelf && onReportPost != null) {
                    IconButton(
                        onClick = onReportPost,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("post_report_btn_${post.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Flag,
                            contentDescription = "Report post",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            // Media Content
            if (post.postType == "photo") {
                val cleanUrl = MediaUrlValidator.sanitizeHttpUrl(post.mediaUrl)
                if (!post.photoBase64.isNullOrBlank()) {
                    Base64PhotoBox(
                        base64 = post.photoBase64,
                        contentDescription = post.caption.ifBlank { "Cricket photo" },
                        shape = RoundedCornerShape(0.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(1.15f)
                            .clickable { showFullPhoto = true }
                    )
                } else if (cleanUrl.isNotEmpty()) {
                    CloudPhotoTile(
                        photoUrl = cleanUrl,
                        contentDescription = post.caption.ifBlank { "Cricket photo" },
                        cornerRadius = 0.dp,
                        onClick = { showFullPhoto = true },
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(1.15f)
                    )
                }
            } else if (post.postType == "video") {
                val cleanUrl = MediaUrlValidator.sanitizeHttpUrl(post.mediaUrl)
                if (cleanUrl.isNotEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(16f / 9f)
                            .background(Color(0xFF0E1014))
                            .clickable {
                                activeVideo = MatchVideo(
                                    url = cleanUrl,
                                    title = post.caption.ifBlank { "${post.authorName}'s Match Clip" }
                                )
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        val ytId = MediaUrlValidator.extractYouTubeId(cleanUrl)
                        if (ytId != null) {
                            CloudPhotoTile(
                                photoUrl = MediaUrlValidator.youtubeThumbnailUrl(ytId),
                                contentDescription = "Video thumbnail",
                                cornerRadius = 0.dp,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Color(0x55000000))
                        )
                        Surface(
                            color = Color(0xAA000000),
                            shape = CircleShape,
                            border = BorderStroke(0.75.dp, Color.White.copy(alpha = 0.7f)),
                            modifier = Modifier.size(52.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Outlined.PlayCircleOutline,
                                    contentDescription = "Play video",
                                    tint = Color.White,
                                    modifier = Modifier.size(30.dp)
                                )
                            }
                        }
                        Surface(
                            color = Color(0x99000000),
                            shape = RoundedCornerShape(6.dp),
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(10.dp)
                        ) {
                            Text(
                                text = MediaUrlValidator.videoSourceBadge(cleanUrl),
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                }
            }

            // Caption
            if (post.caption.isNotBlank()) {
                Text(
                    text = post.caption,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                )
            }

            HairlineDivider()

            // Action Footer
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onToggleLike,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("post_like_btn_${post.id}")
                    ) {
                        Icon(
                            imageVector = if (isLiked) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                            contentDescription = if (isLiked) "Unlike" else "Like",
                            tint = if (isLiked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(21.dp)
                        )
                    }
                    Text(
                        text = post.likesCount.toString(),
                        style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    Spacer(Modifier.width(12.dp))

                    IconButton(
                        onClick = onOpenComments,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("post_comment_btn_${post.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.ChatBubbleOutline,
                            contentDescription = "Comments",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Text(
                        text = post.commentsCount.toString(),
                        style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                IconButton(
                    onClick = {
                        val shareBody = buildString {
                            append("${post.authorName} on CricSquad:\n")
                            if (post.caption.isNotBlank()) append("${post.caption}\n")
                            if (post.mediaUrl.isNotBlank()) append("${post.mediaUrl}\n")
                            append("https://cricsquad.app")
                        }
                        val intent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_TEXT, shareBody)
                        }
                        runCatching { context.startActivity(Intent.createChooser(intent, "Share Post")) }
                    },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("post_share_btn_${post.id}")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Share,
                        contentDescription = "Share post",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(19.dp)
                    )
                }
            }
        }
    }

    if (showFullPhoto) {
        if (!post.photoBase64.isNullOrBlank()) {
            Base64PhotoLightbox(
                photoBase64 = post.photoBase64,
                caption = post.caption,
                authorName = post.authorName,
                onDismiss = { showFullPhoto = false }
            )
        } else if (post.mediaUrl.isNotBlank()) {
            FullScreenPhotoLightbox(
                photos = listOf(post.mediaUrl),
                initialIndex = 0,
                playerName = post.authorName,
                onDismiss = { showFullPhoto = false }
            )
        }
    }

    activeVideo?.let { video ->
        FullScreenVideoPlayerModal(
            video = video,
            playerName = post.authorName,
            onDismiss = { activeVideo = null }
        )
    }
}

@Composable
private fun Base64PhotoLightbox(
    photoBase64: String,
    caption: String,
    authorName: String,
    onDismiss: () -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black)
        ) {
            Base64PhotoBox(
                base64 = photoBase64,
                contentDescription = caption.ifBlank { "$authorName photo" },
                shape = RoundedCornerShape(0.dp),
                modifier = Modifier
                    .fillMaxSize()
                    .padding(vertical = 56.dp)
            )
            Row(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .background(Color(0x99000000))
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = authorName,
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Outlined.Close, contentDescription = "Close photo", tint = Color.White)
                }
            }
        }
    }
}

@Composable
fun PostCommentsDialog(
    post: Post,
    currentUserId: String,
    commentsFlow: Flow<List<PostComment>>,
    isBusy: Boolean,
    onAddComment: (String, () -> Unit) -> Unit,
    onDeleteComment: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val comments by commentsFlow.collectAsStateWithLifecycle(initialValue = emptyList())
    var commentDraft by remember { mutableStateOf("") }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(CricSquadMetrics.RadiusSheet),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
                .heightIn(max = 560.dp)
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Comments (${comments.size})",
                        style = MaterialTheme.typography.titleMedium
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Outlined.Close, contentDescription = "Close comments")
                    }
                }
                HairlineDivider()

                LazyColumn(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .fillMaxWidth(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (comments.isEmpty()) {
                        item {
                            Text(
                                text = "No comments yet. Start the conversation.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    } else {
                        items(comments, key = { it.id }) { comment ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.Top
                            ) {
                                PlayerAvatarImage(
                                    photoUrl = null,
                                    photoBase64 = comment.authorPhotoBase64,
                                    contentDescription = comment.authorName,
                                    fallbackText = comment.authorName,
                                    shape = CircleShape,
                                    modifier = Modifier.size(32.dp)
                                )
                                Spacer(Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = comment.authorName,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = comment.text,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = formatTimestamp(comment.createdAt),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                if (comment.authorId == currentUserId || post.authorId == currentUserId) {
                                    IconButton(
                                        onClick = { onDeleteComment(comment.id) },
                                        enabled = !isBusy
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.DeleteOutline,
                                            contentDescription = "Delete comment",
                                            tint = MaterialTheme.colorScheme.error,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                HairlineDivider()
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = commentDraft,
                        onValueChange = { commentDraft = it.take(500) },
                        placeholder = { Text("Add a comment...") },
                        singleLine = true,
                        shape = RoundedCornerShape(CricSquadMetrics.RadiusControl),
                        colors = luxuryTextFieldColors(),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("comment_input_field")
                    )
                    IconButton(
                        onClick = {
                            if (commentDraft.trim().isNotEmpty()) {
                                onAddComment(commentDraft) { commentDraft = "" }
                            }
                        },
                        enabled = !isBusy && commentDraft.trim().isNotEmpty(),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("comment_send_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Send,
                            contentDescription = "Post comment",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun FollowersFollowingDialog(
    title: String,
    isFollowersList: Boolean,
    recordsFlow: Flow<List<FollowRecord>>,
    currentUserId: String,
    myFollowingIds: Set<String>,
    onToggleFollow: (userId: String, name: String, username: String, photoBase64: String?) -> Unit,
    onOpenProfile: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val records by recordsFlow.collectAsStateWithLifecycle(initialValue = emptyList())

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(CricSquadMetrics.RadiusSheet),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
                .heightIn(max = 540.dp)
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "$title (${records.size})",
                        style = MaterialTheme.typography.titleMedium
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Outlined.Close, contentDescription = "Close list")
                    }
                }
                HairlineDivider()

                LazyColumn(
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (records.isEmpty()) {
                        item {
                            EmptyStateCard(
                                icon = Icons.Outlined.PeopleOutline,
                                title = "No $title Yet",
                                message = if (isFollowersList) {
                                    "Players who follow this profile will appear here."
                                } else {
                                    "Accounts followed by this profile will appear here."
                                }
                            )
                        }
                    } else {
                        items(records, key = { it.id }) { rec ->
                            val personUid = if (isFollowersList) rec.followerId else rec.followingId
                            val personName = if (isFollowersList) rec.followerName else rec.followingName
                            val personHandle = if (isFollowersList) rec.followerUsername else rec.followingUsername
                            val personPhoto = if (isFollowersList) rec.followerPhotoBase64 else rec.followingPhotoBase64
                            val isFollowed = personUid in myFollowingIds

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        onDismiss()
                                        onOpenProfile(personUid)
                                    }
                                    .padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                PlayerAvatarImage(
                                    photoUrl = null,
                                    photoBase64 = personPhoto,
                                    contentDescription = personName,
                                    fallbackText = personName,
                                    shape = CircleShape,
                                    modifier = Modifier.size(42.dp)
                                )
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = personName,
                                        style = MaterialTheme.typography.titleSmall,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (personHandle.isNotBlank()) {
                                        Text(
                                            text = personHandle,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                if (personUid != currentUserId) {
                                    OutlinedButton(
                                        onClick = { onToggleFollow(personUid, personName, personHandle, personPhoto) },
                                        shape = RoundedCornerShape(CricSquadMetrics.RadiusChip),
                                        border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant),
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                                        modifier = Modifier.height(34.dp)
                                    ) {
                                        Text(
                                            text = if (isFollowed) "Following" else "Follow",
                                            style = MaterialTheme.typography.labelMedium
                                        )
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
