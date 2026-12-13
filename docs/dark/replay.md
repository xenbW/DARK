# DARK Replay review

Replay is an Android MVP on `feat/dark-replay`, based on the draft Music/Video lyrics review. It adds this calendar week, this calendar month and year-to-date rankings by listened time, real listening minutes, valid listening sessions, top ten tracks/artists/albums, track playback and user-initiated text sharing. The Statistics navigation entry opens Replay; Earlier history statistics retains the previous screen. The black and purple layout wraps period controls and limits content width for tablets. Device layout testing remains necessary.

## Recording contract

The existing visible history is not a reliable reconstruction of all listening. It records qualifying sessions at their end, has a configurable threshold, and contains imported entries with unknown listening time. Replay therefore starts a separate additive ledger, shows its start date, and does not backfill or add legacy events to its totals. Existing history, Home, playlists, favorites and lyrics remain intact.

Replay measures monotonic elapsed time while the primary player reports `isPlaying`, never stream position or track duration. Pauses and buffering do not accrue time. Seeking and changing speed cannot manufacture minutes; replaying a segment contributes only the additional actual elapsed time. It does not claim to measure physical speaker audibility. Podcast playback is excluded. Pause listening history and the existing reporting permission also pause Replay.

A valid listening session crosses 30 seconds of actual allowed playback. Short and incomplete sessions still contribute their real minutes. A session is not a completed song or a unique play. Explicit queue playback/repeat starts a new session. Music/Video replacement within the same queue entry retains the initial recording credits and one session. Service recreation or resuming after disabling history starts a new session; it does not infer unrecorded listening.

Minute buckets partition actual time across calendar boundaries. The UI uses the system time zone and locale week start. Changing the time zone reinterprets saved UTC buckets in that zone. Wall-clock changes affect bucket placement but cannot inflate monotonic total time. Session qualification is attributed to the period in which it crossed 30 seconds. Collaborations credit each distinct artist, so artist subtotals can overlap. Missing albums and genres are not invented. Rankings use available provider identifiers; recordings with different identifiers may remain separate.

## Persistence and limits

Room schema 68 adds three independent tables and a 67-to-68 migration on Android, desktop and iOS. No existing table or data is rewritten. Song metadata snapshots preserve ranking labels independently of library deletion and omit action tokens. Absolute cumulative snapshots are written transactionally and idempotently, so retries and older checkpoints cannot double time or regress a session. Failed writes are retried on subsequent checkpoints without stopping playback.

Checkpoints are nominally every five seconds and on playback/privacy transitions and service shutdown. Sudden process death, delayed scheduling or storage failure can lose the uncommitted tail. No missing time is fabricated. The record is local to the app database; Android update preserves it. Uninstalling or clearing app storage removes it. Legacy history deletion and statistics CSV controls do not manage the independent Replay ledger. Whole-database backup/restore includes Replay; validation accepts its tables only from schema 68 onward. A dedicated Replay reset and portable ledger export need a generation-safe design to prevent an active checkpoint restoring deleted data.

The annual selector is a data foundation, not a finished Wrapped. Past-period browsing, annual stories, image share cards, listening-hour charts, dedicated reset/export and broader provider identity reconciliation remain pending. The first version shares text through Android's chooser and has no social features or background upload. New strings follow the repository's English source catalog and Weblate translation policy.

## Verification

Backend regression tests cover actual elapsed time, pause/buffering and seek behavior, Music/Video continuity, repeat sessions, privacy, calendar buckets, qualification, metadata sanitization, collaborative credits, blocked content, idempotent writes, complete backup/restore, strict per-version backup validation and reopening the migrated database with existing lyrics/history/playlists intact. Full Android build, Lint, unit tests and signed install-over-175 run in GitHub Actions. No release or main merge is authorized by this review.

Actions initially failed before compilation resolving the unchanged Foojay 1.0.0 plugin. Plugin management now includes Aliyun's Gradle-plugin repository in addition to its existing public repository. Foojay marker POM and implementation JAR were byte-identical to the official portal; the JAR SHA-256 is `78b86a47dfdf7697c9bd15da78983fd80da7247d6e02fc106bdf07e0388b60a8`. Build logs retain Gradle resolution details for diagnosing future download failures. No plugin version or app dependency was changed.
