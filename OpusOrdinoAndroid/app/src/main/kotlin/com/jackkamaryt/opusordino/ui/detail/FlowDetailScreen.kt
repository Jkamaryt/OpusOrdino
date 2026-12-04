package com.jackkamaryt.opusordino.ui.detail

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.jackkamaryt.opusordino.model.TaskFlow
import com.jackkamaryt.opusordino.model.TaskItem
import com.jackkamaryt.opusordino.model.TaskPriority
import com.jackkamaryt.opusordino.model.TaskStatus
import com.jackkamaryt.opusordino.ui.OpusOrdinoViewModel
import com.jackkamaryt.opusordino.ui.components.FlowEditorDialog
import com.jackkamaryt.opusordino.ui.components.TaskEditorDialog
import com.jackkamaryt.opusordino.ui.theme.flowIconVector
import com.jackkamaryt.opusordino.ui.theme.formatShortDate
import com.jackkamaryt.opusordino.ui.theme.parseHexColor
import com.jackkamaryt.opusordino.ui.theme.priorityTintColor
import com.jackkamaryt.opusordino.ui.theme.statusTintColor
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

enum class StepFilter(val label: String) {
  ALL("All"),
  TODO("To Do"),
  IN_PROGRESS("In Progress"),
  DONE("Done");

  fun matches(status: TaskStatus): Boolean =
    when (this) {
      ALL -> true
      TODO -> status == TaskStatus.TODO
      IN_PROGRESS -> status == TaskStatus.IN_PROGRESS
      DONE -> status == TaskStatus.DONE
    }
}

@Composable
fun FlowDetailRoute(
  flowId: String,
  viewModel: OpusOrdinoViewModel,
  onNavigateBack: () -> Unit,
) {
  val flows by viewModel.flows.collectAsStateWithLifecycle()
  val flow = flows.firstOrNull { it.id == flowId }

  if (flow == null) {
    Scaffold(
      topBar = {
        @OptIn(ExperimentalMaterial3Api::class)
        TopAppBar(
          title = { Text("Task Flow") },
          navigationIcon = {
            IconButton(onClick = onNavigateBack) {
              Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
            }
          },
        )
      }
    ) { padding ->
      Box(
        modifier = Modifier
          .fillMaxSize()
          .padding(padding),
        contentAlignment = Alignment.Center,
      ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
          Text("Task flow not found")
          OutlinedButton(onClick = onNavigateBack) {
            Text("Back to Dashboard")
          }
        }
      }
    }
    return
  }

  FlowDetailScreen(
    flow = flow,
    onNavigateBack = onNavigateBack,
    onUpdateFlow = { title, category, colorHex, iconKey, notes, isPinned ->
      viewModel.updateFlow(flow.id, title, category, colorHex, iconKey, notes, isPinned)
    },
    onTogglePin = { viewModel.togglePin(flow.id) },
    onDuplicateFlow = { viewModel.duplicateFlow(flow.id) },
    onResetFlow = { viewModel.resetFlowProgress(flow.id) },
    onClearCompleted = { viewModel.clearCompletedTasks(flow.id) },
    onDeleteFlow = {
      viewModel.deleteFlow(flow.id)
      onNavigateBack()
    },
    onAddTask = { title, details, status, priority, dueDateMillis ->
      viewModel.addTask(flow.id, title, details, status, priority, dueDateMillis)
    },
    onUpdateTask = { taskId, title, details, status, priority, dueDateMillis ->
      viewModel.updateTask(taskId, flow.id, title, details, status, priority, dueDateMillis)
    },
    onToggleDone = viewModel::toggleTaskCompletion,
    onCycleStatus = viewModel::cycleTaskStatus,
    onMoveTask = { taskId, offset -> viewModel.moveTask(taskId, flow.id, offset) },
    onDeleteTask = { task -> viewModel.deleteTask(task.id, flow.id) },
    onRestoreTask = viewModel::restoreTask,
  )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FlowDetailScreen(
  flow: TaskFlow,
  onNavigateBack: () -> Unit,
  onUpdateFlow: (String, String, String, String, String, Boolean) -> Unit,
  onTogglePin: () -> Unit,
  onDuplicateFlow: () -> Unit,
  onResetFlow: () -> Unit,
  onClearCompleted: () -> Unit,
  onDeleteFlow: () -> Unit,
  onAddTask: (String, String, TaskStatus, TaskPriority, Long?) -> Unit,
  onUpdateTask: (String, String, String, TaskStatus, TaskPriority, Long?) -> Unit,
  onToggleDone: (TaskItem) -> Unit,
  onCycleStatus: (TaskItem) -> Unit,
  onMoveTask: (String, Int) -> Unit,
  onDeleteTask: (TaskItem) -> Unit,
  onRestoreTask: (TaskItem) -> Unit,
) {
  val accentColor = parseHexColor(flow.colorHex)
  var quickStepTitle by remember { mutableStateOf("") }
  var stepFilter by remember { mutableStateOf(StepFilter.ALL) }
  var flowMenuExpanded by remember { mutableStateOf(false) }
  var showEditFlowDialog by remember { mutableStateOf(false) }
  var showDeleteFlowConfirm by remember { mutableStateOf(false) }
  var showAddTaskDialog by remember { mutableStateOf(false) }
  var editingTask by remember { mutableStateOf<TaskItem?>(null) }

  val snackbarHostState = remember { SnackbarHostState() }
  val scope = rememberCoroutineScope()
  val haptics = LocalHapticFeedback.current

  val orderedTasks = flow.orderedTasks
  val visibleTasks = orderedTasks.filter { stepFilter.matches(it.status) }

  fun submitQuickStep() {
    val trimmed = quickStepTitle.trim()
    if (trimmed.isNotEmpty()) {
      onAddTask(trimmed, "", TaskStatus.TODO, TaskPriority.MEDIUM, null)
      quickStepTitle = ""
      haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
    }
  }

  fun deleteStepWithUndo(task: TaskItem) {
    onDeleteTask(task)
    scope.launch {
      snackbarHostState.currentSnackbarData?.dismiss()
      val result = snackbarHostState.showSnackbar(
        message = "Deleted “${task.title}”",
        actionLabel = "Undo",
        duration = SnackbarDuration.Short,
      )
      if (result == SnackbarResult.ActionPerformed) {
        onRestoreTask(task)
      }
    }
  }

  Scaffold(
    containerColor = MaterialTheme.colorScheme.background,
    snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
    topBar = {
      TopAppBar(
        colors = TopAppBarDefaults.topAppBarColors(
          containerColor = MaterialTheme.colorScheme.background,
        ),
        title = {
          Text(
            text = flow.title,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        },
        navigationIcon = {
          IconButton(onClick = onNavigateBack) {
            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
          }
        },
        actions = {
          Box {
            IconButton(onClick = { flowMenuExpanded = true }) {
              Icon(Icons.Rounded.MoreVert, contentDescription = "Flow actions")
            }
            DropdownMenu(
              expanded = flowMenuExpanded,
              onDismissRequest = { flowMenuExpanded = false },
            ) {
              DropdownMenuItem(
                text = { Text("Edit flow") },
                leadingIcon = { Icon(Icons.Rounded.Edit, contentDescription = null) },
                onClick = {
                  flowMenuExpanded = false
                  showEditFlowDialog = true
                },
              )
              DropdownMenuItem(
                text = { Text(if (flow.isPinned) "Unpin flow" else "Pin flow") },
                leadingIcon = { Icon(Icons.Rounded.PushPin, contentDescription = null) },
                onClick = {
                  flowMenuExpanded = false
                  onTogglePin()
                },
              )
              DropdownMenuItem(
                text = { Text("Duplicate flow") },
                leadingIcon = { Icon(Icons.Rounded.ContentCopy, contentDescription = null) },
                onClick = {
                  flowMenuExpanded = false
                  onDuplicateFlow()
                  scope.launch {
                    snackbarHostState.showSnackbar("Duplicated “${flow.title}”", duration = SnackbarDuration.Short)
                  }
                },
              )
              if (flow.completedTaskCount > 0 || flow.inProgressTaskCount > 0) {
                DropdownMenuItem(
                  text = { Text("Reset all steps to To Do") },
                  leadingIcon = { Icon(Icons.Rounded.Refresh, contentDescription = null) },
                  onClick = {
                    flowMenuExpanded = false
                    onResetFlow()
                  },
                )
              }
              if (flow.completedTaskCount > 0) {
                DropdownMenuItem(
                  text = { Text("Clear completed steps") },
                  leadingIcon = { Icon(Icons.Rounded.CleaningServices, contentDescription = null) },
                  onClick = {
                    flowMenuExpanded = false
                    onClearCompleted()
                  },
                )
              }
              DropdownMenuItem(
                text = { Text("Delete flow", color = MaterialTheme.colorScheme.error) },
                leadingIcon = {
                  Icon(Icons.Rounded.Delete, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                },
                onClick = {
                  flowMenuExpanded = false
                  showDeleteFlowConfirm = true
                },
              )
            }
          }
        },
      )
    },
    floatingActionButton = {
      FloatingActionButton(
        onClick = { showAddTaskDialog = true },
        containerColor = accentColor,
        contentColor = Color.White,
      ) {
        Icon(Icons.Rounded.Add, contentDescription = "Add detailed step")
      }
    },
  ) { innerPadding ->
    LazyColumn(
      modifier = Modifier
        .fillMaxSize()
        .padding(innerPadding),
      contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      item(key = "header") {
        FlowHeaderCard(flow = flow, accentColor = accentColor)
      }

      item(key = "celebration") {
        AnimatedVisibility(visible = flow.isCompleted) {
          Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = Color(0xFF1E6B52).copy(alpha = 0.14f)),
            border = BorderStroke(1.dp, Color(0xFF1E6B52).copy(alpha = 0.3f)),
          ) {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
              Icon(
                imageVector = Icons.Rounded.TaskAlt,
                contentDescription = null,
                tint = Color(0xFF1E6B52),
                modifier = Modifier.size(26.dp),
              )
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = "Flow Complete!",
                  style = MaterialTheme.typography.titleSmall,
                  fontWeight = FontWeight.Bold,
                  color = Color(0xFF1E6B52),
                )
                Text(
                  text = "All ${flow.totalTaskCount} steps finished.",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
              FilledTonalButton(
                onClick = {
                  haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                  onResetFlow()
                },
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
              ) {
                Icon(Icons.Rounded.Replay, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.size(4.dp))
                Text("Run Again", style = MaterialTheme.typography.labelMedium)
              }
            }
          }
        }
      }

      item(key = "quickAdd") {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          OutlinedTextField(
            value = quickStepTitle,
            onValueChange = { quickStepTitle = it },
            placeholder = { Text("Quick add a step...") },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { submitQuickStep() }),
            modifier = Modifier.weight(1f),
          )
          FilledIconButton(
            onClick = { submitQuickStep() },
            enabled = quickStepTitle.trim().isNotEmpty(),
            colors = IconButtonDefaults.filledIconButtonColors(
              containerColor = accentColor,
              contentColor = Color.White,
            ),
          ) {
            Icon(Icons.Rounded.Add, contentDescription = "Quick add step")
          }
        }
      }

      item(key = "filters") {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          StepFilter.entries.forEach { filter ->
            val count = orderedTasks.count { filter.matches(it.status) }
            FilterChip(
              selected = stepFilter == filter,
              onClick = { stepFilter = filter },
              label = { Text("${filter.label} ($count)") },
            )
          }
        }
      }

      if (visibleTasks.isEmpty()) {
        item(key = "emptySteps") {
          Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
          ) {
            Column(
              modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Text(
                text = if (orderedTasks.isEmpty()) "No steps yet" else "No ${stepFilter.label.lowercase()} steps",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
              )
              Text(
                text = if (orderedTasks.isEmpty()) {
                  "Use quick-add above or tap + to add your first step."
                } else {
                  "Switch filter to view the other steps in this flow."
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              if (orderedTasks.isNotEmpty()) {
                OutlinedButton(onClick = { stepFilter = StepFilter.ALL }) {
                  Text("Show All Steps")
                }
              }
            }
          }
        }
      } else {
        items(visibleTasks, key = { it.id }) { task ->
          val fullIndex = orderedTasks.indexOfFirst { it.id == task.id }
          SwipeableTaskStepCard(
            task = task,
            accentColor = accentColor,
            modifier = Modifier.animateItem(),
            canMoveUp = stepFilter == StepFilter.ALL && fullIndex > 0,
            canMoveDown = stepFilter == StepFilter.ALL && fullIndex in 0 until orderedTasks.lastIndex,
            onToggleDone = {
              haptics.performHapticFeedback(HapticFeedbackType.LongPress)
              onToggleDone(task)
            },
            onCycleStatus = {
              haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
              onCycleStatus(task)
            },
            onMoveUp = { onMoveTask(task.id, -1) },
            onMoveDown = { onMoveTask(task.id, 1) },
            onEdit = { editingTask = task },
            onDelete = { deleteStepWithUndo(task) },
          )
        }
      }
    }
  }

  if (showEditFlowDialog) {
    FlowEditorDialog(
      editingFlow = flow,
      onDismiss = { showEditFlowDialog = false },
      onSave = { title, category, colorHex, iconKey, notes, isPinned ->
        showEditFlowDialog = false
        onUpdateFlow(title, category, colorHex, iconKey, notes, isPinned)
      },
    )
  }

  if (showAddTaskDialog) {
    TaskEditorDialog(
      onDismiss = { showAddTaskDialog = false },
      onSave = { title, details, status, priority, dueDateMillis ->
        showAddTaskDialog = false
        onAddTask(title, details, status, priority, dueDateMillis)
      },
    )
  }

  editingTask?.let { task ->
    TaskEditorDialog(
      editingTask = task,
      onDismiss = { editingTask = null },
      onSave = { title, details, status, priority, dueDateMillis ->
        editingTask = null
        onUpdateTask(task.id, title, details, status, priority, dueDateMillis)
      },
    )
  }

  if (showDeleteFlowConfirm) {
    AlertDialog(
      onDismissRequest = { showDeleteFlowConfirm = false },
      title = { Text("Delete “${flow.title}”?") },
      text = {
        Text("All ${flow.totalTaskCount} local step(s) in this flow will be permanently deleted from this device.")
      },
      confirmButton = {
        Button(
          onClick = {
            showDeleteFlowConfirm = false
            onDeleteFlow()
          },
          colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
        ) {
          Text("Delete")
        }
      },
      dismissButton = {
        TextButton(onClick = { showDeleteFlowConfirm = false }) {
          Text("Cancel")
        }
      },
    )
  }
}

@Composable
private fun FlowHeaderCard(flow: TaskFlow, accentColor: Color) {
  val animatedProgress by animateFloatAsState(
    targetValue = flow.completionProgress,
    animationSpec = tween(durationMillis = 380),
    label = "detailProgress",
  )

  Card(
    shape = RoundedCornerShape(20.dp),
    border = BorderStroke(1.dp, accentColor.copy(alpha = 0.24f)),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Box(
          modifier = Modifier
            .size(48.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(accentColor),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = flowIconVector(flow.iconKey),
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier.size(26.dp),
          )
        }

        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = flow.title,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
          )
          Spacer(modifier = Modifier.height(4.dp))
          Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Surface(
              shape = RoundedCornerShape(50),
              color = accentColor.copy(alpha = 0.16f),
            ) {
              Text(
                text = flow.category,
                style = MaterialTheme.typography.labelSmall,
                color = accentColor,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
              )
            }
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
              Icon(
                imageVector = Icons.Rounded.Storage,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(13.dp),
              )
              Text(
                text = "Stored locally",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        }
      }

      if (flow.notes.isNotBlank()) {
        Text(
          text = flow.notes,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }

      Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        LinearProgressIndicator(
          progress = { animatedProgress },
          modifier = Modifier
            .fillMaxWidth()
            .height(7.dp)
            .clip(CircleShape),
          color = accentColor,
          trackColor = accentColor.copy(alpha = 0.16f),
          strokeCap = StrokeCap.Round,
        )
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Text(
            text = "${flow.completedTaskCount} of ${flow.totalTaskCount} steps completed",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Text(
            text = "${(animatedProgress * 100).roundToInt()}%",
            style = MaterialTheme.typography.labelSmall,
            color = accentColor,
            fontWeight = FontWeight.Bold,
          )
        }
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SwipeableTaskStepCard(
  task: TaskItem,
  accentColor: Color,
  modifier: Modifier = Modifier,
  canMoveUp: Boolean,
  canMoveDown: Boolean,
  onToggleDone: () -> Unit,
  onCycleStatus: () -> Unit,
  onMoveUp: () -> Unit,
  onMoveDown: () -> Unit,
  onEdit: () -> Unit,
  onDelete: () -> Unit,
) {
  val dismissState = rememberSwipeToDismissBoxState(
    confirmValueChange = { value ->
      when (value) {
        SwipeToDismissBoxValue.StartToEnd -> {
          onToggleDone()
          false
        }
        SwipeToDismissBoxValue.EndToStart -> {
          onDelete()
          true
        }
        SwipeToDismissBoxValue.Settled -> false
      }
    }
  )

  SwipeToDismissBox(
    state = dismissState,
    modifier = modifier,
    backgroundContent = {
      val direction = dismissState.dismissDirection
      val bgColor = when (direction) {
        SwipeToDismissBoxValue.StartToEnd -> Color(0xFF1E6B52)
        SwipeToDismissBoxValue.EndToStart -> MaterialTheme.colorScheme.error
        SwipeToDismissBoxValue.Settled -> Color.Transparent
      }
      val alignment = when (direction) {
        SwipeToDismissBoxValue.StartToEnd -> Alignment.CenterStart
        else -> Alignment.CenterEnd
      }
      Box(
        modifier = Modifier
          .fillMaxSize()
          .clip(RoundedCornerShape(16.dp))
          .background(bgColor)
          .padding(horizontal = 20.dp),
        contentAlignment = alignment,
      ) {
        if (direction == SwipeToDismissBoxValue.StartToEnd) {
          Icon(
            imageVector = Icons.Rounded.CheckCircle,
            contentDescription = "Toggle done",
            tint = Color.White,
          )
        } else if (direction == SwipeToDismissBoxValue.EndToStart) {
          Icon(
            imageVector = Icons.Rounded.Delete,
            contentDescription = "Delete step",
            tint = Color.White,
          )
        }
      }
    },
  ) {
    TaskStepCard(
      task = task,
      accentColor = accentColor,
      canMoveUp = canMoveUp,
      canMoveDown = canMoveDown,
      onToggleDone = onToggleDone,
      onCycleStatus = onCycleStatus,
      onMoveUp = onMoveUp,
      onMoveDown = onMoveDown,
      onEdit = onEdit,
      onDelete = onDelete,
    )
  }
}

@Composable
private fun TaskStepCard(
  task: TaskItem,
  accentColor: Color,
  canMoveUp: Boolean,
  canMoveDown: Boolean,
  onToggleDone: () -> Unit,
  onCycleStatus: () -> Unit,
  onMoveUp: () -> Unit,
  onMoveDown: () -> Unit,
  onEdit: () -> Unit,
  onDelete: () -> Unit,
) {
  val isDone = task.status == TaskStatus.DONE
  val statusColor = statusTintColor(task.status, MaterialTheme.colorScheme.onSurfaceVariant)
  val priorityColor = priorityTintColor(task.priority, MaterialTheme.colorScheme.onSurfaceVariant)
  var menuExpanded by remember { mutableStateOf(false) }

  Card(
    onClick = onEdit,
    shape = RoundedCornerShape(16.dp),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(start = 6.dp, end = 6.dp, top = 10.dp, bottom = 10.dp),
      verticalAlignment = Alignment.Top,
    ) {
      IconButton(onClick = onToggleDone) {
        Icon(
          imageVector = if (isDone) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
          contentDescription = if (isDone) "Mark incomplete" else "Mark complete",
          tint = if (isDone) Color(0xFF1E6B52) else accentColor,
        )
      }

      Column(
        modifier = Modifier
          .weight(1f)
          .padding(top = 6.dp, end = 4.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        Text(
          text = task.title,
          style = MaterialTheme.typography.bodyLarge,
          fontWeight = FontWeight.Medium,
          textDecoration = if (isDone) TextDecoration.LineThrough else TextDecoration.None,
          color = if (isDone) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
        )

        if (task.details.isNotBlank()) {
          Text(
            text = task.details,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }

        Row(
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Surface(
            shape = RoundedCornerShape(50),
            color = statusColor.copy(alpha = 0.14f),
            modifier = Modifier
              .clip(RoundedCornerShape(50))
              .clickable(onClick = onCycleStatus),
          ) {
            Text(
              text = task.status.label,
              style = MaterialTheme.typography.labelSmall,
              color = statusColor,
              fontWeight = FontWeight.SemiBold,
              modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            )
          }

          Surface(
            shape = RoundedCornerShape(50),
            color = priorityColor.copy(alpha = 0.12f),
          ) {
            Text(
              text = task.priority.label,
              style = MaterialTheme.typography.labelSmall,
              color = priorityColor,
              modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            )
          }

          task.dueDateMillis?.let { due ->
            val overdue = task.isOverdue()
            val dueColor = if (overdue) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
            Surface(
              shape = RoundedCornerShape(50),
              color = dueColor.copy(alpha = 0.14f),
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
              ) {
                Icon(
                  imageVector = Icons.Rounded.CalendarMonth,
                  contentDescription = null,
                  tint = dueColor,
                  modifier = Modifier.size(12.dp),
                )
                Text(
                  text = formatShortDate(due),
                  style = MaterialTheme.typography.labelSmall,
                  color = dueColor,
                )
              }
            }
          }
        }
      }

      Box {
        IconButton(onClick = { menuExpanded = true }) {
          Icon(Icons.Rounded.MoreVert, contentDescription = "Step actions")
        }
        DropdownMenu(
          expanded = menuExpanded,
          onDismissRequest = { menuExpanded = false },
        ) {
          DropdownMenuItem(
            text = { Text("Edit step") },
            leadingIcon = { Icon(Icons.Rounded.Edit, contentDescription = null) },
            onClick = {
              menuExpanded = false
              onEdit()
            },
          )
          DropdownMenuItem(
            text = { Text("Advance to ${task.status.next().label}") },
            onClick = {
              menuExpanded = false
              onCycleStatus()
            },
          )
          if (canMoveUp) {
            DropdownMenuItem(
              text = { Text("Move up") },
              leadingIcon = { Icon(Icons.Rounded.KeyboardArrowUp, contentDescription = null) },
              onClick = {
                menuExpanded = false
                onMoveUp()
              },
            )
          }
          if (canMoveDown) {
            DropdownMenuItem(
              text = { Text("Move down") },
              leadingIcon = { Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = null) },
              onClick = {
                menuExpanded = false
                onMoveDown()
              },
            )
          }
          DropdownMenuItem(
            text = { Text("Delete step", color = MaterialTheme.colorScheme.error) },
            leadingIcon = {
              Icon(Icons.Rounded.Delete, contentDescription = null, tint = MaterialTheme.colorScheme.error)
            },
            onClick = {
              menuExpanded = false
              onDelete()
            },
          )
        }
      }
    }
  }
}
