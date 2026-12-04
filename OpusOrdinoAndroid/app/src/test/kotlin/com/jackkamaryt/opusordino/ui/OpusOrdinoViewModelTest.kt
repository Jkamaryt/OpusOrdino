package com.jackkamaryt.opusordino.ui

import com.jackkamaryt.opusordino.data.InMemoryTaskFlowRepository
import com.jackkamaryt.opusordino.model.TaskPriority
import com.jackkamaryt.opusordino.model.TaskStatus
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class OpusOrdinoViewModelTest {

  private val testDispatcher = StandardTestDispatcher()

  @Before
  fun setUp() {
    Dispatchers.setMain(testDispatcher)
  }

  @After
  fun tearDown() {
    Dispatchers.resetMain()
  }

  @Test
  fun createFlowAddStepsAndTrackProgress() = runTest(testDispatcher) {
    val repo = InMemoryTaskFlowRepository()
    val viewModel = OpusOrdinoViewModel(repo)

    var createdId = ""
    viewModel.createFlow(
      title = "Morning Focus",
      category = "Personal",
      colorHex = "#00506E",
      iconKey = "bolt",
      notes = "Local solo routine",
      isPinned = true,
    ) { createdId = it }
    advanceUntilIdle()

    viewModel.addTask(createdId, "Plan top 3", priority = TaskPriority.HIGH)
    viewModel.addTask(createdId, "Deep work session", priority = TaskPriority.HIGH)
    advanceUntilIdle()

    val flow = viewModel.flows.value.single()
    assertEquals("Morning Focus", flow.title)
    assertEquals(2, flow.totalTaskCount)
    assertEquals(0, flow.completedTaskCount)
    assertEquals(0f, flow.completionProgress, 0.001f)

    viewModel.toggleTaskCompletion(flow.orderedTasks.first())
    advanceUntilIdle()

    val updated = viewModel.flows.value.single()
    assertEquals(1, updated.completedTaskCount)
    assertEquals(0.5f, updated.completionProgress, 0.001f)
    assertFalse(updated.isCompleted)

    viewModel.cycleTaskStatus(updated.orderedTasks[1])
    advanceUntilIdle()
    assertEquals(TaskStatus.IN_PROGRESS, viewModel.flows.value.single().orderedTasks[1].status)

    viewModel.cycleTaskStatus(viewModel.flows.value.single().orderedTasks[1])
    advanceUntilIdle()
    assertTrue(viewModel.flows.value.single().isCompleted)
  }

  @Test
  fun reorderAndResetFlowSteps() = runTest(testDispatcher) {
    val repo = InMemoryTaskFlowRepository()
    val viewModel = OpusOrdinoViewModel(repo)

    val flowId = repo.createFlow("Release", "Work", "#1E6B52", "hammer", "", false)
    val stepA = repo.addTask(flowId, "Step A", status = TaskStatus.DONE)
    val stepB = repo.addTask(flowId, "Step B", status = TaskStatus.IN_PROGRESS)
    val stepC = repo.addTask(flowId, "Step C", status = TaskStatus.TODO)

    viewModel.moveTask(stepC, flowId, -1)
    advanceUntilIdle()

    val reorderedIds = viewModel.flows.value.single().orderedTasks.map { it.id }
    assertEquals(listOf(stepA, stepC, stepB), reorderedIds)

    viewModel.resetFlowProgress(flowId)
    advanceUntilIdle()

    val resetFlow = viewModel.flows.value.single()
    assertEquals(0, resetFlow.completedTaskCount)
    assertEquals(0, resetFlow.inProgressTaskCount)
    assertTrue(resetFlow.orderedTasks.all { it.status == TaskStatus.TODO })
  }

  @Test
  fun dashboardFiltersBySearchCategoryAndCompletion() = runTest(testDispatcher) {
    val repo = InMemoryTaskFlowRepository()
    val f1 = repo.createFlow("Workout", "Health", "#1E6B52", "leaf", "", false)
    repo.addTask(f1, "Warmup", status = TaskStatus.DONE)
    val f2 = repo.createFlow("Sprint Prep", "Work", "#00506E", "briefcase", "", true)
    repo.addTask(f2, "Review tickets", status = TaskStatus.TODO)

    val viewModel = OpusOrdinoViewModel(repo)
    val collectorJob = launch { viewModel.dashboardState.collect {} }
    advanceUntilIdle()

    assertEquals(2, viewModel.dashboardState.first().filteredFlows.size)

    viewModel.setSelectedCategory("Work")
    advanceUntilIdle()
    assertEquals(listOf("Sprint Prep"), viewModel.dashboardState.value.filteredFlows.map { it.title })

    viewModel.resetDashboardFilters()
    viewModel.setStatusFilter(DashboardFlowFilter.COMPLETED)
    advanceUntilIdle()
    assertEquals(listOf("Workout"), viewModel.dashboardState.value.filteredFlows.map { it.title })

    viewModel.resetDashboardFilters()
    viewModel.setSearchQuery("tickets")
    advanceUntilIdle()
    assertEquals(listOf("Sprint Prep"), viewModel.dashboardState.value.filteredFlows.map { it.title })

    collectorJob.cancel()
  }

  @Test
  fun duplicateClearCompletedAndRestoreStepWorks() = runTest(testDispatcher) {
    val repo = InMemoryTaskFlowRepository()
    val viewModel = OpusOrdinoViewModel(repo)

    val flowId = repo.createFlow("Weekly Review", "Work", "#00506E", "checklist", "Friday", true)
    repo.addTask(flowId, "Archive inbox", status = TaskStatus.DONE)
    repo.addTask(flowId, "Plan next week", status = TaskStatus.TODO)

    var copyId = ""
    viewModel.duplicateFlow(flowId) { copyId = it }
    advanceUntilIdle()

    val copy = viewModel.flows.value.first { it.id == copyId }
    assertEquals("Weekly Review (Copy)", copy.title)
    assertFalse(copy.isPinned)
    assertEquals(2, copy.totalTaskCount)
    assertEquals(0, copy.completedTaskCount)

    viewModel.clearCompletedTasks(flowId)
    advanceUntilIdle()
    val cleaned = viewModel.flows.value.first { it.id == flowId }
    assertEquals(1, cleaned.totalTaskCount)

    val remainingStep = cleaned.orderedTasks.single()
    viewModel.deleteTask(remainingStep.id, flowId)
    advanceUntilIdle()
    assertEquals(0, viewModel.flows.value.first { it.id == flowId }.totalTaskCount)

    viewModel.restoreTask(remainingStep)
    advanceUntilIdle()
    assertEquals(1, viewModel.flows.value.first { it.id == flowId }.totalTaskCount)
  }
}
