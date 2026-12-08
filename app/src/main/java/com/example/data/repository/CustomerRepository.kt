package com.example.data.repository

import android.content.Context
import com.example.R
import com.example.data.model.CartItem
import com.example.data.model.DeliveryAddress
import com.example.data.model.Order
import com.example.data.model.OrderStatus
import com.example.data.model.PaymentStatus
import com.example.data.model.ReturnStatus
import com.example.data.model.UserProfile
import com.example.data.model.WishlistItem
import com.example.data.model.toCreateMap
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

class CustomerRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing account data.")
    }

    suspend fun ensureProfileInitialized(userId: String): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            val user = auth.currentUser!!
            val docRef = db.collection("users").document(uid)
            val snap = docRef.get().await()
            if (!snap.exists()) {
                val payload = buildMap<String, Any> {
                    put("userId", uid)
                    put("name", (user.displayName?.takeIf { it.isNotBlank() } ?: "ZEPKART Customer").take(80))
                    put("email", (user.email ?: "").take(120))
                    put("phone", (user.phoneNumber ?: "").take(20))
                    user.photoUrl?.toString()?.take(500)?.let { put("photoUrl", it) }
                    put("createdAt", FieldValue.serverTimestamp())
                    put("updatedAt", FieldValue.serverTimestamp())
                }
                docRef.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    fun observeProfile(userId: String): Flow<UserProfile?> = flow {
        val uid = requireUserId()
        check(uid == userId)
        val path = "users/$uid"
        emitAll(
            db.collection("users").document(uid)
                .snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else null
                }
                .catch { error -> handleUserStreamError(error, uid, OperationType.GET, path) }
        )
    }

    suspend fun updateProfile(userId: String, name: String, phone: String): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            val cleanName = name.trim()
            require(cleanName.isNotEmpty() && cleanName.length <= 80) { "Name must be 1-80 characters." }
            val cleanPhone = phone.trim().take(20)
            db.collection("users").document(uid).update(
                mapOf(
                    "name" to cleanName,
                    "phone" to cleanPhone,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    fun observeAddresses(userId: String): Flow<List<DeliveryAddress>> = flow {
        val uid = requireUserId()
        check(uid == userId)
        val path = "users/$uid/addresses"
        emitAll(
            db.collection("users").document(uid).collection("addresses")
                .snapshots()
                .map { snap ->
                    snap.toObjects(DeliveryAddress::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.defaultAddress }
                }
                .catch { error -> handleUserStreamError(error, uid, OperationType.LIST, path) }
        )
    }

    suspend fun saveAddress(userId: String, address: DeliveryAddress): Result<Unit> {
        val docId = address.id.ifBlank { "addr_${System.currentTimeMillis()}" }
        val path = "users/$userId/addresses/$docId"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            require(address.fullName.trim().isNotEmpty()) { "Full name is required." }
            require(address.phone.trim().length in 7..20) { "Valid phone number is required." }
            require(address.line1.trim().length >= 3) { "Address line 1 is required." }
            require(address.city.trim().length >= 2) { "City is required." }
            require(address.state.trim().length >= 2) { "State is required." }
            require(address.pincode.trim().length in 4..12) { "Valid PIN code is required." }

            val colRef = db.collection("users").document(uid).collection("addresses")
            val batch = db.batch()
            if (address.defaultAddress) {
                val existing = colRef.get().await()
                for (doc in existing.documents) {
                    if (doc.id != docId && doc.getBoolean("defaultAddress") == true) {
                        batch.update(
                            doc.reference,
                            mapOf("defaultAddress" to false, "updatedAt" to FieldValue.serverTimestamp())
                        )
                    }
                }
            }
            val label = if (address.label in listOf("Home", "Work", "Other")) address.label else "Home"
            val docRef = colRef.document(docId)
            if (address.id.isBlank()) {
                val payload = buildMap<String, Any> {
                    put("fullName", address.fullName.trim().take(80))
                    put("phone", address.phone.trim().take(20))
                    put("line1", address.line1.trim().take(200))
                    if (address.line2.isNotBlank()) put("line2", address.line2.trim().take(200))
                    put("city", address.city.trim().take(80))
                    put("state", address.state.trim().take(80))
                    put("pincode", address.pincode.trim().take(12))
                    put("label", label)
                    put("defaultAddress", address.defaultAddress)
                    put("createdAt", FieldValue.serverTimestamp())
                    put("updatedAt", FieldValue.serverTimestamp())
                }
                batch.set(docRef, payload)
            } else {
                val payload = mapOf(
                    "fullName" to address.fullName.trim().take(80),
                    "phone" to address.phone.trim().take(20),
                    "line1" to address.line1.trim().take(200),
                    "line2" to address.line2.trim().take(200),
                    "city" to address.city.trim().take(80),
                    "state" to address.state.trim().take(80),
                    "pincode" to address.pincode.trim().take(12),
                    "label" to label,
                    "defaultAddress" to address.defaultAddress,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                batch.update(docRef, payload)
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

    suspend fun deleteAddress(userId: String, addressId: String): Result<Unit> {
        val path = "users/$userId/addresses/$addressId"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            db.collection("users").document(uid).collection("addresses").document(addressId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    fun observeCart(userId: String): Flow<List<CartItem>> = flow {
        val uid = requireUserId()
        check(uid == userId)
        val path = "users/$uid/cart"
        emitAll(
            db.collection("users").document(uid).collection("cart")
                .snapshots()
                .map { snap ->
                    snap.toObjects(CartItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.createdAt?.seconds ?: 0L }
                }
                .catch { error -> handleUserStreamError(error, uid, OperationType.LIST, path) }
        )
    }

    suspend fun setCartQuantity(userId: String, productId: String, quantity: Long): Result<Unit> {
        val path = "users/$userId/cart/$productId"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            require(productId.isNotBlank())
            val docRef = db.collection("users").document(uid).collection("cart").document(productId)
            if (quantity <= 0L) {
                docRef.delete().await()
            } else {
                val clamped = quantity.coerceIn(1L, 50L)
                val snap = docRef.get().await()
                if (snap.exists()) {
                    docRef.update(
                        mapOf(
                            "quantity" to clamped,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                } else {
                    docRef.set(
                        mapOf(
                            "productId" to productId,
                            "quantity" to clamped,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun clearCart(userId: String): Result<Unit> {
        val path = "users/$userId/cart"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            val snap = db.collection("users").document(uid).collection("cart").get().await()
            val batch = db.batch()
            snap.documents.forEach { batch.delete(it.reference) }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    fun observeWishlist(userId: String): Flow<List<WishlistItem>> = flow {
        val uid = requireUserId()
        check(uid == userId)
        val path = "users/$uid/wishlist"
        emitAll(
            db.collection("users").document(uid).collection("wishlist")
                .snapshots()
                .map { snap ->
                    snap.toObjects(WishlistItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error -> handleUserStreamError(error, uid, OperationType.LIST, path) }
        )
    }

    suspend fun toggleWishlist(userId: String, productId: String, currentlyWishlisted: Boolean): Result<Unit> {
        val path = "users/$userId/wishlist/$productId"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            require(productId.isNotBlank())
            val ref = db.collection("users").document(uid).collection("wishlist").document(productId)
            if (currentlyWishlisted) {
                ref.delete().await()
            } else {
                ref.set(
                    mapOf(
                        "productId" to productId,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    fun observeMyOrders(userId: String): Flow<List<Order>> = flow {
        val uid = requireUserId()
        check(uid == userId)
        val path = "orders"
        emitAll(
            db.collection("orders")
                .whereEqualTo("userId", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(Order::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error -> handleUserStreamError(error, uid, OperationType.LIST, path) }
        )
    }

    suspend fun placeOrder(order: Order, clearCartAfter: Boolean): Result<String> {
        val orderId = "ZEP_${System.currentTimeMillis()}"
        val path = "orders/$orderId"
        return try {
            val uid = requireUserId()
            check(uid == order.userId)
            require(order.items.isNotEmpty() && order.items.size <= 30) { "Order must contain 1-30 items." }
            require(order.shippingAddress.length >= 5) { "Valid shipping address is required." }
            require(order.customerPhone.length >= 5) { "Valid contact phone is required." }

            val batch = db.batch()
            val orderRef = db.collection("orders").document(orderId)
            batch.set(orderRef, order.toCreateMap())
            if (clearCartAfter) {
                val cartDocs = db.collection("users").document(uid).collection("cart").get().await()
                cartDocs.documents.forEach { batch.delete(it.reference) }
            }
            batch.commit().await()
            Result.success(orderId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun cancelOrder(userId: String, orderId: String, reason: String): Result<Unit> {
        val path = "orders/$orderId"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            require(orderId.isNotBlank())
            val cleanReason = reason.trim().ifBlank { "Cancelled by customer" }.take(300)
            db.collection("orders").document(orderId).update(
                mapOf(
                    "status" to OrderStatus.CANCELLED.name,
                    "cancelReason" to cleanReason,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun requestReturn(userId: String, order: Order, reason: String): Result<Unit> {
        val path = "orders/${order.id}"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            require(order.id.isNotBlank())
            val cleanReason = reason.trim().ifBlank { "Product return requested" }.take(300)
            val nextPayStatus = if (order.paymentStatus == PaymentStatus.PAID.name) {
                PaymentStatus.REFUND_REQUESTED.name
            } else {
                order.paymentStatus
            }
            db.collection("orders").document(order.id).update(
                mapOf(
                    "returnStatus" to ReturnStatus.REQUESTED.name,
                    "returnReason" to cleanReason,
                    "paymentStatus" to nextPayStatus,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun submitReview(
        userId: String,
        userName: String,
        productId: String,
        rating: Long,
        comment: String
    ): Result<Unit> {
        val path = "products/$productId/reviews/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            require(productId.isNotBlank())
            val cleanComment = comment.trim()
            require(cleanComment.isNotEmpty() && cleanComment.length <= 500) { "Review must be 1-500 characters." }
            val ref = db.collection("products").document(productId).collection("reviews").document(uid)
            val snap = ref.get().await()
            if (!snap.exists()) {
                ref.set(
                    mapOf(
                        "productId" to productId,
                        "userId" to uid,
                        "userName" to userName.trim().ifBlank { "ZEPKART Buyer" }.take(80),
                        "rating" to rating.coerceIn(1L, 5L),
                        "comment" to cleanComment,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                ref.update(
                    mapOf(
                        "userName" to userName.trim().ifBlank { "ZEPKART Buyer" }.take(80),
                        "rating" to rating.coerceIn(1L, 5L),
                        "comment" to cleanComment,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    private fun handleUserStreamError(
        error: Throwable,
        uid: String,
        operationType: OperationType,
        path: String
    ): Nothing {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(exceptionToLog, operationType, path)
        }
        throw error
    }
}
