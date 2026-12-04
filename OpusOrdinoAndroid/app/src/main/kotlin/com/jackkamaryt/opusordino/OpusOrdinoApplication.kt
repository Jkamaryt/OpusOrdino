package com.jackkamaryt.opusordino

import android.app.Application
import com.jackkamaryt.opusordino.data.SqliteTaskFlowRepository
import com.jackkamaryt.opusordino.data.TaskFlowRepository

class OpusOrdinoApplication : Application() {
  val repository: TaskFlowRepository by lazy {
    SqliteTaskFlowRepository(this)
  }
}
