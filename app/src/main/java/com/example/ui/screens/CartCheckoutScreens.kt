package com.example.ui.screens

import android.app.Activity
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.LocalOffer
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Remove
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
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.Coupon
import com.example.data.model.DeliveryAddress
import com.example.data.model.PaymentMethod
import com.example.data.model.ShopSettings
import com.example.data.model.UserProfile
import com.example.i18n.LocalAppLanguage
import com.example.i18n.LocalZepStrings
import com.example.payment.RazorpayManager
import com.example.ui.components.ZepkartImage
import com.example.ui.components.formatInr
import com.example.ui.components.localizedName
import com.example.ui.theme.ZepCobalt
import com.example.ui.theme.ZepEmerald
import com.example.ui.theme.ZepSaffron
import com.example.ui.viewmodel.CheckoutTotals

@Composable
fun CartScreen(
    totals: CheckoutTotals,
    shopSettings: ShopSettings,
    availableCoupons: List<Coupon>,
    onUpdateQuantity: (String, Long) -> Unit,
    onApplyCoupon: (String) -> Unit,
    onRemoveCoupon: () -> Unit,
    onProceedToCheckout: () -> Unit,
    onGoHome: () -> Unit
) {
    val strings = LocalZepStrings.current
    val lang = LocalAppLanguage.current
    var couponInput by remember { mutableStateOf("") }

    if (totals.lines.isEmpty()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Image(
                painter = painterResource(id = R.drawable.img_empty_bag),
                contentDescription = strings.emptyCartTitle,
                modifier = Modifier.size(180.dp)
            )
            Spacer(modifier = Modifier.height(16.dp))
            Text(text = strings.emptyCartTitle, style = MaterialTheme.typography.headlineSmall)
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = strings.emptyCartSubtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(20.dp))
            Button(
                onClick = onGoHome,
                modifier = Modifier.testTag("empty_cart_shop_button")
            ) {
                Text(strings.shopNow)
            }
        }
        return
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Surface(color = ZepCobalt) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${strings.navCart} (${totals.lines.sumOf { it.quantity }})",
                    style = MaterialTheme.typography.headlineSmall,
                    color = Color.White
                )
                Text(
                    text = formatInr(totals.finalTotalInr),
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = ZepSaffron
                )
            }
        }

        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Free Delivery Progress Banner
            if (shopSettings.freeDeliveryThresholdInr > 0) {
                item {
                    val threshold = shopSettings.freeDeliveryThresholdInr
                    val progress = (totals.subtotalInr / threshold).toFloat().coerceIn(0f, 1f)
                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = if (progress >= 1f) MaterialTheme.colorScheme.tertiaryContainer
                            else MaterialTheme.colorScheme.primaryContainer
                        )
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(
                                text = if (progress >= 1f) strings.freeDeliveryUnlocked
                                else "${strings.freeDeliveryProgress}: ${formatInr(threshold - totals.subtotalInr)}",
                                style = MaterialTheme.typography.labelLarge,
                                color = if (progress >= 1f) MaterialTheme.colorScheme.onTertiaryContainer
                                else MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            LinearProgressIndicator(
                                progress = { progress },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp)
                                    .clip(RoundedCornerShape(50))
                            )
                        }
                    }
                }
            }

            items(totals.lines, key = { it.product.id }) { line ->
                val prod = line.product
                Card(
                    shape = MaterialTheme.shapes.medium,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ZepkartImage(
                            imageUrl = prod.imageUrl,
                            contentDescription = prod.localizedName(lang),
                            modifier = Modifier
                                .size(78.dp)
                                .clip(RoundedCornerShape(12.dp))
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = prod.localizedName(lang),
                                style = MaterialTheme.typography.titleSmall,
                                maxLines = 2
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "${formatInr(prod.price)} × ${line.quantity} = ${formatInr(line.lineTotal)}",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        IconButton(
                                            onClick = { onUpdateQuantity(prod.id, line.quantity - 1L) },
                                            modifier = Modifier
                                                .size(36.dp)
                                                .testTag("cart_minus_${prod.id}")
                                        ) {
                                            Icon(Icons.Filled.Remove, contentDescription = "Decrease", modifier = Modifier.size(16.dp))
                                        }
                                        Text(
                                            text = line.quantity.toString(),
                                            style = MaterialTheme.typography.titleSmall,
                                            modifier = Modifier.padding(horizontal = 8.dp)
                                        )
                                        IconButton(
                                            onClick = {
                                                if (line.quantity < prod.stock.coerceAtMost(50L)) {
                                                    onUpdateQuantity(prod.id, line.quantity + 1L)
                                                }
                                            },
                                            modifier = Modifier
                                                .size(36.dp)
                                                .testTag("cart_plus_${prod.id}")
                                        ) {
                                            Icon(Icons.Filled.Add, contentDescription = "Increase", modifier = Modifier.size(16.dp))
                                        }
                                    }
                                }
                                Spacer(modifier = Modifier.weight(1f))
                                IconButton(
                                    onClick = { onUpdateQuantity(prod.id, 0L) },
                                    modifier = Modifier.testTag("cart_remove_${prod.id}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.DeleteOutline,
                                        contentDescription = strings.remove,
                                        tint = MaterialTheme.colorScheme.error
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Coupon Box
            item {
                Card(
                    shape = MaterialTheme.shapes.medium,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.LocalOffer, contentDescription = null, tint = ZepEmerald, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(text = strings.applyCoupon, style = MaterialTheme.typography.titleMedium)
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        if (totals.appliedCoupon != null) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.tertiaryContainer,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "${totals.appliedCoupon.code} (-${formatInr(totals.discountInr)})",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onTertiaryContainer
                                    )
                                    TextButton(onClick = onRemoveCoupon) {
                                        Text(strings.remove)
                                    }
                                }
                            }
                        } else {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedTextField(
                                    value = couponInput,
                                    onValueChange = { couponInput = it.uppercase() },
                                    placeholder = { Text(strings.couponHint) },
                                    singleLine = true,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("coupon_code_input")
                                )
                                Button(
                                    onClick = { onApplyCoupon(couponInput) },
                                    enabled = couponInput.isNotBlank(),
                                    modifier = Modifier.testTag("apply_coupon_button")
                                ) {
                                    Text(strings.apply)
                                }
                            }
                            val activeCoupons = availableCoupons.filter { it.active }
                            if (activeCoupons.isNotEmpty()) {
                                Spacer(modifier = Modifier.height(8.dp))
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    items(activeCoupons, key = { it.id }) { coupon ->
                                        SuggestionChip(
                                            onClick = {
                                                couponInput = coupon.code
                                                onApplyCoupon(coupon.code)
                                            },
                                            label = { Text("${coupon.code} • ${coupon.description.ifBlank { "Offer" }}") }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Bill Summary
            item {
                BillSummaryCard(totals = totals)
            }
        }

        Surface(shadowElevation = 8.dp, color = MaterialTheme.colorScheme.surface) {
            Button(
                onClick = onProceedToCheckout,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
                    .height(52.dp)
                    .testTag("proceed_to_checkout_button"),
                shape = MaterialTheme.shapes.medium,
                colors = ButtonDefaults.buttonColors(
                    containerColor = ZepSaffron,
                    contentColor = Color(0xFF1F1300)
                )
            ) {
                Text(
                    text = "${strings.proceedToCheckout} • ${formatInr(totals.finalTotalInr)}",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                )
            }
        }
    }
}

@Composable
fun BillSummaryCard(totals: CheckoutTotals) {
    val strings = LocalZepStrings.current
    Card(
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            BillRow(strings.subtotal, formatInr(totals.subtotalInr))
            BillRow(
                strings.deliveryCharge,
                if (totals.deliveryChargeInr == 0.0) strings.free else formatInr(totals.deliveryChargeInr),
                valueColor = if (totals.deliveryChargeInr == 0.0) ZepEmerald else MaterialTheme.colorScheme.onSurface
            )
            if (totals.discountInr > 0.0) {
                BillRow(
                    strings.couponDiscount,
                    "-${formatInr(totals.discountInr)}",
                    valueColor = ZepEmerald
                )
            }
            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(
                    text = strings.finalTotal,
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                )
                Text(
                    text = formatInr(totals.finalTotalInr),
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

@Composable
private fun BillRow(
    label: String,
    value: String,
    valueColor: Color = MaterialTheme.colorScheme.onSurface
) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(text = label, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(text = value, style = MaterialTheme.typography.titleSmall, color = valueColor)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CheckoutScreen(
    totals: CheckoutTotals,
    addresses: List<DeliveryAddress>,
    profile: UserProfile?,
    isMutating: Boolean,
    confirmedOrderId: String?,
    onBack: () -> Unit,
    onSaveAddress: (DeliveryAddress) -> Unit,
    onPlaceCodOrder: (DeliveryAddress) -> Unit,
    onStartRazorpay: (Activity, DeliveryAddress) -> Unit,
    onOrderConfirmedDismiss: (String) -> Unit
) {
    BackHandler { onBack() }

    val strings = LocalZepStrings.current
    val context = LocalContext.current
    var selectedAddressId by remember(addresses) {
        mutableStateOf(addresses.firstOrNull { it.defaultAddress }?.id ?: addresses.firstOrNull()?.id)
    }
    LaunchedEffect(addresses) {
        if (selectedAddressId == null || addresses.none { it.id == selectedAddressId }) {
            selectedAddressId = addresses.firstOrNull { it.defaultAddress }?.id ?: addresses.firstOrNull()?.id
        }
    }

    var selectedPayment by remember { mutableStateOf(PaymentMethod.COD) }
    var showAddAddressDialog by remember { mutableStateOf(false) }

    val selectedAddress = addresses.firstOrNull { it.id == selectedAddressId }
    val razorpayReady = RazorpayManager.isConfigured

    if (confirmedOrderId != null) {
        AlertDialog(
            onDismissRequest = { onOrderConfirmedDismiss(confirmedOrderId) },
            icon = {
                Icon(
                    imageVector = Icons.Filled.CheckCircle,
                    contentDescription = null,
                    tint = ZepEmerald,
                    modifier = Modifier.size(44.dp)
                )
            },
            title = { Text(strings.orderConfirmed) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("${strings.orderIdLabel}: $confirmedOrderId", fontWeight = FontWeight.Bold)
                    Text("${strings.orderStatusLabel}: ${strings.statusPending}")
                    Text("${strings.estimatedDeliveryLabel}: 2-4 business days")
                }
            },
            confirmButton = {
                Button(
                    onClick = { onOrderConfirmedDismiss(confirmedOrderId) },
                    modifier = Modifier.testTag("order_confirmed_track_button")
                ) {
                    Text(strings.trackOrder)
                }
            }
        )
    }

    if (showAddAddressDialog) {
        AddressEditorDialog(
            initial = DeliveryAddress(
                fullName = profile?.name ?: "",
                phone = profile?.phone ?: "",
                defaultAddress = addresses.isEmpty()
            ),
            onDismiss = { showAddAddressDialog = false },
            onSave = {
                onSaveAddress(it)
                showAddAddressDialog = false
            }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(strings.checkoutTitle) },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("checkout_back_button")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = ZepCobalt,
                    titleContentColor = Color.White,
                    navigationIconContentColor = Color.White
                )
            )
        },
        bottomBar = {
            Surface(shadowElevation = 8.dp, color = MaterialTheme.colorScheme.surface) {
                Button(
                    onClick = {
                        val addr = selectedAddress ?: return@Button
                        if (selectedPayment == PaymentMethod.COD) {
                            onPlaceCodOrder(addr)
                        } else {
                            val activity = context as? Activity
                            if (activity != null) onStartRazorpay(activity, addr)
                        }
                    },
                    enabled = !isMutating &&
                        selectedAddress != null &&
                        totals.lines.isNotEmpty() &&
                        (selectedPayment == PaymentMethod.COD || razorpayReady),
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(16.dp)
                        .height(54.dp)
                        .testTag("place_order_button"),
                    shape = MaterialTheme.shapes.medium,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ZepSaffron,
                        contentColor = Color(0xFF1F1300)
                    )
                ) {
                    if (isMutating) {
                        CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.dp)
                    } else {
                        Text(
                            text = "${strings.placeOrder} • ${formatInr(totals.finalTotalInr)}",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Address Picker
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(text = strings.selectAddress, style = MaterialTheme.typography.titleLarge)
                OutlinedButton(
                    onClick = { showAddAddressDialog = true },
                    modifier = Modifier.testTag("checkout_add_address_button")
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(strings.addNewAddress)
                }
            }

            if (addresses.isEmpty()) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Please add a delivery address to place your order.",
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            } else {
                addresses.forEach { addr ->
                    val chosen = addr.id == selectedAddressId
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { selectedAddressId = addr.id }
                            .testTag("checkout_addr_${addr.id}"),
                        border = BorderStroke(
                            if (chosen) 2.dp else 1.dp,
                            if (chosen) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                        ),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            RadioButton(selected = chosen, onClick = { selectedAddressId = addr.id })
                            Spacer(modifier = Modifier.width(6.dp))
                            Column {
                                Text(
                                    text = "${addr.label} • ${addr.fullName}",
                                    style = MaterialTheme.typography.titleSmall
                                )
                                Text(
                                    text = addr.formatted(),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            // Payment Method
            Text(text = strings.paymentMethod, style = MaterialTheme.typography.titleLarge)

            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { selectedPayment = PaymentMethod.COD }
                    .testTag("payment_cod_card"),
                border = BorderStroke(
                    if (selectedPayment == PaymentMethod.COD) 2.dp else 1.dp,
                    if (selectedPayment == PaymentMethod.COD) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                ),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    RadioButton(
                        selected = selectedPayment == PaymentMethod.COD,
                        onClick = { selectedPayment = PaymentMethod.COD }
                    )
                    Icon(Icons.Filled.Payments, contentDescription = null, tint = ZepEmerald)
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(strings.codTitle, style = MaterialTheme.typography.titleSmall)
                        Text(strings.codSubtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }

            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { selectedPayment = PaymentMethod.RAZORPAY }
                    .testTag("payment_razorpay_card"),
                border = BorderStroke(
                    if (selectedPayment == PaymentMethod.RAZORPAY) 2.dp else 1.dp,
                    if (selectedPayment == PaymentMethod.RAZORPAY) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                ),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        RadioButton(
                            selected = selectedPayment == PaymentMethod.RAZORPAY,
                            onClick = { selectedPayment = PaymentMethod.RAZORPAY }
                        )
                        Icon(Icons.Filled.CreditCard, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(strings.razorpayTitle, style = MaterialTheme.typography.titleSmall)
                            Text(strings.razorpaySubtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    if (!razorpayReady) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Configure RAZORPAY_KEY_ID in the AI Studio Secrets panel to enable live Razorpay UPI/Card checkout. Cash on Delivery works immediately.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }
                }
            }

            BillSummaryCard(totals = totals)
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
fun AddressEditorDialog(
    initial: DeliveryAddress,
    onDismiss: () -> Unit,
    onSave: (DeliveryAddress) -> Unit
) {
    var fullName by remember { mutableStateOf(initial.fullName) }
    var phone by remember { mutableStateOf(initial.phone) }
    var line1 by remember { mutableStateOf(initial.line1) }
    var line2 by remember { mutableStateOf(initial.line2) }
    var city by remember { mutableStateOf(initial.city) }
    var state by remember { mutableStateOf(initial.state) }
    var pincode by remember { mutableStateOf(initial.pincode) }
    var label by remember { mutableStateOf(initial.label.ifBlank { "Home" }) }
    var isDefault by remember { mutableStateOf(initial.defaultAddress) }

    val canSave = fullName.trim().isNotEmpty() &&
        phone.trim().length >= 7 &&
        line1.trim().length >= 3 &&
        city.trim().length >= 2 &&
        state.trim().length >= 2 &&
        pincode.trim().length >= 4

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial.id.isBlank()) "Add Delivery Address" else "Edit Address") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("Home", "Work", "Other").forEach { tag ->
                        FilterChip(
                            selected = label == tag,
                            onClick = { label = tag },
                            label = { Text(tag) }
                        )
                    }
                }
                OutlinedTextField(value = fullName, onValueChange = { fullName = it }, label = { Text("Full Name*") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("Mobile Number*") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = line1, onValueChange = { line1 = it }, label = { Text("House / Flat / Street*") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = line2, onValueChange = { line2 = it }, label = { Text("Landmark (Optional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = city, onValueChange = { city = it }, label = { Text("City*") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = state, onValueChange = { state = it }, label = { Text("State*") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                OutlinedTextField(value = pincode, onValueChange = { pincode = it }, label = { Text("PIN Code*") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.clickable { isDefault = !isDefault }) {
                    androidx.compose.material3.Checkbox(checked = isDefault, onCheckedChange = { isDefault = it })
                    Text("Set as default delivery address")
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        initial.copy(
                            fullName = fullName.trim(),
                            phone = phone.trim(),
                            line1 = line1.trim(),
                            line2 = line2.trim(),
                            city = city.trim(),
                            state = state.trim(),
                            pincode = pincode.trim(),
                            label = label,
                            defaultAddress = isDefault
                        )
                    )
                },
                enabled = canSave
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
