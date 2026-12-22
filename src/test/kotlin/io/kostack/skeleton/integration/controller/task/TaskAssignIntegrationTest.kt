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
import kotlin.test.assertNull

/**
 * Fixtures:
 * - task_2 (IN_PROGRESS) is created by user_1 and assigned to user_2
 * - task_3 (TODO) is created by user_1 and unassigned
 * - user_3 exists and is neither creator nor assignee of task_2; user-404 does not exist
 * - only the creator may assign; an omitted or null assigneeId unassigns the task
 */
class TaskAssignIntegrationTest : BaseIntegrationTest() {
  @Autowired
  private lateinit var taskRepository: TaskRepository

  private fun task(reference: Int): Task = references.getReference<Task>("task_$reference")

  @Test
  fun `creator assigns an unassigned task`() =
    runTest {
      val task = task(3)

      clientFor(user("user-1"))
        .put()
        .uri("/api/v1/tasks/{taskId}/assignee", task.identifier)
        .contentType(MediaType.APPLICATION_JSON)
        .bodyValue(mapOf("assigneeId" to "user-3"))
        .exchange()
        .expectStatus()
        .isNoContent
        .expectBody()
        .isEmpty

      val stored = taskRepository.findByIdentifier(task.identifier)
      assertEquals("user-3", stored?.assigneeId)
      assertEquals(task.title, stored?.title)
      assertEquals(task.status, stored?.status)
    }

  @Test
  fun `creator reassigns a task`() =
    runTest {
      val task = task(2)

      clientFor(user("user-1"))
        .put()
        .uri("/api/v1/tasks/{taskId}/assignee", task.identifier)
        .contentType(MediaType.APPLICATION_JSON)
        .bodyValue(mapOf("assigneeId" to "user-3"))
        .exchange()
        .expectStatus()
        .isNoContent

      assertEquals("user-3", taskRepository.findByIdentifier(task.identifier)?.assigneeId)
    }

  @Test
  fun `null assigneeId unassigns the task`() =
    runTest {
      val task = task(2)

      clientFor(user("user-1"))
        .put()
        .uri("/api/v1/tasks/{taskId}/assignee", task.identifier)
        .contentType(MediaType.APPLICATION_JSON)
        .bodyValue("""{"assigneeId": null}""")
        .exchange()
        .expectStatus()
        .isNoContent

      assertNull(taskRepository.findByIdentifier(task.identifier)?.assigneeId)
    }

  @Test
  fun `omitted assigneeId unassigns the task`() =
    runTest {
      val task = task(2)

      clientFor(user("user-1"))
        .put()
        .uri("/api/v1/tasks/{taskId}/assignee", task.identifier)
        .contentType(MediaType.APPLICATION_JSON)
        .bodyValue("{}")
        .exchange()
        .expectStatus()
        .isNoContent

      assertNull(taskRepository.findByIdentifier(task.identifier)?.assigneeId)
    }

  @Test
  fun `unknown assignee returns 400 and keeps the assignee`() =
    runTest {
      val task = task(2)

      clientFor(user("user-1"))
        .put()
        .uri("/api/v1/tasks/{taskId}/assignee", task.identifier)
        .contentType(MediaType.APPLICATION_JSON)
        .accept(MediaType.APPLICATION_JSON)
        .bodyValue(mapOf("assigneeId" to "user-404"))
        .exchange()
        .expectStatus()
        .isBadRequest
        .expectBody<ApiValidation>()
        .value { response ->
          assertEquals(listOf("assigneeId"), response?.violations?.map { it.fieldId })
        }

      assertEquals("user-2", taskRepository.findByIdentifier(task.identifier)?.assigneeId)
    }

  @Test
  fun `assignee who is not the creator gets 403 and the assignee is unchanged`() =
    runTest {
      val task = task(2)

      clientFor(user("user-2"))
        .put()
        .uri("/api/v1/tasks/{taskId}/assignee", task.identifier)
        .contentType(MediaType.APPLICATION_JSON)
        .bodyValue(mapOf("assigneeId" to "user-3"))
        .exchange()
        .expectStatus()
        .isForbidden

      assertEquals("user-2", taskRepository.findByIdentifier(task.identifier)?.assigneeId)
    }

  @Test
  fun `user who is neither creator nor assignee gets 403`() =
    runTest {
      val task = task(2)

      clientFor(user("user-3"))
        .put()
        .uri("/api/v1/tasks/{taskId}/assignee", task.identifier)
        .contentType(MediaType.APPLICATION_JSON)
        .bodyValue(mapOf("assigneeId" to "user-3"))
        .exchange()
        .expectStatus()
        .isForbidden

      assertEquals("user-2", taskRepository.findByIdentifier(task.identifier)?.assigneeId)
    }

  @Test
  fun `assign unknown task returns 404`() =
    runTest {
      clientFor(user("user-1"))
        .put()
        .uri("/api/v1/tasks/{taskId}/assignee", "does-not-exist")
        .contentType(MediaType.APPLICATION_JSON)
        .bodyValue(mapOf("assigneeId" to "user-2"))
        .exchange()
        .expectStatus()
        .isNotFound
    }

  @Test
  fun `assign without token returns 401`() {
    webTestClient
      .put()
      .uri("/api/v1/tasks/{taskId}/assignee", task(2).identifier)
      .contentType(MediaType.APPLICATION_JSON)
      .bodyValue(mapOf("assigneeId" to "user-2"))
      .exchange()
      .expectStatus()
      .isUnauthorized
  }
}
