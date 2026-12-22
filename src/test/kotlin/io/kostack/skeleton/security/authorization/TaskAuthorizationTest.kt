package io.kostack.skeleton.security.authorization

import io.kostack.skeleton.db.mongodb.model.User
import io.kostack.skeleton.db.r2dbc.model.Task
import kotlinx.coroutines.reactor.awaitSingle
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class TaskAuthorizationTest {
  private val authorization = TaskAuthorization()
  private val task = Task(title = "Write tests", createdBy = "user-1", assigneeId = "user-2")

  private fun user(identity: String) =
    User(identity = identity, name = identity, email = "$identity@example.com", roles = listOf("ROLE_USER"))

  @Test
  fun `creator is allowed`() =
    runTest {
      assertTrue(authorization.requireCreatorOrAssignee(task, user("user-1")).awaitSingle())
    }

  @Test
  fun `assignee is allowed`() =
    runTest {
      assertTrue(authorization.requireCreatorOrAssignee(task, user("user-2")).awaitSingle())
    }

  @Test
  fun `other user is denied`() =
    runTest {
      assertFalse(authorization.requireCreatorOrAssignee(task, user("user-3")).awaitSingle())
    }

  @Test
  fun `other user is denied on an unassigned task`() =
    runTest {
      assertFalse(
        authorization.requireCreatorOrAssignee(task.copy(assigneeId = null), user("user-3")).awaitSingle()
      )
    }

  @Test
  fun `creator passes the creator rule`() =
    runTest {
      assertTrue(authorization.requireCreator(task, user("user-1")).awaitSingle())
    }

  @Test
  fun `assignee fails the creator rule`() =
    runTest {
      assertFalse(authorization.requireCreator(task, user("user-2")).awaitSingle())
    }

  @Test
  fun `other user fails the creator rule`() =
    runTest {
      assertFalse(authorization.requireCreator(task, user("user-3")).awaitSingle())
    }
}
