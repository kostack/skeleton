package io.kostack.skeleton.controller.task.request

import io.swagger.v3.oas.annotations.media.Schema

data class TaskAssignRequest(
  @field:Schema(
    type = "string",
    nullable = true,
    description = "Identity of an existing user; null or omitted unassigns the task"
  )
  val assigneeId: String? = null
)
