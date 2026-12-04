package com.jbrglobal.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jbrglobal.app.core.JbrColors

object Tabs {
    const val HOME = 0
    const val SEARCH = 1
    const val CART = 2
    const val WISHLIST = 3
    const val ACCOUNT = 4
}

@Composable
fun BrandTopBar(
    cartCount: Int,
    onOpenCart: () -> Unit,
    onOpenAccount: () -> Unit,
    isAdmin: Boolean = false,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .background(JbrColors.Navy)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.size(30.dp).clip(RoundedCornerShape(9.dp)).background(JbrColors.Orange),
            contentAlignment = Alignment.Center,
        ) { Icon(Icons.Filled.ShoppingBag, contentDescription = null, tint = Color.White, modifier = Modifier.size(17.dp)) }
        Spacer(Modifier.width(9.dp))
        Column(Modifier.weight(1f)) {
            Text("JBR GLOBAL", color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.Black, letterSpacing = 0.3.sp)
            if (isAdmin) Text("ADMIN", color = Color(0xFFFFD0B5), fontSize = 9.sp, fontWeight = FontWeight.Bold)
        }
        Row(
            Modifier
                .clip(RoundedCornerShape(30.dp))
                .background(Color(0x1AFFFFFF))
                .clickable { onOpenCart() }
                .padding(horizontal = 12.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.Filled.ShoppingCart, contentDescription = "Cart", tint = Color.White, modifier = Modifier.size(15.dp))
            Spacer(Modifier.width(5.dp))
            Text("Cart", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.width(5.dp))
            Box(
                Modifier.clip(CircleShape).background(JbrColors.Orange).padding(horizontal = 6.dp, vertical = 1.dp)
            ) { Text("$cartCount", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold) }
        }
        Spacer(Modifier.width(8.dp))
        Box(
            Modifier.size(32.dp).clip(CircleShape).background(Color(0x1AFFFFFF)).clickable { onOpenAccount() },
            contentAlignment = Alignment.Center,
        ) { Icon(Icons.Filled.Person, contentDescription = "Account", tint = Color.White, modifier = Modifier.size(17.dp)) }
    }
}

@Composable
fun JbrBottomBar(selectedTab: Int, onTab: (Int) -> Unit) {
    val items = listOf(
        Triple(Tabs.HOME, "Home", Icons.Filled.Home),
        Triple(Tabs.SEARCH, "Search", Icons.Filled.Search),
        Triple(Tabs.CART, "Cart", Icons.Filled.ShoppingCart),
        Triple(Tabs.WISHLIST, "Wishlist", Icons.Filled.FavoriteBorder),
        Triple(Tabs.ACCOUNT, "Account", Icons.Filled.Person),
    )
    Row(
        Modifier
            .fillMaxWidth()
            .background(Color.White)
            .padding(vertical = 7.dp, horizontal = 4.dp),
        horizontalArrangement = Arrangement.SpaceAround,
    ) {
        items.forEach { (index, label, icon) ->
            val active = index == selectedTab
            Column(
                Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (active) JbrColors.OrangeSoft else Color.Transparent)
                    .clickable { onTab(index) }
                    .padding(horizontal = 12.dp, vertical = 5.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Icon(
                    icon,
                    contentDescription = label,
                    tint = if (active) JbrColors.OrangeDark else JbrColors.Muted,
                    modifier = Modifier.size(19.dp),
                )
                Text(
                    label,
                    fontSize = 10.sp,
                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                    color = if (active) JbrColors.OrangeDark else JbrColors.Muted,
                )
            }
        }
    }
}

@Composable
fun JbrScaffold(
    cartCount: Int,
    selectedTab: Int,
    onTab: (Int) -> Unit,
    isAdmin: Boolean = false,
    onOpenCart: () -> Unit = { onTab(Tabs.CART) },
    onOpenAccount: () -> Unit = { onTab(Tabs.ACCOUNT) },
    showTopBar: Boolean = true,
    showBottomBar: Boolean = true,
    content: @Composable (PaddingValues) -> Unit,
) {
    Scaffold(
        containerColor = JbrColors.Background,
        topBar = { if (showTopBar) BrandTopBar(cartCount, onOpenCart, onOpenAccount, isAdmin) },
        bottomBar = { if (showBottomBar) JbrBottomBar(selectedTab, onTab) },
    ) { padding ->
        content(padding)
    }
}

@Composable
fun ContentColumn(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Column(modifier.fillMaxWidth().padding(horizontal = 16.dp)) { content() }
}

@Composable
fun StatTile(label: String, value: String, modifier: Modifier = Modifier) {
    Column(
        modifier
            .clip(RoundedCornerShape(14.dp))
            .background(Color.White)
            .padding(12.dp),
    ) {
        Text(value, fontSize = 20.sp, fontWeight = FontWeight.Black, color = JbrColors.Navy, maxLines = 1)
        Text(label, fontSize = 11.sp, color = JbrColors.Muted)
    }
}

@Composable
fun AdminTile(title: String, subtitle: String, icon: ImageVector, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(Color.White)
            .clickable { onClick() }
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.size(38.dp).clip(RoundedCornerShape(11.dp)).background(JbrColors.OrangeSoft),
            contentAlignment = Alignment.Center,
        ) { Icon(icon, contentDescription = null, tint = JbrColors.OrangeDark, modifier = Modifier.size(19.dp)) }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(title, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = JbrColors.Navy)
            Text(subtitle, fontSize = 11.sp, color = JbrColors.Muted)
        }
        Text("›", fontSize = 20.sp, color = JbrColors.Muted)
    }
}
