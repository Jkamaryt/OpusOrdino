package com.jackkamaryt.opusordino

import androidx.compose.runtime.Composable
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.ui.NavDisplay
import com.jackkamaryt.opusordino.data.TaskFlowRepository
import com.jackkamaryt.opusordino.ui.OpusOrdinoViewModel
import com.jackkamaryt.opusordino.ui.dashboard.DashboardRoute
import com.jackkamaryt.opusordino.ui.detail.FlowDetailRoute

@Composable
fun MainNavigation(repository: TaskFlowRepository) {
  val backStack = rememberNavBackStack(DashboardKey)
  val sharedViewModel: OpusOrdinoViewModel = viewModel(
    factory = OpusOrdinoViewModel.factory(repository),
  )

  NavDisplay(
    backStack = backStack,
    onBack = { backStack.removeLastOrNull() },
    entryProvider =
      entryProvider {
        entry<DashboardKey> {
          DashboardRoute(
            viewModel = sharedViewModel,
            onOpenFlow = { flowId -> backStack.add(FlowDetailKey(flowId)) },
          )
        }
        entry<FlowDetailKey> { key ->
          FlowDetailRoute(
            flowId = key.flowId,
            viewModel = sharedViewModel,
            onNavigateBack = { backStack.removeLastOrNull() },
          )
        }
      },
  )
}
