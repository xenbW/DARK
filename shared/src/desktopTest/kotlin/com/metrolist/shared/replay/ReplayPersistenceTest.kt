package com.metrolist.shared.replay

import com.metrolist.shared.backup.copyLegacyBackupTables
import com.metrolist.shared.backup.requireSupportedBackupDatabaseTables
import com.metrolist.shared.db.DATABASE_VERSION
import com.metrolist.shared.db.JdbcSQLiteDriver
import com.metrolist.shared.db.createHistoricalLibrary
import com.metrolist.shared.db.getDesktopDatabaseBuilder
import com.metrolist.shared.model.SongItem
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ReplayPersistenceTest {
    private val json = Json.encodeToString(SongItem("music", "Saved title", null, emptyList(), null))
    private val latest =
        ReplaySnapshot(
            ReplaySession("session", json, 50_000, 40_000, 80_000, 90_000),
            listOf(ReplayMinute("session", 0, 10_000), ReplayMinute("session", 60_000, 30_000)),
        )

    @Test
    fun migrationFromInstalledSchemaPreservesUserDataAndReplaySurvivesReopening() =
        runBlocking {
            val directory = Files.createTempDirectory("dark-replay")
            val file = directory.resolve("music.db").toFile()
            try {
                createHistoricalLibrary(file.path, 67, JdbcSQLiteDriver())
                val db = getDesktopDatabaseBuilder(file).build()
                try {
                    assertEquals(
                        "Keep my music",
                        db
                            .dao()
                            .song("song")
                            .first()
                            ?.song
                            ?.title,
                    )
                    assertEquals(
                        listOf("song"),
                        db
                            .dao()
                            .playlistSongs("playlist")
                            .first()
                            .map { it.song.id },
                    )
                    assertEquals(1, db.dao().eventCount().first())
                    val lyrics = requireNotNull(db.dao().cachedLyrics("song"))
                    assertEquals("[00:01]Saved source", lyrics.lyrics)
                    assertEquals(425, lyrics.offsetMs)
                    assertEquals("Saved translation", lyrics.translatedLyrics)
                    assertTrue(requireNotNull(db.dao().cachedLyrics("local")).let { it.isUserSelected || it.userLyrics != null })
                    val dao = db.replayDao()
                    dao.initialize(ReplayMetadata(sinceMs = 50_000))
                    dao.save(latest)
                    dao.save(latest)
                    dao.save(
                        latest.copy(
                            session = latest.session.copy(listenedMs = 10_000, qualifiedAtMs = null),
                            minutes = listOf(latest.minutes.first()),
                        ),
                    )
                    assertEquals(
                        40_000L,
                        dao
                            .period(0, 60_000)
                            .first()
                            .single()
                            .periodMs,
                    )
                    assertEquals(80_000L, dao.session("session")?.qualifiedAtMs)
                    assertEquals(
                        10_000L,
                        dao
                            .period(0, 0)
                            .first()
                            .single()
                            .periodMs,
                    )
                    assertEquals(
                        30_000L,
                        dao
                            .period(60_000, 60_000)
                            .first()
                            .single()
                            .periodMs,
                    )
                } finally {
                    db.close()
                }
                val reopened = getDesktopDatabaseBuilder(file).build()
                try {
                    reopened.replayDao().initialize(ReplayMetadata(sinceMs = 100_000))
                    assertEquals(
                        50_000L,
                        reopened
                            .replayDao()
                            .metadata()
                            .first()
                            ?.sinceMs,
                    )
                    assertEquals(
                        40_000L,
                        reopened
                            .replayDao()
                            .period(0, 60_000)
                            .first()
                            .single()
                            .periodMs,
                    )
                    assertEquals(json, reopened.replayDao().session("session")?.mediaJson)
                    assertEquals(1, reopened.dao().eventCount().first())
                } finally {
                    reopened.close()
                }
                JdbcSQLiteDriver().open(file.path).use { connection ->
                    connection.prepare("PRAGMA foreign_key_check").use { assertFalse(it.step()) }
                }
            } finally {
                directory.toFile().deleteRecursively()
            }
        }

    @Test
    fun backupRoundTripRetainsReplayAndRequiresTablesOnlyForVersion68() =
        runBlocking {
            val directory = Files.createTempDirectory("dark-replay-backup")
            val source = directory.resolve("source.db").toFile()
            val target = directory.resolve("target.db").toFile()
            try {
                createHistoricalLibrary(source.path, 67, JdbcSQLiteDriver())
                val original = getDesktopDatabaseBuilder(source).build()
                try {
                    original.replayDao().initialize(ReplayMetadata(sinceMs = 50_000))
                    original.replayDao().save(latest)
                } finally {
                    original.close()
                }
                JdbcSQLiteDriver().open(source.path).use { connection ->
                    val tables =
                        connection
                            .prepare(
                                "SELECT name FROM sqlite_master WHERE type = 'table' AND name NOT LIKE 'sqlite_%' AND name != 'room_master_table'",
                            ).use { statement ->
                                buildSet { while (statement.step()) add(statement.getText(0)) }
                            }
                    val replayTables = tables.filter { it.startsWith("dark_replay_") }.toSet()
                    assertEquals(3, replayTables.size)
                    requireSupportedBackupDatabaseTables(67, tables - replayTables)
                    requireSupportedBackupDatabaseTables(68, tables)
                    assertFailsWith<IllegalArgumentException> { requireSupportedBackupDatabaseTables(67, tables) }
                    replayTables.forEach { missing ->
                        assertFailsWith<IllegalArgumentException> { requireSupportedBackupDatabaseTables(68, tables - missing) }
                    }
                }
                val empty = getDesktopDatabaseBuilder(target).build()
                try {
                    empty.replayDao().metadata().first()
                } finally {
                    empty.close()
                }
                JdbcSQLiteDriver().open(target.path).use { copyLegacyBackupTables(it, source.path, DATABASE_VERSION) }
                val restored = getDesktopDatabaseBuilder(target).build()
                try {
                    assertEquals(
                        40_000L,
                        restored
                            .replayDao()
                            .period(0, 60_000)
                            .first()
                            .single()
                            .periodMs,
                    )
                    assertEquals(80_000L, restored.replayDao().session("session")?.qualifiedAtMs)
                    assertEquals(
                        50_000L,
                        restored
                            .replayDao()
                            .metadata()
                            .first()
                            ?.sinceMs,
                    )
                    assertEquals(1, restored.dao().eventCount().first())
                    assertEquals(
                        "Keep my music",
                        restored
                            .dao()
                            .song("song")
                            .first()
                            ?.song
                            ?.title,
                    )
                    assertEquals(425, restored.dao().cachedLyrics("song")?.offsetMs)
                } finally {
                    restored.close()
                }
            } finally {
                directory.toFile().deleteRecursively()
            }
        }
}
