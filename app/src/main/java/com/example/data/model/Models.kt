package com.example.data.model

import androidx.annotation.Keep
import com.example.i18n.ZepStrings
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

enum class OrderStatus {
    PENDING, CONFIRMED, PROCESSING, SHIPPED, OUT_FOR_DELIVERY, DELIVERED, CANCELLED;

    fun localized(s: ZepStrings): String = when (this) {
        PENDING -> s.statusPending
        CONFIRMED -> s.statusConfirmed
        PROCESSING -> s.statusProcessing
        SHIPPED -> s.statusShipped
        OUT_FOR_DELIVERY -> s.statusOutForDelivery
        DELIVERED -> s.statusDelivered
        CANCELLED -> s.statusCancelled
    }

    companion object {
        fun fromRaw(raw: String): OrderStatus =
            entries.firstOrNull { it.name == raw } ?: PENDING
    }
}

enum class PaymentMethod {
    COD, RAZORPAY;

    companion object {
        fun fromRaw(raw: String): PaymentMethod =
            entries.firstOrNull { it.name == raw } ?: COD
    }
}

enum class PaymentStatus {
    PENDING, PAID, REFUND_REQUESTED, REFUNDED, FAILED;

    fun localized(s: ZepStrings): String = when (this) {
        PENDING -> s.payPending
        PAID -> s.payPaid
        REFUND_REQUESTED -> s.payRefundRequested
        REFUNDED -> s.payRefunded
        FAILED -> s.payFailed
    }

    companion object {
        fun fromRaw(raw: String): PaymentStatus =
            entries.firstOrNull { it.name == raw } ?: PENDING
    }
}

enum class ReturnStatus {
    NONE, REQUESTED, APPROVED, REJECTED, COMPLETED;

    fun localized(s: ZepStrings): String = when (this) {
        NONE -> s.returnNone
        REQUESTED -> s.returnRequested
        APPROVED -> s.returnApproved
        REJECTED -> s.returnRejected
        COMPLETED -> s.returnCompleted
    }

    companion object {
        fun fromRaw(raw: String): ReturnStatus =
            entries.firstOrNull { it.name == raw } ?: NONE
    }
}

@Keep
@IgnoreExtraProperties
data class Category(
    @DocumentId val id: String = "",
    val name: String = "",
    val nameHi: String = "",
    val iconName: String = "category",
    val sortOrder: Long = 0L,
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Product(
    @DocumentId val id: String = "",
    val name: String = "",
    val nameHi: String = "",
    val description: String = "",
    val descriptionHi: String = "",
    val categoryId: String = "",
    val categoryName: String = "",
    val mrp: Double = 0.0,
    val price: Double = 0.0,
    val stock: Long = 0L,
    val imageUrl: String = "",
    val featured: Boolean = false,
    val active: Boolean = true,
    val ratingAvg: Double = 0.0,
    val ratingCount: Long = 0L,
    val offerTag: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val discountPercent: Int
        get() = if (mrp > 0.0 && mrp > price) {
            (((mrp - price) / mrp) * 100.0).toInt().coerceIn(0, 99)
        } else 0
}

@Keep
@IgnoreExtraProperties
data class ProductReview(
    @DocumentId val id: String = "",
    val productId: String = "",
    val userId: String = "",
    val userName: String = "",
    val rating: Long = 5L,
    val comment: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Coupon(
    @DocumentId val id: String = "",
    val code: String = "",
    val discountType: String = "PERCENT",
    val discountValue: Double = 0.0,
    val maxDiscountInr: Double = 0.0,
    val minOrderInr: Double = 0.0,
    val description: String = "",
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun computeDiscount(subtotal: Double): Double {
        if (!active || subtotal < minOrderInr || subtotal <= 0.0) return 0.0
        return if (discountType == "FLAT") {
            discountValue.coerceAtMost(subtotal)
        } else {
            val pct = subtotal * (discountValue / 100.0)
            if (maxDiscountInr > 0.0) pct.coerceAtMost(maxDiscountInr) else pct
        }
    }
}

@Keep
@IgnoreExtraProperties
data class ShopSettings(
    @DocumentId val id: String = "store",
    val shopName: String = "ZEPKART",
    val logoUrl: String = "",
    val contactNumber: String = "+91 98765 43210",
    val whatsappNumber: String = "919876543210",
    val shopAddress: String = "42 MG Road, Indiranagar, Bengaluru, Karnataka 560038",
    val deliveryChargeInr: Double = 49.0,
    val freeDeliveryThresholdInr: Double = 499.0,
    val returnPolicy: String = "Easy 7-day return & full refund on unused items in original packaging. Damaged or defective items are replaced immediately.",
    val termsAndConditions: String = "Orders placed on ZEPKART are fulfilled directly by our shop. Prices are inclusive of applicable GST in INR (₹).",
    val privacyPolicy: String = "ZEPKART collects only your name, email, mobile number, and delivery address to fulfill orders and support requests.",
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val email: String = "",
    val phone: String = "",
    val photoUrl: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class DeliveryAddress(
    @DocumentId val id: String = "",
    val fullName: String = "",
    val phone: String = "",
    val line1: String = "",
    val line2: String = "",
    val city: String = "",
    val state: String = "",
    val pincode: String = "",
    val label: String = "Home",
    val defaultAddress: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun formatted(): String = buildString {
        append(fullName).append(" (").append(phone).append(")\n")
        append(line1)
        if (line2.isNotBlank()) append(", ").append(line2)
        append(", ").append(city).append(", ").append(state).append(" - ").append(pincode)
    }
}

@Keep
@IgnoreExtraProperties
data class CartItem(
    @DocumentId val id: String = "",
    val productId: String = "",
    val quantity: Long = 1L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class WishlistItem(
    @DocumentId val id: String = "",
    val productId: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class OrderItem(
    val productId: String = "",
    val name: String = "",
    val nameHi: String = "",
    val price: Double = 0.0,
    val quantity: Long = 1L,
    val imageUrl: String = ""
) {
    fun toMap(): Map<String, Any> = mapOf(
        "productId" to productId,
        "name" to name,
        "nameHi" to nameHi,
        "price" to price,
        "quantity" to quantity,
        "imageUrl" to imageUrl
    )
}

@Keep
@IgnoreExtraProperties
data class Order(
    @DocumentId val id: String = "",
    val userId: String = "",
    val customerName: String = "",
    val customerEmail: String = "",
    val customerPhone: String = "",
    val shippingAddress: String = "",
    val items: List<Map<String, Any>> = emptyList(),
    val subtotalInr: Double = 0.0,
    val deliveryChargeInr: Double = 0.0,
    val discountInr: Double = 0.0,
    val totalInr: Double = 0.0,
    val couponCode: String = "",
    val paymentMethod: String = PaymentMethod.COD.name,
    val paymentStatus: String = PaymentStatus.PENDING.name,
    val razorpayPaymentId: String = "",
    val status: String = OrderStatus.PENDING.name,
    val returnStatus: String = ReturnStatus.NONE.name,
    val cancelReason: String = "",
    val returnReason: String = "",
    val estimatedDelivery: String = "Delivery in 2-4 business days",
    val trackingNote: String = "Order placed and awaiting store confirmation",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun parsedItems(): List<OrderItem> = items.map { raw ->
        OrderItem(
            productId = raw["productId"] as? String ?: "",
            name = raw["name"] as? String ?: "",
            nameHi = raw["nameHi"] as? String ?: "",
            price = (raw["price"] as? Number)?.toDouble() ?: 0.0,
            quantity = (raw["quantity"] as? Number)?.toLong() ?: 1L,
            imageUrl = raw["imageUrl"] as? String ?: ""
        )
    }

    val orderStatusEnum: OrderStatus get() = OrderStatus.fromRaw(status)
    val paymentMethodEnum: PaymentMethod get() = PaymentMethod.fromRaw(paymentMethod)
    val paymentStatusEnum: PaymentStatus get() = PaymentStatus.fromRaw(paymentStatus)
    val returnStatusEnum: ReturnStatus get() = ReturnStatus.fromRaw(returnStatus)
}

fun Order.toCreateMap(): Map<String, Any> = buildMap {
    put("userId", userId)
    put("customerName", customerName)
    put("customerEmail", customerEmail)
    put("customerPhone", customerPhone)
    put("shippingAddress", shippingAddress)
    put("items", items)
    put("subtotalInr", subtotalInr)
    put("deliveryChargeInr", deliveryChargeInr)
    put("discountInr", discountInr)
    put("totalInr", totalInr)
    if (couponCode.isNotBlank()) put("couponCode", couponCode)
    put("paymentMethod", paymentMethod)
    put("paymentStatus", paymentStatus)
    if (razorpayPaymentId.isNotBlank()) put("razorpayPaymentId", razorpayPaymentId)
    put("status", status)
    put("returnStatus", returnStatus)
    if (estimatedDelivery.isNotBlank()) put("estimatedDelivery", estimatedDelivery)
    if (trackingNote.isNotBlank()) put("trackingNote", trackingNote)
    put("createdAt", FieldValue.serverTimestamp())
    put("updatedAt", FieldValue.serverTimestamp())
}
