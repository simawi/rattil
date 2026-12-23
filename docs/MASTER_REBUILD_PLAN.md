# RATTIL — Master rebuild plan (v1.3)

## Objective

Deliver a coherent, production-grade Arabic Quran application. This is a product-wide stabilization and redesign, not a collection of isolated visual tweaks. Preserve existing user data, verified Quran text, the 604-page layout source, reciter catalogue, and audio download state.

## Release rule

No change is considered complete until it passes:
1. Source review and compilation.
2. Focused functional checks for the changed feature.
3. Small-screen Android RTL review.
4. Regression checks for navigation, player, and saved user data.

Never publish an unverified APK as a finished release.

## P0 — Build and structural integrity

- Make the release build reproducible in GitHub Actions.
- Keep all work on `rebuild/v1.3`; do not modify `main`.
- Verify manifest, application startup, permission requests, and edge-to-edge system insets.
- Remove visible debug strings, placeholder copy, and test annotations from all user-facing screens.
- Verify loading, empty, error, offline, and success states.

## P1 — Global design system and navigation

- Define one spacing scale, typography scale, card radius, elevation, icon size, and button hierarchy.
- Use a restrained emerald / warm ivory / muted gold palette. Remove arbitrary multi-colour gradients and inconsistent card treatments.
- Standardize screen headers: compact, consistent height, title, optional subtitle, and back action.
- Rework bottom navigation for small Android screens: five primary destinations maximum, legible labels, safe-area handling, and no content obstruction.
- Keep the mini-player compact, dismissible/expandable as appropriate, and above navigation without covering content.
- Ensure Arabic RTL order, truncation, and text wrapping are correct at narrow widths and large font settings.

## P2 — Home and daily wird

- Establish clear hierarchy: brand/date header, daily wird card, primary continue-reading action, continue-listening action, last position, and daily verse.
- Remove oversized hero regions and duplicated actions.
- Keep all actions functional and preserve existing khatmah progress.
- Make the home page useful on short screens without clipping or hidden controls.

## P3 — Mushaf (highest content sensitivity)

- Preserve the existing Tanzil Uthmani text and licensed 604-page QUL layout data.
- Validate all 604 pages, 114 surahs, page starts/ends, juz/hizb markers, and page-turn direction.
- Test text metrics, glyph shaping, basmala, surah headings, verse markers, and clipping on multiple screen widths.
- Do not hand-edit Quran text or substitute a scroll list for the printed page engine.
- Verify bookmarks, last-read position, page jump, tafsir, and audio follow mode.

## P4 — Audio and downloads

- Validate stream, pause/resume, background playback, notification/lock-screen controls, and reconnection.
- Make player states explicit: idle, connecting, buffering, playing, paused, completed, and failed.
- Verify one-surah and full-reciter downloads, progress, retry/resume, storage accounting, deletion, and offline playback.
- Ensure no false "downloaded" status and no permanently stuck loading labels.
- Keep all remote audio user-requested; do not fabricate media URLs or timing metadata.

## P5 — Prayer and adhkar

- Verify prayer calculations for selected city / coordinates, timezone, method, Asr setting, midnight/date rollover, and next-prayer countdown.
- Do not show a location name or prayer time unless its source is valid.
- Validate qibla sensor behavior and permissions.
- Check adhkar counters, persistence, reset confirmation, and Arabic readability.

## P6 — Remaining tools, settings, accessibility

- Review search, bookmarks, memorization, khatmah, Hijri calendar, tasbih, support, settings, and licenses.
- Confirm every visible control has a real action.
- Check TalkBack descriptions, touch target size, font scaling, contrast, and dark mode.

## P7 — QA and release

- Run unit/build checks and retain CI artifacts.
- Install over the existing app to verify Room migrations and user-data preservation.
- Test on a physical Android phone in portrait, offline and online.
- Record defects with screen, reproduction steps, expected behavior, and actual behavior.
- Only after sign-off, prepare a release candidate and publish notes.

## Known CI issue found during baseline

The first isolated CI run stopped before Kotlin compilation because the checked-in Gradle wrapper file lacks executable permission. The verification workflow was changed to invoke it through `bash ./gradlew`; the next run must confirm this resolves the infrastructure issue before code-quality conclusions are drawn.
