package com.jbrglobal.app.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import androidx.navigation.navDeepLink
import com.jbrglobal.app.BuildConfig
import com.jbrglobal.app.core.ServiceLocator
import com.jbrglobal.app.ui.admin.AdminCategoriesScreen
import com.jbrglobal.app.ui.admin.AdminCustomersScreen
import com.jbrglobal.app.ui.admin.AdminDashboardScreen
import com.jbrglobal.app.ui.admin.AdminFooterScreen
import com.jbrglobal.app.ui.admin.AdminOrderDetailScreen
import com.jbrglobal.app.ui.admin.AdminOrdersScreen
import com.jbrglobal.app.ui.admin.AdminPageEditorScreen
import com.jbrglobal.app.ui.admin.AdminPagesScreen
import com.jbrglobal.app.ui.admin.AdminProductEditorScreen
import com.jbrglobal.app.ui.admin.AdminProductsScreen
import com.jbrglobal.app.ui.auth.AuthScreen
import com.jbrglobal.app.ui.cart.CartScreen
import com.jbrglobal.app.ui.catalog.CatalogScreen
import com.jbrglobal.app.ui.checkout.CheckoutScreen
import com.jbrglobal.app.ui.home.HomeScreen
import com.jbrglobal.app.ui.orders.OrderDetailScreen
import com.jbrglobal.app.ui.orders.OrdersScreen
import com.jbrglobal.app.ui.pages.PageListScreen
import com.jbrglobal.app.ui.pages.PageScreen
import com.jbrglobal.app.ui.product.ProductDetailScreen
import com.jbrglobal.app.ui.profile.AccountScreen
import com.jbrglobal.app.ui.profile.AddressScreen
import com.jbrglobal.app.ui.wishlist.WishlistScreen
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

object Routes {
    const val AUTH = "auth"
    const val HOME = "home"
    const val SEARCH = "search"
    const val PRODUCT = "product/{productId}"
    const val CART = "cart"
    const val CHECKOUT = "checkout"
    const val ORDERS = "orders"
    const val ORDER = "order/{orderId}"
    const val WISHLIST = "wishlist"
    const val ACCOUNT = "account"
    const val ADDRESSES = "addresses"
    const val PAGES = "pages"
    const val PAGE = "page/{slug}"
    const val ADMIN = "admin"
    const val ADMIN_PRODUCTS = "admin/products"
    const val ADMIN_PRODUCT_EDIT = "admin/product?productId={productId}"
    const val ADMIN_CATEGORIES = "admin/categories"
    const val ADMIN_ORDERS = "admin/orders"
    const val ADMIN_ORDER = "admin/order/{orderId}"
    const val ADMIN_CUSTOMERS = "admin/customers"
    const val ADMIN_PAGES = "admin/pages"
    const val ADMIN_PAGE_EDIT = "admin/page?slug={slug}"
    const val ADMIN_FOOTER = "admin/footer"

    fun product(id: String) = "product/$id"
    fun order(id: String) = "order/$id"
    fun page(slug: String) = "page/$slug"
    fun adminProduct(id: String?) = if (id.isNullOrBlank()) "admin/product" else "admin/product?productId=$id"
    fun adminPage(slug: String?) = if (slug.isNullOrBlank()) "admin/page" else "admin/page?slug=$slug"
    fun adminOrder(id: String) = "admin/order/$id"
}

@Composable
fun JbrNavHost(
    navController: NavHostController,
    appViewModel: AppViewModel,
    startDestination: String,
    onSignedOut: () -> Unit,
) {
    val host = BuildConfig.DEEP_LINK_HOST
    val cartCount by appViewModel.cartCount.collectAsStateWithLifecycle()
    val isAdmin by appViewModel.isAdmin.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()

    fun requireLogin() { navController.navigate(Routes.AUTH) }

    fun addToCart(productId: String) {
        val uid = appViewModel.user.value?.uid
        if (uid == null) { requireLogin(); return }
        scope.launch {
            runCatching {
                ServiceLocator.catalog.product(productId).first()?.let {
                    ServiceLocator.cart.addToCart(uid, it)
                }
            }
        }
    }

    NavHost(navController = navController, startDestination = startDestination) {

        composable(Routes.AUTH) {
            AuthScreen(
                onSignedIn = {
                    if (!navController.popBackStack()) {
                        navController.navigate(Routes.HOME) {
                            popUpTo(Routes.HOME) { inclusive = true }
                        }
                    }
                },
                onBrowseAsGuest = { navController.popBackStack() },
            )
        }

        composable(Routes.HOME) {
            HomeScreen(
                appViewModel = appViewModel,
                cartCount = cartCount,
                isAdmin = isAdmin,
                onOpenProduct = { navController.navigate(Routes.product(it)) },
                onOpenCart = { navController.navigate(Routes.CART) },
                onOpenAccount = { navController.navigate(Routes.ACCOUNT) },
                onOpenSearch = { navController.navigate(Routes.SEARCH) },
                onOpenWishlist = { navController.navigate(Routes.WISHLIST) },
                onOpenPage = { navController.navigate(Routes.page(it)) },
                onOpenAdmin = { navController.navigate(Routes.ADMIN) },
                onRequireLogin = { requireLogin() },
                onCheckout = { navController.navigate(Routes.CHECKOUT) },
            )
        }

        composable(Routes.SEARCH) {
            CatalogScreen(
                cartCount = cartCount,
                onBack = { navController.popBackStack() },
                onOpenProduct = { navController.navigate(Routes.product(it)) },
                onOpenCart = { navController.navigate(Routes.CART) },
                onRequireLogin = { requireLogin() },
                onAddToCart = { product ->
                    val uid = appViewModel.user.value?.uid
                    if (uid == null) requireLogin()
                    else scope.launch { runCatching { ServiceLocator.cart.addToCart(uid, product) } }
                },
                onBuyNow = { product ->
                    val uid = appViewModel.user.value?.uid
                    if (uid == null) requireLogin()
                    else scope.launch {
                        runCatching { ServiceLocator.cart.addToCart(uid, product) }
                            .onSuccess { navController.navigate(Routes.CART) }
                    }
                },
            )
        }

        composable(
            route = Routes.PRODUCT,
            arguments = listOf(navArgument("productId") { type = NavType.StringType }),
            deepLinks = listOf(
                navDeepLink { uriPattern = "https://$host/product/{productId}" },
                navDeepLink { uriPattern = "jbrglobal://product/{productId}" },
            ),
        ) { entry ->
            ProductDetailScreen(
                productId = entry.arguments?.getString("productId").orEmpty(),
                cartCount = cartCount,
                onBack = { navController.popBackStack() },
                onOpenCart = { navController.navigate(Routes.CART) },
                onCheckout = { navController.navigate(Routes.CHECKOUT) },
                onRequireLogin = { requireLogin() },
            )
        }

        composable(Routes.CART) {
            CartScreen(
                appViewModel = appViewModel,
                onBack = { navController.popBackStack() },
                onContinueShopping = {
                    navController.navigate(Routes.HOME) { popUpTo(Routes.HOME) { inclusive = true } }
                },
                onCheckout = { navController.navigate(Routes.CHECKOUT) },
                onOpenProduct = { navController.navigate(Routes.product(it)) },
                onRequireLogin = { requireLogin() },
            )
        }

        composable(Routes.CHECKOUT) {
            CheckoutScreen(
                appViewModel = appViewModel,
                onBack = { navController.popBackStack() },
                onOrderPlaced = { orderId ->
                    navController.navigate(Routes.order(orderId)) {
                        popUpTo(Routes.CART) { inclusive = true }
                    }
                },
                onManageAddresses = { navController.navigate(Routes.ADDRESSES) },
                onRequireLogin = { requireLogin() },
            )
        }

        composable(Routes.ORDERS) {
            OrdersScreen(
                appViewModel = appViewModel,
                onBack = { navController.popBackStack() },
                onOpenOrder = { navController.navigate(Routes.order(it)) },
                onShop = { navController.navigate(Routes.HOME) { popUpTo(Routes.HOME) { inclusive = true } } },
                onRequireLogin = { requireLogin() },
            )
        }

        composable(
            route = Routes.ORDER,
            arguments = listOf(navArgument("orderId") { type = NavType.StringType }),
        ) { entry ->
            OrderDetailScreen(
                orderId = entry.arguments?.getString("orderId").orEmpty(),
                onBack = { navController.popBackStack() },
                onOpenProduct = { navController.navigate(Routes.product(it)) },
                onShop = { navController.navigate(Routes.HOME) { popUpTo(Routes.HOME) { inclusive = true } } },
            )
        }

        composable(Routes.WISHLIST) {
            WishlistScreen(
                appViewModel = appViewModel,
                cartCount = cartCount,
                onBack = { navController.popBackStack() },
                onOpenProduct = { navController.navigate(Routes.product(it)) },
                onOpenCart = { navController.navigate(Routes.CART) },
                onRequireLogin = { requireLogin() },
                onShop = { navController.navigate(Routes.HOME) { popUpTo(Routes.HOME) { inclusive = true } } },
            )
        }

        composable(Routes.ACCOUNT) {
            AccountScreen(
                appViewModel = appViewModel,
                onOpenOrders = { navController.navigate(Routes.ORDERS) },
                onOpenAddresses = { navController.navigate(Routes.ADDRESSES) },
                onOpenWishlist = { navController.navigate(Routes.WISHLIST) },
                onOpenPage = { navController.navigate(Routes.page(it)) },
                onOpenPages = { navController.navigate(Routes.PAGES) },
                onOpenAdmin = { navController.navigate(Routes.ADMIN) },
                onSignedOut = onSignedOut,
                onRequireLogin = { requireLogin() },
                onOpenCart = { navController.navigate(Routes.CART) },
            )
        }

        composable(Routes.ADDRESSES) {
            AddressScreen(appViewModel = appViewModel, onBack = { navController.popBackStack() })
        }

        composable(Routes.PAGES) {
            PageListScreen(
                onBack = { navController.popBackStack() },
                onOpenPage = { navController.navigate(Routes.page(it)) },
            )
        }

        composable(
            route = Routes.PAGE,
            arguments = listOf(navArgument("slug") { type = NavType.StringType }),
            deepLinks = listOf(
                navDeepLink { uriPattern = "https://$host/{slug}" },
                navDeepLink { uriPattern = "jbrglobal://page/{slug}" },
            ),
        ) { entry ->
            PageScreen(
                slug = entry.arguments?.getString("slug").orEmpty(),
                onBack = { navController.popBackStack() },
                onOpenPage = { navController.navigate(Routes.page(it)) },
            )
        }

        composable(Routes.ADMIN) {
            AdminDashboardScreen(
                appViewModel = appViewModel,
                onBack = { navController.popBackStack() },
                onOpenProducts = { navController.navigate(Routes.ADMIN_PRODUCTS) },
                onOpenCategories = { navController.navigate(Routes.ADMIN_CATEGORIES) },
                onOpenOrders = { navController.navigate(Routes.ADMIN_ORDERS) },
                onOpenCustomers = { navController.navigate(Routes.ADMIN_CUSTOMERS) },
                onOpenPages = { navController.navigate(Routes.ADMIN_PAGES) },
                onOpenFooter = { navController.navigate(Routes.ADMIN_FOOTER) },
            )
        }

        composable(Routes.ADMIN_PRODUCTS) {
            AdminProductsScreen(
                onBack = { navController.popBackStack() },
                onEditProduct = { navController.navigate(Routes.adminProduct(it)) },
            )
        }

        composable(
            route = Routes.ADMIN_PRODUCT_EDIT,
            arguments = listOf(navArgument("productId") {
                type = NavType.StringType
                nullable = true
                defaultValue = null
            }),
        ) { entry ->
            AdminProductEditorScreen(
                productId = entry.arguments?.getString("productId"),
                onBack = { navController.popBackStack() },
            )
        }

        composable(Routes.ADMIN_CATEGORIES) {
            AdminCategoriesScreen(onBack = { navController.popBackStack() })
        }

        composable(Routes.ADMIN_ORDERS) {
            AdminOrdersScreen(
                onBack = { navController.popBackStack() },
                onOpenOrder = { navController.navigate(Routes.adminOrder(it)) },
            )
        }

        composable(
            route = Routes.ADMIN_ORDER,
            arguments = listOf(navArgument("orderId") { type = NavType.StringType }),
        ) { entry ->
            AdminOrderDetailScreen(
                orderId = entry.arguments?.getString("orderId").orEmpty(),
                onBack = { navController.popBackStack() },
            )
        }

        composable(Routes.ADMIN_CUSTOMERS) {
            AdminCustomersScreen(onBack = { navController.popBackStack() })
        }

        composable(Routes.ADMIN_PAGES) {
            AdminPagesScreen(
                onBack = { navController.popBackStack() },
                onEditPage = { navController.navigate(Routes.adminPage(it)) },
            )
        }

        composable(
            route = Routes.ADMIN_PAGE_EDIT,
            arguments = listOf(navArgument("slug") {
                type = NavType.StringType
                nullable = true
                defaultValue = null
            }),
        ) { entry ->
            AdminPageEditorScreen(
                slug = entry.arguments?.getString("slug"),
                onBack = { navController.popBackStack() },
            )
        }

        composable(Routes.ADMIN_FOOTER) {
            AdminFooterScreen(onBack = { navController.popBackStack() })
        }
    }
}
