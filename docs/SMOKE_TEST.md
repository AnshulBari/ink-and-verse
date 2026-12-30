# Ink & Verse — smoke-test checklist

Run this on a real phone after installing a release build. It covers
the paths unit tests cannot: the file picker, the share sheet, the
biometric prompt, and PDF rendering. Anything that fails here is a
release blocker, however green the tests are.

## Install

- [ ] The release APK installs and opens to Home with no account,
      no sign-in, and no permission requests.
- [ ] Settings → About shows the expected version (1.0.0).
- [ ] Airplane mode changes nothing: every screen below works offline.

## The writing loop

- [ ] New Writing → Poem opens the editor; typing shows "Saving…"
      then "Saved · HH:mm".
- [ ] Kill the app mid-sentence, reopen: the piece is intact,
      line breaks and blank lines exactly as typed.
- [ ] Undo/redo step by phrase, not by character.
- [ ] Metadata sheet: type, status, collection, and tags stick.
- [ ] Reading mode renders Markdown-lite (`**bold**`, `*italic*`,
      `> quote`) and preserves blank lines; tap shows/hides controls.
- [ ] A per-writing theme applies in editor and Reading; a temporary
      reading theme does not survive leaving Reading.

## Library, search, fragments, archive

- [ ] Library categories, collection shelves, sort, and filters agree
      with their counts; list/grid toggle persists.
- [ ] Long-press actions work: favorite, pin, move, export, trash
      (with Undo).
- [ ] Search finds a word inside a body, highlights it, and a tag or
      collection result lands in the filtered Library.
- [ ] Quick capture saves a fragment; convert-to-writing carries its
      text and tags over.
- [ ] Archive timeline, calendar, and On This Day show pieces on the
      day they were begun; a remembered line saved from Reading
      appears under Lines I Want to Remember.

## Trash and import

- [ ] A trashed piece disappears from Library/Archive/search, appears
      in Settings → Trash with its days left, and Restore brings it
      back with collection and tags.
- [ ] Delete forever and Empty trash both ask first.
- [ ] Settings → Import: a `.md` exported from the app returns with
      type, collection, and tags; a plain `.txt` keeps its words
      verbatim.

## Backup, export, lock

- [ ] Save a ZIP backup via the picker; restore it with Merge and
      confirm nothing duplicates. (Try Replace only with a backup
      you can afford to lose the current library to.)
- [ ] Export one piece as TXT, Markdown, and PDF; open the PDF and
      check the Lora typesetting and page breaks. Share one piece
      to another app.
- [ ] Turn the app lock on (authenticates), background the app past
      the auto-lock timeout, and confirm it asks for biometric/PIN
      and the editor is where you left it. The recents thumbnail
      shows nothing while the lock is on.

## Themes and settings

- [ ] All ten themes are readable (no invisible text) in Home,
      Library, editor, and Reading; reduce-motion makes theme
      changes instant.
- [ ] Editor/reading typography sliders preview live and persist
      across a restart.
- [ ] Storage numbers in Settings look sane against the Library.

## Accessibility spot-check

- [ ] TalkBack: bottom bar, Settings rows (switches announce their
      state), theme cards (selected announced), and calendar days
      (date and piece count announced) are all reachable and clear.
- [ ] Largest system font size: no clipped titles or overlapping
      rows on Home, Library, and Settings.
