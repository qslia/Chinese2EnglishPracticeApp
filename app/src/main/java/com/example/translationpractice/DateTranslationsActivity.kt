package com.example.translationpractice

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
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
import androidx.core.content.ContextCompat

class DateTranslationsActivity : AppCompatActivity() {

    private lateinit var dbHelper: TranslationDbHelper
    private lateinit var date: String
    private lateinit var headerTitle: TextView
    private lateinit var scrollView: ScrollView
    private lateinit var listContainer: LinearLayout
    private lateinit var emptyTextView: TextView
    private lateinit var practiceButton: Button

    // 当前日期词条的内存缓存，删除后直接更新缓存并刷新界面，无需重新查询数据库。
    private var cachedTranslations: List<Translation> = emptyList()

    private val dataChangeReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            reloadTranslations()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        ThemeManager.applyTheme(this)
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

    override fun onStart() {
        super.onStart()
        ContextCompat.registerReceiver(
            this,
            dataChangeReceiver,
            IntentFilter(WebAdminServerManager.ACTION_DATA_CHANGED),
            ContextCompat.RECEIVER_NOT_EXPORTED,
        )
    }

    override fun onResume() {
        super.onResume()
        reloadTranslations()
    }

    override fun onStop() {
        unregisterReceiver(dataChangeReceiver)
        super.onStop()
    }

    override fun onDestroy() {
        if (::dbHelper.isInitialized) {
            dbHelper.close()
        }
        super.onDestroy()
    }

    private fun reloadTranslations() {
        cachedTranslations = dbHelper.getTranslationsByDate(date)
        renderTranslations()
    }

    private fun renderTranslations() {
        val translations = cachedTranslations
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
        translations.forEach { item ->
            val row = inflater.inflate(R.layout.item_date_translation, listContainer, false)
            row.findViewById<TextView>(R.id.itemIndexTextView).text =
                getString(R.string.item_index_format, item.id)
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
        if (!dbHelper.deleteTranslationAndRenumber(item.id)) {
            Toast.makeText(this, R.string.delete_failed, Toast.LENGTH_SHORT).show()
            return
        }
        // 与数据库的重新编号保持一致：删除项之后的 id 全部减 1。
        cachedTranslations = cachedTranslations
            .filterNot { it.id == item.id }
            .map { if (it.id > item.id) it.copy(id = it.id - 1) else it }
        Toast.makeText(this, R.string.deleted, Toast.LENGTH_SHORT).show()
        renderTranslations()
    }

    companion object {
        const val EXTRA_DATE = "import_date"
    }
}
