package com.jbrglobal.app.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.auth.FirebaseUser
import com.jbrglobal.app.core.ServiceLocator
import com.jbrglobal.app.data.CartItem
import com.jbrglobal.app.data.Order
import com.jbrglobal.app.data.UserProfile
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

@OptIn(ExperimentalCoroutinesApi::class)
class AppViewModel : ViewModel() {
    private val auth = ServiceLocator.auth

    val user: StateFlow<FirebaseUser?> =
        auth.authState().stateIn(viewModelScope, SharingStarted.Eagerly, auth.currentUser)

    val profile: StateFlow<UserProfile?> = user
        .flatMapLatest { firebaseUser ->
            if (firebaseUser == null) flowOf(null) else auth.profile(firebaseUser.uid).catch { emit(null) }
        }
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    val isAdmin: StateFlow<Boolean> = profile.map { it?.isAdmin == true }
        .stateIn(viewModelScope, SharingStarted.Eagerly, false)

    val cartItems: StateFlow<List<CartItem>> = user
        .flatMapLatest { firebaseUser ->
            if (firebaseUser == null) flowOf(emptyList())
            else ServiceLocator.cart.cart(firebaseUser.uid).catch { emit(emptyList()) }
        }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val cartCount: StateFlow<Int> = cartItems.map { items -> items.sumOf { it.qty } }
        .stateIn(viewModelScope, SharingStarted.Eagerly, 0)

    val myOrders: StateFlow<List<Order>> = user
        .flatMapLatest { firebaseUser ->
            if (firebaseUser == null) flowOf(emptyList())
            else ServiceLocator.orders.myOrders(firebaseUser.uid).catch { emit(emptyList()) }
        }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
}
