package com.example.data

import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.Date

class SocialRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    private fun <T> Flow<T>.logFirestoreErrors(
        operationType: OperationType,
        path: String,
        expectedUid: String
    ): Flow<T> = catch { error ->
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == expectedUid) {
            handleFirestoreError(exceptionToLog, operationType, path)
        }
        throw error
    }

    // --- REALTIME STREAMS ---

    fun observeAllUserSummaries(): Flow<List<UserSummary>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("user_summaries").snapshots()
                .map { snap ->
                    snap.toObjects(UserSummary::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .logFirestoreErrors(OperationType.LIST, "user_summaries", uid)
        )
    }

    fun observeMyFollowingIds(userId: String): Flow<Set<String>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("follows")
                .whereEqualTo("followerId", userId)
                .snapshots()
                .map { snap ->
                    snap.documents.mapNotNull { it.getString("followingId") }.toSet()
                }
                .logFirestoreErrors(OperationType.LIST, "follows", uid)
        )
    }

    fun observeFollowers(targetUserId: String): Flow<List<FollowRecord>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("follows")
                .whereEqualTo("followingId", targetUserId)
                .snapshots()
                .map { snap ->
                    snap.toObjects(FollowRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .logFirestoreErrors(OperationType.LIST, "follows", uid)
        )
    }

    fun observeFollowing(targetUserId: String): Flow<List<FollowRecord>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("follows")
                .whereEqualTo("followerId", targetUserId)
                .snapshots()
                .map { snap ->
                    snap.toObjects(FollowRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .logFirestoreErrors(OperationType.LIST, "follows", uid)
        )
    }

    fun observeAllPosts(): Flow<List<Post>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("posts").snapshots()
                .map { snap ->
                    snap.toObjects(Post::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .logFirestoreErrors(OperationType.LIST, "posts", uid)
        )
    }

    fun observePostsByAuthor(authorId: String): Flow<List<Post>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("posts")
                .whereEqualTo("authorId", authorId)
                .snapshots()
                .map { snap ->
                    snap.toObjects(Post::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .logFirestoreErrors(OperationType.LIST, "posts", uid)
        )
    }

    fun observePostComments(postId: String): Flow<List<PostComment>> = flow {
        val uid = requireUserId()
        val path = "posts/$postId/comments"
        emitAll(
            db.collection("posts").document(postId).collection("comments").snapshots()
                .map { snap ->
                    snap.toObjects(PostComment::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.createdAt?.seconds ?: Long.MAX_VALUE }
                }
                .logFirestoreErrors(OperationType.LIST, path, uid)
        )
    }

    fun observeIsPostLikedByUser(postId: String, userId: String): Flow<Boolean> = flow {
        val uid = requireUserId()
        val path = "posts/$postId/likes/$userId"
        emitAll(
            db.collection("posts").document(postId).collection("likes").document(userId)
                .snapshots()
                .map { it.exists() }
                .logFirestoreErrors(OperationType.GET, path, uid)
        )
    }

    fun observeActiveStories(): Flow<List<Story>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("stories")
                .whereGreaterThan("expiresAt", Timestamp.now())
                .snapshots()
                .map { snap ->
                    val nowMillis = System.currentTimeMillis()
                    snap.toObjects(Story::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .filter { story ->
                            val expMillis = story.expiresAt?.toDate()?.time ?: 0L
                            expMillis > nowMillis
                        }
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .logFirestoreErrors(OperationType.LIST, "stories", uid)
        )
    }

    fun observeAllStoriesForAdmin(): Flow<List<Story>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("stories").snapshots()
                .map { snap ->
                    snap.toObjects(Story::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .logFirestoreErrors(OperationType.LIST, "stories", uid)
        )
    }

    fun observeStoryViews(storyId: String): Flow<List<StoryView>> = flow {
        val uid = requireUserId()
        val path = "stories/$storyId/views"
        emitAll(
            db.collection("stories").document(storyId).collection("views").snapshots()
                .map { snap ->
                    snap.toObjects(StoryView::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.viewedAt?.seconds ?: 0L }
                }
                .logFirestoreErrors(OperationType.LIST, path, uid)
        )
    }

    // --- FOLLOW / UNFOLLOW ---

    suspend fun toggleFollow(
        currentUser: UserProfile,
        myPlayer: PlayerProfile?,
        targetUserId: String,
        targetName: String,
        targetUsername: String,
        targetPhotoBase64: String?
    ): Result<Boolean> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        if (uid == targetUserId) {
            return Result.failure(IllegalArgumentException("You cannot follow yourself."))
        }
        val followId = "${uid}_${targetUserId}"
        val followRef = db.collection("follows").document(followId)
        val mySummaryRef = db.collection("user_summaries").document(uid)
        val targetSummaryRef = db.collection("user_summaries").document(targetUserId)

        return try {
            val followSnap = followRef.get().await()
            val mySummarySnap = mySummaryRef.get().await()
            val targetSummarySnap = targetSummaryRef.get().await()
            val batch = db.batch()
            val nowFollowed: Boolean

            if (followSnap.exists()) {
                nowFollowed = false
                batch.delete(followRef)
                if (mySummarySnap.exists()) {
                    val curFollowing = (mySummarySnap.getLong("followingCount") ?: 0L).toInt()
                    batch.update(
                        mySummaryRef,
                        mapOf(
                            "followingCount" to (curFollowing - 1).coerceAtLeast(0),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
                if (targetSummarySnap.exists()) {
                    val curFollowers = (targetSummarySnap.getLong("followersCount") ?: 0L).toInt()
                    if (curFollowers > 0) {
                        batch.update(
                            targetSummaryRef,
                            mapOf(
                                "followersCount" to (curFollowers - 1),
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                    }
                }
            } else {
                nowFollowed = true
                val myPhoto = myPlayer?.photoBase64 ?: currentUser.photoBase64
                val payload = mutableMapOf<String, Any?>(
                    "followerId" to uid,
                    "followingId" to targetUserId,
                    "followerName" to currentUser.fullName.ifBlank { "CricSquad Member" }.take(100),
                    "followerUsername" to buildCricSquadHandle(currentUser.fullName, uid),
                    "followerPhotoBase64" to myPhoto?.takeIf { it.isNotBlank() },
                    "followingName" to targetName.ifBlank { "Cricketer" }.take(100),
                    "followingUsername" to targetUsername.ifBlank { buildCricSquadHandle(targetName, targetUserId) },
                    "followingPhotoBase64" to targetPhotoBase64?.takeIf { it.isNotBlank() },
                    "createdAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null } as Map<String, Any>
                batch.set(followRef, payload)

                if (mySummarySnap.exists()) {
                    val curFollowing = (mySummarySnap.getLong("followingCount") ?: 0L).toInt()
                    batch.update(
                        mySummaryRef,
                        mapOf(
                            "followingCount" to (curFollowing + 1),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
                if (targetSummarySnap.exists()) {
                    val curFollowers = (targetSummarySnap.getLong("followersCount") ?: 0L).toInt()
                    batch.update(
                        targetSummaryRef,
                        mapOf(
                            "followersCount" to (curFollowers + 1),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
            }
            batch.commit().await()
            Result.success(nowFollowed)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, followRef.path)
            Result.failure(e)
        }
    }

    // --- POSTS, LIKES & COMMENTS ---

    suspend fun createPost(
        currentUser: UserProfile,
        myPlayer: PlayerProfile?,
        postType: String,
        caption: String,
        mediaUrl: String,
        photoBase64: String?
    ): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val cleanCaption = caption.trim().take(1500)
        val cleanUrl = if (mediaUrl.isBlank()) "" else {
            MediaUrlValidator.sanitizeHttpUrl(mediaUrl).ifEmpty {
                return Result.failure(IllegalArgumentException("Enter a valid https:// or http:// media link."))
            }
        }
        val cleanPhotoB64 = photoBase64?.takeIf { it.isNotBlank() }

        when (postType) {
            "text" -> if (cleanCaption.isEmpty()) return Result.failure(IllegalArgumentException("Write something to share with the squad."))
            "photo" -> if (cleanPhotoB64 == null && cleanUrl.isEmpty()) {
                return Result.failure(IllegalArgumentException("Pick a photo or paste a direct image URL."))
            }
            "video" -> if (cleanUrl.isEmpty()) {
                return Result.failure(IllegalArgumentException("Paste a valid MP4, Cloudinary, or YouTube video link."))
            }
            else -> return Result.failure(IllegalArgumentException("Unsupported post type."))
        }

        val postRef = db.collection("posts").document()
        val summaryRef = db.collection("user_summaries").document(uid)

        return try {
            val summarySnap = summaryRef.get().await()
            val batch = db.batch()
            val displayName = (myPlayer?.fullName?.ifBlank { currentUser.fullName } ?: currentUser.fullName)
                .ifBlank { "Cricketer" }.take(100)
            val authorPhotoUrl = myPlayer?.resolvedPhotoUrl.orEmpty()
            val authorPhotoB64 = myPlayer?.photoBase64 ?: currentUser.photoBase64

            val payload = mutableMapOf<String, Any?>(
                "authorId" to uid,
                "authorName" to displayName,
                "authorUsername" to buildCricSquadHandle(displayName, uid),
                "authorRole" to (myPlayer?.playingRole ?: currentUser.role.replaceFirstChar { it.uppercase() }).take(40),
                "authorPhotoUrl" to authorPhotoUrl.takeIf { it.isNotEmpty() },
                "authorPhotoBase64" to authorPhotoB64?.takeIf { it.isNotBlank() },
                "authorVerified" to (myPlayer?.approvalStatus == "approved"),
                "postType" to postType,
                "caption" to cleanCaption,
                "mediaUrl" to cleanUrl.takeIf { it.isNotEmpty() },
                "photoBase64" to cleanPhotoB64,
                "likesCount" to 0,
                "commentsCount" to 0,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null } as Map<String, Any>

            batch.set(postRef, payload)
            if (summarySnap.exists()) {
                val curPosts = (summarySnap.getLong("postsCount") ?: 0L).toInt()
                batch.update(
                    summaryRef,
                    mapOf(
                        "postsCount" to (curPosts + 1),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, postRef.path)
            Result.failure(e)
        }
    }

    suspend fun deletePost(post: Post): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val postRef = db.collection("posts").document(post.id)
        val summaryRef = db.collection("user_summaries").document(post.authorId)
        return try {
            val summarySnap = if (post.authorId == uid) summaryRef.get().await() else null
            val batch = db.batch()
            batch.delete(postRef)
            if (summarySnap != null && summarySnap.exists()) {
                val cur = (summarySnap.getLong("postsCount") ?: 0L).toInt()
                batch.update(
                    summaryRef,
                    mapOf(
                        "postsCount" to (cur - 1).coerceAtLeast(0),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, postRef.path)
            Result.failure(e)
        }
    }

    suspend fun togglePostLike(postId: String, currentUser: UserProfile): Result<Boolean> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val postRef = db.collection("posts").document(postId)
        val likeRef = postRef.collection("likes").document(uid)
        return try {
            val postSnap = postRef.get().await()
            if (!postSnap.exists()) return Result.failure(IllegalStateException("Post not found."))
            val likeSnap = likeRef.get().await()
            val curLikes = (postSnap.getLong("likesCount") ?: 0L).toInt()
            val batch = db.batch()
            val likedNow: Boolean
            if (likeSnap.exists()) {
                likedNow = false
                batch.delete(likeRef)
                if (curLikes > 0) {
                    batch.update(
                        postRef,
                        mapOf(
                            "likesCount" to (curLikes - 1),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
            } else {
                likedNow = true
                batch.set(
                    likeRef,
                    mapOf(
                        "userId" to uid,
                        "userName" to currentUser.fullName.ifBlank { "Member" }.take(100),
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
                batch.update(
                    postRef,
                    mapOf(
                        "likesCount" to (curLikes + 1),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
            Result.success(likedNow)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, likeRef.path)
            Result.failure(e)
        }
    }

    suspend fun addComment(
        postId: String,
        currentUser: UserProfile,
        myPlayer: PlayerProfile?,
        text: String
    ): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val cleanText = text.trim().take(500)
        if (cleanText.isEmpty()) return Result.failure(IllegalArgumentException("Enter a comment."))
        val postRef = db.collection("posts").document(postId)
        val commentRef = postRef.collection("comments").document()
        return try {
            val postSnap = postRef.get().await()
            if (!postSnap.exists()) return Result.failure(IllegalStateException("Post no longer exists."))
            val curComments = (postSnap.getLong("commentsCount") ?: 0L).toInt()
            val authorName = (myPlayer?.fullName?.ifBlank { currentUser.fullName } ?: currentUser.fullName)
                .ifBlank { "Member" }.take(100)
            val authorPhoto = myPlayer?.photoBase64 ?: currentUser.photoBase64

            val payload = mutableMapOf<String, Any?>(
                "postId" to postId,
                "authorId" to uid,
                "authorName" to authorName,
                "authorPhotoBase64" to authorPhoto?.takeIf { it.isNotBlank() },
                "text" to cleanText,
                "createdAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null } as Map<String, Any>

            val batch = db.batch()
            batch.set(commentRef, payload)
            batch.update(
                postRef,
                mapOf(
                    "commentsCount" to (curComments + 1),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, commentRef.path)
            Result.failure(e)
        }
    }

    suspend fun deleteComment(postId: String, commentId: String): Result<Unit> {
        val postRef = db.collection("posts").document(postId)
        val commentRef = postRef.collection("comments").document(commentId)
        return try {
            requireUserId()
            val postSnap = postRef.get().await()
            val curComments = (postSnap.getLong("commentsCount") ?: 0L).toInt()
            val batch = db.batch()
            batch.delete(commentRef)
            if (postSnap.exists() && curComments > 0) {
                batch.update(
                    postRef,
                    mapOf(
                        "commentsCount" to (curComments - 1),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, commentRef.path)
            Result.failure(e)
        }
    }

    // --- STORIES / STATUS (24H EXPIRY) ---

    suspend fun createStory(
        currentUser: UserProfile,
        myPlayer: PlayerProfile?,
        storyType: String,
        textContent: String,
        caption: String,
        mediaUrl: String,
        photoBase64: String?,
        backgroundTone: String
    ): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val cleanText = textContent.trim().take(400)
        val cleanCaption = caption.trim().take(240)
        val cleanUrl = if (mediaUrl.isBlank()) "" else {
            MediaUrlValidator.sanitizeHttpUrl(mediaUrl).ifEmpty {
                return Result.failure(IllegalArgumentException("Enter a valid https:// or http:// media link."))
            }
        }
        val cleanPhotoB64 = photoBase64?.takeIf { it.isNotBlank() }

        when (storyType) {
            "text" -> if (cleanText.isEmpty()) return Result.failure(IllegalArgumentException("Enter text for your status update."))
            "photo" -> if (cleanPhotoB64 == null && cleanUrl.isEmpty()) {
                return Result.failure(IllegalArgumentException("Choose a photo or paste a direct image URL."))
            }
            "video" -> if (cleanUrl.isEmpty()) {
                return Result.failure(IllegalArgumentException("Paste a valid video URL for your story."))
            }
            else -> return Result.failure(IllegalArgumentException("Unsupported story type."))
        }

        val storyRef = db.collection("stories").document()
        val displayName = (myPlayer?.fullName?.ifBlank { currentUser.fullName } ?: currentUser.fullName)
            .ifBlank { "Cricketer" }.take(100)
        val expiresAt = Timestamp(Date(System.currentTimeMillis() + 24L * 60L * 60L * 1000L))
        val safeTone = if (backgroundTone in listOf("emerald", "charcoal", "slate", "sand")) backgroundTone else "emerald"

        return try {
            val payload = mutableMapOf<String, Any?>(
                "authorId" to uid,
                "authorName" to displayName,
                "authorUsername" to buildCricSquadHandle(displayName, uid),
                "authorPhotoUrl" to myPlayer?.resolvedPhotoUrl?.takeIf { it.isNotEmpty() },
                "authorPhotoBase64" to (myPlayer?.photoBase64 ?: currentUser.photoBase64)?.takeIf { it.isNotBlank() },
                "authorVerified" to (myPlayer?.approvalStatus == "approved"),
                "storyType" to storyType,
                "textContent" to cleanText.takeIf { it.isNotEmpty() },
                "caption" to cleanCaption.takeIf { it.isNotEmpty() },
                "mediaUrl" to cleanUrl.takeIf { it.isNotEmpty() },
                "photoBase64" to cleanPhotoB64,
                "backgroundTone" to safeTone,
                "viewsCount" to 0,
                "expiresAt" to expiresAt,
                "createdAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null } as Map<String, Any>

            storyRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, storyRef.path)
            Result.failure(e)
        }
    }

    suspend fun deleteStory(storyId: String): Result<Unit> {
        val path = "stories/$storyId"
        return try {
            requireUserId()
            db.collection("stories").document(storyId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun recordStoryView(
        story: Story,
        currentUser: UserProfile,
        myPlayer: PlayerProfile?
    ) {
        val uid = auth.currentUser?.uid ?: return
        if (story.authorId == uid) return
        val storyRef = db.collection("stories").document(story.id)
        val viewRef = storyRef.collection("views").document(uid)
        try {
            val viewSnap = viewRef.get().await()
            if (viewSnap.exists()) return
            val storySnap = storyRef.get().await()
            if (!storySnap.exists()) return
            val curViews = (storySnap.getLong("viewsCount") ?: 0L).toInt()
            val viewerName = (myPlayer?.fullName?.ifBlank { currentUser.fullName } ?: currentUser.fullName)
                .ifBlank { "Member" }.take(100)
            val viewerPhoto = (myPlayer?.photoBase64 ?: currentUser.photoBase64)?.takeIf { it.isNotBlank() }

            val batch = db.batch()
            val viewPayload = mutableMapOf<String, Any?>(
                "viewerId" to uid,
                "viewerName" to viewerName,
                "viewerPhotoBase64" to viewerPhoto,
                "viewedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null } as Map<String, Any>
            batch.set(viewRef, viewPayload)
            batch.update(storyRef, mapOf("viewsCount" to (curViews + 1)))
            batch.commit().await()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            // Non-fatal if story expired mid-view
        }
    }
}
