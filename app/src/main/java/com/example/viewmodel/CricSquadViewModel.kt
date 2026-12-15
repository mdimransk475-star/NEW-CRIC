package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.Announcement
import com.example.data.AppNotification
import com.example.data.Booking
import com.example.data.CartItem
import com.example.data.CommerceWalletRepository
import com.example.data.CricSquadConstants
import com.example.data.CricSquadRepository
import com.example.data.FollowRecord
import com.example.data.MatchVideo
import com.example.data.Order
import com.example.data.PlayerProfile
import com.example.data.Post
import com.example.data.PostComment
import com.example.data.PreferencesManager
import com.example.data.Product
import com.example.data.Referral
import com.example.data.SocialRepository
import com.example.data.Story
import com.example.data.StoryView
import com.example.data.SupportReport
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.data.UserSummary
import com.example.data.Wallet
import com.example.data.WalletTransaction
import com.example.data.WithdrawalRequest
import com.example.data.buildCricSquadHandle
import com.example.data.unwrapFirestoreThrowable
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class CricSquadViewModel(
    private val repo: CricSquadRepository,
    private val commerceRepo: CommerceWalletRepository,
    private val socialRepo: SocialRepository,
    private val prefs: PreferencesManager,
    val currentUserId: String
) : ViewModel() {

    private val _busy = MutableStateFlow(false)
    val busy: StateFlow<Boolean> = _busy.asStateFlow()

    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

    // Quick search handoff from Home -> Find Players
    private val _playerSearchQuery = MutableStateFlow("")
    val playerSearchQuery: StateFlow<String> = _playerSearchQuery.asStateFlow()

    private val _playerLocationQuery = MutableStateFlow("")
    val playerLocationQuery: StateFlow<String> = _playerLocationQuery.asStateFlow()

    private val _selectedRoleFilter = MutableStateFlow<String?>(null)
    val selectedRoleFilter: StateFlow<String?> = _selectedRoleFilter.asStateFlow()

    val darkMode: StateFlow<Boolean> = prefs.darkModeFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), true)

    val pendingRefCode: StateFlow<String> = prefs.pendingRefCodeFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), "")

    val cartItems: StateFlow<List<CartItem>> = prefs.cartItemsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), emptyList())

    // --- USER STREAMS ---

    val userProfileState: StateFlow<UiState<UserProfile?>> =
        repo.observeUserProfile(currentUserId).toUiState("user profile")

    private val adminDocExists: StateFlow<Boolean> =
        repo.observeIsAdminDoc(currentUserId)
            .catch { error ->
                unwrapFirestoreThrowable(error)
                emit(false)
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), false)

    val isAdmin: StateFlow<Boolean> = combine(userProfileState, adminDocExists) { profileState, docExists ->
        val authUser = Firebase.auth.currentUser
        val bootstrapped = authUser?.email.equals(CricSquadConstants.BOOTSTRAPPED_ADMIN_EMAIL, ignoreCase = true) &&
            (authUser?.isEmailVerified == true)
        val roleAdmin = (profileState as? UiState.Success)?.data?.role == "admin"
        bootstrapped || docExists || roleAdmin
    }.distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), false)

    val myPlayerState: StateFlow<UiState<PlayerProfile?>> =
        repo.observeMyPlayerProfile(currentUserId).toUiState("player profile")

    val approvedPlayersState: StateFlow<UiState<List<PlayerProfile>>> =
        repo.observeApprovedPlayers().toUiState("players")

    val myBookingsState: StateFlow<UiState<List<Booking>>> =
        repo.observeMyBookings(currentUserId).toUiState("bookings")

    val myReferralsState: StateFlow<UiState<List<Referral>>> =
        commerceRepo.observeMyReferrals(currentUserId).toUiState("referrals")

    val walletState: StateFlow<UiState<Wallet?>> =
        commerceRepo.observeWallet(currentUserId).toUiState("wallet")

    val walletTransactionsState: StateFlow<UiState<List<WalletTransaction>>> =
        commerceRepo.observeWalletTransactions(currentUserId).toUiState("wallet transactions")

    val myWithdrawalsState: StateFlow<UiState<List<WithdrawalRequest>>> =
        commerceRepo.observeMyWithdrawals(currentUserId).toUiState("withdrawals")

    val activeProductsState: StateFlow<UiState<List<Product>>> =
        commerceRepo.observeActiveProducts().toUiState("products")

    val myOrdersState: StateFlow<UiState<List<Order>>> =
        commerceRepo.observeMyOrders(currentUserId).toUiState("orders")

    val notificationsState: StateFlow<UiState<List<AppNotification>>> =
        repo.observeNotifications(currentUserId).toUiState("notifications")

    val announcementsState: StateFlow<UiState<List<Announcement>>> =
        repo.observeActiveAnnouncements().toUiState("announcements")

    val myReportsState: StateFlow<UiState<List<SupportReport>>> =
        repo.observeMyReports(currentUserId).toUiState("reports")

    // --- SOCIAL NETWORK STREAMS ---

    val userSummariesState: StateFlow<UiState<List<UserSummary>>> =
        socialRepo.observeAllUserSummaries().toUiState("profiles")

    val myFollowingIds: StateFlow<Set<String>> =
        socialRepo.observeMyFollowingIds(currentUserId)
            .catch { error ->
                unwrapFirestoreThrowable(error)
                emit(emptySet())
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), emptySet())

    val allPostsState: StateFlow<UiState<List<Post>>> =
        socialRepo.observeAllPosts().toUiState("posts")

    val activeStoriesState: StateFlow<UiState<List<Story>>> =
        socialRepo.observeActiveStories().toUiState("stories")

    // --- ADMIN-ONLY STREAMS (Gated so non-admins never attach admin listeners) ---

    val adminUsersState: StateFlow<UiState<List<UserProfile>>> =
        isAdmin.flatMapLatest { admin ->
            if (admin) repo.observeAllUsers() else flowOf(emptyList())
        }.toUiState("all users")

    val adminPlayersState: StateFlow<UiState<List<PlayerProfile>>> =
        isAdmin.flatMapLatest { admin ->
            if (admin) repo.observeAllPlayers() else flowOf(emptyList())
        }.toUiState("all players")

    val adminBookingsState: StateFlow<UiState<List<Booking>>> =
        isAdmin.flatMapLatest { admin ->
            if (admin) repo.observeAllBookings() else flowOf(emptyList())
        }.toUiState("all bookings")

    val adminReferralsState: StateFlow<UiState<List<Referral>>> =
        isAdmin.flatMapLatest { admin ->
            if (admin) commerceRepo.observeAllReferrals() else flowOf(emptyList())
        }.toUiState("all referrals")

    val adminWithdrawalsState: StateFlow<UiState<List<WithdrawalRequest>>> =
        isAdmin.flatMapLatest { admin ->
            if (admin) commerceRepo.observeAllWithdrawals() else flowOf(emptyList())
        }.toUiState("all withdrawals")

    val adminProductsState: StateFlow<UiState<List<Product>>> =
        isAdmin.flatMapLatest { admin ->
            if (admin) commerceRepo.observeAllProducts() else flowOf(emptyList())
        }.toUiState("all products")

    val adminOrdersState: StateFlow<UiState<List<Order>>> =
        isAdmin.flatMapLatest { admin ->
            if (admin) commerceRepo.observeAllOrders() else flowOf(emptyList())
        }.toUiState("all orders")

    val adminAnnouncementsState: StateFlow<UiState<List<Announcement>>> =
        isAdmin.flatMapLatest { admin ->
            if (admin) repo.observeAllAnnouncements() else flowOf(emptyList())
        }.toUiState("all announcements")

    val adminReportsState: StateFlow<UiState<List<SupportReport>>> =
        isAdmin.flatMapLatest { admin ->
            if (admin) repo.observeAllReports() else flowOf(emptyList())
        }.toUiState("all reports")

    val adminStoriesState: StateFlow<UiState<List<Story>>> =
        isAdmin.flatMapLatest { admin ->
            if (admin) socialRepo.observeAllStoriesForAdmin() else flowOf(emptyList())
        }.toUiState("all stories")

    init {
        viewModelScope.launch {
            repo.ensureUserProfileAndWallet().onFailure { err ->
                _snackbarMessage.value = err.localizedMessage ?: "Failed to initialize account"
            }
        }
    }

    private fun <T> Flow<T>.toUiState(label: String): StateFlow<UiState<T>> =
        this.map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val root = unwrapFirestoreThrowable(error)
                Log.w(TAG, "Error observing $label", root)
                emit(UiState.Error(root.message ?: "Failed to load $label"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading
            )

    fun clearMessage() {
        _snackbarMessage.value = null
    }

    fun showMessage(msg: String) {
        _snackbarMessage.value = msg
    }

    fun setPlayerFilters(search: String? = null, location: String? = null, role: String? = null) {
        if (search != null) _playerSearchQuery.value = search
        if (location != null) _playerLocationQuery.value = location
        _selectedRoleFilter.value = role
    }

    fun toggleDarkMode(enabled: Boolean) {
        viewModelScope.launch { prefs.setDarkMode(enabled) }
    }

    // --- ONBOARDING & ACCOUNT ---

    fun completeOnboarding(
        fullName: String,
        phone: String,
        whatsapp: String,
        district: String,
        townVillage: String,
        referredByCode: String,
        onSuccess: () -> Unit = {}
    ) {
        val existing = (userProfileState.value as? UiState.Success)?.data ?: return
        runMutation("Profile saved successfully!") {
            repo.completeOnboardingWithUniquePhones(
                fullName = fullName,
                phone = phone,
                whatsapp = whatsapp,
                district = district,
                townVillage = townVillage,
                referredByCodeInput = referredByCode,
                existingProfile = existing
            ).also { res ->
                if (res.isSuccess) {
                    prefs.setPendingRefCode("")
                    onSuccess()
                }
            }
        }
    }

    // --- PLAYER PROFILE ---

    fun savePlayerProfile(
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
        availabilityStatus: String,
        onSuccess: () -> Unit = {}
    ) {
        val user = (userProfileState.value as? UiState.Success)?.data ?: return
        val existingPlayer = (myPlayerState.value as? UiState.Success)?.data
        val successMsg = if (existingPlayer == null) {
            "Player profile submitted for Admin verification!"
        } else {
            "Player profile updated in Cloud!"
        }
        runMutation(successMsg) {
            repo.savePlayerProfile(
                userProfile = user,
                existingPlayer = existingPlayer,
                fullName = fullName,
                photoUrl = photoUrl,
                photoBase64 = photoBase64,
                galleryPhotos = galleryPhotos,
                matchVideos = matchVideos,
                age = age,
                district = district,
                townVillage = townVillage,
                phoneInput = phoneInput,
                whatsappInput = whatsappInput,
                allowPhoneCall = allowPhoneCall,
                allowWhatsApp = allowWhatsApp,
                playingRole = playingRole,
                designation = designation,
                battingStyle = battingStyle,
                bowlingStyle = bowlingStyle,
                yearsExperience = yearsExperience,
                achievements = achievements,
                availabilityNotes = availabilityNotes,
                preferredFormats = preferredFormats,
                bookingCharge = bookingCharge,
                showBookingCharge = showBookingCharge,
                availabilityStatus = availabilityStatus
            ).also { if (it.isSuccess) onSuccess() }
        }
    }

    fun deletePlayerListing(playerId: String) {
        runMutation("Player listing removed.") {
            repo.deletePlayerListing(playerId)
        }
    }

    // --- BOOKINGS ---

    fun createBooking(
        player: PlayerProfile,
        matchDate: String,
        matchTime: String,
        venueLocation: String,
        matchFormat: String,
        offeredFee: Int,
        matchNotes: String,
        onSuccess: () -> Unit = {}
    ) {
        val requester = (userProfileState.value as? UiState.Success)?.data ?: return
        runMutation("Booking request sent to ${player.fullName}!") {
            repo.createBooking(
                requester = requester,
                player = player,
                matchDate = matchDate,
                matchTime = matchTime,
                venueLocation = venueLocation,
                matchFormat = matchFormat,
                offeredFee = offeredFee,
                matchNotes = matchNotes
            ).also { if (it.isSuccess) onSuccess() }
        }
    }

    fun updateBookingStatus(booking: Booking, newStatus: String) {
        runMutation("Booking marked as $newStatus.") {
            repo.updateBookingStatus(booking, newStatus)
        }
    }

    // --- WALLET & WITHDRAWALS ---

    fun submitWithdrawal(
        amount: Int,
        method: String,
        upiId: String,
        bankAccountName: String,
        bankAccountNumber: String,
        bankIfsc: String,
        onSuccess: () -> Unit = {}
    ) {
        val userName = (userProfileState.value as? UiState.Success)?.data?.fullName ?: "User"
        runMutation("Withdrawal request for ₹$amount submitted!") {
            commerceRepo.submitWithdrawalRequest(
                userName = userName,
                amount = amount,
                method = method,
                upiId = upiId,
                bankAccountName = bankAccountName,
                bankAccountNumber = bankAccountNumber,
                bankIfsc = bankIfsc
            ).also { if (it.isSuccess) onSuccess() }
        }
    }

    // --- CART & STORE ---

    fun addToCart(product: Product) {
        if (product.stock <= 0) {
            _snackbarMessage.value = "${product.name} is currently out of stock."
            return
        }
        viewModelScope.launch {
            val current = cartItems.value.toMutableList()
            val idx = current.indexOfFirst { it.productId == product.id }
            if (idx >= 0) {
                val existing = current[idx]
                if (existing.quantity >= product.stock) {
                    _snackbarMessage.value = "Reached available stock limit (${product.stock})."
                    return@launch
                }
                current[idx] = existing.copy(
                    quantity = existing.quantity + 1,
                    stock = product.stock,
                    regularPrice = product.regularPrice,
                    discountedPrice = product.discountedPrice
                )
            } else {
                current.add(
                    CartItem(
                        productId = product.id,
                        productName = product.name,
                        category = product.category,
                        regularPrice = product.regularPrice,
                        discountedPrice = product.discountedPrice,
                        stock = product.stock,
                        quantity = 1,
                        photoBase64 = product.photosBase64.firstOrNull().orEmpty()
                    )
                )
            }
            prefs.saveCart(current)
            _snackbarMessage.value = "Added ${product.name} to cart."
        }
    }

    fun updateCartQuantity(productId: String, delta: Int) {
        viewModelScope.launch {
            val current = cartItems.value.toMutableList()
            val idx = current.indexOfFirst { it.productId == productId }
            if (idx < 0) return@launch
            val item = current[idx]
            val nextQty = item.quantity + delta
            if (nextQty <= 0) {
                current.removeAt(idx)
            } else if (nextQty > item.stock) {
                _snackbarMessage.value = "Only ${item.stock} available in stock."
                return@launch
            } else {
                current[idx] = item.copy(quantity = nextQty)
            }
            prefs.saveCart(current)
        }
    }

    fun placeOrder(
        customerName: String,
        customerPhone: String,
        district: String,
        townVillage: String,
        pinCode: String,
        addressLine: String,
        paymentMethod: String,
        upiTransactionId: String,
        onSuccess: () -> Unit = {}
    ) {
        val items = cartItems.value
        runMutation("Order placed successfully!") {
            commerceRepo.placeOrder(
                cartItems = items,
                customerName = customerName,
                customerPhone = customerPhone,
                district = district,
                townVillage = townVillage,
                pinCode = pinCode,
                addressLine = addressLine,
                paymentMethod = paymentMethod,
                upiTransactionId = upiTransactionId
            ).also { res ->
                if (res.isSuccess) {
                    prefs.clearCart()
                    onSuccess()
                }
            }.map { Unit }
        }
    }

    fun cancelOrder(order: Order) {
        runMutation("Order cancelled and stock restored.") {
            commerceRepo.cancelOrder(order)
        }
    }

    // --- NOTIFICATIONS & REPORTS ---

    fun markNotificationRead(id: String) {
        viewModelScope.launch { repo.markNotificationRead(id) }
    }

    fun submitSupportReport(
        targetType: String,
        targetId: String?,
        subject: String,
        details: String,
        onSuccess: () -> Unit = {}
    ) {
        val reporterName = (userProfileState.value as? UiState.Success)?.data?.fullName ?: "User"
        runMutation("Ticket submitted. Our team will review it shortly.") {
            repo.submitSupportReport(reporterName, targetType, targetId, subject, details)
                .also { if (it.isSuccess) onSuccess() }
        }
    }

    // --- ADMIN ACTIONS ---

    fun adminReviewPlayer(player: PlayerProfile, approve: Boolean, reason: String = "") {
        viewModelScope.launch {
            _busy.value = true
            commerceRepo.adminReviewPlayer(player, approve, reason)
                .onSuccess { referralPaid ->
                    _snackbarMessage.value = when {
                        approve && referralPaid -> "${player.fullName} approved & ₹100 referral bonus credited!"
                        approve -> "${player.fullName} approved and published."
                        else -> "${player.fullName} rejected."
                    }
                }
                .onFailure { _snackbarMessage.value = it.localizedMessage ?: "Action failed" }
            _busy.value = false
        }
    }

    fun adminUpdateUser(userId: String, newRole: String, suspended: Boolean) {
        runMutation("User updated successfully.") {
            repo.adminUpdateUser(userId, newRole, suspended)
        }
    }

    fun adminProcessWithdrawal(
        request: WithdrawalRequest,
        approve: Boolean,
        payoutRefId: String,
        adminNote: String
    ) {
        val msg = if (approve) "Withdrawal approved & payout logged." else "Withdrawal rejected & balance refunded."
        runMutation(msg) {
            commerceRepo.adminProcessWithdrawal(request, approve, payoutRefId, adminNote)
        }
    }

    fun adminSaveProduct(
        existingProductId: String?,
        name: String,
        category: String,
        description: String,
        specifications: String,
        regularPrice: Int,
        discountedPrice: Int,
        stock: Int,
        photosBase64: List<String>,
        active: Boolean,
        onSuccess: () -> Unit = {}
    ) {
        runMutation(if (existingProductId == null) "Product added to store!" else "Product updated!") {
            commerceRepo.adminSaveProduct(
                existingProductId, name, category, description, specifications,
                regularPrice, discountedPrice, stock, photosBase64, active
            ).also { if (it.isSuccess) onSuccess() }
        }
    }

    fun adminDeleteProduct(productId: String) {
        runMutation("Product removed from catalog.") {
            commerceRepo.adminDeleteProduct(productId)
        }
    }

    fun adminUpdateOrderStatus(order: Order, newStatus: String, trackingNote: String) {
        runMutation("Order updated to $newStatus.") {
            commerceRepo.adminUpdateOrderStatus(order, newStatus, trackingNote)
        }
    }

    fun adminPublishAnnouncement(title: String, body: String, priority: String, onSuccess: () -> Unit = {}) {
        runMutation("Announcement published to all users!") {
            repo.adminPublishAnnouncement(title, body, priority).also { if (it.isSuccess) onSuccess() }
        }
    }

    fun adminDeleteAnnouncement(id: String) {
        runMutation("Announcement removed.") {
            repo.adminDeleteAnnouncement(id)
        }
    }

    fun adminResolveReport(report: SupportReport, status: String, response: String) {
        runMutation("Report marked $status.") {
            repo.adminResolveReport(report, status, response)
        }
    }

    fun adminDeleteFakeAccount(userId: String) {
        runMutation("Account removed.") {
            repo.adminDeleteFakeAccount(userId)
        }
    }

    // --- SOCIAL ACTIONS: FOLLOW, POSTS, COMMENTS & STORIES ---

    fun observeFollowersFor(userId: String): Flow<List<FollowRecord>> = socialRepo.observeFollowers(userId)

    fun observeFollowingFor(userId: String): Flow<List<FollowRecord>> = socialRepo.observeFollowing(userId)

    fun observeIsPostLiked(postId: String): Flow<Boolean> = socialRepo.observeIsPostLikedByUser(postId, currentUserId)

    fun observePostComments(postId: String): Flow<List<PostComment>> = socialRepo.observePostComments(postId)

    fun observeStoryViews(storyId: String): Flow<List<StoryView>> = socialRepo.observeStoryViews(storyId)

    fun toggleFollow(
        targetUserId: String,
        targetName: String,
        targetUsername: String = buildCricSquadHandle(targetName, targetUserId),
        targetPhotoBase64: String? = null
    ) {
        val currentUser = (userProfileState.value as? UiState.Success)?.data ?: return
        val myPlayer = (myPlayerState.value as? UiState.Success)?.data
        viewModelScope.launch {
            _busy.value = true
            socialRepo.toggleFollow(
                currentUser = currentUser,
                myPlayer = myPlayer,
                targetUserId = targetUserId,
                targetName = targetName,
                targetUsername = targetUsername,
                targetPhotoBase64 = targetPhotoBase64
            ).onSuccess { nowFollowed ->
                _snackbarMessage.value = if (nowFollowed) "Following $targetName" else "Unfollowed $targetName"
            }.onFailure { err ->
                _snackbarMessage.value = err.localizedMessage ?: "Unable to update follow status"
            }
            _busy.value = false
        }
    }

    fun createPost(
        postType: String,
        caption: String,
        mediaUrl: String,
        photoBase64: String?,
        onSuccess: () -> Unit = {}
    ) {
        val currentUser = (userProfileState.value as? UiState.Success)?.data ?: return
        val myPlayer = (myPlayerState.value as? UiState.Success)?.data
        runMutation("Post published to CricSquad!") {
            socialRepo.createPost(currentUser, myPlayer, postType, caption, mediaUrl, photoBase64)
                .also { if (it.isSuccess) onSuccess() }
        }
    }

    fun deletePost(post: Post) {
        runMutation("Post deleted.") {
            socialRepo.deletePost(post)
        }
    }

    fun deletePost(postId: String) {
        val post = (allPostsState.value as? UiState.Success)?.data?.find { it.id == postId }
            ?: Post(id = postId)
        deletePost(post)
    }

    fun togglePostLike(post: Post) {
        val currentUser = (userProfileState.value as? UiState.Success)?.data ?: return
        viewModelScope.launch {
            socialRepo.togglePostLike(post.id, currentUser).onFailure { err ->
                _snackbarMessage.value = err.localizedMessage ?: "Failed to update like"
            }
        }
    }

    fun addComment(postId: String, text: String, onSuccess: () -> Unit = {}) {
        val currentUser = (userProfileState.value as? UiState.Success)?.data ?: return
        val myPlayer = (myPlayerState.value as? UiState.Success)?.data
        runMutation("Comment posted.") {
            socialRepo.addComment(postId, currentUser, myPlayer, text)
                .also { if (it.isSuccess) onSuccess() }
        }
    }

    fun deleteComment(postId: String, commentId: String) {
        runMutation("Comment removed.") {
            socialRepo.deleteComment(postId, commentId)
        }
    }

    fun createStory(
        storyType: String,
        textContent: String,
        caption: String,
        mediaUrl: String,
        photoBase64: String?,
        backgroundTone: String,
        onSuccess: () -> Unit = {}
    ) {
        val currentUser = (userProfileState.value as? UiState.Success)?.data ?: return
        val myPlayer = (myPlayerState.value as? UiState.Success)?.data
        runMutation("Status published for 24 hours!") {
            socialRepo.createStory(currentUser, myPlayer, storyType, textContent, caption, mediaUrl, photoBase64, backgroundTone)
                .also { if (it.isSuccess) onSuccess() }
        }
    }

    fun deleteStory(storyId: String) {
        runMutation("Status deleted.") {
            socialRepo.deleteStory(storyId)
        }
    }

    fun recordStoryView(story: Story) {
        val currentUser = (userProfileState.value as? UiState.Success)?.data ?: return
        val myPlayer = (myPlayerState.value as? UiState.Success)?.data
        viewModelScope.launch {
            socialRepo.recordStoryView(story, currentUser, myPlayer)
        }
    }

    private fun runMutation(successMessage: String, block: suspend () -> Result<Unit>) {
        viewModelScope.launch {
            _busy.value = true
            block()
                .onSuccess { _snackbarMessage.value = successMessage }
                .onFailure { _snackbarMessage.value = it.localizedMessage ?: "Operation failed" }
            _busy.value = false
        }
    }

    private companion object {
        const val TAG = "CricSquadVM"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
