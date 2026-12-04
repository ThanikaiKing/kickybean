package com.phoenixdev.babykickcounter.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.phoenixdev.babykickcounter.domain.Feel
import com.phoenixdev.babykickcounter.domain.Outcome
import kotlinx.coroutines.flow.Flow

@Dao
interface SessionDao {
    @Insert suspend fun insertSession(session: SessionEntity): Long

    @Update suspend fun updateSession(session: SessionEntity)

    @Insert suspend fun insertMovements(movements: List<MovementEntity>)

    @Query("DELETE FROM movements WHERE sessionId = :sessionId")
    suspend fun deleteMovements(sessionId: Long)

    /** Writes the whole session and its (at most ten) movements in one transaction. */
    @Transaction
    suspend fun write(session: SessionEntity, movementTimes: List<java.time.Instant>): Long {
        val id = if (session.id == 0L) insertSession(session) else session.id.also { updateSession(session) }
        deleteMovements(id)
        insertMovements(movementTimes.map { MovementEntity(sessionId = id, at = it) })
        return id
    }

    @Transaction
    @Query("SELECT * FROM sessions WHERE outcome = 'IN_PROGRESS' ORDER BY startedAt DESC LIMIT 1")
    suspend fun active(): SessionWithMovements?

    @Transaction
    @Query("SELECT * FROM sessions WHERE outcome = 'IN_PROGRESS' ORDER BY startedAt DESC LIMIT 1")
    fun observeActive(): Flow<SessionWithMovements?>

    @Transaction
    @Query("SELECT * FROM sessions WHERE outcome = 'IN_PROGRESS'")
    suspend fun allOpen(): List<SessionWithMovements>

    @Transaction
    @Query("SELECT * FROM sessions WHERE id = :id")
    suspend fun byId(id: Long): SessionWithMovements?

    @Transaction
    @Query("SELECT * FROM sessions WHERE id = :id")
    fun observeById(id: Long): Flow<SessionWithMovements?>

    /** Finished counts: completed tens and two-hour timeouts, newest first. */
    @Transaction
    @Query("SELECT * FROM sessions WHERE outcome IN ('COMPLETED', 'TIMED_OUT') ORDER BY startedAt DESC")
    fun observeFinished(): Flow<List<SessionWithMovements>>

    @Transaction
    @Query("SELECT * FROM sessions WHERE outcome IN ('COMPLETED', 'TIMED_OUT') ORDER BY startedAt DESC")
    suspend fun finished(): List<SessionWithMovements>

    @Query("UPDATE sessions SET outcome = :outcome WHERE id = :id")
    suspend fun setOutcome(id: Long, outcome: Outcome)

    @Query("UPDATE sessions SET feel = :feel WHERE id = :id")
    suspend fun setFeel(id: Long, feel: Feel?)
}
