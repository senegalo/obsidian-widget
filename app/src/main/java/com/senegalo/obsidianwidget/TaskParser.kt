package com.senegalo.obsidianwidget

data class TaskLine(
    val lineNumber: Int,
    val checked: Boolean,
    val text: String,
    val rawLine: String
)

object TaskParser {
    private val pattern = Regex("^(\\s*[-*]\\s\\[)( |x|X)(\\]\\s+)(.*)$")

    fun parseTasks(lines: List<String>): List<TaskLine> {
        return lines.mapIndexedNotNull { index, line ->
            val match = pattern.find(line) ?: return@mapIndexedNotNull null
            val checkedState = match.groupValues[2].equals("x", ignoreCase = true)
            val text = match.groupValues[4]
            TaskLine(
                lineNumber = index,
                checked = checkedState,
                text = text,
                rawLine = line
            )
        }
    }

    fun toggleTaskLine(line: String): String {
        val match = pattern.find(line) ?: return line
        val marker = if (match.groupValues[2].equals("x", ignoreCase = true)) " " else "x"
        return buildString {
            append(match.groupValues[1])
            append(marker)
            append(match.groupValues[3])
            append(match.groupValues[4])
        }
    }

    fun formatNewTask(text: String): String {
        return "- [ ] ${text.trim()}"
    }
}
