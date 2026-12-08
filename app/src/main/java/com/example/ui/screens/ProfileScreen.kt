package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Policy
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.DeliveryAddress
import com.example.data.model.ShopSettings
import com.example.data.model.UserProfile
import com.example.i18n.AppLanguage
import com.example.i18n.LocalAppLanguage
import com.example.i18n.LocalZepStrings
import com.example.ui.components.LanguageTogglePill
import com.example.ui.theme.ZepCobalt
import com.example.ui.theme.ZepEmerald
import com.example.ui.theme.ZepSaffron

@Composable
fun ProfileScreen(
    profile: UserProfile?,
    addresses: List<DeliveryAddress>,
    shopSettings: ShopSettings,
    isAdmin: Boolean,
    onUpdateProfile: (String, String) -> Unit,
    onSaveAddress: (DeliveryAddress) -> Unit,
    onDeleteAddress: (String) -> Unit,
    onOpenAdmin: () -> Unit,
    onLanguageChange: (AppLanguage) -> Unit,
    onSignOut: () -> Unit
) {
    val strings = LocalZepStrings.current
    val lang = LocalAppLanguage.current
    val context = LocalContext.current

    var editingProfile by remember { mutableStateOf(false) }
    var nameInput by remember(profile) { mutableStateOf(profile?.name ?: "") }
    var phoneInput by remember(profile) { mutableStateOf(profile?.phone ?: "") }

    var editingAddress by remember { mutableStateOf<DeliveryAddress?>(null) }
    var policyDialog by remember { mutableStateOf<Pair<String, String>?>(null) }

    if (editingAddress != null) {
        AddressEditorDialog(
            initial = editingAddress!!,
            onDismiss = { editingAddress = null },
            onSave = {
                onSaveAddress(it)
                editingAddress = null
            }
        )
    }

    if (policyDialog != null) {
        AlertDialog(
            onDismissRequest = { policyDialog = null },
            title = { Text(policyDialog!!.first) },
            text = {
                Text(
                    text = policyDialog!!.second,
                    modifier = Modifier.verticalScroll(rememberScrollState())
                )
            },
            confirmButton = {
                Button(onClick = { policyDialog = null }) { Text("Close") }
            }
        )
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
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Person, contentDescription = null, tint = Color.White)
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = strings.profileTitle,
                        style = MaterialTheme.typography.headlineSmall,
                        color = Color.White
                    )
                }
                LanguageTogglePill(language = lang, onToggle = onLanguageChange)
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Admin Quick Access Card
            if (isAdmin) {
                Card(
                    onClick = onOpenAdmin,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("profile_admin_card"),
                    colors = CardDefaults.cardColors(containerColor = ZepSaffron),
                    shape = MaterialTheme.shapes.medium
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Filled.AdminPanelSettings,
                            contentDescription = null,
                            tint = Color(0xFF1F1300),
                            modifier = Modifier.size(32.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = strings.ownerAdminPanel,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = Color(0xFF1F1300)
                            )
                            Text(
                                text = strings.adminSubtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFF3E2700)
                            )
                        }
                    }
                }
            }

            // Profile Card
            Card(
                shape = MaterialTheme.shapes.medium,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(text = profile?.name ?: "ZEPKART Customer", style = MaterialTheme.typography.titleLarge)
                        IconButton(
                            onClick = { editingProfile = !editingProfile },
                            modifier = Modifier.testTag("edit_profile_button")
                        ) {
                            Icon(Icons.Filled.Edit, contentDescription = strings.editProfile)
                        }
                    }
                    Text(
                        text = "${strings.email}: ${profile?.email ?: "-"}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "${strings.mobileNumber}: ${profile?.phone?.ifBlank { "Not added yet" } ?: "Not added yet"}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    if (editingProfile) {
                        OutlinedTextField(
                            value = nameInput,
                            onValueChange = { nameInput = it },
                            label = { Text(strings.fullName) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = phoneInput,
                            onValueChange = { phoneInput = it },
                            label = { Text(strings.mobileNumber) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Button(
                            onClick = {
                                onUpdateProfile(nameInput, phoneInput)
                                editingProfile = false
                            },
                            enabled = nameInput.isNotBlank(),
                            modifier = Modifier.testTag("save_profile_button")
                        ) {
                            Text(strings.save)
                        }
                    }
                }
            }

            // Saved Delivery Addresses
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(text = strings.savedAddresses, style = MaterialTheme.typography.titleLarge)
                OutlinedButton(
                    onClick = {
                        editingAddress = DeliveryAddress(
                            fullName = profile?.name ?: "",
                            phone = profile?.phone ?: "",
                            defaultAddress = addresses.isEmpty()
                        )
                    },
                    modifier = Modifier.testTag("profile_add_address_button")
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(strings.addNewAddress)
                }
            }

            if (addresses.isEmpty()) {
                Text(
                    text = "No saved addresses yet.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                addresses.forEach { addr ->
                    Card(
                        shape = MaterialTheme.shapes.medium,
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Icon(Icons.Filled.LocationOn, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(modifier = Modifier.width(8.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${addr.label}${if (addr.defaultAddress) " (Default)" else ""}",
                                    style = MaterialTheme.typography.titleSmall
                                )
                                Text(text = addr.formatted(), style = MaterialTheme.typography.bodySmall)
                            }
                            IconButton(onClick = { editingAddress = addr }) {
                                Icon(Icons.Filled.Edit, contentDescription = "Edit address")
                            }
                            IconButton(onClick = { onDeleteAddress(addr.id) }) {
                                Icon(Icons.Filled.DeleteOutline, contentDescription = "Delete address", tint = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }
            }

            // Shop Contact, WhatsApp & Legal Policies
            Card(
                shape = MaterialTheme.shapes.medium,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(text = strings.storeInfoAndPolicies, style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = "${shopSettings.shopName} • ${shopSettings.shopAddress}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = {
                                val wa = shopSettings.whatsappNumber.filter { it.isDigit() }
                                val uri = Uri.parse("https://wa.me/$wa")
                                runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, uri)) }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("whatsapp_shop_button"),
                            colors = ButtonDefaults.buttonColors(containerColor = ZepEmerald)
                        ) {
                            Icon(Icons.Filled.Chat, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(strings.chatWhatsapp)
                        }
                        OutlinedButton(
                            onClick = {
                                val uri = Uri.parse("tel:${shopSettings.contactNumber}")
                                runCatching { context.startActivity(Intent(Intent.ACTION_DIAL, uri)) }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("call_shop_button")
                        ) {
                            Icon(Icons.Filled.Call, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(strings.callStore)
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        TextButton(onClick = { policyDialog = strings.returnPolicy to shopSettings.returnPolicy }) {
                            Icon(Icons.Filled.Policy, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(strings.returnPolicy, style = MaterialTheme.typography.labelMedium)
                        }
                        TextButton(onClick = { policyDialog = strings.termsAndConditions to shopSettings.termsAndConditions }) {
                            Text(strings.termsAndConditions, style = MaterialTheme.typography.labelMedium)
                        }
                    }
                    TextButton(onClick = { policyDialog = strings.privacyPolicy to shopSettings.privacyPolicy }) {
                        Text(strings.privacyPolicy, style = MaterialTheme.typography.labelMedium)
                    }
                }
            }

            // Language Preference Card
            Card(
                shape = MaterialTheme.shapes.medium,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Language, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.width(10.dp))
                        Text("Language / भाषा", style = MaterialTheme.typography.titleSmall)
                    }
                    LanguageTogglePill(language = lang, onToggle = onLanguageChange)
                }
            }

            OutlinedButton(
                onClick = onSignOut,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("sign_out_button"),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error)
            ) {
                Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(strings.signOut)
            }
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}
