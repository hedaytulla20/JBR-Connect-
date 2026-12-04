package com.jbrglobal.app.data

import com.google.firebase.Timestamp
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

class CartRepository(
    private val db: FirebaseFirestore = FirebaseFirestore.getInstance(),
) {
    private fun cartRef(uid: String) = db.collection("carts").document(uid).collection("items")
    private fun wishRef(uid: String) = db.collection("wishlists").document(uid).collection("items")

    fun cart(uid: String): Flow<List<CartItem>> = callbackFlow {
        val registration = cartRef(uid).addSnapshotListener { snapshot, error ->
            if (error != null) {
                close(error)
                return@addSnapshotListener
            }
            trySend(snapshot?.documents?.map { it.toCartItem() }.orEmpty())
        }
        awaitClose { registration.remove() }
    }

    suspend fun addToCart(uid: String, product: Product, qty: Int = 1) {
        val ref = cartRef(uid).document(product.id)
        val snapshot = ref.get().await()
        val current = if (snapshot.exists()) (snapshot.getLong("qty") ?: 0L).toInt() else 0
        val limit = if (product.stock > 0) product.stock else 1
        val newQty = (current + qty).coerceIn(1, limit)
        ref.set(
            mapOf(
                "productId" to product.id,
                "title" to product.title,
                "price" to product.effectivePrice,
                "image" to (product.primaryImage ?: ""),
                "stock" to product.stock,
                "categoryName" to product.categoryName,
                "qty" to newQty,
                "addedAt" to Timestamp.now(),
            ),
            SetOptions.merge()
        ).await()
    }

    suspend fun setQty(uid: String, productId: String, qty: Int) {
        val ref = cartRef(uid).document(productId)
        if (qty <= 0) {
            ref.delete().await()
        } else {
            ref.update("qty", qty).await()
        }
    }

    suspend fun remove(uid: String, productId: String) = cartRef(uid).document(productId).delete().await()

    suspend fun clear(uid: String) {
        val items = cartRef(uid).get().await()
        items.documents.forEach { it.reference.delete().await() }
    }

    /* ------------------------------- wishlist ------------------------------ */

    fun wishlist(uid: String): Flow<List<CartItem>> = callbackFlow {
        val registration = wishRef(uid).addSnapshotListener { snapshot, error ->
            if (error != null) {
                close(error)
                return@addSnapshotListener
            }
            trySend(snapshot?.documents?.map { it.toCartItem() }.orEmpty())
        }
        awaitClose { registration.remove() }
    }

    fun isWishlisted(uid: String, productId: String): Flow<Boolean> = callbackFlow {
        val registration = wishRef(uid).document(productId)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    close(error)
                    return@addSnapshotListener
                }
                trySend(snapshot?.exists() == true)
            }
        awaitClose { registration.remove() }
    }

    suspend fun toggleWishlist(uid: String, product: Product) {
        val ref = wishRef(uid).document(product.id)
        val exists = ref.get().await().exists()
        if (exists) {
            ref.delete().await()
        } else {
            ref.set(
                mapOf(
                    "productId" to product.id,
                    "title" to product.title,
                    "price" to product.effectivePrice,
                    "image" to (product.primaryImage ?: ""),
                    "stock" to product.stock,
                    "categoryName" to product.categoryName,
                    "qty" to 1,
                    "addedAt" to Timestamp.now(),
                )
            ).await()
        }
    }
}
