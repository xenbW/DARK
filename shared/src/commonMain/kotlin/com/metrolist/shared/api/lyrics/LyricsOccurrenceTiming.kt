/*
 * Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.metrolist.shared.api.lyrics

import com.metrolist.shared.model.LyricsEntry
import com.metrolist.shared.model.MlxDocument
import com.metrolist.shared.model.WordTimestamp

private data class RepeatedWords(
    val text: String,
    val words: List<WordTimestamp>,
    val isBackground: Boolean,
)

/** Repeated LRC headers can share word cues that belong only to the first occurrence. */
internal fun MlxDocument.withRepeatedWordTimingAnchors(): MlxDocument {
    fun LyricsEntry.key() = words?.takeIf { it.isNotEmpty() }?.let { RepeatedWords(text, it, isBackground) }

    fun LyricsEntry.vocalWords() = words.orEmpty().filter { isBackground || !it.isBackground }

    val references = mutableMapOf<RepeatedWords, LyricsEntry>()
    for (line in lines) {
        val key = line.key() ?: continue
        val end = line.vocalWords().maxOfOrNull { it.endTime } ?: continue
        if (line.time >= 0 && line.time / 1000.0 < end && line.time < (references[key]?.time ?: Long.MAX_VALUE)) {
            references[key] = line
        }
    }
    var changed = false
    val anchored =
        lines.map { line ->
            val reference = line.key()?.let(references::get)
            val vocals = line.vocalWords()
            if (reference == null || line.time <= reference.time || vocals.isEmpty() ||
                vocals.any { it.endTime > line.time / 1000.0 }
            ) {
                line
            } else {
                val deltaMs = line.time - reference.time

                fun WordTimestamp.shifted() = copy(startTime = startTime + deltaMs / 1000.0, endTime = endTime + deltaMs / 1000.0)
                changed = true
                line.copy(
                    words = line.words?.map { it.shifted() },
                    romanizedWords =
                        if (line.romanizedWords == reference.romanizedWords) {
                            line.romanizedWords?.map { it.shifted() }
                        } else {
                            line.romanizedWords
                        },
                    endTime = line.endTime?.let { if (it in 0..line.time) it + deltaMs.coerceAtMost(Long.MAX_VALUE - it) else it },
                )
            }
        }
    return if (changed) copy(lines = anchored) else this
}
