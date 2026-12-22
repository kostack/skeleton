package io.kostack.skeleton.controller.task.handler

import io.kostack.skeleton.controller.task.request.TaskUpdateRequest
import io.kostack.skeleton.db.r2dbc.model.Task
import io.kostack.skeleton.db.r2dbc.repository.TaskRepository
import org.springframework.dao.OptimisticLockingFailureException
import org.springframework.http.HttpStatus
import org.springframework.stereotype.Service
import org.springframework.web.server.ResponseStatusException

@Service
class TaskUpdateHandler(
  private val taskRepository: TaskRepository
) {
  suspend operator fun invoke(
    task: Task,
    request: TaskUpdateRequest
  ) {
    val updated = task.copy(title = request.title)
    if (updated == task) {
      return
    }
    try {
      taskRepository.save(updated)
    } catch (_: OptimisticLockingFailureException) {
      throw ResponseStatusException(HttpStatus.CONFLICT, "The task was modified concurrently")
    }
  }
}
