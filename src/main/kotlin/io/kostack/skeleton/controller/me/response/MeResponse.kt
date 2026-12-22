package io.kostack.skeleton.controller.me.response

import io.kostack.skeleton.db.mongodb.model.User

data class MeResponse(
  val id: String,
  val name: String,
  val email: String
) {
  companion object {
    fun from(user: User): MeResponse = MeResponse(id = user.identity, name = user.name, email = user.email)
  }
}
