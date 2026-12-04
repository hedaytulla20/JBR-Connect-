package com.jbrglobal.app.ui.orders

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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
import com.jbrglobal.app.data.Order
import com.jbrglobal.app.data.OrderStatus
import com.jbrglobal.app.data.PaymentStatus
import com.jbrglobal.app.ui.AppViewModel
import com.jbrglobal.app.ui.components.Badge
import com.jbrglobal.app.ui.components.EmptyState
import com.jbrglobal.app.ui.components.LoadingBox
import com.jbrglobal.app.ui.components.vmFactory
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

@Composable
fun StatusBadge(status: String) {
    val (bg, fg) = when (status) {
        OrderStatus.DELIVERED -> JbrColors.Green to Color.White
        OrderStatus.CANCELLED -> Color(0xFFFDECEA) to JbrColors.Danger
        OrderStatus.SHIPPED, OrderStatus.OUT_FOR_DELIVERY -> JbrColors.Navy to Color.White
        else -> JbrColors.OrangeSoft to JbrColors.OrangeDark
    }
    Box(Modifier.clip(RoundedCornerShape(20.dp)).background(bg).padding(horizontal = 9.dp, vertical = 3.dp)) {
        Text(OrderStatus.label(status), fontSize = 10.sp, fontWeight = FontWeight.Bold, color = fg)
    }
}

@Composable
fun OrdersScreen(
    appViewModel: AppViewModel,
    onBack: () -> Unit,
    onOpenOrder: (String) -> Unit,
    onShop: () -> Unit,
    onRequireLogin: () -> Unit,
) {
    val orders by appViewModel.myOrders.collectAsStateWithLifecycle()
    val user by appViewModel.user.collectAsStateWithLifecycle()
    var filter by remember { mutableStateOf("All") }

    Column(Modifier.fillMaxSize().background(JbrColors.Background)) {
        Row(
            Modifier.fillMaxWidth().background(JbrColors.Navy).padding(horizontal = 6.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack) { Icon(Icons.Filled.ArrowBack, contentDescription = "Back", tint = Color.White) }
            Text("My Orders", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold)
        }

        if (user == null) {
            EmptyState(
                title = "Sign in to see your orders",
                message = "Order history and tracking are linked to your account.",
                icon = Icons.Filled.Inventory2,
                actionLabel = "Sign in",
                onAction = onRequireLogin,
            )
            return@Column
        }

        Row(
            Modifier.fillMaxWidth().background(Color.White).padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            listOf("All", "Active", "Delivered", "Cancelled").forEach { option ->
                com.jbrglobal.app.ui.components.FilterChipJbr(option, filter == option) { filter = option }
            }
        }

        val filtered = orders.filter {
            when (filter) {
                "Active" -> it.status !in listOf(OrderStatus.DELIVERED, OrderStatus.CANCELLED)
                "Delivered" -> it.status == OrderStatus.DELIVERED
                "Cancelled" -> it.status == OrderStatus.CANCELLED
                else -> true
            }
        }

        if (orders.isEmpty()) {
            EmptyState(
                title = "No orders yet",
                message = "When you place an order it will appear here with live tracking.",
                icon = Icons.Filled.Inventory2,
                actionLabel = "Start shopping",
                onAction = onShop,
            )
            return@Column
        }

        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
        ) {
            items(filtered, key = { it.id }) { order ->
                OrderCard(order) { onOpenOrder(order.id) }
                Spacer(Modifier.height(10.dp))
            }
        }
    }
}

@Composable
fun OrderCard(order: Order, onClick: () -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(Color.White)
            .clickable { onClick() }
            .padding(14.dp)
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text(
                "#${order.id.takeLast(8).uppercase()}",
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = JbrColors.Navy,
            )
            StatusBadge(order.status)
        }
        Spacer(Modifier.height(6.dp))
        Text(Fmt.dateTime(order.createdAt), fontSize = 11.sp, color = JbrColors.Muted)
        Spacer(Modifier.height(6.dp))
        Text(
            order.items.joinToString(", ") { "${it.title} x${it.qty}" }.ifBlank { "No items" },
            fontSize = 12.sp,
            color = Color(0xFF3B4353),
            maxLines = 2,
        )
        Spacer(Modifier.height(8.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text(
                "${order.itemCount} item(s) \u00B7 ${com.jbrglobal.app.data.PaymentMethod.label(order.paymentMethod)}",
                fontSize = 11.sp,
                color = JbrColors.Muted,
            )
            Text(Fmt.money(order.total), fontSize = 15.sp, fontWeight = FontWeight.ExtraBold, color = JbrColors.Navy)
        }
    }
}

class OrderDetailViewModel(private val orderId: String) : ViewModel() {
    private val orders = ServiceLocator.orders
    private val _order = MutableStateFlow<Order?>(null)
    val order = _order.asStateFlow()
    private val _message = MutableStateFlow<String?>(null)
    val message = _message.asStateFlow()

    init {
        viewModelScope.launch { runCatching { orders.order(orderId).collect { _order.value = it } } }
    }

    fun cancel() {
        viewModelScope.launch {
            runCatching { orders.cancelOrder(orderId, "Cancelled by customer") }
                .onSuccess { _message.value = "Order cancelled" }
                .onFailure { _message.value = it.message ?: "Could not cancel" }
        }
    }

    fun clearMessage() { _message.value = null }
}

@Composable
fun OrderDetailScreen(
    orderId: String,
    onBack: () -> Unit,
    onOpenProduct: (String) -> Unit,
    onShop: () -> Unit,
) {
    val vm: OrderDetailViewModel = viewModel(key = "order_$orderId", factory = vmFactory { OrderDetailViewModel(orderId) })
    val order by vm.order.collectAsStateWithLifecycle()
    val message by vm.message.collectAsStateWithLifecycle()

    Column(Modifier.fillMaxSize().background(JbrColors.Background)) {
        Row(
            Modifier.fillMaxWidth().background(JbrColors.Navy).padding(horizontal = 6.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack) { Icon(Icons.Filled.ArrowBack, contentDescription = "Back", tint = Color.White) }
            Text("Order details", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold)
        }

        if (order == null) {
            LoadingBox("Loading order")
            return@Column
        }
        val current = order!!
        LazyColumn(Modifier.fillMaxSize(), contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp)) {
            item {
                Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Color.White).padding(16.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column {
                            Text("#${current.id.takeLast(8).uppercase()}", fontSize = 16.sp, fontWeight = FontWeight.ExtraBold, color = JbrColors.Navy)
                            Text(Fmt.dateTime(current.createdAt), fontSize = 11.sp, color = JbrColors.Muted)
                        }
                        StatusBadge(current.status)
                    }
                    Spacer(Modifier.height(14.dp))
                    Text("Order status", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = JbrColors.Navy)
                    Spacer(Modifier.height(8.dp))
                    if (current.status == OrderStatus.CANCELLED) {
                        Text("This order was cancelled.", fontSize = 12.sp, color = JbrColors.Danger)
                    } else {
                        OrderStatus.flow.forEachIndexed { index, status ->
                            val done = index <= OrderStatus.step(current.status)
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    Modifier.size(12.dp).clip(CircleShape)
                                        .background(if (done) JbrColors.Green else JbrColors.Line)
                                )
                                Spacer(Modifier.width(10.dp))
                                Text(
                                    OrderStatus.label(status),
                                    fontSize = 12.sp,
                                    fontWeight = if (index == OrderStatus.step(current.status)) FontWeight.Bold else FontWeight.Normal,
                                    color = if (done) JbrColors.Navy else JbrColors.Muted,
                                )
                            }
                            if (index != OrderStatus.flow.lastIndex) {
                                Box(Modifier.padding(start = 5.dp).width(2.dp).height(14.dp).background(if (done) JbrColors.Green else JbrColors.Line))
                            }
                        }
                    }
                    if (current.trackingNote.isNotBlank()) {
                        Spacer(Modifier.height(8.dp))
                        Text("Update: ${current.trackingNote}", fontSize = 12.sp, color = JbrColors.Olive)
                    }
                }
            }

            item {
                Spacer(Modifier.height(12.dp))
                Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Color.White).padding(16.dp)) {
                    Text("Items", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = JbrColors.Navy)
                    Spacer(Modifier.height(8.dp))
                    current.items.forEach { item ->
                        Row(
                            Modifier.fillMaxWidth().padding(vertical = 5.dp).clickable { onOpenProduct(item.productId) },
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            com.jbrglobal.app.ui.components.ProductImage(
                                url = item.image,
                                modifier = Modifier.size(42.dp).clip(RoundedCornerShape(8.dp)),
                            )
                            Spacer(Modifier.width(10.dp))
                            Column(Modifier.weight(1f)) {
                                Text(item.title, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = JbrColors.Navy, maxLines = 1)
                                Text("${Fmt.money(item.price)} \u00D7 ${item.qty}", fontSize = 11.sp, color = JbrColors.Muted)
                            }
                            Text(Fmt.money(item.lineTotal), fontSize = 12.sp, fontWeight = FontWeight.Bold, color = JbrColors.Navy)
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Box(Modifier.fillMaxWidth().height(1.dp).background(JbrColors.Line))
                    Spacer(Modifier.height(8.dp))
                    DetailRow("Subtotal", Fmt.money(current.subtotal))
                    DetailRow("Shipping", if (current.shipping == 0.0) "Free" else Fmt.money(current.shipping))
                    DetailRow("Total", Fmt.money(current.total), bold = true)
                }
            }

            item {
                Spacer(Modifier.height(12.dp))
                Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Color.White).padding(16.dp)) {
                    Text("Delivery address", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = JbrColors.Navy)
                    Spacer(Modifier.height(4.dp))
                    Text(current.address.fullName, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = JbrColors.Navy)
                    Text(current.address.oneLine, fontSize = 12.sp, color = JbrColors.Muted)
                    Text(current.phone, fontSize = 12.sp, color = JbrColors.Muted)
                    Spacer(Modifier.height(12.dp))
                    Text("Payment", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = JbrColors.Navy)
                    Spacer(Modifier.height(4.dp))
                    Text(com.jbrglobal.app.data.PaymentMethod.label(current.paymentMethod), fontSize = 12.sp, color = JbrColors.Muted)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Badge(
                            current.paymentStatus,
                            when (current.paymentStatus) {
                                PaymentStatus.PAID -> JbrColors.Green
                                PaymentStatus.FAILED -> JbrColors.Danger
                                else -> JbrColors.Orange
                            },
                        )
                        if (current.razorpayPaymentId.isNotBlank()) {
                            Spacer(Modifier.width(8.dp))
                            Text(current.razorpayPaymentId, fontSize = 10.sp, color = JbrColors.Muted)
                        }
                    }
                }
            }

            if (current.status in listOf(OrderStatus.PLACED, OrderStatus.CONFIRMED) && !current.isPaid) {
                item {
                    Spacer(Modifier.height(14.dp))
                    com.jbrglobal.app.ui.components.JbrButton(
                        "Cancel this order",
                        onClick = { vm.cancel() },
                        style = com.jbrglobal.app.ui.components.JbrButtonStyle.Secondary,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }

            item {
                Spacer(Modifier.height(14.dp))
                com.jbrglobal.app.ui.components.JbrButton(
                    "Continue shopping",
                    onClick = onShop,
                    modifier = Modifier.fillMaxWidth(),
                    style = com.jbrglobal.app.ui.components.JbrButtonStyle.Dark,
                )
                Spacer(Modifier.height(24.dp))
            }
        }
    }

    if (message != null) {
        Text(message.orEmpty(), fontSize = 12.sp, color = JbrColors.Danger, modifier = Modifier.padding(16.dp))
    }
}

@Composable
private fun DetailRow(label: String, value: String, bold: Boolean = false) {
    Row(Modifier.fillMaxWidth().padding(vertical = 2.dp), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, fontSize = if (bold) 14.sp else 12.sp, fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal, color = if (bold) JbrColors.Navy else JbrColors.Muted)
        Text(value, fontSize = if (bold) 15.sp else 12.sp, fontWeight = if (bold) FontWeight.ExtraBold else FontWeight.SemiBold, color = JbrColors.Navy)
    }
}
