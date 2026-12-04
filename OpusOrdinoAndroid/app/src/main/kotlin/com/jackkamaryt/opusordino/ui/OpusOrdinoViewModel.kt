package com.jackkamaryt.opusordino.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.jackkamaryt.opusordino.data.TaskFlowRepository
import com.jackkamaryt.opusordino.model.TaskFlow
import com.jackkamaryt.opusordino.model.TaskItem
import com.jackkamaryt.opusordino.model.TaskPriority
import com.jackkamaryt.opusordino.model.TaskStatus
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class DashboardFlowFilter(val label: String) {
  ALL("All"),
  ACTIVE("Active"),
  COMPLETED("Completed"),
}

data class DashboardUiState(
  val allFlows: List<TaskFlow> = emptyList(),
  val filteredFlows: List<TaskFlow> = emptyList(),
  val availableCategories: List<String> = listOf("All"),
  val searchQuery: String = "",
  val selectedCategory: String = "All",
  val statusFilter: DashboardFlowFilter = DashboardFlowFilter.ALL,
) {
  val totalTasks: Int
    get() = allFlows.sumOf { it.totalTaskCount }

  val completedTasks: Int
    get() = allFlows.sumOf { it.completedTaskCount }

  val inProgressTasks: Int
    get() = allFlows.sumOf { it.inProgressTaskCount }

  val activeTasks: Int
    get() = totalTasks - completedTasks

  val overallProgress: Float
    get() = if (totalTasks == 0) 0f else completedTasks.toFloat() / totalTasks.toFloat()

  val overdueTasks: Int
    get() = allFlows.sumOf { flow -> flow.tasks.count { it.isOverdue() } }

  val dueTodayTasks: Int
    get() = allFlows.sumOf { flow -> flow.tasks.count { it.isDueToday() } }
}

class OpusOrdinoViewModel(
  private val repository: TaskFlowRepository,
) : ViewModel() {

  private val searchQuery = MutableStateFlow("")
  private val selectedCategory = MutableStateFlow("All")
  private val statusFilter = MutableStateFlow(DashboardFlowFilter.ALL)

  val flows: StateFlow<List<TaskFlow>> = repository.flows

  val dashboardState: StateFlow<DashboardUiState> =
    combine(
      repository.flows,
      searchQuery,
      selectedCategory,
      statusFilter,
    ) { allFlows, query, category, filter ->
      val categories = listOf("All") + allFlows.map { it.category }.filter { it.isNotBlank() }.distinct().sorted()
      val effectiveCategory = if (category in categories) category else "All"
      val trimmedQuery = query.trim()

      val filtered = allFlows.filter { flow ->
        if (effectiveCategory != "All" && flow.category != effectiveCategory) return@filter false
        when (filter) {
          DashboardFlowFilter.ALL -> Unit
          DashboardFlowFilter.ACTIVE -> if (flow.isCompleted) return@filter false
          DashboardFlowFilter.COMPLETED -> if (!flow.isCompleted) return@filter false
        }
        if (trimmedQuery.isEmpty()) return@filter true
        flow.title.contains(trimmedQuery, ignoreCase = true) ||
          flow.category.contains(trimmedQuery, ignoreCase = true) ||
          flow.notes.contains(trimmedQuery, ignoreCase = true) ||
          flow.tasks.any { it.title.contains(trimmedQuery, ignoreCase = true) }
      }

      DashboardUiState(
        allFlows = allFlows,
        filteredFlows = filtered,
        availableCategories = categories,
        searchQuery = query,
        selectedCategory = effectiveCategory,
        statusFilter = filter,
      )
    }.stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(5_000),
      initialValue = DashboardUiState(allFlows = repository.flows.value, filteredFlows = repository.flows.value),
    )

  fun setSearchQuery(value: String) {
    searchQuery.value = value
  }

  fun setSelectedCategory(category: String) {
    selectedCategory.value = category
  }

  fun setStatusFilter(filter: DashboardFlowFilter) {
    statusFilter.value = filter
  }

  fun resetDashboardFilters() {
    searchQuery.value = ""
    selectedCategory.value = "All"
    statusFilter.value = DashboardFlowFilter.ALL
  }

  fun createFlow(
    title: String,
    category: String,
    colorHex: String,
    iconKey: String,
    notes: String,
    isPinned: Boolean,
    onCreated: (String) -> Unit = {},
  ) {
    viewModelScope.launch {
      val id = repository.createFlow(title, category, colorHex, iconKey, notes, isPinned)
      onCreated(id)
    }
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
    viewModelScope.launch {
      repository.updateFlow(flowId, title, category, colorHex, iconKey, notes, isPinned)
    }
  }

  fun togglePin(flowId: String) {
    viewModelScope.launch { repository.togglePin(flowId) }
  }

  fun resetFlowProgress(flowId: String) {
    viewModelScope.launch { repository.resetFlowProgress(flowId) }
  }

  fun deleteFlow(flowId: String) {
    viewModelScope.launch { repository.deleteFlow(flowId) }
  }

  fun duplicateFlow(flowId: String, onDuplicated: (String) -> Unit = {}) {
    viewModelScope.launch {
      val newId = repository.duplicateFlow(flowId)
      if (newId != null) onDuplicated(newId)
    }
  }

  fun clearCompletedTasks(flowId: String) {
    viewModelScope.launch { repository.clearCompletedTasks(flowId) }
  }

  fun restoreTask(task: TaskItem) {
    viewModelScope.launch { repository.restoreTask(task) }
  }

  fun addTask(
    flowId: String,
    title: String,
    details: String = "",
    status: TaskStatus = TaskStatus.TODO,
    priority: TaskPriority = TaskPriority.MEDIUM,
    dueDateMillis: Long? = null,
  ) {
    viewModelScope.launch {
      repository.addTask(flowId, title, details, status, priority, dueDateMillis)
    }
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
    viewModelScope.launch {
      repository.updateTask(taskId, flowId, title, details, status, priority, dueDateMillis)
    }
  }

  fun toggleTaskCompletion(task: TaskItem) {
    viewModelScope.launch { repository.toggleTaskCompletion(task) }
  }

  fun cycleTaskStatus(task: TaskItem) {
    viewModelScope.launch { repository.cycleTaskStatus(task) }
  }

  fun deleteTask(taskId: String, flowId: String) {
    viewModelScope.launch { repository.deleteTask(taskId, flowId) }
  }

  fun moveTask(taskId: String, flowId: String, offset: Int) {
    viewModelScope.launch { repository.moveTask(taskId, flowId, offset) }
  }

  companion object {
    fun factory(repository: TaskFlowRepository): ViewModelProvider.Factory =
      object : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
          return OpusOrdinoViewModel(repository) as T
        }
      }
  }
}
