package com.jbrglobal.app.data

import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

class AuthRepository(
    private val auth: FirebaseAuth = FirebaseAuth.getInstance(),
    private val db: FirebaseFirestore = FirebaseFirestore.getInstance(),
) {
    val currentUser: FirebaseUser? get() = auth.currentUser
    val uid: String? get() = auth.currentUser?.uid

    fun authState(): Flow<FirebaseUser?> = callbackFlow {
        val listener = FirebaseAuth.AuthStateListener { trySend(it.currentUser) }
        auth.addAuthStateListener(listener)
        awaitClose { auth.removeAuthStateListener(listener) }
    }

    fun profile(uid: String): Flow<UserProfile?> = callbackFlow {
        val registration = db.collection("users").document(uid)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    close(error)
                    return@addSnapshotListener
                }
                trySend(if (snapshot != null && snapshot.exists()) snapshot.toUserProfile() else null)
            }
        awaitClose { registration.remove() }
    }

    suspend fun signIn(email: String, password: String): FirebaseUser? {
        val result = auth.signInWithEmailAndPassword(email.trim(), password).await()
        result.user?.let { ensureProfile(it) }
        return result.user
    }

    suspend fun register(name: String, email: String, password: String): FirebaseUser? {
        val result = auth.createUserWithEmailAndPassword(email.trim(), password).await()
        result.user?.let { user ->
            db.collection("users").document(user.uid).set(
                mapOf(
                    "name" to name.trim(),
                    "email" to email.trim(),
                    "phone" to "",
                    "role" to ROLE_CUSTOMER,
                    "createdAt" to Timestamp.now(),
                ),
                SetOptions.merge()
            ).await()
        }
        return result.user
    }

    suspend fun signInWithGoogle(idToken: String): FirebaseUser? {
        val credential = GoogleAuthProvider.getCredential(idToken, null)
        val result = auth.signInWithCredential(credential).await()
        result.user?.let { ensureProfile(it) }
        return result.user
    }

    /** Creates the customer document once; never overwrites an existing role. */
    private suspend fun ensureProfile(user: FirebaseUser) {
        val ref = db.collection("users").document(user.uid)
        val snapshot = ref.get().await()
        if (!snapshot.exists()) {
            ref.set(
                mapOf(
                    "name" to (user.displayName ?: ""),
                    "email" to (user.email ?: ""),
                    "phone" to (user.phoneNumber ?: ""),
                    "role" to ROLE_CUSTOMER,
                    "createdAt" to Timestamp.now(),
                )
            ).await()
        }
    }

    suspend fun sendPasswordReset(email: String) = auth.sendPasswordResetEmail(email.trim()).await()

    fun signOut() = auth.signOut()
}

class UserRepository(
    private val db: FirebaseFirestore = FirebaseFirestore.getInstance(),
) {
    suspend fun updateProfile(uid: String, fields: Map<String, Any?>) =
        db.collection("users").document(uid).set(fields, SetOptions.merge()).await()

    fun customers(): Flow<List<UserProfile>> = callbackFlow {
        val registration = db.collection("users")
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    close(error)
                    return@addSnapshotListener
                }
                trySend(
                    snapshot?.documents?.map { it.toUserProfile() }
                        ?.sortedBy { it.name.lowercase() }.orEmpty()
                )
            }
        awaitClose { registration.remove() }
    }

    /* ------------------------------ addresses ----------------------------- */

    fun addresses(uid: String): Flow<List<Address>> = callbackFlow {
        val registration = db.collection("users").document(uid).collection("addresses")
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    close(error)
                    return@addSnapshotListener
                }
                val list = snapshot?.documents?.map { it.toAddress() }.orEmpty()
                trySend(list.sortedByDescending { it.isDefault })
            }
        awaitClose { registration.remove() }
    }

    suspend fun saveAddress(uid: String, address: Address): String {
        val collection = db.collection("users").document(uid).collection("addresses")
        val ref = if (address.id.isBlank()) collection.document() else collection.document(address.id)
        ref.set(address.toMap(), SetOptions.merge()).await()
        if (address.isDefault) clearOtherDefaults(uid, ref.id)
        return ref.id
    }

    private suspend fun clearOtherDefaults(uid: String, keepId: String) {
        val all = db.collection("users").document(uid).collection("addresses").get().await()
        all.documents.filter { it.id != keepId && (it.getBoolean("isDefault") == true) }.forEach {
            it.reference.update("isDefault", false).await()
        }
    }

    suspend fun deleteAddress(uid: String, addressId: String) =
        db.collection("users").document(uid).collection("addresses").document(addressId).delete().await()
}
