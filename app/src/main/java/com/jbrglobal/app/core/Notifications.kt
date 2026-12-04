package com.jbrglobal.app.core

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.jbrglobal.app.R
import com.jbrglobal.app.data.Order
import com.jbrglobal.app.data.OrderStatus

/** Local order-tracking notifications. Push (FCM) can be layered on the same channel. */
object Notifications {
    private const val CHANNEL_ID = "jbr_order_updates"
    private const val PREFS = "jbr_notifications"

    fun createChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Order updates",
                NotificationManager.IMPORTANCE_DEFAULT,
            ).apply { description = "Order status and delivery updates from JBR GLOBAL" }
            context.getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
        }
    }

    /** Fires a notification only when an order status actually changed since last seen. */
    fun notifyIfChanged(context: Context, orders: List<Order>) {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        var changed = 0
        orders.take(20).forEach { order ->
            val key = "status_${order.id}"
            val last = prefs.getString(key, null)
            if (last != null && last != order.status && changed < 3) {
                show(context, order)
                changed++
            }
            prefs.edit().putString(key, order.status).apply()
        }
    }

    private fun show(context: Context, order: Order) {
        val text = "Order #${order.id.takeLast(6).uppercase()} is now ${OrderStatus.label(order.status)}"
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle("JBR GLOBAL order update")
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .build()
        runCatching {
            NotificationManagerCompat.from(context).notify(order.id.hashCode(), notification)
        }
    }
}
