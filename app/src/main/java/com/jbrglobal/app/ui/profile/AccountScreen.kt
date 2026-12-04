package com.jbrglobal.app.ui.profile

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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Logout
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.jbrglobal.app.core.JbrColors
import com.jbrglobal.app.core.ServiceLocator
import com.jbrglobal.app.data.Address
import com.jbrglobal.app.data.CustomPage
import com.jbrglobal.app.data.FooterSettings
import com.jbrglobal.app.ui.AppViewModel
import com.jbrglobal.app.ui.components.EmptyState
import com.jbrglobal.app.ui.components.FooterBlock
import com.jbrglobal.app.ui.components.JbrButton
import com.jbrglobal.app.ui.components.JbrButtonStyle
import com.jbrglobal.app.ui.components.JbrScaffold
import com.jbrglobal.app.ui.components.JbrTextField
import com.jbrglobal.app.ui.components.ScreenTitle
import com.jbrglobal.app.ui.components.Tabs
import com.jbrglobal.app.ui.components.vmFactory
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class AccountViewModel : ViewModel() {
    private val pageRepo = ServiceLocator.pages
    private val _footer = MutableStateFlow<FooterSettings?>(null)
    val footer = _footer.asStateFlow()
    private val _pages = MutableStateFlow<List<CustomPage>>(emptyList())
    val pages = _pages.asStateFlow()

    init {
        viewModelScope.launch { runCatching { pageRepo.footer().collect { _footer.value = it } } }
        viewModelScope.launch {
            runCatching {
                pageRepo.publishedPages().collect { list -> _pages.value = list.filter { it.showInFooter } }
            }
        }
    }
}

@Composable
fun AccountScreen(
    appViewModel: AppViewModel,
    onOpenOrders: () -> Unit,
    onOpenAddresses: () -> Unit,
    onOpenWishlist: () -> Unit,
    onOpenPage: (String) -> Unit,
    onOpenPages: () -> Unit,
    onOpenAdmin: () -> Unit,
    onSignedOut: () -> Unit,
    onRequireLogin: () -> Unit,
    onOpenCart: () -> Unit = {},
) {
    val vm: AccountViewModel = viewModel(factory = vmFactory { AccountViewModel() })
    val footer by vm.footer.collectAsStateWithLifecycle()
    val pages by vm.pages.collectAsStateWithLifecycle()
    val user by appViewModel.user.collectAsStateWithLifecycle()
    val profile by appViewModel.profile.collectAsStateWithLifecycle()
    val isAdmin by appViewModel.isAdmin.collectAsStateWithLifecycle()
    val cartCount by appViewModel.cartCount.collectAsStateWithLifecycle()
    var showSignOut by remember { mutableStateOf(false) }
    var showEditProfile by remember { mutableStateOf(false) }
    var editName by remember { mutableStateOf("") }
    var editPhone by remember { mutableStateOf("") }
    val scope = androidx.compose.runtime.rememberCoroutineScope()

    JbrScaffold(
        cartCount = cartCount,
        selectedTab = Tabs.ACCOUNT,
        isAdmin = isAdmin,
        onTab = { tab ->
            when (tab) {
                Tabs.WISHLIST -> onOpenWishlist()
                Tabs.CART -> onOpenCart()
                Tabs.HOME, Tabs.SEARCH, Tabs.ACCOUNT -> Unit
            }
        },
        onOpenCart = onOpenCart,
    ) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
        ) {
            ScreenTitle("My Account", if (user == null) "Browsing as guest" else "Manage your profile, orders and addresses.")

            Column(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(JbrColors.Navy).padding(16.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier.size(44.dp).clip(CircleShape).background(JbrColors.Orange),
                        contentAlignment = Alignment.Center,
                    ) { Icon(Icons.Filled.Person, contentDescription = null, tint = Color.White) }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            profile?.name?.takeIf { it.isNotBlank() } ?: "Guest customer",
                            color = Color.White,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            profile?.email ?: "Sign in to shop and track orders",
                            color = Color(0xFFCBD3DE),
                            fontSize = 12.sp,
                        )
                    }
                    if (isAdmin) {
                        Box(Modifier.clip(RoundedCornerShape(20.dp)).background(JbrColors.Orange).padding(horizontal = 8.dp, vertical = 3.dp)) {
                            Text("ADMIN", color = Color.White, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
                if (user == null) {
                    JbrButton("Sign in / Register", onRequireLogin, modifier = Modifier.fillMaxWidth())
                } else {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        JbrButton(
                            "Edit profile",
                            onClick = {
                                editName = profile?.name.orEmpty()
                                editPhone = profile?.phone.orEmpty()
                                showEditProfile = true
                            },
                            modifier = Modifier.weight(1f),
                            style = JbrButtonStyle.Secondary,
                        )
                        JbrButton(
                            "Sign out",
                            onClick = { showSignOut = true },
                            modifier = Modifier.weight(1f),
                            style = JbrButtonStyle.Secondary,
                            icon = Icons.Filled.Logout,
                        )
                    }
                }
            }

            Spacer(Modifier.height(14.dp))
            Text("My shopping", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = JbrColors.Navy)
            Spacer(Modifier.height(8.dp))
            AccountRow(Icons.Filled.Inventory2, "My Orders", "Order history and live tracking", onOpenOrders)
            AccountRow(Icons.Filled.FavoriteBorder, "Wishlist", "Products you saved", onOpenWishlist)
            AccountRow(Icons.Filled.LocationOn, "Delivery Addresses", "Add or edit delivery addresses", onOpenAddresses)

            if (isAdmin) {
                Spacer(Modifier.height(14.dp))
                Text("Store management", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = JbrColors.Navy)
                Spacer(Modifier.height(8.dp))
                AccountRow(Icons.Filled.AdminPanelSettings, "Admin Dashboard", "Products, orders, pages, footer", onOpenAdmin)
            }

            Spacer(Modifier.height(14.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Pages", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = JbrColors.Navy)
                TextButton(onClick = onOpenPages) { Text("See all", fontSize = 12.sp, color = JbrColors.Orange) }
            }
            if (pages.isEmpty()) {
                Text("Published pages appear here once an admin creates them.", fontSize = 12.sp, color = JbrColors.Muted)
            } else {
                pages.forEach { page ->
                    Row(
                        Modifier.fillMaxWidth().clickable { onOpenPage(page.slug) }.padding(vertical = 9.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(page.title, fontSize = 13.sp, color = JbrColors.Navy)
                        Text("/${page.slug}", fontSize = 11.sp, color = JbrColors.Muted)
                    }
                }
            }

            Spacer(Modifier.height(16.dp))
            FooterBlock(
                footer = footer ?: FooterSettings(),
                policyPages = pages.filter { it.isPolicy },
                onOpenPage = onOpenPage,
                onContact = { },
            )
            Spacer(Modifier.height(24.dp))
        }
    }

    if (showSignOut) {
        AlertDialog(
            onDismissRequest = { showSignOut = false },
            title = { Text("Sign out?", fontSize = 16.sp, fontWeight = FontWeight.Bold) },
            text = { Text("Your cart and wishlist stay saved to your account.", fontSize = 13.sp) },
            confirmButton = {
                TextButton(onClick = {
                    showSignOut = false
                    ServiceLocator.auth.signOut()
                    onSignedOut()
                }) { Text("Sign out", color = JbrColors.Danger) }
            },
            dismissButton = { TextButton(onClick = { showSignOut = false }) { Text("Cancel", color = JbrColors.Muted) } },
        )
    }

    if (showEditProfile) {
        AlertDialog(
            onDismissRequest = { showEditProfile = false },
            title = { Text("Edit profile", fontSize = 16.sp, fontWeight = FontWeight.Bold) },
            text = {
                Column {
                    JbrTextField("Name", editName, { editName = it })
                    Spacer(Modifier.height(8.dp))
                    JbrTextField("Phone", editPhone, { editPhone = it.filter { c -> c.isDigit() } }, keyboardType = KeyboardType.Phone)
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val uid = user?.uid
                    if (uid != null) {
                        scope.launch {
                            runCatching {
                                ServiceLocator.users.updateProfile(uid, mapOf("name" to editName, "phone" to editPhone))
                            }
                        }
                    }
                    showEditProfile = false
                }) { Text("Save", color = JbrColors.Orange) }
            },
            dismissButton = { TextButton(onClick = { showEditProfile = false }) { Text("Cancel", color = JbrColors.Muted) } },
        )
    }
}

@Composable
private fun AccountRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(Color.White)
            .clickable { onClick() }
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.size(34.dp).clip(RoundedCornerShape(10.dp)).background(JbrColors.Cream),
            contentAlignment = Alignment.Center,
        ) { Icon(icon, contentDescription = null, tint = JbrColors.OrangeDark, modifier = Modifier.size(17.dp)) }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(title, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = JbrColors.Navy)
            Text(subtitle, fontSize = 11.sp, color = JbrColors.Muted)
        }
        Text("\u203A", fontSize = 18.sp, color = JbrColors.Muted)
    }
}

class AddressViewModel : ViewModel() {
    private val users = ServiceLocator.users
    private val auth = ServiceLocator.auth
    private val _addresses = MutableStateFlow<List<Address>>(emptyList())
    val addresses = _addresses.asStateFlow()
    private val _message = MutableStateFlow<String?>(null)
    val message = _message.asStateFlow()

    init {
        val uid = auth.uid
        if (uid != null) {
            viewModelScope.launch { runCatching { users.addresses(uid).collect { _addresses.value = it } } }
        }
    }

    fun save(address: Address) {
        val uid = auth.uid ?: return
        viewModelScope.launch {
            runCatching { users.saveAddress(uid, address) }
                .onSuccess { _message.value = "Address saved" }
                .onFailure { _message.value = it.message }
        }
    }

    fun delete(id: String) {
        val uid = auth.uid ?: return
        viewModelScope.launch { runCatching { users.deleteAddress(uid, id) } }
    }

    fun clearMessage() { _message.value = null }
}

@Composable
fun AddressScreen(appViewModel: AppViewModel, onBack: () -> Unit) {
    val vm: AddressViewModel = viewModel(factory = vmFactory { AddressViewModel() })
    val addresses by vm.addresses.collectAsStateWithLifecycle()
    val message by vm.message.collectAsStateWithLifecycle()
    val user by appViewModel.user.collectAsStateWithLifecycle()

    var editing by remember { mutableStateOf<Address?>(null) }
    var showForm by remember { mutableStateOf(false) }

    Column(Modifier.fillMaxSize().background(JbrColors.Background)) {
        Row(
            Modifier.fillMaxWidth().background(JbrColors.Navy).padding(horizontal = 6.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            androidx.compose.material3.IconButton(onClick = onBack) {
                Icon(Icons.Filled.ArrowBack, contentDescription = "Back", tint = Color.White)
            }
            Text("Delivery addresses", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold)
        }

        if (user == null) {
            EmptyState(
                title = "Sign in to manage addresses",
                message = "Saved addresses make checkout faster.",
                icon = Icons.Filled.LocationOn,
                actionLabel = "Go back",
                onAction = onBack,
            )
            return@Column
        }

        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp)) {
            if (addresses.isEmpty()) {
                Text("No saved addresses yet.", fontSize = 13.sp, color = JbrColors.Muted)
                Spacer(Modifier.height(10.dp))
            }
            addresses.forEach { address ->
                Column(
                    Modifier.fillMaxWidth().padding(vertical = 5.dp).clip(RoundedCornerShape(14.dp))
                        .background(Color.White).padding(14.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("${address.label} \u00B7 ${address.fullName}", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = JbrColors.Navy, modifier = Modifier.weight(1f))
                        if (address.isDefault) {
                            Text("DEFAULT", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = JbrColors.Green)
                        }
                    }
                    Text(address.oneLine, fontSize = 12.sp, color = JbrColors.Muted)
                    Text(address.phone, fontSize = 12.sp, color = JbrColors.Muted)
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        JbrButton("Edit", onClick = { editing = address; showForm = true }, style = JbrButtonStyle.Secondary)
                        JbrButton("Delete", onClick = { vm.delete(address.id) }, style = JbrButtonStyle.Secondary)
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
            JbrButton("Add new address", onClick = { editing = null; showForm = true }, modifier = Modifier.fillMaxWidth())
            if (message != null) {
                Spacer(Modifier.height(8.dp))
                Text(message.orEmpty(), fontSize = 12.sp, color = JbrColors.Olive)
            }
        }
    }

    if (showForm) {
        AddressFormDialog(
            initial = editing,
            onDismiss = { showForm = false },
            onSave = { address -> vm.save(address); showForm = false },
        )
    }
}

@Composable
private fun AddressFormDialog(initial: Address?, onDismiss: () -> Unit, onSave: (Address) -> Unit) {
    var label by remember { mutableStateOf(initial?.label ?: "Home") }
    var fullName by remember { mutableStateOf(initial?.fullName.orEmpty()) }
    var phone by remember { mutableStateOf(initial?.phone.orEmpty()) }
    var line1 by remember { mutableStateOf(initial?.line1.orEmpty()) }
    var line2 by remember { mutableStateOf(initial?.line2.orEmpty()) }
    var city by remember { mutableStateOf(initial?.city.orEmpty()) }
    var stateName by remember { mutableStateOf(initial?.state.orEmpty()) }
    var pincode by remember { mutableStateOf(initial?.pincode.orEmpty()) }
    var isDefault by remember { mutableStateOf(initial?.isDefault ?: false) }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Add address" else "Edit address", fontSize = 16.sp, fontWeight = FontWeight.Bold) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                JbrTextField("Label (Home / Office)", label, { label = it })
                Spacer(Modifier.height(6.dp))
                JbrTextField("Full name", fullName, { fullName = it })
                Spacer(Modifier.height(6.dp))
                JbrTextField("Mobile number", phone, { phone = it.filter { c -> c.isDigit() } }, keyboardType = KeyboardType.Phone)
                Spacer(Modifier.height(6.dp))
                JbrTextField("Address line 1", line1, { line1 = it })
                Spacer(Modifier.height(6.dp))
                JbrTextField("Address line 2", line2, { line2 = it })
                Spacer(Modifier.height(6.dp))
                JbrTextField("City", city, { city = it })
                Spacer(Modifier.height(6.dp))
                JbrTextField("State", stateName, { stateName = it })
                Spacer(Modifier.height(6.dp))
                JbrTextField("PIN code", pincode, { pincode = it.filter { c -> c.isDigit() } }, keyboardType = KeyboardType.Number)
                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier.size(20.dp).clip(RoundedCornerShape(6.dp))
                            .background(if (isDefault) JbrColors.Orange else JbrColors.Cream)
                            .clickable { isDefault = !isDefault },
                        contentAlignment = Alignment.Center,
                    ) { if (isDefault) Text("\u2713", color = Color.White, fontSize = 12.sp) }
                    Spacer(Modifier.width(8.dp))
                    Text("Set as default address", fontSize = 12.sp, color = JbrColors.Navy)
                }
                if (error != null) {
                    Spacer(Modifier.height(6.dp))
                    Text(error!!, fontSize = 11.sp, color = JbrColors.Danger)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                error = when {
                    fullName.isBlank() -> "Enter the name"
                    phone.length < 10 -> "Enter a valid mobile number"
                    line1.isBlank() -> "Enter the address"
                    city.isBlank() -> "Enter the city"
                    pincode.length != 6 -> "Enter a valid PIN code"
                    else -> null
                }
                if (error == null) {
                    onSave(
                        Address(
                            id = initial?.id.orEmpty(),
                            label = label.ifBlank { "Home" },
                            fullName = fullName,
                            phone = phone,
                            line1 = line1,
                            line2 = line2,
                            city = city,
                            state = stateName,
                            pincode = pincode,
                            isDefault = isDefault,
                        )
                    )
                }
            }) { Text("Save", color = JbrColors.Orange) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel", color = JbrColors.Muted) } },
    )
}
