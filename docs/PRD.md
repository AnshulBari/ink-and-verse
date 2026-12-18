# Ink & Verse — Product Requirements

> Condensed from the full PRD shared by Anshul on 2026-12-18. Open decisions
> noted at the end are to be resolved in the UI/UX specification.

## 1. Product overview

Ink & Verse is a personal, offline-first Android writing application for
people who enjoy writing poetry, short stories, personal reflections, essays,
and other forms of creative expression. It is a private digital writing
sanctuary where users create, organize, edit, revisit, and preserve their work.

Unlike conventional note-taking applications, it emphasizes the emotional and
aesthetic experience of writing: a distraction-free writing environment, a
personal literary library, customizable visual themes, and thoughtful archival
features. It is intended exclusively for personal use — no public publishing,
social networking, user accounts, or cloud infrastructure.

Core philosophy:

- Writing should feel personal, not mechanical.
- The interface should complement the writing, not compete with it.
- Every piece of writing deserves a place, including unfinished work.
- Privacy and offline accessibility should be fundamental.
- Encourage creativity without imposing productivity pressure.

## 2. Objectives

1. Provide a beautiful, comfortable environment for writing.
2. Store all writing securely on the device.
3. Organize poems, stories, and other writing into collections.
4. Allow visual customization through genre-inspired themes.
5. Make it easy to revisit older writing.
6. Preserve unfinished thoughts and creative fragments.
7. Provide reliable backup, restoration, and export.

## 3. Platform and constraints

| Attribute | Requirement |
|---|---|
| Platform | Android |
| Application type | Personal, native application |
| Connectivity | Fully offline functional |
| Accounts | Not required |
| Backend | None |
| Cloud dependency | None |
| Primary language | Kotlin |
| UI framework | Jetpack Compose |
| Database | Room / SQLite |
| Distribution | Private installation |
| Internet permission | Not required for core functionality |

All primary operations — writing, searching, editing, organizing, reading,
exporting — work without internet access.

## 4. Structure and navigation

Five primary destinations:

- **Home** — writing dashboard and quick access. Personalized greeting,
  prominent New Writing action, Continue Writing, recently edited, favorites,
  quick access to collections, a small activity summary, quick capture.
  Uncluttered; no excessive statistics, gamification, or streaks.
- **Library** — all poems, stories, and collections. Default categories:
  Poems, Short Stories, Long Stories, Reflections, Essays, Letters, Drafts.
  Custom collections can be created, renamed, and deleted. Each entry has
  title, preview/opening lines, type, creation and modification dates, assigned
  theme, tags, favorite status, and draft/completed status. List and grid
  modes, sorting, filtering, and search.
- **Fragments** — incomplete thoughts without creating a full document: a
  single line, a metaphor, a story idea, a paragraph, an observation, a title.
  Quick capture, editing, tagging, and conversion into a full poem or story.
- **Archive** — chronological writing history: calendar view, monthly/yearly
  browsing, writing history, previously edited pieces, *On This Day* (writings
  created on the same date in previous years), filters by type and theme.
- **Settings** — appearance/theme management, default editor preferences,
  typography, reading preferences, backup/restore, export settings, privacy
  and app lock, storage information, about.

## 5. Writing editor

The editor is the most important part of the application.

### Creation

Document types: Poem, Short Story, Long Story, Reflection, Essay, Letter, and
custom types. Each document supports title and body, plus optional subtitle,
description, tags, collection, theme, writing status, and creation/modification
timestamps.

### Editing

- Distraction-free full-screen mode.
- Automatic saving, plus a manual save option.
- Undo and redo.
- Word and character counts.
- Adjustable text size, line spacing, paragraph spacing, text alignment.
- Basic rich-text formatting; optional Markdown support.
- Poetry line breaks and paragraph spacing are preserved exactly — never
  auto-merged or reformatted.

### Autosave

Changes save locally while writing, with no internet required. The app handles
unexpected closures gracefully, handles rapid successive edits efficiently, and
shows a visible save indicator.

### Reading mode

Hides editing controls, provides comfortable margins and adjustable
typography, preserves line breaks and formatting, supports light/dark/sepia
reading appearances, and allows temporary reading-theme changes.

## 6. Theme and appearance system

A signature feature: curated atmospheres inspired by literary genres,
emotions, seasons, and times of day — not just light/dark.

Initial built-in themes: **Nostalgia** (memories, childhood, longing),
**Midnight** (loneliness, introspection), **Autumn** (change, separation,
reflection), **Solitude** (silence, contemplation), **Romance** (love,
affection, intimacy), **Solstice** (hope, beginnings, optimism), **Monsoon**
(rain, memories, melancholy), **Spring** (renewal, nature, growth),
**Vintage Paper** (old books and manuscripts), **Monochrome** (minimal black
and white).

Each theme is a complete visual configuration: primary background, secondary
surface, primary/secondary text, accent, selection/highlight colors, editor
background, card appearance, optional background texture, typography
preferences, and reading-mode appearance. Contrast must remain accessible.

Three independent levels:

1. **App theme** — overall appearance: navigation, home, library, settings.
2. **Writing theme** — each poem or story carries its own saved theme, applied
   when that document is opened.
3. **Reading theme** — temporary reading-environment changes that never modify
   the document's saved theme.

The theme gallery offers visual cards, palette previews, names/descriptions,
live preview, apply/reset, and a selected indicator. A custom theme creator
(background, surface, text, secondary text, accent, highlight) is a later
feature; custom themes persist locally. Theme assignments are stored in the
local database, and changing the app theme must never overwrite a writing's
theme.

## 7. Organization and discovery

- **Search** — unified, fully offline: titles, content, tags, collection
  names, fragments.
- **Tags** — custom tags (Love, Nostalgia, Nature, Childhood, Loneliness,
  Dreams, Hope, Memories, Rain, Life, …), independent of categories and themes.
- **Favorites** — dedicated access to favorite writings.
- **Pinning** — important writings stay at the top of library views.
- **Sorting** — recently modified, recently created, oldest first,
  alphabetical, word count.
- **Filtering** — type, collection, theme, tags, favorites, draft/completed.

## 8. Special creative features

- **Personal anthology** — compile selected poems/stories into a digital book:
  custom title, subtitle, author, cover, document selection and ordering,
  contents page, consistent typography, PDF export.
- **Lines I Want to Remember** — save selected lines from your own writing,
  retaining a reference to the original piece.
- **Writing timeline** — chronological activity: writings created, words
  written, monthly history, most active periods. Informative, not competitive.
- **On This Day** — resurface writings from the same calendar date in earlier
  years; revisit, read, optionally edit.
- **Writing ritual** — optional session with timer, distraction-free editor,
  ambient interface, session word count. No targets, streaks, or notifications.
- **Version history** — view, compare, restore, and delete previous versions,
  with configurable retention.

## 9. Data protection, backup, and export

- **Local storage** — Room/SQLite on-device; no writing is transmitted to any
  external server.
- **App lock** — optional biometric authentication with device-credential
  fallback and configurable auto-lock period.
- **Local backup** — complete backup of documents, collections, tags, theme
  configurations, fragments, favorites, metadata, and (if enabled) version
  history, exportable to a user-selected location.
- **Restore** — validate backup integrity before importing; clear options to
  avoid accidental overwriting.
- **Export formats** — PDF (formatted reading documents), TXT (plain-text
  portability), Markdown, JSON (structured backup), ZIP (complete backup
  including attachments). PDF supports page size, typography, margins, title
  pages, and anthology formatting.

## 10. UI and design language

Literary, understated, modern, premium — never a productivity dashboard.
Minimal clutter, generous whitespace, thoughtful typography, soft transitions,
subtle borders/shadows, consistent spacing, carefully chosen colors,
accessible contrast, responsive layouts.

Typography pairs serif and sans: elegant serif headings, literary serif
document titles, highly readable serif reading body, modern sans navigation,
clean sans metadata. Candidate families: Lora, Literata, Source Serif 4,
Inter. Reading and editing typography are independently customizable.

Subtle animations for opening/closing documents, theme switching, navigation,
expanding collections, save indicators, theme previews, and reading-mode
transitions — smooth, never interfering with typing. The theme engine applies
consistently across every screen.

## 11. Technical architecture

Native Android, clear separation of UI, business logic, and persistence.

| Layer | Technology |
|---|---|
| Language | Kotlin |
| UI | Jetpack Compose |
| Design system | Material 3, customized |
| Architecture | MVVM |
| Database | Room / SQLite |
| Preferences | DataStore |
| Navigation | Navigation Compose |
| Dependency injection | Hilt |
| Background work | WorkManager |
| Authentication | Android BiometricPrompt |
| Encryption | Android Keystore |
| PDF generation | Android PdfDocument |
| Testing | JUnit, Compose UI Testing |

Suggested entities: `Writing`, `Collection`, `Tag`, `WritingTag`, `Fragment`,
`Theme`, `Favorite`, `WritingVersion`, `Anthology`, `AnthologyItem`. A writing
record carries UUID, title, body, type, collection ID, theme ID, description,
status, creation/modification timestamps, word count, and favorite state. Use
foreign keys and indexes; deleting a collection must not delete its documents.

The local database is the source of truth. No Firebase, Supabase, remote auth,
cloud APIs, third-party writing services, or external AI services.

## 12. Performance and reliability

Fast startup, smooth navigation, no typing lag, efficient queries, autosave
that never interrupts the editor, large-document handling, efficient search,
minimal battery use, recovery after unexpected termination, graceful
low-storage handling. Avoid loading the whole library into memory; paginate or
query efficiently. The app must not lose the latest changes if Android kills
the process.

## 13. Privacy and permissions

Privacy by design: no accounts, no analytics/advertising SDKs, no tracking, no
public sharing, no automatic cloud uploads, no unnecessary permissions, no
network permission unless a future explicitly approved feature requires it,
optional app lock, user-controlled export/backup. Consider encryption at rest;
biometric authentication protects access with device-credential fallback.

## 14. Roadmap

1. **Foundation** — project setup, Compose navigation, Room, home, writing
   CRUD, autosave, basic reading mode.
2. **Library and organization** — categories, custom collections, tags,
   search, favorites, sorting/filtering, fragments.
3. **Visual experience** — theme engine, gallery, per-writing/reading themes,
   custom theme creator, typography, animation polish.
4. **Literary features** — timeline, On This Day, anthology, Lines I Want to
   Remember, statistics, version history.
5. **Protection and export** — biometric lock, backup/restore, PDF/Markdown/
   TXT export, JSON/ZIP backup.
6. **Final polish** — performance, accessibility, migration testing, recovery
   testing, screen-size testing, UI refinement.

## 15. MVP scope

Mandatory for the initial release: create/edit/delete writings, local
database, autosave, poems and stories, library and collections, search, basic
reading mode, built-in themes, theme per writing, fragments, and
backup/restore before relying on it for long-term storage.

Later: anthology and statistics, version history, custom theme creator,
writing ritual.

The editor, autosave, local storage, and themes come first.

## 16. Future possibilities (out of initial scope)

Ambient writing environments (locally bundled audio), handwriting/stylus
support, image attachments, custom document layouts, optional on-device AI
assistance (only if privacy/offline operation is uncompromised), and import of
existing TXT/Markdown writing.

## 17. Definition of success

1. Write and store unlimited practical amounts of poetry and stories offline.
2. No writing is lost in ordinary use or unexpected interruptions.
3. Every document can have its own visual theme.
4. The library makes finding older writing easy.
5. The interface is beautiful, readable, and distraction-free.
6. All writing can be backed up and restored.
7. The app works independently of external services.

## Open decisions for the UI/UX specification

Raised in review on 2026-12-18, to be settled before implementation:

- Split delivery into a v0.1 writing loop and a v1.0 trust release
  (backup/restore, export, app lock, trash/undo-delete).
- Canonical document format: plain text with Markdown-lite reading rendering
  vs. true rich text.
- Taxonomy: type vs. collection (one shelf or many?) vs. tags vs. status vs.
  favorite/pinned; "Drafts" as status filter rather than category.
- Navigation: Settings as a tab vs. behind an icon; merging Archive, Timeline,
  and On This Day into one chronological surface.
- Privacy level: biometric gate vs. encryption at rest; encrypted backups;
  release signing-key custody for private installation.
- Additions to consider: trash with undo, early TXT/Markdown import,
  home-screen quick-capture widget/shortcut, empty states and first run.
