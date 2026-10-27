package com.despiertaya.app.data

import com.despiertaya.app.data.db.WakeRecordEntity
import com.despiertaya.app.stats.Outcome
import com.despiertaya.app.stats.Session
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

fun WakeRecordEntity.outcome(): Outcome = when {
    reRang -> Outcome.FAILED
    solvedAt != null && awakeCheckPassed == true -> Outcome.FIRST_TRY
    else -> Outcome.PENDING
}

fun WakeRecordEntity.localDate(zone: ZoneId = ZoneId.systemDefault()): LocalDate =
    Instant.ofEpochMilli(scheduledAt).atZone(zone).toLocalDate()

fun List<WakeRecordEntity>.toSessions(zone: ZoneId = ZoneId.systemDefault()): List<Session> =
    map { Session(it.localDate(zone), it.outcome()) }
