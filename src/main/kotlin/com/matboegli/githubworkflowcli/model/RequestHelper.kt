package com.matboegli.githubworkflowcli.model

import com.google.gson.JsonObject
import com.google.gson.JsonParser
import java.net.URI
import javax.net.ssl.HttpsURLConnection

object RequestHelper {
    private const val API_VERSION = "2022-11-28"

    fun makeRequest(urlString: String, token: String): JsonObject {
        val url = URI.create(urlString).toURL()
        val connection = url.openConnection() as HttpsURLConnection
        connection.requestMethod = "GET"
        connection.setRequestProperty("Authorization", "Bearer $token")
        connection.setRequestProperty("Accept", "application/vnd.github.v3+json")
        connection.setRequestProperty("X-GitHub-Api-Version", API_VERSION)

        val responseCode = connection.responseCode
        if (responseCode != HttpsURLConnection.HTTP_OK) {
            throw RuntimeException("API request failed: $responseCode")
        }

        val response = connection.getInputStream().bufferedReader().readText()
        return JsonParser.parseString(response).asJsonObject
    }
}
