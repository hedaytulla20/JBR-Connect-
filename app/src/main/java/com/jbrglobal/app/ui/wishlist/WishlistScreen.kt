package com.jbrglobal.app.ui.wishlist

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.jbrglobal.app.core.Fmt
import com.jbrglobal.app.core.JbrColors
import com.jbrglobal.app.core.ServiceLocator
import com.jbrglobal.app.data.CartItem
import com.jbrglobal.app.data.Product
import com.jbrglobal.app.ui.AppViewModel
import com.jbrglobal.app.ui.components.EmptyState
import com.jbrglobal.app.ui.components.JbrButton
import com.jbrglobal.app.ui.components.JbrButtonStyle
import com.jbrglobal.app.ui.components.JbrScaffold
import com.jbrglobal.app.ui.components.ProductImage
import com.jbrglobal.app.ui.components.ScreenTitle
import com.jbrglobal.app.ui.components.Tabs
import com.jbrglobal.app.ui.components.vmFactory
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class WishlistViewModel : ViewModel() {
    private val cart = ServiceLocator.cart
    private val auth = ServiceLocator.auth
    private val _items = MutableStateFlow<List<CartItem>>(emptyList())
    val items = _items.asStateFlow()

    init {
        val uid = auth.uid
        if (uid != null) {
            viewModelScope.launch { runCatching { cart.wishlist(uid).collect { _items.value = it } } }
        }
    }

    fun remove(item: CartItem) {
        val uid = auth.uid ?: return
        viewModelScope.launch {
            runCatching {
                cart.toggleWishlist(uid, Product(id = item.productId, title = item.title, price = item.price))
            }
        }
    }

    fun moveToCart(item: CartItem) {
        val uid = auth.uid ?: return
        viewModelScope.launch {
            runCatching {
                cart.addToCart(
                    uid,
                    Product(
                        id = item.productId,
                        title = item.title,
                        price = item.price,
                        stock = if (item.stock > 0) item.stock else 99,
                        categoryName = item.categoryName,
                        images = listOf(item.image),
                    ),
                )
            }
        }
    }
}

@Composable
fun WishlistScreen(
    appViewModel: AppViewModel,
    cartCount: Int,
    onBack: () -> Unit,
    onOpenProduct: (String) -> Unit,
    onOpenCart: () -> Unit,
    onRequireLogin: () -> Unit,
    onShop: () -> Unit = onBack,
) {
    val vm: WishlistViewModel = viewModel(factory = vmFactory { WishlistViewModel() })
    val items by vm.items.collectAsStateWithLifecycle()
    val user by appViewModel.user.collectAsStateWithLifecycle()

    JbrScaffold(
        cartCount = cartCount,
        selectedTab = Tabs.WISHLIST,
        onTab = { tab ->
            when (tab) {
                Tabs.HOME -> onShop()
                Tabs.SEARCH -> onShop()
                Tabs.CART -> onOpenCart()
                Tabs.WISHLIST -> Unit
                Tabs.ACCOUNT -> onBack()
            }
        },
        onOpenCart = onOpenCart,
        onOpenAccount = onBack,
    ) { padding ->
        LazyColumn(Modifier.fillMaxSize().padding(padding).padding(horizontal = 16.dp)) {
            item { ScreenTitle("Wishlist", "Products you saved for later.") }
            if (user == null) {
                item {
                    EmptyState(
                        title = "Sign in to use your wishlist",
                        message = "Saved products sync with your account.",
                        icon = Icons.Filled.FavoriteBorder,
                        actionLabel = "Sign in",
                        onAction = onRequireLogin,
                    )
                }
            } else if (items.isEmpty()) {
                item {
                    EmptyState(
                        title = "Nothing saved yet",
                        message = "Tap the heart on any product to save it here.",
                        icon = Icons.Filled.FavoriteBorder,
                        actionLabel = "Browse products",
                        onAction = onShop,
                    )
                }
            } else {
                items(items, key = { it.productId }) { item ->
                    Row(
                        Modifier.fillMaxWidth().padding(vertical = 5.dp)
                            .clip(RoundedCornerShape(14.dp)).background(Color.White).padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        ProductImage(
                            url = item.image,
                            modifier = Modifier.width(60.dp).height(60.dp).clip(RoundedCornerShape(10.dp)),
                        )
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            Text(item.title, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = JbrColors.Navy, maxLines = 2)
                            Text(Fmt.money(item.price), fontSize = 13.sp, fontWeight = FontWeight.ExtraBold, color = JbrColors.Navy)
                            Spacer(Modifier.height(6.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                JbrButton(
                                    "Add to cart",
                                    onClick = { vm.moveToCart(item) },
                                    contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                                )
                                JbrButton(
                                    "View",
                                    onClick = { onOpenProduct(item.productId) },
                                    style = JbrButtonStyle.Secondary,
                                    contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
