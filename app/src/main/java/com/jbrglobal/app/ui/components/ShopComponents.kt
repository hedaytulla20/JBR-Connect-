package com.jbrglobal.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddShoppingCart
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jbrglobal.app.core.JbrColors
import com.jbrglobal.app.data.Category
import com.jbrglobal.app.data.CustomPage
import com.jbrglobal.app.data.FooterSettings
import com.jbrglobal.app.data.Product

@Composable
fun ProductCard(
    product: Product,
    onOpen: () -> Unit,
    onAddToCart: () -> Unit,
    onBuyNow: () -> Unit,
    onToggleWishlist: (() -> Unit)? = null,
    wishlisted: Boolean = false,
    modifier: Modifier = Modifier,
) {
    Card(
        modifier = modifier.fillMaxWidth().clickable { onOpen() },
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        border = androidx.compose.foundation.BorderStroke(1.dp, JbrColors.Line),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(140.dp)
                .background(Brush.linearGradient(listOf(Color(0xFFF6F2E9), Color(0xFFE9EDF1))))
        ) {
            ProductImage(
                url = product.primaryImage,
                modifier = Modifier.fillMaxWidth().height(140.dp),
                contentDescription = product.title,
            )
            if (product.featured) {
                Box(Modifier.padding(8.dp)) { Badge("FEATURED", JbrColors.Navy) }
            }
            if (!product.inStock) {
                Box(
                    Modifier.fillMaxWidth().height(140.dp).background(Color(0x66FFFFFF)),
                    contentAlignment = Alignment.Center,
                ) { Badge("OUT OF STOCK", JbrColors.Danger) }
            }
            if (onToggleWishlist != null) {
                Box(Modifier.align(Alignment.TopEnd).padding(6.dp)) {
                    Box(
                        Modifier.size(30.dp).clip(CircleShape).background(Color(0xF2FFFFFF)).clickable { onToggleWishlist() },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            if (wishlisted) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                            contentDescription = "Wishlist",
                            tint = if (wishlisted) JbrColors.Orange else JbrColors.Muted,
                            modifier = Modifier.size(17.dp),
                        )
                    }
                }
            }
        }
        Column(Modifier.padding(11.dp)) {
            if (product.categoryName.isNotBlank()) {
                Text(
                    product.categoryName.uppercase(),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = JbrColors.Muted,
                    maxLines = 1,
                )
            }
            Text(
                product.title,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = JbrColors.Navy,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                lineHeight = 18.sp,
                modifier = Modifier.padding(top = 2.dp),
            )
            Spacer(Modifier.height(5.dp))
            PriceRow(product)
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                JbrButton(
                    "Add",
                    onAddToCart,
                    modifier = Modifier.weight(1f),
                    enabled = product.inStock,
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 6.dp, vertical = 8.dp),
                )
                JbrButton(
                    "Buy",
                    onBuyNow,
                    modifier = Modifier.weight(1f),
                    style = JbrButtonStyle.Secondary,
                    enabled = product.inStock,
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 6.dp, vertical = 8.dp),
                )
            }
        }
    }
}

@Composable
fun CategoryChips(
    categories: List<Category>,
    selectedId: String,
    onSelect: (String) -> Unit,
    allLabel: String = "All",
) {
    LazyRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(vertical = 2.dp),
    ) {
        item {
            FilterChipJbr(allLabel, selectedId.isBlank(), { onSelect("") })
        }
        items(categories, key = { it.id }) { category ->
            FilterChipJbr(category.name, selectedId == category.id, { onSelect(category.id) })
        }
    }
}

@Composable
fun FilterChipJbr(text: String, selected: Boolean, onClick: () -> Unit) {
    Box(
        Modifier
            .clip(RoundedCornerShape(30.dp))
            .background(if (selected) JbrColors.Navy else Color.White)
            .border(1.dp, if (selected) JbrColors.Navy else JbrColors.Line, RoundedCornerShape(30.dp))
            .clickable { onClick() }
            .padding(horizontal = 14.dp, vertical = 8.dp)
    ) {
        Text(
            text,
            fontSize = 13.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = if (selected) Color.White else JbrColors.Muted,
        )
    }
}

/** The JBR GLOBAL footer from the demo: brand, all policy pages, direct contact. */
@Composable
fun FooterBlock(
    footer: FooterSettings,
    policyPages: List<CustomPage>,
    onOpenPage: (String) -> Unit,
    onContact: (String) -> Unit,
) {
    Column(
        Modifier
            .fillMaxWidth()
            .padding(top = 22.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(JbrColors.Navy)
            .padding(18.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(30.dp).clip(RoundedCornerShape(9.dp)).background(JbrColors.Orange),
                contentAlignment = Alignment.Center,
            ) { Icon(Icons.Filled.ShoppingBag, contentDescription = null, tint = Color.White, modifier = Modifier.size(17.dp)) }
            Spacer(Modifier.width(9.dp))
            Text(footer.brand, color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Black)
        }
        Spacer(Modifier.height(8.dp))
        Text(footer.tagline, color = Color(0xFFFFD0B5), fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
        Text(footer.description, color = Color(0xFFCBD3DE), fontSize = 12.sp, lineHeight = 18.sp)

        Spacer(Modifier.height(14.dp))
        Text("All ${policyPages.size} Policy Pages", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold)
        policyPages.forEachIndexed { index, page ->
            Text(
                "${index + 1}. ${page.title}",
                color = Color(0xFFD7DEE8),
                fontSize = 13.sp,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onOpenPage(page.slug) }
                    .padding(vertical = 7.dp),
            )
        }

        Spacer(Modifier.height(12.dp))
        Text("Direct Contact", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold)
        if (footer.phone.isNotBlank()) {
            ContactRow(Icons.Filled.Phone, footer.phone) { onContact("tel:${footer.phone.filter { c -> c.isDigit() || c == '+' }}") }
        }
        if (footer.email.isNotBlank()) {
            ContactRow(Icons.Filled.Email, footer.email) { onContact("mailto:${footer.email}") }
        }
        if (footer.location.isNotBlank()) {
            ContactRow(Icons.Filled.LocationOn, footer.location, null)
        }

        Spacer(Modifier.height(14.dp))
        Box(Modifier.fillMaxWidth().height(1.dp).background(Color(0x22FFFFFF)))
        Spacer(Modifier.height(10.dp))
        Text(
            footer.copyright,
            color = Color(0xFF9AA6B5),
            fontSize = 11.sp,
        )
    }
}

@Composable
private fun ContactRow(icon: androidx.compose.ui.graphics.vector.ImageVector, text: String, onClick: (() -> Unit)?) {
    Row(
        Modifier.fillMaxWidth().then(if (onClick != null) Modifier.clickable { onClick() } else Modifier).padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = null, tint = JbrColors.Orange, modifier = Modifier.size(14.dp))
        Spacer(Modifier.width(8.dp))
        Text(text, color = Color(0xFFD7DEE8), fontSize = 12.sp)
    }
}

@Composable
fun ZoomToolbar(
    zoom: Float,
    onZoomIn: () -> Unit,
    onZoomOut: () -> Unit,
    onReset: () -> Unit,
    onCopy: () -> Unit,
    onShare: () -> Unit,
) {
    Row(
        Modifier.fillMaxWidth().padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        JbrButton("A-", onZoomOut, style = JbrButtonStyle.Secondary, contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 10.dp, vertical = 8.dp))
        JbrButton("A+", onZoomIn, style = JbrButtonStyle.Secondary, contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 10.dp, vertical = 8.dp))
        JbrButton("${(zoom * 100).toInt()}%", onReset, style = JbrButtonStyle.Secondary, contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 8.dp, vertical = 8.dp))
        Box(Modifier.weight(1f))
        JbrButton("Copy link", onCopy, style = JbrButtonStyle.Secondary, contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 10.dp, vertical = 8.dp))
        JbrButton("Share", onShare, contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 10.dp, vertical = 8.dp))
    }
}

@Composable
fun DeliveryNote() {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(JbrColors.Cream).padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Filled.LocalShipping, contentDescription = null, tint = JbrColors.Olive, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
        Text(
            "Delivery charges are shown at checkout. Track every status change in My Orders.",
            fontSize = 12.sp,
            color = JbrColors.Navy,
        )
    }
}
