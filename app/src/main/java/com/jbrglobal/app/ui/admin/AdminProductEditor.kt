package com.jbrglobal.app.ui.admin

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Switch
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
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
import com.jbrglobal.app.ui.components.FilterChipJbr
import com.jbrglobal.app.ui.components.JbrButton
import com.jbrglobal.app.ui.components.JbrButtonStyle
import com.jbrglobal.app.ui.components.JbrTextField
import com.jbrglobal.app.ui.components.ProductImage
import com.jbrglobal.app.ui.components.vmFactory
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class AdminProductEditorViewModel(private val productId: String?) : ViewModel() {
    private val catalog = ServiceLocator.catalog
    private val storage = ServiceLocator.storage
    private val _categories = MutableStateFlow<List<Category>>(emptyList())
    val categories = _categories.asStateFlow()
    private val _saved = MutableStateFlow(false)
    val saved = _saved.asStateFlow()
    private val _message = MutableStateFlow<String?>(null)
    val message = _message.asStateFlow()
    private val _uploading = MutableStateFlow(false)
    val uploading = _uploading.asStateFlow()

    init {
        viewModelScope.launch { runCatching { catalog.allCategories().collect { _categories.value = it } } }
    }

    fun uploadImages(context: android.content.Context, uris: List<android.net.Uri>, onUploaded: (List<String>) -> Unit) {
        if (uris.isEmpty()) return
        viewModelScope.launch {
            _uploading.value = true
            val urls = mutableListOf<String>()
            runCatching {
                uris.forEach { uri -> urls += storage.uploadImage(context, uri, "products") }
            }
                .onSuccess { onUploaded(urls) }
                .onFailure { _message.value = it.message ?: "Upload failed" }
            _uploading.value = false
        }
    }

    fun save(product: Product) {
        if (product.title.isBlank()) { _message.value = "Enter a product title"; return }
        if (product.price <= 0) { _message.value = "Enter a valid price"; return }
        viewModelScope.launch {
            runCatching { catalog.saveProduct(product) }
                .onSuccess { _saved.value = true }
                .onFailure { _message.value = it.message ?: "Could not save product" }
        }
    }

    fun clearMessage() { _message.value = null }
}

@Composable
fun AdminProductEditorScreen(productId: String?, onBack: () -> Unit) {
    val vm: AdminProductEditorViewModel = viewModel(
        key = "product_editor_${productId ?: "new"}",
        factory = vmFactory { AdminProductEditorViewModel(productId) },
    )
    val categories by vm.categories.collectAsStateWithLifecycle()
    val saved by vm.saved.collectAsStateWithLifecycle()
    val message by vm.message.collectAsStateWithLifecycle()
    val uploading by vm.uploading.collectAsStateWithLifecycle()
    val context = LocalContext.current

    var title by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var price by remember { mutableStateOf("") }
    var discountPrice by remember { mutableStateOf("") }
    var stock by remember { mutableStateOf("") }
    var categoryId by remember { mutableStateOf("") }
    var featured by remember { mutableStateOf(false) }
    var active by remember { mutableStateOf(true) }
    var images by remember { mutableStateOf<List<String>>(emptyList()) }
    var loaded by remember { mutableStateOf(productId == null) }

    LaunchedEffect(productId) {
        if (productId != null && !loaded) {
            ServiceLocator.catalog.product(productId).collect { product ->
                if (product != null && !loaded) {
                    title = product.title
                    description = product.description
                    price = product.price.takeIf { it > 0 }?.let { formatPlain(it) } ?: ""
                    discountPrice = product.discountPrice.takeIf { it > 0 }?.let { formatPlain(it) } ?: ""
                    stock = "${product.stock}"
                    categoryId = product.categoryId
                    featured = product.featured
                    active = product.active
                    images = product.images
                    loaded = true
                }
            }
        }
    }

    LaunchedEffect(saved) { if (saved) onBack() }

    val picker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickMultipleVisualMedia(6)
    ) { uris ->
        vm.uploadImages(context, uris) { uploaded -> images = images + uploaded }
    }

    Column(Modifier.fillMaxSize().background(JbrColors.Background)) {
        AdminTopBar(if (productId == null) "New product" else "Edit product", onBack)
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp)) {

            Text("Product images", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = JbrColors.Navy)
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                images.take(4).forEach { url ->
                    Box {
                        ProductImage(
                            url = url,
                            modifier = Modifier.size(72.dp).clip(RoundedCornerShape(10.dp)),
                        )
                        Box(
                            Modifier.align(Alignment.TopEnd).size(20.dp).clip(RoundedCornerShape(10.dp))
                                .background(Color(0xCC111827))
                                .clickable { images = images - url },
                            contentAlignment = Alignment.Center,
                        ) { Icon(Icons.Filled.Close, contentDescription = "Remove", tint = Color.White, modifier = Modifier.size(12.dp)) }
                    }
                }
                Box(
                    Modifier.size(72.dp).clip(RoundedCornerShape(10.dp)).background(Color.White)
                        .clickable(enabled = !uploading) {
                            picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    if (uploading) CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = JbrColors.Orange)
                    else Icon(Icons.Filled.AddPhotoAlternate, contentDescription = "Add image", tint = JbrColors.Muted)
                }
            }
            Text(
                "Upload up to 6 images (max 8 MB each). Images go to Firebase Storage.",
                fontSize = 11.sp,
                color = JbrColors.Muted,
                modifier = Modifier.padding(top = 4.dp),
            )

            Spacer(Modifier.height(14.dp))
            JbrTextField("Product title", title, { title = it }, placeholder = "e.g. Premium Basmati Rice")
            Spacer(Modifier.height(8.dp))
            JbrTextField(
                "Description",
                description,
                { description = it },
                placeholder = "Write the product details",
                singleLine = false,
                minLines = 4,
            )
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                JbrTextField(
                    "Price (INR)",
                    price,
                    { price = it.filter { c -> c.isDigit() || c == '.' } },
                    modifier = Modifier.weight(1f),
                    keyboardType = KeyboardType.Number,
                    prefix = "\u20B9",
                )
                JbrTextField(
                    "Discount price",
                    discountPrice,
                    { discountPrice = it.filter { c -> c.isDigit() || c == '.' } },
                    modifier = Modifier.weight(1f),
                    keyboardType = KeyboardType.Number,
                    prefix = "\u20B9",
                )
            }
            Spacer(Modifier.height(8.dp))
            JbrTextField(
                "Stock quantity",
                stock,
                { stock = it.filter { c -> c.isDigit() } },
                keyboardType = KeyboardType.Number,
            )

            Spacer(Modifier.height(12.dp))
            Text("Category", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = JbrColors.Navy)
            Spacer(Modifier.height(6.dp))
            if (categories.isEmpty()) {
                Text("Create a category first (Admin > Categories).", fontSize = 12.sp, color = JbrColors.Muted)
            } else {
                Column {
                    categories.chunked(3).forEach { row ->
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(vertical = 3.dp)) {
                            row.forEach { category ->
                                FilterChipJbr(category.name, categoryId == category.id) { categoryId = category.id }
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(12.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Switch(checked = featured, onCheckedChange = { featured = it })
                Spacer(Modifier.width(8.dp))
                Text("Featured on home screen", fontSize = 13.sp, color = JbrColors.Navy)
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Switch(checked = active, onCheckedChange = { active = it })
                Spacer(Modifier.width(8.dp))
                Text("Visible in customer app", fontSize = 13.sp, color = JbrColors.Navy)
            }

            if (message != null) {
                Spacer(Modifier.height(8.dp))
                Text(message.orEmpty(), fontSize = 12.sp, color = JbrColors.Danger)
            }

            Spacer(Modifier.height(16.dp))
            JbrButton(
                if (productId == null) "Publish product" else "Save changes",
                onClick = {
                    val category = categories.firstOrNull { it.id == categoryId }
                    vm.save(
                        Product(
                            id = productId.orEmpty(),
                            title = title.trim(),
                            description = description.trim(),
                            price = price.toDoubleOrNull() ?: 0.0,
                            discountPrice = discountPrice.toDoubleOrNull() ?: 0.0,
                            categoryId = categoryId,
                            categoryName = category?.name.orEmpty(),
                            images = images,
                            stock = stock.toIntOrNull() ?: 0,
                            featured = featured,
                            active = active,
                        )
                    )
                },
                modifier = Modifier.fillMaxWidth(),
                loading = uploading,
            )
            Spacer(Modifier.height(10.dp))
            JbrButton(
                "Cancel",
                onClick = onBack,
                modifier = Modifier.fillMaxWidth(),
                style = JbrButtonStyle.Secondary,
            )
            Spacer(Modifier.height(28.dp))
        }
    }
}

private fun formatPlain(value: Double): String =
    if (value % 1.0 == 0.0) value.toLong().toString() else value.toString()
