package com.matboegli.githubworkflowcli.model

import com.google.gson.JsonElement
import java.time.ZoneId
import java.time.ZonedDateTime

/**
 * This represents an abstraction of a repository containing the workflow runs and theirs jobs
 *
 * @param repository the name of the repository (as displayed in the url of the repo)
 * @param owner the GitHub owner of the repository (as displayed in the url of the repo)
 * @param token a valid token giving access to the GitHub workflows fo the repository
 */
class GitHubWorkflowRepository(
    private val repository: String,
    private val owner: String,
    private val token: String
) {
    private val baseUrl = "https://api.github.com"

    /**
     * This fetch the 30 last workflow runs
     *
     * @return a list of [WorkflowRun]
     */
    fun getWorkflowRuns(): List<WorkflowRun> {
        val url = "$baseUrl/repos/$owner/$repository/actions/runs"
        val json = RequestHelper.makeRequest(url, token)
        val workflowRuns = json.getAsJsonArray("workflow_runs")

        return workflowRuns.map { el ->
            val workflowRun = el.asJsonObject

            WorkflowRun(
                id = workflowRun.get("id").asLong,
                name = workflowRun.get("name").asString,
                status = workflowRun.get("status").asString.toStatus(),
                headBranch = workflowRun.get("head_branch").asString,
                headSha = workflowRun.get("head_sha").asString,
                startedAt = workflowRun.get("run_started_at").asStringOrNull()
                    ?.let { ZonedDateTime.parse(it).withZoneSameInstant(ZoneId.systemDefault()) },
                updatedAt = workflowRun.get("updated_at").asString.let {
                    ZonedDateTime.parse(it).withZoneSameInstant(ZoneId.systemDefault())
                },
                createdAt = workflowRun.get("created_at").asString.let {
                    ZonedDateTime.parse(it).withZoneSameInstant(ZoneId.systemDefault())
                },
            )
        }
    }

    /**
     * This fetch the jobs related to the given [runId]
     *
     * @param runId the id of the related run
     * @return a list of [Job]
     */
    fun getJobs(runId: Long): List<Job> {
        val url = "$baseUrl/repos/$owner/$repository/actions/runs/$runId/jobs"
        val json = RequestHelper.makeRequest(url, token)
        val jobs = json.getAsJsonArray("jobs")

        return jobs.map { el ->
            val job = el.asJsonObject
            Job(
                id = job.get("id").asLong,
                name = job.get("name").asString,
                status = job.get("status").asString.toStatus(),
                startedAt = job.get("started_at").asStringOrNull()
                    ?.let { ZonedDateTime.parse(it).withZoneSameInstant(ZoneId.systemDefault()) },
                completedAt = job.get("completed_at").asStringOrNull()
                    ?.let { ZonedDateTime.parse(it).withZoneSameInstant(ZoneId.systemDefault()) },
                headSha = job.get("head_sha").asString,
                headBranch = job.get("head_branch").asString,
                workflowName = job.get("workflow_name").asString,
                steps = job.getAsJsonArray("steps").map { innerEl ->
                    val step = innerEl.asJsonObject
                    Step(
                        name = step.get("name").asString,
                        status = step.get("status").asString.toStatus(),
                        startedAt = step.get("started_at").asStringOrNull()
                            ?.let { ZonedDateTime.parse(it).withZoneSameInstant(ZoneId.systemDefault()) },
                        completedAt = step.get("completed_at").asStringOrNull()?.let {
                            ZonedDateTime.parse(it).withZoneSameInstant(
                                ZoneId.systemDefault()
                            )
                        },
                        number = step.get("number").asLong,
                    )
                }
            )
        }
    }
}

fun JsonElement.asStringOrNull(): String? {
    return if (this.isJsonNull) {
        null
    } else {
        this.asString
    }
}