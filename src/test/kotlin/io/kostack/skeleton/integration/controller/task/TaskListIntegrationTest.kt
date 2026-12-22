package io.kostack.skeleton.integration.controller.task

import io.github.kostack.database_tools.paginator.Pagination
import io.kostack.skeleton.controller.task.response.TaskListResponse
import io.kostack.skeleton.db.r2dbc.model.Task
import io.kostack.skeleton.integration.BaseIntegrationTest
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Test
import org.springframework.http.MediaType
import org.springframework.test.web.reactive.server.expectBody
import kotlin.test.assertEquals

/**
 * Fixtures (creator → assignee):
 * - task_1 TODO user_1 → user_1; task_2 IN_PROGRESS user_1 → user_2; task_3 TODO user_1 → unassigned
 * - task_4 DONE user_2 → user_1; task_5 TODO user_2 → unassigned
 * - user_1 sees task_1..task_4, user_2 sees task_2, task_4 and task_5, user_3 sees nothing
 */
class TaskListIntegrationTest : BaseIntegrationTest() {
  private fun task(reference: Int): Task = references.getReference<Task>("task_$reference")

  private fun identifiers(vararg references: Int): Set<String> = references.map { task(it).identifier }.toSet()

  private suspend fun list(
    identity: String,
    vararg params: Pair<String, String>
  ): Pagination<TaskListResponse>? =
    clientFor(user(identity))
      .get()
      .uri { builder ->
        builder.path("/api/v1/tasks")
        params.forEach { (name, value) -> builder.queryParam(name, value) }
        builder.build()
      }.accept(MediaType.APPLICATION_JSON)
      .exchange()
      .expectStatus()
      .isOk
      .expectBody<Pagination<TaskListResponse>>()
      .returnResult()
      .responseBody

  @Test
  fun `list returns the tasks the user created or is assigned to`() =
    runTest {
      val response = list("user-1")

      assertEquals(4, response?.total)
      assertEquals(identifiers(1, 2, 3, 4), response?.content?.map { it.identifier }?.toSet())
      assertEquals("user-2", response?.content?.single { it.identifier == task(4).identifier }?.createdBy)
    }

  @Test
  fun `list of another user returns only that user's tasks`() =
    runTest {
      assertEquals(identifiers(2, 4, 5), list("user-2")?.content?.map { it.identifier }?.toSet())
    }

  @Test
  fun `list of a user without tasks is empty`() =
    runTest {
      assertEquals(0, list("user-3")?.total)
    }

  @Test
  fun `list filters by assignee`() =
    runTest {
      val response = list("user-1", "assigneeId" to "user-1")

      assertEquals(identifiers(1, 4), response?.content?.map { it.identifier }?.toSet())
    }

  @Test
  fun `list filter by assignee does not reveal other users' tasks`() =
    runTest {
      assertEquals(0, list("user-3", "assigneeId" to "user-1")?.total)
    }

  @Test
  fun `list filters by status`() =
    runTest {
      val response = list("user-1", "status" to "TODO")

      assertEquals(identifiers(1, 3), response?.content?.map { it.identifier }?.toSet())
    }

  @Test
  fun `list combines filters with AND`() =
    runTest {
      val response = list("user-1", "assigneeId" to "user-1", "status" to "TODO")

      assertEquals(listOf(task(1).identifier), response?.content?.map { it.identifier })
    }

  @Test
  fun `list with unknown status returns 400`() =
    runTest {
      clientFor(user("user-1"))
        .get()
        .uri { it.path("/api/v1/tasks").queryParam("status", "LATER").build() }
        .accept(MediaType.APPLICATION_JSON)
        .exchange()
        .expectStatus()
        .isBadRequest
    }

  @Test
  fun `list without token returns 401`() {
    webTestClient
      .get()
      .uri("/api/v1/tasks")
      .exchange()
      .expectStatus()
      .isUnauthorized
  }
}
