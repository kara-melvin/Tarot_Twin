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

Each Spread and each Reading is a text file (JSON) of its own, in the folders `spreads` and `readings` there, with the version of its format in it. The app saves every change within half a second and again on closing, and replaces a file in one step, so a crash cannot damage what was already saved.

## Test it

```sh
./gradlew test    # the Core, the Card files and saving; no screen needed
xvfb-run -a -s "-screen 0 1600x1100x24" ./gradlew e2e
```

The second command opens the real app and uses it with real mouse clicks and key presses. `xvfb-run` gives it a virtual screen, so that it does not take over your mouse; on Ubuntu and Debian it comes with `sudo apt install xvfb`. Every test uses its own temporary folder and never touches your own data.

## Package it

```sh
./gradlew :app:packageDeb -PappVersion=1.0.0    # on Linux
./gradlew :app:packageExe -PappVersion=1.0.0    # on Windows
```

The result is in `app/build/compose/binaries/main/` and has Java inside. To try an installer before the deck is whole, add `-PpartialDeck`. Windows also needs the [WiX Toolset](https://github.com/wixtoolset/wix3/releases), version 3.14, which the build does not download. Tell the build where it is, in PowerShell: `$env:WIX_PATH = "$env:WIX\bin"`.

Windows installs a version over an older one only if its number is higher. It knows the app by the `upgradeUuid` in `app/build.gradle.kts`, which must never change.

## Release it

GitHub builds the installers, each on its own system, with `.github/workflows/installers.yml`:

1. On GitHub, open **Releases**, then **Draft a new release**.
2. Give it a new tag such as `v1.0.0`. The number must be higher than the last one. Write what is new, and publish it.
3. The workflow runs the tests, builds the Windows installer and the Linux package, attaches both to the release, and adds `.github/install-instructions.md` to its notes. If a test fails or the deck is not whole, it attaches nothing.

GitHub has built the Windows installer, but nobody has tried it yet. Before the first release, take one from a run of the workflow, as below, and install, open and reinstall the app on a real Windows computer.

To try the installers without a release, open **Actions**, **Installers**, **Run workflow**. They are kept for a week at the bottom of the run's page, and may hold a partial deck. A pull request that changes how the app is packaged builds them too.

## How it is laid out

```
content/cards/                the Interpretations of Cards, one text file each
content/correspondences/      the Interpretations of Correspondences, one text file each, by kind
content/artwork/              the Cards' pictures, one JPEG file each; the build makes the thumbnails
core/                         the Core: all rules and data; knows nothing of Compose or the screen
app/src/main/…/shell/         the Shell: the window, the data folder, the computer's settings
app/src/main/…/screens/       the Interface; colors, shadows and type come from Style.kt
app/src/e2e/                  the tests that use the real app
.github/                      the workflow that builds the installers, and the install instructions
```

The screens reach files only through the Core. The vocabulary is in `GLOSSARY.md`, the main decisions are in `docs/adr/`, and `docs/compose.md` holds what to know before changing the screens or a dependency.

## Edit a Card

Each Card is a text file in `content/cards/`. The file name is the Card's permanent identifier, so do not rename one after release. The Cards there now are samples.

```markdown
---
name: The Star
arcana: major
number: 17
keywords:
  upright: [hope, renewal, quiet trust]
  reversed: [doubt, weariness, guarded hope]
---

## Upright

One short paragraph.

## Reversed

One short paragraph.

## Colors

- color/blue: How blue shows up on this Card.
- color/yellow: How yellow shows up on this Card.

## Fool's Journey

Where the Fool is by now.

## Reflection Questions

- What does this Card ask?
```

| Part | Which Cards | Length |
|---|---|---|
| `arcana` | All: `major` or `minor` | |
| `number` | All but the court Cards: 0 to 21, or 1 to 10 | |
| `keywords` | All, for each Orientation | 3 to 5 |
| `## Upright`, `## Reversed` | All | One paragraph of at most 5 sentences |
| `## Suit & Element` | Minor Arcana, which must link to one suit and its element | 1 to 3 sentences a link |
| `## Numerology` | All with a `number` | 1 to 3 sentences a link |
| `## Colors`, `## Symbols`, `## Astrology` | Where they apply; leave out the rest | 1 to 3 sentences a link |
| `## Fool's Journey` | Major Arcana | 1 to 3 sentences |
| `## Reflection Questions` | All | 1 to 3 sentences a question |

A link is a Correspondence's folder and file name, a colon, and this Card's own line about it. A Major Arcana Card's element, if it has one, goes under `## Astrology`. A Lens that is left out is not shown for that Card.

## Edit a Correspondence

Each Correspondence is a text file in the folder for its kind, such as `content/correspondences/color/blue.md`. The kinds are `number`, `color`, `symbol`, `suit`, `element`, `planet` and `sign`. It is written once, and every Card that links to it shows it.

```markdown
---
name: Blue
---

One to three sentences on what blue means on any Card.
```

The build stops, naming the file and the problem, if a part is missing, a text is too long, or a link leads nowhere. It does not mind that Cards are still missing from the deck.

A release does mind. `./gradlew :core:checkRelease` fails unless all 78 Cards are there, each with its artwork and in a file named after it (`king-of-cups.md` for King of Cups), and so does every command that packages the app for other people.

## Change a Card's artwork

A Card's picture is `content/artwork/`, the Card's file name, and `.jpg`: `content/artwork/the-star.jpg`. While you work, a Card may be without one.

Before adding a picture from anywhere else, read `docs/research/card-artwork.md`. Some scans that are labelled "public domain" are claimed by someone.

## Artwork

The pictures are the original Rider-Waite-Smith tarot deck of 1909, drawn by Pamela Colman Smith for Arthur Edward Waite. They are in the public domain in the United States, the United Kingdom and the European Union. Holly Voley scanned them from an early printing for the [Internet Sacred Text Archive](https://sacred-texts.com/tarot/index.htm). `docs/research/card-artwork.md` has the sources for all of this.

## Fonts

Literata and Pixelify Sans are bundled under the SIL Open Font License 1.1. Their licences are beside them in `app/src/main/resources/fonts/` and ship with the app.
