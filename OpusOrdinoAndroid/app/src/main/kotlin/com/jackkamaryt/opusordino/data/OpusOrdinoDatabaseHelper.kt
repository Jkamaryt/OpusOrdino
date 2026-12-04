package com.jackkamaryt.opusordino.data

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import com.jackkamaryt.opusordino.model.TaskFlow
import com.jackkamaryt.opusordino.model.TaskItem
import com.jackkamaryt.opusordino.model.TaskPriority
import com.jackkamaryt.opusordino.model.TaskStatus
import java.util.UUID

/**
 * Strictly local SQLite database helper storing all OpusOrdino task flows and steps on-device.
 */
class OpusOrdinoDatabaseHelper(context: Context) :
  SQLiteOpenHelper(context.applicationContext, DATABASE_NAME, null, DATABASE_VERSION) {

  override fun onConfigure(db: SQLiteDatabase) {
    super.onConfigure(db)
    db.setForeignKeyConstraintsEnabled(true)
  }

  override fun onCreate(db: SQLiteDatabase) {
    db.execSQL(
      """
      CREATE TABLE $TABLE_FLOWS (
        $COL_ID TEXT PRIMARY KEY NOT NULL,
        $COL_TITLE TEXT NOT NULL,
        $COL_CATEGORY TEXT NOT NULL,
        $COL_COLOR_HEX TEXT NOT NULL,
        $COL_ICON_KEY TEXT NOT NULL,
        $COL_NOTES TEXT NOT NULL,
        $COL_IS_PINNED INTEGER NOT NULL DEFAULT 0,
        $COL_SORT_ORDER INTEGER NOT NULL DEFAULT 0,
        $COL_CREATED_AT INTEGER NOT NULL,
        $COL_UPDATED_AT INTEGER NOT NULL
      )
      """.trimIndent()
    )

    db.execSQL(
      """
      CREATE TABLE $TABLE_TASKS (
        $COL_ID TEXT PRIMARY KEY NOT NULL,
        $COL_FLOW_ID TEXT NOT NULL,
        $COL_TITLE TEXT NOT NULL,
        $COL_DETAILS TEXT NOT NULL,
        $COL_STATUS TEXT NOT NULL,
        $COL_PRIORITY INTEGER NOT NULL DEFAULT 1,
        $COL_DUE_DATE INTEGER,
        $COL_SORT_ORDER INTEGER NOT NULL DEFAULT 0,
        $COL_CREATED_AT INTEGER NOT NULL,
        $COL_UPDATED_AT INTEGER NOT NULL,
        FOREIGN KEY ($COL_FLOW_ID) REFERENCES $TABLE_FLOWS($COL_ID) ON DELETE CASCADE
      )
      """.trimIndent()
    )

    db.execSQL("CREATE INDEX idx_tasks_flow_order ON $TABLE_TASKS ($COL_FLOW_ID, $COL_SORT_ORDER)")
  }

  override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
    // Initial schema v1; future schema upgrades will migrate in place without data loss.
  }

  fun readAllFlowsWithTasks(): List<TaskFlow> {
    val db = readableDatabase
    val tasksByFlow = mutableMapOf<String, MutableList<TaskItem>>()

    db.query(
      TABLE_TASKS,
      null,
      null,
      null,
      null,
      null,
      "$COL_SORT_ORDER ASC, $COL_CREATED_AT ASC",
    ).use { cursor ->
      val idIdx = cursor.getColumnIndexOrThrow(COL_ID)
      val flowIdIdx = cursor.getColumnIndexOrThrow(COL_FLOW_ID)
      val titleIdx = cursor.getColumnIndexOrThrow(COL_TITLE)
      val detailsIdx = cursor.getColumnIndexOrThrow(COL_DETAILS)
      val statusIdx = cursor.getColumnIndexOrThrow(COL_STATUS)
      val priorityIdx = cursor.getColumnIndexOrThrow(COL_PRIORITY)
      val dueIdx = cursor.getColumnIndexOrThrow(COL_DUE_DATE)
      val orderIdx = cursor.getColumnIndexOrThrow(COL_SORT_ORDER)
      val createdIdx = cursor.getColumnIndexOrThrow(COL_CREATED_AT)
      val updatedIdx = cursor.getColumnIndexOrThrow(COL_UPDATED_AT)

      while (cursor.moveToNext()) {
        val flowId = cursor.getString(flowIdIdx)
        val item = TaskItem(
          id = cursor.getString(idIdx),
          flowId = flowId,
          title = cursor.getString(titleIdx),
          details = cursor.getString(detailsIdx),
          status = TaskStatus.fromRaw(cursor.getString(statusIdx)),
          priority = TaskPriority.fromRaw(cursor.getInt(priorityIdx)),
          dueDateMillis = if (cursor.isNull(dueIdx)) null else cursor.getLong(dueIdx),
          sortOrder = cursor.getInt(orderIdx),
          createdAtMillis = cursor.getLong(createdIdx),
          updatedAtMillis = cursor.getLong(updatedIdx),
        )
        tasksByFlow.getOrPut(flowId) { mutableListOf() }.add(item)
      }
    }

    val flows = mutableListOf<TaskFlow>()
    db.query(
      TABLE_FLOWS,
      null,
      null,
      null,
      null,
      null,
      "$COL_IS_PINNED DESC, $COL_SORT_ORDER ASC, $COL_UPDATED_AT DESC",
    ).use { cursor ->
      val idIdx = cursor.getColumnIndexOrThrow(COL_ID)
      val titleIdx = cursor.getColumnIndexOrThrow(COL_TITLE)
      val categoryIdx = cursor.getColumnIndexOrThrow(COL_CATEGORY)
      val colorIdx = cursor.getColumnIndexOrThrow(COL_COLOR_HEX)
      val iconIdx = cursor.getColumnIndexOrThrow(COL_ICON_KEY)
      val notesIdx = cursor.getColumnIndexOrThrow(COL_NOTES)
      val pinnedIdx = cursor.getColumnIndexOrThrow(COL_IS_PINNED)
      val orderIdx = cursor.getColumnIndexOrThrow(COL_SORT_ORDER)
      val createdIdx = cursor.getColumnIndexOrThrow(COL_CREATED_AT)
      val updatedIdx = cursor.getColumnIndexOrThrow(COL_UPDATED_AT)

      while (cursor.moveToNext()) {
        val id = cursor.getString(idIdx)
        flows.add(
          TaskFlow(
            id = id,
            title = cursor.getString(titleIdx),
            category = cursor.getString(categoryIdx),
            colorHex = cursor.getString(colorIdx),
            iconKey = cursor.getString(iconIdx),
            notes = cursor.getString(notesIdx),
            isPinned = cursor.getInt(pinnedIdx) != 0,
            sortOrder = cursor.getInt(orderIdx),
            createdAtMillis = cursor.getLong(createdIdx),
            updatedAtMillis = cursor.getLong(updatedIdx),
            tasks = tasksByFlow[id].orEmpty(),
          )
        )
      }
    }

    return flows
  }

  fun flowCount(): Int {
    readableDatabase.rawQuery("SELECT COUNT(*) FROM $TABLE_FLOWS", null).use { cursor ->
      return if (cursor.moveToFirst()) cursor.getInt(0) else 0
    }
  }

  fun insertFlow(
    title: String,
    category: String,
    colorHex: String,
    iconKey: String,
    notes: String,
    isPinned: Boolean,
  ): String {
    val db = writableDatabase
    val id = UUID.randomUUID().toString()
    val now = System.currentTimeMillis()
    val nextSort = flowCount()
    val values = ContentValues().apply {
      put(COL_ID, id)
      put(COL_TITLE, title.trim().ifEmpty { "Untitled Flow" })
      put(COL_CATEGORY, category.trim().ifEmpty { "Personal" })
      put(COL_COLOR_HEX, colorHex)
      put(COL_ICON_KEY, iconKey)
      put(COL_NOTES, notes.trim())
      put(COL_IS_PINNED, if (isPinned) 1 else 0)
      put(COL_SORT_ORDER, nextSort)
      put(COL_CREATED_AT, now)
      put(COL_UPDATED_AT, now)
    }
    db.insertOrThrow(TABLE_FLOWS, null, values)
    return id
  }

  fun updateFlow(
    flowId: String,
    title: String,
    category: String,
    colorHex: String,
    iconKey: String,
    notes: String,
    isPinned: Boolean,
  ) {
    val values = ContentValues().apply {
      put(COL_TITLE, title.trim().ifEmpty { "Untitled Flow" })
      put(COL_CATEGORY, category.trim().ifEmpty { "Personal" })
      put(COL_COLOR_HEX, colorHex)
      put(COL_ICON_KEY, iconKey)
      put(COL_NOTES, notes.trim())
      put(COL_IS_PINNED, if (isPinned) 1 else 0)
      put(COL_UPDATED_AT, System.currentTimeMillis())
    }
    writableDatabase.update(TABLE_FLOWS, values, "$COL_ID = ?", arrayOf(flowId))
  }

  fun togglePin(flowId: String) {
    val db = writableDatabase
    val currentPinned = db.rawQuery(
      "SELECT $COL_IS_PINNED FROM $TABLE_FLOWS WHERE $COL_ID = ?",
      arrayOf(flowId),
    ).use { c -> if (c.moveToFirst()) c.getInt(0) != 0 else false }

    val values = ContentValues().apply {
      put(COL_IS_PINNED, if (currentPinned) 0 else 1)
      put(COL_UPDATED_AT, System.currentTimeMillis())
    }
    db.update(TABLE_FLOWS, values, "$COL_ID = ?", arrayOf(flowId))
  }

  fun resetFlowProgress(flowId: String) {
    val db = writableDatabase
    val now = System.currentTimeMillis()
    db.beginTransaction()
    try {
      val taskValues = ContentValues().apply {
        put(COL_STATUS, TaskStatus.TODO.rawValue)
        put(COL_UPDATED_AT, now)
      }
      db.update(TABLE_TASKS, taskValues, "$COL_FLOW_ID = ?", arrayOf(flowId))

      val flowValues = ContentValues().apply { put(COL_UPDATED_AT, now) }
      db.update(TABLE_FLOWS, flowValues, "$COL_ID = ?", arrayOf(flowId))
      db.setTransactionSuccessful()
    } finally {
      db.endTransaction()
    }
  }

  fun deleteFlow(flowId: String) {
    writableDatabase.delete(TABLE_FLOWS, "$COL_ID = ?", arrayOf(flowId))
  }

  fun duplicateFlow(flowId: String): String? {
    val existing = readAllFlowsWithTasks().firstOrNull { it.id == flowId } ?: return null
    val newFlowId = insertFlow(
      title = "${existing.title} (Copy)",
      category = existing.category,
      colorHex = existing.colorHex,
      iconKey = existing.iconKey,
      notes = existing.notes,
      isPinned = false,
    )
    existing.orderedTasks.forEach { step ->
      insertTask(
        flowId = newFlowId,
        title = step.title,
        details = step.details,
        status = TaskStatus.TODO,
        priority = step.priority,
        dueDateMillis = step.dueDateMillis,
      )
    }
    return newFlowId
  }

  fun clearCompletedTasks(flowId: String) {
    val db = writableDatabase
    val now = System.currentTimeMillis()
    db.beginTransaction()
    try {
      db.delete(
        TABLE_TASKS,
        "$COL_FLOW_ID = ? AND $COL_STATUS = ?",
        arrayOf(flowId, TaskStatus.DONE.rawValue),
      )
      reindexTasksLocked(db, flowId)
      val flowValues = ContentValues().apply { put(COL_UPDATED_AT, now) }
      db.update(TABLE_FLOWS, flowValues, "$COL_ID = ?", arrayOf(flowId))
      db.setTransactionSuccessful()
    } finally {
      db.endTransaction()
    }
  }

  fun restoreTask(task: TaskItem) {
    val db = writableDatabase
    val now = System.currentTimeMillis()
    db.beginTransaction()
    try {
      val values = ContentValues().apply {
        put(COL_ID, task.id)
        put(COL_FLOW_ID, task.flowId)
        put(COL_TITLE, task.title)
        put(COL_DETAILS, task.details)
        put(COL_STATUS, task.status.rawValue)
        put(COL_PRIORITY, task.priority.rawValue)
        if (task.dueDateMillis != null) put(COL_DUE_DATE, task.dueDateMillis) else putNull(COL_DUE_DATE)
        put(COL_SORT_ORDER, task.sortOrder)
        put(COL_CREATED_AT, task.createdAtMillis)
        put(COL_UPDATED_AT, now)
      }
      db.insertWithOnConflict(TABLE_TASKS, null, values, SQLiteDatabase.CONFLICT_REPLACE)
      reindexTasksLocked(db, task.flowId)
      val flowValues = ContentValues().apply { put(COL_UPDATED_AT, now) }
      db.update(TABLE_FLOWS, flowValues, "$COL_ID = ?", arrayOf(task.flowId))
      db.setTransactionSuccessful()
    } finally {
      db.endTransaction()
    }
  }

  fun insertTask(
    flowId: String,
    title: String,
    details: String,
    status: TaskStatus,
    priority: TaskPriority,
    dueDateMillis: Long?,
  ): String {
    val db = writableDatabase
    val id = UUID.randomUUID().toString()
    val now = System.currentTimeMillis()
    val nextSort = db.rawQuery(
      "SELECT COALESCE(MAX($COL_SORT_ORDER), -1) + 1 FROM $TABLE_TASKS WHERE $COL_FLOW_ID = ?",
      arrayOf(flowId),
    ).use { c -> if (c.moveToFirst()) c.getInt(0) else 0 }

    db.beginTransaction()
    try {
      val values = ContentValues().apply {
        put(COL_ID, id)
        put(COL_FLOW_ID, flowId)
        put(COL_TITLE, title.trim().ifEmpty { "Untitled Step" })
        put(COL_DETAILS, details.trim())
        put(COL_STATUS, status.rawValue)
        put(COL_PRIORITY, priority.rawValue)
        if (dueDateMillis != null) put(COL_DUE_DATE, dueDateMillis) else putNull(COL_DUE_DATE)
        put(COL_SORT_ORDER, nextSort)
        put(COL_CREATED_AT, now)
        put(COL_UPDATED_AT, now)
      }
      db.insertOrThrow(TABLE_TASKS, null, values)

      val flowValues = ContentValues().apply { put(COL_UPDATED_AT, now) }
      db.update(TABLE_FLOWS, flowValues, "$COL_ID = ?", arrayOf(flowId))
      db.setTransactionSuccessful()
    } finally {
      db.endTransaction()
    }
    return id
  }

  fun updateTask(
    taskId: String,
    flowId: String,
    title: String,
    details: String,
    status: TaskStatus,
    priority: TaskPriority,
    dueDateMillis: Long?,
  ) {
    val db = writableDatabase
    val now = System.currentTimeMillis()
    db.beginTransaction()
    try {
      val values = ContentValues().apply {
        put(COL_TITLE, title.trim().ifEmpty { "Untitled Step" })
        put(COL_DETAILS, details.trim())
        put(COL_STATUS, status.rawValue)
        put(COL_PRIORITY, priority.rawValue)
        if (dueDateMillis != null) put(COL_DUE_DATE, dueDateMillis) else putNull(COL_DUE_DATE)
        put(COL_UPDATED_AT, now)
      }
      db.update(TABLE_TASKS, values, "$COL_ID = ?", arrayOf(taskId))

      val flowValues = ContentValues().apply { put(COL_UPDATED_AT, now) }
      db.update(TABLE_FLOWS, flowValues, "$COL_ID = ?", arrayOf(flowId))
      db.setTransactionSuccessful()
    } finally {
      db.endTransaction()
    }
  }

  fun updateTaskStatus(taskId: String, flowId: String, newStatus: TaskStatus) {
    val db = writableDatabase
    val now = System.currentTimeMillis()
    db.beginTransaction()
    try {
      val values = ContentValues().apply {
        put(COL_STATUS, newStatus.rawValue)
        put(COL_UPDATED_AT, now)
      }
      db.update(TABLE_TASKS, values, "$COL_ID = ?", arrayOf(taskId))

      val flowValues = ContentValues().apply { put(COL_UPDATED_AT, now) }
      db.update(TABLE_FLOWS, flowValues, "$COL_ID = ?", arrayOf(flowId))
      db.setTransactionSuccessful()
    } finally {
      db.endTransaction()
    }
  }

  fun deleteTask(taskId: String, flowId: String) {
    val db = writableDatabase
    val now = System.currentTimeMillis()
    db.beginTransaction()
    try {
      db.delete(TABLE_TASKS, "$COL_ID = ?", arrayOf(taskId))
      reindexTasksLocked(db, flowId)
      val flowValues = ContentValues().apply { put(COL_UPDATED_AT, now) }
      db.update(TABLE_FLOWS, flowValues, "$COL_ID = ?", arrayOf(flowId))
      db.setTransactionSuccessful()
    } finally {
      db.endTransaction()
    }
  }

  fun moveTask(taskId: String, flowId: String, offset: Int) {
    val db = writableDatabase
    val now = System.currentTimeMillis()
    db.beginTransaction()
    try {
      val orderedIds = mutableListOf<String>()
      db.query(
        TABLE_TASKS,
        arrayOf(COL_ID),
        "$COL_FLOW_ID = ?",
        arrayOf(flowId),
        null,
        null,
        "$COL_SORT_ORDER ASC, $COL_CREATED_AT ASC",
      ).use { cursor ->
        while (cursor.moveToNext()) {
          orderedIds.add(cursor.getString(0))
        }
      }

      val currentIndex = orderedIds.indexOf(taskId)
      val targetIndex = currentIndex + offset
      if (currentIndex >= 0 && targetIndex in orderedIds.indices) {
        val moved = orderedIds.removeAt(currentIndex)
        orderedIds.add(targetIndex, moved)
        orderedIds.forEachIndexed { idx, id ->
          val values = ContentValues().apply {
            put(COL_SORT_ORDER, idx)
            put(COL_UPDATED_AT, now)
          }
          db.update(TABLE_TASKS, values, "$COL_ID = ?", arrayOf(id))
        }
        val flowValues = ContentValues().apply { put(COL_UPDATED_AT, now) }
        db.update(TABLE_FLOWS, flowValues, "$COL_ID = ?", arrayOf(flowId))
      }
      db.setTransactionSuccessful()
    } finally {
      db.endTransaction()
    }
  }

  fun seedStarterFlows() {
    val dailyFlowId = insertFlow(
      title = "Daily Focus Flow",
      category = "Personal",
      colorHex = "#00506E",
      iconKey = "bolt",
      notes = "A repeatable solo routine saved locally on this device.",
      isPinned = true,
    )
    insertTask(
      flowId = dailyFlowId,
      title = "Pick top 3 priorities for today",
      details = "Keep the list realistic and focused.",
      status = TaskStatus.DONE,
      priority = TaskPriority.HIGH,
      dueDateMillis = null,
    )
    insertTask(
      flowId = dailyFlowId,
      title = "Complete first deep-work block",
      details = "Silence notifications for 60 minutes.",
      status = TaskStatus.IN_PROGRESS,
      priority = TaskPriority.HIGH,
      dueDateMillis = null,
    )
    insertTask(
      flowId = dailyFlowId,
      title = "Clear inbox and quick follow-ups",
      details = "Handle anything under two minutes.",
      status = TaskStatus.TODO,
      priority = TaskPriority.MEDIUM,
      dueDateMillis = null,
    )
    insertTask(
      flowId = dailyFlowId,
      title = "End-of-day wrap-up & tomorrow's prep",
      details = "Reset workspace and review progress.",
      status = TaskStatus.TODO,
      priority = TaskPriority.LOW,
      dueDateMillis = null,
    )

    val projectFlowId = insertFlow(
      title = "Project Launch Checklist",
      category = "Work",
      colorHex = "#1E6B52",
      iconKey = "hammer",
      notes = "Track milestones from planning through final release.",
      isPinned = false,
    )
    insertTask(
      flowId = projectFlowId,
      title = "Define core scope and deliverables",
      details = "Capture acceptance criteria.",
      status = TaskStatus.DONE,
      priority = TaskPriority.HIGH,
      dueDateMillis = null,
    )
    insertTask(
      flowId = projectFlowId,
      title = "Build core features and local tests",
      details = "Verify key workflows offline.",
      status = TaskStatus.TODO,
      priority = TaskPriority.HIGH,
      dueDateMillis = null,
    )
    insertTask(
      flowId = projectFlowId,
      title = "Final polish & release review",
      details = "Check edge cases before shipping.",
      status = TaskStatus.TODO,
      priority = TaskPriority.MEDIUM,
      dueDateMillis = null,
    )
  }

  private fun reindexTasksLocked(db: SQLiteDatabase, flowId: String) {
    val ids = mutableListOf<String>()
    db.query(
      TABLE_TASKS,
      arrayOf(COL_ID),
      "$COL_FLOW_ID = ?",
      arrayOf(flowId),
      null,
      null,
      "$COL_SORT_ORDER ASC, $COL_CREATED_AT ASC",
    ).use { cursor ->
      while (cursor.moveToNext()) ids.add(cursor.getString(0))
    }
    ids.forEachIndexed { idx, id ->
      val values = ContentValues().apply { put(COL_SORT_ORDER, idx) }
      db.update(TABLE_TASKS, values, "$COL_ID = ?", arrayOf(id))
    }
  }

  companion object {
    private const val DATABASE_NAME = "opus_ordino_local.db"
    private const val DATABASE_VERSION = 1

    private const val TABLE_FLOWS = "task_flows"
    private const val TABLE_TASKS = "task_items"

    private const val COL_ID = "id"
    private const val COL_FLOW_ID = "flow_id"
    private const val COL_TITLE = "title"
    private const val COL_CATEGORY = "category"
    private const val COL_COLOR_HEX = "color_hex"
    private const val COL_ICON_KEY = "icon_key"
    private const val COL_NOTES = "notes"
    private const val COL_DETAILS = "details"
    private const val COL_STATUS = "status"
    private const val COL_PRIORITY = "priority"
    private const val COL_DUE_DATE = "due_date"
    private const val COL_IS_PINNED = "is_pinned"
    private const val COL_SORT_ORDER = "sort_order"
    private const val COL_CREATED_AT = "created_at"
    private const val COL_UPDATED_AT = "updated_at"
  }
}
