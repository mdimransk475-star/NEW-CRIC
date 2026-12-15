package com.cricsquad.shared.data

import dev.gitlive.firebase.Firebase
import dev.gitlive.firebase.app
import dev.gitlive.firebase.auth.FirebaseAuth
import dev.gitlive.firebase.auth.auth
import dev.gitlive.firebase.firestore.FieldValue
import dev.gitlive.firebase.firestore.FirebaseFirestore
import dev.gitlive.firebase.firestore.FirebaseFirestoreException
import dev.gitlive.firebase.firestore.firestore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlin.random.Random

fun createCricSquadFirestore(): FirebaseFirestore =
    Firebase.firestore(Firebase.app, CricSquadConstants.FIRESTORE_DATABASE_ID)

class CricSquadRepository(
    val db: FirebaseFirestore = createCricSquadFirestore(),
    private val auth: FirebaseAuth = Firebase.auth
) {
    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in before accessing Firestore.")
    }

    private fun <T> Flow<T>.logFirestoreErrors(
        operation: String,
        expectedUid: String
    ): Flow<T> = catch { error ->
        if (error is CancellationException) throw error
        if (auth.currentUser?.uid == expectedUid) {
            FirestoreErrorHandler.logAndMessage(operation, error)
        }
        throw error
    }

    // --- REALTIME OBSERVATION STREAMS ---

    fun observeUserProfile(userId: String): Flow<UserProfile?> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Cross-user profile observation rejected" }
        emitAll(
            db.collection("users").document(userId)
                .snapshots
                .map { snap -> if (snap.exists) snap.toUserProfile() else null }
                .logFirestoreErrors("GET users/$userId", uid)
        )
    }

    fun observeIsAdminDoc(userId: String): Flow<Boolean> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("admins").document(userId)
                .snapshots
                .map { it.exists }
                .logFirestoreErrors("GET admins/$userId", uid)
        )
    }

    fun observeApprovedPlayers(): Flow<List<PlayerProfile>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("players")
                .where { "approvalStatus" equalTo "approved" }
                .snapshots
                .map { snap ->
                    snap.documents.map { it.toPlayerProfile() }
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .logFirestoreErrors("LIST players", uid)
        )
    }

    fun observeMyPlayerProfile(userId: String): Flow<PlayerProfile?> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("players").document(userId)
                .snapshots
                .map { snap -> if (snap.exists) snap.toPlayerProfile() else null }
                .logFirestoreErrors("GET players/$userId", uid)
        )
    }

    fun observeMyBookings(userId: String): Flow<List<Booking>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("bookings")
                .where { "participantUids" contains userId }
                .snapshots
                .map { snap ->
                    snap.documents.map { it.toBooking() }
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .logFirestoreErrors("LIST bookings", uid)
        )
    }

    fun observeNotifications(userId: String): Flow<List<AppNotification>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("notifications")
                .where { "userId" equalTo userId }
                .snapshots
                .map { snap ->
                    snap.documents.map { it.toAppNotification() }
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .logFirestoreErrors("LIST notifications", uid)
        )
    }

    fun observeActiveAnnouncements(): Flow<List<Announcement>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("announcements")
                .where { "active" equalTo true }
                .snapshots
                .map { snap ->
                    snap.documents.map { it.toAnnouncement() }
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .logFirestoreErrors("LIST announcements", uid)
        )
    }

    fun observeMyReports(userId: String): Flow<List<SupportReport>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("reports")
                .where { "reporterId" equalTo userId }
                .snapshots
                .map { snap ->
                    snap.documents.map { it.toSupportReport() }
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .logFirestoreErrors("LIST reports", uid)
        )
    }

    // --- ADMIN REALTIME STREAMS ---

    fun observeAllUsers(): Flow<List<UserProfile>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("users").snapshots
                .map { snap ->
                    snap.documents.map { it.toUserProfile() }
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .logFirestoreErrors("LIST all users", uid)
        )
    }

    fun observeAllPlayers(): Flow<List<PlayerProfile>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("players").snapshots
                .map { snap ->
                    snap.documents.map { it.toPlayerProfile() }
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .logFirestoreErrors("LIST all players", uid)
        )
    }

    fun observeAllBookings(): Flow<List<Booking>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("bookings").snapshots
                .map { snap ->
                    snap.documents.map { it.toBooking() }
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .logFirestoreErrors("LIST all bookings", uid)
        )
    }

    fun observeAllAnnouncements(): Flow<List<Announcement>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("announcements").snapshots
                .map { snap ->
                    snap.documents.map { it.toAnnouncement() }
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .logFirestoreErrors("LIST all announcements", uid)
        )
    }

    fun observeAllReports(): Flow<List<SupportReport>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("reports").snapshots
                .map { snap ->
                    snap.documents.map { it.toSupportReport() }
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .logFirestoreErrors("LIST all reports", uid)
        )
    }

    // --- ACCOUNT BOOTSTRAP & UNIQUE PHONE ONBOARDING ---

    private fun generateReferralCode(): String {
        val chars = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
        val suffix = (1..6).map { chars[Random.nextInt(chars.length)] }.joinToString("")
        return "CSQ-$suffix"
    }

    fun normalizePhoneDigits(raw: String): String {
        return raw.filter { it.isDigit() }.takeLast(12)
    }

    suspend fun ensureUserProfileAndWallet(): Result<UserProfile> {
        val currentUser = auth.currentUser
            ?: return Result.failure(IllegalStateException("Not authenticated"))
        val uid = currentUser.uid
        return try {
            val userRef = db.collection("users").document(uid)
            val walletRef = db.collection("wallets").document(uid)
            val userSnap = userRef.get()
            val walletSnap = walletRef.get()

            val isBootstrappedAdmin = currentUser.email.equals(
                CricSquadConstants.BOOTSTRAPPED_ADMIN_EMAIL,
                ignoreCase = true
            ) && currentUser.isEmailVerified

            if (!userSnap.exists) {
                val referralCode = generateReferralCode()
                val displayName = currentUser.displayName?.takeIf { it.isNotBlank() }
                    ?: currentUser.email?.substringBefore("@")
                    ?: "CricSquad User"
                val email = currentUser.email ?: "$uid@cricsquad.app"
                val role = if (isBootstrappedAdmin) "admin" else "customer"

                val batch = db.batch()
                batch.set(
                    userRef,
                    UserCreatePayload(
                        uid = uid,
                        fullName = displayName.take(100),
                        email = email.take(160),
                        phone = "",
                        whatsapp = "",
                        district = "",
                        townVillage = "",
                        role = role,
                        suspended = false,
                        referralCode = referralCode,
                        onboardingCompleted = false
                    )
                ) { encodeDefaults = true }

                batch.set(
                    db.collection("referral_codes").document(referralCode),
                    ReferralCodePayload(
                        referrerUid = uid,
                        code = referralCode
                    )
                ) { encodeDefaults = true }

                if (!walletSnap.exists) {
                    batch.set(
                        walletRef,
                        WalletCreatePayload(
                            userId = uid,
                            balance = 0,
                            totalEarned = 0,
                            totalWithdrawn = 0,
                            pendingWithdrawal = 0
                        )
                    ) { encodeDefaults = true }
                }
                batch.commit()
            } else if (!walletSnap.exists) {
                walletRef.set(
                    WalletCreatePayload(
                        userId = uid,
                        balance = 0,
                        totalEarned = 0,
                        totalWithdrawn = 0,
                        pendingWithdrawal = 0
                    )
                ) { encodeDefaults = true }
            }

            val updatedSnap = userRef.get()
            val updated = if (updatedSnap.exists) updatedSnap.toUserProfile() else UserProfile(uid = uid)
            Result.success(updated)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            FirestoreErrorHandler.logAndMessage("bootstrap users/$uid", e)
            Result.failure(e)
        }
    }

    suspend fun completeOnboardingWithUniquePhones(
        fullName: String,
        phone: String,
        whatsapp: String,
        district: String,
        townVillage: String,
        referredByCodeInput: String,
        existingProfile: UserProfile
    ): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val cleanName = fullName.trim()
        val cleanPhone = normalizePhoneDigits(phone)
        val cleanWhatsapp = normalizePhoneDigits(whatsapp)
        val cleanDistrict = district.trim()
        val cleanTown = townVillage.trim()
        val cleanRefCode = referredByCodeInput.trim().uppercase()

        if (cleanName.length < 2) return Result.failure(IllegalArgumentException("Enter your full name."))
        if (cleanPhone.length < 10) return Result.failure(IllegalArgumentException("Enter a valid 10-digit phone number."))
        if (cleanWhatsapp.length < 10) return Result.failure(IllegalArgumentException("Enter a valid 10-digit WhatsApp number."))
        if (cleanDistrict.length < 2 || cleanTown.length < 2) {
            return Result.failure(IllegalArgumentException("Enter your District and Town/Village."))
        }

        val phoneRegId = "p_$cleanPhone"
        val waRegId = "w_$cleanWhatsapp"
        val oldPhoneRegId = normalizePhoneDigits(existingProfile.phone).takeIf { it.length >= 10 }?.let { "p_$it" }
        val oldWaRegId = normalizePhoneDigits(existingProfile.whatsapp).takeIf { it.length >= 10 }?.let { "w_$it" }

        return try {
            var resolvedReferrerUid: String? = null
            var validatedRefCode: String? = null
            if (cleanRefCode.isNotBlank() && existingProfile.referredByUid.isNullOrBlank()) {
                if (cleanRefCode == existingProfile.referralCode) {
                    return Result.failure(IllegalArgumentException("You cannot use your own referral code."))
                }
                val codeSnap = db.collection("referral_codes").document(cleanRefCode).get()
                if (!codeSnap.exists) {
                    return Result.failure(IllegalArgumentException("Referral code '$cleanRefCode' was not found."))
                }
                val referrerUid = runCatching { codeSnap.get<String?>("referrerUid") }.getOrNull()
                if (referrerUid.isNullOrBlank() || referrerUid == uid) {
                    return Result.failure(IllegalArgumentException("Invalid referral code."))
                }
                resolvedReferrerUid = referrerUid
                validatedRefCode = cleanRefCode
            }

            if (phoneRegId != oldPhoneRegId) {
                try {
                    val pSnap = db.collection("phone_registry").document(phoneRegId).get()
                    val ownerId = if (pSnap.exists) runCatching { pSnap.get<String?>("ownerId") }.getOrNull() else null
                    if (pSnap.exists && ownerId != uid) {
                        return Result.failure(IllegalArgumentException("This phone number is already registered to another account."))
                    }
                } catch (_: FirebaseFirestoreException) {
                    return Result.failure(IllegalArgumentException("This phone number is already registered to another account."))
                }
            }
            if (waRegId != oldWaRegId) {
                try {
                    val wSnap = db.collection("phone_registry").document(waRegId).get()
                    val ownerId = if (wSnap.exists) runCatching { wSnap.get<String?>("ownerId") }.getOrNull() else null
                    if (wSnap.exists && ownerId != uid) {
                        return Result.failure(IllegalArgumentException("This WhatsApp number is already registered to another account."))
                    }
                } catch (_: FirebaseFirestoreException) {
                    return Result.failure(IllegalArgumentException("This WhatsApp number is already registered to another account."))
                }
            }

            val batch = db.batch()
            if (oldPhoneRegId != null && oldPhoneRegId != phoneRegId) {
                batch.delete(db.collection("phone_registry").document(oldPhoneRegId))
            }
            if (oldWaRegId != null && oldWaRegId != waRegId) {
                batch.delete(db.collection("phone_registry").document(oldWaRegId))
            }
            if (phoneRegId != oldPhoneRegId) {
                batch.set(
                    db.collection("phone_registry").document(phoneRegId),
                    PhoneRegistryPayload(ownerId = uid, kind = "phone")
                ) { encodeDefaults = true }
            }
            if (waRegId != oldWaRegId) {
                batch.set(
                    db.collection("phone_registry").document(waRegId),
                    PhoneRegistryPayload(ownerId = uid, kind = "whatsapp")
                ) { encodeDefaults = true }
            }

            if (resolvedReferrerUid != null && validatedRefCode != null) {
                batch.set(
                    db.collection("referrals").document(uid),
                    ReferralCreatePayload(
                        referrerUid = resolvedReferrerUid,
                        referredUserId = uid,
                        referredUserName = cleanName.take(100),
                        referralCode = validatedRefCode,
                        status = "Registered",
                        rewardAmount = CricSquadConstants.REFERRAL_REWARD_INR,
                        rewardCredited = false
                    )
                ) { encodeDefaults = true }
            }

            batch.updateFields(db.collection("users").document(uid)) {
                "fullName" to cleanName.take(100)
                "phone" to cleanPhone
                "whatsapp" to cleanWhatsapp
                "district" to cleanDistrict.take(80)
                "townVillage" to cleanTown.take(80)
                "onboardingCompleted" to true
                "updatedAt" to FieldValue.serverTimestamp
                if (resolvedReferrerUid != null && validatedRefCode != null) {
                    "referredByCode" to validatedRefCode
                    "referredByUid" to resolvedReferrerUid
                }
            }
            batch.commit()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            FirestoreErrorHandler.logAndMessage("onboarding users/$uid", e)
            Result.failure(e)
        }
    }

    // --- PLAYER PROFILE REGISTRATION & MANAGEMENT ---

    suspend fun savePlayerProfile(
        userProfile: UserProfile,
        existingPlayer: PlayerProfile?,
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
    ): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val cleanName = fullName.trim()
        val cleanDistrict = district.trim()
        val cleanTown = townVillage.trim()
        val formats = preferredFormats.ifEmpty { listOf("Tennis Ball") }.take(6)

        if (cleanName.length < 2) return Result.failure(IllegalArgumentException("Full name must be at least 2 characters."))
        if (age !in 10..80) return Result.failure(IllegalArgumentException("Age must be between 10 and 80."))
        if (cleanDistrict.length < 2 || cleanTown.length < 2) return Result.failure(IllegalArgumentException("District and Town/Village are required."))

        val cleanPhotoUrl = if (photoUrl.isBlank()) "" else {
            MediaUrlValidator.sanitizeHttpUrl(photoUrl).ifEmpty {
                return Result.failure(IllegalArgumentException("Profile photo link must start with https:// or http://"))
            }
        }

        val cleanGallery = mutableListOf<String>()
        for (rawUrl in galleryPhotos) {
            val trimmed = rawUrl.trim()
            if (trimmed.isBlank()) continue
            val valid = MediaUrlValidator.sanitizeHttpUrl(trimmed)
            if (valid.isEmpty()) {
                return Result.failure(IllegalArgumentException("Gallery photo links must be valid https:// URLs."))
            }
            cleanGallery.add(valid)
            if (cleanGallery.size >= 15) break
        }

        val cleanVideos = mutableListOf<MatchVideo>()
        for (video in matchVideos) {
            val trimmedUrl = video.url.trim()
            if (trimmedUrl.isBlank()) continue
            val validUrl = MediaUrlValidator.sanitizeHttpUrl(trimmedUrl)
            if (validUrl.isEmpty()) {
                return Result.failure(IllegalArgumentException("Match video links must be valid https:// URLs (MP4, Cloudinary, Archive.org, or YouTube)."))
            }
            cleanVideos.add(
                MatchVideo(
                    url = validUrl,
                    title = video.title.trim().ifBlank { "Match Highlight" }.take(80),
                    duration = video.duration.trim().take(20)
                )
            )
            if (cleanVideos.size >= 12) break
        }

        val normalizedPhone = MediaUrlValidator.normalizePhoneWithIndiaDefault(
            phoneInput.ifBlank { userProfile.phone }
        ).take(24)
        val normalizedWhatsApp = MediaUrlValidator.normalizePhoneWithIndiaDefault(
            whatsappInput.ifBlank { userProfile.whatsapp }
        ).take(24)

        val publicPhone = if (allowPhoneCall) normalizedPhone else ""
        val publicWhatsApp = if (allowWhatsApp) normalizedWhatsApp else ""

        return try {
            val playerRef = db.collection("players").document(uid)
            val userRef = db.collection("users").document(uid)
            val referralRef = db.collection("referrals").document(uid)
            val referralSnap = if (!userProfile.referredByUid.isNullOrBlank()) {
                referralRef.get()
            } else null

            val batch = db.batch()
            if (existingPlayer == null) {
                batch.set(
                    playerRef,
                    PlayerCreatePayload(
                        userId = uid,
                        fullName = cleanName.take(100),
                        photoUrl = cleanPhotoUrl,
                        photoBase64 = photoBase64?.takeIf { it.isNotBlank() },
                        galleryPhotos = cleanGallery,
                        matchVideos = cleanVideos,
                        age = age,
                        district = cleanDistrict.take(80),
                        townVillage = cleanTown.take(80),
                        allowPhoneCall = allowPhoneCall,
                        allowWhatsApp = allowWhatsApp,
                        publicPhone = publicPhone,
                        publicWhatsApp = publicWhatsApp,
                        playingRole = playingRole,
                        designation = designation,
                        battingStyle = battingStyle,
                        bowlingStyle = bowlingStyle,
                        yearsExperience = yearsExperience.coerceIn(0, 60),
                        achievements = achievements.trim().take(1000),
                        availabilityNotes = availabilityNotes.trim().take(240),
                        preferredFormats = formats,
                        bookingCharge = bookingCharge.coerceIn(0, 500000),
                        showBookingCharge = showBookingCharge,
                        availabilityStatus = availabilityStatus,
                        approvalStatus = "pending"
                    )
                ) { encodeDefaults = true }
            } else {
                val nextApprovalStatus = if (existingPlayer.approvalStatus == "rejected") "pending" else existingPlayer.approvalStatus
                batch.updateFields(playerRef) {
                    "fullName" to cleanName.take(100)
                    "photoUrl" to cleanPhotoUrl
                    "galleryPhotos" to cleanGallery
                    "matchVideos" to cleanVideos
                    "age" to age
                    "district" to cleanDistrict.take(80)
                    "townVillage" to cleanTown.take(80)
                    "allowPhoneCall" to allowPhoneCall
                    "allowWhatsApp" to allowWhatsApp
                    "publicPhone" to publicPhone
                    "publicWhatsApp" to publicWhatsApp
                    "playingRole" to playingRole
                    "designation" to designation
                    "battingStyle" to battingStyle
                    "bowlingStyle" to bowlingStyle
                    "yearsExperience" to yearsExperience.coerceIn(0, 60)
                    "achievements" to achievements.trim().take(1000)
                    "availabilityNotes" to availabilityNotes.trim().take(240)
                    "preferredFormats" to formats
                    "bookingCharge" to bookingCharge.coerceIn(0, 500000)
                    "showBookingCharge" to showBookingCharge
                    "availabilityStatus" to availabilityStatus
                    "approvalStatus" to nextApprovalStatus
                    "updatedAt" to FieldValue.serverTimestamp
                    if (!photoBase64.isNullOrBlank()) {
                        "photoBase64" to photoBase64
                    }
                }
            }

            if (userProfile.role == "customer") {
                batch.updateFields(userRef) {
                    "role" to "player"
                    "updatedAt" to FieldValue.serverTimestamp
                }
            }

            if (referralSnap != null && referralSnap.exists && runCatching { referralSnap.get<String?>("status") }.getOrNull() == "Registered") {
                batch.updateFields(referralRef) {
                    "status" to "Pending Verification"
                    "updatedAt" to FieldValue.serverTimestamp
                }
            }

            batch.commit()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            FirestoreErrorHandler.logAndMessage("save players/$uid", e)
            Result.failure(e)
        }
    }

    suspend fun deletePlayerListing(playerId: String): Result<Unit> {
        return try {
            requireUserId()
            db.collection("players").document(playerId).delete()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            FirestoreErrorHandler.logAndMessage("delete players/$playerId", e)
            Result.failure(e)
        }
    }

    // --- BOOKINGS LIFECYCLE ---

    suspend fun createBooking(
        requester: UserProfile,
        player: PlayerProfile,
        matchDate: String,
        matchTime: String,
        venueLocation: String,
        matchFormat: String,
        offeredFee: Int,
        matchNotes: String
    ): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        if (uid == player.userId) {
            return Result.failure(IllegalArgumentException("You cannot book yourself."))
        }
        if (matchDate.trim().length < 4 || matchTime.trim().length < 2 || venueLocation.trim().length < 2) {
            return Result.failure(IllegalArgumentException("Match date, time, and ground location are required."))
        }
        val docRef = db.collection("bookings").document
        return try {
            val batch = db.batch()
            batch.set(
                docRef,
                BookingCreatePayload(
                    requesterId = uid,
                    requesterName = requester.fullName.ifBlank { "Team Organizer" }.take(100),
                    requesterPhone = requester.phone.take(20),
                    playerId = player.userId,
                    playerName = player.fullName.take(100),
                    playerRole = player.playingRole.take(40),
                    participantUids = listOf(uid, player.userId),
                    matchDate = matchDate.trim().take(30),
                    matchTime = matchTime.trim().take(30),
                    venueLocation = venueLocation.trim().take(200),
                    matchFormat = matchFormat.trim().take(40),
                    offeredFee = offeredFee.coerceIn(0, 500000),
                    matchNotes = matchNotes.trim().take(500),
                    status = "Pending"
                )
            ) { encodeDefaults = true }

            batch.set(
                db.collection("notifications").document,
                NotificationCreatePayload(
                    userId = player.userId,
                    title = "New Match Booking Request",
                    message = "${requester.fullName} requested you for a $matchFormat match on $matchDate at ${venueLocation.trim().take(80)}.",
                    category = "booking"
                )
            ) { encodeDefaults = true }

            batch.commit()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            FirestoreErrorHandler.logAndMessage("create booking", e)
            Result.failure(e)
        }
    }

    suspend fun updateBookingStatus(booking: Booking, newStatus: String): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val docRef = db.collection("bookings").document(booking.id)
        return try {
            val batch = db.batch()
            batch.updateFields(docRef) {
                "status" to newStatus
                "updatedAt" to FieldValue.serverTimestamp
            }
            val notifyUid = if (uid == booking.playerId) booking.requesterId else booking.playerId
            batch.set(
                db.collection("notifications").document,
                NotificationCreatePayload(
                    userId = notifyUid,
                    title = "Booking $newStatus",
                    message = "Match booking for ${booking.playerName} on ${booking.matchDate} is now $newStatus.",
                    category = "booking"
                )
            ) { encodeDefaults = true }
            batch.commit()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            FirestoreErrorHandler.logAndMessage("update booking ${booking.id}", e)
            Result.failure(e)
        }
    }

    // --- NOTIFICATIONS, ANNOUNCEMENTS & REPORTS ---

    suspend fun markNotificationRead(notificationId: String): Result<Unit> {
        return try {
            requireUserId()
            db.collection("notifications").document(notificationId)
                .updateFields { "read" to true }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            FirestoreErrorHandler.logAndMessage("mark notification read", e)
            Result.failure(e)
        }
    }

    suspend fun submitSupportReport(
        reporterName: String,
        targetType: String,
        targetId: String?,
        subject: String,
        details: String
    ): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        if (subject.trim().length < 3 || details.trim().length < 5) {
            return Result.failure(IllegalArgumentException("Please enter a subject and detailed description."))
        }
        val docRef = db.collection("reports").document
        return try {
            docRef.set(
                ReportCreatePayload(
                    reporterId = uid,
                    reporterName = reporterName.ifBlank { "User" }.take(100),
                    targetType = targetType,
                    targetId = targetId?.takeIf { it.isNotBlank() },
                    subject = subject.trim().take(140),
                    details = details.trim().take(1200),
                    status = "Open"
                )
            ) { encodeDefaults = true }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            FirestoreErrorHandler.logAndMessage("submit report", e)
            Result.failure(e)
        }
    }

    // --- ADMIN MODERATION & ANNOUNCEMENTS ---

    suspend fun adminUpdateUser(userId: String, newRole: String, suspended: Boolean): Result<Unit> {
        val adminUid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val userRef = db.collection("users").document(userId)
        val adminDocRef = db.collection("admins").document(userId)
        return try {
            val batch = db.batch()
            batch.updateFields(userRef) {
                "role" to newRole
                "suspended" to suspended
                "updatedAt" to FieldValue.serverTimestamp
            }
            if (newRole == "admin") {
                batch.set(
                    adminDocRef,
                    AdminRecordPayload(uid = userId, grantedBy = adminUid)
                ) { encodeDefaults = true }
            } else {
                batch.delete(adminDocRef)
            }
            batch.commit()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            FirestoreErrorHandler.logAndMessage("adminUpdateUser $userId", e)
            Result.failure(e)
        }
    }

    suspend fun adminPublishAnnouncement(
        title: String,
        body: String,
        priority: String
    ): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        if (title.trim().length < 2 || body.trim().length < 2) {
            return Result.failure(IllegalArgumentException("Title and announcement body are required."))
        }
        val docRef = db.collection("announcements").document
        return try {
            docRef.set(
                AnnouncementCreatePayload(
                    title = title.trim().take(140),
                    body = body.trim().take(1200),
                    priority = priority,
                    active = true,
                    authorUid = uid
                )
            ) { encodeDefaults = true }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            FirestoreErrorHandler.logAndMessage("publish announcement", e)
            Result.failure(e)
        }
    }

    suspend fun adminDeleteAnnouncement(announcementId: String): Result<Unit> {
        return try {
            requireUserId()
            db.collection("announcements").document(announcementId).delete()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            FirestoreErrorHandler.logAndMessage("delete announcement $announcementId", e)
            Result.failure(e)
        }
    }

    suspend fun adminResolveReport(report: SupportReport, status: String, response: String): Result<Unit> {
        val docRef = db.collection("reports").document(report.id)
        return try {
            requireUserId()
            val batch = db.batch()
            batch.updateFields(docRef) {
                "status" to status
                "adminResponse" to response.trim().take(500)
                "updatedAt" to FieldValue.serverTimestamp
            }
            batch.set(
                db.collection("notifications").document,
                NotificationCreatePayload(
                    userId = report.reporterId,
                    title = "Report $status",
                    message = "Your ticket '${report.subject}' was marked $status. ${response.trim().take(180)}",
                    category = "system"
                )
            ) { encodeDefaults = true }
            batch.commit()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            FirestoreErrorHandler.logAndMessage("resolve report ${report.id}", e)
            Result.failure(e)
        }
    }
}
