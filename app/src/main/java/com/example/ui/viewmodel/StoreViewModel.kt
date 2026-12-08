package com.example.ui.viewmodel

import android.app.Activity
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.CartItem
import com.example.data.model.Category
import com.example.data.model.Coupon
import com.example.data.model.DeliveryAddress
import com.example.data.model.Order
import com.example.data.model.OrderItem
import com.example.data.model.OrderStatus
import com.example.data.model.PaymentMethod
import com.example.data.model.PaymentStatus
import com.example.data.model.Product
import com.example.data.model.ProductReview
import com.example.data.model.ReturnStatus
import com.example.data.model.ShopSettings
import com.example.data.model.UiState
import com.example.data.model.UserProfile
import com.example.data.model.WishlistItem
import com.example.data.repository.CustomerRepository
import com.example.data.repository.StoreRepository
import com.example.payment.RazorpayManager
import com.example.payment.RazorpayOutcome
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class CartLine(
    val product: Product,
    val quantity: Long
) {
    val lineTotal: Double get() = product.price * quantity
}

data class CheckoutTotals(
    val lines: List<CartLine> = emptyList(),
    val subtotalInr: Double = 0.0,
    val deliveryChargeInr: Double = 0.0,
    val discountInr: Double = 0.0,
    val finalTotalInr: Double = 0.0,
    val appliedCoupon: Coupon? = null
)

data class PendingRazorpayDraft(
    val totals: CheckoutTotals,
    val address: DeliveryAddress,
    val clearCartAfter: Boolean
)

class StoreViewModel(
    private val storeRepository: StoreRepository,
    private val customerRepository: CustomerRepository,
    val currentUserId: String
) : ViewModel() {

    private val _isAdmin = MutableStateFlow(false)
    val isAdmin: StateFlow<Boolean> = _isAdmin.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _selectedCategoryId = MutableStateFlow<String?>(null)
    val selectedCategoryId: StateFlow<String?> = _selectedCategoryId.asStateFlow()

    private val _appliedCouponCode = MutableStateFlow<String?>(null)
    val appliedCouponCode: StateFlow<String?> = _appliedCouponCode.asStateFlow()

    private val _selectedProductId = MutableStateFlow<String?>(null)

    private val _buyNowDraft = MutableStateFlow<Pair<Product, Long>?>(null)
    val buyNowDraft: StateFlow<Pair<Product, Long>?> = _buyNowDraft.asStateFlow()

    private val _actionMessage = MutableStateFlow<String?>(null)
    val actionMessage: StateFlow<String?> = _actionMessage.asStateFlow()

    private val _isMutating = MutableStateFlow(false)
    val isMutating: StateFlow<Boolean> = _isMutating.asStateFlow()

    private val _confirmedOrderId = MutableStateFlow<String?>(null)
    val confirmedOrderId: StateFlow<String?> = _confirmedOrderId.asStateFlow()

    private var pendingRazorpayDraft: PendingRazorpayDraft? = null

    val categoriesState: StateFlow<UiState<List<Category>>> =
        storeRepository.observeCategories()
            .asUiState("categories")

    val productsState: StateFlow<UiState<List<Product>>> =
        storeRepository.observeProducts()
            .asUiState("products")

    val couponsState: StateFlow<UiState<List<Coupon>>> =
        storeRepository.observeCoupons()
            .asUiState("coupons")

    val shopSettings: StateFlow<ShopSettings> =
        storeRepository.observeShopSettings()
            .catch { error ->
                unwrapFirestoreOrThrow(error, "shop_settings")
                emit(ShopSettings())
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), ShopSettings())

    val userProfile: StateFlow<UserProfile?> =
        customerRepository.observeProfile(currentUserId)
            .catch { error ->
                unwrapFirestoreOrThrow(error, "profile")
                emit(null)
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), null)

    val addresses: StateFlow<List<DeliveryAddress>> =
        customerRepository.observeAddresses(currentUserId)
            .catch { error ->
                unwrapFirestoreOrThrow(error, "addresses")
                emit(emptyList())
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val cartItems: StateFlow<List<CartItem>> =
        customerRepository.observeCart(currentUserId)
            .catch { error ->
                unwrapFirestoreOrThrow(error, "cart")
                emit(emptyList())
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val wishlistIds: StateFlow<Set<String>> =
        customerRepository.observeWishlist(currentUserId)
            .map { list -> list.map { it.productId }.toSet() }
            .catch { error ->
                unwrapFirestoreOrThrow(error, "wishlist")
                emit(emptySet())
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptySet())

    val myOrdersState: StateFlow<UiState<List<Order>>> =
        customerRepository.observeMyOrders(currentUserId)
            .asUiState("orders")

    @OptIn(ExperimentalCoroutinesApi::class)
    val selectedProductReviews: StateFlow<List<ProductReview>> =
        _selectedProductId.flatMapLatest { pid ->
            if (pid.isNullOrBlank()) flowOf(emptyList())
            else storeRepository.observeProductReviews(pid).catch { error ->
                unwrapFirestoreOrThrow(error, "reviews")
                emit(emptyList())
            }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val cartTotals: StateFlow<CheckoutTotals> = combine(
        cartItems,
        productsState,
        couponsState,
        shopSettings,
        _appliedCouponCode
    ) { cart, prodState, couponState, settings, couponCode ->
        val products = (prodState as? UiState.Success)?.data.orEmpty()
        val coupons = (couponState as? UiState.Success)?.data.orEmpty()
        val prodById = products.associateBy { it.id }
        val lines = cart.mapNotNull { item ->
            prodById[item.productId]?.let { prod -> CartLine(prod, item.quantity) }
        }
        computeTotals(lines, coupons, settings, couponCode)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), CheckoutTotals())

    val activeCheckoutTotals: StateFlow<CheckoutTotals> = combine(
        _buyNowDraft,
        cartTotals,
        couponsState,
        shopSettings,
        _appliedCouponCode
    ) { buyNow, cartTot, couponState, settings, couponCode ->
        if (buyNow != null) {
            val coupons = (couponState as? UiState.Success)?.data.orEmpty()
            computeTotals(listOf(CartLine(buyNow.first, buyNow.second)), coupons, settings, couponCode)
        } else {
            cartTot
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), CheckoutTotals())

    init {
        viewModelScope.launch {
            customerRepository.ensureProfileInitialized(currentUserId)
            val admin = storeRepository.checkIsAdmin()
            _isAdmin.value = admin
            if (admin) {
                val existingProds = storeRepository.observeProducts().first()
                if (existingProds.isEmpty()) {
                    storeRepository.seedStarterStoreIfEmpty()
                }
            }
        }
        viewModelScope.launch {
            RazorpayManager.outcomes.collect { outcome ->
                when (outcome) {
                    is RazorpayOutcome.Success -> {
                        val draft = pendingRazorpayDraft
                        pendingRazorpayDraft = null
                        if (draft != null) {
                            finalizeOrderInFirestore(
                                totals = draft.totals,
                                address = draft.address,
                                paymentMethod = PaymentMethod.RAZORPAY,
                                paymentStatus = PaymentStatus.PAID,
                                razorpayPaymentId = outcome.paymentId,
                                clearCartAfter = draft.clearCartAfter
                            )
                        }
                    }
                    is RazorpayOutcome.Failure -> {
                        pendingRazorpayDraft = null
                        _isMutating.value = false
                        _actionMessage.value = "Payment unsuccessful: ${outcome.description}"
                    }
                }
            }
        }
    }

    private fun computeTotals(
        lines: List<CartLine>,
        coupons: List<Coupon>,
        settings: ShopSettings,
        couponCode: String?
    ): CheckoutTotals {
        val subtotal = lines.sumOf { it.lineTotal }
        if (subtotal <= 0.0) return CheckoutTotals()
        val delivery = if (settings.freeDeliveryThresholdInr > 0.0 && subtotal >= settings.freeDeliveryThresholdInr) {
            0.0
        } else {
            settings.deliveryChargeInr
        }
        val matchedCoupon = couponCode?.let { code ->
            coupons.firstOrNull { it.code.equals(code, ignoreCase = true) && it.active }
        }
        val discount = matchedCoupon?.computeDiscount(subtotal) ?: 0.0
        val finalTotal = (subtotal + delivery - discount).coerceAtLeast(0.0)
        return CheckoutTotals(
            lines = lines,
            subtotalInr = subtotal,
            deliveryChargeInr = delivery,
            discountInr = discount,
            finalTotalInr = finalTotal,
            appliedCoupon = if (discount > 0.0) matchedCoupon else null
        )
    }

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun selectCategory(categoryId: String?) {
        _selectedCategoryId.value = categoryId
    }

    fun selectProductForReviews(productId: String?) {
        _selectedProductId.value = productId
    }

    fun startBuyNow(product: Product, quantity: Long) {
        _buyNowDraft.value = product to quantity.coerceIn(1L, product.stock.coerceAtLeast(1L))
    }

    fun clearBuyNow() {
        _buyNowDraft.value = null
    }

    fun clearActionMessage() {
        _actionMessage.value = null
    }

    fun clearConfirmedOrder() {
        _confirmedOrderId.value = null
    }

    fun applyCoupon(codeInput: String) {
        val clean = codeInput.trim().uppercase()
        if (clean.isEmpty()) {
            _appliedCouponCode.value = null
            return
        }
        val coupons = (couponsState.value as? UiState.Success)?.data.orEmpty()
        val found = coupons.firstOrNull { it.code.equals(clean, ignoreCase = true) && it.active }
        if (found == null) {
            _actionMessage.value = "Invalid or inactive coupon code: $clean"
            return
        }
        val sub = if (_buyNowDraft.value != null) {
            val (p, q) = _buyNowDraft.value!!
            p.price * q
        } else {
            cartTotals.value.subtotalInr
        }
        if (sub < found.minOrderInr) {
            _actionMessage.value = "Minimum order ₹${found.minOrderInr.toInt()} required for $clean"
            return
        }
        _appliedCouponCode.value = found.code
        _actionMessage.value = "Coupon ${found.code} applied!"
    }

    fun removeCoupon() {
        _appliedCouponCode.value = null
    }

    fun addToCart(product: Product, addQuantity: Long = 1L) {
        if (product.stock <= 0L) {
            _actionMessage.value = "Sorry, ${product.name} is out of stock."
            return
        }
        val currentQty = cartItems.value.firstOrNull { it.productId == product.id }?.quantity ?: 0L
        val nextQty = (currentQty + addQuantity).coerceAtMost(product.stock.coerceAtMost(50L))
        viewModelScope.launch {
            customerRepository.setCartQuantity(currentUserId, product.id, nextQty)
                .onSuccess { _actionMessage.value = "${product.name} added to cart" }
                .onFailure { _actionMessage.value = it.localizedMessage ?: "Failed to update cart" }
        }
    }

    fun updateCartQuantity(productId: String, newQty: Long) {
        viewModelScope.launch {
            customerRepository.setCartQuantity(currentUserId, productId, newQty)
                .onFailure { _actionMessage.value = it.localizedMessage ?: "Failed to update cart" }
        }
    }

    fun toggleWishlist(productId: String) {
        val isSaved = wishlistIds.value.contains(productId)
        viewModelScope.launch {
            customerRepository.toggleWishlist(currentUserId, productId, isSaved)
                .onFailure { _actionMessage.value = it.localizedMessage ?: "Failed to update wishlist" }
        }
    }

    fun updateProfile(name: String, phone: String) {
        viewModelScope.launch {
            _isMutating.value = true
            customerRepository.updateProfile(currentUserId, name, phone)
                .onSuccess { _actionMessage.value = "Profile updated" }
                .onFailure { _actionMessage.value = it.localizedMessage ?: "Failed to save profile" }
            _isMutating.value = false
        }
    }

    fun saveAddress(address: DeliveryAddress) {
        viewModelScope.launch {
            _isMutating.value = true
            customerRepository.saveAddress(currentUserId, address)
                .onSuccess { _actionMessage.value = "Address saved" }
                .onFailure { _actionMessage.value = it.localizedMessage ?: "Failed to save address" }
            _isMutating.value = false
        }
    }

    fun deleteAddress(addressId: String) {
        viewModelScope.launch {
            customerRepository.deleteAddress(currentUserId, addressId)
                .onSuccess { _actionMessage.value = "Address deleted" }
                .onFailure { _actionMessage.value = it.localizedMessage ?: "Failed to delete address" }
        }
    }

    fun submitReview(productId: String, rating: Long, comment: String) {
        val reviewerName = userProfile.value?.name?.ifBlank { "ZEPKART Customer" } ?: "ZEPKART Customer"
        viewModelScope.launch {
            _isMutating.value = true
            customerRepository.submitReview(currentUserId, reviewerName, productId, rating, comment)
                .onSuccess { _actionMessage.value = "Review submitted. Thank you!" }
                .onFailure { _actionMessage.value = it.localizedMessage ?: "Failed to submit review" }
            _isMutating.value = false
        }
    }

    fun placeCodOrder(address: DeliveryAddress) {
        val totals = activeCheckoutTotals.value
        val clearCart = _buyNowDraft.value == null
        viewModelScope.launch {
            finalizeOrderInFirestore(
                totals = totals,
                address = address,
                paymentMethod = PaymentMethod.COD,
                paymentStatus = PaymentStatus.PENDING,
                razorpayPaymentId = "",
                clearCartAfter = clearCart
            )
        }
    }

    fun startRazorpayPayment(activity: Activity, address: DeliveryAddress) {
        val totals = activeCheckoutTotals.value
        if (totals.lines.isEmpty() || totals.finalTotalInr <= 0.0) {
            _actionMessage.value = "Your checkout total must be greater than ₹0."
            return
        }
        val profile = userProfile.value
        pendingRazorpayDraft = PendingRazorpayDraft(
            totals = totals,
            address = address,
            clearCartAfter = _buyNowDraft.value == null
        )
        _isMutating.value = true
        val res = RazorpayManager.startCheckout(
            activity = activity,
            amountInr = totals.finalTotalInr,
            shopName = shopSettings.value.shopName,
            customerName = address.fullName.ifBlank { profile?.name ?: "Customer" },
            customerEmail = profile?.email ?: "",
            customerPhone = address.phone.ifBlank { profile?.phone ?: "" },
            description = "ZEPKART Order (${totals.lines.size} items)"
        )
        res.onFailure { err ->
            pendingRazorpayDraft = null
            _isMutating.value = false
            _actionMessage.value = err.localizedMessage ?: "Unable to open Razorpay Checkout"
        }
    }

    private suspend fun finalizeOrderInFirestore(
        totals: CheckoutTotals,
        address: DeliveryAddress,
        paymentMethod: PaymentMethod,
        paymentStatus: PaymentStatus,
        razorpayPaymentId: String,
        clearCartAfter: Boolean
    ) {
        if (totals.lines.isEmpty()) {
            _actionMessage.value = "No items in checkout."
            _isMutating.value = false
            return
        }
        _isMutating.value = true
        val profile = userProfile.value
        val orderItems = totals.lines.map { line ->
            OrderItem(
                productId = line.product.id,
                name = line.product.name,
                nameHi = line.product.nameHi,
                price = line.product.price,
                quantity = line.quantity,
                imageUrl = line.product.imageUrl
            ).toMap()
        }
        val order = Order(
            userId = currentUserId,
            customerName = address.fullName.ifBlank { profile?.name ?: "Customer" },
            customerEmail = profile?.email ?: "",
            customerPhone = address.phone.ifBlank { profile?.phone ?: "" },
            shippingAddress = address.formatted(),
            items = orderItems,
            subtotalInr = totals.subtotalInr,
            deliveryChargeInr = totals.deliveryChargeInr,
            discountInr = totals.discountInr,
            totalInr = totals.finalTotalInr,
            couponCode = totals.appliedCoupon?.code ?: "",
            paymentMethod = paymentMethod.name,
            paymentStatus = paymentStatus.name,
            razorpayPaymentId = razorpayPaymentId,
            status = OrderStatus.PENDING.name,
            returnStatus = ReturnStatus.NONE.name,
            estimatedDelivery = "Estimated delivery in 2-4 business days",
            trackingNote = "Order placed and awaiting confirmation from ${shopSettings.value.shopName}"
        )
        customerRepository.placeOrder(order, clearCartAfter = clearCartAfter)
            .onSuccess { newOrderId ->
                _buyNowDraft.value = null
                _appliedCouponCode.value = null
                _confirmedOrderId.value = newOrderId
            }
            .onFailure {
                _actionMessage.value = it.localizedMessage ?: "Failed to place order"
            }
        _isMutating.value = false
    }

    fun cancelOrder(orderId: String, reason: String) {
        viewModelScope.launch {
            _isMutating.value = true
            customerRepository.cancelOrder(currentUserId, orderId, reason)
                .onSuccess { _actionMessage.value = "Order $orderId cancelled" }
                .onFailure { _actionMessage.value = it.localizedMessage ?: "Unable to cancel order" }
            _isMutating.value = false
        }
    }

    fun requestReturn(order: Order, reason: String) {
        viewModelScope.launch {
            _isMutating.value = true
            customerRepository.requestReturn(currentUserId, order, reason)
                .onSuccess { _actionMessage.value = "Return & refund request submitted" }
                .onFailure { _actionMessage.value = it.localizedMessage ?: "Unable to submit return request" }
            _isMutating.value = false
        }
    }

    private fun <T> Flow<T>.asUiState(label: String): StateFlow<UiState<T>> =
        map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val msg = unwrapFirestoreOrThrow(error, label)
                emit(UiState.Error(msg))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = UiState.Loading
            )

    private fun unwrapFirestoreOrThrow(error: Throwable, label: String): String {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val rootError = firestoreError ?: error
        Log.w("StoreVM", "Error observing $label", rootError)
        return rootError.localizedMessage ?: "Failed to load $label"
    }
}
