package io.kostack.skeleton.controller.task.handler

import io.github.kostack.spring_tools.dto.ApiValidation
import io.github.kostack.spring_tools.exception.ValidationException
import io.kostack.skeleton.controller.task.request.TaskAssignRequest
import io.kostack.skeleton.db.mongodb.repository.UserRepository
import io.kostack.skeleton.db.r2dbc.model.Task
import io.kostack.skeleton.db.r2dbc.repository.TaskRepository
import org.springframework.dao.OptimisticLockingFailureException
import org.springframework.http.HttpStatus
import org.springframework.stereotype.Service
import org.springframework.web.server.ResponseStatusException

@Service
class TaskAssignHandler(
  private val taskRepository: TaskRepository,
  private val userRepository: UserRepository
) {
  suspend operator fun invoke(
    task: Task,
    request: TaskAssignRequest
  ) {
    val assigneeId = request.assigneeId?.let { existingUser(it) }
    if (assigneeId == task.assigneeId) {
      return
    }
    try {
      taskRepository.save(task.copy(assigneeId = assigneeId))
    } catch (_: OptimisticLockingFailureException) {
      throw ResponseStatusException(HttpStatus.CONFLICT, "The task was modified concurrently")
    }
  }

  private suspend fun existingUser(identity: String): String =
    userRepository.findByIdentity(identity)?.identity
      ?: throw ValidationException(
        listOf(ApiValidation.Violation(fieldId = "assigneeId", message = "User does not exist"))
      )
}
