package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.Chair
import androidx.compose.material.icons.filled.Checkroom
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Devices
import androidx.compose.material.icons.filled.LocalGroceryStore
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Spa
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.Category
import com.example.data.model.Product
import com.example.data.model.ShopSettings
import com.example.data.model.UiState
import com.example.i18n.AppLanguage
import com.example.i18n.LocalAppLanguage
import com.example.i18n.LocalZepStrings
import com.example.ui.components.LanguageTogglePill
import com.example.ui.components.ProductCard
import com.example.ui.components.ZepkartImage
import com.example.ui.components.formatInr
import com.example.ui.theme.ZepCobalt
import com.example.ui.theme.ZepCobaltDark
import com.example.ui.theme.ZepSaffron

@Composable
fun HomeScreen(
    shopSettings: ShopSettings,
    categoriesState: UiState<List<Category>>,
    productsState: UiState<List<Product>>,
    wishlistIds: Set<String>,
    searchQuery: String,
    selectedCategoryId: String?,
    isAdmin: Boolean,
    onSearchChange: (String) -> Unit,
    onSelectCategory: (String?) -> Unit,
    onOpenProduct: (Product) -> Unit,
    onToggleWishlist: (String) -> Unit,
    onAddToCart: (Product) -> Unit,
    onOpenAdmin: () -> Unit,
    onSeedStoreIfEmpty: () -> Unit,
    onLanguageChange: (AppLanguage) -> Unit
) {
    val strings = LocalZepStrings.current
    val lang = LocalAppLanguage.current
    var activeBanner by remember { mutableIntStateOf(0) }

    val categories = (categoriesState as? UiState.Success)?.data?.filter { it.active }.orEmpty()
    val allProducts = (productsState as? UiState.Success)?.data?.filter { it.active }.orEmpty()

    val filteredProducts = remember(allProducts, searchQuery, selectedCategoryId, lang) {
        allProducts.filter { prod ->
            val matchesCat = selectedCategoryId == null || prod.categoryId == selectedCategoryId
            val q = searchQuery.trim().lowercase()
            val matchesQuery = q.isEmpty() ||
                prod.name.lowercase().contains(q) ||
                prod.nameHi.lowercase().contains(q) ||
                prod.categoryName.lowercase().contains(q) ||
                prod.description.lowercase().contains(q)
            matchesCat && matchesQuery
        }
    }
    val featuredProducts = remember(allProducts) { allProducts.filter { it.featured } }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Branded ZEPKART Header + Search Bar
        Surface(
            color = ZepCobalt,
            shadowElevation = 4.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (shopSettings.logoUrl.isNotBlank()) {
                            ZepkartImage(
                                imageUrl = shopSettings.logoUrl,
                                contentDescription = shopSettings.shopName,
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(RoundedCornerShape(10.dp))
                            )
                        } else {
                            Image(
                                painter = painterResource(id = R.drawable.ic_zepkart_logo),
                                contentDescription = shopSettings.shopName,
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(RoundedCornerShape(10.dp)),
                                contentScale = ContentScale.Crop
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = shopSettings.shopName.ifBlank { "ZEPKART" },
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                color = Color.White
                            )
                            Text(
                                text = if (shopSettings.freeDeliveryThresholdInr > 0) {
                                    "Free delivery above ${formatInr(shopSettings.freeDeliveryThresholdInr)}"
                                } else strings.tagline,
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.85f)
                            )
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (isAdmin) {
                            Surface(
                                onClick = onOpenAdmin,
                                modifier = Modifier.testTag("header_admin_button"),
                                shape = RoundedCornerShape(50),
                                color = ZepSaffron
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.AdminPanelSettings,
                                        contentDescription = "Admin",
                                        tint = Color(0xFF1F1300),
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = "Admin",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = Color(0xFF1F1300)
                                    )
                                }
                            }
                        }
                        LanguageTogglePill(language = lang, onToggle = onLanguageChange)
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = onSearchChange,
                    placeholder = {
                        Text(
                            text = strings.searchHint,
                            style = MaterialTheme.typography.bodyMedium
                        )
                    },
                    leadingIcon = {
                        Icon(imageVector = Icons.Filled.Search, contentDescription = "Search")
                    },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { onSearchChange("") }) {
                                Icon(imageVector = Icons.Filled.Close, contentDescription = "Clear search")
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.surface,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                        focusedBorderColor = ZepSaffron,
                        unfocusedBorderColor = Color.Transparent
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("home_search_input")
                )
            }
        }

        when (productsState) {
            is UiState.Loading -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            }
            is UiState.Error -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = productsState.message,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodyLarge
                    )
                }
            }
            is UiState.Success -> {
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 164.dp),
                    contentPadding = PaddingValues(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    // Promo Hero Carousel
                    if (searchQuery.isBlank() && selectedCategoryId == null) {
                        item(span = { GridItemSpan(maxLineSpan) }) {
                            HeroBannerCarousel(
                                activeBanner = activeBanner,
                                onSelectBanner = { activeBanner = it },
                                onExploreDeals = {
                                    featuredProducts.firstOrNull()?.let(onOpenProduct)
                                }
                            )
                        }
                    }

                    // Categories Filter Strip
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            item {
                                FilterChip(
                                    selected = selectedCategoryId == null,
                                    onClick = { onSelectCategory(null) },
                                    label = { Text(strings.allCategories) },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Filled.Storefront,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = MaterialTheme.colorScheme.primary,
                                        selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                                        selectedLeadingIconColor = MaterialTheme.colorScheme.onPrimary
                                    ),
                                    modifier = Modifier.testTag("cat_chip_all")
                                )
                            }
                            items(categories, key = { it.id }) { cat ->
                                val label = if (lang == AppLanguage.HI && cat.nameHi.isNotBlank()) cat.nameHi else cat.name
                                FilterChip(
                                    selected = selectedCategoryId == cat.id,
                                    onClick = {
                                        onSelectCategory(if (selectedCategoryId == cat.id) null else cat.id)
                                    },
                                    label = { Text(label) },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = categoryIconFor(cat.iconName),
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = MaterialTheme.colorScheme.primary,
                                        selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                                        selectedLeadingIconColor = MaterialTheme.colorScheme.onPrimary
                                    ),
                                    modifier = Modifier.testTag("cat_chip_${cat.id}")
                                )
                            }
                        }
                    }

                    // Featured Horizontal Strip
                    if (featuredProducts.isNotEmpty() && searchQuery.isBlank() && selectedCategoryId == null) {
                        item(span = { GridItemSpan(maxLineSpan) }) {
                            Column {
                                Text(
                                    text = strings.featuredDeals,
                                    style = MaterialTheme.typography.titleLarge,
                                    color = MaterialTheme.colorScheme.onBackground
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                    items(featuredProducts, key = { "feat_${it.id}" }) { prod ->
                                        Box(modifier = Modifier.width(176.dp)) {
                                            ProductCard(
                                                product = prod,
                                                isWishlisted = wishlistIds.contains(prod.id),
                                                onOpenDetail = { onOpenProduct(prod) },
                                                onToggleWishlist = { onToggleWishlist(prod.id) },
                                                onAddToCart = { onAddToCart(prod) }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Store Catalog Section Header
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        Text(
                            text = if (searchQuery.isNotBlank()) {
                                "${strings.allProducts} (${filteredProducts.size})"
                            } else strings.allProducts,
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }

                    if (filteredProducts.isEmpty()) {
                        item(span = { GridItemSpan(maxLineSpan) }) {
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(24.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Image(
                                        painter = painterResource(id = R.drawable.img_empty_bag),
                                        contentDescription = "No products found",
                                        modifier = Modifier.size(120.dp)
                                    )
                                    Spacer(modifier = Modifier.height(10.dp))
                                    Text(
                                        text = if (allProducts.isEmpty()) {
                                            "Store catalog is currently empty"
                                        } else {
                                            "No products matched \"$searchQuery\""
                                        },
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                    if (allProducts.isEmpty() && isAdmin) {
                                        Spacer(modifier = Modifier.height(12.dp))
                                        Button(
                                            onClick = onSeedStoreIfEmpty,
                                            modifier = Modifier.testTag("seed_store_button")
                                        ) {
                                            Text("Load Starter ZEPKART Catalog")
                                        }
                                    }
                                }
                            }
                        }
                    } else {
                        items(filteredProducts, key = { it.id }) { prod ->
                            ProductCard(
                                product = prod,
                                isWishlisted = wishlistIds.contains(prod.id),
                                onOpenDetail = { onOpenProduct(prod) },
                                onToggleWishlist = { onToggleWishlist(prod.id) },
                                onAddToCart = { onAddToCart(prod) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HeroBannerCarousel(
    activeBanner: Int,
    onSelectBanner: (Int) -> Unit,
    onExploreDeals: () -> Unit
) {
    val lang = LocalAppLanguage.current
    val bannerTitle = when (activeBanner) {
        0 -> if (lang == AppLanguage.HI) "ज़ेपकार्ट मेगा बचत उत्सव" else "ZEPKART Mega Savings Fest"
        else -> if (lang == AppLanguage.HI) "प्रीमियम होम और लाइफस्टाइल" else "Curated Home & Lifestyle"
    }
    val bannerSub = when (activeBanner) {
        0 -> if (lang == AppLanguage.HI) "40% तक की छूट • कोड: ZEP10" else "Up to 40% OFF • Use Code ZEP10"
        else -> if (lang == AppLanguage.HI) "₹499+ पर मुफ़्त डिलीवरी" else "Free Doorstep Delivery on ₹499+"
    }
    val drawableId = if (activeBanner == 0) R.drawable.img_hero_mega_sale else R.drawable.img_hero_home_living

    Column {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .height(168.dp)
                .clickable(onClick = onExploreDeals)
                .testTag("hero_banner_card"),
            shape = MaterialTheme.shapes.large,
            elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                Image(
                    painter = painterResource(id = drawableId),
                    contentDescription = bannerTitle,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(
                                    ZepCobaltDark.copy(alpha = 0.86f),
                                    ZepCobaltDark.copy(alpha = 0.35f),
                                    Color.Transparent
                                )
                            )
                        )
                )
                Column(
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .padding(18.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = ZepSaffron
                    ) {
                        Text(
                            text = "DIRECT STORE OFFER",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = Color(0xFF1F1300),
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = bannerTitle,
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                        color = Color.White
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = bannerSub,
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White.copy(alpha = 0.92f)
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            listOf(0, 1).forEach { idx ->
                val selected = activeBanner == idx
                Box(
                    modifier = Modifier
                        .padding(horizontal = 4.dp)
                        .height(7.dp)
                        .width(if (selected) 22.dp else 7.dp)
                        .clip(RoundedCornerShape(50))
                        .background(
                            if (selected) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.outline
                        )
                        .clickable { onSelectBanner(idx) }
                )
            }
        }
    }
}

fun categoryIconFor(iconName: String): ImageVector = when (iconName.lowercase()) {
    "devices", "electronics" -> Icons.Filled.Devices
    "checkroom", "fashion" -> Icons.Filled.Checkroom
    "chair", "home" -> Icons.Filled.Chair
    "local_grocery_store", "grocery" -> Icons.Filled.LocalGroceryStore
    "spa", "beauty" -> Icons.Filled.Spa
    else -> Icons.Filled.Category
}
