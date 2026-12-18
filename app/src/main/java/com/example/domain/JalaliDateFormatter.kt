package com.example.domain

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

object JalaliDateFormatter {

  private val persianDigits = charArrayOf('۰', '۱', '۲', '۳', '۴', '۵', '۶', '۷', '۸', '۹')

  fun toPersianDigits(input: String): String {
    val sb = StringBuilder(input.length)
    for (ch in input) {
      if (ch in '0'..'9') {
        sb.append(persianDigits[ch - '0'])
      } else {
        sb.append(ch)
      }
    }
    return sb.toString()
  }

  fun toPersianDigits(number: Int): String = toPersianDigits(number.toString())

  /** Converts a Gregorian date to Jalali (Shamsi) Triple(year, month, day). */
  fun gregorianToJalali(gy: Int, gm: Int, gd: Int): Triple<Int, Int, Int> {
    val gDaysInMonth = intArrayOf(0, 31, 59, 90, 120, 151, 181, 212, 243, 273, 304, 334)
    val gy2 = if (gm > 2) gy + 1 else gy
    var days =
      355666 +
        (365 * gy) +
        ((gy2 + 3) / 4) -
        ((gy2 + 99) / 100) +
        ((gy2 + 399) / 400) +
        gd +
        gDaysInMonth[gm - 1]

    var jy = -1595 + (33 * (days / 12053))
    days %= 12053
    jy += 4 * (days / 1461)
    days %= 1461
    if (days > 365) {
      jy += (days - 1) / 365
      days = (days - 1) % 365
    }
    val jm: Int
    val jd: Int
    if (days < 186) {
      jm = 1 + (days / 31)
      jd = 1 + (days % 31)
    } else {
      jm = 7 + ((days - 186) / 30)
      jd = 1 + ((days - 186) % 30)
    }
    return Triple(jy, jm, jd)
  }

  private val persianMonths =
    arrayOf(
      "فروردین",
      "اردیبهشت",
      "خرداد",
      "تیر",
      "مرداد",
      "شهریور",
      "مهر",
      "آبان",
      "آذر",
      "دی",
      "بهمن",
      "اسفند",
    )

  fun formatJalaliDateTime(epochMillis: Long, timeZone: TimeZone = TimeZone.getDefault()): String {
    if (epochMillis <= 0L) return "تاریخ نامشخص"
    val cal = Calendar.getInstance(timeZone).apply { timeInMillis = epochMillis }
    val (jy, jm, jd) =
      gregorianToJalali(
        cal.get(Calendar.YEAR),
        cal.get(Calendar.MONTH) + 1,
        cal.get(Calendar.DAY_OF_MONTH),
      )
    val hour = cal.get(Calendar.HOUR_OF_DAY).toString().padStart(2, '0')
    val minute = cal.get(Calendar.MINUTE).toString().padStart(2, '0')
    val monthName = persianMonths.getOrElse(jm - 1) { "" }
    return toPersianDigits("$jd $monthName $jy • $hour:$minute")
  }

  fun formatJalaliCompact(epochMillis: Long, timeZone: TimeZone = TimeZone.getDefault()): String {
    if (epochMillis <= 0L) return "—"
    val cal = Calendar.getInstance(timeZone).apply { timeInMillis = epochMillis }
    val (jy, jm, jd) =
      gregorianToJalali(
        cal.get(Calendar.YEAR),
        cal.get(Calendar.MONTH) + 1,
        cal.get(Calendar.DAY_OF_MONTH),
      )
    val month = jm.toString().padStart(2, '0')
    val day = jd.toString().padStart(2, '0')
    val hour = cal.get(Calendar.HOUR_OF_DAY).toString().padStart(2, '0')
    val minute = cal.get(Calendar.MINUTE).toString().padStart(2, '0')
    return toPersianDigits("$jy/$month/$day  $hour:$minute")
  }

  fun formatRelativeFa(epochMillis: Long, nowMillis: Long = System.currentTimeMillis()): String {
    if (epochMillis <= 0L) return "لحظاتی پیش"
    val diffMs = (nowMillis - epochMillis).coerceAtLeast(0L)
    val minutes = diffMs / 60_000L
    val hours = minutes / 60L
    val days = hours / 24L
    return when {
      minutes < 1 -> "هم‌اکنون"
      minutes < 60 -> toPersianDigits("$minutes دقیقه پیش")
      hours < 24 -> toPersianDigits("$hours ساعت پیش")
      days < 7 -> toPersianDigits("$days روز پیش")
      else -> formatJalaliCompact(epochMillis)
    }
  }

  fun formatUtcGregorian(epochMillis: Long): String {
    if (epochMillis <= 0L) return ""
    val fmt = SimpleDateFormat("yyyy-MM-dd HH:mm 'UTC'", Locale.US)
    fmt.timeZone = TimeZone.getTimeZone("UTC")
    return fmt.format(Date(epochMillis))
  }
}
