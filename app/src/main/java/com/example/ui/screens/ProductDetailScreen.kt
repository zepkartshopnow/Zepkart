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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.example.data.model.Product
import com.example.data.model.ProductReview
import com.example.i18n.LocalAppLanguage
import com.example.i18n.LocalZepStrings
import com.example.ui.components.ProductCard
import com.example.ui.components.ZepkartImage
import com.example.ui.components.formatInr
import com.example.ui.components.localizedDescription
import com.example.ui.components.localizedName
import com.example.ui.theme.ZepCobalt
import com.example.ui.theme.ZepEmerald
import com.example.ui.theme.ZepSaffron
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProductDetailScreen(
    product: Product,
    relatedProducts: List<Product>,
    reviews: List<ProductReview>,
    isWishlisted: Boolean,
    wishlistIds: Set<String>,
    onBack: () -> Unit,
    onToggleWishlist: (String) -> Unit,
    onAddToCart: (Product, Long) -> Unit,
    onBuyNow: (Product, Long) -> Unit,
    onSubmitReview: (Long, String) -> Unit,
    onOpenRelated: (Product) -> Unit
) {
    BackHandler { onBack() }

    val strings = LocalZepStrings.current
    val lang = LocalAppLanguage.current
    val title = product.localizedName(lang)
    val desc = product.localizedDescription(lang)

    var qty by remember(product.id) { mutableLongStateOf(1L) }
    var reviewRating by remember(product.id) { mutableLongStateOf(5L) }
    var reviewComment by remember(product.id) { mutableStateOf("") }

    val computedAvg = remember(reviews, product) {
        if (reviews.isNotEmpty()) reviews.map { it.rating.toDouble() }.average() else product.ratingAvg
    }
    val computedCount = remember(reviews, product) {
        if (reviews.isNotEmpty()) reviews.size.toLong() else product.ratingCount
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(product.categoryName, maxLines = 1) },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("detail_back_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(
                        onClick = { onToggleWishlist(product.id) },
                        modifier = Modifier.testTag("detail_wishlist_button")
                    ) {
                        Icon(
                            imageVector = if (isWishlisted) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                            contentDescription = "Wishlist",
                            tint = if (isWishlisted) Color(0xFFE11D48) else Color.White
                        )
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
            Surface(
                shadowElevation = 8.dp,
                color = MaterialTheme.colorScheme.surface
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedButton(
                        onClick = { onAddToCart(product, qty) },
                        enabled = product.stock > 0L,
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .testTag("detail_add_to_cart_button"),
                        shape = MaterialTheme.shapes.medium
                    ) {
                        Icon(Icons.Filled.ShoppingCart, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(strings.addToCart)
                    }
                    Button(
                        onClick = { onBuyNow(product, qty) },
                        enabled = product.stock > 0L,
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .testTag("detail_buy_now_button"),
                        shape = MaterialTheme.shapes.medium,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ZepSaffron,
                            contentColor = Color(0xFF1F1300)
                        )
                    ) {
                        Icon(Icons.Filled.Bolt, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(strings.buyNow, fontWeight = FontWeight.Bold)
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
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(270.dp)
                    .background(MaterialTheme.colorScheme.surfaceVariant)
            ) {
                ZepkartImage(
                    imageUrl = product.imageUrl,
                    contentDescription = title,
                    modifier = Modifier.fillMaxSize()
                )
                if (product.discountPercent > 0) {
                    Surface(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(14.dp),
                        shape = RoundedCornerShape(8.dp),
                        color = ZepEmerald
                    ) {
                        Text(
                            text = "${product.discountPercent}${strings.offPercent}",
                            style = MaterialTheme.typography.labelLarge,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )

                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(shape = RoundedCornerShape(6.dp), color = ZepEmerald) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = String.format(Locale.US, "%.1f", computedAvg),
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White
                            )
                            Spacer(modifier = Modifier.width(3.dp))
                            Icon(Icons.Filled.Star, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
                        }
                    }
                    Text(
                        text = "$computedCount reviews",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = if (product.stock > 0) MaterialTheme.colorScheme.tertiaryContainer else MaterialTheme.colorScheme.errorContainer
                    ) {
                        Text(
                            text = if (product.stock > 0) "${strings.inStock} (${product.stock})" else strings.outOfStock,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (product.stock > 0) MaterialTheme.colorScheme.onTertiaryContainer else MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        text = formatInr(product.price),
                        style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    if (product.mrp > product.price) {
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = formatInr(product.mrp),
                            style = MaterialTheme.typography.titleMedium.copy(textDecoration = TextDecoration.LineThrough),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Quantity Selector
                Card(
                    shape = MaterialTheme.shapes.medium,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(text = strings.quantity, style = MaterialTheme.typography.titleMedium)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = { if (qty > 1L) qty -= 1L },
                                modifier = Modifier.testTag("qty_minus_button")
                            ) {
                                Icon(Icons.Filled.Remove, contentDescription = "Decrease quantity")
                            }
                            Text(
                                text = qty.toString(),
                                style = MaterialTheme.typography.titleMedium,
                                modifier = Modifier.padding(horizontal = 12.dp)
                            )
                            IconButton(
                                onClick = { if (qty < product.stock.coerceAtMost(50L)) qty += 1L },
                                modifier = Modifier.testTag("qty_plus_button")
                            ) {
                                Icon(Icons.Filled.Add, contentDescription = "Increase quantity")
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))
                Text(text = strings.description, style = MaterialTheme.typography.titleLarge)
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = desc,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(modifier = Modifier.height(22.dp))
                HorizontalDivider()
                Spacer(modifier = Modifier.height(18.dp))

                // Customer Reviews Section
                Text(text = strings.reviewsAndRatings, style = MaterialTheme.typography.titleLarge)
                Spacer(modifier = Modifier.height(10.dp))

                Card(
                    shape = MaterialTheme.shapes.medium,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(text = strings.writeReview, style = MaterialTheme.typography.titleSmall)
                        Spacer(modifier = Modifier.height(6.dp))
                        Row {
                            (1L..5L).forEach { star ->
                                IconButton(
                                    onClick = { reviewRating = star },
                                    modifier = Modifier.testTag("review_star_$star")
                                ) {
                                    Icon(
                                        imageVector = if (star <= reviewRating) Icons.Filled.Star else Icons.Filled.StarBorder,
                                        contentDescription = "Rate $star stars",
                                        tint = ZepSaffron
                                    )
                                }
                            }
                        }
                        OutlinedTextField(
                            value = reviewComment,
                            onValueChange = { reviewComment = it },
                            placeholder = { Text("Share your feedback about this product...") },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("review_comment_input"),
                            minLines = 2,
                            maxLines = 4
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Button(
                            onClick = {
                                if (reviewComment.isNotBlank()) {
                                    onSubmitReview(reviewRating, reviewComment)
                                    reviewComment = ""
                                }
                            },
                            enabled = reviewComment.isNotBlank(),
                            modifier = Modifier.testTag("submit_review_button")
                        ) {
                            Text(strings.submitReview)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
                if (reviews.isEmpty()) {
                    Text(
                        text = strings.noReviewsYet,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    reviews.forEach { rev ->
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(text = rev.userName, style = MaterialTheme.typography.titleSmall)
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(text = "${rev.rating}", style = MaterialTheme.typography.labelMedium)
                                        Icon(Icons.Filled.Star, contentDescription = null, tint = ZepSaffron, modifier = Modifier.size(15.dp))
                                    }
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(text = rev.comment, style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    }
                }

                // Related Products
                if (relatedProducts.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(22.dp))
                    Text(text = strings.relatedProducts, style = MaterialTheme.typography.titleLarge)
                    Spacer(modifier = Modifier.height(10.dp))
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        contentPadding = PaddingValues(end = 8.dp)
                    ) {
                        items(relatedProducts, key = { "rel_${it.id}" }) { rel ->
                            Box(modifier = Modifier.width(172.dp)) {
                                ProductCard(
                                    product = rel,
                                    isWishlisted = wishlistIds.contains(rel.id),
                                    onOpenDetail = { onOpenRelated(rel) },
                                    onToggleWishlist = { onToggleWishlist(rel.id) },
                                    onAddToCart = { onAddToCart(rel, 1L) }
                                )
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }
}
