package com.jbrglobal.app.data

import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentSnapshot

/* ------------------------------- Catalogue ------------------------------- */

data class Category(
    val id: String = "",
    val name: String = "",
    val imageUrl: String = "",
    val order: Int = 0,
    val active: Boolean = true,
)

data class Product(
    val id: String = "",
    val title: String = "",
    val description: String = "",
    val price: Double = 0.0,
    val discountPrice: Double = 0.0,
    val categoryId: String = "",
    val categoryName: String = "",
    val images: List<String> = emptyList(),
    val stock: Int = 0,
    val featured: Boolean = false,
    val active: Boolean = true,
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null,
) {
    val hasDiscount: Boolean get() = discountPrice > 0.0 && discountPrice < price
    val effectivePrice: Double get() = if (hasDiscount) discountPrice else price
    val discountPercent: Int get() = if (hasDiscount) (((price - discountPrice) / price) * 100).toInt() else 0
    val inStock: Boolean get() = stock > 0
    val primaryImage: String? get() = images.firstOrNull { it.isNotBlank() }

    fun toMap(): Map<String, Any?> = mapOf(
        "title" to title,
        "description" to description,
        "price" to price,
        "discountPrice" to discountPrice,
        "categoryId" to categoryId,
        "categoryName" to categoryName,
        "images" to images,
        "stock" to stock,
        "featured" to featured,
        "active" to active,
        "updatedAt" to Timestamp.now(),
    )
}

fun DocumentSnapshot.toProduct(): Product {
    val d = data ?: emptyMap()
    @Suppress("UNCHECKED_CAST")
    val imgs = (d["images"] as? List<Any?>)?.mapNotNull { it?.toString() } ?: emptyList()
    return Product(
        id = id,
        title = d["title"] as? String ?: "",
        description = d["description"] as? String ?: "",
        price = (d["price"] as? Number)?.toDouble() ?: 0.0,
        discountPrice = (d["discountPrice"] as? Number)?.toDouble() ?: 0.0,
        categoryId = d["categoryId"] as? String ?: "",
        categoryName = d["categoryName"] as? String ?: "",
        images = imgs,
        stock = (d["stock"] as? Number)?.toInt() ?: 0,
        featured = d["featured"] as? Boolean ?: false,
        active = d["active"] as? Boolean ?: true,
        createdAt = d["createdAt"] as? Timestamp,
        updatedAt = d["updatedAt"] as? Timestamp,
    )
}

fun DocumentSnapshot.toCategory(): Category {
    val d = data ?: emptyMap()
    return Category(
        id = id,
        name = d["name"] as? String ?: "",
        imageUrl = d["imageUrl"] as? String ?: "",
        order = (d["order"] as? Number)?.toInt() ?: 0,
        active = d["active"] as? Boolean ?: true,
    )
}

/* --------------------------------- Users --------------------------------- */

data class UserProfile(
    val uid: String = "",
    val name: String = "",
    val email: String = "",
    val phone: String = "",
    val role: String = ROLE_CUSTOMER,
    val createdAt: Timestamp? = null,
) {
    val isAdmin: Boolean get() = role.equals(ROLE_ADMIN, ignoreCase = true)
}

const val ROLE_ADMIN = "admin"
const val ROLE_CUSTOMER = "customer"

fun DocumentSnapshot.toUserProfile(): UserProfile {
    val d = data ?: emptyMap()
    return UserProfile(
        uid = id,
        name = d["name"] as? String ?: "",
        email = d["email"] as? String ?: "",
        phone = d["phone"] as? String ?: "",
        role = d["role"] as? String ?: ROLE_CUSTOMER,
        createdAt = d["createdAt"] as? Timestamp,
    )
}

/* --------------------------------- Cart ---------------------------------- */

data class CartItem(
    val productId: String = "",
    val title: String = "",
    val price: Double = 0.0,
    val image: String = "",
    val qty: Int = 1,
    val stock: Int = 0,
    val categoryName: String = "",
) {
    val lineTotal: Double get() = price * qty
}

fun DocumentSnapshot.toCartItem(): CartItem {
    val d = data ?: emptyMap()
    return CartItem(
        productId = id,
        title = d["title"] as? String ?: "",
        price = (d["price"] as? Number)?.toDouble() ?: 0.0,
        image = d["image"] as? String ?: "",
        qty = (d["qty"] as? Number)?.toInt() ?: 1,
        stock = (d["stock"] as? Number)?.toInt() ?: 0,
        categoryName = d["categoryName"] as? String ?: "",
    )
}

/* -------------------------------- Address -------------------------------- */

data class Address(
    val id: String = "",
    val label: String = "Home",
    val fullName: String = "",
    val phone: String = "",
    val line1: String = "",
    val line2: String = "",
    val city: String = "",
    val state: String = "",
    val pincode: String = "",
    val isDefault: Boolean = false,
) {
    val oneLine: String
        get() = listOf(line1, line2, city, state, pincode)
            .filter { it.isNotBlank() }.joinToString(", ")

    fun toMap(): Map<String, Any?> = mapOf(
        "label" to label,
        "fullName" to fullName,
        "phone" to phone,
        "line1" to line1,
        "line2" to line2,
        "city" to city,
        "state" to state,
        "pincode" to pincode,
        "isDefault" to isDefault,
    )
}

fun DocumentSnapshot.toAddress(): Address {
    val d = data ?: emptyMap()
    return Address(
        id = id,
        label = d["label"] as? String ?: "Home",
        fullName = d["fullName"] as? String ?: "",
        phone = d["phone"] as? String ?: "",
        line1 = d["line1"] as? String ?: "",
        line2 = d["line2"] as? String ?: "",
        city = d["city"] as? String ?: "",
        state = d["state"] as? String ?: "",
        pincode = d["pincode"] as? String ?: "",
        isDefault = d["isDefault"] as? Boolean ?: false,
    )
}

/* --------------------------------- Orders -------------------------------- */

data class OrderItem(
    val productId: String = "",
    val title: String = "",
    val price: Double = 0.0,
    val qty: Int = 1,
    val image: String = "",
) {
    val lineTotal: Double get() = price * qty
}

object OrderStatus {
    const val PLACED = "PLACED"
    const val CONFIRMED = "CONFIRMED"
    const val PACKED = "PACKED"
    const val SHIPPED = "SHIPPED"
    const val OUT_FOR_DELIVERY = "OUT_FOR_DELIVERY"
    const val DELIVERED = "DELIVERED"
    const val CANCELLED = "CANCELLED"

    val flow = listOf(PLACED, CONFIRMED, PACKED, SHIPPED, OUT_FOR_DELIVERY, DELIVERED)
    val all = flow + CANCELLED

    fun label(status: String): String = when (status) {
        PLACED -> "Order placed"
        CONFIRMED -> "Confirmed"
        PACKED -> "Packed"
        SHIPPED -> "Shipped"
        OUT_FOR_DELIVERY -> "Out for delivery"
        DELIVERED -> "Delivered"
        CANCELLED -> "Cancelled"
        else -> status
    }

    fun step(status: String): Int = flow.indexOf(status).coerceAtLeast(0)
}

object PaymentMethod {
    const val COD = "COD"
    const val RAZORPAY = "RAZORPAY"
    fun label(m: String) = if (m == RAZORPAY) "Razorpay (UPI / Card / Netbanking)" else "Cash on Delivery"
}

object PaymentStatus {
    const val PENDING = "PENDING"
    const val PAID = "PAID"
    const val FAILED = "FAILED"
    const val REFUNDED = "REFUNDED"
}

data class StatusEvent(
    val status: String = "",
    val at: Timestamp? = null,
    val note: String = "",
)

data class Order(
    val id: String = "",
    val userId: String = "",
    val customerName: String = "",
    val email: String = "",
    val phone: String = "",
    val items: List<OrderItem> = emptyList(),
    val subtotal: Double = 0.0,
    val shipping: Double = 0.0,
    val total: Double = 0.0,
    val status: String = OrderStatus.PLACED,
    val paymentMethod: String = PaymentMethod.COD,
    val paymentStatus: String = PaymentStatus.PENDING,
    val razorpayOrderId: String = "",
    val razorpayPaymentId: String = "",
    val address: Address = Address(),
    val trackingNote: String = "",
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null,
    val statusHistory: List<StatusEvent> = emptyList(),
) {
    val itemCount: Int get() = items.sumOf { it.qty }
    val isPaid: Boolean get() = paymentStatus == PaymentStatus.PAID
}

fun DocumentSnapshot.toOrder(): Order {
    val d = data ?: emptyMap()
    @Suppress("UNCHECKED_CAST")
    val rawItems = d["items"] as? List<Map<String, Any?>> ?: emptyList()
    val items = rawItems.map {
        OrderItem(
            productId = it["productId"] as? String ?: "",
            title = it["title"] as? String ?: "",
            price = (it["price"] as? Number)?.toDouble() ?: 0.0,
            qty = (it["qty"] as? Number)?.toInt() ?: 1,
            image = it["image"] as? String ?: "",
        )
    }
    val rawAddr = d["address"] as? Map<String, Any?> ?: emptyMap()
    val address = Address(
        fullName = rawAddr["fullName"] as? String ?: "",
        phone = rawAddr["phone"] as? String ?: "",
        line1 = rawAddr["line1"] as? String ?: "",
        line2 = rawAddr["line2"] as? String ?: "",
        city = rawAddr["city"] as? String ?: "",
        state = rawAddr["state"] as? String ?: "",
        pincode = rawAddr["pincode"] as? String ?: "",
        label = rawAddr["label"] as? String ?: "Home",
    )
    @Suppress("UNCHECKED_CAST")
    val rawHistory = d["statusHistory"] as? List<Map<String, Any?>> ?: emptyList()
    val history = rawHistory.map {
        StatusEvent(
            status = it["status"] as? String ?: "",
            at = it["at"] as? Timestamp,
            note = it["note"] as? String ?: "",
        )
    }
    return Order(
        id = id,
        userId = d["userId"] as? String ?: "",
        customerName = d["customerName"] as? String ?: address.fullName,
        email = d["email"] as? String ?: "",
        phone = d["phone"] as? String ?: address.phone,
        items = items,
        subtotal = (d["subtotal"] as? Number)?.toDouble() ?: 0.0,
        shipping = (d["shipping"] as? Number)?.toDouble() ?: 0.0,
        total = (d["total"] as? Number)?.toDouble() ?: 0.0,
        status = d["status"] as? String ?: OrderStatus.PLACED,
        paymentMethod = d["paymentMethod"] as? String ?: PaymentMethod.COD,
        paymentStatus = d["paymentStatus"] as? String ?: PaymentStatus.PENDING,
        razorpayOrderId = d["razorpayOrderId"] as? String ?: "",
        razorpayPaymentId = d["razorpayPaymentId"] as? String ?: "",
        address = address,
        trackingNote = d["trackingNote"] as? String ?: "",
        createdAt = d["createdAt"] as? Timestamp,
        updatedAt = d["updatedAt"] as? Timestamp,
        statusHistory = history,
    )
}

/* --------------------------------- Pages --------------------------------- */

object SectionType {
    const val HEADING = "heading"
    const val TEXT = "text"
    const val IMAGE = "image"
    const val BULLETS = "bullets"
}

data class PageSection(
    val type: String = SectionType.TEXT,
    val title: String = "",
    val body: String = "",
    val imageUrl: String = "",
)

data class CustomPage(
    val id: String = "",
    val slug: String = "",
    val title: String = "",
    val subtitle: String = "",
    val sections: List<PageSection> = emptyList(),
    val published: Boolean = true,
    val isPolicy: Boolean = false,
    val showInFooter: Boolean = true,
    val order: Int = 0,
    val updatedAt: Timestamp? = null,
) {
    fun toMap(): Map<String, Any?> = mapOf(
        "slug" to slug,
        "title" to title,
        "subtitle" to subtitle,
        "sections" to sections.map {
            mapOf("type" to it.type, "title" to it.title, "body" to it.body, "imageUrl" to it.imageUrl)
        },
        "published" to published,
        "isPolicy" to isPolicy,
        "showInFooter" to showInFooter,
        "order" to order,
        "updatedAt" to Timestamp.now(),
    )
}

fun DocumentSnapshot.toCustomPage(): CustomPage {
    val d = data ?: emptyMap()
    @Suppress("UNCHECKED_CAST")
    val rawSections = d["sections"] as? List<Map<String, Any?>> ?: emptyList()
    return CustomPage(
        id = id,
        slug = d["slug"] as? String ?: id,
        title = d["title"] as? String ?: "",
        subtitle = d["subtitle"] as? String ?: "",
        sections = rawSections.map {
            PageSection(
                type = it["type"] as? String ?: SectionType.TEXT,
                title = it["title"] as? String ?: "",
                body = it["body"] as? String ?: "",
                imageUrl = it["imageUrl"] as? String ?: "",
            )
        },
        published = d["published"] as? Boolean ?: true,
        isPolicy = d["isPolicy"] as? Boolean ?: false,
        showInFooter = d["showInFooter"] as? Boolean ?: true,
        order = (d["order"] as? Number)?.toInt() ?: 0,
        updatedAt = d["updatedAt"] as? Timestamp,
    )
}

data class FooterSettings(
    val brand: String = "JBR GLOBAL",
    val tagline: String = "Everything You Need. One Platform.",
    val description: String = "Premium multi-category marketplace with simple shopping and convenient order tracking.",
    val phone: String = "",
    val email: String = "",
    val location: String = "",
    val copyright: String = "",
) {
    fun toMap(): Map<String, Any?> = mapOf(
        "brand" to brand,
        "tagline" to tagline,
        "description" to description,
        "phone" to phone,
        "email" to email,
        "location" to location,
        "copyright" to copyright,
    )
}
