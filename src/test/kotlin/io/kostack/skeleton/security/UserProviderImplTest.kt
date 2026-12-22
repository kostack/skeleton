package io.kostack.skeleton.security

import io.kostack.skeleton.db.mongodb.model.User
import io.kostack.skeleton.db.mongodb.repository.UserRepository
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class UserProviderImplTest {
  private val userRepository = mockk<UserRepository>()
  private val userProvider = UserProviderImpl(userRepository)

  @Test
  fun `load returns the stored user and ignores the claims`() =
    runTest {
      val stored =
        User(
          id = "id-1",
          identity = "user-1",
          name = "Alice",
          email = "user-1@example.com",
          roles = listOf("ROLE_USER")
        )
      coEvery { userRepository.findByIdentity("user-1") } returns stored

      val result = userProvider.load("user-1", mapOf("roles" to listOf("ROLE_ADMIN"), "name" to "Mallory"))

      assertEquals(stored, result)
    }

  @Test
  fun `load returns null for an unknown user and saves nothing`() =
    runTest {
      coEvery { userRepository.findByIdentity("user-9") } returns null

      assertNull(userProvider.load("user-9", mapOf("roles" to listOf("ROLE_USER"))))
      coVerify(exactly = 0) { userRepository.save(any()) }
    }
}
