package com.example.core

import com.google.firebase.Timestamp
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

object GymFormatters {
    private val trLocale = Locale.forLanguageTag("tr-TR")
    private val decimalSymbols = DecimalFormatSymbols(trLocale).apply {
        decimalSeparator = ','
        groupingSeparator = '.'
    }
    private val integerFormat = DecimalFormat("#,###", decimalSymbols)
    private val oneDecimalFormat = DecimalFormat("#,##0.#", decimalSymbols)

    private val shortDateFormat = SimpleDateFormat("d MMM", trLocale)
    private val fullDateFormat = SimpleDateFormat("d MMMM yyyy, HH:mm", trLocale)
    private val dayAndDateFormat = SimpleDateFormat("EEE, d MMM", trLocale)
    private val timeOnlyFormat = SimpleDateFormat("HH:mm", trLocale)

    fun formatDurationSeconds(totalSeconds: Long): String {
        val safe = totalSeconds.coerceAtLeast(0L)
        val hours = safe / 3600
        val minutes = (safe % 3600) / 60
        val seconds = safe % 60
        return when {
            hours > 0 -> String.format(Locale.US, "%d:%02d:%02d", hours, minutes, seconds)
            else -> String.format(Locale.US, "%02d:%02d", minutes, seconds)
        }
    }

    fun formatDurationHuman(totalSeconds: Long): String {
        val safeMinutes = (totalSeconds / 60).coerceAtLeast(0L)
        val hours = safeMinutes / 60
        val minutes = safeMinutes % 60
        return when {
            hours > 0 && minutes > 0 -> "${hours} sa ${minutes} dk"
            hours > 0 -> "${hours} sa"
            safeMinutes == 0L && totalSeconds > 0L -> "${totalSeconds} sn"
            else -> "${minutes} dk"
        }
    }

    fun formatWeight(weightKg: Double, preferredUnit: String = "kg"): String {
        val value = if (preferredUnit == "lb") weightKg * 2.20462 else weightKg
        return "${oneDecimalFormat.format(value)} $preferredUnit"
    }

    fun formatWeightValue(weightKg: Double, preferredUnit: String = "kg"): String {
        val value = if (preferredUnit == "lb") weightKg * 2.20462 else weightKg
        return if (value % 1.0 == 0.0) value.roundToInt().toString()
        else oneDecimalFormat.format(value)
    }

    fun formatVolume(volumeKg: Double, preferredUnit: String = "kg"): String {
        val value = if (preferredUnit == "lb") volumeKg * 2.20462 else volumeKg
        return if (value >= 10000.0) {
            "${oneDecimalFormat.format(value / 1000.0)} bin $preferredUnit"
        } else {
            "${integerFormat.format(value.roundToInt())} $preferredUnit"
        }
    }

    fun formatShortDate(timestamp: Timestamp?): String {
        val date = timestamp?.toDate() ?: return "—"
        return shortDateFormat.format(date)
    }

    fun formatFullDate(timestamp: Timestamp?): String {
        val date = timestamp?.toDate() ?: return "—"
        return fullDateFormat.format(date)
    }

    fun formatDayAndDate(timestamp: Timestamp?): String {
        val date = timestamp?.toDate() ?: return "—"
        return dayAndDateFormat.format(date)
    }

    fun formatTime(timestamp: Timestamp?): String {
        val date = timestamp?.toDate() ?: return "—"
        return timeOnlyFormat.format(date)
    }

    fun turkishDayShort(dayOfWeek: Int): String = when (dayOfWeek) {
        Calendar.MONDAY -> "Pzt"
        Calendar.TUESDAY -> "Sal"
        Calendar.WEDNESDAY -> "Çar"
        Calendar.THURSDAY -> "Per"
        Calendar.FRIDAY -> "Cum"
        Calendar.SATURDAY -> "Cmt"
        Calendar.SUNDAY -> "Paz"
        else -> ""
    }

    fun turkishGreeting(): String {
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        return when (hour) {
            in 5..11 -> "Günaydın"
            in 12..17 -> "İyi günler"
            in 18..22 -> "İyi akşamlar"
            else -> "İyi geceler"
        }
    }

    fun isSameDay(a: Date, b: Date): Boolean {
        val ca = Calendar.getInstance().apply { time = a }
        val cb = Calendar.getInstance().apply { time = b }
        return ca.get(Calendar.YEAR) == cb.get(Calendar.YEAR) &&
            ca.get(Calendar.DAY_OF_YEAR) == cb.get(Calendar.DAY_OF_YEAR)
    }

    fun startOfCurrentWeek(): Date {
        return Calendar.getInstance().apply {
            firstDayOfWeek = Calendar.MONDAY
            set(Calendar.DAY_OF_WEEK, Calendar.MONDAY)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.time
    }

    fun calculateOneRepMax(weightKg: Double, reps: Int): Double {
        if (weightKg <= 0.0 || reps <= 0) return 0.0
        if (reps == 1) return weightKg
        return ((weightKg * (1.0 + reps / 30.0)) * 10.0).roundToInt() / 10.0
    }
}
