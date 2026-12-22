package io.kostack.skeleton.controller.task.response

import io.kostack.skeleton.db.r2dbc.enums.TaskStatus

data class TaskListResponse(
  val identifier: String,
  val title: String,
  val status: TaskStatus,
  val assigneeId: String?,
  val createdBy: String
)
