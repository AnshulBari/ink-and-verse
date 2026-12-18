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

Product definition phase. The full product requirements are in
[`docs/PRD.md`](docs/PRD.md). A screen-by-screen UI/UX specification comes
next, before implementation.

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
