package io.kostack.skeleton.controller.task.response

import io.kostack.skeleton.db.mongodb.model.User
import io.kostack.skeleton.db.r2dbc.model.Task

fun Task.toResponse(
  assignee: User?,
  creator: User?
): TaskResponse =
  TaskResponse(
    identifier = identifier,
    title = title,
    status = status,
    assignee = assignee?.toAssigneeResponse(),
    createdBy = creator?.toCreatorResponse(),
    createdAt = createdAt,
    lastModifiedAt = lastModifiedAt
  )

fun User.toAssigneeResponse(): TaskAssigneeResponse = TaskAssigneeResponse(id = identity, name = name)

fun User.toCreatorResponse(): TaskCreatorResponse = TaskCreatorResponse(id = identity, name = name)
