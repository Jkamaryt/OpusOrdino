package com.jackkamaryt.opusordino.ui.theme

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.Eco
import androidx.compose.material.icons.rounded.TrackChanges
import androidx.compose.material.icons.rounded.Work
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import com.jackkamaryt.opusordino.model.TaskPriority
import com.jackkamaryt.opusordino.model.TaskStatus
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

fun parseHexColor(hex: String, fallback: Color = Color(0xFF00506E)): Color {
  val cleaned = hex.trim().removePrefix("#")
  if (cleaned.length != 6) return fallback
  return try {
    Color(("FF$cleaned").toLong(16))
  } catch (_: NumberFormatException) {
    fallback
  }
}

fun flowIconVector(iconKey: String): ImageVector =
  when (iconKey) {
    "bolt" -> Icons.Rounded.Bolt
    "briefcase" -> Icons.Rounded.Work
    "book" -> Icons.AutoMirrored.Rounded.MenuBook
    "sparkles" -> Icons.Rounded.AutoAwesome
    "leaf" -> Icons.Rounded.Eco
    "hammer" -> Icons.Rounded.Build
    "target" -> Icons.Rounded.TrackChanges
    else -> Icons.Rounded.Checklist
  }

fun statusTintColor(status: TaskStatus, neutral: Color): Color =
  when (status) {
    TaskStatus.TODO -> neutral
    TaskStatus.IN_PROGRESS -> Color(0xFFB56B15)
    TaskStatus.DONE -> Color(0xFF1E6B52)
  }

fun priorityTintColor(priority: TaskPriority, neutral: Color): Color =
  when (priority) {
    TaskPriority.LOW -> neutral
    TaskPriority.MEDIUM -> Color(0xFF23759B)
    TaskPriority.HIGH -> Color(0xFFA84432)
  }

fun formatShortDate(millis: Long): String {
  val formatter = SimpleDateFormat("MMM d, yyyy", Locale.getDefault())
  return formatter.format(Date(millis))
}
