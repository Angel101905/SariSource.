package com.example.sarisource.core

import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object Formatters {
    private val peso = NumberFormat.getCurrencyInstance(Locale("en", "PH"))
    private val dateFormat = SimpleDateFormat("MMM d, yyyy • h:mm a", Locale.getDefault())

    fun php(value: Double): String = peso.format(value)

    fun dateTime(millis: Long): String = dateFormat.format(Date(millis))
}
