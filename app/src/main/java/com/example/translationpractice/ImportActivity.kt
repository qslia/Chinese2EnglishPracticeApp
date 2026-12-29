package com.example.translationpractice

import android.database.sqlite.SQLiteException
import android.net.Uri
import android.os.Bundle
import android.util.Log
import android.widget.Button
import android.widget.EditText
import android.widget.ImageButton
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import java.io.IOException

class ImportActivity : AppCompatActivity() {

    private lateinit var dbHelper: TranslationDbHelper
    private lateinit var importEditText: EditText
    private lateinit var importButton: Button
    private lateinit var pickFileButton: Button

    private val openDocumentLauncher =
        registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
            if (uri != null) {
                loadTextFromUri(uri)
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_import)
        applyEdgeToEdgeInsets(
            root = findViewById(R.id.importRoot),
            header = findViewById(R.id.headerBar),
            handleIme = true,
        )
        dbHelper = TranslationDbHelper(this)

        importEditText = findViewById(R.id.importEditText)
        importButton = findViewById(R.id.importButton)
        pickFileButton = findViewById(R.id.pickFileButton)

        findViewById<ImageButton>(R.id.backButton).setOnClickListener { finish() }
        importButton.setOnClickListener { importText() }
        pickFileButton.setOnClickListener {
            openDocumentLauncher.launch(arrayOf("*/*"))
        }
    }

    override fun onDestroy() {
        dbHelper.close()
        super.onDestroy()
    }

    private fun loadTextFromUri(uri: Uri) {
        val text = try {
            contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use {
                it.readText()
            }
        } catch (e: IOException) {
            Log.e(TAG, "Failed to read file: $uri", e)
            null
        } catch (e: SecurityException) {
            Log.e(TAG, "No permission to read file: $uri", e)
            null
        }

        if (text == null) {
            Toast.makeText(this, R.string.file_read_failed, Toast.LENGTH_SHORT).show()
            return
        }
        importEditText.setText(text)
    }

    private fun importText() {
        val result = TranslationParser.parse(importEditText.text.toString())

        // 只要有一行格式错误，就整批拒绝导入，并把所有错误列给用户。
        if (result.errors.isNotEmpty()) {
            showMessageDialog(
                title = getString(R.string.import_format_error_title),
                message = result.errors.joinToString("\n"),
            )
            return
        }

        if (result.entries.isEmpty()) {
            showMessageDialog(
                title = getString(R.string.import_format_error_title),
                message = getString(R.string.import_empty_input),
            )
            return
        }

        val importDate = DateFormats.today()
        val insertedCount = try {
            dbHelper.insertImported(result.entries, importDate)
        } catch (e: SQLiteException) {
            Log.e(TAG, "Failed to import translations", e)
            Toast.makeText(this, R.string.import_failed, Toast.LENGTH_SHORT).show()
            return
        }

        Toast.makeText(
            this,
            getString(R.string.import_success, insertedCount, importDate),
            Toast.LENGTH_SHORT,
        ).show()
        setResult(RESULT_OK)
        finish()
    }

    private fun showMessageDialog(title: String, message: String) {
        AlertDialog.Builder(this)
            .setTitle(title)
            .setMessage(message)
            .setPositiveButton(android.R.string.ok, null)
            .show()
    }

    companion object {
        private const val TAG = "ImportActivity"
    }
}
