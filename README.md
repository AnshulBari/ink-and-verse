# Ink & Verse

**Your words, your world, your atmosphere.**

Ink & Verse is a personal, offline-first Android writing application for poetry,
short stories, personal reflections, essays, letters, and other forms of
creative expression. It is a private digital writing sanctuary: a place to
create, organize, edit, revisit, and preserve your work — including the
unfinished pieces.

Unlike conventional note-taking apps, Ink & Verse emphasizes the emotional and
aesthetic experience of writing. It combines a distraction-free writing
environment, a personal literary library, genre-inspired themes that can be
assigned per piece of writing, and thoughtful archival features.

## Core philosophy

- Writing should feel personal, not mechanical.
- The interface should complement the writing, not compete with it.
- Every piece of writing deserves a place, including unfinished work.
- Privacy and offline accessibility are fundamental.
- Creativity should be encouraged without productivity pressure — no streaks,
  no gamification, no dashboards.

## Platform and constraints

| Attribute | Requirement |
|---|---|
| Platform | Android (native) |
| Language | Kotlin |
| UI | Jetpack Compose, Material 3 (customized) |
| Database | Room / SQLite, on-device only |
| Connectivity | Fully offline; no internet permission for core functionality |
| Accounts | None |
| Backend | None |
| Cloud dependency | None |
| Distribution | Private installation |

## Planned experience

- **Home** — a journal-like dashboard: greeting, new writing, continue writing,
  recent and favorite pieces, quick capture for fleeting thoughts.
- **Library** — poems, stories, reflections, essays, and letters, organized
  into collections with tags, favorites, search, sorting, and filtering.
- **Fragments** — unfinished ideas, single lines, metaphors, and observations,
  convertible into full pieces.
- **Archive** — chronological history, calendar browsing, and *On This Day*.
- **Editor** — distraction-free, autosaving, with exact preservation of poetry
  line breaks, word/character counts, and adjustable typography.
- **Reading mode** — clean, comfortable, theme-aware reading.
- **Themes** — curated literary atmospheres (Nostalgia, Midnight, Autumn,
  Solitude, Romance, Solstice, Monsoon, Spring, Vintage Paper, Monochrome) at
  three independent levels: app theme, per-writing theme, and temporary
  reading theme.
- **Protection** — optional biometric app lock, local backup/restore, and
  export to PDF, TXT, Markdown, JSON, and ZIP.

## Status

**v1.0.1** (responsive-layout pass after first on-device testing;
built incrementally over 12 days, 19–30 December 2026; see
[`docs/DEVELOPMENT_PLAN.md`](docs/DEVELOPMENT_PLAN.md)). Requirements are in
[`docs/PRD.md`](docs/PRD.md), the screen-by-screen specification in
[`docs/UI_UX_SPEC.md`](docs/UI_UX_SPEC.md), and the on-device checks in
[`docs/SMOKE_TEST.md`](docs/SMOKE_TEST.md).

Landed so far: Android project foundation (Gradle wrapper, version catalog,
app module with no `INTERNET` permission, CI build check), the design
system (bundled Lora/Inter fonts, the ten literary themes with WCAG
contrast validation, the theme engine, persisted app theme, theme gallery
with live preview), the local data layer (Room entities/DAOs, FTS search
with diacritic folding, repositories, DataStore preferences, seeded
collections), navigation + Home (four bottom-bar destinations,
time-aware greeting, New Writing type picker, Continue Writing, recent
and favorite pieces, collections, quick capture to Fragments), the
editor (autosave, undo/redo, counts, metadata), reading mode with
typography controls and per-writing themes, the Library (categories,
collections, sorting, combinable filters, list/grid), unified FTS
search, Fragments (capture, tags, convert to writing), and the Archive
(timeline by month, calendar browsing, *On This Day*, type/theme
filters, and *Lines I Want to Remember* saved from Reading), and
Settings with the optional app lock (appearance and reduce-motion,
editor and reading preferences with live previews, biometric unlock
with device-credential fallback and a configurable auto-lock period,
storage information, and About), and backup, restore, and export
(checksummed JSON and ZIP backups through the system file picker —
the ZIP also carries a readable Markdown copy of each piece —
validated restore with a merge-or-replace choice, and per-piece
TXT, Markdown, and PDF export or share from the Library), the Trash
(restorable for 30 days, then purged on launch; permanent deletion
always asks first), TXT/Markdown import from Settings (the app's own
exports return with type, collection, tags, and date), and the release
hardening pass (accessibility roles and touch targets, R8 minification
with resource shrinking, signed release APK/AAB).

## Building

Requires JDK 21 and the Android SDK with platform 37.2 and build-tools
37.0.0 installed (`sdkmanager "platforms;android-37.2" "build-tools;37.0.0"`).

```bash
./gradlew :app:testDebugUnitTest   # unit tests
./gradlew :app:assembleDebug       # debug APK
```

The debug APK lands in `app/build/outputs/apk/debug/`. The app declares no
`INTERNET` permission — CI fails the build if one ever appears, in the
debug or the minified release APK.

Release builds are signed with a keystore that lives outside this repo.
Point Gradle at a properties file (`storeFile`, `storePassword`,
`keyAlias`, `keyPassword`) and build:

```bash
./gradlew :app:assembleRelease :app:bundleRelease \
    -PinkKeystoreProperties=/path/to/keystore.properties
```

Without that property the release build is unsigned (that is what CI
produces). Whoever holds the keystore signs every future update —
losing it means a new build cannot install over the old app, so keep
the file backed up in two places and its password in a password
manager. Never commit either.

## Roadmap

1. **Foundation** — project setup, navigation, Room database, home, writing
   CRUD, autosave, basic reading mode.
2. **Library and organization** — categories, collections, tags, search,
   favorites, sorting/filtering, fragments.
3. **Visual experience** — theme engine and gallery, per-writing and reading
   themes, custom theme creator, typography, animation polish.
4. **Literary features** — writing timeline, On This Day, personal anthology,
   *Lines I Want to Remember*, statistics, version history.
5. **Protection and export** — biometric lock, backup/restore, PDF/Markdown/
   TXT export, complete JSON/ZIP backup.
6. **Final polish** — performance, accessibility, migration and recovery
   testing, screen-size refinement.
