package com.jbrglobal.app.data

import com.google.firebase.Timestamp
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

class OrderRepository(
    private val db: FirebaseFirestore = FirebaseFirestore.getInstance(),
) {
    private val orders = db.collection("orders")

    /**
     * Creates an order in one Firestore transaction: validates live stock, reserves it,
     * writes the order and empties the cart. Throws with a readable message when stock
     * or availability changed while the customer was shopping.
     */
    suspend fun placeOrder(
        user: UserProfile,
        items: List<CartItem>,
        address: Address,
        paymentMethod: String,
        shipping: Double,
    ): String {
        require(items.isNotEmpty()) { "Your cart is empty" }
        val orderRef = orders.document()

        db.runTransaction { txn ->
            val productRefs = items.map { db.collection("products").document(it.productId) }
            val snapshots = productRefs.map { txn.get(it) }

            var subtotal = 0.0
            val orderItems = mutableListOf<Map<String, Any?>>()
            snapshots.forEachIndexed { index, snapshot ->
                val cartItem = items[index]
                check(snapshot.exists()) { "${cartItem.title} is no longer available" }
                val product = snapshot.toProduct()
                check(product.active) { "${product.title} is not available right now" }
                check(product.stock >= cartItem.qty) {
                    "Only ${product.stock} unit(s) of ${product.title} left"
                }
                val unitPrice = product.effectivePrice
                subtotal += unitPrice * cartItem.qty
                orderItems += mapOf(
                    "productId" to product.id,
                    "title" to product.title,
                    "price" to unitPrice,
                    "qty" to cartItem.qty,
                    "image" to (product.primaryImage ?: ""),
                )
            }

            val total = subtotal + shipping
            val now = Timestamp.now()
            val order = mapOf(
                "userId" to user.uid,
                "customerName" to (user.name.ifBlank { address.fullName }),
                "email" to user.email,
                "phone" to (user.phone.ifBlank { address.phone }),
                "items" to orderItems,
                "subtotal" to subtotal,
                "shipping" to shipping,
                "total" to total,
                "status" to OrderStatus.PLACED,
                "paymentMethod" to paymentMethod,
                "paymentStatus" to PaymentStatus.PENDING,
                "razorpayOrderId" to "",
                "razorpayPaymentId" to "",
                "address" to address.toMap(),
                "trackingNote" to "",
                "createdAt" to now,
                "updatedAt" to now,
                "statusHistory" to listOf(
                    mapOf("status" to OrderStatus.PLACED, "at" to now, "note" to "Order created")
                ),
            )
            txn.set(orderRef, order)
            snapshots.forEachIndexed { index, snapshot ->
                txn.update(snapshot.reference, "stock", FieldValue.increment(-items[index].qty.toLong()))
            }
            total
        }.await()

        return orderRef.id
    }

    fun order(id: String): Flow<Order?> = callbackFlow {
        val registration = orders.document(id).addSnapshotListener { snapshot, error ->
            if (error != null) {
                close(error)
                return@addSnapshotListener
            }
            trySend(if (snapshot != null && snapshot.exists()) snapshot.toOrder() else null)
        }
        awaitClose { registration.remove() }
    }

    fun myOrders(uid: String): Flow<List<Order>> = callbackFlow {
        val registration = orders.whereEqualTo("userId", uid)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    close(error)
                    return@addSnapshotListener
                }
                trySend(snapshot?.documents?.map { it.toOrder() }?.sortedByDescending { it.createdAt?.seconds ?: 0L }.orEmpty())
            }
        awaitClose { registration.remove() }
    }

    fun allOrders(): Flow<List<Order>> = callbackFlow {
        val registration = orders.limit(300).addSnapshotListener { snapshot, error ->
            if (error != null) {
                close(error)
                return@addSnapshotListener
            }
            trySend(snapshot?.documents?.map { it.toOrder() }?.sortedByDescending { it.createdAt?.seconds ?: 0L }.orEmpty())
        }
        awaitClose { registration.remove() }
    }

    suspend fun updateStatus(orderId: String, status: String, note: String = "") {
        orders.document(orderId).update(
            mapOf(
                "status" to status,
                "updatedAt" to Timestamp.now(),
                "trackingNote" to note,
                "statusHistory" to FieldValue.arrayUnion(
                    mapOf("status" to status, "at" to Timestamp.now(), "note" to note)
                ),
            )
        ).await()
    }

    suspend fun attachRazorpayOrder(orderId: String, razorpayOrderId: String) {
        orders.document(orderId).update("razorpayOrderId", razorpayOrderId).await()
    }

    /** Cancels an unpaid order and puts the reserved stock back. */
    suspend fun cancelOrder(orderId: String, reason: String = "Cancelled by customer") {
        val orderRef = orders.document(orderId)
        db.runTransaction { txn ->
            val snapshot = txn.get(orderRef)
            if (!snapshot.exists()) return@runTransaction null
            val order = snapshot.toOrder()
            if (order.status == OrderStatus.CANCELLED || order.isPaid) return@runTransaction null
            order.items.forEach { item ->
                txn.update(
                    db.collection("products").document(item.productId),
                    "stock",
                    FieldValue.increment(item.qty.toLong())
                )
            }
            txn.update(
                orderRef,
                mapOf(
                    "status" to OrderStatus.CANCELLED,
                    "updatedAt" to Timestamp.now(),
                    "trackingNote" to reason,
                    "statusHistory" to FieldValue.arrayUnion(
                        mapOf("status" to OrderStatus.CANCELLED, "at" to Timestamp.now(), "note" to reason)
                    ),
                )
            )
            null
        }.await()
    }

    suspend fun markPaymentFailed(orderId: String, reason: String) {
        orders.document(orderId).update(
            mapOf(
                "paymentStatus" to PaymentStatus.FAILED,
                "updatedAt" to Timestamp.now(),
                "trackingNote" to reason,
            )
        ).await()
    }
}
