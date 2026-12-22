package io.kostack.skeleton.integration.controller.task

import io.kostack.skeleton.db.r2dbc.enums.TaskStatus
import io.kostack.skeleton.db.r2dbc.model.Task
import io.kostack.skeleton.db.r2dbc.repository.TaskRepository
import io.kostack.skeleton.integration.BaseIntegrationTest
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.http.MediaType
import kotlin.test.assertEquals

/**
 * Fixtures:
 * - task_2 (IN_PROGRESS) is created by user_1 and assigned to user_2
 * - user_3 is neither creator nor assignee of task_2
 * - the creator and the assignee may change the status; status is required
 */
class TaskChangeStatusIntegrationTest : BaseIntegrationTest() {
  @Autowired
  private lateinit var taskRepository: TaskRepository

  private fun task(reference: Int): Task = references.getReference<Task>("task_$reference")

  @Test
  fun `creator changes the status`() =
    runTest {
      val task = task(2)

      clientFor(user("user-1"))
        .put()
        .uri("/api/v1/tasks/{taskId}/status", task.identifier)
        .contentType(MediaType.APPLICATION_JSON)
        .bodyValue(mapOf("status" to "DONE"))
        .exchange()
        .expectStatus()
        .isNoContent
        .expectBody()
        .isEmpty

      val stored = taskRepository.findByIdentifier(task.identifier)
      assertEquals(TaskStatus.DONE, stored?.status)
      assertEquals(task.title, stored?.title)
      assertEquals("user-2", stored?.assigneeId)
    }

  @Test
  fun `assignee changes the status`() =
    runTest {
      val task = task(2)

      clientFor(user("user-2"))
        .put()
        .uri("/api/v1/tasks/{taskId}/status", task.identifier)
        .contentType(MediaType.APPLICATION_JSON)
        .bodyValue(mapOf("status" to "DONE"))
        .exchange()
        .expectStatus()
        .isNoContent

      assertEquals(TaskStatus.DONE, taskRepository.findByIdentifier(task.identifier)?.status)
    }

  @Test
  fun `user who is neither creator nor assignee gets 403 and the status is unchanged`() =
    runTest {
      val task = task(2)

      clientFor(user("user-3"))
        .put()
        .uri("/api/v1/tasks/{taskId}/status", task.identifier)
        .contentType(MediaType.APPLICATION_JSON)
        .bodyValue(mapOf("status" to "DONE"))
        .exchange()
        .expectStatus()
        .isForbidden

      assertEquals(TaskStatus.IN_PROGRESS, taskRepository.findByIdentifier(task.identifier)?.status)
    }

  @Test
  fun `missing status returns 400`() =
    runTest {
      val task = task(2)

      clientFor(user("user-1"))
        .put()
        .uri("/api/v1/tasks/{taskId}/status", task.identifier)
        .contentType(MediaType.APPLICATION_JSON)
        .bodyValue("{}")
        .exchange()
        .expectStatus()
        .isBadRequest

      assertEquals(TaskStatus.IN_PROGRESS, taskRepository.findByIdentifier(task.identifier)?.status)
    }

  @Test
  fun `unknown status returns 400`() =
    runTest {
      clientFor(user("user-1"))
        .put()
        .uri("/api/v1/tasks/{taskId}/status", task(2).identifier)
        .contentType(MediaType.APPLICATION_JSON)
        .bodyValue(mapOf("status" to "LATER"))
        .exchange()
        .expectStatus()
        .isBadRequest
    }

  @Test
  fun `change status of unknown task returns 404`() =
    runTest {
      clientFor(user("user-1"))
        .put()
        .uri("/api/v1/tasks/{taskId}/status", "does-not-exist")
        .contentType(MediaType.APPLICATION_JSON)
        .bodyValue(mapOf("status" to "DONE"))
        .exchange()
        .expectStatus()
        .isNotFound
    }

  @Test
  fun `change status without token returns 401`() {
    webTestClient
      .put()
      .uri("/api/v1/tasks/{taskId}/status", task(2).identifier)
      .contentType(MediaType.APPLICATION_JSON)
      .bodyValue(mapOf("status" to "DONE"))
      .exchange()
      .expectStatus()
      .isUnauthorized
  }
}
