package com.example.translationpractice

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {

    private lateinit var dbHelper: TranslationDbHelper

    private lateinit var chineseTextView: TextView
    private lateinit var showEnglishButton: Button
    private lateinit var englishTextView: TextView
    private lateinit var previousButton: Button
    private lateinit var nextButton: Button
    private lateinit var importButton: Button

    private var translations: List<Translation> = emptyList()
    private var currentIndex = 0
    private var isEnglishVisible = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        applyEdgeToEdgeInsets(
            root = findViewById(R.id.mainRoot),
            header = findViewById(R.id.headerBar),
        )
        dbHelper = TranslationDbHelper(this)

        chineseTextView = findViewById(R.id.chineseTextView)
        showEnglishButton = findViewById(R.id.showEnglishButton)
        englishTextView = findViewById(R.id.englishTextView)
        previousButton = findViewById(R.id.previousButton)
        nextButton = findViewById(R.id.nextButton)
        importButton = findViewById(R.id.importButton)

        currentIndex = savedInstanceState?.getInt(KEY_CURRENT_INDEX, 0) ?: 0
        isEnglishVisible = savedInstanceState?.getBoolean(KEY_ENGLISH_VISIBLE, false) ?: false

        showEnglishButton.setOnClickListener {
            if (translations.isEmpty()) {
                return@setOnClickListener
            }
            isEnglishVisible = !isEnglishVisible
            renderEnglishVisibility()
        }
        previousButton.setOnClickListener { showPreviousTranslation() }
        nextButton.setOnClickListener { showNextTranslation() }

        chineseTextView.setOnLongClickListener {
            if (translations.isEmpty()) {
                return@setOnLongClickListener false
            }
            showNextTranslation()
            true
        }

        importButton.setOnClickListener {
            startActivity(Intent(this, ImportActivity::class.java))
        }

        refreshTranslations()
    }

    override fun onResume() {
        super.onResume()
        // 从导入页面返回后刷新词条列表。
        refreshTranslations()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putInt(KEY_CURRENT_INDEX, currentIndex)
        outState.putBoolean(KEY_ENGLISH_VISIBLE, isEnglishVisible)
    }

    override fun onDestroy() {
        dbHelper.close()
        super.onDestroy()
    }

    private fun refreshTranslations() {
        translations = dbHelper.getAllTranslations()

        if (translations.isEmpty()) {
            showEmptyState()
            return
        }

        currentIndex = currentIndex.coerceIn(0, translations.lastIndex)
        setControlsEnabled(true)
        renderCurrentTranslation()
    }

    private fun showPreviousTranslation() {
        if (translations.isEmpty()) {
            return
        }
        currentIndex = (currentIndex - 1 + translations.size) % translations.size
        isEnglishVisible = false
        renderCurrentTranslation()
    }

    private fun showNextTranslation() {
        if (translations.isEmpty()) {
            return
        }
        currentIndex = (currentIndex + 1) % translations.size
        isEnglishVisible = false
        renderCurrentTranslation()
    }

    private fun renderCurrentTranslation() {
        val item = translations[currentIndex]
        chineseTextView.text = item.chinese
        englishTextView.text = item.english
        renderEnglishVisibility()
    }

    private fun renderEnglishVisibility() {
        englishTextView.visibility = if (isEnglishVisible) View.VISIBLE else View.INVISIBLE
        showEnglishButton.text = if (isEnglishVisible) {
            getString(R.string.hide_english)
        } else {
            getString(R.string.show_english)
        }
    }

    private fun hideEnglish() {
        isEnglishVisible = false
        englishTextView.visibility = View.INVISIBLE
        showEnglishButton.text = getString(R.string.show_english)
    }

    private fun showEmptyState() {
        currentIndex = 0
        chineseTextView.text = getString(R.string.empty_translations_message)
        setControlsEnabled(false)
        hideEnglish()
    }

    private fun setControlsEnabled(enabled: Boolean) {
        showEnglishButton.isEnabled = enabled
        previousButton.isEnabled = enabled
        nextButton.isEnabled = enabled
    }

    companion object {
        private const val KEY_CURRENT_INDEX = "current_index"
        private const val KEY_ENGLISH_VISIBLE = "english_visible"
    }
}
