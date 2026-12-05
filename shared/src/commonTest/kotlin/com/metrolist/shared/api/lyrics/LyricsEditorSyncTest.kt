package com.metrolist.shared.api.lyrics

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class LyricsEditorSyncTest {
    @Test
    fun stampingAdvancesToNextVerseAndUndoRestoresItsSelection() {
        val editor = LyricsEditor("[00:01]First\n[00:04]Second\n[00:07]Third")
        val initial = editor.current
        editor.timestampAndAdvance(2_123)
        assertEquals(listOf(2_123L, 4_000L, 7_000L), LyricsUtils.parseLyrics(editor.current.json).map { it.time })
        assertEquals(editor.current.text.indexOf('\n') + 1, editor.current.selectionStart)
        editor.timestampAndAdvance(5_678)
        val stamped = editor.current
        assertEquals(listOf(2_123L, 5_678L, 7_000L), LyricsUtils.parseLyrics(stamped.json).map { it.time })
        editor.undo()
        editor.undo()
        assertEquals(initial, editor.current)
        editor.redo()
        editor.redo()
        assertEquals(stamped, editor.current)
    }

    @Test
    fun selectedAndWholeSongShiftHaveDifferentScopesAndLrcRoundTrips() {
        val editor = LyricsEditor("[00:01]First\n[00:04]Second")
        editor.shift(500)
        assertEquals(listOf(1_500L, 4_000L), LyricsUtils.parseLyrics(editor.current.json).map { it.time })
        editor.shift(-500, all = true)
        assertEquals(listOf(1_000L, 3_500L), LyricsUtils.parseLyrics(editor.current.json).map { it.time })
        val reopened = LyricsEditor(editor.current.json)
        assertEquals(editor.current.lrc, reopened.current.lrc)
        assertEquals("[00:01.00]First\n[00:03.50]Second", reopened.current.lrc)
        assertEquals(listOf(1_000L, 3_500L), LyricsUtils.parseLyrics(reopened.current.lrc).map { it.time })
    }

    @Test
    fun cachedRepeatedWordRepairKeepsUnknownFieldsAndCanBeEdited() {
        val raw = """{"version":2,"custom":{"keep":true},"lines":[
            {"startMs":1000,"text":"Verse","words":[{"text":"Verse","startMs":1000,"endMs":2000,"custom":"keep"}]},
            {"startMs":61000,"endMs":2000,"text":"Verse","words":[{"text":"Verse","startMs":1000,"endMs":2000,"custom":"keep"}]}
        ]}"""
        val editor = LyricsEditor(raw)
        assertTrue(editor.current.isValid)
        assertEquals(Json.parseToJsonElement(raw).jsonObject["custom"], editor.current.document["custom"])
        assertTrue(editor.current.json.contains("\"custom\": \"keep\""))
        val lines = LyricsUtils.parseLyrics(editor.current.json)
        assertEquals(listOf(1.0, 61.0), lines.map { it.words!!.first().startTime })
        editor.shift(500, all = true)
        assertEquals(listOf(1.5, 61.5), LyricsUtils.parseLyrics(editor.current.json).map { it.words!!.first().startTime })
        assertEquals(editor.current.lrc, LyricsEditor(editor.current.json).current.lrc)
    }
}
