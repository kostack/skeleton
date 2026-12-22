package io.kostack.skeleton.controller.task.response

import io.kostack.skeleton.db.mongodb.model.User
import io.kostack.skeleton.db.r2dbc.enums.TaskStatus
import io.kostack.skeleton.db.r2dbc.model.Task
import java.time.Instant

data class TaskResponse(
  val identifier: String,
  val title: String,
  val status: TaskStatus,
  val assignee: TaskUserResponse?,
  val createdBy: TaskUserResponse,
  val createdAt: Instant,
  val lastModifiedAt: Instant
) {
  companion object {
    fun from(
      task: Task,
      assignee: User?,
      creator: User
    ): TaskResponse =
      TaskResponse(
        identifier = task.identifier,
        title = task.title,
        status = task.status,
        assignee = assignee?.let { TaskUserResponse.from(it) },
        createdBy = TaskUserResponse.from(creator),
        createdAt = task.createdAt,
        lastModifiedAt = task.lastModifiedAt
      )
  }
}
