# Tarot Twin

A private, offline companion for learning to read tarot intuitively. It is a desktop app for Linux and Windows that never connects to the internet.

## Run it

You need [Node.js](https://nodejs.org) 24 or newer.

```sh
npm install
npm start      # build the app and open it
npm run dev    # open it and reload as you edit the Interface
```

The first launch downloads Electron. After that the app itself needs no connection.

**If it stops with "Zygote process exited" or a "SUID sandbox helper" message**, the system is not letting Chromium's sandbox start, which is usual inside a container. For development only, open it with `npm start -- --no-sandbox`, or `npm run dev -- --noSandbox`.

## Test it

```sh
npm test            # the Core and the content files; no Electron, no screen
npm run test:e2e    # builds the real app, opens it and clicks through it; needs a screen
npm run typecheck
```

Without a screen, run the end-to-end tests under a virtual one: `xvfb-run -a npm run test:e2e`.

Every test uses its own temporary folder and never touches your own data.

## How it is laid out

```
content/cards/   the Interpretations, one text file per Card
src/core/        all rules and data; knows nothing of Electron or the screen
src/content/     compiles content/ into the app at build time
src/shell/       the Electron window, the data folder, and the network block
src/bridge.ts    the only commands that pass between Interface and Core
src/interface/   the screens; colors and type come from styles/tokens.css
```

The vocabulary is in `GLOSSARY.md` and the main decisions are in `docs/adr/`.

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

Literata and Pixelify Sans are bundled under the SIL Open Font License 1.1. Their licences are in `src/interface/public/licences/` and ship with the app.
