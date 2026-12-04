package com.jbrglobal.app.data

import com.google.firebase.Timestamp
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

/**
 * Dynamic page system: every page lives in Firestore under `pages/{slug}`, so the
 * document id IS the deep-link path (/privacy-policy, /about-us, ...). Publishing a
 * page makes it appear in the customer app immediately.
 */
class PageRepository(
    private val db: FirebaseFirestore = FirebaseFirestore.getInstance(),
) {
    private val pages = db.collection("pages")

    fun publishedPages(): Flow<List<CustomPage>> = callbackFlow {
        val registration = pages.whereEqualTo("published", true)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    close(error)
                    return@addSnapshotListener
                }
                trySend(snapshot?.documents?.map { it.toCustomPage() }?.sortedBy { it.order }.orEmpty())
            }
        awaitClose { registration.remove() }
    }

    fun allPages(): Flow<List<CustomPage>> = callbackFlow {
        val registration = pages.addSnapshotListener { snapshot, error ->
            if (error != null) {
                close(error)
                return@addSnapshotListener
            }
            trySend(snapshot?.documents?.map { it.toCustomPage() }?.sortedBy { it.order }.orEmpty())
        }
        awaitClose { registration.remove() }
    }

    fun page(slug: String): Flow<CustomPage?> = callbackFlow {
        val registration = pages.document(slug).addSnapshotListener { snapshot, error ->
            if (error != null) {
                close(error)
                return@addSnapshotListener
            }
            trySend(if (snapshot != null && snapshot.exists()) snapshot.toCustomPage() else null)
        }
        awaitClose { registration.remove() }
    }

    suspend fun savePage(page: CustomPage, originalSlug: String = ""): String {
        val slug = slugify(page.slug.ifBlank { page.title })
        require(slug.isNotBlank()) { "Page URL cannot be empty" }
        pages.document(slug).set(page.copy(slug = slug).toMap(), SetOptions.merge()).await()
        if (originalSlug.isNotBlank() && originalSlug != slug) {
            pages.document(originalSlug).delete().await()
        }
        return slug
    }

    suspend fun deletePage(slug: String) = pages.document(slug).delete().await()

    fun footer(): Flow<FooterSettings?> = callbackFlow {
        val registration = db.collection("settings").document("footer")
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    close(error)
                    return@addSnapshotListener
                }
                val data = if (snapshot != null && snapshot.exists()) snapshot.data else null
                trySend(
                    data?.let {
                        FooterSettings(
                            brand = it["brand"] as? String ?: "JBR GLOBAL",
                            tagline = it["tagline"] as? String ?: "Everything You Need. One Platform.",
                            description = it["description"] as? String ?: "",
                            phone = it["phone"] as? String ?: "",
                            email = it["email"] as? String ?: "",
                            location = it["location"] as? String ?: "",
                            copyright = it["copyright"] as? String
                                ?: "\u00A9 ${java.time.Year.now()} JBR GLOBAL. All rights reserved.",
                        )
                    }
                )
            }
        awaitClose { registration.remove() }
    }

    suspend fun saveFooter(footer: FooterSettings) =
        db.collection("settings").document("footer").set(footer.toMap(), SetOptions.merge()).await()

    /** Writes the six standard policy pages if they do not exist yet (real, editable content). */
    suspend fun installDefaultPolicies(): Int {
        var created = 0
        DefaultContent.policies.forEachIndexed { index, page ->
            val ref = pages.document(page.slug)
            if (!ref.get().await().exists()) {
                ref.set(page.copy(order = index).toMap()).await()
                created++
            }
        }
        val footerRef = db.collection("settings").document("footer")
        if (!footerRef.get().await().exists()) {
            footerRef.set(DefaultContent.footer.toMap()).await()
        }
        return created
    }

    companion object {
        fun slugify(raw: String): String = raw.trim().lowercase()
            .replace(Regex("[^a-z0-9\\s-]"), "")
            .replace(Regex("\\s+"), "-")
            .replace(Regex("-+"), "-")
            .trim('-')
    }
}
