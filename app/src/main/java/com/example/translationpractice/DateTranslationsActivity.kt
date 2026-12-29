package com.example.translationpractice

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.widget.Button
import android.widget.ImageButton
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity

class DateTranslationsActivity : AppCompatActivity() {

    private lateinit var dbHelper: TranslationDbHelper
    private lateinit var date: String
    private lateinit var headerTitle: TextView
    private lateinit var scrollView: ScrollView
    private lateinit var listContainer: LinearLayout
    private lateinit var emptyTextView: TextView
    private lateinit var practiceButton: Button

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        date = intent.getStringExtra(EXTRA_DATE).orEmpty()
        if (date.isEmpty()) {
            finish()
            return
        }

        setContentView(R.layout.activity_date_translations)
        applyEdgeToEdgeInsets(
            root = findViewById(R.id.dateTranslationsRoot),
            header = findViewById(R.id.headerBar),
        )
        dbHelper = TranslationDbHelper(this)

        headerTitle = findViewById(R.id.headerTitle)
        scrollView = findViewById(R.id.scrollView)
        listContainer = findViewById(R.id.listContainer)
        emptyTextView = findViewById(R.id.emptyTextView)
        practiceButton = findViewById(R.id.practiceButton)

        findViewById<ImageButton>(R.id.backButton).setOnClickListener { finish() }
        practiceButton.setOnClickListener {
            startActivity(
                Intent(this, MainActivity::class.java)
                    .putExtra(MainActivity.EXTRA_PRACTICE_DATE, date)
            )
        }
    }

    override fun onResume() {
        super.onResume()
        loadTranslations()
    }

    override fun onDestroy() {
        if (::dbHelper.isInitialized) {
            dbHelper.close()
        }
        super.onDestroy()
    }

    private fun loadTranslations() {
        val translations = dbHelper.getTranslationsByDate(date)
        headerTitle.text = getString(R.string.date_list_title, date, translations.size)
        listContainer.removeAllViews()

        if (translations.isEmpty()) {
            scrollView.visibility = View.GONE
            emptyTextView.visibility = View.VISIBLE
            practiceButton.visibility = View.GONE
            return
        }

        scrollView.visibility = View.VISIBLE
        emptyTextView.visibility = View.GONE
        practiceButton.visibility = View.VISIBLE

        val inflater = LayoutInflater.from(this)
        translations.forEachIndexed { index, item ->
            val row = inflater.inflate(R.layout.item_date_translation, listContainer, false)
            row.findViewById<TextView>(R.id.itemIndexTextView).text =
                getString(R.string.item_index_format, index + 1)
            row.findViewById<TextView>(R.id.itemChineseTextView).text = item.chinese
            row.findViewById<TextView>(R.id.itemEnglishTextView).text = item.english
            row.findViewById<Button>(R.id.itemDeleteButton).setOnClickListener {
                deleteTranslation(item)
            }
            listContainer.addView(row)
        }
    }

    private fun deleteTranslation(item: Translation) {
        AlertDialog.Builder(this)
            .setMessage(R.string.delete_confirm_message)
            .setPositiveButton(R.string.delete) { _, _ -> performDelete(item) }
            .setNegativeButton(R.string.cancel, null)
            .show()
    }

    private fun performDelete(item: Translation) {
        if (!dbHelper.deleteTranslation(item.id)) {
            Toast.makeText(this, R.string.delete_failed, Toast.LENGTH_SHORT).show()
            return
        }
        Toast.makeText(this, R.string.deleted, Toast.LENGTH_SHORT).show()
        loadTranslations()
    }

    companion object {
        const val EXTRA_DATE = "import_date"
    }
}
