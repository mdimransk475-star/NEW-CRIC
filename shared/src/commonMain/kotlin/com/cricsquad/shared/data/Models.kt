package com.cricsquad.shared.data

import dev.gitlive.firebase.firestore.Timestamp
import kotlinx.serialization.Serializable

object CricSquadConstants {
    const val BOOTSTRAPPED_ADMIN_EMAIL = "jeetkhan475@gmail.com"
    const val FIRESTORE_DATABASE_ID = "ai-studio-android-cricketa-c31f8204-309b-4972-8fa7-e8863d4b9baf"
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

data class UserProfile(
    val id: String = "",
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
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
)

@Serializable
data class MatchVideo(
    val url: String = "",
    val title: String = "",
    val duration: String = ""
)

data class PlayerProfile(
    val id: String = "",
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
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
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

data class Booking(
    val id: String = "",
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
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
)

data class Referral(
    val id: String = "",
    val referrerUid: String = "",
    val referredUserId: String = "",
    val referredUserName: String = "",
    val referralCode: String = "",
    val status: String = "Registered",
    val rewardAmount: Int = CricSquadConstants.REFERRAL_REWARD_INR,
    val rewardCredited: Boolean = false,
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
)

data class Wallet(
    val id: String = "",
    val userId: String = "",
    val balance: Int = 0,
    val totalEarned: Int = 0,
    val totalWithdrawn: Int = 0,
    val pendingWithdrawal: Int = 0,
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
)

data class WalletTransaction(
    val id: String = "",
    val userId: String = "",
    val type: String = "Referral Bonus",
    val amount: Int = 0,
    val direction: String = "credit",
    val description: String = "",
    val referenceId: String = "",
    val createdAt: Timestamp? = null
)

data class WithdrawalRequest(
    val id: String = "",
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
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
)

data class Product(
    val id: String = "",
    val name: String = "",
    val category: String = "Cricket Bats",
    val description: String = "",
    val specifications: String = "",
    val regularPrice: Int = 0,
    val discountedPrice: Int = 0,
    val stock: Int = 0,
    val photosBase64: List<String> = emptyList(),
    val active: Boolean = true,
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
) {
    val discountPercent: Int
        get() = if (regularPrice > 0 && discountedPrice < regularPrice) {
            (((regularPrice - discountedPrice) * 100.0) / regularPrice).toInt()
        } else 0
}

@Serializable
data class OrderItem(
    val productId: String = "",
    val productName: String = "",
    val category: String = "",
    val quantity: Int = 1,
    val regularPrice: Int = 0,
    val discountedPrice: Int = 0,
    val photoBase64: String = ""
)

data class Order(
    val id: String = "",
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
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
)

data class AppNotification(
    val id: String = "",
    val userId: String = "",
    val title: String = "",
    val message: String = "",
    val category: String = "system",
    val read: Boolean = false,
    val createdAt: Timestamp? = null
)

data class Announcement(
    val id: String = "",
    val title: String = "",
    val body: String = "",
    val priority: String = "Normal",
    val active: Boolean = true,
    val authorUid: String = "",
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
)

data class SupportReport(
    val id: String = "",
    val reporterId: String = "",
    val reporterName: String = "",
    val targetType: String = "Support",
    val targetId: String? = null,
    val subject: String = "",
    val details: String = "",
    val status: String = "Open",
    val adminResponse: String? = null,
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
)

@Serializable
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

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}
