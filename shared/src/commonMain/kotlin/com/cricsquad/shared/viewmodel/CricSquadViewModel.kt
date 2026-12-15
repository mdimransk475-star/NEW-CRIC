package com.cricsquad.shared.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.cricsquad.shared.data.Announcement
import com.cricsquad.shared.data.AppNotification
import com.cricsquad.shared.data.Booking
import com.cricsquad.shared.data.CartItem
import com.cricsquad.shared.data.CommerceWalletRepository
import com.cricsquad.shared.data.CricSquadConstants
import com.cricsquad.shared.data.CricSquadRepository
import com.cricsquad.shared.data.FirestoreErrorHandler
import com.cricsquad.shared.data.MatchVideo
import com.cricsquad.shared.data.Order
import com.cricsquad.shared.data.PlayerProfile
import com.cricsquad.shared.data.PreferencesManager
import com.cricsquad.shared.data.Product
import com.cricsquad.shared.data.Referral
import com.cricsquad.shared.data.SupportReport
import com.cricsquad.shared.data.UiState
import com.cricsquad.shared.data.UserProfile
import com.cricsquad.shared.data.Wallet
import com.cricsquad.shared.data.WalletTransaction
import com.cricsquad.shared.data.WithdrawalRequest
import dev.gitlive.firebase.Firebase
import dev.gitlive.firebase.auth.auth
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
    private val prefs: PreferencesManager,
    val currentUserId: String
) : ViewModel() {

    private val _busy = MutableStateFlow(false)
    val busy: StateFlow<Boolean> = _busy.asStateFlow()

    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

    private val _playerSearchQuery = MutableStateFlow("")
    val playerSearchQuery: StateFlow<String> = _playerSearchQuery.asStateFlow()

    private val _playerLocationQuery = MutableStateFlow("")
    val playerLocationQuery: StateFlow<String> = _playerLocationQuery.asStateFlow()

    private val _selectedRoleFilter = MutableStateFlow<String?>(null)
    val selectedRoleFilter: StateFlow<String?> = _selectedRoleFilter.asStateFlow()

    val darkMode: StateFlow<Boolean> = prefs.darkModeFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), true)

    val pendingRefCode: StateFlow<String> = prefs.pendingRefCodeFlow
        .map { it.orEmpty() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), "")

    val cartItems: StateFlow<List<CartItem>> = prefs.cartFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), emptyList())

    // --- USER STREAMS ---

    val userProfileState: StateFlow<UiState<UserProfile?>> =
        repo.observeUserProfile(currentUserId).toUiState("user profile")

    private val adminDocExists: StateFlow<Boolean> =
        repo.observeIsAdminDoc(currentUserId)
            .catch { error ->
                FirestoreErrorHandler.logAndMessage("observeIsAdminDoc", error)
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

    // --- ADMIN-ONLY STREAMS ---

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

    init {
        viewModelScope.launch {
            repo.ensureUserProfileAndWallet().onFailure { err ->
                _snackbarMessage.value = err.message ?: "Failed to initialize account"
            }
        }
    }

    private fun <T> Flow<T>.toUiState(label: String): StateFlow<UiState<T>> =
        this.map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val msg = FirestoreErrorHandler.logAndMessage("observing $label", error)
                emit(UiState.Error(msg))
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
                .onFailure { _snackbarMessage.value = it.message ?: "Action failed" }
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

    private fun runMutation(successMessage: String, block: suspend () -> Result<Unit>) {
        viewModelScope.launch {
            _busy.value = true
            block()
                .onSuccess { _snackbarMessage.value = successMessage }
                .onFailure { _snackbarMessage.value = it.message ?: "Operation failed" }
            _busy.value = false
        }
    }

    private companion object {
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
