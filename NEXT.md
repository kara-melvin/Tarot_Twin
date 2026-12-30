# Next steps for Tarot Twin

This file lets a new session pick up where the design sessions (2026-12-24 and 2026-12-25) stopped. `README.md` says how to run and test the app. Read `GLOSSARY.md` and `docs/adr/` first; they hold the vocabulary and the three architectural decisions. Read `docs/compose.md` before writing code. Everything below is decided unless it sits under "Still open".

## What to do next, in order

1. **Done: the v1 spec and its tickets are on GitHub.** The spec is issue #1 on `kara-melvin/Tarot_Twin`. It is split into 22 tickets, which are sub-issues of #1 with native "blocked by" links and the `ready-for-agent` label: #2, #4, #6, #7, #9, #12 to #17, and #22 to #32. On 2026-12-25 the five largest (#3, #5, #8, #10 and #11) were closed and split into #22 to #32, so that each ticket fits one session (`docs/agents/sessions.md`). Where this file names one of those five, start with its first part: #22 for #3, #24 for #5, #26 for #8, #28 for #10 and #31 for #11.
2. **Done: the visual style is settled.** The visual spec is issue #18. Its reference mockup is `Lamplit-desk.dc.html` on the throwaway branch `prototype/visual-style` (the other three files there are rejected directions). Issues #1, #2, #3, #9, #10, #11 and #17 were edited to match it. Issue #18 has no tickets of its own: its rules are applied as each screen ticket is built.
3. **Done: the stack is chosen.** The app is built in Kotlin with Compose Multiplatform, not Electron (ADR-0004). `docs/compose.md` holds what the trial taught us.
4. **Build, test-first.** Merged: #2 (app opens and shows a Card), #22 (the content behind the Lenses), #23 (the Lenses on a Card's page), #24 (create a named Spread and keep it), #17 (the artwork), #25 (Positions on a Spread's canvas), #16 (installers and releases), #6 (rotate, snap, renumber and remove Positions), #26 (start a Reading from a Spread), #27 (place Cards with the card picker), #9 (read a placed Card through its Lenses), #28 (the Notes box, with bold, headings and bullets), #30 (Position notes and the Reading Question), #29 (italic, underline, inks and sizes), #31 (the opening screen, the menu and settings) and #32 (the Journal: names, dates, search and deletion). GitHub builds both installers, but a person has yet to try the one for Windows, which must come before the first release. The Notes are docked on the left of the Reading screen, and only the sky beside them scrolls, sideways too in a window narrower than about 1100dp. A Position's note is at the top of its Card's sheet or, while the Position is empty, behind a button in the card picker; it stays with the Position when the Card is changed or cleared. Settings is one paper sheet of parts under a small heading each; backup and restore (#13) become another part of it. The one setting is a line in `settings.txt`. A second one needs the Core to keep all the lines together, as it does for the collapsed Lenses, or saving one would erase the other. There are no Starter Spreads yet; once #7 puts them in `Core.listSpreads`, a Reading can be started from them with no further work. #7 also brings the first way to delete a Spread; until then, `ReadingsTest` deletes its file instead, so test there that a Reading survives the real thing. A Reading is named and dated at the top of its own page, and deleted from its line in the Journal. A blank name means the default one, which is never saved, so it follows the date. #4 (the Card Library: parts of the deck, search, steps and the pages of the Correspondences) is on the branch `ticket-4-card-library`. The steps lead through the Cards that are on the page, which is the whole deck unless the person searches or is on the page of a Correspondence. The sheet stays where it is while they step, so that the buttons stay under the mouse. Reading Patterns (#12) can lead to the same pages of Correspondences, and Back returns to the Reading. Start each ticket on a new branch from `main`.
5. **Done: the Interpretations are written.** All 78 Cards and 101 Correspondences are in `content/`, approved by Kara. `RESEARCH.md` holds how it was done, and `docs/research/` has one note per Lens with its conventions. Read the note before changing a text.

## What v1 contains

- **Spread builder.** A free-form canvas: drag card-shaped Positions anywhere, rotate them (the Celtic Cross crossing card), light snapping, a name, meaning and number on each Position. Spreads are saved and reusable.
- **Starter Spreads.** One Card, Three Card and Celtic Cross. They cannot be edited directly; the person copies one and edits the copy.
- **Readings.** The person pulls physical cards, then records them:
  - Click an empty Position to open the card picker: thumbnails grouped by Major Arcana and the four suits, type-to-filter, an upright/reversed toggle. Cards already placed in this Reading are greyed out.
  - Click a filled Position to open that Card's Lenses in a paper sheet over the Card, with the Position's name and meaning at the top. The Lenses are stacked in one scrolling sheet, each collapsible. They are not tabs. Only the sheet's × closes it.
  - The overall Notes box stays docked on the left, never covered, while Lenses are open. Each Position has an optional short note. An optional Reading Question sits at the top.
  - Reading Patterns is one click away.
  - The Reading saves itself continuously. Positions may be left empty. It has a default name (Spread name plus date) until the person names it. Its date defaults to today and can be changed.
- **Card Library.** Browse all 78 Cards and read each through its Lenses; browse by Correspondence (for example, every Card with the number 5).
- **Text formatting.** Everywhere the person writes (Reading Notes, Position notes, and later Personal Meanings and Practice Draws) supports bold, italic, underline, bullet lists, headings, text colors (a fixed set of eight inks) and font sizes, with a small toolbar and the usual keyboard shortcuts.
- **Navigation.** The app opens on a quiet opening screen showing only its name and "New Reading", so nothing personal is visible at a glance. The menu is Journal (past Readings by date, search, "New Reading"), Spreads, Card Library. Backup and settings sit behind a gear icon.
- **Visual style.** A dark sky with drifting stars; anything read is a paper sheet; anything written on is ruled paper; pixel type in the menu only. Dark only, silent. Full rules in #18.
- **Backup and sharing.** One button exports everything to a single file and one restores it. A Spread can be exported as a small file and imported by a friend. Readings are not shareable.
- **Delivery.** A Windows installer and a Linux package from one codebase, built on GitHub and downloaded from the repo's Releases page. Friends update by downloading a new installer; their data must survive.

## What comes after v1

- **v2: Practice Draw and Personal Meaning.** The app shows one random Card, picture only. The person writes before seeing any Interpretation, presses Reveal, compares, may revise, and saves. A Practice Draw always starts blank; what is saved becomes the Card's current Personal Meaning, and earlier versions are kept with dates. A Personal Meaning can also be written directly from the Card's page in the Card Library. The Lens sheet in a Reading gains a second tab, "Mine", showing only the Personal Meaning (or a prompt to write one). Reversed cards appear in Practice Draws only if switched on. To keep the form uncrowded, the Practice Draw and Personal Meaning forms open with one general "what this card means to me" box and a row of small Lens buttons; clicking a button adds that Lens's box, and the "Mine" tab shows only the boxes that were filled in. Build the v1 Lens sheet so this tab slots in.
- **v3: Daily Quiz.** Five multiple-choice questions a day with definite answers: picture to Card, keywords to Card, and Correspondence facts. It leans toward previous misses, keeps a simple score history, and has no streak counter.

## Content rules for the Interpretations

- Seven Lenses: Core Meaning, Suit & Element, Numerology, Colors, Symbols, Astrology, Fool's Journey. An eighth, Reflection Questions, was dropped on 2026-12-28 and removed from the app (#43).
- A Lens that does not apply to a Card is not shown for it (the Fool's Journey covers only the Major Arcana). Research decides edge cases such as whether court cards get a Numerology entry.
- Correspondences (a number, color, symbol, suit, element, planet or sign) are written once and linked from each Card, which adds a line on how the Correspondence shows up on that card.
- Core Meaning has three to five keywords and one short paragraph for each Orientation. Every other Lens has one to three sentences per item. The text must be scannable at the table.
- The voice is reflective and never predictive: "this card invites you to…", never "you will…".
- Sources are public-domain primaries (Waite's 1911 *Pictorial Key to the Tarot*, the Golden Dawn's *Book T*) plus reputable modern references, each cited. Kara learns from *The Last Tarot Book You Will Ever Need*; it is copyrighted and must not be reproduced, but where its conventions differ from the research, Kara says so and the book's convention wins.
- Interpretations are stored as plain editable files. They are read-only inside the app; Kara changes them by shipping a new version. Old Readings show the latest Interpretations.
- Artwork is the original 1909 Rider-Waite-Smith deck, bundled. Its public-domain status and the source of the scans are verified in `docs/research/card-artwork.md`; read that before adding or replacing an image.

## Out of scope

No AI-written or generated readings, no predictive language, no light theme, no sound, no printing or PDF export, no other decks or custom art, English only, no phone version, no accounts or sync, no Reading sharing.

## Still open

- **Reduce motion.** The app follows the computer's setting, but this has not been tried on a real desktop or on Windows; see `docs/compose.md`.
- **Keyboard focus.** Opening a Card does not move the focus into its sheet, nor back to the Card on closing. The Electron version did; no ticket asks for it yet.
- **Untested in Compose.** Windows, accented and non-Latin typing, screen readers and the Windows installer; see `docs/compose.md`.
