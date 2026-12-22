package io.kostack.skeleton.integration.controller.task

import io.kostack.skeleton.controller.task.response.TaskAssigneeResponse
import io.kostack.skeleton.controller.task.response.TaskCreatorResponse
import io.kostack.skeleton.controller.task.response.TaskResponse
import io.kostack.skeleton.db.r2dbc.enums.TaskStatus
import io.kostack.skeleton.db.r2dbc.model.Task
import io.kostack.skeleton.integration.BaseIntegrationTest
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Test
import org.springframework.http.MediaType
import org.springframework.test.web.reactive.server.expectBody
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull

/**
 * Fixtures:
 * - user_1 is user-1 "Alice Example", user_2 is user-2 "Bob Example", user_3 has no tasks
 * - task_2 (IN_PROGRESS) is created by user_1 and assigned to user_2
 * - task_3 (TODO) is created by user_1 and unassigned
 */
class TaskGetIntegrationTest : BaseIntegrationTest() {
  private fun task(reference: Int): Task = references.getReference<Task>("task_$reference")

  @Test
  fun `creator gets the task with its assignee and creator summaries`() =
    runTest {
      val task = task(2)

      clientFor(user("user-1"))
        .get()
        .uri("/api/v1/tasks/{taskId}", task.identifier)
        .accept(MediaType.APPLICATION_JSON)
        .exchange()
        .expectStatus()
        .isOk
        .expectBody<TaskResponse>()
        .value { response ->
          assertEquals(task.identifier, response?.identifier)
          assertEquals(task.title, response?.title)
          assertEquals(TaskStatus.IN_PROGRESS, response?.status)
          assertEquals(TaskAssigneeResponse(id = "user-2", name = "Bob Example"), response?.assignee)
          assertEquals(TaskCreatorResponse(id = "user-1", name = "Alice Example"), response?.createdBy)
        }
    }

  @Test
  fun `assignee gets the task`() =
    runTest {
      clientFor(user("user-2"))
        .get()
        .uri("/api/v1/tasks/{taskId}", task(2).identifier)
        .accept(MediaType.APPLICATION_JSON)
        .exchange()
        .expectStatus()
        .isOk
        .expectBody<TaskResponse>()
        .value { response -> assertEquals(task(2).identifier, response?.identifier) }
    }

  @Test
  fun `get unassigned task returns no assignee`() =
    runTest {
      clientFor(user("user-1"))
        .get()
        .uri("/api/v1/tasks/{taskId}", task(3).identifier)
        .accept(MediaType.APPLICATION_JSON)
        .exchange()
        .expectStatus()
        .isOk
        .expectBody<TaskResponse>()
        .value { response -> assertNull(response?.assignee) }
    }

  @Test
  fun `get does not expose users' emails`() =
    runTest {
      clientFor(user("user-1"))
        .get()
        .uri("/api/v1/tasks/{taskId}", task(2).identifier)
        .accept(MediaType.APPLICATION_JSON)
        .exchange()
        .expectStatus()
        .isOk
        .expectBody(String::class.java)
        .value { body -> assertFalse(body!!.contains("@example.com"), body) }
    }

  @Test
  fun `get by a user who is neither creator nor assignee returns 403`() =
    runTest {
      clientFor(user("user-3"))
        .get()
        .uri("/api/v1/tasks/{taskId}", task(2).identifier)
        .accept(MediaType.APPLICATION_JSON)
        .exchange()
        .expectStatus()
        .isForbidden
    }

  @Test
  fun `get unknown task returns 404`() =
    runTest {
      clientFor(user("user-1"))
        .get()
        .uri("/api/v1/tasks/{taskId}", "does-not-exist")
        .accept(MediaType.APPLICATION_JSON)
        .exchange()
        .expectStatus()
        .isNotFound
    }

  @Test
  fun `get without token returns 401`() {
    webTestClient
      .get()
      .uri("/api/v1/tasks/{taskId}", task(2).identifier)
      .exchange()
      .expectStatus()
      .isUnauthorized
  }
}
