package com.example.translationpractice

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.util.TypedValue
import android.view.Gravity
import android.widget.Button
import android.widget.FrameLayout
import android.widget.ImageButton
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import java.util.Calendar

class CalendarActivity : AppCompatActivity() {

    private lateinit var dbHelper: TranslationDbHelper
    private lateinit var monthTitleTextView: TextView
    private lateinit var weekdayRow: LinearLayout
    private lateinit var calendarContainer: LinearLayout

    private var importCounts: Map<String, Int> = emptyMap()
    private var displayedYear = 0
    private var displayedMonth = 0

    private var primaryColor = 0
    private var onPrimaryColor = 0
    private var primaryTextColor = 0
    private var secondaryTextColor = 0

    private val dataChangeReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            reloadImportCounts()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        ThemeManager.applyTheme(this)
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_calendar)
        applyEdgeToEdgeInsets(
            root = findViewById(R.id.calendarRoot),
            header = findViewById(R.id.headerBar),
        )
        findViewById<ImageButton>(R.id.backButton).setOnClickListener { finish() }
        dbHelper = TranslationDbHelper(this)

        val today = Calendar.getInstance()
        displayedYear = today.get(Calendar.YEAR)
        displayedMonth = today.get(Calendar.MONTH)

        primaryColor = resolveThemeColor(androidx.appcompat.R.attr.colorPrimary)
        onPrimaryColor = resolveThemeColor(com.google.android.material.R.attr.colorOnPrimary)
        primaryTextColor = resolveThemeColor(android.R.attr.textColorPrimary)
        secondaryTextColor = resolveThemeColor(android.R.attr.textColorSecondary)

        monthTitleTextView = findViewById(R.id.monthTitleTextView)
        weekdayRow = findViewById(R.id.weekdayRow)
        calendarContainer = findViewById(R.id.calendarContainer)

        setupWeekdayRow()

        findViewById<Button>(R.id.previousMonthButton).setOnClickListener {
            changeMonth(-1)
        }
        findViewById<Button>(R.id.nextMonthButton).setOnClickListener {
            changeMonth(1)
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
        reloadImportCounts()
    }

    override fun onStop() {
        unregisterReceiver(dataChangeReceiver)
        super.onStop()
    }

    override fun onDestroy() {
        dbHelper.close()
        super.onDestroy()
    }

    private fun reloadImportCounts() {
        importCounts = dbHelper.getImportCountsByDate()
        renderCalendar()
    }

    private fun setupWeekdayRow() {
        val weekdays = resources.getStringArray(R.array.calendar_weekdays)
        weekdayRow.removeAllViews()
        weekdays.forEach { weekday ->
            val textView = TextView(this).apply {
                text = weekday
                gravity = Gravity.CENTER
                textSize = 14f
                setTextColor(secondaryTextColor)
                layoutParams = LinearLayout.LayoutParams(
                    0,
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    1f,
                )
            }
            weekdayRow.addView(textView)
        }
    }

    private fun changeMonth(delta: Int) {
        displayedMonth += delta
        if (displayedMonth < Calendar.JANUARY) {
            displayedMonth = Calendar.DECEMBER
            displayedYear -= 1
        } else if (displayedMonth > Calendar.DECEMBER) {
            displayedMonth = Calendar.JANUARY
            displayedYear += 1
        }
        renderCalendar()
    }

    private fun renderCalendar() {
        monthTitleTextView.text =
            getString(R.string.month_title_format, displayedYear, displayedMonth + 1)
        calendarContainer.removeAllViews()

        val firstDayCalendar = Calendar.getInstance().apply {
            clear()
            set(displayedYear, displayedMonth, 1)
        }
        // 星期日作为第一列，偏移量为 0..6。
        val firstDayOffset = firstDayCalendar.get(Calendar.DAY_OF_WEEK) - Calendar.SUNDAY
        val daysInMonth = firstDayCalendar.getActualMaximum(Calendar.DAY_OF_MONTH)

        for (row in 0 until CALENDAR_ROWS) {
            val rowLayout = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                )
            }

            for (column in 0 until DAYS_PER_WEEK) {
                val cellIndex = row * DAYS_PER_WEEK + column
                val dayOfMonth = cellIndex - firstDayOffset + 1

                val cell = createDayCell()
                val numberView = cell.getChildAt(0) as TextView

                if (dayOfMonth in 1..daysInMonth) {
                    val dateKey = DateFormats.formatDate(displayedYear, displayedMonth, dayOfMonth)
                    val count = importCounts[dateKey] ?: 0
                    numberView.text = dayOfMonth.toString()

                    if (count > 0) {
                        numberView.background = GradientDrawable().apply {
                            shape = GradientDrawable.OVAL
                            setColor(primaryColor)
                        }
                        numberView.setTextColor(onPrimaryColor)
                        cell.contentDescription = getString(
                            R.string.calendar_imported_day_description,
                            dateKey,
                            count,
                        )
                        cell.setOnClickListener {
                            startActivity(
                                Intent(this, DateTranslationsActivity::class.java)
                                    .putExtra(DateTranslationsActivity.EXTRA_DATE, dateKey)
                            )
                        }
                    } else {
                        numberView.setTextColor(primaryTextColor)
                    }
                }

                rowLayout.addView(cell)
            }

            calendarContainer.addView(rowLayout)
        }
    }

    private fun createDayCell(): FrameLayout {
        val cell = FrameLayout(this).apply {
            layoutParams = LinearLayout.LayoutParams(0, dp(52), 1f)
        }
        val numberView = TextView(this).apply {
            gravity = Gravity.CENTER
            textSize = 16f
            layoutParams = FrameLayout.LayoutParams(dp(42), dp(42), Gravity.CENTER)
        }
        cell.addView(numberView)
        return cell
    }

    private fun resolveThemeColor(attr: Int): Int {
        val value = TypedValue()
        if (!theme.resolveAttribute(attr, value, true)) {
            return 0
        }
        return if (value.resourceId != 0) {
            ContextCompat.getColor(this, value.resourceId)
        } else {
            value.data
        }
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

    companion object {
        private const val DAYS_PER_WEEK = 7
        private const val CALENDAR_ROWS = 6
    }
}
