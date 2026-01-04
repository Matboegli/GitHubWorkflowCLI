package com.matboegli.githubworkflowcli

import com.google.gson.JsonArray
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import com.matboegli.githubworkflowcli.model.FINISHED
import com.matboegli.githubworkflowcli.model.GitHubWorkflowRepository
import com.matboegli.githubworkflowcli.model.Parser
import com.matboegli.githubworkflowcli.model.Status
import java.io.File
import java.time.ZonedDateTime

data class JobState(
    val status: Status,
    val lastStartedStepNumber: Int,
    val lastCompletedStepNumber: Int
)

data class MonitorState(
    val lastCheckTime: ZonedDateTime,
    val runsIdStatus: Map<Long, Status>,
    val jobIdStatus: Map<Long, JobState>,
    val ownerRepositoryPair: Pair<String, String>,
)

class GithubWorkflowMonitor(
    private val repository: String,
    owner: String,
    token: String,
    private val pollingIntervalSeconds: Int,
) {
    private val stateFile = File(".gh-monitor-${owner}-${repository}.json")
    private var running = true
    private var state: MonitorState
    private val repositoryFetcher: GitHubWorkflowRepository = GitHubWorkflowRepository(repository, owner, token)
    private val lastSessionCheckTime: ZonedDateTime

    init {
        Runtime.getRuntime().addShutdownHook(Thread {
            println("\n Shutting down")
            running = false
            saveState(state.copy(lastCheckTime = ZonedDateTime.now()))
        })
        val currentState = loadState()
        state = currentState ?: MonitorState(
            lastCheckTime = ZonedDateTime.now(),
            runsIdStatus = emptyMap(),
            jobIdStatus = emptyMap(),
            ownerRepositoryPair = owner to repository
        )
        if (currentState == null) {
            println("[${DateHelper.timestamp()}] First run - monitoring new events only")
            lastSessionCheckTime = ZonedDateTime.now()
        } else {
            println("[${DateHelper.timestamp()}] Resuming from ${DateHelper.timestamp(zoneDateTime = state.lastCheckTime)}")
            lastSessionCheckTime = currentState.lastCheckTime
        }
    }

    /**
     * This starts the monitoring
     */
    fun monitor() {
        println("[${DateHelper.timestamp()}] Starting monitoring repository $repository")
        println("[${DateHelper.timestamp()}] Press Ctrl+C to stop")
        var errors = 0

        while (running) {
            try {
                val newState = checkWorkflows(state)
                saveState(newState)
                state = newState

                Thread.sleep(pollingIntervalSeconds * 1000L)
                errors = 0
            } catch (_: InterruptedException) {
                break
            } catch (e: Exception) {
                System.err.println("[${DateHelper.timestamp()}] ERROR: ${e.message}")
                System.err.println(e.stackTrace.joinToString("\n"))
                if (++errors >= 3) {
                    println("Shutting down because of repeated errors")
                    break
                } else {
                    Thread.sleep(pollingIntervalSeconds * 1000L)
                }
            }
        }

        println("[${DateHelper.timestamp()}] Stop monitoring repository $repository")
    }

    //Assuming that the number of workflows unmonitored is less than 30
    //Otherwise, need to use pagination for API calls
    private fun checkWorkflows(previousState: MonitorState): MonitorState {
        val runs = repositoryFetcher.getWorkflowRuns().filter { it.updatedAt.isAfter(lastSessionCheckTime) }

        val newRunsIdState = previousState.runsIdStatus.toMutableMap()
        val newJobsIdState = previousState.jobIdStatus.toMutableMap()
        val currentTime = ZonedDateTime.now()

        for (run in runs) {
            newRunsIdState[run.id] = run.status
            val jobs = repositoryFetcher.getJobs(runId = run.id)

            //Display "queued and then started" or only "started" once
            if (!previousState.runsIdStatus.containsKey(run.id) ||
                (previousState.runsIdStatus[run.id] != run.status && run.status == Status.IN_PROGRESS) ||
                (FINISHED.contains(run.status) && previousState.runsIdStatus[run.id] == null)
            ) {
                println(Parser.parseWorkflowRunLaunched(workflowRun = run))
            }

            for (job in jobs) {
                val previousJobState = previousState.jobIdStatus[job.id]
                val previousStatus = previousJobState?.status
                var lastStartedNumber = previousJobState?.lastStartedStepNumber ?: 0
                var lastCompletedNumber = previousJobState?.lastCompletedStepNumber ?: 0

                //Display the job in progress only once
                if ((job.status == Status.IN_PROGRESS && previousStatus != job.status) ||
                    (FINISHED.contains(job.status)) && previousStatus == null) {
                    println(Parser.parseJobLaunched(job, workflowName = run.name))
                }

                for ((index, step) in job.steps.withIndex()) {
                    //Pass the already completed steps
                    val stepNumber = index + 1

                    if (step.startedAt != null && step.completedAt == null && stepNumber > lastStartedNumber) {
                        println(
                            Parser.parseStepLaunched(
                                step,
                                index = index + 1,
                                total = job.steps.size,
                                jobName = job.name,
                                workflowRunName = run.name,
                                headBranch = job.headBranch,
                                headSha = job.headSha,
                            )
                        )
                        lastStartedNumber = stepNumber
                    }

                    if (step.completedAt != null && stepNumber > lastCompletedNumber) {
                        println(
                            Parser.parseStepFinished(
                                step,
                                index = index + 1,
                                total = job.steps.size,
                                jobName = job.name,
                                workflowRunName = run.name,
                                headBranch = job.headBranch,
                                headSha = job.headSha,
                            )
                        )
                        lastCompletedNumber = stepNumber
                    }
                }

                //Display the job finished only once
                if (previousStatus != job.status && FINISHED.contains(job.status)) {
                    println(Parser.parseJobFinished(job, workflowName = run.name))
                }

                newJobsIdState[job.id] = JobState(
                    status = job.status,
                    lastStartedStepNumber = lastStartedNumber,
                    lastCompletedStepNumber = lastCompletedNumber
                )
            }

            //Display the workflow finished only once
            if (previousState.runsIdStatus.containsKey(run.id) &&
                previousState.runsIdStatus[run.id] != run.status &&
                FINISHED.contains(run.status)
            ) {
                println(Parser.parseWorkflowRunFinished(workflowRun = run))
            }
        }

        return previousState.copy(
            lastCheckTime = currentTime,
            runsIdStatus = newRunsIdState,
            jobIdStatus = newJobsIdState,
        )
    }

    private fun loadState(): MonitorState? {
        if (!stateFile.exists()) return null

        return try {
            val json = JsonParser.parseString(stateFile.readText()).asJsonObject
            MonitorState(
                lastCheckTime = ZonedDateTime.parse(json.get("lastCheckTime").asString),
                runsIdStatus = json.getAsJsonArray("workflow_runs").associate {
                    val obj = it.asJsonObject
                    obj.get("id").asLong to Status.valueOf(obj.get("status").asString)
                },
                jobIdStatus = json.getAsJsonArray("jobs").associate {
                    val obj = it.asJsonObject
                    val numbersObj = obj.get("number").asJsonObject
                    obj.get("id").asLong to JobState(
                        status = Status.valueOf(obj.get("status").asString),
                        lastStartedStepNumber = numbersObj.get("started").asInt,
                        lastCompletedStepNumber = numbersObj.get("completed").asInt
                    )
                },
                ownerRepositoryPair = json.getAsJsonObject("ownerRepository").let {
                    it.get("owner").asString to it.get("repository").asString
                }
            )
        } catch (e: Exception) {
            println("[${DateHelper.timestamp()}] ERROR: Failed to load the previous state: ${e.message}")
            null
        }
    }

    private fun saveState(monitorState: MonitorState) {
        val json = JsonObject()
        json.addProperty("lastCheckTime", ZonedDateTime.now().toString())

        // Save workflow runs
        val arrayRuns = JsonArray()
        monitorState.runsIdStatus.forEach { (id, status) ->
            val innerJson = JsonObject()
            innerJson.addProperty("id", id)
            innerJson.addProperty("status", status.name)
            arrayRuns.add(innerJson)
        }
        json.add("workflow_runs", arrayRuns)

        // Save jobs
        val arrayJobs = JsonArray()
        monitorState.jobIdStatus.forEach { (id, jobState) ->
            val innerJson = JsonObject()
            innerJson.addProperty("id", id)
            innerJson.addProperty("status", jobState.status.name)

            val startedCompletedJson = JsonObject()
            startedCompletedJson.addProperty("started", jobState.lastStartedStepNumber)
            startedCompletedJson.addProperty("completed", jobState.lastCompletedStepNumber)
            innerJson.add("number", startedCompletedJson)

            arrayJobs.add(innerJson)
        }
        json.add("jobs", arrayJobs)

        // Save owner/repository info
        val ownerRepoJson = JsonObject()
        ownerRepoJson.addProperty("owner", monitorState.ownerRepositoryPair.first)
        ownerRepoJson.addProperty("repository", monitorState.ownerRepositoryPair.second)
        json.add("ownerRepository", ownerRepoJson)

        stateFile.writeText(json.toString())
    }
}