# DARK playback and lyrics review

This work continues draft PR #1 from commit `6c5e8c9`. The owner installed its review APK, versionCode 168, over the original installation without losing data. That confirms installation compatibility on that device, not resolution of the playback or lyrics incidents.

## Galaxy S24 Ultra feedback on review 172

The owner installed review 172 over the previous installation without uninstalling. On December 5, they reported:

| Recording | Observed behavior in the tested passage |
| --- | --- |
| Heaven Tonight, HIM | Synchronized without adjustments |
| Boyfriend, Dove Cameron | Initially late; after Mark start, following lines matched during the tested passage |
| Superstar, A2O Soul | Synchronized without adjustments |
| Dancing in the Dark, A2O Soul | Initially late; after Mark start, lines and individual words matched |
| PERO NO TE ENAMORES, Fuerza Regida | Synchronized without adjustments |

These are device observations, not full-song test results. Recovery of those particular manual edits after reopening remains unverified. Mark start changes the selected verse and its internal word timings; this observation is not evidence that all verses received a global shift. The editor's explicit global-shift action remains separate.

No spontaneous pause was observed during the reported Echo Dot test. Test duration and active route details were not recorded, and the Xiaomi speaker was unavailable. No new failure log exists. Keep the pause investigation open until further route combinations and longer listening have been checked; do not attribute it to Bluetooth or declare it resolved.

The personal Home sections appeared in the requested order. Artwork, title consistency and Spanish localization need further review. Existing favorites, playlists, history and lyric corrections must remain intact during that work.

## Reported cases and evidence

| Recording | Owner's observation | Verification still required |
| --- | --- | --- |
| Boyfriend, Dove Cameron (`Ryg4YV4LmtY`) | Original lyrics worked previously; now jump ahead around 24 seconds, including with the review APK | Selected source, original/cached MLX and playback trace |
| Superstar, A2O Soul | Previously synchronized; now ahead | Recording ID, source document and trace |
| Dancing in the Dark, A2O Soul | An English line appeared during a Korean passage; changing provider did not resolve drift | Recording ID, source document and trace |
| MOOO!, Doja Cat | Lyrics synchronized; playback stopped around 19 seconds, repeated Play did not recover, seeking from lyrics recovered | Terminal state, stream error, suppression reason and command trace |
| Get Into It (Yuh), Doja Cat | Lyrics synchronized | Comparison trace under the same settings |

No recording-specific time adjustment is included. No provider change or server-side lyric revision has been established. The current public LRCLIB results cannot establish what a device downloaded previously. Original files and manual corrections must be retained.

## Version comparison

Comparing `v0.1.0-alpha` with `v0.2.1-alpha` shows no changes under Android playback or shared lyric parsing. The lyric-view changes select DARK's white text palette. `gradle.properties` is unchanged between these tags. This does not prove that runtime behavior, cached data or remote responses remained identical. It does mean that a new playback-clock calculation in those DARK releases has not been demonstrated.

The inherited native player publishes `max(minimumPositionMs, exo.currentPosition)` and assigns that result back to the minimum on every read. A temporary high native position can therefore become a permanent lower bound even after Media3 corrects its position. Reproduction tests use the native player's position changes, not edited lyric files. Preparation and recovery still need their original floor to reject stale positions below the committed target. Routine clock reads must not raise it. The existing recovery test remains unchanged, and explicit user seeks still replace that floor.

The inherited timeline also combines primary and romanized word boundaries, although its main vocal ranges already prefer original words. A stale auxiliary interval can consequently move the active original verse. Regression tests compare the same primary lyrics with and without auxiliary timings and retain the fallback for documents whose only word timings are romanized.

## Play and seek

The app's toggle chooses Pause from playback intent, including terminal IDLE/ENDED states in which the UI shows Play. Resume then calls native `play()` without preparing idle retained media or repositioning ended media. Seeking takes another route, updates the source position and cancels crossfade in the service. These are distinct mechanisms; their presence does not establish which one caused MOOO!'s incident.

The review adds explicit recovery for user Play in terminal states and preserves paused and buffering behavior. Normal audio-focus loss, microphone interruptions, route-loss pauses and explicit Pause must not become automatic resume triggers. Bluetooth remains one possible input, not an assumed cause.

## Reproduced checks

Before the clock and timeline changes, two native-clock tests and one primary-versus-romanization test failed. A native sequence of 21 s, 90 s, 24 s still published 90 s. Primary intervals 21–23 s and 24–26 s became 1–99 s when auxiliary timings were added. After correction, the local Android playback unit suite passed 99 tests and the shared lyrics/home suite passed 357 tests. The existing repeated-recovery protection was retained. These are synthetic and native API reproductions, not recordings of the reported songs.

Review 172 passed 4,039 tests with one external-service check skipped, compilation, Android Lint and formatting. Lint retained the baseline's 36 warnings and one hint. API 35 accepted an update from review 168 to 172 and retained a private data probe. This install check does not verify the owner's actual edited lyrics or physical audio routing.

`UserLyricsTimingReopenTest` exercises a file-backed Room database across separate database instances. It covers stamped primary and auxiliary words, repeated verses, immediate editor flush before scope cancellation, global and selected-line shifts, offsets, local priority in audio/video lookup, explicit provider switching and recovery of the stashed User version. Its results must be reported separately from Samsung verification.

On December 5, the targeted desktop run passed all 34 editor, local-lyrics and clock checks, including both new reopen tests. Its 78 embedded-server checks also passed. This follow-up changes tests and evidence only; it does not modify playback, stored data or the notification UI. Review 172 remains the installed functional reference.

## Device persistence check still required

For Boyfriend and Dancing in the Dark, note a corrected verse and its time, leave the editor normally, play another song and return. Confirm both line and word timing. Then pause, close and reopen DARK and repeat without clearing storage or reinstalling. Export the corrected MLX before any reset. If a different provider is deliberately selected, DARK stashes the local fork; choose User to recover it. That explicit switch must not be mistaken for automatic loss of corrections.

## Local diagnostics and regression checks

Bounded playback events identify system media commands and their controller package, native state, playback intent, suppression reason, audio mode, stream errors and route diagnostics. Lyric line-change events add sampled/native and lyric positions, song/global offsets, provider, retiming state, speed and active line. Lyric text and authentication credentials are not added to these events. Events stay in the existing local diagnostic mechanism; they are not uploaded automatically.

For device verification, export the playback event log soon after a pause or early lyric line and note the song, visible player position and whether the voice matches that line. Compare affected and working recordings with the same settings. Keep the original MLX before editing or restoring anything. A passing synthetic regression test is not confirmation that all five device cases are fixed.

## Remaining work

The personal-home change is reviewed separately and consumes the existing history and saved playlists, rather than resetting them or creating a second history database. Recent album cards derive from played tracks. Accurate recently played playlist ordering needs collection-origin playback records; modification dates must not be presented as listening dates.

Player and lyric presentation polish, annual DARK Wrapped, durable partial-session recording, collection context, reliable genre coverage, share cards, provider boundaries and physical Samsung widget/lock-screen/notification verification remain part of the roadmap. Existing monthly/history statistics and playback checkpoints are the starting point. Shared changes also require macOS/Xcode verification before claiming iOS support.

All review APKs must retain package `io.github.xenbw.dark.debug`, the original signing certificate and increasing Actions versionCode. No release tag, main merge, data reset or new signing certificate is authorized.
