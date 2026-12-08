package com.example.ui.viewmodel

import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.Category
import com.example.data.model.Coupon
import com.example.data.model.Order
import com.example.data.model.OrderStatus
import com.example.data.model.ShopSettings
import com.example.data.model.UiState
import com.example.data.model.UserProfile
import com.example.data.repository.StoreRepository
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.Calendar

enum class SalesPeriod { DAILY, WEEKLY, MONTHLY }

data class SalesReportSummary(
    val totalRevenueInr: Double = 0.0,
    val totalOrders: Int = 0,
    val pendingOrders: Int = 0,
    val deliveredOrders: Int = 0,
    val periodRevenueInr: Double = 0.0,
    val periodOrderCount: Int = 0,
    val avgOrderValueInr: Double = 0.0,
    val breakdownBuckets: List<Pair<String, Double>> = emptyList()
)

class AdminViewModel(
    private val storeRepository: StoreRepository,
    val currentUserId: String
) : ViewModel() {

    private val _selectedSalesPeriod = MutableStateFlow(SalesPeriod.WEEKLY)
    val selectedSalesPeriod: StateFlow<SalesPeriod> = _selectedSalesPeriod.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _adminMessage = MutableStateFlow<String?>(null)
    val adminMessage: StateFlow<String?> = _adminMessage.asStateFlow()

    val allOrdersState: StateFlow<UiState<List<Order>>> =
        storeRepository.observeAllOrdersForAdmin().asUiState("all_orders")

    val allCustomersState: StateFlow<UiState<List<UserProfile>>> =
        storeRepository.observeAllCustomersForAdmin().asUiState("customers")

    val salesReport: StateFlow<SalesReportSummary> =
        combine(allOrdersState, _selectedSalesPeriod) { ordersState, period ->
            val orders = (ordersState as? UiState.Success)?.data.orEmpty()
            computeSalesReport(orders, period)
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), SalesReportSummary())

    fun setSalesPeriod(period: SalesPeriod) {
        _selectedSalesPeriod.value = period
    }

    fun clearAdminMessage() {
        _adminMessage.value = null
    }

    fun seedStarterStore() {
        viewModelScope.launch {
            _isBusy.value = true
            storeRepository.seedStarterStoreIfEmpty()
                .onSuccess { _adminMessage.value = "Starter ZEPKART store catalog populated" }
                .onFailure { _adminMessage.value = it.localizedMessage ?: "Failed to seed store" }
            _isBusy.value = false
        }
    }

    fun saveCategory(category: Category) {
        viewModelScope.launch {
            _isBusy.value = true
            storeRepository.saveCategory(category)
                .onSuccess { _adminMessage.value = "Category saved" }
                .onFailure { _adminMessage.value = it.localizedMessage ?: "Failed to save category" }
            _isBusy.value = false
        }
    }

    fun deleteCategory(categoryId: String) {
        viewModelScope.launch {
            _isBusy.value = true
            storeRepository.deleteCategory(categoryId)
                .onSuccess { _adminMessage.value = "Category deleted" }
                .onFailure { _adminMessage.value = it.localizedMessage ?: "Failed to delete category" }
            _isBusy.value = false
        }
    }

    fun saveProduct(product: ProductFormInput) {
        viewModelScope.launch {
            _isBusy.value = true
            storeRepository.saveProduct(product.toProduct())
                .onSuccess { _adminMessage.value = "Product saved" }
                .onFailure { _adminMessage.value = it.localizedMessage ?: "Failed to save product" }
            _isBusy.value = false
        }
    }

    fun deleteProduct(productId: String) {
        viewModelScope.launch {
            _isBusy.value = true
            storeRepository.deleteProduct(productId)
                .onSuccess { _adminMessage.value = "Product deleted" }
                .onFailure { _adminMessage.value = it.localizedMessage ?: "Failed to delete product" }
            _isBusy.value = false
        }
    }

    fun saveCoupon(coupon: Coupon) {
        viewModelScope.launch {
            _isBusy.value = true
            storeRepository.saveCoupon(coupon)
                .onSuccess { _adminMessage.value = "Coupon ${coupon.code.uppercase()} saved" }
                .onFailure { _adminMessage.value = it.localizedMessage ?: "Failed to save coupon" }
            _isBusy.value = false
        }
    }

    fun deleteCoupon(couponId: String) {
        viewModelScope.launch {
            _isBusy.value = true
            storeRepository.deleteCoupon(couponId)
                .onSuccess { _adminMessage.value = "Coupon deleted" }
                .onFailure { _adminMessage.value = it.localizedMessage ?: "Failed to delete coupon" }
            _isBusy.value = false
        }
    }

    fun saveShopSettings(settings: ShopSettings) {
        viewModelScope.launch {
            _isBusy.value = true
            storeRepository.saveShopSettings(settings)
                .onSuccess { _adminMessage.value = "Store settings saved" }
                .onFailure { _adminMessage.value = it.localizedMessage ?: "Failed to save store settings" }
            _isBusy.value = false
        }
    }

    fun updateOrderStatus(
        order: Order,
        newStatus: String,
        newPaymentStatus: String,
        newReturnStatus: String,
        estimatedDelivery: String,
        trackingNote: String,
        deductStockOnConfirm: Boolean = false
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            storeRepository.updateOrderByAdmin(
                order = order,
                newStatus = newStatus,
                newPaymentStatus = newPaymentStatus,
                newReturnStatus = newReturnStatus,
                estimatedDelivery = estimatedDelivery,
                trackingNote = trackingNote,
                deductStockOnConfirm = deductStockOnConfirm
            )
                .onSuccess { _adminMessage.value = "Order ${order.id} updated to $newStatus" }
                .onFailure { _adminMessage.value = it.localizedMessage ?: "Failed to update order" }
            _isBusy.value = false
        }
    }

    fun encodePickedImage(context: Context, uri: Uri, onEncoded: (String) -> Unit) {
        viewModelScope.launch {
            _isBusy.value = true
            storeRepository.encodePickedImageToDataUri(context, uri)
                .onSuccess { onEncoded(it) }
                .onFailure { _adminMessage.value = it.localizedMessage ?: "Failed to process selected image" }
            _isBusy.value = false
        }
    }

    private fun computeSalesReport(orders: List<Order>, period: SalesPeriod): SalesReportSummary {
        val validOrders = orders.filter { it.status != OrderStatus.CANCELLED.name }
        val totalRev = validOrders.sumOf { it.totalInr }
        val pendingCount = orders.count { it.status == OrderStatus.PENDING.name }
        val deliveredCount = orders.count { it.status == OrderStatus.DELIVERED.name }

        val nowMs = System.currentTimeMillis()
        val windowMs = when (period) {
            SalesPeriod.DAILY -> 24L * 60 * 60 * 1000
            SalesPeriod.WEEKLY -> 7L * 24 * 60 * 60 * 1000
            SalesPeriod.MONTHLY -> 30L * 24 * 60 * 60 * 1000
        }
        val cutoffSec = (nowMs - windowMs) / 1000L
        val periodOrders = validOrders.filter { (it.createdAt?.seconds ?: (nowMs / 1000L)) >= cutoffSec }
        val periodRev = periodOrders.sumOf { it.totalInr }
        val avg = if (periodOrders.isNotEmpty()) periodRev / periodOrders.size else 0.0

        val buckets: List<Pair<String, Double>> = when (period) {
            SalesPeriod.DAILY -> {
                val cal = Calendar.getInstance()
                val slotLabels = listOf("00-06", "06-12", "12-18", "18-24")
                val totals = DoubleArray(4)
                periodOrders.forEach { ord ->
                    val date = ord.createdAt?.toDate() ?: return@forEach
                    cal.time = date
                    val hour = cal.get(Calendar.HOUR_OF_DAY)
                    val slot = (hour / 6).coerceIn(0, 3)
                    totals[slot] += ord.totalInr
                }
                slotLabels.mapIndexed { idx, label -> label to totals[idx] }
            }
            SalesPeriod.WEEKLY -> {
                val dayNames = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")
                val totals = DoubleArray(7)
                val cal = Calendar.getInstance()
                periodOrders.forEach { ord ->
                    val date = ord.createdAt?.toDate() ?: return@forEach
                    cal.time = date
                    val dow = cal.get(Calendar.DAY_OF_WEEK) // Sun=1..Sat=7
                    val idx = if (dow == Calendar.SUNDAY) 6 else dow - 2
                    totals[idx.coerceIn(0, 6)] += ord.totalInr
                }
                dayNames.mapIndexed { idx, label -> label to totals[idx] }
            }
            SalesPeriod.MONTHLY -> {
                val labels = listOf("Wk 1", "Wk 2", "Wk 3", "Wk 4")
                val totals = DoubleArray(4)
                val cal = Calendar.getInstance()
                periodOrders.forEach { ord ->
                    val date = ord.createdAt?.toDate() ?: return@forEach
                    cal.time = date
                    val dom = cal.get(Calendar.DAY_OF_MONTH)
                    val idx = ((dom - 1) / 8).coerceIn(0, 3)
                    totals[idx] += ord.totalInr
                }
                labels.mapIndexed { idx, label -> label to totals[idx] }
            }
        }

        return SalesReportSummary(
            totalRevenueInr = totalRev,
            totalOrders = orders.size,
            pendingOrders = pendingCount,
            deliveredOrders = deliveredCount,
            periodRevenueInr = periodRev,
            periodOrderCount = periodOrders.size,
            avgOrderValueInr = avg,
            breakdownBuckets = buckets
        )
    }

    private fun <T> Flow<T>.asUiState(label: String): StateFlow<UiState<T>> =
        map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w("AdminVM", "Error observing $label", rootError)
                emit(UiState.Error(rootError.localizedMessage ?: "Failed to load $label"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = UiState.Loading
            )
}

data class ProductFormInput(
    val id: String = "",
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
    val ratingAvg: Double = 4.5,
    val ratingCount: Long = 0L,
    val offerTag: String = ""
) {
    fun toProduct() = com.example.data.model.Product(
        id = id,
        name = name,
        nameHi = nameHi,
        description = description,
        descriptionHi = descriptionHi,
        categoryId = categoryId,
        categoryName = categoryName,
        mrp = mrp,
        price = price,
        stock = stock,
        imageUrl = imageUrl,
        featured = featured,
        active = active,
        ratingAvg = ratingAvg,
        ratingCount = ratingCount,
        offerTag = offerTag
    )
}
