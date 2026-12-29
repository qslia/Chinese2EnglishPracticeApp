package com.example.translationpractice

import android.os.Bundle
import android.util.Log
import android.view.View
import android.widget.Button
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import java.io.IOException

class MainActivity : AppCompatActivity() {

    private data class Translation(val chinese: String, val english: String)

    private lateinit var chineseTextView: TextView
    private lateinit var showEnglishButton: Button
    private lateinit var englishTextView: TextView
    private lateinit var previousButton: Button
    private lateinit var nextButton: Button

    private var translations: List<Translation> = emptyList()
    private var currentIndex = 0
    private var isEnglishVisible = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        chineseTextView = findViewById(R.id.chineseTextView)
        showEnglishButton = findViewById(R.id.showEnglishButton)
        englishTextView = findViewById(R.id.englishTextView)
        previousButton = findViewById(R.id.previousButton)
        nextButton = findViewById(R.id.nextButton)

        translations = loadTranslations()

        if (translations.isEmpty()) {
            showEmptyState()
            return
        }

        currentIndex = (savedInstanceState?.getInt(KEY_CURRENT_INDEX, 0) ?: 0)
            .coerceIn(0, translations.lastIndex)
        isEnglishVisible = savedInstanceState?.getBoolean(KEY_ENGLISH_VISIBLE, false) ?: false
        renderCurrentTranslation()

        showEnglishButton.setOnClickListener {
            isEnglishVisible = !isEnglishVisible
            englishTextView.visibility = if (isEnglishVisible) View.VISIBLE else View.INVISIBLE
            showEnglishButton.text = if (isEnglishVisible) "隐藏英文" else getString(R.string.show_english)
        }

        previousButton.setOnClickListener { showPreviousTranslation() }
        nextButton.setOnClickListener { showNextTranslation() }

        chineseTextView.setOnLongClickListener {
            showNextTranslation()
            true
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putInt(KEY_CURRENT_INDEX, currentIndex)
        outState.putBoolean(KEY_ENGLISH_VISIBLE, isEnglishVisible)
    }

    /**
     * 从 assets/translations.txt 读取素材，每行格式为“中文|英文”。
     * 空行以及格式不正确的行会被忽略。
     */
    private fun loadTranslations(): List<Translation> {
        val result = mutableListOf<Translation>()

        try {
            assets.open(TRANSLATIONS_FILE).bufferedReader().useLines { lines ->
                lines.forEach { rawLine ->
                    parseTranslation(rawLine)?.let(result::add)
                }
            }
        } catch (e: IOException) {
            Log.e(TAG, "Unable to read $TRANSLATIONS_FILE", e)
        }

        return result
    }

    private fun parseTranslation(rawLine: String): Translation? {
        val line = rawLine.trim()
        if (line.isEmpty()) {
            return null
        }

        val parts = line.split(SEPARATOR, limit = 2)
        if (parts.size != 2) {
            return null
        }

        val chinese = parts[0].trim()
        val english = parts[1].trim()
        if (chinese.isEmpty() || english.isEmpty()) {
            return null
        }

        return Translation(chinese, english)
    }

    private fun showPreviousTranslation() {
        currentIndex = (currentIndex - 1 + translations.size) % translations.size
        isEnglishVisible = false
        renderCurrentTranslation()
    }

    private fun showNextTranslation() {
        currentIndex = (currentIndex + 1) % translations.size
        isEnglishVisible = false
        renderCurrentTranslation()
    }

    private fun renderCurrentTranslation() {
        val item = translations[currentIndex]
        chineseTextView.text = item.chinese
        englishTextView.text = item.english
        englishTextView.visibility = if (isEnglishVisible) View.VISIBLE else View.INVISIBLE
    }

    private fun showEmptyState() {
        chineseTextView.text = getString(R.string.empty_translations_message)
        showEnglishButton.isEnabled = false
        previousButton.isEnabled = false
        nextButton.isEnabled = false
        englishTextView.visibility = View.INVISIBLE
        chineseTextView.setOnLongClickListener(null)
    }

    companion object {
        private const val TAG = "MainActivity"
        private const val TRANSLATIONS_FILE = "translations.txt"
        private const val SEPARATOR = "|"
        private const val KEY_CURRENT_INDEX = "current_index"
        private const val KEY_ENGLISH_VISIBLE = "english_visible"
    }
}
