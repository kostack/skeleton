package io.kostack.skeleton.integration.controller.task

import io.github.kostack.spring_tools.dto.ApiValidation
import io.kostack.skeleton.controller.task.response.TaskAssigneeResponse
import io.kostack.skeleton.controller.task.response.TaskCreatorResponse
import io.kostack.skeleton.controller.task.response.TaskResponse
import io.kostack.skeleton.db.r2dbc.enums.TaskStatus
import io.kostack.skeleton.db.r2dbc.repository.TaskRepository
import io.kostack.skeleton.integration.BaseIntegrationTest
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.http.MediaType
import org.springframework.test.web.reactive.server.expectBody
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

/**
 * Fixtures:
 * - user_1 is user-1 "Alice Example", user_2 is user-2 "Bob Example"; user-404 does not exist
 * - createdBy is always the authenticated user and is not part of the request
 */
class TaskCreateIntegrationTest : BaseIntegrationTest() {
  @Autowired
  private lateinit var taskRepository: TaskRepository

  @Test
  fun `create returns an unassigned todo task created by the current user`() =
    runTest {
      val created =
        clientFor(user("user-1"))
          .post()
          .uri("/api/v1/tasks")
          .contentType(MediaType.APPLICATION_JSON)
          .accept(MediaType.APPLICATION_JSON)
          .bodyValue(mapOf("title" to "Write tests"))
          .exchange()
          .expectStatus()
          .isCreated
          .expectBody<TaskResponse>()
          .returnResult()
          .responseBody

      assertNotNull(created)
      assertEquals("Write tests", created.title)
      assertEquals(TaskStatus.TODO, created.status)
      assertNull(created.assignee)
      assertEquals(TaskCreatorResponse(id = "user-1", name = "Alice Example"), created.createdBy)
      val saved = taskRepository.findByIdentifier(created.identifier)
      assertEquals("user-1", saved?.createdBy)
      assertNull(saved?.assigneeId)
    }

  @Test
  fun `create ignores a createdBy in the body`() =
    runTest {
      val created =
        clientFor(user("user-1"))
          .post()
          .uri("/api/v1/tasks")
          .contentType(MediaType.APPLICATION_JSON)
          .bodyValue(mapOf("title" to "Write tests", "createdBy" to "user-2"))
          .exchange()
          .expectStatus()
          .isCreated
          .expectBody<TaskResponse>()
          .returnResult()
          .responseBody

      assertEquals("user-1", taskRepository.findByIdentifier(created!!.identifier)?.createdBy)
    }

  @Test
  fun `create with an existing assignee returns the assignee summary`() =
    runTest {
      val created =
        clientFor(user("user-1"))
          .post()
          .uri("/api/v1/tasks")
          .contentType(MediaType.APPLICATION_JSON)
          .bodyValue(mapOf("title" to "Review", "assigneeId" to "user-2"))
          .exchange()
          .expectStatus()
          .isCreated
          .expectBody<TaskResponse>()
          .returnResult()
          .responseBody

      assertEquals(TaskAssigneeResponse(id = "user-2", name = "Bob Example"), created?.assignee)
      assertEquals("user-2", taskRepository.findByIdentifier(created!!.identifier)?.assigneeId)
    }

  @Test
  fun `create with unknown assignee returns 400 and creates nothing`() =
    runTest {
      val before = taskRepository.count()

      clientFor(user("user-1"))
        .post()
        .uri("/api/v1/tasks")
        .contentType(MediaType.APPLICATION_JSON)
        .accept(MediaType.APPLICATION_JSON)
        .bodyValue(mapOf("title" to "Ghost work", "assigneeId" to "user-404"))
        .exchange()
        .expectStatus()
        .isBadRequest
        .expectBody<ApiValidation>()
        .value { response ->
          assertEquals(listOf("assigneeId"), response?.violations?.map { it.fieldId })
        }

      assertEquals(before, taskRepository.count())
    }

  @Test
  fun `create with invalid title returns 400`() =
    runTest {
      clientFor(user("user-1"))
        .post()
        .uri("/api/v1/tasks")
        .contentType(MediaType.APPLICATION_JSON)
        .accept(MediaType.APPLICATION_JSON)
        .bodyValue(mapOf("title" to " "))
        .exchange()
        .expectStatus()
        .isBadRequest
        .expectBody<ApiValidation>()
        .value { response ->
          assertEquals(setOf("title"), response?.violations?.map { it.fieldId }?.toSet())
        }
    }

  @Test
  fun `create without token returns 401`() {
    webTestClient
      .post()
      .uri("/api/v1/tasks")
      .contentType(MediaType.APPLICATION_JSON)
      .bodyValue(mapOf("title" to "Write tests"))
      .exchange()
      .expectStatus()
      .isUnauthorized
  }
}
