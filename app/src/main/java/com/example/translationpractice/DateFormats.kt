package com.example.translationpractice

import java.text.ParseException
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

object DateFormats {
    private val DATE_PATTERN = Regex("\\d{4}-\\d{2}-\\d{2}")

    fun today(): String {
        val calendar = Calendar.getInstance()
        return formatDate(
            calendar.get(Calendar.YEAR),
            calendar.get(Calendar.MONTH),
            calendar.get(Calendar.DAY_OF_MONTH),
        )
    }

    fun nowFileTimestamp(): String {
        val calendar = Calendar.getInstance()
        return formatFileTimestamp(
            year = calendar.get(Calendar.YEAR),
            month = calendar.get(Calendar.MONTH),
            dayOfMonth = calendar.get(Calendar.DAY_OF_MONTH),
            hour = calendar.get(Calendar.HOUR_OF_DAY),
            minute = calendar.get(Calendar.MINUTE),
            second = calendar.get(Calendar.SECOND),
        )
    }

    /**
     * 生成导出文件名使用的时间戳：yyyy-MM-dd-HH-mm-ss。
     * @param month 从 0 开始，与 [Calendar.MONTH] 一致。
     */
    fun formatFileTimestamp(
        year: Int,
        month: Int,
        dayOfMonth: Int,
        hour: Int,
        minute: Int,
        second: Int,
    ): String = String.format(
        Locale.US,
        "%04d-%02d-%02d-%02d-%02d-%02d",
        year,
        month + 1,
        dayOfMonth,
        hour,
        minute,
        second,
    )

    /**
     * @param month 从 0 开始，与 [Calendar.MONTH] 一致。
     */
    fun formatDate(year: Int, month: Int, dayOfMonth: Int): String =
        String.format(Locale.US, "%04d-%02d-%02d", year, month + 1, dayOfMonth)

    /**
     * 校验 yyyy-MM-dd 格式且是真实存在的日期。
     */
    fun isValidDate(value: String): Boolean {
        if (!DATE_PATTERN.matches(value)) {
            return false
        }
        return try {
            val format = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { isLenient = false }
            val date = format.parse(value) ?: return false
            format.format(date) == value
        } catch (e: ParseException) {
            false
        }
    }
}
