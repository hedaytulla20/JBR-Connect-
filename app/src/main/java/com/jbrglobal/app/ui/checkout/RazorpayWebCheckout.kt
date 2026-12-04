package com.jbrglobal.app.ui.checkout

import android.annotation.SuppressLint
import android.webkit.JavascriptInterface
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import org.json.JSONObject

/**
 * Razorpay's official hosted checkout running inside the app.
 *
 * The order id + amount come from the Cloud Function (server side), and the
 * returned payment id + signature are verified by the same server with the
 * secret key. The app never sees a secret and never marks a payment as paid
 * on its own.
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun RazorpayWebCheckout(
    keyId: String,
    razorpayOrderId: String,
    amountPaise: Long,
    customerName: String,
    customerEmail: String,
    customerPhone: String,
    localOrderId: String,
    onSuccess: (paymentId: String, orderId: String, signature: String) -> Unit,
    onFailure: (message: String) -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    var handled by remember { mutableStateOf(false) }

    val configJson = remember(keyId, razorpayOrderId, amountPaise) {
        JSONObject().apply {
            put("keyId", keyId)
            put("orderId", razorpayOrderId)
            put("amount", amountPaise)
            put("currency", "INR")
            put("name", "JBR GLOBAL")
            put("description", "Order #${localOrderId.takeLast(6).uppercase()}")
            put("localOrderId", localOrderId)
            put(
                "prefill",
                JSONObject().apply {
                    if (customerName.isNotBlank()) put("name", customerName)
                    if (customerEmail.isNotBlank()) put("email", customerEmail)
                    if (customerPhone.isNotBlank()) put("contact", customerPhone)
                }
            )
        }.toString()
    }

    Dialog(
        onDismissRequest = { if (!handled) onDismiss() },
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Box(Modifier.fillMaxSize().background(Color.White)) {
            AndroidView(
                modifier = Modifier.fillMaxSize(),
                factory = { ctx ->
                    WebView(ctx).apply {
                        settings.javaScriptEnabled = true
                        settings.domStorageEnabled = true
                        settings.setSupportZoom(false)
                        addJavascriptInterface(
                            object {
                                @JavascriptInterface
                                fun onSuccess(payload: String) {
                                    if (handled) return
                                    handled = true
                                    val json = runCatching { JSONObject(payload) }.getOrNull()
                                    onSuccess(
                                        json?.optString("razorpay_payment_id").orEmpty(),
                                        json?.optString("razorpay_order_id").orEmpty(),
                                        json?.optString("razorpay_signature").orEmpty(),
                                    )
                                }

                                @JavascriptInterface
                                fun onFailure(payload: String) {
                                    if (handled) return
                                    handled = true
                                    val json = runCatching { JSONObject(payload) }.getOrNull()
                                    onFailure(
                                        json?.optString("description")
                                            ?.takeIf { it.isNotBlank() } ?: "Payment failed"
                                    )
                                }

                                @JavascriptInterface
                                fun onDismiss() {
                                    if (handled) return
                                    handled = true
                                    onDismiss()
                                }
                            },
                            "AndroidBridge",
                        )
                        webViewClient = object : WebViewClient() {
                            override fun onPageFinished(view: WebView?, url: String?) {
                                super.onPageFinished(view, url)
                                view?.evaluateJavascript(
                                    "startCheckout($configJson);",
                                    null,
                                )
                            }
                        }
                        val html = ctx.assets.open("razorpay_checkout.html")
                            .bufferedReader().use { it.readText() }
                        loadDataWithBaseURL(
                            "https://api.razorpay.com/",
                            html,
                            "text/html",
                            "utf-8",
                            null,
                        )
                    }
                },
                update = { },
            )
            Text(
                "Secure Razorpay checkout",
                fontSize = 11.sp,
                color = Color(0xFF697386),
                modifier = Modifier.align(Alignment.TopCenter).padding(top = 10.dp),
            )
        }
    }
}
