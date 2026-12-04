# Personal Android home

This change is based on the unmerged playback/lyrics review branch. It does not merge that branch into main or publish a release.

On the unfiltered Android home, shelves appear in this order when they contain items: recent listening, the resumable current item, saved playlists, frequent listening, then the existing discovery feed. Recent cards interleave songs and albums. Frequent cards interleave the most-listened tracks with their navigable artist and album metadata. This is a browsing shelf, not a claim of an exact annual artist ranking. Podcast credits do not become music album/artist links.

The Android viewmodel observes the existing qualified history, metadata invalidations, session changes and saved playlists. It rehydrates from Room across process restarts and app updates. The existing persisted queue supplies the current item and its saved position; the Continue card resumes it rather than rebuilding its queue. Disabling persistent queue still has its existing effect. No new history database, migration or guessed old plays are introduced.

Canonical IDs remove duplicate items across personal shelves and discovery. Recommendations remain available with their navigation, pagination and source styles. Discovery shelves keep their original item limits. Content chips retain their filtered feed rather than acquiring unrelated personal shelves. Hidden artists and existing offline song availability rules remain in effect. Layout uses the actual Compose content constraints for phone, tablet, landscape and split screen.

A new listener gets a library action and an explanation alongside discovery. The explanation waits for the local activity load, avoiding a false empty-history message during startup. All strings use the shared base catalog; locale catalogs remain managed by Weblate.

Saved playlists are currently ordered by their stored modification dates. These dates are not presented as listening dates. Recently played playlist ordering still needs durable collection-origin playback records. Artist order in the frequent shelf follows the selected track ranking; exact aggregate artist rankings remain in Statistics. Those limitations must not be described as completed Wrapped work.

Regression checks cover shelf order, current-item resume deduplication, canonical discovery deduplication, empty history, and safe metadata navigation. Physical phone/tablet visual and interaction verification is still required. The review APK must also pass compilation, Android Lint, all existing unit/host tests, original-certificate verification and an API 35 in-place upgrade from review versionCode 168.
