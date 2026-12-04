package com.phoenixdev.babykickcounter.data.db

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Relation
import com.phoenixdev.babykickcounter.domain.CountSession
import com.phoenixdev.babykickcounter.domain.Feel
import com.phoenixdev.babykickcounter.domain.Outcome
import com.phoenixdev.babykickcounter.domain.TARGET_MOVEMENTS
import java.time.Instant

@Entity(tableName = "sessions", indices = [Index("outcome"), Index("startedAt")])
data class SessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val startedAt: Instant,
    val endedAt: Instant?,
    val pausedMs: Long = 0,
    val pausedAt: Instant? = null,
    val target: Int = TARGET_MOVEMENTS,
    val outcome: Outcome,
    val feel: Feel? = null,
    val note: String? = null,
)

@Entity(
    tableName = "movements",
    foreignKeys = [
        ForeignKey(
            entity = SessionEntity::class,
            parentColumns = ["id"],
            childColumns = ["sessionId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("sessionId")],
)
data class MovementEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val sessionId: Long,
    val at: Instant,
)

data class SessionWithMovements(
    @Embedded val session: SessionEntity,
    @Relation(parentColumn = "id", entityColumn = "sessionId")
    val movements: List<MovementEntity>,
) {
    fun toDomain() = CountSession(
        id = session.id,
        startedAt = session.startedAt,
        endedAt = session.endedAt,
        pausedMs = session.pausedMs,
        pausedAt = session.pausedAt,
        target = session.target,
        outcome = session.outcome,
        feel = session.feel,
        movements = movements.map { it.at }.sorted(),
    )
}
