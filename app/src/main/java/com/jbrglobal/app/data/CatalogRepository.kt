package com.jbrglobal.app.data

import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

/**
 * Real-time catalogue access. Every write goes to Firestore, so an admin edit
 * shows up in the customer app instantly through the snapshot listeners below.
 */
class CatalogRepository(
    private val db: FirebaseFirestore = FirebaseFirestore.getInstance(),
) {
    private fun <T> listen(query: Query, mapper: (DocumentSnapshot) -> T): Flow<List<T>> = callbackFlow {
        val registration = query.addSnapshotListener { snapshot, error ->
            if (error != null) {
                close(error)
                return@addSnapshotListener
            }
            trySend(snapshot?.documents?.map(mapper).orEmpty())
        }
        awaitClose { registration.remove() }
    }

    /* ------------------------------ products ------------------------------ */

    fun activeProducts(): Flow<List<Product>> =
        listen(db.collection("products").whereEqualTo("active", true)) { it.toProduct() }
            .sortedProducts()

    fun featuredProducts(): Flow<List<Product>> =
        listen(
            db.collection("products")
                .whereEqualTo("active", true)
                .whereEqualTo("featured", true)
        ) { it.toProduct() }.sortedProducts()

    fun allProducts(): Flow<List<Product>> =
        listen(db.collection("products")) { it.toProduct() }.sortedProducts()

    fun product(id: String): Flow<Product?> = callbackFlow {
        val registration = db.collection("products").document(id)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    close(error)
                    return@addSnapshotListener
                }
                trySend(if (snapshot != null && snapshot.exists()) snapshot.toProduct() else null)
            }
        awaitClose { registration.remove() }
    }

    private fun Flow<List<Product>>.sortedProducts(): Flow<List<Product>> =
        map { list ->
            list.sortedWith(
                compareByDescending<Product> { it.featured }
                    .thenByDescending { it.createdAt?.seconds ?: 0L }
            )
        }

    suspend fun saveProduct(product: Product): String {
        val collection = db.collection("products")
        val ref = if (product.id.isBlank()) collection.document() else collection.document(product.id)
        val payload = product.toMap().toMutableMap()
        payload["updatedAt"] = Timestamp.now()
        if (product.id.isBlank()) payload["createdAt"] = Timestamp.now()
        ref.set(payload, SetOptions.merge()).await()
        return ref.id
    }

    suspend fun setProductActive(id: String, active: Boolean) = db.collection("products")
        .document(id).update(mapOf("active" to active, "updatedAt" to Timestamp.now())).await()

    suspend fun setProductFeatured(id: String, featured: Boolean) = db.collection("products")
        .document(id).update(mapOf("featured" to featured, "updatedAt" to Timestamp.now())).await()

    suspend fun deleteProduct(id: String) = db.collection("products").document(id).delete().await()

    /* ----------------------------- categories ----------------------------- */

    fun activeCategories(): Flow<List<Category>> =
        listen(db.collection("categories").whereEqualTo("active", true)) { it.toCategory() }
            .mapSorted { it.order }

    fun allCategories(): Flow<List<Category>> =
        listen(db.collection("categories")) { it.toCategory() }.mapSorted { it.order }

    private fun Flow<List<Category>>.mapSorted(order: (Category) -> Int): Flow<List<Category>> =
        map { list -> list.sortedBy(order) }

    suspend fun saveCategory(category: Category): String {
        val collection = db.collection("categories")
        val ref = if (category.id.isBlank()) collection.document() else collection.document(category.id)
        ref.set(
            mapOf(
                "name" to category.name,
                "imageUrl" to category.imageUrl,
                "order" to category.order,
                "active" to category.active,
            ),
            SetOptions.merge()
        ).await()
        return ref.id
    }

    suspend fun deleteCategory(id: String) = db.collection("categories").document(id).delete().await()

    /* --------------------------- store settings --------------------------- */

    suspend fun setting(key: String): Map<String, Any?>? =
        db.collection("settings").document(key).get().await()
            .takeIf { it.exists() }?.data
}
