package com.example.ui.social

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DynamicFeed
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.FollowRecord
import com.example.data.Post
import com.example.data.PostComment
import com.example.data.UserSummary
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.HairlineDivider
import com.example.ui.components.PlayerAvatarImage
import com.example.ui.players.ProfileStatColumn
import com.example.ui.theme.CricSquadMetrics
import kotlinx.coroutines.flow.Flow

@Composable
fun MemberSocialProfileDialog(
    summary: UserSummary,
    currentUserId: String,
    isFollowing: Boolean,
    myFollowingIds: Set<String>,
    authorPosts: List<Post>,
    followersFlow: Flow<List<FollowRecord>>,
    followingFlow: Flow<List<FollowRecord>>,
    observeIsPostLiked: (String) -> Flow<Boolean>,
    observePostComments: (String) -> Flow<List<PostComment>>,
    isBusy: Boolean,
    onToggleFollow: () -> Unit,
    onToggleFollowPerson: (uid: String, name: String, username: String, photoBase64: String?) -> Unit,
    onOpenOtherProfile: (String) -> Unit,
    onTogglePostLike: (Post) -> Unit,
    onAddPostComment: (Post, String, () -> Unit) -> Unit,
    onDeletePostComment: (Post, String) -> Unit,
    onDeletePost: (String) -> Unit,
    onReportPost: (Post) -> Unit,
    onDismiss: () -> Unit
) {
    val isSelf = summary.userId == currentUserId
    val followers by followersFlow.collectAsStateWithLifecycle(initialValue = emptyList())
    val following by followingFlow.collectAsStateWithLifecycle(initialValue = emptyList())
    val followersCount = maxOf(followers.size, summary.followersCount)
    val followingCount = maxOf(following.size, summary.followingCount)

    var showFollowListType by remember { mutableStateOf<Boolean?>(null) }
    var commentTargetPost by remember { mutableStateOf<Post?>(null) }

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
                .padding(14.dp)
                .heightIn(max = 640.dp)
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Text(
                            text = summary.username.ifBlank { summary.fullName },
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (summary.verifiedPlayer) {
                            Spacer(Modifier.width(5.dp))
                            Icon(
                                imageVector = Icons.Filled.Verified,
                                contentDescription = "Verified",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Outlined.Close, contentDescription = "Close member profile")
                    }
                }
                HairlineDivider()

                LazyColumn(
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            PlayerAvatarImage(
                                photoUrl = null,
                                photoBase64 = summary.photoBase64,
                                contentDescription = summary.fullName,
                                fallbackText = summary.fullName,
                                shape = CircleShape,
                                modifier = Modifier.size(68.dp)
                            )
                            Spacer(Modifier.width(14.dp))
                            Row(
                                modifier = Modifier.weight(1f),
                                horizontalArrangement = Arrangement.SpaceEvenly
                            ) {
                                ProfileStatColumn(
                                    value = authorPosts.size.toString(),
                                    label = "Posts",
                                    testTag = "member_stat_posts"
                                )
                                ProfileStatColumn(
                                    value = followersCount.toString(),
                                    label = "Followers",
                                    testTag = "member_stat_followers",
                                    onClick = { showFollowListType = true }
                                )
                                ProfileStatColumn(
                                    value = followingCount.toString(),
                                    label = "Following",
                                    testTag = "member_stat_following",
                                    onClick = { showFollowListType = false }
                                )
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = summary.fullName,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        if (summary.district.isNotBlank() || summary.townVillage.isNotBlank()) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(top = 2.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.LocationOn,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = listOf(summary.townVillage, summary.district)
                                        .filter { it.isNotBlank() }
                                        .joinToString(", "),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        if (!isSelf) {
                            Spacer(Modifier.height(12.dp))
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
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(40.dp)
                                    .testTag("member_follow_btn")
                            ) {
                                Text(if (isFollowing) "Following" else "Follow")
                            }
                        }
                    }

                    item { HairlineDivider() }

                    if (authorPosts.isEmpty()) {
                        item {
                            EmptyStateCard(
                                icon = Icons.Outlined.DynamicFeed,
                                title = "No Posts Yet",
                                message = "${summary.fullName} hasn't shared any posts yet."
                            )
                        }
                    } else {
                        items(authorPosts, key = { it.id }) { post ->
                            SocialPostCard(
                                post = post,
                                currentUserId = currentUserId,
                                isFollowingAuthor = isFollowing,
                                isLikedFlow = observeIsPostLiked(post.id),
                                onOpenAuthorProfile = {},
                                onToggleFollow = onToggleFollow,
                                onToggleLike = { onTogglePostLike(post) },
                                onOpenComments = { commentTargetPost = post },
                                onDeletePost = if (isSelf) { { onDeletePost(post.id) } } else null,
                                onReportPost = if (!isSelf) { { onReportPost(post) } } else null
                            )
                        }
                    }
                }
            }
        }
    }

    showFollowListType?.let { isFollowers ->
        FollowersFollowingDialog(
            title = if (isFollowers) "Followers" else "Following",
            isFollowersList = isFollowers,
            recordsFlow = if (isFollowers) followersFlow else followingFlow,
            currentUserId = currentUserId,
            myFollowingIds = myFollowingIds,
            onToggleFollow = onToggleFollowPerson,
            onOpenProfile = { targetId ->
                onDismiss()
                onOpenOtherProfile(targetId)
            },
            onDismiss = { showFollowListType = null }
        )
    }

    commentTargetPost?.let { post ->
        val latest = authorPosts.find { it.id == post.id } ?: post
        PostCommentsDialog(
            post = latest,
            currentUserId = currentUserId,
            commentsFlow = observePostComments(post.id),
            isBusy = isBusy,
            onAddComment = { text, onDone -> onAddPostComment(latest, text, onDone) },
            onDeleteComment = { cid -> onDeletePostComment(latest, cid) },
            onDismiss = { commentTargetPost = null }
        )
    }
}
