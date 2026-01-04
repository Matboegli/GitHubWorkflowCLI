package com.matboegli.githubworkflowcli

import kotlin.system.exitProcess

fun main(args: Array<String>) {
    if (args.size !in 2..3) {
        printHelp()
        exitProcess(1)
    }

    val repoUrl = args[0]
    val token = args[1]
    val pollingInterval = args.getOrNull(2)?.toIntOrNull() ?: 10

    val urlSplit = repoUrl.split("/").filter {
        !it.contains("https")
                && !it.contains("github.com") && it.isNotBlank()
    }
    //at least have something like *github.com/owner/repository
    if (urlSplit.size < 3) {
        printHelp()
        exitProcess(1)
    }

    val repoName = urlSplit.last()
    val owner = urlSplit[urlSplit.lastIndex - 1]
    val monitor = GithubWorkflowMonitor(
        repository = repoName,
        owner = owner,
        token = token,
        pollingIntervalSeconds = pollingInterval
    )

    monitor.monitor()
}

private fun printHelp() {
    println(
        """
        Github Workflow CLI
        
        Usage:
          github-workflow-cli <repository_url> <github_token> [polling_interval_seconds]
        
        Arguments:
          repository_url              URL of the GitHub repository
                                      Example: https://github.com/owner/repository
          
          github_token                GitHub personal access token with workflow read permissions
          
          polling_interval_seconds    Optional. Interval in seconds between workflow status checks
                                      Default: 10
        
        Examples:
          github-workflow-cli https://github.com/octocat/hello-world ghp_xxxxxxxxxxxx
          github-workflow-cli https://github.com/octocat/hello-world ghp_xxxxxxxxxxxx 30
        
        Exit codes:
          0  Success
          1  Invalid arguments or configuration error
        """.trimIndent()
    )
}