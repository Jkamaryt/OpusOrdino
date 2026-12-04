package com.jackkamaryt.opusordino.model

import java.util.Calendar

enum class TaskStatus(val rawValue: String, val label: String) {
  TODO("todo", "To Do"),
  IN_PROGRESS("in_progress", "In Progress"),
  DONE("done", "Done");

  fun next(): TaskStatus =
    when (this) {
      TODO -> IN_PROGRESS
      IN_PROGRESS -> DONE
      DONE -> TODO
    }

  companion object {
    fun fromRaw(raw: String): TaskStatus =
      entries.firstOrNull { it.rawValue == raw } ?: TODO
  }
}

enum class TaskPriority(val rawValue: Int, val label: String) {
  LOW(0, "Low"),
  MEDIUM(1, "Medium"),
  HIGH(2, "High");

  companion object {
    fun fromRaw(raw: Int): TaskPriority =
      entries.firstOrNull { it.rawValue == raw } ?: MEDIUM
  }
}

data class TaskItem(
  val id: String,
  val flowId: String,
  val title: String,
  val details: String = "",
  val status: TaskStatus = TaskStatus.TODO,
  val priority: TaskPriority = TaskPriority.MEDIUM,
  val dueDateMillis: Long? = null,
  val sortOrder: Int = 0,
  val createdAtMillis: Long = System.currentTimeMillis(),
  val updatedAtMillis: Long = System.currentTimeMillis(),
) {
  fun isOverdue(nowMillis: Long = System.currentTimeMillis()): Boolean {
    val due = dueDateMillis ?: return false
    if (status == TaskStatus.DONE) return false
    return startOfDayMillis(due) < startOfDayMillis(nowMillis)
  }

  fun isDueToday(nowMillis: Long = System.currentTimeMillis()): Boolean {
    val due = dueDateMillis ?: return false
    if (status == TaskStatus.DONE) return false
    return startOfDayMillis(due) == startOfDayMillis(nowMillis)
  }

  private fun startOfDayMillis(millis: Long): Long {
    val cal = Calendar.getInstance().apply {
      timeInMillis = millis
      set(Calendar.HOUR_OF_DAY, 0)
      set(Calendar.MINUTE, 0)
      set(Calendar.SECOND, 0)
      set(Calendar.MILLISECOND, 0)
    }
    return cal.timeInMillis
  }
}

data class TaskFlow(
  val id: String,
  val title: String,
  val category: String = "Personal",
  val colorHex: String = "#00506E",
  val iconKey: String = "checklist",
  val notes: String = "",
  val isPinned: Boolean = false,
  val sortOrder: Int = 0,
  val createdAtMillis: Long = System.currentTimeMillis(),
  val updatedAtMillis: Long = System.currentTimeMillis(),
  val tasks: List<TaskItem> = emptyList(),
) {
  val orderedTasks: List<TaskItem>
    get() = tasks.sortedWith(compareBy<TaskItem> { it.sortOrder }.thenBy { it.createdAtMillis })

  val totalTaskCount: Int
    get() = tasks.size

  val completedTaskCount: Int
    get() = tasks.count { it.status == TaskStatus.DONE }

  val inProgressTaskCount: Int
    get() = tasks.count { it.status == TaskStatus.IN_PROGRESS }

  val remainingTaskCount: Int
    get() = totalTaskCount - completedTaskCount

  val completionProgress: Float
    get() = if (totalTaskCount == 0) 0f else completedTaskCount.toFloat() / totalTaskCount.toFloat()

  val isCompleted: Boolean
    get() = totalTaskCount > 0 && completedTaskCount == totalTaskCount

  val nextActionableTask: TaskItem?
    get() = orderedTasks.firstOrNull { it.status == TaskStatus.IN_PROGRESS }
      ?: orderedTasks.firstOrNull { it.status == TaskStatus.TODO }
}

data class FlowColorOption(
  val hex: String,
  val name: String,
)

data class FlowIconOption(
  val key: String,
  val label: String,
)

object FlowOptions {
  val colors: List<FlowColorOption> = listOf(
    FlowColorOption("#00506E", "Deep Teal"),
    FlowColorOption("#23759B", "Ocean"),
    FlowColorOption("#613A73", "Plum"),
    FlowColorOption("#1E6B52", "Forest"),
    FlowColorOption("#B56B15", "Amber"),
    FlowColorOption("#A84432", "Terracotta"),
  )

  val icons: List<FlowIconOption> = listOf(
    FlowIconOption("checklist", "Checklist"),
    FlowIconOption("bolt", "Focus"),
    FlowIconOption("briefcase", "Work"),
    FlowIconOption("book", "Study"),
    FlowIconOption("sparkles", "Creative"),
    FlowIconOption("leaf", "Wellness"),
    FlowIconOption("hammer", "Build"),
    FlowIconOption("target", "Goal"),
  )

  val categories: List<String> = listOf(
    "Work",
    "Personal",
    "Study",
    "Creative",
    "Health",
    "Home",
  )
}
