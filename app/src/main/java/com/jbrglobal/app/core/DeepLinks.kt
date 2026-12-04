package com.jbrglobal.app.core

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import com.jbrglobal.app.BuildConfig

/**
 * One place for every shareable link so copied links, shared links and Android App Links
 * always point at the exact page instead of the home screen.
 */
object DeepLinks {
    const val SCHEME = "jbrglobal"
    private val host get() = BuildConfig.DEEP_LINK_HOST

    fun pageUrl(slug: String): String = "https://$host/${slug.trim().trimStart('/')}"
    fun productUrl(productId: String): String = "https://$host/product/$productId"
    fun pageSchemeUrl(slug: String): String = "$SCHEME://page/$slug"
    fun productSchemeUrl(productId: String): String = "$SCHEME://product/$productId"

    fun copy(context: Context, text: String, label: String = "Link copied") {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.setPrimaryClip(ClipData.newPlainText("JBR GLOBAL", text))
        Toast.makeText(context, label, Toast.LENGTH_SHORT).show()
    }

    fun share(context: Context, title: String, text: String) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, title)
            putExtra(Intent.EXTRA_TEXT, text)
        }
        context.startActivity(Intent.createChooser(intent, "Share page"))
    }

    fun sharePage(context: Context, title: String, slug: String) =
        share(context, title, "$title - JBR GLOBAL\n${pageUrl(slug)}")

    fun shareProduct(context: Context, title: String, productId: String) =
        share(context, title, "$title on JBR GLOBAL\n${productUrl(productId)}")

    fun openBrowser(context: Context, url: String) {
        runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }
    }
}
