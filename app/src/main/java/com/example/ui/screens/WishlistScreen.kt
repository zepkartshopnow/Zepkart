package com.example.ui.screens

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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.data.model.Product
import com.example.data.model.UiState
import com.example.i18n.LocalZepStrings
import com.example.ui.components.ProductCard
import com.example.ui.theme.ZepCobalt

@Composable
fun WishlistScreen(
    productsState: UiState<List<Product>>,
    wishlistIds: Set<String>,
    onOpenProduct: (Product) -> Unit,
    onToggleWishlist: (String) -> Unit,
    onAddToCart: (Product) -> Unit,
    onGoHome: () -> Unit
) {
    val strings = LocalZepStrings.current
    val products = (productsState as? UiState.Success)?.data
        ?.filter { it.active && wishlistIds.contains(it.id) }
        .orEmpty()

    Column(modifier = Modifier.fillMaxSize()) {
        Surface(color = ZepCobalt) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Filled.Favorite, contentDescription = null, tint = Color(0xFFFFB4AB))
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = "${strings.navWishlist} (${products.size})",
                    style = MaterialTheme.typography.headlineSmall,
                    color = Color.White
                )
            }
        }

        if (products.isEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.Favorite,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.4f),
                    modifier = Modifier.size(64.dp)
                )
                Spacer(modifier = Modifier.height(14.dp))
                Text(text = strings.emptyWishlistTitle, style = MaterialTheme.typography.headlineSmall)
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = strings.emptyWishlistSubtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(18.dp))
                Button(onClick = onGoHome) { Text(strings.shopNow) }
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 164.dp),
                contentPadding = PaddingValues(16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(products, key = { it.id }) { prod ->
                    ProductCard(
                        product = prod,
                        isWishlisted = true,
                        onOpenDetail = { onOpenProduct(prod) },
                        onToggleWishlist = { onToggleWishlist(prod.id) },
                        onAddToCart = { onAddToCart(prod) }
                    )
                }
            }
        }
    }
}
