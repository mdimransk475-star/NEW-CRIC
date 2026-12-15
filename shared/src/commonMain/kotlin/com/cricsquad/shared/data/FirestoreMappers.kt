package com.cricsquad.shared.data

import dev.gitlive.firebase.firestore.DocumentSnapshot
import dev.gitlive.firebase.firestore.FieldValue
import dev.gitlive.firebase.firestore.ServerTimestampBehavior
import dev.gitlive.firebase.firestore.Timestamp
import kotlinx.serialization.Serializable

private inline fun <reified T> DocumentSnapshot.opt(field: String): T? =
    runCatching { get<T?>(field, ServerTimestampBehavior.ESTIMATE) }.getOrNull()

private fun DocumentSnapshot.str(field: String, default: String = ""): String =
    opt<String>(field) ?: default

private fun DocumentSnapshot.optStr(field: String): String? =
    opt<String>(field)

private fun DocumentSnapshot.bool(field: String, default: Boolean = false): Boolean =
    opt<Boolean>(field) ?: default

private fun DocumentSnapshot.intVal(field: String, default: Int = 0): Int =
    opt<Long>(field)?.toInt() ?: opt<Int>(field) ?: default

private fun DocumentSnapshot.ts(field: String): Timestamp? =
    opt<Timestamp>(field)

internal fun DocumentSnapshot.toUserProfile(): UserProfile = UserProfile(
    id = id,
    uid = str("uid", id),
    fullName = str("fullName"),
    email = str("email"),
    phone = str("phone"),
    whatsapp = str("whatsapp"),
    district = str("district"),
    townVillage = str("townVillage"),
    role = str("role", "customer"),
    suspended = bool("suspended", false),
    referralCode = str("referralCode"),
    referredByCode = optStr("referredByCode"),
    referredByUid = optStr("referredByUid"),
    onboardingCompleted = bool("onboardingCompleted", false),
    photoBase64 = optStr("photoBase64"),
    createdAt = ts("createdAt"),
    updatedAt = ts("updatedAt")
)

internal fun DocumentSnapshot.toPlayerProfile(): PlayerProfile = PlayerProfile(
    id = id,
    userId = str("userId", id),
    fullName = str("fullName"),
    photoUrl = str("photoUrl"),
    photoBase64 = optStr("photoBase64"),
    galleryPhotos = opt<List<String>>("galleryPhotos").orEmpty(),
    matchVideos = opt<List<MatchVideo>>("matchVideos").orEmpty(),
    age = intVal("age", 18),
    district = str("district"),
    townVillage = str("townVillage"),
    allowPhoneCall = bool("allowPhoneCall", true),
    allowWhatsApp = bool("allowWhatsApp", true),
    publicPhone = str("publicPhone"),
    publicWhatsApp = str("publicWhatsApp"),
    playingRole = str("playingRole", "Batsman"),
    designation = str("designation", "Senior Player"),
    battingStyle = str("battingStyle", "Right-hand Bat"),
    bowlingStyle = str("bowlingStyle", "None"),
    yearsExperience = intVal("yearsExperience", 1),
    achievements = str("achievements"),
    availabilityNotes = str("availabilityNotes"),
    preferredFormats = opt<List<String>>("preferredFormats").orEmpty().ifEmpty { listOf("Tennis Ball") },
    bookingCharge = intVal("bookingCharge", 0),
    showBookingCharge = bool("showBookingCharge", false),
    availabilityStatus = str("availabilityStatus", "Available"),
    approvalStatus = str("approvalStatus", "pending"),
    rejectionReason = optStr("rejectionReason"),
    createdAt = ts("createdAt"),
    updatedAt = ts("updatedAt")
)

internal fun DocumentSnapshot.toBooking(): Booking = Booking(
    id = id,
    requesterId = str("requesterId"),
    requesterName = str("requesterName"),
    requesterPhone = str("requesterPhone"),
    playerId = str("playerId"),
    playerName = str("playerName"),
    playerRole = str("playerRole"),
    participantUids = opt<List<String>>("participantUids").orEmpty(),
    matchDate = str("matchDate"),
    matchTime = str("matchTime"),
    venueLocation = str("venueLocation"),
    matchFormat = str("matchFormat", "T20"),
    offeredFee = intVal("offeredFee", 0),
    matchNotes = str("matchNotes"),
    status = str("status", "Pending"),
    createdAt = ts("createdAt"),
    updatedAt = ts("updatedAt")
)

internal fun DocumentSnapshot.toReferral(): Referral = Referral(
    id = id,
    referrerUid = str("referrerUid"),
    referredUserId = str("referredUserId", id),
    referredUserName = str("referredUserName"),
    referralCode = str("referralCode"),
    status = str("status", "Registered"),
    rewardAmount = intVal("rewardAmount", CricSquadConstants.REFERRAL_REWARD_INR),
    rewardCredited = bool("rewardCredited", false),
    createdAt = ts("createdAt"),
    updatedAt = ts("updatedAt")
)

internal fun DocumentSnapshot.toWallet(): Wallet = Wallet(
    id = id,
    userId = str("userId", id),
    balance = intVal("balance", 0),
    totalEarned = intVal("totalEarned", 0),
    totalWithdrawn = intVal("totalWithdrawn", 0),
    pendingWithdrawal = intVal("pendingWithdrawal", 0),
    createdAt = ts("createdAt"),
    updatedAt = ts("updatedAt")
)

internal fun DocumentSnapshot.toWalletTransaction(): WalletTransaction = WalletTransaction(
    id = id,
    userId = str("userId"),
    type = str("type", "Referral Bonus"),
    amount = intVal("amount", 0),
    direction = str("direction", "credit"),
    description = str("description"),
    referenceId = str("referenceId"),
    createdAt = ts("createdAt")
)

internal fun DocumentSnapshot.toWithdrawalRequest(): WithdrawalRequest = WithdrawalRequest(
    id = id,
    userId = str("userId"),
    userName = str("userName"),
    amount = intVal("amount", 0),
    method = str("method", "UPI"),
    upiId = optStr("upiId"),
    bankAccountName = optStr("bankAccountName"),
    bankAccountNumber = optStr("bankAccountNumber"),
    bankIfsc = optStr("bankIfsc"),
    status = str("status", "Pending"),
    payoutReferenceId = optStr("payoutReferenceId"),
    adminNote = optStr("adminNote"),
    createdAt = ts("createdAt"),
    updatedAt = ts("updatedAt")
)

internal fun DocumentSnapshot.toProduct(): Product = Product(
    id = id,
    name = str("name"),
    category = str("category", "Cricket Bats"),
    description = str("description"),
    specifications = str("specifications"),
    regularPrice = intVal("regularPrice", 0),
    discountedPrice = intVal("discountedPrice", 0),
    stock = intVal("stock", 0),
    photosBase64 = opt<List<String>>("photosBase64").orEmpty(),
    active = bool("active", true),
    createdAt = ts("createdAt"),
    updatedAt = ts("updatedAt")
)

internal fun DocumentSnapshot.toOrder(): Order = Order(
    id = id,
    userId = str("userId"),
    customerName = str("customerName"),
    customerPhone = str("customerPhone"),
    district = str("district"),
    townVillage = str("townVillage"),
    pinCode = str("pinCode"),
    addressLine = str("addressLine"),
    paymentMethod = str("paymentMethod", "Cash on Delivery"),
    upiTransactionId = optStr("upiTransactionId"),
    items = opt<List<OrderItem>>("items").orEmpty(),
    subtotal = intVal("subtotal", 0),
    totalSavings = intVal("totalSavings", 0),
    totalAmount = intVal("totalAmount", 0),
    status = str("status", "Order Placed"),
    trackingNote = optStr("trackingNote"),
    createdAt = ts("createdAt"),
    updatedAt = ts("updatedAt")
)

internal fun DocumentSnapshot.toAppNotification(): AppNotification = AppNotification(
    id = id,
    userId = str("userId"),
    title = str("title"),
    message = str("message"),
    category = str("category", "system"),
    read = bool("read", false),
    createdAt = ts("createdAt")
)

internal fun DocumentSnapshot.toAnnouncement(): Announcement = Announcement(
    id = id,
    title = str("title"),
    body = str("body"),
    priority = str("priority", "Normal"),
    active = bool("active", true),
    authorUid = str("authorUid"),
    createdAt = ts("createdAt"),
    updatedAt = ts("updatedAt")
)

internal fun DocumentSnapshot.toSupportReport(): SupportReport = SupportReport(
    id = id,
    reporterId = str("reporterId"),
    reporterName = str("reporterName"),
    targetType = str("targetType", "Support"),
    targetId = optStr("targetId"),
    subject = str("subject"),
    details = str("details"),
    status = str("status", "Open"),
    adminResponse = optStr("adminResponse"),
    createdAt = ts("createdAt"),
    updatedAt = ts("updatedAt")
)

// --- SERIALIZABLE CREATE PAYLOADS (STRICT FIRESTORE.RULES PARITY) ---

@Serializable
internal data class UserCreatePayload(
    val uid: String,
    val fullName: String,
    val email: String,
    val phone: String,
    val whatsapp: String,
    val district: String,
    val townVillage: String,
    val role: String,
    val suspended: Boolean,
    val referralCode: String,
    val onboardingCompleted: Boolean,
    val createdAt: FieldValue = FieldValue.serverTimestamp,
    val updatedAt: FieldValue = FieldValue.serverTimestamp
)

@Serializable
internal data class ReferralCodePayload(
    val referrerUid: String,
    val code: String,
    val createdAt: FieldValue = FieldValue.serverTimestamp
)

@Serializable
internal data class WalletCreatePayload(
    val userId: String,
    val balance: Int,
    val totalEarned: Int,
    val totalWithdrawn: Int,
    val pendingWithdrawal: Int,
    val createdAt: FieldValue = FieldValue.serverTimestamp,
    val updatedAt: FieldValue = FieldValue.serverTimestamp
)

@Serializable
internal data class PhoneRegistryPayload(
    val ownerId: String,
    val kind: String,
    val createdAt: FieldValue = FieldValue.serverTimestamp
)

@Serializable
internal data class ReferralCreatePayload(
    val referrerUid: String,
    val referredUserId: String,
    val referredUserName: String,
    val referralCode: String,
    val status: String,
    val rewardAmount: Int,
    val rewardCredited: Boolean,
    val createdAt: FieldValue = FieldValue.serverTimestamp,
    val updatedAt: FieldValue = FieldValue.serverTimestamp
)

@Serializable
internal data class PlayerCreatePayload(
    val userId: String,
    val fullName: String,
    val photoUrl: String,
    val photoBase64: String? = null,
    val galleryPhotos: List<String>,
    val matchVideos: List<MatchVideo>,
    val age: Int,
    val district: String,
    val townVillage: String,
    val allowPhoneCall: Boolean,
    val allowWhatsApp: Boolean,
    val publicPhone: String,
    val publicWhatsApp: String,
    val playingRole: String,
    val designation: String,
    val battingStyle: String,
    val bowlingStyle: String,
    val yearsExperience: Int,
    val achievements: String,
    val availabilityNotes: String,
    val preferredFormats: List<String>,
    val bookingCharge: Int,
    val showBookingCharge: Boolean,
    val availabilityStatus: String,
    val approvalStatus: String,
    val createdAt: FieldValue = FieldValue.serverTimestamp,
    val updatedAt: FieldValue = FieldValue.serverTimestamp
)

@Serializable
internal data class BookingCreatePayload(
    val requesterId: String,
    val requesterName: String,
    val requesterPhone: String,
    val playerId: String,
    val playerName: String,
    val playerRole: String,
    val participantUids: List<String>,
    val matchDate: String,
    val matchTime: String,
    val venueLocation: String,
    val matchFormat: String,
    val offeredFee: Int,
    val matchNotes: String,
    val status: String,
    val createdAt: FieldValue = FieldValue.serverTimestamp,
    val updatedAt: FieldValue = FieldValue.serverTimestamp
)

@Serializable
internal data class NotificationCreatePayload(
    val userId: String,
    val title: String,
    val message: String,
    val category: String,
    val read: Boolean = false,
    val createdAt: FieldValue = FieldValue.serverTimestamp
)

@Serializable
internal data class ReportCreatePayload(
    val reporterId: String,
    val reporterName: String,
    val targetType: String,
    val targetId: String? = null,
    val subject: String,
    val details: String,
    val status: String,
    val createdAt: FieldValue = FieldValue.serverTimestamp,
    val updatedAt: FieldValue = FieldValue.serverTimestamp
)

@Serializable
internal data class AdminRecordPayload(
    val uid: String,
    val grantedBy: String,
    val createdAt: FieldValue = FieldValue.serverTimestamp
)

@Serializable
internal data class AnnouncementCreatePayload(
    val title: String,
    val body: String,
    val priority: String,
    val active: Boolean = true,
    val authorUid: String,
    val createdAt: FieldValue = FieldValue.serverTimestamp,
    val updatedAt: FieldValue = FieldValue.serverTimestamp
)

@Serializable
internal data class WalletTxCreatePayload(
    val userId: String,
    val type: String,
    val amount: Int,
    val direction: String,
    val description: String,
    val referenceId: String,
    val createdAt: FieldValue = FieldValue.serverTimestamp
)

@Serializable
internal data class WithdrawalCreatePayload(
    val userId: String,
    val userName: String,
    val amount: Int,
    val method: String,
    val upiId: String? = null,
    val bankAccountName: String? = null,
    val bankAccountNumber: String? = null,
    val bankIfsc: String? = null,
    val status: String,
    val createdAt: FieldValue = FieldValue.serverTimestamp,
    val updatedAt: FieldValue = FieldValue.serverTimestamp
)

@Serializable
internal data class ProductCreatePayload(
    val name: String,
    val category: String,
    val description: String,
    val specifications: String,
    val regularPrice: Int,
    val discountedPrice: Int,
    val stock: Int,
    val photosBase64: List<String>,
    val active: Boolean,
    val createdAt: FieldValue = FieldValue.serverTimestamp,
    val updatedAt: FieldValue = FieldValue.serverTimestamp
)

@Serializable
internal data class OrderCreatePayload(
    val userId: String,
    val customerName: String,
    val customerPhone: String,
    val district: String,
    val townVillage: String,
    val pinCode: String,
    val addressLine: String,
    val paymentMethod: String,
    val upiTransactionId: String? = null,
    val items: List<OrderItem>,
    val subtotal: Int,
    val totalSavings: Int,
    val totalAmount: Int,
    val status: String,
    val createdAt: FieldValue = FieldValue.serverTimestamp,
    val updatedAt: FieldValue = FieldValue.serverTimestamp
)
