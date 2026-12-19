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

## Library

Everything written, findable. Structure, top to bottom:

1. **Top bar** — "Library", Search icon, sort/filter icon, list/grid toggle.
2. **Category row** — horizontally scrolling chips: All, Poems, Short
   Stories, Long Stories, Reflections, Essays, Letters, Drafts (status
   filter), Favorites, Pinned. One chip active at a time; counts on chips
   where space allows.
3. **Collections row** — collection cards/chips with counts and a
   "New collection" affordance. Tapping one filters the list to that
   shelf and shows its name as the active filter with a clear (×).
4. **Writing list/grid** — each entry: title (or "Untitled"), opening
   lines preview (2 lines list / 4 grid), type, modified date, theme
   swatch dot, tag chips (first two + "+n"), favorite/pin icons when set,
   Draft badge when status is Draft. Pinned entries group first under a
   quiet "Pinned" header when no other grouping applies.

- **Sorting** (sheet): Recently modified (default), Recently created,
  Oldest first, Alphabetical, Word count. Sort choice persists.
- **Filters** (sheet, combinable): type, collection, theme, tag,
  status, favorites only. Active filters show as removable chips above
  the list; "Clear all" resets.
- **Actions**: tap opens the Editor for drafts and Reading for completed
  pieces, with Edit one tap away in Reading; this default is a Settings
  preference. Long-press /
  swipe: Favorite, Pin, Move to collection, Change theme, Export,
  Delete (trash + undo snackbar).
- **Collections CRUD**: create (name, optional description), rename,
  delete with a confirmation that states writings are kept and un-shelved.
  Seeded defaults on first run: "Poetry", "Stories", "Reflections" —
  empty shelves the user can rename or delete like any other.
- **Empty states**: per-filter ("No poems yet — write the first one"),
  each with the relevant action (New Writing with that type preset, or
  Clear filters). Never a blank screen.

## Fragments

A holding place for unfinished thoughts — a line, a metaphor, an idea, a
title. Deliberately lighter than writings: no title, no type, no status.

- **Capture field** pinned at top ("Catch a line before it goes…"),
  multiline, Save button; also reachable from Home quick capture.
- **List** — newest first, each fragment as a card: text, date, tags.
  Tap to edit in place (sheet); long-press for actions: Edit, Tag,
  Convert to writing, Delete (undo snackbar).
- **Convert to writing** — opens the type picker, then creates a writing
  with the fragment text as its body (first line as a suggested title
  only if the fragment is a single short line; otherwise untitled),
  carries tags over, and asks whether to keep or remove the fragment
  (default: remove, it has become the piece).
- Fragments are searchable and included in backup/export.

## Archive

One chronological surface with three tabs:

- **Timeline** — writings grouped by month ("December 2026"), newest
  first, compact rows with created date, type, and theme dot. A one-line
  monthly summary ("6 pieces · 4,120 words") heads each group.
- **Calendar** — month grid; days with writings carry a dot (count on
  long-press). Tapping a day lists that day's pieces below the grid.
  Month/year stepping plus a "jump to" year picker.
- **On This Day** — writings created on today's month/day in earlier
  years, as cards with "1 year ago today" framing. When none exist, a
  gentle empty state ("Nothing from this day in past years — yet.")
  rather than hiding the tab.
- **Filters** apply across tabs: type and theme.
- **Lines I Want to Remember** — reachable from Archive's top bar (bookmark
  icon): saved lines, newest first, each linking back to its source
  writing (tap opens Reading at that piece; the line is highlighted if
  still present verbatim, otherwise the piece simply opens). Lines can
  be removed from the list without touching the writing.

## Search

One unified, offline, full-text search (SQLite FTS) over writing titles
and bodies, tags, collection names, and fragments.

- Opens from Home/Library search icons with the keyboard up and recent
  searches (stored locally, clearable) shown before typing.
- Results grouped: Writings, Fragments, Tags, Collections. Writing
  results show title plus a highlighted snippet around the match;
  tapping opens the piece. Tag/collection results apply that filter in
  the Library.
- Query syntax is plain words (AND by default); no operators to learn.
  Matching is case- and diacritic-insensitive.
- Empty state names what was searched and offers New Writing / New
  Fragment with the query prefilled as title/text.

## Themes

The signature feature: curated literary atmospheres, not light/dark
toggles. Ten built-ins ship in v1 — Nostalgia, Midnight, Autumn, Solitude,
Romance, Solstice, Monsoon, Spring, Vintage Paper, Monochrome. A custom
theme creator is post-v1.

### Three independent levels

1. **App theme** — navigation, Home, Library, Fragments, Archive,
   Settings. Chosen in Settings / the theme gallery.
2. **Writing theme** — saved per writing; opening that piece in Editor or
   Reading applies it to that screen. Assigning or changing it never
   affects other pieces, and changing the app theme never overwrites it.
3. **Reading theme** — a temporary override for one reading session;
   discarded on exit, never saved to the writing.

A writing with no assigned theme follows the app theme. "Follow app
theme" is an explicit, selectable option in the per-writing picker, not
just the absence of a choice.

### What a theme defines

Background, surface, primary/secondary text, accent, selection/highlight,
editor background, card appearance, divider, and typography preferences
(serif pairing + default size/line-height bias). Every built-in theme is
contrast-validated: body text ≥ 4.5:1 against its background and editor
background, large text and accents ≥ 3:1. A theme that fails validation
does not ship.

### Theme gallery

- Grid of visual cards: name, one-line mood description, palette swatches,
  and a miniature preview (sample title + two lines set in the theme).
- Tap a card for a full-screen live preview over sample text with
  **Apply** / **Reset to default**; the currently applied theme carries a
  clear selected indicator.
- The same gallery component serves all three levels, with the header
  naming the level being chosen ("App theme", "Theme for this writing",
  "For this reading only") so the scope is never ambiguous.
- Theme switching animates colors smoothly (~300 ms) and never interrupts
  typing or scroll position.

## Settings

Grouped list, reached from the Home gear:

- **Appearance** — app theme (opens gallery), follow-system light/dark
  variant where a theme offers both, reduce-motion toggle.
- **Editor** — default type for New Writing, editor font size, line
  spacing, alignment, show word count, open-tap default (Editor vs
  Reading).
- **Reading** — reading font size, line/paragraph spacing, alignment,
  default reading appearance.
- **Privacy** — app lock on/off (biometric with device-credential
  fallback), auto-lock timing (immediately / 1 / 5 / 15 minutes after
  leaving), and a plain statement of the privacy model: everything is
  on-device, the app has no internet permission, there are no accounts,
  analytics, or ads.
- **Data** — Backup (JSON/ZIP to a user-chosen location), Restore
  (validate first, then explicit Merge vs Replace choice), Export
  (TXT/Markdown/PDF), Import (TXT/Markdown), Trash (view, restore,
  delete forever), storage used by the library.
- **About** — app name, version, "built for one reader-writer" line,
  open-source licenses.

Backup/restore/export flows use the system file picker; the app itself
never gains broad storage permission. Restore always validates the file
and shows what it contains (counts, date) before anything is written,
and Replace requires typing through a clear confirmation.

## Design language

- Literary, understated, premium. Serif for headings, titles, and body;
  sans for navigation and metadata. Bundled fonts only (no downloads —
  the app is offline by construction): a literary serif (Lora or
  Literata class) and a clean sans (Inter class), chosen and licensed
  in the design-system milestone.
- Generous whitespace, subtle borders over heavy shadows, consistent
  4-pt spacing scale, rounded cards, quiet dividers.
- Motion is soft and short: screen transitions, theme cross-fades,
  save-indicator fade, sheet slides. Nothing bounces, nothing blocks
  typing, and Reduce Motion (system or in-app) disables non-essential
  animation.
- The interface complements the writing; chrome recedes in Editor and
  Reading and returns on demand.

## Accessibility

- All interactive targets ≥ 48 dp; text scales with system font size
  without clipping in Editor, Reading, and lists.
- Contrast floors as defined under Themes, verified in tests for every
  built-in theme.
- Content descriptions on all icon actions; selected states (theme,
  category chip, favorite/pin) are announced, not color-only.
- TalkBack order follows visual order; Editor announces "Saved" politely
  (not on every keystroke).
- Color is never the only signal: draft/favorite/pin/theme states all
  carry icons or labels.

## Error and edge states

- **Storage full / save failure** — persistent banner in Editor, text kept
  in memory, retry on next edit; never a silent loss.
- **Corrupt or wrong backup file** — restore stops at validation with a
  plain explanation; existing data untouched.
- **Deleted collection/theme in use** — writings un-shelve / fall back to
  the app theme; nothing is deleted as a side effect.
- **Trash** — deletes are soft for 30 days with undo; permanent deletion
  is explicit from Trash. Emptying trash is confirmed.
- **Very long writings** — editor and reading remain smooth; counts and
  search indexing are incremental, never whole-library loads.
