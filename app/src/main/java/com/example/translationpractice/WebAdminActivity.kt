package com.example.translationpractice

import android.Manifest
import android.content.BroadcastReceiver
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.ImageButton
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat

class WebAdminActivity : AppCompatActivity() {

    private lateinit var statusTextView: TextView
    private lateinit var urlTextView: TextView
    private lateinit var copyButton: Button
    private lateinit var toggleButton: Button
    private lateinit var errorTextView: TextView
    private lateinit var usernameEditText: EditText
    private lateinit var passwordEditText: EditText
    private lateinit var saveCredentialsButton: Button
    private lateinit var easyLinkLabelTextView: TextView
    private lateinit var easyLinkTextView: TextView
    private lateinit var copyEasyLinkButton: Button
    private var pendingStart = false

    private val notificationPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) {
            startWebService()
        }

    private val stateReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            pendingStart = false
            refreshUi()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        ThemeManager.applyTheme(this)
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_web_admin)
        applyEdgeToEdgeInsets(
            root = findViewById(R.id.webAdminRoot),
            header = findViewById(R.id.headerBar),
            handleIme = true,
        )

        statusTextView = findViewById(R.id.statusTextView)
        urlTextView = findViewById(R.id.urlTextView)
        copyButton = findViewById(R.id.copyButton)
        toggleButton = findViewById(R.id.toggleButton)
        errorTextView = findViewById(R.id.errorTextView)
        usernameEditText = findViewById(R.id.usernameEditText)
        passwordEditText = findViewById(R.id.passwordEditText)
        saveCredentialsButton = findViewById(R.id.saveCredentialsButton)
        easyLinkLabelTextView = findViewById(R.id.easyLinkLabelTextView)
        easyLinkTextView = findViewById(R.id.easyLinkTextView)
        copyEasyLinkButton = findViewById(R.id.copyEasyLinkButton)

        WebAdminServerManager.getEasyCredentials(this)?.let { (username, password) ->
            usernameEditText.setText(username)
            passwordEditText.setText(password)
        }

        findViewById<ImageButton>(R.id.backButton).setOnClickListener { finish() }
        copyButton.setOnClickListener {
            val url = WebAdminServerManager.currentUrl() ?: return@setOnClickListener
            val clipboard = getSystemService(ClipboardManager::class.java)
            clipboard?.setPrimaryClip(ClipData.newPlainText(getString(R.string.web_admin), url))
            Toast.makeText(this, R.string.web_admin_copied, Toast.LENGTH_SHORT).show()
        }
        copyEasyLinkButton.setOnClickListener {
            val easyLink = WebAdminServerManager.currentEasyLink() ?: return@setOnClickListener
            val clipboard = getSystemService(ClipboardManager::class.java)
            clipboard?.setPrimaryClip(ClipData.newPlainText(getString(R.string.web_admin), easyLink))
            Toast.makeText(this, R.string.web_admin_easy_link_copied, Toast.LENGTH_SHORT).show()
        }
        saveCredentialsButton.setOnClickListener {
            saveCredentials(showFeedback = true)
        }
        toggleButton.setOnClickListener {
            if (WebAdminServerManager.isRunning()) {
                WebAdminService.stop(this)
            } else {
                startWithPermission()
            }
        }
        refreshUi()
    }

    override fun onStart() {
        super.onStart()
        ContextCompat.registerReceiver(
            this,
            stateReceiver,
            IntentFilter(WebAdminServerManager.ACTION_STATE_CHANGED),
            ContextCompat.RECEIVER_NOT_EXPORTED,
        )
        refreshUi()
    }

    override fun onStop() {
        unregisterReceiver(stateReceiver)
        super.onStop()
    }

    private fun startWithPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.POST_NOTIFICATIONS,
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            return
        }
        startWebService()
    }

    private fun startWebService() {
        saveCredentials(showFeedback = false)
        pendingStart = true
        WebAdminService.start(this)
        refreshUi()
    }

    private fun saveCredentials(showFeedback: Boolean): Boolean {
        val saved = WebAdminServerManager.saveEasyCredentials(
            this,
            usernameEditText.text.toString(),
            passwordEditText.text.toString(),
        )
        if (saved) {
            if (showFeedback) {
                Toast.makeText(this, R.string.web_admin_credentials_saved, Toast.LENGTH_SHORT).show()
            }
            refreshUi()
        } else if (showFeedback) {
            Toast.makeText(this, R.string.web_admin_credentials_required, Toast.LENGTH_SHORT).show()
        }
        return saved
    }

    private fun refreshUi() {
        val running = WebAdminServerManager.isRunning()
        val url = WebAdminServerManager.currentUrl()
        val easyLink = if (running) WebAdminServerManager.currentEasyLink() else null
        val hasCredentials = WebAdminServerManager.hasEasyCredentials(this)
        val error = WebAdminServerManager.lastError()

        statusTextView.setText(
            when {
                pendingStart && !running -> R.string.web_admin_starting
                running -> R.string.web_admin_running
                else -> R.string.web_admin_stopped
            }
        )
        if (running && !url.isNullOrEmpty()) {
            urlTextView.text = url
            urlTextView.visibility = View.VISIBLE
            copyButton.visibility = View.VISIBLE
        } else {
            urlTextView.visibility = View.GONE
            copyButton.visibility = View.GONE
        }
        if (hasCredentials && !easyLink.isNullOrEmpty()) {
            easyLinkLabelTextView.visibility = View.VISIBLE
            easyLinkTextView.text = easyLink
            easyLinkTextView.visibility = View.VISIBLE
            copyEasyLinkButton.visibility = View.VISIBLE
        } else {
            easyLinkLabelTextView.visibility = View.GONE
            easyLinkTextView.visibility = View.GONE
            copyEasyLinkButton.visibility = View.GONE
        }
        toggleButton.setText(
            if (running) R.string.web_admin_stop else R.string.web_admin_start
        )
        if (!running && !pendingStart && !error.isNullOrEmpty()) {
            errorTextView.text = error
            errorTextView.visibility = View.VISIBLE
        } else {
            errorTextView.visibility = View.GONE
        }
    }
}
