# Ink & Verse — 12-Day Development Plan

Incremental, day-by-day build. Each day lands one coherent milestone as a
series of logical commits (implementation, tests, docs, fixes) pushed the same
day the work is done. No empty commits, no artificial splitting of one change,
no backdating: if a day's work naturally produces fewer commits, that is
reported honestly rather than padded.

Target cadence: 8–9 meaningful commits per day, 12 days, roughly 100 commits.

Scope for the 12 days is a trustworthy v1: the full writing loop, library,
fragments, archive, themes, search, backup/restore, and export. Anthology,
version history, custom theme creator, and writing ritual remain post-v1.

| Day | Milestone | Example logical commits |
|---|---|---|
| 1 | UI/UX spec + Android project foundation | Spec: navigation & home; spec: editor & reading; spec: library/fragments/archive; spec: themes & settings; Gradle/version catalog; app module + manifest (no internet permission); Compose theme scaffolding; CI build check; README build instructions |
| 2 | Design system + theme engine core | Color/type tokens; bundled fonts; 10 built-in theme definitions; contrast validation; theme state + persistence; theme gallery UI; gallery previews; theme tests |
| 3 | Data layer | Room entities (writing, collection, tag, fragment); DAOs + indexes; repositories; FTS search schema; DataStore preferences; seed/default collections; DAO tests; migration test setup |
| 4 | Navigation + Home | Nav graph + bottom bar; Home greeting/header; New Writing flow entry; Continue Writing; recent + favorites sections; quick capture sheet; empty states; Home UI tests |
| 5 | Editor core | Editor screen + title/body fields; type picker; autosave (debounced + on pause); save indicator; word/character counts; undo/redo history; metadata sheet (tags/collection/status); editor tests |
| 6 | Reading mode + per-writing themes | Reading screen; typography controls; temporary reading theme; per-writing theme assignment; theme picker in editor; Markdown-lite rendering; line-break preservation tests; reading UI polish |
| 7 | Library | Library list/grid; type categories; collections CRUD; sort options; filters (type/collection/theme/tag/status); favorite + pin; swipe/long-press actions; library tests |
| 8 | Search + Fragments | Unified search UI; FTS queries across writings/tags/fragments; search highlighting/empty states; Fragments list; quick capture + edit; fragment tags; convert fragment to writing; tests |
| 9 | Archive + On This Day | Archive timeline; month/year browsing; calendar view; On This Day; archive filters; Lines I Want to Remember (save/list); archive tests; polish |
| 10 | Settings + app lock | Settings screen; appearance + default editor prefs; typography preferences; biometric app lock; auto-lock timing; storage info; about screen; settings tests |
| 11 | Backup, restore, export | JSON backup format + validation; ZIP backup; restore with merge/replace choice; TXT export; Markdown export; PDF export (single writing); share/save via system picker; backup round-trip tests |
| 12 | Hardening + release build | Trash + undo-delete; import TXT/Markdown; performance pass (startup, lists, editor); accessibility pass; R8/minification; signed release APK/AAB; install + smoke-test checklist; README screenshots/status update |

## Daily rhythm

1. Build that day's milestone in logical slices; commit each slice as it
   compiles and passes its tests.
2. Push the day's commits to `main` the same day.
3. Report: what shipped, commit count with links, what was verified
   (build/tests), and anything deferred.
4. Anshul reviews on his phone when an installable build exists and flags
   design/feel issues; fixes land as their own commits, usually next day.

## Ground rules

- Commits are authored under Anshul's GitHub identity via the connected
  account, as with the initial PRD commit.
- Every commit must build; tests accompany the feature they cover.
- Signing keys and secrets are never committed (see `.gitignore`).
- The app keeps its no-internet-permission guarantee throughout.
