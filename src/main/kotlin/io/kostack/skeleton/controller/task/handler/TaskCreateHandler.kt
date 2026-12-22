package io.kostack.skeleton.controller.task.handler

import io.github.kostack.spring_tools.dto.ApiValidation
import io.github.kostack.spring_tools.exception.ValidationException
import io.kostack.skeleton.controller.task.request.TaskCreateRequest
import io.kostack.skeleton.controller.task.response.TaskResponse
import io.kostack.skeleton.controller.task.response.toResponse
import io.kostack.skeleton.db.mongodb.model.User
import io.kostack.skeleton.db.mongodb.repository.UserRepository
import io.kostack.skeleton.db.r2dbc.model.Task
import io.kostack.skeleton.db.r2dbc.repository.TaskRepository
import org.springframework.stereotype.Service

@Service
class TaskCreateHandler(
  private val taskRepository: TaskRepository,
  private val userRepository: UserRepository
) {
  suspend operator fun invoke(
    request: TaskCreateRequest,
    creator: User
  ): TaskResponse {
    val assignee =
      request.assigneeId?.let { assigneeId ->
        userRepository.findByIdentity(assigneeId)
          ?: throw ValidationException(
            listOf(ApiValidation.Violation(fieldId = "assigneeId", message = "User does not exist"))
          )
      }
    val task =
      taskRepository.save(
        Task(
          title = request.title,
          assigneeId = assignee?.identity,
          createdBy = creator.identity
        )
      )
    return task.toResponse(assignee = assignee, creator = creator)
  }
}
