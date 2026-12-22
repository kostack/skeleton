package io.kostack.skeleton.controller.task.response

import io.kostack.skeleton.db.r2dbc.enums.TaskStatus
import java.time.Instant

data class TaskResponse(
  val identifier: String,
  val title: String,
  val status: TaskStatus,
  val assignee: TaskAssigneeResponse?,
  val createdBy: TaskCreatorResponse?,
  val createdAt: Instant,
  val lastModifiedAt: Instant
)
