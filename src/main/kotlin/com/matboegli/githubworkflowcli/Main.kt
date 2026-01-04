package com.matboegli.githubworkflowcli

import kotlin.system.exitProcess

fun main(args: Array<String>) {
    if (args.size < 2) {
        printHelp()
        exitProcess(1)
    }

    val repoUrl = args[0]
    val token = args[1]
    val pollingInterval = args.getOrNull(2)?.toIntOrNull() ?: 10

    val urlSplit = repoUrl.split("/")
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
    println("You are wrong")
}