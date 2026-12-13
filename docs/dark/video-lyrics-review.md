# Music and video lyric timelines

This review follows [the reproducible positions report](https://github.com/xenbW/DARK/pull/1#issuecomment-7632864736) on a Galaxy S24 Ultra with review 172. Music synchronized, Video did not, and returning to Music restored synchronization. The recording IDs, source files and trace were not provided. Do not infer a particular MV intro or claim that this explains every earlier lyric incident.

## Code paths corrected

Raw lyrics are requested for the queued recording. Opening its Video viewer must not turn the music ID into a video-context request. Video lookup requires a resolved counterpart ID; an unresolved ID must not silently reuse the music ID.

A protected legacy cache entry can remain useful offline without proving that its times belong to a video. Video-specific lookup excludes such generic automatic cache candidates without deleting them. Explicit local video corrections remain available under their video ID.

Empty or partial counterpart maps must not certify the original studio timestamps or clamp unmapped vocals into a different verse. A map is used only when it covers the lyric boundaries and words. Video-ID sources take precedence for a native video, even if the document differs only in fetch metadata. Comparing raw document strings cannot establish that a timeline belongs to a recording. A new native-ID switch test observed a video word moving from 20 to 25 seconds when the counterpart map was applied twice. For a separate studio source, video-ID lines can take precedence over richer studio words when no valid counterpart map exists. Transcript alignment retains its existing confidence threshold.

Adapted timing is associated with the exact video ID. A generation check prevents a result for a superseded mode request from publishing after another switch. Music return restores the original raw document; highlights remain disabled during the restoration transition. Offset publication also checks the target ID.

## Presentation and stored data

Without a validated timeline for the active video, the full lyric view shows plain text and a short explanation. Word animation, line following, timed lyric seeks and compact captions are disabled for that presentation. The UI does not clear or rewrite the original line/word timestamps, offsets, translations or local corrections. A music-local edit remains a music-local edit; it is not automatically remapped into an MV.

The original editor/export sources remain intact. The fallback is not a fabricated synchronization fix and does not apply a fixed song offset. A native video's local correction or selected video-specific source retains its own timeline rather than acquiring the studio counterpart map. A generic protected/selected flag alone does not verify a video timeline.

## Verification

New checks cover music/video/music with separate saved offsets, loading while the Video viewer is already open, empty and partial maps, video-ID lines versus studio words, repeated switches with saved word corrections, recording-ID binding, legacy cache exclusion and local video corrections. Existing file-backed Room reopen checks, late-result cancellation and native-video selection checks remain in the suite. Test results must be recorded after execution; these fixtures are not the actual positions recording.

Bounded local events include mode, queued and counterpart IDs, adapted lyric ID, source labels, position, duration and availability of synchronization. They contain no new stream URLs or lyric text and are not automatically uploaded.

The signed review must include the personalized Home from draft PR #2 and the persistence checks from draft PR #1. Actions uses the existing original keystore secret and pinned certificate. The upgrade baseline is the owner's installed review 172, obtained from run 47440571081 and pinned by APK SHA-256. No package change, database migration, new key, main merge or release publication is part of this change.

## Device follow-up

Compare the same passage in Music, Video and Music again, including a seek and pause/resume. In Video, either timing is verified for that recording or the text-only explanation appears. Reopen the song and DARK to check the saved musical correction and both offsets. Export the event log after a mismatch; a valid source identity does not guarantee that a remote provider's actual lyric file is accurate. Physical Samsung confirmation remains required.

## Samsung follow-up

The user confirmed in PR #1 comment 7662423593 that positions by Ariana Grande now stays synchronized, including word karaoke, after Music/Video switches in the review build. This confirms that device case only; it does not establish that every recording or saved correction is verified. Replay branches from that reviewed fix and does not change the lyrics engine.
