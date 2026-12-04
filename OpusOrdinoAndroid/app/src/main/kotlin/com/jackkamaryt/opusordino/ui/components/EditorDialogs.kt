package com.jackkamaryt.opusordino.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.jackkamaryt.opusordino.model.FlowOptions
import com.jackkamaryt.opusordino.model.TaskFlow
import com.jackkamaryt.opusordino.model.TaskItem
import com.jackkamaryt.opusordino.model.TaskPriority
import com.jackkamaryt.opusordino.model.TaskStatus
import com.jackkamaryt.opusordino.ui.theme.flowIconVector
import com.jackkamaryt.opusordino.ui.theme.formatShortDate
import com.jackkamaryt.opusordino.ui.theme.parseHexColor
import java.util.Calendar

private fun dayOffsetMillis(daysFromToday: Int): Long =
  Calendar.getInstance().apply {
    set(Calendar.HOUR_OF_DAY, 12)
    set(Calendar.MINUTE, 0)
    set(Calendar.SECOND, 0)
    set(Calendar.MILLISECOND, 0)
    add(Calendar.DAY_OF_YEAR, daysFromToday)
  }.timeInMillis

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FlowEditorDialog(
  editingFlow: TaskFlow? = null,
  onDismiss: () -> Unit,
  onSave: (
    title: String,
    category: String,
    colorHex: String,
    iconKey: String,
    notes: String,
    isPinned: Boolean,
  ) -> Unit,
) {
  var title by remember(editingFlow) { mutableStateOf(editingFlow?.title ?: "") }
  var category by remember(editingFlow) { mutableStateOf(editingFlow?.category ?: "Personal") }
  var colorHex by remember(editingFlow) { mutableStateOf(editingFlow?.colorHex ?: FlowOptions.colors.first().hex) }
  var iconKey by remember(editingFlow) { mutableStateOf(editingFlow?.iconKey ?: FlowOptions.icons.first().key) }
  var notes by remember(editingFlow) { mutableStateOf(editingFlow?.notes ?: "") }
  var isPinned by remember(editingFlow) { mutableStateOf(editingFlow?.isPinned ?: false) }

  val accentColor = parseHexColor(colorHex)
  val canSave = title.trim().isNotEmpty()

  AlertDialog(
    onDismissRequest = onDismiss,
    title = {
      Text(if (editingFlow == null) "New Task Flow" else "Edit Task Flow")
    },
    text = {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        OutlinedTextField(
          value = title,
          onValueChange = { title = it },
          label = { Text("Flow title") },
          placeholder = { Text("e.g., Morning Routine") },
          singleLine = true,
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier.fillMaxWidth(),
        )

        OutlinedTextField(
          value = category,
          onValueChange = { category = it },
          label = { Text("Category") },
          singleLine = true,
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier.fillMaxWidth(),
        )

        Row(
          modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          FlowOptions.categories.forEach { preset ->
            FilterChip(
              selected = category == preset,
              onClick = { category = preset },
              label = { Text(preset) },
            )
          }
        }

        OutlinedTextField(
          value = notes,
          onValueChange = { notes = it },
          label = { Text("Notes (optional)") },
          minLines = 2,
          maxLines = 4,
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier.fillMaxWidth(),
        )

        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Text("Pin to top of dashboard", style = MaterialTheme.typography.bodyMedium)
          Switch(checked = isPinned, onCheckedChange = { isPinned = it })
        }

        Text("Accent color", style = MaterialTheme.typography.labelLarge)
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(10.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          FlowOptions.colors.forEach { option ->
            val selected = colorHex == option.hex
            Box(
              modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .background(parseHexColor(option.hex))
                .border(
                  width = if (selected) 2.5.dp else 0.dp,
                  color = if (selected) MaterialTheme.colorScheme.onSurface else Color.Transparent,
                  shape = CircleShape,
                )
                .clickable { colorHex = option.hex },
              contentAlignment = Alignment.Center,
            ) {
              if (selected) {
                Icon(
                  imageVector = Icons.Rounded.Check,
                  contentDescription = option.name,
                  tint = Color.White,
                  modifier = Modifier.size(18.dp),
                )
              }
            }
          }
        }

        Text("Icon", style = MaterialTheme.typography.labelLarge)
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          FlowOptions.icons.forEach { option ->
            val selected = iconKey == option.key
            Surface(
              onClick = { iconKey = option.key },
              shape = RoundedCornerShape(10.dp),
              color = if (selected) accentColor.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surfaceContainerHigh,
              border = if (selected) BorderStroke(1.5.dp, accentColor) else null,
            ) {
              Box(
                modifier = Modifier.size(42.dp),
                contentAlignment = Alignment.Center,
              ) {
                Icon(
                  imageVector = flowIconVector(option.key),
                  contentDescription = option.label,
                  tint = if (selected) accentColor else MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
          }
        }
      }
    },
    confirmButton = {
      Button(
        onClick = { onSave(title, category, colorHex, iconKey, notes, isPinned) },
        enabled = canSave,
      ) {
        Text(if (editingFlow == null) "Create" else "Save")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) {
        Text("Cancel")
      }
    },
  )
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun TaskEditorDialog(
  editingTask: TaskItem? = null,
  onDismiss: () -> Unit,
  onSave: (
    title: String,
    details: String,
    status: TaskStatus,
    priority: TaskPriority,
    dueDateMillis: Long?,
  ) -> Unit,
) {
  var title by remember(editingTask) { mutableStateOf(editingTask?.title ?: "") }
  var details by remember(editingTask) { mutableStateOf(editingTask?.details ?: "") }
  var status by remember(editingTask) { mutableStateOf(editingTask?.status ?: TaskStatus.TODO) }
  var priority by remember(editingTask) { mutableStateOf(editingTask?.priority ?: TaskPriority.MEDIUM) }
  var dueDateMillis by remember(editingTask) { mutableStateOf(editingTask?.dueDateMillis) }
  var showDatePicker by remember { mutableStateOf(false) }

  val canSave = title.trim().isNotEmpty()

  AlertDialog(
    onDismissRequest = onDismiss,
    title = {
      Text(if (editingTask == null) "New Step" else "Edit Step")
    },
    text = {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        OutlinedTextField(
          value = title,
          onValueChange = { title = it },
          label = { Text("Step title") },
          singleLine = true,
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier.fillMaxWidth(),
        )

        OutlinedTextField(
          value = details,
          onValueChange = { details = it },
          label = { Text("Notes (optional)") },
          minLines = 2,
          maxLines = 4,
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier.fillMaxWidth(),
        )

        Text("Status", style = MaterialTheme.typography.labelLarge)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          TaskStatus.entries.forEach { item ->
            FilterChip(
              selected = status == item,
              onClick = { status = item },
              label = { Text(item.label) },
            )
          }
        }

        Text("Priority", style = MaterialTheme.typography.labelLarge)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          TaskPriority.entries.forEach { item ->
            FilterChip(
              selected = priority == item,
              onClick = { priority = item },
              label = { Text(item.label) },
            )
          }
        }

        Text("Due date", style = MaterialTheme.typography.labelLarge)
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          AssistChip(
            onClick = { dueDateMillis = dayOffsetMillis(0) },
            label = { Text("Today") },
          )
          AssistChip(
            onClick = { dueDateMillis = dayOffsetMillis(1) },
            label = { Text("Tomorrow") },
          )
          AssistChip(
            onClick = { dueDateMillis = dayOffsetMillis(7) },
            label = { Text("Next week") },
          )
        }

        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          OutlinedButton(onClick = { showDatePicker = true }) {
            Icon(
              imageVector = Icons.Rounded.CalendarMonth,
              contentDescription = null,
              modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.size(6.dp))
            Text(dueDateMillis?.let { formatShortDate(it) } ?: "Pick date")
          }
          if (dueDateMillis != null) {
            IconButton(onClick = { dueDateMillis = null }) {
              Icon(imageVector = Icons.Rounded.Close, contentDescription = "Clear due date")
            }
          }
        }
        Spacer(modifier = Modifier.height(2.dp))
      }
    },
    confirmButton = {
      Button(
        onClick = { onSave(title, details, status, priority, dueDateMillis) },
        enabled = canSave,
      ) {
        Text(if (editingTask == null) "Add" else "Save")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) {
        Text("Cancel")
      }
    },
  )

  if (showDatePicker) {
    val pickerState = rememberDatePickerState(initialSelectedDateMillis = dueDateMillis ?: System.currentTimeMillis())
    DatePickerDialog(
      onDismissRequest = { showDatePicker = false },
      confirmButton = {
        TextButton(
          onClick = {
            dueDateMillis = pickerState.selectedDateMillis
            showDatePicker = false
          }
        ) {
          Text("OK")
        }
      },
      dismissButton = {
        TextButton(onClick = { showDatePicker = false }) {
          Text("Cancel")
        }
      },
    ) {
      DatePicker(state = pickerState)
    }
  }
}
