package com.senegalo.obsidianwidget

import android.content.Context
import android.net.Uri

object NoteRepository {
    fun readLines(context: Context, uri: Uri): List<String> {
        val text = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() } ?: ""
        if (text.isEmpty()) {
            return emptyList()
        }
        return text.split("\n")
    }

    fun writeLines(context: Context, uri: Uri, lines: List<String>) {
        val text = lines.joinToString("\n")
        val modes = listOf("wt", "w", "rwt")
        var written = false
        for (mode in modes) {
            val stream = context.contentResolver.openOutputStream(uri, mode) ?: continue
            stream.bufferedWriter().use { writer ->
                writer.write(text)
                writer.flush()
            }
            written = true
            break
        }
        if (!written) {
            throw IllegalStateException("Unable to open output stream for note URI")
        }
    }

    fun toggleTaskByLineNumber(context: Context, uri: Uri, lineNumber: Int) {
        val lines = readLines(context, uri).toMutableList()
        if (lineNumber !in lines.indices) {
            return
        }
        lines[lineNumber] = TaskParser.toggleTaskLine(lines[lineNumber])
        writeLines(context, uri, lines)
    }

    fun addTask(context: Context, uri: Uri, text: String) {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) {
            return
        }

        val lines = readLines(context, uri).toMutableList()
        if (lines.isNotEmpty() && lines.last().isNotEmpty()) {
            lines.add("")
        }
        lines.add(TaskParser.formatNewTask(trimmed))
        writeLines(context, uri, lines)
    }

    fun deleteTaskByLineNumber(context: Context, uri: Uri, lineNumber: Int) {
        val lines = readLines(context, uri).toMutableList()
        if (lineNumber !in lines.indices) {
            return
        }
        lines.removeAt(lineNumber)
        writeLines(context, uri, lines)
    }
}
