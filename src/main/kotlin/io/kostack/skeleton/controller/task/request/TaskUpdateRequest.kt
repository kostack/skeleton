package io.kostack.skeleton.controller.task.request

import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.Size

data class TaskUpdateRequest(
  @field:NotBlank @field:Size(min = 2, max = 100) val title: String
)
