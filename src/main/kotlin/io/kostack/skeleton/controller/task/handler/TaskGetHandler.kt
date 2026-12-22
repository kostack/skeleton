package io.kostack.skeleton.controller.task.handler

import io.kostack.skeleton.controller.task.response.TaskResponse
import io.kostack.skeleton.db.mongodb.repository.UserRepository
import io.kostack.skeleton.db.r2dbc.model.Task
import org.springframework.stereotype.Service

@Service
class TaskGetHandler(
  private val userRepository: UserRepository
) {
  suspend operator fun invoke(task: Task): TaskResponse {
    val assignee = task.assigneeId?.let { userRepository.findByIdentity(it) }
    val creator =
      checkNotNull(userRepository.findByIdentity(task.createdBy)) {
        "Creator ${task.createdBy} of task ${task.identifier} is missing"
      }
    return TaskResponse.from(task, assignee = assignee, creator = creator)
  }
}
