package com.jackkamaryt.opusordino.ui.dashboard

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import com.jackkamaryt.opusordino.model.TaskFlow
import com.jackkamaryt.opusordino.model.TaskItem
import com.jackkamaryt.opusordino.model.TaskStatus
import com.jackkamaryt.opusordino.ui.DashboardUiState
import org.junit.Rule
import org.junit.Test

class DashboardScreenTest {

  @get:Rule val composeTestRule = createAndroidComposeRule<ComponentActivity>()

  @Test
  fun dashboardDisplaysLocalFlows() {
    val sampleFlow = TaskFlow(
      id = "flow-1",
      title = "Solo Daily Flow",
      category = "Personal",
      tasks = listOf(
        TaskItem(id = "t-1", flowId = "flow-1", title = "First Step", status = TaskStatus.TODO),
      ),
    )
    val state = DashboardUiState(
      allFlows = listOf(sampleFlow),
      filteredFlows = listOf(sampleFlow),
      availableCategories = listOf("All", "Personal"),
    )

    composeTestRule.setContent {
      DashboardScreen(
        uiState = state,
        onSearchChange = {},
        onSelectCategory = {},
        onSelectStatusFilter = {},
        onResetFilters = {},
        onOpenFlow = {},
        onCreateFlow = { _, _, _, _, _, _ -> },
        onUpdateFlow = { _, _, _, _, _, _, _ -> },
        onTogglePin = {},
        onResetFlow = {},
        onDeleteFlow = {},
      )
    }

    composeTestRule.onNodeWithText("OpusOrdino").assertExists()
    composeTestRule.onNodeWithText("Local Only").assertExists()
    composeTestRule.onNodeWithText("Solo Daily Flow").assertExists()
  }
}
