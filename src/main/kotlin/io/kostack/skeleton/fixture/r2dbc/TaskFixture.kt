package io.kostack.skeleton.fixture.r2dbc

import io.github.kostack.fixtures.AbstractFixture
import io.kostack.skeleton.db.mongodb.model.User
import io.kostack.skeleton.db.r2dbc.enums.TaskStatus
import io.kostack.skeleton.db.r2dbc.model.Task
import io.kostack.skeleton.db.r2dbc.repository.TaskRepository
import org.springframework.core.annotation.Order
import org.springframework.stereotype.Component
import java.util.UUID

@Component
@Order(2)
class TaskFixture(
  private val taskRepository: TaskRepository
) : AbstractFixture() {
  override suspend fun load() {
    val user1 = referenceRepository.getReference<User>("user_1")
    val user2 = referenceRepository.getReference<User>("user_2")

    createTask(1, user1, TaskStatus.TODO, user1)
    createTask(2, user1, TaskStatus.IN_PROGRESS, user2)
    createTask(3, user1, TaskStatus.TODO, null)
    createTask(4, user2, TaskStatus.DONE, user1)
    createTask(5, user2, TaskStatus.TODO, null)
  }

  suspend fun createTask(
    idx: Int,
    creator: User,
    status: TaskStatus,
    assignee: User?
  ): Task {
    val task =
      taskRepository.save(
        Task(
          identifier = UUID.randomUUID().toString(),
          title = "${faker.word().noun()} $idx",
          status = status,
          assigneeId = assignee?.identity,
          createdBy = creator.identity
        )
      )
    this.referenceRepository.setReference("task_$idx", task)
    return task
  }
}
