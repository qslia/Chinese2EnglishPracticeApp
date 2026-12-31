package com.example.translationpractice

import android.content.Context
import androidx.annotation.StringRes

object TextSizeManager {

    data class SizeOption(
        val sizeSp: Int,
        @param:StringRes val labelRes: Int,
    )

    private const val PREFS_NAME = "text_size_prefs"
    private const val KEY_SIZE = "size_sp"
    const val DEFAULT_SIZE_SP = 32

    private val options = listOf(
        SizeOption(24, R.string.text_size_small),
        SizeOption(28, R.string.text_size_medium),
        SizeOption(DEFAULT_SIZE_SP, R.string.text_size_default),
        SizeOption(40, R.string.text_size_large),
        SizeOption(48, R.string.text_size_xlarge),
    )

    fun getOptions(): List<SizeOption> = options

    fun getSizeSp(context: Context): Int {
        val saved = context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getInt(KEY_SIZE, DEFAULT_SIZE_SP)
        return if (options.any { it.sizeSp == saved }) saved else DEFAULT_SIZE_SP
    }

    fun setSizeSp(context: Context, sizeSp: Int) {
        val valid = options.firstOrNull { it.sizeSp == sizeSp }?.sizeSp ?: DEFAULT_SIZE_SP
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putInt(KEY_SIZE, valid)
            .apply()
    }

    fun indexOf(sizeSp: Int): Int =
        options.indexOfFirst { it.sizeSp == sizeSp }.coerceAtLeast(0)
}
