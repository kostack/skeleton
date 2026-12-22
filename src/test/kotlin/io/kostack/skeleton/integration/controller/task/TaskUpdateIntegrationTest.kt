package io.kostack.skeleton.integration.controller.task

import io.github.kostack.spring_tools.dto.ApiValidation
import io.kostack.skeleton.db.r2dbc.model.Task
import io.kostack.skeleton.db.r2dbc.repository.TaskRepository
import io.kostack.skeleton.integration.BaseIntegrationTest
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.http.MediaType
import org.springframework.test.web.reactive.server.expectBody
import kotlin.test.assertEquals

/**
 * Fixtures:
 * - task_2 (IN_PROGRESS) is created by user_1 and assigned to user_2
 * - user_3 is neither creator nor assignee of task_2
 * - PUT replaces the title only; status and assignee have their own actions
 */
class TaskUpdateIntegrationTest : BaseIntegrationTest() {
  @Autowired
  private lateinit var taskRepository: TaskRepository

  private fun task(reference: Int): Task = references.getReference<Task>("task_$reference")

  @Test
  fun `creator replaces the title`() =
    runTest {
      val task = task(2)

      clientFor(user("user-1"))
        .put()
        .uri("/api/v1/tasks/{taskId}", task.identifier)
        .contentType(MediaType.APPLICATION_JSON)
        .bodyValue(mapOf("title" to "Renamed task"))
        .exchange()
        .expectStatus()
        .isNoContent
        .expectBody()
        .isEmpty

      val stored = taskRepository.findByIdentifier(task.identifier)
      assertEquals("Renamed task", stored?.title)
      assertEquals(task.status, stored?.status)
      assertEquals("user-2", stored?.assigneeId)
      assertEquals("user-1", stored?.createdBy)
    }

  @Test
  fun `assignee replaces the title`() =
    runTest {
      val task = task(2)

      clientFor(user("user-2"))
        .put()
        .uri("/api/v1/tasks/{taskId}", task.identifier)
        .contentType(MediaType.APPLICATION_JSON)
        .bodyValue(mapOf("title" to "Renamed by assignee"))
        .exchange()
        .expectStatus()
        .isNoContent

      assertEquals("Renamed by assignee", taskRepository.findByIdentifier(task.identifier)?.title)
    }

  @Test
  fun `update ignores status and assigneeId in the body`() =
    runTest {
      val task = task(2)

      clientFor(user("user-2"))
        .put()
        .uri("/api/v1/tasks/{taskId}", task.identifier)
        .contentType(MediaType.APPLICATION_JSON)
        .bodyValue(mapOf("title" to "Renamed task", "status" to "DONE", "assigneeId" to "user-3"))
        .exchange()
        .expectStatus()
        .isNoContent

      val stored = taskRepository.findByIdentifier(task.identifier)
      assertEquals("Renamed task", stored?.title)
      assertEquals(task.status, stored?.status)
      assertEquals("user-2", stored?.assigneeId)
    }

  @Test
  fun `update by a user who is neither creator nor assignee returns 403 and leaves the task unchanged`() =
    runTest {
      val task = task(2)

      clientFor(user("user-3"))
        .put()
        .uri("/api/v1/tasks/{taskId}", task.identifier)
        .contentType(MediaType.APPLICATION_JSON)
        .bodyValue(mapOf("title" to "Hijacked"))
        .exchange()
        .expectStatus()
        .isForbidden

      assertEquals(task.title, taskRepository.findByIdentifier(task.identifier)?.title)
    }

  @Test
  fun `update without title returns 400 and leaves the task unchanged`() =
    runTest {
      val task = task(2)

      clientFor(user("user-1"))
        .put()
        .uri("/api/v1/tasks/{taskId}", task.identifier)
        .contentType(MediaType.APPLICATION_JSON)
        .bodyValue(mapOf<String, String>())
        .exchange()
        .expectStatus()
        .isBadRequest

      assertEquals(task.title, taskRepository.findByIdentifier(task.identifier)?.title)
    }

  @Test
  fun `update with a blank title returns 400 and leaves the task unchanged`() =
    runTest {
      val task = task(2)

      clientFor(user("user-1"))
        .put()
        .uri("/api/v1/tasks/{taskId}", task.identifier)
        .contentType(MediaType.APPLICATION_JSON)
        .accept(MediaType.APPLICATION_JSON)
        .bodyValue(mapOf("title" to "   "))
        .exchange()
        .expectStatus()
        .isBadRequest
        .expectBody<ApiValidation>()
        .value { response ->
          assertEquals(setOf("title"), response?.violations?.map { it.fieldId }?.toSet())
        }

      assertEquals(task.title, taskRepository.findByIdentifier(task.identifier)?.title)
    }

  @Test
  fun `update unknown task returns 404`() =
    runTest {
      clientFor(user("user-1"))
        .put()
        .uri("/api/v1/tasks/{taskId}", "does-not-exist")
        .contentType(MediaType.APPLICATION_JSON)
        .bodyValue(mapOf("title" to "Renamed task"))
        .exchange()
        .expectStatus()
        .isNotFound
    }

  @Test
  fun `update without token returns 401`() {
    webTestClient
      .put()
      .uri("/api/v1/tasks/{taskId}", task(2).identifier)
      .contentType(MediaType.APPLICATION_JSON)
      .bodyValue(mapOf("title" to "Renamed task"))
      .exchange()
      .expectStatus()
      .isUnauthorized
  }
}
