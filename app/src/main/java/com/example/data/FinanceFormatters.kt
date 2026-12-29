package com.example.data

import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Calendar
import java.util.Locale
import kotlin.math.abs

object FinanceFormatters {
    private val slovakLocale = Locale.forLanguageTag("sk-SK")

    private val symbols = DecimalFormatSymbols(slovakLocale).apply {
        groupingSeparator = '\u00A0'
        decimalSeparator = ','
    }

    private val currencyFormat = DecimalFormat("#,##0.00", symbols)
    private val compactCurrencyFormat = DecimalFormat("#,##0", symbols)

    val monthNamesNominative = listOf(
        "Január", "Február", "Marec", "Apríl", "Máj", "Jún",
        "Júl", "August", "September", "Október", "November", "December",
    )

    val monthNamesGenitive = listOf(
        "januára", "februára", "marca", "apríla", "mája", "júna",
        "júla", "augusta", "septembra", "októbra", "novembra", "decembra",
    )

    val monthNamesShort = listOf(
        "Jan", "Feb", "Mar", "Apr", "Máj", "Jún",
        "Júl", "Aug", "Sep", "Okt", "Nov", "Dec",
    )

    val dayOfWeekShort = mapOf(
        Calendar.MONDAY to "Po",
        Calendar.TUESDAY to "Ut",
        Calendar.WEDNESDAY to "St",
        Calendar.THURSDAY to "Št",
        Calendar.FRIDAY to "Pi",
        Calendar.SATURDAY to "So",
        Calendar.SUNDAY to "Ne",
    )

    fun formatEuro(cents: Long, includePlus: Boolean = false): String {
        val absValue = abs(cents) / 100.0
        val formatted = currencyFormat.format(absValue)
        return when {
            cents < 0 -> "-$formatted €"
            includePlus && cents > 0 -> "+$formatted €"
            else -> "$formatted €"
        }
    }

    fun formatEuroCompact(cents: Long): String {
        val absValue = abs(cents) / 100.0
        val formatted = if (cents % 100L == 0L) {
            compactCurrencyFormat.format(absValue)
        } else {
            currencyFormat.format(absValue)
        }
        return if (cents < 0) "-$formatted €" else "$formatted €"
    }

    /** Formats cents into input field string like "12,50" */
    fun formatCentsForInput(cents: Long): String {
        val euros = cents / 100
        val rem = abs(cents % 100)
        return if (rem == 0L) euros.toString() else "$euros,${rem.toString().padStart(2, '0')}"
    }

    /** Parses Slovak comma or dot decimal input into euro cents. Returns null if invalid or <= 0. */
    fun parseAmountToCents(raw: String): Long? {
        val cleaned = raw.trim()
            .replace("\u00A0", "")
            .replace(" ", "")
            .replace("€", "")
            .replace(",", ".")
        if (cleaned.isEmpty()) return null
        val parsed = cleaned.toDoubleOrNull() ?: return null
        if (!parsed.isFinite() || parsed <= 0.0) return null
        val cents = Math.round(parsed * 100.0)
        return if (cents in 1L..10_000_000_000L) cents else null
    }

    fun todayDateKey(): String {
        val cal = Calendar.getInstance()
        return dateKeyFromCalendar(cal)
    }

    fun dateKeyFromCalendar(cal: Calendar): String {
        val y = cal.get(Calendar.YEAR)
        val m = cal.get(Calendar.MONTH) + 1
        val d = cal.get(Calendar.DAY_OF_MONTH)
        return "%04d-%02d-%02d".format(y, m, d)
    }

    fun monthKeyFromDateKey(dateKey: String): String =
        if (dateKey.length >= 7) dateKey.substring(0, 7) else todayDateKey().substring(0, 7)

    fun yearFromDateKey(dateKey: String): Long =
        dateKey.take(4).toLongOrNull() ?: Calendar.getInstance().get(Calendar.YEAR).toLong()

    fun calendarFromDateKey(dateKey: String): Calendar {
        val cal = Calendar.getInstance()
        val parts = dateKey.split("-")
        if (parts.size == 3) {
            val y = parts[0].toIntOrNull()
            val m = parts[1].toIntOrNull()
            val d = parts[2].toIntOrNull()
            if (y != null && m != null && d != null) {
                cal.set(Calendar.YEAR, y)
                cal.set(Calendar.MONTH, (m - 1).coerceIn(0, 11))
                cal.set(Calendar.DAY_OF_MONTH, d.coerceIn(1, cal.getActualMaximum(Calendar.DAY_OF_MONTH)))
            }
        }
        cal.set(Calendar.HOUR_OF_DAY, 12)
        cal.set(Calendar.MINUTE, 0)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        return cal
    }

    fun dateKeyFromUtcMillis(utcMillis: Long): String {
        val cal = Calendar.getInstance(java.util.TimeZone.getTimeZone("UTC"))
        cal.timeInMillis = utcMillis
        val y = cal.get(Calendar.YEAR)
        val m = cal.get(Calendar.MONTH) + 1
        val d = cal.get(Calendar.DAY_OF_MONTH)
        return "%04d-%02d-%02d".format(y, m, d)
    }

    fun utcMillisFromDateKey(dateKey: String): Long {
        val parts = dateKey.split("-")
        val cal = Calendar.getInstance(java.util.TimeZone.getTimeZone("UTC"))
        if (parts.size == 3) {
            cal.set(
                parts[0].toIntOrNull() ?: 2026,
                ((parts[1].toIntOrNull() ?: 1) - 1).coerceIn(0, 11),
                (parts[2].toIntOrNull() ?: 1).coerceIn(1, 31),
                0, 0, 0,
            )
            cal.set(Calendar.MILLISECOND, 0)
        }
        return cal.timeInMillis
    }

    fun shiftPeriod(dateKey: String, mode: PeriodMode, delta: Int): String {
        val cal = calendarFromDateKey(dateKey)
        when (mode) {
            PeriodMode.DAY -> cal.add(Calendar.DAY_OF_MONTH, delta)
            PeriodMode.MONTH -> cal.add(Calendar.MONTH, delta)
            PeriodMode.YEAR -> cal.add(Calendar.YEAR, delta)
        }
        val year = cal.get(Calendar.YEAR).coerceIn(2000, 2100)
        cal.set(Calendar.YEAR, year)
        return dateKeyFromCalendar(cal)
    }

    fun formatPeriodTitle(dateKey: String, mode: PeriodMode): String {
        val cal = calendarFromDateKey(dateKey)
        val year = cal.get(Calendar.YEAR)
        val monthIdx = cal.get(Calendar.MONTH).coerceIn(0, 11)
        val day = cal.get(Calendar.DAY_OF_MONTH)
        return when (mode) {
            PeriodMode.DAY -> "$day. ${monthNamesGenitive[monthIdx]} $year"
            PeriodMode.MONTH -> "${monthNamesNominative[monthIdx]} $year"
            PeriodMode.YEAR -> "$year"
        }
    }

    fun formatDateHeader(dateKey: String): String {
        val today = todayDateKey()
        val yesterdayCal = Calendar.getInstance().apply { add(Calendar.DAY_OF_MONTH, -1) }
        val yesterday = dateKeyFromCalendar(yesterdayCal)
        val cal = calendarFromDateKey(dateKey)
        val day = cal.get(Calendar.DAY_OF_MONTH)
        val monthIdx = cal.get(Calendar.MONTH).coerceIn(0, 11)
        val year = cal.get(Calendar.YEAR)
        val dow = dayOfWeekShort[cal.get(Calendar.DAY_OF_WEEK)] ?: ""
        return when (dateKey) {
            today -> "Dnes · $day. ${monthNamesGenitive[monthIdx]}"
            yesterday -> "Včera · $day. ${monthNamesGenitive[monthIdx]}"
            else -> "$dow · $day. ${monthNamesGenitive[monthIdx]} $year"
        }
    }

    fun formatDateShort(dateKey: String): String {
        val cal = calendarFromDateKey(dateKey)
        val day = cal.get(Calendar.DAY_OF_MONTH)
        val month = cal.get(Calendar.MONTH) + 1
        val year = cal.get(Calendar.YEAR)
        return "$day.$month.$year"
    }

    fun daysInMonth(dateKey: String): Int =
        calendarFromDateKey(dateKey).getActualMaximum(Calendar.DAY_OF_MONTH)

    fun dayOfMonth(dateKey: String): Int =
        calendarFromDateKey(dateKey).get(Calendar.DAY_OF_MONTH)

    fun rollingSevenDateKeys(anchorDateKey: String): List<String> {
        val result = mutableListOf<String>()
        for (offset in -6..0) {
            result.add(shiftPeriod(anchorDateKey, PeriodMode.DAY, offset))
        }
        return result
    }

    fun shortDayLabel(dateKey: String): String {
        val cal = calendarFromDateKey(dateKey)
        return "${dayOfWeekShort[cal.get(Calendar.DAY_OF_WEEK)] ?: ""}\n${cal.get(Calendar.DAY_OF_MONTH)}"
    }

    fun sanitizeFileSlug(value: String): String =
        value.lowercase(Locale.ROOT)
            .replace("á", "a").replace("ä", "a").replace("č", "c").replace("ď", "d")
            .replace("é", "e").replace("í", "i").replace("ĺ", "l").replace("ľ", "l")
            .replace("ň", "n").replace("ó", "o").replace("ô", "o").replace("ŕ", "r")
            .replace("š", "s").replace("ť", "t").replace("ú", "u").replace("ý", "y")
            .replace("ž", "z")
            .replace(Regex("[^a-z0-9]+"), "_")
            .trim('_')
}
