package io.kostack.skeleton.db.mongodb.model

import io.github.kostack.jwt_security.dto.JwtUser
import org.springframework.data.annotation.Id
import org.springframework.data.annotation.TypeAlias
import org.springframework.data.annotation.Version
import org.springframework.data.mongodb.core.index.Indexed
import org.springframework.data.mongodb.core.mapping.Document

@TypeAlias("user")
@Document("users")
data class User(
  @Id val id: String? = null,
  @Indexed(unique = true) override val identity: String,
  val name: String,
  @Indexed(unique = true) val email: String,
  val roles: List<String>,
  @Version val version: Long? = null
) : JwtUser {
  override fun claims(): Map<String, Any> = mapOf("roles" to roles)
}
