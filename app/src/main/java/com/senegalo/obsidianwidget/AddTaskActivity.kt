package com.senegalo.obsidianwidget

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import androidx.appcompat.app.AppCompatActivity

class AddTaskActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_add_task)

        val input = findViewById<EditText>(R.id.taskInput)
        val widgetId = intent.getIntExtra(ObsidianWidgetProvider.EXTRA_WIDGET_ID, 0)

        findViewById<Button>(R.id.cancelButton).setOnClickListener {
            finish()
        }

        findViewById<Button>(R.id.addButton).setOnClickListener {
            val text = input.text.toString().trim()
            if (text.isNotEmpty()) {
                sendBroadcast(
                    Intent(this, ObsidianWidgetProvider::class.java).apply {
                        action = ObsidianWidgetProvider.ACTION_ADD_TASK
                        putExtra(ObsidianWidgetProvider.EXTRA_TASK_TEXT, text)
                        putExtra(ObsidianWidgetProvider.EXTRA_WIDGET_ID, widgetId)
                    }
                )
            }
            finish()
        }
    }
}
