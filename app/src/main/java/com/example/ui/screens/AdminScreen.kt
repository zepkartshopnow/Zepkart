package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Inventory
import androidx.compose.material.icons.filled.LocalOffer
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.Category
import com.example.data.model.Coupon
import com.example.data.model.Order
import com.example.data.model.OrderStatus
import com.example.data.model.PaymentStatus
import com.example.data.model.Product
import com.example.data.model.ReturnStatus
import com.example.data.model.ShopSettings
import com.example.data.model.UiState
import com.example.data.model.UserProfile
import com.example.ui.components.OrderStatusChip
import com.example.ui.components.formatInr
import com.example.ui.theme.ZepCobalt
import com.example.ui.theme.ZepEmerald
import com.example.ui.theme.ZepSaffron
import com.example.ui.viewmodel.AdminViewModel
import com.example.ui.viewmodel.SalesPeriod
import com.example.ui.viewmodel.SalesReportSummary

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminScreen(
    adminViewModel: AdminViewModel,
    categoriesState: UiState<List<Category>>,
    productsState: UiState<List<Product>>,
    couponsState: UiState<List<Coupon>>,
    shopSettings: ShopSettings,
    allOrdersState: UiState<List<Order>>,
    allCustomersState: UiState<List<UserProfile>>,
    salesReport: SalesReportSummary,
    selectedSalesPeriod: SalesPeriod,
    isBusy: Boolean,
    adminMessage: String?,
    onBack: () -> Unit
) {
    BackHandler { onBack() }

    var selectedTab by remember { mutableIntStateOf(0) }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(adminMessage) {
        if (!adminMessage.isNullOrBlank()) {
            snackbarHostState.showSnackbar(adminMessage)
            adminViewModel.clearAdminMessage()
        }
    }

    val categories = (categoriesState as? UiState.Success)?.data.orEmpty()
    val products = (productsState as? UiState.Success)?.data.orEmpty()
    val coupons = (couponsState as? UiState.Success)?.data.orEmpty()
    val orders = (allOrdersState as? UiState.Success)?.data.orEmpty()
    val customers = (allCustomersState as? UiState.Success)?.data.orEmpty()

    val tabs = listOf(
        "Reports" to Icons.Filled.TrendingUp,
        "Orders" to Icons.Filled.ReceiptLong,
        "Products" to Icons.Filled.Inventory,
        "Offers" to Icons.Filled.LocalOffer,
        "Customers" to Icons.Filled.People,
        "Settings" to Icons.Filled.Settings
    )

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text("ZEPKART Admin Panel") },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("admin_back_button")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back to Store")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = ZepCobalt,
                    titleContentColor = Color.White,
                    navigationIconContentColor = Color.White
                )
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            if (isBusy) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            }

            ScrollableTabRow(
                selectedTabIndex = selectedTab,
                edgePadding = 12.dp,
                containerColor = MaterialTheme.colorScheme.surface
            ) {
                tabs.forEachIndexed { idx, (label, icon) ->
                    Tab(
                        selected = selectedTab == idx,
                        onClick = { selectedTab = idx },
                        text = { Text(label) },
                        icon = { Icon(icon, contentDescription = label, modifier = Modifier.size(18.dp)) },
                        modifier = Modifier.testTag("admin_tab_${label.lowercase()}")
                    )
                }
            }

            when (selectedTab) {
                0 -> AdminReportsTab(
                    salesReport = salesReport,
                    selectedPeriod = selectedSalesPeriod,
                    productCount = products.size,
                    customerCount = customers.size,
                    onSelectPeriod = adminViewModel::setSalesPeriod,
                    onSeedStarterStore = adminViewModel::seedStarterStore
                )
                1 -> AdminOrdersTab(
                    ordersState = allOrdersState,
                    onUpdateOrder = { order, status, payStatus, retStatus, est, note, deduct ->
                        adminViewModel.updateOrderStatus(order, status, payStatus, retStatus, est, note, deduct)
                    }
                )
                2 -> AdminProductsTab(
                    products = products,
                    categories = categories,
                    onSaveProduct = adminViewModel::saveProduct,
                    onDeleteProduct = adminViewModel::deleteProduct,
                    onPickImage = adminViewModel::encodePickedImage
                )
                3 -> AdminCategoriesCouponsTab(
                    categories = categories,
                    coupons = coupons,
                    onSaveCategory = adminViewModel::saveCategory,
                    onDeleteCategory = adminViewModel::deleteCategory,
                    onSaveCoupon = adminViewModel::saveCoupon,
                    onDeleteCoupon = adminViewModel::deleteCoupon
                )
                4 -> AdminCustomersTab(
                    customers = customers,
                    orders = orders
                )
                5 -> AdminShopSettingsTab(
                    shopSettings = shopSettings,
                    onSaveSettings = adminViewModel::saveShopSettings,
                    onPickImage = adminViewModel::encodePickedImage
                )
            }
        }
    }
}

@Composable
private fun AdminReportsTab(
    salesReport: SalesReportSummary,
    selectedPeriod: SalesPeriod,
    productCount: Int,
    customerCount: Int,
    onSelectPeriod: (SalesPeriod) -> Unit,
    onSeedStarterStore: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text(text = "Store Performance", style = MaterialTheme.typography.titleLarge)

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            MetricCard(
                title = "Total Revenue",
                value = formatInr(salesReport.totalRevenueInr),
                accent = ZepEmerald,
                modifier = Modifier.weight(1f)
            )
            MetricCard(
                title = "Total Orders",
                value = salesReport.totalOrders.toString(),
                accent = ZepCobalt,
                modifier = Modifier.weight(1f)
            )
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            MetricCard(
                title = "Pending Orders",
                value = salesReport.pendingOrders.toString(),
                accent = ZepSaffron,
                modifier = Modifier.weight(1f)
            )
            MetricCard(
                title = "Catalog / Users",
                value = "$productCount / $customerCount",
                accent = MaterialTheme.colorScheme.primary,
                modifier = Modifier.weight(1f)
            )
        }

        // Daily / Weekly / Monthly Sales Report
        Card(
            shape = MaterialTheme.shapes.medium,
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(text = "Sales Reports", style = MaterialTheme.typography.titleMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(
                        SalesPeriod.DAILY to "Daily",
                        SalesPeriod.WEEKLY to "Weekly",
                        SalesPeriod.MONTHLY to "Monthly"
                    ).forEach { (period, label) ->
                        FilterChip(
                            selected = selectedPeriod == period,
                            onClick = { onSelectPeriod(period) },
                            label = { Text(label) },
                            modifier = Modifier.testTag("report_period_${label.lowercase()}")
                        )
                    }
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Column {
                        Text("Period Revenue", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(formatInr(salesReport.periodRevenueInr), style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold))
                    }
                    Column {
                        Text("Orders", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("${salesReport.periodOrderCount}", style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold))
                    }
                    Column {
                        Text("Avg Order", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(formatInr(salesReport.avgOrderValueInr), style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold))
                    }
                }

                // Revenue Bar Chart
                val maxBucket = salesReport.breakdownBuckets.maxOfOrNull { it.second }.takeIf { (it ?: 0.0) > 0.0 } ?: 1.0
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(140.dp)
                        .padding(top = 8.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.Bottom
                ) {
                    salesReport.breakdownBuckets.forEach { (label, value) ->
                        val ratio = (value / maxBucket).toFloat().coerceIn(0.06f, 1f)
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Bottom,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                        ) {
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth(),
                                contentAlignment = Alignment.BottomCenter
                            ) {
                                Box(
                                    modifier = Modifier
                                        .width(22.dp)
                                        .fillMaxHeight(ratio)
                                        .clip(RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp))
                                        .background(if (value > 0.0) ZepCobalt else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
                                )
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(text = label, style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }
        }

        if (productCount == 0) {
            OutlinedButton(
                onClick = onSeedStarterStore,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("admin_seed_catalog_button")
            ) {
                Text("Populate Starter ZEPKART Store Catalog")
            }
        }
    }
}

@Composable
private fun MetricCard(
    title: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(text = title, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(modifier = Modifier.height(6.dp))
            Text(text = value, style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold), color = accent)
        }
    }
}

@Composable
private fun AdminOrdersTab(
    ordersState: UiState<List<Order>>,
    onUpdateOrder: (Order, String, String, String, String, String, Boolean) -> Unit
) {
    var statusFilter by remember { mutableStateOf<String?>(null) }
    var editingOrder by remember { mutableStateOf<Order?>(null) }

    if (editingOrder != null) {
        AdminOrderUpdateDialog(
            order = editingOrder!!,
            onDismiss = { editingOrder = null },
            onSave = { status, payStatus, retStatus, est, note ->
                onUpdateOrder(
                    editingOrder!!,
                    status,
                    payStatus,
                    retStatus,
                    est,
                    note,
                    status == OrderStatus.CONFIRMED.name
                )
                editingOrder = null
            }
        )
    }

    when (ordersState) {
        is UiState.Loading -> Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        is UiState.Error -> Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
            Text(ordersState.message, color = MaterialTheme.colorScheme.error)
        }
        is UiState.Success -> {
            val all = ordersState.data
            val filtered = if (statusFilter == null) all else all.filter { it.status == statusFilter }

            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        FilterChip(selected = statusFilter == null, onClick = { statusFilter = null }, label = { Text("All (${all.size})") })
                        FilterChip(
                            selected = statusFilter == OrderStatus.PENDING.name,
                            onClick = { statusFilter = OrderStatus.PENDING.name },
                            label = { Text("Pending") }
                        )
                        FilterChip(
                            selected = statusFilter == OrderStatus.DELIVERED.name,
                            onClick = { statusFilter = OrderStatus.DELIVERED.name },
                            label = { Text("Delivered") }
                        )
                    }
                }
                if (filtered.isEmpty()) {
                    item {
                        Text(
                            text = "No customer orders in this filter yet.",
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    items(filtered, key = { it.id }) { order ->
                        Card(
                            shape = MaterialTheme.shapes.medium,
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(order.id, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                                    OrderStatusChip(status = order.orderStatusEnum)
                                }
                                Text("${order.customerName} • ${order.customerPhone}", style = MaterialTheme.typography.bodyMedium)
                                Text(order.shippingAddress, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(
                                    text = order.parsedItems().joinToString { "${it.name} ×${it.quantity}" },
                                    style = MaterialTheme.typography.bodySmall
                                )
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("${order.paymentMethod} (${order.paymentStatus})", style = MaterialTheme.typography.labelMedium)
                                    Text(formatInr(order.totalInr), style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                                }
                                if (order.returnStatusEnum != ReturnStatus.NONE) {
                                    Text(
                                        text = "Return: ${order.returnStatus} — ${order.returnReason}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.error
                                    )
                                }
                                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    if (order.status == OrderStatus.PENDING.name) {
                                        Button(
                                            onClick = {
                                                onUpdateOrder(
                                                    order,
                                                    OrderStatus.CONFIRMED.name,
                                                    order.paymentStatus,
                                                    order.returnStatus,
                                                    order.estimatedDelivery,
                                                    "Order accepted & confirmed by store",
                                                    true
                                                )
                                            },
                                            colors = ButtonDefaults.buttonColors(containerColor = ZepEmerald),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("Accept")
                                        }
                                        OutlinedButton(
                                            onClick = {
                                                onUpdateOrder(
                                                    order,
                                                    OrderStatus.CANCELLED.name,
                                                    order.paymentStatus,
                                                    order.returnStatus,
                                                    order.estimatedDelivery,
                                                    "Rejected by shop owner",
                                                    false
                                                )
                                            },
                                            colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Icon(Icons.Filled.Close, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("Reject")
                                        }
                                    }
                                    OutlinedButton(
                                        onClick = { editingOrder = order },
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(Icons.Filled.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Update")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminOrderUpdateDialog(
    order: Order,
    onDismiss: () -> Unit,
    onSave: (String, String, String, String, String) -> Unit
) {
    var status by remember { mutableStateOf(order.status) }
    var paymentStatus by remember { mutableStateOf(order.paymentStatus) }
    var returnStatus by remember { mutableStateOf(order.returnStatus) }
    var estimatedDelivery by remember { mutableStateOf(order.estimatedDelivery) }
    var trackingNote by remember { mutableStateOf(order.trackingNote) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Update ${order.id}") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Order Status", style = MaterialTheme.typography.labelLarge)
                OrderStatus.entries.chunked(2).forEach { pair ->
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        pair.forEach { st ->
                            FilterChip(
                                selected = status == st.name,
                                onClick = { status = st.name },
                                label = { Text(st.name.replace('_', ' '), style = MaterialTheme.typography.labelSmall) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
                Text("Payment Status", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(PaymentStatus.PENDING, PaymentStatus.PAID, PaymentStatus.REFUNDED).forEach { ps ->
                        FilterChip(
                            selected = paymentStatus == ps.name,
                            onClick = { paymentStatus = ps.name },
                            label = { Text(ps.name, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }
                if (order.returnStatus != ReturnStatus.NONE.name) {
                    Text("Return Status", style = MaterialTheme.typography.labelLarge)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(ReturnStatus.APPROVED, ReturnStatus.REJECTED, ReturnStatus.COMPLETED).forEach { rs ->
                            FilterChip(
                                selected = returnStatus == rs.name,
                                onClick = { returnStatus = rs.name },
                                label = { Text(rs.name, style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = estimatedDelivery,
                    onValueChange = { estimatedDelivery = it },
                    label = { Text("Estimated Delivery") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = trackingNote,
                    onValueChange = { trackingNote = it },
                    label = { Text("Tracking Note") },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(onClick = { onSave(status, paymentStatus, returnStatus, estimatedDelivery, trackingNote) }) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
