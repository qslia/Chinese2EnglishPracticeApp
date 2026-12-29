package com.example.translationpractice

import java.util.Calendar
import java.util.Locale

object DateFormats {
    fun today(): String {
        val calendar = Calendar.getInstance()
        return formatDate(
            calendar.get(Calendar.YEAR),
            calendar.get(Calendar.MONTH),
            calendar.get(Calendar.DAY_OF_MONTH),
        )
    }

    /**
     * @param month 从 0 开始，与 [Calendar.MONTH] 一致。
     */
    fun formatDate(year: Int, month: Int, dayOfMonth: Int): String =
        String.format(Locale.US, "%04d-%02d-%02d", year, month + 1, dayOfMonth)
}
