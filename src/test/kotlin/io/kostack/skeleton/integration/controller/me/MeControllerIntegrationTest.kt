package io.kostack.skeleton.integration.controller.me

import io.kostack.skeleton.controller.me.response.MeResponse
import io.kostack.skeleton.db.mongodb.model.User
import io.kostack.skeleton.db.mongodb.repository.UserRepository
import io.kostack.skeleton.integration.BaseIntegrationTest
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.http.MediaType
import org.springframework.test.web.reactive.server.expectBody
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull

/**
 * Fixtures:
 * - user_1 is user-1 "Alice Example" <user-1@example.com>; user-new is not stored
 * - tokens carry only sub and roles; users are never created or updated from a token
 */
class MeControllerIntegrationTest : BaseIntegrationTest() {
  @Autowired
  private lateinit var userRepository: UserRepository

  @Test
  fun `me returns the current user's id, name and email`() =
    runTest {
      clientFor(user("user-1"))
        .get()
        .uri("/api/v1/me")
        .accept(MediaType.APPLICATION_JSON)
        .exchange()
        .expectStatus()
        .isOk
        .expectBody<MeResponse>()
        .value { response ->
          assertEquals(MeResponse(id = "user-1", name = "Alice Example", email = "user-1@example.com"), response)
        }
    }

  @Test
  fun `me exposes only id, name and email`() =
    runTest {
      clientFor(user("user-1"))
        .get()
        .uri("/api/v1/me")
        .accept(MediaType.APPLICATION_JSON)
        .exchange()
        .expectStatus()
        .isOk
        .expectBody<Map<String, Any?>>()
        .value { response ->
          assertEquals(setOf("id", "name", "email"), response?.keys)
        }
    }

  @Test
  fun `unsupported api version is rejected`() =
    runTest {
      clientFor(user("user-1"))
        .get()
        .uri("/api/v3/me")
        .exchange()
        .expectStatus()
        .isBadRequest
    }

  @Test
  fun `missing token is rejected`() {
    webTestClient
      .get()
      .uri("/api/v1/me")
      .exchange()
      .expectStatus()
      .isUnauthorized
  }

  @Test
  fun `token carries only sub and roles of the user`() =
    runTest {
      val claims = encoder.decode(encoder.encode(user("user-1"))).claims

      assertEquals("user-1", claims["sub"])
      assertEquals(listOf("ROLE_USER"), claims["roles"])
      listOf("identity", "name", "email").forEach { assertFalse(claims.containsKey(it), "claim $it: $claims") }
    }

  @Test
  fun `token of an unknown user is rejected and the user is not created`() =
    runTest {
      val unknown =
        User(identity = "user-new", name = "Nina New", email = "user-new@example.com", roles = listOf("ROLE_USER"))

      clientFor(unknown)
        .get()
        .uri("/api/v1/me")
        .exchange()
        .expectStatus()
        .isUnauthorized

      assertNull(userRepository.findByIdentity("user-new"))
    }
}
