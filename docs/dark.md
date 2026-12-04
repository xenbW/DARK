# DARK for Android

DARK is a personal-use fork of Metrolist. The original Metrolist copyright notices, contributor credits, community links and [GPLv3 license](../LICENSE) are retained. The Android About screen displays DARK while retaining the original project's credits.

## Android identity and appearance

The Android application ID is `io.github.xenbw.dark`; debug builds use `io.github.xenbw.dark.debug`. Android namespaces and source packages remain unchanged. Providers derive their authorities from the application ID, and launcher shortcuts and widget actions use the DARK action prefix. DARK can therefore be installed alongside Metrolist with separate application data.

Android uses a fixed black background, white primary text and neutral gray secondary roles, including at startup in either system theme. Wallpaper and artwork colors no longer recolor the base application theme. Existing appearance preferences remain stored; light mode and base theme color selections do not override this phase's fixed DARK palette. The player uses a black background, a large square cover with a subtle extracted-color border and shadow, compact icon controls and the existing wavy progress renderer. Wave animation follows the existing playback, visibility and reduced-motion rules; it does not analyze audio or require microphone access. Phone portrait/landscape and tablet layouts share these controls. Fullscreen artwork and animated canvas preferences remain stored, but DARK uses the static cover layout. Synchronized lyrics retain their existing presentation.

The default launcher icon is an independent monochrome D, including Android themed icons. GPL notices and original contributor credits are retained. Shared application names for desktop and iOS remain Metrolist. The Android name uses the non-translatable `dark_app_name` entry in the shared resource catalog.

## Android corrections in v0.2.1-alpha

The full player explicitly sets white skip icons on discreet gray surfaces, with visible gray disabled controls. DARK uses white active lyrics text regardless of the artwork hint or accent preference, retaining the existing contrast scrim, timing, word highlighting and scroll logic.

A physical swipe to the right on a song queues it with the existing Play next operation. This is available in Android search, library, albums and playlists without enabling the legacy swipe preference. The existing horizontal touch-slop detector and 64 dp commit threshold are retained; vertical drags remain available to the scrolling list. RTL layouts use the same physical direction. The action reveals the Play next icon, provides haptic feedback and shows the localized Queued confirmation. Selection, playlist reordering and guest playback restrictions still disable the gesture. Left swipes retain their existing preferences and playlist-removal behavior.

## Build

Follow [development.md](development.md) for Temurin 25, Android SDK 37.1 and native toolchains. Run:

```sh
./gradlew :androidApp:assembleDebug --no-scan
adb install -r androidApp/build/outputs/apk/debug/androidApp-debug.apk
```

Debug signing is for local testing. Release signing retains the existing environment-based configuration. The DARK distribution workflow below overrides version metadata for alpha APKs. The inherited Metrolist stable/nightly workflows remain unchanged. DARK's Android updater queries only `xenbW/DARK` releases and requires the exact `DARK-<tag>.apk` asset from that repository. Old Metrolist update caches are discarded, including offline. Alpha installations receive newer DARK prereleases; stable installations only receive stable versions.

Use the [Android checks](checks.md#platform-checks) and verify startup, navigation, playback, search, library, recommendations and system media controls on a device. Phone/tablet layouts, landscape, Samsung media controls and playback behavior require device verification; a successful APK build alone does not establish those results.

## GitHub Actions distribution

`.github/workflows/dark-android-alpha.yml` builds and tests pushes to `fix/dark-lyrics-timing`. `.github/dark-alpha-tag.txt` selects the next prerelease version. These pushes do not publish a release. The workflow uses GitHub-hosted Ubuntu runners, Temurin 25 and pinned Android toolchains; it does not merge or push to `main`.

The build runs `assembleDebug`, Android lint, Android/common-source ktlint, all Android unit tests and shared Android host tests. It verifies the signing certificate, APK package, label and version. A separate API 35 emulator job downloads the installed review APK, versionCode 168, from verified run 47383320152, checks its pinned SHA-256, installs it, writes a private data probe and installs the new APK with `adb install -r`. The prior artifact expires on 2027-01-03; update this pinned baseline to a verified retained build before that date. An expired baseline must fail verification rather than silently test another version. It then verifies that the data survived. This checks Android's signature/version compatibility and data retention; it does not establish visual behavior or Samsung-specific integration.

Publication requires the owner's explicit approval. The lyrics correction branch produces review artifacts only and keeps the existing version name. Do not publish those artifacts over v0.2.1-alpha. After approval, select a new version, verify its build and publish that exact tested commit without rebuilding:

```sh
git tag dark-release-vX.Y.Z-alpha <tested-commit>
git push origin dark-release-vX.Y.Z-alpha
```

The internal `dark-release-` tag triggers publication to the corresponding prerelease. The publication job uses `contents: write` and `actions: read`, finds a successful DARK build at that exact commit, requires a successful emulator upgrade job, and downloads that run's immutable artifact. It checks the artifact's source/version metadata and SHA-256 before uploading. It keeps the release in draft until a download of the uploaded APK matches the tested file. Attachments include the APK, SHA-256 and build JSON. Artifacts remain available for 30 days; if they expire, run a new verified build before publishing.

While the workflow exists only on a development branch, GitHub may not offer its manual dispatch button. Branch pushes and rerunning an existing run remain available. Never publish a release from a failed or unfinished verification run.

### Signing continuity

Create a repository Actions secret named `DARK_DEBUG_KEYSTORE_BASE64` containing the base64 encoding of the original DARK debug keystore. The original key is already configured in the encrypted repository secret with the owner's authorization. Do not generate a replacement or assume a local copy exists. Never commit the keystore or attach it to a release. The workflow restores it only on the build runner, excludes Gradle configuration caching and removes the file at the end of the job.

The pinned public certificate SHA-256 is:

```text
cf35916b8688602f910bf579cc1170389d8e463832cc994523300fd313196469
```

The workflow restores the keystore under `RUNNER_TEMP` and passes its explicit path to Gradle with `-PdarkDebugKeystore`. It does not depend on the runner's default Android debug keystore location. The workflow fails before compiling if the secret is missing, invalid or signed by a different certificate. Keep a secure backup of the original keystore: losing it prevents updates to installations signed with that key. This remains a debug testing channel, not production release signing. The package stays `io.github.xenbw.dark.debug`; switching to the release package or a new key creates a separate installation or requires an explicit migration plan.

### Future updates and versions

For another prerelease, update `.github/dark-alpha-tag.txt`, push and wait for every verification job to pass before pushing the matching internal publication tag. Internal `versionName` comes from the file and `versionCode` is `154 + github.run_number`, exceeding the installed v0.2.1-alpha code of 164 from subsequent runs. Keep the workflow filename and its run-number sequence stable. Reruns retain their versionCode. Publishing reuses the verified build's code, not the publication run number.

Gradle accepts `-PdarkVersionCode` for CI without changing the normal local value 154. The workflow also passes `-PappVersion`, leaving the shared version property untouched. Existing release tags are not moved: release notes and the build JSON link to the actual source commit and Actions run. The previous pre-release tag can therefore still identify the first phase's original commit; the notes identify the revision compiled by Actions.

### Repository setup and recovery

In GitHub, open **Settings → Actions → General** and enable Actions for this repository if disabled. Allow the pinned actions used by the workflow. The publication job requests `contents: write`; repository or organization policy must allow that permission. An Actions secret administrator must add `DARK_DEBUG_KEYSTORE_BASE64` in **Settings → Secrets and variables → Actions** after authorizing transfer of the original key.

If a run stops at "Restore original DARK signing key", configure the secret and rerun the failed jobs from the Actions page. If only publication fails, rerun the publication tag workflow while the verified build artifact is retained. Inspect the exact failed step rather than assuming a successful build implies publication. Never replace an APK with an unverified or differently signed file.

## Lyrics synchronization investigation

The `fix/dark-lyrics-timing` branch targets synchronization and the editor. It does not redesign the player or introduce Wrapped. The two new playback regression fixtures failed against the unmodified v0.2.1-alpha source. Their synthetic timelines reproduce an opening verse at 21 seconds followed by an incorrect later chorus at 24 seconds. No provider lyrics are committed in these fixtures.

Repeated enhanced LRC headers and legacy word rows previously reused the first occurrence's word timestamps for later occurrences. The rendering timeline considers both line and word times, so those future occurrences could become active early. Parsing now anchors reused word cues to the corresponding repeated header. The same normalization handles already cached MLX JSON on read. It preserves independent timings, overlapping vocals, translations and already aligned romanization. It does not clear caches, apply an arbitrary offset or rewrite the database. The editor normalizes those identifiable repeated cues while preserving unknown JSON fields.

Timed user corrections are excluded from automatic music-video retiming. Previously only manually selected video songs were protected, leaving custom studio lyrics exposed when toggling video mode.

The exact source/version of the reported Dove Cameron recording has not yet been confirmed. LRCLIB search returned several recordings with different durations and starting cues; selecting a different recording can legitimately require different lyrics. BetterLyrics' public endpoint returned HTTP 401 during this investigation. These findings do not establish the actual source of the installed song's failure. The v0.2.0-alpha to v0.2.1-alpha diff changes lyric colors, not timestamp parsing or the playback clock.

### Editor and recovery

The editor's scope chips explicitly choose selected rows or every line for the existing 500 ms adjustments. A separate signed millisecond input shifts the entire song. Shifts retain relative word timing and clamp at zero. Changing a timestamp in the text or stamping playback time affects one verse. Stamp-and-next selects the next verse for consecutive marking during playback, and playback can be paused or resumed without closing the editor. Playback stamping is disabled if another song becomes current.

Undo/redo, automatic draft recovery, last-valid-document recovery and restore-original confirmation remain in place. The existing Room user-lyrics fields remain unchanged, including stored offsets and stashed custom versions; no schema migration or preference reset is introduced. LRC export provides portable line timestamps; MLX export and the internal autosave retain word timing, source metadata, translations and romanization. On Android, Save LRC file uses the system document picker with no broad storage permission. Only a private temporary filename is saved across picker recreation.

### Verification before approval

Run the synchronization, parser, editor, autosave, repository and playback-clock tests, Android host/unit tests, lint and the APK build. The workflow also runs the desktop lyrics tests to cover the video-mode regression. The API 35 upgrade check verifies the original signing certificate through Android's package installer and checks a retained private file. It does not prove that every real user database migrates correctly or establish physical Samsung behavior. Shared iOS changes require a macOS/Xcode check.

For device review, download the `dark-android` artifact from a successful run, extract its APK and install it as an update without uninstalling DARK. Check the same recording/provider of Boyfriend before making edits, then pause, resume, seek backwards/forwards and switch audio/video modes. Verify consecutive line stamps, a single-line 500 ms adjustment, a whole-song shift, undo, restart recovery, LRC file export and restore original. Check existing favorites, playlists, edited lyrics and history after upgrading. Physical S24 Ultra and Tab S10 Ultra portrait/landscape review remains necessary.

### Assisted synchronization feasibility

Forced alignment of known lyrics against audio is more suitable than unrestricted speech recognition for suggesting verse times. Singing, backing vocals, repeated choruses and alternate edits make both approaches uncertain. On-device models require storage, processing time and battery; a remote service requires explicit consent to send audio and possibly provider authorization. This phase adds no audio upload or microphone access. A future prototype should return confidence-scored suggestions for user review, preserve the existing local original and never automatically overwrite custom timings. Recognition accuracy for the user's recordings has not been measured.
