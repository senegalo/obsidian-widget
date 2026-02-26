package com.senegalo.obsidianwidget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.view.View
import android.util.Log
import android.widget.RemoteViews
import java.net.URLEncoder

class ObsidianWidgetProvider : AppWidgetProvider() {
    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        when (intent.action) {
            ACTION_TOGGLE_TASK -> {
                handleToggleTask(context, intent)
                refreshAllWidgets(context)
            }

            ACTION_DELETE_TASK -> {
                handleDeleteTask(context, intent)
                refreshAllWidgets(context)
            }

            ACTION_REFRESH_WIDGET -> {
                refreshAllWidgets(context)
            }

            ACTION_ADD_TASK -> {
                handleAddTask(context, intent)
                refreshAllWidgets(context)
            }
        }
    }

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        appWidgetIds.forEach { appWidgetId ->
            updateAppWidget(context, appWidgetManager, appWidgetId)
        }
    }

    override fun onAppWidgetOptionsChanged(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int,
        newOptions: android.os.Bundle
    ) {
        super.onAppWidgetOptionsChanged(context, appWidgetManager, appWidgetId, newOptions)
        updateAppWidget(context, appWidgetManager, appWidgetId)
    }

    private fun handleToggleTask(context: Context, intent: Intent) {
        val lineNumber = intent.getIntExtra(EXTRA_TASK_LINE_NUMBER, -1)
        val noteUri = getStoredNoteUri(context) ?: return
        if (lineNumber >= 0) {
            runCatching {
                NoteRepository.toggleTaskByLineNumber(context, noteUri, lineNumber)
            }.onFailure {
                Log.e(TAG, "Toggle failed", it)
            }
        }
    }

    private fun handleAddTask(context: Context, intent: Intent) {
        val noteUri = getStoredNoteUri(context) ?: return
        val text = intent.getStringExtra(EXTRA_TASK_TEXT).orEmpty()
        if (text.isBlank()) {
            return
        }
        runCatching {
            NoteRepository.addTask(context, noteUri, text)
        }.onFailure {
            Log.e(TAG, "Add failed", it)
        }
    }

    private fun handleDeleteTask(context: Context, intent: Intent) {
        val lineNumber = intent.getIntExtra(EXTRA_TASK_LINE_NUMBER, -1)
        val noteUri = getStoredNoteUri(context) ?: return
        if (lineNumber >= 0) {
            runCatching {
                NoteRepository.deleteTaskByLineNumber(context, noteUri, lineNumber)
            }.onFailure {
                Log.e(TAG, "Delete failed", it)
            }
        }
    }

    private fun getStoredNoteUri(context: Context): Uri? {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val uriString = prefs.getString(KEY_NOTE_URI, null) ?: return null
        return Uri.parse(uriString)
    }

    private fun refreshAllWidgets(context: Context) {
        val manager = AppWidgetManager.getInstance(context)
        val componentName = ComponentName(context, ObsidianWidgetProvider::class.java)
        val widgetIds = manager.getAppWidgetIds(componentName)
        if (widgetIds.isNotEmpty()) {
            widgetIds.forEach { id ->
                manager.notifyAppWidgetViewDataChanged(id, R.id.taskList)
            }
            onUpdate(context, manager, widgetIds)
        }
    }

    companion object {
        const val TAG = "ObsidianWidget"

        const val PREFS_NAME = "obsidian_widget_prefs"
        const val KEY_NOTE_URI = "note_uri"
        const val KEY_VAULT_NAME = "vault_name"
        const val KEY_NOTE_PATH = "note_path"

        const val ACTION_TOGGLE_TASK = "com.senegalo.obsidianwidget.ACTION_TOGGLE_TASK"
        const val ACTION_DELETE_TASK = "com.senegalo.obsidianwidget.ACTION_DELETE_TASK"
        const val ACTION_ADD_TASK = "com.senegalo.obsidianwidget.ACTION_ADD_TASK"
        const val ACTION_REFRESH_WIDGET = "com.senegalo.obsidianwidget.ACTION_REFRESH_WIDGET"

        const val EXTRA_TASK_LINE_NUMBER = "extra_task_line_number"
        const val EXTRA_TASK_TEXT = "extra_task_text"
        const val EXTRA_WIDGET_ID = "extra_widget_id"

        fun updateAppWidget(context: Context, appWidgetManager: AppWidgetManager, appWidgetId: Int) {
            val views = RemoteViews(context.packageName, R.layout.widget_layout)
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

            val noteUriString = prefs.getString(KEY_NOTE_URI, null)
            val noteUri = noteUriString?.let { Uri.parse(it) }
            val vaultName = prefs.getString(KEY_VAULT_NAME, "").orEmpty()
            val notePath = prefs.getString(KEY_NOTE_PATH, "").orEmpty()

            val serviceIntent = Intent(context, TaskListRemoteViewsService::class.java).apply {
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
                data = Uri.parse(toUri(Intent.URI_INTENT_SCHEME))
            }
            views.setRemoteAdapter(R.id.taskList, serviceIntent)
            views.setEmptyView(R.id.taskList, R.id.emptyView)

            val toggleTemplateIntent = Intent(context, ObsidianWidgetProvider::class.java).apply {
                putExtra(EXTRA_WIDGET_ID, appWidgetId)
            }
            val toggleTemplatePendingIntent = PendingIntent.getBroadcast(
                context,
                appWidgetId + 4000,
                toggleTemplateIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE
            )
            views.setPendingIntentTemplate(R.id.taskList, toggleTemplatePendingIntent)

            if (noteUri == null) {
                views.setTextViewText(R.id.headerTitle, context.getString(R.string.widget_not_configured))
                views.setViewVisibility(R.id.emptyView, View.VISIBLE)
            } else {
                val lines = runCatching { NoteRepository.readLines(context, noteUri) }.getOrDefault(emptyList())
                val tasks = TaskParser.parseTasks(lines)
                views.setTextViewText(
                    R.id.headerTitle,
                    context.getString(R.string.widget_title_with_count, tasks.count { !it.checked }, tasks.size)
                )
                views.setViewVisibility(R.id.emptyView, View.VISIBLE)
            }

            val addIntent = Intent(context, AddTaskActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
                action = "com.senegalo.obsidianwidget.OPEN_ADD_TASK"
                putExtra(EXTRA_WIDGET_ID, appWidgetId)
                data = Uri.parse("obsidianwidget://add/$appWidgetId")
            }
            val addPendingIntent = PendingIntent.getActivity(
                context,
                appWidgetId + 5000,
                addIntent,
                PendingIntent.FLAG_CANCEL_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.addTaskButton, addPendingIntent)

            val refreshIntent = Intent(context, ObsidianWidgetProvider::class.java).apply {
                action = ACTION_REFRESH_WIDGET
                putExtra(EXTRA_WIDGET_ID, appWidgetId)
                data = Uri.parse("obsidianwidget://refresh/$appWidgetId")
            }
            val refreshPendingIntent = PendingIntent.getBroadcast(
                context,
                appWidgetId + 5500,
                refreshIntent,
                PendingIntent.FLAG_CANCEL_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.refreshButton, refreshPendingIntent)

            val configureIntent = Intent(context, MainActivity::class.java).apply {
                action = "com.senegalo.obsidianwidget.OPEN_CONFIG"
                data = Uri.parse("obsidianwidget://config/$appWidgetId")
            }
            val configurePendingIntent = PendingIntent.getActivity(
                context,
                appWidgetId + 6000,
                configureIntent,
                PendingIntent.FLAG_CANCEL_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.configureButton, configurePendingIntent)

            val openIntent = buildOpenInObsidianIntent(vaultName, notePath)
                ?: Intent(context, MainActivity::class.java)
            val openPendingIntent = PendingIntent.getActivity(
                context,
                appWidgetId + 7000,
                openIntent,
                PendingIntent.FLAG_CANCEL_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.openNoteButton, openPendingIntent)

            appWidgetManager.updateAppWidget(appWidgetId, views)
            appWidgetManager.notifyAppWidgetViewDataChanged(appWidgetId, R.id.taskList)
        }

        private fun buildOpenInObsidianIntent(vaultName: String, notePath: String): Intent? {
            if (vaultName.isBlank() || notePath.isBlank()) {
                return null
            }

            val uri = Uri.parse(
                "obsidian://open?vault=${encode(vaultName)}&file=${encode(notePath)}"
            )
            return Intent(Intent.ACTION_VIEW, uri)
        }

        private fun encode(value: String): String {
            return URLEncoder.encode(value, Charsets.UTF_8.name())
        }
    }
}
