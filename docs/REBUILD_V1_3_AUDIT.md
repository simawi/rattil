# RATTIL v1.3 — Initial technical audit

Date: 2026-12-23
Base: `main` at `3774486c380f3844ded3d23ecdec66edd3d53b04`
Working branch: `rebuild/v1.3`

## Scope and honesty

This is a source-code review plus review of user-provided screenshots. No Android emulator or physical-device run has been performed in this session. A successful CI build is not evidence that visual layout, audio playback, prayer-time correctness, or offline behavior works on a real phone.

## Repository baseline

- Android app uses Kotlin and Jetpack Compose.
- Application ID: `com.noorquran.app`.
- Gradle config currently reports versionName `1.2.4`, versionCode `10`, compile/target SDK 34, min SDK 26.
- Mushaf data is bundled in `app/src/main/assets/mushaf_layout.json`.
- User data is managed separately in `data/UserDb.kt`; preserve it and its migrations.
- Audio uses Media3 and WorkManager in `audio/`.
- Main screen modules include `ScreensHome.kt`, `ScreensPrayer.kt`, `ScreensAudio.kt`, and `mushaf/MushafScreen.kt`.

## Findings from screenshots and source review

### 1. Prayer screen
- The screenshot shows an oversized green "upcoming prayer" card that visually dominates the screen.
- Source confirms the card is rendered as a full-width Material Card with 16dp horizontal padding and centered content; the text hierarchy uses 17sp, 24sp, and 13sp. This is a deliberate large hero card, but its current proportions are too heavy for the amount of information.
- Recommended correction: compact card height/padding and typography, keep the next-prayer time prominent, and ensure the list of prayer times remains visible without excessive scrolling.
- Do not treat pink markup or any screenshot annotation as app content.

### 2. Home / daily wird screen
- Screenshot shows the header and khatmah card taking a large share of the first viewport, with the two main actions and bottom player/navigation competing for space.
- Source uses a very short title row in the home header; inspect the shared screen scaffold/insets and persistent player/nav layout before changing header dimensions.
- Recommended correction: establish a consistent vertical spacing scale, compact the khatmah card, and prevent the player bar from obscuring scroll content or navigation labels.

### 3. Mushaf screen
- Source contains a custom 604-page pager and a dedicated page-rendering engine; it is not simply a list of ayah cards.
- Screenshot indicates the page frame and line layout are closer to a printed Mushaf, but some text appears visually crowded/cropped at page edges in the supplied capture.
- Recommended correction: validate actual device width, font metrics, line box sizing, safe insets, and RTL pager behavior before modifying Quran text or the page-layout dataset.
- Never rewrite or normalize Quran text as a visual fix.

### 4. Recitation screen
- Source shows a reciter catalogue with search, download statistics, and navigation to reciter details.
- Screenshot shows a persistent mini-player close to the bottom navigation; the status text appears to remain at "loading" in the capture.
- Recommended correction: inspect player state transitions and the shared mini-player placement. Loading, buffering, idle, failed, and playing must be distinct and must not remain stuck.
- Audio network access and MP3Quran requests must remain user-triggered; do not fabricate URLs or audio timing.

## High-risk areas to protect

1. Room user database and migration history.
2. Mushaf layout JSON and verified Tanzil text.
3. Audio download/resume state and imported local files.
4. Prayer calculation inputs, location permissions, and timezone handling.

## Required validation before release

- Run Gradle unit/build checks through CI after each focused change.
- Install on a real Android phone and check small-screen RTL layout, bottom insets, and navigation.
- Verify page 1, page 604, surah transitions, page jumps, bookmarks, and resume position.
- Test audio stream/download/resume/offline playback/background controls.
- Test prayer location selection, timezone, and next-prayer countdown.
- Confirm no user data loss after updating over the existing installation.

## Execution order

1. Establish baseline and keep this branch isolated.
2. Inspect the shared app scaffold and mini-player/navigation insets.
3. Make a small, measurable layout correction in one screen at a time.
4. Build and review CI results before proceeding to the next screen.
5. Only then consider Mushaf rendering changes, after comparing source geometry against the supplied device screenshots.
