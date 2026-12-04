package com.jackkamaryt.opusordino

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

@Serializable data object DashboardKey : NavKey

@Serializable data class FlowDetailKey(val flowId: String) : NavKey
