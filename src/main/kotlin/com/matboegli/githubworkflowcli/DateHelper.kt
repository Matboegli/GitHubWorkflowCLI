package com.matboegli.githubworkflowcli

import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter

object DateHelper {
    private val formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")
    fun timestamp(zoneDateTime: ZonedDateTime = ZonedDateTime.now()): String = zoneDateTime.format(formatter)
}