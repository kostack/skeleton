package io.kostack.skeleton.controller.task.handler

import io.kostack.skeleton.db.r2dbc.model.Task
import io.kostack.skeleton.db.r2dbc.repository.TaskRepository
import org.springframework.stereotype.Service

@Service
class TaskDeleteHandler(
  private val taskRepository: TaskRepository
) {
  suspend operator fun invoke(task: Task) = taskRepository.deleteById(requireNotNull(task.id))
}
