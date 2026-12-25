# Building with Compose

What the trial of 2026-12-25 taught us, for whoever builds the real app. The decision and its reasons are in ADR-0004.

The trial's code is on the local branch `prototype/compose-trial`, in `prototypes/compose-trial/`. Its README says how to run it, and `screenshots/` holds it beside the Electron version. It is throwaway code: rebuild from it test-first, do not copy it in.

## Versions

Kotlin 2.5.0, Compose Multiplatform 1.13.0, Gradle 9.9.3, Java 25. The app asks for one library, `org.jetbrains.compose.foundation:foundation`; Material is not used.

Pin exact versions, prefer releases at least 14 days old, and add as few libraries as possible. Gradle plugins run code during the build, so they count too.

## Checksums

Gradle checks every download against `gradle/verification-metadata.xml`. `./gradlew --write-verification-metadata sha256 <tasks>` writes that file, but **it can leave out a file that a first build then demands**. This broke Kara's first run. After any change to a dependency:

1. Run the build with `GRADLE_USER_HOME` set to a new, empty folder.
2. If it names a missing file, compare that file with the checksum published on Maven Central, then add it by hand.
3. Repeat until it passes. A mismatch, rather than a missing entry, means stop.

## Matching the visual style (#18)

- **Grain**: Skia's `Shader.makeFractalNoise` is the same algorithm as the mockup's `feTurbulence`. The mockup's color values are linear, so convert them to sRGB. Draw the grain once to an image, because it is slow.
- **Shadows**: `dropShadow` and `innerShadow` take the CSS blur sizes directly. Put the space around the Cards inside the scrolling area, or their glow is cut off.
- **Fonts**: a browser picks Literata's optical size (`opsz`) by itself; Compose needs it set for each text size, through a constructor marked internal (`ResourceFont`).
- **Small capitals**: Compose uses Literata's own, which are a little wider than the ones the browser imitated.
- **Reduce motion**: Compose does not report the computer's setting, which #18 requires us to follow. Unsolved.

## The Notes page

- **Line height**: text sits on the ruled lines only with `LineHeightStyle.Alignment.Proportional`, `Trim.None`, and a line height rounded to a whole number of pixels. Then headings and sizes from 14 to 28px all keep the same baseline, at any display scaling.
- **No `ParagraphStyle`**: in a text field it adds a blank line at its edges, which breaks the ruling. So a heading or bullet line starts with an invisible, zero-width character that marks its kind, and the bullet's dot is drawn in the page margin. The marker never reaches a saved document or another program.
- **Undo**: Compose's undo drops formatting. Ours keeps whole-document snapshots, and Compose's history is cleared after each command so that it never acts.
- **Clipboard**: Compose copies plain text only. Ours adds our own document format beside the plain text, for the shortcuts and the right-click menu alike.
- **Shortcuts**: Java follows a key press with a separate "typed" event, so Ctrl+Shift+8 also types `*` unless that event is swallowed. Windows reports AltGr as Ctrl+Alt, so no shortcut may use Ctrl+Alt.
- **Still to add for v1**: italic, underline, six inks and font sizes. Each is one more field on a character's formatting, one style and one button.

The document model and its edits need no screen, so they belong in the Core and are tested there.

**Rejected: [Compose Rich Editor](https://github.com/MohamedRejeb/compose-rich-editor)** (Apache 2.0, active, mostly one author). Version 1.2.1 stayed on the ruled lines, indented bullets and undid bold correctly. It adds nine library files, and its document format is marked experimental. Reconsider it if our editor becomes a burden.

## End-to-end tests

The trial's checks (`src/main/kotlin/checks/`) show a way that works and adds no library:

- A check is a small Kotlin program that starts the real app beside itself, in the same process, then uses it through Java's `Robot`: real mouse moves, clicks and key presses, with positions measured from the window's corner.
- It then looks at what the person would find afterwards, such as the saved document, the clipboard or a screenshot.
- It needs a screen. In this container that is `xvfb-run` (see below). It replaces the system clipboard while it runs.
- The checks run the app from Gradle, not from an installer, because installers cannot be built here. The installed app is tried by a person (#16).

The trial's checks are separate programs, not tests that a single command runs and reports on. Making them so is part of ticket #2.

## Not tested

- Windows. Kara has run it on her own Linux computer and likes it; nobody has run it on Windows.
- Accented and non-Latin input methods. Restyling text part-way through one may interrupt it.
- Screen readers.
- That the running app opens no network connection.
- Installers. Packaging needs `objcopy`, which the container lacks.
- The first sheet to open paused for about a tenth of a second here, with drawing done in software.

## This container

- Debian 13, user `dev`, no root. Java is at `/opt/java`. System tools are added in `~/tools/claude-podman/Containerfile.tarot` on Kara's computer, then `claude-pod build`; the container cannot see that file.
- Gradle's downloads are kept in `/home/dev/.claude/gradle`, which survives restarts. Nearly everything else in the home folder does not.
- There is no display or graphics card. Run the app with `xvfb-run -a -s "-screen 0 1600x1100x24" ./gradlew run`. The window is not at the screen's corner, so measure clicks from the window.
- `python3` is missing.
- `gh issue view <n>` fails with a Projects (classic) error. Add `--json title,body,comments`.
