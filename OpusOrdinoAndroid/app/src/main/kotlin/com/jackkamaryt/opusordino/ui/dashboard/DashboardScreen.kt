package com.jackkamaryt.opusordino.ui.dashboard

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PlayCircleOutline
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.jackkamaryt.opusordino.model.TaskFlow
import com.jackkamaryt.opusordino.model.TaskItem
import com.jackkamaryt.opusordino.model.TaskStatus
import com.jackkamaryt.opusordino.ui.DashboardFlowFilter
import com.jackkamaryt.opusordino.ui.DashboardUiState
import com.jackkamaryt.opusordino.ui.OpusOrdinoViewModel
import com.jackkamaryt.opusordino.ui.components.FlowEditorDialog
import com.jackkamaryt.opusordino.ui.theme.flowIconVector
import com.jackkamaryt.opusordino.ui.theme.parseHexColor
import com.jackkamaryt.opusordino.ui.theme.statusTintColor
import kotlinx.coroutines.launch
import java.util.Calendar
import kotlin.math.roundToInt

private fun timeOfDayGreeting(): String {
  val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
  return when {
    hour < 12 -> "Good morning"
    hour < 17 -> "Good afternoon"
    else -> "Good evening"
  }
}

@Composable
fun DashboardRoute(
  viewModel: OpusOrdinoViewModel,
  onOpenFlow: (String) -> Unit,
) {
  val uiState by viewModel.dashboardState.collectAsStateWithLifecycle()

  DashboardScreen(
    uiState = uiState,
    onSearchChange = viewModel::setSearchQuery,
    onSelectCategory = viewModel::setSelectedCategory,
    onSelectStatusFilter = viewModel::setStatusFilter,
    onResetFilters = viewModel::resetDashboardFilters,
    onOpenFlow = onOpenFlow,
    onCreateFlow = { title, category, colorHex, iconKey, notes, isPinned ->
      viewModel.createFlow(title, category, colorHex, iconKey, notes, isPinned) { createdId ->
        onOpenFlow(createdId)
      }
    },
    onUpdateFlow = viewModel::updateFlow,
    onTogglePin = viewModel::togglePin,
    onDuplicateFlow = { flowId ->
      viewModel.duplicateFlow(flowId)
    },
    onResetFlow = viewModel::resetFlowProgress,
    onDeleteFlow = viewModel::deleteFlow,
    onQuickCompleteStep = viewModel::toggleTaskCompletion,
  )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(
  uiState: DashboardUiState,
  onSearchChange: (String) -> Unit,
  onSelectCategory: (String) -> Unit,
  onSelectStatusFilter: (DashboardFlowFilter) -> Unit,
  onResetFilters: () -> Unit,
  onOpenFlow: (String) -> Unit,
  onCreateFlow: (String, String, String, String, String, Boolean) -> Unit,
  onUpdateFlow: (String, String, String, String, String, String, Boolean) -> Unit,
  onTogglePin: (String) -> Unit,
  onDuplicateFlow: (String) -> Unit = {},
  onResetFlow: (String) -> Unit,
  onDeleteFlow: (String) -> Unit,
  onQuickCompleteStep: (TaskItem) -> Unit = {},
) {
  var showCreateDialog by remember { mutableStateOf(false) }
  var showLocalInfoDialog by remember { mutableStateOf(false) }
  var editingFlow by remember { mutableStateOf<TaskFlow?>(null) }
  var deletingFlow by remember { mutableStateOf<TaskFlow?>(null) }

  val snackbarHostState = remember { SnackbarHostState() }
  val scope = rememberCoroutineScope()
  val haptics = LocalHapticFeedback.current

  Scaffold(
    containerColor = MaterialTheme.colorScheme.background,
    snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
    topBar = {
      TopAppBar(
        colors = TopAppBarDefaults.topAppBarColors(
          containerColor = MaterialTheme.colorScheme.background,
        ),
        title = {
          Column {
            Text(
              text = "OpusOrdino",
              style = MaterialTheme.typography.titleLarge,
              fontWeight = FontWeight.Bold,
            )
            Text(
              text = "${timeOfDayGreeting()} · Solo Workspace",
              style = MaterialTheme.typography.labelMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        },
        actions = {
          Surface(
            onClick = { showLocalInfoDialog = true },
            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
            shape = RoundedCornerShape(50),
            modifier = Modifier.padding(end = 12.dp),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
              Icon(
                imageVector = Icons.Rounded.Shield,
                contentDescription = "Local storage details",
                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.size(14.dp),
              )
              Text(
                text = "Local Only",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
                fontWeight = FontWeight.SemiBold,
              )
            }
          }
        },
      )
    },
    floatingActionButton = {
      ExtendedFloatingActionButton(
        onClick = { showCreateDialog = true },
        containerColor = MaterialTheme.colorScheme.primary,
        contentColor = MaterialTheme.colorScheme.onPrimary,
        icon = { Icon(Icons.Rounded.Add, contentDescription = null) },
        text = { Text("New Flow") },
      )
    },
  ) { innerPadding ->
    LazyColumn(
      modifier = Modifier
        .fillMaxSize()
        .padding(innerPadding),
      contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      item(key = "summary") {
        DashboardSummaryCard(uiState = uiState)
      }

      item(key = "search") {
        OutlinedTextField(
          value = uiState.searchQuery,
          onValueChange = onSearchChange,
          placeholder = { Text("Search flows or steps") },
          leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
          trailingIcon = {
            if (uiState.searchQuery.isNotEmpty()) {
              IconButton(onClick = { onSearchChange("") }) {
                Icon(Icons.Rounded.Clear, contentDescription = "Clear search")
              }
            }
          },
          singleLine = true,
          shape = RoundedCornerShape(16.dp),
          modifier = Modifier.fillMaxWidth(),
        )
      }

      item(key = "statusFilter") {
        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
          DashboardFlowFilter.entries.forEachIndexed { index, filter ->
            SegmentedButton(
              selected = uiState.statusFilter == filter,
              onClick = { onSelectStatusFilter(filter) },
              shape = SegmentedButtonDefaults.itemShape(
                index = index,
                count = DashboardFlowFilter.entries.size,
              ),
              label = { Text(filter.label) },
            )
          }
        }
      }

      if (uiState.availableCategories.size > 1) {
        item(key = "categories") {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            uiState.availableCategories.forEach { category ->
              FilterChip(
                selected = uiState.selectedCategory == category,
                onClick = { onSelectCategory(category) },
                label = { Text(category) },
              )
            }
          }
        }
      }

      if (uiState.filteredFlows.isEmpty()) {
        item(key = "empty") {
          EmptyDashboardState(
            hasAnyFlows = uiState.allFlows.isNotEmpty(),
            onCreateFlow = { showCreateDialog = true },
            onResetFilters = onResetFilters,
          )
        }
      } else {
        items(uiState.filteredFlows, key = { it.id }) { flow ->
          TaskFlowCard(
            flow = flow,
            modifier = Modifier.animateItem(),
            onOpen = { onOpenFlow(flow.id) },
            onTogglePin = {
              haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
              onTogglePin(flow.id)
            },
            onDuplicate = {
              onDuplicateFlow(flow.id)
              scope.launch {
                snackbarHostState.showSnackbar(
                  message = "Duplicated “${flow.title}”",
                  duration = SnackbarDuration.Short,
                )
              }
            },
            onEdit = { editingFlow = flow },
            onReset = {
              onResetFlow(flow.id)
              scope.launch {
                snackbarHostState.showSnackbar(
                  message = "Reset steps in “${flow.title}”",
                  duration = SnackbarDuration.Short,
                )
              }
            },
            onDelete = { deletingFlow = flow },
            onQuickComplete = { nextStep ->
              haptics.performHapticFeedback(HapticFeedbackType.LongPress)
              onQuickCompleteStep(nextStep)
              scope.launch {
                snackbarHostState.showSnackbar(
                  message = "Completed “${nextStep.title}”",
                  duration = SnackbarDuration.Short,
                )
              }
            },
          )
        }
      }
    }
  }

  if (showCreateDialog) {
    FlowEditorDialog(
      onDismiss = { showCreateDialog = false },
      onSave = { title, category, colorHex, iconKey, notes, isPinned ->
        showCreateDialog = false
        onCreateFlow(title, category, colorHex, iconKey, notes, isPinned)
      },
    )
  }

  editingFlow?.let { flow ->
    FlowEditorDialog(
      editingFlow = flow,
      onDismiss = { editingFlow = null },
      onSave = { title, category, colorHex, iconKey, notes, isPinned ->
        editingFlow = null
        onUpdateFlow(flow.id, title, category, colorHex, iconKey, notes, isPinned)
      },
    )
  }

  deletingFlow?.let { flow ->
    AlertDialog(
      onDismissRequest = { deletingFlow = null },
      title = { Text("Delete “${flow.title}”?") },
      text = {
        Text("This permanently removes the flow and its ${flow.totalTaskCount} local step(s) from this device.")
      },
      confirmButton = {
        Button(
          onClick = {
            val id = flow.id
            deletingFlow = null
            onDeleteFlow(id)
          },
          colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
        ) {
          Text("Delete")
        }
      },
      dismissButton = {
        TextButton(onClick = { deletingFlow = null }) {
          Text("Cancel")
        }
      },
    )
  }

  if (showLocalInfoDialog) {
    AlertDialog(
      onDismissRequest = { showLocalInfoDialog = false },
      icon = {
        Icon(
          imageVector = Icons.Rounded.Shield,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.primary,
        )
      },
      title = { Text("Solo On-Device Storage") },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Text(
            text = "All your task flows and steps are saved strictly in a private SQLite database on this device (opus_ordino_local.db).",
            style = MaterialTheme.typography.bodyMedium,
          )
          Text(
            text = "• ${uiState.allFlows.size} flow(s) · ${uiState.totalTasks} step(s) stored locally\n• No internet permission requested\n• Cloud backup and cross-device sync disabled",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      },
      confirmButton = {
        Button(onClick = { showLocalInfoDialog = false }) {
          Text("Got it")
        }
      },
    )
  }
}

@Composable
private fun DashboardSummaryCard(uiState: DashboardUiState) {
  val animatedProgress by animateFloatAsState(
    targetValue = uiState.overallProgress,
    animationSpec = tween(durationMillis = 450),
    label = "overallProgress",
  )

  Card(
    shape = RoundedCornerShape(22.dp),
    colors = CardDefaults.cardColors(containerColor = Color.Transparent),
  ) {
    Box(
      modifier = Modifier
        .fillMaxWidth()
        .background(
          brush = Brush.linearGradient(
            colors = listOf(
              Color(0xFF003B52),
              Color(0xFF00506E),
              Color(0xFF1A6D8E),
            )
          )
        )
        .padding(18.dp),
    ) {
      Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = "Your Task Flows",
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
              color = Color.White,
            )
            Spacer(modifier = Modifier.height(3.dp))
            Text(
              text = if (uiState.activeTasks == 0 && uiState.totalTasks > 0) {
                "Everything is wrapped up on this device."
              } else {
                "${uiState.activeTasks} active step(s) across ${uiState.allFlows.size} local flow(s)."
              },
              style = MaterialTheme.typography.bodySmall,
              color = Color.White.copy(alpha = 0.84f),
            )
          }

          Spacer(modifier = Modifier.width(12.dp))

          Box(contentAlignment = Alignment.Center, modifier = Modifier.size(62.dp)) {
            CircularProgressIndicator(
              progress = { animatedProgress },
              modifier = Modifier.fillMaxSize(),
              strokeWidth = 6.dp,
              color = Color(0xFF6CEAD0),
              trackColor = Color.White.copy(alpha = 0.2f),
              strokeCap = StrokeCap.Round,
            )
            Text(
              text = "${(animatedProgress * 100).roundToInt()}%",
              style = MaterialTheme.typography.labelLarge,
              fontWeight = FontWeight.Bold,
              color = Color.White,
            )
          }
        }

        if (uiState.overdueTasks > 0 || uiState.dueTodayTasks > 0) {
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (uiState.overdueTasks > 0) {
              Surface(
                shape = RoundedCornerShape(50),
                color = Color(0xFFFFB4AB).copy(alpha = 0.22f),
              ) {
                Row(
                  modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                  Icon(
                    imageVector = Icons.Rounded.WarningAmber,
                    contentDescription = null,
                    tint = Color(0xFFFFDAD6),
                    modifier = Modifier.size(14.dp),
                  )
                  Text(
                    text = "${uiState.overdueTasks} overdue",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color(0xFFFFDAD6),
                    fontWeight = FontWeight.SemiBold,
                  )
                }
              }
            }
            if (uiState.dueTodayTasks > 0) {
              Surface(
                shape = RoundedCornerShape(50),
                color = Color(0xFFFBBF24).copy(alpha = 0.22f),
              ) {
                Row(
                  modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                  Icon(
                    imageVector = Icons.Rounded.Event,
                    contentDescription = null,
                    tint = Color(0xFFFDE68A),
                    modifier = Modifier.size(14.dp),
                  )
                  Text(
                    text = "${uiState.dueTodayTasks} due today",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color(0xFFFDE68A),
                    fontWeight = FontWeight.SemiBold,
                  )
                }
              }
            }
          }
        }

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          HeroMetricTile(label = "Flows", value = uiState.allFlows.size.toString(), modifier = Modifier.weight(1f))
          HeroMetricTile(label = "Active", value = uiState.activeTasks.toString(), modifier = Modifier.weight(1f))
          HeroMetricTile(label = "Working", value = uiState.inProgressTasks.toString(), modifier = Modifier.weight(1f))
          HeroMetricTile(label = "Done", value = uiState.completedTasks.toString(), modifier = Modifier.weight(1f))
        }
      }
    }
  }
}

@Composable
private fun HeroMetricTile(label: String, value: String, modifier: Modifier = Modifier) {
  Surface(
    modifier = modifier,
    shape = RoundedCornerShape(14.dp),
    color = Color.White.copy(alpha = 0.13f),
  ) {
    Column(
      modifier = Modifier.padding(vertical = 9.dp, horizontal = 6.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Text(
        text = value,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold,
        color = Color.White,
      )
      Text(
        text = label,
        style = MaterialTheme.typography.labelSmall,
        color = Color.White.copy(alpha = 0.8f),
      )
    }
  }
}

@Composable
private fun TaskFlowCard(
  flow: TaskFlow,
  modifier: Modifier = Modifier,
  onOpen: () -> Unit,
  onTogglePin: () -> Unit,
  onDuplicate: () -> Unit,
  onEdit: () -> Unit,
  onReset: () -> Unit,
  onDelete: () -> Unit,
  onQuickComplete: (TaskItem) -> Unit,
) {
  val accentColor = parseHexColor(flow.colorHex)
  val animatedProgress by animateFloatAsState(
    targetValue = flow.completionProgress,
    animationSpec = tween(durationMillis = 380),
    label = "flowCardProgress",
  )
  var menuExpanded by remember { mutableStateOf(false) }

  Card(
    onClick = onOpen,
    modifier = modifier,
    shape = RoundedCornerShape(20.dp),
    border = BorderStroke(1.dp, accentColor.copy(alpha = 0.25f)),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Box(
          modifier = Modifier
            .size(42.dp)
            .clip(RoundedCornerShape(13.dp))
            .background(accentColor),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = flowIconVector(flow.iconKey),
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier.size(22.dp),
          )
        }

        Spacer(modifier = Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Text(
              text = flow.title,
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.SemiBold,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
              modifier = Modifier.weight(1f, fill = false),
            )
            if (flow.isPinned) {
              Icon(
                imageVector = Icons.Rounded.PushPin,
                contentDescription = "Pinned",
                tint = accentColor,
                modifier = Modifier.size(15.dp),
              )
            }
          }
          Text(
            text = flow.category,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }

        Box {
          IconButton(onClick = { menuExpanded = true }) {
            Icon(Icons.Rounded.MoreVert, contentDescription = "Flow options")
          }
          DropdownMenu(
            expanded = menuExpanded,
            onDismissRequest = { menuExpanded = false },
          ) {
            DropdownMenuItem(
              text = { Text(if (flow.isPinned) "Unpin" else "Pin to top") },
              leadingIcon = { Icon(Icons.Rounded.PushPin, contentDescription = null) },
              onClick = {
                menuExpanded = false
                onTogglePin()
              },
            )
            DropdownMenuItem(
              text = { Text("Edit flow") },
              leadingIcon = { Icon(Icons.Rounded.Edit, contentDescription = null) },
              onClick = {
                menuExpanded = false
                onEdit()
              },
            )
            DropdownMenuItem(
              text = { Text("Duplicate flow") },
              leadingIcon = { Icon(Icons.Rounded.ContentCopy, contentDescription = null) },
              onClick = {
                menuExpanded = false
                onDuplicate()
              },
            )
            if (flow.completedTaskCount > 0 || flow.inProgressTaskCount > 0) {
              DropdownMenuItem(
                text = { Text("Reset all steps") },
                leadingIcon = { Icon(Icons.Rounded.Refresh, contentDescription = null) },
                onClick = {
                  menuExpanded = false
                  onReset()
                },
              )
            }
            DropdownMenuItem(
              text = { Text("Delete flow", color = MaterialTheme.colorScheme.error) },
              leadingIcon = {
                Icon(
                  Icons.Rounded.Delete,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.error,
                )
              },
              onClick = {
                menuExpanded = false
                onDelete()
              },
            )
          }
        }
      }

      if (flow.notes.isNotBlank()) {
        Text(
          text = flow.notes,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 2,
          overflow = TextOverflow.Ellipsis,
        )
      }

      val nextStep = flow.nextActionableTask
      if (nextStep != null) {
        val stepTint = statusTintColor(nextStep.status, MaterialTheme.colorScheme.onSurfaceVariant)
        Surface(
          shape = RoundedCornerShape(12.dp),
          color = MaterialTheme.colorScheme.surfaceContainerLow,
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(start = 10.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Icon(
              imageVector = if (nextStep.status == TaskStatus.IN_PROGRESS) {
                Icons.Rounded.PlayCircleOutline
              } else {
                Icons.Rounded.RadioButtonUnchecked
              },
              contentDescription = null,
              tint = stepTint,
              modifier = Modifier.size(16.dp),
            )
            Text(
              text = "Next: ${nextStep.title}",
              style = MaterialTheme.typography.labelMedium,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
              modifier = Modifier.weight(1f),
            )
            Surface(
              onClick = { onQuickComplete(nextStep) },
              shape = CircleShape,
              color = accentColor.copy(alpha = 0.14f),
            ) {
              Box(
                modifier = Modifier.size(28.dp),
                contentAlignment = Alignment.Center,
              ) {
                Icon(
                  imageVector = Icons.Rounded.Check,
                  contentDescription = "Complete next step",
                  tint = accentColor,
                  modifier = Modifier.size(16.dp),
                )
              }
            }
          }
        }
      } else if (flow.totalTaskCount > 0) {
        Surface(
          shape = RoundedCornerShape(12.dp),
          color = Color(0xFF1E6B52).copy(alpha = 0.13f),
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Icon(
              imageVector = Icons.Rounded.CheckCircle,
              contentDescription = null,
              tint = Color(0xFF1E6B52),
              modifier = Modifier.size(16.dp),
            )
            Text(
              text = "All steps completed",
              style = MaterialTheme.typography.labelMedium,
              color = Color(0xFF1E6B52),
              fontWeight = FontWeight.SemiBold,
            )
          }
        }
      }

      Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        LinearProgressIndicator(
          progress = { animatedProgress },
          modifier = Modifier
            .fillMaxWidth()
            .height(6.dp)
            .clip(CircleShape),
          color = accentColor,
          trackColor = accentColor.copy(alpha = 0.15f),
          strokeCap = StrokeCap.Round,
        )
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Text(
            text = "${flow.completedTaskCount} of ${flow.totalTaskCount} done",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          if (flow.inProgressTaskCount > 0) {
            Text(
              text = "${flow.inProgressTaskCount} in progress",
              style = MaterialTheme.typography.labelSmall,
              color = Color(0xFFB56B15),
              fontWeight = FontWeight.SemiBold,
            )
          } else if (flow.totalTaskCount > 0) {
            Text(
              text = "${(animatedProgress * 100).roundToInt()}%",
              style = MaterialTheme.typography.labelSmall,
              color = accentColor,
              fontWeight = FontWeight.SemiBold,
            )
          }
        }
      }
    }
  }
}

@Composable
private fun EmptyDashboardState(
  hasAnyFlows: Boolean,
  onCreateFlow: () -> Unit,
  onResetFilters: () -> Unit,
) {
  Card(
    shape = RoundedCornerShape(20.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(28.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Text(
        text = if (hasAnyFlows) "No matching task flows" else "No task flows yet",
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.SemiBold,
      )
      Text(
        text = if (hasAnyFlows) {
          "Try clearing your search or switching filters."
        } else {
          "Create your first local task flow to organize steps on this device."
        },
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      if (hasAnyFlows) {
        OutlinedButton(onClick = onResetFilters) {
          Text("Reset Filters")
        }
      } else {
        Button(onClick = onCreateFlow) {
          Text("Create Task Flow")
        }
      }
    }
  }
}
