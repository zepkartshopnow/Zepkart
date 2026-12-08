package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.ShoppingCart
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.auth.attemptAutoSignIn
import com.example.auth.signOut
import com.example.data.model.Product
import com.example.data.model.UiState
import com.example.data.repository.CustomerRepository
import com.example.data.repository.StoreRepository
import com.example.i18n.AppLanguage
import com.example.i18n.EnglishStrings
import com.example.i18n.HindiStrings
import com.example.i18n.LanguagePreferences
import com.example.i18n.LocalAppLanguage
import com.example.i18n.LocalZepStrings
import com.example.payment.RazorpayManager
import com.example.ui.screens.AdminScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.CartScreen
import com.example.ui.screens.CheckoutScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.OrderTrackingScreen
import com.example.ui.screens.OrdersScreen
import com.example.ui.screens.ProductDetailScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.WishlistScreen
import com.example.ui.theme.ZepkartTheme
import com.example.ui.viewmodel.AdminViewModel
import com.example.ui.viewmodel.StoreViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import com.razorpay.PaymentData
import com.razorpay.PaymentResultWithDataListener
import kotlinx.coroutines.launch

enum class MainTab { HOME, WISHLIST, CART, ORDERS, PROFILE }

sealed interface OverlayScreen {
    data object None : OverlayScreen
    data class ProductDetail(val productId: String) : OverlayScreen
    data object Checkout : OverlayScreen
    data class OrderTracking(val orderId: String) : OverlayScreen
    data object Admin : OverlayScreen
}

class MainActivity : ComponentActivity(), PaymentResultWithDataListener {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            ZepkartTheme {
                ZepkartRoot()
            }
        }
    }

    override fun onPaymentSuccess(razorpayPaymentId: String?, paymentData: PaymentData?) {
        val id = razorpayPaymentId ?: paymentData?.paymentId ?: ""
        if (id.isNotBlank()) {
            RazorpayManager.emitSuccess(id)
        } else {
            RazorpayManager.emitFailure(0, "Missing Razorpay payment ID")
        }
    }

    override fun onPaymentError(code: Int, response: String?, paymentData: PaymentData?) {
        RazorpayManager.emitFailure(code, response ?: "Payment cancelled or failed")
    }
}

@Composable
fun ZepkartRoot() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val languagePrefs = remember(context) { LanguagePreferences(context.applicationContext) }
    val currentLanguage by languagePrefs.languageFlow.collectAsStateWithLifecycle(initialValue = AppLanguage.EN)
    val strings = if (currentLanguage == AppLanguage.HI) HindiStrings else EnglishStrings

    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    LaunchedEffect(Unit) {
        attemptAutoSignIn(
            context = context,
            credentialManager = credentialManager,
            onAuthSuccess = { currentUser = Firebase.auth.currentUser },
            onUnauthenticated = {},
            scope = scope
        )
    }

    CompositionLocalProvider(
        LocalAppLanguage provides currentLanguage,
        LocalZepStrings provides strings
    ) {
        val user = currentUser
        if (user == null) {
            AuthScreen(
                onAuthSuccess = { currentUser = Firebase.auth.currentUser },
                onLanguageChange = { lang ->
                    scope.launch { languagePrefs.setLanguage(lang) }
                }
            )
        } else {
            val uid = user.uid
            key(uid) {
                ZepkartAuthenticatedApp(
                    currentUserId = uid,
                    onLanguageChange = { lang ->
                        scope.launch { languagePrefs.setLanguage(lang) }
                    },
                    onSignOut = {
                        signOut(credentialManager, scope) {
                            currentUser = null
                        }
                    }
                )
            }
        }
    }
}

@Composable
fun ZepkartAuthenticatedApp(
    currentUserId: String,
    onLanguageChange: (AppLanguage) -> Unit,
    onSignOut: () -> Unit
) {
    val strings = LocalZepStrings.current
    val storeViewModel: StoreViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val db = FirebaseFirestore.getInstance(app.getString(R.string.firestore_database_id))
                StoreViewModel(
                    storeRepository = StoreRepository(db),
                    customerRepository = CustomerRepository(db),
                    currentUserId = currentUserId
                )
            }
        }
    )

    val isAdmin by storeViewModel.isAdmin.collectAsStateWithLifecycle()
    val categoriesState by storeViewModel.categoriesState.collectAsStateWithLifecycle()
    val productsState by storeViewModel.productsState.collectAsStateWithLifecycle()
    val couponsState by storeViewModel.couponsState.collectAsStateWithLifecycle()
    val shopSettings by storeViewModel.shopSettings.collectAsStateWithLifecycle()
    val userProfile by storeViewModel.userProfile.collectAsStateWithLifecycle()
    val addresses by storeViewModel.addresses.collectAsStateWithLifecycle()
    val cartItems by storeViewModel.cartItems.collectAsStateWithLifecycle()
    val wishlistIds by storeViewModel.wishlistIds.collectAsStateWithLifecycle()
    val myOrdersState by storeViewModel.myOrdersState.collectAsStateWithLifecycle()
    val searchQuery by storeViewModel.searchQuery.collectAsStateWithLifecycle()
    val selectedCategoryId by storeViewModel.selectedCategoryId.collectAsStateWithLifecycle()
    val cartTotals by storeViewModel.cartTotals.collectAsStateWithLifecycle()
    val activeCheckoutTotals by storeViewModel.activeCheckoutTotals.collectAsStateWithLifecycle()
    val selectedProductReviews by storeViewModel.selectedProductReviews.collectAsStateWithLifecycle()
    val actionMessage by storeViewModel.actionMessage.collectAsStateWithLifecycle()
    val isMutating by storeViewModel.isMutating.collectAsStateWithLifecycle()
    val confirmedOrderId by storeViewModel.confirmedOrderId.collectAsStateWithLifecycle()

    var activeTab by remember { mutableStateOf(MainTab.HOME) }
    var overlay by remember { mutableStateOf<OverlayScreen>(OverlayScreen.None) }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(actionMessage) {
        if (!actionMessage.isNullOrBlank()) {
            snackbarHostState.showSnackbar(actionMessage!!)
            storeViewModel.clearActionMessage()
        }
    }

    val allProducts = (productsState as? UiState.Success)?.data.orEmpty()
    val allCoupons = (couponsState as? UiState.Success)?.data.orEmpty()
    val myOrders = (myOrdersState as? UiState.Success)?.data.orEmpty()
    val cartBadgeCount = cartItems.sumOf { it.quantity }.toInt()

    // Route secondary overlays first
    when (val screen = overlay) {
        is OverlayScreen.ProductDetail -> {
            val product = allProducts.firstOrNull { it.id == screen.productId }
            if (product != null) {
                LaunchedEffect(product.id) {
                    storeViewModel.selectProductForReviews(product.id)
                }
                val related = remember(allProducts, product) {
                    allProducts.filter { it.active && it.categoryId == product.categoryId && it.id != product.id }.take(8)
                }
                ProductDetailScreen(
                    product = product,
                    relatedProducts = related,
                    reviews = selectedProductReviews,
                    isWishlisted = wishlistIds.contains(product.id),
                    wishlistIds = wishlistIds,
                    onBack = {
                        storeViewModel.selectProductForReviews(null)
                        overlay = OverlayScreen.None
                    },
                    onToggleWishlist = storeViewModel::toggleWishlist,
                    onAddToCart = storeViewModel::addToCart,
                    onBuyNow = { prod, qty ->
                        storeViewModel.startBuyNow(prod, qty)
                        overlay = OverlayScreen.Checkout
                    },
                    onSubmitReview = { rating, comment ->
                        storeViewModel.submitReview(product.id, rating, comment)
                    },
                    onOpenRelated = { rel ->
                        overlay = OverlayScreen.ProductDetail(rel.id)
                    }
                )
                return
            } else {
                overlay = OverlayScreen.None
            }
        }
        is OverlayScreen.Checkout -> {
            CheckoutScreen(
                totals = activeCheckoutTotals,
                addresses = addresses,
                profile = userProfile,
                isMutating = isMutating,
                confirmedOrderId = confirmedOrderId,
                onBack = {
                    storeViewModel.clearBuyNow()
                    overlay = OverlayScreen.None
                },
                onSaveAddress = storeViewModel::saveAddress,
                onPlaceCodOrder = storeViewModel::placeCodOrder,
                onStartRazorpay = storeViewModel::startRazorpayPayment,
                onOrderConfirmedDismiss = { orderId ->
                    storeViewModel.clearConfirmedOrder()
                    activeTab = MainTab.ORDERS
                    overlay = OverlayScreen.OrderTracking(orderId)
                }
            )
            return
        }
        is OverlayScreen.OrderTracking -> {
            val order = myOrders.firstOrNull { it.id == screen.orderId }
            if (order != null) {
                OrderTrackingScreen(
                    order = order,
                    onBack = { overlay = OverlayScreen.None },
                    onCancelOrder = storeViewModel::cancelOrder,
                    onRequestReturn = storeViewModel::requestReturn
                )
                return
            }
        }
        is OverlayScreen.Admin -> {
            if (isAdmin) {
                val adminViewModel: AdminViewModel = viewModel(
                    key = "admin_$currentUserId",
                    factory = viewModelFactory {
                        initializer {
                            val app = checkNotNull(this[APPLICATION_KEY])
                            val db = FirebaseFirestore.getInstance(app.getString(R.string.firestore_database_id))
                            AdminViewModel(StoreRepository(db), currentUserId)
                        }
                    }
                )
                val allOrdersState by adminViewModel.allOrdersState.collectAsStateWithLifecycle()
                val allCustomersState by adminViewModel.allCustomersState.collectAsStateWithLifecycle()
                val salesReport by adminViewModel.salesReport.collectAsStateWithLifecycle()
                val selectedSalesPeriod by adminViewModel.selectedSalesPeriod.collectAsStateWithLifecycle()
                val isBusy by adminViewModel.isBusy.collectAsStateWithLifecycle()
                val adminMessage by adminViewModel.adminMessage.collectAsStateWithLifecycle()

                AdminScreen(
                    adminViewModel = adminViewModel,
                    categoriesState = categoriesState,
                    productsState = productsState,
                    couponsState = couponsState,
                    shopSettings = shopSettings,
                    allOrdersState = allOrdersState,
                    allCustomersState = allCustomersState,
                    salesReport = salesReport,
                    selectedSalesPeriod = selectedSalesPeriod,
                    isBusy = isBusy,
                    adminMessage = adminMessage,
                    onBack = { overlay = OverlayScreen.None }
                )
                return
            } else {
                overlay = OverlayScreen.None
            }
        }
        OverlayScreen.None -> Unit
    }

    val navItems = listOf(
        Triple(MainTab.HOME, strings.navHome, Icons.Filled.Home to Icons.Outlined.Home),
        Triple(MainTab.WISHLIST, strings.navWishlist, Icons.Filled.Favorite to Icons.Outlined.FavoriteBorder),
        Triple(MainTab.CART, strings.navCart, Icons.Filled.ShoppingCart to Icons.Outlined.ShoppingCart),
        Triple(MainTab.ORDERS, strings.navOrders, Icons.Filled.ReceiptLong to Icons.Outlined.ReceiptLong),
        Triple(MainTab.PROFILE, strings.navProfile, Icons.Filled.Person to Icons.Outlined.Person)
    )

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 840.dp
        Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) },
            contentWindowInsets = WindowInsets.safeDrawing,
            bottomBar = {
                if (!useRail) {
                    NavigationBar {
                        navItems.forEach { (tab, label, icons) ->
                            val selected = activeTab == tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { activeTab = tab },
                                icon = {
                                    if (tab == MainTab.CART && cartBadgeCount > 0) {
                                        BadgedBox(badge = { Badge { Text(cartBadgeCount.toString()) } }) {
                                            Icon(if (selected) icons.first else icons.second, contentDescription = label)
                                        }
                                    } else {
                                        Icon(if (selected) icons.first else icons.second, contentDescription = label)
                                    }
                                },
                                label = { Text(label, maxLines = 1) },
                                modifier = Modifier.testTag("nav_${tab.name.lowercase()}")
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail) {
                    NavigationRail {
                        navItems.forEach { (tab, label, icons) ->
                            val selected = activeTab == tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { activeTab = tab },
                                icon = {
                                    if (tab == MainTab.CART && cartBadgeCount > 0) {
                                        BadgedBox(badge = { Badge { Text(cartBadgeCount.toString()) } }) {
                                            Icon(if (selected) icons.first else icons.second, contentDescription = label)
                                        }
                                    } else {
                                        Icon(if (selected) icons.first else icons.second, contentDescription = label)
                                    }
                                },
                                label = { Text(label) },
                                modifier = Modifier.testTag("rail_${tab.name.lowercase()}")
                            )
                        }
                    }
                }
                Box(modifier = Modifier.weight(1f)) {
                    when (activeTab) {
                        MainTab.HOME -> HomeScreen(
                            shopSettings = shopSettings,
                            categoriesState = categoriesState,
                            productsState = productsState,
                            wishlistIds = wishlistIds,
                            searchQuery = searchQuery,
                            selectedCategoryId = selectedCategoryId,
                            isAdmin = isAdmin,
                            onSearchChange = storeViewModel::setSearchQuery,
                            onSelectCategory = storeViewModel::selectCategory,
                            onOpenProduct = { prod: Product -> overlay = OverlayScreen.ProductDetail(prod.id) },
                            onToggleWishlist = storeViewModel::toggleWishlist,
                            onAddToCart = { prod -> storeViewModel.addToCart(prod, 1L) },
                            onOpenAdmin = { overlay = OverlayScreen.Admin },
                            onSeedStoreIfEmpty = {
                                overlay = OverlayScreen.Admin
                            },
                            onLanguageChange = onLanguageChange
                        )
                        MainTab.WISHLIST -> WishlistScreen(
                            productsState = productsState,
                            wishlistIds = wishlistIds,
                            onOpenProduct = { prod -> overlay = OverlayScreen.ProductDetail(prod.id) },
                            onToggleWishlist = storeViewModel::toggleWishlist,
                            onAddToCart = { prod -> storeViewModel.addToCart(prod, 1L) },
                            onGoHome = { activeTab = MainTab.HOME }
                        )
                        MainTab.CART -> CartScreen(
                            totals = cartTotals,
                            shopSettings = shopSettings,
                            availableCoupons = allCoupons,
                            onUpdateQuantity = storeViewModel::updateCartQuantity,
                            onApplyCoupon = storeViewModel::applyCoupon,
                            onRemoveCoupon = storeViewModel::removeCoupon,
                            onProceedToCheckout = {
                                storeViewModel.clearBuyNow()
                                overlay = OverlayScreen.Checkout
                            },
                            onGoHome = { activeTab = MainTab.HOME }
                        )
                        MainTab.ORDERS -> OrdersScreen(
                            ordersState = myOrdersState,
                            onOpenOrder = { ord -> overlay = OverlayScreen.OrderTracking(ord.id) },
                            onGoHome = { activeTab = MainTab.HOME }
                        )
                        MainTab.PROFILE -> ProfileScreen(
                            profile = userProfile,
                            addresses = addresses,
                            shopSettings = shopSettings,
                            isAdmin = isAdmin,
                            onUpdateProfile = storeViewModel::updateProfile,
                            onSaveAddress = storeViewModel::saveAddress,
                            onDeleteAddress = storeViewModel::deleteAddress,
                            onOpenAdmin = { overlay = OverlayScreen.Admin },
                            onLanguageChange = onLanguageChange,
                            onSignOut = onSignOut
                        )
                    }
                }
            }
        }
    }
}
