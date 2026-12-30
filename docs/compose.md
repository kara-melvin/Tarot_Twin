# Building with Compose

What the trial of 2026-12-25 taught us, for whoever builds the real app. The decision and its reasons are in ADR-0004.

The trial's code is on the branch `prototype/compose-trial`, in `prototypes/compose-trial/`. Its README says how to run it, and `screenshots/` holds it beside the Electron version. It is throwaway code: rebuild from it test-first, do not copy it in.

## Versions

Kotlin 2.5.0, Compose Multiplatform 1.13.0, Gradle 9.9.3, Java 25. The screens ask for one library, `org.jetbrains.compose.foundation:foundation`; Material is not used. The Core asks for one, `org.jetbrains.kotlinx:kotlinx-serialization-json` 1.11.0, to read and write saved documents. It is used without its Gradle plugin.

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
- **Reduce motion**: Compose does not report the computer's setting, so `ReduceMotion.kt` asks the system. See below.
- **Pictures**: `FilterQuality.High` is only for making a picture larger. Making one smaller, it drops thin lines; `Medium` keeps them.
- **Fading**: a layer that is partly see-through cuts off the shadows around it, unless its `compositingStrategy` is `ModulateAlpha`.
- **Clicks**: a sheet lets clicks through to whatever lies under it unless it has a `pointerInput` of its own.
- **Rotated things**: Compose tells a screen reader the wrong place and size for something under `rotate`. Give it an upright box around the whole, with `semantics(mergeDescendants = true)` before that box's `size`: a modifier that only describes takes its size from the next layout modifier after it. Mouse movements under `rotate` are measured along the rotated sides, so `dragPosition` turns them back.

## The reduce-motion setting

The app asks when it opens and whenever the person leaves its window or comes back to it. Every animation goes through `motion()` or reads `LocalReduceMotion`. The stars also stop when the person stops them in settings, so `App` tells `Sky` whether they drift; that setting stops nothing else. Compose animates `bringIntoView` by itself, so `App` gives it `scrollingIntoSight`.

| System | Where the answer comes from | Tried |
|---|---|---|
| GNOME 50 and later, KDE Plasma | The desktop portal's `reduced-motion`, asked with `busctl` (part of systemd) | Against a stand-in portal only |
| Older GNOME | `Gtk/EnableAnimations`, which Java already receives from the desktop | No |
| Windows | `SystemParametersInfoW` with `SPI_GETCLIENTAREAANIMATION`, called from Java without a library | No; nobody has run the app on Windows |

A system that gives no answer counts as not reducing motion.

## The Notes page

- **Line height**: text sits on the ruled lines only with `LineHeightStyle.Alignment.Proportional`, `Trim.None`, and a line height rounded to a whole number of pixels. Then headings and sizes from 14 to 28px all keep the same baseline, at any display scaling.
- **One line**: Compose makes an empty single-line field slightly taller than a written one, so what lies below moves at the first letter. `RuledField` and `SkyField` fix its height.
- **Tails of letters**: a single-line field cuts off whatever is outside its line. At a line height of 1.15, Literata loses the tail of a "y"; 1.3 is enough.
- **A hint in a field**: what a text field shows while it is empty is not told to a screen reader if it is inside the field. So the default name of a Reading lies beside its field.
- **No `ParagraphStyle`**: in a text field it adds a blank line at its edges, which breaks the ruling. So a heading or bullet line starts with an invisible, zero-width character that marks its kind, and the bullet's dot is drawn in the page margin. The marker never reaches a saved document or another program.
- **Undo**: Compose's undo drops formatting. `Draft` keeps whole-page snapshots, a word or a run of deletions to a step. Compose's own changes the field without telling us, so `onKey` must take every key that reaches it, such as Alt+Backspace on Windows. `KeyMapping` in Compose lists them.
- **Clipboard**: Compose copies plain text only. `Clipboard.kt` adds our own document format beside the plain text, for the shortcuts and the right-click menu alike.
- **The cursor and the marker**: the cursor is never left in front of a marker, or a letter typed there would end the bullet. The Left key at the start of a bullet must go to the line above, but Home and a click must not, and Compose reports all three as the same movement. So `onKey` remembers whether a Left key is down. Nor does what is chosen begin in front of a marker, as it does after a triple click.
- **Focus**: the formatting buttons cannot take the focus, or the cursor would leave the writing. They can therefore not be reached with the keyboard; bold, italic and underline have shortcuts, and the other formatting has none.
- **Shortcuts**: Java follows a key press with a separate "typed" event, so a shortcut like Ctrl+Shift+8 also types `*` unless that event is swallowed. With Ctrl and a letter it types a control character, which Compose ignores. Windows reports AltGr as Ctrl+Alt, so no shortcut may use Ctrl+Alt.
- **Adding a kind of formatting**: it is one more field of `Format`, one part of a run in `FormattedText.kt` (a new format of Readings), what switches it in `Draft.kt` and `FormattedField.kt` (with its shortcut), one part of `Type.lettersIn` in `Style.kt`, and one button in `Notes.kt`.
- **Sizes**: a size of letters also needs its own `FontFamily`, for Literata's optical size. The normal size sets nothing, so that in a heading it is the heading's. The other sizes are chosen apart for headings, or "Large" would make a heading smaller.

The document (`FormattedText`) and the editing of it (`Draft`) need no screen, so they are in the Core and are tested there. `FormattedField` is the only thing that knows both `Draft` and Compose's text field. The Notes and the Position notes both use it, with the same buttons. Two such fields can be on the screen at once, so the names of a Position note's buttons end with ", Position note". The Reading Question is plain text.

**Rejected: [Compose Rich Editor](https://github.com/MohamedRejeb/compose-rich-editor)** (Apache 2.0, active, mostly one author). Version 1.2.1 stayed on the ruled lines, indented bullets and undid bold correctly. It adds nine library files, and its document format is marked experimental. Reconsider it if our editor becomes a burden.

## End-to-end tests

`./gradlew e2e` runs them, from `app/src/e2e/`. They need a screen; in this container that is `xvfb-run` (see below).

- **The real app**: a test starts it beside itself, in the same process, with a data folder of the test's own, and uses it through Java's `Robot`: real mouse moves, clicks and key presses.
- **The first screen** is the opening screen, so a test about a Card in the Card Library begins with `openCardLibrary()`.
- **The Cards**: a test's app has only three of them (`ThreeCards.kt`), which all fit in the window, so that writing more Cards breaks no test. `RunningApp(content = bundledContent())` has every written Card.
- **Finding things**: the way a screen reader does, through Java's accessibility tree, by role and name. So a button without a name cannot be tested, or used by someone who cannot see it. Text that is scrolled out of sight is still found, and so is a button, but a click on it misses: in the card picker, type part of the Card's name first. A click on a Card that lies under an open sheet reaches the sheet, so open Cards that it does not cover.
- **Scrolled out of sight**: Java is told the whole size of a button that is scrolled away, and a place outside the window or under the menu, so only its place shows that a click would miss. `scrollUntilInSight` and `scrollUpUntilInSight` look at that.
- **A sheet in the Card Library** makes the page glide until all of it is in sight. `settle()` first, and then ask where things are: a place from before is wrong, and the mouse wheel over it turns something else.
- **Pictures**: Compose gives Java the role `UNKNOWN` for a picture, with its description as the name. So it does for anything else that has a description and cannot be clicked.
- **Text that scrolls**: Java is not told that a `BasicText` with `verticalScroll` of its own is text. Put the scrolling on a box around it.
- **Where the window is**: without a window manager, Java is now and then wrong about where a window opened, and every click misses. `RunningApp` moves each window once after it opens, a question's window too, which puts that right.
- **How large the window is**: once, on 2026-12-29, a Reading was laid out as if in a window less than 1100dp wide, and `StartAReadingTest` failed on where a Position was. It did not happen again in 70 openings of the app or in the next whole run, so the cause is not known. It came back once on 2026-12-30, in `CelticCrossTest` in a run of all the tests: the canvas was at its smallest, as in a small window, and a click on "Quarter turn" missed. Five more runs of that class passed. The next time, look at `app.place` first.
- **A click that missed**: once, on 2026-12-30, in a run of all the tests, the sheet of The Moon did not open in `OpenACardTest`, just after the page was scrolled. Five more runs of that class passed, and the cause is not known.
- **Things that move**: a sheet that has only just begun to grow can seem to stand still, so `click` waits until a button has been in one place for a while. Java gives no place for a thing that is being taken off the screen.
- **Tick boxes**: `toggleable` with `Role.Checkbox` becomes the role `CHECK_BOX`, with the state `CHECKED` while it is ticked.
- **Collapsible parts**: Compose passes the `expand` and `collapse` semantics on to Java as the states `EXPANDABLE`, `EXPANDED` and `COLLAPSED`. It does not pass on `stateDescription`.
- **Resizing**: without a window manager, a resized window loses the keyboard, and `window.requestFocus()` gives it to the window's frame, where typing goes nowhere. `RunningApp.resize` gives it back to what had it.
- **Dragging**: Compose takes a mouse for dragging after an eighth of a pixel, and `Robot` clicks never move at all, so only a drag of a pixel or two tests an ordinary click. `dragPosition` waits for 4dp.
- **Waiting**: `Robot.waitForIdle` waits for a moment in which nothing is drawn. Where drawing is slow, as in this container, the drifting stars leave none, and it gives up only after ten seconds. Do not use it; wait for what should appear.
- **Writing**: a text field has the role `TEXT` and the name its `contentDescription` gives it. Java's `AccessibleText` says what is written in it.
- **Saving on closing**: the app's background saving outlives its window here, because the test keeps the process running. A test of what closing saves must give the app a `saveDelay` too long to matter.
- **No network**: Java's flight recorder traces the few methods that all of Java's networking passes through (`jdk.MethodTrace`, new in Java 25), and a second test proves that it notices each kind of use. It does not see libraries written in C or other programs that the app starts. The app was checked for those once, on 2026-12-25, by running it in a network namespace of its own: the kernel counted no traffic.
- **Libraries**: only `kotlin-test` with JUnit 4, four files in all. Compose's own test library was not needed, because it tests a screen without the real window, mouse or system.
- **Gradle keeps the environment** of the first run in its configuration cache, including the screen's name and password. The `e2e` task therefore reads it again each time.
- The tests run the app from Gradle, not from an installer, so they do not notice a part of Java that the installer lacks. The installed app is tried by a person (#16).

## Packaging

- Each system's installer is built on that system, with `jpackage` from the Java that runs Gradle.
- The packaged Java holds only some of its modules. After adding a library, run `./gradlew :app:suggestRuntimeModules`, then open the packaged app: a missing module shows only there.
- `java.instrument` and `jdk.unsupported` are what that command names; the app also opened without them. `jdk.accessibility` is there for screen readers on Windows and has not been tried with one.
- Compose downloads WiX 3.11.2, which makes the Windows installer, without checking it. `compose.desktop.application.downloadWix=false` in `gradle.properties` stops that. Then the environment variable `WIX_PATH` must name the `bin` folder of an installed one, or the build fails with "Cannot query the value of … 'wixToolsetDir'". GitHub's `windows-2025` has 3.14.1, and its own variable `WIX` says where.
- On Linux, `menuGroup` becomes the menu entry's `Categories`, so it must be one of the desktop's own categories. On Windows it is the name of the folder in the Start menu.
- The `.deb` asks for the libraries of the system it is built on, by name. Newer systems still answer to the old names (`libasound2`), but older ones do not know the new (`libasound2t64`). So the workflow uses the oldest Ubuntu that GitHub offers. When GitHub retires it, move to the next oldest.
- The packaged app can read its own version from the system property `jpackage.app-version`, and shows it in settings. It is absent under `./gradlew run`, and settings then say so.

## Not tested

- Windows. Kara has run it on her own Linux computer and likes it; nobody has run it on Windows. The unit tests pass there, on GitHub.
- Accented and non-Latin input methods. Restyling text part-way through one may interrupt it.
- Screen readers, although the end-to-end tests read the same names and roles as one.
- The Windows installer. GitHub built it on 2026-12-26, but nobody has installed it. The Linux package opens in the container; it has not been installed with `apt`.
- Attaching the installers to a release, and adding the instructions to its notes. The rest of `.github/workflows/installers.yml` has run.
- The first sheet to open paused for about a tenth of a second here, with drawing done in software.

## This container

- Debian 13, user `dev`, no root. Java is at `/opt/java`. System tools are added in `~/tools/claude-podman/Containerfile.tarot` on Kara's computer, then `claude-pod build`; the container cannot see that file.
- Gradle's downloads are kept in `/home/dev/.claude/gradle`, which survives restarts. Nearly everything else in the home folder does not.
- There is no display or graphics card. Run the app with `xvfb-run -a -s "-screen 0 1600x1100x24" ./gradlew run`. The window is not at the screen's corner, so measure clicks from the window.
- `python3` is missing.
- Two sessions in two containers cannot run Gradle at once with the same downloads folder: the second stops with "Timeout waiting to lock journal cache". Give it a folder of its own: copy `wrapper` and `caches/modules-2` into an empty folder and set `GRADLE_USER_HOME` to it.
- `gh issue view <n>` fails with a Projects (classic) error. Add `--json title,body,comments`.
