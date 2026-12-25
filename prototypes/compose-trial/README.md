# The Compose trial

A throwaway desktop app in Kotlin that answers two questions from `NEW_STACK.md`: can Compose Multiplatform look like the mockup, and can a person write Notes in it? Nothing here is meant to be kept.

## Run it

You need Java 25, and a screen. On your own Linux computer, without touching anything outside your home folder:

```sh
mkdir -p ~/tools/jdk-25 && cd ~/tools/jdk-25
curl -LO "https://github.com/adoptium/temurin25-binaries/releases/download/jdk-25.0.5.1%2B2/OpenJDK25U-jdk_x64_linux_hotspot_25.0.5.1_2.tar.gz"
echo "760f91b22c3efc9bd1b64ff950598231be82928cc807e30691a0e7a2995a62c0  OpenJDK25U-jdk_x64_linux_hotspot_25.0.5.1_2.tar.gz" | sha256sum -c
tar xzf OpenJDK25U-jdk_x64_linux_hotspot_25.0.5.1_2.tar.gz --strip-components=1
```

Then, from the repository:

```sh
cd prototypes/compose-trial
JAVA_HOME=~/tools/jdk-25 ./gradlew run
```

The first run downloads Gradle and the libraries into `~/.gradle`, and checks every one against `gradle/verification-metadata.xml`.

| Add to the command | What it does |
|---|---|
| `-Pcards-only` | Hides Notes, to match the Electron screen |
| `-Pmotion=off` | Stops the stars and the animations |

Notes save themselves to `trial-data/notes.txt`, which git ignores. Open it to see the saved document.

| Keys | |
|---|---|
| Ctrl+B | Bold |
| Ctrl+Shift+1, Ctrl+Shift+8 | Heading, bullets |
| Ctrl+Z, Ctrl+Y or Ctrl+Shift+Z | Undo, redo |
| Ctrl+C, X, V; Ctrl+Shift+V | Copy, cut, paste; paste without formatting |

## Check it

These drive the real app with real mouse and keyboard events. They need a virtual screen, and they replace the system clipboard.

```sh
xvfb-run -a -s "-screen 0 1600x1100x24" ./gradlew run -Pmain=NotesChecksKt -Pnotes=/tmp/trial-notes.txt
```

`MouseChecksKt` and `ShotsKt` work the same way, as do `ModelFuzzKt` (random edits) and `ProbesKt` (long Notes, sizes, display scaling).

## Where things are

```
src/main/kotlin/notes/Writing.kt     the Notes document and every edit to it; no screen
src/main/kotlin/notes/NotesState.kt  connects it to Compose's text field; undo, clipboard, styles
src/main/kotlin/notes/NotesBox.kt    the ruled page, its buttons and shortcuts
src/main/kotlin/notes/NotesFile.kt   the saved document
src/main/kotlin/{Sky,Paper,Cards,Style}.kt   the look
src/main/kotlin/checks/              the checks above
screenshots/                         beside the Electron version and the mockup
```

The fonts are Literata and Pixelify Sans, under the SIL Open Font License 1.1, from `google/fonts` commits `4e5f06d` and `0bedc6c`. Their licences are beside them.
