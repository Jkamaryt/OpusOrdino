package com.jackkamaryt.opusordino.data

import android.content.Context
import com.jackkamaryt.opusordino.model.TaskFlow
import com.jackkamaryt.opusordino.model.TaskItem
import com.jackkamaryt.opusordino.model.TaskPriority
import com.jackkamaryt.opusordino.model.TaskStatus
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.util.UUID

interface TaskFlowRepository {
  val flows: StateFlow<List<TaskFlow>>

  suspend fun createFlow(
    title: String,
    category: String,
    colorHex: String,
    iconKey: String,
    notes: String,
    isPinned: Boolean,
  ): String

  suspend fun updateFlow(
    flowId: String,
    title: String,
    category: String,
    colorHex: String,
    iconKey: String,
    notes: String,
    isPinned: Boolean,
  )

  suspend fun togglePin(flowId: String)

  suspend fun resetFlowProgress(flowId: String)

  suspend fun deleteFlow(flowId: String)

  suspend fun duplicateFlow(flowId: String): String?

  suspend fun clearCompletedTasks(flowId: String)

  suspend fun restoreTask(task: TaskItem)

  suspend fun addTask(
    flowId: String,
    title: String,
    details: String = "",
    status: TaskStatus = TaskStatus.TODO,
    priority: TaskPriority = TaskPriority.MEDIUM,
    dueDateMillis: Long? = null,
  ): String

  suspend fun updateTask(
    taskId: String,
    flowId: String,
    title: String,
    details: String,
    status: TaskStatus,
    priority: TaskPriority,
    dueDateMillis: Long?,
  )

  suspend fun toggleTaskCompletion(task: TaskItem)

  suspend fun cycleTaskStatus(task: TaskItem)

  suspend fun deleteTask(taskId: String, flowId: String)

  suspend fun moveTask(taskId: String, flowId: String, offset: Int)
}

class SqliteTaskFlowRepository(context: Context) : TaskFlowRepository {
  private val dbHelper = OpusOrdinoDatabaseHelper(context)
  private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
  private val mutex = Mutex()
  private val _flows = MutableStateFlow<List<TaskFlow>>(emptyList())
  override val flows: StateFlow<List<TaskFlow>> = _flows.asStateFlow()

  init {
    if (!prefs.getBoolean(KEY_SEEDED, false)) {
      if (dbHelper.flowCount() == 0) {
        dbHelper.seedStarterFlows()
      }
      prefs.edit().putBoolean(KEY_SEEDED, true).apply()
    }
    _flows.value = dbHelper.readAllFlowsWithTasks()
  }

  private suspend fun <T> mutateAndRefresh(block: () -> T): T =
    withContext(Dispatchers.IO) {
      mutex.withLock {
        val result = block()
        _flows.value = dbHelper.readAllFlowsWithTasks()
        result
      }
    }

  override suspend fun createFlow(
    title: String,
    category: String,
    colorHex: String,
    iconKey: String,
    notes: String,
    isPinned: Boolean,
  ): String = mutateAndRefresh {
    dbHelper.insertFlow(title, category, colorHex, iconKey, notes, isPinned)
  }

  override suspend fun updateFlow(
    flowId: String,
    title: String,
    category: String,
    colorHex: String,
    iconKey: String,
    notes: String,
    isPinned: Boolean,
  ) {
    mutateAndRefresh {
      dbHelper.updateFlow(flowId, title, category, colorHex, iconKey, notes, isPinned)
    }
  }

  override suspend fun togglePin(flowId: String) {
    mutateAndRefresh { dbHelper.togglePin(flowId) }
  }

  override suspend fun resetFlowProgress(flowId: String) {
    mutateAndRefresh { dbHelper.resetFlowProgress(flowId) }
  }

  override suspend fun deleteFlow(flowId: String) {
    mutateAndRefresh { dbHelper.deleteFlow(flowId) }
  }

  override suspend fun duplicateFlow(flowId: String): String? =
    mutateAndRefresh { dbHelper.duplicateFlow(flowId) }

  override suspend fun clearCompletedTasks(flowId: String) {
    mutateAndRefresh { dbHelper.clearCompletedTasks(flowId) }
  }

  override suspend fun restoreTask(task: TaskItem) {
    mutateAndRefresh { dbHelper.restoreTask(task) }
  }

  override suspend fun addTask(
    flowId: String,
    title: String,
    details: String,
    status: TaskStatus,
    priority: TaskPriority,
    dueDateMillis: Long?,
  ): String = mutateAndRefresh {
    dbHelper.insertTask(flowId, title, details, status, priority, dueDateMillis)
  }

  override suspend fun updateTask(
    taskId: String,
    flowId: String,
    title: String,
    details: String,
    status: TaskStatus,
    priority: TaskPriority,
    dueDateMillis: Long?,
  ) {
    mutateAndRefresh {
      dbHelper.updateTask(taskId, flowId, title, details, status, priority, dueDateMillis)
    }
  }

  override suspend fun toggleTaskCompletion(task: TaskItem) {
    val next = if (task.status == TaskStatus.DONE) TaskStatus.TODO else TaskStatus.DONE
    mutateAndRefresh { dbHelper.updateTaskStatus(task.id, task.flowId, next) }
  }

  override suspend fun cycleTaskStatus(task: TaskItem) {
    mutateAndRefresh { dbHelper.updateTaskStatus(task.id, task.flowId, task.status.next()) }
  }

  override suspend fun deleteTask(taskId: String, flowId: String) {
    mutateAndRefresh { dbHelper.deleteTask(taskId, flowId) }
  }

  override suspend fun moveTask(taskId: String, flowId: String, offset: Int) {
    mutateAndRefresh { dbHelper.moveTask(taskId, flowId, offset) }
  }

  companion object {
    private const val PREFS_NAME = "opus_ordino_local_prefs"
    private const val KEY_SEEDED = "has_seeded_starter_flows"
  }
}

class InMemoryTaskFlowRepository(initialFlows: List<TaskFlow> = emptyList()) : TaskFlowRepository {
  private val _flows = MutableStateFlow(sortFlows(initialFlows))
  override val flows: StateFlow<List<TaskFlow>> = _flows.asStateFlow()

  private fun sortFlows(list: List<TaskFlow>): List<TaskFlow> =
    list.sortedWith(
      compareByDescending<TaskFlow> { it.isPinned }
        .thenBy { it.sortOrder }
        .thenByDescending { it.updatedAtMillis }
    )

  override suspend fun createFlow(
    title: String,
    category: String,
    colorHex: String,
    iconKey: String,
    notes: String,
    isPinned: Boolean,
  ): String {
    val now = System.currentTimeMillis()
    val id = UUID.randomUUID().toString()
    val created = TaskFlow(
      id = id,
      title = title.trim().ifEmpty { "Untitled Flow" },
      category = category.trim().ifEmpty { "Personal" },
      colorHex = colorHex,
      iconKey = iconKey,
      notes = notes.trim(),
      isPinned = isPinned,
      sortOrder = _flows.value.size,
      createdAtMillis = now,
      updatedAtMillis = now,
    )
    _flows.value = sortFlows(_flows.value + created)
    return id
  }

  override suspend fun updateFlow(
    flowId: String,
    title: String,
    category: String,
    colorHex: String,
    iconKey: String,
    notes: String,
    isPinned: Boolean,
  ) {
    val now = System.currentTimeMillis()
    _flows.value = sortFlows(
      _flows.value.map { flow ->
        if (flow.id != flowId) flow
        else flow.copy(
          title = title.trim().ifEmpty { flow.title },
          category = category.trim().ifEmpty { "Personal" },
          colorHex = colorHex,
          iconKey = iconKey,
          notes = notes.trim(),
          isPinned = isPinned,
          updatedAtMillis = now,
        )
      }
    )
  }

  override suspend fun togglePin(flowId: String) {
    val now = System.currentTimeMillis()
    _flows.value = sortFlows(
      _flows.value.map { flow ->
        if (flow.id != flowId) flow else flow.copy(isPinned = !flow.isPinned, updatedAtMillis = now)
      }
    )
  }

  override suspend fun resetFlowProgress(flowId: String) {
    val now = System.currentTimeMillis()
    _flows.value = sortFlows(
      _flows.value.map { flow ->
        if (flow.id != flowId) flow
        else flow.copy(
          updatedAtMillis = now,
          tasks = flow.tasks.map { it.copy(status = TaskStatus.TODO, updatedAtMillis = now) },
        )
      }
    )
  }

  override suspend fun deleteFlow(flowId: String) {
    _flows.value = _flows.value.filterNot { it.id == flowId }
  }

  override suspend fun duplicateFlow(flowId: String): String? {
    val existing = _flows.value.firstOrNull { it.id == flowId } ?: return null
    val newId = createFlow(
      title = "${existing.title} (Copy)",
      category = existing.category,
      colorHex = existing.colorHex,
      iconKey = existing.iconKey,
      notes = existing.notes,
      isPinned = false,
    )
    existing.orderedTasks.forEach { step ->
      addTask(
        flowId = newId,
        title = step.title,
        details = step.details,
        status = TaskStatus.TODO,
        priority = step.priority,
        dueDateMillis = step.dueDateMillis,
      )
    }
    return newId
  }

  override suspend fun clearCompletedTasks(flowId: String) {
    val now = System.currentTimeMillis()
    _flows.value = sortFlows(
      _flows.value.map { flow ->
        if (flow.id != flowId) flow
        else {
          val remaining = flow.orderedTasks
            .filterNot { it.status == TaskStatus.DONE }
            .mapIndexed { idx, item -> item.copy(sortOrder = idx) }
          flow.copy(tasks = remaining, updatedAtMillis = now)
        }
      }
    )
  }

  override suspend fun restoreTask(task: TaskItem) {
    val now = System.currentTimeMillis()
    _flows.value = sortFlows(
      _flows.value.map { flow ->
        if (flow.id != task.flowId) flow
        else {
          val updated = (flow.tasks.filterNot { it.id == task.id } + task.copy(updatedAtMillis = now))
            .sortedWith(compareBy<TaskItem> { it.sortOrder }.thenBy { it.createdAtMillis })
            .mapIndexed { idx, item -> item.copy(sortOrder = idx) }
          flow.copy(tasks = updated, updatedAtMillis = now)
        }
      }
    )
  }

  override suspend fun addTask(
    flowId: String,
    title: String,
    details: String,
    status: TaskStatus,
    priority: TaskPriority,
    dueDateMillis: Long?,
  ): String {
    val now = System.currentTimeMillis()
    val id = UUID.randomUUID().toString()
    _flows.value = sortFlows(
      _flows.value.map { flow ->
        if (flow.id != flowId) flow
        else {
          val nextOrder = (flow.tasks.maxOfOrNull { it.sortOrder } ?: -1) + 1
          val newItem = TaskItem(
            id = id,
            flowId = flowId,
            title = title.trim().ifEmpty { "Untitled Step" },
            details = details.trim(),
            status = status,
            priority = priority,
            dueDateMillis = dueDateMillis,
            sortOrder = nextOrder,
            createdAtMillis = now,
            updatedAtMillis = now,
          )
          flow.copy(tasks = flow.tasks + newItem, updatedAtMillis = now)
        }
      }
    )
    return id
  }

  override suspend fun updateTask(
    taskId: String,
    flowId: String,
    title: String,
    details: String,
    status: TaskStatus,
    priority: TaskPriority,
    dueDateMillis: Long?,
  ) {
    val now = System.currentTimeMillis()
    _flows.value = sortFlows(
      _flows.value.map { flow ->
        if (flow.id != flowId) flow
        else flow.copy(
          updatedAtMillis = now,
          tasks = flow.tasks.map { item ->
            if (item.id != taskId) item
            else item.copy(
              title = title.trim().ifEmpty { item.title },
              details = details.trim(),
              status = status,
              priority = priority,
              dueDateMillis = dueDateMillis,
              updatedAtMillis = now,
            )
          },
        )
      }
    )
  }

  override suspend fun toggleTaskCompletion(task: TaskItem) {
    val next = if (task.status == TaskStatus.DONE) TaskStatus.TODO else TaskStatus.DONE
    updateTask(task.id, task.flowId, task.title, task.details, next, task.priority, task.dueDateMillis)
  }

  override suspend fun cycleTaskStatus(task: TaskItem) {
    updateTask(task.id, task.flowId, task.title, task.details, task.status.next(), task.priority, task.dueDateMillis)
  }

  override suspend fun deleteTask(taskId: String, flowId: String) {
    val now = System.currentTimeMillis()
    _flows.value = sortFlows(
      _flows.value.map { flow ->
        if (flow.id != flowId) flow
        else {
          val remaining = flow.orderedTasks
            .filterNot { it.id == taskId }
            .mapIndexed { idx, item -> item.copy(sortOrder = idx) }
          flow.copy(tasks = remaining, updatedAtMillis = now)
        }
      }
    )
  }

  override suspend fun moveTask(taskId: String, flowId: String, offset: Int) {
    val now = System.currentTimeMillis()
    _flows.value = sortFlows(
      _flows.value.map { flow ->
        if (flow.id != flowId) flow
        else {
          val ordered = flow.orderedTasks.toMutableList()
          val currentIndex = ordered.indexOfFirst { it.id == taskId }
          val targetIndex = currentIndex + offset
          if (currentIndex < 0 || targetIndex !in ordered.indices) return@map flow
          val moved = ordered.removeAt(currentIndex)
          ordered.add(targetIndex, moved)
          val reindexed = ordered.mapIndexed { idx, item -> item.copy(sortOrder = idx, updatedAtMillis = now) }
          flow.copy(tasks = reindexed, updatedAtMillis = now)
        }
      }
    )
  }
}
