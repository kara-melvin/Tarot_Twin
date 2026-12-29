# Research plan for the card content

This is step 5 of `NEXT.md`: settle the conventions of each **Lens**, then write the **Interpretations**. Vocabulary follows `GLOSSARY.md`; the file format is in `README.md` under "Edit a Card" and "Edit a Correspondence".

**Status (2026-12-29):** All 101 Correspondences, the 22 Major Arcana Cards, the 14 Wands, the 14 Cups and the 14 Swords are written and approved. Next: Pentacles.

## Progress

- [x] Kara's answers to the open questions below (none open)
- [x] `docs/research/suit-and-element.md` (approved 2026-12-28)
- [x] `docs/research/numerology.md` (approved 2026-12-28)
- [x] `docs/research/astrology.md` (approved 2026-12-28)
- [x] `docs/research/card-pictures.md` (approved 2026-12-28; what is in each picture; feeds the next two)
- [x] `docs/research/symbols.md` (approved 2026-12-28)
- [x] `docs/research/colors.md` (approved 2026-12-28)
- [x] `docs/research/core-meaning.md` (approved 2026-12-28)
- [x] `docs/research/fools-journey.md` (approved 2026-12-28)
- [x] Reflection Questions: dropped by Kara on 2026-12-28, so it has no note. The Core Meaning already turns the Card toward the person
- [x] Trial: The Star, Eight of Cups and Queen of Wands rewritten and approved (2026-12-28)
- [x] Correspondences drafted and approved (2026-12-29)
- [x] Major Arcana drafted and approved (2026-12-29)
- [x] Wands drafted and approved (2026-12-29)
- [x] Cups drafted and approved (2026-12-29)
- [x] Swords drafted and approved (2026-12-29)
- [ ] Pentacles drafted and approved

## Open questions for Kara

The proposal is a recommendation, not a decision. Move each answer into the note it affects, and delete the row here.

None at the moment.

## Sources

**When sources disagree:** Kara's book wins. After it, Waite leads for Core Meaning and for what the pictures show, and *Book T* leads for astrology. Modern references fill gaps. **Exception, decided 2026-12-28:** for Suit & Element, the Rider-Waite deck (its pictures and Waite's text) comes before Kara's book. **Also decided that day:** for reversed Cards, our own rule in `core-meaning.md` comes before Waite's reversed lists.

| Source | Good for | Careful |
|---|---|---|
| Kara's book, *The Last Tarot Book You Will Ever Need* | The final word on conventions | Copyrighted. Kara describes its approach in her own words; no passages go in the repo |
| Waite, *The Pictorial Key to the Tarot* (1911) | Core Meaning, both Orientations, what the pictures show | Fortune-telling language; brief on the Minor Arcana; little on color |
| *Book T*, the Golden Dawn's tarot manual | Astrology, numbers, elements, court ranks | Older than the 1909 deck and describes other pictures, so never cite it for Symbols or Colors. Its court titles do not line up neatly with this deck's |
| Modern references, chosen in each note | Fool's Journey, Colors, reversals, reflective readings | Copyrighted: cite, never copy or closely paraphrase |
| [Tree of Life page](https://www.tarrdaniel.com/documents/Hermetic/tarot/tarot_info/tree_of_life.html) suggested by Kara | A pointer to older sources | Not read: the fetch tool refused the site. Author and basis unknown |

The remarks on these sources are from memory. The first note that uses a source confirms its edition, date and public-domain status, and records where the text was read.

## What each note must settle

Every note goes in `docs/research/` and must be finished before any text for its Lens is written.

1. **Suit & Element.** What each of the four suits and four elements stands for. Confirm that this deck pairs Wands with fire and Swords with air. Whether a court Card also gets the element of its rank (the format allows more than one element).
2. **Numerology.** One meaning for each number from 1 to 10. A table giving the number of all 22 Major Arcana Cards, including the Fool's 0, which the format requires to have an entry, and whether 19 stops at 10 or goes on to 1. Court Cards have no number, so propose leaving this Lens out for them.
3. **Astrology.** A table of all 78 Cards with their planet, sign or element. What the Aces and court Cards get. Whether the modern planets (Uranus, Neptune, Pluto) are used.
4. **Card pictures.** Look at all 78 files in `content/artwork/` and list each one's main colors and symbols. The scans are only 300 pixels wide, so mark anything uncertain. Describe only what is visible.
5. **Symbols.** The list of symbols that get a Correspondence. Proposed rule: it appears on two or more Cards, or a Card cannot be read without it. One name for each, so that near-duplicates share an entry.
6. **Colors.** A small fixed palette and one meaning for each. Expect thin sources: say plainly which meanings are documented and which are our own choice.
7. **Core Meaning.** How a predictive meaning in Waite becomes a reflective one, with worked examples. One consistent idea of what reversed means (for example blocked, inward or overdone, and not simply the opposite). What each court rank means.
8. **Fool's Journey.** The 22 stages in one line each, checked as a continuous story. Find where the idea comes from; Waite does not appear to set it out.

### Shape of a note

1. **Convention:** what we will do, short enough to follow while writing.
2. **Table:** the full mapping, where there is one.
3. **Why:** the options, what each source says with a citation, and where they disagree.
4. **Differs from Kara's book:** each difference and the decision.
5. **Not settled:** anything unverified, stated as such.

## Rules for the text

- Reflective, never predictive: "this card invites you to…", never "you will…" (ADR-0003).
- Written by us, in our own words, whatever the source.
- Three to five keywords for each Orientation. A Core Meaning paragraph is short, five sentences at most. Everything else is one to three sentences an item.
- A Correspondence says what is true on every Card. The Card's own line says only how it shows up there.
- A Lens with nothing to say about a Card is left out.

## How we work

1. **One note per session**, following `docs/agents/sessions.md`. Use the `research` skill.
2. Claude brings the options, the sources and a recommendation. Kara compares them with her book and decides. The note records the decision.
3. **Trial.** Rewrite the three sample Cards, and the Correspondences they link to, by the finished conventions. Kara marks up voice and depth, and the conventions are corrected before anything else is drafted.
4. **Draft in batches** for Kara's review: the remaining Correspondences, then the Major Arcana, then one suit at a time. A batch is done when Kara approves it and `./gradlew test -q --console=plain` passes.
5. The whole deck is done when `./gradlew :core:checkRelease` passes.
6. Before a session ends, update **Status** and **Progress** above.
7. The notes were committed on 2026-12-28, once all of them were approved. From here on, commit each batch when Kara approves it.
