package io.kostack.skeleton.controller.task.handler

import io.kostack.skeleton.controller.task.response.TaskResponse
import io.kostack.skeleton.controller.task.response.toResponse
import io.kostack.skeleton.db.mongodb.repository.UserRepository
import io.kostack.skeleton.db.r2dbc.model.Task
import org.springframework.stereotype.Service

@Service
class TaskGetHandler(
  private val userRepository: UserRepository
) {
  suspend operator fun invoke(task: Task): TaskResponse {
    val assignee = task.assigneeId?.let { userRepository.findByIdentity(it) }
    val creator = userRepository.findByIdentity(task.createdBy)
    return task.toResponse(assignee = assignee, creator = creator)
  }
}
