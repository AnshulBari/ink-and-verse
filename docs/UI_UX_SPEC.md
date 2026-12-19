# Ink & Verse — UI/UX Specification

Screen-by-screen specification for the v1 build described in
[`PRD.md`](PRD.md) and scheduled in
[`DEVELOPMENT_PLAN.md`](DEVELOPMENT_PLAN.md). This document settles the open
decisions raised in the PRD review; where it and the PRD disagree, this spec
wins for v1 and the PRD remains the long-term vision.

## Decisions settled for v1

- **Scope.** One 12-day build to a trustworthy v1: the full writing loop,
  library, fragments, archive, themes, search, app lock, backup/restore, and
  export. Anthology, version history, custom theme creator, writing ritual,
  ambient audio, handwriting, image attachments, and anything cloud are
  post-v1.
- **Canonical format.** A writing's body is stored as plain text, verbatim.
  Poetry line breaks and blank lines are preserved exactly and are never
  auto-merged, trimmed, or reformatted. Reading mode renders a small
  Markdown-lite subset (headings, emphasis, strong, blockquote, horizontal
  rule) over that plain text; the stored text itself is never rewritten.
- **Taxonomy.** Five independent axes, never conflated:
  - *Type* — exactly one per writing: Poem, Short Story, Long Story,
    Reflection, Essay, Letter, or a custom type name.
  - *Collection* — at most one shelf per writing (nullable). Deleting a
    collection un-shelves its writings; it never deletes them.
  - *Tags* — any number, free-form, independent of type and theme.
  - *Status* — Draft or Completed. "Drafts" is a status filter in the
    Library, not a category or collection.
  - *Favorite* and *Pinned* — independent flags. Pinned writings sort first
    within a library view; favorites get their own filter and Home section.
- **Navigation.** Four bottom-bar destinations — Home, Library, Fragments,
  Archive. Settings sits behind a gear icon in the Home top bar (it is
  visited rarely and does not deserve a tab), and Search is an icon in the
  Home and Library top bars opening the unified search screen.
- **Archive is one surface.** Timeline, calendar browsing, and On This Day
  are sections/tabs of the Archive destination, not separate destinations.
- **Privacy level.** Optional biometric app lock with device-credential
  fallback gates access to the app. v1 does not add its own encryption at
  rest on top of Android's file-based encryption, and backups are plain
  JSON/ZIP files the user places where they choose; the backup screen says
  so plainly. The release signing key is generated for private installation
  and stays in Anshul's custody — it is never committed.
- **First run.** No account, no onboarding carousel, no sample writings
  pretending to be the user's. The app opens on Home with honest empty
  states and a single New Writing invitation. Default collections are
  seeded (see Library), empty.

## Navigation model

```
Bottom bar:  Home · Library · Fragments · Archive
Top-bar icons (Home):        Search · Settings (gear)
Top-bar icons (Library):     Search · Sort/Filter
Pushed screens:              Editor · Reading · Theme gallery ·
                             Search · Settings sub-screens ·
                             Collection detail · On This Day detail
Sheets/dialogs:              Quick capture · Type picker · Metadata ·
                             Theme picker · Typography · Confirmations
```

- The bottom bar is visible on the four top-level destinations only.
  Editor and Reading are full-screen; the bottom bar and system bars get
  out of the way (immersive toggle in Reading).
- Back from Editor returns to wherever the writing was opened from
  (Home, Library, Archive, Search) with scroll position intact.
- Each top-level destination keeps its own back stack and scroll state
  while switching tabs.
- Deep links are out of scope; the only external entry points in v1 are
  the launcher icon and the system file picker for import/restore. A
  home-screen quick-capture widget is post-v1.

## Home

A journal-like front page, not a dashboard. Top to bottom:

1. **Top bar** — wordmark "Ink & Verse", Search icon, Settings gear.
2. **Greeting** — time-aware ("Good morning", "Good evening", "Still up?")
   with the date beneath in small caps. No name is asked for or shown;
   there is no account to take one from.
3. **New Writing** — the one prominent action: a full-width, theme-accent
   card/button. Tapping opens the type picker sheet (six types + Custom),
   then the Editor with that type preset.
4. **Continue Writing** — the most recently edited draft, shown as a card
   with title (or "Untitled"), type, opening lines, and "edited … ago".
   Hidden entirely when no draft exists; never an empty placeholder card.
5. **Recent** — up to five most recently modified writings, compact rows.
   "See all" goes to Library.
6. **Favorites** — up to five favorites, same row style. Section hidden
   when there are no favorites.
7. **Collections** — horizontally scrolling chips/cards of collections
   with counts; tapping opens that collection in the Library.
8. **Quick capture** — a quiet text field ("Catch a line before it goes…")
   that saves straight to Fragments on submit, with a subtle confirmation.
   It never creates a full writing.
9. **Activity summary** — one understated line (e.g. "3 pieces this month ·
   1,240 words"), informative only. No streaks, goals, rings, or badges.

### Home empty state (first run)

Greeting, New Writing card, and a short literary invitation
("Every piece deserves a place — including the unfinished ones.") with the
quick-capture field below it. No other sections render. As soon as one
writing exists, Continue Writing / Recent appear; Favorites and Collections
appear when they first have content.

### Home interactions

- Long-press on any writing row/card: Favorite/Unfavorite, Pin/Unpin,
  Move to collection, Delete (to trash, with undo snackbar).
- Pull-to-refresh does not exist — data is local and always current.
