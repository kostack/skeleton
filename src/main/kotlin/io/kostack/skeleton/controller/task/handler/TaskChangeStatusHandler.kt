package io.kostack.skeleton.controller.task.handler

import io.kostack.skeleton.controller.task.request.TaskChangeStatusRequest
import io.kostack.skeleton.db.r2dbc.model.Task
import io.kostack.skeleton.db.r2dbc.repository.TaskRepository
import org.springframework.dao.OptimisticLockingFailureException
import org.springframework.http.HttpStatus
import org.springframework.stereotype.Service
import org.springframework.web.server.ResponseStatusException

@Service
class TaskChangeStatusHandler(
  private val taskRepository: TaskRepository
) {
  suspend operator fun invoke(
    task: Task,
    request: TaskChangeStatusRequest
  ) {
    if (request.status == task.status) {
      return
    }
    try {
      taskRepository.save(task.copy(status = request.status))
    } catch (_: OptimisticLockingFailureException) {
      throw ResponseStatusException(HttpStatus.CONFLICT, "The task was modified concurrently")
    }
  }
}
