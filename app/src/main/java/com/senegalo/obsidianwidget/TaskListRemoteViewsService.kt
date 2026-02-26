package com.senegalo.obsidianwidget

import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.util.Log
import android.widget.RemoteViews
import android.widget.RemoteViewsService

class TaskListRemoteViewsService : RemoteViewsService() {
    override fun onGetViewFactory(intent: Intent): RemoteViewsFactory {
        return TaskListFactory(applicationContext, intent)
    }
}

private class TaskListFactory(
    private val context: Context,
    intent: Intent
) : RemoteViewsService.RemoteViewsFactory {
    private val appWidgetId: Int = intent.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, 0)
    private val tasks = mutableListOf<TaskLine>()

    override fun onCreate() = Unit

    override fun onDataSetChanged() {
        tasks.clear()
        val prefs = context.getSharedPreferences(ObsidianWidgetProvider.PREFS_NAME, Context.MODE_PRIVATE)
        val noteUriString = prefs.getString(ObsidianWidgetProvider.KEY_NOTE_URI, null) ?: return
        val noteUri = Uri.parse(noteUriString)
        val lines = runCatching { NoteRepository.readLines(context, noteUri) }
            .onFailure { Log.e(ObsidianWidgetProvider.TAG, "Failed to read note for widget", it) }
            .getOrDefault(emptyList())
        tasks.addAll(TaskParser.parseTasks(lines))
        Log.d(ObsidianWidgetProvider.TAG, "TaskListFactory loaded ${tasks.size} tasks for widget $appWidgetId")
    }

    override fun onDestroy() {
        tasks.clear()
    }

    override fun getCount(): Int = tasks.size

    override fun getViewAt(position: Int): RemoteViews {
        val task = tasks.getOrNull(position) ?: return RemoteViews(context.packageName, R.layout.widget_task_item)
        val row = RemoteViews(context.packageName, R.layout.widget_task_item)
        row.setTextViewText(R.id.taskText, task.text)
        row.setInt(
            R.id.taskCheckIcon,
            "setImageResource",
            if (task.checked) android.R.drawable.checkbox_on_background else android.R.drawable.checkbox_off_background
        )

        val toggleFillInIntent = Intent().apply {
            action = ObsidianWidgetProvider.ACTION_TOGGLE_TASK
            putExtra(ObsidianWidgetProvider.EXTRA_TASK_LINE_NUMBER, task.lineNumber)
            putExtra(ObsidianWidgetProvider.EXTRA_WIDGET_ID, appWidgetId)
        }

        val deleteFillInIntent = Intent().apply {
            action = ObsidianWidgetProvider.ACTION_DELETE_TASK
            putExtra(ObsidianWidgetProvider.EXTRA_TASK_LINE_NUMBER, task.lineNumber)
            putExtra(ObsidianWidgetProvider.EXTRA_WIDGET_ID, appWidgetId)
        }

        row.setOnClickFillInIntent(R.id.taskRow, toggleFillInIntent)
        row.setOnClickFillInIntent(R.id.taskCheckIcon, toggleFillInIntent)
        row.setOnClickFillInIntent(R.id.taskText, toggleFillInIntent)
        row.setOnClickFillInIntent(R.id.taskDeleteIcon, deleteFillInIntent)

        return row
    }

    override fun getLoadingView(): RemoteViews? = null

    override fun getViewTypeCount(): Int = 1

    override fun getItemId(position: Int): Long {
        return tasks.getOrNull(position)?.lineNumber?.toLong() ?: position.toLong()
    }

    override fun hasStableIds(): Boolean = true
}
