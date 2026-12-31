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
import android.widget.ScrollView
import android.widget.SeekBar
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat

class MainActivity : AppCompatActivity() {

    private lateinit var dbHelper: TranslationDbHelper

    private lateinit var sentenceScrollView: ScrollView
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
    private lateinit var reviewViewedButton: Button

    private var practiceDate: String? = null
    private var translations: List<Translation> = emptyList()
    private var totalTranslationCount = 0
    private var viewedTodayCount = 0
    private var currentIndex = 0
    private var isEnglishVisible = false
    private var isReviewMode = false
    private var pendingRestoreSentenceId: Long? = null
    private var preservedViewedSentenceId: Long? = null

    private val repeatHandler = Handler(Looper.getMainLooper())
    private val repeatRunnables = mutableListOf<Runnable>()

    private val dataChangeReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            preserveCurrentSentence()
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

        sentenceScrollView = findViewById(R.id.sentenceScrollView)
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
        reviewViewedButton = findViewById(R.id.reviewViewedButton)

        practiceDate = intent.getStringExtra(EXTRA_PRACTICE_DATE)
        configureHeader()

        if (savedInstanceState != null) {
            currentIndex = savedInstanceState.getInt(KEY_CURRENT_INDEX, 0)
            isEnglishVisible = savedInstanceState.getBoolean(KEY_ENGLISH_VISIBLE, false)
            isReviewMode = savedInstanceState.getBoolean(KEY_REVIEW_MODE, false)
            preservedViewedSentenceId = savedInstanceState
                .getLong(KEY_CURRENT_SENTENCE_ID, -1L)
                .takeIf { it > 0L }
        } else {
            pendingRestoreSentenceId = getPreferences(MODE_PRIVATE)
                .getLong(currentSentenceKey(), -1L)
                .takeIf { it > 0L }
            currentIndex = 0
            isEnglishVisible = false
        }

        showEnglishButton.setOnClickListener {
            if (translations.isEmpty()) {
                return@setOnClickListener
            }
            isEnglishVisible = !isEnglishVisible
            if (isEnglishVisible) {
                markCurrentTranslationViewed()
            }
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
        reviewViewedButton.setOnClickListener {
            isReviewMode = !isReviewMode
            preservedViewedSentenceId = null
            pendingRestoreSentenceId = null
            currentIndex = 0
            isEnglishVisible = false
            refreshTranslations()
        }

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
        // 从导入页面返回后刷新词条列表，并保留当前正在查看的句子。
        preserveCurrentSentence()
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
        outState.putLong(KEY_CURRENT_SENTENCE_ID, translations.getOrNull(currentIndex)?.id ?: -1L)
        outState.putBoolean(KEY_REVIEW_MODE, isReviewMode)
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

    /**
     * 刷新列表前记录当前句子，避免网页端修改后刷新时因“今日已看”过滤而自动跳到下一句。
     */
    private fun preserveCurrentSentence() {
        translations.getOrNull(currentIndex)?.let { preservedViewedSentenceId = it.id }
    }

    private fun refreshTranslations() {
        val date = practiceDate
        val today = DateFormats.today()
        val scopeTranslations = if (date != null) {
            totalTranslationCount = dbHelper.getTranslationCountUpToDate(date)
            dbHelper.getTranslationsByDate(date)
        } else {
            dbHelper.getAllTranslations().also {
                totalTranslationCount = it.size
            }
        }
        val viewedToday = scopeTranslations.filter { it.lastViewedDate == today }
        if (isReviewMode && viewedToday.isEmpty()) {
            isReviewMode = false
        }
        viewedTodayCount = viewedToday.size
        updateReviewButton()

        val unviewed = scopeTranslations.filter { it.lastViewedDate != today }
        val preservedId = preservedViewedSentenceId
        translations = if (isReviewMode) {
            viewedToday
        } else if (preservedId != null &&
            scopeTranslations.any { it.id == preservedId && it.lastViewedDate == today }
        ) {
            // 配置变更、切换主题或网页端修改后保留当前正在查看的句子，避免已标记的句子突然消失。
            scopeTranslations.filter { it.lastViewedDate != today || it.id == preservedId }
        } else {
            unviewed
        }

        if (translations.isEmpty()) {
            showEmptyState(allViewedToday = !isReviewMode && scopeTranslations.isNotEmpty())
            return
        }

        introScrollView.visibility = View.GONE
        sentenceScrollView.visibility = View.VISIBLE
        chineseTextView.visibility = View.VISIBLE
        controlsRow.visibility = View.VISIBLE
        pendingRestoreSentenceId?.let { savedId ->
            val savedIndex = translations.indexOfFirst { it.id == savedId }
            if (savedIndex >= 0) {
                currentIndex = savedIndex
            }
            pendingRestoreSentenceId = null
        }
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

    private fun updateReviewButton() {
        if (viewedTodayCount <= 0) {
            reviewViewedButton.visibility = View.GONE
            return
        }
        reviewViewedButton.visibility = View.VISIBLE
        reviewViewedButton.text = if (isReviewMode) {
            getString(R.string.back_to_today_practice)
        } else {
            getString(R.string.review_viewed_today_count, viewedTodayCount)
        }
    }

    private fun markCurrentTranslationViewed() {
        if (isReviewMode) {
            return
        }
        val item = translations.getOrNull(currentIndex) ?: return
        val today = DateFormats.today()
        if (item.lastViewedDate == today) {
            return
        }
        if (dbHelper.markTranslationViewed(item.id, today)) {
            translations = translations.map {
                if (it.id == item.id) it.copy(lastViewedDate = today) else it
            }
            viewedTodayCount += 1
            updateReviewButton()
        }
    }

    private fun showPreviousTranslation() {
        moveTranslation(-1)
    }

    private fun showNextTranslation() {
        moveTranslation(1)
    }

    private fun moveTranslation(direction: Int) {
        if (translations.isEmpty()) {
            return
        }
        if (isReviewMode) {
            currentIndex = (currentIndex + direction + translations.size) % translations.size
            isEnglishVisible = false
            renderCurrentTranslation()
            return
        }
        preservedViewedSentenceId = null
        val today = DateFormats.today()
        val size = translations.size
        var candidate = (currentIndex + direction + size) % size
        for (step in 0 until size) {
            val item = translations[candidate]
            if (item.lastViewedDate != today) {
                val targetId = item.id
                translations = translations.filter { it.lastViewedDate != today }
                currentIndex = translations.indexOfFirst { it.id == targetId }.coerceAtLeast(0)
                isEnglishVisible = false
                renderCurrentTranslation()
                return
            }
            candidate = (candidate + direction + size) % size
        }
        translations = emptyList()
        currentIndex = 0
        isEnglishVisible = false
        showEmptyState(allViewedToday = true)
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
        if (isReviewMode) {
            currentIndex = target
            isEnglishVisible = false
            renderCurrentTranslation()
            return
        }
        preservedViewedSentenceId = null
        val today = DateFormats.today()
        val targetItem = translations[target]
        val remaining = translations.filter { it.lastViewedDate != today }
        if (remaining.isEmpty()) {
            translations = emptyList()
            currentIndex = 0
            isEnglishVisible = false
            showEmptyState(allViewedToday = true)
            return
        }
        translations = remaining
        currentIndex = remaining.indexOfFirst { it.id == targetItem.id }
            .takeIf { it >= 0 }
            ?: target.coerceIn(0, translations.lastIndex)
        isEnglishVisible = false
        renderCurrentTranslation()
    }

    private fun renderCurrentTranslation() {
        val item = translations[currentIndex]
        chineseTextView.text = item.chinese
        englishTextView.text = item.english
        renderEnglishVisibility()
        resetSentenceScroll()
        renderProgress()
        saveCurrentIndex()
    }

    private fun currentSentenceKey(): String {
        val date = practiceDate
        return if (date == null) {
            KEY_HOME_CURRENT_SENTENCE_ID
        } else {
            "$KEY_DATE_CURRENT_SENTENCE_ID_PREFIX$date"
        }
    }

    private fun saveCurrentIndex() {
        if (translations.isEmpty()) {
            return
        }
        getPreferences(MODE_PRIVATE)
            .edit()
            .putLong(currentSentenceKey(), translations[currentIndex].id)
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
        englishTextView.visibility = if (isEnglishVisible) View.VISIBLE else View.GONE
        showEnglishButton.text = if (isEnglishVisible) {
            getString(R.string.hide_english)
        } else {
            getString(R.string.show_english)
        }
        // 内容高度变化后刷新滚动条，确保只有超出可视区域时才显示。
        sentenceScrollView.invalidate()
    }

    private fun hideEnglish() {
        isEnglishVisible = false
        englishTextView.visibility = View.GONE
        showEnglishButton.text = getString(R.string.show_english)
    }

    private fun resetSentenceScroll() {
        sentenceScrollView.scrollTo(0, 0)
        sentenceScrollView.invalidate()
    }

    private fun showEmptyState(allViewedToday: Boolean = false) {
        currentIndex = 0
        progressContainer.visibility = View.GONE
        setControlsEnabled(false)
        hideEnglish()

        if (!allViewedToday && practiceDate == null) {
            // 首页没有内容时展示使用说明。
            introScrollView.visibility = View.VISIBLE
            sentenceScrollView.visibility = View.GONE
            chineseTextView.visibility = View.GONE
            englishTextView.visibility = View.GONE
            controlsRow.visibility = View.GONE
            return
        }

        introScrollView.visibility = View.GONE
        sentenceScrollView.visibility = View.VISIBLE
        chineseTextView.visibility = View.VISIBLE
        controlsRow.visibility = View.VISIBLE
        chineseTextView.text = getString(
            if (allViewedToday) {
                R.string.all_practiced_today_message
            } else {
                R.string.empty_date_translations_message
            }
        )
        resetSentenceScroll()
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
        private const val KEY_CURRENT_SENTENCE_ID = "current_sentence_id"
        private const val KEY_REVIEW_MODE = "review_mode"
        private const val KEY_HOME_CURRENT_SENTENCE_ID = "home_current_sentence_id"
        private const val KEY_DATE_CURRENT_SENTENCE_ID_PREFIX = "date_current_sentence_id_"
        private const val LONG_PRESS_DELAY_MS = 400L
        private const val REPEAT_INTERVAL_MS = 150L
    }
}
