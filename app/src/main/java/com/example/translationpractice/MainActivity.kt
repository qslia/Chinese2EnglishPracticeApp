package com.example.translationpractice

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.MotionEvent
import android.view.View
import android.widget.Button
import android.widget.ImageButton
import android.widget.SeekBar
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat

class MainActivity : AppCompatActivity() {

    private lateinit var dbHelper: TranslationDbHelper

    private lateinit var chineseTextView: TextView
    private lateinit var showEnglishButton: Button
    private lateinit var englishTextView: TextView
    private lateinit var previousButton: Button
    private lateinit var nextButton: Button
    private lateinit var importButton: Button
    private lateinit var calendarButton: Button
    private lateinit var webAdminButton: Button
    private lateinit var headerTitle: TextView
    private lateinit var backButton: ImageButton
    private lateinit var topBar: View
    private lateinit var progressContainer: View
    private lateinit var progressBar: SeekBar
    private lateinit var progressTextView: TextView
    private lateinit var introScrollView: View
    private lateinit var controlsRow: View
    private lateinit var helpButton: TextView
    private lateinit var themeButton: TextView
    private lateinit var donateButton: TextView

    private var practiceDate: String? = null
    private var translations: List<Translation> = emptyList()
    private var totalTranslationCount = 0
    private var currentIndex = 0
    private var isEnglishVisible = false

    private val repeatHandler = Handler(Looper.getMainLooper())
    private val repeatRunnables = mutableListOf<Runnable>()

    private val dataChangeReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            refreshTranslations()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        ThemeManager.applyTheme(this)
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
        calendarButton = findViewById(R.id.calendarButton)
        webAdminButton = findViewById(R.id.webAdminButton)
        headerTitle = findViewById(R.id.headerTitle)
        backButton = findViewById(R.id.backButton)
        topBar = findViewById(R.id.topBar)
        progressContainer = findViewById(R.id.progressContainer)
        progressBar = findViewById(R.id.progressBar)
        progressTextView = findViewById(R.id.progressTextView)
        introScrollView = findViewById(R.id.introScrollView)
        controlsRow = findViewById(R.id.controlsRow)
        helpButton = findViewById(R.id.helpButton)
        themeButton = findViewById(R.id.themeButton)
        donateButton = findViewById(R.id.donateButton)

        practiceDate = intent.getStringExtra(EXTRA_PRACTICE_DATE)
        configureHeader()

        if (savedInstanceState != null) {
            currentIndex = savedInstanceState.getInt(KEY_CURRENT_INDEX, 0)
            isEnglishVisible = savedInstanceState.getBoolean(KEY_ENGLISH_VISIBLE, false)
        } else {
            currentIndex = getPreferences(MODE_PRIVATE).getInt(currentIndexKey(), 0)
            isEnglishVisible = false
        }

        showEnglishButton.setOnClickListener {
            if (translations.isEmpty()) {
                return@setOnClickListener
            }
            isEnglishVisible = !isEnglishVisible
            renderEnglishVisibility()
        }
        setRepeatOnHold(previousButton) { showPreviousTranslation() }
        setRepeatOnHold(nextButton) { showNextTranslation() }

        progressBar.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar, progress: Int, fromUser: Boolean) {
                if (fromUser) {
                    selectTranslation(progress)
                }
            }

            override fun onStartTrackingTouch(seekBar: SeekBar) = Unit

            override fun onStopTrackingTouch(seekBar: SeekBar) = Unit
        })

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
        calendarButton.setOnClickListener {
            startActivity(Intent(this, CalendarActivity::class.java))
        }
        webAdminButton.setOnClickListener {
            startActivity(Intent(this, WebAdminActivity::class.java))
        }
        helpButton.setOnClickListener { showHelpDialog() }
        themeButton.setOnClickListener { showThemeDialog() }
        donateButton.setOnClickListener { showDonateDialog() }

        refreshTranslations()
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
        // 从导入页面返回后刷新词条列表。
        refreshTranslations()
    }

    override fun onStop() {
        unregisterReceiver(dataChangeReceiver)
        super.onStop()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putInt(KEY_CURRENT_INDEX, currentIndex)
        outState.putBoolean(KEY_ENGLISH_VISIBLE, isEnglishVisible)
    }

    override fun onPause() {
        super.onPause()
        saveCurrentIndex()
        repeatRunnables.forEach { repeatHandler.removeCallbacks(it) }
        previousButton.isPressed = false
        nextButton.isPressed = false
    }

    override fun onDestroy() {
        dbHelper.close()
        super.onDestroy()
    }

    /**
     * 单击触发一次；按住超过一小段时间后持续触发，松开或取消时停止。
     */
    private fun setRepeatOnHold(button: Button, action: () -> Unit) {
        var repeated = false
        val repeatRunnable = object : Runnable {
            override fun run() {
                repeated = true
                action()
                repeatHandler.postDelayed(this, REPEAT_INTERVAL_MS)
            }
        }
        repeatRunnables += repeatRunnable

        button.setOnTouchListener { view, event ->
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    repeated = false
                    view.isPressed = true
                    repeatHandler.postDelayed(repeatRunnable, LONG_PRESS_DELAY_MS)
                    true
                }
                MotionEvent.ACTION_UP -> {
                    view.isPressed = false
                    repeatHandler.removeCallbacks(repeatRunnable)
                    if (!repeated) {
                        view.performClick()
                    }
                    true
                }
                MotionEvent.ACTION_CANCEL -> {
                    view.isPressed = false
                    repeatHandler.removeCallbacks(repeatRunnable)
                    true
                }
                else -> false
            }
        }
        button.setOnClickListener { action() }
    }

    private fun configureHeader() {
        val date = practiceDate
        if (date != null) {
            headerTitle.text = getString(R.string.practice_date_title, date)
            backButton.visibility = View.VISIBLE
            backButton.setOnClickListener { finish() }
            topBar.visibility = View.GONE
        } else {
            headerTitle.setText(R.string.app_name)
            backButton.visibility = View.GONE
            topBar.visibility = View.VISIBLE
        }
    }

    private fun refreshTranslations() {
        val date = practiceDate
        translations = if (date != null) {
            totalTranslationCount = dbHelper.getTranslationCountUpToDate(date)
            dbHelper.getTranslationsByDate(date)
        } else {
            dbHelper.getAllTranslations().also {
                totalTranslationCount = it.size
            }
        }

        if (translations.isEmpty()) {
            showEmptyState()
            return
        }

        introScrollView.visibility = View.GONE
        chineseTextView.visibility = View.VISIBLE
        controlsRow.visibility = View.VISIBLE
        currentIndex = currentIndex.coerceIn(0, translations.lastIndex)
        setControlsEnabled(true)
        renderCurrentTranslation()
    }

    private fun showHelpDialog() {
        AlertDialog.Builder(this)
            .setTitle(R.string.help)
            .setMessage(R.string.home_intro_body)
            .setPositiveButton(android.R.string.ok, null)
            .show()
    }

    private fun showThemeDialog() {
        val options = ThemeManager.getOptions()
        val labels = options.map { getString(it.labelRes) }.toTypedArray()
        val checked = ThemeManager.indexOf(ThemeManager.getTheme(this))
        AlertDialog.Builder(this)
            .setTitle(R.string.theme_dialog_title)
            .setSingleChoiceItems(labels, checked) { dialog, which ->
                val selected = options[which].id
                dialog.dismiss()
                if (selected != ThemeManager.getTheme(this)) {
                    ThemeManager.setTheme(this, selected)
                    recreate()
                }
            }
            .setNegativeButton(R.string.cancel, null)
            .show()
    }

    private fun showDonateDialog() {
        val content = layoutInflater.inflate(R.layout.dialog_donate, null)
        AlertDialog.Builder(this)
            .setTitle(R.string.donate_title)
            .setView(content)
            .setPositiveButton(R.string.close, null)
            .show()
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

    /**
     * 拖动进度条时跳转到对应位置的词条。
     */
    private fun selectTranslation(index: Int) {
        if (translations.isEmpty()) {
            return
        }
        val target = index.coerceIn(0, translations.lastIndex)
        if (target == currentIndex) {
            return
        }
        currentIndex = target
        isEnglishVisible = false
        renderCurrentTranslation()
    }

    private fun renderCurrentTranslation() {
        val item = translations[currentIndex]
        chineseTextView.text = item.chinese
        englishTextView.text = item.english
        renderEnglishVisibility()
        renderProgress()
        saveCurrentIndex()
    }

    private fun currentIndexKey(): String {
        val date = practiceDate
        return if (date == null) KEY_HOME_CURRENT_INDEX else "$KEY_DATE_CURRENT_INDEX_PREFIX$date"
    }

    private fun saveCurrentIndex() {
        if (translations.isEmpty()) {
            return
        }
        getPreferences(MODE_PRIVATE)
            .edit()
            .putInt(currentIndexKey(), currentIndex)
            .apply()
    }

    private fun renderProgress() {
        progressContainer.visibility = View.VISIBLE
        progressBar.max = translations.lastIndex.coerceAtLeast(0)
        progressBar.progress = currentIndex
        val item = translations[currentIndex]
        progressTextView.text = getString(
            R.string.progress_position,
            item.id.toInt(),
            totalTranslationCount.coerceAtLeast(translations.size),
        )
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
        progressContainer.visibility = View.GONE
        setControlsEnabled(false)
        hideEnglish()

        if (practiceDate == null) {
            // 首页没有内容时展示使用说明。
            introScrollView.visibility = View.VISIBLE
            chineseTextView.visibility = View.GONE
            englishTextView.visibility = View.GONE
            controlsRow.visibility = View.GONE
            return
        }

        introScrollView.visibility = View.GONE
        chineseTextView.visibility = View.VISIBLE
        controlsRow.visibility = View.VISIBLE
        chineseTextView.text = getString(R.string.empty_date_translations_message)
    }

    private fun setControlsEnabled(enabled: Boolean) {
        showEnglishButton.isEnabled = enabled
        previousButton.isEnabled = enabled
        nextButton.isEnabled = enabled
    }

    companion object {
        const val EXTRA_PRACTICE_DATE = "practice_date"
        private const val KEY_CURRENT_INDEX = "current_index"
        private const val KEY_ENGLISH_VISIBLE = "english_visible"
        private const val KEY_HOME_CURRENT_INDEX = "home_current_index"
        private const val KEY_DATE_CURRENT_INDEX_PREFIX = "date_current_index_"
        private const val LONG_PRESS_DELAY_MS = 400L
        private const val REPEAT_INTERVAL_MS = 150L
    }
}
