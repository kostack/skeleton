package io.kostack.skeleton.controller.task.response

import io.kostack.skeleton.db.mongodb.model.User

data class TaskUserResponse(
  val id: String,
  val name: String
) {
  companion object {
    fun from(user: User): TaskUserResponse = TaskUserResponse(id = user.identity, name = user.name)
  }
}
