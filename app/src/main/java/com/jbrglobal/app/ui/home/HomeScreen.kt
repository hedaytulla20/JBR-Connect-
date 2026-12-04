package com.jbrglobal.app.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.animateScrollBy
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.jbrglobal.app.core.JbrColors
import com.jbrglobal.app.core.ServiceLocator
import com.jbrglobal.app.data.Category
import com.jbrglobal.app.data.CustomPage
import com.jbrglobal.app.data.FooterSettings
import com.jbrglobal.app.data.Product
import com.jbrglobal.app.ui.AppViewModel
import com.jbrglobal.app.ui.components.CategoryChips
import com.jbrglobal.app.ui.components.EmptyState
import com.jbrglobal.app.ui.components.FooterBlock
import com.jbrglobal.app.ui.components.JbrButton
import com.jbrglobal.app.ui.components.JbrButtonStyle
import com.jbrglobal.app.ui.components.JbrScaffold
import com.jbrglobal.app.ui.components.LoadingBox
import com.jbrglobal.app.ui.components.ProductCard
import com.jbrglobal.app.ui.components.SectionHeader
import com.jbrglobal.app.ui.components.Tabs
import com.jbrglobal.app.ui.components.vmFactory
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class HomeViewModel : ViewModel() {
    private val catalog = ServiceLocator.catalog
    private val pageRepo = ServiceLocator.pages
    private val cart = ServiceLocator.cart

    private val _products = MutableStateFlow<List<Product>?>(null)
    val products = _products.asStateFlow()
    private val _categories = MutableStateFlow<List<Category>>(emptyList())
    val categories = _categories.asStateFlow()
    private val _footer = MutableStateFlow<FooterSettings?>(null)
    val footer = _footer.asStateFlow()
    private val _policyPages = MutableStateFlow<List<CustomPage>>(emptyList())
    val policyPages = _policyPages.asStateFlow()
    private val _message = MutableStateFlow<String?>(null)
    val message = _message.asStateFlow()
    private val _error = MutableStateFlow<String?>(null)
    val error = _error.asStateFlow()

    init {
        viewModelScope.launch {
            catalog.activeProducts().collect { _products.value = it }
        }
        viewModelScope.launch {
            catalog.activeCategories().collect { _categories.value = it }
        }
        viewModelScope.launch {
            pageRepo.footer().collect { _footer.value = it }
        }
        viewModelScope.launch {
            pageRepo.publishedPages().collect { list -> _policyPages.value = list.filter { it.isPolicy } }
        }
    }

    fun addToCart(uid: String, product: Product) {
        viewModelScope.launch {
            runCatching { cart.addToCart(uid, product) }
                .onSuccess { _message.value = "${product.title} added to cart" }
                .onFailure { _message.value = it.message ?: "Could not add to cart" }
        }
    }

    fun buyNow(uid: String, product: Product, onReady: () -> Unit) {
        viewModelScope.launch {
            runCatching { cart.addToCart(uid, product) }
                .onSuccess { onReady() }
                .onFailure { _message.value = it.message ?: "Could not start checkout" }
        }
    }

    fun clearMessage() { _message.value = null }
}

@Composable
fun HomeScreen(
    appViewModel: AppViewModel,
    cartCount: Int,
    isAdmin: Boolean,
    onOpenProduct: (String) -> Unit,
    onOpenCart: () -> Unit,
    onOpenAccount: () -> Unit,
    onOpenSearch: () -> Unit,
    onOpenWishlist: () -> Unit,
    onOpenPage: (String) -> Unit,
    onOpenAdmin: () -> Unit,
    onRequireLogin: () -> Unit,
    onCheckout: () -> Unit,
) {
    val vm: HomeViewModel = viewModel(factory = vmFactory { HomeViewModel() })
    val productsState by vm.products.collectAsStateWithLifecycle()
    val categories by vm.categories.collectAsStateWithLifecycle()
    val footer by vm.footer.collectAsStateWithLifecycle()
    val policyPages by vm.policyPages.collectAsStateWithLifecycle()
    val message by vm.message.collectAsStateWithLifecycle()
    val user by appViewModel.user.collectAsStateWithLifecycle()

    var selectedCategory by remember { mutableStateOf("") }
    val listState = rememberLazyListState()
    val scope = androidx.compose.runtime.rememberCoroutineScope()

    LaunchedEffect(message) {
        if (message != null) {
            kotlinx.coroutines.delay(2000)
            vm.clearMessage()
        }
    }

    val visibleProducts = remember(productsState, selectedCategory) {
        productsState.orEmpty().filter { selectedCategory.isBlank() || it.categoryId == selectedCategory }
    }
    val featured = remember(productsState) { productsState.orEmpty().filter { it.featured } }

    Box(Modifier.fillMaxSize()) {
        JbrScaffold(
            cartCount = cartCount,
            selectedTab = Tabs.HOME,
            isAdmin = isAdmin,
            onTab = { tab ->
                when (tab) {
                    Tabs.HOME -> Unit
                    Tabs.SEARCH -> onOpenSearch()
                    Tabs.CART -> onOpenCart()
                    Tabs.WISHLIST -> onOpenWishlist()
                    Tabs.ACCOUNT -> onOpenAccount()
                }
            },
            onOpenCart = onOpenCart,
            onOpenAccount = onOpenAccount,
        ) { padding ->
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(padding),
                state = listState,
                contentPadding = PaddingValues(bottom = 20.dp),
            ) {
                item { HeroBanner(onExplore = { scope.launch { listState.animateScrollBy(560f) } }) }

                item {
                    Column(Modifier.padding(horizontal = 16.dp)) {
                        SectionHeader(
                            title = "Shop by category",
                            subtitle = "Explore JBR GLOBAL",
                            action = {
                                if (isAdmin) {
                                    Text(
                                        "Admin panel",
                                        fontSize = 12.sp,
                                        color = JbrColors.OrangeDark,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(20.dp))
                                            .background(JbrColors.OrangeSoft)
                                            .clickable { onOpenAdmin() }
                                            .padding(horizontal = 10.dp, vertical = 5.dp),
                                    )
                                }
                            },
                        )
                        if (categories.isEmpty()) {
                            Text(
                                "No categories yet. An admin can add categories from the dashboard.",
                                fontSize = 12.sp,
                                color = JbrColors.Muted,
                            )
                        } else {
                            CategoryChips(categories, selectedCategory, { selectedCategory = it })
                        }
                    }
                }

                if (featured.isNotEmpty()) {
                    item {
                        Column(Modifier.padding(horizontal = 16.dp)) {
                            SectionHeader(title = "Featured products", subtitle = "Hand-picked for you")
                        }
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            items(featured, key = { it.id }) { product ->
                                ProductCard(
                                    product = product,
                                    onOpen = { onOpenProduct(product.id) },
                                    onAddToCart = {
                                        val uid = user?.uid
                                        if (uid == null) onRequireLogin() else vm.addToCart(uid, product)
                                    },
                                    onBuyNow = {
                                        val uid = user?.uid
                                        if (uid == null) onRequireLogin()
                                        else vm.buyNow(uid, product) { onCheckout() }
                                    },
                                    modifier = Modifier.width(172.dp),
                                )
                            }
                        }
                    }
                }

                item {
                    Column(Modifier.padding(horizontal = 16.dp)) {
                        SectionHeader(
                            title = if (selectedCategory.isBlank()) "Popular products" else "Products",
                            subtitle = if (productsState == null) "Loading catalogue" else "${visibleProducts.size} items",
                        )
                    }
                }

                when {
                    productsState == null -> item { LoadingBox("Loading live catalogue from Firestore") }
                    visibleProducts.isEmpty() -> item {
                        EmptyState(
                            title = "No products here yet",
                            message = if (productsState.orEmpty().isEmpty())
                                "Products added in the admin panel appear here automatically."
                            else "Try another category or clear the filter.",
                            icon = Icons.Filled.Storefront,
                            actionLabel = if (selectedCategory.isNotBlank()) "Show all products" else null,
                            onAction = { selectedCategory = "" },
                        )
                    }
                    else -> {
                        items(visibleProducts.chunked(2)) { row ->
                            Row(
                                Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 5.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                row.forEach { product ->
                                    ProductCard(
                                        product = product,
                                        onOpen = { onOpenProduct(product.id) },
                                        onAddToCart = {
                                            val uid = user?.uid
                                            if (uid == null) onRequireLogin() else vm.addToCart(uid, product)
                                        },
                                        onBuyNow = {
                                            val uid = user?.uid
                                            if (uid == null) onRequireLogin()
                                            else vm.buyNow(uid, product) { onCheckout() }
                                        },
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                                if (row.size == 1) Spacer(Modifier.weight(1f))
                            }
                        }
                    }
                }

                item {
                    Column(Modifier.padding(horizontal = 16.dp)) {
                        FooterBlock(
                            footer = footer ?: FooterSettings(),
                            policyPages = policyPages,
                            onOpenPage = onOpenPage,
                            onContact = { url ->
                                runCatching {
                                    val intent = android.content.Intent(
                                        android.content.Intent.ACTION_VIEW,
                                        android.net.Uri.parse(url),
                                    )
                                    android.content.Intent.createChooser(intent, "Open")
                                }
                            },
                        )
                    }
                }
            }
        }

        if (message != null) {
            Box(
                Modifier.align(Alignment.BottomCenter).padding(bottom = 84.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    message.orEmpty(),
                    color = Color.White,
                    fontSize = 12.sp,
                    modifier = Modifier
                        .clip(RoundedCornerShape(20.dp))
                        .background(JbrColors.Navy)
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                )
            }
        }
    }
}

@Composable
private fun HeroBanner(onExplore: () -> Unit) {
    Box(
        Modifier
            .fillMaxWidth()
            .padding(16.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(
                Brush.linearGradient(
                    listOf(Color(0xFF172238), Color(0xFF293B50), Color(0xFF596B45))
                )
            )
            .padding(20.dp)
    ) {
        Icon(
            Icons.Filled.ShoppingBag,
            contentDescription = null,
            tint = Color(0x22FFFFFF),
            modifier = Modifier.align(Alignment.CenterEnd).size(110.dp),
        )
        Icon(
            Icons.Filled.LocalShipping,
            contentDescription = null,
            tint = Color(0x1AFFFFFF),
            modifier = Modifier.align(Alignment.BottomEnd).padding(end = 44.dp).size(56.dp),
        )
        Column(Modifier.fillMaxWidth(0.82f)) {
            Text(
                "EVERYTHING YOU NEED. ONE PLATFORM.",
                color = Color(0xFFFFD0B5),
                fontSize = 10.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 1.4.sp,
            )
            Spacer(Modifier.height(8.dp))
            Text(
                "Shop smarter.\nLive better.",
                color = Color.White,
                fontSize = 30.sp,
                lineHeight = 33.sp,
                fontWeight = FontWeight.Black,
            )
            Spacer(Modifier.height(8.dp))
            Text(
                "Discover quality products across food, grocery, fashion, electronics and everyday essentials - all in one place.",
                color = Color(0xFFE1E7EE),
                fontSize = 12.sp,
                lineHeight = 17.sp,
            )
            Spacer(Modifier.height(14.dp))
            JbrButton("Explore products  \u2192", onExplore, style = JbrButtonStyle.Primary)
        }
    }
}
