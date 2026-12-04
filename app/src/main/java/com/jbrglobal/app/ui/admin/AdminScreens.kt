package com.jbrglobal.app.ui.admin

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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Article
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.jbrglobal.app.core.Fmt
import com.jbrglobal.app.core.JbrColors
import com.jbrglobal.app.core.ServiceLocator
import com.jbrglobal.app.data.Category
import com.jbrglobal.app.data.FooterSettings
import com.jbrglobal.app.data.Order
import com.jbrglobal.app.data.OrderStatus
import com.jbrglobal.app.data.Product
import com.jbrglobal.app.data.UserProfile
import com.jbrglobal.app.ui.AppViewModel
import com.jbrglobal.app.ui.components.AdminTile
import com.jbrglobal.app.ui.components.EmptyState
import com.jbrglobal.app.ui.components.ErrorBox
import com.jbrglobal.app.ui.components.JbrButton
import com.jbrglobal.app.ui.components.JbrButtonStyle
import com.jbrglobal.app.ui.components.JbrTextField
import com.jbrglobal.app.ui.components.LoadingBox
import com.jbrglobal.app.ui.components.ProductImage
import com.jbrglobal.app.ui.components.StatTile
import com.jbrglobal.app.ui.components.vmFactory
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

@Composable
fun AdminTopBar(title: String, onBack: () -> Unit, trailing: (@Composable () -> Unit)? = null) {
    Row(
        Modifier.fillMaxWidth().background(JbrColors.Navy).padding(horizontal = 6.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = onBack) { Icon(Icons.Filled.ArrowBack, contentDescription = "Back", tint = Color.White) }
        Text(title, color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
        trailing?.invoke()
    }
}

/* ------------------------------- dashboard ------------------------------- */

class AdminDashboardViewModel : ViewModel() {
    private val catalog = ServiceLocator.catalog
    private val orders = ServiceLocator.orders
    private val users = ServiceLocator.users
    private val _products = MutableStateFlow<List<Product>>(emptyList())
    val products = _products.asStateFlow()
    private val _categories = MutableStateFlow<List<Category>>(emptyList())
    val categories = _categories.asStateFlow()
    private val _orders = MutableStateFlow<List<Order>>(emptyList())
    val allOrders = _orders.asStateFlow()
    private val _customers = MutableStateFlow<List<UserProfile>>(emptyList())
    val customers = _customers.asStateFlow()

    init {
        viewModelScope.launch { runCatching { catalog.allProducts().collect { _products.value = it } } }
        viewModelScope.launch { runCatching { catalog.allCategories().collect { _categories.value = it } } }
        viewModelScope.launch { runCatching { orders.allOrders().collect { _orders.value = it } } }
        viewModelScope.launch { runCatching { users.customers().collect { _customers.value = it } } }
    }
}

@Composable
fun AdminDashboardScreen(
    appViewModel: AppViewModel,
    onBack: () -> Unit,
    onOpenProducts: () -> Unit,
    onOpenCategories: () -> Unit,
    onOpenOrders: () -> Unit,
    onOpenCustomers: () -> Unit,
    onOpenPages: () -> Unit,
    onOpenFooter: () -> Unit,
) {
    val vm: AdminDashboardViewModel = viewModel(factory = vmFactory { AdminDashboardViewModel() })
    val products by vm.products.collectAsStateWithLifecycle()
    val categories by vm.categories.collectAsStateWithLifecycle()
    val orders by vm.allOrders.collectAsStateWithLifecycle()
    val customers by vm.customers.collectAsStateWithLifecycle()
    val isAdmin by appViewModel.isAdmin.collectAsStateWithLifecycle()
    val profile by appViewModel.profile.collectAsStateWithLifecycle()

    val revenue = orders.filter { it.status != OrderStatus.CANCELLED }.sumOf { it.total }
    val pending = orders.count { it.status !in listOf(OrderStatus.DELIVERED, OrderStatus.CANCELLED) }

    Column(Modifier.fillMaxSize().background(JbrColors.Background)) {
        AdminTopBar("Admin Dashboard", onBack)

        if (!isAdmin) {
            EmptyState(
                title = "Admin access required",
                message = "Signed in as ${profile?.email ?: "guest"}. Ask the store owner to set role = admin on this account in Firestore (users/{uid}).",
                icon = Icons.Filled.Settings,
                actionLabel = "Go back",
                onAction = onBack,
            )
            return@Column
        }

        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp)) {
            Column(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(JbrColors.Navy).padding(16.dp)
            ) {
                Text(
                    "JBR GLOBAL \u2022 CONTROL CENTRE",
                    color = Color(0xFFFFD0B5),
                    fontSize = 9.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 1.2.sp,
                )
                Text("Everything in one place", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Black)
                Text(
                    "Catalogue, orders, customers and customer-facing pages - all synced to Firestore in real time.",
                    color = Color(0xFFCBD3DE),
                    fontSize = 12.sp,
                )
            }

            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatTile("Products", "${products.size}", Modifier.weight(1f))
                StatTile("Categories", "${categories.size}", Modifier.weight(1f))
            }
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatTile("Orders", "${orders.size}", Modifier.weight(1f))
                StatTile("Open orders", "$pending", Modifier.weight(1f))
            }
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatTile("Revenue", Fmt.money(revenue), Modifier.weight(1f))
                StatTile("Customers", "${customers.size}", Modifier.weight(1f))
            }

            Spacer(Modifier.height(16.dp))
            Text("Manage", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = JbrColors.Navy)
            Spacer(Modifier.height(8.dp))
            AdminTile("Products", "Add, edit, stock, images, featured", Icons.Filled.Inventory2, onOpenProducts)
            Spacer(Modifier.height(8.dp))
            AdminTile("Categories", "Create and reorder categories", Icons.Filled.Category, onOpenCategories)
            Spacer(Modifier.height(8.dp))
            AdminTile("Orders", "Status, payment and delivery info", Icons.Filled.ReceiptLong, onOpenOrders)
            Spacer(Modifier.height(8.dp))
            AdminTile("Customers", "Registered accounts and roles", Icons.Filled.People, onOpenCustomers)
            Spacer(Modifier.height(8.dp))
            AdminTile("Pages", "Policy and custom pages, publish control", Icons.Filled.Article, onOpenPages)
            Spacer(Modifier.height(8.dp))
            AdminTile("Footer & contact", "Brand text, phone, email, location", Icons.Filled.Settings, onOpenFooter)
            Spacer(Modifier.height(24.dp))
        }
    }
}

/* -------------------------------- products ------------------------------- */

class AdminProductsViewModel : ViewModel() {
    private val catalog = ServiceLocator.catalog
    private val _products = MutableStateFlow<List<Product>?>(null)
    val products = _products.asStateFlow()
    private val _message = MutableStateFlow<String?>(null)
    val message = _message.asStateFlow()

    init {
        viewModelScope.launch { runCatching { catalog.allProducts().collect { _products.value = it } } }
    }

    fun toggleActive(product: Product) {
        viewModelScope.launch {
            runCatching { catalog.setProductActive(product.id, !product.active) }
                .onFailure { _message.value = it.message }
        }
    }

    fun toggleFeatured(product: Product) {
        viewModelScope.launch {
            runCatching { catalog.setProductFeatured(product.id, !product.featured) }
                .onFailure { _message.value = it.message }
        }
    }

    fun delete(product: Product) {
        viewModelScope.launch {
            runCatching { catalog.deleteProduct(product.id) }
                .onSuccess { _message.value = "Product deleted" }
                .onFailure { _message.value = it.message }
        }
    }

    fun clearMessage() { _message.value = null }
}

@Composable
fun AdminProductsScreen(onBack: () -> Unit, onEditProduct: (String?) -> Unit) {
    val vm: AdminProductsViewModel = viewModel(factory = vmFactory { AdminProductsViewModel() })
    val products by vm.products.collectAsStateWithLifecycle()
    val message by vm.message.collectAsStateWithLifecycle()
    var query by remember { mutableStateOf("") }
    var deleteTarget by remember { mutableStateOf<Product?>(null) }

    Scaffold(
        containerColor = JbrColors.Background,
        topBar = { AdminTopBar("Products", onBack) },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { onEditProduct(null) },
                containerColor = JbrColors.Orange,
                contentColor = Color.White,
            ) { Icon(Icons.Filled.Add, contentDescription = "Add product") }
        },
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            Box(Modifier.padding(16.dp)) {
                JbrTextField("Search products", query, { query = it }, placeholder = "Title or category")
            }
            if (message != null) {
                Text(message.orEmpty(), fontSize = 12.sp, color = JbrColors.Olive, modifier = Modifier.padding(horizontal = 16.dp))
            }
            when {
                products == null -> LoadingBox("Loading products")
                products.orEmpty().isEmpty() -> EmptyState(
                    title = "No products yet",
                    message = "Add your first product with the + button.",
                    icon = Icons.Filled.Inventory2,
                )
                else -> LazyColumn(
                    Modifier.fillMaxSize(),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                ) {
                    items(
                        products.orEmpty().filter {
                            query.isBlank() || it.title.contains(query, true) || it.categoryName.contains(query, true)
                        },
                        key = { it.id },
                    ) { product ->
                        Row(
                            Modifier.fillMaxWidth().padding(vertical = 5.dp).clip(RoundedCornerShape(14.dp))
                                .background(Color.White).padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            ProductImage(
                                url = product.primaryImage,
                                modifier = Modifier.size(56.dp).clip(RoundedCornerShape(10.dp)),
                            )
                            Spacer(Modifier.width(10.dp))
                            Column(Modifier.weight(1f)) {
                                Text(product.title, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = JbrColors.Navy, maxLines = 2)
                                Text(
                                    "${Fmt.money(product.effectivePrice)} \u00B7 stock ${product.stock}",
                                    fontSize = 11.sp,
                                    color = JbrColors.Muted,
                                )
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Switch(
                                        checked = product.active,
                                        onCheckedChange = { vm.toggleActive(product) },
                                        colors = SwitchDefaults.colors(checkedTrackColor = JbrColors.Green),
                                        modifier = Modifier.height(22.dp),
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(if (product.active) "Active" else "Hidden", fontSize = 10.sp, color = JbrColors.Muted)
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        if (product.featured) "Featured" else "Not featured",
                                        fontSize = 10.sp,
                                        color = JbrColors.OrangeDark,
                                        modifier = Modifier.clickable { vm.toggleFeatured(product) },
                                    )
                                }
                            }
                            IconButton(onClick = { onEditProduct(product.id) }) {
                                Icon(Icons.Filled.Edit, contentDescription = "Edit", tint = JbrColors.Navy, modifier = Modifier.size(18.dp))
                            }
                            IconButton(onClick = { deleteTarget = product }) {
                                Icon(Icons.Filled.Delete, contentDescription = "Delete", tint = JbrColors.Danger, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                    item { Spacer(Modifier.height(80.dp)) }
                }
            }
        }
    }

    if (deleteTarget != null) {
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            title = { Text("Delete product?", fontSize = 16.sp, fontWeight = FontWeight.Bold) },
            text = { Text("${deleteTarget?.title} will be removed from the customer app.", fontSize = 13.sp) },
            confirmButton = {
                TextButton(onClick = { deleteTarget?.let { vm.delete(it) }; deleteTarget = null }) {
                    Text("Delete", color = JbrColors.Danger)
                }
            },
            dismissButton = { TextButton(onClick = { deleteTarget = null }) { Text("Cancel", color = JbrColors.Muted) } },
        )
    }
}

/* ------------------------------- categories ------------------------------ */

class AdminCategoriesViewModel : ViewModel() {
    private val catalog = ServiceLocator.catalog
    private val _categories = MutableStateFlow<List<Category>>(emptyList())
    val categories = _categories.asStateFlow()
    private val _message = MutableStateFlow<String?>(null)
    val message = _message.asStateFlow()

    init {
        viewModelScope.launch { runCatching { catalog.allCategories().collect { _categories.value = it } } }
    }

    fun save(category: Category, onDone: () -> Unit) {
        viewModelScope.launch {
            runCatching { catalog.saveCategory(category) }
                .onSuccess { onDone() }
                .onFailure { _message.value = it.message }
        }
    }

    fun delete(id: String) {
        viewModelScope.launch { runCatching { catalog.deleteCategory(id) } }
    }
}

@Composable
fun AdminCategoriesScreen(onBack: () -> Unit) {
    val vm: AdminCategoriesViewModel = viewModel(factory = vmFactory { AdminCategoriesViewModel() })
    val categories by vm.categories.collectAsStateWithLifecycle()
    var editing by remember { mutableStateOf<Category?>(null) }
    var showForm by remember { mutableStateOf(false) }
    var name by remember { mutableStateOf("") }

    Scaffold(
        containerColor = JbrColors.Background,
        topBar = { AdminTopBar("Categories", onBack) },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { editing = null; name = ""; showForm = true },
                containerColor = JbrColors.Orange,
                contentColor = Color.White,
            ) { Icon(Icons.Filled.Add, contentDescription = "Add category") }
        },
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).padding(16.dp)) {
            if (categories.isEmpty()) {
                EmptyState(
                    title = "No categories",
                    message = "Create categories like Grocery, Fashion or Electronics.",
                    icon = Icons.Filled.Category,
                )
            }
            categories.forEach { category ->
                Row(
                    Modifier.fillMaxWidth().padding(vertical = 4.dp).clip(RoundedCornerShape(12.dp))
                        .background(Color.White).padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(category.name, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = JbrColors.Navy)
                        Text(
                            "order ${category.order} \u00B7 ${if (category.active) "visible" else "hidden"}",
                            fontSize = 11.sp,
                            color = JbrColors.Muted,
                        )
                    }
                    IconButton(onClick = { editing = category; name = category.name; showForm = true }) {
                        Icon(Icons.Filled.Edit, contentDescription = "Edit", tint = JbrColors.Navy, modifier = Modifier.size(17.dp))
                    }
                    IconButton(onClick = { vm.delete(category.id) }) {
                        Icon(Icons.Filled.Delete, contentDescription = "Delete", tint = JbrColors.Danger, modifier = Modifier.size(17.dp))
                    }
                }
            }
        }
    }

    if (showForm) {
        var order by remember { mutableStateOf(editing?.order?.toString() ?: "${categories.size}") }
        var active by remember { mutableStateOf(editing?.active ?: true) }
        AlertDialog(
            onDismissRequest = { showForm = false },
            title = { Text(if (editing == null) "New category" else "Edit category", fontSize = 16.sp, fontWeight = FontWeight.Bold) },
            text = {
                Column {
                    JbrTextField("Category name", name, { name = it }, placeholder = "e.g. Home & Living")
                    Spacer(Modifier.height(8.dp))
                    JbrTextField("Display order", order, { order = it.filter { c -> c.isDigit() } }, keyboardType = androidx.compose.ui.text.input.KeyboardType.Number)
                    Spacer(Modifier.height(8.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Switch(checked = active, onCheckedChange = { active = it })
                        Spacer(Modifier.width(8.dp))
                        Text("Visible in customer app", fontSize = 12.sp)
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    if (name.isBlank()) return@TextButton
                    vm.save(
                        Category(
                            id = editing?.id.orEmpty(),
                            name = name.trim(),
                            imageUrl = editing?.imageUrl.orEmpty(),
                            order = order.toIntOrNull() ?: categories.size,
                            active = active,
                        )
                    ) { showForm = false }
                }) { Text("Save", color = JbrColors.Orange) }
            },
            dismissButton = { TextButton(onClick = { showForm = false }) { Text("Cancel", color = JbrColors.Muted) } },
        )
    }
}

/* -------------------------------- customers ------------------------------ */

@Composable
fun AdminCustomersScreen(onBack: () -> Unit) {
    val vm: AdminDashboardViewModel = viewModel(factory = vmFactory { AdminDashboardViewModel() })
    val customers by vm.customers.collectAsStateWithLifecycle()

    Column(Modifier.fillMaxSize().background(JbrColors.Background)) {
        AdminTopBar("Customers", onBack)
        if (customers.isEmpty()) {
            EmptyState(
                title = "No customers yet",
                message = "Accounts created in the app appear here.",
                icon = Icons.Filled.People,
            )
            return@Column
        }
        LazyColumn(contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp)) {
            items(customers, key = { it.uid }) { customer ->
                Row(
                    Modifier.fillMaxWidth().padding(vertical = 4.dp).clip(RoundedCornerShape(12.dp))
                        .background(Color.White).padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        Modifier.size(36.dp).clip(RoundedCornerShape(11.dp)).background(JbrColors.Cream),
                        contentAlignment = Alignment.Center,
                    ) { Text(customer.name.take(1).uppercase().ifBlank { "?" }, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = JbrColors.OrangeDark) }
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text(customer.name.ifBlank { "Unnamed customer" }, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = JbrColors.Navy)
                        Text(customer.email, fontSize = 11.sp, color = JbrColors.Muted)
                        if (customer.phone.isNotBlank()) Text(customer.phone, fontSize = 11.sp, color = JbrColors.Muted)
                    }
                    Text(
                        customer.role.uppercase(),
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (customer.isAdmin) JbrColors.OrangeDark else JbrColors.Muted,
                    )
                }
            }
        }
    }
}

/* --------------------------------- footer -------------------------------- */

class AdminFooterViewModel : ViewModel() {
    private val pages = ServiceLocator.pages
    private val _footer = MutableStateFlow<FooterSettings?>(null)
    val footer = _footer.asStateFlow()
    private val _message = MutableStateFlow<String?>(null)
    val message = _message.asStateFlow()
    private val _installing = MutableStateFlow(false)
    val installing = _installing.asStateFlow()

    init {
        viewModelScope.launch { runCatching { pages.footer().collect { _footer.value = it } } }
    }

    fun save(footer: FooterSettings) {
        viewModelScope.launch {
            runCatching { pages.saveFooter(footer) }
                .onSuccess { _message.value = "Footer updated" }
                .onFailure { _message.value = it.message }
        }
    }

    fun installPolicies() {
        viewModelScope.launch {
            _installing.value = true
            runCatching { pages.installDefaultPolicies() }
                .onSuccess { created ->
                    _message.value = if (created == 0) "All 6 policy pages already exist"
                    else "$created policy page(s) created - edit them in Pages"
                }
                .onFailure { _message.value = it.message }
            _installing.value = false
        }
    }
}

@Composable
fun AdminFooterScreen(onBack: () -> Unit) {
    val vm: AdminFooterViewModel = viewModel(factory = vmFactory { AdminFooterViewModel() })
    val footer by vm.footer.collectAsStateWithLifecycle()
    val message by vm.message.collectAsStateWithLifecycle()
    val installing by vm.installing.collectAsStateWithLifecycle()

    var brand by remember { mutableStateOf("") }
    var tagline by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var location by remember { mutableStateOf("") }
    var copyright by remember { mutableStateOf("") }
    var loaded by remember { mutableStateOf(false) }

    LaunchedEffect(footer) {
        if (!loaded && footer != null) {
            val f = footer!!
            brand = f.brand
            tagline = f.tagline
            description = f.description
            phone = f.phone
            email = f.email
            location = f.location
            copyright = f.copyright
            loaded = true
        }
    }

    Column(Modifier.fillMaxSize().background(JbrColors.Background)) {
        AdminTopBar("Footer & contact", onBack)
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp)) {
            Text(
                "These values appear in the footer of the customer app, including the six policy links.",
                fontSize = 12.sp,
                color = JbrColors.Muted,
            )
            Spacer(Modifier.height(12.dp))
            JbrTextField("Brand name", brand, { brand = it })
            Spacer(Modifier.height(8.dp))
            JbrTextField("Tagline", tagline, { tagline = it })
            Spacer(Modifier.height(8.dp))
            JbrTextField("Description", description, { description = it }, singleLine = false, minLines = 2)
            Spacer(Modifier.height(8.dp))
            JbrTextField("Phone", phone, { phone = it })
            Spacer(Modifier.height(8.dp))
            JbrTextField("Email", email, { email = it })
            Spacer(Modifier.height(8.dp))
            JbrTextField("Location", location, { location = it })
            Spacer(Modifier.height(8.dp))
            JbrTextField("Copyright line", copyright, { copyright = it })
            Spacer(Modifier.height(14.dp))
            JbrButton(
                "Save footer",
                onClick = {
                    vm.save(
                        FooterSettings(
                            brand = brand.ifBlank { "JBR GLOBAL" },
                            tagline = tagline,
                            description = description,
                            phone = phone,
                            email = email,
                            location = location,
                            copyright = copyright,
                        )
                    )
                },
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(10.dp))
            JbrButton(
                "Install 6 policy pages",
                onClick = { vm.installPolicies() },
                modifier = Modifier.fillMaxWidth(),
                style = JbrButtonStyle.Secondary,
                loading = installing,
            )
            Text(
                "Creates About Us, Contact Us, Privacy Policy, Terms & Conditions, Return & Cancellation and Shipping & Delivery if they are missing. Existing pages are never overwritten.",
                fontSize = 11.sp,
                color = JbrColors.Muted,
                modifier = Modifier.padding(top = 6.dp),
            )
            if (message != null) {
                Spacer(Modifier.height(8.dp))
                Text(message.orEmpty(), fontSize = 12.sp, color = JbrColors.Olive)
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}
