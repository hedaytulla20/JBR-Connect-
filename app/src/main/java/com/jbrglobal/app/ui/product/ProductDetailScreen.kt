package com.jbrglobal.app.ui.product

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.jbrglobal.app.core.DeepLinks
import com.jbrglobal.app.core.Fmt
import com.jbrglobal.app.core.JbrColors
import com.jbrglobal.app.core.ServiceLocator
import com.jbrglobal.app.data.Product
import com.jbrglobal.app.ui.components.Badge
import com.jbrglobal.app.ui.components.DeliveryNote
import com.jbrglobal.app.ui.components.ErrorBox
import com.jbrglobal.app.ui.components.JbrButton
import com.jbrglobal.app.ui.components.JbrButtonStyle
import com.jbrglobal.app.ui.components.LoadingBox
import com.jbrglobal.app.ui.components.PriceRow
import com.jbrglobal.app.ui.components.ProductImage
import com.jbrglobal.app.ui.components.vmFactory
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class ProductViewModel(private val productId: String) : ViewModel() {
    private val catalog = ServiceLocator.catalog
    private val cart = ServiceLocator.cart
    private val auth = ServiceLocator.auth

    private val _product = MutableStateFlow<Product?>(null)
    val product = _product.asStateFlow()
    private val _wishlisted = MutableStateFlow(false)
    val wishlisted = _wishlisted.asStateFlow()
    private val _message = MutableStateFlow<String?>(null)
    val message = _message.asStateFlow()
    private val _error = MutableStateFlow<String?>(null)
    val error = _error.asStateFlow()

    init {
        viewModelScope.launch {
            runCatching {
                catalog.product(productId).collect { _product.value = it }
            }.onFailure { _error.value = it.message }
        }
        viewModelScope.launch {
            val uid = auth.uid ?: return@launch
            runCatching { cart.isWishlisted(uid, productId).collect { _wishlisted.value = it } }
        }
    }

    fun addToCart(onRequireLogin: () -> Unit, onDone: () -> Unit = {}) {
        val uid = auth.uid ?: return onRequireLogin()
        val product = _product.value ?: return
        viewModelScope.launch {
            runCatching { cart.addToCart(uid, product) }
                .onSuccess {
                    _message.value = "Added to cart"
                    onDone()
                }
                .onFailure { _message.value = it.message ?: "Could not add to cart" }
        }
    }

    fun buyNow(onRequireLogin: () -> Unit, onCheckout: () -> Unit) {
        val uid = auth.uid ?: return onRequireLogin()
        val product = _product.value ?: return
        viewModelScope.launch {
            runCatching { cart.addToCart(uid, product) }
                .onSuccess { onCheckout() }
                .onFailure { _message.value = it.message ?: "Could not start checkout" }
        }
    }

    fun toggleWishlist(onRequireLogin: () -> Unit) {
        val uid = auth.uid ?: return onRequireLogin()
        val product = _product.value ?: return
        viewModelScope.launch {
            runCatching { cart.toggleWishlist(uid, product) }
                .onFailure { _message.value = it.message }
        }
    }

    fun clearMessage() { _message.value = null }
}

@Composable
fun ProductDetailScreen(
    productId: String,
    cartCount: Int,
    onBack: () -> Unit,
    onOpenCart: () -> Unit,
    onCheckout: () -> Unit,
    onRequireLogin: () -> Unit,
) {
    val vm: ProductViewModel = viewModel(key = "product_$productId", factory = vmFactory { ProductViewModel(productId) })
    val product by vm.product.collectAsStateWithLifecycle()
    val wishlisted by vm.wishlisted.collectAsStateWithLifecycle()
    val message by vm.message.collectAsStateWithLifecycle()
    val error by vm.error.collectAsStateWithLifecycle()
    val context = LocalContext.current

    LaunchedEffect(message) {
        if (message != null) {
            kotlinx.coroutines.delay(1800)
            vm.clearMessage()
        }
    }

    Box(Modifier.fillMaxSize().background(JbrColors.Background)) {
        Column(Modifier.fillMaxSize()) {
            Row(
                Modifier.fillMaxWidth().background(JbrColors.Navy).padding(horizontal = 6.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.Filled.ArrowBack, contentDescription = "Back", tint = Color.White)
                }
                Text("Product details", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                IconButton(onClick = { product?.let { DeepLinks.shareProduct(context, it.title, it.id) } }) {
                    Icon(Icons.Filled.Share, contentDescription = "Share", tint = Color.White, modifier = Modifier.size(19.dp))
                }
                Box {
                    IconButton(onClick = onOpenCart) {
                        Icon(Icons.Filled.ShoppingCart, contentDescription = "Cart", tint = Color.White, modifier = Modifier.size(20.dp))
                    }
                    if (cartCount > 0) {
                        Box(
                            Modifier.align(Alignment.TopEnd).padding(top = 2.dp, end = 2.dp)
                                .clip(CircleShape).background(JbrColors.Orange)
                                .padding(horizontal = 5.dp, vertical = 1.dp)
                        ) { Text("$cartCount", color = Color.White, fontSize = 9.sp, fontWeight = FontWeight.Bold) }
                    }
                }
            }

            when {
                error != null -> ErrorBox(error!!)
                product == null -> LoadingBox("Loading product")
                else -> {
                    val p = product!!
                    LazyColumn(contentPadding = androidx.compose.foundation.layout.PaddingValues(bottom = 24.dp)) {
                        item { Gallery(images = p.images) }
                        item {
                            Column(Modifier.padding(16.dp)) {
                                if (p.categoryName.isNotBlank()) {
                                    Text(
                                        p.categoryName.uppercase(),
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = JbrColors.Muted,
                                    )
                                }
                                Spacer(Modifier.height(4.dp))
                                Text(p.title, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold, color = JbrColors.Navy, lineHeight = 27.sp)
                                Spacer(Modifier.height(8.dp))
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    PriceRow(p, big = true)
                                    Spacer(Modifier.width(10.dp))
                                    if (p.hasDiscount) Badge("${p.discountPercent}% OFF", JbrColors.Green)
                                }
                                Spacer(Modifier.height(8.dp))
                                Text(
                                    if (p.inStock) "In stock - ${p.stock} available" else "Out of stock",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (p.inStock) JbrColors.Green else JbrColors.Danger,
                                )
                                Spacer(Modifier.height(14.dp))
                                Text("Description", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = JbrColors.Navy)
                                Spacer(Modifier.height(5.dp))
                                Text(
                                    p.description.ifBlank { "No description added yet." },
                                    fontSize = 14.sp,
                                    lineHeight = 21.sp,
                                    color = Color(0xFF3B4353),
                                )
                                Spacer(Modifier.height(16.dp))
                                DeliveryNote()
                                Spacer(Modifier.height(18.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    JbrButton(
                                        "Add to cart",
                                        onClick = { vm.addToCart(onRequireLogin) },
                                        modifier = Modifier.weight(1f),
                                        enabled = p.inStock,
                                    )
                                    JbrButton(
                                        "Buy now",
                                        onClick = { vm.buyNow(onRequireLogin, onCheckout) },
                                        modifier = Modifier.weight(1f),
                                        style = JbrButtonStyle.Dark,
                                        enabled = p.inStock,
                                    )
                                }
                                Spacer(Modifier.height(10.dp))
                                JbrButton(
                                    if (wishlisted) "Remove from wishlist" else "Save to wishlist",
                                    onClick = { vm.toggleWishlist(onRequireLogin) },
                                    modifier = Modifier.fillMaxWidth(),
                                    style = JbrButtonStyle.Secondary,
                                    icon = if (wishlisted) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                                )
                                Spacer(Modifier.height(14.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    JbrButton(
                                        "Copy product link",
                                        onClick = { DeepLinks.copy(context, DeepLinks.productUrl(p.id), "Product link copied") },
                                        modifier = Modifier.weight(1f),
                                        style = JbrButtonStyle.Secondary,
                                    )
                                    JbrButton(
                                        "Share product",
                                        onClick = { DeepLinks.shareProduct(context, p.title, p.id) },
                                        modifier = Modifier.weight(1f),
                                        style = JbrButtonStyle.Secondary,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        if (message != null) {
            Text(
                message.orEmpty(),
                color = Color.White,
                fontSize = 12.sp,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 24.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(JbrColors.Navy)
                    .padding(horizontal = 14.dp, vertical = 8.dp),
            )
        }
    }
}

@Composable
private fun Gallery(images: List<String>) {
    val pages = images.ifEmpty { listOf("") }
    val pagerState = rememberPagerState(pageCount = { pages.size })
    Box(
        Modifier
            .fillMaxWidth()
            .height(300.dp)
            .background(Brush.linearGradient(listOf(Color(0xFFF6F2E9), Color(0xFFE9EDF1))))
    ) {
        HorizontalPager(state = pagerState, modifier = Modifier.fillMaxSize()) { page ->
            ProductImage(
                url = pages[page],
                modifier = Modifier.fillMaxSize(),
                contentDescription = "Product image ${page + 1}",
            )
        }
        if (pages.size > 1) {
            Row(
                Modifier.align(Alignment.BottomCenter).padding(12.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                repeat(pages.size) { index ->
                    Box(
                        Modifier
                            .size(if (index == pagerState.currentPage) 9.dp else 6.dp)
                            .clip(CircleShape)
                            .background(if (index == pagerState.currentPage) JbrColors.Orange else Color(0x66FFFFFF))
                    )
                }
            }
        }
    }
}
