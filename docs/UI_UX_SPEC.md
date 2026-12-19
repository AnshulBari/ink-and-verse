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

## Editor

The most important screen. It opens in the writing's own theme (see
Themes); a brand-new writing uses the app theme until one is assigned.

### Layout

- **Top bar** — back arrow; type label (tappable, opens type picker);
  save indicator; overflow menu (Reading mode, Theme, Metadata,
  Favorite, Pin, Export, Delete). The bar fades to near-invisible while
  typing and returns on scroll-up or tap at the top edge.
- **Title field** — large literary serif, hint "Title". Optional: an
  untitled writing is valid and displays as "Untitled" elsewhere.
- **Subtitle/description** — optional, set from the metadata sheet, shown
  under the title in muted italic when present.
- **Body field** — full remaining height, serif body face, generous line
  height, comfortable side margins. Hint text is type-aware
  ("Begin the poem…" / "Once upon a time…" is too cute; use
  "Start writing…"). The body is plain text; what is typed is what is
  stored, character for character.
- **Bottom bar** (above the keyboard) — word/character count, undo, redo,
  and a formatting-lite row that inserts Markdown-lite markers
  (`**bold**`, `*italic*`, `> quote`, `---`) around the selection rather
  than applying rich-text spans. Counts update live and stay quiet.

### Autosave and safety

- Edits autosave debounced (~800 ms after typing pauses) and immediately
  on pause/background. There is no Save button to forget; a manual
  "Save now" exists in the overflow for reassurance.
- The save indicator cycles: "Saving…" → "Saved · 21:43". A failed save
  (e.g. storage full) shows a persistent, plain-language warning and keeps
  the text in memory — it never silently drops edits.
- A writing row is created the moment the editor opens for a new piece,
  so a process kill mid-first-sentence loses at most the debounce window.
  Completely empty new writings (no title, no body) are cleaned up on
  exit instead of littering the Library.
- Undo/redo cover the editing session with a bounded history; they are
  not a version-history feature (post-v1).

### Metadata sheet

Opened from the top bar / overflow. Fields: type (picker incl. Custom),
status (Draft/Completed segmented control), collection (single-select
list + "None" + "New collection"), tags (chip input with suggestions from
existing tags), subtitle, description, created/modified timestamps
(read-only), word count (read-only). Changes apply immediately and
autosave like body edits.

### Type picker

A sheet listing Poem, Short Story, Long Story, Reflection, Essay, Letter,
and Custom (free-text name). Used both from New Writing and when changing
an existing writing's type. Changing type never touches title, body, tags,
collection, or theme.

## Reading mode

A pushed, full-screen, read-only view of one writing.

- Title, subtitle, then body in the reading typography: serif, adjustable
  size, line spacing, paragraph spacing, and alignment (start/center —
  center matters for poetry). Margins wider than the editor's.
- Markdown-lite renders here: `#`/`##` headings, `**strong**`, `*emphasis*`,
  `> blockquote`, `---` rule. Every other line break renders exactly as
  stored — a stanza break is a blank line, and single line breaks within
  a stanza are kept, never reflowed into paragraphs.
- Controls appear on tap and auto-hide: back, Edit (returns to Editor),
  typography sheet, reading-theme picker, Favorite, and
  "Lines I Want to Remember" (long-press a line to save it; see Archive).
- **Reading theme is temporary.** Picking one re-skins this reading
  session only; leaving Reading discards it and the writing's saved theme
  is untouched. The picker labels this clearly ("For this reading only").
- Reading position is not persisted in v1; reopening starts at the top.
- Long pieces scroll smoothly; there is no pagination or page-curl
  skeuomorphism.
