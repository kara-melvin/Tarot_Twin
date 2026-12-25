# Tarot Twin

A private, offline companion for learning to read tarot intuitively. It is a desktop app for Linux and Windows that never connects to the internet.

## Run it

You need Java 25. If `java -version` shows another version, this puts Java 25 in your home folder on Linux and touches nothing else:

```sh
mkdir -p ~/tools/jdk-25 && cd ~/tools/jdk-25
curl -LO "https://github.com/adoptium/temurin25-binaries/releases/download/jdk-25.0.5.1%2B2/OpenJDK25U-jdk_x64_linux_hotspot_25.0.5.1_2.tar.gz"
echo "760f91b22c3efc9bd1b64ff950598231be82928cc807e30691a0e7a2995a62c0  OpenJDK25U-jdk_x64_linux_hotspot_25.0.5.1_2.tar.gz" | sha256sum -c
tar xzf OpenJDK25U-jdk_x64_linux_hotspot_25.0.5.1_2.tar.gz --strip-components=1
export JAVA_HOME=~/tools/jdk-25    # needed in every new terminal
```

Then, from this folder:

```sh
./gradlew run
```

The first run downloads Gradle and the libraries, and checks each one against `gradle/verification-metadata.xml`. After that, neither the app nor this command needs a connection.

What you make in the app is kept in `~/.local/share/tarot-twin` on Linux and `%APPDATA%\Tarot Twin` on Windows.

## Test it

```sh
./gradlew test    # the Core, the Card files and the data folder; no screen needed
xvfb-run -a -s "-screen 0 1600x1100x24" ./gradlew e2e
```

The second command opens the real app and uses it with real mouse clicks and key presses. `xvfb-run` gives it a virtual screen, so that it does not take over your mouse; on Ubuntu and Debian it comes with `sudo apt install xvfb`. Every test uses its own temporary folder and never touches your own data.

## How it is laid out

```
content/cards/                the Interpretations, one text file per Card
core/                         the Core: all rules and data; knows nothing of Compose or the screen
app/src/main/…/shell/         the Shell: the window, the data folder, the computer's settings
app/src/main/…/screens/       the Interface; colors, shadows and type come from Style.kt
app/src/e2e/                  the tests that use the real app
```

The screens reach files only through the Core. The vocabulary is in `GLOSSARY.md`, the main decisions are in `docs/adr/`, and `docs/compose.md` holds what to know before changing the screens or a dependency.

## Edit a Card

Each Card is a text file in `content/cards/`. The file name is the Card's permanent identifier, so do not rename one after release.

```markdown
---
name: The Star
keywords:
  upright: [hope, renewal, quiet trust]
  reversed: [doubt, weariness, guarded hope]
---

## Upright

One short paragraph.

## Reversed

One short paragraph.
```

The build stops and names the file if a part is missing.

## Fonts

Literata and Pixelify Sans are bundled under the SIL Open Font License 1.1. Their licences are beside them in `app/src/main/resources/fonts/` and ship with the app.
