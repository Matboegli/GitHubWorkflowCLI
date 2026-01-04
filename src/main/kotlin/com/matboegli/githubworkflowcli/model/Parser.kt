package com.matboegli.githubworkflowcli.model

import com.matboegli.githubworkflowcli.DateHelper

/**
 * This helps to parse the different GitHub actions elements in a [String]
 */
object Parser {
    fun parseWorkflowRunLaunched(workflowRun: WorkflowRun): String =
        "[${DateHelper.timestamp(workflowRun.updatedAt)}] " +
                "workflow ${workflowRun.startedAt?.let { "started" } ?: "queued"} | ${workflowRun.name} | " +
                "${workflowRun.headBranch}@${workflowRun.headSha}"

    fun parseWorkflowRunFinished(workflowRun: WorkflowRun): String {
        require(FINISHED.contains(workflowRun.status))
        { "This should be only called on a finished workflow" }
        return "[${DateHelper.timestamp(workflowRun.updatedAt)}] " +
                "workflow ${workflowRun.status.name} | ${workflowRun.name} | " +
                "${workflowRun.headBranch}@${workflowRun.headSha}"
    }

    fun parseJobLaunched(job: Job): String {
        require(job.startedAt != null) { "This should be only called on a started job" }
        return "[${DateHelper.timestamp(job.startedAt)}] " +
                "job ${job.status} | ${job.name} | ${job.headBranch}@${job.headSha}"
    }

    fun parseJobFinished(job: Job): String {
        require(FINISHED.contains(job.status)) { "This should be only called on a finished job" }
        return "[${DateHelper.timestamp(job.completedAt!!)}] " +
                "job ${job.status.name} | ${job.name} | ${job.headBranch}@${job.headSha}"
    }

    fun parseStepLaunched(step: Step): String {
        require(step.startedAt != null) { "This should be only called on a started step" }
        return "[${DateHelper.timestamp(step.startedAt)}] " +
                "step ${step.status.name} | ${step.name}"
    }

    fun parseStepFinished(step: Step): String {
        require(FINISHED.contains(step.status)) { "This should be only called on a finished step" }
        return "[${DateHelper.timestamp(step.completedAt!!)}] " +
                "step ${step.status.name} | ${step.name}"
    }
}