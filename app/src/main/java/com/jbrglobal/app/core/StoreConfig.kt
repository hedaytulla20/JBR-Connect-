package com.jbrglobal.app.core

/** Store-wide rules that both the app and the payment server use. */
object StoreConfig {
    const val FREE_SHIPPING_ABOVE = 499.0
    const val SHIPPING_FEE = 49.0
    const val CURRENCY = "INR"

    fun shippingFor(subtotal: Double): Double =
        if (subtotal <= 0.0 || subtotal >= FREE_SHIPPING_ABOVE) 0.0 else SHIPPING_FEE

    fun totalFor(subtotal: Double): Double = subtotal + shippingFor(subtotal)
}
