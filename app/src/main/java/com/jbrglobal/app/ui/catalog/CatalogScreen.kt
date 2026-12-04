package com.jbrglobal.app.ui.catalog

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.horizontalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
import com.jbrglobal.app.data.Category
import com.jbrglobal.app.data.Product
import com.jbrglobal.app.ui.components.CategoryChips
import com.jbrglobal.app.ui.components.EmptyState
import com.jbrglobal.app.ui.components.FilterChipJbr
import com.jbrglobal.app.ui.components.JbrScaffold
import com.jbrglobal.app.ui.components.JbrTextField
import com.jbrglobal.app.ui.components.LoadingBox
import com.jbrglobal.app.ui.components.ProductCard
import com.jbrglobal.app.ui.components.Tabs
import com.jbrglobal.app.ui.components.vmFactory
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

enum class SortOption(val label: String) {
    NEWEST("Newest"),
    PRICE_LOW("Price: low to high"),
    PRICE_HIGH("Price: high to low"),
    DISCOUNT("Biggest discount"),
}

class CatalogViewModel : ViewModel() {
    private val catalog = ServiceLocator.catalog
    private val _products = MutableStateFlow<List<Product>?>(null)
    val products = _products.asStateFlow()
    private val _categories = MutableStateFlow<List<Category>>(emptyList())
    val categories = _categories.asStateFlow()

    init {
        viewModelScope.launch { catalog.activeProducts().collect { _products.value = it } }
        viewModelScope.launch { catalog.activeCategories().collect { _categories.value = it } }
    }
}

@Composable
fun CatalogScreen(
    cartCount: Int,
    onBack: () -> Unit,
    onOpenProduct: (String) -> Unit,
    onOpenCart: () -> Unit,
    onRequireLogin: () -> Unit,
    onAddToCart: (Product) -> Unit,
    onBuyNow: (Product) -> Unit,
) {
    val vm: CatalogViewModel = viewModel(factory = vmFactory { CatalogViewModel() })
    val productsState by vm.products.collectAsStateWithLifecycle()
    val categories by vm.categories.collectAsStateWithLifecycle()

    var query by remember { mutableStateOf("") }
    var categoryId by remember { mutableStateOf("") }
    var sort by remember { mutableStateOf(SortOption.NEWEST) }
    var inStockOnly by remember { mutableStateOf(false) }
    var minPrice by remember { mutableStateOf("") }
    var maxPrice by remember { mutableStateOf("") }

    val results = remember(productsState, query, categoryId, sort, inStockOnly, minPrice, maxPrice) {
        val min = minPrice.toDoubleOrNull()
        val max = maxPrice.toDoubleOrNull()
        productsState.orEmpty()
            .filter { categoryId.isBlank() || it.categoryId == categoryId }
            .filter { !inStockOnly || it.inStock }
            .filter { min == null || it.effectivePrice >= min }
            .filter { max == null || it.effectivePrice <= max }
            .filter {
                query.isBlank() ||
                    it.title.contains(query, true) ||
                    it.description.contains(query, true) ||
                    it.categoryName.contains(query, true)
            }
            .let { list ->
                when (sort) {
                    SortOption.NEWEST -> list
                    SortOption.PRICE_LOW -> list.sortedBy { it.effectivePrice }
                    SortOption.PRICE_HIGH -> list.sortedByDescending { it.effectivePrice }
                    SortOption.DISCOUNT -> list.sortedByDescending { it.discountPercent }
                }
            }
    }

    JbrScaffold(
        cartCount = cartCount,
        selectedTab = Tabs.SEARCH,
        showTopBar = true,
        onTab = { tab ->
            when (tab) {
                Tabs.SEARCH -> Unit
                Tabs.CART -> onOpenCart()
                Tabs.HOME, Tabs.WISHLIST, Tabs.ACCOUNT -> onBack()
            }
        },
        onOpenCart = onOpenCart,
        onOpenAccount = onBack,
    ) { padding ->
        LazyColumn(
            Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp),
        ) {
            item {
                Text("Search products", fontSize = 22.sp, fontWeight = FontWeight.ExtraBold, color = JbrColors.Navy)
                Spacer(Modifier.height(10.dp))
                JbrTextField(
                    label = "Search",
                    value = query,
                    onValueChange = { query = it },
                    placeholder = "Product name or category",
                    keyboardType = KeyboardType.Text,
                    trailingIcon = {
                        androidx.compose.material3.Icon(
                            Icons.Filled.Search,
                            contentDescription = null,
                            tint = JbrColors.Muted,
                        )
                    },
                )
                Spacer(Modifier.height(12.dp))
                CategoryChips(categories, categoryId, { categoryId = it })
                Spacer(Modifier.height(10.dp))
                Row(
                    Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    SortOption.entries.forEach { option ->
                        FilterChipJbr(option.label, sort == option) { sort = option }
                    }
                    FilterChipJbr("In stock only", inStockOnly) { inStockOnly = !inStockOnly }
                }
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    JbrTextField(
                        "Min price",
                        minPrice,
                        { minPrice = it.filter { c -> c.isDigit() } },
                        modifier = Modifier.weight(1f),
                        keyboardType = KeyboardType.Number,
                        prefix = "\u20B9",
                    )
                    JbrTextField(
                        "Max price",
                        maxPrice,
                        { maxPrice = it.filter { c -> c.isDigit() } },
                        modifier = Modifier.weight(1f),
                        keyboardType = KeyboardType.Number,
                        prefix = "\u20B9",
                    )
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    if (productsState == null) "Loading catalogue..." else "${results.size} product(s) found",
                    fontSize = 12.sp,
                    color = JbrColors.Muted,
                )
            }

            when {
                productsState == null -> item { LoadingBox() }
                results.isEmpty() -> item {
                    EmptyState(
                        title = "No matching products",
                        message = "Try a different keyword, category or price range.",
                        icon = Icons.Filled.Search,
                    )
                }
                else -> items(results.chunked(2)) { row ->
                    Row(
                        Modifier.fillMaxWidth().padding(vertical = 5.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        row.forEach { product ->
                            ProductCard(
                                product = product,
                                onOpen = { onOpenProduct(product.id) },
                                onAddToCart = { onAddToCart(product) },
                                onBuyNow = { onBuyNow(product) },
                                modifier = Modifier.weight(1f),
                            )
                        }
                        if (row.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
            }
        }
    }
}
