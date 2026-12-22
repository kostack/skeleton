package io.kostack.skeleton.controller.task.request

import io.kostack.skeleton.db.r2dbc.enums.TaskStatus

data class TaskChangeStatusRequest(
  val status: TaskStatus
)
