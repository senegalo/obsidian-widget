package com.senegalo.obsidianwidget

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {
    private lateinit var selectedUriView: TextView
    private lateinit var vaultNameInput: EditText
    private lateinit var notePathInput: EditText
    private var selectedUri: Uri? = null

    private val pickNoteLauncher = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            val flags = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
            contentResolver.takePersistableUriPermission(uri, flags)
            selectedUri = uri
            selectedUriView.text = uri.toString()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        selectedUriView = findViewById(R.id.selectedUriValue)
        vaultNameInput = findViewById(R.id.vaultNameInput)
        notePathInput = findViewById(R.id.notePathInput)

        val prefs = getSharedPreferences(ObsidianWidgetProvider.PREFS_NAME, MODE_PRIVATE)
        val currentUri = prefs.getString(ObsidianWidgetProvider.KEY_NOTE_URI, null)
        val currentVault = prefs.getString(ObsidianWidgetProvider.KEY_VAULT_NAME, "") ?: ""
        val currentPath = prefs.getString(ObsidianWidgetProvider.KEY_NOTE_PATH, "") ?: ""

        if (!currentUri.isNullOrBlank()) {
            selectedUri = Uri.parse(currentUri)
            selectedUriView.text = currentUri
        }
        vaultNameInput.setText(currentVault)
        notePathInput.setText(currentPath)

        findViewById<Button>(R.id.pickNoteButton).setOnClickListener {
            pickNoteLauncher.launch(arrayOf("text/*", "application/octet-stream"))
        }

        findViewById<Button>(R.id.saveButton).setOnClickListener {
            val uri = selectedUri
            if (uri != null) {
                prefs.edit()
                    .putString(ObsidianWidgetProvider.KEY_NOTE_URI, uri.toString())
                    .putString(ObsidianWidgetProvider.KEY_VAULT_NAME, vaultNameInput.text.toString().trim())
                    .putString(ObsidianWidgetProvider.KEY_NOTE_PATH, notePathInput.text.toString().trim())
                    .apply()
                refreshWidgets()
                finish()
            }
        }
    }

    private fun refreshWidgets() {
        val manager = AppWidgetManager.getInstance(this)
        val componentName = ComponentName(this, ObsidianWidgetProvider::class.java)
        val ids = manager.getAppWidgetIds(componentName)
        if (ids.isNotEmpty()) {
            sendBroadcast(
                Intent(this, ObsidianWidgetProvider::class.java).apply {
                    action = AppWidgetManager.ACTION_APPWIDGET_UPDATE
                    putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, ids)
                }
            )
        }
    }
}
