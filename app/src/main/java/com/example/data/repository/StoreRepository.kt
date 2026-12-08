package com.example.data.repository

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import com.example.R
import com.example.data.model.Category
import com.example.data.model.Coupon
import com.example.data.model.Order
import com.example.data.model.OrderStatus
import com.example.data.model.Product
import com.example.data.model.ProductReview
import com.example.data.model.ShopSettings
import com.example.data.model.UserProfile
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream

class StoreRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    companion object {
        const val OWNER_ADMIN_EMAIL = "aayanans08@gmail.com"
        const val SETTINGS_DOC_ID = "store"
    }

    private fun requireSignedInUid(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("Please sign in with Google first.")
    }

    suspend fun checkIsAdmin(): Boolean {
        val user = auth.currentUser ?: return false
        if (user.email.equals(OWNER_ADMIN_EMAIL, ignoreCase = true) && user.isEmailVerified) {
            return true
        }
        return try {
            val doc = db.collection("admins").document(user.uid).get().await()
            doc.exists()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            false
        }
    }

    fun observeCategories(): Flow<List<Category>> = flow {
        requireSignedInUid()
        emitAll(
            db.collection("categories")
                .snapshots()
                .map { snap ->
                    snap.toObjects(Category::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.sortOrder }
                }
                .catch { error -> handleStreamError(error, "categories") }
        )
    }

    fun observeProducts(): Flow<List<Product>> = flow {
        requireSignedInUid()
        emitAll(
            db.collection("products")
                .snapshots()
                .map { snap ->
                    snap.toObjects(Product::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error -> handleStreamError(error, "products") }
        )
    }

    fun observeProductReviews(productId: String): Flow<List<ProductReview>> = flow {
        requireSignedInUid()
        require(productId.isNotBlank())
        val path = "products/$productId/reviews"
        emitAll(
            db.collection("products").document(productId).collection("reviews")
                .snapshots()
                .map { snap ->
                    snap.toObjects(ProductReview::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error -> handleStreamError(error, path) }
        )
    }

    fun observeCoupons(): Flow<List<Coupon>> = flow {
        requireSignedInUid()
        emitAll(
            db.collection("coupons")
                .snapshots()
                .map { snap ->
                    snap.toObjects(Coupon::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.code }
                }
                .catch { error -> handleStreamError(error, "coupons") }
        )
    }

    fun observeShopSettings(): Flow<ShopSettings> = flow {
        requireSignedInUid()
        val path = "shop_settings/$SETTINGS_DOC_ID"
        emitAll(
            db.collection("shop_settings").document(SETTINGS_DOC_ID)
                .snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(ShopSettings::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                            ?: ShopSettings()
                    } else {
                        ShopSettings()
                    }
                }
                .catch { error -> handleStreamError(error, path) }
        )
    }

    fun observeAllOrdersForAdmin(): Flow<List<Order>> = flow {
        requireSignedInUid()
        emitAll(
            db.collection("orders")
                .snapshots()
                .map { snap ->
                    snap.toObjects(Order::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error -> handleStreamError(error, "orders") }
        )
    }

    fun observeAllCustomersForAdmin(): Flow<List<UserProfile>> = flow {
        requireSignedInUid()
        emitAll(
            db.collection("users")
                .snapshots()
                .map { snap ->
                    snap.toObjects(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.name.lowercase() }
                }
                .catch { error -> handleStreamError(error, "users") }
        )
    }

    // --- Admin Mutations ---

    suspend fun saveCategory(category: Category): Result<Unit> {
        val docId = category.id.ifBlank { "cat_${System.currentTimeMillis()}" }
        val path = "categories/$docId"
        return try {
            requireSignedInUid()
            val trimmedName = category.name.trim()
            require(trimmedName.isNotEmpty() && trimmedName.length <= 60) { "Category name must be 1-60 characters." }
            val ref = db.collection("categories").document(docId)
            if (category.id.isBlank()) {
                val payload = mapOf(
                    "name" to trimmedName,
                    "nameHi" to category.nameHi.trim().take(60),
                    "iconName" to category.iconName.ifBlank { "category" }.take(40),
                    "sortOrder" to category.sortOrder.coerceIn(0L, 1000L),
                    "active" to category.active,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                ref.set(payload).await()
            } else {
                val payload = mapOf(
                    "name" to trimmedName,
                    "nameHi" to category.nameHi.trim().take(60),
                    "iconName" to category.iconName.ifBlank { "category" }.take(40),
                    "sortOrder" to category.sortOrder.coerceIn(0L, 1000L),
                    "active" to category.active,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                ref.update(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteCategory(categoryId: String): Result<Unit> {
        val path = "categories/$categoryId"
        return try {
            requireSignedInUid()
            require(categoryId.isNotBlank())
            db.collection("categories").document(categoryId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun saveProduct(product: Product): Result<Unit> {
        val docId = product.id.ifBlank { "prod_${System.currentTimeMillis()}" }
        val path = "products/$docId"
        return try {
            requireSignedInUid()
            val cleanName = product.name.trim()
            val cleanDesc = product.description.trim()
            require(cleanName.isNotEmpty() && cleanName.length <= 120) { "Product name must be 1-120 characters." }
            require(cleanDesc.isNotEmpty() && cleanDesc.length <= 2000) { "Description must be 1-2000 characters." }
            require(product.categoryId.isNotBlank()) { "Please select a category." }
            require(product.mrp > 0.0 && product.price > 0.0 && product.price <= product.mrp) {
                "Selling price must be > ₹0 and <= MRP."
            }
            require(product.stock >= 0L) { "Stock cannot be negative." }

            val ref = db.collection("products").document(docId)
            if (product.id.isBlank()) {
                val payload = buildMap<String, Any> {
                    put("name", cleanName)
                    if (product.nameHi.isNotBlank()) put("nameHi", product.nameHi.trim().take(120))
                    put("description", cleanDesc)
                    if (product.descriptionHi.isNotBlank()) put("descriptionHi", product.descriptionHi.trim().take(2000))
                    put("categoryId", product.categoryId)
                    put("categoryName", product.categoryName.ifBlank { "General" }.take(60))
                    put("mrp", product.mrp)
                    put("price", product.price)
                    put("stock", product.stock.coerceIn(0L, 1_000_000L))
                    if (product.imageUrl.isNotBlank()) put("imageUrl", product.imageUrl.take(580_000))
                    put("featured", product.featured)
                    put("active", product.active)
                    put("ratingAvg", product.ratingAvg.coerceIn(0.0, 5.0))
                    put("ratingCount", product.ratingCount.coerceAtLeast(0L))
                    if (product.offerTag.isNotBlank()) put("offerTag", product.offerTag.trim().take(40))
                    put("createdAt", FieldValue.serverTimestamp())
                    put("updatedAt", FieldValue.serverTimestamp())
                }
                ref.set(payload).await()
            } else {
                val payload = mapOf(
                    "name" to cleanName,
                    "nameHi" to product.nameHi.trim().take(120),
                    "description" to cleanDesc,
                    "descriptionHi" to product.descriptionHi.trim().take(2000),
                    "categoryId" to product.categoryId,
                    "categoryName" to product.categoryName.ifBlank { "General" }.take(60),
                    "mrp" to product.mrp,
                    "price" to product.price,
                    "stock" to product.stock.coerceIn(0L, 1_000_000L),
                    "imageUrl" to product.imageUrl.take(580_000),
                    "featured" to product.featured,
                    "active" to product.active,
                    "offerTag" to product.offerTag.trim().take(40),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                ref.update(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteProduct(productId: String): Result<Unit> {
        val path = "products/$productId"
        return try {
            requireSignedInUid()
            require(productId.isNotBlank())
            db.collection("products").document(productId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun saveCoupon(coupon: Coupon): Result<Unit> {
        val cleanCode = coupon.code.trim().uppercase().replace(" ", "")
        val path = "coupons/$cleanCode"
        return try {
            requireSignedInUid()
            require(cleanCode.matches(Regex("^[A-Z0-9_\\-]{2,24}$"))) {
                "Coupon code must be 2-24 uppercase letters/numbers."
            }
            require(coupon.discountValue > 0.0) { "Discount value must be > 0." }
            val ref = db.collection("coupons").document(cleanCode)
            val existing = ref.get().await()
            if (!existing.exists()) {
                val payload = mapOf(
                    "code" to cleanCode,
                    "discountType" to if (coupon.discountType == "FLAT") "FLAT" else "PERCENT",
                    "discountValue" to coupon.discountValue,
                    "maxDiscountInr" to coupon.maxDiscountInr.coerceAtLeast(0.0),
                    "minOrderInr" to coupon.minOrderInr.coerceAtLeast(0.0),
                    "description" to coupon.description.trim().take(160),
                    "active" to coupon.active,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                ref.set(payload).await()
            } else {
                val payload = mapOf(
                    "code" to cleanCode,
                    "discountType" to if (coupon.discountType == "FLAT") "FLAT" else "PERCENT",
                    "discountValue" to coupon.discountValue,
                    "maxDiscountInr" to coupon.maxDiscountInr.coerceAtLeast(0.0),
                    "minOrderInr" to coupon.minOrderInr.coerceAtLeast(0.0),
                    "description" to coupon.description.trim().take(160),
                    "active" to coupon.active,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                ref.update(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteCoupon(couponId: String): Result<Unit> {
        val path = "coupons/$couponId"
        return try {
            requireSignedInUid()
            require(couponId.isNotBlank())
            db.collection("coupons").document(couponId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun saveShopSettings(settings: ShopSettings): Result<Unit> {
        val path = "shop_settings/$SETTINGS_DOC_ID"
        return try {
            requireSignedInUid()
            val ref = db.collection("shop_settings").document(SETTINGS_DOC_ID)
            val payload = buildMap<String, Any> {
                put("shopName", settings.shopName.trim().ifBlank { "ZEPKART" }.take(60))
                if (settings.logoUrl.isNotBlank()) put("logoUrl", settings.logoUrl.take(580_000))
                else put("logoUrl", "")
                put("contactNumber", settings.contactNumber.trim().ifBlank { "+91 98765 43210" }.take(25))
                put("whatsappNumber", settings.whatsappNumber.trim().ifBlank { "919876543210" }.take(25))
                put("shopAddress", settings.shopAddress.trim().ifBlank { "Bengaluru, India" }.take(300))
                put("deliveryChargeInr", settings.deliveryChargeInr.coerceIn(0.0, 10000.0))
                put("freeDeliveryThresholdInr", settings.freeDeliveryThresholdInr.coerceAtLeast(0.0))
                put("returnPolicy", settings.returnPolicy.trim().ifBlank { "7-day return policy." }.take(4000))
                put("termsAndConditions", settings.termsAndConditions.trim().ifBlank { "Standard store terms." }.take(4000))
                put("privacyPolicy", settings.privacyPolicy.trim().ifBlank { "Customer data is kept private." }.take(4000))
                put("updatedAt", FieldValue.serverTimestamp())
            }
            val exists = ref.get().await().exists()
            if (exists) ref.update(payload).await() else ref.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun updateOrderByAdmin(
        order: Order,
        newStatus: String,
        newPaymentStatus: String,
        newReturnStatus: String,
        estimatedDelivery: String,
        trackingNote: String,
        deductStockOnConfirm: Boolean = false
    ): Result<Unit> {
        val path = "orders/${order.id}"
        return try {
            requireSignedInUid()
            require(order.id.isNotBlank())
            val batch = db.batch()
            val orderRef = db.collection("orders").document(order.id)
            batch.update(
                orderRef,
                mapOf(
                    "status" to newStatus,
                    "paymentStatus" to newPaymentStatus,
                    "returnStatus" to newReturnStatus,
                    "estimatedDelivery" to estimatedDelivery.trim().take(120),
                    "trackingNote" to trackingNote.trim().take(200),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            // When transitioning from PENDING to CONFIRMED, safely decrement product stock
            if (deductStockOnConfirm && order.status == OrderStatus.PENDING.name && newStatus == OrderStatus.CONFIRMED.name) {
                for (item in order.parsedItems()) {
                    if (item.productId.isNotBlank() && item.quantity > 0L) {
                        val prodSnap = db.collection("products").document(item.productId).get().await()
                        if (prodSnap.exists()) {
                            val currentStock = prodSnap.getLong("stock") ?: 0L
                            val nextStock = (currentStock - item.quantity).coerceAtLeast(0L)
                            batch.update(
                                prodSnap.reference,
                                mapOf(
                                    "stock" to nextStock,
                                    "updatedAt" to FieldValue.serverTimestamp()
                                )
                            )
                        }
                    }
                }
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun seedStarterStoreIfEmpty(): Result<Unit> {
        return try {
            requireSignedInUid()
            val batch = db.batch()
            val existingCats = db.collection("categories").limit(1).get().await()
            if (existingCats.isEmpty) {
                val cats = listOf(
                    Triple("cat_electronics", "Electronics", "इलेक्ट्रॉनिक्स") to ("devices" to 1L),
                    Triple("cat_fashion", "Fashion", "फ़ैशन") to ("checkroom" to 2L),
                    Triple("cat_home", "Home & Living", "घर और लिविंग") to ("chair" to 3L),
                    Triple("cat_grocery", "Daily Needs", "दैनिक ज़रूरतें") to ("local_grocery_store" to 4L),
                    Triple("cat_beauty", "Personal Care", "पर्सनल केयर") to ("spa" to 5L)
                )
                cats.forEach { (names, meta) ->
                    val (id, en, hi) = names
                    val (icon, order) = meta
                    batch.set(
                        db.collection("categories").document(id),
                        mapOf(
                            "name" to en,
                            "nameHi" to hi,
                            "iconName" to icon,
                            "sortOrder" to order,
                            "active" to true,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
            }

            val existingProds = db.collection("products").limit(1).get().await()
            if (existingProds.isEmpty) {
                val starterProducts = listOf(
                    mapOf(
                        "id" to "prod_zepbuds_pro",
                        "name" to "ZepBuds Pro ANC Wireless Earbuds",
                        "nameHi" to "ज़ेपबड्स प्रो वायरलेस ईयरबड्स",
                        "description" to "Active noise cancellation up to 42dB, 40-hour total playback, fast USB-C charging, IPX5 sweat resistance, and rich bass drivers tuned for Indian music.",
                        "descriptionHi" to "42dB एक्टिव नॉइज़ कैंसलेशन, 40 घंटे बैटरी लाइफ, फास्ट टाइप-C चार्जिंग और दमदार बास के साथ प्रीमियम वायरलेस ईयरबड्स।",
                        "categoryId" to "cat_electronics",
                        "categoryName" to "Electronics",
                        "mrp" to 3999.0,
                        "price" to 2299.0,
                        "stock" to 32L,
                        "imageUrl" to "res:img_hero_mega_sale",
                        "featured" to true,
                        "active" to true,
                        "ratingAvg" to 4.7,
                        "ratingCount" to 48L,
                        "offerTag" to "Bestseller"
                    ),
                    mapOf(
                        "id" to "prod_smartwatch_pulse",
                        "name" to "ZepWatch Pulse AMOLED Smartwatch",
                        "nameHi" to "ज़ेपवॉच पल्स AMOLED स्मार्टवॉच",
                        "description" to "1.43-inch crisp AMOLED display, Bluetooth calling, SpO2 & heart rate tracking, 100+ sports modes, and 7-day battery backup.",
                        "descriptionHi" to "1.43 इंच AMOLED डिस्प्ले, ब्लूटूथ कॉलिंग, हार्ट रेट और SpO2 मॉनिटरिंग के साथ 7 दिन की बैटरी वाली स्मार्टवॉच।",
                        "categoryId" to "cat_electronics",
                        "categoryName" to "Electronics",
                        "mrp" to 5999.0,
                        "price" to 3499.0,
                        "stock" to 18L,
                        "imageUrl" to "res:img_hero_mega_sale",
                        "featured" to true,
                        "active" to true,
                        "ratingAvg" to 4.6,
                        "ratingCount" to 31L,
                        "offerTag" to "Flash Deal"
                    ),
                    mapOf(
                        "id" to "prod_sneakers_urban",
                        "name" to "UrbanStride Classic White Sneakers",
                        "nameHi" to "अर्बनस्ट्राइड क्लासिक व्हाइट स्नीकर्स",
                        "description" to "Breathable cushioned memory-foam insole with durable anti-skid rubber sole for all-day comfort.",
                        "descriptionHi" to "पूरे दिन आराम के लिए मेमोरी-फोम इनसोल और मजबूत एंटी-स्किड सोल वाले स्टाइलिश स्नीकर्स।",
                        "categoryId" to "cat_fashion",
                        "categoryName" to "Fashion",
                        "mrp" to 2499.0,
                        "price" to 1499.0,
                        "stock" to 24L,
                        "imageUrl" to "res:img_hero_mega_sale",
                        "featured" to true,
                        "active" to true,
                        "ratingAvg" to 4.5,
                        "ratingCount" to 22L,
                        "offerTag" to "40% OFF"
                    ),
                    mapOf(
                        "id" to "prod_lamp_brass",
                        "name" to "Artisan Brass Minimalist Desk Lamp",
                        "nameHi" to "आर्टिज़न ब्रास मिनिमलिस्ट डेस्क लैंप",
                        "description" to "Warm golden-finish brushed metal reading lamp ideal for study tables, workspaces, and cosy bedside corners.",
                        "descriptionHi" to "पढ़ाई, ऑफिस डेस्क और बेडरूम के लिए आकर्षक ब्रश्ड ब्रास फ़िनिश वाला प्रीमियम लैंप।",
                        "categoryId" to "cat_home",
                        "categoryName" to "Home & Living",
                        "mrp" to 2199.0,
                        "price" to 1399.0,
                        "stock" to 15L,
                        "imageUrl" to "res:img_hero_home_living",
                        "featured" to true,
                        "active" to true,
                        "ratingAvg" to 4.8,
                        "ratingCount" to 19L,
                        "offerTag" to "Top Rated"
                    ),
                    mapOf(
                        "id" to "prod_mug_ceramic",
                        "name" to "Handcrafted Ceramic Coffee Mug Set (2 Pcs)",
                        "nameHi" to "हैंडक्राफ्टेड सिरेमिक कॉफ़ी मग सेट (2 पीस)",
                        "description" to "Microwave-safe stoneware ceramic mugs (320ml each) in speckled ivory and emerald glaze with gold rim.",
                        "descriptionHi" to "माइक्रोवेव-सेफ 320ml सिरेमिक कॉफ़ी मग सेट, आइवरी और एमराल्ड ग्लैज़ के साथ।",
                        "categoryId" to "cat_home",
                        "categoryName" to "Home & Living",
                        "mrp" to 999.0,
                        "price" to 599.0,
                        "stock" to 40L,
                        "imageUrl" to "res:img_hero_home_living",
                        "featured" to false,
                        "active" to true,
                        "ratingAvg" to 4.7,
                        "ratingCount" to 27L,
                        "offerTag" to "Value Combo"
                    ),
                    mapOf(
                        "id" to "prod_cotton_throw",
                        "name" to "Woven Handloom Cotton Sofa Throw",
                        "nameHi" to "बुना हुआ हैंडलूम कॉटन सोफा थ्रो",
                        "description" to "100% breathable organic cotton woven throw blanket with subtle emerald stripes and tassels.",
                        "descriptionHi" to "100% शुद्ध कॉटन से बना मुलायम और टिकाऊ हैंडलूम सोफा थ्रो।",
                        "categoryId" to "cat_home",
                        "categoryName" to "Home & Living",
                        "mrp" to 1599.0,
                        "price" to 949.0,
                        "stock" to 20L,
                        "imageUrl" to "res:img_hero_home_living",
                        "featured" to false,
                        "active" to true,
                        "ratingAvg" to 4.4,
                        "ratingCount" to 14L,
                        "offerTag" to ""
                    ),
                    mapOf(
                        "id" to "prod_organic_tea",
                        "name" to "Assam First Flush Masala Chai Tin (250g)",
                        "nameHi" to "असम मसाला चाय प्रीमियम टिन (250 ग्राम)",
                        "description" to "Single-origin Assam CTC & orthodox tea leaves blended with green cardamom, ginger, and cinnamon.",
                        "descriptionHi" to "इलायची, अदरक और दालचीनी के स्वाद के साथ शुद्ध असम मसाला चाय।",
                        "categoryId" to "cat_grocery",
                        "categoryName" to "Daily Needs",
                        "mrp" to 450.0,
                        "price" to 325.0,
                        "stock" to 60L,
                        "imageUrl" to "res:img_hero_home_living",
                        "featured" to false,
                        "active" to true,
                        "ratingAvg" to 4.9,
                        "ratingCount" to 54L,
                        "offerTag" to "Fresh Batch"
                    ),
                    mapOf(
                        "id" to "prod_grooming_kit",
                        "name" to "Pure Botanics Skincare Travel Kit",
                        "nameHi" to "प्योर बोटैनिक्स स्किनकेयर ट्रैवल किट",
                        "description" to "Paraben-free Aloe & Saffron face wash, Vitamin-C serum, and daily matte sunscreen SPF 50.",
                        "descriptionHi" to "केसर और एलोवेरा फेस वॉश, विटामिन-C सीरम और SPF 50 सनस्क्रीन कॉम्बो।",
                        "categoryId" to "cat_beauty",
                        "categoryName" to "Personal Care",
                        "mrp" to 1299.0,
                        "price" to 799.0,
                        "stock" to 28L,
                        "imageUrl" to "res:img_hero_home_living",
                        "featured" to false,
                        "active" to true,
                        "ratingAvg" to 4.5,
                        "ratingCount" to 16L,
                        "offerTag" to "38% OFF"
                    )
                )
                starterProducts.forEach { p ->
                    val id = p["id"] as String
                    val payload = HashMap<String, Any>(p.filterKeys { it != "id" }).apply {
                        put("createdAt", FieldValue.serverTimestamp())
                        put("updatedAt", FieldValue.serverTimestamp())
                    }
                    batch.set(db.collection("products").document(id), payload)
                }
            }

            val existingCoupons = db.collection("coupons").limit(1).get().await()
            if (existingCoupons.isEmpty) {
                batch.set(
                    db.collection("coupons").document("ZEP10"),
                    mapOf(
                        "code" to "ZEP10",
                        "discountType" to "PERCENT",
                        "discountValue" to 10.0,
                        "maxDiscountInr" to 500.0,
                        "minOrderInr" to 799.0,
                        "description" to "Get 10% off up to ₹500 on orders ₹799+",
                        "active" to true,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                batch.set(
                    db.collection("coupons").document("WELCOME150"),
                    mapOf(
                        "code" to "WELCOME150",
                        "discountType" to "FLAT",
                        "discountValue" to 150.0,
                        "maxDiscountInr" to 150.0,
                        "minOrderInr" to 999.0,
                        "description" to "Flat ₹150 off on orders ₹999+",
                        "active" to true,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }

            val settingsRef = db.collection("shop_settings").document(SETTINGS_DOC_ID)
            if (!settingsRef.get().await().exists()) {
                val defaults = ShopSettings()
                batch.set(
                    settingsRef,
                    mapOf(
                        "shopName" to defaults.shopName,
                        "logoUrl" to "",
                        "contactNumber" to defaults.contactNumber,
                        "whatsappNumber" to defaults.whatsappNumber,
                        "shopAddress" to defaults.shopAddress,
                        "deliveryChargeInr" to defaults.deliveryChargeInr,
                        "freeDeliveryThresholdInr" to defaults.freeDeliveryThresholdInr,
                        "returnPolicy" to defaults.returnPolicy,
                        "termsAndConditions" to defaults.termsAndConditions,
                        "privacyPolicy" to defaults.privacyPolicy,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }

            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "seed_starter_store")
            Result.failure(e)
        }
    }

    suspend fun encodePickedImageToDataUri(context: Context, uri: Uri): Result<String> =
        withContext(Dispatchers.IO) {
            try {
                val inputStream = context.contentResolver.openInputStream(uri)
                    ?: error("Could not read selected image.")
                val original = inputStream.use { BitmapFactory.decodeStream(it) }
                    ?: error("Unsupported image format.")
                val maxDim = 560
                val scale = minOf(
                    maxDim.toFloat() / original.width.coerceAtLeast(1),
                    maxDim.toFloat() / original.height.coerceAtLeast(1),
                    1f
                )
                val targetW = (original.width * scale).toInt().coerceAtLeast(1)
                val targetH = (original.height * scale).toInt().coerceAtLeast(1)
                val scaled = if (scale < 1f) {
                    Bitmap.createScaledBitmap(original, targetW, targetH, true)
                } else original

                val baos = ByteArrayOutputStream()
                var quality = 78
                scaled.compress(Bitmap.CompressFormat.JPEG, quality, baos)
                while (baos.size() > 320_000 && quality > 30) {
                    baos.reset()
                    quality -= 12
                    scaled.compress(Bitmap.CompressFormat.JPEG, quality, baos)
                }
                if (scaled !== original) scaled.recycle()
                original.recycle()

                val b64 = Base64.encodeToString(baos.toByteArray(), Base64.NO_WRAP)
                Result.success("data:image/jpeg;base64,$b64")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    private fun handleStreamError(error: Throwable, path: String): Nothing {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser != null) {
            handleFirestoreError(exceptionToLog, OperationType.LIST, path)
        }
        throw error
    }
}
