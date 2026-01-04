package com.matboegli.githubworkflowcli.model

import java.time.ZonedDateTime

enum class Status {
    QUEUED,
    EXPECTED,
    FAILURE,
    PENDING,
    REQUESTED,
    STARTUP_FAILURE,
    WAITING,
    IN_PROGRESS,
    COMPLETED,
}

val FINISHED = setOf(Status.COMPLETED, Status.STARTUP_FAILURE, Status.FAILURE)

fun String.toStatus(): Status {
    return when (this) {
        "queued" -> Status.QUEUED
        "in_progress" -> Status.IN_PROGRESS
        "completed" -> Status.COMPLETED
        "expected" -> Status.EXPECTED
        "failure" -> Status.FAILURE
        "pending" -> Status.PENDING
        "requested" -> Status.REQUESTED
        "startup_failure" -> Status.STARTUP_FAILURE
        "waiting" -> Status.WAITING
        else -> throw IllegalArgumentException("Unidentified status: $this")
    }
}

data class WorkflowRun(
    val id: Long,
    val name: String,
    val status: Status,
    val headBranch: String,
    val headSha: String,
    val createdAt: ZonedDateTime,
    val startedAt: ZonedDateTime?,
    val updatedAt: ZonedDateTime,
)

data class Job(
    val id: Long,
    val name: String,
    val status: Status,
    val startedAt: ZonedDateTime?,
    val completedAt: ZonedDateTime?,
    val headSha: String,
    val headBranch: String,
    val workflowName: String,
    val steps: List<Step>,
)

data class Step(
    val name: String,
    val status: Status,
    val startedAt: ZonedDateTime?,
    val completedAt: ZonedDateTime?,
    val number: Long,
)