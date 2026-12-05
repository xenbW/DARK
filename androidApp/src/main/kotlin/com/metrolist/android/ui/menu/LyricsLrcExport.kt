/*
 * Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.metrolist.android.ui.menu

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import com.metrolist.shared.generated.resources.Res
import com.metrolist.shared.generated.resources.export_failed
import com.metrolist.shared.generated.resources.export_saved
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.jetbrains.compose.resources.getString
import java.io.File

@Composable
internal fun rememberLyricsLrcExporter(songTitle: String): (String) -> Unit {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    // Save only the private temporary filename across picker recreation, never the whole lyrics in a Bundle.
    var pending by rememberSaveable { mutableStateOf<String?>(null) }
    var preparing by remember { mutableStateOf(false) }
    val launcher =
        rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/plain")) { uri ->
            val filename = pending
            scope.launch {
                val success =
                    withContext(Dispatchers.IO) {
                        val file = filename?.let { File(context.cacheDir, it) }
                        try {
                            uri != null && file != null &&
                                runCatching {
                                    requireNotNull(context.contentResolver.openOutputStream(uri)).use { output ->
                                        file.inputStream().use { it.copyTo(output) }
                                    }
                                }.isSuccess
                        } finally {
                            file?.delete()
                        }
                    }
                pending = null
                if (uri != null) {
                    Toast
                        .makeText(
                            context,
                            getString(if (success) Res.string.export_saved else Res.string.export_failed),
                            Toast.LENGTH_SHORT,
                        ).show()
                }
            }
        }
    return { lyrics ->
        if (pending == null && !preparing) {
            preparing = true
            scope.launch {
                val file =
                    withContext(Dispatchers.IO) {
                        runCatching {
                            val created = File.createTempFile("dark-lyrics-", ".lrc", context.cacheDir)
                            try {
                                created.writeText(lyrics)
                                created
                            } catch (failure: Exception) {
                                created.delete()
                                throw failure
                            }
                        }.getOrNull()
                    }
                preparing = false
                if (file == null) {
                    Toast.makeText(context, getString(Res.string.export_failed), Toast.LENGTH_SHORT).show()
                } else {
                    pending = file.name
                    val title = songTitle.replace(Regex("[\\\\/:*?\"<>|\\p{Cntrl}]"), "_").take(100)
                    launcher.launch("$title.lrc")
                }
            }
        }
    }
}
