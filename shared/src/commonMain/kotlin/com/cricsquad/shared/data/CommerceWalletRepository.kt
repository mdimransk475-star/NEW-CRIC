package com.cricsquad.shared.data

import dev.gitlive.firebase.Firebase
import dev.gitlive.firebase.auth.FirebaseAuth
import dev.gitlive.firebase.auth.auth
import dev.gitlive.firebase.firestore.DocumentSnapshot
import dev.gitlive.firebase.firestore.FieldValue
import dev.gitlive.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map

class CommerceWalletRepository(
    private val db: FirebaseFirestore = createCricSquadFirestore(),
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

    // --- USER STREAMS ---

    fun observeWallet(userId: String): Flow<Wallet?> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("wallets").document(userId)
                .snapshots
                .map { snap -> if (snap.exists) snap.toWallet() else null }
                .logFirestoreErrors("GET wallets/$userId", uid)
        )
    }

    fun observeWalletTransactions(userId: String): Flow<List<WalletTransaction>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("wallet_transactions")
                .where { "userId" equalTo userId }
                .snapshots
                .map { snap ->
                    snap.documents.map { it.toWalletTransaction() }
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .logFirestoreErrors("LIST wallet_transactions", uid)
        )
    }

    fun observeMyReferrals(userId: String): Flow<List<Referral>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("referrals")
                .where { "referrerUid" equalTo userId }
                .snapshots
                .map { snap ->
                    snap.documents.map { it.toReferral() }
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .logFirestoreErrors("LIST referrals", uid)
        )
    }

    fun observeMyWithdrawals(userId: String): Flow<List<WithdrawalRequest>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("withdrawals")
                .where { "userId" equalTo userId }
                .snapshots
                .map { snap ->
                    snap.documents.map { it.toWithdrawalRequest() }
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .logFirestoreErrors("LIST withdrawals", uid)
        )
    }

    fun observeActiveProducts(): Flow<List<Product>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("products")
                .where { "active" equalTo true }
                .snapshots
                .map { snap ->
                    snap.documents.map { it.toProduct() }
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .logFirestoreErrors("LIST products", uid)
        )
    }

    fun observeMyOrders(userId: String): Flow<List<Order>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("orders")
                .where { "userId" equalTo userId }
                .snapshots
                .map { snap ->
                    snap.documents.map { it.toOrder() }
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .logFirestoreErrors("LIST orders", uid)
        )
    }

    // --- ADMIN STREAMS ---

    fun observeAllReferrals(): Flow<List<Referral>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("referrals").snapshots
                .map { snap ->
                    snap.documents.map { it.toReferral() }
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .logFirestoreErrors("LIST all referrals", uid)
        )
    }

    fun observeAllWithdrawals(): Flow<List<WithdrawalRequest>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("withdrawals").snapshots
                .map { snap ->
                    snap.documents.map { it.toWithdrawalRequest() }
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .logFirestoreErrors("LIST all withdrawals", uid)
        )
    }

    fun observeAllProducts(): Flow<List<Product>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("products").snapshots
                .map { snap ->
                    snap.documents.map { it.toProduct() }
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .logFirestoreErrors("LIST all products", uid)
        )
    }

    fun observeAllOrders(): Flow<List<Order>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("orders").snapshots
                .map { snap ->
                    snap.documents.map { it.toOrder() }
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .logFirestoreErrors("LIST all orders", uid)
        )
    }

    // --- ATOMIC PLAYER APPROVAL + ₹100 REFERRAL PAYOUT ---

    suspend fun adminReviewPlayer(
        player: PlayerProfile,
        approve: Boolean,
        rejectionReason: String = ""
    ): Result<Boolean> {
        return try {
            requireUserId()
            var referralPaidOut = false
            val playerRef = db.collection("players").document(player.userId)
            val referralRef = db.collection("referrals").document(player.userId)

            db.runTransaction {
                val playerSnap = get(playerRef)
                if (!playerSnap.exists) throw IllegalStateException("Player listing not found.")

                val referralSnap = get(referralRef)
                var referrerUid: String? = null
                var referrerWalletSnap: DocumentSnapshot? = null

                if (referralSnap.exists) {
                    val alreadyCredited = runCatching { referralSnap.get<Boolean?>("rewardCredited") }.getOrNull() ?: false
                    val refStatus = runCatching { referralSnap.get<String?>("status") }.getOrNull() ?: ""
                    if (approve && !alreadyCredited && (refStatus == "Pending Verification" || refStatus == "Registered")) {
                        referrerUid = runCatching { referralSnap.get<String?>("referrerUid") }.getOrNull()
                        if (!referrerUid.isNullOrBlank()) {
                            referrerWalletSnap = get(db.collection("wallets").document(referrerUid!!))
                        }
                    }
                }

                val newApprovalStatus = if (approve) "approved" else "rejected"
                updateFields(playerRef) {
                    "approvalStatus" to newApprovalStatus
                    "rejectionReason" to if (approve) "" else rejectionReason.trim().take(300)
                    "updatedAt" to FieldValue.serverTimestamp
                }

                set(
                    db.collection("notifications").document,
                    NotificationCreatePayload(
                        userId = player.userId,
                        title = if (approve) "Player Profile Approved!" else "Player Profile Rejected",
                        message = if (approve) {
                            "Congratulations! Your CricSquad player profile is now live on Find Players."
                        } else {
                            "Your player profile needs updates: ${rejectionReason.ifBlank { "Please verify your details and resubmit." }}"
                        },
                        category = "player"
                    )
                ) { encodeDefaults = true }

                if (referralSnap.exists) {
                    val alreadyCredited = runCatching { referralSnap.get<Boolean?>("rewardCredited") }.getOrNull() ?: false
                    if (approve && !alreadyCredited && !referrerUid.isNullOrBlank()) {
                        val reward = CricSquadConstants.REFERRAL_REWARD_INR
                        val rUid = referrerUid!!
                        updateFields(referralRef) {
                            "status" to "Approved"
                            "rewardCredited" to true
                            "updatedAt" to FieldValue.serverTimestamp
                        }
                        val walletRef = db.collection("wallets").document(rUid)
                        if (referrerWalletSnap != null && referrerWalletSnap!!.exists) {
                            val currentBalance = (runCatching { referrerWalletSnap!!.get<Long?>("balance") }.getOrNull() ?: 0L).toInt()
                            val currentEarned = (runCatching { referrerWalletSnap!!.get<Long?>("totalEarned") }.getOrNull() ?: 0L).toInt()
                            updateFields(walletRef) {
                                "balance" to (currentBalance + reward)
                                "totalEarned" to (currentEarned + reward)
                                "updatedAt" to FieldValue.serverTimestamp
                            }
                        } else {
                            set(
                                walletRef,
                                WalletCreatePayload(
                                    userId = rUid,
                                    balance = reward,
                                    totalEarned = reward,
                                    totalWithdrawn = 0,
                                    pendingWithdrawal = 0
                                )
                            ) { encodeDefaults = true }
                        }
                        set(
                            db.collection("wallet_transactions").document,
                            WalletTxCreatePayload(
                                userId = rUid,
                                type = "Referral Bonus",
                                amount = reward,
                                direction = "credit",
                                description = "₹$reward referral bonus for verified player ${player.fullName}",
                                referenceId = player.userId
                            )
                        ) { encodeDefaults = true }
                        set(
                            db.collection("notifications").document,
                            NotificationCreatePayload(
                                userId = rUid,
                                title = "₹100 Referral Bonus Credited!",
                                message = "${player.fullName} was approved as a CricSquad player. ₹100 has been added to your wallet.",
                                category = "referral"
                            )
                        ) { encodeDefaults = true }
                        referralPaidOut = true
                    } else if (!approve && !alreadyCredited) {
                        updateFields(referralRef) {
                            "status" to "Rejected"
                            "updatedAt" to FieldValue.serverTimestamp
                        }
                    }
                }
            }
            Result.success(referralPaidOut)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            FirestoreErrorHandler.logAndMessage("adminReviewPlayer players/${player.userId}", e)
            Result.failure(e)
        }
    }

    // --- WALLET WITHDRAWALS (ATOMIC) ---

    suspend fun submitWithdrawalRequest(
        userName: String,
        amount: Int,
        method: String,
        upiId: String,
        bankAccountName: String,
        bankAccountNumber: String,
        bankIfsc: String
    ): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        if (amount < CricSquadConstants.MIN_WITHDRAWAL_INR) {
            return Result.failure(IllegalArgumentException("Minimum withdrawal amount is ₹${CricSquadConstants.MIN_WITHDRAWAL_INR}."))
        }
        if (method == "UPI" && upiId.trim().length < 4) {
            return Result.failure(IllegalArgumentException("Enter a valid UPI ID."))
        }
        if (method == "Bank Transfer" && (bankAccountName.trim().length < 2 || bankAccountNumber.trim().length < 6 || bankIfsc.trim().length < 6)) {
            return Result.failure(IllegalArgumentException("Enter valid Bank Account Name, Account Number, and IFSC code."))
        }

        val walletRef = db.collection("wallets").document(uid)
        val withdrawalRef = db.collection("withdrawals").document
        val txRef = db.collection("wallet_transactions").document

        return try {
            db.runTransaction {
                val walletSnap = get(walletRef)
                val currentBalance = (runCatching { walletSnap.get<Long?>("balance") }.getOrNull() ?: 0L).toInt()
                val currentPending = (runCatching { walletSnap.get<Long?>("pendingWithdrawal") }.getOrNull() ?: 0L).toInt()
                if (currentBalance < amount) {
                    throw IllegalArgumentException("Insufficient available balance (₹$currentBalance).")
                }

                updateFields(walletRef) {
                    "balance" to (currentBalance - amount)
                    "pendingWithdrawal" to (currentPending + amount)
                    "updatedAt" to FieldValue.serverTimestamp
                }

                set(
                    withdrawalRef,
                    WithdrawalCreatePayload(
                        userId = uid,
                        userName = userName.ifBlank { "User" }.take(100),
                        amount = amount,
                        method = method,
                        upiId = upiId.trim().takeIf { method == "UPI" && it.isNotBlank() },
                        bankAccountName = bankAccountName.trim().takeIf { method == "Bank Transfer" && it.isNotBlank() },
                        bankAccountNumber = bankAccountNumber.trim().takeIf { method == "Bank Transfer" && it.isNotBlank() },
                        bankIfsc = bankIfsc.trim().uppercase().takeIf { method == "Bank Transfer" && it.isNotBlank() },
                        status = "Pending"
                    )
                ) { encodeDefaults = true }

                set(
                    txRef,
                    WalletTxCreatePayload(
                        userId = uid,
                        type = "Withdrawal",
                        amount = amount,
                        direction = "debit",
                        description = "Withdrawal request via $method",
                        referenceId = withdrawalRef.id
                    )
                ) { encodeDefaults = true }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            FirestoreErrorHandler.logAndMessage("submitWithdrawalRequest", e)
            Result.failure(e)
        }
    }

    suspend fun adminProcessWithdrawal(
        request: WithdrawalRequest,
        approve: Boolean,
        payoutRefId: String,
        adminNote: String
    ): Result<Unit> {
        val withdrawalRef = db.collection("withdrawals").document(request.id)
        val walletRef = db.collection("wallets").document(request.userId)
        return try {
            requireUserId()
            if (approve && payoutRefId.trim().length < 3) {
                return Result.failure(IllegalArgumentException("Enter a payout reference / UTR ID to approve."))
            }
            db.runTransaction {
                val wSnap = get(withdrawalRef)
                if (runCatching { wSnap.get<String?>("status") }.getOrNull() != "Pending") {
                    throw IllegalStateException("This withdrawal request has already been processed.")
                }
                val walletSnap = get(walletRef)
                val balance = (runCatching { walletSnap.get<Long?>("balance") }.getOrNull() ?: 0L).toInt()
                val pending = (runCatching { walletSnap.get<Long?>("pendingWithdrawal") }.getOrNull() ?: 0L).toInt()
                val withdrawn = (runCatching { walletSnap.get<Long?>("totalWithdrawn") }.getOrNull() ?: 0L).toInt()

                if (approve) {
                    updateFields(withdrawalRef) {
                        "status" to "Approved"
                        "payoutReferenceId" to payoutRefId.trim().take(100)
                        "adminNote" to adminNote.trim().take(300)
                        "updatedAt" to FieldValue.serverTimestamp
                    }
                    updateFields(walletRef) {
                        "pendingWithdrawal" to (pending - request.amount).coerceAtLeast(0)
                        "totalWithdrawn" to (withdrawn + request.amount)
                        "updatedAt" to FieldValue.serverTimestamp
                    }
                    set(
                        db.collection("notifications").document,
                        NotificationCreatePayload(
                            userId = request.userId,
                            title = "Withdrawal Approved (₹${request.amount})",
                            message = "Your ₹${request.amount} payout via ${request.method} is completed. Ref: ${payoutRefId.trim()}",
                            category = "referral"
                        )
                    ) { encodeDefaults = true }
                } else {
                    updateFields(withdrawalRef) {
                        "status" to "Rejected"
                        "adminNote" to adminNote.trim().take(300)
                        "updatedAt" to FieldValue.serverTimestamp
                    }
                    updateFields(walletRef) {
                        "balance" to (balance + request.amount)
                        "pendingWithdrawal" to (pending - request.amount).coerceAtLeast(0)
                        "updatedAt" to FieldValue.serverTimestamp
                    }
                    set(
                        db.collection("wallet_transactions").document,
                        WalletTxCreatePayload(
                            userId = request.userId,
                            type = "Withdrawal Refund",
                            amount = request.amount,
                            direction = "credit",
                            description = "Refund for rejected withdrawal (${adminNote.ifBlank { "Declined by admin" }})",
                            referenceId = request.id
                        )
                    ) { encodeDefaults = true }
                    set(
                        db.collection("notifications").document,
                        NotificationCreatePayload(
                            userId = request.userId,
                            title = "Withdrawal Refunded (₹${request.amount})",
                            message = "Your ₹${request.amount} withdrawal request was declined and refunded to your wallet.",
                            category = "referral"
                        )
                    ) { encodeDefaults = true }
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            FirestoreErrorHandler.logAndMessage("adminProcessWithdrawal ${request.id}", e)
            Result.failure(e)
        }
    }

    // --- CRICKET EQUIPMENT STORE & ATOMIC ORDERS ---

    suspend fun adminSaveProduct(
        existingProductId: String?,
        name: String,
        category: String,
        description: String,
        specifications: String,
        regularPrice: Int,
        discountedPrice: Int,
        stock: Int,
        photosBase64: List<String>,
        active: Boolean
    ): Result<Unit> {
        if (name.trim().length < 2) return Result.failure(IllegalArgumentException("Product name is required."))
        if (regularPrice < 1 || discountedPrice < 1 || discountedPrice > regularPrice) {
            return Result.failure(IllegalArgumentException("Discounted price must be between ₹1 and regular price."))
        }
        val docRef = if (existingProductId.isNullOrBlank()) {
            db.collection("products").document
        } else {
            db.collection("products").document(existingProductId)
        }
        return try {
            requireUserId()
            if (existingProductId.isNullOrBlank()) {
                docRef.set(
                    ProductCreatePayload(
                        name = name.trim().take(120),
                        category = category,
                        description = description.trim().take(1500),
                        specifications = specifications.trim().take(1000),
                        regularPrice = regularPrice,
                        discountedPrice = discountedPrice,
                        stock = stock.coerceIn(0, 100000),
                        photosBase64 = photosBase64.take(4),
                        active = active
                    )
                ) { encodeDefaults = true }
            } else {
                docRef.updateFields {
                    "name" to name.trim().take(120)
                    "category" to category
                    "description" to description.trim().take(1500)
                    "specifications" to specifications.trim().take(1000)
                    "regularPrice" to regularPrice
                    "discountedPrice" to discountedPrice
                    "stock" to stock.coerceIn(0, 100000)
                    "photosBase64" to photosBase64.take(4)
                    "active" to active
                    "updatedAt" to FieldValue.serverTimestamp
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            FirestoreErrorHandler.logAndMessage("adminSaveProduct", e)
            Result.failure(e)
        }
    }

    suspend fun adminDeleteProduct(productId: String): Result<Unit> {
        return try {
            requireUserId()
            db.collection("products").document(productId).delete()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            FirestoreErrorHandler.logAndMessage("adminDeleteProduct $productId", e)
            Result.failure(e)
        }
    }

    suspend fun placeOrder(
        cartItems: List<CartItem>,
        customerName: String,
        customerPhone: String,
        district: String,
        townVillage: String,
        pinCode: String,
        addressLine: String,
        paymentMethod: String,
        upiTransactionId: String
    ): Result<String> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        if (cartItems.isEmpty()) return Result.failure(IllegalArgumentException("Your cart is empty."))
        if (customerName.trim().length < 2 || customerPhone.filter { it.isDigit() }.length < 7) {
            return Result.failure(IllegalArgumentException("Enter valid recipient name and phone number."))
        }
        if (district.trim().length < 2 || townVillage.trim().length < 2 || pinCode.trim().length < 4 || addressLine.trim().length < 4) {
            return Result.failure(IllegalArgumentException("Enter complete delivery address and PIN code."))
        }
        if (paymentMethod == "UPI Payment" && upiTransactionId.trim().length < 4) {
            return Result.failure(IllegalArgumentException("Enter your UPI Transaction ID."))
        }

        val orderRef = db.collection("orders").document
        return try {
            db.runTransaction {
                val productSnaps = cartItems.map { item ->
                    item to get(db.collection("products").document(item.productId))
                }

                var subtotal = 0
                var totalAmount = 0
                val verifiedOrderItems = mutableListOf<OrderItem>()

                productSnaps.forEach { (cartItem, snap) ->
                    if (!snap.exists) {
                        throw IllegalStateException("${cartItem.productName} is no longer available.")
                    }
                    val currentStock = (runCatching { snap.get<Long?>("stock") }.getOrNull() ?: 0L).toInt()
                    if (currentStock < cartItem.quantity) {
                        throw IllegalArgumentException("Only $currentStock left in stock for ${cartItem.productName}.")
                    }
                    val regPrice = (runCatching { snap.get<Long?>("regularPrice") }.getOrNull() ?: cartItem.regularPrice.toLong()).toInt()
                    val discPrice = (runCatching { snap.get<Long?>("discountedPrice") }.getOrNull() ?: cartItem.discountedPrice.toLong()).toInt()
                    subtotal += regPrice * cartItem.quantity
                    totalAmount += discPrice * cartItem.quantity
                    verifiedOrderItems.add(
                        OrderItem(
                            productId = cartItem.productId,
                            productName = runCatching { snap.get<String?>("name") }.getOrNull() ?: cartItem.productName,
                            category = runCatching { snap.get<String?>("category") }.getOrNull() ?: cartItem.category,
                            quantity = cartItem.quantity,
                            regularPrice = regPrice,
                            discountedPrice = discPrice,
                            photoBase64 = cartItem.photoBase64
                        )
                    )
                }

                productSnaps.forEach { (cartItem, snap) ->
                    val currentStock = (runCatching { snap.get<Long?>("stock") }.getOrNull() ?: 0L).toInt()
                    updateFields(snap.reference) {
                        "stock" to (currentStock - cartItem.quantity)
                        "updatedAt" to FieldValue.serverTimestamp
                    }
                }

                val totalSavings = (subtotal - totalAmount).coerceAtLeast(0)
                set(
                    orderRef,
                    OrderCreatePayload(
                        userId = uid,
                        customerName = customerName.trim().take(100),
                        customerPhone = customerPhone.trim().take(20),
                        district = district.trim().take(80),
                        townVillage = townVillage.trim().take(80),
                        pinCode = pinCode.trim().take(12),
                        addressLine = addressLine.trim().take(300),
                        paymentMethod = paymentMethod,
                        upiTransactionId = upiTransactionId.trim().takeIf { paymentMethod == "UPI Payment" && it.isNotBlank() },
                        items = verifiedOrderItems,
                        subtotal = subtotal,
                        totalSavings = totalSavings,
                        totalAmount = totalAmount,
                        status = "Order Placed"
                    )
                ) { encodeDefaults = true }

                set(
                    db.collection("notifications").document,
                    NotificationCreatePayload(
                        userId = uid,
                        title = "Order Placed (#${orderRef.id.take(6).uppercase()})",
                        message = "Your order worth ₹$totalAmount via $paymentMethod has been placed.",
                        category = "order"
                    )
                ) { encodeDefaults = true }
            }
            Result.success(orderRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            FirestoreErrorHandler.logAndMessage("placeOrder", e)
            Result.failure(e)
        }
    }

    suspend fun cancelOrder(order: Order): Result<Unit> {
        val orderRef = db.collection("orders").document(order.id)
        return try {
            requireUserId()
            db.runTransaction {
                val orderSnap = get(orderRef)
                val currentStatus = runCatching { orderSnap.get<String?>("status") }.getOrNull() ?: ""
                if (currentStatus != "Order Placed" && currentStatus != "Confirmed") {
                    throw IllegalStateException("Orders can only be cancelled while Order Placed or Confirmed.")
                }

                val productSnaps = order.items.map { item ->
                    item to get(db.collection("products").document(item.productId))
                }

                updateFields(orderRef) {
                    "status" to "Cancelled"
                    "updatedAt" to FieldValue.serverTimestamp
                }

                productSnaps.forEach { (item, snap) ->
                    if (snap.exists) {
                        val currentStock = (runCatching { snap.get<Long?>("stock") }.getOrNull() ?: 0L).toInt()
                        updateFields(snap.reference) {
                            "stock" to (currentStock + item.quantity)
                            "updatedAt" to FieldValue.serverTimestamp
                        }
                    }
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            FirestoreErrorHandler.logAndMessage("cancelOrder ${order.id}", e)
            Result.failure(e)
        }
    }

    suspend fun adminUpdateOrderStatus(order: Order, newStatus: String, trackingNote: String): Result<Unit> {
        val orderRef = db.collection("orders").document(order.id)
        return try {
            requireUserId()
            val batch = db.batch()
            batch.updateFields(orderRef) {
                "status" to newStatus
                "trackingNote" to trackingNote.trim().take(300)
                "updatedAt" to FieldValue.serverTimestamp
            }
            batch.set(
                db.collection("notifications").document,
                NotificationCreatePayload(
                    userId = order.userId,
                    title = "Order $newStatus",
                    message = "Order #${order.id.take(6).uppercase()} is now $newStatus. ${trackingNote.trim().take(140)}",
                    category = "order"
                )
            ) { encodeDefaults = true }
            batch.commit()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            FirestoreErrorHandler.logAndMessage("adminUpdateOrderStatus ${order.id}", e)
            Result.failure(e)
        }
    }
}
