package com.example.data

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

class CommerceWalletRepository(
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

    // --- USER STREAMS ---

    fun observeWallet(userId: String): Flow<Wallet?> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("wallets").document(userId)
                .snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(Wallet::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else null
                }
                .logFirestoreErrors(OperationType.GET, "wallets/$userId", uid)
        )
    }

    fun observeWalletTransactions(userId: String): Flow<List<WalletTransaction>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("wallet_transactions")
                .whereEqualTo("userId", userId)
                .snapshots()
                .map { snap ->
                    snap.toObjects(WalletTransaction::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .logFirestoreErrors(OperationType.LIST, "wallet_transactions", uid)
        )
    }

    fun observeMyReferrals(userId: String): Flow<List<Referral>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("referrals")
                .whereEqualTo("referrerUid", userId)
                .snapshots()
                .map { snap ->
                    snap.toObjects(Referral::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .logFirestoreErrors(OperationType.LIST, "referrals", uid)
        )
    }

    fun observeMyWithdrawals(userId: String): Flow<List<WithdrawalRequest>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("withdrawals")
                .whereEqualTo("userId", userId)
                .snapshots()
                .map { snap ->
                    snap.toObjects(WithdrawalRequest::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .logFirestoreErrors(OperationType.LIST, "withdrawals", uid)
        )
    }

    fun observeActiveProducts(): Flow<List<Product>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("products")
                .whereEqualTo("active", true)
                .snapshots()
                .map { snap ->
                    snap.toObjects(Product::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .logFirestoreErrors(OperationType.LIST, "products", uid)
        )
    }

    fun observeMyOrders(userId: String): Flow<List<Order>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("orders")
                .whereEqualTo("userId", userId)
                .snapshots()
                .map { snap ->
                    snap.toObjects(Order::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .logFirestoreErrors(OperationType.LIST, "orders", uid)
        )
    }

    // --- ADMIN STREAMS ---

    fun observeAllReferrals(): Flow<List<Referral>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("referrals").snapshots()
                .map { snap ->
                    snap.toObjects(Referral::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .logFirestoreErrors(OperationType.LIST, "referrals", uid)
        )
    }

    fun observeAllWithdrawals(): Flow<List<WithdrawalRequest>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("withdrawals").snapshots()
                .map { snap ->
                    snap.toObjects(WithdrawalRequest::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .logFirestoreErrors(OperationType.LIST, "withdrawals", uid)
        )
    }

    fun observeAllProducts(): Flow<List<Product>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("products").snapshots()
                .map { snap ->
                    snap.toObjects(Product::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .logFirestoreErrors(OperationType.LIST, "products", uid)
        )
    }

    fun observeAllOrders(): Flow<List<Order>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("orders").snapshots()
                .map { snap ->
                    snap.toObjects(Order::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .logFirestoreErrors(OperationType.LIST, "orders", uid)
        )
    }

    // --- ATOMIC PLAYER APPROVAL + ₹100 REFERRAL PAYOUT ---

    suspend fun adminReviewPlayer(
        player: PlayerProfile,
        approve: Boolean,
        rejectionReason: String = ""
    ): Result<Boolean> {
        val path = "players/${player.userId}"
        return try {
            requireUserId()
            var referralPaidOut = false
            val playerRef = db.collection("players").document(player.userId)
            val referralRef = db.collection("referrals").document(player.userId)
            val summaryRef = db.collection("user_summaries").document(player.userId)

            db.runTransaction { tx ->
                val playerSnap = tx.get(playerRef)
                if (!playerSnap.exists()) throw IllegalStateException("Player listing not found.")

                val summarySnap = tx.get(summaryRef)
                val referralSnap = tx.get(referralRef)
                var referrerUid: String? = null
                var referrerWalletSnap: DocumentSnapshot? = null

                if (referralSnap.exists()) {
                    val alreadyCredited = referralSnap.getBoolean("rewardCredited") ?: false
                    val refStatus = referralSnap.getString("status") ?: ""
                    if (approve && !alreadyCredited && (refStatus == "Pending Verification" || refStatus == "Registered")) {
                        referrerUid = referralSnap.getString("referrerUid")
                        if (!referrerUid.isNullOrBlank()) {
                            referrerWalletSnap = tx.get(db.collection("wallets").document(referrerUid!!))
                        }
                    }
                }

                // All reads finished — now execute atomic writes
                val newApprovalStatus = if (approve) "approved" else "rejected"
                val playerUpdates = mutableMapOf<String, Any>(
                    "approvalStatus" to newApprovalStatus,
                    "rejectionReason" to if (approve) "" else rejectionReason.trim().take(300),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                tx.update(playerRef, playerUpdates)
                if (summarySnap.exists()) {
                    tx.update(
                        summaryRef,
                        mapOf(
                            "verifiedPlayer" to approve,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }

                tx.set(
                    db.collection("notifications").document(),
                    mapOf(
                        "userId" to player.userId,
                        "title" to if (approve) "Player Profile Approved!" else "Player Profile Rejected",
                        "message" to if (approve) {
                            "Congratulations! Your CricSquad player profile is now live on Find Players."
                        } else {
                            "Your player profile needs updates: ${rejectionReason.ifBlank { "Please verify your details and resubmit." }}"
                        },
                        "category" to "player",
                        "read" to false,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )

                if (referralSnap.exists()) {
                    val alreadyCredited = referralSnap.getBoolean("rewardCredited") ?: false
                    if (approve && !alreadyCredited && !referrerUid.isNullOrBlank()) {
                        val reward = CricSquadConstants.REFERRAL_REWARD_INR
                        val rUid = referrerUid!!
                        tx.update(
                            referralRef,
                            mapOf(
                                "status" to "Approved",
                                "rewardCredited" to true,
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                        val walletRef = db.collection("wallets").document(rUid)
                        if (referrerWalletSnap != null && referrerWalletSnap!!.exists()) {
                            val currentBalance = (referrerWalletSnap!!.getLong("balance") ?: 0L).toInt()
                            val currentEarned = (referrerWalletSnap!!.getLong("totalEarned") ?: 0L).toInt()
                            tx.update(
                                walletRef,
                                mapOf(
                                    "balance" to (currentBalance + reward),
                                    "totalEarned" to (currentEarned + reward),
                                    "updatedAt" to FieldValue.serverTimestamp()
                                )
                            )
                        } else {
                            tx.set(
                                walletRef,
                                mapOf(
                                    "userId" to rUid,
                                    "balance" to reward,
                                    "totalEarned" to reward,
                                    "totalWithdrawn" to 0,
                                    "pendingWithdrawal" to 0,
                                    "createdAt" to FieldValue.serverTimestamp(),
                                    "updatedAt" to FieldValue.serverTimestamp()
                                )
                            )
                        }
                        tx.set(
                            db.collection("wallet_transactions").document(),
                            mapOf(
                                "userId" to rUid,
                                "type" to "Referral Bonus",
                                "amount" to reward,
                                "direction" to "credit",
                                "description" to "₹$reward referral bonus for verified player ${player.fullName}",
                                "referenceId" to player.userId,
                                "createdAt" to FieldValue.serverTimestamp()
                            )
                        )
                        tx.set(
                            db.collection("notifications").document(),
                            mapOf(
                                "userId" to rUid,
                                "title" to "₹100 Referral Bonus Credited!",
                                "message" to "${player.fullName} was approved as a CricSquad player. ₹100 has been added to your wallet.",
                                "category" to "referral",
                                "read" to false,
                                "createdAt" to FieldValue.serverTimestamp()
                            )
                        )
                        referralPaidOut = true
                    } else if (!approve && !alreadyCredited) {
                        tx.update(
                            referralRef,
                            mapOf(
                                "status" to "Rejected",
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                    }
                }
            }.await()
            Result.success(referralPaidOut)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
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
        val withdrawalRef = db.collection("withdrawals").document()
        val txRef = db.collection("wallet_transactions").document()

        return try {
            db.runTransaction { tx ->
                val walletSnap = tx.get(walletRef)
                val currentBalance = (walletSnap.getLong("balance") ?: 0L).toInt()
                val currentPending = (walletSnap.getLong("pendingWithdrawal") ?: 0L).toInt()
                if (currentBalance < amount) {
                    throw IllegalArgumentException("Insufficient available balance (₹$currentBalance).")
                }

                tx.update(
                    walletRef,
                    mapOf(
                        "balance" to (currentBalance - amount),
                        "pendingWithdrawal" to (currentPending + amount),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )

                val wPayload = mutableMapOf<String, Any?>(
                    "userId" to uid,
                    "userName" to userName.ifBlank { "User" }.take(100),
                    "amount" to amount,
                    "method" to method,
                    "upiId" to upiId.trim().takeIf { method == "UPI" && it.isNotBlank() },
                    "bankAccountName" to bankAccountName.trim().takeIf { method == "Bank Transfer" && it.isNotBlank() },
                    "bankAccountNumber" to bankAccountNumber.trim().takeIf { method == "Bank Transfer" && it.isNotBlank() },
                    "bankIfsc" to bankIfsc.trim().uppercase().takeIf { method == "Bank Transfer" && it.isNotBlank() },
                    "status" to "Pending",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null } as Map<String, Any>
                tx.set(withdrawalRef, wPayload)

                tx.set(
                    txRef,
                    mapOf(
                        "userId" to uid,
                        "type" to "Withdrawal",
                        "amount" to amount,
                        "direction" to "debit",
                        "description" to "Withdrawal request via $method",
                        "referenceId" to withdrawalRef.id,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "withdrawals/${withdrawalRef.id}")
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
            db.runTransaction { tx ->
                val wSnap = tx.get(withdrawalRef)
                if (wSnap.getString("status") != "Pending") {
                    throw IllegalStateException("This withdrawal request has already been processed.")
                }
                val walletSnap = tx.get(walletRef)
                val balance = (walletSnap.getLong("balance") ?: 0L).toInt()
                val pending = (walletSnap.getLong("pendingWithdrawal") ?: 0L).toInt()
                val withdrawn = (walletSnap.getLong("totalWithdrawn") ?: 0L).toInt()

                if (approve) {
                    tx.update(
                        withdrawalRef,
                        mapOf(
                            "status" to "Approved",
                            "payoutReferenceId" to payoutRefId.trim().take(100),
                            "adminNote" to adminNote.trim().take(300),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                    tx.update(
                        walletRef,
                        mapOf(
                            "pendingWithdrawal" to (pending - request.amount).coerceAtLeast(0),
                            "totalWithdrawn" to (withdrawn + request.amount),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                    tx.set(
                        db.collection("notifications").document(),
                        mapOf(
                            "userId" to request.userId,
                            "title" to "Withdrawal Approved (₹${request.amount})",
                            "message" to "Your ₹${request.amount} payout via ${request.method} is completed. Ref: ${payoutRefId.trim()}",
                            "category" to "referral",
                            "read" to false,
                            "createdAt" to FieldValue.serverTimestamp()
                        )
                    )
                } else {
                    tx.update(
                        withdrawalRef,
                        mapOf(
                            "status" to "Rejected",
                            "adminNote" to adminNote.trim().take(300),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                    tx.update(
                        walletRef,
                        mapOf(
                            "balance" to (balance + request.amount),
                            "pendingWithdrawal" to (pending - request.amount).coerceAtLeast(0),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                    tx.set(
                        db.collection("wallet_transactions").document(),
                        mapOf(
                            "userId" to request.userId,
                            "type" to "Withdrawal Refund",
                            "amount" to request.amount,
                            "direction" to "credit",
                            "description" to "Refund for rejected withdrawal (${adminNote.ifBlank { "Declined by admin" }})",
                            "referenceId" to request.id,
                            "createdAt" to FieldValue.serverTimestamp()
                        )
                    )
                    tx.set(
                        db.collection("notifications").document(),
                        mapOf(
                            "userId" to request.userId,
                            "title" to "Withdrawal Refunded (₹${request.amount})",
                            "message" to "Your ₹${request.amount} withdrawal request was declined and refunded to your wallet.",
                            "category" to "referral",
                            "read" to false,
                            "createdAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, withdrawalRef.path)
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
            db.collection("products").document()
        } else {
            db.collection("products").document(existingProductId)
        }
        return try {
            requireUserId()
            if (existingProductId.isNullOrBlank()) {
                docRef.set(
                    mapOf(
                        "name" to name.trim().take(120),
                        "category" to category,
                        "description" to description.trim().take(1500),
                        "specifications" to specifications.trim().take(1000),
                        "regularPrice" to regularPrice,
                        "discountedPrice" to discountedPrice,
                        "stock" to stock.coerceIn(0, 100000),
                        "photosBase64" to photosBase64.take(4),
                        "active" to active,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.update(
                    mapOf(
                        "name" to name.trim().take(120),
                        "category" to category,
                        "description" to description.trim().take(1500),
                        "specifications" to specifications.trim().take(1000),
                        "regularPrice" to regularPrice,
                        "discountedPrice" to discountedPrice,
                        "stock" to stock.coerceIn(0, 100000),
                        "photosBase64" to photosBase64.take(4),
                        "active" to active,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun adminDeleteProduct(productId: String): Result<Unit> {
        val path = "products/$productId"
        return try {
            requireUserId()
            db.collection("products").document(productId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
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

        val orderRef = db.collection("orders").document()
        return try {
            db.runTransaction { tx ->
                // 1. Read all products first
                val productSnaps = cartItems.map { item ->
                    item to tx.get(db.collection("products").document(item.productId))
                }

                var subtotal = 0
                var totalAmount = 0
                val verifiedOrderItems = mutableListOf<Map<String, Any>>()

                productSnaps.forEach { (cartItem, snap) ->
                    if (!snap.exists()) {
                        throw IllegalStateException("${cartItem.productName} is no longer available.")
                    }
                    val currentStock = (snap.getLong("stock") ?: 0L).toInt()
                    if (currentStock < cartItem.quantity) {
                        throw IllegalArgumentException("Only $currentStock left in stock for ${cartItem.productName}.")
                    }
                    val regPrice = (snap.getLong("regularPrice") ?: cartItem.regularPrice.toLong()).toInt()
                    val discPrice = (snap.getLong("discountedPrice") ?: cartItem.discountedPrice.toLong()).toInt()
                    subtotal += regPrice * cartItem.quantity
                    totalAmount += discPrice * cartItem.quantity
                    verifiedOrderItems.add(
                        mapOf(
                            "productId" to cartItem.productId,
                            "productName" to (snap.getString("name") ?: cartItem.productName),
                            "category" to (snap.getString("category") ?: cartItem.category),
                            "quantity" to cartItem.quantity,
                            "regularPrice" to regPrice,
                            "discountedPrice" to discPrice,
                            "photoBase64" to cartItem.photoBase64
                        )
                    )
                }

                // 2. Atomically deduct stock for every product
                productSnaps.forEach { (cartItem, snap) ->
                    val currentStock = (snap.getLong("stock") ?: 0L).toInt()
                    tx.update(
                        snap.reference,
                        mapOf(
                            "stock" to (currentStock - cartItem.quantity),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }

                // 3. Create order document
                val totalSavings = (subtotal - totalAmount).coerceAtLeast(0)
                val orderPayload = mutableMapOf<String, Any?>(
                    "userId" to uid,
                    "customerName" to customerName.trim().take(100),
                    "customerPhone" to customerPhone.trim().take(20),
                    "district" to district.trim().take(80),
                    "townVillage" to townVillage.trim().take(80),
                    "pinCode" to pinCode.trim().take(12),
                    "addressLine" to addressLine.trim().take(300),
                    "paymentMethod" to paymentMethod,
                    "upiTransactionId" to upiTransactionId.trim().takeIf { paymentMethod == "UPI Payment" && it.isNotBlank() },
                    "items" to verifiedOrderItems,
                    "subtotal" to subtotal,
                    "totalSavings" to totalSavings,
                    "totalAmount" to totalAmount,
                    "status" to "Order Placed",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null } as Map<String, Any>
                tx.set(orderRef, orderPayload)

                tx.set(
                    db.collection("notifications").document(),
                    mapOf(
                        "userId" to uid,
                        "title" to "Order Placed (#${orderRef.id.take(6).uppercase()})",
                        "message" to "Your order worth ₹$totalAmount via $paymentMethod has been placed.",
                        "category" to "order",
                        "read" to false,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()
            Result.success(orderRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, orderRef.path)
            Result.failure(e)
        }
    }

    suspend fun cancelOrder(order: Order): Result<Unit> {
        val orderRef = db.collection("orders").document(order.id)
        return try {
            requireUserId()
            db.runTransaction { tx ->
                val orderSnap = tx.get(orderRef)
                val currentStatus = orderSnap.getString("status") ?: ""
                if (currentStatus != "Order Placed" && currentStatus != "Confirmed") {
                    throw IllegalStateException("Orders can only be cancelled while Order Placed or Confirmed.")
                }

                // Read products to restore stock
                val productSnaps = order.items.map { item ->
                    item to tx.get(db.collection("products").document(item.productId))
                }

                tx.update(
                    orderRef,
                    mapOf(
                        "status" to "Cancelled",
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )

                productSnaps.forEach { (item, snap) ->
                    if (snap.exists()) {
                        val currentStock = (snap.getLong("stock") ?: 0L).toInt()
                        tx.update(
                            snap.reference,
                            mapOf(
                                "stock" to (currentStock + item.quantity),
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                    }
                }
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, orderRef.path)
            Result.failure(e)
        }
    }

    suspend fun adminUpdateOrderStatus(order: Order, newStatus: String, trackingNote: String): Result<Unit> {
        val orderRef = db.collection("orders").document(order.id)
        return try {
            requireUserId()
            val batch = db.batch()
            batch.update(
                orderRef,
                mapOf(
                    "status" to newStatus,
                    "trackingNote" to trackingNote.trim().take(300),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                db.collection("notifications").document(),
                mapOf(
                    "userId" to order.userId,
                    "title" to "Order $newStatus",
                    "message" to "Order #${order.id.take(6).uppercase()} is now $newStatus. ${trackingNote.trim().take(140)}",
                    "category" to "order",
                    "read" to false,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, orderRef.path)
            Result.failure(e)
        }
    }
}
