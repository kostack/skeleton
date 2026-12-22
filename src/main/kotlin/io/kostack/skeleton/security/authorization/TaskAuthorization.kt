package io.kostack.skeleton.security.authorization

import io.kostack.skeleton.db.mongodb.model.User
import io.kostack.skeleton.db.r2dbc.model.Task
import kotlinx.coroutines.reactor.mono
import org.springframework.stereotype.Component
import reactor.core.publisher.Mono

@Component("taskAuth")
class TaskAuthorization {
  fun requireCreatorOrAssignee(
    task: Task,
    principal: User
  ): Mono<Boolean> =
    mono {
      task.createdBy == principal.identity || task.assigneeId == principal.identity
    }

  fun requireCreator(
    task: Task,
    principal: User
  ): Mono<Boolean> =
    mono {
      task.createdBy == principal.identity
    }
}
