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

    fun parseJobLaunched(job: Job, workflowName: String): String {
        require(job.startedAt != null) { "This should be only called on a started job" }
        return "[${DateHelper.timestamp(job.startedAt)}] " +
                "job ${job.status} | ${job.name} | $workflowName | ${job.headBranch}@${job.headSha}"
    }

    fun parseJobFinished(job: Job, workflowName: String): String {
        require(FINISHED.contains(job.status)) { "This should be only called on a finished job" }
        return "[${DateHelper.timestamp(job.completedAt!!)}] " +
                "job ${job.status.name} | ${job.name} | $workflowName | ${job.headBranch}@${job.headSha}"
    }

    fun parseStepLaunched(
        step: Step,
        index: Int,
        total: Int,
        jobName: String,
        workflowRunName: String,
        headBranch: String,
        headSha: String
    ): String {
        require(step.startedAt != null) { "This should be only called on a started step" }
        return "[${DateHelper.timestamp(step.startedAt)}] " +
                "step ($index/$total) ${step.status.name} | ${step.name} | $jobName | $workflowRunName | ${headBranch}@${headSha}"
    }

    fun parseStepFinished(
        step: Step,
        index: Int,
        total: Int,
        jobName: String,
        workflowRunName: String,
        headBranch: String,
        headSha: String
    ): String {
        require(FINISHED.contains(step.status)) { "This should be only called on a finished step" }
        return "[${DateHelper.timestamp(step.completedAt!!)}] " +
                "step ($index/$total) ${step.status.name} | ${step.name} | $jobName | $workflowRunName | ${headBranch}@${headSha}"
    }
}