package com.example.ui.screens

import android.content.Context
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.Order
import com.example.data.model.OrderStatus
import com.example.data.model.ShopSettings
import com.example.data.model.UserProfile
import com.example.ui.components.ZepkartImage
import com.example.ui.components.formatInr

@Composable
fun AdminCustomersTab(
    customers: List<UserProfile>,
    orders: List<Order>
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Text(
                text = "Registered Customers (${customers.size})",
                style = MaterialTheme.typography.titleLarge
            )
        }
        if (customers.isEmpty()) {
            item {
                Text(
                    text = "No customer records yet.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            items(customers, key = { it.userId }) { customer ->
                val custOrders = orders.filter { it.userId == customer.userId && it.status != OrderStatus.CANCELLED.name }
                val totalSpend = custOrders.sumOf { it.totalInr }
                Card(
                    shape = MaterialTheme.shapes.medium,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Filled.Person, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(customer.name, style = MaterialTheme.typography.titleSmall)
                            Text(customer.email, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            if (customer.phone.isNotBlank()) {
                                Text("Phone: ${customer.phone}", style = MaterialTheme.typography.bodySmall)
                            }
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(formatInr(totalSpend), style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                            Text("${custOrders.size} orders", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AdminShopSettingsTab(
    shopSettings: ShopSettings,
    onSaveSettings: (ShopSettings) -> Unit,
    onPickImage: (Context, Uri, (String) -> Unit) -> Unit
) {
    val context = LocalContext.current
    var shopName by remember(shopSettings) { mutableStateOf(shopSettings.shopName) }
    var logoUrl by remember(shopSettings) { mutableStateOf(shopSettings.logoUrl) }
    var contactNumber by remember(shopSettings) { mutableStateOf(shopSettings.contactNumber) }
    var whatsappNumber by remember(shopSettings) { mutableStateOf(shopSettings.whatsappNumber) }
    var shopAddress by remember(shopSettings) { mutableStateOf(shopSettings.shopAddress) }
    var deliveryStr by remember(shopSettings) { mutableStateOf(shopSettings.deliveryChargeInr.toInt().toString()) }
    var freeThresholdStr by remember(shopSettings) { mutableStateOf(shopSettings.freeDeliveryThresholdInr.toInt().toString()) }
    var returnPolicy by remember(shopSettings) { mutableStateOf(shopSettings.returnPolicy) }
    var terms by remember(shopSettings) { mutableStateOf(shopSettings.termsAndConditions) }
    var privacy by remember(shopSettings) { mutableStateOf(shopSettings.privacyPolicy) }

    val logoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            onPickImage(context, uri) { encoded -> logoUrl = encoded }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(text = "Shop Owner Settings", style = MaterialTheme.typography.titleLarge)

        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            if (logoUrl.isNotBlank()) {
                ZepkartImage(
                    imageUrl = logoUrl,
                    contentDescription = "Shop Logo",
                    modifier = Modifier
                        .size(64.dp)
                        .clip(RoundedCornerShape(12.dp))
                )
            }
            OutlinedButton(
                onClick = {
                    logoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                },
                modifier = Modifier.testTag("upload_shop_logo_button")
            ) {
                Icon(Icons.Filled.Image, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Upload Shop Logo")
            }
        }

        OutlinedTextField(value = shopName, onValueChange = { shopName = it }, label = { Text("Shop Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = contactNumber, onValueChange = { contactNumber = it }, label = { Text("Contact Number") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = whatsappNumber, onValueChange = { whatsappNumber = it }, label = { Text("WhatsApp Number (with country code)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = shopAddress, onValueChange = { shopAddress = it }, label = { Text("Shop Address") }, minLines = 2, modifier = Modifier.fillMaxWidth())

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedTextField(value = deliveryStr, onValueChange = { deliveryStr = it }, label = { Text("Delivery Charge ₹") }, singleLine = true, modifier = Modifier.weight(1f))
            OutlinedTextField(value = freeThresholdStr, onValueChange = { freeThresholdStr = it }, label = { Text("Free Delivery Above ₹") }, singleLine = true, modifier = Modifier.weight(1f))
        }

        OutlinedTextField(value = returnPolicy, onValueChange = { returnPolicy = it }, label = { Text("Return & Refund Policy") }, minLines = 3, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = terms, onValueChange = { terms = it }, label = { Text("Terms & Conditions") }, minLines = 3, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = privacy, onValueChange = { privacy = it }, label = { Text("Privacy Policy") }, minLines = 3, modifier = Modifier.fillMaxWidth())

        Button(
            onClick = {
                onSaveSettings(
                    ShopSettings(
                        shopName = shopName.trim(),
                        logoUrl = logoUrl.trim(),
                        contactNumber = contactNumber.trim(),
                        whatsappNumber = whatsappNumber.trim(),
                        shopAddress = shopAddress.trim(),
                        deliveryChargeInr = deliveryStr.toDoubleOrNull() ?: 49.0,
                        freeDeliveryThresholdInr = freeThresholdStr.toDoubleOrNull() ?: 499.0,
                        returnPolicy = returnPolicy.trim(),
                        termsAndConditions = terms.trim(),
                        privacyPolicy = privacy.trim()
                    )
                )
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .testTag("save_shop_settings_button")
        ) {
            Text("Save Store Settings")
        }
        Spacer(modifier = Modifier.height(16.dp))
    }
}
