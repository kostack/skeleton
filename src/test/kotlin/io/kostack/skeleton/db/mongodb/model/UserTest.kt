package io.kostack.skeleton.db.mongodb.model

import org.junit.jupiter.api.Test
import kotlin.test.assertEquals

class UserTest {
  @Test
  fun `token claims contain only the roles`() {
    val user = User(identity = "user-1", name = "Alice", email = "user-1@example.com", roles = listOf("ROLE_USER"))

    assertEquals(mapOf<String, Any>("roles" to listOf("ROLE_USER")), user.claims())
  }
}
