package com.jbrglobal.app.ui.admin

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ReceiptLong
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
import com.jbrglobal.app.data.PaymentMethod
import com.jbrglobal.app.ui.components.Badge
import com.jbrglobal.app.ui.components.EmptyState
import com.jbrglobal.app.ui.components.FilterChipJbr
import com.jbrglobal.app.ui.components.JbrButton
import com.jbrglobal.app.ui.components.JbrButtonStyle
import com.jbrglobal.app.ui.components.JbrTextField
import com.jbrglobal.app.ui.components.LoadingBox
import com.jbrglobal.app.ui.components.vmFactory
import com.jbrglobal.app.ui.orders.StatusBadge
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class AdminOrdersViewModel : ViewModel() {
    private val orders = ServiceLocator.orders
    private val _orders = MutableStateFlow<List<Order>?>(null)
    val allOrders = _orders.asStateFlow()

    init {
        viewModelScope.launch { runCatching { orders.allOrders().collect { _orders.value = it } } }
    }
}

@Composable
fun AdminOrdersScreen(onBack: () -> Unit, onOpenOrder: (String) -> Unit) {
    val vm: AdminOrdersViewModel = viewModel(factory = vmFactory { AdminOrdersViewModel() })
    val orders by vm.allOrders.collectAsStateWithLifecycle()
    var filter by remember { mutableStateOf("All") }

    Column(Modifier.fillMaxSize().background(JbrColors.Background)) {
        AdminTopBar("Orders", onBack)
        Row(
            Modifier.fillMaxWidth().background(Color.White).padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            listOf("All", "New", "Active", "Delivered", "Cancelled").forEach { option ->
                FilterChipJbr(option, filter == option) { filter = option }
            }
        }

        when {
            orders == null -> LoadingBox("Loading orders")
            orders.orEmpty().isEmpty() -> EmptyState(
                title = "No orders yet",
                message = "Customer orders appear here in real time.",
                icon = Icons.Filled.ReceiptLong,
            )
            else -> {
                val list = orders.orEmpty().filter {
                    when (filter) {
                        "New" -> it.status == OrderStatus.PLACED
                        "Active" -> it.status in listOf(OrderStatus.CONFIRMED, OrderStatus.PACKED, OrderStatus.SHIPPED, OrderStatus.OUT_FOR_DELIVERY)
                        "Delivered" -> it.status == OrderStatus.DELIVERED
                        "Cancelled" -> it.status == OrderStatus.CANCELLED
                        else -> true
                    }
                }
                LazyColumn(contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp)) {
                    items(list, key = { it.id }) { order ->
                        Column(
                            Modifier
                                .fillMaxWidth()
                                .padding(vertical = 5.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(Color.White)
                                .padding(14.dp),
                        ) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text("#${order.id.takeLast(8).uppercase()}", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = JbrColors.Navy)
                                StatusBadge(order.status)
                            }
                            Text(order.customerName.ifBlank { order.email }, fontSize = 12.sp, color = JbrColors.Navy, modifier = Modifier.padding(top = 4.dp))
                            Text(Fmt.dateTime(order.createdAt), fontSize = 11.sp, color = JbrColors.Muted)
                            Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Column {
                                    Text("${order.itemCount} item(s)", fontSize = 11.sp, color = JbrColors.Muted)
                                    Text(PaymentMethod.label(order.paymentMethod), fontSize = 11.sp, color = JbrColors.Muted)
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(Fmt.money(order.total), fontSize = 15.sp, fontWeight = FontWeight.ExtraBold, color = JbrColors.Navy)
                                    JbrButton(
                                        "Manage",
                                        onClick = { onOpenOrder(order.id) },
                                        style = JbrButtonStyle.Secondary,
                                        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

class AdminOrderDetailViewModel(private val orderId: String) : ViewModel() {
    private val orders = ServiceLocator.orders
    private val _order = MutableStateFlow<Order?>(null)
    val order = _order.asStateFlow()
    private val _message = MutableStateFlow<String?>(null)
    val message = _message.asStateFlow()

    init {
        viewModelScope.launch { runCatching { orders.order(orderId).collect { _order.value = it } } }
    }

    fun updateStatus(status: String, note: String) {
        viewModelScope.launch {
            runCatching { orders.updateStatus(orderId, status, note) }
                .onSuccess { _message.value = "Status updated to ${OrderStatus.label(status)}" }
                .onFailure { _message.value = it.message }
        }
    }

    fun cancel() {
        viewModelScope.launch {
            runCatching { orders.cancelOrder(orderId, "Cancelled by admin") }
                .onSuccess { _message.value = "Order cancelled and stock restored" }
                .onFailure { _message.value = it.message }
        }
    }
}

@Composable
fun AdminOrderDetailScreen(orderId: String, onBack: () -> Unit) {
    val vm: AdminOrderDetailViewModel = viewModel(key = "admin_order_$orderId", factory = vmFactory { AdminOrderDetailViewModel(orderId) })
    val order by vm.order.collectAsStateWithLifecycle()
    val message by vm.message.collectAsStateWithLifecycle()
    var note by remember { mutableStateOf("") }

    Column(Modifier.fillMaxSize().background(JbrColors.Background)) {
        AdminTopBar("Order #${orderId.takeLast(8).uppercase()}", onBack)

        if (order == null) {
            LoadingBox("Loading order")
            return@Column
        }
        val current = order!!
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp)) {
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Color.White).padding(14.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Column {
                        Text(current.customerName.ifBlank { "Customer" }, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = JbrColors.Navy)
                        Text(current.email, fontSize = 11.sp, color = JbrColors.Muted)
                        Text(current.phone, fontSize = 11.sp, color = JbrColors.Muted)
                    }
                    StatusBadge(current.status)
                }
                Spacer(Modifier.height(10.dp))
                Text("Delivery address", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = JbrColors.Navy)
                Text(current.address.fullName, fontSize = 12.sp, color = JbrColors.Navy)
                Text(current.address.oneLine, fontSize = 11.sp, color = JbrColors.Muted)
                Spacer(Modifier.height(10.dp))
                Text("Payment", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = JbrColors.Navy)
                Text(PaymentMethod.label(current.paymentMethod), fontSize = 11.sp, color = JbrColors.Muted)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Badge(
                        current.paymentStatus,
                        if (current.paymentStatus == "PAID") JbrColors.Green else JbrColors.Orange,
                    )
                    if (current.razorpayOrderId.isNotBlank()) {
                        Spacer(Modifier.width(6.dp))
                        Text("order ${current.razorpayOrderId}", fontSize = 10.sp, color = JbrColors.Muted)
                    }
                }
                if (current.razorpayPaymentId.isNotBlank()) {
                    Text("payment ${current.razorpayPaymentId}", fontSize = 10.sp, color = JbrColors.Muted)
                }
            }

            Spacer(Modifier.height(10.dp))
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Color.White).padding(14.dp)) {
                Text("Items", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = JbrColors.Navy)
                current.items.forEach { item ->
                    Row(Modifier.fillMaxWidth().padding(vertical = 3.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("${item.title} \u00D7 ${item.qty}", fontSize = 12.sp, color = JbrColors.Muted, modifier = Modifier.weight(1f))
                        Text(Fmt.money(item.lineTotal), fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = JbrColors.Navy)
                    }
                }
                Spacer(Modifier.height(6.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Total", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = JbrColors.Navy)
                    Text(Fmt.money(current.total), fontSize = 15.sp, fontWeight = FontWeight.ExtraBold, color = JbrColors.Navy)
                }
            }

            Spacer(Modifier.height(10.dp))
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Color.White).padding(14.dp)) {
                Text("Update status", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = JbrColors.Navy)
                Spacer(Modifier.height(8.dp))
                Column {
                    OrderStatus.all.chunked(2).forEach { row ->
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(vertical = 3.dp)) {
                            row.forEach { status ->
                                FilterChipJbr(OrderStatus.label(status), current.status == status) {
                                    vm.updateStatus(status, note.ifBlank { "Updated by admin" })
                                }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
                JbrTextField(
                    "Tracking note (optional)",
                    note,
                    { note = it },
                    placeholder = "e.g. Handed to courier, AWB 12345",
                )
                if (message != null) {
                    Spacer(Modifier.height(6.dp))
                    Text(message.orEmpty(), fontSize = 12.sp, color = JbrColors.Olive)
                }
            }

            Spacer(Modifier.height(12.dp))
            if (current.status != OrderStatus.CANCELLED && !current.isPaid) {
                JbrButton(
                    "Cancel order & restore stock",
                    onClick = { vm.cancel() },
                    modifier = Modifier.fillMaxWidth(),
                    style = JbrButtonStyle.Secondary,
                )
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}
