package com.jbrglobal.app.core

import com.jbrglobal.app.data.AuthRepository
import com.jbrglobal.app.data.CartRepository
import com.jbrglobal.app.data.CatalogRepository
import com.jbrglobal.app.data.OrderRepository
import com.jbrglobal.app.data.PageRepository
import com.jbrglobal.app.data.PaymentRepository
import com.jbrglobal.app.data.StorageRepository
import com.jbrglobal.app.data.UserRepository

/** Tiny manual dependency container - keeps the app free of codegen/DI build risk. */
object ServiceLocator {
    val auth: AuthRepository by lazy { AuthRepository() }
    val users: UserRepository by lazy { UserRepository() }
    val catalog: CatalogRepository by lazy { CatalogRepository() }
    val cart: CartRepository by lazy { CartRepository() }
    val orders: OrderRepository by lazy { OrderRepository() }
    val pages: PageRepository by lazy { PageRepository() }
    val storage: StorageRepository by lazy { StorageRepository() }
    val payments: PaymentRepository by lazy { PaymentRepository() }
}
