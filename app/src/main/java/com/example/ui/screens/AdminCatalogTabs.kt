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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Image
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import com.example.data.model.Category
import com.example.data.model.Coupon
import com.example.data.model.Product
import com.example.ui.components.ZepkartImage
import com.example.ui.components.formatInr
import com.example.ui.viewmodel.ProductFormInput

@Composable
fun AdminProductsTab(
    products: List<Product>,
    categories: List<Category>,
    onSaveProduct: (ProductFormInput) -> Unit,
    onDeleteProduct: (String) -> Unit,
    onPickImage: (Context, Uri, (String) -> Unit) -> Unit
) {
    var editingProduct by remember { mutableStateOf<ProductFormInput?>(null) }

    if (editingProduct != null) {
        ProductEditorDialog(
            initial = editingProduct!!,
            categories = categories,
            onDismiss = { editingProduct = null },
            onPickImage = onPickImage,
            onSave = {
                onSaveProduct(it)
                editingProduct = null
            }
        )
    }

    Scaffold(
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    val defaultCat = categories.firstOrNull()
                    editingProduct = ProductFormInput(
                        categoryId = defaultCat?.id ?: "",
                        categoryName = defaultCat?.name ?: ""
                    )
                },
                modifier = Modifier.testTag("admin_add_product_fab")
            ) {
                Icon(Icons.Filled.Add, contentDescription = "Add Product")
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(products, key = { it.id }) { prod ->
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
                            contentDescription = prod.name,
                            modifier = Modifier
                                .size(64.dp)
                                .clip(RoundedCornerShape(10.dp))
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(prod.name, style = MaterialTheme.typography.titleSmall, maxLines = 1)
                            Text(
                                "${formatInr(prod.price)} (MRP ${formatInr(prod.mrp)}) • Stock: ${prod.stock}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                "${prod.categoryName} • ${if (prod.active) "Active" else "Hidden"}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        IconButton(
                            onClick = {
                                editingProduct = ProductFormInput(
                                    id = prod.id,
                                    name = prod.name,
                                    nameHi = prod.nameHi,
                                    description = prod.description,
                                    descriptionHi = prod.descriptionHi,
                                    categoryId = prod.categoryId,
                                    categoryName = prod.categoryName,
                                    mrp = prod.mrp,
                                    price = prod.price,
                                    stock = prod.stock,
                                    imageUrl = prod.imageUrl,
                                    featured = prod.featured,
                                    active = prod.active,
                                    ratingAvg = prod.ratingAvg,
                                    ratingCount = prod.ratingCount,
                                    offerTag = prod.offerTag
                                )
                            }
                        ) {
                            Icon(Icons.Filled.Edit, contentDescription = "Edit product")
                        }
                        IconButton(onClick = { onDeleteProduct(prod.id) }) {
                            Icon(Icons.Filled.DeleteOutline, contentDescription = "Delete product", tint = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ProductEditorDialog(
    initial: ProductFormInput,
    categories: List<Category>,
    onDismiss: () -> Unit,
    onPickImage: (Context, Uri, (String) -> Unit) -> Unit,
    onSave: (ProductFormInput) -> Unit
) {
    val context = LocalContext.current
    var name by remember { mutableStateOf(initial.name) }
    var nameHi by remember { mutableStateOf(initial.nameHi) }
    var desc by remember { mutableStateOf(initial.description) }
    var descHi by remember { mutableStateOf(initial.descriptionHi) }
    var catId by remember { mutableStateOf(initial.categoryId) }
    var catName by remember { mutableStateOf(initial.categoryName) }
    var mrpStr by remember { mutableStateOf(if (initial.mrp > 0) initial.mrp.toInt().toString() else "") }
    var priceStr by remember { mutableStateOf(if (initial.price > 0) initial.price.toInt().toString() else "") }
    var stockStr by remember { mutableStateOf(initial.stock.toString()) }
    var imageUrl by remember { mutableStateOf(initial.imageUrl) }
    var offerTag by remember { mutableStateOf(initial.offerTag) }
    var featured by remember { mutableStateOf(initial.featured) }
    var active by remember { mutableStateOf(initial.active) }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            onPickImage(context, uri) { encoded -> imageUrl = encoded }
        }
    }

    val mrp = mrpStr.toDoubleOrNull() ?: 0.0
    val price = priceStr.toDoubleOrNull() ?: 0.0
    val stock = stockStr.toLongOrNull() ?: 0L
    val valid = name.isNotBlank() && desc.isNotBlank() && catId.isNotBlank() && mrp > 0 && price > 0 && price <= mrp

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial.id.isBlank()) "Add Product" else "Edit Product") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (imageUrl.isNotBlank()) {
                    ZepkartImage(
                        imageUrl = imageUrl,
                        contentDescription = "Product Preview",
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(120.dp)
                            .clip(RoundedCornerShape(10.dp))
                    )
                }
                OutlinedButton(
                    onClick = {
                        photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Filled.Image, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Upload Photo from Gallery")
                }
                OutlinedTextField(value = imageUrl, onValueChange = { imageUrl = it }, label = { Text("Image URL (Optional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Product Name (English)*") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = nameHi, onValueChange = { nameHi = it }, label = { Text("Product Name (Hindi)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("Description (English)*") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = descHi, onValueChange = { descHi = it }, label = { Text("Description (Hindi)") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                Text("Category*", style = MaterialTheme.typography.labelLarge)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    categories.take(3).forEach { cat ->
                        FilterChip(
                            selected = catId == cat.id,
                            onClick = {
                                catId = cat.id
                                catName = cat.name
                            },
                            label = { Text(cat.name, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }
                if (categories.size > 3) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        categories.drop(3).forEach { cat ->
                            FilterChip(
                                selected = catId == cat.id,
                                onClick = {
                                    catId = cat.id
                                    catName = cat.name
                                },
                                label = { Text(cat.name, style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = mrpStr, onValueChange = { mrpStr = it }, label = { Text("MRP ₹*") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = priceStr, onValueChange = { priceStr = it }, label = { Text("Price ₹*") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = stockStr, onValueChange = { stockStr = it }, label = { Text("Stock*") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = offerTag, onValueChange = { offerTag = it }, label = { Text("Offer Tag") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = featured, onCheckedChange = { featured = it })
                    Text("Featured Deal")
                    Spacer(modifier = Modifier.width(12.dp))
                    Checkbox(checked = active, onCheckedChange = { active = it })
                    Text("Active")
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        initial.copy(
                            name = name.trim(),
                            nameHi = nameHi.trim(),
                            description = desc.trim(),
                            descriptionHi = descHi.trim(),
                            categoryId = catId,
                            categoryName = catName,
                            mrp = mrp,
                            price = price,
                            stock = stock,
                            imageUrl = imageUrl.trim(),
                            featured = featured,
                            active = active,
                            offerTag = offerTag.trim()
                        )
                    )
                },
                enabled = valid
            ) { Text("Save") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
fun AdminCategoriesCouponsTab(
    categories: List<Category>,
    coupons: List<Coupon>,
    onSaveCategory: (Category) -> Unit,
    onDeleteCategory: (String) -> Unit,
    onSaveCoupon: (Coupon) -> Unit,
    onDeleteCoupon: (String) -> Unit
) {
    var editingCategory by remember { mutableStateOf<Category?>(null) }
    var editingCoupon by remember { mutableStateOf<Coupon?>(null) }

    if (editingCategory != null) {
        var name by remember { mutableStateOf(editingCategory!!.name) }
        var nameHi by remember { mutableStateOf(editingCategory!!.nameHi) }
        var icon by remember { mutableStateOf(editingCategory!!.iconName) }
        var sort by remember { mutableStateOf(editingCategory!!.sortOrder.toString()) }
        AlertDialog(
            onDismissRequest = { editingCategory = null },
            title = { Text(if (editingCategory!!.id.isBlank()) "New Category" else "Edit Category") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Name (English)*") }, singleLine = true)
                    OutlinedTextField(value = nameHi, onValueChange = { nameHi = it }, label = { Text("Name (Hindi)") }, singleLine = true)
                    OutlinedTextField(value = sort, onValueChange = { sort = it }, label = { Text("Sort Order") }, singleLine = true)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("devices", "checkroom", "chair", "local_grocery_store", "spa").forEach { ic ->
                            FilterChip(selected = icon == ic, onClick = { icon = ic }, label = { Text(ic.take(6)) })
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onSaveCategory(
                            editingCategory!!.copy(
                                name = name.trim(),
                                nameHi = nameHi.trim(),
                                iconName = icon,
                                sortOrder = sort.toLongOrNull() ?: 0L
                            )
                        )
                        editingCategory = null
                    },
                    enabled = name.isNotBlank()
                ) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { editingCategory = null }) { Text("Cancel") } }
        )
    }

    if (editingCoupon != null) {
        var code by remember { mutableStateOf(editingCoupon!!.code) }
        var type by remember { mutableStateOf(editingCoupon!!.discountType) }
        var valueStr by remember { mutableStateOf(if (editingCoupon!!.discountValue > 0) editingCoupon!!.discountValue.toInt().toString() else "") }
        var maxDiscStr by remember { mutableStateOf(editingCoupon!!.maxDiscountInr.toInt().toString()) }
        var minOrderStr by remember { mutableStateOf(editingCoupon!!.minOrderInr.toInt().toString()) }
        var desc by remember { mutableStateOf(editingCoupon!!.description) }
        AlertDialog(
            onDismissRequest = { editingCoupon = null },
            title = { Text("Discount Coupon") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = code, onValueChange = { code = it.uppercase() }, label = { Text("Coupon Code*") }, singleLine = true)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(selected = type == "PERCENT", onClick = { type = "PERCENT" }, label = { Text("% Percent") })
                        FilterChip(selected = type == "FLAT", onClick = { type = "FLAT" }, label = { Text("₹ Flat") })
                    }
                    OutlinedTextField(value = valueStr, onValueChange = { valueStr = it }, label = { Text("Discount Value*") }, singleLine = true)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = maxDiscStr, onValueChange = { maxDiscStr = it }, label = { Text("Max ₹") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = minOrderStr, onValueChange = { minOrderStr = it }, label = { Text("Min Order ₹") }, singleLine = true, modifier = Modifier.weight(1f))
                    }
                    OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("Description") }, singleLine = true)
                }
            },
            confirmButton = {
                val dv = valueStr.toDoubleOrNull() ?: 0.0
                Button(
                    onClick = {
                        onSaveCoupon(
                            editingCoupon!!.copy(
                                code = code.trim().uppercase(),
                                discountType = type,
                                discountValue = dv,
                                maxDiscountInr = maxDiscStr.toDoubleOrNull() ?: 0.0,
                                minOrderInr = minOrderStr.toDoubleOrNull() ?: 0.0,
                                description = desc.trim()
                            )
                        )
                        editingCoupon = null
                    },
                    enabled = code.trim().length >= 2 && dv > 0.0
                ) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { editingCoupon = null }) { Text("Cancel") } }
        )
    }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Categories (${categories.size})", style = MaterialTheme.typography.titleLarge)
                OutlinedButton(onClick = { editingCategory = Category() }) {
                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Add")
                }
            }
        }
        items(categories, key = { it.id }) { cat ->
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Row(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(cat.name, style = MaterialTheme.typography.titleSmall)
                        if (cat.nameHi.isNotBlank()) Text(cat.nameHi, style = MaterialTheme.typography.bodySmall)
                    }
                    IconButton(onClick = { editingCategory = cat }) { Icon(Icons.Filled.Edit, contentDescription = "Edit category") }
                    IconButton(onClick = { onDeleteCategory(cat.id) }) { Icon(Icons.Filled.DeleteOutline, contentDescription = "Delete category", tint = MaterialTheme.colorScheme.error) }
                }
            }
        }

        item {
            Spacer(modifier = Modifier.height(6.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Discount Coupons (${coupons.size})", style = MaterialTheme.typography.titleLarge)
                OutlinedButton(onClick = { editingCoupon = Coupon() }) {
                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Add")
                }
            }
        }
        items(coupons, key = { it.id }) { c ->
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Row(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(c.code, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                        Text(
                            "${if (c.discountType == "FLAT") "₹${c.discountValue.toInt()} OFF" else "${c.discountValue.toInt()}% OFF"} • Min ₹${c.minOrderInr.toInt()}",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                    IconButton(onClick = { editingCoupon = c }) { Icon(Icons.Filled.Edit, contentDescription = "Edit coupon") }
                    IconButton(onClick = { onDeleteCoupon(c.id) }) { Icon(Icons.Filled.DeleteOutline, contentDescription = "Delete coupon", tint = MaterialTheme.colorScheme.error) }
                }
            }
        }
    }
}
