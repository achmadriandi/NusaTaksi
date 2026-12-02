package com.example.ui.util

import androidx.compose.ui.graphics.Color
import java.text.NumberFormat
import java.util.Locale

private val idLocale = Locale.forLanguageTag("id-ID")

fun formatRupiah(amount: Long): String {
    val formatter = NumberFormat.getNumberInstance(idLocale)
    return "Rp ${formatter.format(amount)}"
}

fun formatDistance(meters: Int): String {
    return if (meters >= 1000) {
        String.format(idLocale, "%.1f km", meters / 1000.0)
    } else {
        "$meters m"
    }
}

fun formatGameClock(hour: Int, minute: Int): String =
    String.format(Locale.US, "%02d:%02d WIB", hour.coerceIn(0, 23), minute.coerceIn(0, 59))

fun parseHexColor(hex: String, fallback: Color = Color(0xFF10B981)): Color {
    return try {
        val clean = hex.removePrefix("#")
        val value = clean.toLong(16)
        Color((0xFF000000L or value).toInt())
    } catch (_: Exception) {
        fallback
    }
}
