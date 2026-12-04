package com.phoenixdev.babykickcounter.data

import com.phoenixdev.babykickcounter.data.db.SessionDao
import com.phoenixdev.babykickcounter.data.db.SessionEntity
import com.phoenixdev.babykickcounter.domain.CountSession
import com.phoenixdev.babykickcounter.domain.Feel
import com.phoenixdev.babykickcounter.domain.Outcome
import com.phoenixdev.babykickcounter.domain.Usual
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.time.Instant

class SessionRepository(private val dao: SessionDao) {

    private val writeLock = Mutex()

    suspend fun active(): CountSession? = dao.active()?.toDomain()

    fun observeActive(): Flow<CountSession?> = dao.observeActive().map { it?.toDomain() }

    fun observeFinished(): Flow<List<CountSession>> =
        dao.observeFinished().map { list -> list.map { it.toDomain() } }

    suspend fun finished(): List<CountSession> = dao.finished().map { it.toDomain() }

    fun observe(id: Long): Flow<CountSession?> = dao.observeById(id).map { it?.toDomain() }

    suspend fun byId(id: Long): CountSession? = dao.byId(id)?.toDomain()

    /** Persists a started session and its movements; returns its id. Writes are serialised. */
    suspend fun write(session: CountSession): Long = writeLock.withLock {
        val start = requireNotNull(session.startedAt) { "A session is stored from its first tap" }
        dao.write(
            SessionEntity(
                id = session.id,
                startedAt = start,
                endedAt = session.endedAt,
                pausedMs = session.pausedMs,
                pausedAt = session.pausedAt,
                target = session.target,
                outcome = session.outcome,
                feel = session.feel,
            ),
            session.movements,
        )
    }

    suspend fun setOutcome(id: Long, outcome: Outcome) = writeLock.withLock { dao.setOutcome(id, outcome) }

    suspend fun setFeel(id: Long, feel: Feel?) = writeLock.withLock { dao.setFeel(id, feel) }

    /** Marks any open session past its two-hour limit as timed out. Returns those it changed. */
    suspend fun timeOutStale(now: Instant): List<CountSession> {
        val changed = dao.allOpen().map { it.toDomain() }
            .filter { it.isTimedOut(now) }
            .map { it.timeOut(now) }
        changed.forEach { write(it) }
        return changed
    }

    companion object {
        /** Durations of completed counts, newest first, optionally leaving one session out. */
        fun completedDurations(sessions: List<CountSession>, excludeId: Long? = null): List<Long> =
            sessions.asSequence()
                .filter { it.outcome == Outcome.COMPLETED && it.id != excludeId }
                .sortedByDescending { it.startedAt }
                .mapNotNull { it.durationMs }
                .toList()

        fun usual(sessions: List<CountSession>, excludeId: Long? = null): Long? =
            Usual.of(completedDurations(sessions, excludeId))
    }
}
