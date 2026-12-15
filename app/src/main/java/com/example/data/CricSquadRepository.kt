package com.example.data

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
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
import java.security.SecureRandom

class CricSquadRepository(
    val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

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

    // --- REALTIME OBSERVATION STREAMS ---

    fun observeUserProfile(userId: String): Flow<UserProfile?> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Cross-user profile observation rejected" }
        val path = "users/$userId"
        emitAll(
            db.collection("users").document(userId)
                .snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else null
                }
                .logFirestoreErrors(OperationType.GET, path, uid)
        )
    }

    fun observeIsAdminDoc(userId: String): Flow<Boolean> = flow {
        val uid = requireUserId()
        val path = "admins/$userId"
        emitAll(
            db.collection("admins").document(userId)
                .snapshots()
                .map { it.exists() }
                .logFirestoreErrors(OperationType.GET, path, uid)
        )
    }

    fun observeApprovedPlayers(): Flow<List<PlayerProfile>> = flow {
        val uid = requireUserId()
        val path = "players"
        emitAll(
            db.collection("players")
                .whereEqualTo("approvalStatus", "approved")
                .snapshots()
                .map { snap ->
                    snap.toObjects(PlayerProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .logFirestoreErrors(OperationType.LIST, path, uid)
        )
    }

    fun observeMyPlayerProfile(userId: String): Flow<PlayerProfile?> = flow {
        val uid = requireUserId()
        val path = "players/$userId"
        emitAll(
            db.collection("players").document(userId)
                .snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(PlayerProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else null
                }
                .logFirestoreErrors(OperationType.GET, path, uid)
        )
    }

    fun observeMyBookings(userId: String): Flow<List<Booking>> = flow {
        val uid = requireUserId()
        val path = "bookings"
        emitAll(
            db.collection("bookings")
                .whereArrayContains("participantUids", userId)
                .snapshots()
                .map { snap ->
                    snap.toObjects(Booking::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .logFirestoreErrors(OperationType.LIST, path, uid)
        )
    }

    fun observeNotifications(userId: String): Flow<List<AppNotification>> = flow {
        val uid = requireUserId()
        val path = "notifications"
        emitAll(
            db.collection("notifications")
                .whereEqualTo("userId", userId)
                .snapshots()
                .map { snap ->
                    snap.toObjects(AppNotification::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .logFirestoreErrors(OperationType.LIST, path, uid)
        )
    }

    fun observeActiveAnnouncements(): Flow<List<Announcement>> = flow {
        val uid = requireUserId()
        val path = "announcements"
        emitAll(
            db.collection("announcements")
                .whereEqualTo("active", true)
                .snapshots()
                .map { snap ->
                    snap.toObjects(Announcement::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .logFirestoreErrors(OperationType.LIST, path, uid)
        )
    }

    fun observeMyReports(userId: String): Flow<List<SupportReport>> = flow {
        val uid = requireUserId()
        val path = "reports"
        emitAll(
            db.collection("reports")
                .whereEqualTo("reporterId", userId)
                .snapshots()
                .map { snap ->
                    snap.toObjects(SupportReport::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .logFirestoreErrors(OperationType.LIST, path, uid)
        )
    }

    // --- ADMIN REALTIME STREAMS ---

    fun observeAllUsers(): Flow<List<UserProfile>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("users").snapshots()
                .map { snap ->
                    snap.toObjects(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .logFirestoreErrors(OperationType.LIST, "users", uid)
        )
    }

    fun observeAllPlayers(): Flow<List<PlayerProfile>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("players").snapshots()
                .map { snap ->
                    snap.toObjects(PlayerProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .logFirestoreErrors(OperationType.LIST, "players", uid)
        )
    }

    fun observeAllBookings(): Flow<List<Booking>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("bookings").snapshots()
                .map { snap ->
                    snap.toObjects(Booking::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .logFirestoreErrors(OperationType.LIST, "bookings", uid)
        )
    }

    fun observeAllAnnouncements(): Flow<List<Announcement>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("announcements").snapshots()
                .map { snap ->
                    snap.toObjects(Announcement::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .logFirestoreErrors(OperationType.LIST, "announcements", uid)
        )
    }

    fun observeAllReports(): Flow<List<SupportReport>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("reports").snapshots()
                .map { snap ->
                    snap.toObjects(SupportReport::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .logFirestoreErrors(OperationType.LIST, "reports", uid)
        )
    }

    // --- ACCOUNT BOOTSTRAP & UNIQUE PHONE ONBOARDING ---

    private fun generateReferralCode(): String {
        val chars = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
        val random = SecureRandom()
        val suffix = (1..6).map { chars[random.nextInt(chars.length)] }.joinToString("")
        return "CSQ-$suffix"
    }

    fun normalizePhoneDigits(raw: String): String {
        return raw.filter { it.isDigit() }.takeLast(12)
    }

    suspend fun ensureUserProfileAndWallet(): Result<UserProfile> {
        val currentUser = auth.currentUser
            ?: return Result.failure(IllegalStateException("Not authenticated"))
        val uid = currentUser.uid
        val path = "users/$uid"
        return try {
            val userRef = db.collection("users").document(uid)
            val walletRef = db.collection("wallets").document(uid)
            val userSnap = userRef.get().await()
            val walletSnap = walletRef.get().await()

            val isBootstrappedAdmin = currentUser.email.equals(
                CricSquadConstants.BOOTSTRAPPED_ADMIN_EMAIL,
                ignoreCase = true
            ) && currentUser.isEmailVerified

            if (!userSnap.exists()) {
                val referralCode = generateReferralCode()
                val displayName = currentUser.displayName?.takeIf { it.isNotBlank() }
                    ?: currentUser.email?.substringBefore("@")
                    ?: "CricSquad User"
                val email = currentUser.email ?: "$uid@cricsquad.app"
                val role = if (isBootstrappedAdmin) "admin" else "customer"

                val batch = db.batch()
                val userPayload = mapOf(
                    "uid" to uid,
                    "fullName" to displayName.take(100),
                    "email" to email.take(160),
                    "phone" to "",
                    "whatsapp" to "",
                    "district" to "",
                    "townVillage" to "",
                    "role" to role,
                    "suspended" to false,
                    "referralCode" to referralCode,
                    "onboardingCompleted" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                batch.set(userRef, userPayload)
                batch.set(
                    db.collection("referral_codes").document(referralCode),
                    mapOf(
                        "referrerUid" to uid,
                        "code" to referralCode,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
                batch.set(
                    db.collection("user_summaries").document(uid),
                    mapOf(
                        "userId" to uid,
                        "fullName" to displayName.take(100),
                        "username" to buildCricSquadHandle(displayName, uid),
                        "photoUrl" to "",
                        "role" to role,
                        "playingRole" to "",
                        "district" to "",
                        "townVillage" to "",
                        "verifiedPlayer" to false,
                        "followersCount" to 0,
                        "followingCount" to 0,
                        "postsCount" to 0,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                if (!walletSnap.exists()) {
                    batch.set(
                        walletRef,
                        mapOf(
                            "userId" to uid,
                            "balance" to 0,
                            "totalEarned" to 0,
                            "totalWithdrawn" to 0,
                            "pendingWithdrawal" to 0,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
                batch.commit().await()
            } else {
                val summaryRef = db.collection("user_summaries").document(uid)
                val summarySnap = summaryRef.get().await()
                val batch = db.batch()
                var hasWrites = false
                if (!walletSnap.exists()) {
                    batch.set(
                        walletRef,
                        mapOf(
                            "userId" to uid,
                            "balance" to 0,
                            "totalEarned" to 0,
                            "totalWithdrawn" to 0,
                            "pendingWithdrawal" to 0,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                    hasWrites = true
                }
                if (!summarySnap.exists()) {
                    val existingName = userSnap.getString("fullName").orEmpty().ifBlank { "CricSquad Member" }
                    val existingRole = userSnap.getString("role").orEmpty().ifBlank { "customer" }
                    val existingPhoto = userSnap.getString("photoBase64")
                    val summaryPayload = mutableMapOf<String, Any?>(
                        "userId" to uid,
                        "fullName" to existingName.take(100),
                        "username" to buildCricSquadHandle(existingName, uid),
                        "photoUrl" to "",
                        "photoBase64" to existingPhoto?.takeIf { it.isNotBlank() },
                        "role" to existingRole,
                        "playingRole" to "",
                        "district" to (userSnap.getString("district") ?: "").take(80),
                        "townVillage" to (userSnap.getString("townVillage") ?: "").take(80),
                        "verifiedPlayer" to false,
                        "followersCount" to 0,
                        "followingCount" to 0,
                        "postsCount" to 0,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    ).filterValues { it != null } as Map<String, Any>
                    batch.set(summaryRef, summaryPayload)
                    hasWrites = true
                }
                if (hasWrites) batch.commit().await()
            }

            val updated = userRef.get().await()
                .toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                ?: UserProfile(uid = uid)
            Result.success(updated)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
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

        return try {
            var resolvedReferrerUid: String? = null
            var validatedRefCode: String? = null
            if (cleanRefCode.isNotBlank() && existingProfile.referredByUid.isNullOrBlank()) {
                if (cleanRefCode == existingProfile.referralCode) {
                    return Result.failure(IllegalArgumentException("You cannot use your own referral code."))
                }
                val codeSnap = db.collection("referral_codes").document(cleanRefCode).get().await()
                if (!codeSnap.exists()) {
                    return Result.failure(IllegalArgumentException("Referral code '$cleanRefCode' was not found."))
                }
                val referrerUid = codeSnap.getString("referrerUid")
                if (referrerUid.isNullOrBlank() || referrerUid == uid) {
                    return Result.failure(IllegalArgumentException("Invalid referral code."))
                }
                resolvedReferrerUid = referrerUid
                validatedRefCode = cleanRefCode
            }

            // Separate Google accounts are uniquely keyed by Firebase Auth UID (users/{uid}),
            // so contact phone/WhatsApp numbers can be updated or shared cleanly without cross-account conflicts.
            val summaryRef = db.collection("user_summaries").document(uid)
            val summarySnap = summaryRef.get().await()

            val batch = db.batch()
            val userUpdates = mutableMapOf<String, Any>(
                "fullName" to cleanName.take(100),
                "phone" to cleanPhone,
                "whatsapp" to cleanWhatsapp,
                "district" to cleanDistrict.take(80),
                "townVillage" to cleanTown.take(80),
                "onboardingCompleted" to true,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (resolvedReferrerUid != null && validatedRefCode != null) {
                userUpdates["referredByCode"] = validatedRefCode
                userUpdates["referredByUid"] = resolvedReferrerUid
                batch.set(
                    db.collection("referrals").document(uid),
                    mapOf(
                        "referrerUid" to resolvedReferrerUid,
                        "referredUserId" to uid,
                        "referredUserName" to cleanName.take(100),
                        "referralCode" to validatedRefCode,
                        "status" to "Registered",
                        "rewardAmount" to CricSquadConstants.REFERRAL_REWARD_INR,
                        "rewardCredited" to false,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.update(db.collection("users").document(uid), userUpdates)

            if (summarySnap.exists()) {
                batch.update(
                    summaryRef,
                    mapOf(
                        "fullName" to cleanName.take(100),
                        "username" to buildCricSquadHandle(cleanName, uid),
                        "district" to cleanDistrict.take(80),
                        "townVillage" to cleanTown.take(80),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            } else {
                batch.set(
                    summaryRef,
                    mapOf(
                        "userId" to uid,
                        "fullName" to cleanName.take(100),
                        "username" to buildCricSquadHandle(cleanName, uid),
                        "photoUrl" to "",
                        "role" to existingProfile.role,
                        "playingRole" to "",
                        "district" to cleanDistrict.take(80),
                        "townVillage" to cleanTown.take(80),
                        "verifiedPlayer" to false,
                        "followersCount" to 0,
                        "followingCount" to 0,
                        "postsCount" to 0,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }

            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "users/$uid")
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

        val cleanVideos = mutableListOf<Map<String, String>>()
        for (video in matchVideos) {
            val trimmedUrl = video.url.trim()
            if (trimmedUrl.isBlank()) continue
            val validUrl = MediaUrlValidator.sanitizeHttpUrl(trimmedUrl)
            if (validUrl.isEmpty()) {
                return Result.failure(IllegalArgumentException("Match video links must be valid https:// URLs (MP4, Cloudinary, Archive.org, or YouTube)."))
            }
            cleanVideos.add(
                mapOf(
                    "url" to validUrl,
                    "title" to video.title.trim().ifBlank { "Match Highlight" }.take(80),
                    "duration" to video.duration.trim().take(20)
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
        val path = "players/$uid"

        return try {
            val playerRef = db.collection("players").document(uid)
            val userRef = db.collection("users").document(uid)
            val referralRef = db.collection("referrals").document(uid)
            val referralSnap = if (!userProfile.referredByUid.isNullOrBlank()) {
                referralRef.get().await()
            } else null

            val batch = db.batch()
            if (existingPlayer == null) {
                val createMap = mutableMapOf<String, Any?>(
                    "userId" to uid,
                    "fullName" to cleanName.take(100),
                    "photoUrl" to cleanPhotoUrl,
                    "photoBase64" to photoBase64?.takeIf { it.isNotBlank() },
                    "galleryPhotos" to cleanGallery,
                    "matchVideos" to cleanVideos,
                    "age" to age,
                    "district" to cleanDistrict.take(80),
                    "townVillage" to cleanTown.take(80),
                    "allowPhoneCall" to allowPhoneCall,
                    "allowWhatsApp" to allowWhatsApp,
                    "publicPhone" to publicPhone,
                    "publicWhatsApp" to publicWhatsApp,
                    "playingRole" to playingRole,
                    "designation" to designation,
                    "battingStyle" to battingStyle,
                    "bowlingStyle" to bowlingStyle,
                    "yearsExperience" to yearsExperience.coerceIn(0, 60),
                    "achievements" to achievements.trim().take(1000),
                    "availabilityNotes" to availabilityNotes.trim().take(240),
                    "preferredFormats" to formats,
                    "bookingCharge" to bookingCharge.coerceIn(0, 500000),
                    "showBookingCharge" to showBookingCharge,
                    "availabilityStatus" to availabilityStatus,
                    "approvalStatus" to "pending",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null } as Map<String, Any>
                batch.set(playerRef, createMap)
            } else {
                val nextApprovalStatus = if (existingPlayer.approvalStatus == "rejected") "pending" else existingPlayer.approvalStatus
                val updateMap = mutableMapOf<String, Any>(
                    "fullName" to cleanName.take(100),
                    "photoUrl" to cleanPhotoUrl,
                    "galleryPhotos" to cleanGallery,
                    "matchVideos" to cleanVideos,
                    "age" to age,
                    "district" to cleanDistrict.take(80),
                    "townVillage" to cleanTown.take(80),
                    "allowPhoneCall" to allowPhoneCall,
                    "allowWhatsApp" to allowWhatsApp,
                    "publicPhone" to publicPhone,
                    "publicWhatsApp" to publicWhatsApp,
                    "playingRole" to playingRole,
                    "designation" to designation,
                    "battingStyle" to battingStyle,
                    "bowlingStyle" to bowlingStyle,
                    "yearsExperience" to yearsExperience.coerceIn(0, 60),
                    "achievements" to achievements.trim().take(1000),
                    "availabilityNotes" to availabilityNotes.trim().take(240),
                    "preferredFormats" to formats,
                    "bookingCharge" to bookingCharge.coerceIn(0, 500000),
                    "showBookingCharge" to showBookingCharge,
                    "availabilityStatus" to availabilityStatus,
                    "approvalStatus" to nextApprovalStatus,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (!photoBase64.isNullOrBlank()) {
                    updateMap["photoBase64"] = photoBase64
                }
                batch.update(playerRef, updateMap)
            }

            if (userProfile.role == "customer") {
                batch.update(
                    userRef,
                    mapOf("role" to "player", "updatedAt" to FieldValue.serverTimestamp())
                )
            }

            if (referralSnap != null && referralSnap.exists() && referralSnap.getString("status") == "Registered") {
                batch.update(
                    referralRef,
                    mapOf(
                        "status" to "Pending Verification",
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }

            val summaryRef = db.collection("user_summaries").document(uid)
            val summarySnap = summaryRef.get().await()
            if (summarySnap.exists()) {
                val summaryUpdates = mutableMapOf<String, Any>(
                    "fullName" to cleanName.take(100),
                    "username" to buildCricSquadHandle(cleanName, uid),
                    "photoUrl" to cleanPhotoUrl,
                    "role" to if (userProfile.role == "customer") "player" else userProfile.role,
                    "playingRole" to playingRole,
                    "district" to cleanDistrict.take(80),
                    "townVillage" to cleanTown.take(80),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (!photoBase64.isNullOrBlank()) {
                    summaryUpdates["photoBase64"] = photoBase64
                }
                batch.update(summaryRef, summaryUpdates)
            }

            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deletePlayerListing(playerId: String): Result<Unit> {
        val path = "players/$playerId"
        return try {
            requireUserId()
            db.collection("players").document(playerId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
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
        val docRef = db.collection("bookings").document()
        return try {
            val batch = db.batch()
            batch.set(
                docRef,
                mapOf(
                    "requesterId" to uid,
                    "requesterName" to requester.fullName.ifBlank { "Team Organizer" }.take(100),
                    "requesterPhone" to requester.phone.take(20),
                    "playerId" to player.userId,
                    "playerName" to player.fullName.take(100),
                    "playerRole" to player.playingRole.take(40),
                    "participantUids" to listOf(uid, player.userId),
                    "matchDate" to matchDate.trim().take(30),
                    "matchTime" to matchTime.trim().take(30),
                    "venueLocation" to venueLocation.trim().take(200),
                    "matchFormat" to matchFormat.trim().take(40),
                    "offeredFee" to offeredFee.coerceIn(0, 500000),
                    "matchNotes" to matchNotes.trim().take(500),
                    "status" to "Pending",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                db.collection("notifications").document(),
                mapOf(
                    "userId" to player.userId,
                    "title" to "New Match Booking Request",
                    "message" to "${requester.fullName} requested you for a $matchFormat match on $matchDate at ${venueLocation.trim().take(80)}.",
                    "category" to "booking",
                    "read" to false,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun updateBookingStatus(booking: Booking, newStatus: String): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val docRef = db.collection("bookings").document(booking.id)
        return try {
            val batch = db.batch()
            batch.update(
                docRef,
                mapOf(
                    "status" to newStatus,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            val notifyUid = if (uid == booking.playerId) booking.requesterId else booking.playerId
            batch.set(
                db.collection("notifications").document(),
                mapOf(
                    "userId" to notifyUid,
                    "title" to "Booking $newStatus",
                    "message" to "Match booking for ${booking.playerName} on ${booking.matchDate} is now $newStatus.",
                    "category" to "booking",
                    "read" to false,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docRef.path)
            Result.failure(e)
        }
    }

    // --- NOTIFICATIONS, ANNOUNCEMENTS & REPORTS ---

    suspend fun markNotificationRead(notificationId: String): Result<Unit> {
        val path = "notifications/$notificationId"
        return try {
            requireUserId()
            db.collection("notifications").document(notificationId)
                .update(mapOf("read" to true))
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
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
        val docRef = db.collection("reports").document()
        return try {
            val payload = mutableMapOf<String, Any?>(
                "reporterId" to uid,
                "reporterName" to reporterName.ifBlank { "User" }.take(100),
                "targetType" to targetType,
                "targetId" to targetId?.takeIf { it.isNotBlank() },
                "subject" to subject.trim().take(140),
                "details" to details.trim().take(1200),
                "status" to "Open",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null } as Map<String, Any>
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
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
            batch.update(
                userRef,
                mapOf(
                    "role" to newRole,
                    "suspended" to suspended,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            if (newRole == "admin") {
                batch.set(
                    adminDocRef,
                    mapOf(
                        "uid" to userId,
                        "grantedBy" to adminUid,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
            } else {
                batch.delete(adminDocRef)
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, userRef.path)
            Result.failure(e)
        }
    }

    suspend fun adminDeleteFakeAccount(userId: String): Result<Unit> {
        val path = "users/$userId"
        return try {
            val adminUid = requireUserId()
            if (userId == adminUid) {
                return Result.failure(IllegalArgumentException("You cannot remove your own admin account."))
            }
            val playerSnap = db.collection("players").document(userId).get().await()
            val summarySnap = db.collection("user_summaries").document(userId).get().await()
            val batch = db.batch()
            batch.delete(db.collection("users").document(userId))
            if (playerSnap.exists()) batch.delete(db.collection("players").document(userId))
            if (summarySnap.exists()) batch.delete(db.collection("user_summaries").document(userId))
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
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
        val docRef = db.collection("announcements").document()
        return try {
            docRef.set(
                mapOf(
                    "title" to title.trim().take(140),
                    "body" to body.trim().take(1200),
                    "priority" to priority,
                    "active" to true,
                    "authorUid" to uid,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun adminDeleteAnnouncement(announcementId: String): Result<Unit> {
        val path = "announcements/$announcementId"
        return try {
            requireUserId()
            db.collection("announcements").document(announcementId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun adminResolveReport(report: SupportReport, status: String, response: String): Result<Unit> {
        val docRef = db.collection("reports").document(report.id)
        return try {
            requireUserId()
            val batch = db.batch()
            batch.update(
                docRef,
                mapOf(
                    "status" to status,
                    "adminResponse" to response.trim().take(500),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                db.collection("notifications").document(),
                mapOf(
                    "userId" to report.reporterId,
                    "title" to "Report $status",
                    "message" to "Your ticket '${report.subject}' was marked $status. ${response.trim().take(180)}",
                    "category" to "system",
                    "read" to false,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docRef.path)
            Result.failure(e)
        }
    }
}
