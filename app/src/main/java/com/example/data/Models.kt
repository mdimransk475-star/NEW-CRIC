package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

object CricSquadConstants {
    const val BOOTSTRAPPED_ADMIN_EMAIL = "jeetkhan475@gmail.com"
    const val REFERRAL_REWARD_INR = 100
    const val MIN_WITHDRAWAL_INR = 100

    val PLAYING_ROLES = listOf("Batsman", "Bowler", "All-Rounder", "Wicketkeeper")
    val DESIGNATIONS = listOf("Captain", "Vice Captain", "Senior Player", "Junior Player")
    val BATTING_STYLES = listOf("Right-hand Bat", "Left-hand Bat")
    val BOWLING_STYLES = listOf(
        "None",
        "Right-arm Fast",
        "Right-arm Medium",
        "Left-arm Fast",
        "Left-arm Medium",
        "Off-break",
        "Leg-break",
        "Left-arm Orthodox",
        "Left-arm Wrist Spin"
    )
    val MATCH_FORMATS = listOf("Tennis Ball", "Leather Ball", "T10", "T20", "One-Day", "Multi-Day")
    val AVAILABILITY_STATUSES = listOf("Available", "Busy", "Unavailable")
    val STORE_CATEGORIES = listOf(
        "Cricket Bats",
        "Tennis Balls",
        "Leather Balls",
        "Cricket Gloves",
        "Batting Pads",
        "Helmets",
        "Cricket Shoes",
        "Cricket Kits",
        "Accessories"
    )
    val ORDER_STAGES = listOf(
        "Order Placed",
        "Confirmed",
        "Packed",
        "Shipped",
        "Out for Delivery",
        "Delivered"
    )
    val ALL_ORDER_STATUSES = ORDER_STAGES + "Cancelled"
    val ANNOUNCEMENT_PRIORITIES = listOf("Normal", "Important", "Tournament")
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val uid: String = "",
    val fullName: String = "",
    val email: String = "",
    val phone: String = "",
    val whatsapp: String = "",
    val district: String = "",
    val townVillage: String = "",
    val role: String = "customer",
    val suspended: Boolean = false,
    val referralCode: String = "",
    val referredByCode: String? = null,
    val referredByUid: String? = null,
    val onboardingCompleted: Boolean = false,
    val photoBase64: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class MatchVideo(
    val url: String = "",
    val title: String = "",
    val duration: String = ""
)

@Keep
@IgnoreExtraProperties
data class PlayerProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val fullName: String = "",
    val photoUrl: String = "",
    val photoBase64: String? = null,
    val galleryPhotos: List<String> = emptyList(),
    val matchVideos: List<MatchVideo> = emptyList(),
    val age: Int = 18,
    val district: String = "",
    val townVillage: String = "",
    val allowPhoneCall: Boolean = true,
    val allowWhatsApp: Boolean = true,
    val publicPhone: String = "",
    val publicWhatsApp: String = "",
    val playingRole: String = "Batsman",
    val designation: String = "Senior Player",
    val battingStyle: String = "Right-hand Bat",
    val bowlingStyle: String = "None",
    val yearsExperience: Int = 1,
    val achievements: String = "",
    val availabilityNotes: String = "",
    val preferredFormats: List<String> = listOf("Tennis Ball"),
    val bookingCharge: Int = 0,
    val showBookingCharge: Boolean = false,
    val availabilityStatus: String = "Available",
    val approvalStatus: String = "pending",
    val rejectionReason: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val validGalleryPhotos: List<String>
        get() = galleryPhotos.map { MediaUrlValidator.sanitizeHttpUrl(it) }.filter { it.isNotEmpty() }

    val validMatchVideos: List<MatchVideo>
        get() = matchVideos.mapNotNull { video ->
            val cleanUrl = MediaUrlValidator.sanitizeHttpUrl(video.url)
            if (cleanUrl.isNotEmpty()) video.copy(url = cleanUrl) else null
        }

    val resolvedPhotoUrl: String
        get() = MediaUrlValidator.sanitizeHttpUrl(photoUrl)
}

@Keep
@IgnoreExtraProperties
data class Booking(
    @DocumentId val id: String = "",
    val requesterId: String = "",
    val requesterName: String = "",
    val requesterPhone: String = "",
    val playerId: String = "",
    val playerName: String = "",
    val playerRole: String = "",
    val participantUids: List<String> = emptyList(),
    val matchDate: String = "",
    val matchTime: String = "",
    val venueLocation: String = "",
    val matchFormat: String = "T20",
    val offeredFee: Int = 0,
    val matchNotes: String = "",
    val status: String = "Pending",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Referral(
    @DocumentId val id: String = "",
    val referrerUid: String = "",
    val referredUserId: String = "",
    val referredUserName: String = "",
    val referralCode: String = "",
    val status: String = "Registered",
    val rewardAmount: Int = CricSquadConstants.REFERRAL_REWARD_INR,
    val rewardCredited: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Wallet(
    @DocumentId val id: String = "",
    val userId: String = "",
    val balance: Int = 0,
    val totalEarned: Int = 0,
    val totalWithdrawn: Int = 0,
    val pendingWithdrawal: Int = 0,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class WalletTransaction(
    @DocumentId val id: String = "",
    val userId: String = "",
    val type: String = "Referral Bonus",
    val amount: Int = 0,
    val direction: String = "credit",
    val description: String = "",
    val referenceId: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class WithdrawalRequest(
    @DocumentId val id: String = "",
    val userId: String = "",
    val userName: String = "",
    val amount: Int = 0,
    val method: String = "UPI",
    val upiId: String? = null,
    val bankAccountName: String? = null,
    val bankAccountNumber: String? = null,
    val bankIfsc: String? = null,
    val status: String = "Pending",
    val payoutReferenceId: String? = null,
    val adminNote: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Product(
    @DocumentId val id: String = "",
    val name: String = "",
    val category: String = "Cricket Bats",
    val description: String = "",
    val specifications: String = "",
    val regularPrice: Int = 0,
    val discountedPrice: Int = 0,
    val stock: Int = 0,
    val photosBase64: List<String> = emptyList(),
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val discountPercent: Int
        get() = if (regularPrice > 0 && discountedPrice < regularPrice) {
            (((regularPrice - discountedPrice) * 100.0) / regularPrice).toInt()
        } else 0
}

@Keep
@IgnoreExtraProperties
data class OrderItem(
    val productId: String = "",
    val productName: String = "",
    val category: String = "",
    val quantity: Int = 1,
    val regularPrice: Int = 0,
    val discountedPrice: Int = 0,
    val photoBase64: String = ""
)

@Keep
@IgnoreExtraProperties
data class Order(
    @DocumentId val id: String = "",
    val userId: String = "",
    val customerName: String = "",
    val customerPhone: String = "",
    val district: String = "",
    val townVillage: String = "",
    val pinCode: String = "",
    val addressLine: String = "",
    val paymentMethod: String = "Cash on Delivery",
    val upiTransactionId: String? = null,
    val items: List<OrderItem> = emptyList(),
    val subtotal: Int = 0,
    val totalSavings: Int = 0,
    val totalAmount: Int = 0,
    val status: String = "Order Placed",
    val trackingNote: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AppNotification(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val message: String = "",
    val category: String = "system",
    val read: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Announcement(
    @DocumentId val id: String = "",
    val title: String = "",
    val body: String = "",
    val priority: String = "Normal",
    val active: Boolean = true,
    val authorUid: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SupportReport(
    @DocumentId val id: String = "",
    val reporterId: String = "",
    val reporterName: String = "",
    val targetType: String = "Support",
    val targetId: String? = null,
    val subject: String = "",
    val details: String = "",
    val status: String = "Open",
    val adminResponse: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

data class CartItem(
    val productId: String,
    val productName: String,
    val category: String,
    val regularPrice: Int,
    val discountedPrice: Int,
    val stock: Int,
    val quantity: Int,
    val photoBase64: String = ""
)

@Keep
@IgnoreExtraProperties
data class UserSummary(
    @DocumentId val id: String = "",
    val userId: String = "",
    val fullName: String = "",
    val username: String = "",
    val photoUrl: String = "",
    val photoBase64: String? = null,
    val role: String = "customer",
    val playingRole: String = "",
    val district: String = "",
    val townVillage: String = "",
    val verifiedPlayer: Boolean = false,
    val followersCount: Int = 0,
    val followingCount: Int = 0,
    val postsCount: Int = 0,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FollowRecord(
    @DocumentId val id: String = "",
    val followerId: String = "",
    val followingId: String = "",
    val followerName: String = "",
    val followerUsername: String = "",
    val followerPhotoBase64: String? = null,
    val followingName: String = "",
    val followingUsername: String = "",
    val followingPhotoBase64: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Post(
    @DocumentId val id: String = "",
    val authorId: String = "",
    val authorName: String = "",
    val authorUsername: String = "",
    val authorRole: String = "",
    val authorPhotoUrl: String = "",
    val authorPhotoBase64: String? = null,
    val authorVerified: Boolean = false,
    val postType: String = "text",
    val caption: String = "",
    val mediaUrl: String = "",
    val photoBase64: String? = null,
    val likesCount: Int = 0,
    val commentsCount: Int = 0,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PostLike(
    @DocumentId val id: String = "",
    val userId: String = "",
    val userName: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PostComment(
    @DocumentId val id: String = "",
    val postId: String = "",
    val authorId: String = "",
    val authorName: String = "",
    val authorPhotoBase64: String? = null,
    val text: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Story(
    @DocumentId val id: String = "",
    val authorId: String = "",
    val authorName: String = "",
    val authorUsername: String = "",
    val authorPhotoUrl: String = "",
    val authorPhotoBase64: String? = null,
    val authorVerified: Boolean = false,
    val storyType: String = "text",
    val textContent: String = "",
    val caption: String = "",
    val mediaUrl: String = "",
    val photoBase64: String? = null,
    val backgroundTone: String = "emerald",
    val viewsCount: Int = 0,
    val expiresAt: Timestamp? = null,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class StoryView(
    @DocumentId val id: String = "",
    val viewerId: String = "",
    val viewerName: String = "",
    val viewerPhotoBase64: String? = null,
    @ServerTimestamp val viewedAt: Timestamp? = null
)

fun buildCricSquadHandle(fullName: String, uid: String): String {
    val slug = fullName.lowercase()
        .replace(Regex("[^a-z0-9]+"), "_")
        .trim('_')
        .take(18)
        .ifBlank { "cricketer" }
    val suffix = uid.filter { it.isLetterOrDigit() }.lowercase().take(4).ifBlank { "01" }
    return "@${slug}_$suffix".take(32)
}
