package com.jbrglobal.app.data

import com.google.firebase.functions.FirebaseFunctions
import kotlinx.coroutines.tasks.await

/**
 * Razorpay is handled entirely server-side (Cloud Functions):
 *  - the order + amount are created on the server from Firestore data,
 *  - the payment signature is verified with the secret key on the server,
 *  - only the public key id ever reaches the app.
 * No secret key is stored in the APK and no payment is ever faked locally.
 */
class PaymentRepository(
    private val functions: FirebaseFunctions = FirebaseFunctions.getInstance(),
) {
    data class RazorpayOrder(
        val keyId: String,
        val razorpayOrderId: String,
        val amountPaise: Long,
        val currency: String,
    )

    suspend fun createRazorpayOrder(orderId: String): RazorpayOrder {
        val result = functions.getHttpsCallable("createRazorpayOrder")
            .call(mapOf("orderId" to orderId))
            .await()
        @Suppress("UNCHECKED_CAST")
        val data = result.data as? Map<String, Any?> ?: error("Empty response from payment server")
        return RazorpayOrder(
            keyId = data["keyId"] as? String ?: error("Missing Razorpay key id"),
            razorpayOrderId = data["razorpayOrderId"] as? String ?: error("Missing Razorpay order id"),
            amountPaise = (data["amount"] as? Number)?.toLong() ?: error("Missing amount"),
            currency = data["currency"] as? String ?: "INR",
        )
    }

    /** Server-side HMAC verification. Returns true only when Razorpay confirms the signature. */
    suspend fun verifyPayment(
        orderId: String,
        razorpayOrderId: String,
        razorpayPaymentId: String,
        signature: String,
    ): Boolean {
        val result = functions.getHttpsCallable("verifyRazorpayPayment")
            .call(
                mapOf(
                    "orderId" to orderId,
                    "razorpayOrderId" to razorpayOrderId,
                    "razorpayPaymentId" to razorpayPaymentId,
                    "signature" to signature,
                )
            )
            .await()
        @Suppress("UNCHECKED_CAST")
        val data = result.data as? Map<String, Any?> ?: return false
        return data["verified"] as? Boolean ?: false
    }
}
