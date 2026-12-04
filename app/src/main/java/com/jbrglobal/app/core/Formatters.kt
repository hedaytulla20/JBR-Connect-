package com.jbrglobal.app.core

import com.google.firebase.Timestamp
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object Fmt {
    private val inr = NumberFormat.getCurrencyInstance(Locale("en", "IN")).apply {
        maximumFractionDigits = 0
        minimumFractionDigits = 0
    }
    private val inrDecimal = NumberFormat.getCurrencyInstance(Locale("en", "IN")).apply {
        maximumFractionDigits = 2
        minimumFractionDigits = 0
    }
    private val dateTime = SimpleDateFormat("dd MMM yyyy, h:mm a", Locale("en", "IN"))
    private val dateOnly = SimpleDateFormat("dd MMM yyyy", Locale("en", "IN"))

    fun money(value: Double): String =
        if (value % 1.0 == 0.0) inr.format(value) else inrDecimal.format(value)

    fun dateTime(timestamp: Timestamp?): String =
        timestamp?.let { dateTime.format(Date(it.seconds * 1000)) } ?: "-"

    fun date(timestamp: Timestamp?): String =
        timestamp?.let { dateOnly.format(Date(it.seconds * 1000)) } ?: "-"
}
