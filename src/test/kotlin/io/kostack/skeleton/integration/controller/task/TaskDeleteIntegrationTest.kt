package io.kostack.skeleton.integration.controller.task

import io.kostack.skeleton.db.r2dbc.model.Task
import io.kostack.skeleton.db.r2dbc.repository.TaskRepository
import io.kostack.skeleton.integration.BaseIntegrationTest
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * Fixtures:
 * - task_1..task_5 exist; task_2 is created by user_1 and assigned to user_2
 * - user_3 is neither creator nor assignee of task_2
 * - only the creator may delete a task
 */
class TaskDeleteIntegrationTest : BaseIntegrationTest() {
  @Autowired
  private lateinit var taskRepository: TaskRepository

  private fun task(reference: Int): Task = references.getReference<Task>("task_$reference")

  @Test
  fun `creator deletes the task and other tasks remain`() =
    runTest {
      clientFor(user("user-1"))
        .delete()
        .uri("/api/v1/tasks/{taskId}", task(2).identifier)
        .exchange()
        .expectStatus()
        .isNoContent
        .expectBody()
        .isEmpty

      assertNull(taskRepository.findByIdentifier(task(2).identifier))
      listOf(1, 3, 4, 5).forEach { assertNotNull(taskRepository.findByIdentifier(task(it).identifier), "task_$it") }
    }

  @Test
  fun `assignee who is not the creator gets 403 and the task remains`() =
    runTest {
      clientFor(user("user-2"))
        .delete()
        .uri("/api/v1/tasks/{taskId}", task(2).identifier)
        .exchange()
        .expectStatus()
        .isForbidden

      assertNotNull(taskRepository.findByIdentifier(task(2).identifier))
    }

  @Test
  fun `user who is neither creator nor assignee gets 403 and the task remains`() =
    runTest {
      clientFor(user("user-3"))
        .delete()
        .uri("/api/v1/tasks/{taskId}", task(2).identifier)
        .exchange()
        .expectStatus()
        .isForbidden

      assertNotNull(taskRepository.findByIdentifier(task(2).identifier))
    }

  @Test
  fun `delete unknown task returns 404 and removes nothing`() =
    runTest {
      val before = taskRepository.count()

      clientFor(user("user-1"))
        .delete()
        .uri("/api/v1/tasks/{taskId}", "does-not-exist")
        .exchange()
        .expectStatus()
        .isNotFound

      assertEquals(before, taskRepository.count())
    }

  @Test
  fun `delete without token returns 401 and the task remains`() =
    runTest {
      webTestClient
        .delete()
        .uri("/api/v1/tasks/{taskId}", task(2).identifier)
        .exchange()
        .expectStatus()
        .isUnauthorized

      assertNotNull(taskRepository.findByIdentifier(task(2).identifier))
    }

  @Test
  fun `concurrent deletes of the same task succeed at least once and never fail`() =
    runTest {
      val client = clientFor(user("user-1"))

      val statuses =
        concurrently {
          client
            .delete()
            .uri("/api/v1/tasks/{taskId}", task(2).identifier)
            .exchange()
            .returnResult(Void::class.java)
            .status
            .value()
        }

      assertTrue(statuses.all { it == 204 || it == 404 }, "statuses: $statuses")
      assertTrue(statuses.any { it == 204 }, "statuses: $statuses")
      assertNull(taskRepository.findByIdentifier(task(2).identifier))
    }
}
