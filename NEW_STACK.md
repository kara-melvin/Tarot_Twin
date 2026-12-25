# A new stack for Tarot Twin: the Compose trial

Written 2026-12-25, at the end of the session that built ticket #2 in Electron. It hands over to the session that runs the trial.

## Where things stand

- Ticket #2 is built in Electron and works. It is in PR #19, on the branch `ticket-2-app-opens-and-shows-a-card`, open and unmerged. **Leave PR #19 alone until the trial is judged**: do not merge it, close it or build on it.
- After seeing it, Kara does not want the app built on a browser engine, and is wary of npm because of its supply-chain attacks.
- ADR-0001 chose Electron over a web app and Tauri. It never considered a toolkit without a browser engine.
- Kara agreed to try **Compose Multiplatform for desktop (Kotlin on the JVM)**. The trial decides whether to switch. **The switch itself is not decided.**
- Until it is, `NEXT.md`, ADR-0001 and issue #1 still describe Electron. This file is the newer word on the stack only. The product, the vocabulary, the visual style and the other two ADRs are unchanged.

## Why Compose

| | Compose (Kotlin) | Qt (Python), the fallback |
|---|---|---|
| Browser engine | None; draws with Skia | None |
| Package source | Maven Central and Google's Maven, through Gradle | PyPI |
| Look | Same renderer on Linux and Windows | Capable; expected to need more work to match the mockup |
| Formatted Notes | **Weak spot**: no full built-in editor | Built in |
| Installers | Built-in tooling, with Java bundled | Separate packaging tool, sometimes wrongly flagged by antivirus programs |

These points came from memory, not from documentation. Check the ones the trial relies on against official docs.

## The trial

A throwaway that answers two questions. Put it on its own local branch from `main`, for example `prototype/compose-trial`, under `prototypes/compose-trial/`.

**1. Can it look right?** Rebuild the screen from PR #19:

- the sky: grain, darkened corners, slowly rising stars, a few of them fading in and out
- three Cards on it, with a warm gold glow on hover and when selected
- clicking a Card opens its paper sheet over it, growing out of the Card in about a quarter of a second and shrinking back on ×
- the sheet shows the name, then the Core Meaning's keywords and paragraph for upright and for reversed
- Literata for reading, Pixelify Sans in the menu bar only

**2. Can a person write Notes in it?** This is the real risk, and it decides the trial. Build a ruled-paper Notes box with:

- bold, bullets, a heading and one colored ink, applied to a selection and while typing
- text that sits on the ruled lines, including around a heading
- undo, copy and paste, and the usual shortcuts
- saving and reopening as a structured document (not HTML) with nothing lost

v1 needs more than this: italic, underline, eight inks and font sizes (#1, #10, #18). Say how each would be done. Compare an existing Compose rich-text library with building on Compose's own text field: is the library maintained, what is its licence, what does it pull in, and does it cover the list?

### Finished when

- Kara has seen screenshots beside the Electron ones, and has the commands to run it and try typing in the Notes box
- there is a plain recommendation: switch to Compose, fall back to Qt, or stay on Electron, with what was hard and what was not tested
- the number of outside libraries it pulls in is reported, to compare with 104 npm packages installed for Electron

Then stop. Kara decides.

## Where to find things

- **Visual rule:** issue #18. **Mockup:** `git show prototype/visual-style:prototypes/visual-style/Lamplit-desk.dc.html`
- **Electron version, to compare and borrow values from:** `git show ticket-2-app-opens-and-shows-a-card:<path>`
  - `src/interface/styles/tokens.css` and `interface.css`: colors, sizes and shadows
  - `src/interface/stars.ts`, `Sky.tsx`, `CardSheet.tsx`, `PaperGrain.tsx`: star drift, sheet placement and animation, paper grain
  - `content/cards/*.md`: the three sample Cards
- **Electron screenshots:** `1-cards.png`, `2-sheet.png` and `3-small.png` in `/tmp/claude-1000/s/541115371888/scratchpad/`. This is a temporary folder; if they are gone, compare with the mockup.
- **Fonts:** both were confirmed as SIL Open Font License 1.1 from the `OFL.txt` files in the `google/fonts` repository (`ofl/literata`, `ofl/pixelifysans`). Their licence texts must ship with them.
- **Reading issues:** plain `gh issue view <n>` fails here with a Projects (classic) error. Use `gh issue view <n> --json title,body,comments`.

## Rules that still hold

- No card artwork until ticket #17's public-domain check is done.
- The app makes no network connections (ADR-0002). Gradle downloads things while building; the app must not when running.
- Outside code: pin exact versions, turn on Gradle's dependency verification (checksums), prefer versions at least 14 days old, and add as few libraries as possible. Gradle plugins run code during the build, so they count too.
- Kara asked not to have `Co-Authored-By` lines in commits.

## This container

- Debian 13, x86-64, user `dev`, no root and no `sudo`. System tools are added in `~/tools/claude-podman/Containerfile.tarot` on Kara's computer, then `claude-pod build`; the container cannot see that file.
- Installed: Temurin JDK 25 (`JAVA_HOME=/opt/java`, includes `jpackage`), Gradle 9.9.3, `unzip`, and still Node and pnpm. If `java` is missing, the container was started before the tools were added: exit and start `claude-pod` again.
- Tested here on 2026-12-24: Kotlin 2.5.0 with Compose Multiplatform 1.13.0, a Compose UI test, and a real window drawn on a virtual display.
- Use the system `gradle` once, to create the wrapper (`gradle wrapper --gradle-version 9.9.3`). After that use `./gradlew`.
- Gradle's downloads are kept in `/home/dev/.claude/gradle`, which survives restarts. The rest of the home folder does not.
- There is no display or GPU. Run the app and take screenshots with `xvfb-run -a ./gradlew run`. Drawing is done in software (`SKIKO_RENDER_API=SOFTWARE`), so animation smoothness here says nothing about a real computer.
- `python3` is missing.
- Building a Linux or Windows installer is not part of the trial. A Windows installer has to be built on Windows, which GitHub Actions can do.

## If the answer is Compose

In this order, once Kara agrees:

1. Write a new ADR that supersedes ADR-0001, recording why (no browser engine, no npm) and what was given up.
2. Update the technical parts of #1, and #2, #10, #16 and any other ticket that names Electron, the bridge or npm. Update `NEXT.md`.
3. Close PR #19 unmerged, and rebuild #2 test-first in the new stack. The Card files, the visual values and the test scenarios carry over; the code does not.
4. Delete this file.
