package io.kostack.skeleton.controller.task

import io.github.kostack.database_tools.paginator.Pagination
import io.github.kostack.spring_tools.controller.resolver.ResolvedArgument
import io.kostack.skeleton.controller.task.filter.TaskListFilter
import io.kostack.skeleton.controller.task.handler.TaskAssignHandler
import io.kostack.skeleton.controller.task.handler.TaskChangeStatusHandler
import io.kostack.skeleton.controller.task.handler.TaskCreateHandler
import io.kostack.skeleton.controller.task.handler.TaskDeleteHandler
import io.kostack.skeleton.controller.task.handler.TaskGetHandler
import io.kostack.skeleton.controller.task.handler.TaskListHandler
import io.kostack.skeleton.controller.task.handler.TaskUpdateHandler
import io.kostack.skeleton.controller.task.request.TaskAssignRequest
import io.kostack.skeleton.controller.task.request.TaskChangeStatusRequest
import io.kostack.skeleton.controller.task.request.TaskCreateRequest
import io.kostack.skeleton.controller.task.request.TaskUpdateRequest
import io.kostack.skeleton.controller.task.response.TaskListResponse
import io.kostack.skeleton.controller.task.response.TaskResponse
import io.kostack.skeleton.db.mongodb.model.User
import io.kostack.skeleton.db.r2dbc.model.Task
import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.Parameter
import io.swagger.v3.oas.annotations.tags.Tag
import jakarta.validation.Valid
import org.springdoc.core.annotations.ParameterObject
import org.springframework.data.domain.Pageable
import org.springframework.http.HttpStatus
import org.springframework.http.MediaType
import org.springframework.security.access.prepost.PreAuthorize
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.web.bind.annotation.DeleteMapping
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.PutMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.ResponseStatus
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("/api/{version}/tasks")
@Tag(name = "Task", description = "Api operations for managing tasks")
class TaskController(
  private val taskListHandler: TaskListHandler,
  private val taskGetHandler: TaskGetHandler,
  private val taskCreateHandler: TaskCreateHandler,
  private val taskUpdateHandler: TaskUpdateHandler,
  private val taskAssignHandler: TaskAssignHandler,
  private val taskChangeStatusHandler: TaskChangeStatusHandler,
  private val taskDeleteHandler: TaskDeleteHandler
) {
  @Operation(
    operationId = "task_list_action",
    summary = "List the tasks the current user created or is assigned to, optionally filtered by assignee and status"
  )
  @GetMapping(version = "1+", produces = [MediaType.APPLICATION_JSON_VALUE])
  suspend fun listAction(
    @ParameterObject pageable: Pageable,
    @Valid @ParameterObject filter: TaskListFilter,
    @AuthenticationPrincipal user: User
  ): Pagination<TaskListResponse> = taskListHandler(pageable, filter, user.identity)

  @Operation(
    operationId = "task_get_action",
    summary = "Get a task with its assignee and creator",
    description = "Only the task's creator and assignee may get it."
  )
  @GetMapping("/{taskId}", version = "1+", produces = [MediaType.APPLICATION_JSON_VALUE])
  @PreAuthorize("@taskAuth.requireCreatorOrAssignee(#task, authentication.principal)")
  suspend fun getAction(
    @PathVariable taskId: String,
    @Parameter(hidden = true) @ResolvedArgument task: Task
  ): TaskResponse = taskGetHandler(task)

  @Operation(
    operationId = "task_create_action",
    summary = "Create a task created by the current user"
  )
  @PostMapping(
    version = "1+",
    consumes = [MediaType.APPLICATION_JSON_VALUE],
    produces = [MediaType.APPLICATION_JSON_VALUE]
  )
  @ResponseStatus(HttpStatus.CREATED)
  suspend fun createAction(
    @Valid @RequestBody request: TaskCreateRequest,
    @AuthenticationPrincipal user: User
  ): TaskResponse = taskCreateHandler(request, user)

  @Operation(
    operationId = "task_update_action",
    summary = "Replace a task's title",
    description = "Only the task's creator and assignee may update it."
  )
  @PutMapping("/{taskId}", version = "1+", consumes = [MediaType.APPLICATION_JSON_VALUE])
  @ResponseStatus(HttpStatus.NO_CONTENT)
  @PreAuthorize("@taskAuth.requireCreatorOrAssignee(#task, authentication.principal)")
  suspend fun updateAction(
    @PathVariable taskId: String,
    @Parameter(hidden = true) @ResolvedArgument task: Task,
    @Valid @RequestBody request: TaskUpdateRequest
  ) = taskUpdateHandler(task, request)

  @Operation(
    operationId = "task_assign_action",
    summary = "Assign a task to a user or unassign it",
    description =
      "Only the task's creator may assign it. assigneeId must reference an existing user; " +
        "null or omitted unassigns the task."
  )
  @PutMapping("/{taskId}/assignee", version = "1+", consumes = [MediaType.APPLICATION_JSON_VALUE])
  @ResponseStatus(HttpStatus.NO_CONTENT)
  @PreAuthorize("@taskAuth.requireCreator(#task, authentication.principal)")
  suspend fun assignAction(
    @PathVariable taskId: String,
    @Parameter(hidden = true) @ResolvedArgument task: Task,
    @Valid @RequestBody request: TaskAssignRequest
  ) = taskAssignHandler(task, request)

  @Operation(
    operationId = "task_change_status_action",
    summary = "Change a task's status",
    description = "Only the task's creator and assignee may change its status."
  )
  @PutMapping("/{taskId}/status", version = "1+", consumes = [MediaType.APPLICATION_JSON_VALUE])
  @ResponseStatus(HttpStatus.NO_CONTENT)
  @PreAuthorize("@taskAuth.requireCreatorOrAssignee(#task, authentication.principal)")
  suspend fun changeStatusAction(
    @PathVariable taskId: String,
    @Parameter(hidden = true) @ResolvedArgument task: Task,
    @Valid @RequestBody request: TaskChangeStatusRequest
  ) = taskChangeStatusHandler(task, request)

  @Operation(
    operationId = "task_delete_action",
    summary = "Delete a task",
    description = "Only the task's creator may delete it."
  )
  @DeleteMapping("/{taskId}", version = "1+")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  @PreAuthorize("@taskAuth.requireCreator(#task, authentication.principal)")
  suspend fun deleteAction(
    @PathVariable taskId: String,
    @Parameter(hidden = true) @ResolvedArgument task: Task
  ) = taskDeleteHandler(task)
}
