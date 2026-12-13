/*
 * DARK, based on the Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */
package com.metrolist.shared.replay

import androidx.room3.Dao
import androidx.room3.Embedded
import androidx.room3.Entity
import androidx.room3.ForeignKey
import androidx.room3.Index
import androidx.room3.Insert
import androidx.room3.OnConflictStrategy
import androidx.room3.PrimaryKey
import androidx.room3.Query
import androidx.room3.Transaction
import androidx.room3.Upsert
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "dark_replay_session")
data class ReplaySession(
    @PrimaryKey val id: String,
    val mediaJson: String,
    val startedAtMs: Long,
    val listenedMs: Long,
    val qualifiedAtMs: Long?,
    val updatedAtMs: Long,
)

@Entity(
    tableName = "dark_replay_minute",
    primaryKeys = ["sessionId", "minuteStartMs"],
    foreignKeys = [
        ForeignKey(
            entity = ReplaySession::class,
            parentColumns = ["id"],
            childColumns = ["sessionId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("minuteStartMs")],
)
data class ReplayMinute(
    val sessionId: String,
    val minuteStartMs: Long,
    val listenedMs: Long,
)

@Entity(tableName = "dark_replay_metadata")
data class ReplayMetadata(
    @PrimaryKey val id: Int = 1,
    val sinceMs: Long,
)

data class ReplayPeriodSession(
    @Embedded val session: ReplaySession,
    val periodMs: Long,
)

data class ReplaySnapshot(
    val session: ReplaySession,
    val minutes: List<ReplayMinute>,
)

@Dao
interface ReplayDao {
    @Upsert
    suspend fun upsertSession(value: ReplaySession)

    @Upsert
    suspend fun upsertMinutes(values: List<ReplayMinute>)

    @Query("SELECT * FROM dark_replay_session WHERE id = :id")
    suspend fun session(id: String): ReplaySession?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun initialize(value: ReplayMetadata)

    @Query("SELECT * FROM dark_replay_metadata WHERE id = 1")
    fun metadata(): Flow<ReplayMetadata?>

    @Query(
        "SELECT s.*, SUM(b.listenedMs) AS periodMs FROM dark_replay_session s JOIN dark_replay_minute b ON b.sessionId = s.id WHERE b.minuteStartMs >= :sinceMinute AND b.minuteStartMs <= :untilMinute GROUP BY s.id",
    )
    fun period(
        sinceMinute: Long,
        untilMinute: Long,
    ): Flow<List<ReplayPeriodSession>>

    @Transaction
    suspend fun save(value: ReplaySnapshot) {
        require(value.session.listenedMs >= 0 && value.minutes.all { it.listenedMs >= 0 && it.sessionId == value.session.id })
        require(value.minutes.sumOf { it.listenedMs } == value.session.listenedMs)
        val previous = session(value.session.id)
        if (previous != null && previous.listenedMs > value.session.listenedMs) return
        upsertSession(value.session.copy(qualifiedAtMs = previous?.qualifiedAtMs ?: value.session.qualifiedAtMs))
        upsertMinutes(value.minutes)
    }
}
