package com.example.util

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

object DateUtils {
    private val isoDateFormat = ThreadLocal.withInitial {
        SimpleDateFormat("yyyy-MM-dd", Locale.US)
    }
    private val isoMonthFormat = ThreadLocal.withInitial {
        SimpleDateFormat("yyyy-MM", Locale.US)
    }

    private val bengaliDigits = charArrayOf('০', '১', '২', '৩', '৪', '৫', '৬', '৭', '৮', '৯')

    val bengaliMonths = listOf(
        "জানুয়ারি", "ফেব্রুয়ারি", "মার্চ", "এপ্রিল", "মে", "জুন",
        "জুলাই", "আগস্ট", "সেপ্টেম্বর", "অক্টোবর", "নভেম্বর", "ডিসেম্বর"
    )

    val bengaliWeekDaysShort = listOf(
        "সোম", "মঙ্গল", "বুধ", "বৃহঃ", "শুক্র", "শনি", "রবি"
    )

    val bengaliWeekDaysFull = listOf(
        "সোমবার", "মঙ্গলবার", "বুধবার", "বৃহস্পতিবার", "শুক্রবার", "শনিবার", "রবিবার"
    )

    fun toBengaliDigits(value: Int): String = toBengaliDigits(value.toString())

    fun toBengaliDigits(value: String): String = buildString(value.length) {
        for (ch in value) {
            if (ch in '0'..'9') {
                append(bengaliDigits[ch - '0'])
            } else {
                append(ch)
            }
        }
    }

    fun todayDateKey(): String = isoDateFormat.get()!!.format(Calendar.getInstance().time)

    fun dateKeyOf(timeMillis: Long): String = isoDateFormat.get()!!.format(java.util.Date(timeMillis))

    fun currentMonthKey(): String = isoMonthFormat.get()!!.format(Calendar.getInstance().time)

    fun monthKeyFromDateKey(dateKey: String): String =
        if (dateKey.length >= 7) dateKey.substring(0, 7) else currentMonthKey()

    fun dateKeyForOffset(daysOffset: Int): String {
        val cal = Calendar.getInstance()
        cal.add(Calendar.DAY_OF_YEAR, daysOffset)
        return isoDateFormat.get()!!.format(cal.time)
    }

    fun shiftDateKey(dateKey: String, deltaDays: Int): String {
        val cal = parseDateKey(dateKey)
        cal.add(Calendar.DAY_OF_YEAR, deltaDays)
        return isoDateFormat.get()!!.format(cal.time)
    }

    fun daysBetweenDateKeys(startKey: String, endKey: String): Int {
        val startCal = parseDateKey(startKey)
        val endCal = parseDateKey(endKey)
        val diffMillis = endCal.timeInMillis - startCal.timeInMillis
        return (diffMillis / 86_400_000L).toInt()
    }

    fun parseDateKey(dateKey: String): Calendar {
        val cal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 12)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val parts = dateKey.split("-")
        if (parts.size == 3) {
            val year = parts[0].toIntOrNull()
            val month = parts[1].toIntOrNull()
            val day = parts[2].toIntOrNull()
            if (year != null && month != null && day != null && month in 1..12 && day in 1..31) {
                cal.set(Calendar.YEAR, year)
                cal.set(Calendar.MONTH, month - 1)
                cal.set(Calendar.DAY_OF_MONTH, day)
            }
        }
        return cal
    }

    fun shiftMonthKey(monthKey: String, deltaMonths: Int): String {
        val cal = parseMonthKey(monthKey)
        cal.add(Calendar.MONTH, deltaMonths)
        return isoMonthFormat.get()!!.format(cal.time)
    }

    fun parseMonthKey(monthKey: String): Calendar {
        val cal = Calendar.getInstance()
        cal.set(Calendar.DAY_OF_MONTH, 1)
        val parts = monthKey.split("-")
        if (parts.size == 2) {
            val year = parts[0].toIntOrNull()
            val month = parts[1].toIntOrNull()
            if (year != null && month != null && month in 1..12) {
                cal.set(Calendar.YEAR, year)
                cal.set(Calendar.MONTH, month - 1)
            }
        }
        return cal
    }

    fun daysInMonth(monthKey: String): Int = parseMonthKey(monthKey).getActualMaximum(Calendar.DAY_OF_MONTH)

    /** Returns 1 for Monday ... 7 for Sunday */
    fun dayOfWeekMonToSun(cal: Calendar = Calendar.getInstance()): Int {
        return when (cal.get(Calendar.DAY_OF_WEEK)) {
            Calendar.MONDAY -> 1
            Calendar.TUESDAY -> 2
            Calendar.WEDNESDAY -> 3
            Calendar.THURSDAY -> 4
            Calendar.FRIDAY -> 5
            Calendar.SATURDAY -> 6
            Calendar.SUNDAY -> 7
            else -> 1
        }
    }

    fun firstDayOfMonthOffsetMonStart(monthKey: String): Int {
        val cal = parseMonthKey(monthKey)
        return dayOfWeekMonToSun(cal) - 1 // 0..6
    }

    fun dateKeyForDayInMonth(monthKey: String, day: Int): String {
        return String.format(Locale.US, "%s-%02d", monthKey, day)
    }

    /** Returns 7 ISO date keys for the current week (Monday -> Sunday). */
    fun currentWeekDateKeysMonToSun(): List<String> {
        val today = Calendar.getInstance()
        val dowIndex = dayOfWeekMonToSun(today) - 1 // 0 for Mon .. 6 for Sun
        val monday = Calendar.getInstance().apply {
            add(Calendar.DAY_OF_YEAR, -dowIndex)
        }
        return (0..6).map { offset ->
            val cal = (monday.clone() as Calendar).apply {
                add(Calendar.DAY_OF_YEAR, offset)
            }
            isoDateFormat.get()!!.format(cal.time)
        }
    }

    fun currentWeekRangeLabelBn(): String {
        val keys = currentWeekDateKeysMonToSun()
        if (keys.size < 7) return ""
        return "${formatDateKeyShortBn(keys.first())} – ${formatDateKeyShortBn(keys.last())}"
    }

    fun formatMonthTitleBn(monthKey: String): String {
        val cal = parseMonthKey(monthKey)
        val m = cal.get(Calendar.MONTH)
        val y = cal.get(Calendar.YEAR)
        return "${bengaliMonths[m]} ${toBengaliDigits(y)}"
    }

    fun formatTodayReadableBn(): String {
        val cal = Calendar.getInstance()
        val dow = dayOfWeekMonToSun(cal) - 1
        val day = cal.get(Calendar.DAY_OF_MONTH)
        val month = cal.get(Calendar.MONTH)
        return "${bengaliWeekDaysFull[dow]}, ${toBengaliDigits(day)} ${bengaliMonths[month]}"
    }

    fun formatDateKeyShortBn(dateKey: String): String {
        val parts = dateKey.split("-")
        if (parts.size != 3) return dateKey
        val monthIdx = (parts[1].toIntOrNull() ?: 1).coerceIn(1, 12) - 1
        val day = parts[2].toIntOrNull() ?: 1
        return "${toBengaliDigits(day)} ${bengaliMonths[monthIdx]}"
    }

    fun formatDurationBn(totalMinutes: Int): String {
        val safe = totalMinutes.coerceAtLeast(0)
        val hours = safe / 60
        val mins = safe % 60
        return when {
            hours > 0 && mins > 0 -> "${toBengaliDigits(hours)} ঘণ্টা ${toBengaliDigits(mins)} মি."
            hours > 0 -> "${toBengaliDigits(hours)} ঘণ্টা"
            else -> "${toBengaliDigits(mins)} মিনিট"
        }
    }

    fun formatDurationCompactBn(totalMinutes: Int): String {
        val safe = totalMinutes.coerceAtLeast(0)
        val hours = safe / 60
        val mins = safe % 60
        return when {
            hours > 0 && mins > 0 -> "${toBengaliDigits(hours)}ঘ ${toBengaliDigits(mins)}মি"
            hours > 0 -> "${toBengaliDigits(hours)}ঘ"
            else -> "${toBengaliDigits(mins)}মি"
        }
    }

    fun formatTime12hBn(hour24: Int, minute: Int): String {
        val period = when {
            hour24 < 5 -> "রাত"
            hour24 < 12 -> "সকাল"
            hour24 < 15 -> "দুপুর"
            hour24 < 18 -> "বিকাল"
            hour24 < 20 -> "সন্ধ্যা"
            else -> "রাত"
        }
        val h12 = when {
            hour24 == 0 -> 12
            hour24 > 12 -> hour24 - 12
            else -> hour24
        }
        val minStr = String.format(Locale.US, "%02d", minute.coerceIn(0, 59))
        return "$period ${toBengaliDigits(h12)}:${toBengaliDigits(minStr)}"
    }

    fun formatTimerMmSsBn(totalSeconds: Int): String {
        val safe = totalSeconds.coerceAtLeast(0)
        val mins = safe / 60
        val secs = safe % 60
        return "${toBengaliDigits(String.format(Locale.US, "%02d", mins))}:${toBengaliDigits(String.format(Locale.US, "%02d", secs))}"
    }

    fun formatDaysSummaryBn(days: List<Int>): String {
        val sorted = days.distinct().sorted()
        return when {
            sorted.size == 7 -> "প্রতিদিন"
            sorted == listOf(1, 2, 3, 4, 7) -> "রবি–বৃহঃ"
            sorted == listOf(1, 2, 3, 4, 5) -> "সোম–শুক্র"
            sorted.isEmpty() -> "দিন নির্ধারণ হয়নি"
            else -> sorted.mapNotNull { bengaliWeekDaysShort.getOrNull(it - 1) }.joinToString(", ")
        }
    }

    fun greetingBn(): String {
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        return when {
            hour < 12 -> "সুপ্রভাত"
            hour < 17 -> "শুভ অপরাহ্ণ"
            hour < 20 -> "শুভ সন্ধ্যা"
            else -> "শুভ রাত্রি"
        }
    }
}
