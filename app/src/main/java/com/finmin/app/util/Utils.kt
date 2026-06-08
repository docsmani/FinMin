package com.finmin.app.util

import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.*

object CurrencyUtils {
    private val fmt = NumberFormat.getCurrencyInstance(Locale.getDefault())

    fun formatAmount(cents: Long, showSign: Boolean = false): String {
        val abs = fmt.format(Math.abs(cents / 100.0))
        return when {
            showSign && cents > 0 -> "+$abs"
            cents < 0             -> "-$abs"
            else                  -> abs
        }
    }

    fun parseToCents(input: String): Long {
        val cleaned = input.replace(Regex("[^0-9.\\-]"), "")
        return try { (cleaned.toDouble() * 100).toLong() } catch (e: Exception) { 0L }
    }
}

object DateUtils {
    private val displayFmt   = SimpleDateFormat("MMM d, yyyy", Locale.getDefault())
    private val shortFmt     = SimpleDateFormat("MMM d",       Locale.getDefault())
    private val monthYearFmt = SimpleDateFormat("MMMM yyyy",   Locale.getDefault())
    private val isoMonthFmt  = SimpleDateFormat("yyyy-MM",     Locale.getDefault())

    fun formatDisplay(ms: Long)    = displayFmt.format(Date(ms))
    fun formatShort(ms: Long)      = shortFmt.format(Date(ms))
    fun formatMonthYear(ms: Long)  = monthYearFmt.format(Date(ms))
    fun currentMonth()             = isoMonthFmt.format(Date())

    fun monthStart(iso: String): Long {
        val p = iso.split("-")
        return Calendar.getInstance().apply {
            set(p[0].toInt(), p[1].toInt() - 1, 1, 0, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    fun monthEnd(iso: String): Long {
        val p = iso.split("-")
        return Calendar.getInstance().apply {
            set(p[0].toInt(), p[1].toInt() - 1, 1, 0, 0, 0)
            set(Calendar.MILLISECOND, 0)
            add(Calendar.MONTH, 1)
        }.timeInMillis
    }

    fun previousMonth(iso: String): String {
        val p = iso.split("-")
        val c = Calendar.getInstance().apply { set(p[0].toInt(), p[1].toInt() - 1, 1) }
        c.add(Calendar.MONTH, -1)
        return isoMonthFmt.format(c.time)
    }

    fun nextMonth(iso: String): String {
        val p = iso.split("-")
        val c = Calendar.getInstance().apply { set(p[0].toInt(), p[1].toInt() - 1, 1) }
        c.add(Calendar.MONTH, 1)
        return isoMonthFmt.format(c.time)
    }

    fun monthDisplayName(iso: String): String {
        val p = iso.split("-")
        val c = Calendar.getInstance().apply { set(p[0].toInt(), p[1].toInt() - 1, 1) }
        return monthYearFmt.format(c.time)
    }

    fun todayMillis(): Long {
        return Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 12); set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0);      set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    fun millisToIsoMonth(ms: Long) = isoMonthFmt.format(Date(ms))

    fun getLast12Months(): List<String> {
        val result = mutableListOf<String>()
        val cal = Calendar.getInstance()
        repeat(12) { result.add(0, isoMonthFmt.format(cal.time)); cal.add(Calendar.MONTH, -1) }
        return result
    }
}
