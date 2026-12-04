package com.jbrglobal.app.ui.cart

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.compose.runtime.rememberCoroutineScope
import com.jbrglobal.app.core.Fmt
import com.jbrglobal.app.core.JbrColors
import com.jbrglobal.app.core.ServiceLocator
import com.jbrglobal.app.core.StoreConfig
import com.jbrglobal.app.data.CartItem
import com.jbrglobal.app.ui.AppViewModel
import com.jbrglobal.app.ui.components.EmptyState
import com.jbrglobal.app.ui.components.JbrButton
import com.jbrglobal.app.ui.components.JbrButtonStyle
import com.jbrglobal.app.ui.components.JbrScaffold
import com.jbrglobal.app.ui.components.ProductImage
import com.jbrglobal.app.ui.components.ScreenTitle
import com.jbrglobal.app.ui.components.Tabs
import kotlinx.coroutines.launch

@Composable
fun CartScreen(
    appViewModel: AppViewModel,
    onBack: () -> Unit,
    onContinueShopping: () -> Unit,
    onCheckout: () -> Unit,
    onOpenProduct: (String) -> Unit,
    onRequireLogin: () -> Unit,
) {
    val items by appViewModel.cartItems.collectAsStateWithLifecycle()
    val user by appViewModel.user.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    val cartRepo = ServiceLocator.cart

    val subtotal = items.sumOf { it.lineTotal }
    val shipping = StoreConfig.shippingFor(subtotal)

    JbrScaffold(
        cartCount = items.sumOf { it.qty },
        selectedTab = Tabs.CART,
        onTab = { tab ->
            when (tab) {
                Tabs.HOME -> onContinueShopping()
                Tabs.SEARCH -> onContinueShopping()
                Tabs.CART -> Unit
                Tabs.WISHLIST -> onBack()
                Tabs.ACCOUNT -> onBack()
            }
        },
        onOpenCart = {},
        onOpenAccount = onBack,
    ) { padding ->
        LazyColumn(
            Modifier.fillMaxSize().padding(padding).padding(horizontal = 16.dp),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(bottom = 24.dp),
        ) {
            item { ScreenTitle("Shopping Cart", "Review your items before checkout.") }

            if (user == null) {
                item {
                    EmptyState(
                        title = "Sign in to use your cart",
                        message = "Your cart is saved to your account and syncs across devices.",
                        icon = Icons.Filled.ShoppingCart,
                        actionLabel = "Sign in",
                        onAction = onRequireLogin,
                    )
                }
            } else if (items.isEmpty()) {
                item {
                    EmptyState(
                        title = "Your cart is empty",
                        message = "Browse the catalogue and add products to your cart.",
                        icon = Icons.Filled.ShoppingCart,
                        actionLabel = "Continue shopping",
                        onAction = onContinueShopping,
                    )
                }
            } else {
                items(items, key = { it.productId }) { item ->
                    CartRow(
                        item = item,
                        onOpen = { onOpenProduct(item.productId) },
                        onQty = { newQty ->
                            scope.launch { cartRepo.setQty(user!!.uid, item.productId, newQty) }
                        },
                        onRemove = {
                            scope.launch { cartRepo.remove(user!!.uid, item.productId) }
                        },
                    )
                }

                item {
                    Spacer(Modifier.height(8.dp))
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color.White)
                            .padding(16.dp)
                    ) {
                        SummaryRow("Subtotal", Fmt.money(subtotal))
                        SummaryRow(
                            "Shipping",
                            if (shipping == 0.0) "Free" else Fmt.money(shipping),
                        )
                        if (shipping > 0) {
                            Text(
                                "Add ${Fmt.money(StoreConfig.FREE_SHIPPING_ABOVE - subtotal)} more for free shipping",
                                fontSize = 11.sp,
                                color = JbrColors.Olive,
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                        Box(Modifier.fillMaxWidth().height(1.dp).background(JbrColors.Line))
                        Spacer(Modifier.height(8.dp))
                        SummaryRow("Total", Fmt.money(subtotal + shipping), bold = true)
                        Spacer(Modifier.height(12.dp))
                        JbrButton(
                            "Proceed to checkout  \u2192",
                            onClick = onCheckout,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CartRow(item: CartItem, onOpen: () -> Unit, onQty: (Int) -> Unit, onRemove: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 5.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(Color.White)
            .padding(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ProductImage(
            url = item.image,
            modifier = Modifier.size(64.dp).clip(RoundedCornerShape(10.dp)),
            contentDescription = item.title,
        )
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(
                item.title,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = JbrColors.Navy,
                maxLines = 2,
            )
            Text(
                "${Fmt.money(item.price)} each",
                fontSize = 11.sp,
                color = JbrColors.Muted,
            )
            Spacer(Modifier.height(6.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                QtyButton("\u2212") { onQty(item.qty - 1) }
                Text(
                    "${item.qty}",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 12.dp),
                )
                QtyButton("+") { onQty(item.qty + 1) }
            }
        }
        Column(horizontalAlignment = Alignment.End) {
            Text(Fmt.money(item.lineTotal), fontSize = 14.sp, fontWeight = FontWeight.ExtraBold, color = JbrColors.Navy)
            IconButton(onClick = onRemove, modifier = Modifier.size(30.dp)) {
                Icon(Icons.Filled.Delete, contentDescription = "Remove", tint = JbrColors.Muted, modifier = Modifier.size(17.dp))
            }
        }
    }
}

@Composable
private fun QtyButton(label: String, onClick: () -> Unit) {
    Box(
        Modifier
            .size(26.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(JbrColors.Cream)
            .clickable { onClick() },
        contentAlignment = Alignment.Center,
    ) {
        Text(label, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = JbrColors.Navy)
    }
}

@Composable
private fun SummaryRow(label: String, value: String, bold: Boolean = false) {
    Row(
        Modifier.fillMaxWidth().padding(vertical = 3.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(label, fontSize = if (bold) 15.sp else 13.sp, fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal, color = if (bold) JbrColors.Navy else JbrColors.Muted)
        Text(value, fontSize = if (bold) 16.sp else 13.sp, fontWeight = if (bold) FontWeight.ExtraBold else FontWeight.SemiBold, color = JbrColors.Navy)
    }
}
