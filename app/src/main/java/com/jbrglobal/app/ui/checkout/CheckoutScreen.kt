package com.jbrglobal.app.ui.checkout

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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.jbrglobal.app.core.Fmt
import com.jbrglobal.app.core.JbrColors
import com.jbrglobal.app.core.ServiceLocator
import com.jbrglobal.app.core.StoreConfig
import com.jbrglobal.app.data.Address
import com.jbrglobal.app.data.CartItem
import com.jbrglobal.app.data.PaymentMethod
import com.jbrglobal.app.data.UserProfile
import com.jbrglobal.app.ui.AppViewModel
import com.jbrglobal.app.ui.components.EmptyState
import com.jbrglobal.app.ui.components.JbrButton
import com.jbrglobal.app.ui.components.JbrButtonStyle
import com.jbrglobal.app.ui.components.JbrTextField
import com.jbrglobal.app.ui.components.LoadingBox
import com.jbrglobal.app.ui.components.vmFactory
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

sealed interface CheckoutStage {
    data object Idle : CheckoutStage
    data object Placing : CheckoutStage
    data class Razorpay(
        val orderId: String,
        val keyId: String,
        val razorpayOrderId: String,
        val amountPaise: Long,
    ) : CheckoutStage

    data class Verifying(val orderId: String) : CheckoutStage
    data class Success(val orderId: String, val online: Boolean) : CheckoutStage
    data class Failure(val orderId: String?, val message: String) : CheckoutStage
}

class CheckoutViewModel : ViewModel() {
    private val orders = ServiceLocator.orders
    private val cart = ServiceLocator.cart
    private val users = ServiceLocator.users
    private val auth = ServiceLocator.auth
    private val payments = ServiceLocator.payments

    private val _addresses = MutableStateFlow<List<Address>>(emptyList())
    val addresses = _addresses.asStateFlow()
    private val _stage = MutableStateFlow<CheckoutStage>(CheckoutStage.Idle)
    val stage = _stage.asStateFlow()
    private val _message = MutableStateFlow<String?>(null)
    val message = _message.asStateFlow()

    private var razorpayOrderId: String = ""

    init {
        viewModelScope.launch {
            val uid = auth.uid ?: return@launch
            runCatching { users.addresses(uid).collect { _addresses.value = it } }
        }
    }

    fun saveAddress(address: Address) {
        val uid = auth.uid ?: return
        viewModelScope.launch {
            runCatching { users.saveAddress(uid, address) }
                .onFailure { _message.value = it.message }
        }
    }

    fun placeOrder(items: List<CartItem>, method: String, address: Address, saveAddress: Boolean) {
        val uid = auth.uid ?: return
        if (items.isEmpty()) {
            _stage.value = CheckoutStage.Failure(null, "Your cart is empty")
            return
        }
        viewModelScope.launch {
            _stage.value = CheckoutStage.Placing
            if (saveAddress) runCatching { users.saveAddress(uid, address) }

            val profile = runCatching { auth.profile(uid).first() }.getOrNull()
                ?: UserProfile(
                    uid = uid,
                    name = address.fullName,
                    email = auth.currentUser?.email ?: "",
                    phone = address.phone,
                )
            val subtotal = items.sumOf { it.lineTotal }
            val shipping = StoreConfig.shippingFor(subtotal)

            runCatching { orders.placeOrder(profile, items, address, method, shipping) }
                .onSuccess { orderId ->
                    if (method == PaymentMethod.COD) {
                        cart.clear(uid)
                        _stage.value = CheckoutStage.Success(orderId, online = false)
                    } else {
                        startRazorpay(orderId)
                    }
                }
                .onFailure { error ->
                    _stage.value = CheckoutStage.Failure(null, error.message ?: "Could not place the order")
                }
        }
    }

    private suspend fun startRazorpay(orderId: String) {
        runCatching { payments.createRazorpayOrder(orderId) }
            .onSuccess { order ->
                razorpayOrderId = order.razorpayOrderId
                _stage.value = CheckoutStage.Razorpay(
                    orderId = orderId,
                    keyId = order.keyId,
                    razorpayOrderId = order.razorpayOrderId,
                    amountPaise = order.amountPaise,
                )
            }
            .onFailure { error ->
                runCatching { orders.markPaymentFailed(orderId, "Payment gateway unavailable") }
                _stage.value = CheckoutStage.Failure(
                    orderId,
                    "Could not start the payment: ${error.message ?: "unknown error"}. Your order is saved as unpaid.",
                )
            }
    }

    fun retryPayment(orderId: String) {
        viewModelScope.launch {
            _stage.value = CheckoutStage.Placing
            startRazorpay(orderId)
        }
    }

    fun onPaymentSuccess(paymentId: String, signature: String) {
        val current = _stage.value as? CheckoutStage.Razorpay ?: return
        viewModelScope.launch {
            _stage.value = CheckoutStage.Verifying(current.orderId)
            runCatching {
                payments.verifyPayment(current.orderId, razorpayOrderId, paymentId, signature)
            }
                .onSuccess { verified ->
                    if (verified) {
                        auth.uid?.let { cart.clear(it) }
                        _stage.value = CheckoutStage.Success(current.orderId, online = true)
                    } else {
                        orders.markPaymentFailed(current.orderId, "Signature verification failed")
                        _stage.value = CheckoutStage.Failure(
                            current.orderId,
                            "Payment could not be verified by the server. If money was deducted it will be refunded automatically.",
                        )
                    }
                }
                .onFailure { error ->
                    _stage.value = CheckoutStage.Failure(
                        current.orderId,
                        "Verification failed: ${error.message ?: "network error"}. Contact support with your order id.",
                    )
                }
        }
    }

    fun onPaymentFailure(message: String) {
        val current = _stage.value as? CheckoutStage.Razorpay
        viewModelScope.launch {
            current?.let {
                runCatching { orders.markPaymentFailed(it.orderId, message) }
            }
            _stage.value = CheckoutStage.Failure(current?.orderId, message)
        }
    }

    fun onPaymentDismissed() {
        val current = _stage.value as? CheckoutStage.Razorpay
        viewModelScope.launch {
            current?.let {
                runCatching { orders.cancelOrder(it.orderId, "Payment cancelled by customer") }
            }
            _stage.value = CheckoutStage.Failure(current?.orderId, "Payment cancelled. Your order was not confirmed.")
        }
    }

    fun cancelUnpaidOrder(orderId: String) {
        viewModelScope.launch {
            runCatching { orders.cancelOrder(orderId, "Cancelled after failed payment") }
            _stage.value = CheckoutStage.Failure(null, "Order cancelled. Your cart is unchanged.")
        }
    }

    fun resetStage() { _stage.value = CheckoutStage.Idle }
    fun clearMessage() { _message.value = null }
}

@Composable
fun CheckoutScreen(
    appViewModel: AppViewModel,
    onBack: () -> Unit,
    onOrderPlaced: (String) -> Unit,
    onManageAddresses: () -> Unit,
    onRequireLogin: () -> Unit,
) {
    val vm: CheckoutViewModel = viewModel(factory = vmFactory { CheckoutViewModel() })
    val items by appViewModel.cartItems.collectAsStateWithLifecycle()
    val user by appViewModel.user.collectAsStateWithLifecycle()
    val addresses by vm.addresses.collectAsStateWithLifecycle()
    val stage by vm.stage.collectAsStateWithLifecycle()
    val message by vm.message.collectAsStateWithLifecycle()

    var fullName by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var line1 by remember { mutableStateOf("") }
    var line2 by remember { mutableStateOf("") }
    var city by remember { mutableStateOf("") }
    var stateName by remember { mutableStateOf("") }
    var pincode by remember { mutableStateOf("") }
    var method by remember { mutableStateOf(PaymentMethod.COD) }
    var saveAddress by remember { mutableStateOf(true) }
    var prefilled by remember { mutableStateOf(false) }
    var validationError by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(addresses, prefilled) {
        if (!prefilled) {
            val default = addresses.firstOrNull { it.isDefault } ?: addresses.firstOrNull()
            if (default != null) {
                fullName = default.fullName
                phone = default.phone
                line1 = default.line1
                line2 = default.line2
                city = default.city
                stateName = default.state
                pincode = default.pincode
                prefilled = true
            }
        }
    }

    LaunchedEffect(stage) {
        if (stage is CheckoutStage.Success) {
            onOrderPlaced((stage as CheckoutStage.Success).orderId)
        }
    }

    val subtotal = items.sumOf { it.lineTotal }
    val shipping = StoreConfig.shippingFor(subtotal)
    val total = subtotal + shipping
    val placing = stage is CheckoutStage.Placing || stage is CheckoutStage.Verifying

    Column(Modifier.fillMaxSize().background(JbrColors.Background)) {
        Row(
            Modifier.fillMaxWidth().background(JbrColors.Navy).padding(horizontal = 6.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.Filled.ArrowBack, contentDescription = "Back", tint = Color.White)
            }
            Text("Checkout", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold)
        }

        if (user == null) {
            EmptyState(
                title = "Sign in to checkout",
                message = "Orders, addresses and payment history are linked to your account.",
                icon = Icons.Filled.ShoppingCart,
                actionLabel = "Sign in",
                onAction = onRequireLogin,
            )
            return@Column
        }

        if (items.isEmpty()) {
            EmptyState(
                title = "Nothing to check out",
                message = "Add products to your cart first.",
                icon = Icons.Filled.ShoppingCart,
                actionLabel = "Go back",
                onAction = onBack,
            )
            return@Column
        }

        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
        ) {
            item {
                CheckoutCard("Delivery details") {
                    if (addresses.isNotEmpty()) {
                        Text("Saved addresses", fontSize = 12.sp, color = JbrColors.Muted)
                        Spacer(Modifier.height(6.dp))
                        addresses.take(3).forEach { address ->
                            AddressRow(address) {
                                fullName = address.fullName
                                phone = address.phone
                                line1 = address.line1
                                line2 = address.line2
                                city = address.city
                                stateName = address.state
                                pincode = address.pincode
                                prefilled = true
                            }
                            Spacer(Modifier.height(6.dp))
                        }
                        TextButton(onClick = onManageAddresses) {
                            Text("Manage addresses", fontSize = 12.sp, color = JbrColors.Orange)
                        }
                    }
                    JbrTextField("Full name", fullName, { fullName = it })
                    Spacer(Modifier.height(8.dp))
                    JbrTextField("Mobile number", phone, { phone = it.filter { c -> c.isDigit() } }, keyboardType = KeyboardType.Phone)
                    Spacer(Modifier.height(8.dp))
                    JbrTextField("Address line 1", line1, { line1 = it }, placeholder = "House / street")
                    Spacer(Modifier.height(8.dp))
                    JbrTextField("Address line 2", line2, { line2 = it }, placeholder = "Area / landmark (optional)")
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        JbrTextField("City", city, { city = it }, modifier = Modifier.weight(1f))
                        JbrTextField("PIN code", pincode, { pincode = it.filter { c -> c.isDigit() } }, modifier = Modifier.weight(1f), keyboardType = KeyboardType.Number)
                    }
                    Spacer(Modifier.height(8.dp))
                    JbrTextField("State", stateName, { stateName = it })
                    Spacer(Modifier.height(4.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            Modifier
                                .size(20.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(if (saveAddress) JbrColors.Orange else JbrColors.Cream)
                                .clickable { saveAddress = !saveAddress },
                            contentAlignment = Alignment.Center,
                        ) { if (saveAddress) Text("\u2713", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold) }
                        Spacer(Modifier.width(8.dp))
                        Text("Save this address to my account", fontSize = 12.sp, color = JbrColors.Navy)
                    }
                }
            }

            item {
                Spacer(Modifier.height(12.dp))
                CheckoutCard("Order summary") {
                    items.forEach { item ->
                        Row(Modifier.fillMaxWidth().padding(vertical = 3.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(
                                "${item.title} \u00D7 ${item.qty}",
                                fontSize = 12.sp,
                                color = JbrColors.Muted,
                                modifier = Modifier.weight(1f),
                                maxLines = 1,
                            )
                            Text(Fmt.money(item.lineTotal), fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = JbrColors.Navy)
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    Box(Modifier.fillMaxWidth().height(1.dp).background(JbrColors.Line))
                    Spacer(Modifier.height(6.dp))
                    SummaryLine("Subtotal", Fmt.money(subtotal))
                    SummaryLine("Shipping", if (shipping == 0.0) "Free" else Fmt.money(shipping))
                    SummaryLine("Total payable", Fmt.money(total), bold = true)
                }
            }

            item {
                Spacer(Modifier.height(12.dp))
                CheckoutCard("Payment method") {
                    PaymentOption(
                        title = "Cash on Delivery",
                        subtitle = "Pay in cash when your order arrives",
                        selected = method == PaymentMethod.COD,
                    ) { method = PaymentMethod.COD }
                    Spacer(Modifier.height(8.dp))
                    PaymentOption(
                        title = "Razorpay",
                        subtitle = "UPI, cards, netbanking and wallets - verified on our server",
                        selected = method == PaymentMethod.RAZORPAY,
                    ) { method = PaymentMethod.RAZORPAY }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "Online payments are created and verified on the server. No card details are stored in the app.",
                        fontSize = 11.sp,
                        color = JbrColors.Muted,
                    )
                }
            }

            item {
                Spacer(Modifier.height(14.dp))
                if (validationError != null) {
                    Text(validationError!!, fontSize = 12.sp, color = JbrColors.Danger)
                    Spacer(Modifier.height(6.dp))
                }
                JbrButton(
                    if (method == PaymentMethod.COD) "Place order  \u00B7  ${Fmt.money(total)}" else "Pay ${Fmt.money(total)} securely",
                    onClick = {
                        validationError = when {
                            fullName.isBlank() -> "Enter the delivery name"
                            phone.length < 10 -> "Enter a valid 10-digit mobile number"
                            line1.isBlank() -> "Enter the delivery address"
                            city.isBlank() -> "Enter your city"
                            stateName.isBlank() -> "Enter your state"
                            pincode.length != 6 -> "Enter a valid 6-digit PIN code"
                            else -> null
                        }
                        if (validationError == null) {
                            vm.placeOrder(
                                items = items,
                                method = method,
                                address = Address(
                                    fullName = fullName,
                                    phone = phone,
                                    line1 = line1,
                                    line2 = line2,
                                    city = city,
                                    state = stateName,
                                    pincode = pincode,
                                    isDefault = saveAddress && addresses.isEmpty(),
                                ),
                                saveAddress = saveAddress,
                            )
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    loading = placing,
                    enabled = !placing,
                )
                Spacer(Modifier.height(18.dp))
            }
        }
    }

    when (val current = stage) {
        is CheckoutStage.Placing -> BusyDialog("Creating your order...")
        is CheckoutStage.Verifying -> BusyDialog("Verifying payment with the server...")
        is CheckoutStage.Razorpay -> RazorpayWebCheckout(
            keyId = current.keyId,
            razorpayOrderId = current.razorpayOrderId,
            amountPaise = current.amountPaise,
            customerName = fullName,
            customerEmail = user?.email ?: "",
            customerPhone = phone,
            localOrderId = current.orderId,
            onSuccess = { paymentId, _, signature -> vm.onPaymentSuccess(paymentId, signature) },
            onFailure = { vm.onPaymentFailure(it) },
            onDismiss = { vm.onPaymentDismissed() },
        )
        is CheckoutStage.Failure -> AlertDialog(
            onDismissRequest = { vm.resetStage() },
            icon = { Icon(Icons.Filled.ErrorOutline, contentDescription = null, tint = JbrColors.Danger) },
            title = { Text("Payment not completed", fontSize = 17.sp, fontWeight = FontWeight.Bold) },
            text = { Text(current.message, fontSize = 13.sp) },
            confirmButton = {
                if (current.orderId != null) {
                    TextButton(onClick = { vm.retryPayment(current.orderId) }) {
                        Text("Retry payment", color = JbrColors.Orange)
                    }
                } else {
                    TextButton(onClick = { vm.resetStage() }) { Text("OK", color = JbrColors.Orange) }
                }
            },
            dismissButton = {
                if (current.orderId != null) {
                    TextButton(onClick = { vm.cancelUnpaidOrder(current.orderId) }) {
                        Text("Cancel order", color = JbrColors.Muted)
                    }
                }
            },
        )
        else -> Unit
    }

    if (message != null) {
        Text(
            message.orEmpty(),
            fontSize = 12.sp,
            color = JbrColors.Danger,
            modifier = Modifier.padding(16.dp),
        )
    }
}

@Composable
private fun BusyDialog(text: String) {
    AlertDialog(
        onDismissRequest = { },
        confirmButton = { },
        text = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = JbrColors.Orange)
                Spacer(Modifier.width(12.dp))
                Text(text, fontSize = 13.sp)
            }
        },
    )
}

@Composable
private fun CheckoutCard(title: String, content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(Color.White)
            .padding(16.dp)
    ) {
        Text(title, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = JbrColors.Navy)
        Spacer(Modifier.height(10.dp))
        content()
    }
}

@Composable
private fun AddressRow(address: Address, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(JbrColors.Cream)
            .clickable { onClick() }
            .padding(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = JbrColors.Olive, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(8.dp))
        Column {
            Text("${address.label} - ${address.fullName}", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = JbrColors.Navy)
            Text(address.oneLine, fontSize = 11.sp, color = JbrColors.Muted, maxLines = 2)
        }
    }
}

@Composable
private fun PaymentOption(title: String, subtitle: String, selected: Boolean, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(if (selected) JbrColors.OrangeSoft else JbrColors.Cream)
            .clickable { onClick() }
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.size(18.dp).clip(CircleShape).background(if (selected) JbrColors.Orange else Color.White),
            contentAlignment = Alignment.Center,
        ) { if (selected) Box(Modifier.size(7.dp).clip(CircleShape).background(Color.White)) }
        Spacer(Modifier.width(10.dp))
        Column {
            Text(title, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = JbrColors.Navy)
            Text(subtitle, fontSize = 11.sp, color = JbrColors.Muted)
        }
    }
}

@Composable
private fun SummaryLine(label: String, value: String, bold: Boolean = false) {
    Row(Modifier.fillMaxWidth().padding(vertical = 2.dp), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, fontSize = if (bold) 14.sp else 12.sp, fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal, color = if (bold) JbrColors.Navy else JbrColors.Muted)
        Text(value, fontSize = if (bold) 15.sp else 12.sp, fontWeight = if (bold) FontWeight.ExtraBold else FontWeight.SemiBold, color = JbrColors.Navy)
    }
}
